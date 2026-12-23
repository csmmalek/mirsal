-- Private avatar media. Authenticated users may read profile avatars; owners may upload/delete only under their own UUID folder.
insert into storage.buckets (id,name,public,file_size_limit,allowed_mime_types)
values ('mirsal-avatars','mirsal-avatars',false,2097152,array['image/jpeg','image/png','image/webp'])
on conflict (id) do update set public=false,file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;

drop policy if exists "users upload own avatar" on storage.objects;
create policy "users upload own avatar" on storage.objects for insert to authenticated
with check (bucket_id='mirsal-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text);

drop policy if exists "authenticated users read avatars" on storage.objects;
create policy "authenticated users read avatars" on storage.objects for select to authenticated
using (bucket_id='mirsal-avatars');

drop policy if exists "users delete own avatar" on storage.objects;
create policy "users delete own avatar" on storage.objects for delete to authenticated
using (bucket_id='mirsal-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text);
