# MINT: personal finance

## Purpose

MINT is a private money notebook for the owner, made first for the Philippines and the peso. It answers: how much is recorded and where it sits, where it is going, what is due soon, how spending compares with the plan, and which figures may be old or incomplete.

It works fully by hand, offline, with no bank connection and with Pokémon rewards off.

**It is not** a bank, a payment app, an investment adviser, a credit score or a tax tool. It never:

- moves money, pays a bill or makes a purchase
- scrapes a bank or gets around an app's or the phone's protections
- keeps investment holdings, trades, holds crypto or gives financial advice
- scores credit, judges loan eligibility or collects debts
- shares a household's money or lets a second person in
- pays Pokémon rewards for doing well with money

## Rules

### Principles

- **Trust over automation.** A reliable typed record beats an unsupported automatic one.
- **One truth.** Each account, record, bill and budget exists once. MINT owns them and their categories, plans, statements and imports. Payee names are labels only and never become LINK people.
- **No false precision.** Recorded, estimated, pending, imported and provider-confirmed figures are told apart. An estimate says so.
- **Never shame.** Going over a budget or owing money is information, not failure. No alarming words, punishing visuals or forced notifications.
- **Calm screens.** A few useful figures and the next action, not a bank dashboard. A chart only where it beats a total or a list, always with the same facts in words. Colour is never the only sign of income, expense or debt.
- **Pokémon art never covers** a value, control, privacy sign or money status.

### Exact money

- Amounts are whole minor units with the currency's own scale (JPY, KRW and VND have none). Never binary floating point.
- A typed amount accepts either decimal separator. More decimals than the currency has is refused, never rounded.
- A record has one currency, the same as its account, and an amount above zero. Its kind gives the direction.
- **Amounts in different currencies are never added together.** A missing rate is never treated as 1 to 1.
- A balance is worked out, never typed over: opening balance plus posted records. An asset's balance is money held; a liability's is money owed.
- **Every saved event is one write.** A transfer can never save, change or disappear on one side only.
- A failed or repeated import or sync never overwrites a good local record.

### States of a record

| State | Counts in balances, spending, budgets and reports |
|---|---|
| Posted | Yes |
| Pending | No. Shown apart. One exception: an old IOU still pending already lowers spending |
| Excluded | No. It stays in the history, labelled. **Include** brings it back |

Where a record came from (typed, imported, captured, adjustment) is kept with it and is not a state.

### How each record counts

| Record | Balance | Spending | Income | Cash flow (wallets, banks, cash) | Net position |
|---|---|---|---|---|---|
| Expense from a wallet, bank or cash | Falls | Up, on its day | None | Out | Falls |
| Expense on a card or pay later | What is owed rises | Up once, on the purchase day, at the full price | None | None until repaid | Falls at once by the price |
| Income | Rises | None | Up | In | Rises |
| IOU (an income flagged as paid back) | Rises when posted | **Down** in its category | None | In | Rises |
| Transfer between own accounts | Source falls, destination rises by the same amount | None | None | None between two liquid accounts | No change |
| Fee on a transfer | The source falls by it too | Up, in the transfer's category or uncategorised | None | Out | Falls by the fee |
| Repayment to a card or pay later (a transfer) | The paying account and what is owed fall together | None: never a second expense | None | Out | No change |
| Refund | Money back, or less owed | Down in its category | None: never ordinary income | In when paid to a liquid account | Rises |
| Fee, interest or late fee on a credit account | What is owed rises | Up, told apart from purchases | None | None until repaid | Falls |
| Balance adjustment | Moves the way it says | None | None | As built, counts in or out on a liquid account | Changes |

- **Spending** is posted expenses, fees and transfer fees, less refunds and IOUs.
- **Net position** is assets less liabilities, per currency.
- **Available money** is the posted balance of liquid accounts, less unpaid bills and installments due in the chosen window, overdue ones included. It is an estimate: always show how it was worked out. Never subtract one obligation twice.
- **A credit limit is never an asset, cash or available money**, and neither is available credit.
- **A split** has at least two positive parts that add up exactly to the record. Each part counts once in its own category. Transfers, adjustments and IOUs cannot be split. The add form has no split switch: tapping a second category key splits the record, each part has its amount, and the last takes what is left until it is typed.

