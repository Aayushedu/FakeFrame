package com.fakeframes.game.games

import androidx.compose.runtime.Immutable

@Immutable
data class HowToPlaySpec(
    val steps: List<String>,
    val scoringPills: List<Pair<String, String>>,
    val twist: String,
    val goal: String = ""
)

@Immutable
data class GameDefinition(
    val id: String,
    val ruleNumber: Int,
    val title: String,
    val oneLiner: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val durationMinutes: Int,
    val category: GameCategory,
    val maxContentLevel: ContentLevel = ContentLevel.CHILL,
    val isNew: Boolean,
    val supportsTwoPlayerSplit: Boolean = false,
    val requiresMic: Boolean = false,
    val route: String,
    val engine: EngineKind,
    val howToPlay: HowToPlaySpec
) {
    val durationLabel: String get() = "~$durationMinutes min"
    val legacyCategoryLabel: String get() = category.label

    fun matchesFilters(
        query: String,
        categoryFilter: GameCategory?,
        playersTonight: Int,
        level: ContentLevel
    ): Boolean {
        if (categoryFilter != null && category != categoryFilter) return false
        if (playersTonight !in minPlayers..maxPlayers) return false
        if (!level.allows(maxContentLevel)) return false
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && !title.contains(trimmed, ignoreCase = true) && !oneLiner.contains(trimmed, ignoreCase = true)) {
            return false
        }
        return true
    }
}

/**
 * Single data-driven registry covering all 49 Fake Frame Party Pack games (#1-#49),
 * reconciling Fake Frame's top-performing existing modes cleanly with the 49-game rules.
 */
