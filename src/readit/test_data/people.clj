(ns readit.test-data.people
  "Made-up people."
  (:require [clojure.string :as str]
            [readit.test-data.chance :as chance])
  (:import (java.time Duration Instant)))

(def ^:private first-names
  "The first tenth of the people write everything, so these are seen the most."
  ["marta_bakes" "OldTownTom" "rye-and-shine" "nil_and_void" "kettle_on" "BusDriverBen"
   "paperclip77" "slow_sunday" "Ingrid-K" "two_left_feet" "crumb_detective" "fjord_fox"
   "NoodleArm" "quietcarriage" "tuesday_person" "lena_lisp" "wet_socks" "Dr_Dough"
   "umbrella_thief" "hazelnut42" "MapAndFilter" "third_coffee" "aunt_agnes" "gravel_road"
   "PixelPigeon" "night-shift-nora" "soup_season" "kofi_codes" "lost_in_parens"
   "SaltAndButter" "yuki_n" "plainflour" "the_goose" "Mossy_Rock" "samir-t" "biscuit_tin"
   "eleven_plants" "RainyBench" "oh_brioche" "left_lane_lou" "tiny_kitchen" "cello_carl"
   "MiddleSeat" "wobbly_table" "priya_reads" "foldLeft" "attic_radio" "moonmilk"
   "ask_me_later" "zigzag"])

(def ^:private first-words
  ["amber" "blue" "brave" "calm" "clever" "copper" "curious" "dusty" "early" "fuzzy"
   "gentle" "golden" "happy" "hidden" "icy" "jolly" "kind" "late" "little" "lucky"
   "mellow" "misty" "noisy" "odd" "patient" "plain" "polite" "proud" "quick" "quiet"
   "rusty" "salty" "shy" "silver" "sleepy" "sunny" "tall" "tidy" "wild" "windy"])

(def ^:private second-words
  ["anchor" "badger" "barn" "beetle" "button" "candle" "cloud" "crow" "falcon" "fern"
   "garden" "hedgehog" "heron" "island" "ladder" "lantern" "lemon" "maple" "meadow"
   "mitten" "otter" "owl" "pebble" "pepper" "pine" "piano" "pocket" "pumpkin" "river"
   "robin" "sailor" "sparrow" "spoon" "teapot" "thimble" "tractor" "turnip" "walnut"
   "whistle" "window"])

(defn- made-up-name [n]
  (let [path [:name n]
        word-1 (chance/pick first-words [path 1])
        word-2 (chance/pick second-words [path 2])]
    (case (chance/whole 4 path)
      0 (str word-1 "_" word-2)
      1 (str word-1 "-" word-2)
      2 (str word-1 word-2 (chance/whole 100 [path 3]))
      3 (str word-2 (chance/whole 10000 [path 3])))))

(defn- names
  "Never ends. Two names never differ only in capitals, because Readit sees those as
  the same name."
  []
  (let [taken (set (map str/lower-case first-names))]
    (concat first-names
            (distinct (remove taken (map made-up-name (range)))))))

(defn people
  "Everyone joined before the oldest post, up to two years earlier."
  [amount ^Instant now]
  (map-indexed (fn [n username]
                 {:username username
                  :created-at (.minus now (Duration/ofMinutes
                                           (+ (* 31 24 60)
                                              (chance/whole (* 700 24 60) [:joined n]))))})
               (take amount (names))))
