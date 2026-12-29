(ns readit.test-data.about-baking
  "What made-up people write about baking. See `readit.test-data.texts` for how
  this is used.")

(def words
  {:bread ["sourdough" "rye bread" "focaccia" "brioche" "ciabatta" "milk bread"
           "challah" "soda bread" "wholemeal bread"]
   :flour ["strong white flour" "wholemeal flour" "rye flour" "spelt flour" "plain flour"]
   :cake ["lemon drizzle cake" "carrot cake" "chocolate cake" "banana bread" "apple cake"
          "honey cake" "plum cake"]
   :person ["my sister" "my neighbour" "my dad" "a colleague" "my flatmate" "my aunt"]
   :hours ["4" "6" "9" "12" "20"]
   :grams ["350" "450" "500" "750" "900"]
   :day ["Saturday" "Sunday" "Friday" "Wednesday"]})

(def topics
  [{:titles ["My {bread} is dense every single time"
             "Dense {bread} again. What am I doing wrong?"
             "Fourth brick in a row"]
    :texts ["I follow the recipe to the gram: {grams} g of {flour}, a {hours} hour rise, a hot oven. It tastes fine, but it could hold a door open. The dough never really doubles. Is my kitchen too cold, or is my yeast dead?"
            "It looks great going into the oven and then just sits there."]
    :answers ["Your dough is telling you it needs more time. Ignore the clock and wait until it has clearly grown."
              "Put a pinch of the yeast in warm water with some sugar. No foam after ten minutes means it's dead."
              "How warm is your kitchen? Mine is 17 degrees in winter and everything takes twice as long."]}
   {:titles ["Finally got an open crumb!"
             "Two years of practice and I finally have holes in my {bread}"
             "It worked. It actually worked."]
    :texts ["The only thing I changed was handling the dough less. That's it. Two years of buying gadgets, and the answer was to leave it alone."
            "75% water, three gentle folds, and a night in the fridge. I cut it far too early because I couldn't wait, and I regret nothing."]
    :answers ["That's a beautiful feeling. Now try to do it twice in a row."
              "Leaving it alone is the hardest skill in baking."]}
   {:titles ["Do I really need a stand mixer?"
             "Stand mixer or strong arms?"
             "Talk me out of buying a mixer"]
    :texts ["I bake about once a week, mostly {bread}. My kitchen is tiny, so anything that lives on the counter has to earn its place."
            ""]
    :answers ["Once a week? No. Learn to fold wet dough and spend the money on good flour."
              "I said no for ten years, then my wrists said yes."
              "Buy one second-hand. They last for decades."]}
   {:titles ["How do you keep a starter alive when you travel?"
             "Going away for three weeks. Will my starter survive?"
             "Starter babysitting tips?"]
    :texts ["I leave on {day}. It's six years old and I'm more worried about it than about my plants."
            "Fridge, freezer, or hand it to {person} with a page of instructions?"]
    :answers ["Fridge. Mine survived two months. Pour off the dark liquid, feed it twice, done."
              "Dry some on baking paper and keep the flakes in a jar. It's a backup that needs nothing."]}
   {:titles ["What do you do with discarded starter?"
             "Best use for starter discard that isn't pancakes"
             "I refuse to throw away any more starter"]
    :texts ["" "I've made crackers, pancakes and one very strange cake. Looking for ideas that don't need another {grams} g of flour."]
    :answers ["Crackers. Spread it thin, add seeds and salt, bake until crisp."
              "Keep less of it! I keep 20 grams and have nothing to discard."]}
   {:titles ["Butter keeps leaking out of my croissants"
             "Croissants: where did all the butter go?"
             "A puddle of butter with some pastry in it"]
    :texts ["Twenty-seven layers in theory. In practice, a tray of fried bread.\n\nI chill the dough for an hour between folds, and I shape them on a cold counter. They look fine until about five minutes into baking, and then the butter runs out and they fry in it. They were delicious, to be clear. But they weren't croissants."
            "Is it the proofing? I leave them somewhere warm for two hours."]
    :answers ["Somewhere warm is the problem. If it's warmer than 26 degrees, the butter melts before you bake."
              "Fried croissant still sounds like a good morning."
              "Proof them longer but cooler. They should wobble when you shake the tray."]}
   {:titles ["{person} asked for a wedding cake. Help"
             "I agreed to bake a wedding cake and now I can't sleep"
             "Cake for 80 people, one small oven"]
    :texts ["I've baked maybe fifteen cakes in my life. The wedding is in seven weeks. They want three layers, no fondant, and \"something with lemon\".\n\nMy plan so far:\n- a practice cake every weekend\n- bake the layers early and freeze them\n- put it together at the venue\n\nWhat am I forgetting?"
            "Everyone keeps telling me to relax. Nobody telling me to relax has moved a cake by car."]
    :answers ["Dowels. You're forgetting dowels. Without them the bottom layer gives up."
              "Freeze the layers flat and well wrapped. They're easier to handle frozen, too."
              "Bake one big display cake and cut a plain tray cake in the kitchen. Nobody will know."]}
   {:titles ["Is it worth milling your own flour?"
             "Anyone here mill their own grain?"
             "Home milling: hobby or obsession?"]
    :texts ["I tried bread from freshly milled grain at a market and I haven't stopped thinking about it."
            "The small mills are expensive and apparently very loud. Tell me it's not worth it."]
    :answers ["The smell alone is worth it. The noise is not."
              "Fresh flour soaks up more water. Expect a few odd loaves at first."]}
   {:titles ["Your most reliable {cake}?"
             "Looking for a {cake} that never fails"
             "One {cake} recipe for the rest of your life. Which?"]
    :texts ["" "Nothing fancy. I need something I can make half asleep on a {day} and take to work."]
    :answers ["Oil instead of butter. It stays soft for days."
              "Equal weights of eggs, butter, sugar and flour. My grandmother never used anything else."]}
   {:titles ["Oven temperature: how wrong is yours?"
             "PSA: check your oven with a thermometer"
             "My oven has been lying to me for years"]
    :texts ["I bought a cheap oven thermometer. Set to 220, it reads 190. That explains about four years of pale bread."
            "It also takes 25 minutes to heat up, not the 10 it claims when it beeps."]
    :answers ["Mine is 15 degrees too hot at the back. I've learned to turn everything halfway."
              "The beep means \"I've started thinking about it\"."]}
   {:titles ["Cups or grams?" "Why do recipes still use cups?" "I'm done with cups"]
    :texts ["I weighed a cup of flour five times and got anything from 118 to 156 grams. How does anyone bake like this?" ""]
    :answers ["Grams. One bowl, one scale, nothing to wash."
              "Cups are fine if you always scoop the same way. I never scoop the same way."]}
   {:titles ["First loaf ever. Be gentle"
             "I made bread! It looks like a shoe, but I made bread"
             "Complete beginner, very proud"]
    :texts ["It's lopsided, it's a bit burnt underneath, and my family ate all of it in ten minutes."
            "Flour, water, salt, yeast. How is it possible that this comes out of that?"]
    :answers ["Welcome! A shoe that gets eaten in ten minutes is a good loaf."
              "Write down what you did. You'll want to laugh at it in a year."]}
   {:titles ["How do you slice bread without crushing it?"
             "My bread is perfect until I cut it"
             "Bread knife advice"]
    :texts ["The crust wins every time." "Do I need a better knife, or more patience? I usually wait about twenty minutes after baking."]
    :answers ["More patience. Wait until it's completely cool, at least two hours."
              "Turn it on its side and cut through the bottom crust."]}
   {:titles ["Rye is a different animal"
             "Can someone explain rye flour to me?"
             "My rye dough is cement"]
    :texts ["I treated it like wheat, which was clearly a mistake. It stuck to the bowl, the spoon, my hands and somehow the light switch."
            "I want the dark, dense kind that keeps for a week. Everything I find online is wheat bread wearing a costume."]
    :answers ["Don't knead it. Stir it, put it in a tin, smooth the top with wet hands."
              "Real rye needs sourdough. The acid stops it from turning gummy."
              "Wait a full day before you cut it. I know. Wait anyway."]}
   {:titles ["Bake sale on {day}: what sells?"
             "What sold out first at your last bake sale?"
             "Bake sale maths"]
    :texts ["Last year I brought something elegant with pistachios and took all of it home again."
            "I have one evening and one oven. I'm thinking of big cookies and a {cake}."]
    :answers ["Anything with chocolate, at a height children can see."
              "Label everything with nuts and eggs. People buy more when they know what's in it."]}
   {:titles ["What's the best thing you've baked this month?"
             "Show and tell: this week's bakes"
             "What's in your oven right now?"]
    :texts ["" "Mine is {bread} with roasted onions. The whole stairwell smells of it."]
    :answers ["{cake}, for no reason at all. That's the best reason."
              "Flatbreads in a pan, because the oven is broken. Honestly great."]}
   {:titles ["Is it too humid to bake?"
             "Summer dough is out of control"
             "Heatwave baking"]
    :texts ["It's 31 degrees in here and my dough doubled while I was on the phone."
            "I've started using ice water and it's still faster than I am."]
    :answers ["Use a third of the yeast and do the slow part in the fridge."
              "Bake at 5 in the morning. The kitchen is cool and nobody asks you anything."]}
   {:titles ["Gluten-free bread that isn't sad?"
             "Baking for someone who can't eat gluten"
             "Gluten-free: what finally worked for you?"]
    :texts ["{person} was told to avoid gluten last month and misses toast more than anything. My first two attempts were wet inside and could have been used as a sponge."
            "Any flour mix you'd trust? I've used rice, buckwheat and hope."]
    :answers ["Psyllium husk. It does the job that gluten would do."
              "Bake it longer than seems reasonable, then slice and freeze it. It's best toasted anyway."]}
   {:titles ["Macarons have broken me"
             "Macarons: attempt number eleven"
             "Does anyone actually enjoy making macarons?"]
    :texts ["Cracked. Hollow. Cracked. Lopsided. Cracked. Perfect, but only four of them. Cracked.\n\nI've aged the egg whites, sifted the almonds twice, banged the tray on the counter until {person} came to ask if I was all right. I'm not."
            "I'm convinced it depends on the weather and the mood of the neighbours."]
    :answers ["Your oven is probably too hot. Mine only behaved when I dropped it by 15 degrees."
              "Four perfect ones is four more than I've ever made."]}
   {:titles ["How salty should bread be?"
             "I forgot the salt"
             "Bread without salt is a crime"]
    :texts ["Beautiful crust, lovely crumb, tastes of absolutely nothing."
            "I use 2% of the flour's weight. {person} says that's far too much."]
    :answers ["2% is normal. Below 1.5% I'd notice."
              "Put the salt on top of the scale so you can't start without moving it."]}
   {:titles ["Baking on a budget"
             "Cheap flour is fine, actually"
             "What's worth paying more for?"]
    :texts ["I compared the cheapest flour in the shop with one that costs four times as much. Same recipe, same day, same oven.\n\nIn {bread}, I could tell. In a {cake}, not at all. {person} couldn't tell in either.\n\nSo now I buy the good one for bread and the cheap one for everything else."
            "For me it's butter and vanilla. The rest can come from the bottom shelf."]
    :answers ["Good butter in things that taste of butter. Anything else, cheap."
              "Buy flour in a big sack with a friend. Half the price."]}
   {:titles ["Pizza dough: overnight or same day?"
             "The best pizza I've made in a home oven"
             "Home pizza without a stone"]
    :texts ["Upside-down baking tray, hottest setting, top shelf. Six minutes. I can't believe I nearly bought an oven for the garden."
            "I did both this weekend. The dough that waited two nights had more flavour and tore less."]
    :answers ["Two nights in the fridge. It's not even close."
              "Less sauce than you think. Then even less."]}
   {:titles ["Kids in the kitchen"
             "Baking with a four-year-old"
             "Which recipes survive small helpers?"]
    :texts ["There was flour on the ceiling. She's already asking when we can do it again."
            "We need something with short steps, lots of stirring and no sharp things."]
    :answers ["Bread rolls. They can shape a snail, a snake or a blob, and all of them bake fine."
              "Measure everything into small bowls first. Then they just pour."]}
   {:titles ["Can you freeze {bread}?"
             "Freezing bread: whole, sliced or not at all?"
             "Freezer full of bread. Send help"]
    :texts ["" "I live alone and a whole loaf is too much, but half a loaf isn't worth heating the oven for."]
    :answers ["Slice it first, then toast it straight from the freezer."
              "Freeze it on the day you bake it. Freezing old bread gives you old bread."]}
   {:titles ["What's a baking rule you ignore?"
             "Baking advice that turned out to be nonsense"
             "Unpopular opinion: you don't need to sift flour"]
    :texts ["I haven't used room-temperature eggs since I stopped reading recipes properly. Nothing has happened."
            ""]
    :answers ["I never preheat for small cookies. Come and arrest me."
              "Creaming butter for ten minutes. Three is plenty."
              "Some rules are there for a reason, though. I ignored \"line the tin\" exactly once."]}
   {:titles ["Trying to copy my grandmother's {cake}"
             "Family recipe with no amounts in it"
             "\"Flour until it looks right\""]
    :texts ["The card says: butter, a little more sugar than you think, eggs, flour until it looks right, bake until done.\n\nShe made it every {day} and never once measured anything. I've made it nine times now. It's getting close, but there's a taste I can't place. Something warm, not cinnamon. Maybe cardamom? Maybe it was just her kitchen."
            "I've got her handwriting, her tin and no idea what \"a good cup\" means."]
    :answers ["Try a spoon of browned butter. That's the \"warm\" taste in half of my family's recipes."
              "Mace! Nobody uses it now, but it was in everything."
              "This made me call my mother. Thank you."]}
   {:titles ["Scoring bread: any tricks?"
             "My bread bursts at the side"
             "I can't get an ear on my loaf"]
    :texts ["I cut a neat line on top, and it opens underneath, out of spite."
            "Razor blade at a low angle, one quick movement. It still looks like it lost a fight."]
    :answers ["Cut deeper than feels polite. About a centimetre."
              "Cold dough is far easier to cut. Straight from the fridge into the oven."]}
   {:titles ["Is a {hours} hour rise too long?"
             "I forgot the dough overnight. Is it ruined?"
             "Over-proofed or fine?"]
    :texts ["It's bubbly, it smells a bit like beer, and it's trying to leave the bowl."
            "I went to bed. I just forgot. It was on the counter the whole night."]
    :answers ["Press it into an oiled tray, put olive oil and salt on it, and call it focaccia."
              "If it still springs back slowly when you poke it, bake it now."]}
   {:titles ["Baking swap: anyone else miss eating other people's bread?"
             "Our street started a bread swap"
             "Trading bread for eggs with {person}"]
    :texts ["Every {day}, five of us leave a loaf on each other's doorstep. I've learned more from eating their mistakes than from any book."
            "It began with one extra loaf. Now there's a list on the fridge."]
    :answers ["This is the best thing I've read all week."
              "We do this with soup. Bread is a better idea, it stacks."]}
   {:titles ["What would you bake with a bag of {flour}?"
             "Too much {flour}, no plan"
             "Use up my {flour}, please"]
    :texts ["It was on offer. I now own five kilos." ""]
    :answers ["Pancakes, flatbread, then a big batch of cookies for the freezer."
              "Swap up to a third of it into any bread you already like."]}])

(def points
  "Each makes sense as an answer to almost any question about baking."
  ["Weigh everything. It's the one change that made all my baking better."
   "I'd change one thing at a time. Otherwise you never find out what helped."
   "Give it more time. Nearly every problem I've had was really impatience."
   "Your flour may just drink more water than the recipe expects. Hold a little back and see."
   "Colder dough, hotter oven. That fixed most of it for me."
   "Steam makes a big difference. A tray of boiling water on the bottom shelf is enough."
   "I keep a notebook with the temperature of the kitchen. Boring, but it explains everything."
   "Let it cool properly before you judge it. Warm bread always seems gummy."
   "It helps to bake the same recipe five times in a row. You start to notice things."
   "Take it out when it's darker than you think is right. Pale crust has no taste."
   "I'd try half the yeast and twice the time."
   "Fresh yeast or dried makes no real difference. Old yeast does."
   "Bake it in a heavy pot with the lid on, then take the lid off for the last fifteen minutes."
   "Honestly, the recipe might be bad. Plenty of them were never tested."
   "Mine got better the week I stopped adding extra flour to sticky dough."
   "Use the fridge. Slow dough tastes better, and it fits around work."
   "The tin matters more than people say. Dark tins brown much faster."
   "If it tastes good, it worked. The rest is decoration."
   "I use the \"poke test\". If the dent fills in slowly, it's ready."
   "Check the date on your baking powder. Mine was from two flats ago."
   "Rest the dough for half an hour before you knead. It does half of the work for you."
   "You can rescue almost anything by slicing it, toasting it and adding butter."
   "Sugar burns before the middle is done. Lower the oven a bit and wait longer."
   "A thermometer took away all of my guessing. The middle should be about 96 degrees."
   "My first ten were worse than that, if it helps."
   "Try it with less sugar. You'll taste the rest of it for once."
   "I bake two at a time now. It's the same mess and twice the bread."
   "Local mills often sell small bags. It's a cheap way to find a flour you like."
   "Don't open the oven door in the first twenty minutes. I know it's tempting."
   "Brown the butter. Always brown the butter."])
