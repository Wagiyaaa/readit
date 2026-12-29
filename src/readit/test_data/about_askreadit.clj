(ns readit.test-data.about-askreadit
  "What made-up people ask each other about everyday life. See
  `readit.test-data.texts` for how this is used.")

(def words
  {:person ["my brother" "my grandmother" "a stranger" "my best friend" "my neighbour"
            "my boss" "my partner"]
   :place ["a night train" "a small island" "the library" "a campsite" "a hospital waiting room"
           "a petrol station at 3 in the morning"]
   :age ["20" "25" "30" "40" "60"]
   :season ["winter" "spring" "summer" "autumn"]
   :hobby ["birdwatching" "knitting" "climbing" "playing the cello" "gardening"
           "repairing radios" "chess"]
   :thing ["a kettle" "a good chair" "a bicycle" "a raincoat" "a pair of boots" "a desk lamp"]})

(def topics
  [{:titles ["What's the best advice {person} ever gave you?"
             "Which advice did you ignore and later regret?"
             "What advice sounds wrong but works?"]
    :texts ["" "Mine: \"Never make a big decision when you're hungry.\" It has saved me at least twice."]
    :answers ["\"Do it badly first.\" I think about it every week."
              "\"You don't have to have an opinion about that.\" Very freeing."
              "\"Buy the ticket, then ask for the days off.\""]}
   {:titles ["What do you own that's older than you?"
             "What's the oldest thing you still use every day?"
             "Which of your things will outlive you?"]
    :texts ["" "I use my great-grandfather's hammer. The handle has been replaced twice and the head once, but it's the same hammer."]
    :answers ["A cast iron pan. Nobody in the family knows where it came from."
              "My alarm clock. It ticks like a horse, and I can't sleep without it."]}
   {:titles ["What's a small luxury you'll never give up?"
             "What's cheap but feels expensive?"
             "Which boring purchase made you strangely happy?"]
    :texts ["Mine was {thing}. I think about how good it is almost every day." ""]
    :answers ["Fresh sheets on a Sunday night."
              "Good socks. I'm not going back."
              "Paying for the seat with leg room."]}
   {:titles ["People who moved to another country: what still feels strange?"
             "What surprised you most when you moved abroad?"
             "What do you miss that you never expected to miss?"]
    :texts ["Six years here, and I still can't tell when people are being polite and when they mean it." ""]
    :answers ["The light. I didn't know that light could be different."
              "Nobody told me that small talk has rules, and that they'd be other rules."
              "The bread. It's always the bread."]}
   {:titles ["What did you believe for far too long?"
             "What's something everyone else seemed to know already?"
             "What did you find out embarrassingly late?"]
    :texts ["I was {age} when I learned that ponies aren't baby horses." ""]
    :answers ["That the little arrow by the fuel gauge shows you which side the tank is on."
              "I thought \"the wind chill\" was a person on the weather report."]}
   {:titles ["What's your most useful skill that nobody pays you for?"
             "What are you weirdly good at?"
             "What's your useless talent?"]
    :texts ["" "I can tell which key is for which door by the sound it makes. It has never once mattered."]
    :answers ["I always pick a suitcase that's exactly full."
              "Guessing the time to within five minutes. It's my whole personality."]}
   {:titles ["Night shift workers, what's it really like?"
             "What does your job look like at 4 in the morning?"
             "I'm about to start night shifts. Any advice?"]
    :texts ["I start nights next month. I'm looking forward to the quiet, and I'm worried about everything else." ""]
    :answers ["Blackout curtains, and one real meal at the same time every day. Those two."
              "The quiet is lovely. The loneliness arrives in week three, so plan for it."
              "A man came in at 4 with a goose. He was very polite, and so was the goose."]}
   {:titles ["How do you make friends after {age}?"
             "Making friends as an adult: what worked?"
             "When did you last make a new friend?"]
    :texts ["I moved in {season}, I work from home, and I realised yesterday that the longest talk I'd had all week was with the man who delivers parcels.\n\nI'm not unhappy. I'd just like somebody to call when something funny happens. Everyone says \"join a club\", and I nod, and then I don't. How did you actually do it?"
            ""]
    :answers ["Go to the same place at the same time every week. It takes about three months, and then it just happens."
              "I started {hobby}, badly. Being a beginner makes it easy to talk to people."
              "Be the one who asks. Everyone else is waiting, too."]}
   {:titles ["Is {hobby} worth starting at {age}?"
             "What hobby did you pick up late?"
             "I want to try {hobby}. Where do I start?"]
    :texts ["I've wanted to for years, and I keep finding reasons to wait until {season}." ""]
    :answers ["In five years you'll be five years older either way."
              "Borrow the equipment first. Half of my hobbies lasted a weekend."]}
   {:titles ["What's the kindest thing a stranger has done for you?"
             "When did somebody help you for no reason?"
             "Tell me something good that happened to you in {place}"]
    :texts ["I left my wallet in {place}. Two days later it came by post, with everything in it and a note that said \"I've been there\"." ""]
    :answers ["Someone paid for my shopping when my card failed. I never got her name."
              "A bus driver waited while I ran back for my bag. The whole bus clapped."]}
   {:titles ["What should every home have?"
             "What do you wish you'd bought sooner?"
             "First flat: what do I actually need?"]
    :texts ["I move in two weeks. So far I own {thing} and a plant." ""]
    :answers ["A plunger. Buy it before you need it."
              "A second set of sheets and a torch."
              "Nothing big for the first month. Live there first, then you'll know."]}
   {:titles ["What's a sound you love?"
             "What sound takes you straight back to childhood?"
             "What's the best sound in the world?"]
    :texts ["" "Rain on a tent, as long as it's not my tent."]
    :answers ["Snow at night, when everything goes quiet at once."
              "A ball against a garage door. Every summer evening, until somebody shouted."
              "Someone else making breakfast in the next room."]}
   {:titles ["How do you get out of bed in {season}?"
             "What does your morning look like?"
             "Early risers: were you born like this?"]
    :texts ["My alarm is on the other side of the room. I've learned to walk in my sleep."
            ""]
    :answers ["I put the coffee machine on a timer. The smell does the rest."
              "I stopped fighting it and asked to start work at ten."]}
   {:titles ["What rule at your work makes no sense?"
             "What's the silliest meeting you've ever been in?"
             "What does nobody tell you before your first job?"]
    :texts ["We have to print a form to ask for more paper." ""]
    :answers ["We had a meeting to choose the name of a meeting."
              "That most people are guessing, including the one who hired you."]}
   {:titles ["What's something you've stopped caring about?"
             "What gets easier as you get older?"
             "What changed when you turned {age}?"]
    :texts ["" "Being seen eating alone. I bring a book, I order dessert, it's wonderful."]
    :answers ["Leaving a party without explaining myself."
              "Finishing books I don't like."
              "What {person} thinks of my curtains."]}
   {:titles ["Parents: what did your child say that you'll never forget?"
             "What's the funniest thing a child has told you?"
             "What did you completely misunderstand as a child?"]
    :texts ["My daughter asked if the moon follows other people too, or just us." ""]
    :answers ["\"You're not old. You're just used.\""
              "I was told the ice cream van plays music when it's empty. I believed it until I was eleven."]}
   {:titles ["How do you say no without feeling guilty?"
             "How do I tell {person} I don't want to go?"
             "I can't stop saying yes to things"]
    :texts ["I've agreed to help three people move this month. I don't even have a car." ""]
    :answers ["\"I can't, but I hope it goes well.\" No reason. Reasons invite discussion."
              "Say you'll answer tomorrow. The guilt wears off overnight."]}
   {:titles ["What would you do with a free year?"
             "If money didn't matter, what would you do on Monday?"
             "What's on your list that you'll probably never do?"]
    :texts ["" "I'd rent a room by the sea and learn one piece on the piano properly."]
    :answers ["Exactly what I do now, but with a nap."
              "Walk across a whole country. Any of them."]}
   {:titles ["What's the best meal you've had for almost no money?"
             "What do you cook when you can't be bothered?"
             "What's your comfort food?"]
    :texts ["" "Rice, a fried egg, and whatever sauce is closest."]
    :answers ["Toast with too much butter, standing up, at midnight."
              "Lentils. Cheap, warm, and impossible to ruin."
              "Soup from {place}. I still don't know what was in it."]}
   {:titles ["Have you ever quit something and been glad?"
             "What did you quit, and what happened next?"
             "When is it right to give up?"]
    :texts ["I left a course after two and a half years. Everybody said I'd regret throwing the time away.\n\nThat was nine years ago. I've regretted lots of things since, but never that one."
            ""]
    :answers ["When you're only staying because of how long you've already stayed."
              "I quit the violin and took up {hobby}. The neighbours were glad, too."]}
   {:titles ["What do you do when you can't sleep?"
             "It's 3 in the morning. Why are you awake?"
             "What finally fixed your sleep?"]
    :texts ["I've counted sheep, breathed in squares and read about the history of concrete. The concrete came closest." ""]
    :answers ["I get up and sit somewhere else until I'm bored. Lying there makes it worse."
              "Phone in the kitchen. It was as simple and as annoying as that."]}
   {:titles ["What's a tradition only your family has?"
             "What odd thing did your family do that you thought was normal?"
             "What tradition would you start?"]
    :texts ["On the first warm day of {season} we eat dinner backwards, dessert first. Nobody remembers why." ""]
    :answers ["We say goodnight to the house when we leave for a holiday."
              "Whoever finds the last strawberry gets to choose the film."]}
   {:titles ["What do people get wrong about where you live?"
             "What's the best thing about a small town?"
             "City or countryside, and why?"]
    :texts ["I've done ten years of each. I keep missing the other one." ""]
    :answers ["Everyone knows everyone. It's the best part and the worst part."
              "The city, but only with a door I can close."]}
   {:titles ["What did you learn from a really bad day?"
             "What went wrong and turned out fine?"
             "What's your best \"it could only happen to me\" story?"]
    :texts ["I missed the last train and spent the night in {place}. I met the person I've been married to for eleven years.\n\nThe train was cancelled anyway, as it turned out." ""]
    :answers ["I sent a birthday song to my whole company. They now sing it to me every year."
              "Always check which side of the river the hotel is on."]}
   {:titles ["What's a question you like to be asked?"
             "How do you keep a conversation going?"
             "What's a better question than \"what do you do?\""]
    :texts ["" "I'm going to a dinner where I know nobody, and I'd like to have three good ones ready."]
    :answers ["\"What are you looking forward to?\" It works on everyone."
              "\"What have you changed your mind about?\""]}
   {:titles ["Do you talk to your plants?"
             "Do you name your things?"
             "What do you do that you'd never admit to {person}?"]
    :texts ["My car is called Gerald. He's doing his best." ""]
    :answers ["I thank the lift."
              "I tell the plants the news. Only the good parts."]}
   {:titles ["What do you do on a day off with no plans?"
             "How do you rest properly?"
             "What does a perfect Sunday look like?"]
    :texts ["I finally have one, and I've spent the first two hours planning it." ""]
    :answers ["Long walk, big lunch, and a book I fall asleep on."
              "Nothing before noon. Then a little more of the same."]}
   {:titles ["What do you collect?"
             "What's the strangest collection you've seen?"
             "Collectors: when is it too much?"]
    :texts ["Postcards other people wrote. I've got about four hundred, and I know far too much about a family who went to the seaside every {season}." ""]
    :answers ["Maps of places I've been lost in."
              "When it has its own room, and you don't."]}
   {:titles ["What made you change your mind recently?"
             "What did you use to hate and now love?"
             "What was better than you expected?"]
    :texts ["Olives. {age} years of being wrong about olives." ""]
    :answers ["Going to the cinema alone."
              "{hobby}. I laughed at {person} for years, and now I've got the special hat."]}
   {:titles ["How do you remember names?"
             "I've forgotten his name, and it's too late to ask"
             "Tricks for remembering names?"]
    :texts ["I've been calling a man at work \"mate\" for two years, and it's too late to ask." ""]
    :answers ["Say it back to them at once, and again when you leave."
              "I write them down on the way home. It works, and it feels like spying."
              "Ask someone else to introduce themselves to him while you stand there."]}])

(def points
  "Each makes sense as an answer to almost any question about life."
  ["I used to think I was the only one. Reading this helps, actually."
   "Honestly, it changed when I stopped trying so hard."
   "It depends on the day. Ask me again when I've slept."
   "My grandmother had an answer for this, and she was right about everything except driving."
   "I wrote it on a note above my desk ten years ago, and it's still there."
   "Nobody talks about how long it takes. Mine took about two years."
   "I asked everyone at dinner. Six people, six answers, one argument."
   "You'd be surprised how many people feel exactly the same and never say so."
   "I did the opposite for years. I can't recommend it."
   "A long walk without my phone. That's my answer to most things."
   "I learned it the hard way, in the rain, a long way from home."
   "It sounds silly, but writing it down made all the difference."
   "I still don't have a good answer, and I'm nearly fifty."
   "Tell one person. It gets smaller as soon as you say it out loud."
   "Start with ten minutes. You can always stop, and you usually won't."
   "The answer changed completely when I had children. Then it changed back."
   "I think it's different for everyone, and that's the nice part."
   "I'd have said something else a year ago."
   "Whatever it is, do it before you check your messages."
   "My flatmate and I have disagreed about this since we met."
   "I've got a whole theory about this, and nobody at home wants to hear it any more."
   "The first time was awful. The second time was fine. Now I look forward to it."
   "I'd rather be bad at it than not do it."
   "It was an accident, to be honest. The best things usually are."
   "You can borrow confidence. Just copy somebody who looks calm."
   "Ask somebody twice your age. They'll tell you, with stories."
   "I made a rule: never twice in one week. It works."
   "I laughed, then I thought about it for an hour."
   "Small and often. It's not exciting, but it adds up."
   "I'd say yes and work out the details afterwards."])

(def small-habits
  "Answers for the one very long thread."
  ["I put my keys in the same bowl every day. I've saved weeks of my life."
   "Laying out my clothes the night before. Mornings are for sleeping, not for choosing."
   "A glass of water before coffee."
   "I leave the last sentence unfinished when I stop work. The next day I know where to start."
   "If it takes less than two minutes, I do it now."
   "Walking after dinner, even for ten minutes, even in the rain."
   "I never go upstairs with empty hands."
   "Setting a timer when I tidy. Fifteen minutes, then I'm allowed to stop."
   "I write down one good thing every evening. Some days it's just \"soup\"."
   "Reading ten pages before I look at my phone."
   "Cooking twice as much and freezing half of it."
   "I ask \"do you want help, or do you want me to listen?\" It saved my marriage, probably."
   "Filling up the car when it's half empty."
   "Saying the time when I'll leave, as soon as I arrive."
   "Washing up while the food cooks."
   "Stretching while the kettle boils."
   "I check tomorrow's weather before I go to bed."
   "Putting a book on my pillow in the morning, so I have to pick it up at night."
   "I wait a day before I buy anything I didn't plan to."
   "Calling my mother on the way home. It's fifteen minutes, and it means a lot to both of us."
   "Everything I lend goes in a list with the date."
   "Going to bed at the same time at weekends, too. I hate that it works."
   "I answer messages when I read them, or I don't open them."
   "Sharpening my kitchen knives once a month."
   "Keeping a bag by the door with everything that has to leave the house."
   "Taking the stairs. After a year it stopped being a decision."
   "I put cash for the week in an envelope. When it's gone, it's gone."
   "Learning the name of everyone I see every day. The street feels different now."
   "I open the window for five minutes every morning, even in winter."
   "Eating lunch away from my desk."
   "Throwing out one thing whenever a new one comes in."
   "I say thank you to the bus driver. It's not useful. It's just nice."
   "Making the bed. Even if the rest of the day goes wrong, that's done."
   "I keep a pencil in every room."
   "One evening a week without any screens. We've started playing cards again."
   "Leaving ten minutes early. I read on benches now."
   "I put my phone in another room when I eat with someone."
   "Watering the plants on the same day as the bins. Nothing has died since."
   "Paying every bill on the day it arrives."
   "I set one alarm, not six."
   "Writing the shopping list on the fridge as soon as something runs out."
   "Every Sunday I look at the week ahead for five minutes. That's all, just look."])

(def story
  "A story told one reply at a time. It makes the long thread deep."
  ["Let's write a story here, one sentence per reply. I'll start: the lighthouse had been dark for thirty years when somebody turned on the lamp."
   "Nobody in the village said anything about it at breakfast, which is how everyone knew that everyone had seen it."
   "Only Marta, who sold the newspapers, put on her boots and walked out along the wall."
   "The door was open, and there was fresh bread on the table."
   "It was still warm."
   "\"You're late,\" said a voice from the top of the stairs."
   "\"By about thirty years,\" said Marta, because it was the first thing that came into her head."
   "There was a long silence, and then somebody laughed, and it was a laugh she knew."
   "She counted the steps on the way up, as she had when she was small: one hundred and twelve."
   "There were one hundred and thirteen."
   "The extra step was newer than the others, and when she stood on it, it moved."
   "Underneath was a tin box, and in the box were all the letters she had ever posted to her brother."
   "None of them had been opened."
   "\"I wanted to read them with you,\" said the voice, much closer now."
   "Outside, the first boat of the morning turned towards the light without knowing why."
   "On board was a man with a goose, but that's another story."
   "No it isn't, the goose is important."
   "The goose, it should be said, had been to the lighthouse before."
   "It walked straight in, climbed all one hundred and thirteen steps, and sat down on the letters."
   "\"Ah,\" said Marta's brother, \"then you've met the owner.\""
   "And for the first time in thirty years, the two of them agreed about something."
   "They read until the tide came in, and then until it went out again."
   "The last letter was dated tomorrow."
   "Marta folded it, put it in her pocket, and said they should probably eat the bread first."
   "The next night the lamp was lit again, and this time the whole village came to breakfast."
   "The end. The goose lived for another forty years. I'm going to bed, this was lovely."])
