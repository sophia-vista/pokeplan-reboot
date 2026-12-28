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

### Installments.deletePreview

Deleting a purchase and its schedule removes those two only. A payment, fee or refund already recorded on it is real history and blocks the deletion.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintData.kt`

### CardStyle

`CardStyle` ids are what is saved on an account; the colour for each is chosen in the UI, so a palette change never touches saved data. An unknown id (from a newer build) reads as PLAIN. Cosmetic only (REP-056).

### MintData

`MintData` is everything Mint keeps on the device, as one document that `MintTables` (data module) takes apart into one table family per kind of record. It never holds anything about Pokemon or rewards.

### MintKinds

`MintKinds` lists the kinds of private Mint record, each kept in its own table family (`mint_account`, ...). The names are stable because they are saved table names; renaming one needs a schema migration.

### Transaction.iou

An IOU is an income record for money someone owes back for something the player already paid. It counts as no income and pays no reward, its category is the spending one it takes away from, and it is pending while owed and posted once received.

### MintData history

Change notes on a record never contain a private word from another module.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintRules.kt`

### Transaction.clockKnown (REP-246)

Whether the time of day in `atMillis` is real. It is null on records saved before the flag and on records typed or captured here. A null one is read the old way: an imported record on a whole second had no time in its file. Those records are not rewritten, and the importer still adds milliseconds so that older reading stays true.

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

### MintRules.effect

An asset balance is money held and a liability balance is money owed, so a card purchase and a card payment are each one record that moves the balance the right way once.

### MintRules.spending

An IOU still owed already takes its amount off spending. A transfer amount is never spending, only its fee. A refund, a transfer and an IOU repayment are not income.

### MintRules.rolloverCarry

A rollover carries one period only, so a long quiet month does not grow a budget without bound. A budget made partway through the previous period carries nothing.

### MintRules.occurrences

The walk starts at an arithmetic index near the window so an old bill does not cost a walk from its first date. Two month days that clamp to the same last day (30 and 31 in April) are one occurrence because payments are keyed by the day.

### MintRules.search

With Hide amounts on, a search by digits must not reveal which record holds a figure.

### MintRules.targetsReached

A target counts as reached only when the records or accounts changed and the target itself did not, so an edited target never pays by its new figure. `MintStore.restore`, `undoTo` and the erase calls write without this check: putting an old copy back or clearing records is not saving. The once-only mark is the event id in `mintPaid`, which holds no money fact; `payMintAll` keeps those ids when it trims the list, because a target may dip and be reached again after thousands of records.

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

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/CardCycles.kt`

### CardCycles

A card cycle is derived from the records and never written, so the recorded statement stays the fact from the lender. Nothing is derived from before the account was added, because the opening balance only says what was owed that day and an earlier close would look like a statement already past due. A cycle is left out of the lists of what is due when an unpaid bill on the card, due the same day, already covers what is left, so one obligation is never shown twice. A smaller bill on that day, or any bill on another day, is taken for something bought with the card: hiding real debt is worse than showing a payment twice. A bill with no amount still counts as the payment, because it is how a statement of unknown size is kept.

A pay later purchase is owed in full from the day it is bought but billed one installment at a time, so installments due after the statement's due day are taken off what was owed at the close. Only what the balance at the close already holds is taken off: a purchase made later, an installment already paid and a fee not yet recorded are left alone. An opening balance with no schedule cannot be told apart by month, which is why the lender's recorded balance wins.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintCapture.kt`

### CaptureSource

Only the banks and wallets on a narrow list of exact packages and SMS sender ids are read, plus apps the player tied to an account. Everything else is dropped before content is read and is never kept, counted or logged. A package under a bank own reverse domain namespace also matches, so a renamed or regional build is not missed, and shared namespaces are never listed. MariBank ships as ph.seabank.seabank on Google Play, so that package is MariBank and not SeaBank.

### CaptureText

The raw title and text of an alert are read on the phone only and never saved. Only the parsed fields of a candidate are kept, and it is proposed as a pending record that the player confirms, never posted by itself.

### CaptureScope

A listed bank is read only when an account is named for it. The scope is kept sealed on the phone so the listener can check a package without opening the save, and it holds package names and labels only.

### MintCapture.parse

An alert that cannot be read with confidence becomes null rather than a guess. The parser uses plain Kotlin with no regex and no locale so it behaves the same on the JVM and in the browser.

### MintCapture ignored alerts

Promos, failed or reversed payments, reminders, scheduled debits and promised cashback or refunds are refused even when a verb and an amount are present. Security wording such as never share your OTP does not drop an alert; only one actually delivering code digits is refused.

### MintCapture direction and amount

A card alert says credit for the card and not the money, so a credit transaction on a card is spending. Words that say both or neither direction give no result. Balances, limits, card endings, reference numbers and bracketed figures are masked so they can never be read as the amount.

### MintCapture.fingerprint

The channel and raw text are left out of the fingerprint, so the same purchase seen by SMS and by notification is one proposal.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintFill.kt`

### MintFill

Quick fill cards cover only posted expenses and income with no category or split, never transfers or adjustments. The suggestion is the category of the newest categorised record with the same payee and type.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintInsights.kt`

### MintInsights

Insights are derived and worded as hints, never a prediction presented as fact. A likely subscription needs at least three posted expenses within a quarter of the usual amount, over at least two months and about a month apart. Forecast everyday spending is the daily average of the last 90 days so it moves slowly.

### Forecast counts each amount once

A pay later card's bill already holds the installments due by its due day, so the forecast leaves those out of the installment sum and keeps the ones due later, the ones on accounts without a cycle and the ones on a card whose bill falls after the window. An installment's fee that is not recorded yet is still added, because the card's balance does not hold it. A bill stands in for the card's own only when it falls on the card's due day and has an amount; any other bill on that card is counted beside it. Everything is in one currency: a forecast in pesos never adds a dollar bill, card or income. Top payees follow the main currency; a likely subscription keeps its own.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/MintTrends.kt`

### MintTrends

Everything is worked out from the records when the page opens. Nothing is stored, so no figure of MINT lands outside its sealed rows, and a corrected old record corrects every point after it.

### MintTrends.net

A past point is the Overview's own rule run on the records up to that day, so a new way of counting reaches both at once. An account's balance is its opening amount plus every posted record whatever the day, so an account is taken to exist from its opening day or its first record, whichever is earlier: a record typed for last month would otherwise move money that was not there yet. The day an account was archived is not kept, so it counts through the period of its last record and never in the running one, which keeps the last point equal to the Overview. What it still held then is reported as money that left.

A new account's opening amount is reported apart from the change, because it was the player's before MINT knew of it.

### MintTrends.periods

A gap and a zero are different facts. A period counts as recorded when it has any counted record in the currency, a transfer included, so a quiet month with one transfer reads as zero spent and a month never opened reads as nothing recorded. The net position also counts a period in which an account was added.

### Money.whole

Charts and their captions round to the whole unit, because the exact figure is one tap away in the records and centavos make a trend harder to read. The sum behind it stays exact.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/OverviewCounts.kt`

### OverviewCounts

A widget may print a bill name but never an account name. A monthly credit bill is named after its account.

## `mint-core/src/commonMain/kotlin/app/pokeplan/mint/ReviewInbox.kt`

### ReviewInbox

The review inbox is worked through item by item and is never a checklist that must be finished. It writes nothing, and item ids are stable so a put off item stays put off across saves.
