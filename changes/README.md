# Changelog fragments

A PR that ships something adds `changes/<branch-topic>.md` and leaves `CHANGELOG.md` and `VERSION` alone.

```
feature
- **What the player notices,** in plain words.
```

The first line is `feature` (the release bumps the minor number) or `fix` (the patch number). The release workflow picks the version. `/release` moves fragments into `CHANGELOG.md`.
