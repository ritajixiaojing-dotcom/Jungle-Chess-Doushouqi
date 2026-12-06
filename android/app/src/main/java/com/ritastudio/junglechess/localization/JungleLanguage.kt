package com.ritastudio.junglechess.localization

import java.util.Locale

enum class JungleLanguage(val code: String, val displayName: String, val flag: String) {
    ZH_HANS("zh-Hans", "🇨🇳 简体中文", "🇨🇳"),
    ZH_HANT("zh-Hant", "🇭🇰 繁體中文", "🇭🇰"),
    EN("en", "🇺🇸 English", "🇺🇸"),
    JA("ja", "🇯🇵 日本語", "🇯🇵"),
    KO("ko", "🇰🇷 한국어", "🇰🇷"),
    ES("es", "🇪🇸 Español", "🇪🇸"),
    FR("fr", "🇫🇷 Français", "🇫🇷"),
    DE("de", "🇩🇪 Deutsch", "🇩🇪");

    companion object {
        fun fromCode(code: String): JungleLanguage {
            val lower = code.lowercase(Locale.ROOT)
            return entries.find { it.code.equals(code, ignoreCase = true) }
                ?: if (lower.startsWith("zh-hant") || lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-mo") || lower.startsWith("zh_tw") || lower.startsWith("zh_hk")) ZH_HANT
                else if (lower.startsWith("zh")) ZH_HANS
                else if (lower.startsWith("ja")) JA
                else if (lower.startsWith("ko")) KO
                else if (lower.startsWith("es")) ES
                else if (lower.startsWith("fr")) FR
                else if (lower.startsWith("de")) DE
                else EN
        }

        fun detectSystem(): JungleLanguage {
            val locale = Locale.getDefault()
            val tag = locale.toLanguageTag()
            return fromCode(tag)
        }
    }
}
