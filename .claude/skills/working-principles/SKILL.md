---
name: working-principles
description: Six short engineering habits for PokéLife sessions, adapted from the pstack plugin (cursor/plugins): prove it on the real artifact, subtract before adding, fix root causes, test behaviour, verifiable units, encode a repeated lesson in structure. Use when debugging, refactoring, writing or reviewing a test, planning multi-step edits, or before saying a change is done.
---

# Working principles

Adapted from pstack's principle skills. They add to `swarm-workflow` (who does the work) and `ship-pr` (how it ships); they set no game rule.

- **Prove it on the real artifact.** "It compiles" is not done. Run the changed test or the screen's `ScreenshotTest`, read the actual value, look at the diff once more. If a check fails, suspect how you observed it before the code. A fact the change's safety depends on gets a script or test that fails loudly if you are wrong; say how far you verified it (said so, pointed at the line, ran it).
- **Subtract before you add.** Remove dead code, stale doc lines and stub references first, then build on the simpler base. Smallest diff that solves it; one source of truth for a decision instead of the same choice in several places. No guard, parser or option the spec does not ask for.
- **Fix the root cause.** Reproduce, then ask why until the answer is a wrong decision in the code. A guard, retry, clamp or swallowed error is a fix only when the state it handles is legitimate. Then search for the same fault elsewhere (`scout`). Never skip or loosen a test to get green.
- **Test behaviour, not internals.** Assert what callers can observe, with the expected value taken from the spec (`docs/pokelife/`), never computed by the code under test. A good test fails if the behaviour breaks and survives a refactor. Pair "this never happens" with a case where it does.
- **Small verifiable units.** In a sweep or migration, each step is: known-good state, one change, run the check, next. Commit per item (`ship-pr`); the failing test before the fix, the removal before the reshape.
- **Encode the lesson.** The second time you write the same instruction, make it a lint, a hook, a script or a test instead of more prose here. If it needs judgment, sharpen the wording and add the failure it prevents. Run `/reflect` at the end of a session to find these.

Not adopted from pstack, on purpose: "never block on the human" (CLAUDE.md already says when to ask and to gather the questions into one list), its model-per-role config (`swarm-workflow` fixes the model), and its multi-model review panels (cost).
