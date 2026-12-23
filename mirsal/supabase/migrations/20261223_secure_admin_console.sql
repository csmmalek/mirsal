-- Admin access is checked against the verified Supabase Auth email.
create or replace function private.is_mirsal_admin()
returns boolean language sql stable security definer set search_path = ''
as $$
  select exists (select 1 from auth.users u where u.id = (select auth.uid()) and lower(coalesce(u.email,'')) = lower('zmalqpgg7777@gmail.com') and u.email_confirmed_at is not null);
$$;
revoke all on function private.is_mirsal_admin() from public;
grant execute on function private.is_mirsal_admin() to authenticated;

create or replace function public.is_mirsal_admin()
returns table(is_admin boolean) language sql stable security invoker set search_path = public, private
as $$ select private.is_mirsal_admin(); $$;
revoke all on function public.is_mirsal_admin() from public;
grant execute on function public.is_mirsal_admin() to authenticated;

drop policy if exists "users create own reports" on public.reports;
drop policy if exists "users read own reports" on public.reports;
drop policy if exists "admins manage reports" on public.reports;
create policy "users and admins read reports" on public.reports for select to authenticated
using (reporter_id = (select auth.uid()) or private.is_mirsal_admin());
create policy "users and admins create reports" on public.reports for insert to authenticated
with check (reporter_id = (select auth.uid()) or private.is_mirsal_admin());
create policy "admins update reports" on public.reports for update to authenticated
using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "users create own support tickets" on public.support_tickets;
drop policy if exists "users read own support tickets" on public.support_tickets;
drop policy if exists "admins manage support tickets" on public.support_tickets;
create policy "users and admins read support tickets" on public.support_tickets for select to authenticated
using (user_id = (select auth.uid()) or private.is_mirsal_admin());
create policy "users and admins create support tickets" on public.support_tickets for insert to authenticated
with check (user_id = (select auth.uid()) or private.is_mirsal_admin());
create policy "admins update support tickets" on public.support_tickets for update to authenticated
using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "admins manage app settings" on public.app_settings;
create policy "admins manage app settings" on public.app_settings for all to authenticated
using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "admins read audit log" on public.admin_audit;
create policy "admins read audit log" on public.admin_audit for select to authenticated
using (private.is_mirsal_admin());

drop policy if exists "admins insert audit log" on public.admin_audit;
create policy "admins insert audit log" on public.admin_audit for insert to authenticated
with check (private.is_mirsal_admin());
