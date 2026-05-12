package com.kishore.otpguard

object OTPDetector {
    private val patterns = listOf(
        Regex("""OTP[\s:is]*(\d{4,8})""", RegexOption.IGNORE_CASE),
        Regex("""code[\s:is]*(\d{4,8})""", RegexOption.IGNORE_CASE),
        Regex("""passcode[\s:is]*(\d{4,8})""", RegexOption.IGNORE_CASE),
        Regex("""verification[\s:is]*(\d{4,8})""", RegexOption.IGNORE_CASE),
        Regex("""\b(\d{6})\b""")
    )

    fun isOTP(text: String) = patterns.any { it.containsMatchIn(text) }

    fun extract(text: String): String? =
        patterns.firstNotNullOfOrNull {
            it.find(text)?.groupValues?.getOrNull(1)?.ifEmpty { null }
        }
}