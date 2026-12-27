package com.example.ui.theme

import com.example.ui.model.AppLanguage
import java.util.Locale

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.localizedDigits(language: AppLanguage): String {
    if (language != AppLanguage.PERSIAN) return this
    return buildString(length) {
        for (ch in this@localizedDigits) {
            if (ch in '0'..'9') {
                append(PERSIAN_DIGITS[ch - '0'])
            } else {
                append(ch)
            }
        }
    }
}

fun Int.formatLocalized(language: AppLanguage): String =
    this.toString().localizedDigits(language)

fun Float.formatDecimal(language: AppLanguage, decimals: Int = 1): String {
    val raw = String.format(Locale.US, "%.${decimals}f", this)
    val trimmed = if (decimals == 1 && raw.endsWith(".0")) raw.dropLast(2) else raw
    return if (language == AppLanguage.PERSIAN) {
        trimmed.replace('.', '٫').localizedDigits(language)
    } else {
        trimmed
    }
}

fun formatDuration(totalSeconds: Int, language: AppLanguage): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    val raw = String.format(Locale.US, "%02d:%02d", mins, secs)
    return raw.localizedDigits(language)
}

fun formatBytesMb(bytes: Long, language: AppLanguage): String {
    val mb = bytes / (1024f * 1024f)
    return mb.formatDecimal(language, decimals = if (mb >= 100f) 0 else 1)
}
