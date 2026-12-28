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

private val intro1 = listOf(
    IntroBeat(
        "Everything is tokens",
        "Your prompt and the answer are both counted in tokens, and both are billed. Nothing about " +
            "a short answer makes the question cheap.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Then the bill arrives",
        "Three documents cost about 1,200 tokens of context. Watch the ledger at the end of the " +
            "run: every line is something you chose to send.",
        Visual.LEDGER,
    ),
)

private val intro2 = listOf(
    IntroBeat(
        "The window is a hard limit",
        "Forty documents will not fit in 8,192 tokens. There is no partial send and no overflow " +
            "behaviour to tune, so the request simply does not happen.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Retrieval decides",
        "Embed the question, pull back the closest few documents, and let the rest stay on disk. " +
            "You are choosing what the model is allowed to know.",
        Visual.RETRIEVE,
    ),
)

private val intro3 = listOf(
    IntroBeat(
        "Noise costs accuracy",
        "A messy corpus gives you a different answer to the same question each time, because the " +
            "model is pattern-matching on badly written evidence.",
        Visual.EXAMPLES,
    ),
    IntroBeat(
        "Examples buy consistency",
        "Two worked examples cost 512 prompt tokens on every request and hold the answer steady. " +
            "Reliability is a line item, not a property.",
        Visual.WINDOW,
    ),
)

private val intro4 = listOf(
    IntroBeat(
        "k is a decision",
        "The document you need ranked sixth. Retrieval stops at the cut-off you set, so k=5 returns " +
            "five confident, incomplete documents.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Cheap and wrong",
        "k=6 costs 700 more tokens and answers the question. That is the whole trade: recall has a " +
            "price, and you pay it or you lose the evidence.",
        Visual.WINDOW,
    ),
)

private val intro5 = listOf(
    IntroBeat(
        "Documents are mostly padding",
        "One relevant passage sits inside 700 tokens of context you do not need. You are paying for " +
            "the packaging to reach the paragraph.",
        Visual.CHUNK,
    ),
    IntroBeat(
        "Retrieve passages instead",
        "Six 256-token chunks fit where two whole documents would not. Same corpus, more coverage, " +
            "a third of the bill.",
        Visual.LEDGER,
    ),
)

private val intro6 = listOf(
    IntroBeat(
        "Summaries lose numbers",
        "Compaction compresses the history 4:1 and drops whatever looked unimportant. Precise figures " +
            "almost always look unimportant to a summariser.",
        Visual.SHRINK,
    ),
    IntroBeat(
        "Look it up instead",
        "A 48-token tool call replaces an inference with a lookup. It is the cheapest insurance " +
            "against a confident, wrong number.",
        Visual.TOOL,
    ),
)

private val intro7 = listOf(
    IntroBeat(
        "Thinking is output",
        "Chain of thought is 128 output tokens per answer, billed like any other output. It is not " +
            "insight the model gets for free.",
        Visual.THINK,
    ),
    IntroBeat(
        "Match spend to the question",
        "Multi-hop questions need the working. A single lookup does not, and paying for it there is " +
            "pure waste.",
        Visual.LEDGER,
    ),
)

private val intro8 = listOf(
    IntroBeat(
        "The API forgets",
        "Every turn re-sends the whole prefix: the documents, the examples, the conversation. You " +
            "are charged for all of it, four times over.",
        Visual.TURNS,
    ),
    IntroBeat(
        "Cache the prefix",
        "If the prefix never changes, caching charges about a tenth for it. On long conversations " +
            "this line decides whether the product is viable.",
        Visual.TURNS,
    ),
)

private val intro9 = listOf(
    IntroBeat(
        "Some material cannot shrink",
        "Eight contracts matter, 5,600 tokens, and the window holds 4,096. Chunking is not available " +
            "when a document has to be read whole.",
        Visual.SPLIT,
    ),
    IntroBeat(
        "Split the work",
        "Each sub-agent gets its own window, so the limit applies per agent rather than per task. You " +
            "pay a second prompt and get capacity you cannot otherwise reach.",
        Visual.SPLIT,
    ),
)

private val intro10 = listOf(
    IntroBeat(
        "Same answer, different bill",
        "2,984 tokens with chunking and a tool call. 7,492 without. The model is identical in both " +
            "runs, and so is the answer.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Cost is a design decision",
        "Budget, window and quality are one problem. Every block you add moves all three, and the " +
            "ledger is where you find out which way.",
        Visual.WINDOW,
    ),
)

val levels: List<Level> = listOf(
    Level(
        number = 1,
        intro = intro1,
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
        intro = intro2,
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
        intro = intro3,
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
        intro = intro4,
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
        intro = intro5,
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
        intro = intro6,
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
        intro = intro7,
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
        intro = intro8,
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
        intro = intro9,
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
        intro = intro10,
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
