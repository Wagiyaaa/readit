create table comments (
  id bigint generated always as identity primary key,
  post_id bigint not null references posts on delete cascade,
  -- null at the top level. A comment is always newer than the one it answers
  parent_id bigint check (parent_id < id),
  author_id bigint not null references users,
  -- null once deleted
  body text,
  created_at timestamptz not null default now(),
  upvotes integer not null default 0 check (upvotes >= 0),
  downvotes integer not null default 0 check (downvotes >= 0),
  -- also finds a post's comments
  unique (post_id, id),
  -- a reply is on the same post as its parent
  foreign key (post_id, parent_id) references comments (post_id, id) on delete cascade
);
--;;
create index comments_parent_id on comments (post_id, parent_id);
--;;
create table comment_votes (
  comment_id bigint not null references comments on delete cascade,
  user_id bigint not null references users on delete cascade,
  -- 1 is up, -1 is down, 0 is a vote that was taken back
  direction smallint not null check (direction in (-1, 0, 1)),
  -- one vote per person and comment
  primary key (comment_id, user_id)
);
--;;
create index comment_votes_user_id on comment_votes (user_id);
--;;
alter table posts add column comment_count integer not null default 0;
