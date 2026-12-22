package app.pokeplan.care

enum class SkillGroup(val label: String, val line: String) {
    MINDFULNESS("Mindfulness", "Notice what is happening, here and now"),
    DISTRESS_TOLERANCE("Distress tolerance", "Get through a hard moment without making it worse"),
    EMOTION_REGULATION("Emotion regulation", "Understand a feeling and change what you can"),
    INTERPERSONAL("Interpersonal effectiveness", "Ask, say no and keep your relationships and self-respect"),
    GROUNDING("Grounding", "Come back to the room and to your body"),
}

/**
 * One page of a walk-through (CARE.md 3.2): what to do, an optional line of why or how, and an optional question to
 * answer for yourself. A [prompt] is shown with a text box that lives on that page only: it is never saved, logged or
 * sent anywhere (skills responses stay private CARE data).
 */
data class SkillStep(val text: String, val detail: String? = null, val prompt: String? = null)

/** [source] names where the skill comes from; the wording of the steps is ours, the method is the cited one. */
data class Skill(
    val id: String, val group: SkillGroup, val name: String, val use: String, val steps: List<SkillStep>,
    val source: String, val calmBreak: Boolean = false,
)

object Skills {
    private const val DBT = "Linehan, DBT Skills Training Handouts and Worksheets, 2nd ed. (2015)"
    private const val COMMON = "A common grounding exercise, not from the DBT handouts"

