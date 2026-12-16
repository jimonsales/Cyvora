create table if not exists private.notification_device_tokens (
  notification_device_id uuid primary key
    references public.notification_devices(id) on delete cascade,
  token_ciphertext text not null
    check (token_ciphertext ~ '^[A-Za-z0-9_-]{23,8192}$'),
  token_nonce text not null
    check (token_nonce ~ '^[A-Za-z0-9_-]{16}$'),
  updated_at timestamptz not null default pg_catalog.now()
);

alter table private.notification_device_tokens enable row level security;
revoke all on private.notification_device_tokens
  from public, anon, authenticated, service_role;

create or replace function public.register_notification_device(
  target_user_id uuid,
  target_platform text,
  target_push_token_hash text,
  target_token_ciphertext text,
  target_token_nonce text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $function$
declare
  registered_device_id uuid;
begin
  if target_user_id is null
     or target_platform not in ('ANDROID', 'IOS', 'WEB')
     or target_push_token_hash !~ '^[0-9a-f]{64}$'
     or target_token_ciphertext !~ '^[A-Za-z0-9_-]{23,8192}$'
     or target_token_nonce !~ '^[A-Za-z0-9_-]{16}$' then
    raise exception using errcode = '22023', message = 'invalid_notification_device';
  end if;

  insert into public.notification_devices (
    user_id,
    platform,
    push_token_hash,
    enabled,
    last_seen_at
  )
  values (
    target_user_id,
    target_platform,
    target_push_token_hash,
    true,
    pg_catalog.now()
  )
  on conflict (user_id, push_token_hash)
  do update set
    platform = excluded.platform,
    enabled = true,
    last_seen_at = excluded.last_seen_at
  returning id into registered_device_id;

  insert into private.notification_device_tokens (
    notification_device_id,
    token_ciphertext,
    token_nonce,
    updated_at
  )
  values (
    registered_device_id,
    target_token_ciphertext,
    target_token_nonce,
    pg_catalog.now()
  )
  on conflict (notification_device_id)
  do update set
    token_ciphertext = excluded.token_ciphertext,
    token_nonce = excluded.token_nonce,
    updated_at = excluded.updated_at;

  insert into public.notification_preferences (user_id, push_enabled)
  values (target_user_id, true)
  on conflict (user_id)
  do update set push_enabled = true, updated_at = pg_catalog.now();

  insert into public.user_settings (user_id, push_notifications_enabled)
  values (target_user_id, true)
  on conflict (user_id)
  do update set
    push_notifications_enabled = true,
    updated_at = pg_catalog.now();

  return registered_device_id;
end;
$function$;

revoke all on function public.register_notification_device(
  uuid, text, text, text, text
) from public, anon, authenticated, service_role;
grant execute on function public.register_notification_device(
  uuid, text, text, text, text
) to service_role;

create or replace function public.disable_push_notifications(
  target_user_id uuid
)
returns void
language plpgsql
security definer
set search_path = ''
as $function$
begin
  if target_user_id is null then
    raise exception using errcode = '22023', message = 'invalid_user_id';
  end if;

  update public.notification_devices
     set enabled = false
   where user_id = target_user_id;

  delete from private.notification_device_tokens token
   using public.notification_devices device
   where token.notification_device_id = device.id
     and device.user_id = target_user_id;

  update public.notification_deliveries delivery
     set status = 'EXPIRED'
    from public.notification_devices device
   where delivery.notification_device_id = device.id
     and device.user_id = target_user_id
     and delivery.status = 'QUEUED';

  insert into public.notification_preferences (user_id, push_enabled)
  values (target_user_id, false)
  on conflict (user_id)
  do update set push_enabled = false, updated_at = pg_catalog.now();

  insert into public.user_settings (user_id, push_notifications_enabled)
  values (target_user_id, false)
  on conflict (user_id)
  do update set
    push_notifications_enabled = false,
    updated_at = pg_catalog.now();
end;
$function$;

revoke all on function public.disable_push_notifications(uuid)
  from public, anon, authenticated, service_role;
grant execute on function public.disable_push_notifications(uuid)
  to service_role;

create or replace function private.enqueue_security_alert_push()
returns trigger
language plpgsql
security definer
set search_path = ''
as $function$
declare
  target_device record;
  target_delivery_id uuid;
  queued_count integer := 0;
begin
  if new.delivery_status = 'CANCELLED'
     or not exists (
       select 1
         from public.notification_preferences preference
         join public.user_settings settings
           on settings.user_id = preference.user_id
        where preference.user_id = new.recipient_user_id
          and preference.push_enabled
          and settings.push_notifications_enabled
     ) then
    return new;
  end if;

  for target_device in
    select device.id
      from public.notification_devices device
      join private.notification_device_tokens token
        on token.notification_device_id = device.id
     where device.user_id = new.recipient_user_id
       and device.enabled
  loop
    insert into public.notification_deliveries (
      alert_id,
      notification_device_id,
      provider,
      status
    )
    values (
      new.id,
      target_device.id,
      'FCM',
      'QUEUED'
    )
    returning id into target_delivery_id;

    insert into public.background_jobs (
      job_type,
      payload,
      status,
      priority,
      idempotency_key,
      max_attempts
    )
    values (
      'notification_delivery',
      pg_catalog.jsonb_build_object(
        'notification_delivery_id',
        target_delivery_id
      ),
      'PENDING',
      20,
      'push-delivery:' || target_delivery_id::text,
      5
    );

    queued_count := queued_count + 1;
  end loop;

  if queued_count > 0 then
    update public.security_alerts
       set delivery_status = 'QUEUED'
     where id = new.id;
  end if;
  return new;
end;
$function$;

revoke all on function private.enqueue_security_alert_push()
  from public, anon, authenticated, service_role;

drop trigger if exists enqueue_security_alert_push
  on public.security_alerts;
create trigger enqueue_security_alert_push
after insert on public.security_alerts
for each row execute function private.enqueue_security_alert_push();

create or replace function public.create_full_scan_completion_alert(
  target_scan_job_id uuid
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $function$
declare
  target_user_id uuid;
  target_scan_record_id uuid;
  target_risk_level text;
  target_alert_id uuid;
  target_key text;
  target_severity text;
begin
  if target_scan_job_id is null then
    raise exception using errcode = '22023', message = 'invalid_scan_job_id';
  end if;

  perform pg_catalog.pg_advisory_xact_lock(
    pg_catalog.hashtextextended(
      'full-scan-alert:' || target_scan_job_id::text,
      0
    )
  );

  select job.user_id, job.scan_record_id, scan_record.risk_level
    into target_user_id, target_scan_record_id, target_risk_level
    from public.scan_jobs job
    left join public.scan_records scan_record
      on scan_record.id = job.scan_record_id
     and scan_record.user_id = job.user_id
   where job.id = target_scan_job_id
     and job.status = 'COMPLETED';
  if not found or target_user_id is null or target_scan_record_id is null then
    raise exception using errcode = 'P0002', message = 'completed_scan_not_found';
  end if;

  target_key := 'full_scan_completed:' || target_scan_job_id::text;
  select alert.id
    into target_alert_id
    from public.security_alerts alert
   where alert.deduplication_key = target_key
   limit 1;
  if target_alert_id is not null then
    return target_alert_id;
  end if;

  target_severity := case target_risk_level
    when 'high' then 'HIGH'
    when 'review' then 'MEDIUM'
    else 'INFORMATIONAL'
  end;
  insert into public.security_alerts (
    recipient_user_id,
    alert_type,
    safe_summary,
    severity,
    deduplication_key
  )
  values (
    target_user_id,
    'FULL_SCAN_COMPLETED',
    'Your full security scan is complete. Results are ready in scan history.',
    target_severity,
    target_key
  )
  returning id into target_alert_id;
  return target_alert_id;
end;
$function$;

revoke all on function public.create_full_scan_completion_alert(uuid)
  from public, anon, authenticated, service_role;
grant execute on function public.create_full_scan_completion_alert(uuid)
  to service_role;

create or replace function public.get_notification_delivery_for_worker(
  target_delivery_id uuid
)
returns jsonb
language sql
security definer
set search_path = ''
as $function$
  select pg_catalog.jsonb_build_object(
    'id', delivery.id,
    'status', delivery.status,
    'device_enabled',
      device.enabled
      and coalesce(preference.push_enabled, false)
      and coalesce(settings.push_notifications_enabled, false),
    'token_ciphertext', token.token_ciphertext,
    'token_nonce', token.token_nonce,
    'alert_id', alert.id,
    'safe_summary', alert.safe_summary
  )
  from public.notification_deliveries delivery
  join public.security_alerts alert
    on alert.id = delivery.alert_id
  left join public.notification_devices device
    on device.id = delivery.notification_device_id
  left join private.notification_device_tokens token
    on token.notification_device_id = device.id
  left join public.notification_preferences preference
    on preference.user_id = alert.recipient_user_id
  left join public.user_settings settings
    on settings.user_id = alert.recipient_user_id
  where delivery.id = target_delivery_id
    and alert.delivery_status <> 'CANCELLED';
$function$;

revoke all on function public.get_notification_delivery_for_worker(uuid)
  from public, anon, authenticated, service_role;
grant execute on function public.get_notification_delivery_for_worker(uuid)
  to service_role;

create or replace function public.mark_notification_delivery_sent(
  target_delivery_id uuid,
  target_provider_message_id text
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $function$
declare
  target_alert_id uuid;
  target_attempt_number integer;
begin
  if target_delivery_id is null
     or target_provider_message_id is null
     or char_length(target_provider_message_id) > 2048 then
    raise exception using errcode = '22023', message = 'invalid_delivery_result';
  end if;

  update public.notification_deliveries
     set status = 'SENT',
         provider = 'FCM',
         provider_message_id = target_provider_message_id
   where id = target_delivery_id
     and status = 'QUEUED'
  returning alert_id into target_alert_id;
  if not found then
    return false;
  end if;

  select coalesce(max(attempt.attempt_number), 0) + 1
    into target_attempt_number
    from public.notification_delivery_attempts attempt
   where attempt.delivery_id = target_delivery_id;
  insert into public.notification_delivery_attempts (
    delivery_id,
    attempt_number,
    outcome
  )
  values (target_delivery_id, target_attempt_number, 'SUCCEEDED');

  update public.security_alerts alert
     set delivery_status = case
       when exists (
         select 1
           from public.notification_deliveries pending
          where pending.alert_id = target_alert_id
            and pending.status = 'QUEUED'
       ) then 'QUEUED'
       else 'DELIVERED'
     end
   where alert.id = target_alert_id;
  return true;
end;
$function$;

revoke all on function public.mark_notification_delivery_sent(uuid, text)
  from public, anon, authenticated, service_role;
grant execute on function public.mark_notification_delivery_sent(uuid, text)
  to service_role;

create or replace function public.expire_notification_delivery(
  target_delivery_id uuid,
  target_disable_device boolean default false
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $function$
declare
  target_device_id uuid;
begin
  update public.notification_deliveries
     set status = 'EXPIRED'
   where id = target_delivery_id
     and status = 'QUEUED'
  returning notification_device_id into target_device_id;
  if not found then
    return false;
  end if;

  if target_disable_device and target_device_id is not null then
    update public.notification_devices
       set enabled = false
     where id = target_device_id;
    delete from private.notification_device_tokens
     where notification_device_id = target_device_id;
  end if;

  insert into public.notification_delivery_attempts (
    delivery_id,
    attempt_number,
    outcome,
    error_code
  )
  select target_delivery_id,
         coalesce(max(attempt.attempt_number), 0) + 1,
         'FAILED',
         case when target_disable_device then 'TOKEN_UNREGISTERED'
           else 'PUSH_UNAVAILABLE'
         end
    from public.notification_delivery_attempts attempt
   where attempt.delivery_id = target_delivery_id
  on conflict (delivery_id, attempt_number) do nothing;

  update public.security_alerts alert
     set delivery_status = case
       when exists (
         select 1
           from public.notification_deliveries pending
          where pending.alert_id = alert.id
            and pending.status = 'QUEUED'
       ) then 'QUEUED'
       when exists (
         select 1
           from public.notification_deliveries sent
          where sent.alert_id = alert.id
            and sent.status in ('SENT', 'DELIVERED')
       ) then 'DELIVERED'
       else 'CANCELLED'
     end
   where alert.id = (
     select delivery.alert_id
       from public.notification_deliveries delivery
      where delivery.id = target_delivery_id
   );
  return true;
end;
$function$;

revoke all on function public.expire_notification_delivery(uuid, boolean)
  from public, anon, authenticated, service_role;
grant execute on function public.expire_notification_delivery(uuid, boolean)
  to service_role;

create or replace function public.fail_notification_delivery(
  target_delivery_id uuid,
  target_error_code text
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $function$
declare
  target_alert_id uuid;
  target_attempt_number integer;
begin
  if target_delivery_id is null
     or target_error_code !~ '^[A-Z0-9_-]{1,80}$' then
    raise exception using errcode = '22023', message = 'invalid_delivery_failure';
  end if;

  update public.notification_deliveries
     set status = 'FAILED',
         provider = 'FCM'
   where id = target_delivery_id
     and status = 'QUEUED'
  returning alert_id into target_alert_id;
  if not found then
    return false;
  end if;

  select coalesce(max(attempt.attempt_number), 0) + 1
    into target_attempt_number
    from public.notification_delivery_attempts attempt
   where attempt.delivery_id = target_delivery_id;
  insert into public.notification_delivery_attempts (
    delivery_id,
    attempt_number,
    outcome,
    error_code
  )
  values (
    target_delivery_id,
    target_attempt_number,
    'FAILED',
    target_error_code
  );

  update public.security_alerts alert
     set delivery_status = case
       when exists (
         select 1
           from public.notification_deliveries pending
          where pending.alert_id = target_alert_id
            and pending.status = 'QUEUED'
       ) then 'QUEUED'
       when exists (
         select 1
           from public.notification_deliveries sent
          where sent.alert_id = target_alert_id
            and sent.status in ('SENT', 'DELIVERED')
       ) then 'DELIVERED'
       else 'FAILED'
     end
   where alert.id = target_alert_id;
  return true;
end;
$function$;

revoke all on function public.fail_notification_delivery(uuid, text)
  from public, anon, authenticated, service_role;
grant execute on function public.fail_notification_delivery(uuid, text)
  to service_role;

do $schedule$
declare
  target_url text;
  target_worker_token text;
  target_apikey text;
begin
  if not exists (
    select 1 from pg_catalog.pg_available_extensions where name = 'pg_cron'
  ) then
    raise exception 'pg_cron is required to schedule the Cyvora worker';
  end if;
  if not exists (
    select 1 from pg_catalog.pg_available_extensions where name = 'pg_net'
  ) then
    raise exception 'pg_net is required to invoke the Cyvora worker';
  end if;

  execute 'create extension if not exists pg_cron with schema extensions';
  execute 'create extension if not exists pg_net';

  select secret.decrypted_secret
    into target_url
    from vault.decrypted_secrets secret
   where secret.name = 'cyvora_worker_url';
  select secret.decrypted_secret
    into target_worker_token
    from vault.decrypted_secrets secret
   where secret.name = 'cyvora_worker_cron_token';
  select secret.decrypted_secret
    into target_apikey
    from vault.decrypted_secrets secret
   where secret.name = 'cyvora_worker_apikey';

  if target_url is null
     or target_url !~ '^https://[a-z0-9-]+[.]supabase[.]co$'
     or target_worker_token is null
     or char_length(target_worker_token) < 32
     or target_apikey is null then
    raise exception 'Cyvora worker URL and Vault credentials must be provisioned first';
  end if;

  perform cron.unschedule(job.jobid)
    from cron.job job
   where job.jobname = 'cyvora-edge-worker';

  perform cron.schedule(
    'cyvora-edge-worker',
    '* * * * *',
    $job$
      select net.http_post(
        url := (select decrypted_secret
                  from vault.decrypted_secrets
                 where name = 'cyvora_worker_url')
          || '/functions/v1/cyvora-worker',
        headers := pg_catalog.jsonb_build_object(
          'Content-Type', 'application/json',
          'apikey', (select decrypted_secret
                       from vault.decrypted_secrets
                      where name = 'cyvora_worker_apikey'),
          'x-cyvora-worker-token', (select decrypted_secret
                                     from vault.decrypted_secrets
                                    where name = 'cyvora_worker_cron_token')
        ),
        body := '{}'::jsonb,
        timeout_milliseconds := 10000
      );
    $job$
  );
end;
$schedule$;
