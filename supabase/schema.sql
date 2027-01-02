-- Gaman's database: a copy of the rules running on the server, taken 2 January 2027.
-- It holds no keys and no one's data. The app never reads the tables directly: they are in a
-- schema it cannot reach, and everything goes through the functions below.
-- Needs a Supabase project (for auth.users and pgcrypto) with anonymous sign-ins on.

create schema if not exists private;
revoke all on schema private from public;

create table private.profiles (
  id uuid not null,
  username text not null,
  status jsonb,
  status_at timestamp with time zone,
  created_at timestamp with time zone not null default now(),
  recovery_hash text,
  constraint profiles_username_key UNIQUE (username),
  constraint profiles_pkey PRIMARY KEY (id),
  constraint profiles_id_fkey FOREIGN KEY (id) REFERENCES auth.users(id) ON DELETE CASCADE,
  constraint profiles_username_check CHECK ((username ~ '^[a-z0-9_]{3,20}$'::text))
);
alter table private.profiles enable row level security;

create table private.invites (
  token text not null,
  owner uuid not null,
  expires_at timestamp with time zone not null default (now() + '24:00:00'::interval),
  constraint invites_pkey PRIMARY KEY (token),
  constraint invites_owner_fkey FOREIGN KEY (owner) REFERENCES private.profiles(id) ON UPDATE CASCADE ON DELETE CASCADE
);
alter table private.invites enable row level security;

create table private.links (
  owner uuid not null,
  holder uuid not null,
  secret text not null,
  removal_at timestamp with time zone,
  created_at timestamp with time zone not null default now(),
  constraint links_pkey PRIMARY KEY (owner),
  constraint links_holder_fkey FOREIGN KEY (holder) REFERENCES private.profiles(id) ON UPDATE CASCADE ON DELETE CASCADE,
  constraint links_owner_fkey FOREIGN KEY (owner) REFERENCES private.profiles(id) ON UPDATE CASCADE ON DELETE CASCADE,
  constraint links_check CHECK ((owner <> holder))
);
alter table private.links enable row level security;

create table private.requests (
  id uuid not null default gen_random_uuid(),
  owner uuid not null,
  holder uuid not null,
  apps jsonb not null,
  everything boolean not null,
  minutes integer not null,
  starts_at_minute integer,
  reason text not null,
  state text not null default 'pending'::text,
  granted_minutes integer,
  created_at timestamp with time zone not null default now(),
  constraint requests_pkey PRIMARY KEY (id),
  constraint requests_owner_fkey FOREIGN KEY (owner) REFERENCES private.profiles(id) ON UPDATE CASCADE ON DELETE CASCADE,
  constraint requests_holder_fkey FOREIGN KEY (holder) REFERENCES private.profiles(id) ON UPDATE CASCADE ON DELETE CASCADE,
  constraint requests_reason_check CHECK ((char_length(reason) <= 200)),
  constraint requests_starts_at_minute_check CHECK (((starts_at_minute >= 0) AND (starts_at_minute <= 1439))),
  constraint requests_minutes_check CHECK (((minutes >= 1) AND (minutes <= 720))),
  constraint requests_state_check CHECK ((state = ANY (ARRAY['pending'::text, 'accepted'::text, 'declined'::text, 'replaced'::text])))
);
alter table private.requests enable row level security;

CREATE INDEX invites_owner_idx ON private.invites USING btree (owner);
CREATE INDEX links_holder_idx ON private.links USING btree (holder);
CREATE INDEX requests_owner_idx ON private.requests USING btree (owner);
CREATE INDEX requests_holder_idx ON private.requests USING btree (holder) WHERE (state = 'pending'::text);

CREATE OR REPLACE FUNCTION private.code_at(secret text, step bigint)
 RETURNS text
 LANGUAGE plpgsql
 IMMUTABLE
 SET search_path TO ''
AS $function$
declare
  mac bytea := extensions.hmac(int8send(step), decode(secret, 'hex'), 'sha1');
  at int := get_byte(mac, 19) & 15;
  value bigint := ((get_byte(mac, at) & 127)::bigint << 24) | (get_byte(mac, at + 1) << 16)
    | (get_byte(mac, at + 2) << 8) | get_byte(mac, at + 3);
begin
  return lpad((value % 1000000)::text, 6, '0');
end $function$;
revoke all on function private.code_at(secret text, step bigint) from public, anon, authenticated;

CREATE OR REPLACE FUNCTION private.drop_removed_links()
 RETURNS void
 LANGUAGE sql
 SET search_path TO ''
AS $function$
  delete from private.links where removal_at <= now();
