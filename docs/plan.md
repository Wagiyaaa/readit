# Plan: Readit, a close Reddit clone in Clojure, on the pictured stack, at no cost

**Changed on 2026-12-29:** Readit is now a system design project. You make the design decisions, Claude writes the code, and Clojure practice moves out of this repo. See "How we work".

**Changed later that day:** the MVP got smaller, and checking now depends on the risk, so it is finished sooner.

**Changed earlier:** the job post says the core app is Clojure, so the backend is now Clojure, not Rails. Capistrano stays, purely as the deploy tool. Your answers are included: close to Reddit, public GitHub repo, local demo first.

## Scope
- **Match Reddit closely:** communities, text/image/link posts, nested collapsible comments, up/down votes, karma, hot/new/top/controversial sorting, search, saved posts, flair, inbox with reply emails, moderator queue and roles.
- **Look as close to Reddit as possible:** the same layout, spacing and colors, in light and dark mode. The logo, icons, artwork and font are our own or free ones, because Reddit's belong to Reddit. The name Readit is very close to Reddit, so the README and footer say it is an unaffiliated learning project. The name lives in one config value, so it is easy to change.
- **Out:** chat, ads, awards, recommendations, mobile apps, microservices.

## Stack
- **Backend: Clojure** with Ring + Reitit (HTTP), Malli (validation, and generates the OpenAPI spec), next.jdbc + HoneySQL (visible SQL, no ORM), Integrant (startup and wiring), Migratus (migrations).
- **Used as pictured:** Postgres, Elasticsearch (one small local node), React SPA, Bootstrap (custom Sass theme), Playwright, GitHub Actions (free on public repos).
- **Frontend in TypeScript.** The post doesn't say whether their React code is ClojureScript; TypeScript keeps one new language at a time.
- **Azure Blob → Azurite,** Microsoft's local emulator, through the Azure Java SDK, so real Azure should need mainly configuration changes.
- **Azure VM → a local Linux container with SSH.** Capistrano ships the built JAR, health-checks it and can roll back. CI rehearses the same deploy inside its own runner.
- **SendGrid → Mailpit** behind a mail adapter. **Datadog → OpenTelemetry + Grafana. Zoho → GitHub Issues.**

## Architecture choices to demonstrate
- **Functional core, thin edges:** ranking, permissions and comment trees are pure functions on plain data. Database, HTTP, email and storage stay at the edges.
- **Modular monolith:** identity, communities, content, voting, search, notifications. CI fails if one reaches into another's internals.
- **Postgres is the source of truth.** An outbox table, written in the same transaction, feeds Elasticsearch and email through retryable, idempotent workers that claim rows with `SKIP LOCKED`. Search can go down without breaking posting, and the index can be rebuilt.
- **Votes:** one row per user and target by database constraint, safe under concurrent requests. **Feeds:** stored hot rank and cursor pagination. **Comments:** an outline of the thread, then the text of the ones shown (0010).
- **No Redis or Kafka** until a measurement justifies it.

## How we work
For each feature:
1. Claude brings the problem, two or three options, and what each one costs.
2. You choose. The choice and its reasons go in `docs/decisions/`.
3. Claude writes a checklist of what "done" means, then agents build and test it. See [definition of done](definition-of-done.md).
4. A reviewer who wrote none of the code tries to break it.
5. Claude opens a PR with a short walkthrough of how data moves through the system, and merges it once the definition of done is met.

You decide on designs, on anything that can't be undone, on anything that costs money, and on how Readit looks.

## How the agents work
- **Claude Code agent teams:** agents message each other and share a task list. The feature is experimental, so GitHub Issues and repo docs hold the lasting record.
- **One lead plus three teammates:** backend/data, frontend, and platform/search/tests. A fresh reviewer who wrote none of the code checks each PR.
- **Contract first:** the API spec and schema are agreed before parallel work. Each agent owns its folders, worktree, test database and index prefix; only the lead merges contract changes.
- **Chat is for questions, files are for decisions.** An agreement between agents counts only once it is in the API contract or a decision record.
- **At most two builders at a time,** because the laptop has little free memory. Each works in its own copy of the repo, with its own test databases and port.
- **Cost:** teams use far more of your Claude allowance than one session. We go parallel only from phase 2, and drop to one agent if limits bite.

## Phases, each ending in something that runs
0. **Clojure primer, alongside foundations:** short REPL exercises using Readit data: maps and vectors, pure functions, `map`/`filter`/`reduce`, threading macros, then atoms. You finished by writing the vote-score function and its tests.
   **Foundations:** repo in WSL2, Docker Compose, CI, decision records, API contract, quick proofs of Azurite uploads and a Capistrano JAR deploy.
1. **One thin slice, one agent:** sign up → post → see it in a feed, tested and deployed. This sets the Clojure patterns everyone copies.
2. **The first full version (MVP),** in this order:
   - voting (done)
   - comments and search, built in parallel
   - test data, so the site looks and behaves as if people use it
   - the home feed redesigned to look like Reddit, using the Impeccable design skill with Reddit as the only reference; you approve the look before it goes further
   - the approved look on the other screens: posts and comments, search, login and sign-up, creating a post
   - community pages, joining, and member counts, built in the new look
3. **After the MVP:** inbox and email, moderation (with community rules and pinned posts), flair and saved posts, image uploads, dashboards.
4. **Prove it, also after the MVP:** seed about 1M votes, load test, analyze results with a Clojure data library, fix the slowest queries, stop Elasticsearch mid-use, roll back a release.
5. **Later, if you want it:** a public URL.

## What keeps it from being AI slop
- A PR merges only with passing tests, clean lint (clj-kondo, cljfmt), a review, and a reason for each new dependency.
- Pure logic gets property-based tests, such as "votes in any order give the same score". Playwright covers the main user journeys.
- Short decision records state the rejected option and its cost. The README shows measured before/after numbers and known limits.

## Making it count for this job
- **You must be able to explain it.** Each phase ends with a walkthrough, and you explain one important piece of its code back: hot ranking (1), comment tree (2), a permission rule (3).
- **Clojure practice happens separately,** in its own repo. The job's core app is Clojure, so design knowledge alone isn't enough.
- **Code stays beginner-readable:** small functions, plain maps, no custom macros, and a `docs/clojure-notes.md` explaining each new idea where Readit first uses it.
- **The post also asks for debugging, documentation and support.** We keep a runbook and write up two or three real bugs: symptom, cause, fix.
- The README says plainly that AI agents helped build it, and how you directed them.

## Laptop limits and setup
- 15 GB RAM and 45 GB free disk: cap Docker near 6 GB, share one set of services, and start Grafana only when needed.
- To install in WSL2: a JDK, the Clojure CLI, Node, Ruby (for Capistrano only), Claude Code and the GitHub CLI. You sign in to GitHub yourself.

## Next step
Voting is done. Comments and search come next, then test data.
