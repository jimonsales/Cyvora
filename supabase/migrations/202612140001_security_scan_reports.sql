create table if not exists public.security_scan_reports (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  mode text not null check (mode in ('Quick scan', 'Full scan')),
  risk_level text not null check (
    risk_level in ('HIGH', 'REVIEW', 'LOW', 'UNDETERMINED')
  ),
  checks jsonb not null
    check (jsonb_typeof(checks) = 'array'),
  completed_at timestamptz not null,
  created_at timestamptz not null default now()
);

create index if not exists security_scan_reports_user_completed
  on public.security_scan_reports (user_id, completed_at desc);

alter table public.security_scan_reports enable row level security;

create policy security_scan_reports_select_self
  on public.security_scan_reports
  for select to authenticated
  using (user_id = (select auth.uid()));

create policy security_scan_reports_insert_self
  on public.security_scan_reports
  for insert to authenticated
  with check (user_id = (select auth.uid()));

revoke all on public.security_scan_reports from public, anon;
grant select, insert on public.security_scan_reports to authenticated;

create or replace function public.delete_expired_scan_history()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  deleted_count integer;
  deleted_report_count integer;
begin
  delete from public.scan_records sr
  using public.user_settings us
  where sr.user_id = us.user_id
    and sr.created_at <
      pg_catalog.now() -
      pg_catalog.make_interval(days => us.scan_history_retention_days);
  get diagnostics deleted_count = row_count;

  delete from public.security_scan_reports ssr
  using public.user_settings us
  where ssr.user_id = us.user_id
    and ssr.completed_at <
      pg_catalog.now() -
      pg_catalog.make_interval(days => us.scan_history_retention_days);
  get diagnostics deleted_report_count = row_count;

  return deleted_count + deleted_report_count;
end;
$$;

revoke all on function public.delete_expired_scan_history()
  from public, anon, authenticated;
grant execute on function public.delete_expired_scan_history()
  to service_role;
