create table communities (
  id bigint generated always as identity primary key,
  name text not null
);
--;;
create unique index communities_name on communities (lower(name));
--;;
insert into communities (name) values ('clojure'), ('baking'), ('askreadit');
