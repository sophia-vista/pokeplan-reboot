# AI answer files

The one format for adding and changing records through an AI app. The rules are in `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "AI". Built. Me, AI prompt, copies the prompt, and Plan's settings export the tasks. The prompt lists each field's fixed values and includes no names from the player's records by default. The player can opt in to names as described in the privacy rules. It works as a chat app's project instructions. A file or text shared to PokéLife opens **Add to PokéLife**, which saves nothing until Add.

## What it can do

**Built**
- Add and edit tasks (PLAN)
- Add and edit events (PLAN)
- Add notes, reviewers and quizzes (PLAN, through `NOTES_FORMAT.md`)
- Add routines (CARE)
- Add water, weight, sleep, activity and meals (HEAL)
- Add expenses, income, transfers and bills, and buy in installments (MINT)
- Add shopping items, chores and supplies (BASE)
- Import recipes from a link, and add whole recipes (BASE)
- Add memories, dates and follow-ups, and edit open follow-ups (LINK)
- Edit routines (CARE)
- Edit shopping lines and chores (BASE)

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

- In an `add`, dates and times may also be plain words: `today`, `tomorrow`, `fri`, `next fri`, `in 3 days`, `Jan 4`, `9pm`. A day of the week or a date without a year looks back for records of what happened and ahead for plans. Numbers such as `4/1/2027` follow the player's date order.
- A name may be written censored, as the prompt listed it (`G***h`). It is used only when exactly one record fits.
- `op` is `add` or `update`. `update` works for `plan.task`, `plan.event`, `care.routine`, `base.shopping`, `base.chore` and `link.followup`. There is no delete.
- `id` and `was` are for `update` only. `id` comes from the export. `was` holds the exported value of every field in `fields`, with `null` for a field that had none. If the record no longer matches `was`, the change waits.
- A `fields` value of `null` clears that field. A field left out is not touched.
- An unknown `op`, `to` or field leaves that item out, with the reason. The other items are still applied.
- An item that cannot be added is listed with the reason, and can be filled in by hand on the same screen. Only a task already there can be marked done. Money, health and `done` start unticked.
- Limits: 100 items and 200,000 characters in a file.

## Other kinds

`*` is needed. A choice (account, category, person) takes the name the player uses, or is picked on the phone.

| `to` | Fields |
|---|---|
| `care.routine` | `name`*, `days` (`weekdays`, `mon, thu`; left out is every day), `time` |
| `heal.water` | `amount`* (ml), `drink`, `date`, `time` |
| `heal.weight` | `value`*, `unit` (`kg`, `lb`), `date`, `time` |
| `heal.sleep` | `asleep`*, `woke`* (times), `date` (day woken), `note` |
| `heal.activity` | `type`* (`WALK`, `RUN`, `CYCLE`, `SWIM`, `STRENGTH`, `STRETCH`, `OTHER`), `minutes`*, `km`, `date`, `time` (ended), `note` |
| `heal.meal` | `meal`* (`BREAKFAST`, `LUNCH`, `DINNER`, `SNACKS`), `food`*, `serving` (such as `1 cup`), `portions`, `kcal`, `protein`, `carbs`, `fat`, `fibre`, `sugar`, `sodium` (each a number, left out if unknown), `date`, `time` |
| `mint.expense`, `mint.income` | `amount`*, `account`*, `category`, `payee`, `note`, `date`, `time`, `split` (two or more, `Food 150, Transport 100`, adding up to `amount`, instead of `category`) |
| `mint.expense` only | `installments` (1 to 36 months, on a credit card or pay later account), `installmentFee` (each one), `firstDue` (left out, the account's own due day) |
| `mint.transfer` | `amount`*, `from`*, `to`*, `fee`, `note`, `date`, `time` |
| `mint.statement` | `account`* (credit card or pay later), `amount`* (the full bill), `date`* (statement date), `due` (left out, the account's own due day), `minimum` (left out, 0) |
| `mint.bill` | `payee`*, `amount`, `account`, `category`, `date` (due), `repeats` (`ONCE`, `WEEKLY`, `MONTHLY`, `SEMI_MONTHLY`, `SEMI_ANNUAL`, `YEARLY`) |
| `base.shopping` | `name`* |
| `base.chore` | `name`*, `day`, `repeat` (`once`, `daily`, `weekly`, `monthly`, `yearly`) |
| `base.supply` | `name`*, `quantity`, `unit` |
| `base.recipe` | `name`*, `category`, `servings`, `prepMinutes`, `cookMinutes`, `ingredients` and `steps` (one text each, one per line, steps without numbers), `note`, `link` |
| `link.memory` | `title`*, `text`, `date`, `person` |
| `link.date` | `title`*, `date`*, `person` |
| `link.followup` | `title`*, `day`, `person` |

## MINT: installments, transfers and doubles

- **Installments:** `amount` is the full price. The purchase and its monthly plan are saved as MINT's own form saves them (`MODULES/MINT.md`, "Installment plans"). It cannot be split.
- **A transfer** is between two of the player's own open accounts in one currency. One to a card or pay later account is a repayment: it goes to the unpaid installments by due date, and cannot come from a credit account or be dated ahead.
- Transfers and statements are saved after everything else in the file, so a repayment finds the purchases it came with.
- **A statement** is the lender's bill, saved as MINT's own form saves it (`MODULES/MINT.md`, "Lender statements"). It is not spending and not a payment. A second one for the same account and date is not added. Undo waits until a payment made from it is undone.
- **The same record** (same kind, accounts, day, amount and payee) is not added. **A likely double** (money leaving or reaching the same account on the same day for the same amount, whatever the kind or payee, in MINT or earlier in the file) shows a warning, starts unticked and can still be added.
- Undo of a purchase waits until its repayments are undone.

## `base.recipe`

- The limits are BASE's own (`MODULES/BASE.md`, "Recipes"). A recipe over one is left out with the reason, never cut short.
- A number in front of a step is dropped, because the app numbers the steps itself.
- A recipe whose name or link is already in the book is left out. Nothing is fetched from the link, and a photo cannot be sent.
- It only adds. Undo waits while the shopping list holds a line from it.

## `plan.event`

| Field | Value |
|---|---|
| `title` | Text, up to 200 characters. Needed to add |
| `date` | Date. Needed to add |
| `time` | `09:30`. Left out, the event lasts all day; `null` in a change makes it all day |
| `minutes` | How long, with `time`. One hour if left out |
| `lastDate` | The last day of an all day event |
| `place`, `notes` | Text |

- The export is its own tick, off by default, under `events`: coming events that do not repeat. Repeating events, events from a phone calendar, people and reminders are never exported or changed.
- A change needs `was`, as for a task. An event changed after the export is left out.

## `care.routine` changes

- `name`, `days` and `time` of a routine that is not archived, with `was` as for a task; a `null` in `days` means every day and in `time` no time. Steps and ticks cannot change.
- The export is its own tick, off by default, under `routines`: `id`, `name`, `days` (left out is every day) and `time`. A locked CARE is not offered.
- Nothing is saved until Add. A routine changed after the export is left out.

## `base.shopping` and `base.chore` changes

- A shopping line the player wrote: `name` only. Lines from low supplies and from recipes are not exported and cannot change.
- A chore that is not archived: `name`, `day` (its first date) and `repeat`. An unchanged kind of repeat keeps its "every" and weekdays.
- Each has its own export tick, off by default, under `shopping` and `chores`. A locked BASE is not offered.
- `was` as for a task. Nothing is saved until Add, a record changed after the export is left out, and a change finds nothing.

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

## `link.followup` changes

- Only an open follow-up that is not a Plan task can change: `title`, `day` and `done`. The person cannot.
- The export is its own tick, off by default, under `linkTodos`: `id`, `title`, `day` and `person`. Every name of a person in LINK is replaced by a code such as `{a1}`, in the title too, and no phone, email, address or note goes with it. A nickname the player typed that LINK does not hold stays as written.
- A code in a new title is put back as the person's first name on the phone. An unknown code leaves the item out.
- Nothing is saved until Add. A follow-up changed after the export is left out.

## The export

The same shape, so the AI app can copy from it: `{"pokelife": 1, "lists": [{"code": "L1", "name": "..."}], "tasks": [{"id": "t-123", "title": "...", ...}]}`, with a prompt that describes this format. Whether list names are shown or only hint words is the open question under "AI" in the rules.
