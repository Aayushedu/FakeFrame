package com.fakeframes.game.games

/**
 * Goal-first, plain-English "How to Play" copy for all 49 catalog games,
 * keyed by GameDefinition.id and double-checked against each game's real engine.
 */
val howToPlayContent: Map<String, HowToPlaySpec> = mapOf(
    // 1. Two Truths and a Lie
    "two_truths" to HowToPlaySpec(
        goal = "Hide one lie beside two true statements as Storyteller, or spot the Storyteller's lie.",
        steps = listOf(
            "Pass privately to the Storyteller. They type three personal statements and secretly mark which one is the lie.",
            "All three statements appear together while the lie stays hidden. Discuss and ask follow-up questions.",
            "Everyone else passes the phone to vote privately on the lie (the Storyteller cannot vote).",
            "Reveal the lie and tally points—or turn on Casual mode to play with zero score."
        ),
        scoringPills = listOf(
            "+1" to "Catch the lie",
            "+1" to "Storyteller (< half caught)",
            "Casual" to "No-points toggle"
        ),
        twist = "Idea prompts are built in for stuck writers, and personal statements wipe clean when the round ends."
    ),
    // 2. Spectrum Clue
    "secret_scale" to HowToPlaySpec(
        goal = "Give one clue so your team places the dial marker close to a hidden 0-100 target.",
        steps = listOf(
            "Pass so only the Clue-giver sees the hidden target between two opposite labels (e.g. Boring vs Exciting).",
            "Say one word or short phrase hinting at that exact spot—never use numbers or the words shown on the scale.",
            "Discuss together (optional timer) and drag the dial or tap +/- before locking the team guess.",
            "Reveal the target zone, score distance points, and pass Clue-giver to the next player."
        ),
        scoringPills = listOf(
            "+4" to "±5 away",
            "+3" to "±15 away",
            "+2 / +1" to "±25 / ±35 away"
        ),
        twist = "Switch between General and Movie scales in setup, using either dragging or +/- controls."
    ),
    // 3. Wrong Answers Only
    "wrong_answers" to HowToPlaySpec(
        goal = "Keep your lives by shouting an obviously wrong answer before the 4-second clock hits zero.",
        steps = listOf(
            "Everyone starts with 3 lives by default (or switch on Casual score mode in setup).",
            "When a simple question appears, the active player shouts a real, clearly wrong answer within 4 seconds.",
            "Giving the true answer, repeating an answer, hesitating, or timing out costs 1 life.",
            "Tap Skip on tricky prompts or Undo for host mis-taps. Last player standing wins."
        ),
        scoringPills = listOf(
            "-1 life" to "Right, repeat or timeout",
            "+1" to "Wrong answer (Casual)",
            "4s" to "Default turn clock"
        ),
        twist = "Filter Easy or Cinema questions, tune turn seconds (3s–7s), and tap Undo anytime."
    ),
    // 4. Category Fuse (Hot Bomb)
    "hot_bomb" to HowToPlaySpec(
        goal = "Name a category item and pass the phone before the hidden fuse explodes.",
        steps = listOf(
            "A category appears and a silent hidden countdown starts (10 to 30 seconds by default).",
            "Shout an unrepeated item that fits the category, then tap Pass and hand off immediately.",
            "Keep passing fast—the hidden fuse keeps running across handoffs until BOOM!",
            "Whoever holds the phone when it blows loses 1 of their 3 lives (or toggle non-elimination rounds)."
        ),
        scoringPills = listOf(
            "-1 life" to "Holding at BOOM",
            "3" to "Default lives",
            "2P" to "Split duel toggle"
        ),
        twist = "Turn on Split-Screen Duel for a face-to-face 2-player battle where the bomb bounces across the table."
    ),
    // 5. Answer or Penalty
    "answer_or_penalty" to HowToPlaySpec(
        goal = "Share an honest answer or take a lighthearted non-drinking group penalty on your turn.",
        steps = listOf(
            "Agree on safe group penalties before starting (hum a song, funny voice, or swap seats).",
            "Draw a Chill or Spicy question card on your turn.",
            "Choose freely: Answer Honestly, Take the Penalty, or spend one of your 2 free skips.",
            "Score +1 point either way so nobody ever feels pressured to overshare."
        ),
        scoringPills = listOf(
            "+1" to "Completed turn",
            "2" to "Free skips per player",
            "Pass" to "Pass It On (1x/game)"
        ),
        twist = "Once per game, use Pass It On to hand your question card over to another player."
    ),
    // 6. Truth or Challenge
    "truth_or_challenge" to HowToPlaySpec(
        goal = "Complete fun truths and upbeat challenges together with built-in safe alternatives.",
        steps = listOf(
            "Pick Truth or Challenge on your turn to draw a card.",
            "Do the card, switch to its Safe Alternative, or spend one of your 2 free skips.",
            "Get a thumbs-up from the room—finishing a Challenge within 60 seconds scores a bonus point.",
            "Hosts can skip any card freely; Spicy cards stay locked unless enabled."
        ),
        scoringPills = listOf(
            "+1" to "Completed card",
            "+2" to "Done within 60s",
            "-1" to "Skip past free cap"
        ),
        twist = "Every 6th turn deals a Group Challenge that everyone tries at the same time."
    ),
    // 7. Real or Made Up
    "fact_fiction" to HowToPlaySpec(
        goal = "Spot who invented a fake claim while everyone else shares real unusual facts.",
        steps = listOf(
            "Pass privately: Crew players read a real unusual fact on a topic; the Inventor sees only the topic and invents a bluff.",
            "Take turns sharing your fact out loud naturally without letting anyone see your screen.",
            "Ask follow-up questions and vote privately on who made theirs up.",
            "Reveal the Inventor alongside the verified true facts."
        ),
        scoringPills = listOf(
            "+1" to "Catch Inventor",
            "+1" to "Per player fooled",
            "0" to "On tie vote"
        ),
        twist = "Real facts remain visible on reveal for genuine 'wait, that's real?!' moments."
    ),
    // 8. Secret Pattern
    "secret_pattern" to HowToPlaySpec(
        goal = "Figure out the Rule Holder's hidden word pattern before reaching 12 test clues.",
        steps = listOf(
            "One random Rule Holder privately views the secret rule (such as 'words with double letters').",
            "Players take turns naming test words aloud; the Rule Holder taps Fits or Doesn't fit.",
            "Instead of testing a word, anyone may guess the rule—a wrong guess awards +1 to the Holder.",
            "First person to solve the pattern earns +3. After 12 test words, the rule reveals automatically."
        ),
        scoringPills = listOf(
            "+3" to "Solve the rule",
            "+1" to "Holder per miss",
            "12" to "Test clue limit"
        ),
        twist = "Enable Mystery Rule so even the Rule Holder only sees allowed Fits examples without seeing the pattern title."
    ),
    // 9. Letter Sprint
    "letter_sprint" to HowToPlaySpec(
        goal = "Be the fastest player in the room to shout a word fitting both category and starting letter.",
        steps = listOf(
            "A category and random starting letter appear together (Q, X, and Z are excluded).",
            "First person to shout a valid matching item wins the round—host calls a quick check on doubtful words.",
            "Tap the winner's badge to score +1 (or +2 with Long Word Bonus on 6+ letter answers).",
            "First player to reach 7 points (or leader after the round cap) wins."
        ),
        scoringPills = listOf(
            "+1" to "First valid shout",
            "+2" to "6+ letters (if enabled)",
            "7" to "Target score"
        ),
        twist = "Long Word Bonus rewards quick thinkers who pull clever 6+ letter words."
    ),
    // 10. Guess My Identity
    "guess_identity" to HowToPlaySpec(
        goal = "Uncover your secret identity using as few yes-or-no questions as possible.",
        steps = listOf(
            "Hold the phone facing outward toward the room so everyone else reads your secret identity.",
            "Ask yes-or-no questions around the circle while tracking each question on screen.",
            "Make your final guess whenever ready—solving earns +3 down to +1 based on questions used.",
            "A wrong final guess costs 1 point; rotate to the next player."
        ),
        scoringPills = listOf(
            "+3 to +1" to "Solved (by questions)",
            "-1" to "Wrong final guess",
            "Hint" to "1-word helper"
        ),
        twist = "Stuck? Tap Hint once per turn so the room can give you a single-word clue."
    ),
    // 11. Team Performance
    "team_performance" to HowToPlaySpec(
        goal = "Help your team guess as many words as possible in 45 seconds using the round's method.",
        steps = listOf(
            "Split into 2 or 3 teams. Each turn picks a method: Speak, Draw on pad, Silent Mime, Hum, or 3 Words Only.",
            "Act or clue cards strictly using that rule while teammates shout guesses for 45 seconds.",
            "Tap Correct (+1) for each win, or use your 1 free Pass for the turn.",
            "Rotate turns until everyone performs; highest team score wins."
        ),
        scoringPills = listOf(
            "+1" to "Per guessed word",
            "45s" to "Turn clock",
            "1" to "Pass per turn"
        ),
        twist = "Turn on Mix-Up mode to switch the performance rule halfway through a turn!"
    ),
    // 12. Either/Or
    "either_or" to HowToPlaySpec(
        goal = "Pick sides fast and spark funny mini-debates with zero pressure.",
        steps = listOf(
            "Two everyday or spicy choices appear side by side, like Beach vs Mountains.",
            "On three, everyone points or records their side together.",
            "Anyone can share why they picked it—no forced stories and cards skip freely.",
            "Play purely casual or turn on Rebel (+1 minority) and Hot Seat (+1 prediction) scoring."
        ),
        scoringPills = listOf(
            "Casual" to "Zero-pressure option",
            "+1" to "Rebel minority",
            "+1" to "Hot Seat prediction"
        ),
        twist = "Hot Seat lets one player guess which choice the room majority will pick before counting to three."
    ),
    // 13. Budget Draft
    "budget_draft" to HowToPlaySpec(
        goal = "Build the strongest 5-pick squad strictly inside a \$20 budget and win the room vote.",
        steps = listOf(
            "Choose a themed board (Blockbuster Film, Road Trip, Vault Heist, or Haunted Night).",
            "Player A secretly picks one \$5, \$3, or \$1 option per category while keeping enough budget for remaining slots.",
            "Pass to Player B to draft their own \$20 squad from the same board.",
            "Compare both squads side-by-side and let the room crown a winner (+1)."
        ),
        scoringPills = listOf(
            "\$20" to "Strict budget cap",
            "5" to "Categories per board",
            "+1" to "Room vote winner"
        ),
        twist = "Auto-budget guard prevents overspending early so you always afford all 5 slots!"
    ),
    // 14. Internal Stopwatch
    "stopwatch" to HowToPlaySpec(
        goal = "Stop a blind clock closest to your target second while hunting the Impostor.",
        steps = listOf(
            "Pass privately: Crew sees a target second (4–10s default); Impostors see a shifted decoy target (or blind '??.??').",
            "Tap Start, count silently with no live digits shown, and tap Stop (no talking while timing).",
            "Compare everyone's recorded times on the timeline to spot anyone noticeably off.",
            "Vote privately for the Impostor (+1 crew / +2 undetected impostor), or disable voting so closest Crew takes +1."
        ),
        scoringPills = listOf(
            "+1" to "Crew spots Impostor",
            "+2" to "Impostor escapes",
            "+1" to "Closest (no-vote mode)"
        ),
        twist = "Leaving or backgrounding cancels your blind run cleanly so nobody can peek at another timer."
    ),
    // 15. Secret Scale (1-10 Lineup)
    "intensity_scale" to HowToPlaySpec(
        goal = "Act out your secret 1-10 intensity so the Sorter lines everyone up in true order.",
        steps = listOf(
            "One player becomes the Sorter; every other player secretly sees a unique number from 1 to 10.",
            "Read the reaction scenario aloud (e.g. 'You spot a giant spider in your sneaker').",
            "Actors perform the reaction at the drama level of their hidden number (1 = tiny, 10 = full panic).",
            "The Sorter arranges players lowest to highest before revealing real numbers and points."
        ),
        scoringPills = listOf(
            "+1" to "Sorter per exact slot",
            "+1" to "Actor within 1 step",
            "Silent" to "Face-only option"
        ),
        twist = "Turn on Silent Round to restrict reactions strictly to facial expressions with zero words or sound."
    ),
    // 16. Hidden Rating
    "hidden_rating" to HowToPlaySpec(
        goal = "Give 3 personal examples from a secret 1-10 rating while friends guess your number.",
        steps = listOf(
            "The Rater holds-to-peek on screen to check their hidden 1-10 rating for the prompt.",
            "They name three films, foods, or habits they personally score at that rating.",
            "Everyone else locks in their guess from 1 to 10 before the true score reveals.",
            "Exact guesses score +3, off-by-1 earns +1, and wider misses score +1 for the Rater."
        ),
        scoringPills = listOf(
            "+3" to "Exact guess",
            "+1" to "Off by 1",
            "+1" to "Rater per wide miss"
        ),
        twist = "Hold-to-peek conceals the rating again the instant your thumb lifts off the card!"
    ),
    // 17. Deep Questions
    "deep_questions" to HowToPlaySpec(
        goal = "Enjoy meaningful, unhurried conversations across three gentle levels with zero scores.",
        steps = listOf(
            "Cards progress across 12 total turns from Tier 1 (Light) through Tier 2 and Tier 3 (Deeper).",
            "Take turns answering while others listen openly without interrupting.",
            "Skip any prompt with zero pressure, or tap Swap to pass the card to the next friend.",
            "Wrap up smoothly on the built-in final Gratitude card."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "3 tiers" to "Light to deep",
            "Swap" to "Pass card option"
        ),
        twist = "Always Chill-safe with a Swap card button and a calming gratitude finale."
    ),
    // 18. Never Have I Ever
    "never_have_i_ever" to HowToPlaySpec(
        goal = "See who has done each confession—starting with 5 fingers up and zero drinking.",
        steps = listOf(
            "Everyone begins the round with 5 fingers (lives) shown on screen.",
            "Read 'Never have I ever...' aloud and tap anyone who has done it to take 1 finger down.",
            "Telling the story behind a finger is strictly optional—nobody gets pressured.",
            "Last player holding fingers across the 15-card deck wins!"
        ),
        scoringPills = listOf(
            "5" to "Starting fingers",
            "Safe" to "Zero drinking rules",
            "15" to "Default deck"
        ),
        twist = "Starts Chill and family-friendly; Spicy prompts stay hidden unless toggled."
    ),
    // 19. Most Likely
    "likely" to HowToPlaySpec(
        goal = "Vote secretly on who best fits each prompt and reveal animated totals with ties handled fairly.",
        steps = listOf(
            "Preview a 'Who is most likely to...' prompt (replace or load custom prompts before starting votes).",
            "Pass the phone so each player taps their private choice without peeking.",
            "Reveal the animated vote bars—ties are clearly labeled and shared cleanly.",
            "Toggle optional +1 Winner Scoring or play casually for laughs."
        ),
        scoringPills = listOf(
            "Crown" to "Most voted pick",
            "Optional" to "+1 score toggle",
            "Tie-safe" to "Shared ties"
        ),
        twist = "Lighthearted starter bank supports custom text prompts cleanly with zero embarrassing questions."
    ),
    // 20. Choose One
    "choose_one" to HowToPlaySpec(
        goal = "Commit secretly to Option A or Option B—minority picks can earn courage points.",
        steps = listOf(
            "Read Option A and Option B aloud from the card.",
            "Pass the phone so everyone privately locks in their side across 5 default rounds.",
            "Discuss briefly (when Switch is enabled, players can change sides once before reveal).",
            "Reveal vote totals together: whenever votes split unevenly, the minority earns +1."
        ),
        scoringPills = listOf(
            "+1" to "Minority pick",
            "Switch" to "Optional side flip",
            "5" to "Default rounds"
        ),
        twist = "Turn on Switch so persuasive debaters can flip undecided friends right before reveal!"
    ),
    // 21. Village Mystery
    "village_mystery" to HowToPlaySpec(
        goal = "Villagers eliminate every hidden Wolf before Wolves match their numbers.",
        steps = listOf(
            "Pass uniformly during Night so every alive player taps through calmly and power roles stay hidden by timing.",
            "Wolves pick a night victim, the Seer inspects one suspect, and the Healer protects one player.",
            "At dawn, learn who fell (or got saved!), debate for 3 minutes, and vote out a suspect.",
            "Alternate Night and Day until Villagers remove every Wolf or Wolves reach parity."
        ),
        scoringPills = listOf(
            "Villagers" to "Remove all Wolves",
            "Wolves" to "Equal Villagers",
            "3m" to "Day debate clock"
        ),
        twist = "Enable Fog Night to hide the Seer's inspection result until morning breaks!"
    ),
    // 22. City Undercover
    "city_undercover" to HowToPlaySpec(
        goal = "Citizens unmask all Spies while pulling off playful secret side missions.",
        steps = listOf(
            "Night pass: Spies choose a target, Detective investigates one player, and Bodyguard protects one.",
            "Citizens also receive harmless stealth side missions (like casually saying 'banana' in debate).",
            "By Day, debate and vote out a suspect—tied votes trigger one re-vote before sparing everyone on a second tie.",
            "Winning side earns +1, and completed Citizen missions add +1 bonus."
        ),
        scoringPills = listOf(
            "+1" to "Winning team",
            "+1" to "Stealth mission",
            "1x" to "Tie revote rule"
        ),
        twist = "Secret Citizen missions turn quiet crew turns into sneaky comedy improv."
    ),
    // 23. Rapid Duel
    "rapid_duel" to HowToPlaySpec(
        goal = "Name a valid category item and bounce the orb back before your timer expires.",
        steps = listOf(
            "Lay the phone flat between two facing players in full 50/50 rotated split screen.",
            "Starting with 4 seconds, the player holding the orb names an item and taps their pad to pass it.",
            "Every clean pass cuts 0.3 seconds off the next turn! Hesitate, repeat, or time out and lose the point.",
            "First player to 3 points (Best of 5) wins and stays on for the next challenger."
        ),
        scoringPills = listOf(
            "First to 3" to "Best of 5 match",
            "4s" to "Opening clock",
            "-0.3s" to "Faster per pass"
        ),
        twist = "Both screen halves face outward upright so two players play across the table comfortably."
    ),
    // 24. Forbidden Clues
    "forbidden" to HowToPlaySpec(
        goal = "Get your team to guess the target word without saying any forbidden word shown below it.",
        steps = listOf(
            "Pass privately to the describer, tap Reveal card & start, and hide the screen from teammates.",
            "Describe the target freely—never say, spell, rhyme with, or act out any listed forbidden word.",
            "Tap Correct (+1), Skip (0) whenever stuck, or Forbidden word used (0) if a banned clue slips out.",
            "Switch teams or players when the timer ends; highest total score wins."
        ),
        scoringPills = listOf(
            "+1" to "Correct guess",
            "0" to "Skip (unlimited)",
            "0" to "Forbidden word used"
        ),
        twist = "Filter General or verified Cinema decks and Easy / Medium / Hard difficulty across 45s, 60s, or 90s rounds."
    ),
    // 25. Three-Round Charades
    "three_round_charades" to HowToPlaySpec(
        goal = "Outscore rival teams across three rounds using one player-written word pool.",
        steps = listOf(
            "Setup: every player secretly types 3 words or inside jokes into one shared word bowl.",
            "Round 1 (Speak, 45s turns): describe the word freely without saying it.",
            "Round 2 (Silent Mime): act out the exact same words with zero sounds; tap Correct (+1) or use 1 free Pass.",
            "Round 3 (3 Words Only): clue the recycled pool using at most three words per card! Highest total wins."
        ),
        scoringPills = listOf(
            "+1" to "Per guessed word",
            "45s" to "Turn clock",
            "3 stages" to "Speak / Mime / 3 Words"
        ),
        twist = "Because the exact same inside jokes repeat in Stage 3, tiny 3-word clues become hilarious!"
    ),
    // 26. Forehead Guessing
    "forehead" to HowToPlaySpec(
        goal = "Guess as many cards as possible in 60 seconds while friends shout clues.",
        steps = listOf(
            "Hold the phone outward at arm's length or on your forehead facing away from yourself.",
            "The room shouts clues without saying any word displayed on screen.",
            "Another player taps Correct (+1) or Skip—or enable optional Tilt controls in setup.",
            "Check your guessed and skipped summary at the buzzer, then pass to the next guesser."
        ),
        scoringPills = listOf(
            "+1" to "Correct guess",
            "60s" to "Default timer",
            "Tilt" to "Optional toggle"
        ),
        twist = "Draws verified offline Movies, Actors & Characters—with large readable text and tap controls always ready."
    ),
    // 27. Couple Connection
    "couple_connection" to HowToPlaySpec(
        goal = "Share thoughtful, relaxed conversations face-to-face with zero scoreboards.",
        steps = listOf(
            "Place the phone between two players (use the Tabletop Flip toggle so prompts face both upright).",
            "Read and answer each Chill prompt across 12 cards at your own pace, or skip anytime.",
            "Tap Reveal Follow-up after both share for a suggested deeper bonus question.",
            "Close out together by picking whichever answer surprised you most."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "2P" to "Tabletop flip",
            "Follow" to "Bonus question"
        ),
        twist = "Rotated split display lets two people read comfortably across a table."
    ),
    // 28. Open Table
    "open_table" to HowToPlaySpec(
        goal = "Give everyone equal space in group discussions with 30s mic turns and Good Point tokens.",
        steps = listOf(
            "Draw a big 'what do you think?' discussion card.",
            "Each player shares their take during an uninterrupted 30-second mic timer.",
            "The Moderator can tap 'Be kind' anytime to gently pause heated talk.",
            "Award 1 Good Point token to someone else each turn to celebrate Best Voice."
        ),
        scoringPills = listOf(
            "30s" to "Mic timer",
            "+1" to "Good Point token",
            "Crown" to "Best Voice winner"
        ),
        twist = "One-tap 'Be kind' timer pause helps shy players get heard without interruptions."
    ),
    // 29. Know My Favorites
    "know_my_favorites" to HowToPlaySpec(
        goal = "Predict the Subject's real favorite picks across 5 quick prompts.",
        steps = listOf(
            "Pick one Subject player and draw a category, like Comfort Food.",
            "The Subject privately writes their real answer while everyone guesses aloud or on notes.",
            "Reveal the Subject's answer and tap everyone who matched (+1 point).",
            "Finish all 5 prompts per Subject (Prompt 5 flips to 'Least Favorite' for +2 points!) before rotating."
        ),
        scoringPills = listOf(
            "+1" to "Exact match",
            "+2" to "Least Favorite card",
            "5" to "Prompts per Subject"
        ),
        twist = "Card 5 flips to 'Least Favorite' and pays double points (+2) for accurate reads!"
    ),
    // 30. Estimate and Vote
    "estimate_and_vote" to HowToPlaySpec(
        goal = "Submit an accurate number estimate and spot whose guess landed farthest from reality.",
        steps = listOf(
            "Read a verifiable numeric trivia question aloud (such as height, distance, or year).",
            "Pass privately so everyone secretly types a number estimate.",
            "Review all numbers together and vote for whichever guess looks farthest off (not your own).",
            "Reveal the real answer across 4 rounds: closest estimate gets +3, outlier catch gets +1."
        ),
        scoringPills = listOf(
            "+3" to "Closest estimate",
            "+1" to "Spot furthest miss",
            "4" to "Default rounds"
        ),
        twist = "Even when you miss the trivia fact, spotting the wildest outlier estimate still earns points!"
    ),
    // 31. Bluff Trivia
    "bluff_trivia" to HowToPlaySpec(
        goal = "Invent convincing fake trivia answers to trick friends while finding the real truth.",
        steps = listOf(
            "Read the trivia prompt, then pass privately so every player writes a believable fake.",
            "Exact matches to the real answer are quietly flagged & credited automatically so you write a fake instead.",
            "All fakes shuffle alongside the truth—everyone votes secretly (no self-votes).",
            "Play 4 rounds: spotting truth scores +2, fooling a friend pays +1, and the Final Round doubles points!"
        ),
        scoringPills = listOf(
            "+2" to "Pick the truth",
            "+1" to "Per friend fooled",
            "2x" to "Final round bonus"
        ),
        twist = "Double-point Final Round lets trailing players stage dramatic comebacks."
    ),
    // 32. Comedy Vote
    "comedy_vote" to HowToPlaySpec(
        goal = "Write anonymous punchlines to silly setup prompts and earn the table's favorite votes.",
        steps = listOf(
            "Read the comedy prompt, then pass the phone for silent punchline entries.",
            "All punchlines appear shuffled anonymously (hosts can remove any off-color line before voting).",
            "Pass again to vote privately for your favorite answer (never your own).",
            "Play 4 default rounds: every vote gives +1 plus a +1 round-winner bonus!"
        ),
        scoringPills = listOf(
            "+1" to "Per vote received",
            "+1" to "Round winner bonus",
            "4" to "Default rounds"
        ),
        twist = "Keep lines snappy—host moderation removes any awkward entry before ballots open."
    ),
    // 33. Word Intruder
    "word_intruder" to HowToPlaySpec(
        goal = "Expose the player without the secret word through one-word clues—or survive if it's you.",
        steps = listOf(
            "Pass privately: Crew sees the secret word; the Intruder sees nothing (or a close decoy word if toggled).",
            "Go around twice giving ONE related clue word per turn (no synonyms or saying the word).",
            "Discuss suspicions and vote privately for the Intruder.",
            "Even if caught, the Intruder gets 1 final shot to guess the secret word for bonus points!"
        ),
        scoringPills = listOf(
            "+2" to "Catch Intruder",
            "+3" to "Intruder escapes",
            "+2" to "Last-chance guess"
        ),
        twist = "Enable Similar Word Decoy so even the Intruder isn't immediately sure whether they have the real word!"
    ),
    // 34. Silent Assassin
    "wink_murder" to HowToPlaySpec(
        goal = "Catch the secret Murderer before they quietly wink out every Civilian.",
        steps = listOf(
            "Pass privately to deal Murderer, Civilian, and optional Detective cards.",
            "Put the phone down and talk normally—Murderers knock players out with discreet winks (never touching).",
            "If winked at, wait 2 calm seconds, then fold your arms cleanly.",
            "When ready (or suspecting two witnesses), call the catch, reveal roles, and award +1 to the winning side!"
        ),
        scoringPills = listOf(
            "+1" to "Civilians / Detective",
            "+1" to "Murderers",
            "2s" to "Wink reaction cue"
        ),
        twist = "Keep Detective enabled so one investigator can watch eyes across the circle."
    ),
    // 35. Party Card Mix
    "party_card_mix" to HowToPlaySpec(
        goal = "Keep turns flowing through a zero-repeat mix of questions, songs, categories & mini-tasks.",
        steps = listOf(
            "Draw the top card on your turn—prompts rotate cleanly across 5 upbeat card styles.",
            "Complete the card, take a light group penalty, or spend one of your 2 free skips.",
            "Cards never repeat during a session until the full 15-card deck clears.",
            "Toggle optional +1 per completed card or keep play 100% score-free."
        ),
        scoringPills = listOf(
            "+1" to "Per card (optional)",
            "2" to "Free skips",
            "5" to "Prompt styles"
        ),
        twist = "Zero setup decisions—open anytime when you want instant mixed group energy."
    ),
    // 36. Survey Showdown
    "survey_showdown" to HowToPlaySpec(
        goal = "Match what the room wrote rather than guessing obscure answers.",
        steps = listOf(
            "A survey question appears (e.g. 'Name something people bring to a beach').",
            "Pass privately so everyone types one answer without peeking.",
            "Reveal all entries together; the host taps matching phrasings to merge twin answers into one group.",
            "Across 4 default rounds, earn points equal to how many friends matched you (unique solo answers score 0)."
        ),
        scoringPills = listOf(
            "+N pts" to "Friends matching you",
            "0" to "Unique solo answer",
            "4" to "Default rounds"
        ),
        twist = "Your friends ARE the survey—predicting tonight's table mindset beats trivia!"
    ),
    // 37. Biggest Wins
    "biggest_wins" to HowToPlaySpec(
        goal = "Pick whichever of 4 options holds the highest true real-world measurement.",
        steps = listOf(
            "A measurable prompt appears (like tallest tower or oldest city) with numbers hidden.",
            "Each player secretly picks 1 of the 4 choices (supports 2P pass/split play too).",
            "Reveal real sourced values side by side—picking the highest measurement scores +2.",
            "Play through 6 default rounds; highest total wins."
        ),
        scoringPills = listOf(
            "+2" to "Highest true pick",
            "2P" to "Supports 2 players",
            "6" to "Default rounds"
        ),
        twist = "Fast tap choices with zero typing—great for rapid intuition battles."
    ),
    // 38. Name It Challenge (Prove It!)
    "prove_it" to HowToPlaySpec(
        goal = "Raise the topic bid if you know enough answers—or hit Prove It! to test your rival on the clock.",
        steps = listOf(
            "Reveal a category (All, Movies, or General) and bid how many items you can name.",
            "The next player either raises the bid or taps Challenge ('Prove It!') to lock it in.",
            "The bidder gets 30 seconds to name all promised items while the host counts them off.",
            "Finish the full bid to score +1 toward the target score (5 default); fail and the challenger gets +1."
        ),
        scoringPills = listOf(
            "+1" to "Bid completed",
            "+1" to "Challenger if failed",
            "5" to "Default win target"
        ),
        twist = "Adjust max bid caps and round timer in setup, and tap +/- live while counting items aloud."
    ),
    // 39. Self-View Grid
    "self_view_grid" to HowToPlaySpec(
        goal = "Guess where the Subject placed themselves on two positive personality trait axes.",
        steps = listOf(
            "The Subject secretly taps a dot on a 1–10 x 1–10 grid (e.g. Organized vs Cozy).",
            "Friends pass the phone and drag their guess pins (or use +/- nudges) without peeking.",
            "Reveal all friend pins together beside the Subject's secret spot.",
            "Top 3 closest friends score +3 / +2 / +1, and the Subject earns +1 per guess within 2 units."
        ),
        scoringPills = listOf(
            "+3 / +2 / +1" to "Closest 3 pins",
            "+1" to "Subject (within 2)",
            "Kind" to "100% upbeat traits"
        ),
        twist = "Strictly warm, complimentary traits—zero mean prompts ever appear."
    ),
    // 40. Codeword Teams
    "codeword_teams" to HowToPlaySpec(
        goal = "Reveal all of your team's secret tiles on a 5x5 grid before hitting the black Losing word.",
        steps = listOf(
            "Split into two teams with one Spymaster each. Spymasters unlock the Key Shield toggle on screen to peek safely.",
            "Give ONE clue word plus a count (e.g. 'Ocean 3') linking that many of your team's board tiles.",
            "Teammates tap cards: own color continues the turn; Neutral or Opponent card ends the turn.",
            "Tapping the black Losing word ends the game immediately with a win for the other team."
        ),
        scoringPills = listOf(
            "5x5" to "Word board",
            "Shield" to "Spymaster key lock",
            "Black" to "Instant loss tile"
        ),
        twist = "On-board Key Shield keeps the secret color map locked behind a safety confirmation prompt."
    ),
    // 41. Match-Free Answers
    "dont_say_same" to HowToPlaySpec(
        goal = "Think of a category item nobody else says aloud at the exact same moment.",
        steps = listOf(
            "Read the category and think quietly during the prep countdown, then count 3-2-1!",
            "Everyone shouts ONE valid answer simultaneously on zero.",
            "Host taps players whose answers matched someone else (-1 of 3 lives, with Undo anytime).",
            "Last player with lives wins (or declare a tie/rematch on simultaneous knockout). Toggle Casual for +1 unique points."
        ),
        scoringPills = listOf(
            "-1 life" to "Matched answer",
            "3" to "Default lives",
            "Casual" to "+1 unique mode"
        ),
        twist = "Turn on Casual mode when you want scores for unique answers instead of player elimination."
    ),
    // 42. Rare Answer
    "rare_answer" to HowToPlaySpec(
        goal = "Write a valid category answer that nobody else in the room wrote.",
        steps = listOf(
            "A category appears and everyone secretly types one valid item.",
            "Reveal all answers; the host merges near-twin spellings and marks invalid answers for 0.",
            "Only you wrote it = +3, shared by two players = +1, three or more = 0.",
            "Play through 5 default rounds; highest score wins."
        ),
        scoringPills = listOf(
            "+3" to "Only you wrote it",
            "+1" to "Shared by 2",
            "0" to "3+ or invalid"
        ),
        twist = "Opposite strategy from Survey Showdown—dig past the obvious first answers!"
    ),
    // 43. Similar Question Intruder
    "prompt_impostor" to HowToPlaySpec(
        goal = "Spot who answered a slightly different question, or blend in as the Impostor.",
        steps = listOf(
            "Pass privately: Crew sees Question A while the Impostor gets tricky Question B.",
            "Type answers privately (or switch to Speak-Aloud mode in setup) while questions stay hidden.",
            "Discuss whose answer sounds strangely off-topic, then submit private votes.",
            "Reveal both questions and the Impostor! Tie votes award 0 survivor points."
        ),
        scoringPills = listOf(
            "+1" to "Catch Impostor",
            "+2" to "Impostor escapes",
            "0" to "On tie vote"
        ),
        twist = "Mix Questions & Numbers or switch between Secret Typing and Speak-Aloud mode right in setup."
    ),
    // 44. Number Question Intruder
    "number_intruder" to HowToPlaySpec(
        goal = "Spot whose secret number answered a shifted prompt—or survive via a tie.",
        steps = listOf(
            "Pass privately: Crew receives Numeric Question A; the Intruder gets shifted Numeric Question B.",
            "Everyone enters a secret number, then all numbers appear together with questions still hidden.",
            "Justify why your number makes sense and vote out the outlier.",
            "Important rule: any vote tie breaks in the Intruder's favor (+2)!"
        ),
        scoringPills = listOf(
            "+1" to "Catch Intruder",
            "+2" to "Intruder or Tie",
            "Hidden" to "Questions till reveal"
        ),
        twist = "Because tie votes award +2 to the Intruder, a confident alibi can steal the round!"
    ),
    // 45. Word Link
    "word_link" to HowToPlaySpec(
        goal = "Chain real two-word compounds around the circle—first to 10 points wins.",
        steps = listOf(
            "Start from the prompt word on screen, such as 'Fire'.",
            "The active player says a word creating a real phrase ('Fire-work'), leaving 'work' as the next link.",
            "Tap Next Link (+1) or Challenge a fake compound (invalid link or false challenge costs -1).",
            "Stuck past 10 seconds? Tap Hint to flash a real matching starting letter."
        ),
        scoringPills = listOf(
            "+1" to "Valid link",
            "-1" to "Bad link / challenge",
            "10" to "Target score"
        ),
        twist = "Works smoothly as a circle party game OR a quick 2P face-to-face split duel!"
    ),
    // 46. Reverse Voice Challenge
    "reverse_voice" to HowToPlaySpec(
        goal = "Mimic a reversed 4-second audio clip and hear your imitation flipped back forward!",
        steps = listOf(
            "Allow microphone access (audio stays 100% in RAM inside this game and wipes every round).",
            "Speaker A records up to 4 seconds; tap Play Reversed so Imitator B can listen up to twice.",
            "Record Player B mimicking that reversed gibberish, then tap Reveal Forward to play it back!",
            "Rate closeness from 1–5 stars (plus optional +1 for funny original lines)."
        ),
        scoringPills = listOf(
            "1-5" to "Mimic closeness",
            "+1" to "Funny original line",
            "RAM" to "Cleared per round"
        ),
        twist = "Punchy, multi-syllable movie quotes reverse into the funniest sounds when flipped forward!"
    ),
    // 47. Random Picker
    "random_picker" to HowToPlaySpec(
        goal = "Pick a player fairly in seconds using animated Name Draw or multi-touch Finger Hold.",
        steps = listOf(
            "Choose either Name Draw or multi-touch Finger Hold at the top.",
            "Optionally enable 'Avoid repeats until everyone picked' so turns rotate fairly.",
            "For Name Draw, tap Pick a player fairly; for Finger Hold, place 2+ fingers on the pad for 1.3s (or tap Quick accessible pick).",
            "Use the picked friend to go first, settle a tie, or kick off the next game."
        ),
        scoringPills = listOf(
            "None" to "Utility picker",
            "2" to "Picker modes",
            "Fair" to "Skip repeats toggle"
        ),
        twist = "Switch to Finger Hold for instant multi-touch table picks—plus an accessible single-tap button anytime."
    ),
    // 48. Three-Way Choice
    "three_way_choice" to HowToPlaySpec(
        goal = "Assign Keep, Trade, or Ditch to three picks and defend your reasoning inside 20 seconds (18+ hub filter).",
        steps = listOf(
            "Unlock via the 18+ filter in the hub; toggle between Chill Keep/Trade/Ditch trios or fictional Kiss/Marry/Kill.",
            "Assign each of the three slots before the 20-second pitch timer expires.",
            "Only fictional characters, foods, or objects appear—never real classmates, coworkers, or friends.",
            "Pass to the next player or draw a fresh trio anytime with zero scores."
        ),
        scoringPills = listOf(
            "None" to "Zero scoring",
            "20s" to "Pitch timer",
            "18+" to "Host hub gate"
        ),
        twist = "Includes both playful food/object Keep-Trade-Ditch trios and strictly fictional character trios."
    ),
    // 49. Anonymous Vote
    "anonymous_vote" to HowToPlaySpec(
        goal = "See what the group thinks on lighthearted questions without ever keeping who voted for whom.",
        steps = listOf(
            "Read a group question aloud (e.g. 'Who survives a zombie apocalypse longest?').",
            "Pass the phone across 5 default rounds so each player privately taps their pick.",
            "Individual voter choices discard immediately on save—only aggregate totals survive.",
            "Sensitive appearance or relationship prompts stay excluded at Chill level."
        ),
        scoringPills = listOf(
            "None" to "Totals only",
            "0" to "Voter log kept",
            "5" to "Default rounds"
        ),
        twist = "No individual ballot is ever saved or displayed—only group counts appear at reveal!"
    )
)

/** Returns this [GameDefinition] with the goal-first plain-English rules applied. */
fun GameDefinition.withFullRules(): GameDefinition =
    howToPlayContent[id]?.let { copy(howToPlay = it) } ?: this
