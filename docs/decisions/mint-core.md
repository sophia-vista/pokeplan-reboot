# Decision records: mint-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/Installments.kt`

### InstallmentPlan.feeRule

`InstallmentPlan.feeRule` is the rule used to generate future fees. It is null for an imported (existing) schedule and for a manually edited one, so a null rule means the fees were typed, not computed.

### PlanView.overpaidMinor

`PlanView` is a plan as it stands today, derived from the ledger and never stored. `overpaidMinor` is the amount by which the repayments linked to the plan exceed its total.

### Installments.dueOn monthly step

A monthly installment due day is counted from the first due day, not from the previous installment, so nothing drifts: a plan first due on 31 January is due 28 February and 31 March. A due day a month lacks falls on its last day.

### Installments.checkExisting

An existing schedule (installments already owed) is accepted only as 1 to MAX_COUNT rows in due-day order, each with a due day, an amount still owed above zero and a fee that is not negative. Only a credit card or pay later account may hold one.

### Installments.feeRecorded

The fee of an installment counts as recorded while a live (counted) `FEE` record exists for it; voiding or deleting that record lets the fee be recorded again. A late fee never counts as the installment fee.

### Installments.view repayment allocation

A repayment allocated to a specific installment goes to that installment, up to what it asks. The rest of it, and any repayment linked to the whole plan, is applied in date order to the earliest unpaid installment first.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintData.kt`

### CardStyle

`CardStyle` ids are what is saved on an account; the colour for each is chosen in the UI, so a palette change never touches saved data. An unknown id (from a newer build) reads as PLAIN. Cosmetic only (REP-056).

### MintData

`MintData` is everything Mint keeps on the device, as one document that `MintTables` (data module) takes apart into one table family per kind of record. It never holds anything about Pokemon or rewards.

### MintKinds

`MintKinds` lists the kinds of private Mint record, each kept in its own table family (`mint_account`, ...). The names are stable because they are saved table names; renaming one needs a schema migration.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintRules.kt`

### MintRules.PNG_BASE64_PREFIX

`PNG_BASE64_PREFIX` ("iVBORw0KGgo") is the base64 text of the 8-byte PNG signature, used to recognise a PNG without decoding the picture.

### MintRules.IMAGE_BASE64_PREFIXES

An account picture is accepted as PNG, JPEG or WebP by the base64 form of each signature ("iVBORw0KGgo", "/9j/", and "UklGR" for the WebP RIFF container); nothing else is kept and the image is never decoded.

### MintRules.effect adjustment

An ADJUSTMENT moves the displayed balance in the direction it says (up or down), for an asset and for a liability alike, so for a liability "up" raises what is owed. It returns before the liability sign flip applied to other records.

### MintRules.balances

`MintRules.balances` computes every account balance in one pass over the records and gives the same figures as `balance` for each, so a long history costs one walk, not one per account.

### MintRules.INTEREST_CATEGORY

Earned-interest estimates are filed under the income category `cat-interest` ("Interest"). It is added on first use when an older save lacks it.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/Money.kt`

### Money.MAX_MINOR

`Money.MAX_MINOR` caps one amount at a hundred billion of a unit (10^14 minor units), so sums of amounts can never overflow a Long.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/Payday.kt`

### PhHolidays EDSA

25 February (EDSA People Power Anniversary) is in the built-in list as a special non-working day, counted as a day off for paydays.

### PhHolidays Araw ng Kagitingan

9 April (Araw ng Kagitingan) is in the built-in holiday list as a regular holiday, counted as a day off for paydays.

### PhHolidays Ninoy Aquino Day

21 August (Ninoy Aquino Day) is in the built-in list as a special non-working day, counted as a day off for paydays.

### PhHolidays Bonifacio Day

30 November (Bonifacio Day) is a regular holiday in the built-in list, so a payday on it moves to the working day before.

### PhHolidays Immaculate Conception

8 December (Feast of the Immaculate Conception) is in the built-in list as a special non-working day, counted as a day off for paydays.

### Payday.onOrBefore

`Payday.onOrBefore` steps back at most 31 days to find a working day, so a calendar full of days off (every day marked off) cannot loop forever; it then returns the last day it reached.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/StatementImport.kt`

### StatementImport.parse

`StatementImport.parse` never throws: a file that is not usable comes back as `Parsed.Refused` with the reason in words, so a bad file can only produce a message.

### StatementImport.parseDate

A date cell reads a time of day after it as ignored and accepts a month written as a name (`05 Nov 2026`, `Nov 5, 2026`); anything that is not a real date is null.

### StatementImport.parseSigned

An amount cell is a signed number of minor units. A leading or trailing minus, brackets, or "DR" mean negative and "CR" means positive; a currency code or symbol is allowed. More decimals than the currency has is not rounded: the cell is refused.
