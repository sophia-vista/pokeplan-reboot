package app.pokeplan.mint

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatementImportTest {
    private val account = FinancialAccount("a1", "Wallet", AccountType.EWALLET, "PHP", 0, LocalDate(2026, 1, 1))
    private fun table(text: String) = (StatementImport.parse(text) as StatementImport.Parsed.Table).rows

    @Test fun parsesQuotesDelimitersAndLineBreaksInAField() {
        val t = table("﻿Date;Description;Amount\r\n05/11/2026;\"Coffee; \"\"large\"\"\";-1.250,50\r\n06/11/2026;\"two\nlines\";100,00\r\n")
        assertEquals(3, t.size)
        assertEquals(listOf("05/11/2026", "Coffee; \"large\"", "-1.250,50"), t[1])
        assertEquals("two\nlines", t[2][1])
    }

    @Test fun refusesFilesThatAreNotUsable() {
        assertIs<StatementImport.Parsed.Refused>(StatementImport.parse(""))
        assertIs<StatementImport.Parsed.Refused>(StatementImport.parse("Date,Amount"))
        assertIs<StatementImport.Parsed.Refused>(StatementImport.parse("Date,Amount\n\"2026-01-01,5"))
        assertIs<StatementImport.Parsed.Refused>(StatementImport.parse("a".repeat(StatementImport.MAX_CHARS + 1)))
        assertIs<StatementImport.Parsed.Refused>(StatementImport.parse("Date,Amount\n1\u0000,2"))
    }

    @Test fun guessesColumnsFromTheHeader() {
        val c = StatementImport.guess(listOf("Posted Date", "Description", "Withdrawal", "Deposit", "Balance", "Reference No."))
        assertEquals(0, c.date); assertEquals(1, c.description); assertEquals(2, c.debit); assertEquals(3, c.credit); assertNull(c.amount); assertEquals(5, c.reference)
        val one = StatementImport.guess(listOf("Date", "Details", "Amount", "Running Balance"))
        assertEquals(2, one.amount); assertTrue(one.usable)
    }

    @Test fun datesAreReadInTheOrderTheFileUsesAndAnAmbiguousOneIsNotGuessedSilently() {
        assertEquals(StatementImport.DateOrder.DAY_FIRST, StatementImport.detectOrder(listOf("03/04/2026", "25/04/2026")))
        assertEquals(StatementImport.DateOrder.MONTH_FIRST, StatementImport.detectOrder(listOf("03/04/2026", "04/25/2026")))
        assertEquals(StatementImport.DateOrder.YEAR_FIRST, StatementImport.detectOrder(listOf("2026-04-03")))
        assertNull(StatementImport.detectOrder(listOf("03/04/2026", "05/06/2026")))
        assertEquals(LocalDate(2026, 4, 3), StatementImport.parseDate("03/04/2026", StatementImport.DateOrder.DAY_FIRST))
        assertEquals(LocalDate(2026, 3, 4), StatementImport.parseDate("03/04/2026", StatementImport.DateOrder.MONTH_FIRST))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("2026-11-05 14:30:00", StatementImport.DateOrder.DAY_FIRST))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("05 Nov 2026", StatementImport.DateOrder.MONTH_FIRST))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("Nov 5, 2026", StatementImport.DateOrder.DAY_FIRST))
        assertNull(StatementImport.parseDate("31/02/2026", StatementImport.DateOrder.DAY_FIRST))
        assertNull(StatementImport.parseDate("soon", StatementImport.DateOrder.DAY_FIRST))
    }

    @Test fun amountsAreExactAndSigned() {
        assertEquals(-125_050, StatementImport.parseSigned("-1,250.50", "PHP"))
        assertEquals(-125_050, StatementImport.parseSigned("(1,250.50)", "PHP"))
        assertEquals(-125_050, StatementImport.parseSigned("PHP 1,250.50 DR", "PHP"))
        assertEquals(125_050, StatementImport.parseSigned("₱1,250.50", "PHP"))
        assertEquals(125_050, StatementImport.parseSigned("1.250,50 CR", "PHP"))
        assertEquals(-125_050, StatementImport.parseSigned("1250.50-", "PHP"))
        assertEquals(30, StatementImport.parseSigned("0.30", "PHP"))
        assertNull(StatementImport.parseSigned("1.234", "PHP"))
        assertNull(StatementImport.parseSigned("n/a", "PHP"))
        assertNull(StatementImport.parseSigned("12 USD", "PHP"))
        assertNull(StatementImport.parseSigned("", "PHP"))
    }

    private val csv = "Date,Description,Amount,Reference\n2026-11-01,Coffee,-120.00,\n2026-11-01,Coffee,-120.00,\n2026-11-02,Salary,\"25,000.00\",R1\nbad,Rent,-5.00,\n2026-11-03,Free,0.00,\n"

    @Test fun previewMarksNewDuplicateAndProblemRowsAndKeepsTwoIdenticalRowsApart() {
        val rows = table(csv)
        val p = StatementImport.preview(rows, account, StatementImport.guess(rows.first()), StatementImport.DateOrder.YEAR_FIRST, MintData(accounts = listOf(account)))
        assertEquals(3, p.new); assertEquals(2, p.problems); assertEquals(0, p.duplicates)
        assertEquals(3, p.rows.map { it.fingerprint }.filter { it.isNotEmpty() }.toSet().size)
        assertEquals(TxType.INCOME, p.rows[2].type); assertEquals(2_500_000, p.rows[2].amountMinor)
        assertEquals(LocalDate(2026, 11, 1), p.firstDay); assertEquals(LocalDate(2026, 11, 3), p.lastDay)
    }

    @Test fun aBankTimeMoreThanFiveMinutesAwayIsNotAPossibleMatch() {
        val day = LocalDate(2026, 11, 1)
        val nine = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 9 * 3_600_000L
        val captured = Transaction("t1", TxType.EXPENSE, 12_000, "PHP", nine, day, "a1", capturedFrom = "GCash")
        fun state(time: String, mine: Transaction = captured): StatementImport.RowState {
            val rows = table("Date,Time,Description,Amount\n2026-11-01,$time,Coffee,-120.00\n")
            return StatementImport.preview(rows, account, StatementImport.guess(rows.first()), StatementImport.DateOrder.YEAR_FIRST, MintData(accounts = listOf(account), transactions = listOf(mine)), TimeZone.UTC).rows.single().state
        }
        assertEquals(StatementImport.RowState.POSSIBLE, state("09:05:00"))
        assertEquals(StatementImport.RowState.POSSIBLE, state("08:55:00"))
        assertEquals(StatementImport.RowState.NEW, state("09:05:01"))
        assertEquals(StatementImport.RowState.POSSIBLE, state(""), "a row without a time is still flagged")
        assertEquals(StatementImport.RowState.POSSIBLE, state("18:00", captured.copy(capturedFrom = null)), "a typed time is not a bank time")
    }

    @Test fun aRecordYouWroteThatLooksTheSameIsKeptApartNotSilentlyMerged() {
        val mine = Transaction("t1", TxType.EXPENSE, 12_000, "PHP", 0, LocalDate(2026, 11, 1), "a1")
        val rows = table(csv)
        val p = StatementImport.preview(rows, account, StatementImport.guess(rows.first()), StatementImport.DateOrder.YEAR_FIRST, MintData(accounts = listOf(account), transactions = listOf(mine)))
        assertEquals(2, p.possible); assertEquals(1, p.new)
        assertTrue(p.rows.filter { it.state == StatementImport.RowState.POSSIBLE }.none { it.keptByDefault })
    }

    @Test fun twoColumnStatementsAndFlippedCreditCardsReadTheirDirection() {
        val two = table("Date,Details,Withdrawal,Deposit\n2026-11-01,ATM,500.00,\n2026-11-02,Pay,,1000.00\n")
        val p = StatementImport.preview(two, account, StatementImport.guess(two.first()), StatementImport.DateOrder.YEAR_FIRST, MintData())
        assertEquals(listOf(-50_000L, 100_000L), p.rows.map { it.signedMinor })
        val card = table("Date,Description,Amount\n2026-11-01,Shop,300.00\n")
        val q = StatementImport.preview(card, account, StatementImport.guess(card.first()).copy(flip = true), StatementImport.DateOrder.YEAR_FIRST, MintData())
        assertEquals(TxType.EXPENSE, q.rows.single().type)
    }

    @Test fun aCategoryColumnMatchesYourOwnCategoriesByNameAndLeavesTheRestUncategorised() {
        val food = Category("c1", "Food", CategoryKind.EXPENSE); val pay = Category("c2", "Salary", CategoryKind.INCOME)
        val gone = Category("c3", "Old", CategoryKind.EXPENSE, archived = true)
        val rows = table("date,description,amount,category\n2026-11-01,Lunch,-100.00, food \n2026-11-02,Pay,500.00,Salary\n2026-11-03,Bus,-20.00,Food Salary\n2026-11-04,Pay,-5.00,Salary\n2026-11-05,X,-1.00,Old\n")
        val p = StatementImport.preview(rows, account, StatementImport.guess(rows.first()), StatementImport.DateOrder.YEAR_FIRST, MintData(categories = listOf(food, pay, gone)))
        assertEquals(listOf("c1", "c2", null, null, null), p.rows.map { it.categoryId })
        assertEquals(3, p.unmatchedCategories)
        assertEquals(p.rows.map { it.fingerprint }, StatementImport.preview(rows, account, StatementImport.guess(rows.first()).copy(category = null), StatementImport.DateOrder.YEAR_FIRST, MintData()).rows.map { it.fingerprint })
    }

    @Test fun thePromptFollowsTheAccountKindAndListsTheOwnersCategories() {
        val card = account.copy(name = "Visa", type = AccountType.CREDIT_CARD)
        val text = StatementImport.prompt(card, listOf("Food", "Rent"), emptyList())
        assertTrue("date,description,amount,category" in text); assertTrue("Food, Rent" in text); assertTrue("purchase" in text && "NEGATIVE" in text)
        assertTrue("(none yet" in text)
        assertTrue("no other text" !in text, "the chat prompt asks for a check line after the CSV")
        assertTrue("Money that left the account is NEGATIVE" in StatementImport.prompt(account, emptyList(), emptyList()))
    }

    @Test fun aCapitalTInAMonthOrWeekdayIsNotReadAsTheStartOfATime() {
        val o = StatementImport.DateOrder.DAY_FIRST
        assertEquals(LocalDate(2026, 10, 5), StatementImport.parseDate("05-OCT-2026", o))
        assertEquals(LocalDate(2026, 8, 5), StatementImport.parseDate("AUGUST 5, 2026", o))
        assertEquals(LocalDate(2026, 9, 5), StatementImport.parseDate("SEPT 5 2026", o))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("TUE 05 Nov 2026", o))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("2026-11-05T14:30:00", o))
    }

    @Test fun aTwoDigitYearAfterAMonthNameIsThisCentury() {
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("05-Nov-26", StatementImport.DateOrder.DAY_FIRST))
        assertEquals(LocalDate(2026, 11, 5), StatementImport.parseDate("Nov 5, 26", StatementImport.DateOrder.MONTH_FIRST))
    }

    @Test fun aQuoteAfterALeadingSpaceStillOpensAQuotedField() {
        val t = table("Date,Description,Amount\n2026-11-01, \"Coffee, Inc\", -120\n")
        assertEquals(listOf("2026-11-01", "Coffee, Inc", "-120"), t[1])
    }

    @Test fun columnsAreGuessedByWholeWordsAndNeverTwiceForOneColumn() {
        val a = StatementImport.guess(listOf("Transaction Date", "Description", "Amount"))
        assertEquals(0, a.date); assertEquals(1, a.description); assertEquals(2, a.amount)
        val b = StatementImport.guess(listOf("Date", "Details", "Paid out", "Paid in", "Balance"))
        assertEquals(2, b.debit); assertEquals(3, b.credit); assertNull(b.reference)
        val c = StatementImport.guess(listOf("Value Date", "Narrative", "Amount"))
        assertEquals(0, c.date); assertEquals(2, c.amount); assertEquals(1, c.description)
        val d = StatementImport.guess(listOf("Date", "Transaction ID", "Description", "Amount"))
        assertEquals(2, d.description); assertEquals(1, d.reference)
        assertEquals(1, StatementImport.guess(listOf("Date", "Debit/Credit Amount", "Details")).amount)
    }

    @Test fun aTransferYouWroteIsAPossibleMatchOnBothSides() {
        val card = account.copy(id = "c1", name = "Visa", type = AccountType.CREDIT_CARD)
        val bank = account.copy(id = "b1", name = "Bank", type = AccountType.BANK)
        val paid = Transaction("t1", TxType.TRANSFER, 500_000, "PHP", 0, LocalDate(2026, 11, 1), "b1", toAccountId = "c1")
        val data = MintData(accounts = listOf(card, bank), transactions = listOf(paid))
        val rows = table("Date,Description,Amount\n2026-11-01,PAYMENT,5000.00\n")
        assertEquals(StatementImport.RowState.POSSIBLE, StatementImport.preview(rows, card, StatementImport.guess(rows.first()), StatementImport.DateOrder.YEAR_FIRST, data).rows.single().state)
        val out = table("Date,Description,Amount\n2026-11-01,To card,-5000.00\n")
        assertEquals(StatementImport.RowState.POSSIBLE, StatementImport.preview(out, bank, StatementImport.guess(out.first()), StatementImport.DateOrder.YEAR_FIRST, data).rows.single().state)
        val wrongWay = table("Date,Description,Amount\n2026-11-01,Refund,5000.00\n")
        assertEquals(StatementImport.RowState.NEW, StatementImport.preview(wrongWay, bank, StatementImport.guess(wrongWay.first()), StatementImport.DateOrder.YEAR_FIRST, data).rows.single().state)
    }

    @Test fun readsATimeOfDayFromADateCellOrATimeColumn() {
        assertEquals(14 * 3600 + 32 * 60, StatementImport.parseTime("2026-11-05 14:32"))
        assertEquals(14 * 3600 + 32 * 60 + 10, StatementImport.parseTime("2026-11-05T14:32:10"))
        assertEquals(14 * 3600 + 32 * 60 + 10, StatementImport.parseTime("2026-11-05T14:32:10.250+08:00"))
        assertEquals(14 * 3600 + 32 * 60, StatementImport.parseTime("05/11/2026 2:32 PM"))
        assertEquals(30 * 60, StatementImport.parseTime("12:30 am"))
        assertEquals(12 * 3600, StatementImport.parseTime("12:00 PM"))
        assertNull(StatementImport.parseTime("2026-11-05"))
        assertNull(StatementImport.parseTime("25:00"))
        assertNull(StatementImport.parseTime("13:61"))
        assertEquals(1, StatementImport.guess(listOf("Date", "Time", "Description", "Amount")).time, "a Time column beside the Date is found")
        assertNull(StatementImport.guess(listOf("Time", "Description", "Amount")).time, "a lone Time column is the date")
    }
}
