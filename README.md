# Readit

A learning project that copies how Reddit works, to practise system design.
**It isn't affiliated with Reddit.** The code is written with AI agents (Claude
Code); the design decisions are made by a person and recorded in
[docs/decisions](docs/decisions/README.md).

So far you can sign up, log in, write text posts and read the feed. Votes and
comments come next. See the [plan](docs/plan.md).

## Run it

You need Docker, Java 21, the Clojure CLI and Node 24.

```
docker compose up -d --wait
(cd web && npm ci && npm run build)
clojure -M:run
```

Then open http://localhost:8080.

If scores ever stop matching the votes, `clojure -M:run recount-scores` corrects
them.

To work on the web page, keep the app running and start `npm run dev` in `web/`.
It serves the page at http://localhost:5173 and updates it as you edit.

## Check it

```
bin/check                      # everything below, in one go
clojure -X:test                # backend tests; need Postgres
clojure -M:lint
clojure -M:fmt check
cd web
npm run check                  # lint, formatting and types
PLAYWRIGHT_BROWSERS_PATH=0 npx playwright install --only-shell chromium   # once
npm run build && PLAYWRIGHT_BROWSERS_PATH=0 npm run e2e                   # browser tests
```

After changing the API, run `clojure -X:openapi`, then `npm run api-types` in
`web/`.

## Find your way around

- `src/readit/`: the backend. Each module, such as `identity`, has one public file.
- `web/src/`: the web page, in React and TypeScript.
- `docs/openapi.json`: the API, generated from `src/readit/api/`.
- `docs/deploy.md`: how to deploy.
