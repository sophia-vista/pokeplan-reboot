# Note files

The one format PokéLife imports and exports (`MODULES/PLAN.md` 9A). One `.md` file is one note; a reviewer and its quiz travel together. The app's **Copy format for AI** button copies the same example (`NoteFormat.PROMPT` in `plan-core`).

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

- Front matter is optional; `id` is written by the app on export so a re-import can replace the note.
- `explain` is optional on any question. A typed answer ignores case and extra spaces.
- A `.json` file holding just the `quiz` object imports as a note with that quiz.
