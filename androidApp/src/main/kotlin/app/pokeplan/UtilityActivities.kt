package app.pokeplan

import app.pokeplan.ui.UtilityApp

class NotesActivity : MainActivity() {
    override val utility = UtilityApp.NOTES
}

class CalendarActivity : MainActivity() {
    override val utility = UtilityApp.CALENDAR
}

class CalculatorActivity : MainActivity() {
    override val utility = UtilityApp.CALCULATOR
}

class CurrencyActivity : MainActivity() {
    override val utility = UtilityApp.CURRENCY
}
