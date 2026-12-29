# Clojure notes

New ideas, explained where Readit first uses them. Start with the
[primer](primer.md).

## Schemas are data (`src/readit/api/schemas.clj`)

A Malli schema is a plain vector that describes other data:

```clojure
(def User
  [:map
   [:id [:int {:min 1}]]
   [:username :string]])

(malli.core/validate User {:id 1 :username "ana"}) ;=> true
(malli.core/validate User {:id 0 :username "ana"}) ;=> false
```

A map inside a schema, such as `{:min 1}` or `{:optional true}`, holds options.

## `#'` refers to the var, not its value (`src/readit/api/schemas.clj`)

`def` creates a **var**: a name that points to a value. `Post` gives you the
value, and `#'Post` gives you the var itself. Malli takes the schema's name from
the var, so the API description says "a list of `Post`" instead of repeating
every field.

## Routes are data (`src/readit/api/routes.clj`)

Each route is a vector: a path, then a map from HTTP method to details. Reitit
uses the same data to match requests, check them against the schemas and generate
`docs/openapi.json`.

## Passing in what a function needs (`src/readit/api/routes.clj`)

`routes` receives its handlers as an argument instead of loading them itself:

```clojure
(routes {:create-user create-user, :log-in log-in}) ; and so on
```

A map can be called like a function, so `(handlers :create-user)` looks up that
key. The spec generator passes a function instead, and the same code works.

## SQL as data (`src/readit/communities.clj`)

HoneySQL turns a map into SQL, with values kept separate from the query text, so
user input can't change what the query does:

```clojure
{:select [:id :name] :from [:communities] :where [:= :id 1]}
;; becomes ["SELECT id, name FROM communities WHERE id = ?" 1]
```

## Middleware (`src/readit/web/session.clj`)

Middleware is a function that takes a handler and returns a new handler that does
something extra. `needs-login` answers 401 itself, or passes the request on:

```clojure
(defn needs-login [handler]
  (fn [request]
    (if (:user request)
      (handler request)
      responses/not-logged-in)))
```

`src/readit/web/app.clj` lists the middleware every request passes through.

## Starting the parts in order (`src/readit/main.clj`)

The app needs the database, and the server needs the app. `config` describes this
as data, and Integrant starts the parts in that order and stops them in reverse.

## Trying again with `loop` and `recur` (`src/readit/search/worker.clj`)

`loop` gives names their first values. `recur` goes back to the `loop` with new
ones. The search worker is a loop that ends when `stop` has a value:

```clojure
(loop [failures 0]
  (when-not (realized? stop)
    (if (work!)
      (recur 0)
      (recur (inc failures)))))
```

## A promise is a value that comes later (`src/readit/search/worker.clj`)

`(promise)` makes an empty box, `deliver` fills it once, and `deref` waits for it.
`deref` can also give up after some milliseconds. That makes a pause that ends early
when someone asks the worker to stop:

```clojure
(def stop (promise))
(deref stop 5000 nil) ; waits 5 seconds, or until (deliver stop true)
```

`(realized? stop)` looks into the box without waiting.

## Calling Java (`src/readit/search/elastic.clj`)

`(.sendAsync client request handler)` calls the method `sendAsync` on `client`, and
`(HttpRequest/newBuilder)` calls a static method. A **type hint**, such as
`^HttpClient`, tells Clojure the class. Usually it only makes the call faster. Here
Java refuses the call without it, because the client's real class is private.

## `some` stops at the first match (`src/readit/search/worker.clj`)

`(some f items)` calls `f` on one item at a time and stops when `f` returns
something true. The worker uses that to leave the rest of a batch alone as soon as
Elasticsearch fails:

```clojure
(some #(= :fault (handle-row! %)) rows)
```