private val basePartyGames: List<GameDefinition> = listOf(
    GameDefinition(
        id = "two_truths",
        ruleNumber = 1,
        title = "Two Truths and a Lie",
        oneLiner = "Classic 3 statements or prompt-liar storytelling bluff.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "two_truths",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Choose Classic (2 truths + 1 lie) or Prompt Liar mode.",
                "Players tell or enter their clues privately behind handoff screens.",
                "Ask follow-ups aloud, then spot the fake privately.",
                "Reveal who got fooled and earn points."
            ),
            scoringPills = listOf("+1" to "Spot lie", "+1" to "Fooled <50%", "+2" to "Undetected"),
            twist = "Switch cleanly between Classic 3-Statement and Prompt Liar mode anytime in setup."
        )
    ),
    GameDefinition(
        id = "secret_scale",
        ruleNumber = 2,
        title = "Spectrum Clue",
        oneLiner = "Give one clue so your team dials the hidden 0-100 spot.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 20,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "secret_scale",
        engine = EngineKind.DIAL_GRID,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "One player secretly sees a target between two opposite words.",
                "They give one word or short phrase (no numbers or colors).",
                "The team discusses and drags the dial needle together.",
                "Lock in and reveal the band—closer means more points."
            ),
            scoringPills = listOf("4" to "Bullseye", "3" to "Close", "2" to "Near"),
            twist = "Hot take mode: switch to Movies deck so every clue can be a film!"
        )
    ),
    GameDefinition(
        id = "wrong_answers",
        ruleNumber = 3,
        title = "Wrong Answers Only",
        oneLiner = "Blurts must be real items and strictly wrong inside 4 seconds.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 10,
        category = GameCategory.QUICK,
        isNew = false,
        route = "wrong_answers",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read an obvious question before the countdown ring empties.",
                "Say a real, clearly wrong item before time hits zero.",
                "No repeating answers or giving the real answer.",
                "Correct answers, pauses, or timeouts cost one life heart."
            ),
            scoringPills = listOf("3" to "Hearts", "4s" to "Clock", "+1" to "Double life"),
            twist = "Every 5th question is a Double Life card: nail it to win back a lost heart!"
        )
    ),
    GameDefinition(
        id = "hot_bomb",
        ruleNumber = 4,
        title = "Category Fuse (Hot Bomb)",
        oneLiner = "Name an item and toss the hidden timer before BOOM!",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 10,
        category = GameCategory.QUICK,
        isNew = false,
        supportsTwoPlayerSplit = true,
        route = "hot_bomb",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "A category appears and an invisible monotonic timer ticks down.",
                "Name a valid unrepeated item, then tap Pass immediately.",
                "Wait for the accelerating ember ticks in the final seconds.",
                "Whoever holds the phone at BOOM takes the blast."
            ),
            scoringPills = listOf("3" to "Lives", "10-30s" to "Hidden", "2P" to "Split duel"),
            twist = "Toggle 2P Split Duel for full half-and-half tabletop play!"
        )
    ),
    GameDefinition(
        id = "answer_or_penalty",
        ruleNumber = 5,
        title = "Answer or Penalty",
        oneLiner = "Answer honestly or take the group's silly harmless penalty.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 20,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_card/answer_or_penalty",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Draw a question card tuned to Chill or Spicy level.",
                "Choose freely: Answer honestly OR take the group penalty.",
                "Use up to 2 free judgment-free skips per player.",
                "Score 1 point regardless of choice so play stays relaxed."
            ),
            scoringPills = listOf("+1" to "Every turn", "2" to "Free skips", "Badge" to "Wild Card"),
            twist = "Once per game you can Pass It On—sending your question to another player!"
        )
    ),
    GameDefinition(
        id = "truth_or_challenge",
        ruleNumber = 6,
        title = "Truth or Challenge",
        oneLiner = "Pick truth, safe challenge, or the built-in Safe Alternative.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 25,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = false,
        route = "game_card/truth_or_challenge",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pick Truth or Challenge on your turn.",
                "Complete it, take the Safe Alternative, or use a Free Skip.",
                "The group gives a thumbs-up when finished within 60 seconds.",
                "Play 3 turns each; highest friendly score wins."
            ),
            scoringPills = listOf("+1" to "Completed", "+2" to "Fast 60s", "6th" to "Group task"),
            twist = "Every 6th turn deals a Group Challenge that everyone performs together!"
        )
    ),
    GameDefinition(
        id = "fact_fiction",
        ruleNumber = 7,
        title = "Real or Made Up",
        oneLiner = "Every crew player reads a real fact while one Inventor bluffs.",
        minPlayers = 3,
        maxPlayers = 15,
        durationMinutes = 20,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "fact_fiction",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pass the phone: Crew players read real verified facts on a topic.",
                "The Inventor sees only the topic and invents a believable fact.",
                "Everyone reads aloud and answers one follow-up question.",
                "Vote who made theirs up, then reveal the verified truth!"
            ),
            scoringPills = listOf("+1" to "Catch fake", "+1" to "Per fooled", "0" to "If swept"),
            twist = "Source verification notes appear on reveal for real 'no way!' moments."
        )
    ),
    GameDefinition(
        id = "secret_pattern",
        ruleNumber = 8,
        title = "Secret Pattern",
        oneLiner = "Test words aloud against a hidden rule before guessing.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_bluff/secret_pattern",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "The Rule Holder privately reads the hidden pattern (e.g. double letters).",
                "Players take turns naming examples; Holder taps Fits or No.",
                "Guess the rule instead of giving an example when confident.",
                "Wrong guesses cost next turn; 12 examples reveals the rule."
            ),
            scoringPills = listOf("+3" to "Solve rule", "+1" to "Holder/miss", "12" to "Clue cap"),
            twist = "Mystery Rule toggle hides the pattern name and shows only Fits-words!"
        )
    ),
    GameDefinition(
        id = "letter_sprint",
        ruleNumber = 9,
        title = "Letter Sprint",
        oneLiner = "Be first in the room to shout a valid item starting with the letter.",
        minPlayers = 2,
        maxPlayers = 12,
        durationMinutes = 10,
        category = GameCategory.QUICK,
        isNew = true,
        route = "game_quick/letter_sprint",
        engine = EngineKind.QUICK_FIRE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Reveal a random category and starting letter (never Q, X, or Z).",
                "First player to shout a valid word scores immediately.",
                "Challenge doubtful answers; host calls 10-second majority vote.",
                "First to 7 points (or leader after 10 rounds) wins."
            ),
            scoringPills = listOf("+1" to "Valid shout", "+2" to "6+ letters", "7" to "To win"),
            twist = "Long Word bonus: answers with 6 or more letters earn +2 points!"
        )
    ),
    GameDefinition(
        id = "guess_identity",
        ruleNumber = 10,
        title = "Guess My Identity",
        oneLiner = "Ask yes-or-no questions to uncover your secret character.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 20,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_bluff/guess_identity",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Hold screen out toward the room so everyone else sees your identity.",
                "Ask a Yes/No question—keep going on Yes, rotate on No.",
                "Guess aloud when ready; a wrong final guess costs 1 point.",
                "Play 2 turns per player across mixed categories."
            ),
            scoringPills = listOf("3-Q" to "Min 1 pt", "-1" to "Wrong guess", "1" to "Hint card"),
            twist = "Fewer questions used earns up to 3 pts; once per turn ask a 1-word hint!"
        )
    ),
    GameDefinition(
        id = "team_performance",
        ruleNumber = 11,
        title = "Team Performance",
        oneLiner = "Describe, Draw, Mime, Hum, or use 3-words-only per round.",
        minPlayers = 4,
        maxPlayers = 12,
        durationMinutes = 25,
        category = GameCategory.TEAMS,
        isNew = true,
        route = "game_team/team_performance",
        engine = EngineKind.TEAM_TIMER,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Split into 2 or 3 teams and lock the current performance method.",
                "Play 45 seconds: Speak, Draw on-screen, Mime, Hum, or 3 Words.",
                "Tap Correct (+1) for every guess; one tactical Pass is free per turn.",
                "Highest team score after everyone performs wins."
            ),
            scoringPills = listOf("+1" to "Per guess", "45s" to "Turn clock", "5" to "Methods"),
            twist = "Mix-Up toggle swaps the performance method halfway through the clock!"
        )
    ),
    GameDefinition(
        id = "either_or",
        ruleNumber = 12,
        title = "Either/Or",
        oneLiner = "Point together on three—rebel minorities can optionally score.",
        minPlayers = 2,
        maxPlayers = 15,
        durationMinutes = 15,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_card/either_or",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Two choices appear—think fast while the host counts to three.",
                "Everyone points (or taps on pass voting) at the exact same moment.",
                "One player briefly defends their pick—no forced reveals.",
                "Optional Rebel mode awards +1 to minority picks."
            ),
            scoringPills = listOf("0" to "Casual vibe", "+1" to "Rebel mode", "+1" to "Hot seat"),
            twist = "Hot Seat round lets one player predict the room majority for +1!"
        )
    ),
    GameDefinition(
        id = "budget_draft",
        ruleNumber = 13,
        title = "Budget Draft",
        oneLiner = "Fast \$20 2P squad draft OR 100-coin multi-player secret auction.",
        minPlayers = 2,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.VOTES,
        isNew = false,
        supportsTwoPlayerSplit = true,
        route = "budget_draft",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pick Classic \$20 Draft (fast 2P build) or 100-Coin Secret Auction.",
                "Draft items inside budget across categories without overspending.",
                "Pitch your squad to the room once every pick is locked.",
                "Room votes on the strongest lineup to award points."
            ),
            scoringPills = listOf("\$20" to "2P Classic", "100c" to "Secret bid", "+5" to "Best pitch"),
            twist = "Auction mode adds +0.1 bonus per unspent coin and a Wildcard swap!"
        )
    ),
    GameDefinition(
        id = "stopwatch",
        ruleNumber = 14,
        title = "Internal Stopwatch",
        oneLiner = "Run a hidden clock to the target while an Odd Player guesses.",
        minPlayers = 3,
        maxPlayers = 20,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "stopwatch",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pass the phone: Crew sees a target second; Odd Player gets decoy/blind.",
                "Tap Start, count silently, and tap Stop with no live digits visible.",
                "Review everyone's stopped times together on the timeline.",
                "Vote out the Odd Player to earn crew points."
            ),
            scoringPills = listOf("+2" to "Closest", "+1" to "Spot Odd", "+3" to "Undetected"),
            twist = "No-talking rule during active blind timing keeps everyone honest!"
        )
    ),
    GameDefinition(
        id = "intensity_scale",
        ruleNumber = 15,
        title = "Secret Scale (1-10 Lineup)",
        oneLiner = "Act out your secret 1-10 intensity so one Sorter orders everyone.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_dial/intensity_scale",
        engine = EngineKind.DIAL_GRID,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "App picks one Sorter; everyone else secretly views a unique number 1-10.",
                "Read the reaction scenario (e.g. 'Spider in your shoe').",
                "Each player acts out that reaction at their secret intensity.",
                "Sorter arranges players from lowest (1) to highest (10)."
            ),
            scoringPills = listOf("+1" to "Exact slot", "+1" to "Off by <=1", "0" to "Wrong end"),
            twist = "Silent Round toggle limits acting purely to facial expressions!"
        )
    ),
    GameDefinition(
        id = "hidden_rating",
        ruleNumber = 16,
        title = "Hidden Rating",
        oneLiner = "Name 3 things you rate at N/10 while others guess the number.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_bluff/hidden_rating",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "The Rater taps Reveal-Hold to pick or draw a secret rating (1 to 10).",
                "They name 3 movies, snacks, or habits they personally score that way.",
                "Other players lock in their secret 1-10 guesses.",
                "Reveal the rating: exact guess gets 3 points, off by 1 earns 1."
            ),
            scoringPills = listOf("+3" to "Exact", "+1" to "Off by 1", "+1" to "Rater/miss"),
            twist = "Hold-to-peek secret rating hides immediately the moment your thumb lifts!"
        )
    ),
    GameDefinition(
        id = "deep_questions",
        ruleNumber = 17,
        title = "Deep Questions",
        oneLiner = "Meaningful, pressure-free 3-tier conversation with zero scores.",
        minPlayers = 2,
        maxPlayers = 10,
        durationMinutes = 20,
        category = GameCategory.TALK,
        isNew = true,
        route = "game_card/deep_questions",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Start at Level 1 (Light) and warm up toward Level 2 and Level 3.",
                "Answer honestly at your own pace—skip anytime with zero awkwardness.",
                "Use the Swap card option to pass a prompt to the next friend.",
                "Finish with a built-in Gratitude card."
            ),
            scoringPills = listOf("Zero" to "No points", "3" to "Depth tiers", "Safe" to "Skip freely"),
            twist = "Always Chill-safe with a Swap card action and gentle gratitude finale."
        )
    ),
    GameDefinition(
        id = "never_have_i_ever",
        ruleNumber = 18,
        title = "Never Have I Ever",
        oneLiner = "Put a finger down (starting at 5) for true confessions—zero drinks.",
        minPlayers = 3,
        maxPlayers = 15,
        durationMinutes = 20,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_card/never_have_i_ever",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Everyone starts with 5 life fingers.",
                "Read 'Never have I ever...'—anyone who has done it loses 1 finger.",
                "Tap matching players on screen; explaining stories is optional.",
                "Last player holding fingers wins (or compare after 15 cards)."
            ),
            scoringPills = listOf("5" to "Fingers", "Safe" to "Zero drinks", "15" to "Card deck"),
            twist = "Chill bank stays family-friendly; Spicy only unlocks when chosen."
        )
    ),
    GameDefinition(
        id = "likely",
        ruleNumber = 19,
        title = "Most Likely",
        oneLiner = "Vote privately or point on three to crown tonight's prompt.",
        minPlayers = 3,
        maxPlayers = 15,
        durationMinutes = 15,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = false,
        route = "likely",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read a 'Who is most likely to...' prompt (replace freely before votes).",
                "Pass the phone for secret single-tap votes.",
                "Results animate bars cleanly and drop a Crown badge on top votes.",
                "Winner shares a quick story or takes the group penalty."
            ),
            scoringPills = listOf("Crown" to "Most voted", "1x" to "Self-vote", "Fair" to "Tie-safe"),
            twist = "Animated VoteResults bar chart + once-per-game self-defense vote!"
        )
    ),
    GameDefinition(
        id = "choose_one",
        ruleNumber = 20,
        title = "Choose One",
        oneLiner = "Tough dilemmas—minority picks score courage points after debates.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 15,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_vote/choose_one",
        engine = EngineKind.VOTING,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read two tough dilemma options aloud.",
                "Everyone votes Option A or Option B privately.",
                "Debate briefly—Switch toggle allows one side change!",
                "Reveal totals together; minority side earns +1 courage point."
            ),
            scoringPills = listOf("+1" to "Minority", "Switch" to "Optional", "2" to "Tough sides"),
            twist = "Switch phase lets persuasive debaters flip one hesitant friend before reveal!"
        )
    ),
    GameDefinition(
        id = "village_mystery",
        ruleNumber = 21,
        title = "Village Mystery",
        oneLiner = "Wolves hunt at night while Seer, Healer & Villagers vote by day.",
        minPlayers = 5,
        maxPlayers = 15,
        durationMinutes = 30,
        category = GameCategory.ROLES,
        isNew = true,
        route = "game_role/village_mystery",
        engine = EngineKind.HIDDEN_ROLE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Private Night pass: every alive player views & confirms so Wolves stay hidden.",
                "Wolves mark a target, Seer checks a player, Healer saves one.",
                "Day breaks: announce who fell (or safe!), debate for 3 minutes, then vote.",
                "Villagers win when Wolves are gone; Wolves win at parity."
            ),
            scoringPills = listOf("1/4" to "Wolves", "Night" to "Uniform pass", "Day" to "3m vote"),
            twist = "Uniform night pass hides power roles by timing—plus Fog Night hides Seer results until dawn!"
        )
    ),
    GameDefinition(
        id = "city_undercover",
        ruleNumber = 22,
        title = "City Undercover",
        oneLiner = "Spies, Detective & Bodyguard clash—plus secret Citizen side missions.",
        minPlayers = 6,
        maxPlayers = 15,
        durationMinutes = 30,
        category = GameCategory.ROLES,
        isNew = true,
        route = "game_role/city_undercover",
        engine = EngineKind.HIDDEN_ROLE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pass privately at Night so Spies, Detective, and Bodyguard act silently.",
                "Citizens receive a harmless secret task (e.g. 'say banana casually').",
                "Discuss suspicions in Day phase and vote; re-vote once on ties.",
                "Remove all Spies for Citizens to win!"
            ),
            scoringPills = listOf("+1" to "Win side", "+1" to "Side task", "2x" to "Tie revote"),
            twist = "Secret Citizen Missions reward +1 stealth bonus point for goofy stealth tasks!"
        )
    ),
    GameDefinition(
        id = "rapid_duel",
        ruleNumber = 23,
        title = "Rapid Duel",
        oneLiner = "50/50 split-screen showdown—toss the glowing orb before 4s runs out.",
        minPlayers = 2,
        maxPlayers = 12,
        durationMinutes = 5,
        category = GameCategory.QUICK,
        isNew = true,
        supportsTwoPlayerSplit = true,
        route = "game_quick/rapid_duel",
        engine = EngineKind.QUICK_FIRE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Place the phone flat between two facing players (50/50 split screen).",
                "Player holding the glowing orb names a category item under 4 seconds.",
                "Tap your half to fire the orb across—repeats or stalls lose the point.",
                "Best of 5 points wins; champion stays for next challenger."
            ),
            scoringPills = listOf("First to 3" to "Best of 5", "-0.3s" to "Speed up", "50/50" to "Split pad"),
            twist = "Every clean pass trims 0.3s off the next clock—full dual rotated tabletop view!"
        )
    ),
    GameDefinition(
        id = "forbidden",
        ruleNumber = 24,
        title = "Forbidden Clues",
        oneLiner = "Get your team to say the target without any banned words or gestures.",
        minPlayers = 2,
        maxPlayers = 12,
        durationMinutes = 20,
        category = GameCategory.TEAMS,
        isNew = false,
        route = "forbidden",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Describe the big target word without saying any red forbidden words.",
                "No rhyming hints, spelling out letters, or pointing gestures.",
                "Teammate taps Got It (+1), Skip (3 free cap), or Buzz! Forbidden (-1).",
                "Highest team total after each player goes once wins."
            ),
            scoringPills = listOf("+1" to "Guessed", "-1/0" to "Buzz rule", "3" to "Skip cap"),
            twist = "Choose Strict Buzz (-1 pt) or Casual (0 pts) in setup—48 curated cards!"
        )
    ),
    GameDefinition(
        id = "three_round_charades",
        ruleNumber = 25,
        title = "Three-Round Charades",
        oneLiner = "Same player-written word pool played via Speak, Mime, then One Word.",
        minPlayers = 4,
        maxPlayers = 12,
        durationMinutes = 30,
        category = GameCategory.TEAMS,
        isNew = true,
        route = "game_team/three_round_charades",
        engine = EngineKind.TEAM_TIMER,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Each player secretly writes 3 words or inside jokes into one pool.",
                "Round 1: Speak freely without naming the word (45s turns).",
                "Round 2: Mime only! Round 3: Say ONE single word only.",
                "Reshuffle the exact same words between rounds until total wins."
            ),
            scoringPills = listOf("+1" to "Word won", "45s" to "Turn", "3x" to "Same pool"),
            twist = "Private 3-word setup creates hilarious inside callbacks by Round 3!"
        )
    ),
    GameDefinition(
        id = "forehead",
        ruleNumber = 26,
        title = "Forehead Guessing",
        oneLiner = "Screen on forehead—friends yell clues while you guess or skip.",
        minPlayers = 2,
        maxPlayers = 12,
        durationMinutes = 15,
        category = GameCategory.TEAMS,
        isNew = false,
        route = "forehead",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Hold phone landscape/outward against your forehead.",
                "Room shouts clues without saying any word on screen.",
                "Tap (or optional tilt) Correct for +1 or Skip to advance.",
                "Highest total after everyone plays once wins."
            ),
            scoringPills = listOf("+1" to "Guessed", "60s" to "Round", "Packs" to "Movies/Mix"),
            twist = "Draws verified offline Movies, Actors & Characters—plus optional tilt cue!"
        )
    ),
    GameDefinition(
        id = "couple_connection",
        ruleNumber = 27,
        title = "Couple Connection",
        oneLiner = "Shared-screen face-to-face meaningful prompts with follow-ups.",
        minPlayers = 2,
        maxPlayers = 4,
        durationMinutes = 20,
        category = GameCategory.TALK,
        isNew = true,
        supportsTwoPlayerSplit = true,
        route = "game_card/couple_connection",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pick Light or Meaningful Chill prompts (always consensual & safe).",
                "Discuss aloud or swap to a 2P split face-to-face view.",
                "Tap Reveal Follow-up for a suggested deeper bonus question.",
                "End with picking the answer that surprised each other most."
            ),
            scoringPills = listOf("0" to "Zero score", "Chill" to "Always safe", "Follow" to "Bonus Q"),
            twist = "Tabletop Flip toggle mirrors the prompt upright for both facing players!"
        )
    ),
    GameDefinition(
        id = "open_table",
        ruleNumber = 28,
        title = "Open Table",
        oneLiner = "30s timed turns, friendly moderator guardrails & Good Point tokens.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 20,
        category = GameCategory.TALK,
        isNew = true,
        route = "game_card/open_table",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Draw a big 'what do you think?' discussion prompt.",
                "Each player gets a clean 30-second speaking turn.",
                "Moderator keeps conversation warm (tap 'Be kind' pause anytime).",
                "Award 1 'Good point' token to someone else each round!"
            ),
            scoringPills = listOf("30s" to "Mic turn", "+1" to "Token", "Best" to "Voice crown"),
            twist = "Includes a one-tap 'Be kind' timer pause and Best Voice award."
        )
    ),
    GameDefinition(
        id = "know_my_favorites",
        ruleNumber = 29,
        title = "Know My Favorites",
        oneLiner = "Subject picks a secret favorite while friends race to match it.",
        minPlayers = 2,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.TALK,
        isNew = true,
        route = "game_card/know_my_favorites",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pick one Subject player and reveal a category (e.g. Comfort food).",
                "Subject secretly types their answer; others say or enter guesses.",
                "Reveal the Subject's answer—each match scores 1 point!",
                "Rotate after 5 prompts until everyone has been Subject."
            ),
            scoringPills = listOf("+1" to "Match", "+2" to "Least fav", "5" to "Prompts/Sub"),
            twist = "Round 5 flips to 'Least Favorite' where matching scores double points!"
        )
    ),
    GameDefinition(
        id = "estimate_and_vote",
        ruleNumber = 30,
        title = "Estimate and Vote",
        oneLiner = "Submit secret numeric guesses and spot who missed furthest.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_bluff/estimate_and_vote",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read a verifiable numeric trivia question aloud.",
                "Everyone privately enters a number estimate.",
                "View all estimates and vote for the one furthest from reality.",
                "Reveal the sourced answer: closest scores +3, outlier catch +1."
            ),
            scoringPills = listOf("+3" to "Closest", "+1" to "Furthest vote", "Verified" to "Sources"),
            twist = "Two ways to win: nail real knowledge OR spot the wild outlier guess!"
        )
    ),
    GameDefinition(
        id = "bluff_trivia",
        ruleNumber = 31,
        title = "Bluff Trivia",
        oneLiner = "Write believable fake trivia answers to trick your friends.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 20,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_bluff/bluff_trivia",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Everyone reads the trivia question and secretly writes a fake answer.",
                "Exact truth duplicates are gently blocked & credited automatically.",
                "App shuffles all fakes with the real answer into A/B/C/D tiles.",
                "Vote the truth (+2) and earn +1 for every friend fooled!"
            ),
            scoringPills = listOf("+2" to "Find truth", "+1" to "Per fooled", "2x" to "Final round"),
            twist = "Final round doubles every truth & fooled-player point!"
        )
    ),
    GameDefinition(
        id = "comedy_vote",
        ruleNumber = 32,
        title = "Comedy Vote",
        oneLiner = "Submit anonymous funny punchlines and crown the best line.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 20,
        category = GameCategory.VOTES,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_vote/comedy_vote",
        engine = EngineKind.VOTING,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Each player secretly writes a short funny answer to the prompt.",
                "All punchlines appear shuffled anonymously (safe host filter included).",
                "Everyone secretly votes their favorite line (no self-votes).",
                "Winner gets +1 per vote plus a round winner bonus!"
            ),
            scoringPills = listOf("+1" to "Per vote", "+1" to "Win bonus", "Anon" to "Until end"),
            twist = "Keep prompts snappy—3 to 5 quick rounds works best on a shared phone!"
        )
    ),
    GameDefinition(
        id = "word_intruder",
        ruleNumber = 33,
        title = "Word Intruder",
        oneLiner = "One-word clue circles to expose the player without the word.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "game_intruder/word_intruder",
        engine = EngineKind.INTRUDER,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pass privately: Crew sees the secret word; Intruder sees nothing (or decoy).",
                "Go around twice giving ONE related clue word (no exact synonyms).",
                "Discuss and vote for the Intruder privately.",
                "If caught, the Intruder gets 1 final shot to guess the secret word!"
            ),
            scoringPills = listOf("+2" to "Catch Intruder", "+3" to "Undetected", "+2" to "Last guess"),
            twist = "Enable 'Decoy Similar Word' for harder, Sneaky-Spy deduction rounds!"
        )
    ),
    GameDefinition(
        id = "wink_murder",
        ruleNumber = 34,
        title = "Silent Assassin",
        oneLiner = "Deadly secret winks in a live circle—accuse with a second vote.",
        minPlayers = 4,
        maxPlayers = 20,
        durationMinutes = 20,
        category = GameCategory.ROLES,
        isNew = false,
        route = "wink_murder",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Deal Assassin (and optional Detective) via private pass cards.",
                "Put the phone down and talk in a circle—Assassin winks discreetly.",
                "Winked players wait 5 seconds silently, then drop out loudly.",
                "Accuse when confident (needs 1 seconder—wrong guess eliminates both!)."
            ),
            scoringPills = listOf("+1" to "Civilians", "+1" to "Assassin", "Safe" to "Wink only"),
            twist = "Optional Detective investigates suspects live—never touching, winking only!"
        )
    ),
    GameDefinition(
        id = "party_card_mix",
        ruleNumber = 35,
        title = "Party Card Mix",
        oneLiner = "Endless fast deck mixing Questions, Challenges, Songs & Mini-tasks.",
        minPlayers = 3,
        maxPlayers = 20,
        durationMinutes = 20,
        category = GameCategory.TOOLS,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_card/party_card_mix",
        engine = EngineKind.CARD_DECK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Draw the top card from a mixed visual card stack.",
                "Complete the prompt, take the group penalty, or use a Free Skip.",
                "Cards never repeat until the whole curated deck is played.",
                "Toggle optional +1 per card or keep it purely casual."
            ),
            scoringPills = listOf("+1" to "Per card", "2" to "Free skips", "Mix" to "5 types"),
            twist = "Weighted deck mixes Categories, Hum-a-song, Mini-dares & Questions endlessly!"
        )
    ),
    GameDefinition(
        id = "survey_showdown",
        ruleNumber = 36,
        title = "Survey Showdown",
        oneLiner = "Match what the room wrote—host merges near-twin answers.",
        minPlayers = 4,
        maxPlayers = 12,
        durationMinutes = 20,
        category = GameCategory.VOTES,
        isNew = true,
        route = "game_bluff/survey_showdown",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Each player secretly enters their top answer to a survey question.",
                "App lists all answers; Host taps similar phrasings to merge groups.",
                "You earn points equal to how many people matched your answer!",
                "Unique answers score 0—highest popularity score wins."
            ),
            scoringPills = listOf("N pts" to "Matches", "0" to "Unique", "Merge" to "Host tidy"),
            twist = "Live Room Survey uses your friends' exact brainwaves instead of stale surveys!"
        )
    ),
    GameDefinition(
        id = "biggest_wins",
        ruleNumber = 37,
        title = "Biggest Wins",
        oneLiner = "Pick the hidden highest real-world measurement from 4 choices.",
        minPlayers = 2,
        maxPlayers = 10,
        durationMinutes = 10,
        category = GameCategory.VOTES,
        isNew = true,
        supportsTwoPlayerSplit = true,
        route = "game_bluff/biggest_wins",
        engine = EngineKind.BLUFF_PICK,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "A measurable question appears (e.g. tallest tower, oldest city).",
                "Pick secretly from 4 options (all values hidden until reveal!).",
                "Compare everyone's picked item alongside real sourced numbers.",
                "Highest real-world value takes +2 points over 8 rounds."
            ),
            scoringPills = listOf("+2" to "Biggest", "2P" to "Supports 2P", "Facts" to "Verified"),
            twist = "Supports crisp 2-player head-to-head split picks OR group pass-and-tap!"
        )
    ),
    GameDefinition(
        id = "prove_it",
        ruleNumber = 38,
        title = "Name It Challenge (Prove It!)",
        oneLiner = "Escalate topic bids, hit Prove It! & race the 30s clock.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 20,
        category = GameCategory.QUICK,
        isNew = false,
        route = "prove_it",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Reveal a topic and bid how many items you can name.",
                "Next player raises the bid OR hits Challenge ('Prove It!').",
                "Bidder has 30 seconds (+1s per bid over 5) to name every promised item.",
                "Succeed to earn bid/match points; fail and Challenger scores!"
            ),
            scoringPills = listOf("+1/Bid" to "Success", "+1/+2" to "Challenger", "30s+" to "Clock"),
            twist = "Extra time twist: every bid above 5 adds +1 second to the proof timer!"
        )
    ),
    GameDefinition(
        id = "self_view_grid",
        ruleNumber = 39,
        title = "Self-View Grid",
        oneLiner = "Rate yourself on two upbeat traits—see how closely friends read you.",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 20,
        category = GameCategory.TALK,
        isNew = true,
        route = "game_dial/self_view_grid",
        engine = EngineKind.DIAL_GRID,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Subject secretly taps a spot on a positive 2-axis trait grid (1-10 x 1-10).",
                "Friends drag their guess markers on the same grid (no peeking!).",
                "Reveal Subject's dot alongside everyone's pins with distance scoring.",
                "Closest scores +3, Subject gets +1 per guess within 2 units!"
            ),
            scoringPills = listOf("+3/+2/+1" to "Closest", "+1" to "Subject <=2", "Kind" to "Upbeat traits"),
            twist = "Positive & neutral traits only (e.g. Organized vs Cozy, Early Bird vs Night Owl)."
        )
    ),
    GameDefinition(
        id = "codeword_teams",
        ruleNumber = 40,
        title = "Codeword Teams",
        oneLiner = "5x5 shared word board—Spymasters drop 1-word numeric clues.",
        minPlayers = 4,
        maxPlayers = 12,
        durationMinutes = 25,
        category = GameCategory.TEAMS,
        isNew = true,
        route = "game_team/codeword_teams",
        engine = EngineKind.TEAM_TIMER,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Toggle Spymaster Key privately behind a confirmation lock so only cluesters peek.",
                "Spymaster gives 1 word + number of matching board cards (e.g. 'Ocean 3').",
                "Team taps tiles: Own color continues; Neutral or Opponent ends turn!",
                "Hit the black Losing word and your team loses immediately."
            ),
            scoringPills = listOf("5x5" to "Grid", "Black" to "Instant loss", "Lock" to "Key shield"),
            twist = "Full-height responsive 5x5 grid with tactile card flips & Spymaster key shield!"
        )
    ),
    GameDefinition(
        id = "dont_say_same",
        ruleNumber = 41,
        title = "Match-Free Answers",
        oneLiner = "Count 3-2-1, shout aloud together—anyone matching loses a life.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 10,
        category = GameCategory.QUICK,
        isNew = false,
        route = "dont_say_same",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read the category and think silently during the 5s pulse.",
                "Count down 3-2-1 and everyone shouts ONE answer together.",
                "Host marks anyone who said the same word as someone else (-1 life).",
                "Includes Undo, Casual score, and simultaneous knockout rematch."
            ),
            scoringPills = listOf("3" to "Lives", "5s" to "Think", "+1" to "Same brain"),
            twist = "Optional 'Same Brain' bonus round rewards matching players instead!"
        )
    ),
    GameDefinition(
        id = "rare_answer",
        ruleNumber = 42,
        title = "Rare Answer",
        oneLiner = "Type a valid item nobody else in the room writes down.",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 15,
        category = GameCategory.QUICK,
        isNew = true,
        route = "game_quick/rare_answer",
        engine = EngineKind.QUICK_FIRE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Category appears—everyone enters a valid answer privately.",
                "Host merges accidental spelling twins on reveal.",
                "Unique valid answer earns 3 pts; shared by two earns 1 pt; 3+ earns 0.",
                "Invalid nonsense answers score 0 by majority check."
            ),
            scoringPills = listOf("+3" to "Unique", "+1" to "Pair", "0" to "Crowd"),
            twist = "Flip thinking from Survey Showdown: stand out cleanly instead of matching!"
        )
    ),
    GameDefinition(
        id = "prompt_impostor",
        ruleNumber = 43,
        title = "Similar Question Intruder",
        oneLiner = "Everyone answers similar questions aloud—spot the slight twist.",
        minPlayers = 3,
        maxPlayers = 20,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = false,
        route = "prompt_impostor",
        engine = EngineKind.STANDALONE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Pass privately: Crew gets Question A, Impostor gets tricky Question B.",
                "Write or speak answers while both questions stay hidden.",
                "Discuss whose answer sounds weirdly off-topic.",
                "Vote out the Intruder before both questions are revealed!"
            ),
            scoringPills = listOf("+1" to "Spot odd", "+2" to "Undetected", "0" to "Vote tie"),
            twist = "Includes both Private Entry & Speak-Aloud fast host mode!"
        )
    ),
    GameDefinition(
        id = "number_intruder",
        ruleNumber = 44,
        title = "Number Question Intruder",
        oneLiner = "Answer numeric questions privately; justify why your number fits!",
        minPlayers = 3,
        maxPlayers = 12,
        durationMinutes = 15,
        category = GameCategory.BLUFF,
        isNew = true,
        route = "game_intruder/number_intruder",
        engine = EngineKind.INTRUDER,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Crew gets numeric Question A; Intruder gets shifted numeric Question B.",
                "Everyone secretly enters a number.",
                "All numbers appear side-by-side WITHOUT questions shown yet.",
                "Debate outlier numbers and vote—vote ties give the Intruder victory!"
            ),
            scoringPills = listOf("+1" to "Catch odd", "+2" to "Intruder/Tie", "Hidden" to "Questions"),
            twist = "Tie votes always break in favor of the Intruder—so bluff confidently!"
        )
    ),
    GameDefinition(
        id = "word_link",
        ruleNumber = 45,
        title = "Word Link",
        oneLiner = "Chain real two-word compounds fast: Fire -> work -> book -> worm.",
        minPlayers = 2,
        maxPlayers = 10,
        durationMinutes = 10,
        category = GameCategory.QUICK,
        isNew = true,
        supportsTwoPlayerSplit = true,
        route = "game_quick/word_link",
        engine = EngineKind.QUICK_FIRE,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Starter word appears (e.g. 'Fire').",
                "Next player says a word forming a real phrase ('Fire-work'), setting 'work'.",
                "Tap Next Link (+1) or Challenge a fake compound (loser loses -1).",
                "First to 10 points wins; starting-letter hint shows after 10s!"
            ),
            scoringPills = listOf("+1" to "Good link", "-1" to "Bad link/Ch", "10" to "To win"),
            twist = "Stuck after 10 seconds? Tap Hint to flash a real matching starting letter!"
        )
    ),
    GameDefinition(
        id = "reverse_voice",
        ruleNumber = 46,
        title = "Reverse Voice Challenge",
        oneLiner = "Record 4s, hear it backwards, imitate it & play the imitation flipped!",
        minPlayers = 2,
        maxPlayers = 8,
        durationMinutes = 15,
        category = GameCategory.TOOLS,
        isNew = true,
        supportsTwoPlayerSplit = true,
        requiresMic = true,
        route = "game_special/reverse_voice",
        engine = EngineKind.SPECIAL,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Allow mic solely on-device—Speaker A records a 4s phrase.",
                "Play it backwards cleanly while Imitator B listens twice.",
                "Record B's reversed imitation, then flip it back forward!",
                "Room scores closeness 1-5; audio clears automatically every round."
            ),
            scoringPills = listOf("1-5" to "Closeness", "+1" to "Funny line", "RAM" to "Zero save"),
            twist = "100% RAM-only local PCM reversal—nothing ever hits disk or network."
        )
    ),
    GameDefinition(
        id = "random_picker",
        ruleNumber = 47,
        title = "Random Picker",
        oneLiner = "Spin wheel, multi-touch Finger Hold, or Name Draw to pick someone fast.",
        minPlayers = 2,
        maxPlayers = 20,
        durationMinutes = 5,
        category = GameCategory.TOOLS,
        isNew = true,
        route = "game_special/random_picker",
        engine = EngineKind.SPECIAL,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Choose Spin Wheel, Finger Hold circle, or Quick Name Draw.",
                "Optionally filter out already-picked players.",
                "Optionally pair the winner with a quick safe mini-prompt.",
                "Uniform SecureRandom selection guarantees fairness."
            ),
            scoringPills = listOf("3" to "Pickers", "100%" to "Uniform", "0" to "Zero setup"),
            twist = "Uses the full viewport Finger Hold pad plus haptic flapper wheel!"
        )
    ),
    GameDefinition(
        id = "three_way_choice",
        ruleNumber = 48,
        title = "Three-Way Choice",
        oneLiner = "Keep, Trade, Ditch objects/characters (18+ adds Kiss, Marry, Kill).",
        minPlayers = 3,
        maxPlayers = 10,
        durationMinutes = 15,
        category = GameCategory.TOOLS,
        maxContentLevel = ContentLevel.ADULTS,
        isNew = true,
        route = "game_special/three_way_choice",
        engine = EngineKind.SPECIAL,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Three foods, objects, or fictional characters appear.",
                "Assign one to each slot: Keep, Trade, Ditch (or 18+ mode).",
                "Defend your absurd ranking to the room in 20 seconds.",
                "Fictional characters and items only—never real private people."
            ),
            scoringPills = listOf("20s" to "Defend", "18+" to "Gated mode", "Safe" to "Fictional only"),
            twist = "Safe 'Keep, Trade, Ditch' works anytime; Kiss/Marry/Kill requires 18+ toggle!"
        )
    ),
    GameDefinition(
        id = "anonymous_vote",
        ruleNumber = 49,
        title = "Anonymous Vote",
        oneLiner = "Pass-the-phone poll revealing totals ONLY—never who voted for whom.",
        minPlayers = 4,
        maxPlayers = 20,
        durationMinutes = 15,
        category = GameCategory.TALK,
        maxContentLevel = ContentLevel.SPICY,
        isNew = true,
        route = "game_vote/anonymous_vote",
        engine = EngineKind.VOTING,
        howToPlay = HowToPlaySpec(
            steps = listOf(
                "Read a light 'Who / Which' group prompt.",
                "Pass privately so everyone taps one player or option.",
                "Individual ballots are discarded immediately after counting.",
                "Reveal animated vote bars showing aggregate totals only."
            ),
            scoringPills = listOf("Totals" to "Only shown", "0" to "Zero logs", "Lock" to "True privacy"),
            twist = "Individual votes are never stored or displayed—only group totals survive!"
        )
    )
)

val allPartyGames: List<GameDefinition> = basePartyGames.map { it.withFullRules() }

fun findGameDefinition(id: String): GameDefinition? =
    allPartyGames.firstOrNull { it.id == id }
