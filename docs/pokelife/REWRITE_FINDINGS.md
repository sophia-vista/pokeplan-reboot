# Rewrite state (temporary file: delete when the rewrite is merged)

Paused on 22 December 2026: usage limit, resets 25 December 06:00 UTC. Not merged.

- **Rewritten and reported by the writer:** PRODUCT_BIBLE, README, IMPLEMENTATION_GUIDE, DESIGN_SYSTEM, INTEGRATIONS_AND_PRIVACY, DATA_AND_MIGRATIONS, TEST_STRATEGY, LINK, ASSETS_AND_AUDIO, docs/assets.md, GEAR, LAUNCHER, HEAL, BASE, WORLD, IMPLEMENTATION_BACKLOG.
- **Rewritten, but the writer was cut off before its report. Compare with the old text for lost rules:** PLAN, MINT, NOTES_FORMAT, docs/code-map.md.
- **Not rewritten:** POKEMON_ECOSYSTEM (needs the heading "What every module promises"; fold in POKEMON_PLACES_IDEAS and REWARDS_LONG_TERM_EFFORT), docs/design.md, docs/economy.md, CARE.
- **Last:** check links and headings, agreement between files, then one pull request.

The old text of any file: `git show 67922999e:<path>`.

# Findings to file (backlog REP ids to assign) and owner questions
BUGS: (a) CONFIRMED notes missing from BackupBundle.KNOWN: saved/off-phone backups lose PLAN notes; (b) backup made without HEAL/MINT when they cannot open; (c) Erase device leaves *.corrupt-* db copies, onedrive-tokens.bin, maybe mint-capture-scope.sealed; (d) many LINK photos > 64MB restore limit; (e) LIVE_DOCUMENTS lacks integrations (untraced); (f) HEAL Connections wrong text "Imported records never earn anything", Huawei "saves nothing yet"; (g) LINK Quick fill offers only player-made categories -> no cards; (h) MINT due widget may draw account name for monthly credit bill (check)
UX leftovers REP-148: X1 bill due date not on linked BASE chore/LINK person; X3 Home row opens section not record; never walked: Pokedex, PC, Mart, Quests, PLAN Calendar, Lists, Settings; Things tab row cuts words at largest text.
NO REP: BASE record->LINK contact; several phones/emails; large archive paging; LINK export format.
CROSS: economy.md memory row 0 egg pts + Snap action; kept-record row chapters+connections; Quick fill pays once per record; INTEGRATIONS OneDrive photos as files; DATA photo sweep >1 day. ECOSYSTEM: held items never used, every item grant names source; reward effort not many low-value tasks. LAUNCHER: buddy box next task, All apps/Widgets/Gear one row, Daily life panel. PLAN focus time from timestamps.
ASSETS: REP-015 cites policy sections 8 and 10, gone. No REP: shared asset lookup; audio focus, mute, ambience/music controls; levelling sounds. Archive PMD_SPRITE_ACQUISITION.md; ASSET_USAGE_AUDIT.md partly stale. Credits screen omits pokecrystal (Johto map) and SilverDeoxys563 (tilesets, optional). assets/pmd-sfx/README.md level-up is 201. game-assets skill stale: trap effects come from cut_rescue_effects.py; sfx entry omits Rescue Team and story clips; SoundPool except evolution; Tropic Mail is bundled.
ASSET QUESTIONS: may life modules show Mystery Dungeon backgrounds, sleeping Zz and reaction marks?; art for species after 649 with no Mystery Dungeon sprite?; resize the 13 Black/White species?
GEAR/LAUNCHER: guide says 18 tools, code has 21. REP-028/042 stale (Timer accepts 1:30:00). INTEGRATIONS lacks: Locket reader limits, lock-screen camera limits, crash log holds no private text. ECOSYSTEM: a helper serves one tool and is nowhere else; only suitable species. No REP: remove old launcher list layout; GEAR rate history; pokelife://gear links; rows marked "no backlog number" in both files.
GEAR/LAUNCHER QUESTIONS: keep seven shelf chips?; move date sums to Everyday sums?; finds in game towns?; launcher default Meadow with 24 Pokemon, or a PokeLife town with fewer?
HEAL/BASE: economy.md "records read in" has no 3 a day cap in code (once per family per day). ECOSYSTEM record kept = LifeWeight.QUICK (check 1 or 2 points). HEAL links to INTEGRATIONS headings "Reading Huawei Health on the phone" and "Shared reminder and notification architecture": check they exist. BASE regrouping (REP-156) IS built: fix DESIGN_SYSTEM, IMPLEMENTATION_GUIDE and backlog if they say otherwise. D12: REP-060 says barcode decided, REP-147 says open. No REP: LINK person as BASE service provider. Possible bug: Home shows water as zero with a target and nothing logged (Home.kt:321, HomeToday.kt:44).
HEAL/BASE QUESTIONS: one water target instead of two?; Body keeps its Overview page?; Remind me stays on each medicine and chore, with only the general switches in Me?
WORLD: BUG, finishing Rescue Team promises "expeditions find 5% more by chance", nothing applies it. No REP: Relaxed setting for the games; jobs for the six later regions; fuller power model.
WORLD to economy.md: WRONG "chapters 3 to 6 need 3, 4, 5 and 7 dungeons": mainline chapters 2 to 5 need 2, 3, 5, 7 (8 in Kanto, Johto, Hoenn). Check "Guardians get no trip XP" (code: only a level 100 stop). ADD amounts cut from WORLD.md: Research at 3/6/10/15/25/35/45 species pays 100 Poke; 200 + 3 Sweet berries; 400; 800 + 1 Rare Candy; 1,500; 3,000 + 2; 6,000 + 3. Dungeon top floor: 1 to 10 Rare Candies and 100 to 8,000 Poke in the two Mystery Dungeon regions. Floor event or choice: 2 berries, 10 + 3 x floor Poke, 4 + floor XP, or a treasure box. First Battle win: Poke equal to the opposing team's summed levels plus an evolution stone; rematch a sixth. Treasure box: 2, 3 or 4 berries by tier; Rare Candy 15% silver, 35% gold.
STORY DOCS: engine.md live (last "Not built" line stale); regional-storylines.md live; story-rewrite.md mostly finished, archive after question 1. Its scripts not in the code: Kanto Viridian Forest, old laboratory; Johto Burned Tower, quiet lake, Whirl Islands; Hoenn Petalburg Woods, Mt. Chimney, meteor's echo; Sinnoh all compared scenes. The code has its own scenes for these chapters.
WORLD QUESTIONS: is the current Kanto to Sinnoh story final, or do the brief's scenes replace it?; are four places plus Game Corner, with Finds and Skills inside Town, right?; Finds on the first screen?; Gather and Battle inside Expeditions or their own places?; jobs under Explore or beside sending a team?; keep a Settings page for one switch?; time away 24 hours instead of 12?
BACKLOG: next free id REP-164; bugs above still need rows. Its 19 questions are under "Waiting on the owner". MINT: rollover IS built. PLAN: unticked checklist items logged at a reset is NOT built (REP-058). Move the REP-063 answers before deleting REWARDS_LONG_TERM_EFFORT. No REP: CARE routines in PLAN's agenda; MINT statement as the other side of a reconciliation; MINT saved import column mappings. The parallel-sessions skill says pick the first backlog item: building now waits for the owner.
QUESTIONS: seal BASE/LINK/rest of CARE?; backup before db upgrade?; Mint widgets show figures by default?; 16 vs 12; bitmap titles grow (REP-157)?; quick fill pay LINK/BASE/PLAN (REP-119)?; buddy top of Pokemon tab?; LINK person page scroll vs tabs?

