create or replace function public.initialize_auth_security_settings()
returns trigger
language plpgsql
security definer
set search_path = ''
as $function$
begin
  insert into public.user_security_settings (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  insert into public.user_preferences (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  insert into public.notification_preferences (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$function$;

drop trigger if exists auth_user_initialize_security_settings on auth.users;
create trigger auth_user_initialize_security_settings
after insert on auth.users
for each row execute function public.initialize_auth_security_settings();

insert into public.user_security_settings (user_id)
select id from auth.users
on conflict (user_id) do nothing;

insert into public.user_preferences (user_id)
select id from auth.users
on conflict (user_id) do nothing;

insert into public.notification_preferences (user_id)
select id from auth.users
on conflict (user_id) do nothing;

revoke all on function public.initialize_auth_security_settings()
  from public, anon, authenticated;
