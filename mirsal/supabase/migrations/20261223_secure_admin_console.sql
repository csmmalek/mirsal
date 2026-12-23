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

drop policy if exists "admins manage reports" on public.reports;
create policy "admins manage reports" on public.reports for all to authenticated using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "admins manage support tickets" on public.support_tickets;
create policy "admins manage support tickets" on public.support_tickets for all to authenticated using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "admins manage app settings" on public.app_settings;
create policy "admins manage app settings" on public.app_settings for all to authenticated using (private.is_mirsal_admin()) with check (private.is_mirsal_admin());

drop policy if exists "admins read audit log" on public.admin_audit;
create policy "admins read audit log" on public.admin_audit for select to authenticated using (private.is_mirsal_admin());

drop policy if exists "admins insert audit log" on public.admin_audit;
create policy "admins insert audit log" on public.admin_audit for insert to authenticated with check (private.is_mirsal_admin());