### Today screen

The order and the menu are in `FEATURES/DESIGN_SYSTEM.md`, "Moving around". MINT's parts:

- **Overview:** available money, net position, what is coming up, then a few accounts and budgets. The parts Accounts, Budgets and Coming up can each be switched off.
- **Breakdown:** opens from the Overview and traces each figure to its accounts. Accounts hidden from the total are listed apart as "Not in total". Read only.
- **To confirm:** everything waiting for a yes, in one box (see "Reminders and alerts").
- **Quick actions:** **Expense** (the main one), Income and Transfer. Nothing saves without Save.
- **An empty MINT** offers one step: add the first account.

**What the Overview counts.** Two choices, and the screen, the breakdown and the widgets always agree:

| Choice | Options |
|---|---|
| Bills and installments due | Next 14 days (default), next 30 days, rest of this month, until the end of next month |
| Pay later in net position | Whole balance (default), only what is due in that window (never more than is owed), not counted |

A credit card always counts in full. These choices change no record and no account's own balance.

**Widgets.** *Mint* shows available money, net position and what is due. *Mint due* lists the next bills. They only read.

- **Amounts are dots until tapped.** One tap on the figures shows them for 5 seconds; the widget's header opens MINT.
- Hide amounts turns figures into dots; counts and dates stay.
- With the lock on, a widget shows no figure, only "Locked. Open Mint to see your money."
- A widget may show a bill's name. It never shows a category, note, card detail or account name.

Each page has its own scene (`FEATURES/DESIGN_SYSTEM.md`, "Moving around"). The built layout is under "As built".

**The other pages** (not built, REP-216)

- **One record** has its own page: payee, amount in large figures, one line per detail, **Again** and **Refund** at the foot. Exclude, pending and delete are in its menu.
- **A credit card** opens on what to pay and by when, with **Pay**, then how much of the limit is used, this month's spending and older statements.
- **Pay later** goes month by month: a row of months, that month's amount, then what is in it. Limit and fees are one tap away. **Pay** and **Pay early** are at the foot.
- **An installment plan** is a line of dates, each paid, overdue, next or to come, with what is left on top.
- **A new account** asks three things: its name, its kind and how much is in it. Currency, colour and group are under More.
- **Checking a balance** is one key on each account's page: the player types the real balance and MINT notes the difference. The Reconcile page goes.
- **Holidays** are one switch in Settings. The list of days opens on a tap.
- **Pay** only writes a payment down. MINT never moves money.

### Accounts

**Types.** Bank account, e-wallet, digital bank and cash are liquid. Other asset is not. Credit card, pay later, loan and other liability are money owed. Pay later is a credit line, never a wallet. A provider's name is only a label, never proof of a connection.

- **Never ask for or keep** a full card number, CVV, banking password, PIN or one-time code. At most the last four characters of a number.
- **Groups** are labels with a subtotal per currency. They never own a balance.
- **Hide from total** leaves an account out of net position, available money and subtotals. Everything else still works.
- **Archive** hides an account and keeps its history; **Restore** brings it back. An archived credit account takes repayments on its existing plans but no new purchase.
- **Delete** is refused while the account has records, balance checks, plans, statements or an active savings target. The reason is shown and Archive is offered.
- An account can change type only within its side (asset or liability), and currency only while it has no records.
- **Freshness.** A row says when the account last moved and was last checked. "Live" is only for a balance a provider confirms at that moment. A cached answer is never called live.
- **Open the wallet's app.** The player can tie an installed app to an account. MINT starts it and does nothing else in it.
- **Card colour** is cosmetic.

**Receive-money QR.** One picture per account, up to 1 MB, kept inside the account's sealed record. MINT never reads its content or uploads it, and it never reaches a widget, notification, reward or log. Sharing goes through Android's share sheet with a neutral file name. Open and Share are off while amounts are hidden.

**Interest a deposit account earns.** Off by default. Not for cash or a liability.

