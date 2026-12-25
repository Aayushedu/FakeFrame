package com.fakeframes.game.games

import androidx.compose.runtime.Immutable

@Immutable
data class SecretPatternRule(
    val id: String,
    val ruleTitle: String,
    val difficulty: String, // "easy" | "medium" | "hard"
    val mysterySamples: List<String>
)

@Immutable
data class IdentityCard(
    val id: String,
    val name: String,
    val category: String,
    val level: ContentLevel = ContentLevel.CHILL
)

@Immutable
data class EstimateFact(
    val id: String,
    val question: String,
    val trueValue: Double,
    val unitLabel: String,
    val verifiedNote: String
)

@Immutable
data class BluffTriviaFact(
    val id: String,
    val question: String,
    val truth: String,
    val category: String,
    val sourceNote: String
)

@Immutable
data class BiggestOption(val label: String, val metricValue: Double, val displayValue: String)

@Immutable
data class BiggestQuestion(
    val id: String,
    val prompt: String,
    val options: List<BiggestOption>,
    val sourceNote: String
)

/**
 * Curated and verified content banks for Batch 3 games (#8, #10, #16, #30, #31, #36, #37).
 * Every numeric and trivia fact carries a short source verification note in source comments / verifiedNote.
 */
object BluffAndPickBanks {

    // #8 Secret Pattern (32 rules with sample fits for Mystery Rule mode)
    val secretPatterns: List<SecretPatternRule> = listOf(
        SecretPatternRule("sp1", "Words with double consecutive letters", "easy", listOf("Apple", "Coffee", "Balloon", "Butter", "Spoon")),
        SecretPatternRule("sp2", "Things that are naturally round", "easy", listOf("Orange", "Clock", "Marble", "Coin", "Wheel")),
        SecretPatternRule("sp3", "Words strictly 4 letters long", "easy", listOf("Moon", "Star", "Cake", "Book", "Rain")),
        SecretPatternRule("sp4", "Foods eaten strictly with hands", "easy", listOf("Taco", "Pizza", "Banana", "Burger", "Cookie")),
        SecretPatternRule("sp5", "Things containing water", "easy", listOf("Cloud", "Ocean", "Watermelon", "Teapot", "Iceberg")),
        SecretPatternRule("sp6", "Things with buttons or keys", "easy", listOf("Keyboard", "Elevator", "Shirt", "Piano", "Remote")),
        SecretPatternRule("sp7", "Animals smaller than a housecat", "easy", listOf("Frog", "Sparrow", "Goldfish", "Hamster", "Gecko")),
        SecretPatternRule("sp8", "Words starting and ending with the same letter", "medium", listOf("Kayak", "Radar", "Pop", "Level", "Trout")),
        SecretPatternRule("sp9", "Compound words made of 2 real words", "medium", listOf("Firefly", "Raincoat", "Starfish", "Bookworm", "Cupcake")),
        SecretPatternRule("sp10", "Things inside a kitchen drawer", "easy", listOf("Spoon", "Whisk", "Peeler", "Scissors", "Napkin")),
        SecretPatternRule("sp11", "Things that produce light", "easy", listOf("Candle", "Lantern", "Star", "Flashlight", "Screen")),
        SecretPatternRule("sp12", "Movies directed by Christopher Nolan or Spielberg", "hard", listOf("Inception", "Jurassic Park", "Jaws", "Interstellar", "Dunkirk")),
        SecretPatternRule("sp13", "Words with NO repeated letters", "medium", listOf("Planet", "Storm", "Brick", "Lamp", "Fork")),
        SecretPatternRule("sp14", "Yellow things you can hold", "easy", listOf("Lemon", "Banana", "Duckling", "Highlighter", "Tennis ball")),
        SecretPatternRule("sp15", "Words containing an animal inside them", "hard", listOf("Caterpillar", "Dogwood", "Cowboy", "Crowbar", "Peacock")),
        SecretPatternRule("sp16", "Things that grow over time", "easy", listOf("Tree", "Hair", "Nail", "Puppy", "Shadow")),
        SecretPatternRule("sp17", "Words ending in silent E", "medium", listOf("Smile", "Grape", "Brake", "Globe", "Flute")),
        SecretPatternRule("sp18", "Things made of glass", "easy", listOf("Mirror", "Marble", "Window", "Sunglasses", "Bulb")),
        SecretPatternRule("sp19", "Places requiring a ticket", "easy", listOf("Cinema", "Museum", "Concert", "Train", "Zoo")),
        SecretPatternRule("sp20", "Words containing 3 or more vowels", "hard", listOf("Ocean", "Audio", "Pineapple", "Education", "Banana")),
        SecretPatternRule("sp21", "Things with wheels", "easy", listOf("Bicycle", "Luggage", "Skateboard", "Stroller", "Tractor")),
        SecretPatternRule("sp22", "Words starting with 'S' + consonant", "medium", listOf("Star", "Spoon", "Sky", "Snow", "Snake")),
        SecretPatternRule("sp23", "Musical instruments you blow into", "easy", listOf("Flute", "Trumpet", "Harmonica", "Whistle", "Saxophone")),
        SecretPatternRule("sp24", "Red or pink foods", "easy", listOf("Strawberry", "Tomato", "Cherry", "Watermelon", "Radish")),
        SecretPatternRule("sp25", "Things used strictly outdoors", "medium", listOf("Tent", "Kite", "Hammock", "Lawnmower", "Swing")),
        SecretPatternRule("sp26", "Words with letter K anywhere", "medium", listOf("Book", "Kite", "Mask", "Spark", "Bucket")),
        SecretPatternRule("sp27", "Jobs needing a uniform", "easy", listOf("Pilot", "Firefighter", "Chef", "Nurse", "Astronaut")),
        SecretPatternRule("sp28", "Words that are ALSO verbs & nouns", "hard", listOf("Dance", "Paint", "Watch", "Cook", "Ring")),
        SecretPatternRule("sp29", "Cold foods or drinks", "easy", listOf("Gelato", "Iceberg", "Smoothie", "Popsicle", "Iced tea")),
        SecretPatternRule("sp30", "Things with a handle", "easy", listOf("Mug", "Door", "Umbrella", "Bucket", "Suitcase")),
        SecretPatternRule("sp31", "Words with 1 syllable only", "medium", listOf("Frog", "Chair", "Bread", "Lamp", "Cloud")),
        SecretPatternRule("sp32", "Famous fictional cities or planets", "hard", listOf("Gotham", "Hogwarts", "Tatooine", "Narnia", "Wakanda"))
    )

