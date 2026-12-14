package com.ritastudio.junglechess.localization

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ritastudio.junglechess.model.*

class JungleLanguageManager(initialLanguage: JungleLanguage = JungleLanguage.detectSystem()) {
    private var prefs: SharedPreferences? = null

    var isFollowingSystem by mutableStateOf(true)
    var currentLanguage by mutableStateOf(initialLanguage)

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val manualOverride = sp.getBoolean(KEY_MANUAL_OVERRIDE, false)
        val savedCode = sp.getString(KEY_SELECTED_LANG, null)
        if (manualOverride && savedCode != null) {
            isFollowingSystem = false
            currentLanguage = JungleLanguage.fromCode(savedCode)
        } else {
            isFollowingSystem = true
            currentLanguage = JungleLanguage.detectSystem()
        }
    }

    fun refreshSystemLocaleIfFollowing() {
        if (isFollowingSystem) {
            currentLanguage = JungleLanguage.detectSystem()
        }
    }

    fun setLanguage(lang: JungleLanguage) {
        isFollowingSystem = false
        currentLanguage = lang
        prefs?.edit()
            ?.putBoolean(KEY_MANUAL_OVERRIDE, true)
            ?.putString(KEY_SELECTED_LANG, lang.code)
            ?.apply()
    }

    fun setFollowSystem() {
        isFollowingSystem = true
        currentLanguage = JungleLanguage.detectSystem()
        prefs?.edit()
            ?.putBoolean(KEY_MANUAL_OVERRIDE, false)
            ?.remove(KEY_SELECTED_LANG)
            ?.apply()
    }

    companion object {
        private const val PREFS_NAME = "jungle_chess_prefs"
        private const val KEY_MANUAL_OVERRIDE = "app_user_has_manual_language_override_v1"
        private const val KEY_SELECTED_LANG = "app_selected_jungle_language_v1"
        val shared = JungleLanguageManager()
    }
