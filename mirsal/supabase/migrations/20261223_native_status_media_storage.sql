-- Mirsal private status media bucket.
-- Status visibility is inherited from the public.statuses RLS policy.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('mirsal-statuses', 'mirsal-statuses', false, 8388608, array['image/jpeg','image/png','image/webp'])
on conflict (id) do update set public = false, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "status owners upload status media" on storage.objects;
create policy "status owners upload status media"
on storage.objects for insert to authenticated
with check (bucket_id = 'mirsal-statuses' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists "visible status media can be read" on storage.objects;
create policy "visible status media can be read"
on storage.objects for select to authenticated
using (bucket_id = 'mirsal-statuses' and exists (select 1 from public.statuses s where s.image_path = name));

drop policy if exists "status owners delete status media" on storage.objects;
create policy "status owners delete status media"
on storage.objects for delete to authenticated
using (bucket_id = 'mirsal-statuses' and (storage.foldername(name))[1] = (select auth.uid())::text);