    // #10 Guess My Identity (48 identities across Characters, Animals, Objects, Famous People)
    val identities: List<IdentityCard> = listOf(
        // Characters (12)
        IdentityCard("id1", "Harry Potter", "Characters"),
        IdentityCard("id2", "Spider-Man", "Characters"),
        IdentityCard("id3", "Sherlock Holmes", "Characters"),
        IdentityCard("id4", "Elsa", "Characters"),
        IdentityCard("id5", "Darth Vader", "Characters"),
        IdentityCard("id6", "Pikachu", "Characters"),
        IdentityCard("id7", "Mario", "Characters"),
        IdentityCard("id8", "Totoro", "Characters"),
        IdentityCard("id9", "Hermione Granger", "Characters"),
        IdentityCard("id10", "Iron Man", "Characters"),
        IdentityCard("id11", "SpongeBob", "Characters"),
        IdentityCard("id12", "WALL-E", "Characters"),
        // Animals (12)
        IdentityCard("id13", "Penguin", "Animals"),
        IdentityCard("id14", "Octopus", "Animals"),
        IdentityCard("id15", "Giraffe", "Animals"),
        IdentityCard("id16", "Chameleon", "Animals"),
        IdentityCard("id17", "Koala", "Animals"),
        IdentityCard("id18", "Platypus", "Animals"),
        IdentityCard("id19", "Dolphin", "Animals"),
        IdentityCard("id20", "Cheetah", "Animals"),
        IdentityCard("id21", "Flamingo", "Animals"),
        IdentityCard("id22", "Owl", "Animals"),
        IdentityCard("id23", "Kangaroo", "Animals"),
        IdentityCard("id24", "Elephant", "Animals"),
        // Famous People (12)
        IdentityCard("id25", "Albert Einstein", "Famous People"),
        IdentityCard("id26", "Cleopatra", "Famous People"),
        IdentityCard("id27", "Mohanlal", "Famous People"),
        IdentityCard("id28", "Marie Curie", "Famous People"),
        IdentityCard("id29", "Leonardo da Vinci", "Famous People"),
        IdentityCard("id30", "Neil Armstrong", "Famous People"),
        IdentityCard("id31", "Taylor Swift", "Famous People"),
        IdentityCard("id32", "Mammootty", "Famous People"),
        IdentityCard("id33", "Charlie Chaplin", "Famous People"),
        IdentityCard("id34", "A.R. Rahman", "Famous People"),
        IdentityCard("id35", "Hayao Miyazaki", "Famous People"),
        IdentityCard("id36", "Shah Rukh Khan", "Famous People"),
        // Objects & Wild Mix (12)
        IdentityCard("id37", "Compass", "Objects"),
        IdentityCard("id38", "Telescope", "Objects"),
        IdentityCard("id39", "Traffic Light", "Objects"),
        IdentityCard("id40", "Alarm Clock", "Objects"),
        IdentityCard("id41", "Popcorn Machine", "Objects"),
        IdentityCard("id42", "Submarine", "Objects"),
        IdentityCard("id43", "Umbrella", "Objects"),
        IdentityCard("id44", "Grand Piano", "Objects"),
        IdentityCard("id45", "Paper Airplane", "Objects"),
        IdentityCard("id46", "Vending Machine", "Objects"),
        IdentityCard("id47", "Disco Ball", "Objects", ContentLevel.SPICY),
        IdentityCard("id48", "Karaoke Mic", "Objects", ContentLevel.SPICY)
    )

