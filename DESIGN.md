# Design

The game is a cost model with a UI on top. Everything below lives in
`app/src/main/java/com/eigenbytes/contextwindow/engine/`.

## Model

A level has a corpus of documents, each with:

- `tokens` — what it costs to put in the window
- `relevance` — the retrieval rank it earns (higher is closer)
- `evidence` — whether the task actually needs it
- `salience` — how likely a summariser is to keep it

A run assembles a context, checks it against the window, then scores the answer.

```
coverage = evidence documents that reached the window / evidence documents required
quality  = 0.30 + 0.50 * coverage
         + min(examples, 3) * 0.05
         + (needs reasoning ? (thinking ? 0.12 : -0.20) : 0)
         + (needs figure   ? (verified ? 0.05 : -0.22) : 0)
         - noise * 0.04
```

Full coverage with no noise lands exactly on the 0.80 bar. That is deliberate: the first
level passes with the naive pipeline, and every later level needs something more.

A run fails when, in this order:

1. `window used > window` → **overflow**
2. `spend > budget` → **over budget**
3. `quality < threshold` → **wrong answer**

Overflow is checked first because it is the most instructive failure: nothing was sent, so
the quality number is hypothetical.

## Costs

| Line | Tokens |
|---|---|
| System prompt | 24 |
| Query embedding | 64 |
| Per retrieved document or chunk | 96 |
| Per chunk of context (chunking on) | 256 |
| Worked example | 256 |
| Chain of thought | 128 |
| Tool call | 48 |
| Compaction | 32, context × 0.25 |
| Answer | 256 per turn |
| Cached prefix | context × 0.10 per turn |
| Sub-agent overhead | 88 |

Window pressure is `24 + context per window + examples`. With sub-agents the context is
halved, because each agent holds its own slice.

Spend is `24 + retrieval + context + examples + compaction + sub-agents + answers + repeated
prefix`, where the repeated prefix is the context re-sent on turns 2..n at full price, or at
10% when the cache is on.

## Simulation walkthrough

The engine emits a step-by-step trace with visual bars, charge, concrete arithmetic and explanation. Every charged row appears exactly once, and zero-cost window, budget and quality checks explain the outcome. Overflow means no request would be sent: the full ledger is hypothetical. The existing cost and scoring formulas remain unchanged. The game labels synthetic quality as a teaching score, not real model confidence.

## Explainers

Every level opens with six beats of `IntroBeat(title, body, visual)`. The player animates a
single float from 0 to 1 over 5 seconds and each diagram maps that float onto its own
geometry, so the motion is deterministic and needs no timeline data:

| Visual | Mapping |
|---|---|
| `TOKENIZE` | text separated into illustrative token pieces |
| `RECALL` | cutoff switches from 5 to 6 to include required evidence |
| `CHUNK_COMPARE` | 4,200 versus 1,536 context tokens |
| `WINDOW` | blocks arriving 4 → 16 into 10 slots; surplus drawn below in red |
| `RETRIEVE` | 12 candidates; the first 3 light up once progress passes 0.45 |
| `CHUNK` | 3 chunks; the middle one lights at 0.4 |
| `EXAMPLES` | 0 → 3 examples; quality 72% → 82%, green once it clears the 80% bar |
| `SHRINK` | context width 100% → 25%; the dropped figure is named past halfway |
| `TOOL` | `£2,4??` becomes `£2,480` and the lookup box reads "verified" |
| `THINK` | thinking bar grows to a third of the output split |
| `TURNS` | four turns at full width, collapsing to a tenth once cached |
| `SPLIT` | one window with an overflow segment becomes two windows at 69% |
| `LEDGER` | two bars scaled against 7,492, growing with progress |

Beats advance after 20 seconds (two minutes per lesson), or via Next. Pause, replay, back and skip are available. The final prediction is optional and does not change game scoring. A level's intro is shown once and
recorded in preferences; **How this works** replays it, and skipping still marks it seen.

Content is held to a test rather than a style guide: at least two beats per level, a title,
and a body between 80 and 230 characters so it fills a phone screen without scrolling. The
`every visual in the vocabulary is used` test fails if a diagram is added and never wired
into a level, or removed from the vocabulary while still referenced.

## Stars

| Stars | Condition |
|---|---|
| 1 | Solved, above par |
| 2 | Solved at or under par |
| 3 | Solved at or under 75% of par |

Par is set per level to the cost of the intended pipeline, so it doubles as the hint: the
`Show the par pipeline` button loads exactly that configuration.

## Levels

Each level in `Levels.kt` carries its intended `solution` and its `naive` attempt, plus the
failure that attempt is supposed to produce. `LevelDesignTest` runs both and asserts the
outcome, so the difficulty curve is a test, not a hope.

| # | Corpus | Window | Budget | Par | Intended pipeline | Naive failure |
|---|---|---|---|---|---|---|
| 1 | 3 × 400 | 4,096 | 3,000 | 2,000 | raw context | — |
| 2 | 40 × 700 | 8,192 | 6,000 | 5,000 | retrieve k=5 | overflow |
| 3 | 16 × 600, noisy | 8,192 | 3,000 | 2,950 | retrieve k=3 + 2 examples | quality |
| 4 | 30 × 700 | 8,192 | 5,600 | 5,200 | retrieve k=6 | quality |
| 5 | 30 × 700 | 8,192 | 3,000 | 3,000 | retrieve k=6, chunked | budget |
| 6 | 12 × 700 | 4,096 | 3,000 | 2,400 | retrieve k=2 + tool | quality |
| 7 | 24 × 700, noisy | 8,192 | 6,000 | 5,000 | retrieve k=5 + thinking | quality |
| 8 | 30 × 700, 4 turns | 8,192 | 6,000 | 5,500 | retrieve k=4 + cache | budget |
| 9 | 60 × 700 | 4,096 | 9,000 | 7,000 | retrieve k=8 + sub-agents | overflow |
| 10 | 45 × 900, noisy | 8,192 | 7,000 | 4,400 | retrieve k=7, chunked, thinking, tool | budget |

## Tuning

All numbers are constants in `Cost` and per-level values in `Levels.kt`. After any change:

```bash
./gradlew :app:testDebugUnitTest
```

If a level's intended solution stops solving, or its naive attempt stops failing the way it
should, the test names the level and prints the actual quality, window use and spend.

## Known simplifications

- The tokenizer is a word splitter with a four-character break, not BPE. It is for intuition,
  not billing, and the sandbox says so.
- Retrieval ranking is a fixed `relevance` field, so recall is deterministic. Real ranking is
  where most of the pain actually lives.
- Compaction loses evidence by a salience threshold rather than by summarisation quality.
- Sub-agents halve window pressure for the same recall. That flatters isolation slightly; it
  ignores the cost of reconciling two agents' answers.
