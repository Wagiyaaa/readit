create table votes (
  post_id bigint not null references posts on delete cascade,
  user_id bigint not null references users on delete cascade,
  -- 1 is up, -1 is down, 0 is a vote that was taken back
  direction smallint not null check (direction in (-1, 0, 1)),
  -- one vote per person and post
  primary key (post_id, user_id)
);
--;;
create index votes_user_id on votes (user_id);
