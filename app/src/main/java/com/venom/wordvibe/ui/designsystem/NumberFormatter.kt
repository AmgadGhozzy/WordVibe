package com.venom.wordvibe.ui.designsystem

/**
 * Single source of on-screen numerals (D4): every displayed digit flows through
 * here so mixed ٤/9 can never render. Non-digit characters pass through unchanged,
 * so English lemmas, IPA, and Latin script are untouched.
 */
object NumberFormatter {
    private val westernToArabic = ('0'..'9').zip('٠'..'٩').toMap()

    fun toArabicDigits(input: String): String =
        buildString(input.length) {
            input.forEach { c -> append(westernToArabic[c] ?: c) }
        }

    fun formatInt(value: Int): String = toArabicDigits(value.toString())

    fun formatFraction(numerator: Int, denominator: Int): String =
        "${formatInt(numerator)}/${formatInt(denominator)}"

    fun formatPercent(percent: Int): String = "${formatInt(percent)}٪"
}
