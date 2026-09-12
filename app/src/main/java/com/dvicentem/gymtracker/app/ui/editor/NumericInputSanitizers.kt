package com.dvicentem.gymtracker.app.ui.editor

// Numeric fields are constrained to the range [0, 99].
internal fun sanitizeIntegerInput(raw: String): String = raw.filter { it.isDigit() }.take(2)

internal fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var dotSeen = false
    var integerDigits = 0
    var decimalsAfterDot = 0
    for (c in raw) {
        when {
            c.isDigit() && !dotSeen && integerDigits < 2 -> {
                sb.append(c)
                integerDigits++
            }
            c.isDigit() && dotSeen && decimalsAfterDot < 1 -> {
                val integerPart = sb.toString().substringBefore('.').ifEmpty { "0" }.toInt()
                if (integerPart < 99) {
                    sb.append(c)
                    decimalsAfterDot++
                }
            }
            (c == '.' || c == ',') && !dotSeen && sb.toString().ifEmpty { "0" }.toInt() < 99 -> {
                sb.append('.')
                dotSeen = true
            }
            else -> {}
        }
    }
    return sb.toString()
}
