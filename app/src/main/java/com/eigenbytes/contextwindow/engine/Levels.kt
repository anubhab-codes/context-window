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
        "What is a token?",
        "A token is a piece of text: sometimes a word, sometimes a fragment. The tokenizer splits text before the model reads it. Longer text usually means more tokens.",
        Visual.TOKENIZE,
    ),
    IntroBeat(
        "The model reads a window",
        "Think of the context window as the model's working desk. System instructions, your question and supporting documents must fit together before it can answer.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Input is not free",
        "In this level, three tickets of 400 tokens each add 1,200 tokens before the model produces a single word. The instructions also take up space.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Output has a cost too",
        "Even a short answer adds output tokens. In our simplified game, a standard answer uses 256 tokens. Real providers use different rates for input and output.",
        Visual.THINK,
    ),
    IntroBeat(
        "The budget is a bill",
        "A window determines what fits in one request. A budget determines what you can spend. These are two different limits, and satisfying one does not guarantee the other.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Read the ledger",
        "Run the first pipeline unchanged. Look for system instructions, context and answer in the ledger. Their total tells you the cost of doing the task once.",
        Visual.LEDGER,
    ),
)
private val intro2 = listOf(
    IntroBeat(
        "A growing knowledge base",
        "Imagine a help desk with forty 700-token reports. Sending all of them uses 28,000 context tokens, even though the question depends on just a few reports.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "The window is a hard limit",
        "The model has an 8,192-token window in this level. In the simulator, a request that exceeds it cannot run. The budget is not what causes that failure.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Retrieval is a search step",
        "A retriever searches a corpus for text related to the question. It selects candidates before the model reads them, much like searching a document library.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "What top-k means",
        "Top-k is the number of highest-ranked results you send. If k is three, only three candidates enter the window, regardless of how many are stored on disk.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Cost versus relevance",
        "Every returned document consumes tokens, but sending too few may omit important evidence. A larger retrieval set is not automatically a better answer.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Your move",
        "Try turning on retrieval and adjusting k. Watch both meters. Aim for enough relevant reports to answer the question without filling the window or exhausting the budget.",
        Visual.LEDGER,
    ),
)
private val intro3 = listOf(
    IntroBeat(
        "A messy corpus",
        "Real incident reports can label the same problem in different ways. Even when evidence is visible, inconsistent or noisy wording can make the model less accurate.",
        Visual.EXAMPLES,
    ),
    IntroBeat(
        "Show, don't just tell",
        "A worked example shows an input and the kind of output you want. This is few-shot prompting: it demonstrates a pattern without retraining the model.",
        Visual.EXAMPLES,
    ),
    IntroBeat(
        "Examples are extra input",
        "In our game, one example costs 256 input tokens. Two examples add 512 to every request. They occupy context space as well as increasing the token bill.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Quality can cross a threshold",
        "The simulator awards success only when its quality score crosses the required floor. Adding examples can help, but does not compensate for missing evidence.",
        Visual.EXAMPLES,
    ),
    IntroBeat(
        "The trade-off",
        "More examples can become expensive. A useful example demonstrates the expected reasoning or output format, not a duplicate of the entire document collection.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Your move",
        "Keep the relevant reports in the window, then experiment with the example count. Look for the smallest number that achieves sufficient quality within budget.",
        Visual.EXAMPLES,
    ),
)
private val intro4 = listOf(
    IntroBeat(
        "The rank is not the truth",
        "Retrieval ranks documents by similarity to a query. The best match is not always the only source of evidence: an important policy may be ranked lower.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Recall is coverage",
        "Recall asks how much of the necessary evidence you retrieved. Precision asks how much retrieved material was useful. The game models whether relevant documents are seen.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "A cutoff has consequences",
        "If the required policy ranks sixth, k of five misses it. The model may still produce a confident answer, but no reasoning can recover a fact it was never shown.",
        Visual.RECALL,
    ),
    IntroBeat(
        "More results cost more",
        "Raising k from five to six adds a 700-token document plus retrieval overhead in this game. You improve coverage at the price of additional spend and window usage.",
        Visual.RECALL,
    ),
    IntroBeat(
        "Think before spending",
        "Worked examples and reasoning can improve how evidence is used, but they are not a substitute for evidence. First check whether retrieval included the necessary material.",
        Visual.THINK,
    ),
    IntroBeat(
        "Your move",
        "Adjust k and compare the ledger with the verdict. If the answer is wrong while the budget is fine, investigate coverage before spending tokens on additional reasoning.",
        Visual.LEDGER,
    ),
)
private val intro5 = listOf(
    IntroBeat(
        "A document is not a passage",
        "A long policy document contains many paragraphs that do not answer the current question. Sending the whole file consumes context even for a tiny relevant section.",
        Visual.CHUNK,
    ),
    IntroBeat(
        "Split before retrieval",
        "Chunking divides documents into smaller passages. A retriever can select relevant parts instead of whole documents, so more useful text can fit into the model's window.",
        Visual.CHUNK,
    ),
    IntroBeat(
        "Compare the units",
        "Six whole 700-token documents use 4,200 context tokens. Six 256-token chunks use 1,536. Smaller retrieval units can change the budget dramatically.",
        Visual.CHUNK_COMPARE,
    ),
    IntroBeat(
        "Chunks still need context",
        "A chunk that cuts a sentence or rule away from its surrounding text can lose meaning. In real systems, chunk size, overlap and metadata are design choices.",
        Visual.CHUNK,
    ),
    IntroBeat(
        "Ranking still matters",
        "The simulator keeps the evidence ranks the same when chunking is on. Smaller chunks do not rescue relevant evidence that was excluded by your top-k cutoff.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Your move",
        "Try the same retrieval count with chunking on and off. Compare context and total spend. Then see if you can preserve the required coverage within budget.",
        Visual.LEDGER,
    ),
)
private val intro6 = listOf(
    IntroBeat(
        "Plausible is not verified",
        "A language model can generate a number that looks appropriate without checking the source. For exact financial figures, sounding convincing is not enough.",
        Visual.TOOL,
    ),
    IntroBeat(
        "Compaction saves space",
        "Summarization or compaction compresses earlier material. Here it keeps one quarter of the original context, but a low-salience figure can disappear from the summary.",
        Visual.SHRINK,
    ),
    IntroBeat(
        "Lost detail is lost evidence",
        "If the original source is compressed and the important figure is dropped, the model cannot reliably reconstruct it. A cheaper pipeline may become incorrect.",
        Visual.SHRINK,
    ),
    IntroBeat(
        "Tools check the world",
        "A tool lets the model request a lookup from a known data source. Instead of inventing a number, it can ask a system that actually holds the figure.",
        Visual.TOOL,
    ),
    IntroBeat(
        "A tool is not free",
        "Our simulator uses a 48-token tool cost. A real tool has input, output, latency and access-control considerations. But a precise lookup can be worth the additional cost.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Your move",
        "Retrieve relevant invoices and decide whether a lookup is needed. Compare the result before and after compaction. Treat the exact figure as a requirement, not an optional detail.",
        Visual.TOOL,
    ),
)
private val intro7 = listOf(
    IntroBeat(
        "Some questions need several facts",
        "An audit question may require connecting facts from three separate documents. A single relevant sentence may not be sufficient to explain the underlying control gap.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Reasoning is work",
        "A reasoning step can help combine evidence, compare alternatives and draw an inference. In this simulator it adds 128 output tokens per answer.",
        Visual.THINK,
    ),
    IntroBeat(
        "It changes the bill",
        "Reasoning consumes output tokens even when the final answer is short. Real models may account for reasoning differently; the game uses a fixed teaching cost.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Evidence comes first",
        "Reasoning over missing or incorrect evidence cannot magically supply the facts. Retrieval and reasoning solve different problems, and both may be needed.",
        Visual.RETRIEVE,
    ),
    IntroBeat(
        "Spend deliberately",
        "A question that asks for a direct lookup rarely needs the same reasoning effort as a multi-document investigation. Choose additional compute when the task benefits.",
        Visual.THINK,
    ),
    IntroBeat(
        "Your move",
        "Build a pipeline that retrieves the evidence and test it with and without reasoning. Compare quality and bill, then decide which extra spend makes sense.",
        Visual.LEDGER,
    ),
)
private val intro8 = listOf(
    IntroBeat(
        "The illusion of memory",
        "A chat interface feels continuous, but a stateless request needs the relevant conversation and instructions to be supplied again. Saved messages are not free model memory.",
        Visual.TURNS,
    ),
    IntroBeat(
        "A prefix repeats",
        "Imagine four questions about one contract. The retrieved context and stable instructions form a shared prefix. Re-sending them can dominate the token bill.",
        Visual.TURNS,
    ),
    IntroBeat(
        "Prompt caching",
        "Some providers reuse computation for an identical eligible prefix. In this game, the repeated context costs one tenth as much when caching is enabled.",
        Visual.TURNS,
    ),
    IntroBeat(
        "Cache is not extra room",
        "A cached prefix still occupies context space. It can decrease the price of repeated input, but it cannot make an oversized request fit into the window.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "When caching helps",
        "Repeated questions with a stable prefix are a good fit. A constantly changing prefix may miss the cache. Real providers have different eligibility and pricing rules.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Your move",
        "Compare the four-turn ledger with caching on and off. Find the repeated-history row, then check that the cheaper run still answers the questions.",
        Visual.TURNS,
    ),
)
private val intro9 = listOf(
    IntroBeat(
        "A request can be too large",
        "Eight contracts of 700 tokens total 5,600 tokens before other instructions. The window in this level is 4,096, so a single request cannot hold them all.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Not all text can be shortened",
        "Some documents must remain whole for the task. Chunking or compaction would destroy important relationships or obligations, so those shortcuts are not available here.",
        Visual.SHRINK,
    ),
    IntroBeat(
        "Split the work",
        "Sub-agents can use separate model requests and separate context windows. Each works on a slice of the material rather than forcing all documents into one request.",
        Visual.SPLIT,
    ),
    IntroBeat(
        "Two windows, two costs",
        "Independent windows increase usable capacity, but each request costs tokens. The game includes a second prompt and retrieval overhead when you enable sub-agents.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Combine carefully",
        "In real systems, a coordinator must reconcile separate results, preserve useful evidence and handle conflicts. Splitting work is not a guarantee of correctness.",
        Visual.SPLIT,
    ),
    IntroBeat(
        "Your move",
        "Try retrieving all necessary contracts with one window, then enable isolation. Compare the context meter and ledger; notice total tokens and per-window size are different.",
        Visual.SPLIT,
    ),
)
private val intro10 = listOf(
    IntroBeat(
        "Bring the concepts together",
        "An enterprise AI workload rarely has just one constraint. In this level you must use noisy evidence, combine facts, verify an exact figure and stay within budget.",
        Visual.WINDOW,
    ),
    IntroBeat(
        "Make evidence fit",
        "Retrieve enough relevant results and use appropriate chunks to avoid paying for unnecessary text. First protect evidence coverage; then reduce the cost of carrying it.",
        Visual.CHUNK,
    ),
    IntroBeat(
        "Spend on the hard part",
        "Reasoning is useful when several sources must be connected. Check exact figures with a lookup. Neither step needs to be added blindly to every request.",
        Visual.THINK,
    ),
    IntroBeat(
        "Check instead of guessing",
        "An exact figure can be verified with a targeted lookup. Without a reliable source, fluent output is not evidence. Look at both the result and the tool line.",
        Visual.TOOL,
    ),
    IntroBeat(
        "Two pipelines, one answer",
        "Compare a compact retrieval pipeline with a costly whole-document pipeline. In the game, the same model can solve the task with less spend if the architecture is right.",
        Visual.LEDGER,
    ),
    IntroBeat(
        "Your final challenge",
        "Build your own solution. Keep the window and budget within limits while meeting quality. Run it, learn from the verdict, and try to earn three stars.",
        Visual.LEDGER,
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