    val all: List<Skill> = listOf(
        Skill(
            "wise-mind", SkillGroup.MINDFULNESS, "Wise mind", "When feelings and facts pull in different directions.",
            listOf(
                SkillStep("Notice what your feelings say.", "Emotion mind: how you feel, what you want to do right now.", "What do your feelings say?"),
                SkillStep("Notice what the facts say.", "Reasonable mind: what you can check, plan and prove.", "What do the facts say?"),
                SkillStep("Breathe in on \"wise\", out on \"mind\".", "Wise mind is where the two overlap, a calm place you already have."),
                SkillStep("Ask: what do I know, deep down, is right here?", "The answer is often quiet and feels settled. If none comes, that is fine; try again another day.", "What came up, if anything?"),
            ),
            "$DBT: Mindfulness, Wise Mind",
        ),
        Skill(
            "observe", SkillGroup.MINDFULNESS, "Observe", "To step back from a thought or feeling instead of being carried by it.",
            listOf(
                SkillStep("Pick one thing to watch: your breath, a sound, or a feeling in your body.", null, "What did you pick?"),
                SkillStep("Just notice it, without words if you can.", "Watch it come and go, like a cloud. You are not trying to change it."),
                SkillStep("When your mind wanders, notice that, and come back.", "Wandering is normal and not a mistake; coming back is the practice."),
            ),
            "$DBT: Mindfulness, \"What\" skills",
        ),
        Skill(
            "describe", SkillGroup.MINDFULNESS, "Describe", "To put words to what is happening without adding a story.",
            listOf(
                SkillStep("Say what you notice, in plain words.", "For example \"I feel tightness in my chest\" or \"I'm having the thought that I'll fail\".", "What do you notice right now?"),
                SkillStep("Stick to what you can observe.", "What you could see, hear or feel in your body, not what you think it means."),
                SkillStep("Leave out guesses about why.", "Reasons and other people's motives are a story. Put them down for now."),
            ),
            "$DBT: Mindfulness, \"What\" skills",
        ),
        Skill(
            "participate", SkillGroup.MINDFULNESS, "Participate", "To be fully in what you are doing.",
            listOf(
                SkillStep("Choose one activity to do now.", "Washing up, walking, a game, a chat; anything counts.", "What will you do?"),
                SkillStep("Throw yourself into it, one thing at a time.", "Let go of watching yourself; just do it."),
                SkillStep("When you drift, gently come back to it.", "Each return is the skill working."),
            ),
            "$DBT: Mindfulness, \"What\" skills",
        ),
        Skill(
            "non-judging", SkillGroup.MINDFULNESS, "Non-judgemental stance", "When you catch yourself calling things good, bad, stupid or awful.",
            listOf(
                SkillStep("Notice the judgement.", "Words like \"should\", \"stupid\", \"terrible\", or a tone of voice.", "What was the judgement?"),
                SkillStep("Say the facts instead: what happened, and what you feel.", "A judgement says \"I'm useless\"; the facts say \"I missed the deadline and I feel ashamed\".", "Say it again with only facts."),
                SkillStep("Don't judge yourself for judging.", "Everyone does it. Noticing is the step."),
            ),
            "$DBT: Mindfulness, \"How\" skills",
        ),
        Skill(
            "stop", SkillGroup.DISTRESS_TOLERANCE, "STOP", "When you are about to act on an urge.",
            listOf(
                SkillStep("Stop: freeze for a moment.", "Don't move or react. Just pause."),
                SkillStep("Take a step back: breathe.", "Take a slow breath, or step away if you can."),
                SkillStep("Observe what is going on, inside and around you.", "Thoughts, feelings, body, other people, the facts.", "What is going on?"),
                SkillStep("Proceed mindfully: what will help, not hurt?", "Think about your goals before you act.", "What would help here?"),
            ),
            "$DBT: Distress tolerance, crisis survival skills (STOP)",
        ),
        Skill(
            "tipp", SkillGroup.DISTRESS_TOLERANCE, "TIPP", "When a feeling is so strong you can't think.",
            listOf(
                SkillStep(
                    "Temperature: cool your face with cold water.",
                    "Hold a cold pack or cold water on your eyes and cheeks for about 30 seconds. Skip this one if you have a heart condition, take a beta-blocker or a medicine that slows your heart, or are unsure; ask a doctor first. The other three are safe to do.",
                ),
                SkillStep("Intense exercise: a short burst, like a brisk walk or jumping jacks.", "A few minutes is enough. Stop if you feel unwell.", "What movement will you do?"),
                SkillStep("Paced breathing: breathe out longer than you breathe in.", "Slow, deep belly breaths: in about 4, out about 6."),
                SkillStep("Paired muscle relaxation: tense as you breathe in, let go as you breathe out.", "Work through your body, one group at a time, saying \"relax\" on the way out."),
            ),
            "$DBT: Distress tolerance, crisis survival skills (TIPP)",
        ),
        Skill(
            "paced-breathing", SkillGroup.DISTRESS_TOLERANCE, "Paced breathing", "To calm your body in a minute or two.",
            listOf(
                SkillStep("Breathe in for about 4 seconds.", "Into your belly, not your chest."),
                SkillStep("Breathe out for about 6.", "A longer breath out is what slows the body. Exact numbers matter less than \"out is longer than in\"."),
                SkillStep("Keep going for a minute or two; the calm break paces it for you."),
            ),
            "$DBT: Distress tolerance, crisis survival skills (TIPP)", calmBreak = true,
        ),
        Skill(
            "self-soothe", SkillGroup.DISTRESS_TOLERANCE, "Self-soothe", "To be kind to yourself through the five senses.",
            listOf(
                SkillStep("Sight: look at something you find beautiful.", "A view, a photo, flowers, a pattern.", "What will you look at?"),
                SkillStep("Sound: music or a sound you like.", "Birdsong, rain, a favourite song.", "What will you listen to?"),
                SkillStep("Smell: something you like the scent of.", "Soap, coffee, a candle, fresh air.", "What will you smell?"),
                SkillStep("Taste: eat or drink one thing slowly.", "Notice every flavour; there is no need to hurry.", "What will you taste?"),
                SkillStep("Touch: something soft or warm.", "A blanket, a warm shower, a pet, a smooth stone.", "What will you touch?"),
            ),
            "$DBT: Distress tolerance, crisis survival skills (self-soothe)",
        ),
        Skill(
            "accepts", SkillGroup.DISTRESS_TOLERANCE, "Distract with ACCEPTS", "To get through a moment until it passes.",
            listOf(
                SkillStep("Activities: do something that fills your attention.", "Tidy, call a friend, go for a walk, play a game.", "What could you do?"),
                SkillStep("Contributing: do something for someone else.", "A kind message, a small favour."),
                SkillStep("Comparisons: compare with a harder time you got through.", "Or with people who have it harder. Use gently."),
                SkillStep("Emotions: bring up a different feeling.", "A funny video, a happy song, a good memory.", "What would make you smile?"),
                SkillStep("Pushing away: park the problem for now.", "Imagine boxing it up and putting it on a shelf. You can come back later."),
                SkillStep("Thoughts: fill your mind with something else.", "Count backwards, do a puzzle, name animals A to Z."),
                SkillStep("Sensations: a strong but safe feeling.", "Hold ice, take a hot or cold shower, squeeze a stress ball."),
            ),
            "$DBT: Distress tolerance, crisis survival skills (ACCEPTS)",
        ),
        Skill(
            "radical-acceptance", SkillGroup.DISTRESS_TOLERANCE, "Radical acceptance", "When something can't be changed right now.",
            listOf(
                SkillStep("Notice that you are fighting reality.", "\"It shouldn't be like this\", \"Why me?\"", "What are you fighting?"),
                SkillStep("Remind yourself: this is how it is right now.", "There are causes behind it, even if you can't see them. It is allowed to be painful."),
                SkillStep("Accept it with your mind and body: relax your face, open your hands.", "A half-smile and open palms can help your body follow."),
                SkillStep("Accepting is not approving.", "It frees you from fighting what already happened, so you can act.", "What can you do next, even a small thing?"),
            ),
            "$DBT: Distress tolerance, reality acceptance skills (radical acceptance)",
        ),
        Skill(
            "pros-cons", SkillGroup.DISTRESS_TOLERANCE, "Pros and cons", "Before acting on a strong urge.",
            listOf(
                SkillStep("Name the urge.", null, "What is the urge?"),
                SkillStep("List the pros and cons of acting on it.", "Be honest about both.", "Pros and cons of acting?"),
                SkillStep("List the pros and cons of not acting on it.", "Don't skip the pros of acting; it works better when you are fair.", "Pros and cons of not acting?"),
                SkillStep("Look at the short and the long term.", "What do you want a week from now?"),
            ),
            "$DBT: Distress tolerance, crisis survival skills (pros and cons)",
        ),
        Skill(
            "name-it", SkillGroup.EMOTION_REGULATION, "Name the emotion", "When you feel something but can't tell what.",
            listOf(
                SkillStep("What happened just before?", "The event that set it off, in a few words.", "What happened?"),
                SkillStep("What do you notice in your body?", "Chest, stomach, jaw, hands, breath.", "What do you feel in your body?"),
                SkillStep("What do you want to do?", "The urge: hide, shout, run, cry, reach out.", "What is the urge?"),
                SkillStep("Put a name to it: sad, scared, angry, ashamed...", "Try a few and see which fits; there can be more than one.", "What would you call it?"),
            ),
            "$DBT: Emotion regulation, understanding and naming emotions",
        ),
        Skill(
            "check-facts", SkillGroup.EMOTION_REGULATION, "Check the facts", "When a feeling may not fit the situation.",
            listOf(
                SkillStep("What happened, just the facts?", "What a camera would have recorded.", "What happened?"),
                SkillStep("What am I assuming?", "Guesses about what others think or what comes next.", "What am I assuming?"),
                SkillStep("What is the worst that could happen, and could I cope?", "Think of one way you would get through it.", "How could I cope?"),
                SkillStep("Does the feeling, and how strong it is, fit the facts?", "If it fits, problem-solving may help. If it doesn't, try opposite action.", "Does it fit?"),
            ),
            "$DBT: Emotion regulation, check the facts",
        ),
        Skill(
            "opposite-action", SkillGroup.EMOTION_REGULATION, "Opposite action", "When a feeling's urge isn't helping you.",
            listOf(
                SkillStep("Name the feeling and its urge (hide, attack, avoid).", null, "Feeling and urge?"),
                SkillStep("Check the facts: does the feeling fit?", "This works best when the feeling doesn't fit the facts, or when acting on it won't help."),
                SkillStep("Choose the opposite of the urge, all the way.", "Approach instead of avoiding; be gentle instead of attacking; reach out instead of hiding.", "What is the opposite?"),
                SkillStep("Do it with your whole self: posture, face, voice, words.", "Half-way action teaches the feeling less."),
                SkillStep("Repeat until the feeling eases.", "It may take more than one go."),
            ),
            "$DBT: Emotion regulation, opposite action",
        ),
        Skill(
            "please", SkillGroup.EMOTION_REGULATION, "Look after your body (PLEASE)", "Feelings are harder when the body is run down.",
            listOf(
                SkillStep("Treat physical illness.", "See a doctor and take your medicines as prescribed.", "Anything to get checked?"),
                SkillStep("Eat balanced meals.", "Not too much and not too little; regular times help.", "One small change to try?"),
                SkillStep("Avoid mood-altering substances.", "They tend to make feelings swing harder afterwards."),
                SkillStep("Sleep enough.", "Keep to a regular time, wind down, avoid screens in bed.", "What could help you sleep?"),
                SkillStep("Exercise a little.", "Something easy every day: a walk, stretching, a short dance.", "What will you try?"),
            ),
            "$DBT: Emotion regulation, reducing vulnerability (PLEASE)",
        ),
        Skill(
            "build-positive", SkillGroup.EMOTION_REGULATION, "Build positive experiences", "To have more good moments, on purpose.",
            listOf(
                SkillStep("Pick one small pleasant thing for today.", "Something you can do in the next day, even five minutes.", "What will you do?"),
                SkillStep("Be present while you do it.", "Notice what it is like; bring your mind back if it wanders."),
                SkillStep("Plan one thing for the longer term.", "Name a value you care about, and one small step towards it.", "What matters to you, and what is one step?"),
            ),
            "$DBT: Emotion regulation, building positive experiences",
        ),
        Skill(
            "dear-man", SkillGroup.INTERPERSONAL, "DEAR MAN", "To ask for something or say no.",
            listOf(
                SkillStep("Describe the situation, in facts.", "\"You said you'd come at 5 and it's 6:30.\"", "What is the situation?"),
                SkillStep("Express how you feel.", "\"I feel worried when...\" Use \"I\", not \"you\".", "How do you feel?"),
                SkillStep("Assert what you want, or say no clearly.", "Ask plainly; don't hint or apologise.", "What do you ask for?"),
                SkillStep("Reinforce: say what is good for them too.", "\"It would help us both if...\""),
                SkillStep("Stay Mindful, Appear confident, Negotiate.", "Keep to your point if they change the subject; stand tall, steady voice; be willing to give to get."),
            ),
            "$DBT: Interpersonal effectiveness, objectives effectiveness (DEAR MAN)",
        ),
        Skill(
            "give", SkillGroup.INTERPERSONAL, "GIVE", "To keep the relationship while you ask.",
            listOf(
                SkillStep("Be Gentle.", "No attacks, threats or judging; no eye-rolling."),
                SkillStep("Act Interested.", "Listen and don't interrupt; face them."),
                SkillStep("Validate their side.", "Show you understand how it looks to them, even if you disagree.", "How might it feel for them?"),
                SkillStep("Use an Easy manner.", "A little humour, a smile, a relaxed tone."),
            ),
            "$DBT: Interpersonal effectiveness, relationship effectiveness (GIVE)",
        ),
        Skill(
            "fast", SkillGroup.INTERPERSONAL, "FAST", "To keep your self-respect.",
            listOf(
                SkillStep("Be Fair to yourself and to them.", "Both of your needs count."),
                SkillStep("No needless Apologies.", "Don't say sorry for having an opinion or a need."),
                SkillStep("Stick to your values.", "Don't give up what you believe is right to get approval.", "What value matters here?"),
                SkillStep("Be Truthful.", "No lying, exaggerating or acting helpless."),
            ),
            "$DBT: Interpersonal effectiveness, self-respect effectiveness (FAST)",
        ),
        Skill(
            "five-senses", SkillGroup.GROUNDING, "5-4-3-2-1", "When your mind is racing or you feel far away.",
            listOf(
                SkillStep("Name five things you can see.", "Small ones count: a shadow, a handle, a colour.", "Five things you see"),
                SkillStep("Feel four things you can touch.", "The chair, your clothes, the floor under your feet.", "Four things you feel"),
                SkillStep("Listen for three things you can hear.", "Near or far, loud or quiet.", "Three things you hear"),
                SkillStep("Notice two things you can smell.", "If there are none, name two smells you like."),
                SkillStep("Notice one thing you can taste.", "A sip of water works too."),
            ),
            COMMON,
        ),
        Skill(
            "body-scan", SkillGroup.GROUNDING, "Body scan", "To notice how your body is, without changing it.",
            listOf(
                SkillStep("Sit or lie as you like. Close your eyes if that feels alright.", "Stop whenever you want to."),
                SkillStep("Notice your feet and legs.", "Warm, cool, heavy, or nothing much. All are fine."),
                SkillStep("Notice your belly and chest.", "Let the breath come and go as it does."),
                SkillStep("Notice your shoulders, arms and hands.", "If something is tight, you can leave it or let it soften."),
                SkillStep("Notice your neck, jaw and face.", "Then take in your whole body at once.", "What did you notice?"),
            ),
            COMMON,
        ),
    )

    fun byId(id: String): Skill? = all.firstOrNull { it.id == id }

    fun inGroup(group: SkillGroup): List<Skill> = all.filter { it.group == group }
}
