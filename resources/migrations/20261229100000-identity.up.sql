create table users (
  id bigint generated always as identity primary key,
  username text not null,
  password_hash text not null,
  created_at timestamptz not null default now()
);
--;;
-- Ana and ana are the same name
create unique index users_username on users (lower(username));
--;;
create table sessions (
  token_hash bytea primary key,
  user_id bigint not null references users on delete cascade,
  expires_at timestamptz not null
);
--;;
create index sessions_user_id on sessions (user_id);
