# Clojure primer

Type the examples into a REPL: a prompt that reads an expression, evaluates it
and prints the result. `;=>` marks the result you should see. Start it from the
repo root:

```
clj -A:dev
```

Then load the sample data (four posts, defined in `dev/primer.clj`):

```clojure
(require '[primer :refer [posts]])
```

`Ctrl+D` quits. If the prompt seems stuck, you probably have an unclosed `(`.

## 1. Maps and vectors

A call is a list with the function first: `(f x y)`, not `f(x, y)`. Operators
are ordinary functions too.

```clojure
(+ 1 2 3) ;=> 6
```

A **vector** `[...]` is an ordered collection. A **map** `{...}` pairs keys with
values. Keys are usually **keywords** such as `:title`. There are no classes
here: a post is just a map.

```clojure
(def post {:id 9 :title "Hello" :comments 2}) ; def names a value

(:title post)          ;=> "Hello"
(:flair post)          ;=> nil
(:flair post "none")   ;=> "none"
(count posts)          ;=> 4
(:author (first posts)) ;=> "ana"
```

A keyword works as a function that looks itself up in a map. A missing key gives
`nil`, Clojure's "nothing", unless you supply a default.

"Changing" a map returns a new map. The original stays as it was:

```clojure
(assoc post :title "Edited")  ;=> {:id 9 :title "Edited" :comments 2}
(update post :comments inc)   ;=> {:id 9 :title "Hello" :comments 3}
post                          ;=> {:id 9 :title "Hello" :comments 2}
```

`assoc` sets a value. `update` applies a function to the current value; `inc`
adds one.

**Exercise 1.** In one expression, get the title of the *second* post. Then
produce a copy of `post` with `:flair "Question"` added.

## 2. Pure functions

`defn` defines a function. The last expression is its return value; there is no
`return`.

```clojure
(defn busy? [post]
  (> (:comments post) 5))

(busy? (first posts)) ;=> true
(busy? post)          ;=> false
```

A `?` at the end of a name is a convention for "returns true or false".

`busy?` is **pure**: its result depends only on its arguments, and it changes
nothing else. That makes it easy to test, with no database or setup. Readit keeps
its ranking and permission rules pure for this reason.

`if` is an expression, so it returns a value. `let` names intermediate values:

```clojure
(defn comment-label [post]
  (let [n (:comments post)]
    (if (= n 1)
      "1 comment"
      (str n " comments"))))

(comment-label post) ;=> "2 comments"
```

**Exercise 2.** Write `(by? post author)`, which returns true when `author` wrote
the post. Try it on `(first posts)` with `"ana"` and with `"ben"`.

## 3. map, filter, reduce

These replace most loops. Each takes a function as its first argument.

```clojure
(map :title posts)
;=> ("Why parentheses?" "My sourdough" "REPL tips" "Rye or wheat?")

(map :id (filter busy? posts)) ;=> (1 3)
```

`map` transforms every item. `filter` keeps the items for which the function
returns true. `(fn [x] ...)` makes a function without naming it:

```clojure
(map (fn [p] (* 2 (:comments p))) posts) ;=> (24 6 14 0)
```

`reduce` boils a collection down to one value. It takes a function, a starting
value and a collection. The function receives the result so far and the next item:

```clojure
(reduce + 0 [12 3 7 0]) ;=> 22

(reduce (fn [total p] (+ total (:comments p))) 0 posts) ;=> 22
```

In the second call, `total` goes 0, 12, 15, 22, 22.

**Exercise 3.** Get the titles of all posts in the `"baking"` community. Then use
`reduce` to find the total comments on posts by `"ben"` (it should be 10).

## 4. Threading macros

Nested calls read inside out. `->>` lets you write them as steps, top to bottom,
passing each result in as the **last** argument of the next call:

```clojure
(reduce + 0 (map :comments (filter busy? posts))) ;=> 19

(->> posts
     (filter busy?)
     (map :comments)
     (reduce + 0)) ;=> 19
```

`->` does the same but passes the result as the **first** argument, which suits
functions that take a map first:

```clojure
(-> post
    (assoc :flair "Question")
    (update :comments inc)
    :comments) ;=> 3
```

Rule of thumb: `->>` for collections, `->` for a single map.

**Exercise 4.** Rewrite both parts of exercise 3 using `->>`.

## 5. Atoms

So far nothing has changed over time. When something must, an **atom** holds the
current value. `@` reads it, and `swap!` replaces it by applying a function to it:

```clojure
(def saved (atom #{})) ; #{} is an empty set: no duplicates

(swap! saved conj 1) ;=> #{1}
(swap! saved conj 1) ;=> #{1}
@saved               ;=> #{1}
```

`conj` adds an item to a collection. The `!` is a convention for "this changes
something". The function you give `swap!` should be pure, because Clojure may run
it again if another thread changed the atom first.

Readit will use atoms rarely: lasting data belongs in Postgres.

**Exercise 5.** Make an atom holding `post`, then use `swap!` with `update` to add
one to its `:comments`. Read it back with `@`.

## Final piece: the vote score

You write this one, and it goes into Readit. A vote looks like this:

```clojure
{:user "ana" :direction :up} ; or :down
```

Write `score`, which takes a collection of votes and returns the number of
upvotes minus the number of downvotes. No votes means 0. You can assume each
user appears at most once; the database will enforce that.

1. Create `src/readit/voting/score.clj`, starting with
   `(ns readit.voting.score)`, and define `score` there.
2. Create `test/readit/voting/score_test.clj`. This is the shape of a test file,
   shown with a different function:

   ```clojure
   (ns readit.example-test
     (:require [clojure.test :refer [deftest is testing]]))

   (deftest adding
     (testing "two positive numbers"
       (is (= 3 (+ 1 2)))))
   ```

   Yours is named `readit.voting.score-test` and also needs
   `[readit.voting.score :refer [score]]` inside `:require`. File names use `_`
   where namespaces use `-`.
3. Decide which cases matter and test them, including no votes at all.
4. Run the tests with `clojure -X:test`.

After editing `score.clj`, reload it in an open REPL with
`(require '[readit.voting.score :refer [score]] :reload)`.
