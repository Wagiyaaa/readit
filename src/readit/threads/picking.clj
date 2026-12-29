(ns readit.threads.picking
  "Chooses which comments of a thread to show. See decision 0010."
  (:require [readit.threads.ranking :as ranking]))

(def max-shown 200)
(def max-levels 10)

(defn- pick-best
  "Again and again takes the best comment that is waiting, then lets its replies
  wait too. `waiting` holds [rank level comment] and keeps itself in order."
  [first-waiting replies]
  (loop [waiting (into (sorted-set-by #(compare (first %1) (first %2))) first-waiting)
         picked []]
    (if (or (empty? waiting) (= max-shown (count picked)))
      picked
      (let [[_ level comment :as best] (first waiting)
            next-level (inc level)
            now-waiting (when (<= next-level max-levels)
                          (for [reply (replies (:id comment))]
                            [(:rank reply) next-level reply]))]
        (recur (into (disj waiting best) now-waiting)
               (conj picked comment))))))

(defn- thread-sizes
  "A map from each comment's id to 1 plus all the replies below it. Replies have
  higher ids than their parents, so going down from the highest id, every comment is
  complete before we add it to its parent."
  [outline]
  (reduce (fn [sizes {:keys [id parent-id]}]
            (let [size (inc (get sizes id 0))]
              (cond-> (assoc sizes id size)
                parent-id (update parent-id (fnil + 0) size))))
          {}
          (sort-by :id > outline)))

(defn- in-reading-order
  "Each comment directly before its replies."
  [picked-replies parent-id]
  (mapcat (fn [{:keys [id] :as comment}]
            (cons comment (in-reading-order picked-replies id)))
          (picked-replies parent-id)))

(defn pick
  "`outline` is a whole thread. Returns the :ids to show, how many replies are hidden
  below each of them (:hidden-replies, by id), and how many others are :hidden.
  `parent` is nil for the top level."
  [outline {:keys [sort parent skip]}]
  (let [ranked (map #(assoc % :rank (ranking/rank sort %)) outline)
        replies (group-by :parent-id ranked)
        asked-for (drop skip (sort-by :rank (replies parent)))
        picked (pick-best (map (fn [comment] [(:rank comment) 1 comment]) asked-for)
                          replies)
        picked? (set (map :id picked))
        sizes (thread-sizes outline)
        ;; Nothing below a hidden comment is shown, so all of it is hidden
        hidden-among (fn [comments]
                       (transduce (comp (map :id) (remove picked?) (map sizes)) + comments))
        ids (map :id (in-reading-order (group-by :parent-id picked) parent))]
    {:ids ids
     :hidden-replies (into {} (map (juxt identity #(hidden-among (replies %)))) ids)
     :hidden (hidden-among asked-for)}))
