-- Create a group and all encrypted member-key envelopes atomically.
-- The function runs as the caller; table RLS remains in force.
create or replace function public.create_group(
  p_id uuid,
  p_title text,
  p_members jsonb
) returns table(conversation_id uuid)
language plpgsql
security invoker
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_count integer;
begin
  if v_uid is null then raise exception 'authentication required'; end if;
  if p_title is null or length(btrim(p_title)) < 2 or length(p_title) > 60 then raise exception 'invalid group title'; end if;
  if jsonb_typeof(p_members) <> 'array' then raise exception 'members must be an array'; end if;
  select count(*) into v_count from jsonb_to_recordset(p_members) as x(user_id uuid, wrapped_key text, wrap_iv text);
  if v_count < 3 or v_count > 51 then raise exception 'group must have 2 to 50 other members'; end if;
  if not exists (select 1 from jsonb_to_recordset(p_members) as x(user_id uuid, wrapped_key text, wrap_iv text) where x.user_id = v_uid and coalesce(x.wrapped_key,'') <> '' and coalesce(x.wrap_iv,'') <> '') then raise exception 'creator key is missing'; end if;
  if exists (select 1 from jsonb_to_recordset(p_members) as x(user_id uuid, wrapped_key text, wrap_iv text) where x.user_id is null or coalesce(x.wrapped_key,'') = '' or coalesce(x.wrap_iv,'') = '') then raise exception 'invalid member key'; end if;
  if (select count(distinct user_id) from jsonb_to_recordset(p_members) as x(user_id uuid, wrapped_key text, wrap_iv text)) <> v_count then raise exception 'duplicate group members'; end if;
  insert into conversations(id,type,title,created_by) values (p_id,'group',btrim(p_title),v_uid);
  insert into conversation_members(conversation_id,user_id,wrapped_key,wrap_iv,wrapped_by,role)
  select p_id,x.user_id,x.wrapped_key,x.wrap_iv,v_uid,case when x.user_id=v_uid then 'admin' else 'member' end
  from jsonb_to_recordset(p_members) as x(user_id uuid,wrapped_key text,wrap_iv text);
  return query select p_id;
end;
$$;
revoke all on function public.create_group(uuid,text,jsonb) from public;
grant execute on function public.create_group(uuid,text,jsonb) to authenticated;
