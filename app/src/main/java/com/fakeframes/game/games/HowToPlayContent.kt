package com.fakeframes.game.games

/**
 * Plain-English, easy-to-scan "How to Play" copy for all 49 catalog games,
 * keyed by GameDefinition.id and reconciled with each game's real mechanics.
 */
val howToPlayContent: Map<String, HowToPlaySpec> = mapOf(
    // 1. Two Truths and a Lie
    "two_truths" to HowToPlaySpec(
        steps = listOf(
            "Goal: bluff the room with one lie beside two true statements, or spot the Storyteller's lie.",
            "Pass the phone to the Storyteller. They privately enter three personal statements and mark which one is the lie.",
            "All three statements appear without revealing the fake. Discuss together and ask quick follow-up questions.",
            "Everyone else privately votes on the lie. The Storyteller cannot vote on their own statements.",
            "Reveal the answer and votes. Turn on Casual mode if you want to play with zero points."
        ),
        scoringPills = listOf(
            "+1" to "Catch the lie",
            "+1" to "Storyteller (< half caught)",
            "Casual" to "No-points toggle"
        ),
        twist = "Built-in idea starters help writers get unstuck, and personal statements erase as soon as the round ends."
    ),
    // 2. Spectrum Clue
    "secret_scale" to HowToPlaySpec(
        steps = listOf(
            "Goal: give one clue so your team places the dial marker close to a hidden 0-100 target.",
            "Two opposite ends appear on the scale, like Terrible movie and Masterpiece film. Pass so only the Clue-giver sees the target.",
            "The Clue-giver says one word or short clue fitting that spot—no numbers and no words from the scale.",
            "Everyone talks it through (with an optional timer) and slides the marker or nudges it with +/- before locking.",
            "Reveal the target spot, tally distance points, and rotate the Clue-giver."
        ),
        scoringPills = listOf(
            "+4" to "0-5 away",
            "+3" to "6-15 away",
            "+2 / +1" to "16-25 / 26-35 away"
        ),
        twist = "Pick General or Movie decks in setup, and use accessible +/- buttons alongside the draggable dial."
    ),
    // 3. Wrong Answers Only
    "wrong_answers" to HowToPlaySpec(
        steps = listOf(
            "Goal: keep your lives by answering simple questions with an obviously wrong answer before time runs out.",
            "Everyone starts with 3 lives (or switch to Casual score mode in setup).",
            "A straightforward question appears, like 'What color is fresh green grass?'. Shout a wrong real answer within 4 seconds.",
            "Giving the right answer, repeating an answer, hesitating, or hitting zero costs 1 life.",
            "Use Skip on tricky cards or Undo if the host taps by mistake. Last player standing wins."
        ),
        scoringPills = listOf(
            "-1 life" to "Right answer, repeat or timeout",
            "+1" to "Wrong answer (Casual)",
            "4s" to "Turn clock"
        ),
        twist = "Filter Easy or Cinema packs, adjust turn duration, and tap Undo anytime for instant host corrections."
    ),
    // 4. Category Fuse (Hot Bomb)
    "hot_bomb" to HowToPlaySpec(
        steps = listOf(
            "Goal: name a fitting answer and pass the phone before the hidden countdown explodes.",
            "A category appears and a secret fuse ticks down quietly (10 to 30 seconds by default).",
            "Say an unrepeated item in that category aloud, then tap Pass and hand the phone straight to the next player.",
            "Keep passing fast—the fuse never resets when you hand off the phone.",
            "Whoever holds the phone at BOOM loses 1 of their 3 lives (or play Casual rounds with zero elimination)."
        ),
        scoringPills = listOf(
            "-1 life" to "Holding at BOOM",
            "3" to "Default lives",
            "2P" to "Split duel toggle"
        ),
        twist = "Toggle 2P Split Duel for full half-and-half tabletop play bouncing the bomb across the table."
    ),
    // 5. Answer or Penalty
    "answer_or_penalty" to HowToPlaySpec(
        steps = listOf(
            "Goal: take relaxed turns answering personal questions or taking a light group penalty.",
            "Before starting, agree on safe non-drinking penalties like humming a chorus, funny voices, or swapping seats.",
            "The active player draws a Chill or Spicy question card.",
            "Choose freely: Answer Honestly, Take the Penalty, or spend one of your 2 free skips.",
            "Score 1 point either way so nobody feels pressured to overshare."
        ),
        scoringPills = listOf(
            "+1" to "Every completed turn",
            "2" to "Free skips per player",
            "Pass" to "Send to friend once"
        ),
        twist = "Once per game, tap Pass It On to hand your question card over to another player."
    ),
    // 6. Truth or Challenge
    "truth_or_challenge" to HowToPlaySpec(
        steps = listOf(
            "Goal: enjoy upbeat truths and challenges together—nothing unsafe or embarrassing ever appears.",
            "On your turn, pick Truth or Challenge to draw a card.",
            "Finish it, switch to the built-in Safe Alternative on the card, or spend one of your 2 free skips.",
            "The group confirms with a thumbs-up; completing a Challenge within 60 seconds earns a bonus point.",
            "Hosts can skip or swap any card anytime; Spicy prompts unlock only when selected."
        ),
        scoringPills = listOf(
            "+1" to "Completed card",
            "+2" to "Done within 60s",
            "-1" to "Skip past free cap"
        ),
        twist = "Every 6th turn deals a Group Challenge that the whole room tries together."
    ),
    // 7. Real or Made Up
    "fact_fiction" to HowToPlaySpec(
        steps = listOf(
            "Goal: spot who bluffed their unusual fact, or fool the group if you are the Inventor.",
            "Pass privately. Crew players receive a real unusual fact on a topic, while the Inventor only sees the topic and bluffs.",
            "Take turns sharing your fact out loud in your own words without showing the screen.",
            "Ask follow-up questions and vote privately on who invented their claim.",
            "Reveal the Inventor alongside the verified real facts."
        ),
        scoringPills = listOf(
            "+1" to "Catch the Inventor",
            "+1" to "Per player fooled",
            "0" to "On tie vote"
        ),
        twist = "Every real card reveals verifiable source context after voting for genuine 'wait, really?!' reactions."
    ),
    // 8. Secret Pattern
    "secret_pattern" to HowToPlaySpec(
        steps = listOf(
            "Goal: figure out the Rule Holder's hidden word pattern before reaching 12 test words.",
            "One random Rule Holder secretly sees a pattern rule, like 'words with double letters'.",
            "Players take turns naming test words aloud; the Rule Holder taps Fits or Doesn't fit.",
            "On your turn, you may guess the exact rule instead of testing a word. A wrong guess scores +1 for the Holder.",
            "First person to solve the rule earns +3. After 12 test words, the rule reveals automatically."
        ),
        scoringPills = listOf(
            "+3" to "Solve the rule",
            "+1" to "Holder per wrong guess",
            "12" to "Test word cap"
        ),
        twist = "Mystery Rule mode hides the pattern label from the Holder and shows only allowed Fits words."
    ),
    // 9. Letter Sprint
    "letter_sprint" to HowToPlaySpec(
        steps = listOf(
            "Goal: be the fastest person in the room to shout a valid item matching both category and letter.",
            "A category and starting letter appear together (Q, X, and Z are never drawn).",
            "First player to shout a fitting word wins the point; anyone can ask the host for a group check.",
            "Turn on Long Word Bonus in setup to double points (+2) for answers of 6 or more letters.",
            "First player to 7 points (or leader after the round cap) wins."
        ),
        scoringPills = listOf(
            "+1" to "First valid shout",
            "+2" to "6+ letters (if enabled)",
            "7" to "Target score"
        ),
        twist = "Long Word Bonus rewards quick thinkers who reach for clever 6+ letter answers."
    ),
    // 10. Guess My Identity
    "guess_identity" to HowToPlaySpec(
        steps = listOf(
            "Goal: deduce your hidden identity using as few yes-or-no questions as possible.",
            "Hold the phone facing outward toward the room so everyone else sees your secret identity.",
            "Ask yes-or-no questions around the circle, tracking each question on screen.",
            "Make your final guess whenever ready—correct guesses earn +3 down to +1 based on questions asked.",
            "A wrong final guess costs 1 point; everyone takes turns."
        ),
        scoringPills = listOf(
            "+3 to +1" to "Solved (fewer questions = more)",
            "-1" to "Wrong final guess",
            "Hint" to "One-word helper"
        ),
        twist = "Tap Hint once per turn if you're stuck so friends can offer a single-word clue."
    ),
    // 11. Team Performance
    "team_performance" to HowToPlaySpec(
        steps = listOf(
            "Goal: lead your team to the most guessed words in 45 seconds using the active round style.",
            "Split into teams. Each round sets a method: Speak, Draw on-screen, Mime, Hum, or 3 Words Only.",
            "The performer acts or clues cards silently or verbally per that rule for 45 seconds.",
            "Tap Correct (+1) for every guess, or use one free Pass per turn.",
            "Continue until every player performs once; top team wins."
        ),
        scoringPills = listOf(
            "+1" to "Guessed word",
            "45s" to "Turn clock",
            "1" to "Pass per turn"
        ),
        twist = "Toggle Mix-Up mode to switch the performance rule halfway through the 45-second turn!"
    ),
    // 12. Either/Or
    "either_or" to HowToPlaySpec(
        steps = listOf(
            "Goal: pick sides quickly and hear funny explanations behind everyday choices.",
            "Two choices appear side by side, like Beach or Mountains.",
            "On three, everyone points or taps their pick together.",
            "Anyone can share a quick why—no pressure to explain and cards skip freely.",
            "Play strictly casual or toggle Rebel (+1 minority) and Hot Seat (+1 prediction) scoring."
        ),
        scoringPills = listOf(
            "Casual" to "Zero-pressure option",
            "+1" to "Rebel minority pick",
            "+1" to "Hot Seat prediction"
        ),
        twist = "In Hot Seat turns, one player predicts which option the room majority will pick before counting to three."
    ),
    // 13. Budget Draft
    "budget_draft" to HowToPlaySpec(
        steps = listOf(
            "Goal: build the strongest themed lineup within budget—either in 2P \$20 Draft or 100-Coin Auction.",
            "Classic \$20 2P Draft: face off head-to-head picking themed cards without passing your \$20 limit.",
            "100-Coin Auction: bid secretly from 100 coins on one card at a time (ties go to whoever kept more coins).",
            "Once lineups are finished, each player pitches why their squad wins.",
            "Vote for the best lineup (+5). Auction mode adds +0.1 per leftover coin and a Wildcard swap."
        ),
        scoringPills = listOf(
            "\$20 / 100c" to "2P Draft / Auction",
            "+5" to "Best pitch vote",
            "+0.1" to "Per unspent coin"
        ),
        twist = "Plays great as a quick 2-player couch draft OR a full-room secret bidding showdown."
    ),
    // 14. Internal Stopwatch
    "stopwatch" to HowToPlaySpec(
        steps = listOf(
            "Goal: stop a hidden clock right on target using your inner timing while hunting the Impostor.",
            "Pass privately: Crew sees a target time (4 to 10 seconds default); Impostors get a shifted decoy target (or blind timing).",
            "Tap Start, count silently with no live digits on screen, and tap Stop when ready (no talking while timing!).",
            "Inspect all stopped times together on the reveal timeline to spot who drifted unusually.",
            "Vote privately for the Impostor (or disable voting so the closest Crew member takes +1)."
        ),
        scoringPills = listOf(
            "+1" to "Crew spots Impostor",
            "+2" to "Impostor escapes",
            "+1" to "Closest (no-vote mode)"
        ),
        twist = "Leaving or backgrounding during an attempt automatically cancels it cleanly so nobody peeks at a clock."
    ),
    // 15. Secret Scale (1-10 Lineup)
    "intensity_scale" to HowToPlaySpec(
        steps = listOf(
            "Goal: act out your private 1-10 number so the Sorter lines everyone up in true ascending order.",
            "One player becomes the Sorter; every other player privately sees a unique secret number from 1 to 10.",
            "A reaction scenario appears, like 'You spot a giant spider in your sneaker'.",
            "Performers take turns reacting at the drama level of their number (1 = barely blink, 10 = full panic).",
            "The Sorter arranges players from 1 to 10 before revealing true numbers and tallying points."
        ),
        scoringPills = listOf(
            "+1" to "Sorter per exact slot",
            "+1" to "Actor within 1 step",
            "Silent" to "Face-only option"
        ),
        twist = "Turn on Silent Round to allow facial expressions only—zero words or sound effects."
    ),
    // 16. Hidden Rating
    "hidden_rating" to HowToPlaySpec(
        steps = listOf(
            "Goal: name three examples you score at a hidden 1-10 rating while friends guess your number.",
            "The Rater presses and holds to peek at their secret 1-10 rating for the prompt.",
            "They name three films, foods, or habits they personally score at that rating.",
            "Everyone else enters their secret 1-10 guess.",
            "Reveal the rating: exact guesses win +3, off-by-1 earns +1, and wider misses score +1 for the Rater."
        ),
        scoringPills = listOf(
            "+3" to "Exact guess",
            "+1" to "Off by 1",
            "+1" to "Rater per wide miss"
        ),
        twist = "The hold-to-peek card conceals your number again the instant your thumb lifts."
    ),
    // 17. Deep Questions
    "deep_questions" to HowToPlaySpec(
        steps = listOf(
            "Goal: spark warm, honest group conversation with zero scores or timers.",
            "Cards gently progress across three depths from Level 1 (Light) to Level 3 (Meaningful).",
            "Take turns answering while everyone else listens without interrupting.",
            "Skip any prompt with zero pressure, or tap Swap to hand the card to the next friend.",
            "Close out smoothly with the built-in Gratitude card."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "3 tiers" to "Light to deep",
            "Swap" to "Pass card freely"
        ),
        twist = "Guaranteed Chill-safe deck with no personal pressure and a quiet gratitude finale."
    ),
    // 18. Never Have I Ever
    "never_have_i_ever" to HowToPlaySpec(
        steps = listOf(
            "Goal: see who has done each confession, starting with 5 fingers up and zero drinking rules.",
            "Everyone starts the round with 5 life fingers.",
            "Read 'Never have I ever...' aloud; tap anyone who has done it to take 1 finger down.",
            "Explaining the story is strictly optional—respect everyone's comfort.",
            "Last player holding fingers after 15 cards (or last standing) wins."
        ),
        scoringPills = listOf(
            "5" to "Starting fingers",
            "Safe" to "Zero drinking",
            "15" to "Default deck"
        ),
        twist = "Chill mode stays family-friendly; Spicy cards only appear when unlocked by the host."
    ),
    // 19. Most Likely
    "likely" to HowToPlaySpec(
        steps = listOf(
            "Goal: vote secretly on who best fits each prompt and crown the group's pick.",
            "Read a 'Who is most likely to...' card (replace the prompt freely before voting starts).",
            "Pass the phone so each player votes privately without seeing anyone else's ballot.",
            "Results animate bar charts cleanly and clearly call out ties.",
            "Use Optional Scoring or play purely for laughs; players get one self-defense vote per game."
        ),
        scoringPills = listOf(
            "Crown" to "Top voted player",
            "1x" to "Self-vote limit",
            "Casual" to "Optional score toggle"
        ),
        twist = "Family-friendly starter bank with clean tie labels and animated result bars."
    ),
    // 20. Choose One
    "choose_one" to HowToPlaySpec(
        steps = listOf(
            "Goal: commit secretly to Option A or Option B—taking the minority side can win courage points.",
            "Read the two-sided dilemma aloud.",
            "Pass the phone so each player locks in Option A or Option B silently.",
            "Debate briefly (when Switch is turned on, players can flip sides once before locking).",
            "Reveal totals together: whenever sides split unevenly, the minority group wins +1 point."
        ),
        scoringPills = listOf(
            "+1" to "Minority side",
            "Switch" to "Optional side flip",
            "5" to "Default rounds"
        ),
        twist = "Turn on Switch to let persuasive arguments swing undecided friends right before reveal."
    ),
    // 21. Village Mystery
    "village_mystery" to HowToPlaySpec(
        steps = listOf(
            "Goal: Villagers uncover every hidden Wolf before Wolves match their numbers.",
            "Night uses a uniform pass-the-phone flow where every player views and confirms, keeping roles secret.",
            "Wolves pick a night target, the Seer inspects one player, and the Healer protects one player.",
            "At dawn, announce who fell (or stayed safe!), debate for 3 minutes, then vote out a suspect.",
            "Alternate Night and Day until Villagers remove all Wolves or Wolves reach parity."
        ),
        scoringPills = listOf(
            "Villagers" to "Eliminate all Wolves",
            "Wolves" to "Equal or outnumber",
            "Uniform" to "Silent night pass"
        ),
        twist = "Turn on Fog Night to keep the Seer's inspection result hidden until sunrise!"
    ),
    // 22. City Undercover
    "city_undercover" to HowToPlaySpec(
        steps = listOf(
            "Goal: Citizens unmask every Spy while quietly pulling off harmless secret stealth missions.",
            "Night pass: Spies choose a target, Detective investigates a suspect, and Bodyguard shields one player.",
            "Citizens also get harmless secret tasks, like casually saying 'banana' during debate.",
            "Day phase: discuss and vote out a suspect. Tied votes run one re-vote before sparing everyone on a second tie.",
            "Winning team scores +1, and completed Citizen missions add +1 bonus."
        ),
        scoringPills = listOf(
            "+1" to "Winning side",
            "+1" to "Stealth mission done",
            "2x" to "Tie revote rule"
        ),
        twist = "Harmless stealth missions keep everyday Citizen rounds mischievous and unpredictable."
    ),
    // 23. Rapid Duel
    "rapid_duel" to HowToPlaySpec(
        steps = listOf(
            "Goal: pass the glowing orb back by naming a valid category item before your clock expires.",
            "Set the phone flat between two facing players in full 50/50 rotated split screen.",
            "Starting at 4 seconds, the side with the orb names a new item and taps their pad to bounce it over.",
            "Every clean pass trims 0.3 seconds off the next turn clock! Repeat, hesitate, or time out and lose the round.",
            "Best of 5 points (first to 3) wins the match and meets the next challenger."
        ),
        scoringPills = listOf(
            "First to 3" to "Best of 5 match",
            "4s" to "Opening turn clock",
            "-0.3s" to "Faster per pass"
        ),
        twist = "Dual upright halves let two players play face-to-face without rotating the device."
    ),
    // 24. Forbidden Clues
    "forbidden" to HowToPlaySpec(
        steps = listOf(
            "Goal: help your team guess the target word without mentioning any banned words or gestures.",
            "Pass to the clue-giver, reveal the card, and start the timer while hiding the 5 red forbidden words.",
            "Describe the target freely—no rhymes, spelling letters, pointing, or parts of any forbidden word.",
            "Teammates tap Got It (+1), Skip (up to 3 free), or Buzz (-1 in Strict mode, 0 in Casual).",
            "Switch clue-givers until everyone goes once; highest score wins."
        ),
        scoringPills = listOf(
            "+1" to "Guessed word",
            "-1 / 0" to "Strict / Casual buzz",
            "3" to "Free skips"
        ),
        twist = "48 curated General & Movie cards with a one-tap Strict (-1) or Casual (0) foul toggle."
    ),
    // 25. Three-Round Charades
    "three_round_charades" to HowToPlaySpec(
        steps = listOf(
            "Goal: rack up points across three escalating rounds using one player-written word pool.",
            "Before Round 1, every player privately enters 3 words or inside jokes into the shared bowl.",
            "Round 1 (Speak, 45s turns): describe freely without saying the word. Round 2 (Mime): act with zero sound.",
            "Round 3 (One Word): speak ONE single word per card—use callbacks invented in Round 1!",
            "The exact same words reshuffle between rounds until total team score crowns a winner."
        ),
        scoringPills = listOf(
            "+1" to "Per guessed word",
            "45s" to "Turn clock",
            "3x" to "Same shared words"
        ),
        twist = "By Round 3, single-word inside jokes from Round 1 make everyone crack up."
    ),
    // 26. Forehead Guessing
    "forehead" to HowToPlaySpec(
        steps = listOf(
            "Goal: guess as many displayed cards as you can in 60 seconds while friends shout clues.",
            "Hold the phone outward at arm's length or on your forehead facing the group.",
            "Friends shout clues without saying any word shown on screen.",
            "A teammate taps Correct (+1) or Skip for you (or use optional Tilt controls when enabled in setup).",
            "Review all guessed and skipped cards at the buzzer, then hand over to the next player."
        ),
        scoringPills = listOf(
            "+1" to "Correct guess",
            "60s" to "Timed round",
            "Tilt" to "Optional toggle"
        ),
        twist = "Draws verified offline Movies, Actors & Characters, with reliable tap buttons always ready."
    ),
    // 27. Couple Connection
    "couple_connection" to HowToPlaySpec(
        steps = listOf(
            "Goal: explore thoughtful questions face-to-face with zero timers or competition.",
            "Place the phone between two players with optional 2P Tabletop Flip so prompts face both upright.",
            "Read and answer each Chill prompt aloud at your own pace, or skip freely.",
            "Tap Reveal Follow-up after both share to uncover a deeper bonus question.",
            "Keep things light and relaxed—close by picking whichever answer surprised you most."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "2P" to "Tabletop flip",
            "Follow" to "Bonus question"
        ),
        twist = "Tabletop Flip renders prompts upright for two facing players at once."
    ),
    // 28. Open Table
    "open_table" to HowToPlaySpec(
        steps = listOf(
            "Goal: share opinions evenly around the circle with 30-second mic spots and Good Point tokens.",
            "Draw a big conversation prompt, like 'Is it better to know the future?'.",
            "Everyone gets a clean 30-second speaking turn before open table talk.",
            "The rotating Moderator can tap 'Be kind' anytime to gently pause heated talk.",
            "Award 1 Good Point token to someone else each round to crown Best Voice at the end."
        ),
        scoringPills = listOf(
            "30s" to "Mic turn",
            "+1" to "Good Point token",
            "Crown" to "Best Voice winner"
        ),
        twist = "Includes a one-tap 'Be kind' pause button so quieter voices stay welcome."
    ),
    // 29. Know My Favorites
    "know_my_favorites" to HowToPlaySpec(
        steps = listOf(
            "Goal: see who truly knows the Subject's everyday favorites across 5 quick prompts.",
            "Choose one Subject player and draw a topic, such as Comfort Food.",
            "The Subject secretly types their real favorite while everyone else guesses.",
            "Reveal the Subject's answer and tap every player who matched (+1 point).",
            "Round 5 flips to 'Least Favorite' for double points before rotating to a new Subject."
        ),
        scoringPills = listOf(
            "+1" to "Exact match",
            "+2" to "Least Favorite round",
            "5" to "Prompts per turn"
        ),
        twist = "The 5th prompt twists into 'Least Favorite' and pays +2 points for every match!"
    ),
    // 30. Estimate and Vote
    "estimate_and_vote" to HowToPlaySpec(
        steps = listOf(
            "Goal: enter a close numeric estimate while spotting whoever guessed farthest from reality.",
            "Read a verifiable number question aloud, like height, year, or distance.",
            "Pass privately so everyone locks in a numeric estimate.",
            "View all estimates together and vote for whichever guess looks farthest off (not your own).",
            "Reveal the sourced truth: closest wins +3 and spotting the outlier earns +1."
        ),
        scoringPills = listOf(
            "+3" to "Closest estimate",
            "+1" to "Spot furthest miss",
            "5" to "Default rounds"
        ),
        twist = "Two ways to win points: real estimation skill OR reading everyone's poker face on the outlier."
    ),
    // 31. Bluff Trivia
    "bluff_trivia" to HowToPlaySpec(
        steps = listOf(
            "Goal: write fake trivia answers that fool friends while spotting the real truth yourself.",
            "Read a trivia question, then pass privately so every player types a believable fake answer.",
            "If anyone writes the true answer by coincidence, the app flags and credits them so they write a fake instead.",
            "All fakes shuffle alongside the truth. Everyone privately votes for the real answer (no self-votes).",
            "Picking the truth pays +2, and every friend fooled by your fake earns +1."
        ),
        scoringPills = listOf(
            "+2" to "Pick the truth",
            "+1" to "Per friend fooled",
            "2x" to "Final round"
        ),
        twist = "The final round doubles all points so trailing players can always pull off a comeback."
    ),
    // 32. Comedy Vote
    "comedy_vote" to HowToPlaySpec(
        steps = listOf(
            "Goal: write the funniest anonymous punchline to a silly setup prompt.",
            "Read the prompt, then pass the phone for silent punchline entries.",
            "All entries appear shuffled anonymously (the host can remove any unwanted line before voting).",
            "Everyone secretly votes for their favorite punchline (never your own).",
            "Play 4 default rounds: every vote gives +1 plus a +1 round-winner bonus!"
        ),
        scoringPills = listOf(
            "+1" to "Per vote received",
            "+1" to "Round winner bonus",
            "4" to "Default rounds"
        ),
        twist = "Built-in host moderation lets you dismiss any line cleanly before voting opens."
    ),
    // 33. Word Intruder
    "word_intruder" to HowToPlaySpec(
        steps = listOf(
            "Goal: expose the player who lacks the secret word using crisp one-word clues.",
            "Pass privately: Crew sees the secret word; the Intruder sees nothing (or a similar decoy word if toggled).",
            "Go around the circle twice giving ONE related clue word per turn (no synonyms or saying the word).",
            "Discuss suspicions together and vote privately for the Intruder.",
            "If caught, the Intruder gets 1 final shot to guess the secret word for +2!"
        ),
        scoringPills = listOf(
            "+2" to "Catch Intruder",
            "+3" to "Intruder escapes",
            "+2" to "Caught Intruder guess"
        ),
        twist = "Enable Similar Word Decoy so even the Intruder isn't sure whether their word matches at first."
    ),
    // 34. Silent Assassin
    "wink_murder" to HowToPlaySpec(
        steps = listOf(
            "Goal: spot the secret Assassin before they wink out the entire room.",
            "Pass privately to deal Assassin, Crew, and optional Detective cards.",
            "Talk and mingle naturally—the Assassin knocks players out with discreet winks (never touching!).",
            "If winked at, wait 5 silent seconds, say 'I'm out!' cleanly, and step back.",
            "Anyone may accuse a suspect with 1 seconder: right call wins for Crew, wrong call eliminates both accusers."
        ),
        scoringPills = listOf(
            "+1" to "Crew right call",
            "+1" to "Assassin survives",
            "Safe" to "Winks only"
        ),
        twist = "Keep the optional Detective role on for live investigations inside the circle."
    ),
    // 35. Party Card Mix
    "party_card_mix" to HowToPlaySpec(
        steps = listOf(
            "Goal: keep the energy moving through an endless non-repeating variety deck.",
            "Draw a card on your turn—mixing questions, category sprints, songs, mini-dares, and choices.",
            "Complete the card, take a group penalty, or use one of your 2 free skips.",
            "Cards never repeat until the entire deck has been played.",
            "Turn scoring on (+1 per completed card) or play purely for vibes."
        ),
        scoringPills = listOf(
            "+1" to "Completed (optional)",
            "2" to "Free skips",
            "Mix" to "5 prompt types"
        ),
        twist = "Zero rule overhead—open this anytime when a group just wants quick mixed prompts."
    ),
    // 36. Survey Showdown
    "survey_showdown" to HowToPlaySpec(
        steps = listOf(
            "Goal: think like the room and match the group's most popular written answer.",
            "A survey prompt appears, like 'Name something everyone brings to the beach'.",
            "Pass privately so everyone submits one honest answer without peeking.",
            "All answers reveal together; the host taps matching answers (like 'towels' and 'towel') to merge groups.",
            "You earn points equal to how many people matched your group—unique solo answers score 0."
        ),
        scoringPills = listOf(
            "+N pts" to "Players matching you",
            "0" to "Unique answer",
            "5" to "Default rounds"
        ),
        twist = "Your friends ARE the survey—predicting tonight's table mindset beats trivia!"
    ),
    // 37. Biggest Wins
    "biggest_wins" to HowToPlaySpec(
        steps = listOf(
            "Goal: pick whichever of the 4 choices holds the largest true real-world value.",
            "A measurable prompt appears (like longest river or tallest tower) with numbers hidden.",
            "Each player secretly picks 1 of the 4 choices (works seamlessly in 2P split view too).",
            "Reveal real measurements side by side—picking the highest value wins +2 points.",
            "Play through 5 default rounds; highest score wins."
        ),
        scoringPills = listOf(
            "+2" to "Highest true option",
            "2P" to "Split pick support",
            "5" to "Default rounds"
        ),
        twist = "Zero typing required—fast tap choices with instant sourced comparisons on reveal."
    ),
    // 38. Name It Challenge (Prove It!)
    "prove_it" to HowToPlaySpec(
        steps = listOf(
            "Goal: bid how many items you can name—or dare your rival with Prove It! to race the 30s clock.",
            "A category appears (movies, food, geography). Players take turns raising how many items they can name.",
            "Raise the bid higher than the current number, or tap Challenge ('Prove It!') to lock it in.",
            "The bidder gets 30 seconds to name all promised items while the host counts each valid answer.",
            "Naming every item earns +1 toward the win target (5 default); falling short awards +1 to the challenger!"
        ),
        scoringPills = listOf(
            "+1" to "Bid completed",
            "+1" to "Challenger if failed",
            "5" to "Default win target"
        ),
        twist = "Switch All, Movies, or General categories and nudge the count up or down live."
    ),
    // 39. Self-View Grid
    "self_view_grid" to HowToPlaySpec(
        steps = listOf(
            "Goal: place a pin where you think the Subject rated themselves across two positive trait axes.",
            "The Subject privately taps one spot on a 1-10 x 1-10 trait grid (such as Early Bird vs Night Owl).",
            "Friends pass the phone and drag their guess dots onto the grid without peeking.",
            "Reveal everyone's guesses around the Subject's dot at once.",
            "Top 3 closest friends score +3/+2/+1, and the Subject wins +1 per guess within 2 units."
        ),
        scoringPills = listOf(
            "+3 / +2 / +1" to "Closest 3 guesses",
            "+1" to "Subject (within 2)",
            "Kind" to "100% upbeat traits"
        ),
        twist = "Strictly warm, complimentary traits—great for breaking the ice kindly."
    ),
    // 40. Codeword Teams
    "codeword_teams" to HowToPlaySpec(
        steps = listOf(
            "Goal: uncover all of your team's secret tiles on a 5x5 grid before hitting the black Losing word.",
            "Split into two teams with one Spymaster each. Spymasters unlock the Key Shield toggle on screen to peek privately.",
            "Your Spymaster speaks ONE clue word plus a count (e.g. 'Ocean 3') linking that many board words.",
            "Team members tap cards: your color lets you keep going; Neutral or Opponent color ends the turn.",
            "Tapping the black Losing word ends the game immediately with a win for the other team."
        ),
        scoringPills = listOf(
            "5x5" to "Word board",
            "Shield" to "Spymaster key lock",
            "Black" to "Instant loss card"
        ),
        twist = "Built-in Spymaster Key lock shield lets cluesters check colors right on the shared board safely."
    ),
    // 41. Match-Free Answers
    "dont_say_same" to HowToPlaySpec(
        steps = listOf(
            "Goal: think fast and say a category answer nobody else says at the same moment.",
            "Read the category, think quietly through the 5-second prep timer, then count down 3-2-1!",
            "Everyone shouts ONE valid answer aloud together on zero.",
            "Host taps players whose answer matched someone else (-1 of 3 lives, with Undo anytime).",
            "Last player alive wins; if all remaining players get eliminated together, declare a tie or rematch!"
        ),
        scoringPills = listOf(
            "-1 life" to "Matched someone",
            "3" to "Default lives",
            "Casual" to "+1 unique toggle"
        ),
        twist = "Turn on Casual mode to award +1 per unique answer without knocking anyone out."
    ),
    // 42. Rare Answer
    "rare_answer" to HowToPlaySpec(
        steps = listOf(
            "Goal: submit a valid category answer that nobody else in the room wrote.",
            "A category appears and everyone secretly types one valid answer.",
            "Reveal all entries; the host merges near-twin spellings and marks any invalid entry for 0.",
            "Only you wrote it = +3, shared by two = +1, three or more = 0.",
            "Play through 5 default rounds; highest rarity score wins."
        ),
        scoringPills = listOf(
            "+3" to "Only you wrote it",
            "+1" to "Shared by 2",
            "0" to "3+ or invalid"
        ),
        twist = "Flip your brain from Survey Showdown—dig deep past the obvious first picks!"
    ),
    // 43. Similar Question Intruder
    "prompt_impostor" to HowToPlaySpec(
        steps = listOf(
            "Goal: spot who answered a slightly different question, or blend in cleanly as the Impostor.",
            "Pass privately: Crew sees Question A while the Impostor sees tricky Question B.",
            "Write private answers (or switch to Speak-Aloud mode in setup) while both questions stay hidden.",
            "Compare answers, discuss anything suspicious, and vote privately.",
            "Reveal both questions and the Impostor! Ties grant no survival bonus."
        ),
        scoringPills = listOf(
            "+1" to "Catch Impostor",
            "+2" to "Impostor survives",
            "0" to "On tie vote"
        ),
        twist = "Switch seamlessly between Secret Typing and Speak-Aloud fast host mode."
    ),
    // 44. Number Question Intruder
    "number_intruder" to HowToPlaySpec(
        steps = listOf(
            "Goal: spot whose secret number answered a shifted prompt—or defend a wild number on a tie.",
            "Pass privately: Crew gets Numeric Question A while the Intruder gets Numeric Question B.",
            "Everyone enters a number silently, then all numbers appear together without revealing prompts.",
            "Discuss outliers and submit private votes.",
            "Watch out: any vote tie counts as a win for the Intruder (+2)!"
        ),
        scoringPills = listOf(
            "+1" to "Catch Intruder",
            "+2" to "Intruder or Tie",
            "Hidden" to "Questions till reveal"
        ),
        twist = "Tie votes always break in the Intruder's favor—a bold alibi can split the table!"
    ),
    // 45. Word Link
    "word_link" to HowToPlaySpec(
        steps = listOf(
            "Goal: keep chaining real two-word compounds around the group—first to 10 points wins.",
            "Start from the prompt word, like 'Fire'.",
            "The active player adds a word that builds a real phrase ('Fire-work'), leaving 'work' for the next friend.",
            "Tap Next Link (+1) or Challenge a questionable phrase (wrong link or false challenge costs -1).",
            "Stuck after 10 seconds? Tap Hint to flash a real matching starting letter."
        ),
        scoringPills = listOf(
            "+1" to "Valid compound link",
            "-1" to "Fake link or bad challenge",
            "10" to "Target score"
        ),
        twist = "Works smoothly as a whole-group circle chain or a fast 2P split-screen duel!"
    ),
    // 46. Reverse Voice Challenge
    "reverse_voice" to HowToPlaySpec(
        steps = listOf(
            "Goal: imitate a backwards 4-second voice clip, then hear your imitation reversed back forward!",
            "Allow microphone access (strictly in-memory RAM audio—deleted right after each round).",
            "Speaker A records up to 4 seconds; tap Play Reversed so Imitator B listens once or twice.",
            "Record Player B mimicking that reversed gibberish, then hit Reveal Forward to compare!",
            "Group rates closeness 1-5 stars and awards +1 to clever original lines."
        ),
        scoringPills = listOf(
            "1-5" to "Mimic closeness",
            "+1" to "Funny original line",
            "RAM" to "Zero disk save"
        ),
        twist = "Short punchy words reverse into the weirdest sounds when flipped back forward!"
    ),
    // 47. Random Picker
    "random_picker" to HowToPlaySpec(
        steps = listOf(
            "Goal: settle 'who goes first?' fairly in seconds with Spin Wheel, Finger Hold, or Name Draw.",
            "Pick Spin Wheel, Multi-Touch Finger Hold, or Quick Name Draw.",
            "Optionally enable 'Exclude previous picks' so everyone gets chosen before repeats happen.",
            "Spin the tactile wheel, hold fingers on screen together, or draw one card instantly.",
            "Hand the first turn, prompt, or tie-break straight to the picked player."
        ),
        scoringPills = listOf(
            "None" to "Utility tool",
            "3" to "Picker styles",
            "Fair" to "Skip repeats toggle"
        ),
        twist = "Wheel flapper physics and multi-finger touch picks resolve group ties effortlessly."
    ),
    // 48. Three-Way Choice
    "three_way_choice" to HowToPlaySpec(
        steps = listOf(
            "Goal: assign Keep, Trade, or Ditch to three picks and defend your choices with humor (unlocks via 18+ hub filter).",
            "Play Keep, Trade, and Ditch with foods, objects, or fun scenarios by default—or pick fictional Kiss, Marry, Kill.",
            "Take up to 20 seconds to assign each pick and pitch why.",
            "Only fictional characters or objects ever appear—never real classmates, coworkers, or friends.",
            "Skip freely anytime; the game unlocks only after host confirmation of the 18+ gate."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "20s" to "Pitch window",
            "18+" to "Host filter gate"
        ),
        twist = "Keep, Trade, Ditch works playfully with foods and objects while Kiss, Marry, Kill stays strictly fictional."
    ),
    // 49. Anonymous Vote
    "anonymous_vote" to HowToPlaySpec(
        steps = listOf(
            "Goal: find out what the whole group truly thinks without tracking anyone's individual vote.",
            "Read a lighthearted group question (e.g. 'Who survives a zombie apocalypse longest?').",
            "Pass privately so every player taps their pick.",
            "Voter identities discard immediately—only final group totals are ever displayed.",
            "Sensitive appearance or relationship prompts stay filtered out in Chill mode."
        ),
        scoringPills = listOf(
            "None" to "Anonymous totals only",
            "0" to "Voter history kept",
            "Safe" to "Chill level filter"
        ),
        twist = "Choose whether totals show after each question or wait until the end!"
    )
)

/** Returns this [GameDefinition] with the reconciled plain-English rules applied. */
fun GameDefinition.withFullRules(): GameDefinition =
    howToPlayContent[id]?.let { copy(howToPlay = it) } ?: this
