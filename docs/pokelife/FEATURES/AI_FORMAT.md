# AI answer files

The one format for adding and changing records through an AI app. The rules are in `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "AI". Built for PLAN tasks (REP-195): Plan's Settings copies the prompt and exports the tasks, and a file shared to PokéLife is applied at once. Its results stay until closed. Other modules are REP-232 to 236. Not checked on a phone.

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
- An item that was not applied is listed with the reason until the results are closed.
- Limits: 100 items and 200,000 characters in a file.

## `plan.task`

| Field | Value |
|---|---|
| `title` | Text, up to 200 characters. Needed to add |
| `notes` | Text |
| `rank` | `E`, `D`, `C`, `B` or `A`. `C` if left out |
| `list` | A list's code from the export. Left out, the task goes to no list |
| `planned` | Date, `2027-01-04` |
| `time` | `09:30`. Needs `planned` |
| `evening` | `true` or `false`. Needs `planned` |
| `due` | Date and time, `2027-01-04T17:00` |
| `estimateMinutes` | A number above 0 |
| `done` | `true`. Waits for the player's yes |

The reward choice, subtasks and reminders cannot be set. Tasks owned by another module, tutorial tasks and deleted tasks are not exported and cannot be changed.

## The export

The same shape, so the AI app can copy from it: `{"pokelife": 1, "lists": [{"code": "L1", "name": "..."}], "tasks": [{"id": "t-123", "title": "...", ...}]}`, with a prompt that describes this format. Whether list names are shown or only hint words is the open question under "AI" in the rules.
