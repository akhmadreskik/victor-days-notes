-- Run once in a NEW dedicated Victor Supabase project. No access for anonymous users.
begin;
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
 values('victor','victor',false,50000000,array['application/octet-stream']);
create policy victor_read on storage.objects for select to authenticated
 using(bucket_id='victor' and (storage.foldername(name))[1]=(select auth.uid())::text);
create policy victor_append on storage.objects for insert to authenticated
 with check(bucket_id='victor' and (storage.foldername(name))[1]=(select auth.uid())::text
 and array_length(storage.foldername(name),1)=1 and
 (storage.filename(name)='vault.check' or storage.filename(name) ~ '^[a-f0-9-]{36}_([a-f0-9-]{36})?[.]vd3$'));
commit;
