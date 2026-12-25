package de.geosphere.congregationplaner.congregation.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private const val DEFAULT_MONTHS = 3
private const val MAX_AMOUNT_DIGITS = 3

/**
 * How far in advance the home page shows the slots with a week event (ADR-0037): [amount] days or months from today.
 * Stored as `event_horizon` on the congregation document, e.g. `3M` or `30D`.
 */
data class EventHorizon(val amount: Int = DEFAULT_MONTHS, val unit: Unit = Unit.MONTHS) {
    enum class Unit(val code: Char, val max: Int, val label: String) {
        DAYS('D', MAX_DAYS, "Tage"),
        MONTHS('M', MAX_MONTHS, "Monate"),
    }

    val isValid: Boolean get() = amount in 1..unit.max

    /** The last day that is still shown. */
    fun lastDay(today: LocalDate): LocalDate = when (unit) {
        Unit.DAYS -> today.plus(DatePeriod(days = amount))
        Unit.MONTHS -> today.plus(DatePeriod(months = amount))
    }

    fun encode(): String = "$amount${unit.code}"

    /** The number as text for the input field; a cleared field stays empty. */
    val amountText: String get() = if (amount == 0) "" else amount.toString()

    /** Takes over the input of the number field: digits only, at most three; empty means 0 (invalid). */
    fun withAmountText(text: String): EventHorizon =
        copy(amount = text.filter(Char::isDigit).take(MAX_AMOUNT_DIGITS).toIntOrNull() ?: 0)

    companion object {
        const val MAX_DAYS = 365
        const val MAX_MONTHS = 24

        /** A missing or faulty value yields the default of three months. */
        fun decode(value: String?): EventHorizon {
            val unit = Unit.entries.firstOrNull { it.code == value?.lastOrNull() } ?: return EventHorizon()
            val horizon = EventHorizon(value!!.dropLast(1).toIntOrNull() ?: 0, unit)
            return if (horizon.isValid) horizon else EventHorizon()
        }
    }
}