    // #16 Hidden Rating (30 prompts)
    val ratingTopics: List<String> = listOf(
        "Rate 3 movies from 1 to 10", "Rate 3 pizza toppings", "Rate 3 weekend chores",
        "Rate 3 breakfast dishes", "Rate 3 animals as hypothetical pets", "Rate 3 mobile phone apps",
        "Rate 3 ice cream flavors", "Rate 3 childhood cartoons", "Rate 3 rainy-day activities",
        "Rate 3 tourist destinations", "Rate 3 party snacks", "Rate 3 superpowers",
        "Rate 3 genres of music", "Rate 3 drinks or smoothies", "Rate 3 movie villains",
        "Rate 3 board or card games", "Rate 3 school subjects", "Rate 3 ways to travel",
        "Rate 3 outdoor sports", "Rate 3 fruits", "Rate 3 desserts",
        "Rate 3 seasons or weather days", "Rate 3 cinema seat rows", "Rate 3 comedy tropes",
        "Rate 3 hobbies", "Rate 3 sandwich fillings", "Rate 3 sounds around a city",
        "Rate 3 classic video games", "Rate 3 alarm ringtones", "Rate 3 holiday gifts"
    )

    // #30 Estimate and Vote (30 verifiable measurements; sources noted)
    val estimateFacts: List<EstimateFact> = listOf(
        EstimateFact("ef1", "How tall is the Eiffel Tower (including antenna) in meters?", 330.0, "m", "SETE official height since 2022 radio antenna: 330 m"),
        EstimateFact("ef2", "How high is Mount Everest in meters?", 8849.0, "m", "Nepal-China 2020 joint survey: 8,848.86 m (~8849)"),
        EstimateFact("ef3", "How many bones are in an adult human body?", 206.0, "bones", "Standard human anatomy: 206 bones"),
        EstimateFact("ef4", "How many keys does a standard full-size piano have?", 88.0, "keys", "Modern standard piano: 52 white + 36 black = 88 keys"),
        EstimateFact("ef5", "What is the average distance from Earth to the Moon in km (thousands -> enter km)?", 384400.0, "km", "NASA lunar mean distance: ~384,400 km"),
        EstimateFact("ef6", "How many dimples are typically on a standard regulation golf ball?", 336.0, "dimples", "Standard typical golf ball design: ~336 dimples (common US ref)"),
        EstimateFact("ef7", "How long is the Panama Canal in kilometers?", 82.0, "km", "Panama Canal Authority: ~82 km / 51 miles"),
        EstimateFact("ef8", "How many teeth does a typical adult human have (including wisdom)?", 32.0, "teeth", "Standard adult dentition: 32 teeth"),
        EstimateFact("ef9", "In what year was the first Toy Story movie released?", 1995.0, "year", "Pixar Toy Story theatrical release: Nov 1995"),
        EstimateFact("ef10", "How many minutes is the theatrical runtime of Titanic (1997)?", 195.0, "min", "Titanic (1997) runtime: 194-195 minutes"),
        EstimateFact("ef11", "How many strings are on a standard concert harp?", 47.0, "strings", "Modern double-action pedal concert harp: 47 strings"),
        EstimateFact("ef12", "How deep is the Challenger Deep in the Mariana Trench (meters)?", 10935.0, "m", "NOAA sonar consensus: ~10,935 m"),
        EstimateFact("ef13", "How many official time zones exist globally across standard offsets (counting main UTC hour steps 24 -> incl half/3/4 offsets)?", 38.0, "zones", "Approx 38 local UTC offsets observed globally"),
        EstimateFact("ef14", "What temperature in Celsius does water boil at sea level?", 100.0, "°C", "Standard 1 atm boiling point: 100°C"),
        EstimateFact("ef15", "How many moons does Saturn have confirmed (as of 2023-2024 IAU counts)?", 146.0, "moons", "NASA/IAU confirmed Saturn moons count reached 146"),
        EstimateFact("ef16", "How many days does it take Mercury to orbit the Sun once?", 88.0, "days", "NASA Mercury orbital period: ~88 Earth days"),
        EstimateFact("ef17", "How many cards are in a standard deck (excluding jokers)?", 52.0, "cards", "Standard 4-suit playing deck: 52 cards"),
        EstimateFact("ef18", "How long is a full Olympic marathon in kilometers (rounded)?", 42.2, "km", "World Athletics standard: 42.195 km"),
        EstimateFact("ef19", "How many states are in India?", 28.0, "states", "Republic of India: 28 states + 8 union territories"),
        EstimateFact("ef20", "In what year was the first iPhone released?", 2007.0, "year", "Apple original iPhone release: June 2007"),
        EstimateFact("ef21", "How many squares are on a standard chessboard?", 64.0, "squares", "8x8 grid = 64 squares"),
        EstimateFact("ef22", "How high is Burj Khalifa in meters?", 828.0, "m", "CTBUH/Emaar height: 828 m"),
        EstimateFact("ef23", "How many minutes are in one full day (24 hours)?", 1440.0, "min", "24 * 60 = 1,440 minutes"),
        EstimateFact("ef24", "How many vertebrae/neck bones does a giraffe have?", 7.0, "bones", "Anatomy: giraffes have 7 cervical vertebrae, same as humans"),
        EstimateFact("ef25", "How fast does light travel from the Sun to Earth in minutes (approx)?", 8.3, "min", "~8 minutes 20 seconds (8.3 min)"),
        EstimateFact("ef26", "How many colors are traditionally named in Newton's rainbow?", 7.0, "colors", "ROYGBIV = 7 colors"),
        EstimateFact("ef27", "What is the freezing point of ocean seawater in Celsius (approx)?", -2.0, "°C", "Average ocean salinity freezes near -1.8 to -2°C"),
        EstimateFact("ef28", "How many legs does a lobster have (walking + claws = total 10 decapod)?", 10.0, "legs", "Lobsters are decapods: 10 legs"),
        EstimateFact("ef29", "In what year did the first human walk on the Moon (Apollo 11)?", 1969.0, "year", "Apollo 11 landing: July 1969"),
        EstimateFact("ef30", "How many Academy Awards did Parasite (2019) win?", 4.0, "Oscars", "92nd Oscars: Parasite won 4 Oscars including Best Picture")
    )

