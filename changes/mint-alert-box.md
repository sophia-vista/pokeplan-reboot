fix
- **Bank alerts survive a key that fails for a moment.** When the phone could not open the sealed box of waiting alerts, Mint treated it as empty and deleted it. It now keeps the box, still sealed, and tries again for a week.