$function$;
revoke all on function private.drop_removed_links() from public, anon, authenticated;

CREATE OR REPLACE FUNCTION private.me()
 RETURNS uuid
 LANGUAGE plpgsql
 STABLE
 SET search_path TO ''
AS $function$
begin
  if not exists (select 1 from private.profiles where id = auth.uid()) then
    raise exception 'no_profile';
  end if;
  return auth.uid();
end $function$;
revoke all on function private.me() from public, anon, authenticated;

CREATE OR REPLACE FUNCTION public.accept_invite(invite text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
  found private.invites;
begin
  perform private.drop_removed_links();
  select * into found from private.invites where token = invite and expires_at > now() for update;
  if found is null then raise exception 'bad_invite'; end if;
  if found.owner = caller then raise exception 'own_invite'; end if;
  if exists (select 1 from private.links where owner = found.owner) then raise exception 'has_holder'; end if;
  insert into private.links (owner, holder, secret)
  values (found.owner, caller, encode(extensions.gen_random_bytes(20), 'hex'));
  delete from private.invites where owner = found.owner;
end $function$;
revoke all on function public.accept_invite(invite text) from public, anon, authenticated;
grant execute on function public.accept_invite(invite text) to authenticated;

CREATE OR REPLACE FUNCTION public.answer_request(request uuid, accept boolean, give_minutes integer)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  perform private.drop_removed_links();
  update private.requests r set
    state = case when accept then 'accepted' else 'declined' end,
    granted_minutes = case when accept then greatest(1, least(give_minutes, r.minutes)) end
  where r.id = request and r.holder = caller and r.state = 'pending'
    and exists (select 1 from private.links l where l.owner = r.owner and l.holder = caller);
  if not found then raise exception 'gone'; end if;
end $function$;
revoke all on function public.answer_request(request uuid, accept boolean, give_minutes integer) from public, anon, authenticated;
grant execute on function public.answer_request(request uuid, accept boolean, give_minutes integer) to authenticated;

CREATE OR REPLACE FUNCTION public.cancel_removal()
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  update private.links set removal_at = null where owner = caller;
end $function$;
revoke all on function public.cancel_removal() from public, anon, authenticated;
grant execute on function public.cancel_removal() to authenticated;

CREATE OR REPLACE FUNCTION public.claim_username(name text, recovery text DEFAULT NULL::text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
begin
  if auth.uid() is null then raise exception 'signed_out'; end if;
  insert into private.profiles (id, username, recovery_hash)
  values (auth.uid(), name, case when recovery is null then null else encode(extensions.digest(recovery, 'sha256'), 'hex') end)
  on conflict (id) do update set username = excluded.username,
    recovery_hash = coalesce(excluded.recovery_hash, private.profiles.recovery_hash);
exception when unique_violation then
  raise exception 'name_taken';
end $function$;
revoke all on function public.claim_username(name text, recovery text) from public, anon, authenticated;
grant execute on function public.claim_username(name text, recovery text) to authenticated;

CREATE OR REPLACE FUNCTION public.create_invite()
 RETURNS text
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  owner_id uuid := private.me();
  value text := encode(extensions.gen_random_bytes(12), 'hex');
begin
  perform private.drop_removed_links();
  if exists (select 1 from private.links where owner = owner_id) then raise exception 'has_holder'; end if;
  delete from private.invites where owner = owner_id and expires_at <= now();
  if (select count(*) from private.invites where owner = owner_id) >= 10 then
    delete from private.invites where owner = owner_id;
  end if;
  insert into private.invites (token, owner) values (value, owner_id);
  return value;
end $function$;
revoke all on function public.create_invite() from public, anon, authenticated;
grant execute on function public.create_invite() to authenticated;

CREATE OR REPLACE FUNCTION public.friends()
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  perform private.drop_removed_links();
  return jsonb_build_object(
    'holder', (
      select jsonb_build_object('name', p.username, 'secret', l.secret,
        'removal_at', extract(epoch from l.removal_at)::bigint)
      from private.links l join private.profiles p on p.id = l.holder
      where l.owner = caller),
    'holding', coalesce((
      select jsonb_agg(jsonb_build_object(
        'id', p.id, 'name', p.username, 'secret', l.secret, 'status', p.status,
        'request', (
          select jsonb_build_object('id', r.id, 'apps', r.apps, 'everything', r.everything,
            'minutes', r.minutes, 'from', r.starts_at_minute, 'reason', r.reason)
          from private.requests r
          where r.owner = p.id and r.holder = caller and r.state = 'pending'
            and r.created_at > now() - interval '12 hours'
          order by r.created_at desc limit 1)
      ) order by p.username)
      from private.links l join private.profiles p on p.id = l.owner
      where l.holder = caller), '[]'::jsonb)
  );
end $function$;
revoke all on function public.friends() from public, anon, authenticated;
grant execute on function public.friends() to authenticated;

CREATE OR REPLACE FUNCTION public.peek_invite(invite text)
 RETURNS text
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
  found private.invites;
begin
  select * into found from private.invites where token = invite and expires_at > now();
  if found is null then raise exception 'bad_invite'; end if;
  if found.owner = caller then raise exception 'own_invite'; end if;
  return (select username from private.profiles where id = found.owner);
end $function$;
revoke all on function public.peek_invite(invite text) from public, anon, authenticated;
grant execute on function public.peek_invite(invite text) to authenticated;

CREATE OR REPLACE FUNCTION public.put_status(status jsonb)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  if octet_length(put_status.status::text) > 8000 then raise exception 'too_long'; end if;
  update private.profiles p set status = put_status.status, status_at = now() where p.id = caller;
end $function$;
revoke all on function public.put_status(status jsonb) from public, anon, authenticated;
grant execute on function public.put_status(status jsonb) to authenticated;

CREATE OR REPLACE FUNCTION public.recover_username(name text, recovery text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  me uuid := auth.uid();
  old private.profiles;
begin
  if me is null then raise exception 'signed_out'; end if;
  select * into old from private.profiles where username = name;
  if old.id is null or old.recovery_hash is null
     or old.recovery_hash <> encode(extensions.digest(recovery, 'sha256'), 'hex') then
    raise exception 'wrong_recovery';
  end if;
  if old.id = me then return; end if;
  delete from private.profiles where id = me;
  update private.profiles set id = me where id = old.id;
end $function$;
revoke all on function public.recover_username(name text, recovery text) from public, anon, authenticated;
grant execute on function public.recover_username(name text, recovery text) to authenticated;

CREATE OR REPLACE FUNCTION public.remove_holder(code text)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
  key text;
  step bigint := floor(extract(epoch from now()) / 600);
begin
  select secret into key from private.links where owner = caller;
  if key is null then return; end if;
  if code not in (private.code_at(key, step), private.code_at(key, step - 1)) then raise exception 'wrong_code'; end if;
  delete from private.links where owner = caller;
end $function$;
revoke all on function public.remove_holder(code text) from public, anon, authenticated;
grant execute on function public.remove_holder(code text) to authenticated;

CREATE OR REPLACE FUNCTION public.request_removal()
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  update private.links set removal_at = coalesce(removal_at, now() + interval '24 hours') where owner = caller;
end $function$;
revoke all on function public.request_removal() from public, anon, authenticated;
grant execute on function public.request_removal() to authenticated;

CREATE OR REPLACE FUNCTION public.request_state(request uuid)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  return (select jsonb_build_object('state', state, 'granted_minutes', granted_minutes)
    from private.requests where id = request and owner = caller);
end $function$;
revoke all on function public.request_state(request uuid) from public, anon, authenticated;
grant execute on function public.request_state(request uuid) to authenticated;

CREATE OR REPLACE FUNCTION public.send_request(apps jsonb, everything boolean, minutes integer, from_minute integer, reason text)
 RETURNS uuid
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
  keeper uuid;
  made uuid;
begin
  perform private.drop_removed_links();
  select holder into keeper from private.links where owner = caller;
  if keeper is null then raise exception 'no_holder'; end if;
  if jsonb_typeof(apps) <> 'array' or octet_length(apps::text) > 4000 then raise exception 'bad_apps'; end if;
  if (select count(*) from private.requests where owner = caller and created_at > now() - interval '1 hour') >= 30 then
    raise exception 'too_many';
  end if;
  update private.requests set state = 'replaced' where owner = caller and state = 'pending';
  insert into private.requests (owner, holder, apps, everything, minutes, starts_at_minute, reason)
  values (caller, keeper, apps, everything, minutes, from_minute, reason)
  returning id into made;
  return made;
end $function$;
revoke all on function public.send_request(apps jsonb, everything boolean, minutes integer, from_minute integer, reason text) from public, anon, authenticated;
grant execute on function public.send_request(apps jsonb, everything boolean, minutes integer, from_minute integer, reason text) to authenticated;

CREATE OR REPLACE FUNCTION public.stop_holding(owner_id uuid)
 RETURNS void
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare
  caller uuid := private.me();
begin
  delete from private.links where owner = owner_id and holder = caller;
end $function$;
revoke all on function public.stop_holding(owner_id uuid) from public, anon, authenticated;
grant execute on function public.stop_holding(owner_id uuid) to authenticated;
