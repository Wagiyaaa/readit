# Deploying

Capistrano copies a built JAR to a server over SSH, switches to it, and checks
that the new version answers. For now the server is a local container that stands
in for an Azure VM. Capistrano runs in a container too, so there is no Ruby setup.

## Deploy

Once per clone, create the SSH keys and install the web page's tools. The keys
stay in `deploy/.keys`, outside Git:

```
deploy/make-keys
(cd web && npm ci)
```

Then, for each release:

```
clojure -T:build jar
docker compose run --rm cap local deploy
curl http://localhost:8080/health    # prints the running version
```

Build first: Capistrano ships whatever is in `target/`. A version ending in
`-dirty` was built with uncommitted changes.

## Go back to the previous release

```
docker compose run --rm cap local deploy:rollback
```

If the previous release had no search, posts saved while it ran are missing from
search once you deploy a newer one. Then make the index again:

```
docker compose exec server sh -c \
  'set -a; . /etc/readit.env; java -jar /srv/readit/current/readit.jar rebuild-search'
```

## Look around, and stop

```
docker compose exec server tail -n 50 /srv/readit/shared/readit.log
docker compose exec server cat /srv/readit/revisions.log
docker compose stop server
```

## How it works

Each release gets its own folder in `/srv/readit/releases`, and `current` is a
link to the live one. Deploying and rolling back both move the link and restart
the app. The last five releases are kept.

The app finds Postgres and Elasticsearch through `deploy/server/readit.env`. After
changing that file, run `docker compose up -d --build server`. The app starts, and
everything but search works, while Elasticsearch is down.

## Known limits

- The site is down for a second or two during each restart.
- A broken release stays live, and the site stays down, until someone rolls back.
- The container uses a small script to run the app. A real VM should use systemd,
  which also restarts the app if it crashes.
- Rolling back changes the code, not the database. The app applies new database
  changes when it starts, so each change must also work with the previous version.
- The local server shares its database with the app you run on your own machine.