// MARK: - Localized Accessors

    private fun extra(key: String, vararg args: String, fallback: String): String {
        val template = JungleExtraTranslations.lookup(currentLanguage, key) ?: return fallback
        return if (args.isEmpty()) template else JungleExtraTranslations.format(template, *args)
    }

    fun regionTitle(region: JungleLanguageRegion): String = when (region) {
        JungleLanguageRegion.EAST_ASIA -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "东亚"
            JungleLanguage.EN -> "East Asia"
            JungleLanguage.JA -> "東アジア"
            JungleLanguage.KO -> "동아시아"
            JungleLanguage.ES -> "Asia Oriental"
            JungleLanguage.FR -> "Asie de l'Est"
            JungleLanguage.DE -> "Ostasien"
            else -> extra("region_east_asia", fallback = "East Asia")
        }
        JungleLanguageRegion.SOUTHEAST_ASIA -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "东南亚"
            JungleLanguage.EN -> "Southeast Asia"
            JungleLanguage.JA -> "東南アジア"
            JungleLanguage.KO -> "동남아시아"
            JungleLanguage.ES -> "Sudeste Asiático"
            JungleLanguage.FR -> "Asie du Sud-Est"
            JungleLanguage.DE -> "Südostasien"
            else -> extra("region_southeast_asia", fallback = "Southeast Asia")
        }
        JungleLanguageRegion.SOUTH_ASIA -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "南亚"
            JungleLanguage.EN -> "South Asia"
            JungleLanguage.JA -> "南アジア"
            JungleLanguage.KO -> "남아시아"
            JungleLanguage.ES -> "Asia del Sur"
            JungleLanguage.FR -> "Asie du Sud"
            JungleLanguage.DE -> "Südasien"
            else -> extra("region_south_asia", fallback = "South Asia")
        }
        JungleLanguageRegion.MIDDLE_EAST_AFRICA -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "中东与非洲"
            JungleLanguage.EN -> "Middle East & Africa"
            JungleLanguage.JA -> "中東・アフリカ"
            JungleLanguage.KO -> "중동 및 아프리카"
            JungleLanguage.ES -> "Oriente Medio y África"
            JungleLanguage.FR -> "Moyen-Orient et Afrique"
            JungleLanguage.DE -> "Naher Osten & Afrika"
            else -> extra("region_middle_east_africa", fallback = "Middle East & Africa")
        }
        JungleLanguageRegion.EUROPE_AMERICAS -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "欧美与拉美"
            JungleLanguage.EN -> "Europe & Americas"
            JungleLanguage.JA -> "欧米・ラテンアメリカ"
            JungleLanguage.KO -> "유럽 및 아메리카"
            JungleLanguage.ES -> "Europa y Américas"
            JungleLanguage.FR -> "Europe et Amériques"
            JungleLanguage.DE -> "Europa & Amerika"
            else -> extra("region_europe_americas", fallback = "Europe & Americas")
        }
    }
    
    val appTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "快乐斗兽棋 · Jungle Chess"
        JungleLanguage.EN -> "Jungle Chess"
        JungleLanguage.JA -> "楽しい闘獣棋 (Jungle Chess)"
        JungleLanguage.KO -> "행복한 투수기 (Jungle Chess)"
        JungleLanguage.ES -> "Ajedrez de la Selva (Jungle Chess)"
        JungleLanguage.FR -> "Jeu des Animaux (Jungle Chess)"
        JungleLanguage.DE -> "Dschungelschach (Jungle Chess)"
                else -> extra("k001", fallback = "Jungle Chess")
}
    }
    
    val systemDefaultText: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌐 跟随系统 (默认)"
        JungleLanguage.EN -> "🌐 System Default"
        JungleLanguage.JA -> "🌐 システム設定 (デフォルト)"
        JungleLanguage.KO -> "🌐 시스템 기본값"
        JungleLanguage.ES -> "🌐 Idioma del Sistema"
        JungleLanguage.FR -> "🌐 Par défaut du système"
        JungleLanguage.DE -> "🌐 Systemeinstellung"
                else -> extra("k002", fallback = "🌐 System Default")
}
    }
    
    fun playerName(player: PlayerColor): String {
        return when (player ) {
        PlayerColor.RED ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "红方"
            JungleLanguage.EN -> "Red"
            JungleLanguage.JA -> "赤方"
            JungleLanguage.KO -> "홍군"
            JungleLanguage.ES -> "Rojo"
            JungleLanguage.FR -> "Rouge"
            JungleLanguage.DE -> "Rot"
                        else -> extra("k003", fallback = "Red")
}
        PlayerColor.BLUE ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "蓝方"
            JungleLanguage.EN -> "Blue"
            JungleLanguage.JA -> "青方"
            JungleLanguage.KO -> "청군"
            JungleLanguage.ES -> "Azul"
            JungleLanguage.FR -> "Bleu"
            JungleLanguage.DE -> "Blau"
                        else -> extra("k004", fallback = "Blue")
}
        }
    }
    
    fun animalName(type: AnimalType): String {
        return when (type) {
        AnimalType.RAT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "鼠"
            JungleLanguage.EN -> "Rat"
            JungleLanguage.JA -> "ネズミ"
            JungleLanguage.KO -> "쥐"
            JungleLanguage.ES -> "Rata"
            JungleLanguage.FR -> "Rat"
            JungleLanguage.DE -> "Ratte"
                        else -> extra("k005", fallback = "Rat")
}
        AnimalType.CAT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "猫"
            JungleLanguage.EN -> "Cat"
            JungleLanguage.JA -> "ネコ"
            JungleLanguage.KO -> "고양이"
            JungleLanguage.ES -> "Gato"
            JungleLanguage.FR -> "Chat"
            JungleLanguage.DE -> "Katze"
                        else -> extra("k006", fallback = "Cat")
}
        AnimalType.DOG ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "狗"
            JungleLanguage.EN -> "Dog"
            JungleLanguage.JA -> "イヌ"
            JungleLanguage.KO -> "개"
            JungleLanguage.ES -> "Perro"
            JungleLanguage.FR -> "Chien"
            JungleLanguage.DE -> "Hund"
                        else -> extra("k007", fallback = "Dog")
}
        AnimalType.WOLF ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "狼"
            JungleLanguage.EN -> "Wolf"
            JungleLanguage.JA -> "オオカミ"
            JungleLanguage.KO -> "늑대"
            JungleLanguage.ES -> "Lobo"
            JungleLanguage.FR -> "Loup"
            JungleLanguage.DE -> "Wolf"
                        else -> extra("k008", fallback = "Wolf")
}
        AnimalType.LEOPARD ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "豹"
            JungleLanguage.EN -> "Leopard"
            JungleLanguage.JA -> "ヒョウ"
            JungleLanguage.KO -> "표범"
            JungleLanguage.ES -> "Leopardo"
            JungleLanguage.FR -> "Léopard"
            JungleLanguage.DE -> "Leopard"
                        else -> extra("k009", fallback = "Leopard")
}
        AnimalType.TIGER ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "虎"
            JungleLanguage.EN -> "Tiger"
            JungleLanguage.JA -> "トラ"
            JungleLanguage.KO -> "호랑이"
            JungleLanguage.ES -> "Tigre"
            JungleLanguage.FR -> "Tigre"
            JungleLanguage.DE -> "Tiger"
                        else -> extra("k010", fallback = "Tiger")
}
        AnimalType.LION ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "狮"
            JungleLanguage.EN -> "Lion"
            JungleLanguage.JA -> "ライオン"
            JungleLanguage.KO -> "사자"
            JungleLanguage.ES -> "León"
            JungleLanguage.FR -> "Lion"
            JungleLanguage.DE -> "Löwe"
                        else -> extra("k011", fallback = "Lion")
}
        AnimalType.ELEPHANT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "象"
            JungleLanguage.EN -> "Elephant"
            JungleLanguage.JA -> "象"
            JungleLanguage.KO -> "코끼리"
            JungleLanguage.ES -> "Elefante"
            JungleLanguage.FR -> "Éléphant"
            JungleLanguage.DE -> "Elefant"
                        else -> extra("k012", fallback = "Elephant")
}
        }
    }

    fun animalFullName(type: AnimalType): String {
        return when (type) {
        AnimalType.RAT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "老鼠"
            JungleLanguage.EN -> "Rat"
            JungleLanguage.JA -> "ネズミ"
            JungleLanguage.KO -> "쥐"
            JungleLanguage.ES -> "Rata"
            JungleLanguage.FR -> "Rat"
            JungleLanguage.DE -> "Ratte"
                        else -> extra("k005", fallback = "Rat")
}
        AnimalType.CAT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "花猫"
            JungleLanguage.EN -> "Cat"
            JungleLanguage.JA -> "ネコ"
            JungleLanguage.KO -> "고양이"
            JungleLanguage.ES -> "Gato"
            JungleLanguage.FR -> "Chat"
            JungleLanguage.DE -> "Katze"
                        else -> extra("k006", fallback = "Cat")
}
        AnimalType.DOG ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "猎狗"
            JungleLanguage.EN -> "Dog"
            JungleLanguage.JA -> "イヌ"
            JungleLanguage.KO -> "개"
            JungleLanguage.ES -> "Perro"
            JungleLanguage.FR -> "Chien"
            JungleLanguage.DE -> "Hund"
                        else -> extra("k007", fallback = "Dog")
}
        AnimalType.WOLF ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "野狼"
            JungleLanguage.EN -> "Wolf"
            JungleLanguage.JA -> "オオカミ"
            JungleLanguage.KO -> "늑대"
            JungleLanguage.ES -> "Lobo"
            JungleLanguage.FR -> "Loup"
            JungleLanguage.DE -> "Wolf"
                        else -> extra("k008", fallback = "Wolf")
}
        AnimalType.LEOPARD ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "金钱豹"
            JungleLanguage.EN -> "Leopard"
            JungleLanguage.JA -> "ヒョウ"
            JungleLanguage.KO -> "표범"
            JungleLanguage.ES -> "Leopardo"
            JungleLanguage.FR -> "Léopard"
            JungleLanguage.DE -> "Leopard"
                        else -> extra("k009", fallback = "Leopard")
}
        AnimalType.TIGER ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "老虎"
            JungleLanguage.EN -> "Tiger"
            JungleLanguage.JA -> "トラ"
            JungleLanguage.KO -> "호랑이"
            JungleLanguage.ES -> "Tigre"
            JungleLanguage.FR -> "Tigre"
            JungleLanguage.DE -> "Tiger"
                        else -> extra("k010", fallback = "Tiger")
}
        AnimalType.LION ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "狮子"
            JungleLanguage.EN -> "Lion"
            JungleLanguage.JA -> "ライオン"
            JungleLanguage.KO -> "사자"
            JungleLanguage.ES -> "León"
            JungleLanguage.FR -> "Lion"
            JungleLanguage.DE -> "Löwe"
                        else -> extra("k011", fallback = "Lion")
}
        AnimalType.ELEPHANT ->
            when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "大象"
            JungleLanguage.EN -> "Elephant"
            JungleLanguage.JA -> "象"
            JungleLanguage.KO -> "코끼리"
            JungleLanguage.ES -> "Elefante"
            JungleLanguage.FR -> "Éléphant"
            JungleLanguage.DE -> "Elefant"
                        else -> extra("k012", fallback = "Elephant")
}
        }
    }

    fun animalPieceName(type: AnimalType): String {
        return when (type) {
            AnimalType.RAT -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "鼠"
                JungleLanguage.EN -> "Rat"
                JungleLanguage.JA -> "鼠"
                JungleLanguage.KO -> "쥐"
                JungleLanguage.ES -> "Rata"
                JungleLanguage.FR -> "Rat"
                JungleLanguage.DE -> "Ratte"
                            else -> extra("k005", fallback = "Rat")
}
            AnimalType.CAT -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "猫"
                JungleLanguage.EN -> "Cat"
                JungleLanguage.JA -> "猫"
                JungleLanguage.KO -> "고양이"
                JungleLanguage.ES -> "Gato"
                JungleLanguage.FR -> "Chat"
                JungleLanguage.DE -> "Katze"
                            else -> extra("k006", fallback = "Cat")
}
            AnimalType.DOG -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "狗"
                JungleLanguage.EN -> "Dog"
                JungleLanguage.JA -> "犬"
                JungleLanguage.KO -> "개"
                JungleLanguage.ES -> "Perro"
                JungleLanguage.FR -> "Chien"
                JungleLanguage.DE -> "Hund"
                            else -> extra("k007", fallback = "Dog")
}
            AnimalType.WOLF -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "狼"
                JungleLanguage.EN -> "Wolf"
                JungleLanguage.JA -> "狼"
                JungleLanguage.KO -> "늑대"
                JungleLanguage.ES -> "Lobo"
                JungleLanguage.FR -> "Loup"
                JungleLanguage.DE -> "Wolf"
                            else -> extra("k008", fallback = "Wolf")
}
            AnimalType.LEOPARD -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "豹"
                JungleLanguage.EN -> "Leopard"
                JungleLanguage.JA -> "豹"
                JungleLanguage.KO -> "표범"
                JungleLanguage.ES -> "Leopardo"
                JungleLanguage.FR -> "Léopard"
                JungleLanguage.DE -> "Leopard"
                            else -> extra("k009", fallback = "Leopard")
}
            AnimalType.TIGER -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "虎"
                JungleLanguage.EN -> "Tiger"
                JungleLanguage.JA -> "虎"
                JungleLanguage.KO -> "호랑이"
                JungleLanguage.ES -> "Tigre"
                JungleLanguage.FR -> "Tigre"
                JungleLanguage.DE -> "Tiger"
                            else -> extra("k010", fallback = "Tiger")
}
            AnimalType.LION -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "狮"
                JungleLanguage.EN -> "Lion"
                JungleLanguage.JA -> "獅"
                JungleLanguage.KO -> "사자"
                JungleLanguage.ES -> "León"
                JungleLanguage.FR -> "Lion"
                JungleLanguage.DE -> "Löwe"
                            else -> extra("k011", fallback = "Lion")
}
            AnimalType.ELEPHANT -> when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "象"
                JungleLanguage.EN -> "Elephant"
                JungleLanguage.JA -> "象"
                JungleLanguage.KO -> "코끼리"
                JungleLanguage.ES -> "Elefante"
                JungleLanguage.FR -> "Éléphant"
                JungleLanguage.DE -> "Elefant"
                            else -> extra("k012", fallback = "Elephant")
}
        }
    }

    fun animalSingleCharName(type: AnimalType): String {
        return animalPieceName(type)
    }

    fun formatAnimalTitle(type: AnimalType, isFull: Boolean = false): String {
        val name = if (isFull) animalFullName(type) else animalName(type)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "【$name】"
            else -> "[$name]"
        }
    }
    
    fun animalEatRule(type: AnimalType): String {
        return when (type ) {
        AnimalType.ELEPHANT ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃象及以下(🐘🦁🐯🐆🐺🐶🐱，除鼠外)；同级可互吃"
            JungleLanguage.EN -> "Captures Elephant & below (except Rat); captures equal rank"
            JungleLanguage.JA -> "象以下を捕獲可能(ネズミ以外)；同格は互いに捕獲可"
            JungleLanguage.KO -> "코끼리 이하 포획(쥐 제외)；동급 상호 포획 가능"
            JungleLanguage.ES -> "Come Elefante e inferiores (excepto Rata); come mismo rango"
            JungleLanguage.FR -> "Capture Éléphant et inférieurs (sauf Rat); même rang"
            JungleLanguage.DE -> "Schlägt Elefant und schwächer (außer Ratte); gleicher Rang"
                        else -> extra("k013", fallback = "Captures Elephant & below (except Rat); captures equal rank")
}
        AnimalType.LION ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃狮及以下(🦁🐯🐆🐺🐶🐱🐭)；可飞跃小河；同级可互吃"
            JungleLanguage.EN -> "Captures Lion & below; jumps across river; captures equal rank"
            JungleLanguage.JA -> "獅子以下を捕獲；川を飛び越え可能；同格捕獲可"
            JungleLanguage.KO -> "사자 이하 포획；강을 뛰어넘음；동급 포획 가능"
            JungleLanguage.ES -> "Come León e inferiores; salta el río; come mismo rango"
            JungleLanguage.FR -> "Capture Lion et inférieurs; saute la rivière; même rang"
            JungleLanguage.DE -> "Schlägt Löwe und schwächer; springt über Fluss; gleicher Rang"
                        else -> extra("k014", fallback = "Captures Lion & below; jumps across river; captures equal rank")
}
        AnimalType.TIGER ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃虎及以下(🐯🐆🐺🐶🐱🐭)；可飞跃小河；同级可互吃"
            JungleLanguage.EN -> "Captures Tiger & below; jumps across river; captures equal rank"
            JungleLanguage.JA -> "虎以下を捕獲；川を飛び越え可能；同格捕獲可"
            JungleLanguage.KO -> "호랑이 이하 포획；강을 뛰어넘음；동급 포획 가능"
            JungleLanguage.ES -> "Come Tigre e inferiores; salta el río; come mismo rango"
            JungleLanguage.FR -> "Capture Tigre et inférieurs; saute la rivière; même rang"
            JungleLanguage.DE -> "Schlägt Tiger und schwächer; springt über Fluss; gleicher Rang"
                        else -> extra("k015", fallback = "Captures Tiger & below; jumps across river; captures equal rank")
}
        AnimalType.LEOPARD ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃豹及以下(🐆🐺🐶🐱🐭)；同级可互吃(先手必胜)"
            JungleLanguage.EN -> "Captures Leopard & below; captures equal rank"
            JungleLanguage.JA -> "豹以下を捕獲；同格は先手必勝"
            JungleLanguage.KO -> "표범 이하 포획；동급 선공 유리"
            JungleLanguage.ES -> "Come Leopardo e inferiores; come mismo rango"
            JungleLanguage.FR -> "Capture Léopard et inférieurs; même rang"
            JungleLanguage.DE -> "Schlägt Leopard und schwächer; gleicher Rang"
                        else -> extra("k016", fallback = "Captures Leopard & below; captures equal rank")
}
        AnimalType.WOLF ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃狼及以下(🐺🐶🐱🐭)；同级可互吃(先手必胜)"
            JungleLanguage.EN -> "Captures Wolf & below; captures equal rank"
            JungleLanguage.JA -> "狼以下を捕獲；同格は先手必勝"
            JungleLanguage.KO -> "늑대 이하 포획；동급 선공 유리"
            JungleLanguage.ES -> "Come Lobo e inferiores; come mismo rango"
            JungleLanguage.FR -> "Capture Loup et inférieurs; même rang"
            JungleLanguage.DE -> "Schlägt Wolf und schwächer; gleicher Rang"
                        else -> extra("k017", fallback = "Captures Wolf & below; captures equal rank")
}
        AnimalType.DOG ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃狗及以下(🐶🐱🐭)；同级可互吃(先手必胜)"
            JungleLanguage.EN -> "Captures Dog & below; captures equal rank"
            JungleLanguage.JA -> "犬以下を捕獲；同格は先手必勝"
            JungleLanguage.KO -> "개 이하 포획；동급 선공 유리"
            JungleLanguage.ES -> "Come Perro e inferiores; come mismo rango"
            JungleLanguage.FR -> "Capture Chien et inférieurs; même rang"
            JungleLanguage.DE -> "Schlägt Hund und schwächer; gleicher Rang"
                        else -> extra("k018", fallback = "Captures Dog & below; captures equal rank")
}
        AnimalType.CAT ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "能吃猫及以下(🐱🐭)；同级可互吃(先手必胜)"
            JungleLanguage.EN -> "Captures Cat & Rat; captures equal rank"
            JungleLanguage.JA -> "猫と鼠を捕獲；同格は先手必勝"
            JungleLanguage.KO -> "고양이와 쥐 포획；동급 선공 유리"
            JungleLanguage.ES -> "Come Gato y Rata; come mismo rango"
            JungleLanguage.FR -> "Capture Chat et Rat; même rang"
            JungleLanguage.DE -> "Schlägt Katze und Ratte; gleicher Rang"
                        else -> extra("k019", fallback = "Captures Cat & Rat; captures equal rank")
}
        AnimalType.RAT ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "⭐克制大象(🐘)！能吃同级鼠；唯一能下水游泳"
            JungleLanguage.EN -> "⭐ Beats Elephant (🐘)! Can swim in river"
            JungleLanguage.JA -> "⭐ 象(🐘)に勝てる！唯一川を泳げる特権"
            JungleLanguage.KO -> "⭐ 코끼리(🐘)를 이김! 유일하게 강을 헤엄침"
            JungleLanguage.ES -> "⭐ ¡Vence al Elefante (🐘)! El único que nada"
            JungleLanguage.FR -> "⭐ Bat l'Éléphant (🐘) ! Le seul qui nage"
            JungleLanguage.DE -> "⭐ Besiegt Elefant (🐘)! Einziges Schwimmtier"
                        else -> extra("k020", fallback = "⭐ Beats Elephant (🐘)! Can swim in river")
}
        }
    }
    
    fun difficultyName(diff: AIDifficulty): String {
        return when (diff ) {
        AIDifficulty.EASY ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🌱 轻松入门"
            JungleLanguage.EN -> "🌱 Casual"
            JungleLanguage.JA -> "🌱 初級"
            JungleLanguage.KO -> "🌱 초급"
            JungleLanguage.ES -> "🌱 Fácil"
            JungleLanguage.FR -> "🌱 Facile"
            JungleLanguage.DE -> "🌱 Leicht"
                        else -> extra("k021", fallback = "🌱 Casual")
}
        AIDifficulty.MEDIUM ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🌿 棋艺进阶"
            JungleLanguage.EN -> "🌿 Balanced"
            JungleLanguage.JA -> "🌿 中級"
            JungleLanguage.KO -> "🌿 중급"
            JungleLanguage.ES -> "🌿 Medio"
            JungleLanguage.FR -> "🌿 Moyen"
            JungleLanguage.DE -> "🌿 Normal"
                        else -> extra("k022", fallback = "🌿 Balanced")
}
        AIDifficulty.HARD ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "👑 智谋大师"
            JungleLanguage.EN -> "👑 Master"
            JungleLanguage.JA -> "👑 上級"
            JungleLanguage.KO -> "👑 상급"
            JungleLanguage.ES -> "👑 Difícil"
            JungleLanguage.FR -> "👑 Difficile"
            JungleLanguage.DE -> "👑 Schwer"
                        else -> extra("k023", fallback = "👑 Master")
}
        }
    }
    
    fun modeName(isVsAI: Boolean): String {
        return if (isVsAI) {
            when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "👤 人机对决"
                JungleLanguage.EN -> "👤 vs AI"
                JungleLanguage.JA -> "👤 AI対戦"
                JungleLanguage.KO -> "👤 AI 대전"
                JungleLanguage.ES -> "👤 vs IA"
                JungleLanguage.FR -> "👤 vs IA"
                JungleLanguage.DE -> "👤 Gegen KI"
                            else -> extra("k024", fallback = "👤 vs AI")
}
        } else {
            when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "👥 双人同屏"
                JungleLanguage.EN -> "👥 2 Players"
                JungleLanguage.JA -> "👥 二人対戦"
                JungleLanguage.KO -> "👥 2인 대전"
                JungleLanguage.ES -> "👥 2 Jugadores"
                JungleLanguage.FR -> "👥 2 Joueurs"
                JungleLanguage.DE -> "👥 2 Spieler"
                            else -> extra("k025", fallback = "👥 2 Players")
}
        }
    }
    
    val moveForMeBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🚀 帮我走这步\n(破局)"
        JungleLanguage.EN -> "🚀 Smart Move\n(Hint)"
        JungleLanguage.JA -> "🚀 AIアシスト\n(推薦手)"
        JungleLanguage.KO -> "🚀 추천 수\n(힌트)"
        JungleLanguage.ES -> "🚀 Sugerencia\n(Movimiento)"
        JungleLanguage.FR -> "🚀 Coup Clé\n(Conseil)"
        JungleLanguage.DE -> "🚀 Zugtipp\n(Bester Zug)"
                else -> extra("k026", fallback = "🚀 Smart Move\n(Hint)")
}
    }
    
    val undoBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "悔棋"
        JungleLanguage.EN -> "Undo"
        JungleLanguage.JA -> "待った"
        JungleLanguage.KO -> "무르기"
        JungleLanguage.ES -> "Deshacer"
        JungleLanguage.FR -> "Annuler"
        JungleLanguage.DE -> "Zurück"
                else -> extra("k027", fallback = "Undo")
}
    }
    
    val restartBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "重来"
        JungleLanguage.EN -> "Restart"
        JungleLanguage.JA -> "やり直し"
        JungleLanguage.KO -> "다시하기"
        JungleLanguage.ES -> "Reiniciar"
        JungleLanguage.FR -> "Recommencer"
        JungleLanguage.DE -> "Neustart"
                else -> extra("k028", fallback = "Restart")
}
    }
    
    val rulePromptHint: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "📖 点击棋盘上任意动物，实时查看它能吃谁、怎么走。"
        JungleLanguage.EN -> "📖 Tap any piece to view moves & targets."
        JungleLanguage.JA -> "📖 盤上の駒をタップすると、進路と捕獲対象を確認できます。"
        JungleLanguage.KO -> "📖 말 선택 시 이동 가능한 위치와 규칙을 확인합니다."
        JungleLanguage.ES -> "📖 Toca una pieza para ver movimientos y capturas."
        JungleLanguage.FR -> "📖 Touchez une pièce pour voir mouvements et cibles."
        JungleLanguage.DE -> "📖 Figur antippen, um Züge und Schlagziele zu sehen."
                else -> extra("k029", fallback = "📖 Tap any piece to view moves & targets.")
}
    }
    
    val redTrapLabel: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "红陷"
        JungleLanguage.EN -> "Trap"
        JungleLanguage.JA -> "赤罠"
        JungleLanguage.KO -> "함정"
        JungleLanguage.ES -> "Trampa"
        JungleLanguage.FR -> "Piège"
        JungleLanguage.DE -> "Falle"
                else -> extra("k030", fallback = "Trap")
}
    }
    
    val blueTrapLabel: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "蓝陷"
        JungleLanguage.EN -> "Trap"
        JungleLanguage.JA -> "青罠"
        JungleLanguage.KO -> "함정"
        JungleLanguage.ES -> "Trampa"
        JungleLanguage.FR -> "Piège"
        JungleLanguage.DE -> "Falle"
                else -> extra("k030", fallback = "Trap")
}
    }
    
    val redDenLabel: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "红穴"
        JungleLanguage.EN -> "Den"
        JungleLanguage.JA -> "赤城"
        JungleLanguage.KO -> "진영"
        JungleLanguage.ES -> "Guarida"
        JungleLanguage.FR -> "Tanière"
        JungleLanguage.DE -> "Höhle"
                else -> extra("k031", fallback = "Den")
}
    }
    
    val blueDenLabel: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "蓝穴"
        JungleLanguage.EN -> "Den"
        JungleLanguage.JA -> "青城"
        JungleLanguage.KO -> "진영"
        JungleLanguage.ES -> "Guarida"
        JungleLanguage.FR -> "Tanière"
        JungleLanguage.DE -> "Höhle"
                else -> extra("k031", fallback = "Den")
}
    }
    
    fun shieldSkillText(count: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 神兽天降守穴 (${count})"
        JungleLanguage.EN -> "🛡️ Guardian Teleport (${count})"
        JungleLanguage.JA -> "🛡️ 神獣防衛ワープ (${count})"
        JungleLanguage.KO -> "🛡️ 수호신 소환 (${count})"
        JungleLanguage.ES -> "🛡️ Teletransporte Guardián (${count})"
        JungleLanguage.FR -> "🛡️ Téléportation Défensive (${count})"
        JungleLanguage.DE -> "🛡️ Wächter-Teleport (${count})"
                else -> extra("k032", "${count}", fallback = "🛡️ Guardian Teleport (${count})")
}
    }
    
    fun frenzySkillText(count: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "✨ 妙手越级 (${count})"
        JungleLanguage.EN -> "✨ Master Leap (${count})"
        JungleLanguage.JA -> "✨ 妙手跳躍 (${count})"
        JungleLanguage.KO -> "✨ 묘수 도약 (${count})"
        JungleLanguage.ES -> "✨ Salto Magistral (${count})"
        JungleLanguage.FR -> "✨ Saut Magistral (${count})"
        JungleLanguage.DE -> "✨ Meister-Sprung (${count})"
                else -> extra("k033", "${count}", fallback = "✨ Master Leap (${count})")
}
    }
    
    fun freezeSkillText(count: Int): String {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "❄️ 寒冰禁锢 (${count})"
        JungleLanguage.EN -> "❄️ Frost Freeze (${count})"
        JungleLanguage.JA -> "❄️ 氷霜結界 (${count})"
        JungleLanguage.KO -> "❄️ 빙결 결계 (${count})"
        JungleLanguage.ES -> "❄️ Congelación (${count})"
        JungleLanguage.FR -> "❄️ Gel Glacial (${count})"
        JungleLanguage.DE -> "❄️ Frosteinfrierung (${count})"
                else -> extra("k034", "${count}", fallback = "❄️ Frost Freeze (${count})")
}
    }

    fun shieldSkillCoinText(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "🛡️ 神兽守穴·${cost}币"
        JungleLanguage.EN -> "🛡️ Guard·${cost}c"
        JungleLanguage.JA -> "🛡️ 神獣·${cost}幣"
        JungleLanguage.KO -> "🛡️ 수호신·${cost}c"
        JungleLanguage.ES -> "🛡️ Guard·${cost}m"
        JungleLanguage.FR -> "🛡️ Garde·${cost}p"
        JungleLanguage.DE -> "🛡️ Schutz·${cost}M"
            else -> extra("k035", "${cost}", fallback = "🛡️ Guard·${cost}c")
}

    fun frenzySkillCoinText(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "✨ 妙手越级·${cost}币"
        JungleLanguage.EN -> "✨ Leap·${cost}c"
        JungleLanguage.JA -> "✨ 妙手·${cost}幣"
        JungleLanguage.KO -> "✨ 묘수·${cost}c"
        JungleLanguage.ES -> "✨ Salto·${cost}m"
        JungleLanguage.FR -> "✨ Saut·${cost}p"
        JungleLanguage.DE -> "✨ Sprung·${cost}M"
            else -> extra("k036", "${cost}", fallback = "✨ Leap·${cost}c")
}

    fun freezeSkillCoinText(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "❄️ 寒冰禁锢·${cost}币"
        JungleLanguage.EN -> "❄️ Freeze·${cost}c"
        JungleLanguage.JA -> "❄️ 氷結·${cost}幣"
        JungleLanguage.KO -> "❄️ 빙결·${cost}c"
        JungleLanguage.ES -> "❄️ Hielo·${cost}m"
        JungleLanguage.FR -> "❄️ Gel·${cost}p"
        JungleLanguage.DE -> "❄️ Frost·${cost}M"
            else -> extra("k037", "${cost}", fallback = "❄️ Freeze·${cost}c")
}

    val aiSkillsTitle: String
        get() {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "AI 绝技"
        JungleLanguage.EN -> "AI Skills"
        JungleLanguage.JA -> "AI 技"
        JungleLanguage.KO -> "AI 스킬"
        JungleLanguage.ES -> "Habilidades IA"
        JungleLanguage.FR -> "Compétences IA"
        JungleLanguage.DE -> "KI-Skills"
                else -> extra("k038", fallback = "AI Skills")
}
    }
    
    val victoryTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🎉 对决胜利！"
        JungleLanguage.EN -> "🎉 Victory!"
        JungleLanguage.JA -> "🎉 勝利！"
        JungleLanguage.KO -> "🎉 승리!"
        JungleLanguage.ES -> "🎉 ¡Victoria!"
        JungleLanguage.FR -> "🎉 Victoire !"
        JungleLanguage.DE -> "🎉 Sieg!"
                else -> extra("k039", fallback = "🎉 Victory!")
}
    }
    
    val defeatTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "💔 遗憾落败"
        JungleLanguage.EN -> "💔 Defeat"
        JungleLanguage.JA -> "💔 敗北"
        JungleLanguage.KO -> "💔 패배"
        JungleLanguage.ES -> "💔 Derrota"
        JungleLanguage.FR -> "💔 Défaite"
        JungleLanguage.DE -> "💔 Niederlage"
                else -> extra("k040", fallback = "💔 Defeat")
}
    }
    
    val playAgainBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "再来一局"
        JungleLanguage.EN -> "Play Again"
        JungleLanguage.JA -> "もう一度"
        JungleLanguage.KO -> "다시 대국"
        JungleLanguage.ES -> "Jugar otra vez"
        JungleLanguage.FR -> "Rejouer"
        JungleLanguage.DE -> "Nochmal spielen"
                else -> extra("k041", fallback = "Play Again")
}
    }
    
    val ruleSheetTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "📖 斗兽棋经典对弈规则"
        JungleLanguage.EN -> "📖 Jungle Chess Rules"
        JungleLanguage.JA -> "📖 闘獣棋の遊び方とルール"
        JungleLanguage.KO -> "📖 투수기 대국 규칙"
        JungleLanguage.ES -> "📖 Reglas de Ajedrez de la Selva"
        JungleLanguage.FR -> "📖 Règles du Combat des Animaux"
        JungleLanguage.DE -> "📖 Dschungelschach Regeln"
                else -> extra("k042", fallback = "📖 Jungle Chess Rules")
}
    }
    
    val ruleHierarchyTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1. 动物食物链等级 (从大到小)"
        JungleLanguage.EN -> "1. Animal Rank Hierarchy (Highest to Lowest)"
        JungleLanguage.JA -> "1. 動物の強さ序列 (強い順)"
        JungleLanguage.KO -> "1. 동물 서열 계급 (높은 순)"
        JungleLanguage.ES -> "1. Jerarquía de Animales (Mayor a Menor)"
        JungleLanguage.FR -> "1. Hiérarchie des Animaux (Plus Fort au Plus Faible)"
        JungleLanguage.DE -> "1. Tier-Rangfolge (Stärkste zuerst)"
                else -> extra("k043", fallback = "1. Animal Rank Hierarchy (Highest to Lowest)")
}
    }
    
    val ruleSpecialAbilitiesTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "2. 特殊地形与特殊能力"
        JungleLanguage.EN -> "2. Special Terrain & Abilities"
        JungleLanguage.JA -> "2. 特殊地形と特殊能力"
        JungleLanguage.KO -> "2. 특수 지형 및 특수 능력"
        JungleLanguage.ES -> "2. Terrenos y Habilidades Especiales"
        JungleLanguage.FR -> "2. Terrains et Capacités Spéciales"
        JungleLanguage.DE -> "2. Spezial-Terrain & Fähigkeiten"
                else -> extra("k044", fallback = "2. Special Terrain & Abilities")
}
    }
    
    val ruleWinConditionTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "3. 胜负判定条件"
        JungleLanguage.EN -> "3. Win / Loss Conditions"
        JungleLanguage.JA -> "3. 勝敗の判定条件"
        JungleLanguage.KO -> "3. 승패 결정 조건"
        JungleLanguage.ES -> "3. Condiciones de Victoria"
        JungleLanguage.FR -> "3. Conditions de Victoire"
        JungleLanguage.DE -> "3. Siegbedingungen"
                else -> extra("k045", fallback = "3. Win / Loss Conditions")
}
    }
    
    val ruleWinConditionDesc: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "任一方动物进入对方兽穴（大本营）即直接获胜；或将对方全部动物吃光亦可获胜。"
        JungleLanguage.EN -> "Entering the opponent's Den immediately wins the match; capturing all opposing pieces also wins."
        JungleLanguage.JA -> "相手の獣穴(城)に入城するか、相手の全コマを捕獲すると勝利となります。"
        JungleLanguage.KO -> "상대방의 진영(동굴)에 들어가거나 모든 적 말을 잡으면 승리합니다."
        JungleLanguage.ES -> "Entrar en la guarida enemiga o capturar todas las piezas rivales otorga la victoria inmediata."
        JungleLanguage.FR -> "Entrer dans la tanière ennemie ou capturer toutes les pièces adverses assure la victoire immédiate."
        JungleLanguage.DE -> "Das Betreten der gegnerischen Höhle oder das Schlagen aller gegnerischen Figuren führt zum Sieg."
                else -> extra("k046", fallback = "Entering the opponent's Den immediately wins the match; capturing all opposing pieces also wins.")
}
    }
    
    val languagePickerTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌐 切换语言"
        JungleLanguage.EN -> "🌐 Language"
        JungleLanguage.JA -> "🌐 言語切替"
        JungleLanguage.KO -> "🌐 언어 변경"
        JungleLanguage.ES -> "🌐 Idioma"
        JungleLanguage.FR -> "🌐 Langue"
        JungleLanguage.DE -> "🌐 Sprache"
                else -> extra("k047", fallback = "🌐 Language")
}
    }
    
    val closeBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "我知道了，回到首页"
        JungleLanguage.EN -> "Got it, Home"
        JungleLanguage.JA -> "了解・ホームへ戻る"
        JungleLanguage.KO -> "확인 · 홈으로"
        JungleLanguage.ES -> "Entendido, Inicio"
        JungleLanguage.FR -> "Compris, Accueil"
        JungleLanguage.DE -> "Verstanden, Menü"
                else -> extra("k048", fallback = "Got it, Home")
}
    }

    val backToGameCloseBtn: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "我知道了，回到游戏"
            JungleLanguage.EN -> "Got it, Back to Game"
            JungleLanguage.JA -> "了解・ゲームへ戻る"
            JungleLanguage.KO -> "확인 · 게임으로"
            JungleLanguage.ES -> "Entendido, Volver"
            JungleLanguage.FR -> "Compris, Retour"
            JungleLanguage.DE -> "Verstanden, Zurück"
                    else -> extra("k049", fallback = "Got it, Back to Game")
}
    
    val highlightBtn: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "高亮显示"
        JungleLanguage.EN -> "Highlight"
        JungleLanguage.JA -> "強調表示"
        JungleLanguage.KO -> "강조 표시"
        JungleLanguage.ES -> "Resaltar"
        JungleLanguage.FR -> "Surbrillance"
        JungleLanguage.DE -> "Hervorheben"
                else -> extra("k050", fallback = "Highlight")
}
    }
    
    val depth3DeductionTitle: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🔮 3步深度推演:"
        JungleLanguage.EN -> "🔮 3-Step Forecast:"
        JungleLanguage.JA -> "🔮 3手読み予測:"
        JungleLanguage.KO -> "🔮 3수 수읽기 예측:"
        JungleLanguage.ES -> "🔮 Predicción a 3 pasos:"
        JungleLanguage.FR -> "🔮 Prévision à 3 coups :"
        JungleLanguage.DE -> "🔮 3-Züge Vorschau:"
                else -> extra("k051", fallback = "🔮 3-Step Forecast:")
}
    }
    
    val deducingBestMove: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "正在推演全局最优路线..."
        JungleLanguage.EN -> "Calculating optimal move..."
        JungleLanguage.JA -> "最適手を分析中..."
        JungleLanguage.KO -> "최적의 수를 계산하는 중..."
        JungleLanguage.ES -> "Calculando la mejor jugada..."
        JungleLanguage.FR -> "Calcul du meilleur coup en cours..."
        JungleLanguage.DE -> "Berechne optimalen Zug..."
                else -> extra("k052", fallback = "Calculating optimal move...")
}
    }
    
    val frenzyBannerText: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "✨【妙手越级已开启】：2回合内你的所有动物可越级吃掉对方棋子！"
        JungleLanguage.EN -> "✨【Master Leap Activated】: For 2 turns, all your pieces can capture higher-ranked opponents!"
        JungleLanguage.JA -> "✨【妙手跳躍発動】：2ターンの間、味方全駒が格上の駒を捕獲可能！"
        JungleLanguage.KO -> "✨【묘수 발동】：2턴 동안 모든 아군 말이 상위 등급의 말을 잡을 수 있습니다!"
        JungleLanguage.ES -> "✨【Salto Magistral Activado】: ¡Durante 2 turnos tus animales pueden comer rangos superiores!"
        JungleLanguage.FR -> "✨【Saut Magistral Activé】: Pendant 2 tours, vos animaux capturent les rangs supérieurs !"
        JungleLanguage.DE -> "✨【Meister-Sprung Aktiviert】: Für 2 Runden können deine Tiere stärkere Figuren schlagen!"
                else -> extra("k053", fallback = "✨【Master Leap Activated】: For 2 turns, all your pieces can capture higher-ranked opponents!")
}
    }
    
    fun shieldBannerText(pieceName: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️【神兽天降】：【${pieceName}】已瞬间传送回防大本营咽喉要道！"
        JungleLanguage.EN -> "🛡️【Guardian Teleport】: [${pieceName}] teleported to defend the home den choke point!"
        JungleLanguage.JA -> "🛡️【神獣防衛ワープ】：[${pieceName}]が自陣獣穴の要所へ瞬間移動しました！"
        JungleLanguage.KO -> "🛡️【수호신 소환】：[${pieceName}] 말이 진영 요충지로 순간이동했습니다!"
        JungleLanguage.ES -> "🛡️【Teletransporte Guardián】: ¡[${pieceName}] se ha teletransportado para defender la guarida!"
        JungleLanguage.FR -> "🛡️【Téléportation Défensive】: [${pieceName}] téléporté pour défendre la tanière !"
        JungleLanguage.DE -> "🛡️【Wächter-Teleport】: [${pieceName}] zum Schutz der Höhle teleportiert!"
                else -> extra("k054", "${pieceName}", fallback = "🛡️【Guardian Teleport】: [${pieceName}] teleported to defend the home den choke point!")
}
    }

    fun freezeBannerText(pieceName: String): String {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "❄️【寒冰禁锢】：敌方【${pieceName}】已被完全冰封，下回合无法移动！"
        JungleLanguage.EN -> "❄️【Frost Freeze】: Enemy [${pieceName}] is frozen solid and cannot move next turn!"
        JungleLanguage.JA -> "❄️【氷霜結界】：敵の[${pieceName}]を凍結しました！次ターン移動不能！"
        JungleLanguage.KO -> "❄️【빙결 결계】：적의 [${pieceName}] 말이 빙결되어 다음 턴에 이동할 수 없습니다!"
        JungleLanguage.ES -> "❄️【Congelación】: ¡El [${pieceName}] enemigo ha sido congelado y no puede mover!"
        JungleLanguage.FR -> "❄️【Gel Glacial】: Le [${pieceName}] adverse est gelé et immobilisé pour le prochain tour !"
        JungleLanguage.DE -> "❄️【Frosteinfrierung】: Gegnerischer [${pieceName}] eingefroren, kann nächste Runde nicht ziehen!"
                else -> extra("k232", "${pieceName}", fallback = "❄️【Frost Freeze】: Enemy [${pieceName}] is frozen solid and cannot move next turn!")
}
    }

    fun aiShieldBannerText(pieceName: String): String {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "🤖 敌方 AI 启动【神兽天降】！【${pieceName}】回防大本营前哨！"
        JungleLanguage.EN -> "🤖 Enemy AI triggered【Guardian Teleport】! [${pieceName}] recalled to defend den!"
        JungleLanguage.JA -> "🤖 相手AIが【神獣防衛ワープ】を発動！[${pieceName}]が自陣獣穴へ回防！"
        JungleLanguage.KO -> "🤖 상대 AI가 【수호신 소환】을 발동했습니다! [${pieceName}] 진영 복귀!"
        JungleLanguage.ES -> "🤖 ¡La IA enemiga activó【Teletransporte Guardián】! [${pieceName}] defiende la guarida!"
        JungleLanguage.FR -> "🤖 L'IA ennemie a activé【Téléportation Défensive】! [${pieceName}] défend la tanière !"
        JungleLanguage.DE -> "🤖 Gegnerische KI aktiviert【Wächter-Teleport】! [${pieceName}] verteidigt Höhle!"
                else -> extra("k056", "${pieceName}", fallback = "🤖 Enemy AI triggered【Guardian Teleport】! [${pieceName}] recalled to defend den!")
}
    }

    val aiFrenzyBannerText: String
        get() {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "🤖 敌方 AI 启动【妙手越级】！全员激活逆袭捕食特权！"
        JungleLanguage.EN -> "🤖 Enemy AI triggered【Master Leap】! All red pieces can leapfrog capture!"
        JungleLanguage.JA -> "🤖 相手AIが【妙手跳躍】を発動！全赤駒が格上捕獲可能に！"
        JungleLanguage.KO -> "🤖 상대 AI가 【묘수 도약】을 발동했습니다! 전원 역습 포식 가능!"
        JungleLanguage.ES -> "🤖 ¡La IA enemiga activó【Salto Magistral】! ¡Cualquier pieza puede capturar!"
        JungleLanguage.FR -> "🤖 L'IA ennemie a activé【Saut Magistral】! Les pièces rouges peuvent capturer !"
        JungleLanguage.DE -> "🤖 Gegnerische KI aktiviert【Meister-Sprung】! Alle roten Figuren können schlagen!"
                else -> extra("k057", fallback = "🤖 Enemy AI triggered【Master Leap】! All red pieces can leapfrog capture!")
}
    }

    fun aiFreezeBannerText(pieceName: String): String {
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "🤖 敌方 AI 启动【寒冰禁锢】！你的【${pieceName}】被冰封 1 回合无法移动！"
        JungleLanguage.EN -> "🤖 Enemy AI triggered【Frost Freeze】! Your [${pieceName}] is frozen for 1 turn!"
        JungleLanguage.JA -> "🤖 相手AIが【氷霜結界】を発動！あなたの[${pieceName}]が1ターン氷結！"
        JungleLanguage.KO -> "🤖 상대 AI가 【빙결 결계】를 발동했습니다! 당신의 [${pieceName}] 말이 1턴 동안 빙결!"
        JungleLanguage.ES -> "🤖 ¡La IA enemiga activó【Congelación】! ¡Tu [${pieceName}] está congelado!"
        JungleLanguage.FR -> "🤖 L'IA ennemie a activé【Gel Glacial】! Votre [${pieceName}] est gelé !"
        JungleLanguage.DE -> "🤖 Gegnerische KI aktiviert【Frosteinfrierung】! Dein [${pieceName}] ist eingefroren!"
                else -> extra("k058", "${pieceName}", fallback = "🤖 Enemy AI triggered【Frost Freeze】! Your [${pieceName}] is frozen for 1 turn!")
}
    }
    
    val eatElephantBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "吃大象"
        JungleLanguage.EN -> "Eat Elephant"
        JungleLanguage.JA -> "象を捕獲"
        JungleLanguage.KO -> "코끼리 잡기"
        JungleLanguage.ES -> "Comer Elefante"
        JungleLanguage.FR -> "Capturer Éléphant"
        JungleLanguage.DE -> "Elefant schlagen"
                else -> extra("k059", fallback = "Eat Elephant")
}
    }
    
    val protectElephantBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "灭鼠护象"
        JungleLanguage.EN -> "Hunt Rat"
        JungleLanguage.JA -> "鼠退治"
        JungleLanguage.KO -> "쥐 퇴치"
        JungleLanguage.ES -> "Cazar Rata"
        JungleLanguage.FR -> "Chasser le Rat"
        JungleLanguage.DE -> "Ratte jagen"
                else -> extra("k060", fallback = "Hunt Rat")
}
    }
    
    fun captureTargetBadge(type: AnimalType): String {
        val name = animalName(type)
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "吃${name}"
        JungleLanguage.EN -> "Eat ${name}"
        JungleLanguage.JA -> "${name}捕獲"
        JungleLanguage.KO -> "${name} 잡기"
        JungleLanguage.ES -> "Comer ${name}"
        JungleLanguage.FR -> "Capturer ${name}"
        JungleLanguage.DE -> "${name} schlagen"
                else -> extra("k061", "${name}", fallback = "Eat ${name}")
}
    }
    
    val jumpRiverBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "飞跃小河"
        JungleLanguage.EN -> "Jump River"
        JungleLanguage.JA -> "渡河ジャンプ"
        JungleLanguage.KO -> "강 뛰어넘기"
        JungleLanguage.ES -> "Saltar Río"
        JungleLanguage.FR -> "Sauter Rivière"
        JungleLanguage.DE -> "Flusssprung"
                else -> extra("k062", fallback = "Jump River")
}
    }
    
    val winGameBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "制胜赢"
        JungleLanguage.EN -> "Checkmate"
        JungleLanguage.JA -> "詰み・勝利"
        JungleLanguage.KO -> "결정타 승리"
        JungleLanguage.ES -> "Victoria"
        JungleLanguage.FR -> "Victoire"
        JungleLanguage.DE -> "Siegzug"
                else -> extra("k063", fallback = "Checkmate")
}
    }
    
    fun doctrineName(doctrine: StrategicDoctrine): String {
        return when (doctrine ) {
                StrategicDoctrine.TIGER_LEAP ->
            when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "🐯 猛虎纵跃横飞"
                JungleLanguage.EN -> "🐯 Tiger River Leap"
                JungleLanguage.JA -> "🐯 猛虎渡河跳躍"
                JungleLanguage.KO -> "🐯 호랑이 도하 도약"
                JungleLanguage.ES -> "🐯 Salto de Tigre"
                JungleLanguage.FR -> "🐯 Saut du Tigre"
                JungleLanguage.DE -> "🐯 Tiger-Flusssprung"
                            else -> extra("k233", fallback = "🐯 Tiger River Leap")
}
        StrategicDoctrine.LION_BLITZ ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🦁 狮王飞河跃进"
            JungleLanguage.EN -> "🦁 Lion River Leap"
            JungleLanguage.JA -> "🦁 獅子渡河跳躍"
            JungleLanguage.KO -> "🦁 사자 도하 도약"
            JungleLanguage.ES -> "🦁 Salto de León"
            JungleLanguage.FR -> "🦁 Saut du Lion"
            JungleLanguage.DE -> "🦁 Löwen-Flusssprung"
                        else -> extra("k064", fallback = "🦁 Lion River Leap")
}
        StrategicDoctrine.ELEPHANT_PUSH ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🐘 象王稳步推进"
            JungleLanguage.EN -> "🐘 Elephant Advance"
            JungleLanguage.JA -> "🐘 巨象中央推進"
            JungleLanguage.KO -> "🐘 코끼리 정면 진격"
            JungleLanguage.ES -> "🐘 Avance de Elefante"
            JungleLanguage.FR -> "🐘 Poussée de l'Éléphant"
            JungleLanguage.DE -> "🐘 Elefanten-Vormarsch"
                        else -> extra("k065", fallback = "🐘 Elephant Advance")
}
        StrategicDoctrine.RAT_SUBMERGE ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🐭 灵鼠潜河入穴"
            JungleLanguage.EN -> "🐭 Rat River Infiltration"
            JungleLanguage.JA -> "🐭 鼠の水中潜行"
            JungleLanguage.KO -> "🐭 쥐 수중 침투"
            JungleLanguage.ES -> "🐭 Infiltración de Rata"
            JungleLanguage.FR -> "🐭 Infiltration du Rat"
            JungleLanguage.DE -> "🐭 Ratten-Infiltration"
                        else -> extra("k066", fallback = "🐭 Rat River Infiltration")
}
        StrategicDoctrine.PACK_HUNT ->
            when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🐺 狼豹多路包抄"
            JungleLanguage.EN -> "🐺 Wolf & Leopard Flank"
            JungleLanguage.JA -> "🐺 狼豹包囲網"
            JungleLanguage.KO -> "🐺 늑대 표범 협공"
            JungleLanguage.ES -> "🐺 Flanqueo de Lobos"
            JungleLanguage.FR -> "🐺 Attaque en Meute"
            JungleLanguage.DE -> "🐺 Wolf-Leopard-Flanken"
                        else -> extra("k067", fallback = "🐺 Wolf & Leopard Flank")
}
        }
    }
    
    val recommendedMoveBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🎯 推荐走这"
        JungleLanguage.EN -> "🎯 Best Move"
        JungleLanguage.JA -> "🎯 おすすめ"
        JungleLanguage.KO -> "🎯 추천 수"
        JungleLanguage.ES -> "🎯 Mejor Jugada"
        JungleLanguage.FR -> "🎯 Meilleur Coup"
        JungleLanguage.DE -> "🎯 Bester Zug"
                else -> extra("k068", fallback = "🎯 Best Move")
}
    }

    val recommendedSourceBadge: String
        get() {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "💡走它"
                JungleLanguage.EN -> "💡Move"
                JungleLanguage.JA -> "💡推奨"
                JungleLanguage.KO -> "💡추천"
                JungleLanguage.ES -> "💡Mover"
                JungleLanguage.FR -> "💡Jouer"
                JungleLanguage.DE -> "💡Ziehen"
                            else -> extra("k234", fallback = "💡Move")
}
        }

    val recommendedTargetBadge: String
        get() {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "🎯走这"
                JungleLanguage.EN -> "🎯Here"
                JungleLanguage.JA -> "🎯ここへ"
                JungleLanguage.KO -> "🎯여기로"
                JungleLanguage.ES -> "🎯Aquí"
                JungleLanguage.FR -> "🎯Ici"
                JungleLanguage.DE -> "🎯Hier"
                            else -> extra("k235", fallback = "🎯Here")
}
        }

    val lastOpponentMoveBadge: String
        get() {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "⚡敌步"
                JungleLanguage.EN -> "⚡Opponent"
                JungleLanguage.JA -> "⚡相手の手"
                JungleLanguage.KO -> "⚡상대의 수"
                JungleLanguage.ES -> "⚡Último"
                JungleLanguage.FR -> "⚡Adversaire"
                JungleLanguage.DE -> "⚡Gegner"
                            else -> extra("k069", fallback = "⚡Opponent")
}
        }

    val lastOpponentSourceBadge: String
        get() {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "起点"
                JungleLanguage.EN -> "From"
                JungleLanguage.JA -> "始点"
                JungleLanguage.KO -> "시작"
                JungleLanguage.ES -> "Desde"
                JungleLanguage.FR -> "Départ"
                JungleLanguage.DE -> "Start"
                            else -> extra("k070", fallback = "From")
}
        }
    
    fun recommendedMoveHeadline(type: AnimalType): String {
        val name = animalName(type)
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "👉 推荐走法: 移动【${name}】"
        JungleLanguage.EN -> "👉 Best Move: Move [${name}]"
        JungleLanguage.JA -> "👉 推奨手: [${name}]を進める"
        JungleLanguage.KO -> "👉 추천 수: [${name}] 이동"
        JungleLanguage.ES -> "👉 Jugada recomendada: Mover [${name}]"
        JungleLanguage.FR -> "👉 Coup recommandé : Déplacer [${name}]"
        JungleLanguage.DE -> "👉 Empfohlener Zug: [${name}] ziehen"
                else -> extra("k071", "${name}", fallback = "👉 Best Move: Move [${name}]")
}
    }
    
    val recommendedMoveDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "向前推进阵型，压制对手！"
        JungleLanguage.EN -> "Advance pieces to maintain pressure!"
        JungleLanguage.JA -> "前進して陣形を押し上げ、有利を拡大！"
        JungleLanguage.KO -> "진형을 전진시켜 상대를 압박하세요!"
        JungleLanguage.ES -> "¡Avanza la formación para presionar al rival!"
        JungleLanguage.FR -> "Avancez la formation pour maintenir la pression !"
        JungleLanguage.DE -> "Formierung vorrücken und Druck aufbauen!"
                else -> extra("k072", fallback = "Advance pieces to maintain pressure!")
}
    }
    
    fun forecastStep1(type: AnimalType): String {
        val name = animalName(type)
        return when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${name}】向前推进"
        JungleLanguage.EN -> "1️⃣ Advance [${name}]"
        JungleLanguage.JA -> "1️⃣ 味方 [${name}] 前進"
        JungleLanguage.KO -> "1️⃣ 아군 [${name}] 전진"
        JungleLanguage.ES -> "1️⃣ Avanza [${name}]"
        JungleLanguage.FR -> "1️⃣ Avancer [${name}]"
        JungleLanguage.DE -> "1️⃣ [${name}] vorrücken"
                else -> extra("k073", "${name}", fallback = "1️⃣ Advance [${name}]")
}
    }
    
        fun forecastStep2(type: AnimalType?): String {
        return if (type != null) {
            val name = animalName(type)
            when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "2️⃣ 对方【${name}】应对"
                JungleLanguage.EN -> "2️⃣ Opponent [${name}] reacts"
                JungleLanguage.JA -> "2️⃣ 敵方 [${name}] 応戦"
                JungleLanguage.KO -> "2️⃣ 적 [${name}] 대응"
                JungleLanguage.ES -> "2️⃣ Rival [${name}] responde"
                JungleLanguage.FR -> "2️⃣ L'adversaire [${name}] réagit"
                JungleLanguage.DE -> "2️⃣ Gegner [${name}] reagiert"
                            else -> extra("k074", "${name}", fallback = "2️⃣ Opponent [${name}] reacts")
}
        } else {
            when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "2️⃣ 对方应对"
                JungleLanguage.EN -> "2️⃣ Opponent reacts"
                JungleLanguage.JA -> "2️⃣ 敵方応戦"
                JungleLanguage.KO -> "2️⃣ 적 대응"
                JungleLanguage.ES -> "2️⃣ Rival responde"
                JungleLanguage.FR -> "2️⃣ L'adversaire réagit"
                JungleLanguage.DE -> "2️⃣ Gegner reagiert"
                            else -> extra("k075", fallback = "2️⃣ Opponent reacts")
}
        }
    }

    val forecastStep3: String
        get() {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "3️⃣ 我方掌控主动"
                JungleLanguage.EN -> "3️⃣ Seize board control"
                JungleLanguage.JA -> "3️⃣ 主導権を確保"
                JungleLanguage.KO -> "3️⃣ 주도권 장악"
                JungleLanguage.ES -> "3️⃣ Tomar la iniciativa"
                JungleLanguage.FR -> "3️⃣ Prendre l'initiative"
                JungleLanguage.DE -> "3️⃣ Initiative sichern"
                            else -> extra("k076", fallback = "3️⃣ Seize board control")
}
        }
    
    // MARK: - 🎯 妙手建议与对局提示全套国际化

    val adviceWinHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🏆 锁定胜局！直接入穴！"
        JungleLanguage.EN -> "🏆 Winning Move!"
        JungleLanguage.JA -> "🏆 王手・決勝の一手！"
        JungleLanguage.KO -> "🏆 승리의 결정타!"
        JungleLanguage.ES -> "🏆 ¡Jugada Ganadora!"
        JungleLanguage.FR -> "🏆 Coup Gagnant !"
        JungleLanguage.DE -> "🏆 Siegeszug!"
                else -> extra("k077", fallback = "🏆 Winning Move!")
}
    }

    val adviceWinDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方大本营空虚！直接一步走入兽穴，立刻赢得棋局！"
        JungleLanguage.EN -> "Enemy Den is unprotected! Capture it now to win immediately!"
        JungleLanguage.JA -> "敵の獣穴が空いています！今すぐ占領して勝利を掴みましょう！"
        JungleLanguage.KO -> "적 진영이 비었습니다! 즉시 진입하여 승리하세요!"
        JungleLanguage.ES -> "¡La guarida enemiga está desprotegida! ¡Ocúpala para ganar ya!"
        JungleLanguage.FR -> "La tanière ennemie est sans défense ! Capturez-la pour gagner !"
        JungleLanguage.DE -> "Gegnerische Höhle ist ungeschützt! Sofort betreten und gewinnen!"
                else -> extra("k078", fallback = "Enemy Den is unprotected! Capture it now to win immediately!")
}
    }

    fun adviceWinForecast(piece: String, winner: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】走入大本营 ➔ 🏆 ${winner}获胜！"
        JungleLanguage.EN -> "1️⃣ [${piece}] enters Den ➔ 🏆 ${winner} Wins!"
        JungleLanguage.JA -> "1️⃣ 味方 [${piece}] 敵城突入 ➔ 🏆 ${winner} 勝利！"
        JungleLanguage.KO -> "1️⃣ 아군 [${piece}] 진영 침투 ➔ 🏆 ${winner} 승리!"
        JungleLanguage.ES -> "1️⃣ [${piece}] entra a guarida ➔ 🏆 ¡${winner} Gana!"
        JungleLanguage.FR -> "1️⃣ [${piece}] pénètre dans la tanière ➔ 🏆 ${winner} Gagne !"
        JungleLanguage.DE -> "1️⃣ [${piece}] zieht in Höhle ➔ 🏆 ${winner} Siegt!"
                else -> extra("k079", "${piece}", "${winner}", fallback = "1️⃣ [${piece}] enters Den ➔ 🏆 ${winner} Wins!")
}
    }

    val adviceWinBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🏆 占穴获胜"
        JungleLanguage.EN -> "🏆 Win Game"
        JungleLanguage.JA -> "🏆 入城勝利"
        JungleLanguage.KO -> "🏆 진영 점령"
        JungleLanguage.ES -> "🏆 Victoria"
        JungleLanguage.FR -> "🏆 Victoire"
        JungleLanguage.DE -> "🏆 Höhlen-Sieg"
                else -> extra("k080", fallback = "🏆 Win Game")
}
    }

    val adviceCounterKillHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️【门前解围·化险为夷】"
        JungleLanguage.EN -> "🛡️【Defend Den·Resolve Threat】"
        JungleLanguage.JA -> "🛡️【本陣防衛・危機脱出】"
        JungleLanguage.KO -> "🛡️【진영 방어・위기 극복】"
        JungleLanguage.ES -> "🛡️【¡Defender Entrada!】"
        JungleLanguage.FR -> "🛡️【Défendre l'Entrée】"
        JungleLanguage.DE -> "🛡️【Höhleneingang sichern】"
                else -> extra("k081", fallback = "🛡️【Defend Den·Resolve Threat】")
}
    }

    fun adviceCounterKillDetail(piece: String, inv: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "立刻用【${piece}】吃掉大本营门前的对方【${inv}】！"
        JungleLanguage.EN -> "Use [${piece}] to capture [${inv}] at your Den entrance!"
        JungleLanguage.JA -> "今すぐ[${piece}]で本陣前の[${inv}]を捕獲しましょう！"
        JungleLanguage.KO -> "[${piece}] 말로 본진 앞의 [${inv}] 말을 즉시 포획하세요!"
        JungleLanguage.ES -> "¡Usa tu [${piece}] para capturar al [${inv}] frente a la guarida!"
        JungleLanguage.FR -> "Utilisez [${piece}] pour intercepter le [${inv}] !"
        JungleLanguage.DE -> "Schlage [${inv}] vor der Höhle mit [${piece}]!"
                else -> extra("k082", "${piece}", "${inv}", fallback = "Use [${piece}] to capture [${inv}] at your Den entrance!")
}
    }

    val adviceCounterKillBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 门前解围"
        JungleLanguage.EN -> "🛡️ Defend Den"
        JungleLanguage.JA -> "🛡️ 本陣防衛"
        JungleLanguage.KO -> "🛡️ 진영 수호"
        JungleLanguage.ES -> "🛡️ Defender"
        JungleLanguage.FR -> "🛡️ Défendre"
        JungleLanguage.DE -> "🛡️ Verteidigen"
                else -> extra("k083", fallback = "🛡️ Defend Den")
}
    }

    val adviceBlockGateHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️【稳守要道·保卫大本营】"
        JungleLanguage.EN -> "🛡️【Block Choke Point】"
        JungleLanguage.JA -> "🛡️【要所封鎖・本陣防衛】"
        JungleLanguage.KO -> "🛡️【길목 차단・진영 방어】"
        JungleLanguage.ES -> "🛡️【¡Bloquear Paso Clave!】"
        JungleLanguage.FR -> "🛡️【Bloquer l'accès au repaire】"
        JungleLanguage.DE -> "🛡️【Engpass blockieren】"
                else -> extra("k084", fallback = "🛡️【Block Choke Point】")
}
    }

    fun adviceBlockGateDetail(piece: String, inv: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方【${inv}】直逼大本营！立刻移动【${piece}】堵住要道！"
        JungleLanguage.EN -> "Opponent [${inv}] approaches Den! Move [${piece}] to block the entrance!"
        JungleLanguage.JA -> "相手の[${inv}]が本陣へ迫っています！[${piece}]で要所を塞ぎましょう！"
        JungleLanguage.KO -> "상대 [${inv}] 말이 접근 중입니다! [${piece}] 말로 길목을 차단하세요!"
        JungleLanguage.ES -> "¡[${inv}] se acerca! Mueve [${piece}] para bloquear la entrada."
        JungleLanguage.FR -> "L'adversaire [${inv}] approche ! Déplacez [${piece}] pour bloquer l'accès."
        JungleLanguage.DE -> "Gegnerischer [${inv}] nähert sich! Mit [${piece}] den Eingang sperren!"
                else -> extra("k085", "${inv}", "${piece}", fallback = "Opponent [${inv}] approaches Den! Move [${piece}] to block the entrance!")
}
    }

    val adviceBlockGateBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 稳守要道"
        JungleLanguage.EN -> "🛡️ Block Den"
        JungleLanguage.JA -> "🛡️ 要所防衛"
        JungleLanguage.KO -> "🛡️ 입구 방어"
        JungleLanguage.ES -> "🛡️ Bloquear"
        JungleLanguage.FR -> "🛡️ Bloquer"
        JungleLanguage.DE -> "🛡️ Blockieren"
                else -> extra("k086", fallback = "🛡️ Block Den")
}
    }

    val adviceFallBackHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️【全速回防·守护家园】"
        JungleLanguage.EN -> "🛡️【Emergency Fallback】"
        JungleLanguage.JA -> "🛡️【全力救援・本陣急行】"
        JungleLanguage.KO -> "🛡️【긴급 회방・진영 복귀】"
        JungleLanguage.ES -> "🛡️【¡Regreso de Emergencia!】"
        JungleLanguage.FR -> "🛡️【Repli d'Urgence】"
        JungleLanguage.DE -> "🛡️【Notfall-Rückzug】"
                else -> extra("k087", fallback = "🛡️【Emergency Fallback】")
}
    }

    fun adviceFallBackDetail(piece: String, inv: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "大本营告急！立刻调动【${piece}】全速回防阻截【${inv}】！"
        JungleLanguage.EN -> "Den in danger! Rush [${piece}] back to intercept [${inv}]!"
        JungleLanguage.JA -> "本陣が危険です！[${piece}]を急行させて[${inv}]を阻止しましょう！"
        JungleLanguage.KO -> "진영이 위태롭습니다! [${piece}] 말을 이동시켜 [${inv}] 말을 저지하세요!"
        JungleLanguage.ES -> "¡Guarida en peligro! Retrocede [${piece}] para interceptar a [${inv}]."
        JungleLanguage.FR -> "Tanière en danger ! Rapatriez [${piece}] pour intercepter [${inv}]."
        JungleLanguage.DE -> "Höhle in Gefahr! Mit [${piece}] zurückeilen und [${inv}] abfangen!"
                else -> extra("k088", "${piece}", "${inv}", fallback = "Den in danger! Rush [${piece}] back to intercept [${inv}]!")
}
    }

    val adviceFallBackBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 紧急回防"
        JungleLanguage.EN -> "🛡️ Fall Back"
        JungleLanguage.JA -> "🛡️ 緊急帰還"
        JungleLanguage.KO -> "🛡️ 긴급 방어"
        JungleLanguage.ES -> "🛡️ Retroceder"
        JungleLanguage.FR -> "🛡️ Repli"
        JungleLanguage.DE -> "🛡️ Rückzug"
                else -> extra("k089", fallback = "🛡️ Fall Back")
}
    }

    fun adviceHomeDefenseForecast(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】紧急回防 ➔ 2️⃣ 对方推进受阻 ➔ 3️⃣ 稳固大本营"
        JungleLanguage.EN -> "1️⃣ [${piece}] rushes back ➔ 2️⃣ Enemy attack stalled ➔ 3️⃣ Secure Den"
        JungleLanguage.JA -> "1️⃣ 味方 [${piece}] 救援 ➔ 2️⃣ 敵の進撃阻止 ➔ 3️⃣ 本陣防衛"
        JungleLanguage.KO -> "1️⃣ 아군 [${piece}] 복귀 ➔ 2️⃣ 적 공격 차단 ➔ 3️⃣ 진영 사수"
        JungleLanguage.ES -> "1️⃣ [${piece}] retrocede ➔ 2️⃣ Ataque rival frenado ➔ 3️⃣ Guarida segura"
        JungleLanguage.FR -> "1️⃣ [${piece}] se replie ➔ 2️⃣ Attaque ennemie bloquée ➔ 3️⃣ Tanière sécurisée"
        JungleLanguage.DE -> "1️⃣ [${piece}] eilt zurück ➔ 2️⃣ Angriff gestoppt ➔ 3️⃣ Höhle gesichert"
                else -> extra("k090", "${piece}", fallback = "1️⃣ [${piece}] rushes back ➔ 2️⃣ Enemy attack stalled ➔ 3️⃣ Secure Den")
}
    }

    val adviceRatSwimEvadeHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌊【潜水避险·【鼠】遁入水中】"
        JungleLanguage.EN -> "🌊【Dive into River·Safe Escape】"
        JungleLanguage.JA -> "🌊【水中退避！川へ潜入】"
        JungleLanguage.KO -> "🌊【잠수 도피! 강으로 입수】"
        JungleLanguage.ES -> "🌊【Bucear en Río·Escape Seguro】"
        JungleLanguage.FR -> "🌊【Plongée dans la Rivière】"
        JungleLanguage.DE -> "🌊【Ins Wasser tauchen·Sicherer Rückzug】"
                else -> extra("k091", fallback = "🌊【Dive into River·Safe Escape】")
}
    }

    val adviceRatSwimEvadeDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方棋子已贴身逼近！立刻跳入河中避险，陆地动物无法下水，绝对安全！"
        JungleLanguage.EN -> "Threat close by! Jump into the river where land animals cannot follow!"
        JungleLanguage.JA -> "敵が接近中！陸の猛獣が入れない川へ飛び込み、安全を確保しましょう！"
        JungleLanguage.KO -> "적이 근접했습니다! 육지 맹수가 들어올 수 없는 강으로 피신하세요!"
        JungleLanguage.ES -> "¡Enemigo cerca! Salta al río donde las fieras terrestres no pueden entrar."
        JungleLanguage.FR -> "Menace proche ! Sautez dans la rivière, les fauves ne peuvent pas nager !"
        JungleLanguage.DE -> "Gegner nah! Springe in den Fluss, Landtiere können nicht folgen!"
                else -> extra("k092", fallback = "Threat close by! Jump into the river where land animals cannot follow!")
}
    }

    val adviceRatSwimEvadeBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌊 遁水避险"
        JungleLanguage.EN -> "🌊 Dive River"
        JungleLanguage.JA -> "🌊 水中退避"
        JungleLanguage.KO -> "🌊 강으로 피신"
        JungleLanguage.ES -> "🌊 Al Río"
        JungleLanguage.FR -> "🌊 Nager"
        JungleLanguage.DE -> "🌊 Ins Wasser"
                else -> extra("k093", fallback = "🌊 Dive River")
}
    }

    val adviceRatSwimEvadeForecast: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【鼠】跳入河中 ➔ 2️⃣ 对方无法追赶 ➔ 3️⃣ 伺机渡河推进"
        JungleLanguage.EN -> "1️⃣ Rat dives into river ➔ 2️⃣ Beasts cannot follow ➔ 3️⃣ Flank enemy Den"
        JungleLanguage.JA -> "1️⃣ 鼠が川へ潜入 ➔ 2️⃣ 敵追撃不能 ➔ 3️⃣ 対岸を伺う"
        JungleLanguage.KO -> "1️⃣ 쥐 강 입수 ➔ 2️⃣ 적 추격 불가 ➔ 3️⃣ 빈집 기습 노림"
        JungleLanguage.ES -> "1️⃣ Rata salta al río ➔ 2️⃣ Fieras no pueden seguir ➔ 3️⃣ Infiltrar guarida"
        JungleLanguage.FR -> "1️⃣ Le Rat plonge ➔ 2️⃣ Poursuite impossible ➔ 3️⃣ Contourner le repaire"
        JungleLanguage.DE -> "1️⃣ Ratte taucht ab ➔ 2️⃣ Gegner kann nicht folgen ➔ 3️⃣ Gegenangriff"
                else -> extra("k094", fallback = "1️⃣ Rat dives into river ➔ 2️⃣ Beasts cannot follow ➔ 3️⃣ Flank enemy Den")
}
    }

    val adviceRatFleeHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🚨【猛兽逼近·【鼠】撤离避险】"
        JungleLanguage.EN -> "🚨【Beast Nearby·Rat Retreat】"
        JungleLanguage.JA -> "🚨【猛獣接近！鼠の緊急回避】"
        JungleLanguage.KO -> "🚨【맹수 접근! 쥐 긴급 후퇴】"
        JungleLanguage.ES -> "🚨【¡Fiera Cerca! Retirada de Rata】"
        JungleLanguage.FR -> "🚨【Fauve proche ! Fuite du Rat】"
        JungleLanguage.DE -> "🚨【Raubtier nah! Ratte flieht】"
                else -> extra("k095", fallback = "🚨【Beast Nearby·Rat Retreat】")
}
    }

    val adviceRatFleeDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方棋子就在旁边！立刻向后或向小河方向移动一步脱离危险！"
        JungleLanguage.EN -> "Enemy predator is next to you! Step back towards the river to escape danger!"
        JungleLanguage.JA -> "敵が隣接しています！川や後方へ一歩下がって危険を回避しましょう！"
        JungleLanguage.KO -> "적 맹수가 바로 옆에 있습니다! 뒤나 강 방향으로 한 칸 물러나세요!"
        JungleLanguage.ES -> "¡Fiera enemiga al lado! Da un paso atrás o hacia el río para escapar."
        JungleLanguage.FR -> "Un prédateur est adjacent ! Reculez vers la rivière pour vous sauver !"
        JungleLanguage.DE -> "Raubtier steht neben dir! Nach hinten oder zum Fluss ausweichen!"
                else -> extra("k096", fallback = "Enemy predator is next to you! Step back towards the river to escape danger!")
}
    }

    val adviceRatFleeBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 老鼠快跑"
        JungleLanguage.EN -> "🛡️ Rat Flee"
        JungleLanguage.JA -> "🛡️ 鼠逃走"
        JungleLanguage.KO -> "🛡️ 쥐 도망"
        JungleLanguage.ES -> "🛡️ Escapar"
        JungleLanguage.FR -> "🛡️ Fuir"
        JungleLanguage.DE -> "🛡️ Flucht"
                else -> extra("k097", fallback = "🛡️ Rat Flee")
}
    }

    val adviceRatFleeForecast: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【鼠】脱离危险区 ➔ 2️⃣ 避开对方捕捉 ➔ 3️⃣ 保全关键棋子"
        JungleLanguage.EN -> "1️⃣ Rat leaves danger zone ➔ 2️⃣ Avoid predator ➔ 3️⃣ Keep piece safe"
        JungleLanguage.JA -> "1️⃣ 鼠が危険域を脱出 ➔ 2️⃣ 強敵の攻撃回避 ➔ 3️⃣ 貴重な戦力を温存"
        JungleLanguage.KO -> "1️⃣ 쥐 위험 구역 탈출 ➔ 2️⃣ 적 공격 회피 ➔ 3️⃣ 전력 보존"
        JungleLanguage.ES -> "1️⃣ Rata sale del peligro ➔ 2️⃣ Esquiva al cazador ➔ 3️⃣ Conserva la pieza"
        JungleLanguage.FR -> "1️⃣ Le Rat s'échappe ➔ 2️⃣ Évite le prédateur ➔ 3️⃣ Préserve la pièce"
        JungleLanguage.DE -> "1️⃣ Ratte entkommt ➔ 2️⃣ Schlag abgewendet ➔ 3️⃣ Figur gerettet"
                else -> extra("k098", fallback = "1️⃣ Rat leaves danger zone ➔ 2️⃣ Avoid predator ➔ 3️⃣ Keep piece safe")
}
    }

    fun advicePieceRetreatHeadline(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🚨【紧急避险·【${piece}】快撤】"
        JungleLanguage.EN -> "🚨【Tactical Retreat: [${piece}]】"
        JungleLanguage.JA -> "🚨【緊急退避！[${piece}]を引く】"
        JungleLanguage.KO -> "🚨【긴급 후퇴: [${piece}] 피신】"
        JungleLanguage.ES -> "🚨【Retirada Táctica: [${piece}]】"
        JungleLanguage.FR -> "🚨【Retraite Tactique : [${piece}]】"
        JungleLanguage.DE -> "🚨【Taktischer Rückzug: [${piece}]】"
                else -> extra("k099", "${piece}", fallback = "🚨【Tactical Retreat: [${piece}]】")
}
    }

    fun advicePieceRetreatDetail(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方大子正虎视眈眈！立刻将【${piece}】转移到安全格子避开锋芒！"
        JungleLanguage.EN -> "Enemy predators are lurking! Move [${piece}] to a safe tile immediately!"
        JungleLanguage.JA -> "敵が狙っています！今すぐ[${piece}]を安全なマスへ退避させましょう！"
        JungleLanguage.KO -> "상위 천적이 노리고 있습니다! [${piece}] 말을 안전한 곳으로 이동하세요!"
        JungleLanguage.ES -> "¡Te acecha un enemigo superior! Mueve [${piece}] a una casilla segura."
        JungleLanguage.FR -> "Un prédateur vous guette ! Mettez [${piece}] en sécurité immédiatement."
        JungleLanguage.DE -> "Stärkerer Gegner lauert! [${piece}] sofort auf sicheres Feld ziehen!"
                else -> extra("k100", "${piece}", fallback = "Enemy predators are lurking! Move [${piece}] to a safe tile immediately!")
}
    }

    val advicePieceRetreatBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🛡️ 紧急避险"
        JungleLanguage.EN -> "🛡️ Evade Danger"
        JungleLanguage.JA -> "🛡️ 緊急退避"
        JungleLanguage.KO -> "🛡️ 위험 회피"
        JungleLanguage.ES -> "🛡️ Esquivar"
        JungleLanguage.FR -> "🛡️ Éviter"
        JungleLanguage.DE -> "🛡️ Ausweichen"
                else -> extra("k101", fallback = "🛡️ Evade Danger")
}
    }

    fun advicePieceRetreatForecast(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】避险撤退 ➔ 2️⃣ 对方扑空 ➔ 3️⃣ 保留子力"
        JungleLanguage.EN -> "1️⃣ [${piece}] retreats ➔ 2️⃣ Enemy strike misses ➔ 3️⃣ Preserve army"
        JungleLanguage.JA -> "1️⃣ [${piece}] 緊急退避 ➔ 2️⃣ 敵の攻撃空振り ➔ 3️⃣ 戦力維持"
        JungleLanguage.KO -> "1️⃣ [${piece}] 후퇴 ➔ 2️⃣ 적 공격 무산 ➔ 3️⃣ 전력 보존"
        JungleLanguage.ES -> "1️⃣ [${piece}] se retira ➔ 2️⃣ Rival falla ataque ➔ 3️⃣ Conserva fuerza"
        JungleLanguage.FR -> "1️⃣ [${piece}] recule ➔ 2️⃣ Attaque adverse déjouée ➔ 3️⃣ Garder la force"
        JungleLanguage.DE -> "1️⃣ [${piece}] weicht aus ➔ 2️⃣ Gegner schlägt ins Leere ➔ 3️⃣ Kraft bewahrt"
                else -> extra("k102", "${piece}", fallback = "1️⃣ [${piece}] retreats ➔ 2️⃣ Enemy strike misses ➔ 3️⃣ Preserve army")
}
    }

    val adviceHuntRiverRatHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐭【水中清障·打通航道】"
        JungleLanguage.EN -> "🐭【Clear River Rat·Open Path】"
        JungleLanguage.JA -> "🐭【水中戦！相手の鼠を捕獲し航路開放】"
        JungleLanguage.KO -> "🐭【수중전! 상대 쥐 포획 및 도하로 개방】"
        JungleLanguage.ES -> "🐭【Despejar Rata en Agua·Abrir Paso】"
        JungleLanguage.FR -> "🐭【Voie Fluviale·Prendre le Rat】"
        JungleLanguage.DE -> "🐭【Flussratte fangen·Weg frei】"
                else -> extra("k103", fallback = "🐭【Clear River Rat·Open Path】")
}
    }

    val adviceHuntRiverRatDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方老鼠潜伏在水中阻挡猛虎跳河！立刻在水中将其吃掉，打通跳河路线！"
        JungleLanguage.EN -> "Enemy Rat blocks the river! Capture it in water to clear the river-jumping path!"
        JungleLanguage.JA -> "相手の鼠が水中で跳河を妨害しています！水中で捕獲して渡河航路を開放しましょう！"
        JungleLanguage.KO -> "상대 쥐가 수중에서 호랑이의 도하를 막고 있습니다! 물속에서 잡아 도하로를 여세요!"
        JungleLanguage.ES -> "¡La rata rival bloquea el río! Captúrala en el agua para despejar el salto fluvial."
        JungleLanguage.FR -> "Le rat adverse bloque le saut ! Capturez-le dans l'eau pour libérer le passage."
        JungleLanguage.DE -> "Gegnerische Ratte blockiert den Sprung! Im Wasser schlagen und Weg freimachen!"
                else -> extra("k104", fallback = "Enemy Rat blocks the river! Capture it in water to clear the river-jumping path!")
}
    }

    val adviceHuntRiverRatBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌊 破除水障"
        JungleLanguage.EN -> "🌊 Clear River"
        JungleLanguage.JA -> "🌊 航路開放"
        JungleLanguage.KO -> "🌊 수로 개방"
        JungleLanguage.ES -> "🌊 Despejar Río"
        JungleLanguage.FR -> "🌊 Voie Libre"
        JungleLanguage.DE -> "🌊 Fluss frei"
                else -> extra("k105", fallback = "🌊 Clear River")
}
    }

    val adviceHuntRiverRatForecast: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【鼠】水中吃掉对方老鼠 ➔ 2️⃣ 解除跳河阻挡 ➔ 3️⃣ 猛虎狮王跃河推进！"
        JungleLanguage.EN -> "1️⃣ Rat captures enemy Rat ➔ 2️⃣ Unblock river jump ➔ 3️⃣ Tiger & Lion leap across!"
        JungleLanguage.JA -> "1️⃣ 鼠が相手の鼠を捕獲 ➔ 2️⃣ 跳河封鎖解除 ➔ 3️⃣ 獅子虎の渡河前進！"
        JungleLanguage.KO -> "1️⃣ 쥐가 상대 쥐 포획 ➔ 2️⃣ 도하 봉쇄 해제 ➔ 3️⃣ 호랑이 사자 도하 전진!"
        JungleLanguage.ES -> "1️⃣ Rata captura rata rival ➔ 2️⃣ Desbloquea salto ➔ 3️⃣ ¡Tigre y León saltan el río!"
        JungleLanguage.FR -> "1️⃣ Le Rat capture le rat rival ➔ 2️⃣ Voie libérée ➔ 3️⃣ Tigre et Lion sautent !"
        JungleLanguage.DE -> "1️⃣ Ratte schlägt Ratte ➔ 2️⃣ Flusssprung frei ➔ 3️⃣ Tiger & Löwe springen über!"
                else -> extra("k106", fallback = "1️⃣ Rat captures enemy Rat ➔ 2️⃣ Unblock river jump ➔ 3️⃣ Tiger & Lion leap across!")
}
    }

    val adviceUnderwaterPursuitHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐭【水下推进·清除水障】"
        JungleLanguage.EN -> "🐭【Underwater Stealth·Pursuit】"
        JungleLanguage.JA -> "🐭【水中前進！相手の鼠を牽制】"
        JungleLanguage.KO -> "🐭【수중 전진! 상대 쥐 압박】"
        JungleLanguage.ES -> "🐭【Persecución Submarina】"
        JungleLanguage.FR -> "🐭【Traque Aquatique】"
        JungleLanguage.DE -> "🐭【Unterwasser-Verfolgung】"
                else -> extra("k107", fallback = "🐭【Underwater Stealth·Pursuit】")
}
    }

    val adviceUnderwaterPursuitDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "调动老鼠向水中对方老鼠靠近，准备清除水障！"
        JungleLanguage.EN -> "Move your Rat closer to the enemy Rat in the river to clear the waterway!"
        JungleLanguage.JA -> "鼠を水中へ進め、相手の鼠を牽制して川を開放する準備をしましょう！"
        JungleLanguage.KO -> "쥐를 움직여 수중의 상대 쥐를 압박하고 수로를 확보하세요!"
        JungleLanguage.ES -> "¡Acerca tu rata al enemigo en el agua para despejar el río!"
        JungleLanguage.FR -> "Rapprochez votre Rat de l'adversaire pour libérer le fleuve !"
        JungleLanguage.DE -> "Ratte im Fluss näher an Gegner heranführen, um den Fluss zu befreien!"
                else -> extra("k108", fallback = "Move your Rat closer to the enemy Rat in the river to clear the waterway!")
}
    }

    val adviceUnderwaterPursuitBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🌊 水下清障"
        JungleLanguage.EN -> "🌊 River Pursuit"
        JungleLanguage.JA -> "🌊 水中前進"
        JungleLanguage.KO -> "🌊 수중 전진"
        JungleLanguage.ES -> "🌊 Despejar"
        JungleLanguage.FR -> "🌊 Poursuite"
        JungleLanguage.DE -> "🌊 Verfolgung"
                else -> extra("k109", fallback = "🌊 River Pursuit")
}
    }

    val adviceUnderwaterPursuitForecast: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【鼠】下水进逼 ➔ 2️⃣ 化解水中阻碍 ➔ 3️⃣ 打通跳河路线"
        JungleLanguage.EN -> "1️⃣ Rat advances in water ➔ 2️⃣ Corner enemy Rat ➔ 3️⃣ Clear river jump lane"
        JungleLanguage.JA -> "1️⃣ 鼠が水中へ前進 ➔ 2️⃣ 相手の鼠を牽制 ➔ 3️⃣ 渡河ルート確保"
        JungleLanguage.KO -> "1️⃣ 쥐 수중 전진 ➔ 2️⃣ 상대 쥐 압박 ➔ 3️⃣ 도하로 확보"
        JungleLanguage.ES -> "1️⃣ Rata avanza en río ➔ 2️⃣ Acorrala a rival ➔ 3️⃣ Abre paso al salto"
        JungleLanguage.FR -> "1️⃣ Le Rat avance dans l'eau ➔ 2️⃣ Bloque le rival ➔ 3️⃣ Prépare le saut"
        JungleLanguage.DE -> "1️⃣ Ratte rückt im Wasser vor ➔ 2️⃣ Gegner bedrängt ➔ 3️⃣ Sprungweg frei"
                else -> extra("k110", fallback = "1️⃣ Rat advances in water ➔ 2️⃣ Corner enemy Rat ➔ 3️⃣ Clear river jump lane")
}
    }

    val adviceProtectElephantHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐱【灵巧捕鼠·护卫神象】"
        JungleLanguage.EN -> "🐱【Guard Elephant·Take Rat】"
        JungleLanguage.JA -> "🐱【象の護衛！鼠を捕獲】"
        JungleLanguage.KO -> "🐱【코끼리 호위! 쥐 포획】"
        JungleLanguage.ES -> "🐱【Capturar Rata·Proteger Elefante】"
        JungleLanguage.FR -> "🐱【Prendre le Rat·Protéger l'Éléphant】"
        JungleLanguage.DE -> "🐱【Ratte fangen·Elefant schützen】"
                else -> extra("k111", fallback = "🐱【Guard Elephant·Take Rat】")
}
    }

    fun adviceProtectElephantDetail(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方老鼠逼近大象！立刻调动【${piece}】将其吃掉，解除大象危机！"
        JungleLanguage.EN -> "Enemy Rat threatens your Elephant! Use [${piece}] to eliminate the Rat!"
        JungleLanguage.JA -> "相手の鼠が象に迫っています！[${piece}]で捕獲して象の危機を救いましょう！"
        JungleLanguage.KO -> "상대 쥐가 코끼리를 노립니다! [${piece}] 말로 즉시 포획하여 위기를 넘기세요!"
        JungleLanguage.ES -> "¡Rata enemiga cerca del Elefante! ¡Usa [${piece}] para atraparla!"
        JungleLanguage.FR -> "Le rat adverse menace l'Éléphant ! Utilisez [${piece}] pour le neutraliser !"
        JungleLanguage.DE -> "Gegnerische Ratte bedroht den Elefanten! Mit [${piece}] Ratte schlagen!"
                else -> extra("k112", "${piece}", fallback = "Enemy Rat threatens your Elephant! Use [${piece}] to eliminate the Rat!")
}
    }

    val adviceProtectElephantBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐱 捕鼠护象"
        JungleLanguage.EN -> "🐱 Guard Elephant"
        JungleLanguage.JA -> "🐱 鼠退治護衛"
        JungleLanguage.KO -> "🐱 코끼리 보호"
        JungleLanguage.ES -> "🐱 Proteger Elefante"
        JungleLanguage.FR -> "🐱 Protéger l'Éléphant"
        JungleLanguage.DE -> "🐱 Elefant beschützen"
                else -> extra("k113", fallback = "🐱 Guard Elephant")
}
    }

    fun adviceProtectElephantForecast(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】吃掉对方老鼠 ➔ 2️⃣ 大象危机解除 ➔ 3️⃣ 大象稳步推进！"
        JungleLanguage.EN -> "1️⃣ [${piece}] captures Rat ➔ 2️⃣ Elephant danger resolved ➔ 3️⃣ Elephant charges freely!"
        JungleLanguage.JA -> "1️⃣ [${piece}] 敵鼠捕獲 ➔ 2️⃣ 象の危機解除 ➔ 3️⃣ 巨象が猛進撃！"
        JungleLanguage.KO -> "1️⃣ [${piece}] 쥐 처치 ➔ 2️⃣ 코끼리 위기 해소 ➔ 3️⃣ 코끼리 거침없는 진격!"
        JungleLanguage.ES -> "1️⃣ [${piece}] captura Rata ➔ 2️⃣ Elefante a salvo ➔ 3️⃣ ¡Elefante imparable!"
        JungleLanguage.FR -> "1️⃣ [${piece}] élimine le Rat ➔ 2️⃣ Danger écarté ➔ 3️⃣ L'Éléphant est inarrêtable !"
        JungleLanguage.DE -> "1️⃣ [${piece}] schlägt Ratte ➔ 2️⃣ Gefahr gebannt ➔ 3️⃣ Elefant stürmt ungehindert vor!"
                else -> extra("k114", "${piece}", fallback = "1️⃣ [${piece}] captures Rat ➔ 2️⃣ Elephant danger resolved ➔ 3️⃣ Elephant charges freely!")
}
    }

    val adviceElephantEscapeHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐘【大象避险·紧急脱离】"
        JungleLanguage.EN -> "🐘【Elephant Evade·Flee Rat】"
        JungleLanguage.JA -> "🐘【巨象脱出！鼠から退避】"
        JungleLanguage.KO -> "🐘【코끼리 피신! 쥐로부터 탈출】"
        JungleLanguage.ES -> "🐘【Escape de Elefante·Evitar Rata】"
        JungleLanguage.FR -> "🐘【Évasion de l'Éléphant】"
        JungleLanguage.DE -> "🐘【Elefant weicht Ratte aus】"
                else -> extra("k115", fallback = "🐘【Elephant Evade·Flee Rat】")
}
    }

    val adviceElephantEscapeDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方老鼠近在咫尺！大象立刻退开脱离危险！"
        JungleLanguage.EN -> "Enemy Rat is adjacent! Retreat Elephant immediately to avoid capture!"
        JungleLanguage.JA -> "相手の鼠が隣にいます！象を一歩引いて危険から逃れましょう！"
        JungleLanguage.KO -> "상대 쥐가 인접했습니다! 코끼리를 즉시 물러나게 하여 위기를 피하세요!"
        JungleLanguage.ES -> "¡La rata enemiga está al lado! ¡Mueve el Elefante para ponerlo a salvo!"
        JungleLanguage.FR -> "Le rat adverse est adjacent ! Reculez l'Éléphant immédiatement !"
        JungleLanguage.DE -> "Ratte steht direkt daneben! Elefant sofort außer Reichweite ziehen!"
                else -> extra("k116", fallback = "Enemy Rat is adjacent! Retreat Elephant immediately to avoid capture!")
}
    }

    val adviceElephantEscapeBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐘 大象避险"
        JungleLanguage.EN -> "🐘 Elephant Flee"
        JungleLanguage.JA -> "🐘 象退避"
        JungleLanguage.KO -> "🐘 코끼리 피신"
        JungleLanguage.ES -> "🐘 Elefante a Salvo"
        JungleLanguage.FR -> "🐘 Éléphant Sauf"
        JungleLanguage.DE -> "🐘 Elefant in Sicherheit"
                else -> extra("k117", fallback = "🐘 Elephant Flee")
}
    }

    val adviceElephantEscapeForecast: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 大象拉开距离 ➔ 2️⃣ 猫狗配合 ➔ 3️⃣ 稳妥吃掉老鼠"
        JungleLanguage.EN -> "1️⃣ Elephant steps back ➔ 2️⃣ Cat/Dog flank ➔ 3️⃣ Eliminate threat"
        JungleLanguage.JA -> "1️⃣ 象が距離を取る ➔ 2️⃣ 猫犬で連携 ➔ 3️⃣ 確実に鼠を捕獲"
        JungleLanguage.KO -> "1️⃣ 코끼리 거리 벌림 ➔ 2️⃣ 고양이·개 연계 ➔ 3️⃣ 쥐 안정적 포획"
        JungleLanguage.ES -> "1️⃣ Elefante se aleja ➔ 2️⃣ Gato/Perro flanquean ➔ 3️⃣ Eliminar rata"
        JungleLanguage.FR -> "1️⃣ L'Éléphant prend distance ➔ 2️⃣ Chat/Chien encerclent ➔ 3️⃣ Neutraliser le rat"
        JungleLanguage.DE -> "1️⃣ Elefant gewinnt Distanz ➔ 2️⃣ Katze/Hund flankieren ➔ 3️⃣ Ratte ausschalten"
                else -> extra("k118", fallback = "1️⃣ Elephant steps back ➔ 2️⃣ Cat/Dog flank ➔ 3️⃣ Eliminate threat")
}
    }

    val adviceFlankRatHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐺【合围老鼠·护卫大象】"
        JungleLanguage.EN -> "🐺【Flank Rat·Protect Elephant】"
        JungleLanguage.JA -> "🐺【鼠包囲！象を守護】"
        JungleLanguage.KO -> "🐺【쥐 포위! 코끼리 호위】"
        JungleLanguage.ES -> "🐺【Acorralar Rata·Guardar Elefante】"
        JungleLanguage.FR -> "🐺【Encercler le Rat·Garder l'Éléphant】"
        JungleLanguage.DE -> "🐺【Ratte umstellen·Elefant decken】"
                else -> extra("k119", fallback = "🐺【Flank Rat·Protect Elephant】")
}
    }

    fun adviceFlankRatDetail(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "调动【${piece}】向对方老鼠配合合围，保护大象！"
        JungleLanguage.EN -> "Move [${piece}] closer to pinch the enemy Rat and keep Elephant safe!"
        JungleLanguage.JA -> "[${piece}]で相手の鼠に接近して包囲網を敷き、象を守りましょう！"
        JungleLanguage.KO -> "[${piece}] 말로 상대 쥐를 압박하여 코끼리를 안전하게 지키세요!"
        JungleLanguage.ES -> "¡Mueve [${piece}] para cortar el paso a la rata y blindar al Elefante!"
        JungleLanguage.FR -> "Avancez [${piece}] pour encercler le rat et sécuriser l'Éléphant !"
        JungleLanguage.DE -> "Mit [${piece}] die Ratte stellen und den Elefanten absichern!"
                else -> extra("k120", "${piece}", fallback = "Move [${piece}] closer to pinch the enemy Rat and keep Elephant safe!")
}
    }

    val adviceFlankRatBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🐺 合围老鼠"
        JungleLanguage.EN -> "🐺 Flank Rat"
        JungleLanguage.JA -> "🐺 鼠包囲"
        JungleLanguage.KO -> "🐺 쥐 포위"
        JungleLanguage.ES -> "🐺 Acorralar"
        JungleLanguage.FR -> "🐺 Encercler"
        JungleLanguage.DE -> "🐺 Umstellen"
                else -> extra("k121", fallback = "🐺 Flank Rat")
}
    }

    fun adviceFlankRatForecast(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】合围老鼠 ➔ 2️⃣ 逼退老鼠 ➔ 3️⃣ 护卫大象"
        JungleLanguage.EN -> "1️⃣ [${piece}] corners Rat ➔ 2️⃣ Force Rat back ➔ 3️⃣ Guard Elephant"
        JungleLanguage.JA -> "1️⃣ [${piece}] 包囲 ➔ 2️⃣ 相手の鼠を後退させる ➔ 3️⃣ 象を護衛"
        JungleLanguage.KO -> "1️⃣ [${piece}] 포위 ➔ 2️⃣ 상대 쥐 격퇴 ➔ 3️⃣ 코끼리 수호"
        JungleLanguage.ES -> "1️⃣ [${piece}] acorrala a rata ➔ 2️⃣ Rata retrocede ➔ 3️⃣ Elefante a salvo"
        JungleLanguage.FR -> "1️⃣ [${piece}] cerne le rat ➔ 2️⃣ Fait fuir le rival ➔ 3️⃣ Éléphant protégé"
        JungleLanguage.DE -> "1️⃣ [${piece}] bedrängt Ratte ➔ 2️⃣ Ratte weicht zurück ➔ 3️⃣ Elefant sicher"
                else -> extra("k122", "${piece}", fallback = "1️⃣ [${piece}] corners Rat ➔ 2️⃣ Force Rat back ➔ 3️⃣ Guard Elephant")
}
    }

    fun adviceProfitableTradeHeadline(piece: String, cap: String, isRatElephant: Boolean): String {
        return if (isRatElephant) {
            return when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "⚡️【棋局大赚·以鼠换象】"
            JungleLanguage.EN -> "⚡️【High-Value Trade: Rat for Elephant!】"
            JungleLanguage.JA -> "⚡️【超好手！鼠で敵巨象を相討ち】"
            JungleLanguage.KO -> "⚡️【대이득! 쥐로 코끼리 교환】"
            JungleLanguage.ES -> "⚡️【¡Gran Canje: Rata por Elefante!】"
            JungleLanguage.FR -> "⚡️【Échange Royal : Rat contre Éléphant !】"
            JungleLanguage.DE -> "⚡️【Genialer Tausch: Ratte gegen Elefant!】"
                        else -> extra("k123", fallback = "⚡️【High-Value Trade: Rat for Elephant!】")
}
        } else {
            return when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "⚡️【巧妙兑子·以${piece}换${cap}】"
            JungleLanguage.EN -> "⚡️【Favorable Trade: [${piece}] for [${cap}]】"
            JungleLanguage.JA -> "⚡️【有利な交換！[${piece}]で[${cap}]を取る】"
            JungleLanguage.KO -> "⚡️【유리한 교환: [${piece}]로 [${cap}] 포획】"
            JungleLanguage.ES -> "⚡️【Intercambio Favorable: [${piece}] por [${cap}]】"
            JungleLanguage.FR -> "⚡️【Échange Favorable : [${piece}] contre [${cap}]】"
            JungleLanguage.DE -> "⚡️【Günstiger Abtausch: [${piece}] gegen [${cap}]】"
                        else -> extra("k124", "${piece}", "${cap}", fallback = "⚡️【Favorable Trade: [${piece}] for [${cap}]】")
}
        }
    }

    fun adviceProfitableTradeDetail(cap: String, netProfit: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "吃掉【${cap}】后虽会被反吃，但我方用小换大，净赚 +${netProfit} 子力优势，大赚！"
        JungleLanguage.EN -> "Trading [${cap}] will invite counter-attack, but you gain +${netProfit} net army advantage!"
        JungleLanguage.JA -> "[${cap}]捕獲後に反撃を受けますが、戦力差 +${netProfit} の大幅黒字交換です！"
        JungleLanguage.KO -> "[${cap}]을 잡은 후 반격을 받지만, 전투력 +${netProfit} 이득인 훌륭한 교환입니다!"
        JungleLanguage.ES -> "¡Aunque contraataquen tras comer [${cap}], ganas +${netProfit} de ventaja táctica!"
        JungleLanguage.FR -> "Capturer [${cap}] provoquera une riposte, mais vous gagnez +${netProfit} en valeur !"
        JungleLanguage.DE -> "Das Schlagen von [${cap}] bringt Gegenangriff, aber +${netProfit} taktischen Vorteil!"
                else -> extra("k125", "${cap}", "${netProfit}", fallback = "Trading [${cap}] will invite counter-attack, but you gain +${netProfit} net army advantage!")
}
    }

    fun adviceProfitableTradeBadge(netProfit: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🟣 净赚+${netProfit}"
        JungleLanguage.EN -> "🟣 Gain +${netProfit}"
        JungleLanguage.JA -> "🟣 得+${netProfit}"
        JungleLanguage.KO -> "🟣 이득+${netProfit}"
        JungleLanguage.ES -> "🟣 Gana +${netProfit}"
        JungleLanguage.FR -> "🟣 Gain +${netProfit}"
        JungleLanguage.DE -> "🟣 Gewinn+${netProfit}"
                else -> extra("k126", "${netProfit}", fallback = "🟣 Gain +${netProfit}")
}
    }

    val enemyStrongPiece: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方棋子"
        JungleLanguage.EN -> "Enemy"
        JungleLanguage.JA -> "相手の駒"
        JungleLanguage.KO -> "상대 말"
        JungleLanguage.ES -> "Fiera rival"
        JungleLanguage.FR -> "Fauve ennemi"
        JungleLanguage.DE -> "Gegner"
                else -> extra("k127", fallback = "Enemy")
}
    }

    fun adviceProfitableTradeForecast(piece: String, cap: String, capVal: Int, oppKiller: String, pieceVal: Int, netProfit: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】吃【${cap}】(+${capVal}) ➔ 2️⃣ 对方【${oppKiller}】吃【${piece}】(-${pieceVal}) ➔ 3️⃣ 我方净赚 +${netProfit} 子力优势！"
        JungleLanguage.EN -> "1️⃣ [${piece}] eats [${cap}] (+${capVal}) ➔ 2️⃣ Opponent [${oppKiller}] eats [${piece}] (-${pieceVal}) ➔ 3️⃣ Net gain +${netProfit}!"
        JungleLanguage.JA -> "1️⃣ [${piece}]が[${cap}]を捕獲 (+${capVal}) ➔ 2️⃣ 敵[${oppKiller}]が反撃 (-${pieceVal}) ➔ 3️⃣ 差引 +${netProfit} の大勝利！"
        JungleLanguage.KO -> "1️⃣ [${piece}]로 [${cap}] 잡음 (+${capVal}) ➔ 2️⃣ 적 [${oppKiller}] 반격 (-${pieceVal}) ➔ 3️⃣ 순수 +${netProfit} 이득!"
        JungleLanguage.ES -> "1️⃣ [${piece}] come [${cap}] (+${capVal}) ➔ 2️⃣ Rival [${oppKiller}] contraataca (-${pieceVal}) ➔ 3️⃣ ¡Ganancia neta +${netProfit}!"
        JungleLanguage.FR -> "1️⃣ [${piece}] prend [${cap}] (+${capVal}) ➔ 2️⃣ L'adversaire riposte (-${pieceVal}) ➔ 3️⃣ Gain net +${netProfit} !"
        JungleLanguage.DE -> "1️⃣ [${piece}] schlägt [${cap}] (+${capVal}) ➔ 2️⃣ Gegnertausch [${oppKiller}] (-${pieceVal}) ➔ 3️⃣ Netto-Vorteil +${netProfit}!"
                else -> extra("k128", "${piece}", "${cap}", "${capVal}", "${oppKiller}", "${piece}", "${pieceVal}", "${netProfit}", fallback = "1️⃣ [${piece}] eats [${cap}] (+${capVal}) ➔ 2️⃣ Opponent [${oppKiller}] eats [${piece}] (-${pieceVal}) ➔ 3️⃣ Net gain +${netProfit}!")
}
    }

    val adviceBadTradeHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "⚠️【亏本兑子·不建议走】"
        JungleLanguage.EN -> "⚠️【Unfavorable Trade·Caution】"
        JungleLanguage.JA -> "⚠️【損な交換！非推奨】"
        JungleLanguage.KO -> "⚠️【손해 교환! 비추천】"
        JungleLanguage.ES -> "⚠️【Intercambio Desfavorable】"
        JungleLanguage.FR -> "⚠️【Échange Désavantageux】"
        JungleLanguage.DE -> "⚠️【Verlustreicher Abtausch】"
                else -> extra("k129", fallback = "⚠️【Unfavorable Trade·Caution】")
}
    }

    fun adviceBadTradeDetail(cap: String, loss: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "吃掉【${cap}】后会被反吃，损失 ${loss} 点子力！"
        JungleLanguage.EN -> "Capturing [${cap}] leads to losing valuable piece, net loss -${loss}!"
        JungleLanguage.JA -> "[${cap}]を捕獲すると反撃され、-${loss} の戦力損失になります！"
        JungleLanguage.KO -> "[${cap}]을 잡은 후 반격당해 -${loss} 손해가 발생합니다!"
        JungleLanguage.ES -> "¡Comer [${cap}] causará contraataque y pérdida de -${loss}!"
        JungleLanguage.FR -> "Prendre [${cap}] mènera à une riposte avec perte de -${loss} !"
        JungleLanguage.DE -> "Das Schlagen von [${cap}] führt zu Gegenangriff und Verlust von -${loss}!"
                else -> extra("k130", "${cap}", "${loss}", fallback = "Capturing [${cap}] leads to losing valuable piece, net loss -${loss}!")
}
    }

    val adviceBadTradeBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "⚠️ 亏损兑子"
        JungleLanguage.EN -> "⚠️ Loss Trade"
        JungleLanguage.JA -> "⚠️ 損失交換"
        JungleLanguage.KO -> "⚠️ 손해 교환"
        JungleLanguage.ES -> "⚠️ Mal Canje"
        JungleLanguage.FR -> "⚠️ Mauvais Troc"
        JungleLanguage.DE -> "⚠️ Verlust-Zug"
                else -> extra("k131", fallback = "⚠️ Loss Trade")
}
    }

    fun adviceBadTradeForecast(cap: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 吃【${cap}】 ➔ 2️⃣ 我方被反吃 ➔ 3️⃣ 损失子力"
        JungleLanguage.EN -> "1️⃣ Eat [${cap}] ➔ 2️⃣ Countered ➔ 3️⃣ Net army loss"
        JungleLanguage.JA -> "1️⃣ [${cap}] 捕獲 ➔ 2️⃣ 反撃を受ける ➔ 3️⃣ 戦力低下"
        JungleLanguage.KO -> "1️⃣ [${cap}] 포획 ➔ 2️⃣ 반격당함 ➔ 3️⃣ 전력 손실"
        JungleLanguage.ES -> "1️⃣ Come [${cap}] ➔ 2️⃣ Contraataque ➔ 3️⃣ Pérdida táctica"
        JungleLanguage.FR -> "1️⃣ Prendre [${cap}] ➔ 2️⃣ Contre-attaqué ➔ 3️⃣ Perte nette"
        JungleLanguage.DE -> "1️⃣ [${cap}] schlagen ➔ 2️⃣ Ausgeschaltet ➔ 3️⃣ Punkteverlust"
                else -> extra("k132", "${cap}", fallback = "1️⃣ Eat [${cap}] ➔ 2️⃣ Countered ➔ 3️⃣ Net army loss")
}
    }

    fun adviceFreeCaptureHeadline(cap: String, isJumpRiver: Boolean): String {
        return if (isJumpRiver) {
            return when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "🌊【飞河巧妙夺取·吃掉${cap}】"
            JungleLanguage.EN -> "🌊【River Jump Strike: Capture ${cap}】"
            JungleLanguage.JA -> "🌊【渡河急襲！無傷で[${cap}]捕獲】"
            JungleLanguage.KO -> "🌊【도하 급습! [${cap}] 무손실 포획】"
            JungleLanguage.ES -> "🌊【Salto Fluvial: Captura a ${cap}】"
            JungleLanguage.FR -> "🌊【Frappe par Saut : Capture ${cap}】"
            JungleLanguage.DE -> "🌊【Flusssprung-Schlag: ${cap} schlagen】"
                        else -> extra("k133", "${cap}", fallback = "🌊【River Jump Strike: Capture ${cap}】")
}
        } else {
            return when (currentLanguage ) {
            JungleLanguage.ZH_HANS -> "👑【巧妙夺取·吃掉${cap}】"
            JungleLanguage.EN -> "👑【Free Capture: Take [${cap}]】"
            JungleLanguage.JA -> "👑【無傷撃破！[${cap}]を捕獲】"
            JungleLanguage.KO -> "👑【무손실 포획: [${cap}] 잡기】"
            JungleLanguage.ES -> "👑【Captura Gratuita: Come [${cap}]】"
            JungleLanguage.FR -> "👑【Capture Sans Risque : Prendre [${cap}]】"
            JungleLanguage.DE -> "👑【Verlustfreier Schlag: ${cap} fangen】"
                        else -> extra("k134", "${cap}", fallback = "👑【Free Capture: Take [${cap}]】")
}
        }
    }

    fun adviceFreeCaptureDetail(piece: String, cap: String, value: Int): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "用【${piece}】吃掉对方【${cap}】后我方绝对安全，净得 +${value} 点子力优势！"
        JungleLanguage.EN -> "Use [${piece}] to take [${cap}] safely! You gain free +${value} army value!"
        JungleLanguage.JA -> "[${piece}]で[${cap}]を捕獲後も安全！無傷で +${value} の戦力獲得！"
        JungleLanguage.KO -> "[${piece}]로 적 [${cap}]을 잡은 후 완전히 안전합니다! +${value} 이득!"
        JungleLanguage.ES -> "¡Usa [${piece}] para comer [${cap}] sin peligro! Ganas +${value} gratis."
        JungleLanguage.FR -> "Capturez [${cap}] avec [${piece}] en toute sécurité ! +${value} net !"
        JungleLanguage.DE -> "Mit [${piece}] [${cap}] gefahrlos schlagen! Freier Gewinn von +${value}!"
                else -> extra("k135", "${piece}", "${cap}", "${value}", fallback = "Use [${piece}] to take [${cap}] safely! You gain free +${value} army value!")
}
    }

    fun adviceFreeCaptureBadge(cap: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "👑 无损吃${cap}"
        JungleLanguage.EN -> "👑 Free ${cap}"
        JungleLanguage.JA -> "👑 ${cap}無傷捕獲"
        JungleLanguage.KO -> "👑 ${cap} 무료포획"
        JungleLanguage.ES -> "👑 Come ${cap}"
        JungleLanguage.FR -> "👑 Prendre ${cap}"
        JungleLanguage.DE -> "👑 ${cap} schlagen"
                else -> extra("k136", "${cap}", fallback = "👑 Free ${cap}")
}
    }

    fun adviceFreeCaptureForecast(piece: String, cap: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "1️⃣ 我方【${piece}】吃掉【${cap}】 ➔ 2️⃣ 对方防守受挫 ➔ 3️⃣ 扩大优势！"
        JungleLanguage.EN -> "1️⃣ [${piece}] captures [${cap}] safely ➔ 2️⃣ Enemy line breaks ➔ 3️⃣ Total control!"
        JungleLanguage.JA -> "1️⃣ [${piece}]が無傷で[${cap}]捕獲 ➔ 2️⃣ 相手の防衛線崩壊 ➔ 3️⃣ 圧倒的優勢！"
        JungleLanguage.KO -> "1️⃣ [${piece}] 무손실 포획 ➔ 2️⃣ 상대 방어선 붕괴 ➔ 3️⃣ 압도적 우위!"
        JungleLanguage.ES -> "1️⃣ [${piece}] captura [${cap}] seguro ➔ 2️⃣ Defensa rival rota ➔ 3️⃣ ¡Control total!"
        JungleLanguage.FR -> "1️⃣ [${piece}] prend [${cap}] sans danger ➔ 2️⃣ Ligne ennemie brisée ➔ 3️⃣ Domination !"
        JungleLanguage.DE -> "1️⃣ [${piece}] schlägt [${cap}] sicher ➔ 2️⃣ Gegnertruppe wankt ➔ 3️⃣ Totale Dominanz!"
                else -> extra("k137", "${piece}", "${cap}", fallback = "1️⃣ [${piece}] captures [${cap}] safely ➔ 2️⃣ Enemy line breaks ➔ 3️⃣ Total control!")
}
    }

    val adviceAssaultDenHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🏰【直取兽穴·锁定胜局】"
        JungleLanguage.EN -> "🏰【Den Assault·Final Move】"
        JungleLanguage.JA -> "🏰【敵本陣到達！勝利の一手】"
        JungleLanguage.KO -> "🏰【진영 돌파! 최종 입수】"
        JungleLanguage.ES -> "🏰【Entrar a la Guarida·Victoria】"
        JungleLanguage.FR -> "🏰【Entrée dans le Repaire·Victoire】"
        JungleLanguage.DE -> "🏰【Höhlen-Besetzung·Siegzug】"
                else -> extra("k138", fallback = "🏰【Den Assault·Final Move】")
}
    }

    val adviceAssaultDenDetail: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "对方大本营就在眼前！稳步走入大本营锁定胜局！"
        JungleLanguage.EN -> "Enemy Den is right ahead! Step in to secure immediate victory!"
        JungleLanguage.JA -> "相手の本陣は目の前です！堂々と突入して勝利を決めましょう！"
        JungleLanguage.KO -> "상대 진영이 바로 앞입니다! 진입하여 승리를 확정하세요!"
        JungleLanguage.ES -> "¡La guarida rival está a tiro! ¡Entra y sentencia la partida!"
        JungleLanguage.FR -> "La tanière adverse est à portée ! Entrez pour sceller la victoire !"
        JungleLanguage.DE -> "Gegnerische Höhle liegt direkt vor dir! Eintreten und Sieg sichern!"
                else -> extra("k139", fallback = "Enemy Den is right ahead! Step in to secure immediate victory!")
}
    }

    val adviceAssaultDenBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🏆 进驻兽穴"
        JungleLanguage.EN -> "🏆 Enter Den"
        JungleLanguage.JA -> "🏆 本陣到達"
        JungleLanguage.KO -> "🏆 진영 진입"
        JungleLanguage.ES -> "🏆 Entrar Guarida"
        JungleLanguage.FR -> "🏆 Entrer"
        JungleLanguage.DE -> "🏆 Höhle betreten"
                else -> extra("k140", fallback = "🏆 Enter Den")
}
    }

    val adviceApproachDenHeadline: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "⚡️【步步为营·逼近兽穴】"
        JungleLanguage.EN -> "⚡️【Strategic Advance·Approach Den】"
        JungleLanguage.JA -> "⚡️【陣形推進！本陣へ接近】"
        JungleLanguage.KO -> "⚡️【진형 전진! 진영 압박】"
        JungleLanguage.ES -> "⚡️【Avance Estratégico·Hacia Guarida】"
        JungleLanguage.FR -> "⚡️【Avancée Stratégique·Vers Repaire】"
        JungleLanguage.DE -> "⚡️【Strategischer Vorstoß·Höhle nah】"
                else -> extra("k141", fallback = "⚡️【Strategic Advance·Approach Den】")
}
    }

    fun adviceApproachDenDetail(piece: String): String {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "【${piece}】已深入对方区域！继续推进！"
        JungleLanguage.EN -> "[${piece}] penetrated opponent zone! Keep pressing forward!"
        JungleLanguage.JA -> "[${piece}]が相手陣地へ切り込みました！このまま前進！"
        JungleLanguage.KO -> "[${piece}] 말이 상대 진영으로 진입했습니다! 전속 전진!"
        JungleLanguage.ES -> "¡[${piece}] ha penetrado en zona rival! ¡Sigue avanzando!"
        JungleLanguage.FR -> "[${piece}] a percé les lignes adverses ! Continuez d'avancer !"
        JungleLanguage.DE -> "[${piece}] ist im gegnerischen Bereich! Weiter vorrücken!"
                else -> extra("k142", "${piece}", fallback = "[${piece}] penetrated opponent zone! Keep pressing forward!")
}
    }

    val adviceApproachDenBadge: String
        get() {
        return when (currentLanguage ) {
        JungleLanguage.ZH_HANS -> "🎯 逼近兽穴"
        JungleLanguage.EN -> "🎯 Approach Den"
        JungleLanguage.JA -> "🎯 本陣接近"
        JungleLanguage.KO -> "🎯 진영 접근"
        JungleLanguage.ES -> "🎯 Hacia Guarida"
        JungleLanguage.FR -> "🎯 Vers Repaire"
        JungleLanguage.DE -> "🎯 Höhle nah"
                else -> extra("k143", fallback = "🎯 Approach Den")
}
    }

    // MARK: - 走步攻略与战术卡片 UI 纯正本地化

    val selectedPieceInstruction: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "💡 点击高亮绿圈走子，或点击其他棋子查看特异技能\n运筹帷幄 · 智勇双全 · 决胜千里"
            JungleLanguage.EN -> "💡 Tap green circles to move, or other pieces to view skills\nStrategic Vision · Tactical Mastery · Victorious Play"
            JungleLanguage.DE -> "💡 Grüne Kreise antippen zum Ziehen, oder Tiere für Regeln wählen\nWeitsicht · Taktische Meisterschaft · Überlegener Sieg"
            JungleLanguage.FR -> "💡 Touchez les cercles verts pour bouger, ou un fauve pour ses règles\nVision Stratégique · Maîtrise Tactique · Vers la Victoire"
            JungleLanguage.ES -> "💡 Toca círculos verdes para mover, u otras piezas para ver reglas\nVisión Estratégica · Dominio Táctico · Hacia la Victoria"
            JungleLanguage.JA -> "💡 緑の丸をタップして移動、他の駒をタップしてルールを確認\n深謀遠慮 · 智勇兼備 · 必勝の手筋"
            JungleLanguage.KO -> "💡 녹색 원을 탭하여 이동하거나 다른 말을 탭하여 규칙을 확인하세요\n심모원려 · 지용겸비 · 필승의 한 수"
                    else -> extra("k144", fallback = "💡 Tap green circles to move, or other pieces to view skills\nStrategic Vision · Tactical Mastery · Victorious Play")
}

    val tacticalMotto: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "运筹帷幄 · 决胜千里"
            JungleLanguage.EN -> "Strategic Vision · Tactical Victory"
            JungleLanguage.DE -> "Taktische Weitsicht · Sicherer Sieg"
            JungleLanguage.FR -> "Vision Stratégique · Victoire Tactique"
            JungleLanguage.ES -> "Visión Estratégica · Victoria Táctica"
            JungleLanguage.JA -> "深謀遠慮 · 必勝の手筋"
            JungleLanguage.KO -> "심모원려 · 결승천리"
                    else -> extra("k145", fallback = "Strategic Vision · Tactical Victory")
}

    val depth3DefaultMotto: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "洞悉先机 · 步步为营"
            JungleLanguage.EN -> "Foresee Moves · Advance Strategically"
            JungleLanguage.DE -> "Taktische Weitsicht · Schritt für Schritt"
            JungleLanguage.FR -> "Anticiper chaque coup · Pas à pas"
            JungleLanguage.ES -> "Anticipar jugadas · Paso a paso"
            JungleLanguage.JA -> "先見の明 · 着実に歩を進める"
            JungleLanguage.KO -> "선견지명 · 한 걸음씩 착실히"
                    else -> extra("k146", fallback = "Foresee Moves · Advance Strategically")
}

    val aiThinkingText: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "智谋大师正在缜密思考对策..."
            JungleLanguage.EN -> "Grandmaster is calculating tactics..."
            JungleLanguage.DE -> "Großmeister überlegt nächsten Zug..."
            JungleLanguage.FR -> "Le Grand Maître calcule la riposte..."
            JungleLanguage.ES -> "Gran maestro calculando tácticas..."
            JungleLanguage.JA -> "AIが最善手を綿密に推演中..."
            JungleLanguage.KO -> "AI가 최선의 수를 정밀 계산 중..."
                    else -> extra("k147", fallback = "Grandmaster is calculating tactics...")
}

    val aiRealtimeBadge: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "AI 实时演算"
            JungleLanguage.EN -> "AI Realtime"
            JungleLanguage.DE -> "AI Echtzeit"
            JungleLanguage.FR -> "IA Direct"
            JungleLanguage.ES -> "IA Directo"
            JungleLanguage.JA -> "AI リアルタイム"
            JungleLanguage.KO -> "AI 실시간 연산"
                    else -> extra("k148", fallback = "AI Realtime")
}

    val waitingMoveHint: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "落子后将在此实时展示 3 步大师级战术推演全流程"
            JungleLanguage.EN -> "Make a move to see 3-step master tactical deduction"
            JungleLanguage.DE -> "Nach dem Zug wird hier die 3-Schritte-Taktik angezeigt"
            JungleLanguage.FR -> "Jouez un coup pour voir la déduction en 3 étapes"
            JungleLanguage.ES -> "Mueve una pieza para ver la deducción en 3 pasos"
            JungleLanguage.JA -> "着手後に3手の戦術推演プロセスをここに表示します"
            JungleLanguage.KO -> "착수 후 3단계 전술 추론 과정이 실시간 표시됩니다"
                    else -> extra("k149", fallback = "Make a move to see 3-step master tactical deduction")
}

    val tacticalDeepSearchHint: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "💡 运筹帷幄 · 智勇双全 · 决胜千里\n每一步均经过多分支深度博弈推演评估"
            JungleLanguage.EN -> "💡 Strategic Vision · Tactical Mastery\nEvery move is evaluated via deep minimax game tree"
            JungleLanguage.DE -> "💡 Taktische Weitsicht · Höchste Meisterschaft\nJeder Zug wird durch tiefe Spielbaumanalyse berechnet"
            JungleLanguage.FR -> "💡 Vision Stratégique · Maîtrise Tactique\nChaque coup est évalué par déduction approfondie"
            JungleLanguage.ES -> "💡 Visión Estratégica · Gran Maestría\nCada jugada es evaluada con análisis profundo"
            JungleLanguage.JA -> "💡 深謀遠慮 · 智勇兼備 · 必勝の手筋\n全手順を多分岐の深層ゲーム木で評価"
            JungleLanguage.KO -> "💡 심모원려 · 지용겸비 · 필승의 한 수\n모든 수는 심층 탐색을 통해 최적화됩니다"
                    else -> extra("k150", fallback = "💡 Strategic Vision · Tactical Mastery\nEvery move is evaluated via deep minimax game tree")
}

    fun moveCountLabel(count: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "第${count}步"
        JungleLanguage.EN -> "M${count}"
        JungleLanguage.JA -> "${count}手目"
        JungleLanguage.KO -> "${count}수"
        JungleLanguage.ES -> "T${count}"
        JungleLanguage.FR -> "C${count}"
        JungleLanguage.DE -> "Z${count}"
            else -> extra("k151", "${count}", fallback = "M${count}")
}

    val soundToggleAccessibility: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "切换音效"
            JungleLanguage.EN -> "Toggle Sound"
            JungleLanguage.JA -> "サウンド切替"
            JungleLanguage.KO -> "사운드 전환"
            JungleLanguage.ES -> "Alternar sonido"
            JungleLanguage.FR -> "Activer/Couper le son"
            JungleLanguage.DE -> "Ton umschalten"
                    else -> extra("k152", fallback = "Toggle Sound")
}

    fun pvpShieldBannerText(player: String, pieceName: String): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "🛡️ ${player}【神兽天降】：【${pieceName}】已回防大本营咽喉要道！"
        JungleLanguage.EN -> "🛡️ ${player} [Guardian Teleport]: [${pieceName}] defended the home den gate!"
        JungleLanguage.JA -> "🛡️ ${player}【神獣防衛ワープ】：[${pieceName}]が自陣要所へ回防！"
        JungleLanguage.KO -> "🛡️ ${player} 【수호신 소환】：[${pieceName}] 진영 요충지 방어!"
        JungleLanguage.ES -> "🛡️ ${player} [Guardia]: ¡[${pieceName}] defiende la guarida!"
        JungleLanguage.FR -> "🛡️ ${player} [Garde] : [${pieceName}] défend la tanière !"
        JungleLanguage.DE -> "🛡️ ${player} [Wächter]: [${pieceName}] schützt die Höhle!"
            else -> extra("k153", "${player}", "${pieceName}", fallback = "🛡️ ${player} [Guardian Teleport]: [${pieceName}] defended the home den gate!")
}

    fun pvpFrenzyBannerText(player: String): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "✨ ${player}启动【妙手越级】：2回合内可越级捕食对方棋子！"
        JungleLanguage.EN -> "✨ ${player} [Master Leap]: Can capture higher ranks for 2 turns!"
        JungleLanguage.JA -> "✨ ${player}【妙手跳躍】：2ターンの間、格上の駒も捕獲可能！"
        JungleLanguage.KO -> "✨ ${player} 【묘수 도약】：2턴 동안 상위 말 포획 가능!"
        JungleLanguage.ES -> "✨ ${player} [Salto Magistral]: ¡Captura rangos superiores 2 turnos!"
        JungleLanguage.FR -> "✨ ${player} [Saut Magistral] : Capture supérieure pendant 2 tours !"
        JungleLanguage.DE -> "✨ ${player} [Meister-Sprung]: Schlägt höhere Ränge für 2 Züge!"
            else -> extra("k154", "${player}", fallback = "✨ ${player} [Master Leap]: Can capture higher ranks for 2 turns!")
}

    fun pvpFreezeBannerText(player: String, pieceName: String): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "❄️ ${player}启动【寒冰禁锢】：对手【${pieceName}】被冰封 1 回合！"
        JungleLanguage.EN -> "❄️ ${player} [Frost Freeze]: Opponent's [${pieceName}] frozen for 1 turn!"
        JungleLanguage.JA -> "❄️ ${player}【氷霜結界】：相手の[${pieceName}]が1ターン氷結！"
        JungleLanguage.KO -> "❄️ ${player} 【빙결 결계】：상대 [${pieceName}] 1턴 빙결!"
        JungleLanguage.ES -> "❄️ ${player} [Congelación]: ¡[${pieceName}] rival congelado 1 turno!"
        JungleLanguage.FR -> "❄️ ${player} [Gel] : [${pieceName}] adverse gelé 1 tour !"
        JungleLanguage.DE -> "❄️ ${player} [Frost]: Gegnerischer [${pieceName}] 1 Zug eingefroren!"
            else -> extra("k155", "${player}", "${pieceName}", fallback = "❄️ ${player} [Frost Freeze]: Opponent's [${pieceName}] frozen for 1 turn!")
}

    fun freezeThawedSkipBanner(skippedPlayer: String): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "❄️ ${skippedPlayer}因主力冰封无路可走，跳过本回合后寒冰融化！"
        JungleLanguage.EN -> "❄️ $skippedPlayer has no unfrozen moves — turn skipped and ice thawed!"
        JungleLanguage.JA -> "❄️ ${skippedPlayer}は氷結で動けずパスし、氷が解けました！"
        JungleLanguage.KO -> "❄️ $skippedPlayer 빙결로 이동 불가 — 턴을 넘기고 빙결이 해제됩니다!"
        JungleLanguage.ES -> "❄️ $skippedPlayer sin jugadas por congelación — ¡turno saltado y deshielo!"
        JungleLanguage.FR -> "❄️ $skippedPlayer gelé sans coup légal — tour passé et dégel !"
        JungleLanguage.DE -> "❄️ $skippedPlayer eingefroren ohne Zug — Zug übersprungen & aufgetaut!"
            else -> extra("k156", "${skippedPlayer}", fallback = "❄️ $skippedPlayer has no unfrozen moves — turn skipped and ice thawed!")
}

    val drawTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🤝 双方和棋"
            JungleLanguage.EN -> "🤝 Draw"
            JungleLanguage.JA -> "🤝 引き分け"
            JungleLanguage.KO -> "🤝 무승부"
            JungleLanguage.ES -> "🤝 Empate"
            JungleLanguage.FR -> "🤝 Match nul"
            JungleLanguage.DE -> "🤝 Unentschieden"
                    else -> extra("k157", fallback = "🤝 Draw")
}

    val drawReasonRepetition: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "三次重复局面或连续60回合无吃子进取，依规判和！"
            JungleLanguage.EN -> "Game drawn by threefold repetition or 120-ply non-progress rule."
            JungleLanguage.JA -> "同一局面の3回繰り返し（千日手）または120手進展なしにより引き分け！"
            JungleLanguage.KO -> "동일 국면 3회 반복 또는 120수 무진전으로 무승부 처리됩니다."
            JungleLanguage.ES -> "Tablas por triple repetición o 120 jugadas sin progreso."
            JungleLanguage.FR -> "Partie nulle par triple répétition ou 120 demi-coups sans progrès."
            JungleLanguage.DE -> "Remis durch dreimalige Stellungswiederholung oder 120 Halbzüge ohne Fortschritt."
                    else -> extra("k158", fallback = "Game drawn by threefold repetition or 120-ply non-progress rule.")
}

    val winByCaptureDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "全歼敌军动物，彻底掌控丛林！"
            JungleLanguage.EN -> "Eliminated all opposing animals!"
            JungleLanguage.JA -> "相手のコマをすべて捕獲して勝利！"
            JungleLanguage.KO -> "상대방의 모든 동물을 포획하여 승리했습니다!"
            JungleLanguage.ES -> "¡Capturaste todas las piezas rivales!"
            JungleLanguage.FR -> "Toutes les pièces adverses ont été capturées !"
            JungleLanguage.DE -> "Alle gegnerischen Tiere geschlagen!"
                    else -> extra("k159", fallback = "Eliminated all opposing animals!")
}

    val winByStalemateDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "对手无路可走，围困获胜！"
            JungleLanguage.EN -> "Opponent has no legal moves left (stalemate win)!"
            JungleLanguage.JA -> "相手が動けなくなり詰み（ステイルメイト）勝利！"
            JungleLanguage.KO -> "상대가 둘 수 있는 수가 없어 승리했습니다!"
            JungleLanguage.ES -> "¡El rival se quedó sin movimientos legales!"
            JungleLanguage.FR -> "L'adversaire n'a plus aucun coup légal !"
            JungleLanguage.DE -> "Der Gegner hat keine gültigen Züge mehr!"
                    else -> extra("k160", fallback = "Opponent has no legal moves left (stalemate win)!")
}

    val ruleTrapDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🪤 陷阱规则：动物踏入敌方陷阱后战力归零，任意敌子皆可捕食（从敌陷阱向外普通攻击亦受削弱）。"
            JungleLanguage.EN -> "🪤 Traps: Any animal on an enemy trap loses its rank (becomes vulnerable to all enemy pieces and weakened on normal outward attacks)."
            JungleLanguage.JA -> "🪤 罠（わな）：相手の罠に入ると戦力が0になり、相手のどの駒にも捕獲されます。"
            JungleLanguage.KO -> "🪤 함정 규칙: 상대 함정에 들어가면 서열이 0이 되어 어떤 적 말에게도 잡힐 수 있습니다."
            JungleLanguage.ES -> "🪤 Trampas: En la trampa rival, la pieza pierde su rango y puede ser capturada por cualquiera."
            JungleLanguage.FR -> "🪤 Pièges : Sur un piège ennemi, la force tombe à 0 et toute pièce adverse peut capturer."
            JungleLanguage.DE -> "🪤 Fallen: Auf gegnerischen Fallen sinkt die Stärke auf 0 – jedes feindliche Tier kann schlagen."
                    else -> extra("k161", fallback = "🪤 Traps: Any animal on an enemy trap loses its rank (becomes vulnerable to all enemy pieces and weakened on normal outward attacks).")
}

    val ruleSkillShieldDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🛡️ 神兽天降（每局1次）：立即召回强力棋子空降己方前哨咽喉点回防兽穴。"
            JungleLanguage.EN -> "🛡️ Guardian Teleport (1/game): Teleports a strong defender back to your home den gate."
            JungleLanguage.JA -> "🛡️ 神獣ワープ（1局1回）：主力駒を自陣の要所へ瞬時に帰還させ防衛します。"
            JungleLanguage.KO -> "🛡️ 수호신 소환（국당 1회）：아군 수비수를 진영 요충지로 즉시 귀환시킵니다."
            JungleLanguage.ES -> "🛡️ Guardia (1/partida): Teletransporta un defensor clave a la entrada de tu guarida."
            JungleLanguage.FR -> "🛡️ Garde (1/partie) : Téléporte un défenseur clé devant votre tanière."
            JungleLanguage.DE -> "🛡️ Wächter-Teleport (1x/Spiel): Teleportiert einen starken Verteidiger vor die eigene Höhle."
                    else -> extra("k162", fallback = "🛡️ Guardian Teleport (1/game): Teleports a strong defender back to your home den gate.")
}

    val ruleSkillFrenzyDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "✨ 妙手越级（每局1次）：持续2回合，我方棋子可无视等级压制越级捕食强敌。"
            JungleLanguage.EN -> "✨ Master Leap (1/game): For 2 turns, your pieces can capture higher-ranked enemies."
            JungleLanguage.JA -> "✨ 妙手跳躍（1局1回）：2ターンの間、格上の敵駒も捕獲可能になります。"
            JungleLanguage.KO -> "✨ 묘수 도약（국당 1회）：2턴 동안 상위 서열 적 말도 포획할 수 있습니다."
            JungleLanguage.ES -> "✨ Salto Magistral (1/partida): Durante 2 turnos puedes capturar piezas de rango superior."
            JungleLanguage.FR -> "✨ Saut Magistral (1/partie) : Pendant 2 tours, capturez des pièces de rang supérieur."
            JungleLanguage.DE -> "✨ Meister-Sprung (1x/Spiel): Erlaubt 2 Züge lang das Schlagen ranghöherer Figuren."
                    else -> extra("k163", fallback = "✨ Master Leap (1/game): For 2 turns, your pieces can capture higher-ranked enemies.")
}

    val ruleSkillFreezeDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "❄️ 寒冰禁锢（每局1次）：冻结敌方最具威胁的主力棋子1回合使其无法行动。"
            JungleLanguage.EN -> "❄️ Frost Freeze (1/game): Freezes the opponent's strongest threatening piece for 1 turn."
            JungleLanguage.JA -> "❄️ 氷霜結界（1局1回）：相手の主力駒を1ターン凍結し移動不可にします。"
            JungleLanguage.KO -> "❄️ 빙결 결계（국당 1회）：상대의 핵심 위협 말을 1턴 동안 동결합니다."
            JungleLanguage.ES -> "❄️ Congelación (1/partida): Congela 1 turno a la pieza rival más peligrosa."
            JungleLanguage.FR -> "❄️ Gel (1/partie) : Gèle la pièce ennemie la plus menaçante pendant 1 tour."
            JungleLanguage.DE -> "❄️ Frost (1x/Spiel): Friert die gefährlichste gegnerische Figur für 1 Zug ein."
                    else -> extra("k164", fallback = "❄️ Frost Freeze (1/game): Freezes the opponent's strongest threatening piece for 1 turn.")
}

    val ruleDrawDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🤝 困毙与和棋：非冰封状态下无子可动判负；相同局面重复3次或连续60回合无吃子判和。"
            JungleLanguage.EN -> "🤝 Stalemate & Draw: Having no legal moves (when unfrozen) loses; threefold repetition or 120 plies without capture is a draw."
            JungleLanguage.JA -> "🤝 詰みと千日手：氷結以外で合法手がないと敗北；同一局面3回・120手無捕獲は引き分け。"
            JungleLanguage.KO -> "🤝 외통과 무승부: 비동결 상태에서 둘 수가 없으면 패배, 3회 반복·120수 무포획 시 무승부입니다."
            JungleLanguage.ES -> "🤝 Bloqueo y Tablas: Sin jugadas legales (sin hielo) pierdes; triple repetición o 120 jugadas sin captura es empate."
            JungleLanguage.FR -> "🤝 Pat et Nulle : Sans coup légal (hors gel), défaite ; triple répétition ou 120 coups sans prise font nulle."
            JungleLanguage.DE -> "🤝 Zugzwang & Remis: Keine legalen Züge (ohne Frost) bedeuten Niederlage; 3x Wiederholung oder 120 Züge ohne Schlag = Remis."
                    else -> extra("k165", fallback = "🤝 Stalemate & Draw: Having no legal moves (when unfrozen) loses; threefold repetition or 120 plies without capture is a draw.")
}

    // ── v2.0 Play Hub, 38-Level Progression & Battle Mode ─────────────────────

    val playHubSubtitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "38 阶丛林段位挑战 · 竞技对战 & 智能研习"
            JungleLanguage.EN -> "38-Level Jungle Challenge · Ranked Battle & Study"
            JungleLanguage.JA -> "全38段階ランク挑戦・真剣勝負 & 学習モード"
            JungleLanguage.KO -> "38단계 정글 랭크 도전 · 대전 & 학습 모드"
            JungleLanguage.ES -> "Desafío de 38 Niveles · Batalla y Aprendizaje"
            JungleLanguage.FR -> "Défi 38 Niveaux · Combat Classé & Apprentissage"
            JungleLanguage.DE -> "38-Stufen-Herausforderung · Kampf & Lernmodus"
                    else -> extra("k166", fallback = "38-Level Jungle Challenge · Ranked Battle & Study")
}

    val playNowBtn: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "PLAY"
            JungleLanguage.EN, JungleLanguage.JA, JungleLanguage.KO -> "PLAY"
            JungleLanguage.ES -> "JUGAR"
            JungleLanguage.FR -> "JOUER"
            JungleLanguage.DE -> "SPIELEN"
                    else -> extra("k167", fallback = "PLAY")
}

    val battleModeTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "⚔️ 对战模式"
            JungleLanguage.EN -> "⚔️ Battle Mode"
            JungleLanguage.JA -> "⚔️ バトルモード"
            JungleLanguage.KO -> "⚔️ 대전 모드"
            JungleLanguage.ES -> "⚔️ Modo Batalla"
            JungleLanguage.FR -> "⚔️ Mode Combat"
            JungleLanguage.DE -> "⚔️ Kampfmodus"
                    else -> extra("k168", fallback = "⚔️ Battle Mode")
}

    val battleModeDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "禁止悔棋 · 自己独立下 · 共 8 个免费提示灯泡"
            JungleLanguage.EN -> "No Undo · Play On Your Own · 8 Free Hint Bulbs"
            JungleLanguage.JA -> "待った禁止・自力対局・無料ヒント電球 8個"
            JungleLanguage.KO -> "무르기 금지 · 실전 대국 · 무료 힌트 전구 8개"
            JungleLanguage.ES -> "Sin deshacer · Juega solo · 8 bombillas gratis"
            JungleLanguage.FR -> "Sans annuler · Jouez seul · 8 ampoules gratuites"
            JungleLanguage.DE -> "Kein Zurück · Allein spielen · 8 Gratis-Tipps"
                    else -> extra("k169", fallback = "No Undo · Play On Your Own · 8 Free Hint Bulbs")
}

    val battleModeTag: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "段位闯关"
            JungleLanguage.EN -> "Ranked"
            JungleLanguage.JA -> "真剣勝負"
            JungleLanguage.KO -> "랭크전"
            JungleLanguage.ES -> "Rango"
            JungleLanguage.FR -> "Classé"
            JungleLanguage.DE -> "Rangliste"
                    else -> extra("k170", fallback = "Ranked")
}

    val learningModeTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🎓 学习模式"
            JungleLanguage.EN -> "🎓 Learning Mode"
            JungleLanguage.JA -> "🎓 学習モード"
            JungleLanguage.KO -> "🎓 학습 모드"
            JungleLanguage.ES -> "🎓 Modo Aprendizaje"
            JungleLanguage.FR -> "🎓 Mode Apprentissage"
            JungleLanguage.DE -> "🎓 Lernmodus"
                    else -> extra("k171", fallback = "🎓 Learning Mode")
}

    val learningModeDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "保留完整辅助 · 实时推演 / 帮我走 / 危步提示"
            JungleLanguage.EN -> "Full Assist · Live Forecast / Best Move / Danger Alerts"
            JungleLanguage.JA -> "フルサポート・先読み / 最善手 / 危険警告"
            JungleLanguage.KO -> "전체 보조 · 수읽기 / 추천 수 / 위험 경고"
            JungleLanguage.ES -> "Asistencia total · Cálculo / Mejor jugada / Alertas"
            JungleLanguage.FR -> "Aide complète · Calcul / Meilleur coup / Alertes"
            JungleLanguage.DE -> "Volle Hilfe · Vorschau / Bester Zug / Warnungen"
                    else -> extra("k172", fallback = "Full Assist · Live Forecast / Best Move / Danger Alerts")
}

    val learningModeTag: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "经典版"
            JungleLanguage.EN -> "Classic"
            JungleLanguage.JA -> "クラシック"
            JungleLanguage.KO -> "클래식"
            JungleLanguage.ES -> "Clásico"
            JungleLanguage.FR -> "Classique"
            JungleLanguage.DE -> "Klassik"
                    else -> extra("k173", fallback = "Classic")
}

    val levelProgressHeader: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "当前出战等级"
            JungleLanguage.EN -> "Selected Level"
            JungleLanguage.JA -> "現在の挑戦レベル"
            JungleLanguage.KO -> "현재 도전 레벨"
            JungleLanguage.ES -> "Nivel seleccionado"
            JungleLanguage.FR -> "Niveau sélectionné"
            JungleLanguage.DE -> "Gewählte Stufe"
                    else -> extra("k174", fallback = "Selected Level")
}

    val levelSelectTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "全部 38 个段位关卡"
            JungleLanguage.EN -> "All 38 Battle Levels"
            JungleLanguage.JA -> "全 38 ステージ一覧"
            JungleLanguage.KO -> "전체 38단계 레벨"
            JungleLanguage.ES -> "Los 38 Niveles"
            JungleLanguage.FR -> "Les 38 Niveaux"
            JungleLanguage.DE -> "Alle 38 Stufen"
                    else -> extra("k175", fallback = "All 38 Battle Levels")
}

    fun levelClearedCountText(cleared: Int): String {
        val clamped = cleared.coerceIn(0, 38)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "已通关 $clamped / 38 关"
            JungleLanguage.EN -> "Cleared $clamped / 38"
            JungleLanguage.JA -> "クリア済み $clamped / 38"
            JungleLanguage.KO -> "클리어 $clamped / 38"
            JungleLanguage.ES -> "Completados $clamped / 38"
            JungleLanguage.FR -> "Terminés $clamped / 38"
            JungleLanguage.DE -> "Geschafft $clamped / 38"
                    else -> extra("k176", "${clamped}", fallback = "Cleared $clamped / 38")
}
    }

    val levelLockedMsg: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "通关上一关后解锁"
            JungleLanguage.EN -> "Win previous level to unlock"
            JungleLanguage.JA -> "前のレベルをクリアで解放"
            JungleLanguage.KO -> "이전 레벨 승리 시 잠금 해제"
            JungleLanguage.ES -> "Gana el nivel anterior para desbloquear"
            JungleLanguage.FR -> "Gagnez le niveau précédent pour débloquer"
            JungleLanguage.DE -> "Vorherige Stufe gewinnen zum Freischalten"
                    else -> extra("k177", fallback = "Win previous level to unlock")
}

    val currentBadge: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "出战"
            JungleLanguage.EN -> "Active"
            JungleLanguage.JA -> "挑戦中"
            JungleLanguage.KO -> "도전"
            JungleLanguage.ES -> "Activo"
            JungleLanguage.FR -> "Actif"
            JungleLanguage.DE -> "Aktiv"
                    else -> extra("k178", fallback = "Active")
}

    fun hintBulbFraction(count: Int): String = if (count <= 8) "$count/8" else "$count"

    fun freeHintBulbsBanner(count: Int): String {
        val frac = hintBulbFraction(count)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "免费灯泡: $frac"
            JungleLanguage.EN -> "Free Bulbs: $frac"
            JungleLanguage.JA -> "無料電球: $frac"
            JungleLanguage.KO -> "무료 전구: $frac"
            JungleLanguage.ES -> "Bombillas: $frac"
            JungleLanguage.FR -> "Ampoules: $frac"
            JungleLanguage.DE -> "Tipps: $frac"
                    else -> extra("k179", "${frac}", fallback = "Free Bulbs: $frac")
}
    }

    fun battleHintBulbBtn(count: Int): String {
        val frac = hintBulbFraction(count)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "💡 帮我走 ($frac)"
            JungleLanguage.EN -> "💡 Hint ($frac)"
            JungleLanguage.JA -> "💡 ヒント ($frac)"
            JungleLanguage.KO -> "💡 힌트 ($frac)"
            JungleLanguage.ES -> "💡 Pista ($frac)"
            JungleLanguage.FR -> "💡 Indice ($frac)"
            JungleLanguage.DE -> "💡 Tipp ($frac)"
                    else -> extra("k180", "${frac}", fallback = "💡 Hint ($frac)")
}
    }

    val battleHintActiveBtn: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "✨ 帮我走这一步"
            JungleLanguage.EN -> "✨ Execute Hint"
            JungleLanguage.JA -> "✨ この手を指す"
            JungleLanguage.KO -> "✨ 추천 수 두기"
            JungleLanguage.ES -> "✨ Jugar pista"
            JungleLanguage.FR -> "✨ Jouer l'indice"
            JungleLanguage.DE -> "✨ Tipp ausführen"
                    else -> extra("k181", fallback = "✨ Execute Hint")
}

    val battleNoUndoBadge: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🚫 无悔棋"
            JungleLanguage.EN -> "🚫 No Undo"
            JungleLanguage.JA -> "🚫 待ったなし"
            JungleLanguage.KO -> "🚫 무르기 불가"
            JungleLanguage.ES -> "🚫 Sin deshacer"
            JungleLanguage.FR -> "🚫 Sans annuler"
            JungleLanguage.DE -> "🚫 Kein Zurück"
                    else -> extra("k182", fallback = "🚫 No Undo")
}

    val battleIndependentPrompt: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "对战模式已关闭自动提示与悔棋，请靠自己落子！可用免费灯泡 (共8个) 求助单步。"
            JungleLanguage.EN -> "Battle Mode disables undo and auto-hints. Think for yourself, or spend 1 of 8 free Hint Bulbs for a single turn."
            JungleLanguage.JA -> "バトルモードでは待った・自動ヒント無効。自力で指すか、無料電球(計8個)を1つ使って1手ヒントを得られます。"
            JungleLanguage.KO -> "대전 모드에서는 무르기와 자동 힌트가 꺼집니다. 직접 두거나 무료 전구(총 8개)로 한 수 도움을 받으세요."
            JungleLanguage.ES -> "Modo Batalla sin deshacer ni pistas automáticas. Juega por tu cuenta o usa 1 de las 8 bombillas gratis."
            JungleLanguage.FR -> "Mode Combat sans annulation ni aide auto. Jouez seul ou utilisez 1 des 8 ampoules gratuites."
            JungleLanguage.DE -> "Kampfmodus ohne Zurücknehmen & Auto-Tipps. Spiele allein oder nutze 1 der 8 Gratis-Tipps."
                    else -> extra("k183", fallback = "Battle Mode disables undo and auto-hints. Think for yourself, or spend 1 of 8 free Hint Bulbs for a single turn.")
}

    fun battleHintRevealedBanner(moveText: String): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "💡 本回合灯泡已解锁建议：$moveText（可点「帮我走这一步」）"
        JungleLanguage.EN -> "💡 Hint unlocked for this turn: $moveText (tap Execute Hint or play it yourself)"
        JungleLanguage.JA -> "💡 このターンのヒント：$moveText（「この手を指す」で実行可能）"
        JungleLanguage.KO -> "💡 이번 턴 힌트 활성화: $moveText ('추천 수 두기' 또는 직접 이동)"
        JungleLanguage.ES -> "💡 Pista desbloqueada: $moveText (toca Jugar pista o muévela tú)"
        JungleLanguage.FR -> "💡 Indice débloqué : $moveText (touchez Jouer l'indice ou jouez)"
        JungleLanguage.DE -> "💡 Tipp für diesen Zug: $moveText (auf Tipp ausführen tippen)"
            else -> extra("k184", "${moveText}", fallback = "💡 Hint unlocked for this turn: $moveText (tap Execute Hint or play it yourself)")
}

    val noHintBulbsRemainingMsg: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "免费灯泡已全部用完 (0/8)，请全神贯注靠自己赢下对局！"
            JungleLanguage.EN -> "All 8 free hint bulbs used (0/8). Rely on your own skill now!"
            JungleLanguage.JA -> "無料電球を使い切りました (0/8)。ここからは自力で勝負しましょう！"
            JungleLanguage.KO -> "무료 전구 8개를 모두 사용했습니다 (0/8). 이제 실력으로 승부하세요!"
            JungleLanguage.ES -> "Usaste las 8 bombillas gratis (0/8). ¡Ahora confía en tu estrategia!"
            JungleLanguage.FR -> "Les 8 ampoules gratuites sont épuisées (0/8). À vous de jouer !"
            JungleLanguage.DE -> "Alle 8 Gratis-Tipps verbraucht (0/8). Jetzt zählt dein eigenes Können!"
                    else -> extra("k185", fallback = "All 8 free hint bulbs used (0/8). Rely on your own skill now!")
}

    val backToPlayHubLabel: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "大厅"
            JungleLanguage.EN -> "Hub"
            JungleLanguage.JA -> "ホーム"
            JungleLanguage.KO -> "로비"
            JungleLanguage.ES -> "Inicio"
            JungleLanguage.FR -> "Accueil"
            JungleLanguage.DE -> "Menü"
                    else -> extra("k186", fallback = "Hub")
}

    fun battleAiLabel(level: Int): String = "Lv.$level ${levelTitle(level)}"

    val battlePvpLabel: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "双人对战 · 无悔棋"
            JungleLanguage.EN -> "2P Battle · No Undo"
            JungleLanguage.JA -> "2人対戦 · 待った禁止"
            JungleLanguage.KO -> "2인 대전 · 무르기 금지"
            JungleLanguage.ES -> "2J Batalla · Sin deshacer"
            JungleLanguage.FR -> "2J Combat · Sans annuler"
            JungleLanguage.DE -> "2S Kampf · Kein Zurück"
                    else -> extra("k187", fallback = "2P Battle · No Undo")
}

    fun nextLevelBtn(nextLevel: Int): String {
        val clamped = nextLevel.coerceIn(1, 38)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "挑战 Lv.$clamped"
            JungleLanguage.EN -> "Next: Lv.$clamped"
            JungleLanguage.JA -> "次へ Lv.$clamped"
            JungleLanguage.KO -> "다음 Lv.$clamped"
            JungleLanguage.ES -> "Siguiente Lv.$clamped"
            JungleLanguage.FR -> "Suivant Lv.$clamped"
            JungleLanguage.DE -> "Nächste Lv.$clamped"
                    else -> extra("k188", "${clamped}", fallback = "Next: Lv.$clamped")
}
    }

    fun levelUnlockedToast(newLevel: Int): String {
        val title = levelTitle(newLevel)
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🎉 段位晋升！已解锁 Lv.$newLevel「$title」"
            JungleLanguage.EN -> "🎉 Rank Up! Unlocked Lv.$newLevel $title"
            JungleLanguage.JA -> "🎉 昇格！Lv.$newLevel「$title」解放"
            JungleLanguage.KO -> "🎉 승급! Lv.$newLevel「$title」해금"
            JungleLanguage.ES -> "🎉 ¡Subiste de rango! Lv.$newLevel $title"
            JungleLanguage.FR -> "🎉 Rang supérieur ! Lv.$newLevel $title"
            JungleLanguage.DE -> "🎉 Aufstieg! Lv.$newLevel $title freigeschaltet"
                    else -> extra("k189", "${newLevel}", "${title}", fallback = "🎉 Rank Up! Unlocked Lv.$newLevel $title")
}
    }

    val all38ClearedToast: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🏆 至高荣耀！你已通关全部 38 个等级成为终极兽王！"
            JungleLanguage.EN -> "🏆 Supreme Glory! You conquered all 38 Jungle Chess levels!"
            JungleLanguage.JA -> "🏆 最高栄誉！全38レベルを制覇し究極の獣王となりました！"
            JungleLanguage.KO -> "🏆 최고 영예! 전체 38단계를 정복한 궁극의 야수왕입니다!"
            JungleLanguage.ES -> "🏆 ¡Gloria Suprema! ¡Superaste los 38 niveles del Ajedrez Animal!"
            JungleLanguage.FR -> "🏆 Gloire Suprême ! Vous avez vaincu les 38 niveaux !"
            JungleLanguage.DE -> "🏆 Höchster Ruhm! Alle 38 Stufen bezwungen!"
                    else -> extra("k190", fallback = "🏆 Supreme Glory! You conquered all 38 Jungle Chess levels!")
}

    val ruleBattleModeDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "⚔️ 对战与 38 关：包含 Lv.1～Lv.38 渐进段位。对战模式禁止悔棋并隐藏自动提示，需独立对弈；全账号共享 8 个免费提示灯泡，点击即可获得单步最佳建议。"
            JungleLanguage.EN -> "⚔️ Battle & 38 Levels: Climb Lv.1–Lv.38! Battle Mode disables Undo and auto-hints for pure play; includes 8 free Hint Bulbs total for emergency 1-turn guidance."
            JungleLanguage.JA -> "⚔️ バトル＆38段階：Lv.1〜38に挑む真剣勝負モードでは待った・自動ヒントが無効。合計8個の無料ヒント電球を要所で活用できます。"
            JungleLanguage.KO -> "⚔️ 대전 & 38레벨: Lv.1~38까지 도전하세요! 대전 모드에서는 무르기와 자동 힌트가 비활성화되며 총 8개의 무료 힌트 전구가 제공됩니다."
            JungleLanguage.ES -> "⚔️ Batalla y 38 Niveles: Sube del Nv.1 al 38 sin deshacer ni auto-pistas. Incluye 8 bombillas gratis en total para ayudas puntuales."
            JungleLanguage.FR -> "⚔️ Combat & 38 Niveaux : Grimpez du Nv.1 au 38 sans annuler ni aide auto. Comprend 8 ampoules gratuites au total."
            JungleLanguage.DE -> "⚔️ Kampf & 38 Stufen: Steige von St.1 bis 38 ohne Zurück & Auto-Hilfe. Enthält insgesamt 8 kostenlose Tipp-Lampen."
                    else -> extra("k191", fallback = "⚔️ Battle & 38 Levels: Climb Lv.1–Lv.38! Battle Mode disables Undo and auto-hints for pure play; includes 8 free Hint Bulbs total for emergency 1-turn guidance.")
}

    fun levelTitle(level: Int): String {
        val clamped = level.coerceIn(1, 38)
        val zhHans = listOf(
            "初探丛林", "灵鼠探路", "灵猫初醒", "幽狼试爪", "孤狼巡夜",
            "疾风猎犬", "赤焰战犬", "暗影猎豹", "奔雷猎豹", "青铜兽卫",
            "斑斓猛虎", "啸林虎将", "赤鬃雄狮", "狮王近卫", "丛林策士",
            "白银统领", "重甲战象", "踏岳巨象", "迷雾渡河", "陷阱大师",
            "黄金前锋", "百兽教头", "秘境猎手", "疾雷奔袭", "铁血统帅",
            "绝境守望", "翡翠棋圣", "御前谋臣", "紫金虎尊", "苍穹狮皇",
            "神象督军", "深算鬼才", "钻石宗师", "无双棋豪", "九霄战尊",
            "皇室御守", "半神棋魂", "终极兽王"
        )
        val en = listOf(
            "Jungle Novice", "Scout Rat", "Agile Cat", "Wolf Cub", "Prowling Wolf",
            "Swift Dog", "Blaze Hound", "Shadow Leopard", "Thunder Leopard", "Bronze Guardian",
            "Striped Tiger", "Roaring Tiger", "Flame Lion", "Lion Warden", "Jungle Tactician",
            "Silver Commander", "Armored Elephant", "Mountain Elephant", "River Strategist", "Trap Master",
            "Gold Vanguard", "Beast Instructor", "Relic Hunter", "Storm Striker", "Iron Marshal",
            "Citadel Sentinel", "Emerald Sage", "Royal Advisor", "Imperial Tiger", "Sky Lion Lord",
            "Mammoth Warlord", "Deep Mastermind", "Diamond Grandmaster", "Peerless Master", "Celestial Champion",
            "Sovereign Keeper", "Demi-God Mind", "Ultimate Beast King"
        )
        val ja = listOf(
            "密林見習い", "斥候ネズミ", "敏捷なネコ", "若きオオカミ", "夜巡り狼",
            "疾風イヌ", "炎の番犬", "影ヒョウ", "迅雷ヒョウ", "青銅守護",
            "斑トラ", "咆哮トラ将", "紅蓮ライオン", "獅子の近衛", "密林の策士",
            "白銀司令", "重装ゾウ", "巨岳ゾウ", "渡河の知将", "罠の達人",
            "黄金先鋒", "百獣師範", "秘境ハンター", "雷撃奇襲", "鉄血元帥",
            "絶境の番人", "翡翠棋聖", "王宮参謀", "紫金虎尊", "蒼穹獅皇",
            "神象督軍", "深謀鬼才", "ダイヤ宗師", "無双名人", "九霄覇者",
            "王城守護神", "半神の棋魂", "究極獣王"
        )
        val ko = listOf(
            "정글 입문자", "정찰 쥐", "날렵한 고양이", "새끼 늑대", "밤의 늑대",
            "질풍 사냥개", "불꽃 투견", "그림자 표범", "번개 표범", "청동 수호자",
            "줄무늬 호랑이", "포효 호장", "붉은 갈기 사자", "사자 근위병", "정글 책사",
            "실버 사령관", "중갑 코끼리", "거산 코끼리", "도하 전략가", "함정 장인",
            "골드 선봉장", "백수 교관", "유적 사냥꾼", "폭풍 기습자", "철혈 원수",
            "절벽 파수꾼", "에메랄드 기성", "왕실 참모", "자금 호존", "창공 사자황",
            "신상 도독", "심산 귀재", "다이아 종사", "무쌍 고수", "구천 패자",
            "황실 수호신", "반신 기혼", "궁극의 야수왕"
        )
        val es = listOf(
            "Novato", "Rata Exploradora", "Gato Ágil", "Lobo Joven", "Lobo Nocturno",
            "Perro Veloz", "Sabueso Ígneo", "Leopardo Sombra", "Leopardo Trueno", "Guardián Bronce",
            "Tigre Rayado", "Tigre Rugiente", "León Carmesí", "Escolta León", "Táctico Selva",
            "Comandante Plata", "Elefante Blindado", "Elefante Colosal", "Estratega Río", "Maestro Trampas",
            "Vanguardia Oro", "Instructor Bestias", "Cazador Reliquias", "Asalto Tormenta", "Mariscal Hierro",
            "Centinela Real", "Sabio Esmeralda", "Consejero Real", "Tigre Imperial", "Señor León",
            "Caudillo Mamut", "Genio Profundo", "Gran Maestro", "Maestro Sin Par", "Campeón Celeste",
            "Guardián Soberano", "Mente Semidiós", "Rey Bestia Final"
        )
        val fr = listOf(
            "Novice Jungle", "Rat Éclaireur", "Chat Agile", "Louveteau", "Loup Rôdeur",
            "Chien Vif", "Limier Ardent", "Léopard Ombre", "Léopard Foudre", "Gardien Bronze",
            "Tigre Rayé", "Tigre Rugissant", "Lion Pourpre", "Garde Lion", "Tacticien Jungle",
            "Commandant Argent", "Éléphant Blindé", "Éléphant Monts", "Maître Rivière", "Maître Pièges",
            "Avant-Garde Or", "Instructeur", "Chasseur Reliques", "Frappe Orage", "Maréchal Fer",
            "Sentinelle Citadelle", "Sage Émeraude", "Conseiller Royal", "Tigre Impérial", "Roi Lion Ciel",
            "Seigneur Mammouth", "Génie Profond", "Grand Maître", "Maître Hors Pair", "Champion Céleste",
            "Gardien Souverain", "Esprit Demi-Dieu", "Roi Bête Ultime"
        )
        val de = listOf(
            "Neuling", "Späher-Ratte", "Flinke Katze", "Wolfsjunges", "Nachtwolf",
            "Flinker Hund", "Glut-Jagdhund", "Schatten-Leopard", "Donner-Leopard", "Bronze-Wächter",
            "Streifen-Tiger", "Brüll-Tiger", "Flammen-Löwe", "Löwen-Wache", "Dschungel-Taktiker",
            "Silber-Kommandeur", "Panzer-Elefant", "Berg-Elefant", "Fluss-Stratege", "Fallen-Meister",
            "Gold-Vorhut", "Bestien-Lehrer", "Relikt-Jäger", "Sturm-Angreifer", "Eisen-Marschall",
            "Zitadellen-Wächter", "Smaragd-Weiser", "Kron-Berater", "Kaiser-Tiger", "Himmels-Löwe",
            "Mammut-Kriegsherr", "Tiefes Genie", "Diamant-Großmeister", "Meister Ohne Gleichen", "Himmels-Champion",
            "Kron-Hüter", "Halbgott-Geist", "Ultimativer König"
        )
        val idx = clamped - 1
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> zhHans[idx]
            JungleLanguage.EN -> en[idx]
            JungleLanguage.JA -> ja[idx]
            JungleLanguage.KO -> ko[idx]
            JungleLanguage.ES -> es[idx]
            JungleLanguage.FR -> fr[idx]
            JungleLanguage.DE -> de[idx]
                else -> extra("lv_$clamped", fallback = en[idx])
}
    }

    fun levelOrderSubtitle(baseRating: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "我方基准战力 $baseRating · 由弱到强递增"
        JungleLanguage.EN -> "Base Power $baseRating · Weak → Strong"
        JungleLanguage.JA -> "基準戦力 $baseRating · 弱→強順"
        JungleLanguage.KO -> "기준 전투력 $baseRating · 약→강 순"
        JungleLanguage.ES -> "Poder base $baseRating · Débil → Fuerte"
        JungleLanguage.FR -> "Force base $baseRating · Faible → Fort"
        JungleLanguage.DE -> "Basisstärke $baseRating · Schwach → Stark"
            else -> extra("k192", "${baseRating}", fallback = "Base Power $baseRating · Weak → Strong")
}

    fun levelPowerShortBadge(aiRating: Int, scoreGap: Int): String {
        val gapStr = if (scoreGap >= 0) "+$scoreGap" else "$scoreGap"
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "战力$aiRating ($gapStr)"
            JungleLanguage.EN, JungleLanguage.ES, JungleLanguage.FR, JungleLanguage.DE -> "⚡$aiRating ($gapStr)"
            JungleLanguage.JA -> "戦力$aiRating ($gapStr)"
            JungleLanguage.KO -> "전투$aiRating ($gapStr)"
                    else -> "⚡$aiRating ($gapStr)"
}
    }

    fun battlePowerDeltaBadge(aiRating: Int, scoreGap: Int): String {
        val gapStr = if (scoreGap >= 0) "+$scoreGap" else "$scoreGap"
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "对手战力 $aiRating · 分差 $gapStr"
            JungleLanguage.EN -> "AI $aiRating · Gap $gapStr"
            JungleLanguage.JA -> "相手 $aiRating · 差 $gapStr"
            JungleLanguage.KO -> "상대 $aiRating · 격차 $gapStr"
            JungleLanguage.ES -> "IA $aiRating · Dif $gapStr"
            JungleLanguage.FR -> "IA $aiRating · Écart $gapStr"
            JungleLanguage.DE -> "KI $aiRating · Diff $gapStr"
                    else -> extra("k193", "${aiRating}", "${gapStr}", fallback = "AI $aiRating · Gap $gapStr")
}
    }

    fun battleCoinsBarText(total: Int, round: Int, streak: Int = 0): String {
        val streakTag = when {
            streak >= 3 -> " 🔥×2"
            streak == 2 -> " 🔥×1.5"
            else -> ""
        }
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "金币: $total · 本局 +$round$streakTag"
            JungleLanguage.EN -> "Coins: $total · +$round$streakTag"
            JungleLanguage.JA -> "コイン: $total · 今局 +$round$streakTag"
            JungleLanguage.KO -> "코인: $total · +$round$streakTag"
            JungleLanguage.ES -> "Monedas: $total · +$round$streakTag"
            JungleLanguage.FR -> "Pièces : $total · +$round$streakTag"
            JungleLanguage.DE -> "Münzen: $total · +$round$streakTag"
                    else -> extra("k194", "${total}", "${round}", "${streakTag}", fallback = "Coins: $total · +$round$streakTag")
}
    }

    fun totalCoinsBadge(total: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "累计金币 $total"
        JungleLanguage.EN -> "Coins $total"
        JungleLanguage.JA -> "コイン $total"
        JungleLanguage.KO -> "코인 $total"
        JungleLanguage.ES -> "Monedas $total"
        JungleLanguage.FR -> "Pièces $total"
        JungleLanguage.DE -> "Münzen $total"
            else -> extra("k195", "${total}", fallback = "Coins $total")
}

    fun victoryCoinsSummary(round: Int, total: Int, chestBonus: Int = 0, streak: Int = 0): String {
        val multSuffix = when {
            streak >= 3 -> " 🔥×2"
            streak == 2 -> " 🔥×1.5"
            else -> ""
        }
        if (chestBonus > 0) {
            return when (currentLanguage) {
                JungleLanguage.ZH_HANS -> "本局 +$round（含宝箱 +$chestBonus$multSuffix）· 余额 $total"
                JungleLanguage.EN -> "Round +$round (Chest +$chestBonus$multSuffix) · Coins $total"
                JungleLanguage.JA -> "今局 +$round（宝箱 +$chestBonus$multSuffix）· 所持 $total"
                JungleLanguage.KO -> "이번 판 +$round (상자 +$chestBonus$multSuffix) · 보유 $total"
                JungleLanguage.ES -> "Partida +$round (Cofre +$chestBonus$multSuffix) · Total $total"
                JungleLanguage.FR -> "Partie +$round (Coffre +$chestBonus$multSuffix) · Total $total"
                JungleLanguage.DE -> "Runde +$round (Truhe +$chestBonus$multSuffix) · Gesamt $total"
                            else -> extra("k196", "${round}", "${chestBonus}", "${multSuffix}", "${total}", fallback = "Round +$round (Chest +$chestBonus$multSuffix) · Coins $total")
}
        }
        return when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "本局吃子 +$round 金币 · 余额 $total 金币"
            JungleLanguage.EN -> "Round +$round Coins · Coins $total"
            JungleLanguage.JA -> "今局 +$round コイン · 所持 $total コイン"
            JungleLanguage.KO -> "이번 판 +$round 코인 · 보유 $total 코인"
            JungleLanguage.ES -> "Esta partida +$round · Total $total"
            JungleLanguage.FR -> "Cette partie +$round · Total $total"
            JungleLanguage.DE -> "Diese Runde +$round · Gesamt $total"
                    else -> extra("k197", "${round}", "${total}", fallback = "Round +$round Coins · Coins $total")
}
    }

    val coinsDialogTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "金币工坊与战绩"
            JungleLanguage.EN -> "Coins Workshop & Stats"
            JungleLanguage.JA -> "コイン工房・戦績"
            JungleLanguage.KO -> "코인 공방 & 기록"
            JungleLanguage.ES -> "Taller de Monedas"
            JungleLanguage.FR -> "Atelier & Pièces"
            JungleLanguage.DE -> "Münzen-Werkstatt"
                    else -> extra("k198", fallback = "Coins Workshop & Stats")
}

    val totalCoinsLabel: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "当前可用金币"
            JungleLanguage.EN -> "Available Coins"
            JungleLanguage.JA -> "所持コイン"
            JungleLanguage.KO -> "보유 코인"
            JungleLanguage.ES -> "Monedas Actuales"
            JungleLanguage.FR -> "Pièces Disponibles"
            JungleLanguage.DE -> "Verfügbare Münzen"
                    else -> extra("k199", fallback = "Available Coins")
}

    val roundCoinsLabel: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "本局赚取金币"
            JungleLanguage.EN -> "This Game"
            JungleLanguage.JA -> "今局の獲得"
            JungleLanguage.KO -> "이번 판 획득"
            JungleLanguage.ES -> "Esta Partida"
            JungleLanguage.FR -> "Cette Partie"
            JungleLanguage.DE -> "Diese Runde"
                    else -> extra("k200", fallback = "This Game")
}

    val battleWinsLabel: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "对战累计胜场"
            JungleLanguage.EN -> "Battle Wins"
            JungleLanguage.JA -> "バトル勝利数"
            JungleLanguage.KO -> "대전 승리 수"
            JungleLanguage.ES -> "Victorias"
            JungleLanguage.FR -> "Victoires"
            JungleLanguage.DE -> "Siege"
                    else -> extra("k201", fallback = "Battle Wins")
}

    fun streakBadgeText(streak: Int): String = when {
        streak >= 3 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🔥 $streak 连胜（赏金 ×2）"
            JungleLanguage.EN -> "🔥 $streak Win Streak (×2 Coins)"
            JungleLanguage.JA -> "🔥 $streak 連勝（報酬 ×2）"
            JungleLanguage.KO -> "🔥 ${streak}연승 (보상 ×2)"
            JungleLanguage.ES -> "🔥 Racha $streak (×2)"
            JungleLanguage.FR -> "🔥 Série $streak (×2)"
            JungleLanguage.DE -> "🔥 ${streak}er Serie (×2)"
                    else -> extra("k202", "${streak}", fallback = "🔥 $streak Win Streak (×2 Coins)")
}
        streak == 2 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🔥 2 连胜（赏金 ×1.5）"
            JungleLanguage.EN -> "🔥 2 Win Streak (×1.5 Coins)"
            JungleLanguage.JA -> "🔥 2連勝（報酬 ×1.5）"
            JungleLanguage.KO -> "🔥 2연승 (보상 ×1.5)"
            JungleLanguage.ES -> "🔥 Racha 2 (×1.5)"
            JungleLanguage.FR -> "🔥 Série 2 (×1.5)"
            JungleLanguage.DE -> "🔥 2er Serie (×1.5)"
                    else -> extra("k203", fallback = "🔥 2 Win Streak (×1.5 Coins)")
}
        else -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "连胜 $streak（连胜2局起享 ×1.5～×2 赏金）"
            JungleLanguage.EN -> "Streak $streak (2+ wins unlock ×1.5–×2 bonus)"
            JungleLanguage.JA -> "連勝 $streak（2連勝以上で報酬 ×1.5〜×2）"
            JungleLanguage.KO -> "연승 $streak (2연승 시 ×1.5~×2 보너스)"
            JungleLanguage.ES -> "Racha $streak (2+ victorias = ×1.5–×2)"
            JungleLanguage.FR -> "Série $streak (2+ victoires = ×1.5–×2)"
            JungleLanguage.DE -> "Serie $streak (ab 2 Siegen ×1.5–×2)"
                    else -> extra("k204", "${streak}", fallback = "Streak $streak (2+ wins unlock ×1.5–×2 bonus)")
}
    }

    fun wealthTitle(tierIndex: Int): String = when (tierIndex) {
        4 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "💎 万兽传奇"
            JungleLanguage.EN -> "💎 Beast Legend"
            JungleLanguage.JA -> "💎 万獣の伝説"
            JungleLanguage.KO -> "💎 만수의 전설"
            JungleLanguage.ES -> "💎 Leyenda Bestia"
            JungleLanguage.FR -> "💎 Légende Jungle"
            JungleLanguage.DE -> "💎 Bestien-Legende"
                    else -> extra("k205", fallback = "💎 Beast Legend")
}
        3 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "👑 黄金领主"
            JungleLanguage.EN -> "👑 Gold Lord"
            JungleLanguage.JA -> "👑 黄金領主"
            JungleLanguage.KO -> "👑 황금 영주"
            JungleLanguage.ES -> "👑 Señor Dorado"
            JungleLanguage.FR -> "👑 Seigneur d'Or"
            JungleLanguage.DE -> "👑 Gold-Fürst"
                    else -> extra("k206", fallback = "👑 Gold Lord")
}
        2 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🦁 赏金狮卫"
            JungleLanguage.EN -> "🦁 Bounty Guard"
            JungleLanguage.JA -> "🦁 賞金獅子衛"
            JungleLanguage.KO -> "🦁 현상금 사자"
            JungleLanguage.ES -> "🦁 Guardia León"
            JungleLanguage.FR -> "🦁 Garde Lion"
            JungleLanguage.DE -> "🦁 Prämien-Löwe"
                    else -> extra("k207", fallback = "🦁 Bounty Guard")
}
        1 -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🐾 丛林猎手"
            JungleLanguage.EN -> "🐾 Jungle Hunter"
            JungleLanguage.JA -> "🐾 密林ハンター"
            JungleLanguage.KO -> "🐾 정글 사냥꾼"
            JungleLanguage.ES -> "🐾 Cazador Selva"
            JungleLanguage.FR -> "🐾 Chasseur Jungle"
            JungleLanguage.DE -> "🐾 Dschungel-Jäger"
                    else -> extra("k208", fallback = "🐾 Jungle Hunter")
}
        else -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🌱 见习小兽"
            JungleLanguage.EN -> "🌱 Scout Novice"
            JungleLanguage.JA -> "🌱 見習い獣"
            JungleLanguage.KO -> "🌱 견습 야수"
            JungleLanguage.ES -> "🌱 Aprendiz"
            JungleLanguage.FR -> "🌱 Apprenti"
            JungleLanguage.DE -> "🌱 Neuling"
                    else -> extra("k209", fallback = "🌱 Scout Novice")
}
    }

    val redeemSectionTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🎁 金币兑换实用道具"
            JungleLanguage.EN -> "🎁 Redeem Battle Boosts"
            JungleLanguage.JA -> "🎁 コインでアイテム交換"
            JungleLanguage.KO -> "🎁 코인 아이템 교환"
            JungleLanguage.ES -> "🎁 Canjear Ventajas"
            JungleLanguage.FR -> "🎁 Échanger des Bonus"
            JungleLanguage.DE -> "🎁 Extras freischalten"
                    else -> extra("k210", fallback = "🎁 Redeem Battle Boosts")
}

    val redeemBulbTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "💡 提示灯泡 +1"
            JungleLanguage.EN -> "💡 Hint Bulb +1"
            JungleLanguage.JA -> "💡 ヒント電球 +1"
            JungleLanguage.KO -> "💡 힌트 전구 +1"
            JungleLanguage.ES -> "💡 Bombilla +1"
            JungleLanguage.FR -> "💡 Ampoule +1"
            JungleLanguage.DE -> "💡 Tipp-Lampe +1"
                    else -> extra("k211", fallback = "💡 Hint Bulb +1")
}

    fun redeemBulbDesc(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "花 $cost 金币增加 1 个「帮我走」提示"
        JungleLanguage.EN -> "Spend $cost Coins for 1 extra Hint Bulb"
        JungleLanguage.JA -> "${cost}コインでヒント電球を1個追加"
        JungleLanguage.KO -> "${cost}코인으로 힌트 전구 1개 추가"
        JungleLanguage.ES -> "Usa $cost monedas para +1 bombilla"
        JungleLanguage.FR -> "$cost pièces pour +1 ampoule d'indice"
        JungleLanguage.DE -> "$cost Münzen für +1 Tipp-Lampe"
            else -> extra("k212", "${cost}", fallback = "Spend $cost Coins for 1 extra Hint Bulb")
}

    val redeemSkillsTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "⚡ 补满本局三项神技"
            JungleLanguage.EN -> "⚡ Refill 3 Superpowers"
            JungleLanguage.JA -> "⚡ 今局の3特技を補充"
            JungleLanguage.KO -> "⚡ 이번 판 3대 스킬 충전"
            JungleLanguage.ES -> "⚡ Recargar 3 Poderes"
            JungleLanguage.FR -> "⚡ Recharger 3 Pouvoirs"
            JungleLanguage.DE -> "⚡ 3 Kräfte auffüllen"
                    else -> extra("k213", fallback = "⚡ Refill 3 Superpowers")
}

    fun redeemSkillsDesc(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "花 $cost 金币将本局 🛡️/✨/❄️ 补满为 1 次"
        JungleLanguage.EN -> "Spend $cost Coins to refill 🛡️/✨/❄️ this match"
        JungleLanguage.JA -> "${cost}コインで今局の🛡️/✨/❄️を各1回に回復"
        JungleLanguage.KO -> "${cost}코인으로 🛡️/✨/❄️ 1회씩 충전"
        JungleLanguage.ES -> "$cost monedas para recargar 🛡️/✨/❄️"
        JungleLanguage.FR -> "$cost pièces pour recharger 🛡️/✨/❄️"
        JungleLanguage.DE -> "$cost Münzen für 🛡️/✨/❄️ Nachschub"
            else -> extra("k214", "${cost}", fallback = "Spend $cost Coins to refill 🛡️/✨/❄️ this match")
}

    fun skillOwnedBadge(count: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "拥有 $count"
        JungleLanguage.EN -> "Owned $count"
        JungleLanguage.JA -> "所持 $count"
        JungleLanguage.KO -> "보유 $count"
        JungleLanguage.ES -> "Tienes $count"
        JungleLanguage.FR -> "Stock $count"
        JungleLanguage.DE -> "Besitz $count"
            else -> extra("k215", "${count}", fallback = "Owned $count")
}

    val redeemShieldTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🛡️ 神兽天降守穴 +1"
            JungleLanguage.EN -> "🛡️ Guardian Teleport +1"
            JungleLanguage.JA -> "🛡️ 神獣防衛ワープ +1"
            JungleLanguage.KO -> "🛡️ 수호신 소환 +1"
            JungleLanguage.ES -> "🛡️ Teletransporte Guardián +1"
            JungleLanguage.FR -> "🛡️ Téléportation Défensive +1"
            JungleLanguage.DE -> "🛡️ Wächter-Teleport +1"
                    else -> extra("k216", fallback = "🛡️ Guardian Teleport +1")
}

    fun redeemShieldDesc(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "花 $cost 金币兑换 1 次「神兽天降守穴」（对战模式使用）"
        JungleLanguage.EN -> "Spend $cost Coins for 1 Guardian Teleport in Battle Mode"
        JungleLanguage.JA -> "${cost}コインで「神獣防衛ワープ」を1回追加（対戦用）"
        JungleLanguage.KO -> "${cost}코인으로 「수호신 소환」 1회 교환"
        JungleLanguage.ES -> "$cost monedas para +1 Teletransporte Guardián"
        JungleLanguage.FR -> "$cost pièces pour +1 Téléportation Défensive"
        JungleLanguage.DE -> "$cost Münzen für +1 Wächter-Teleport"
            else -> extra("k217", "${cost}", fallback = "Spend $cost Coins for 1 Guardian Teleport in Battle Mode")
}

    val redeemFrenzyTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "✨ 妙手越级 +1"
            JungleLanguage.EN -> "✨ Master Leap +1"
            JungleLanguage.JA -> "✨ 妙手跳躍 +1"
            JungleLanguage.KO -> "✨ 묘수 도약 +1"
            JungleLanguage.ES -> "✨ Salto Magistral +1"
            JungleLanguage.FR -> "✨ Saut Magistral +1"
            JungleLanguage.DE -> "✨ Meister-Sprung +1"
                    else -> extra("k218", fallback = "✨ Master Leap +1")
}

    fun redeemFrenzyDesc(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "花 $cost 金币兑换 1 次「妙手越级」（对战模式使用）"
        JungleLanguage.EN -> "Spend $cost Coins for 1 Master Leap in Battle Mode"
        JungleLanguage.JA -> "${cost}コインで「妙手跳躍」を1回追加（対戦用）"
        JungleLanguage.KO -> "${cost}코인으로 「묘수 도약」 1회 교환"
        JungleLanguage.ES -> "$cost monedas para +1 Salto Magistral"
        JungleLanguage.FR -> "$cost pièces pour +1 Saut Magistral"
        JungleLanguage.DE -> "$cost Münzen für +1 Meister-Sprung"
            else -> extra("k219", "${cost}", fallback = "Spend $cost Coins for 1 Master Leap in Battle Mode")
}

    val redeemFreezeTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "❄️ 寒冰禁锢 +1"
            JungleLanguage.EN -> "❄️ Frost Freeze +1"
            JungleLanguage.JA -> "❄️ 氷霜結界 +1"
            JungleLanguage.KO -> "❄️ 빙결 결계 +1"
            JungleLanguage.ES -> "❄️ Congelación +1"
            JungleLanguage.FR -> "❄️ Gel Glacial +1"
            JungleLanguage.DE -> "❄️ Frosteinfrierung +1"
                    else -> extra("k220", fallback = "❄️ Frost Freeze +1")
}

    fun redeemFreezeDesc(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "花 $cost 金币兑换 1 次「寒冰禁锢」（对战模式使用）"
        JungleLanguage.EN -> "Spend $cost Coins for 1 Frost Freeze in Battle Mode"
        JungleLanguage.JA -> "${cost}コインで「氷霜結界」を1回追加（対戦用）"
        JungleLanguage.KO -> "${cost}코인으로 「빙결 결계」 1회 교환"
        JungleLanguage.ES -> "$cost monedas para +1 Congelación"
        JungleLanguage.FR -> "$cost pièces pour +1 Gel Glacial"
        JungleLanguage.DE -> "$cost Münzen für +1 Frosteinfrierung"
            else -> extra("k221", "${cost}", fallback = "Spend $cost Coins for 1 Frost Freeze in Battle Mode")
}

    val themesSectionTitle: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "🎨 丛林棋盘主题皮肤"
            JungleLanguage.EN -> "🎨 Board Themes"
            JungleLanguage.JA -> "🎨 盤面テーマ"
            JungleLanguage.KO -> "🎨 보드 테마"
            JungleLanguage.ES -> "🎨 Temas del Tablero"
            JungleLanguage.FR -> "🎨 Thèmes du Plateau"
            JungleLanguage.DE -> "🎨 Brett-Designs"
                    else -> extra("k222", fallback = "🎨 Board Themes")
}

    fun boardThemeName(key: String): String = when (key) {
        "moonlightGrove" -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "月夜幽林"
            JungleLanguage.EN -> "Moonlight Grove"
            JungleLanguage.JA -> "月夜の幽林"
            JungleLanguage.KO -> "달빛 숲"
            JungleLanguage.ES -> "Bosque Lunar"
            JungleLanguage.FR -> "Bosquet Lunaire"
            JungleLanguage.DE -> "Mondlicht-Hain"
                    else -> extra("k223", fallback = "Moonlight Grove")
}
        "goldenTemple" -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "黄金神殿"
            JungleLanguage.EN -> "Golden Temple"
            JungleLanguage.JA -> "黄金神殿"
            JungleLanguage.KO -> "황금 신전"
            JungleLanguage.ES -> "Templo Dorado"
            JungleLanguage.FR -> "Temple Doré"
            JungleLanguage.DE -> "Goldener Tempel"
                    else -> extra("k224", fallback = "Golden Temple")
}
        "autumnMaple" -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "秋日枫林"
            JungleLanguage.EN -> "Autumn Maple"
            JungleLanguage.JA -> "秋の紅葉林"
            JungleLanguage.KO -> "가을 단풍"
            JungleLanguage.ES -> "Otoño Carmesí"
            JungleLanguage.FR -> "Érable d'Automne"
            JungleLanguage.DE -> "Herbst-Ahorn"
                    else -> extra("k225", fallback = "Autumn Maple")
}
        else -> when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "翡翠森境"
            JungleLanguage.EN -> "Emerald Forest"
            JungleLanguage.JA -> "翡翠の森"
            JungleLanguage.KO -> "에메랄드 숲"
            JungleLanguage.ES -> "Bosque Esmeralda"
            JungleLanguage.FR -> "Forêt Émeraude"
            JungleLanguage.DE -> "Smaragd-Wald"
                    else -> extra("k226", fallback = "Emerald Forest")
}
    }

    val themeInUseBadge: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "使用中"
            JungleLanguage.EN -> "Active"
            JungleLanguage.JA -> "使用中"
            JungleLanguage.KO -> "적용 중"
            JungleLanguage.ES -> "En uso"
            JungleLanguage.FR -> "Actif"
            JungleLanguage.DE -> "Aktiv"
                    else -> extra("k178", fallback = "Active")
}

    val themeUseBtn: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "切换"
            JungleLanguage.EN -> "Equip"
            JungleLanguage.JA -> "切替"
            JungleLanguage.KO -> "선택"
            JungleLanguage.ES -> "Usar"
            JungleLanguage.FR -> "Utiliser"
            JungleLanguage.DE -> "Wählen"
                    else -> extra("k227", fallback = "Equip")
}

    fun redeemActionText(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "兑换 $cost"
        JungleLanguage.EN -> "Get $cost"
        JungleLanguage.JA -> "交換 $cost"
        JungleLanguage.KO -> "교환 $cost"
        JungleLanguage.ES -> "Canjear $cost"
        JungleLanguage.FR -> "Obtenir $cost"
        JungleLanguage.DE -> "Holen $cost"
            else -> extra("k228", "${cost}", fallback = "Get $cost")
}

    fun unlockThemeActionText(cost: Int): String = when (currentLanguage) {
        JungleLanguage.ZH_HANS -> "解锁 $cost"
        JungleLanguage.EN -> "Unlock $cost"
        JungleLanguage.JA -> "解放 $cost"
        JungleLanguage.KO -> "해금 $cost"
        JungleLanguage.ES -> "Abrir $cost"
        JungleLanguage.FR -> "Ouvrir $cost"
        JungleLanguage.DE -> "Frei $cost"
            else -> extra("k229", "${cost}", fallback = "Unlock $cost")
}

    val skillsAlreadyFullMsg: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "技能未消耗"
            JungleLanguage.EN -> "Full"
            JungleLanguage.JA -> "満タン"
            JungleLanguage.KO -> "가득 참"
            JungleLanguage.ES -> "Lleno"
            JungleLanguage.FR -> "Plein"
            JungleLanguage.DE -> "Voll"
                    else -> extra("k230", fallback = "Full")
}

    val coinsRuleDesc: String
        get() = when (currentLanguage) {
            JungleLanguage.ZH_HANS -> "赏金规则：鼠/猫/狗/狼 +1 · 豹/虎/狮 +2 · 象 +3 · 鼠吃象暴击 +5！获胜送通关宝箱，连胜赏金 ×1.5～×2；输棋只清连胜，绝不扣币！"
            JungleLanguage.EN -> "Bounties: Rat–Wolf +1 · Leopard–Lion +2 · Elephant +3 · Rat-eats-Elephant Crit +5! Win chests & up to ×2 streak bonus. Losses never deduct coins!"
            JungleLanguage.JA -> "報酬：鼠〜狼 +1・豹〜獅 +2・象 +3・鼠が象を撃破で +5！勝利宝箱＆連勝×2倍あり。敗北でもコインは一切減りません！"
            JungleLanguage.KO -> "보상: 쥐~늑대 +1 · 표범~사자 +2 · 코끼리 +3 · 쥐의 코끼리 격파 +5! 승리 보물상자 & 최대 2배 연승! 패배해도 코인은 깎이지 않습니다!"
            JungleLanguage.ES -> "Recompensas: Rata–Lobo +1 · Leopardo–León +2 · Elefante +3 · ¡Rata vs Elefante +5! Cofres y racha hasta ×2. ¡Perder nunca resta monedas!"
            JungleLanguage.FR -> "Primes : Rat–Loup +1 · Léopard–Lion +2 · Éléphant +3 · Rat sur Éléphant +5 ! Coffres et série jusqu'à ×2. Aucune perte en cas de défaite !"
            JungleLanguage.DE -> "Belohnung: Ratte–Wolf +1 · Leopard–Löwe +2 · Elefant +3 · Ratte schlägt Elefant +5! Truhen & bis ×2 Serie. Niederlagen kosten nie Münzen!"
                    else -> extra("k231", fallback = "Bounties: Rat–Wolf +1 · Leopard–Lion +2 · Elephant +3 · Rat-eats-Elephant Crit +5! Win chests & up to ×2 streak bonus. Losses never deduct coins!")
}

}
