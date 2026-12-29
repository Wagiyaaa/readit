-- Work to do after a change is saved. A finished row is deleted. See decision 0002.
create table outbox (
  id bigint generated always as identity primary key,
  -- what happened, such as post-saved, and the id of what it happened to
  topic text not null,
  subject_id bigint not null,
  tries integer not null default 0,
  due_at timestamptz not null default now()
);
--;;
create index outbox_due on outbox (topic, due_at, id);
