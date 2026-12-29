# Readit

A learning project that copies how Reddit works, to practise system design.
**It isn't affiliated with Reddit.** The code is written with AI agents (Claude
Code); the design decisions are made by a person and recorded in
[docs/decisions](docs/decisions/README.md).

So far you can sign up, log in, write text posts, read the feed, vote, comment and
search. See the [plan](docs/plan.md).

## Run it

You need Docker, Java 21, the Clojure CLI and Node 24.

```
docker compose up -d --wait
(cd web && npm ci && npm run build)
clojure -M:run
```

Then open http://localhost:8080.

If scores ever stop matching the votes, or a post shows the wrong number of
comments, `clojure -M:run recount-scores` corrects them.

If search misses posts, `clojure -M:run rebuild-search` makes its index again from
Postgres. Search needs Elasticsearch; everything else works without it.

To try Readit on a full site, `clojure -M:run add-test-data` adds about 500 made-up
people, 300 posts and 3,000 comments. `clojure -M:run add-test-data 10` adds ten times
as much. It leaves what is already there alone, and works only once. Nobody can log in as a
made-up person, and there is no command to remove them.

To work on the web page, keep the app running and start `npm run dev` in `web/`.
It serves the page at http://localhost:5173 and updates it as you edit.

## Check it

```
bin/check                      # everything below, in one go
clojure -X:test                # backend tests
clojure -M:lint
clojure -M:fmt check
npm --prefix web run check     # lint, formatting and types
bin/e2e                        # browser tests
```

The backend and browser tests need Postgres and Elasticsearch
(`docker compose up -d --wait postgres elasticsearch`).

After changing the API, run `clojure -X:openapi`, then `npm run api-types` in
`web/`.

## Find your way around

- `src/readit/`: the backend. Each module, such as `identity`, has one public file.
- `web/src/`: the web page, in React and TypeScript.
- `docs/openapi.json`: the API, generated from `src/readit/api/`.
- `docs/deploy.md`: how to deploy.
