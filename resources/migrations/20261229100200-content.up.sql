create table posts (
  id bigint generated always as identity primary key,
  community_id bigint not null references communities,
  author_id bigint not null references users,
  title text not null,
  body text not null,
  created_at timestamptz not null default now(),
  score integer not null default 0,
  -- 10 times the points make up for one day of age. See decision 0006.
  hot_rank double precision not null generated always as (
    sign(score) * log(greatest(abs(score), 1)::double precision)
    + extract(epoch from created_at at time zone 'UTC')::double precision / 86400
  ) stored
);
--;;
create index posts_hot on posts (hot_rank desc, id desc);
--;;
create index posts_new on posts (created_at desc, id desc);
