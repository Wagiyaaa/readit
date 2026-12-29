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
