# Decision records: integrations-core

Gradle module `:integrations-core` (REP-102, 29 November 2026), packages `app.pokeplan.integrations` and `app.pokeplan.integrations.huawei`. It depends on kit-core, plan-core, heal-core and link-core and never on app-core. Entries are grouped by source file; a line saying "Documented in" means the owning doc already holds the rule and the entry only points to it.

## Module boundary

### Why a module of its own

The calendar sync, the event enrichment, the LINK-in-PLAN entries, the provider edits, the integration list and the Huawei readers are pure rules over plan, heal and link types. They were in app-core only because that was where the adapters grew; as a module they cannot reach `GameStore` or the save by accident. The saved classes (`EventEnrichment`, `RecordRef` and the rest) are plain data classes, not polymorphic, so moving their package does not change the save.

### EventSources.reconcile takes a list

`EventSources.reconcile` takes `List<EventEnrichment>` instead of `IntegrationData`, because `IntegrationData` belongs to the saved document in app-core and the module must not depend on app-core. `IntegrationData.enrichmentOf` moved to app-core `integrations/PlanPeople.kt`, which passes the list in.

### PlanCalendarSync and PlanPeople stay in app-core

`PlanCalendarSync` and `PlanPeople` read and write through `GameStore` and `SavedDocument`, which live in app-core, so they cannot move without a reverse dependency. They stay there and call the pure rules in this module.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/Integrations.kt`

### IntegrationClass

Documented in `docs/pokelife/ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md 2`.

### IntegrationStatus

Documented in `docs/pokelife/ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md 2`.

### IntegrationInfo

Documented in `docs/pokelife/ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md 14`.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiProbe.kt`

### Huawei provider sessions pay like manual ones

Documented in `docs/pokelife/MODULES/HEAL.md 22B`.

### HuaweiHealth.hideNumbers

`hideNumbers` replaces every digit with `#`: the layout of a Huawei Health capture without its values is the only form that leaves the phone's screen (shared as a sample); the numbers themselves never do.

### HuaweiSeen.sample

The shareable text of a capture hides every digit of what Huawei Health showed (texts, descriptions, titles, notification fields) with `HuaweiHealth.hideNumbers`; only view ids and the probe's own headings keep theirs. There is deliberately no variant with the numbers.

### HuaweiHome page has no times

Huawei Health's own Health page gives no times: sleep is a length and a get-up time, weight has no date, exercise is the day's distance. Each `HuaweiHome` field is null when absent (missing is never zero), and nothing in it becomes a Heal record by itself; the detail pages carry the times.

### Resting heart rate card not in capture

Documented in `docs/pokelife/MODULES/HEAL.md 22B`.

### HuaweiHome.stress

Only Huawei's own stress number from the summary is kept. The word beside it (such as "Normal") is Huawei's judgement and is deliberately not stored.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiRecords.kt`

### HuaweiRecords layout and rules

Documented in `docs/pokelife/ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md 5.2.2`.

### Steps: largest count wins

Documented in `docs/pokelife/MODULES/HEAL.md 22B`.

### Vitals one per day

Documented in `docs/pokelife/MODULES/HEAL.md 22B`.

### Huawei sleep score timestamp

A sleep score read from the Sleep page is stamped with the capture time, or with noon of the night's own morning if the capture is later, so the reading lands on the night's day rather than the day it was captured.

### Huawei exercise history year

On the exercise history page the sticky header (listed last in the capture) names the month and year of the sessions shown above the first group header, so it supplies the year for those sessions.

## `integrations-core/src/commonTest/kotlin/app/pokeplan/integrations/huawei/HuaweiProbeTest.kt`

### Huawei Health page layout

Documented in `docs/pokelife/ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md 5.2.2 Reading Huawei Health on the phone`.
