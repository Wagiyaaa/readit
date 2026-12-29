(ns readit.test-data.unusual
  "Posts that are hard to show, and one very long thread. There is one of each
  among every 300 posts."
  (:require [clojure.string :as str]
            [readit.test-data.about-askreadit :as askreadit]
            [readit.test-data.about-baking :as baking]))

(def round
  "After this many posts, the unusual ones come again."
  300)

(def ^:private title-of-300
  (let [title (str "I asked everyone in my family what they would save from a burning house, "
                   "and now I can't stop thinking about the answers, because my mother said the "
                   "photos, my father said the cat, my sister said her passport, my brother said "
                   "his other brother, and my grandmother, who is ninety-one, said she'd leave "
                   "it all, so what's yours?")]
    (str (subs title 0 297) "...")))

(def ^:private very-long-word (str "lets" (str/join (repeat 12 "GoOnAndOn")) "Forever"))

(def ^:private long-text
  (str "Last January I promised myself I'd bake something every Sunday for a year. I missed "
       "four Sundays: two for the flu, one for a wedding, and one because I forgot. These "
       "are my notes, more or less in the order I learned them. They're long. Sorry.\n\n"
       (str/join "\n\n" (map-indexed (fn [n point] (str (inc n) ". " point)) baking/points))
       "\n\nWhat I'd tell myself a year ago: start with one recipe and stay with it for a "
       "month. I jumped from one thing to the next until March, and I learned almost nothing "
       "until I stopped.\n\nAnd write down what you did. Not for the internet, just for you. "
       "My notes from the first weeks say things like \"bad\" and \"worse\", which wasn't "
       "much help later.\n\nThis year I'm doing soup."))

(def posts
  "By how many posts are newer, so that they show up early in the feed. :votes and
  :comments are amounts, where chance shouldn't decide."
  {2 {:community "baking"
      :comments 4
      :titles ["Rate my week: 🥐 🥖 🔥 😭 🥐 🎉"]
      :texts ["Monday 🥐, Tuesday 🥖, Wednesday 🔥 (sorry, neighbours 👩‍🚒), Thursday 😭, Friday 🥐 again, and today 🎉👨‍👩‍👧‍👦🇳🇴❤️"]
      :answers ["🔥/10" "👏👏👏" "The jump from 🔥 to 😭 says it all."]}
   5 {:community "askreadit"
      :comments 9
      :titles [title-of-300]
      :texts ["She did add that she'd take her good coat, if it was winter."]
      :answers ["The cat. The cat would leave me there, but still, the cat."
                "My grandmother's answer would be her handbag, and nobody would be allowed to ask what's in it."]}
   8 {:community "clojure"
      :comments 7
      :titles ["<b>Bold</b> & <script>alert(\"hello\")</script>: does your site show this as text?"]
      :texts ["I put this in every text box I build: <img src=x onerror=alert(1)> and <!-- a comment --> and &amp; and </p></div>.\n\nIf you can read all of that, everything is fine."]
      :answers ["<h1>I can read it</h1>"
                "Try '; drop table posts; -- as well."
                "<marquee>It works here</marquee>"]}
   12 {:community "clojure"
       :comments 5
       :titles [(str "Is " very-long-word " a good name for a function?")]
       :texts [(str "It does say what it does. The one that calls it is worse: "
                    (str/join (repeat 5 very-long-word)))]
       :answers [(str "I'd shorten it to " (subs very-long-word 0 100) ".")
                 "I've seen worse. I've written worse."]}
   16 {:community "baking"
       :comments 14
       :titles ["A year of baking every Sunday: everything I learned"]
       :texts [long-text]
       :answers ["Number 19 made me go and check mine. It was from before we moved here."
                 "I read all of it, with a slice of bread in my hand."
                 (str "I've done this for a few years, too, and here's my own list.\n\n"
                      (str/join "\n\n" (take 12 (reverse baking/points))))]}
   20 {:community "askreadit"
       :comments 11
       :titles ["How do you say \"bread\"? хлеб, ψωμί, パン, 빵, 面包, לחם, خبز, रोटी, ขนมปัง"]
       :texts ["Collecting words for my kitchen wall. The more alphabets, the better!\n\nمن فضلك اكتب الكلمة بلغتك.\nНапишите, пожалуйста, на своём языке.\n日本語でもどうぞ。"]
       :answers ["პური!"
                 "אצלנו פשוט אומרים לחם."
                 "Հաց. Four thousand years old, and still the best word I know."
                 "Việt Nam: bánh mì. Zażółć gęślą jaźń, just to test your font."]}
   24 {:community "baking"
       :comments 6
       :titles ["What's your comfort bake?"]
       :texts [""]
       :answers ["Cinnamon buns. The whole tray." "Anything with apples."]}
   30 {:community "askreadit"
       :titles ["What small habit made your life better?"]
       :texts ["Nothing big. No marathons, no getting up at five. I mean something so small that you almost forgot you do it.\n\nMine: I put a glass of water next to the bed. That's all. It's changed my mornings."]
       :answers askreadit/small-habits
       :points (into askreadit/small-habits askreadit/points)
       :story askreadit/story
       :votes 430
       :comments 600}})