| Setting | Rule |
|---|---|
| Schedule | Every day or every month, for complete days only, from the day it is switched on. Nothing earlier is filled in |
| Rate and tax | 0 to 1,000 percent a year; tax withheld 0 to 50 percent |
| Estimate | Daily posted balance times the rate over 365, summed, rounded half up once, less the tax rounded half up. A waiting estimate never compounds |
| Records made | Daily: one for all days since the last. Monthly: one per ended month, at most 12 caught up |
| Posting | Waits in To confirm, unless the account is set to post without review |
| Skip | Kept as excluded, so those days are not estimated again. Deleting it allows them again |

A posted estimate is income. It is not the bank's figure and pays no reward.

**Check the balance.** Type what the bank shows and compare.

- A check writes nothing. It shows both figures, the difference and what may explain it: pending records, unreviewed imports, records from the last week.
- Saving keeps the check. A difference is saved only as **one adjustment the player accepts, with a reason in their words**.
- Zero is a valid bank balance. A negative one is refused.
- Earlier checks are listed and never overwritten. Checking never replaces or erases a record.

### Credit cards and pay later

Both types work the same. **Owed now, statement balance, amount due and limit are four different things and are never mixed.**

- **Limit** is information: used of limit, left to spend (never below 0), and how far over.
- **Statement day and due day** are 1 to 31; a day the month lacks is its last day. They move no money and make no bill. They set the default first due day and the card month.
- Any amount can be paid at any time, before a statement too.

**The card month** is worked out from the two days and saved nowhere.

- Billed is what was owed at the last close, **less every installment due after this statement's due day**. Paid is the repayments since.
- A lender statement recorded for the same due day wins: its balance is what was billed, and Paid counts from its date.
- **No close before the day the account was added counts**, so a new card is never born overdue.
- If an open bill on that card has the same due day, the cycle is left out, so one payment is never shown twice.
- **Pay minimum** and **Pay in full** are transfers. Paying more than is owed is refused.

**Lender statements** are facts the player copies in: balance, minimum and due date. The minimum cannot be more than the balance. A statement changes no account balance and makes no reminder, but it sets what the card month says was billed; the only record it can bring is the estimated interest below.

**Estimated interest on what is owed** is optional: a yearly rate (0 to 1,000 percent) and a grace period (0 to 365 days). When a statement is recorded, MINT counts the days from the previous statement's due date plus the grace period, up to this statement's date. It is simple daily interest on the posted balance at rate over 365, rounded half up, posted as one interest record. One statement per account and date, so it cannot accrue twice. A zero rate adds nothing. It is an estimate, not the lender's figure.

### Installment plans

A plan belongs to one card or pay later account.

| Event | What is recorded |
|---|---|
| Purchase | One expense at the full price on the purchase day. Installments change nothing about spending |
| Schedule | 1 to 36 installments, every week, 2 weeks or month. Principal is split evenly; leftover minor units go one each to the first installments |
| Plan fee | None, a fixed amount each, a total spread evenly, or a rate per period on the principal still unpaid, rounded half up |
| When a fee is charged | When the player taps "Bill it" or a payment reaches that installment, whichever is first. Never all up front |
| Late fee | When the player adds it |
| Repayment | One transfer from a named asset account, in part or early |
| Refund | Lowers what is owed and cancels unpaid installments from the last one backwards. A cancelled one owes no fee |
| Installments already running when tracking starts | An "Already owed" schedule with no purchase and **no spending**. Its principal is added to the starting balance owed, unless the player says it is already there |

**First due day.** For a monthly plan on an account with a due day: the first statement on or after the purchase day, then the next due day after it. With no statement day, the purchase day stands in for the statement. Otherwise, one step after the purchase. The player can pick another day.

**One bill a month per account.** All installments of an account due in a month are one bill. It is worked out, never saved, so it reopens when a payment is excluded. Purchases are the detail behind it.

**Where a repayment goes**

1. The chosen month's bill, if the player paid a chosen bill.
2. Then unpaid installments by due date, then by the order the plans were made.
3. Anything beyond every scheduled balance is an ordinary repayment.

A payment made from one purchase's own page goes to that purchase and cannot exceed what is left on it.

**Changing a plan**

- The terms can change until a payment, billed fee or refund is recorded. After that they are locked, and the screen says what locks them.
- A payment, billed fee or late fee locks its own installment. A refund locks them all.
- The name, note, category and receipt can always change.
- **Remove schedule** takes the plan away and keeps every record and the opening balance.
- **Delete purchase and schedule** works only while nothing has been recorded on it, and shows first what would go.
- Paying early does not recalculate rate fees. The schedule is not a lender's quote.

