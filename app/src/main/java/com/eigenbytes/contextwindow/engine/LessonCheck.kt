package com.eigenbytes.contextwindow.engine

/** A low-stakes prediction after the explainer. Never affects scoring or unlocks. */
data class LessonCheck(val question: String, val options: List<String>, val correct: Int, val explanation: String)

const val INTRO_BEAT_MILLIS = 20_000
const val INTRO_BEATS_PER_LEVEL = 6

val lessonChecks = mapOf(
    1 to LessonCheck("You send three 400-token documents. Is the input free if the answer is short?",
        listOf("Yes, only the answer matters", "No, all 1,200 context tokens count"), 1,
        "Both input and output count. Add instructions and output to the context to estimate the bill."),
    2 to LessonCheck("Your input is too large for the model's window. What should you try first?",
        listOf("Retrieve the relevant documents", "Raise the token budget alone"), 0,
        "Retrieval reduces what enters the window. More budget alone cannot increase its capacity."),
    3 to LessonCheck("The model sees the facts but produces inconsistent answers. What might help?",
        listOf("Remove all supporting evidence", "Show a worked example"), 1,
        "A worked example demonstrates the desired pattern. It costs input tokens, so use it deliberately."),
    4 to LessonCheck("A required policy ranks sixth. Is top-k = 5 enough?",
        listOf("No, it excludes that policy", "Yes, the model will infer it"), 0,
        "Retrieval stops at the chosen cutoff. The missing evidence is not in the model's context."),
    5 to LessonCheck("What does retrieving smaller chunks change?",
        listOf("It guarantees every relevant fact is found", "It reduces the amount of text sent"), 1,
        "Chunking can lower context cost. Ranking and coverage still determine whether the right evidence is found."),
    6 to LessonCheck("A summary drops the exact invoice figure. What is the safer next step?",
        listOf("Look up the original figure", "Ask the model to guess more confidently"), 0,
        "A reliable lookup supplies evidence instead of an invented number. Keep the source accessible."),
    7 to LessonCheck("Which task benefits more from extra reasoning?",
        listOf("Reading a single known field", "Combining facts from several audit reports"), 1,
        "Reasoning is useful for multi-step inference; extra output tokens may be unnecessary for a simple lookup."),
    8 to LessonCheck("Can prompt caching make a request larger than the model's window fit?",
        listOf("No, it reduces repeated-input cost", "Yes, cached tokens take no space"), 0,
        "Cached tokens occupy context space. The discount changes the bill, not the window limit."),
    9 to LessonCheck("All eight whole contracts are needed and one window is too small. What could help?",
        listOf("Discard half the contracts", "Split the work into separate windows"), 1,
        "Sub-agents can process different slices independently. You still pay for both and must combine the results."),
    10 to LessonCheck("Two designs answer correctly. Which should you choose?",
        listOf("The one that meets all constraints with lower cost", "The one that spends the most tokens"), 0,
        "A good pipeline meets quality, window and budget constraints. Extra spend is only worthwhile if it adds value."),
)
