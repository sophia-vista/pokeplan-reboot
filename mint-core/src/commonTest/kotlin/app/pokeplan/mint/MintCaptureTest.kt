package app.pokeplan.mint

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MintCaptureTest {
    private val day = LocalDate(2026, 11, 25)

    private fun sms(source: CaptureSource, text: String, title: String = "") =
        MintCapture.parse(CaptureText(CaptureChannel.MESSAGE, source, 1_763_000_000_000, day, title, text))

    private fun notification(source: CaptureSource, title: String, text: String) =
        MintCapture.parse(CaptureText(CaptureChannel.NOTIFICATION, source, 1_763_000_000_000, day, title, text))

    private fun ok(c: CaptureCandidate?): CaptureCandidate = assertNotNull(c, "the alert should be read")

    @Test
    fun aGcashPaymentIsAnExpenseAtTheMerchant() {
        val c = ok(sms(CaptureSource.GCASH, "You have paid PHP 250.00 to SM CITY via GCash. Ref No. 1234567890123. If this was not you, call 2882."))
        assertEquals(TxType.EXPENSE, c.type)
        assertEquals(25_000L, c.amountMinor)
        assertEquals("SM CITY", c.payee)
        assertEquals("GCash", c.capturedFromLabel())
        assertEquals(day, c.day)
    }

    @Test
    fun theNewBalanceInTheSameMessageIsNeverTheAmount() {
        val c = ok(sms(CaptureSource.MAYA, "You paid PHP 1,234.56 to JOLLIBEE. Your new balance is PHP 8,765.44."))
        assertEquals(TxType.EXPENSE, c.type)
        assertEquals(123_456L, c.amountMinor)
        assertEquals("JOLLIBEE", c.payee)
    }

    @Test
    fun theSecurityBoilerplateDoesNotHideARealTransaction() {
        val bpi = ok(sms(CaptureSource.BPI, "BPI: Your account ending 1234 was debited PHP 500.00 on 11/25/26. Ref: ABC123. Never share your OTP."))
        assertEquals(TxType.EXPENSE, bpi.type)
        assertEquals(50_000L, bpi.amountMinor)
        assertEquals("1234", bpi.lastDigits)
        val bdo = ok(sms(CaptureSource.BDO, "BDO: You sent PHP250.00 to JUAN DELA CRUZ (09171234567) on 11-25-26 via InstaPay. Ref No. 9876543210. Never share your OTP, PIN or code."))
        assertEquals(25_000L, bdo.amountMinor)
        assertEquals(TxType.EXPENSE, bdo.type)
    }

    @Test
    fun aCreditIsIncomeFromTheSender() {
        val c = ok(sms(CaptureSource.GCASH, "You have received PHP 1,000.00 from JUAN DELA CRUZ. Ref No. 1112223334445."))
        assertEquals(TxType.INCOME, c.type)
        assertEquals(100_000L, c.amountMinor)
        assertEquals("JUAN DELA CRUZ", c.payee)
    }

    @Test
    fun aCreditWithoutANameFallsBackToTheSourcesLabel() {
        val c = ok(sms(CaptureSource.MAYA, "PHP 3,000.00 was credited to your account ending 5678."))
        assertEquals(TxType.INCOME, c.type)
        assertEquals(300_000L, c.amountMinor)
        assertEquals("5678", c.lastDigits)
        assertEquals("Maya", c.capturedFromLabel())
    }

    @Test
    fun aMaskedCardNumberGivesTheAccountItsSuffix() {
        val c = ok(notification(CaptureSource.BPI, "BPI", "Your BPI credit card ****4321 was charged PHP 899.00 at NETFLIX."))
        assertEquals(TxType.EXPENSE, c.type)
        assertEquals(89_900L, c.amountMinor)
        assertEquals("4321", c.lastDigits)
        assertEquals("NETFLIX", c.payee)
    }

    @Test
    fun aMerchantNamedWithMerchantColonIsRead() {
        val c = ok(sms(CaptureSource.UNIONBANK, "UnionBank: PHP 2,000.00 was debited from your account ending 5678. Merchant: LAZADA."))
        assertEquals(200_000L, c.amountMinor)
        assertEquals("LAZADA", c.payee)
        assertEquals("5678", c.lastDigits)
    }

    @Test
    fun pesosInAnyOfTheUsualFormsAreReadExactly() {
        val gotyme = ok(sms(CaptureSource.GOTYME, "Your GoTyme account was charged \u20B1150.00 at STARBUCKS."))
        assertEquals(15_000L, gotyme.amountMinor)
        val cashIn = ok(sms(CaptureSource.GCASH, "Cash in of PHP 200.00 was added to your GCash wallet."))
        assertEquals(TxType.INCOME, cashIn.type)
        assertEquals(20_000L, cashIn.amountMinor)
        val amountAfter = ok(sms(CaptureSource.MAYA, "You were charged 1,234.50 PHP at PUREGOLD."))
        assertEquals(123_450L, amountAfter.amountMinor)
    }

    @Test
    fun aOneTimeCodeIsNeverATransactionEvenWhenAnAmountIsMentioned() {
        assertNull(sms(CaptureSource.GCASH, "Your GCash OTP is 123456. Do not share it with anyone."))
        assertNull(sms(CaptureSource.BPI, "BPI: Your one-time password is 654321 for your payment of PHP 500. Never share this code."))
        assertNull(sms(CaptureSource.MAYA, "Maya verification code: 778899. Do not share your code."))
    }

    @Test
    fun promosAndVouchersAreNotTransactions() {
        assertNull(sms(CaptureSource.MAYA, "Get 20% cashback when you pay with Maya. Promo until Nov 30."))
        assertNull(sms(CaptureSource.GCASH, "Your voucher code is SAVE20. Enjoy PHP 100.00 off your next purchase."))
    }

    @Test
    fun aFailedOrUpcomingChargeIsNotATransaction() {
        assertNull(sms(CaptureSource.MAYA, "Your payment of PHP 500.00 to SM was declined. Please try again."))
        assertNull(sms(CaptureSource.BDO, "Reminder: your BPI credit card bill of PHP 2,500.00 will be debited on Nov 30."))
        assertNull(sms(CaptureSource.UNIONBANK, "A charge of PHP 300.00 was reversed to your account."))
    }

    @Test
    fun aBalanceOrAPointsMessageIsNotATransaction() {
        assertNull(sms(CaptureSource.GCASH, "Your GCash balance is PHP 1,234.56 as of Nov 25."))
        assertNull(sms(CaptureSource.MAYA, "You have 2,500 Maya points. Spend them before Dec 31."))
    }

    @Test
    fun anAmountMINTCannotReadWithConfidenceIsRefused() {
        assertNull(sms(CaptureSource.GCASH, "You have paid your bill. Thank you."))
        assertNull(sms(CaptureSource.BPI, "Your account was debited today. See the app for details."))
        assertNull(sms(CaptureSource.MAYA, ""))
        assertNull(notification(CaptureSource.GCASH, "", ""))
    }

    @Test
    fun aTextThatLooksBothWaysIsRefusedRatherThanGuessed() {
        assertNull(sms(CaptureSource.GCASH, "You sent PHP 100.00 to Ana and received PHP 50.00 from Bea."))
    }

    @Test
    fun aLongReferenceNumberIsNeverMistakenForTheAmount() {
        val c = ok(sms(CaptureSource.BDO, "Ref 1234567890123456. You paid PHP 250.00 to SM CITY."))
        assertEquals(25_000L, c.amountMinor)
    }

    @Test
    fun theSameAlertIsTheSameProposalHoweverItArrives() {
        val text = "You have paid PHP 250.00 to SM CITY. Ref No. 1234567890123."
        val bySms = ok(sms(CaptureSource.GCASH, text))
        val again = ok(sms(CaptureSource.GCASH, text))
        val byNotification = ok(notification(CaptureSource.GCASH, "GCash", text))
        assertEquals(bySms.ref, again.ref)
        assertEquals(bySms.ref, byNotification.ref, "one purchase, one proposal, whichever way it arrived")
        assertEquals(bySms.ref, ok(sms(CaptureSource.GCASH, text.replace("1234567890123", "9999999999999"))).ref, "a new reference number does not make a new purchase")
    }

    @Test
    fun aDifferentAmountOrMerchantIsADifferentProposal() {
        val a = ok(sms(CaptureSource.GCASH, "You have paid PHP 250.00 to SM CITY."))
        val b = ok(sms(CaptureSource.GCASH, "You have paid PHP 260.00 to SM CITY."))
        val c = ok(sms(CaptureSource.GCASH, "You have paid PHP 250.00 to PUREGOLD."))
        assertEquals(3, setOf(a.ref, b.ref, c.ref).size)
    }

    @Test
    fun thePayeeIsShortAndFreeOfTheMessageFurniture() {
        val c = ok(sms(CaptureSource.MAYA, "You paid PHP 500.00 to JOLLIBEE - SM NORTH via Maya on 11/25/26. Ref: 123."))
        assertEquals("JOLLIBEE - SM NORTH", c.payee)
        assertEquals("From Maya", c.note)
    }

    @Test
    fun aLongPayeeIsCappedToWhatARecordHolds() {
        val c = ok(sms(CaptureSource.MAYA, "You paid PHP 5.00 to " + "A".repeat(200) + "."))
        assertEquals(MintRules.NAME_MAX * 2, c.payee.length)
    }

    @Test
    fun theChannelIsKeptButTheRawTextIsNot() {
        val c = ok(notification(CaptureSource.BPI, "BPI", "BPI: You paid PHP 100.00 at 7-ELEVEN."))
        assertEquals(CaptureChannel.NOTIFICATION, c.channel)
        assertEquals("BPI", c.source)
        assertEquals("From BPI", c.note)
        assertEquals(day, c.day)
    }

    @Test
    fun onlyTheBanksOnTheListAreEverLookedAt() {
        assertEquals(CaptureSource.GCASH, CaptureSource.ofPackage("com.globe.gcash.android"))
        assertEquals(CaptureSource.MAYA, CaptureSource.ofPackage("com.paymaya"))
        assertEquals(null, CaptureSource.ofPackage("com.facebook.katana"))
        assertEquals(null, CaptureSource.ofPackage("com.android.mms"))
        assertEquals(null, CaptureSource.ofPackage(""))
        assertEquals(CaptureSource.GCASH, CaptureSource.ofSender("GCASH"))
        assertEquals(CaptureSource.GCASH, CaptureSource.ofSender(" gcash "))
        assertEquals(CaptureSource.GCASH, CaptureSource.ofSender("GLOBE-GCASH"))
        assertEquals(null, CaptureSource.ofSender("09171234567"), "a personal number is never a bank")
        assertEquals(null, CaptureSource.ofSender(""))
        assertEquals(CaptureSource.BPI, CaptureSource.ofSender("BPIEXPRESS"))
    }

    @Test
    fun aMessageLongerThanABankAlertIsNotParsedAtAll() {
        val body = "You paid PHP 250.00 to SM CITY. " + "x".repeat(MintCapture.TEXT_MAX)
        assertNull(sms(CaptureSource.GCASH, body))
    }

    @Test
    fun theAllowedSourcesAreTheElevenOnTheSpecsList() {
        assertEquals(
            listOf("GCash", "Maya", "MariBank", "GoTyme", "UnionBank", "BDO", "BPI", "Metrobank", "LandBank", "CIMB", "SeaBank"),
            CaptureSource.entries.filter { it != CaptureSource.APP }.map { it.label },
        )
        assertEquals(12, CaptureSource.entries.size, "the eleven banks plus APP, the app a player ties to an account")
        assertEquals(null, CaptureSource.ofPackage("anything.at.all"), "APP is never matched by a package of its own")
        assertEquals(null, CaptureSource.ofSender("APP"))
    }
    @Test
    fun theOtherWaysPhilippineBanksSayItAreReadToo() {
        val debit = ok(sms(CaptureSource.BPI, "BPI: A debit transaction of PHP 500.00 was made on your account ending 1234."))
        assertEquals(TxType.EXPENSE, debit.type)
        assertEquals(50_000L, debit.amountMinor)
        val deducted = ok(sms(CaptureSource.BDO, "An amount of PHP 1,200.00 was deducted from your account ending 4321 for your bill."))
        assertEquals(TxType.EXPENSE, deducted.type)
        val spent = ok(sms(CaptureSource.MAYA, "You spent PHP 89.00 at 7-ELEVEN with your Maya card."))
        assertEquals(TxType.EXPENSE, spent.type)
        val credit = ok(sms(CaptureSource.UNIONBANK, "A credit transaction of PHP 4,000.00 was posted to your account ending 8765."))
        assertEquals(TxType.INCOME, credit.type)
        assertEquals(400_000L, credit.amountMinor)
    }

    @Test
    fun aCreditCardPurchaseIsSpendingNotIncome() {
        val c = ok(
            notification(
                CaptureSource.MARIBANK,
                "Successful Credit Card Transaction",
                "A MariCard Credit transaction of PHP 18,000.00 at CLUBHOUSE BGC was completed. If unauthorized, please chat with us live on the app.",
            ),
        )
        assertEquals(TxType.EXPENSE, c.type)
        assertEquals(1_800_000L, c.amountMinor)
        assertEquals("CLUBHOUSE BGC", c.payee)
    }

    @Test
    fun aCashbackThatIsStillComingIsNotATransaction() {
        assertNull(
            notification(
                CaptureSource.MARIBANK,
                "Your card cashback is on it...",
                "Yay! You will receive PHP 180.00 cashback from 1% Credit Card Cashback on your purchase.",
            ),
        )
        val credited = ok(sms(CaptureSource.MARIBANK, "You received PHP 180.00 cashback from MariCard."))
        assertEquals(TxType.INCOME, credited.type)
    }

    @Test
    fun someoneSendingYouMoneyIsIncomeAndYouSendingIsSpending() {
        val incoming = ok(sms(CaptureSource.GCASH, "JUAN DELA CRUZ has sent you PHP 500.00 via GCash. Ref No. 1234567890123."))
        assertEquals(TxType.INCOME, incoming.type)
        val outgoing = ok(sms(CaptureSource.GCASH, "You have sent PHP 500.00 to JUAN DELA CRUZ. Ref No. 1234567890123."))
        assertEquals(TxType.EXPENSE, outgoing.type)
    }

    @Test
    fun theMariBankAppIsTheRebrandedSeaBankPackage() {
        // MariBank PH ships as ph.seabank.seabank on Google Play; its alerts are MariBank's, not the SeaBank list entry's.
        assertEquals(CaptureSource.MARIBANK, CaptureSource.ofPackage("ph.seabank.seabank"))
        assertEquals(CaptureSource.SEABANK, CaptureSource.ofPackage("ph.seabank.app"))
    }

    @Test
    fun aBanksOwnSecondPackageIsStillThatBank() {
        assertEquals(CaptureSource.MARIBANK, CaptureSource.ofPackage("ph.maribank.app.debug"))
        assertEquals(CaptureSource.GCASH, CaptureSource.ofPackage("com.globe.gcash.android.beta"))
        assertEquals(null, CaptureSource.ofPackage("com.globe.telco"), "a namespace the bank shares is never enough")
        assertEquals(null, CaptureSource.ofPackage("com.evil.maribank"))
        assertEquals(null, CaptureSource.ofPackage("com.bdoevil.app"))
    }

    private fun account(id: String, name: String, institution: String = "", appPackage: String = "", status: AccountStatus = AccountStatus.ACTIVE) =
        FinancialAccount(id = id, name = name, type = AccountType.EWALLET, currency = "PHP", openingDay = day, institution = institution, appPackage = appPackage, status = status)

    @Test
    fun aListedBankIsReadOnlyWhenAnAccountIsNamedForIt() {
        val none = CaptureScope.of(listOf(account("a", "Cash")))
        assertEquals(null, none.appOf("ph.seabank.seabank"))
        assertEquals(null, none.sourceOfSender("MARIBANK"))
        val scope = CaptureScope.of(listOf(account("a", "Cash"), account("b", "Everyday", institution = "MariBank")))
        assertEquals(CaptureSource.MARIBANK.name, scope.appOf("ph.seabank.seabank")?.source)
        assertEquals(CaptureSource.MARIBANK, scope.sourceOfSender("MARIBANK"))
        assertEquals(null, scope.appOf("com.globe.gcash.android"), "GCash has no account")
        val closed = CaptureScope.of(listOf(account("b", "MariBank", status = AccountStatus.ARCHIVED)))
        assertEquals(null, closed.appOf("ph.seabank.seabank"), "an archived account reads nothing")
    }

    @Test
    fun anAppTiedToAnAccountIsReadAsThatAccountsApp() {
        val scope = CaptureScope.of(listOf(account("a", "Savings", institution = "Acme Credit Union", appPackage = "ph.acme.mobile")))
        val app = scope.appOf("ph.acme.mobile")
        assertEquals(CaptureSource.APP.name, app?.source)
        assertEquals("Acme Credit Union", app?.label)
        assertEquals(null, scope.appOf("ph.acme.other"))
        val c = ok(
            MintCapture.parse(
                CaptureText(CaptureChannel.NOTIFICATION, CaptureSource.APP, 1_763_000_000_000, day, "Paid", "You paid PHP 250.00 to SM CITY.", app!!.label, app.packageName),
            ),
        )
        assertEquals("Acme Credit Union", c.sourceLabel)
        assertEquals("From Acme Credit Union", c.note)
        assertEquals("ph.acme.mobile", c.packageName)
    }

    @Test
    fun aTiedBankPackageIsReadAsThatBankNotAsAnApp() {
        val scope = CaptureScope.of(listOf(account("a", "Wallet", appPackage = "com.globe.gcash.android")))
        assertEquals(CaptureSource.GCASH.name, scope.appOf("com.globe.gcash.android")?.source)
    }

    private fun CaptureCandidate.capturedFromLabel(): String = CaptureSource.ofName(source)?.label ?: source
}
