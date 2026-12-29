# Readit

A Reddit-like learning project. Clojure backend, React and TypeScript page.

**Read first:** `docs/definition-of-done.md`. Then `docs/decisions/README.md` for
the decisions that affect your task.

## Commands
- `bin/check` runs every check. Work isn't done until it passes.
- Each copy of the repo has its own test databases and port, worked out from its
  path. Don't set them by hand.
- `clojure -X:openapi`, then `npm --prefix web run api-types`, after changing
  `src/readit/api/`.
- See `README.md` to run the app.

## Rules
- A module, such as `identity`, uses another only through its public namespace,
  and never names another module's tables in SQL.
- Code stays readable for a Clojure beginner: small functions, plain maps, no
  custom macros. Explain new ideas in `docs/clojure-notes.md`.
- Text on screen and in docs is short and plain.
- Every new dependency needs a reason in the PR.
- Work on a branch. Never push to `main`, and never commit `deploy/.keys`.
- Don't stop programs you didn't start. Port 8080 may be the owner's own copy.
