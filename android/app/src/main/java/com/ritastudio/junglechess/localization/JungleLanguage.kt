package com.ritastudio.junglechess.localization

import java.util.Locale

enum class JungleLanguageRegion {
    EAST_ASIA,
    SOUTHEAST_ASIA,
    SOUTH_ASIA,
    MIDDLE_EAST_AFRICA,
    EUROPE_AMERICAS;

    val languages: List<JungleLanguage>
        get() = JungleLanguage.entries.filter { it.region == this }
}

enum class JungleLanguage(
    val code: String,
    val displayName: String,
    val flag: String,
    val region: JungleLanguageRegion,
    val isRTL: Boolean = false
) {
    // 东亚 (3)
    ZH_HANS("zh-Hans", "🇨🇳 简体中文", "🇨🇳", JungleLanguageRegion.EAST_ASIA),
    JA("ja", "🇯🇵 日本語", "🇯🇵", JungleLanguageRegion.EAST_ASIA),
    KO("ko", "🇰🇷 한국어", "🇰🇷", JungleLanguageRegion.EAST_ASIA),

    // 东南亚 (5)
    VI("vi", "🇻🇳 Tiếng Việt", "🇻🇳", JungleLanguageRegion.SOUTHEAST_ASIA),
    ID("id", "🇮🇩 Indonesia", "🇮🇩", JungleLanguageRegion.SOUTHEAST_ASIA),
    MS("ms", "🇲🇾 Melayu", "🇲🇾", JungleLanguageRegion.SOUTHEAST_ASIA),
    TH("th", "🇹🇭 ไทย", "🇹🇭", JungleLanguageRegion.SOUTHEAST_ASIA),
    FIL("fil", "🇵🇭 Filipino", "🇵🇭", JungleLanguageRegion.SOUTHEAST_ASIA),

    // 南亚 (6)
    HI("hi", "🇮🇳 हिन्दी", "🇮🇳", JungleLanguageRegion.SOUTH_ASIA),
    BN("bn", "🇧🇩 বাংলা", "🇧🇩", JungleLanguageRegion.SOUTH_ASIA),
    UR("ur", "🇵🇰 اردو", "🇵🇰", JungleLanguageRegion.SOUTH_ASIA, isRTL = true),
    MR("mr", "🇮🇳 मराठी", "🇮🇳", JungleLanguageRegion.SOUTH_ASIA),
    TE("te", "🇮🇳 తెలుగు", "🇮🇳", JungleLanguageRegion.SOUTH_ASIA),
    TA("ta", "🇮🇳 தமிழ்", "🇮🇳", JungleLanguageRegion.SOUTH_ASIA),

    // 中东与非洲 (4)
    AR("ar", "🇸🇦 العربية", "🇸🇦", JungleLanguageRegion.MIDDLE_EAST_AFRICA, isRTL = true),
    FA("fa", "🇮🇷 فارسی", "🇮🇷", JungleLanguageRegion.MIDDLE_EAST_AFRICA, isRTL = true),
    PCM("pcm", "🇳🇬 Naijá", "🇳🇬", JungleLanguageRegion.MIDDLE_EAST_AFRICA),
    HA("ha", "🇳🇬 Hausa", "🇳🇬", JungleLanguageRegion.MIDDLE_EAST_AFRICA),

    // 欧美与拉美 (11)
    EN("en", "🇺🇸 English", "🇺🇸", JungleLanguageRegion.EUROPE_AMERICAS),
    ES("es", "🇪🇸 Español", "🇪🇸", JungleLanguageRegion.EUROPE_AMERICAS),
    PT("pt", "🇧🇷 Português", "🇧🇷", JungleLanguageRegion.EUROPE_AMERICAS),
    FR("fr", "🇫🇷 Français", "🇫🇷", JungleLanguageRegion.EUROPE_AMERICAS),
    DE("de", "🇩🇪 Deutsch", "🇩🇪", JungleLanguageRegion.EUROPE_AMERICAS),
    IT("it", "🇮🇹 Italiano", "🇮🇹", JungleLanguageRegion.EUROPE_AMERICAS),
    NL("nl", "🇳🇱 Nederlands", "🇳🇱", JungleLanguageRegion.EUROPE_AMERICAS),
    PL("pl", "🇵🇱 Polski", "🇵🇱", JungleLanguageRegion.EUROPE_AMERICAS),
    RU("ru", "🇷🇺 Русский", "🇷🇺", JungleLanguageRegion.EUROPE_AMERICAS),
    UK("uk", "🇺🇦 Українська", "🇺🇦", JungleLanguageRegion.EUROPE_AMERICAS),
    TR("tr", "🇹🇷 Türkçe", "🇹🇷", JungleLanguageRegion.EUROPE_AMERICAS);

    companion object {
        fun fromCodeOrNull(code: String): JungleLanguage? {
            val lower = code.trim().replace('_', '-').lowercase(Locale.ROOT)
            if (lower.isEmpty()) return null
            entries.find { it.code.lowercase(Locale.ROOT) == lower }?.let { return it }
            val primary = lower.substringBefore('-')
            return when (primary) {
                "zh" -> ZH_HANS
                "ja" -> JA
                "ko" -> KO
                "vi" -> VI
                "id", "in" -> ID
                "ms" -> MS
                "th" -> TH
                "fil", "tl" -> FIL
                "hi" -> HI
                "bn" -> BN
                "ur" -> UR
                "mr" -> MR
                "te" -> TE
                "ta" -> TA
                "ar", "arz" -> AR
                "fa", "prs" -> FA
                "pcm" -> PCM
                "ha" -> HA
                "en" -> EN
                "es" -> ES
                "pt" -> PT
                "fr" -> FR
                "de" -> DE
                "it" -> IT
                "nl" -> NL
                "pl" -> PL
                "ru" -> RU
                "uk" -> UK
                "tr" -> TR
                else -> null
            }
        }

        fun fromCode(code: String): JungleLanguage = fromCodeOrNull(code) ?: EN

        fun detectSystem(): JungleLanguage {
            try {
                val list = android.os.LocaleList.getDefault()
                for (i in 0 until list.size()) {
                    fromCodeOrNull(list[i].toLanguageTag())?.let { return it }
                }
            } catch (_: Throwable) {
                // Fallback for pure JVM unit tests without android.os.LocaleList
            }
            return fromCode(Locale.getDefault().toLanguageTag())
        }
    }
}