### Activity

- **Fast entry:** Amount, Account, Category, Save. Everything else is under **More**, which opens by itself when the kind needs it. A form starts on the last used account and expense category. A payee used before fills its account and category, and says so. A field the player chose is never overwritten.
- **Forms** keep what was typed when something is refused, put the reason beside the field, and say why Save is off.
- **A refund** can point to its expense: same account, and all refunds together never more than the expense.
- **An IOU** is money received that someone owed. It uses a spending category, needs the person's name and is saved as posted. A plain income cannot become one later. It is not a who-owes-whom ledger.
- **Changing the kind** (expense, income, transfer) works on a plain record only, never on one that a plan, refund, bill or statement counts on. It pays nothing again.
- **Possible duplicates** share account, day, kind and amount. Records with two different names, or from different plans, are not duplicates. **Not a duplicate** hides a group for good; a new matching record brings it back. A bank time comes from a captured alert or a statement row with a time. When both sides have one and they are more than 5 minutes apart, neither this list nor the import's "may match" flags them. A typed time is not a bank time. Nothing is merged or deleted by itself.
- **Several at once:** set one category (never on transfers or adjustments; it replaces a split) or delete, with one Undo. A purchase with a plan is kept.
- **Duplicate** copies a plain expense, income or transfer with the same date, time and details, with one Undo. The receipt and any import or alert links are not copied.
- **History** keeps what changed on a record in a few words.
- **Search and filters** cover payee, note, category, account, amount, fee, kind, status and period. A transfer counts for both its accounts. No mixed-currency total is shown.
- **Categories** can be added, renamed and archived. One in use cannot be deleted, only archived.
- **One receipt picture** per record, up to about 1 MB, kept inside the sealed record and deleted with it.

### Plans: budgets and savings

- **A budget** has an amount, a currency, a period (weekly or monthly) and one category or everything. An everything budget can **leave categories out**: their spending, split parts included, does not count against it or its rollover. Its amount and left-out list can be edited. No second budget with the same category, currency and period.
- Its actual figure is worked out from posted records. Going over never changes or blocks a record.
- **Rollover** is off by default. It carries what was left, or overspent, from the **one** period before, and only if the budget existed for that whole period.
- A new budget may suggest the usual month, the average of the last three. Pace shows where the period is heading.
- **A savings target** points at real asset accounts in one currency. Progress is their posted balance. An account counts toward one unarchived target only. A target never makes a deposit or a transfer.
- **A target is reached** when a record brings its accounts from below the amount to the amount or more while the target is active. Setting or changing a target to what is already there does not reach it, nor does an undo or a restored backup.

### Plans: bills and income

A bill is money to pay. A recurring income is money expected. They share one schedule, and the direction is fixed once made.

| Topic | Rule |
|---|---|
| Schedule | One time, weekly, twice a month, monthly, every six months, yearly |
| Missing day | The month's last day, counted from the first due day so nothing drifts. 29 February becomes the 28th |
| States | Upcoming, Due, Overdue, Partly paid, Paid, Skipped. All can be taken back |
| Record it | One **Paid** (or **Received**) key, with a **Take it from** (income: **Put it in**) row that starts on the bill's own account, otherwise **No account**. With an account it saves the record of the amount paid now and the settlement together |
| No account | Only clears the reminder: no record is made. Recording a payment elsewhere does not settle a bill |
| Part payment | The rest stays due |
| Never automatic | **Nothing posts by itself**, even if the due day passed while the app was closed |
| Schedule edits | Refused once a payment is recorded: pause it and add a new one. Past settlements are never rewritten |
| Settled lately | A paid or skipped one can be corrected for 60 days after its due day |
| Paying | Never dated in the future, and only from an account in the bill's currency |

**Paydays**