## Brief: rewrite PokéLife documents (repo /home/user/pokeplan-reboot)

Read `docs/pokelife/README.md` first: it holds the ownership table and the five-part standard. Follow it exactly. Then read your source files IN FULL (in ranges), and rewrite them in place.

What the owner wants: "concise, correct and updated info. limits in place but also allowed to think abstractly when needed (in case new features are desired)". The owner has said earlier sessions drifted from their vision by filling gaps with recommendations. So:

1. **Never invent or decide.** Keep every live rule, limit, number, privacy or safety constraint and owner decision, stated once and briefly. If two statements conflict: newest owner-dated wins; an undated spec against the code: state what the code does under As built, and list the conflict in your report. Do not promote an idea to a rule or a rule to an idea.
2. **Do not lose decided-but-unbuilt work.** It goes under "Decided, not built" with its REP number (one line each). If the source calls something specified/not built and it has no REP number, say so in your report.
3. **Check against the code.** Before writing something under As built, confirm the claims that matter by grep/reading the code (Kotlin; `docs/code-map.md` tells you where). Skip trivia. Drop file names, class names and field lists unless a reader needs them; `docs/code-map.md` and the code hold those. Do not claim anything was seen on a phone.
4. **Cut:** history, dates, version diaries, owner quotes, acceptance checklists that repeat rules, generic advice ("test edge cases"), implementation orders, reuse policies, cross-reference maps, text repeated from another file's topic. Before cutting text that belongs to another owner's topic, note in your report any rule in it the owning file might lack.
5. **Ideas** holds only ideas and open questions already in the sources (short), plus at most one line naming which rules an extension could bend. Do not brainstorm new features.
6. **Length:** about 2,500 words a file unless told otherwise. If truth needs more, go over rather than lose a rule.
7. **Style:** plain English, short sentences, tables and lists, no em or en dashes, no emoji. Module names in capitals in documents (PLAN); on-screen names in bold (**Menu**). Link by file and heading, never by section number.

Decided on 22 December 2026 for all modules (owned by DESIGN_SYSTEM.md; not built): a side menu opened by a **Menu** key (Today, the domains, Settings) replaces the "Sections" key; every today screen is in this order: lead Pokémon scene, today from each domain, Quick actions, party with the box for found Pokémon; module Settings holds options per domain plus imports and connections; reminders, Pokémon rewards switches, locks and data (export and erase) live only in Me. Backlog: REP-161, REP-162, REP-163. Domains: PLAN Tasks/Events/Notes; CARE Routines/Calm/Dream; HEAL Activity/Body/Records (goals sit next to what they measure); MINT Accounts/Activity/Plans; BASE Chores/Things/Notes; LINK People/Memories/Reminders. WORLD, GEAR and launcher structure is not decided in the review yet: describe as is.

**Boundaries.** Edit only the files assigned to you. No code changes, no git commands that write, no Gradle, no commits, no other agents. Other agents are editing other documents at the same time. Never read `*.db` files or `kotlin-js-store/yarn.lock`.

**When finished**, re-read your file once against the sources for lost rules and numbers. Final report, under 350 words, no restating of the document:
- words before and after per file
- conflicts found and how you resolved each
- rules that belong in another file and may be missing there (give the exact rule)
- decided-not-built items without a REP number
- questions only the owner can answer (standalone, plain words)
- anything you could not verify
