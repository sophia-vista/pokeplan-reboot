---
name: archify
description: Draw PokéLife's architecture (module graph, data flows, lifecycles, sequences) as a checked, interactive HTML diagram with the external Archify skill, fetched on demand. Use only when the owner asks for a diagram or to see the code architecture; not for UI work or routine edits.
---

# Archify (on demand, not vendored)

Upstream: <https://github.com/tt-a1i/archify> (Apache-2.0, Node 18+; first run in this repo on 29 November 2026 with v3.3.2). It is about 25 MB with its own `node_modules`, so **never copy it into this repo**: clone it into the scratchpad each session and run from there.

## Run
```bash
S=<scratchpad>; git clone --depth 1 --filter=blob:none https://github.com/tt-a1i/archify.git $S/archify-clone   # about 1 min
mkdir -p $S/arch-run && cd $S/arch-run          # write candidate.json here
node $S/archify-clone/archify/bin/archify.mjs finalize architecture candidate.json out.html --quality showcase --json
```
- `candidate.json`: `diagram_type: "architecture"`, `"layout": {"mode": "auto"}`, `components` (type `frontend|backend|database|cloud|security|messagebus|external`, no `pos`), `connections` (`from`, `to`, optional `label`, `variant` `emphasis|dashed|security`), `cards`. Other types (`workflow`, `sequence`, `dataflow`, `lifecycle`, `erd`, `class`, `tree`, `timeline`) have an example in `archify/examples/` and a schema in `archify/schemas/`; read the example first.
- A pass means validate, deliver, check and a real-browser check all passed (about 40 s). A rerun into the same folder fails with `evidence-path-conflict`: move the old `out.*` files aside first.
- Deliver with `SendUserFile` (`display: "render"`); the page is one 1 MB self-contained HTML file.
- The `finalize` receipt includes an update check that fetches a manifest from the network; it only reports, and never install or update on your own.
- Its Code Analysis mode (`code-analysis prepare`) supports ts, py, java, go and rust, not Kotlin, so author the diagram from facts instead.

## Facts first
Take the module graph from `*/build.gradle.kts` (`grep -oE 'project\(":[a-z-]+"\)'`), never from `CLAUDE.md` alone: on 29 November 2026 the build showed `care-core`, `plan-core` and `world-core` depend on `pokemon-core`, while `heal-core`, `mint-core`, `base-core` and `link-core` depend only on `kit-core`, and `composeApp` has no dependency on `data` (`androidApp` joins them). Say in the diagram only what you checked, and keep a diagram's claims out of the sealed Heal and Mint data.