- Twice a month uses the 15th and 30th unless the player picks others (up to four days).
- **Working day** moves the date to the nearest working day **on or before** it: not a Saturday, a Sunday or a holiday that counts. This day decides due, overdue and the reminder. The settlement stays tied to the scheduled day, so a holiday change never loses one.
- **Holidays** are a built-in Philippine list worked out from the year: fixed dates, National Heroes Day, Maundy Thursday, Good Friday and Black Saturday. The player can turn off the list or one day, and add days off such as Eid or a proclaimed day. The list is a starting point, not an official calendar.
- **Estimated** shows "about" the amount, and any real amount settles it in full. Only the real amount, on the day it arrived, reaches a report.

**Links.** A bill can link to a PLAN task or event, a LINK memory, a CARE journal entry or a BASE chore. Only the bill's opaque id leaves MINT. Its name and due day show elsewhere only while MINT is unlocked; otherwise "a MINT record". "Add to calendar" titles the event "Bill due". A finished PLAN task never marks a bill paid. Linking pays nothing.

### Plans: reports and review

- Reports use recorded figures only, and label partial periods, missing accounts, old balances, imports and estimates.
- **Insights** are hints, not verdicts: likely subscriptions, this month against last, top payees, and a 30-day forecast that says it is one.
- **Charts** are on the Reports page, over 8 weeks, 6 months or 12 months, with one choice for the whole page. Each says its fact in words, and tapping a column shows that week or month.

| Chart | What it shows |
|---|---|
| Net position | The figure at the end of each period, counted as the Overview counts it. The last point is today's |
| Money in and spent | Income and spending as in "How each record counts": no transfer, repayment or installment |
| Spending by category | One row each with small bars. Its own page has the chart, the usual period, the highest one and **Show records** |

