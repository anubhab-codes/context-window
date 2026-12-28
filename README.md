# Game of Tokens

An offline Android and web learning game for engineers getting started with large language models. Learn the fundamentals through animated examples, predictions and hands-on pipeline design.

Ten levels. Each one gives you a task, a corpus, a context window and a token budget.
You assemble a pipeline out of retrieval, chunking, compaction, examples, thinking,
tools and sub-agents, then run it and read the ledger. Every level breaks the answer the
previous level accepted.

It is not a quiz. Nothing is hidden behind trivia: the simulation is deterministic, and
the number at the bottom of the ledger is the lesson.

<p align="center">
  <img src="docs/screenshots/home.png" width="200" alt="Level map">
  <img src="docs/screenshots/intro.png" width="200" alt="Animated concept intro">
  <img src="docs/screenshots/levelBuild.png" width="200" alt="Pipeline builder">
  <img src="docs/screenshots/prediction.png" width="200" alt="Prediction with feedback">
</p>

[See the guided simulation](docs/screenshots/simulation.png) · [Evidence map and retrieval math](docs/screenshots/retrieval.png) · [Window overflow](docs/screenshots/overflow.png) · [Ledger and verdict](docs/screenshots/levelResult.png).

## Play or install the web edition (free)

[Open Game of Tokens on EigenBytes](https://eigenbytes.com/game-of-tokens/) on Android, iPhone or desktop. Play directly in the browser, or use **Install app** / Add to Home Screen. After the initial load, the service worker supports offline play. Browser stars and progress are saved locally and are separate from the native Android app.

The standalone PWA lives in `web/` with no runtime dependencies. `npm test` runs the deterministic browser engine tests; `python3 scripts/extract-levels.py` regenerates the lesson and level data from the Kotlin sources. Host the contents of `web/` at a dedicated HTTPS directory (relative URLs and service worker scope are intentionally local). EigenBytes publishes the same static assets at `/game-of-tokens/`.

## Install Android APK

Version 1.3 uses the new app ID `com.eigenbytes.gameoftokens` so it can install alongside Context Window / Game of Tokens v1.2. Existing progress remains with the old app; the new app starts a new game.

Download the APK from the [latest release](https://github.com/anubhab-codes/context-window/releases/latest)
and open it on an Android 8.0 (API 26) or newer device. You will need to allow installation
from unknown sources for your browser or file manager.

Releases use the configured Actions release key when available; otherwise the APK is debug-signed.
Android can update an installed copy only if its signing key matches. If installation is refused, do not uninstall until you are comfortable losing locally saved stars and lesson progress. Check the signing note on the release.

## Play

1. Each new level opens with a two-minute guided lesson: six animated beats, 20 seconds each. Pause, replay, go back, advance or skip at any time. A short, optional prediction explains the outcome without affecting stars. **How this works** replays the lesson.
2. Read the brief. It tells you what the task needs, and what the corpus looks like.
3. Assemble a pipeline. The two meters update as you change it: the window is a hard limit,
   the budget is a bill.
4. Run it and follow the guided simulation. Each step shows what happens, animated token/evidence gauges, the exact arithmetic, and why the decision matters. Advance manually (or enable autoplay).
5. Read the verdict and the next-move hint. Replay the walkthrough, rebuild, or compare against the par pipeline.

Stars: one for solving, two for solving at or under par, three for 25% under par.

If a level beats you, **Show the par pipeline** loads the intended solution so you can see
where the tokens were supposed to go.

## The explainers

Each beat pairs a caption with a diagram that animates while you read it: a window filling
until blocks spill, twelve documents with three pulled into the window, a document sliced
into chunks, a bar compacting to a quarter and dropping the figure, four turns collapsing
to a tenth of their cost once cached.

Thirteen diagrams cover the whole game, and levels declare which ones they use:

| Visual | Shows |
|---|---|
| `TOKENIZE` | illustrative text split into token pieces |
| `RECALL` | the top-k cutoff misses or includes required evidence |
| `CHUNK_COMPARE` | the context cost of six documents versus six chunks |
| `WINDOW` | token blocks arriving, filling, overflowing |
| `RETRIEVE` | 12 candidates, top-k entering the window |
| `CHUNK` | one document split, a single chunk retrieved |
| `EXAMPLES` | quality rising past the bar as examples are added |
| `SHRINK` | compaction shrinking the context and losing a figure |
| `TOOL` | a guessed number replaced by a checked one |
| `THINK` | output split into thinking and answer |
| `TURNS` | four turns re-sending the prefix, then cached |
| `SPLIT` | one overflowing window becoming two that fit |
| `LEDGER` | the same answer billed two ways |

The beats are data (`IntroBeat` in `engine/Intro.kt`), so the content is covered by the
same test suite as the levels: every level needs exactly six beats, every beat needs a
title and a body between 80 and 230 characters, and every visual in the vocabulary has to
be used somewhere.

## What each level teaches

| # | Level | The idea |
|---|---|---|
| 1 | First prompt | Prompt and completion are both billed |
| 2 | The corpus grows | The window is a hard limit; retrieval decides what enters it |
| 3 | Quality floor | Worked examples buy consistency with permanent overhead |
| 4 | Recall | Top-k is a recall decision; a cheap k is wrong, not just cheap |
| 5 | Chunking | Passages fit more corpus per token, and fix nothing about ranking |
| 6 | The exact figure | A tool call is cheaper than a confident guess |
| 7 | Reasoning | Thinking is output tokens, worth it on multi-hop questions only |
| 8 | The conversation | A stateless API re-reads the prefix on every turn |
| 9 | Isolation | When material cannot be shrunk, split the work |
| 10 | Everything at once | Same answer, half the tokens: cost is a design decision |

## Build

```bash
./gradlew :app:assembleDebug        # APK at app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest    # level design tests
```

Requires JDK 17 and the Android SDK (compile SDK 35). `local.properties` should point at
your SDK, or set `ANDROID_HOME`.

Screenshots are rendered on the JVM with [Paparazzi](https://github.com/cashapp/paparazzi):

```bash
./gradlew :app:recordPaparazziDebug
```

## Releasing

Bump `versionCode` and `versionName` in `app/build.gradle.kts`, then tag:

```bash
git tag -a v1.2.0 -m "..." && git push origin main v1.2.0
```

CI runs the level tests, builds `assembleRelease`, and attaches the APK to the release.
Android refuses an update with the same `versionCode`, so it has to move every release.

Signing reads four repository secrets, and falls back to the debug key when they are absent
so forks and pull requests still build:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 release.keystore` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

Losing the keystore means no further upgrades for installed copies: keep a copy of it.

## Layout

```
app/src/main/java/com/eigenbytes/contextwindow/
  engine/    pure Kotlin: costs, levels, intros, simulation, tokenizer. No Android imports.
  ui/        Compose screens and theme, including the animated intro player.
  MainActivity.kt
app/src/test/java/.../LevelDesignTest.kt   the design contract
DESIGN.md    the model, the numbers, and how to tune them
```

The engine has no Android dependencies, so the level design is testable as plain JVM code.
`LevelDesignTest` asserts that every level is solvable by its intended pipeline, that the
naive approach fails for the reason the level teaches, and that no solution uses a block the
level does not offer. Changing a number in `Levels.kt` without re-running the tests is how
this game would quietly stop teaching anything.

The simulation deliberately simplifies pricing, quality and context usage. Real models and providers have different limits, billing and caching rules. No API key or external model is needed.

Built by [Anubhab Ghosh](https://eigenbytes.com).