    // #31 Bluff Trivia (32 verified facts with clear concise truths)
    val bluffTriviaFacts: List<BluffTriviaFact> = listOf(
        BluffTriviaFact("bt1", "How many hearts does an octopus have?", "Three", "Nature", "Marine biology: 2 branchial + 1 systemic = 3 hearts"),
        BluffTriviaFact("bt2", "Which planet in our solar system spins clockwise (opposite most planets)?", "Venus", "Space", "NASA: Venus exhibits retrograde rotation"),
        BluffTriviaFact("bt3", "What fruit was originally called an 'alligator pear' in English?", "Avocado", "Food", "Early 20th-century US English nickname for avocado"),
        BluffTriviaFact("bt4", "In Scotland, what official national animal sits on the coat of arms?", "Unicorn", "Culture", "Scottish heraldry adopted the unicorn in the 14th century"),
        BluffTriviaFact("bt5", "What natural food literally never spoils in sealed jars over millennia?", "Honey", "Food", "Archaeological honey remains edible due to low moisture & acidic pH"),
        BluffTriviaFact("bt6", "Before orange carrots became common in the 17th century, most carrots were what color?", "Purple", "History", "Wild/early cultivated Persian carrots were largely purple & yellow"),
        BluffTriviaFact("bt7", "Which mammal actually has the densest fur on Earth?", "Sea otter", "Animals", "Guinness / zoology: sea otters have ~1 million hairs per sq inch"),
        BluffTriviaFact("bt8", "What common office item was invented by Art Fry and Spencer Silver at 3M?", "Post-it Note", "Tech", "3M 1968 low-tack adhesive -> 1980 Post-it Notes"),
        BluffTriviaFact("bt9", "Which country contains the most natural lakes in the world?", "Canada", "Geography", "Atlas of Canada counts over 2 million lakes (~60% of world total)"),
        BluffTriviaFact("bt10", "What animal literally cannot stick out its tongue?", "Crocodile", "Animals", "Attached membrane holds a crocodile's tongue flat to bottom jaw"),
        BluffTriviaFact("bt11", "On a standard QWERTY keyboard, what single row lets you type 'TYPEWRITER'?", "Top letter row", "Tech", "All letters T-Y-P-E-W-R-I-T-E-R sit on QWERTYUIOP row"),
        BluffTriviaFact("bt12", "What tiny bird is the ONLY one known to fly fluently backwards?", "Hummingbird", "Animals", "Ornithology: figure-eight wing stroke enables sustained backward flight"),
        BluffTriviaFact("bt13", "Which element has the chemical symbol W?", "Tungsten", "Science", "Derived from Wolfram"),
        BluffTriviaFact("bt14", "What modern everyday color name came originally from the fruit rather than vice versa?", "Orange", "Language", "Sanskrit naranga -> French orange preceded color word usage in English"),
        BluffTriviaFact("bt15", "Which ocean sits at the deepest point known on Earth?", "Pacific Ocean", "Geography", "Mariana Trench / Challenger Deep lies in the western Pacific"),
        BluffTriviaFact("bt16", "About how many minutes did the shortest recorded war in history (Anglo-Zanzibar 1896) last?", "38 minutes", "History", "27 Aug 1896 Anglo-Zanzibar conflict lasted 38-45 minutes"),
        BluffTriviaFact("bt17", "Which sea mollusk actually has strange W-shaped pupils in its eyes?", "Cuttlefish", "Animals", "Marine vision biology: cuttlefish have distinctive W-shaped pupils"),
        BluffTriviaFact("bt18", "What farm animal has nearly 320-degree panoramic vision via horizontal slit pupils?", "Goat", "Animals", "Zoology: horizontal rectangular pupils give sheep/goats wide horizon view"),
        BluffTriviaFact("bt19", "What studio animated Spirited Away and My Neighbor Totoro?", "Studio Ghibli", "Cinema", "Founded in Tokyo 1985 by Miyazaki, Takahata, Suzuki"),
        BluffTriviaFact("bt20", "What nut technically classifies botanically as a seed/legume rather than a tree nut?", "Peanut", "Food", "Arachis hypogaea is an underground legume pod"),
        BluffTriviaFact("bt21", "What moon is the largest moon in our entire solar system?", "Ganymede", "Space", "NASA: Jupiter's Ganymede is larger than planet Mercury"),
        BluffTriviaFact("bt22", "What city hosted the first modern Olympic Games in 1896?", "Athens", "Sports", "1896 Summer Olympics held in Athens, Greece"),
        BluffTriviaFact("bt23", "Which animal sleeps standing up on one leg smoothly via tendon lock?", "Flamingo", "Animals", "Biomechanics study: passive gravitational stay apparatus supports one-leg standing"),
        BluffTriviaFact("bt24", "Which spicy sauce brand originated in Louisiana using aged peppers on Avery Island?", "Tabasco", "Food", "McIlhenny Company Avery Island, founded 1868"),
        BluffTriviaFact("bt25", "What part of a banana plant are true botanical bananas technically classified as?", "Berries", "Food", "Botanical classification: banana fits berry definition; strawberries do not"),
        BluffTriviaFact("bt26", "What silent comedy legend forgot his cane only on rare dramatic roles like Monsieur Verdoux?", "Charlie Chaplin", "Cinema", "Silent era Tramp character icon"),
        BluffTriviaFact("bt27", "What insect tastes flavors primarily through receptors on its feet?", "Butterfly", "Nature", "Tarsal chemoreceptors help butterflies identify host leaves on landing"),
        BluffTriviaFact("bt28", "What famous Asian mountain range holds Mount Everest?", "Himalayas", "Geography", "Mount Everest lies in Mahalangur Himal sub-range of the Himalayas"),
        BluffTriviaFact("bt29", "What bright gas gives neon signs their genuine classic red-orange glow?", "Neon", "Science", "Pure neon discharges reddish-orange light; other gases give blue/green"),
        BluffTriviaFact("bt30", "Which continent has zero permanent human population outside seasonal research stations?", "Antarctica", "Geography", "No sovereign nation or permanent native residents"),
        BluffTriviaFact("bt31", "Which classic Malayalam movie famously starred Mohanlal as Georgekutty protecting his family?", "Drishyam", "Cinema", "2013 Jeethu Joseph film Drishyam"),
        BluffTriviaFact("bt32", "How long is one full rotation of the Earth relative to the Sun?", "24 hours", "Science", "Mean solar day = 24 hours")
    )