- **A period with nothing recorded is a gap,** never a zero. The running one is drawn as not over yet.
- **"Usual" is the average of whole periods:** recorded, over, and begun in the first week of the month (or on the week's first day). It needs two.
- **Money that came with an added account,** or left with an archived one, is named beside the change, so it does not read as saved or lost.
- An archived account stays in the periods up to its last record. **Hide from total** leaves an account out of every period.
- A chart rounds to the whole peso. With **Hide amounts** it draws nothing.
- **The review list** is made from the records:

| Item | When it appears |
|---|---|
| To confirm; imports not reviewed | Any waiting |
| Coming up | A bill, installment bill or card statement due within 7 days |
| Fees and interest | Any in the last 30 days |
| Budget | 90 percent used or more |
| Missing category | An expense or income in the last 30 days |
| Balance check | Not checked for 30 days (the player can set 7 to 365) |

Each item stands alone: open it, put it off a week, or dismiss it for a month. The list never has to be finished. **Mark this week reviewed** is separate and optional.

### Imports and capture

**There is no live bank connection, and MINT never claims one.** An official interface, or a lawful provider the player consents to, may be added only after access, consent, terms and an end-to-end test. Losing or removing it must never touch records the player made. An import is one-time, not a sync.

| Source | What MINT can do today |
|---|---|
| GCash, Maya, MariBank, GoTyme | No documented way for a personal app to read an account. Alerts if switched on |
| UnionBank | Has a business developer portal; personal access is unconfirmed. Same routes as above |
| BDO, BPI, Metrobank, LandBank, CIMB, SeaBank | Alerts if switched on |
| MariBank and SeaBank | MariBank's app still carries an old SeaBank app id, which counts as MariBank |
| An app the player ties to an account | Alerts from that one app |
| BSP Open Finance | No confirmed provider an individual can use |

**Statement files.** MINT reads none today: the CSV import was removed (owner, 25 December 2026) and may return with REP-267. Records imported before stay, keep their label and can be marked reviewed. On a card or pay-later account, money in from an imported record is still left out of every income total.

**Bank alerts** can become proposals. Two switches, bank notifications and bank text messages, both off. While one is off, Android does not even start that reader.

- **Allowlist.** Only the eleven banks above, each only while an active account is named for it, plus an app the player tied to an account. Everything else is dropped before its content is read.
- **Kept:** amount, direction, short payee or description, day, last four digits and source. **The raw text is used on the phone for the parse only: never stored, logged, exported, backed up or sent.**
- **Refused rather than guessed:** one-time codes, promos, declined, reversed or not-yet-moved money, balance or points messages, no readable amount, or unclear direction. No balance is ever inferred.
- **Waiting proposals** are sealed with MINT's key, at most 40, for at most a week. Without the key nothing is written.
- **Account:** the last four digits, then the tied app, then the bank's name, then the only open account. If none fits, the player picks one. Another currency is refused.
- **Always pending.** The player confirms, adjusts or skips. The same alert seen twice is one proposal.
- **Erase captured alerts** removes all that wait. Confirmed ones are ordinary records.

**Never, for any import:** ask for or keep a password, PIN, CVV or one-time code, log in to a bank, scrape a screen, or use accessibility services to read banking data.

### Settings

As decided, options per domain plus imports and connections:

| Group | Options |
|---|---|
| Today | What the Overview counts, and which parts show |
| Accounts | How long before a balance check is suggested |
| Activity | Categories |
| Plans | Days off and holidays |
| Imports and connections | Bank alert switches, Erase captured alerts |

Reminders, the rewards switch, the lock, Hide amounts, the default currency, and export and erase belong to **Me**.

### Reminders and alerts

`ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` owns delivery, quiet hours and focus.

- **Bill reminders** are off by default: one per bill or expected income, 0 to 7 days before, at a chosen hour. One bill can be left out.
- A card or pay later account gets **one per monthly bill**, never one per purchase. Statement days make none.
- An overdue bill is not repeated. A settled, paused or deleted one stops asking.
- **The lock screen always says "A bill is coming up".** The name shows only after unlocking and only if allowed. Never an amount. A reminder cannot pay a bill or mark it paid.
- **A captured alert** gives one quiet notice that a transaction is waiting. It names no amount, bank, payee or date.

### Pokémon

What every life module shares is in `FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises", with the method table there. Amounts are in `docs/economy.md`. Only this is MINT's own:

| Action | Pokémon |
|---|---|
| Logging an expense or a transfer typed by the player and dated today | A step toward **Gimmighoul coins** |
| An imported row, income and old dates included (nothing imports today) | A step too, but one import brings at most one Pokémon |
| Paying a bill, a card payment or an instalment, dated today | A trader's free **in-game trade** offer of one Pokémon from MINT's region, to accept or decline. Nothing of the player's is taken. One offer for each paid occurrence, at most one for each import, at most 5 wait, and they never expire |
| Checking an account's balance and saving it (once a day each), or finishing the week's review (once a week) | **Mass outbreak:** choose one of three Pokémon from MINT's region, caught at once. At most 5 wait |
| Reaching a savings target, once for each target | A **mass outbreak** too |

- **A record pays once.** A Quick fill card pays nothing for a record that already paid when it was typed or imported.
- A bill, plan or card payment dated in the past pays the flat record reward, like any older record.
- **A reward never depends on an amount, a balance, debt or a streak.** ₱5 and ₱50,000 pay the same. The one reward for saving is the day a target the player set is reached: it is the same for every target, comes once, and falling below it later takes nothing back.
- An event carries an opaque id, its kind and the time. Never an amount, currency, provider, account, payee, category, note or bill name, nor whether the player has a certain account, debt or income.
- Opening MINT, looking at a balance, an interest estimate and a captured alert pay nothing.

### Privacy

- **Every MINT record and every backup of one is sealed.** Without the key MINT refuses to open or write rather than work unsealed (`ARCHITECTURE/DATA_AND_MIGRATIONS.md`, "Sealing"). Never write a record unsealed, never log one.
- A backup opens on a phone that holds the key, or elsewhere with the passphrase of a portable backup. MINT's **Export** is the exception the player asks for: a readable file, and it says so.
- No amount, payee, provider, account, balance or debt reaches WORLD, the launcher, Pokémon, another module, diagnostics or crash reports. The Mint widgets and the bill links above are the only places outside MINT, on the terms given there.
- **Hide amounts** replaces every figure with dots across MINT, widgets, charts, notifications, shared pictures and screen reader text. It hides receipts too.
- **Lock Mint** asks for the phone's own screen lock, and again after 30 seconds away. It has no password of its own, so it cannot lock the owner out. It is a door; the sealing protects the files.
- Export and erase work by kind or for everything. MINT never claims to have deleted anything at a provider.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0. Not checked on a phone.

- **A savings plan** can have a target date.
- **Accounts and groups** can be moved up and down.
- **Navigation.** The **Menu** key opens Today, Accounts, Activity, Plans and Settings. **Check a balance** on Accounts opens Reconcile (balance check and review list). Activity opens on this month's spending with its share by category, then the records day by day. Accounts are split into what you have and what you owe, each with a total. Plans is one page with budgets, savings, bills and a line to Reports; its **Add** key asks which of the three. Insights are under Reports.
- **Today order now:** scene, Quick fill, in the one framed box the available amount (no label) with net position under it and an eye key beside Today that hides or shows amounts, Expense, Income and Transfer, what is due, accounts and budgets folded away, To confirm, outbreak, found Pokémon, party.
- **Reports** opens on the net position chart. **Money in and spent**, **This month** and **Insights** fold; the first six categories show, the rest behind a line. It opens on 6 months once there is a whole month, on 8 weeks before that. Plans has a line to it, the month on Activity opens it too, and so does **Mint reports** on Me, Stats; Back returns to whichever it was. The line on Stats shows no amount, asks for the lock first when MINT has one, and is left out when MINT is not in use (`DRAWINGS/mint-stats-line.png`).
- **Page places:** Activity is at Pokémon Square with Kecleon, Accounts at Treasure Sea with Shellder, Plans at Stratos Lookout with Xatu, each with the lead standing in it. The add form and the other pages have none.
- **Settings** holds no Hide amounts or currency: Hide amounts is in Me under Locks and privacy, the currency under Date, time and units. Turning Hide amounts off or opening the currency asks for the screen lock while MINT is locked. Rewards, bill reminders, export, erase and the lock are in Me.
- **The Overview** leads with available money when there is any, and with net position otherwise. Net position opens the Breakdown.
- **Adding** is titled by its kind, starts with the amount and shows the eight latest categories as item keys, with More for the rest, and account keys up to three accounts (a list beyond that). Paid to, Day and More are rows that open. Save stays at the foot of the form.
- **Category items** are fixed for the built-in categories. A category the player made gets a stone.
- **Gimmighoul coins** need 4 steps. The older egg meter (Ledger Research) is retired: balance checks and reviews bring only their outbreaks.
- **Hide amounts:** a form over a figure MINT knows shows dots in an empty field. Saving it untouched keeps the figure, typing replaces it. Searching Activity by digits finds no amount.
- **Card statements** show under Coming up but are not subtracted from available money. Only bills and installments are. A statement stays out only when a bill on that card, due the same day and unpaid, already shows the payment: one with no amount, or one for at least what is left.
- **Record history** keeps the newest 500 changes.
- **Currencies:** the peso shows as ₱, others by code. Transfers between currencies are refused and there are no exchange rates.

## Decided, not built

| Work | Number |
|---|---|
| One record, card, pay later, plan and new account pages; checking on the account; holidays as one switch | REP-216 |
| More than one receipt or other file per record | REP-039 |
| Custom schedules | REP-039 |

**Planned earlier, not chosen by the owner when asked:** a quick-add widget, foreign currency, splitting a bill and who owes whom. **If foreign currency ever comes:** keep the original amount and currency for good; store both amounts, the rate, its direction, source, time and any fee; tell the rate of the day from today's rate; round by the currency's own units; offline, use the last known rate and show its date.

**Wanted (owner, 24 December 2026):**

- statement import: CSV, PDF and spreadsheet files, a statement matched row by row in a balance check, saved column choices, rules from description to category (REP-267)
- yearly and custom budget periods, budgets for one account, budget alerts (REP-268)
- filters in reports, sub-categories, entry templates (REP-269). Category icons are built.
- clear loading, offline and out-of-date states; the lock covering MINT's party on the Pokémon side (REP-270)

## Ideas

- **Card designs.** A grid of drawn designs was built and taken out at the owner's request. Six colours and a custom one remain.
- **Open question:** should the new-account form be folded as the expense form is (REP-216)?
- Splitting a bill between people and a who-owes-whom balance, only if the owner asks (REP-039).
- A range instead of one amount for an estimate, other countries' holidays, and per-installment grace periods.
- An extension could bend "never adds currencies", "one receipt" or "nothing posts by itself". Exact money, sealing and no stored bank credentials are the ones to leave alone.
