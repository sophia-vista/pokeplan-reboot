# AI answer files

The one format for adding and changing records through an AI app. The rules are in `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "AI". Built (REP-195), not checked on a phone. Plan's Settings copies the prompt and exports the tasks. The prompt lists each field's fixed values and no name from the player's records, and works as a chat app's project instructions. A file or text shared to PokéLife opens **Add to PokéLife**, which saves nothing until Add.

## What it can do

**Built**
- Add and edit tasks (PLAN)
- Add notes, reviewers and quizzes (PLAN, through `NOTES_FORMAT.md`)
- Add routines (CARE)
- Add water, weight, sleep and activity (HEAL)
- Add expenses, income and bills (MINT)
- Add shopping items, chores and supplies (BASE)
- Import recipes from a link (BASE)
- Add memories, dates and follow-ups (LINK)
- Edit routines (CARE)

**Planned**
- Add and edit events (PLAN)
- Edit shopping items and chores (BASE, REP-232)
- Edit follow-ups (LINK, REP-236)
- Add meals (HEAL, after meal storage exists, REP-234)
- Add transfers (MINT, REP-235)

**Never through an AI file:** deleting anything, journal entries, Diary Cards and medicines.

## A file

```json
{
  "pokelife": 1,
  "items": [
    {"op": "add", "to": "plan.task",
     "fields": {"title": "Book the dentist", "planned": "2027-01-04", "time": "09:30"}},
    {"op": "update", "to": "plan.task", "id": "t-123",
     "was": {"planned": "2027-01-05"},
     "fields": {"planned": "2027-01-08"}}
  ]
}
```

- `op` is `add` or `update`. There is no delete.
- `id` and `was` are for `update` only. `id` comes from the export. `was` holds the exported value of every field in `fields`, with `null` for a field that had none. If the record no longer matches `was`, the change waits.
- A `fields` value of `null` clears that field. A field left out is not touched.
- An unknown `op`, `to` or field leaves that item out, with the reason. The other items are still applied.
- An item that cannot be added is listed with the reason, and can be filled in by hand on the same screen. Only a task already there can be marked done. Money, health and `done` start unticked.
- Limits: 100 items and 200,000 characters in a file.

## Other kinds, add only

`*` is needed. A choice (account, category, person) takes the name the player uses, or is picked on the phone.

| `to` | Fields |
|---|---|
| `care.routine` | `name`*, `days` (`weekdays`, `mon, thu`; left out is every day), `time` |
| `heal.water` | `amount`* (ml), `drink`, `date`, `time` |
| `heal.weight` | `value`*, `unit` (`kg`, `lb`), `date`, `time` |
| `heal.sleep` | `asleep`*, `woke`* (times), `date` (day woken), `note` |
| `heal.activity` | `type`* (`WALK`, `RUN`, `CYCLE`, `SWIM`, `STRENGTH`, `STRETCH`, `OTHER`), `minutes`*, `km`, `date`, `time` (ended), `note` |
| `mint.expense`, `mint.income` | `amount`*, `account`*, `category`, `payee`, `note`, `date` |
| `mint.bill` | `payee`*, `amount`, `account`, `category`, `date` (due), `repeats` (`ONCE`, `WEEKLY`, `MONTHLY`, `SEMI_MONTHLY`, `SEMI_ANNUAL`, `YEARLY`) |
| `base.shopping` | `name`* |
| `base.chore` | `name`*, `day`, `repeat` (`once`, `daily`, `weekly`, `monthly`, `yearly`) |
| `base.supply` | `name`*, `quantity`, `unit` |
| `link.memory` | `title`*, `text`, `date`, `person` |
| `link.date` | `title`*, `date`*, `person` |
| `link.followup` | `title`*, `day`, `person` |

## Changing a routine

An export of routines is `{"pokelife": 1, "routines": [{"id": "...", "name": "...", "days": "mon, thu", "time": "09:30"}]}`, made with its own key so routine names never leave with the tasks. A routine with no `days` is every day. An `update` to `care.routine` may change `name`, `days` and `time`, with `was` as for a task; a `null` in `days` means every day and in `time` means no time. Steps, ticks and archived routines are not exported or changed. A locked CARE asks for the screen lock before the export.

## `plan.task`

| Field | Value |
|---|---|
| `title` | Text, up to 200 characters. Needed to add |
| `notes` | Text |
| `rank` | `E`, `D`, `C`, `B` or `A`. `C` if left out |
| `list` | A list's code from the export, or its name. Left out, the task goes to no list |
| `planned` | Date, `2027-01-04` |
| `time` | `09:30`. Needs `planned` |
| `evening` | `true` or `false`. Needs `planned` |
| `due` | Date and time, `2027-01-04T17:00` |
| `estimateMinutes` | A number above 0 |
| `done` | `true`. Waits for the player's yes |

The reward choice, subtasks and reminders cannot be set. Tasks owned by another module, tutorial tasks and deleted tasks are not exported and cannot be changed.

## The export

The same shape, so the AI app can copy from it: `{"pokelife": 1, "lists": [{"code": "L1", "name": "..."}], "tasks": [{"id": "t-123", "title": "...", ...}]}`, with a prompt that describes this format. Whether list names are shown or only hint words is the open question under "AI" in the rules.
