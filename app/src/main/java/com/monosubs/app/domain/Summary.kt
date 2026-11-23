package com.monosubs.app.domain

/** Lo que cuenta de una suscripción activa para los totales. */
data class SummaryItem(val amount: Amount, val cycle: Cycle, val categoryId: Long?)

data class CategoryTotal(val categoryId: Long?, val monthlyCents: Long)

/**
 * Totales en la moneda principal. [missingCurrencies] son las monedas sin cotización: sus suscripciones
 * no entran en la suma y la pantalla avisa en vez de mostrar un total que parezca completo.
 */
data class MonthlySummary(
    val monthlyCents: Long,
    val yearlyCents: Long,
    val byCategory: List<CategoryTotal>,
    val missingCurrencies: Set<String>,
)

fun summarize(items: List<SummaryItem>, rates: Rates): MonthlySummary {
    val missing = linkedSetOf<String>()
    val byCategory = LinkedHashMap<Long?, Long>()
    for (item in items) {
        // Primero el equivalente mensual en la moneda de la suscripción y recién después se convierte.
        val monthly = monthlyEquivalent(item.amount.cents, item.cycle)
        val converted = rates.convert(Amount(monthly, item.amount.currency))
        if (converted == null) missing += item.amount.currency
        else byCategory.merge(item.categoryId, converted, Long::plus)
    }
    val monthly = byCategory.values.sum()
    return MonthlySummary(
        monthlyCents = monthly,
        yearlyCents = monthly * 12,
        byCategory = byCategory.map { (id, cents) -> CategoryTotal(id, cents) }.sortedByDescending { it.monthlyCents },
        missingCurrencies = missing,
    )
}