    // #36 Survey Showdown (32 prompts)
    val surveyPrompts: List<String> = listOf(
        "Name something people almost always pack before leaving on vacation.",
        "Name a classic topping people love on buttered popcorn or pizza.",
        "Name a movie everyone knows at least one famous quote from.",
        "Name something people check on their phone within 5 minutes of waking up.",
        "Name a chore people postpone all weekend.",
        "Name a breakfast food you could happily eat at dinner.",
        "Name an animal commonly spotted on kids' cartoons.",
        "Name a reason someone arrives 15 minutes late to plans.",
        "Name something found in almost every car glovebox.",
        "Name a street food everyone craves on rainy evenings.",
        "Name something people accidentally leave behind at movie theaters.",
        "Name a classic ice-cream flavor nobody hates.",
        "Name a superpower people pick first when asked hypothetically.",
        "Name a hobby people try buying equipment for and forget in a closet.",
        "Name something noisy inside a busy cafe.",
        "Name a place where it's crucial to whisper politely.",
        "Name something people lose inside a backpack or purse constantly.",
        "Name a fruit sold in almost every grocery corner worldwide.",
        "Name an item always borrowed and rarely returned smoothly (pens, chargers...).",
        "Name something people watch just for relaxation before sleep.",
        "Name a wild animal you'd NEVER want as an indoor housemate.",
        "Name a classic sound an old alarm or doorbell makes.",
        "Name a skill people assume is easy until they try doing it once.",
        "Name a red fruit or vegetable.",
        "Name something cold people reach for first on a hot summer afternoon.",
        "Name an instrument you can hear loudly across a street.",
        "Name an activity ideal for a sudden power outage night.",
        "Name a classic movie genre friends fight over on movie night.",
        "Name something round inside most houses.",
        "Name a job needing tremendous patience.",
        "Name a drink almost everyone orders at a restaurant table.",
        "Name one tiny joy that makes Friday night complete."
    )

