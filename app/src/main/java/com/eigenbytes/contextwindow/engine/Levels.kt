package com.eigenbytes.contextwindow.engine

private fun corpus(
    count: Int,
    tokens: Int,
    evidenceRanks: Set<Int>,
    prefix: String,
    lowSalience: Boolean = false,
): List<Doc> = (1..count).map { rank ->
    val isEvidence = rank in evidenceRanks
    Doc(
        id = "d$rank",
        title = "$prefix $rank",
        tokens = tokens,
        relevance = 1.0 - rank * 0.01,
        evidence = isEvidence,
        salience = if (isEvidence && lowSalience) 0.3 else 0.9,
    )
}

val levels: List<Level> = listOf(
    Level(
        number = 1,
        chapter = "Prompt",
        title = "First prompt",
        brief = "Three support tickets and a question that only needs two of them. Paste everything " +
            "in and look at what the model is actually charged for. There is nothing to optimise yet.",
        question = "Which two tickets describe the same root cause?",
        corpus = "3 docs · 400 tokens each",
        docs = corpus(3, 400, setOf(1, 2), "Ticket"),
        window = 4_096,
        budget = 3_000,
        par = 2_000,
        allowed = emptySet(),
        concept = Concept(
            "Everything is tokens",
            "The model never sees words. Your prompt and its answer are both counted in tokens, and " +
                "both are billed. On this level the answer is short and the context is small, which is " +
                "why it feels free. That feeling does not survive contact with a real corpus.",
        ),
        solution = Config(),
        naive = null,
        naiveFailure = null,
    ),
    Level(
        number = 2,
        chapter = "Prompt",
        title = "The corpus grows",
        brief = "The same question, but now it sits on top of forty documents. Paste them all in and " +
            "watch the window fill before the model gets a chance to answer.",
        question = "Which two documents describe the same root cause?",
        corpus = "40 docs · 700 tokens each",
        docs = corpus(40, 700, setOf(1, 3), "Report"),
        window = 8_192,
        budget = 6_000,
        par = 5_000,
        allowed = setOf(Block.RETRIEVE),
        concept = Concept(
            "The context window is a hard limit",
            "A window of 8,192 tokens holds 8,192 tokens. There is no overflow behaviour to tune: the " +
                "request simply does not fit. Retrieval exists to choose what enters the window, rather " +
                "than sending everything and hoping.",
        ),
        solution = Config(retrieve = true, k = 5),
        naive = Config(),
        naiveFailure = Failure.OVERFLOW,
    ),
    Level(
        number = 3,
        chapter = "Prompt",
        title = "Quality floor",
        brief = "Retrieval gets you under the window, but this corpus is messy and the answers come " +
            "back inconsistent. You can buy reliability with worked examples, if the budget allows it.",
        question = "What is the shared failure mode across these incidents?",
        corpus = "16 docs · 600 tokens each · noisy",
        docs = corpus(16, 600, setOf(1, 2, 3), "Incident"),
        window = 8_192,
        budget = 3_000,
        par = 2_950,
        allowed = setOf(Block.RETRIEVE, Block.EXAMPLES),
        noise = 2,
        concept = Concept(
            "You can buy quality with tokens",
            "Few-shot examples cost prompt tokens on every request and they never move: they are the " +
                "cheapest reliable way to lift consistency. The trade is permanent overhead for " +
                "predictable output, and the budget is where you feel it.",
        ),
        solution = Config(retrieve = true, k = 3, examples = 2),
        naive = Config(retrieve = true, k = 3),
        naiveFailure = Failure.QUALITY,
    ),
    Level(
        number = 4,
        chapter = "Retrieve",
        title = "Recall",
        brief = "The evidence you need ranked sixth, not first. Retrieval stops at the cut-off you " +
            "set, so a smaller k is cheaper and wrong. The budget is tight enough that you have to " +
            "count before you raise it.",
        question = "Which policy section does the incident contradict?",
        corpus = "30 docs · 700 tokens each",
        docs = corpus(30, 700, setOf(1, 6), "Policy"),
        window = 8_192,
        budget = 5_600,
        par = 5_200,
        allowed = setOf(Block.RETRIEVE, Block.EXAMPLES, Block.COT),
        concept = Concept(
            "Recall versus precision",
            "Top-k retrieval is a recall decision. Every document you leave out is a fact the model " +
                "cannot use, and it will still answer confidently. Raising k fixes recall and costs " +
                "tokens linearly, which is why the next two levels are about getting more from each " +
                "token rather than spending more of them.",
        ),
        solution = Config(retrieve = true, k = 6),
        naive = Config(retrieve = true, k = 5),
        naiveFailure = Failure.QUALITY,
    ),
    Level(
        number = 5,
        chapter = "Retrieve",
        title = "Chunking",
        brief = "Same corpus, same question, a third of the budget. You cannot afford six whole " +
            "documents. You can afford six of the passages inside them.",
        question = "Which policy section does the incident contradict?",
        corpus = "30 docs · 700 tokens each",
        docs = corpus(30, 700, setOf(1, 6), "Policy"),
        window = 8_192,
        budget = 3_000,
        par = 3_000,
        allowed = setOf(Block.RETRIEVE, Block.CHUNK, Block.EXAMPLES, Block.COT),
        concept = Concept(
            "Chunking buys room, not recall",
            "Retrieving 256-token passages instead of 700-token documents fits far more of the corpus " +
                "into the same window. It does not fix ranking: if the evidence sits below your cut-off, " +
                "chunking just makes the miss cheaper. You still have to choose k deliberately.",
        ),
        solution = Config(retrieve = true, k = 6, chunk = true),
        naive = Config(retrieve = true, k = 6),
        naiveFailure = Failure.BUDGET,
    ),
    Level(
        number = 6,
        chapter = "Reason",
        title = "The exact figure",
        brief = "This one asks for a number. Retrieved context is enough to sound plausible and not " +
            "enough to be right, so the model will produce a confident guess unless you give it a way " +
            "to check.",
        question = "How much did the duplicate licences cost in Q3?",
        corpus = "12 docs · 700 tokens each",
        docs = corpus(12, 700, setOf(2), "Invoice", lowSalience = true),
        window = 4_096,
        budget = 3_000,
        par = 2_400,
        needsExactFigure = true,
        allowed = setOf(Block.RETRIEVE, Block.CHUNK, Block.COMPACT, Block.TOOL),
        concept = Concept(
            "Check instead of guess",
            "A tool call is 48 tokens and turns an inference into a lookup. Compaction is the trap " +
                "here: it makes the context cheaper and silently drops the figure you were asked about, " +
                "because precise numbers rarely look important to a summariser.",
        ),
        solution = Config(retrieve = true, k = 2, tools = 1),
        naive = Config(retrieve = true, k = 2),
        naiveFailure = Failure.QUALITY,
    ),
    Level(
        number = 7,
        chapter = "Reason",
        title = "Reasoning",
        brief = "The question needs three documents combined, and the corpus is noisy. Retrieval " +
            "alone gives the model the facts and not the working.",
        question = "Which control gap made all three incidents possible?",
        corpus = "24 docs · 700 tokens each · noisy",
        docs = corpus(24, 700, setOf(1, 2, 3), "Audit"),
        window = 8_192,
        budget = 6_000,
        par = 5_000,
        allowed = setOf(Block.RETRIEVE, Block.CHUNK, Block.EXAMPLES, Block.COT),
        noise = 1,
        needsReasoning = true,
        concept = Concept(
            "Thinking is output tokens",
            "Chain of thought is not free insight, it is 128 output tokens per answer, billed like any " +
                "other. On multi-hop questions it is usually the cheapest quality you can buy; on simple " +
                "lookups it is pure overhead. Match the spend to the shape of the question.",
        ),
        solution = Config(retrieve = true, k = 5, cot = true),
        naive = Config(retrieve = true, k = 5),
        naiveFailure = Failure.QUALITY,
    ),
    Level(
        number = 8,
        chapter = "Operate",
        title = "The conversation",
        brief = "Four turns over the same documents. Nothing changes between turns, and you are " +
            "charged for the whole prefix every time.",
        question = "Four follow-up questions on the same contract.",
        corpus = "30 docs · 700 tokens · 4 turns",
        docs = corpus(30, 700, setOf(1, 2), "Contract"),
        window = 8_192,
        budget = 6_000,
        par = 5_500,
        allowed = setOf(Block.RETRIEVE, Block.CHUNK, Block.CACHE, Block.COT),
        turns = 4,
        concept = Concept(
            "Caching the prefix",
            "A stateless API re-reads the entire prompt on every turn. If the prefix never changes, " +
                "prompt caching charges about a tenth for it. Multi-turn systems are usually dominated " +
                "by this line item, not by the answer.",
        ),
        solution = Config(retrieve = true, k = 4, cache = true),
        naive = Config(retrieve = true, k = 4),
        naiveFailure = Failure.BUDGET,
    ),
    Level(
        number = 9,
        chapter = "Operate",
        title = "Isolation",
        brief = "Eight documents matter and the window holds five. Chunking is not available here: " +
            "the documents are contracts that cannot be split. You need a second window.",
        question = "Reconcile the obligations across all eight contracts.",
        corpus = "60 docs · 700 tokens · unsplittable",
        docs = corpus(60, 700, setOf(1, 2, 3, 4, 5, 6, 7, 8), "Contract"),
        window = 4_096,
        budget = 9_000,
        par = 7_000,
        allowed = setOf(Block.RETRIEVE, Block.SUB_AGENTS, Block.COT, Block.EXAMPLES),
        concept = Concept(
            "Isolation beats compression",
            "When the material cannot be shrunk, split the work. Each sub-agent gets its own window, " +
                "so the limit applies per agent rather than per task. You pay a second system prompt and " +
                "a second embedding, and you get capacity the single window cannot reach.",
        ),
        solution = Config(retrieve = true, k = 8, subAgents = true),
        naive = Config(retrieve = true, k = 8),
        naiveFailure = Failure.OVERFLOW,
    ),
    Level(
        number = 10,
        chapter = "Operate",
        title = "Everything at once",
        brief = "A reasoning question, an exact figure, a noisy corpus, and a budget that only works " +
            "if you use everything you have learned.",
        question = "Which supplier caused the Q3 overrun, and by how much?",
        corpus = "45 docs · 900 tokens each · noisy",
        docs = corpus(45, 900, setOf(1, 4, 7), "Ledger"),
        window = 8_192,
        budget = 7_000,
        par = 4_400,
        allowed = Block.entries.toSet(),
        noise = 2,
        needsReasoning = true,
        needsExactFigure = true,
        concept = Concept(
            "Cost is a design decision",
            "The same answer costs 2,984 tokens here and 7,492 without chunking. Nothing about the " +
                "model changed: the pipeline did. That gap is the job. Budget, window, and quality are " +
                "one design problem, and every block you add moves all three.",
        ),
        solution = Config(retrieve = true, k = 7, chunk = true, cot = true, tools = 1),
        naive = Config(retrieve = true, k = 7, cot = true, tools = 1),
        naiveFailure = Failure.BUDGET,
    ),
)

fun levelByNumber(number: Int): Level = levels.first { it.number == number }
