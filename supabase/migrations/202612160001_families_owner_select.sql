drop policy if exists families_select_member on public.families;
create policy families_select_member on public.families
for select to authenticated
using (
  owner_id = (select auth.uid())
  or private.is_family_member(id)
);
