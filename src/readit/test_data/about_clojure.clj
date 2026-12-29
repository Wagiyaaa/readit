(ns readit.test-data.about-clojure
  "What made-up people write about Clojure. See `readit.test-data.texts` for how
  this is used.")

(def words
  {:function ["reduce" "group-by" "partition-by" "juxt" "some->" "update-in" "iterate"
              "keep" "mapcat" "frequencies"]
   :project ["a budget tracker" "a small chat server" "a recipe site" "a bus timetable"
             "a quiz for my students" "a tool that renames photos" "a crossword maker"]
   :language ["Java" "Python" "Ruby" "JavaScript" "C#"]
   :months ["three" "six" "nine" "eighteen"]
   :number ["40" "200" "1,500" "12,000"]
   :person ["my manager" "a colleague" "my old teacher" "our new hire" "a friend"]})

(def topics
  [{:titles ["When did Clojure click for you?"
             "It finally clicked today"
             "The moment the parentheses disappeared"]
    :texts ["For me it was the day I stopped asking \"which class does this belong to?\" and just wrote a function that takes a map."
            "I've been writing {language} for ten years. Around the third week I noticed I was reading the code from the inside out without thinking about it."]
    :answers ["When I evaluated one line inside a running program and it just answered."
              "Slowly, and then during one long train ride."
              "When I realised I hadn't used a debugger in a month."]}
   {:titles ["Can someone explain {function} like I'm five?"
             "I don't get {function}"
             "How {function} broke my brain, then fixed it"]
    :texts ["I've read the docs three times. I understand each word."
            "I can copy an example and it works. I just couldn't tell you why, and that bothers me."]
    :answers ["Run it on a list of three things and print every step. It's much smaller than it looks."
              "Write your own version of it. Ten lines, and you'll never wonder again."]}
   {:titles ["I built {project} to learn Clojure"
             "My first real program: {project}"
             "Show and tell: {project}, in {number} lines"]
    :texts ["It isn't pretty, but it runs, and I use it every day.\n\nWhat went well: keeping everything in plain maps, and working with the program running the whole time.\n\nWhat didn't: I wrote four macros in the first week and deleted all of them in the second."
            "Happy to hear what you'd do differently. I'm sure half of it already exists as a function I haven't found yet."]
    :answers ["Deleting your own macros is a rite of passage."
              "Nice! Try splitting the part that calculates from the part that saves. It gets much easier to test."
              "I'd use something like this. Is the code public?"]}
   {:titles ["Atoms, refs or agents?"
             "Have you ever really needed a ref?"
             "One atom for the whole app: good idea?"]
    :texts ["The books spend a lot of pages on these. In real code I only ever see atoms." ""]
    :answers ["Atoms, and fewer of them than you think. The database holds the rest."
              "I've used refs once in eight years. It was great. I haven't needed them since."]}
   {:titles ["Which editor do you use, and why?"
             "Editor setup for a beginner"
             "Do I have to learn a new editor too?"]
    :texts ["I've just started and I'm spending more time on my editor than on the language."
            ""]
    :answers ["Keep the editor you know and add a plugin. Learn one new thing at a time."
              "Whatever lets you send one expression to the running program. That's the feature that matters."]}
   {:titles ["Structural editing changed how I type"
             "Is it worth learning to edit by brackets?"
             "Structural editing: give it two weeks"]
    :texts ["Week one: I hate this, why can't I delete a bracket?\n\nWeek two: why can't every language do this?"
            "I keep a sticky note with six shortcuts on the monitor. I haven't looked at it since Tuesday."]
    :answers ["Learn \"pull the next thing in\" and \"push the last thing out\". That's most of it."
              "I went back to {language} for a day and felt like I had mittens on."]}
   {:titles ["Lazy sequences bit me again"
             "Why does nothing happen until I print it?"
             "The laziness trap"]
    :texts ["I mapped over {number} records to save them. No errors. No records either.\n\nIt took me an hour to remember that nobody had asked for the result."
            "The connection was closed by the time the list was read. Classic, apparently."]
    :answers ["If you want it to happen, use run! or doseq. Keep map for values."
              "Everyone does this once. Most of us do it once a year."]}
   {:titles ["How do you structure a larger project?"
             "Folders, files and where things go"
             "At what size does a Clojure project need rules?"]
    :texts ["We're at about {number} functions and I can feel it starting to tangle. In {language} I'd have reached for classes and interfaces. Here I just have a lot of files called something like \"util\".\n\nHow do you decide what goes where? Do you split by feature, or by kind of thing?"
            "Looking for boring answers from people with old codebases."]
    :answers ["By feature. Give each one a single public file, and don't let the others look inside."
              "If a file is called util, it's a list of things you haven't named yet."
              "Keep the pure part in the middle and the database at the edges. The folders matter less."]}
   {:titles ["Do you miss types?"
             "Six months without types: a report"
             "Types, schemas or just tests?"]
    :texts ["I thought I'd miss them every day. I miss them about once a week, always when I rename a key."
            "We check data where it enters the app and trust it after that. So far, so good."]
    :answers ["I miss them when I read other people's code. I don't when I write my own."
              "Check at the edges. A typo in a key is still my number one bug, though."]}
   {:titles ["Convincing {person} to try Clojure"
             "How did you bring Clojure to work?"
             "{person} says nobody can read it"]
    :texts ["I rewrote one small report as a demo. It went from {number} lines to 60, and the first question was \"but who will maintain it?\"\n\nWhich is fair, honestly."
            ""]
    :answers ["Start with something nobody depends on. An internal tool, a script, a report."
              "Don't sell the language. Fix a problem they have, and mention it later."
              "Teach two other people first. The question about maintaining it is a good one."]}
   {:titles ["Error messages: any tips?"
             "How do you read a 60-line stack trace?"
             "\"Cannot be cast to clojure.lang.IFn\""]
    :texts ["Translation: you put a bracket somewhere you shouldn't have." "I've started to recognise them by shape, which can't be healthy."]
    :answers ["Look for the first line that mentions your own file. Skip the rest."
              "That one nearly always means ((double brackets)) by accident."]}
   {:titles ["Threading macros: how much is too much?"
             "Is a 14-step pipeline still readable?"
             "Arrow style guide, please"]
    :texts ["I love how they read, from top to bottom. {person} says I'm hiding five functions that deserve names."
            "-> for maps, ->> for lists, and as-> when I've given up."]
    :answers ["If I can't say in one sentence what the middle holds, I split it."
              "Seven steps. Then it gets a name."]}
   {:titles ["What's your favourite small function?"
             "Underrated core functions"
             "I just found out about {function}"]
    :texts ["Three years in, and I'm still finding things in the core library that would have saved me a day." ""]
    :answers ["fnil. Two seconds to learn, and I use it everywhere."
              "keep. It's map and remove nil? in one."
              "juxt. Mostly because it makes people ask what it does."]}
   {:titles ["Testing: how much do you write?"
             "Do you still write tests if you work in the REPL?"
             "Turning REPL experiments into tests"]
    :texts ["I try everything out while I write it, so it feels tested. Then I change something in March and find out what \"feels\" means."
            "Do you test the small functions, or only the whole thing?"]
    :answers ["I paste what I typed in the REPL into a test file. The work is already done."
              "Pure functions get many small tests. The database part gets a few big ones."]}
   {:titles ["Property-based testing found a bug in my date code"
             "I let the computer write my test cases"
             "Has generated testing ever paid off for you?"]
    :texts ["It took 73 tries and then calmly showed me that my calendar breaks for people born on 29 February."
            "The hard part isn't the tool. It's thinking of something that must always be true."]
    :answers ["\"Encode, then decode, gives the same thing\" is the easy one to start with."
              "The shrinking is the best part. It hands you the smallest thing that breaks."]}
   {:titles ["Startup time: does it bother you?"
             "Clojure for command-line tools?"
             "Two seconds to print hello"]
    :texts ["For a server I couldn't care less. For a script I run forty times a day, I notice."
            "I'm writing {project} and it spends more time waking up than working."]
    :answers ["I leave it running and never restart it. Problem avoided, not solved."
              "For small scripts, use one of the fast-starting versions. It's a different world."]}
   {:titles ["Reading old Clojure code"
             "I opened a project from eight years ago and it still runs"
             "Why does nothing ever break?"]
    :texts ["No changes. I updated the version number, ran the tests, and went to lunch."
            "I've come from a world where a six-month-old project won't install. I keep waiting for the catch."]
    :answers ["It's the most boring feature, and the one I'd miss most."
              "The catch is that you'll be spoiled for everything else."]}
   {:titles ["What should I read after the basics?"
             "Books or projects?"
             "Beginner for {months} months. What's next?"]
    :texts ["I know the core functions, I can write {project}, and I feel like there's a second level I can't see." ""]
    :answers ["Read other people's small libraries. A few hundred lines, one evening each."
              "Build the same thing again, from scratch. You'll see how much you've learned."]}
   {:titles ["Macros: when is it OK?"
             "I wrote a macro and I'm sorry"
             "Please don't write that macro"]
    :texts ["It saved eleven lines. It has cost me two afternoons." "The rule I was taught: first a function, then a function, then maybe a macro."]
    :answers ["When you need to control whether something runs at all. Nearly never otherwise."
              "I've got three in production. I can explain two of them."]}
   {:titles ["SQL as data is wonderful"
             "Building queries from maps"
             "How do you talk to your database?"]
    :texts ["Adding a filter is just adding a key to a map. I keep looking for the part where it gets complicated."
            "Raw strings, a query builder, or something bigger? We're choosing for a new project and everyone has an opinion."]
    :answers ["Plain SQL in files. My editor helps, and so does the person who knows databases."
              "Maps, and I print the SQL whenever it's slow. Don't let it hide from you."]}
   {:titles ["Transducers in plain words?"
             "Do I need transducers?"
             "Transducers: worth it for {number} items?"]
    :texts ["Every explanation starts with \"it's simple\" and ends with a drawing of pipes." ""]
    :answers ["It's a recipe for the steps, without saying where the items come from."
              "You don't need them until you do. Measure first."]}
   {:titles ["Naming things in Clojure"
             "Do you use ! and ? in names?"
             "Naming the thing that comes out of a pipeline"]
    :texts ["I add ! when it changes something outside. {person} adds it when it \"feels dangerous\". We've agreed to disagree."
            "What do you call a map from ids to users? users-by-id? id->user? I've got both in one file."]
    :answers ["id->user. It says exactly what goes in and what comes out."
              "A ? for yes or no, a ! for side effects, and nothing cleverer than that."]}
   {:titles ["From {language} to Clojure: what surprised me"
             "Coming from {language}: a few notes"
             "{language} habits I had to unlearn"]
    :texts ["1. Most of my design patterns were functions in disguise.\n2. I write a third of the code and think twice as long.\n3. Nothing changes behind my back, so I've stopped making copies \"to be safe\".\n4. I still type return.\n\nThe hardest part wasn't the syntax. It was not reaching for a loop. I'd catch myself building a list step by step, and somebody would point out that it was one call to {function}."
            "Mostly good surprises. The error messages were not one of them."]
    :answers ["Number 2 is so true. It looks like I do nothing for an hour, and then it's finished."
              "I had to unlearn getters. A map is just a map."
              "Give it a year and you'll be this annoying about it at parties, too."]}
   {:titles ["Working with a running program all day"
             "How long has your REPL been running?"
             "REPL habits worth stealing"]
    :texts ["Mine has been up for eleven days. I'm afraid to restart it, which probably means I should."
            "I keep a comment block at the end of each file, with the calls I used while writing it. {person} calls it a diary."]
    :answers ["Restart it before lunch. If it doesn't come back, you've learned something."
              "The comment block is the best documentation in our codebase."]}
   {:titles ["Is anyone hiring juniors?"
             "First Clojure job: how did you find it?"
             "Looking for a first Clojure job"]
    :texts ["Every advert I see wants five years." ""]
    :answers ["Apply anyway. We've hired people who had never seen it before."
              "Go to a meetup. There are fewer of us, so people remember you."]}
   {:titles ["Got the job!"
             "My favourite interview ever"
             "They hired me because of one odd function"]
    :texts ["I sent them {project}. They asked me about one odd function in it for forty minutes, and it was the most fun I've ever had in an interview."]
    :answers ["Congratulations! Which function was it?"
              "Forty minutes on one function is how you know it's a good team."]}
   {:titles ["Small teams and Clojure"
             "How many people work on your codebase?"
             "Three of us, {number} customers"]
    :texts ["We often get asked how we keep up. I think it's mostly that there's so little code to read." ""]
    :answers ["Four people, nine years. The same service."
              "Two. One of us is on holiday, so please don't break anything."]}
   {:titles ["When not to use Clojure"
             "What did you regret writing in Clojure?"
             "Honest downsides?"]
    :texts ["I'm going to recommend it at work, and I'd like to know the bad parts before {person} tells me about them." ""]
    :answers ["Tiny scripts, games that need every millisecond, and teams where only you want it."
              "The error messages, and having to build your own stack. Some people love that second part."]}
   {:titles ["Maps everywhere: how do you know what's inside?"
             "Which keys does this map have?"
             "Documenting plain maps"]
    :texts ["I opened a function called process that takes a map called data. That was my morning."
            "I've started to list the keys in the docstring. It helps until somebody adds one."]
    :answers ["Pull the keys out in the argument list. Then the function tells you what it needs."
              "A schema at the edge, and examples in a comment. Both, not one."]}
   {:titles ["Performance: vectors or lists?"
             "I made it 30 times faster by deleting code"
             "Is this slow because of me or because of Clojure?"]
    :texts ["It was me. I was counting a lazy list inside a loop."
            "Processing {number} rows takes nine seconds. A profiler points at one tiny function, called far more often than I expected."]
    :answers ["It's nearly always us."
              "Turn on the warnings for reflection. That was a tenfold difference for me."]}
   {:titles ["Weekly beginner questions"
             "Ask your small questions here"
             "No question is too simple"]
    :texts ["Anything you've been too shy to ask in its own post. Be kind." ""]
    :answers ["What's the difference between nil and an empty list? I keep mixing them up."
              "Why does everyone say \"value\" so much?"
              "How do I stop the program from quitting before my future is done?"]}])

(def points
  "Each makes sense as an answer to almost any question about Clojure."
  ["Try it on a tiny example in the REPL first. Three items, not three thousand."
   "I'd start with plain maps and functions, and only add more when it hurts."
   "Split it into a part that calculates and a part that does things. Most of the trouble goes away."
   "Read the source. It's usually shorter than the explanation."
   "Print what goes in and what comes out. Old-fashioned, but it works."
   "The simplest version is probably fine. Measure before you change it."
   "This is one of those things that feels wrong for a month and then feels obvious."
   "Give the middle step a name. Half of my confusion comes from anonymous functions."
   "I'd write it in the most boring way possible, then look at it again tomorrow."
   "There's a function for that in the core library. There always is."
   "We had the same discussion at work, and ended up doing the least clever thing."
   "Look at how the small, old libraries do it. They've had time to get it right."
   "Check your data where it comes in. After that you can relax."
   "It's fine to use a loop. Nobody is going to take your keyboard away."
   "Have you tried it with an empty list? That's where mine always falls over."
   "Draw the shape of the data on paper. The code follows from it."
   "It depends on who has to read it. If it's you in a year, keep it plain."
   "I use let a lot more than I used to. Names are free."
   "Start the program once and keep it running. Everything gets faster, including you."
   "You can go a long way before you need a library for this."
   "Write the call you wish you had, then make it work."
   "Sets are great for this. They're also functions, which still makes me smile."
   "Don't worry about speed until somebody complains."
   "I'd ask what problem it solves. If the answer is \"fewer lines\", leave it."
   "Destructuring in the arguments tells the reader exactly what you use."
   "The docs make more sense the second time. I don't know why."
   "Keep the atom at the top, and pass values down."
   "A small test would settle this in five minutes."
   "Both work. Pick one and use it everywhere."
   "I deleted that whole part in the end, and nobody has noticed yet."])