    // #37 Biggest Wins (30 verifiable 4-option measurable comparisons; sources noted)
    val biggestQuestions: List<BiggestQuestion> = listOf(
        BiggestQuestion("bw1", "Pick the city with the HIGHEST metro population:", listOf(
            BiggestOption("Tokyo", 37.1, "37.1M"), BiggestOption("Paris", 11.2, "11.2M"), BiggestOption("Sydney", 5.4, "5.4M"), BiggestOption("Zurich", 1.4, "1.4M")
        ), "UN World Urbanization Prospects metro est."),
        BiggestQuestion("bw2", "Pick the ocean animal with the LARGEST body length:", listOf(
            BiggestOption("Blue whale", 30.0, "~30 m"), BiggestOption("Orca", 9.0, "~9 m"), BiggestOption("Great white shark", 6.0, "~6 m"), BiggestOption("Manta ray", 7.0, "~7 m width")
        ), "NOAA Marine Species length references"),
        BiggestQuestion("bw3", "Pick the monument that stands TALLEST:", listOf(
            BiggestOption("Statue of Unity (India)", 182.0, "182 m"), BiggestOption("Statue of Liberty (w/ pedestal)", 93.0, "93 m"), BiggestOption("Christ the Redeemer", 38.0, "38 m"), BiggestOption("Colosseum", 48.0, "48 m")
        ), "Official architectural heights"),
        BiggestQuestion("bw4", "Pick the country with the LARGEST total land area:", listOf(
            BiggestOption("Brazil", 8.51, "8.51M km²"), BiggestOption("India", 3.29, "3.29M km²"), BiggestOption("Japan", 0.38, "0.38M km²"), BiggestOption("France", 0.64, "0.64M km²")
        ), "World Bank / UN surface area tables"),
        BiggestQuestion("bw5", "Pick the planet with the LARGEST diameter:", listOf(
            BiggestOption("Jupiter", 139820.0, "139,820 km"), BiggestOption("Saturn", 116460.0, "116,460 km"), BiggestOption("Neptune", 49244.0, "49,244 km"), BiggestOption("Earth", 12742.0, "12,742 km")
        ), "NASA Planetary Fact Sheet"),
        BiggestQuestion("bw6", "Pick the river with the LONGEST total length:", listOf(
            BiggestOption("Nile", 6650.0, "~6,650 km"), BiggestOption("Mississippi", 3766.0, "~3,766 km"), BiggestOption("Danube", 2850.0, "~2,850 km"), BiggestOption("Thames", 346.0, "346 km")
        ), "USGS / Encyclopedia Britannica river lengths"),
        BiggestQuestion("bw7", "Pick the animal with the FASTEST top sprint/dive speed:", listOf(
            BiggestOption("Peregrine falcon (dive)", 389.0, "389 km/h"), BiggestOption("Cheetah (sprint)", 120.0, "120 km/h"), BiggestOption("Sailfish", 110.0, "110 km/h"), BiggestOption("Ostrich", 70.0, "70 km/h")
        ), "National Geographic speed tables"),
        BiggestQuestion("bw8", "Pick the fruit typically highest in Vitamin C per 100g:", listOf(
            BiggestOption("Guava", 228.0, "228 mg"), BiggestOption("Kiwi", 93.0, "93 mg"), BiggestOption("Orange", 53.0, "53 mg"), BiggestOption("Apple", 4.6, "4.6 mg")
        ), "USDA FoodData Central"),
        BiggestQuestion("bw9", "Pick the tower with the GREATEST roof/tip height:", listOf(
            BiggestOption("Tokyo Skytree", 634.0, "634 m"), BiggestOption("CN Tower", 553.0, "553 m"), BiggestOption("Eiffel Tower", 330.0, "330 m"), BiggestOption("Space Needle", 184.0, "184 m")
        ), "CTBUH official heights"),
        BiggestQuestion("bw10", "Pick the movie with the LONGEST theatrical runtime:", listOf(
            BiggestOption("Avengers: Endgame", 181.0, "181 min"), BiggestOption("Oppenheimer", 180.0, "180 min"), BiggestOption("Interstellar", 169.0, "169 min"), BiggestOption("Parasite", 132.0, "132 min")
        ), "Official studio theatrical runtimes"),
        BiggestQuestion("bw11", "Pick the mountain with the HIGHEST summit elevation:", listOf(
            BiggestOption("Kilimanjaro", 5895.0, "5,895 m"), BiggestOption("Mont Blanc", 4808.0, "4,808 m"), BiggestOption("Mount Fuji", 3776.0, "3,776 m"), BiggestOption("Matterhorn", 4478.0, "4,478 m")
        ), "Geographical elevation surveys"),
        BiggestQuestion("bw12", "Pick the instrument with the MOST strings (standard):", listOf(
            BiggestOption("Concert Harp", 47.0, "47"), BiggestOption("12-String Guitar", 12.0, "12"), BiggestOption("Mandolin", 8.0, "8"), BiggestOption("Violin", 4.0, "4")
        ), "Standard orchestral instrument specs"),
        BiggestQuestion("bw13", "Pick the tree species known to reach the GREATEST height:", listOf(
            BiggestOption("Coast Redwood", 115.9, "115.9 m"), BiggestOption("Giant Sequoia", 94.9, "94.9 m"), BiggestOption("Coconut Palm", 30.0, "~30 m"), BiggestOption("Weeping Willow", 25.0, "~25 m")
        ), "National Park Service tree records (Hyperion)"),
        BiggestQuestion("bw14", "Pick the sport with the BIGGEST regulation field/court area:", listOf(
            BiggestOption("Cricket (MCG/avg ground)", 18000.0, "~18,000 m²"), BiggestOption("Football / Soccer", 7140.0, "~7,140 m²"), BiggestOption("Basketball court", 420.0, "420 m²"), BiggestOption("Tennis singles court", 195.6, "196 m²")
        ), "International sports federations"),
        BiggestQuestion("bw15", "Pick the bridge with the LONGEST main suspension span:", listOf(
            BiggestOption("1915 Çanakkale Bridge", 2023.0, "2,023 m"), BiggestOption("Akashi Kaikyo Bridge", 1991.0, "1,991 m"), BiggestOption("Golden Gate Bridge", 1280.0, "1,280 m"), BiggestOption("Brooklyn Bridge", 486.0, "486 m")
        ), "Civil engineering span records"),
        BiggestQuestion("bw16", "Pick the Indian/global film released EARLIEST in years (most years ago = BIGGEST age):", listOf(
            BiggestOption("Manichitrathazhu (age)", 33.0, "1993"), BiggestOption("Dilwale Dulhania Le Jayenge", 31.0, "1995"), BiggestOption("Spirited Away", 25.0, "2001"), BiggestOption("Drishyam", 13.0, "2013")
        ), "Original theatrical release years"),
        BiggestQuestion("bw17", "Pick the planet taking the LONGEST time (Earth years) to orbit the Sun:", listOf(
            BiggestOption("Neptune", 164.8, "164.8 yrs"), BiggestOption("Uranus", 84.0, "84.0 yrs"), BiggestOption("Saturn", 29.5, "29.5 yrs"), BiggestOption("Mars", 1.88, "1.9 yrs")
        ), "NASA orbital period tables"),
        BiggestQuestion("bw18", "Pick the waterfall with the TALLEST unbroken drop height:", listOf(
            BiggestOption("Angel Falls", 979.0, "979 m"), BiggestOption("Victoria Falls", 108.0, "108 m"), BiggestOption("Niagara Falls", 51.0, "51 m"), BiggestOption("Athirappilly Falls", 24.0, "24 m")
        ), "World Waterfall Database"),
        BiggestQuestion("bw19", "Pick the animal with the LONGEST typical natural lifespan:", listOf(
            BiggestOption("Galapagos Tortoise", 150.0, "~150 yrs"), BiggestOption("Asian Elephant", 60.0, "~60 yrs"), BiggestOption("Golden Eagle", 30.0, "~30 yrs"), BiggestOption("House Cat", 15.0, "~15 yrs")
        ), "Zoological lifespan medians"),
        BiggestQuestion("bw20", "Pick the country with the MOST official spoken languages or island count — Most islands!:", listOf(
            BiggestOption("Sweden", 267570.0, "267,570"), BiggestOption("Indonesia", 17508.0, "17,508"), BiggestOption("Japan", 14125.0, "14,125"), BiggestOption("United Kingdom", 6289.0, "~6,289")
        ), "Statistics Sweden / official maritime tallies"),
        BiggestQuestion("bw21", "Pick the desert with the LARGEST total area (Antarctic is largest; pick among hot sandy/arid ones):", listOf(
            BiggestOption("Sahara", 9.2, "9.2M km²"), BiggestOption("Arabian Desert", 2.33, "2.3M km²"), BiggestOption("Gobi Desert", 1.3, "1.3M km²"), BiggestOption("Mojave Desert", 0.12, "0.12M km²")
        ), "USGS desert areas"),
        BiggestQuestion("bw22", "Pick the chess piece with the HIGHEST classic material value:", listOf(
            BiggestOption("Queen", 9.0, "9 pts"), BiggestOption("Rook", 5.0, "5 pts"), BiggestOption("Bishop", 3.0, "3 pts"), BiggestOption("Pawn", 1.0, "1 pt")
        ), "Standard FIDE / chess teaching values"),
        BiggestQuestion("bw23", "Pick the mammal with the HIGHEST resting heart rate (beats/min):", listOf(
            BiggestOption("Pygmy Shrew", 1200.0, "~1,200 bpm"), BiggestOption("House Mouse", 600.0, "~600 bpm"), BiggestOption("Domestic Dog", 90.0, "~90 bpm"), BiggestOption("African Elephant", 30.0, "~30 bpm")
        ), "Comparative mammal physiology"),
        BiggestQuestion("bw24", "Pick the city sitting at the HIGHEST elevation above sea level:", listOf(
            BiggestOption("La Paz (Bolivia)", 3650.0, "3,650 m"), BiggestOption("Bogota", 2640.0, "2,640 m"), BiggestOption("Denver", 1609.0, "1,609 m"), BiggestOption("Tokyo", 40.0, "40 m")
        ), "Municipal elevation data"),
        BiggestQuestion("bw25", "Pick the language with the MOST total words/speakers — Most native speakers!:", listOf(
            BiggestOption("Mandarin Chinese", 940.0, "~940M native"), BiggestOption("Spanish", 486.0, "~486M native"), BiggestOption("English", 380.0, "~380M native"), BiggestOption("French", 74.0, "~74M native")
        ), "Ethnologue native speaker tiers"),
        BiggestQuestion("bw26", "Pick the organ in the human body that weighs the MOST:", listOf(
            BiggestOption("Skin", 4000.0, "~4 kg"), BiggestOption("Liver", 1500.0, "~1.5 kg"), BiggestOption("Brain", 1350.0, "~1.35 kg"), BiggestOption("Heart", 300.0, "~0.3 kg")
        ), "Standard anatomy adult averages"),
        BiggestQuestion("bw27", "Pick the metal with the HIGHEST melting point:", listOf(
            BiggestOption("Tungsten", 3422.0, "3,422°C"), BiggestOption("Iron", 1538.0, "1,538°C"), BiggestOption("Gold", 1064.0, "1,064°C"), BiggestOption("Aluminum", 660.0, "660°C")
        ), "IUPAC periodic element properties"),
        BiggestQuestion("bw28", "Pick the ocean bay/sea covering the LARGEST surface area:", listOf(
            BiggestOption("Philippine Sea", 5.69, "5.69M km²"), BiggestOption("Mediterranean Sea", 2.5, "2.5M km²"), BiggestOption("Red Sea", 0.44, "0.44M km²"), BiggestOption("Black Sea", 0.44, "0.44M km²")
        ), "IHO marine boundary datasets"),
        BiggestQuestion("bw29", "Pick the constellation covering the MOST square degrees in the night sky:", listOf(
            BiggestOption("Hydra", 1303.0, "1,303 deg²"), BiggestOption("Ursa Major", 1280.0, "1,280 deg²"), BiggestOption("Orion", 594.0, "594 deg²"), BiggestOption("Crux (Southern Cross)", 68.0, "68 deg²")
        ), "IAU constellation solid angles"),
        BiggestQuestion("bw30", "Pick the element MOST abundant in Earth's atmosphere by percentage:", listOf(
            BiggestOption("Nitrogen", 78.0, "78%"), BiggestOption("Oxygen", 21.0, "21%"), BiggestOption("Argon", 0.93, "0.93%"), BiggestOption("Carbon Dioxide", 0.04, "0.04%")
        ), "NOAA atmospheric composition")
    )
}
