# Note files

The one format PokéLife imports and exports. What notes are for is in `MODULES/PLAN.md`, "Notes". One `.md` file is one note; a reviewer and its quiz travel together. **Copy format for AI** in the app copies the same example.

````markdown
---
title: Cloud basics
folder: Certifications
tags: aws, exam
---

# Shared responsibility

AWS secures the cloud; **you** secure what is in it.

- [ ] Read the IAM page

<details><summary>Who patches the guest OS?</summary>
The customer.
</details>

```quiz
{"title": "Cloud basics", "questions": [
  {"type": "choice", "q": "Which service stores objects?", "choices": ["S3", "EC2", "IAM"], "answer": "S3", "explain": "S3 is object storage."},
  {"type": "choice", "q": "Which are compute?", "choices": ["EC2", "Lambda", "S3"], "answer": ["EC2", "Lambda"]},
  {"type": "truefalse", "q": "IAM is global.", "answer": true},
  {"type": "typed", "q": "What does VPC stand for?", "answer": ["Virtual Private Cloud"]},
  {"type": "matching", "q": "Match each service.", "pairs": [["S3", "Storage"], ["EC2", "Servers"]]}
]}
```
````

- A typed note keeps its lines in the front matter, dates as `2027-03-12`: `status`, `exam date`, `expires`, `renews on`, `every`, `cancel at`, `progress`, `finished on`, `date`, `with`. Countdown switches are not written.
- `type` in the front matter is optional: plain, reviewer, checklist, reference, certification, subscription, book or course, or meeting. Without it, a note with a quiz or a hidden answer is a reviewer.
- Front matter is optional; `id` is written by the app on export so a re-import can replace the note.
- A picture is its own line `![name](note-file:ID)`, a PDF `[name](note-file:ID)`, a link to another note `[title](note:ID)`. Tables are Markdown pipe tables. An export with files is a `.zip` holding them as `attachments/ID.jpg` (or `.png`, `.pdf`), and importing that `.zip` brings them back. These lines do not count to the body limit.
- `explain` is optional on any question. A typed answer ignores case and extra spaces.
- The only question types are the four above. A broken quiz block is refused at import.
- A `.json` file holding just the `quiz` object imports as a note with that quiz.
- Limits: title 120 characters, body 200,000 characters, 500 questions in a quiz.
