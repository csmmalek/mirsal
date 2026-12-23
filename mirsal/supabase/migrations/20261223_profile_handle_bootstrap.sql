-- Ensure new and existing profiles have a unique searchable handle.
create or replace function public.create_mirsal_profile()
returns trigger language plpgsql security definer set search_path = public
as $function$
declare
  candidate text;
  display text;
  base_handle text;
  chosen_handle text;
  suffix integer := 0;
begin
  display := coalesce(nullif(new.raw_user_meta_data->>'display_name',''), split_part(new.email,'@',1), 'مستخدم');
  base_handle := lower(coalesce(nullif(new.raw_user_meta_data->>'handle',''), split_part(new.email,'@',1), 'user'));
  base_handle := regexp_replace(base_handle, '[^a-z0-9_]', '', 'g');
  if length(base_handle) < 3 then base_handle := 'user_' || substr(replace(new.id::text,'-',''),1,8); end if;
  base_handle := left(base_handle,24);
  perform pg_advisory_xact_lock(hashtext(base_handle));
  chosen_handle := base_handle;
  while exists(select 1 from public.profiles where handle=chosen_handle) loop
    suffix := suffix + 1;
    chosen_handle := left(base_handle, greatest(3,23-length(suffix::text))) || '_' || suffix::text;
  end loop;
  loop
    candidate := lpad((10000 + floor(random()*90000)::integer)::text,5,'0');
    exit when not exists(select 1 from public.profiles where uid=candidate);
  end loop;
  insert into public.profiles(id,uid,handle,display_name,public_key)
  values(new.id,candidate,chosen_handle,left(display,40),'{}'::jsonb)
  on conflict(id) do nothing;
  return new;
end;
$function$;

update public.profiles p set handle='user_' || p.uid where p.handle is null;
