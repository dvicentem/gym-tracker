package com.dvicentem.gymtracker.app.ui.editor

/** Highest target weight the editor lets the user type; imported weights are capped to it too. */
internal const val MAX_WEIGHT_KG = 999.9

private const val MAX_WEIGHT_INTEGER_DIGITS = 3

// Reps and sets are constrained to the range [0, 99].
internal fun sanitizeIntegerInput(raw: String): String = raw.filter { it.isDigit() }.take(2)

// Weights are constrained to the range [0, MAX_WEIGHT_KG], with one decimal.
internal fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var dotSeen = false
    var integerDigits = 0
    var decimalsAfterDot = 0
    for (c in raw) {
        when {
            c.isDigit() && !dotSeen && integerDigits < MAX_WEIGHT_INTEGER_DIGITS -> {
                sb.append(c)
                integerDigits++
            }
            c.isDigit() && dotSeen && decimalsAfterDot < 1 -> {
                sb.append(c)
                decimalsAfterDot++
            }
            (c == '.' || c == ',') && !dotSeen -> {
                sb.append('.')
                dotSeen = true
            }
            else -> {}
        }
    }
    return sb.toString()
}
