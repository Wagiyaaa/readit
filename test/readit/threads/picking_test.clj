(ns readit.threads.picking-test
  "Checks the rules of decision 0010 on many made-up threads. See the notes on
  property-based tests in docs/clojure-notes.md."
  (:require [clojure.test :refer [deftest is]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]
            [readit.threads.picking :as picking]
            [readit.threads.ranking :as ranking]))

;; Making up threads

(defn- build-thread
  "Each choice makes one comment: at the top, below the previous comment (which
  makes threads deep), or below any earlier one."
  [choices]
  (vec (map-indexed
        (fn [n [place earlier upvotes downvotes]]
          {:id (inc n)
           :parent-id (when (pos? n)
                        (case place
                          :top nil
                          :previous n
                          :any (inc (mod earlier n))))
           :upvotes upvotes
           :downvotes downvotes})
        choices)))

(def choice
  (gen/tuple (gen/frequency [[1 (gen/return :top)]
                             [6 (gen/return :previous)]
                             [3 (gen/return :any)]])
             (gen/choose 0 1000)
             ;; Few different votes, so there are many ties
             (gen/choose 0 3)
             (gen/choose 0 3)))

(def request
  "A thread, and a question about it. About half the threads are over 200 long."
  (gen/let [thread (gen/fmap build-thread
                             (gen/bind (gen/choose 1 400) #(gen/vector choice %)))
            outline (gen/shuffle thread)
            sort (gen/elements ["best" "top" "new"])
            parent (gen/one-of [(gen/return nil) (gen/elements (map :id thread))])
            skip (gen/frequency [[1 (gen/return 0)] [1 (gen/choose 0 5)]])]
    {:outline outline :options {:sort sort :parent parent :skip skip}}))

;; The rules, written in a slower and simpler way than the code

(defn- expected-replies
  "In order, and for the parent asked about, without the skipped ones."
  [{:keys [outline options]} parent-id]
  (let [ids (->> outline
                 (filter #(= parent-id (:parent-id %)))
                 (sort-by #(ranking/rank (:sort options) %))
                 (map :id))]
    (if (= parent-id (:parent options))
      (drop (:skip options) ids)
      ids)))

(defn- parent-ids [outline]
  (into {} (map (juxt :id :parent-id)) outline))

(defn- path-up
  "The comment, its parent, and so on up to the one directly below `parent`. Nil if
  it isn't below `parent`."
  [parent-of parent id]
  (let [path (take-while #(and % (not= parent %)) (iterate parent-of id))]
    (when (and (seq path) (= parent (parent-of (last path))))
      path)))

(defn- asked-for
  "A map from the id of each comment asked for to its path up."
  [{:keys [outline options] :as request}]
  (let [parent-of (parent-ids outline)
        first-level (set (expected-replies request (:parent options)))]
    (into {} (for [{:keys [id]} outline
                   :let [path (path-up parent-of (:parent options) id)]
                   :when (first-level (last path))]
               [id path]))))

(defn- expected-picks
  "Looks through everything again for each comment it takes."
  [{:keys [outline options]} paths]
  (let [ranks (into {} (map (juxt :id #(ranking/rank (:sort options) %))) outline)
        allowed (filter #(<= (count (paths %)) 10) (keys paths))]
    (loop [picked #{}]
      (let [waiting (filter #(and (not (picked %)) (every? picked (rest (paths %))))
                            allowed)]
        (if (or (empty? waiting) (= 200 (count picked)))
          picked
          (recur (conj picked (first (sort-by ranks waiting)))))))))

(defn- right-after?
  "Can `id` come right after `before`? Only if its parent is `before`, or one that
  `before` is below."
  [paths before id]
  (let [parent (second (paths id))]
    (or (nil? parent) (some #{parent} (paths before)))))

(defspec picking-follows-the-rules 200
  (prop/for-all [request request]
                (let [{:keys [outline options]} request
                      {:keys [ids]} (picking/pick outline options)
                      paths (asked-for request)
                      shown-replies (group-by (parent-ids outline) ids)]
                  (and (<= (count ids) 200)
                       (= (count ids) (count (set ids)))
                       (every? #(<= 1 (count (paths %)) 10) ids)
                       (every? true? (map #(boolean (right-after? paths %1 %2)) (cons nil ids) ids))
           ;; Below each comment, the first replies are shown, in order
                       (every? #(= (get shown-replies % [])
                                   (take (count (shown-replies %)) (expected-replies request %)))
                               (cons (:parent options) ids))
                       (= (set ids) (expected-picks request paths))))))

(defspec nothing-is-lost-from-the-counts 200
  (prop/for-all [request request]
                (let [{:keys [outline options]} request
                      {:keys [ids hidden hidden-replies]} (picking/pick outline options)
                      paths (asked-for request)
          ;; Where each hidden comment is counted: at the closest one shown above it
                      counted-at (->> (vals (apply dissoc paths ids))
                                      (map #(some (set ids) %))
                                      frequencies)]
                  (and (= (count paths) (+ (count ids) hidden (reduce + (vals hidden-replies))))
                       (= hidden (get counted-at nil 0))
                       (= hidden-replies (into {} (for [id ids] [id (get counted-at id 0)])))))))

(defn follow-everything
  "Asks for the first answer and then for everything hidden, as the page does.
  `ask` takes a parent and a skip. Returns the ids in the order they came. Gives up
  after 2,000 questions, because wrong counts could keep it asking forever."
  [ask]
  (loop [questions [[nil 0]]
         asked 0
         seen []]
    (if (or (empty? questions) (= 2000 asked))
      seen
      (let [[parent skip] (first questions)
            {:keys [comments hidden]} (ask parent skip)
            direct-replies (frequencies (map :parent-id comments))
            below-shown (for [{:keys [id hidden-replies]} comments
                              :when (pos? hidden-replies)]
                          [id (get direct-replies id 0)])
            the-rest (when (pos? hidden)
                       [[parent (+ skip (get direct-replies parent 0))]])]
        (recur (vec (concat (rest questions) below-shown the-rest))
               (inc asked)
               (into seen (map :id) comments))))))

(defspec following-everything-finds-each-comment-once 100
  (prop/for-all [request request]
                (let [{:keys [outline options]} request
                      parent-of (parent-ids outline)
                      ask (fn [parent skip]
                            (let [{:keys [ids hidden hidden-replies]}
                                  (picking/pick outline (assoc options :parent parent :skip skip))]
                              {:hidden hidden
                               :comments (for [id ids]
                                           {:id id
                                            :parent-id (parent-of id)
                                            :hidden-replies (hidden-replies id)})}))]
                  (= (sort (map :id outline)) (sort (follow-everything ask))))))

(deftest a-very-deep-thread
  (let [outline (build-thread (repeat 20000 [:previous 0 0 0]))
        {:keys [ids hidden hidden-replies]}
        (picking/pick outline {:sort "best" :parent nil :skip 0})]
    (is (= (range 1 11) ids))
    (is (= 0 hidden))
    (is (= 19990 (hidden-replies 10)))))
