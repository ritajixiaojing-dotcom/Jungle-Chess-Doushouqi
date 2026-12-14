//
//  JungleLanguageManager.swift
//  Jungle Chess Doushouqi
//
//  Created for Jungle Chess Doushouqi multi-language internationalization.
//

import SwiftUI
import Combine

enum JungleLanguageRegion: String, CaseIterable, Identifiable {
    case eastAsia = "east_asia"
    case southeastAsia = "southeast_asia"
    case southAsia = "south_asia"
    case middleEastAfrica = "middle_east_africa"
    case europeAmericas = "europe_americas"

    var id: String { rawValue }

    var languages: [JungleLanguage] {
        JungleLanguage.allCases.filter { $0.region == self }
    }
}

enum JungleLanguage: String, CaseIterable, Identifiable {
    // 东亚 (3)
    case zhHans = "zh-Hans"
    case ja = "ja"
    case ko = "ko"
    // 东南亚 (5)
    case vi = "vi"
    case idLang = "id"
    case ms = "ms"
    case th = "th"
    case fil = "fil"
    // 南亚 (6)
    case hi = "hi"
    case bn = "bn"
    case ur = "ur"
    case mr = "mr"
    case te = "te"
    case ta = "ta"
    // 中东与非洲 (4)
    case ar = "ar"
    case fa = "fa"
    case pcm = "pcm"
    case ha = "ha"
    // 欧美与拉美 (11)
    case en = "en"
    case es = "es"
    case pt = "pt"
    case fr = "fr"
    case de = "de"
    case it = "it"
    case nl = "nl"
    case pl = "pl"
    case ru = "ru"
    case uk = "uk"
    case tr = "tr"

    var id: String { rawValue }

    var region: JungleLanguageRegion {
        switch self {
        case .zhHans, .ja, .ko:
            return .eastAsia
        case .vi, .idLang, .ms, .th, .fil:
            return .southeastAsia
        case .hi, .bn, .ur, .mr, .te, .ta:
            return .southAsia
        case .ar, .fa, .pcm, .ha:
            return .middleEastAfrica
        case .en, .es, .pt, .fr, .de, .it, .nl, .pl, .ru, .uk, .tr:
            return .europeAmericas
        }
    }

    var isRTL: Bool {
        switch self {
        case .ur, .ar, .fa: return true
        default: return false
        }
    }

    var displayName: String {
        switch self {
        case .zhHans: return "🇨🇳 简体中文"
        case .ja:     return "🇯🇵 日本語"
        case .ko:     return "🇰🇷 한국어"
        case .vi:     return "🇻🇳 Tiếng Việt"
        case .idLang: return "🇮🇩 Indonesia"
        case .ms:     return "🇲🇾 Melayu"
        case .th:     return "🇹🇭 ไทย"
        case .fil:    return "🇵🇭 Filipino"
        case .hi:     return "🇮🇳 हिन्दी"
        case .bn:     return "🇧🇩 বাংলা"
        case .ur:     return "🇵🇰 اردو"
        case .mr:     return "🇮🇳 मराठी"
        case .te:     return "🇮🇳 తెలుగు"
        case .ta:     return "🇮🇳 தமிழ்"
        case .ar:     return "🇸🇦 العربية"
        case .fa:     return "🇮🇷 فارسی"
        case .pcm:    return "🇳🇬 Naijá"
        case .ha:     return "🇳🇬 Hausa"
        case .en:     return "🇺🇸 English"
        case .es:     return "🇪🇸 Español"
        case .pt:     return "🇧🇷 Português"
        case .fr:     return "🇫🇷 Français"
        case .de:     return "🇩🇪 Deutsch"
        case .it:     return "🇮🇹 Italiano"
        case .nl:     return "🇳🇱 Nederlands"
        case .pl:     return "🇵🇱 Polski"
        case .ru:     return "🇷🇺 Русский"
        case .uk:     return "🇺🇦 Українська"
        case .tr:     return "🇹🇷 Türkçe"
        }
    }

    var flag: String {
        switch self {
        case .zhHans: return "🇨🇳"
        case .ja:     return "🇯🇵"
        case .ko:     return "🇰🇷"
        case .vi:     return "🇻🇳"
        case .idLang: return "🇮🇩"
        case .ms:     return "🇲🇾"
        case .th:     return "🇹🇭"
        case .fil:    return "🇵🇭"
        case .hi:     return "🇮🇳"
        case .bn:     return "🇧🇩"
        case .ur:     return "🇵🇰"
        case .mr:     return "🇮🇳"
        case .te:     return "🇮🇳"
        case .ta:     return "🇮🇳"
        case .ar:     return "🇸🇦"
        case .fa:     return "🇮🇷"
        case .pcm:    return "🇳🇬"
        case .ha:     return "🇳🇬"
        case .en:     return "🇺🇸"
        case .es:     return "🇪🇸"
        case .pt:     return "🇧🇷"
        case .fr:     return "🇫🇷"
        case .de:     return "🇩🇪"
        case .it:     return "🇮🇹"
        case .nl:     return "🇳🇱"
        case .pl:     return "🇵🇱"
        case .ru:     return "🇷🇺"
        case .uk:     return "🇺🇦"
        case .tr:     return "🇹🇷"
        }
    }

    static func fromCode(_ code: String) -> JungleLanguage? {
        let lower = code.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "_", with: "-")
            .lowercased()
        guard !lower.isEmpty else { return nil }
        if let exact = allCases.first(where: { $0.rawValue.lowercased() == lower }) {
            return exact
        }
        let primary = String(lower.split(separator: "-").first ?? Substring(lower))
        switch primary {
        case "zh": return .zhHans
        case "ja": return .ja
        case "ko": return .ko
        case "vi": return .vi
        case "id", "in": return .idLang
        case "ms": return .ms
        case "th": return .th
        case "fil", "tl": return .fil
        case "hi": return .hi
        case "bn": return .bn
        case "ur": return .ur
        case "mr": return .mr
        case "te": return .te
        case "ta": return .ta
        case "ar", "arz": return .ar
        case "fa", "prs": return .fa
        case "pcm": return .pcm
        case "ha": return .ha
        case "en": return .en
        case "es": return .es
        case "pt": return .pt
        case "fr": return .fr
        case "de": return .de
        case "it": return .it
        case "nl": return .nl
        case "pl": return .pl
        case "ru": return .ru
        case "uk": return .uk
        case "tr": return .tr
        default: return nil
        }
    }
}

class JungleLanguageManager: ObservableObject {
    static let shared = JungleLanguageManager()
    
    private let manualOverrideKey = "app_user_has_manual_language_override_v1"
    private let languageKey = "app_selected_jungle_language_v1"
    
    @Published var isFollowingSystem: Bool = true
    @Published var currentLanguage: JungleLanguage {
        didSet {
            if !isFollowingSystem {
                UserDefaults.standard.set(currentLanguage.rawValue, forKey: languageKey)
            }
        }
    }
    
    private init() {
        // By default, detect and use the device's native language!
        if UserDefaults.standard.bool(forKey: manualOverrideKey),
           let saved = UserDefaults.standard.string(forKey: languageKey),
           let lang = JungleLanguage.fromCode(saved) {
            self.isFollowingSystem = false
            self.currentLanguage = lang
        } else {
            self.isFollowingSystem = true
            self.currentLanguage = JungleLanguageManager.detectSystemLanguage()
        }
        
        NotificationCenter.default.addObserver(
            forName: NSLocale.currentLocaleDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            guard let self = self, self.isFollowingSystem else { return }
            self.currentLanguage = JungleLanguageManager.detectSystemLanguage()
        }
    }
    
    static func detectSystemLanguage() -> JungleLanguage {
        for tag in Locale.preferredLanguages {
            if let matched = JungleLanguage.fromCode(tag) {
                return matched
            }
        }
        return .en
    }
    
    func setLanguage(_ lang: JungleLanguage) {
        withAnimation(.easeInOut(duration: 0.2)) {
            isFollowingSystem = false
            UserDefaults.standard.set(true, forKey: manualOverrideKey)
            UserDefaults.standard.set(lang.rawValue, forKey: languageKey)
            currentLanguage = lang
        }
    }
    
    func setFollowSystem() {
        withAnimation(.easeInOut(duration: 0.2)) {
            isFollowingSystem = true
            UserDefaults.standard.set(false, forKey: manualOverrideKey)
            UserDefaults.standard.removeObject(forKey: languageKey)
            currentLanguage = JungleLanguageManager.detectSystemLanguage()
        }
    }

    func refreshSystemLanguageIfFollowing() {
        guard isFollowingSystem else { return }
        let detected = JungleLanguageManager.detectSystemLanguage()
        if currentLanguage != detected {
            currentLanguage = detected
        }
    }
    
    // MARK: - Localized Accessors

    private func extra(_ key: String, _ args: String..., fallback: String) -> String {
        guard let template = JungleExtraTranslations.lookup(currentLanguage, key: key) else {
            return fallback
        }
        return args.isEmpty ? template : JungleExtraTranslations.format(template, args)
    }

    func regionTitle(_ region: JungleLanguageRegion) -> String {
        switch region {
        case .eastAsia:
            switch currentLanguage {
            case .zhHans: return "东亚"
            case .en:     return "East Asia"
            case .ja:     return "東アジア"
            case .ko:     return "동아시아"
            case .es:     return "Asia Oriental"
            case .fr:     return "Asie de l'Est"
            case .de:     return "Ostasien"
            default:      return extra("region_east_asia", fallback: "East Asia")
            }
        case .southeastAsia:
            switch currentLanguage {
            case .zhHans: return "东南亚"
            case .en:     return "Southeast Asia"
            case .ja:     return "東南アジア"
            case .ko:     return "동남아시아"
            case .es:     return "Sudeste Asiático"
            case .fr:     return "Asie du Sud-Est"
            case .de:     return "Südostasien"
            default:      return extra("region_southeast_asia", fallback: "Southeast Asia")
            }
        case .southAsia:
            switch currentLanguage {
            case .zhHans: return "南亚"
            case .en:     return "South Asia"
            case .ja:     return "南アジア"
            case .ko:     return "남아시아"
            case .es:     return "Asia del Sur"
            case .fr:     return "Asie du Sud"
            case .de:     return "Südasien"
            default:      return extra("region_south_asia", fallback: "South Asia")
            }
        case .middleEastAfrica:
            switch currentLanguage {
            case .zhHans: return "中东与非洲"
            case .en:     return "Middle East & Africa"
            case .ja:     return "中東・アフリカ"
            case .ko:     return "중동 및 아프리카"
            case .es:     return "Oriente Medio y África"
            case .fr:     return "Moyen-Orient et Afrique"
            case .de:     return "Naher Osten & Afrika"
            default:      return extra("region_middle_east_africa", fallback: "Middle East & Africa")
            }
        case .europeAmericas:
            switch currentLanguage {
            case .zhHans: return "欧美与拉美"
            case .en:     return "Europe & Americas"
            case .ja:     return "欧米・ラテンアメリカ"
            case .ko:     return "유럽 및 아메리카"
            case .es:     return "Europa y Américas"
            case .fr:     return "Europe et Amériques"
            case .de:     return "Europa & Amerika"
            default:      return extra("region_europe_americas", fallback: "Europe & Americas")
            }
        }
    }
    
    var appTitle: String {
        switch currentLanguage {
        case .zhHans: return "快乐斗兽棋 · Jungle Chess"
        case .en:     return "Jungle Chess"
        case .ja:     return "楽しい闘獣棋 (Jungle Chess)"
        case .ko:     return "행복한 투수기 (Jungle Chess)"
        case .es:     return "Ajedrez de la Selva (Jungle Chess)"
        case .fr:     return "Jeu des Animaux (Jungle Chess)"
        case .de:     return "Dschungelschach (Jungle Chess)"
                default: return extra("k001", fallback: "Jungle Chess")
}
    }
    
    var systemDefaultText: String {
        switch currentLanguage {
        case .zhHans: return "🌐 跟随系统 (默认)"
        case .en:     return "🌐 System Default"
        case .ja:     return "🌐 システム設定 (デフォルト)"
        case .ko:     return "🌐 시스템 기본값"
        case .es:     return "🌐 Idioma del Sistema"
        case .fr:     return "🌐 Par défaut du système"
        case .de:     return "🌐 Systemeinstellung"
                default: return extra("k002", fallback: "🌐 System Default")
}
    }
    
    func playerName(_ player: Player) -> String {
        switch player {
        case .red:
            switch currentLanguage {
            case .zhHans: return "红方"
            case .en:     return "Red"
            case .ja:     return "赤方"
            case .ko:     return "홍군"
            case .es:     return "Rojo"
            case .fr:     return "Rouge"
            case .de:     return "Rot"
                        default: return extra("k003", fallback: "Red")
}
        case .blue:
            switch currentLanguage {
            case .zhHans: return "蓝方"
            case .en:     return "Blue"
            case .ja:     return "青方"
            case .ko:     return "청군"
            case .es:     return "Azul"
            case .fr:     return "Bleu"
            case .de:     return "Blau"
                        default: return extra("k004", fallback: "Blue")
}
        }
    }
    
    func animalName(_ type: AnimalType) -> String {
        switch type {
        case .rat:
            switch currentLanguage {
            case .zhHans: return "鼠"
            case .en: return "Rat"
            case .ja: return "ネズミ"
            case .ko: return "쥐"
            case .es: return "Rata"
            case .fr: return "Rat"
            case .de: return "Ratte"
                        default: return extra("k005", fallback: "Rat")
}
        case .cat:
            switch currentLanguage {
            case .zhHans: return "猫"
            case .en: return "Cat"
            case .ja: return "ネコ"
            case .ko: return "고양이"
            case .es: return "Gato"
            case .fr: return "Chat"
            case .de: return "Katze"
                        default: return extra("k006", fallback: "Cat")
}
        case .dog:
            switch currentLanguage {
            case .zhHans: return "狗"
            case .en: return "Dog"
            case .ja: return "イヌ"
            case .ko: return "개"
            case .es: return "Perro"
            case .fr: return "Chien"
            case .de: return "Hund"
                        default: return extra("k007", fallback: "Dog")
}
        case .wolf:
            switch currentLanguage {
            case .zhHans: return "狼"
            case .en: return "Wolf"
            case .ja: return "オオカミ"
            case .ko: return "늑대"
            case .es: return "Lobo"
            case .fr: return "Loup"
            case .de: return "Wolf"
                        default: return extra("k008", fallback: "Wolf")
}
        case .leopard:
            switch currentLanguage {
            case .zhHans: return "豹"
            case .en: return "Leopard"
            case .ja: return "ヒョウ"
            case .ko: return "표범"
            case .es: return "Leopardo"
            case .fr: return "Léopard"
            case .de: return "Leopard"
                        default: return extra("k009", fallback: "Leopard")
}
        case .tiger:
            switch currentLanguage {
            case .zhHans: return "虎"
            case .en: return "Tiger"
            case .ja: return "トラ"
            case .ko: return "호랑이"
            case .es: return "Tigre"
            case .fr: return "Tigre"
            case .de: return "Tiger"
                        default: return extra("k010", fallback: "Tiger")
}
        case .lion:
            switch currentLanguage {
            case .zhHans: return "狮"
            case .en: return "Lion"
            case .ja: return "ライオン"
            case .ko: return "사자"
            case .es: return "León"
            case .fr: return "Lion"
            case .de: return "Löwe"
                        default: return extra("k011", fallback: "Lion")
}
        case .elephant:
            switch currentLanguage {
            case .zhHans: return "象"
            case .en: return "Elephant"
            case .ja: return "象"
            case .ko: return "코끼리"
            case .es: return "Elefante"
            case .fr: return "Éléphant"
            case .de: return "Elefant"
                        default: return extra("k012", fallback: "Elephant")
}
        }
    }
    
    func animalFullName(_ type: AnimalType) -> String {
        switch type {
        case .rat:
            switch currentLanguage {
            case .zhHans: return "老鼠"
            case .en: return "Rat"
            case .ja: return "ネズミ"
            case .ko: return "쥐"
            case .es: return "Rata"
            case .fr: return "Rat"
            case .de: return "Ratte"
                        default: return extra("k005", fallback: "Rat")
}
        case .cat:
            switch currentLanguage {
            case .zhHans: return "花猫"
            case .en: return "Cat"
            case .ja: return "ネコ"
            case .ko: return "고양이"
            case .es: return "Gato"
            case .fr: return "Chat"
            case .de: return "Katze"
                        default: return extra("k006", fallback: "Cat")
}
        case .dog:
            switch currentLanguage {
            case .zhHans: return "猎狗"
            case .en: return "Dog"
            case .ja: return "イヌ"
            case .ko: return "개"
            case .es: return "Perro"
            case .fr: return "Chien"
            case .de: return "Hund"
                        default: return extra("k007", fallback: "Dog")
}
        case .wolf:
            switch currentLanguage {
            case .zhHans: return "野狼"
            case .en: return "Wolf"
            case .ja: return "オオカミ"
            case .ko: return "늑대"
            case .es: return "Lobo"
            case .fr: return "Loup"
            case .de: return "Wolf"
                        default: return extra("k008", fallback: "Wolf")
}
        case .leopard:
            switch currentLanguage {
            case .zhHans: return "金钱豹"
            case .en: return "Leopard"
            case .ja: return "ヒョウ"
            case .ko: return "표범"
            case .es: return "Leopardo"
            case .fr: return "Léopard"
            case .de: return "Leopard"
                        default: return extra("k009", fallback: "Leopard")
}
        case .tiger:
            switch currentLanguage {
            case .zhHans: return "老虎"
            case .en: return "Tiger"
            case .ja: return "トラ"
            case .ko: return "호랑이"
            case .es: return "Tigre"
            case .fr: return "Tigre"
            case .de: return "Tiger"
                        default: return extra("k010", fallback: "Tiger")
}
        case .lion:
            switch currentLanguage {
            case .zhHans: return "狮子"
            case .en: return "Lion"
            case .ja: return "ライオン"
            case .ko: return "사자"
            case .es: return "León"
            case .fr: return "Lion"
            case .de: return "Löwe"
                        default: return extra("k011", fallback: "Lion")
}
        case .elephant:
            switch currentLanguage {
            case .zhHans: return "大象"
            case .en: return "Elephant"
            case .ja: return "象"
            case .ko: return "코끼리"
            case .es: return "Elefante"
            case .fr: return "Éléphant"
            case .de: return "Elefant"
                        default: return extra("k012", fallback: "Elephant")
}
        }
    }
    
    func animalPieceName(_ type: AnimalType) -> String {
        switch type {
        case .rat:
            switch currentLanguage {
            case .zhHans: return "鼠"
            case .en: return "Rat"
            case .ja: return "鼠"
            case .ko: return "쥐"
            case .es: return "Rata"
            case .fr: return "Rat"
            case .de: return "Ratte"
                        default: return extra("k005", fallback: "Rat")
}
        case .cat:
            switch currentLanguage {
            case .zhHans: return "猫"
            case .en: return "Cat"
            case .ja: return "猫"
            case .ko: return "고양이"
            case .es: return "Gato"
            case .fr: return "Chat"
            case .de: return "Katze"
                        default: return extra("k006", fallback: "Cat")
}
        case .dog:
            switch currentLanguage {
            case .zhHans: return "狗"
            case .en: return "Dog"
            case .ja: return "犬"
            case .ko: return "개"
            case .es: return "Perro"
            case .fr: return "Chien"
            case .de: return "Hund"
                        default: return extra("k007", fallback: "Dog")
}
        case .wolf:
            switch currentLanguage {
            case .zhHans: return "狼"
            case .en: return "Wolf"
            case .ja: return "狼"
            case .ko: return "늑대"
            case .es: return "Lobo"
            case .fr: return "Loup"
            case .de: return "Wolf"
                        default: return extra("k008", fallback: "Wolf")
}
        case .leopard:
            switch currentLanguage {
            case .zhHans: return "豹"
            case .en: return "Leopard"
            case .ja: return "豹"
            case .ko: return "표범"
            case .es: return "Leopardo"
            case .fr: return "Léopard"
            case .de: return "Leopard"
                        default: return extra("k009", fallback: "Leopard")
}
        case .tiger:
            switch currentLanguage {
            case .zhHans: return "虎"
            case .en: return "Tiger"
            case .ja: return "虎"
            case .ko: return "호랑이"
            case .es: return "Tigre"
            case .fr: return "Tigre"
            case .de: return "Tiger"
                        default: return extra("k010", fallback: "Tiger")
}
        case .lion:
            switch currentLanguage {
            case .zhHans: return "狮"
            case .en: return "Lion"
            case .ja: return "獅"
            case .ko: return "사자"
            case .es: return "León"
            case .fr: return "Lion"
            case .de: return "Löwe"
                        default: return extra("k011", fallback: "Lion")
}
        case .elephant:
            switch currentLanguage {
            case .zhHans: return "象"
            case .en: return "Elephant"
            case .ja: return "象"
            case .ko: return "코끼리"
            case .es: return "Elefante"
            case .fr: return "Éléphant"
            case .de: return "Elefant"
                        default: return extra("k012", fallback: "Elephant")
}
        }
    }

    func animalSingleCharName(_ type: AnimalType) -> String {
        return animalPieceName(type)
    }

    func formatAnimalTitle(_ type: AnimalType, isFull: Bool = false) -> String {
        let name = isFull ? animalFullName(type) : animalName(type)
        switch currentLanguage {
        case .zhHans: return "【\(name)】"
        default: return "[\(name)]"
        }
    }
    
    func animalEatRule(_ type: AnimalType) -> String {
        switch type {
        case .elephant:
            switch currentLanguage {
            case .zhHans: return "能吃象及以下(🐘🦁🐯🐆🐺🐶🐱，除鼠外)；同级可互吃"
            case .en: return "Captures Elephant & below (except Rat); captures equal rank"
            case .ja: return "象以下を捕獲可能(ネズミ以外)；同格は互いに捕獲可"
            case .ko: return "코끼리 이하 포획(쥐 제외)；동급 상호 포획 가능"
            case .es: return "Come Elefante e inferiores (excepto Rata); come mismo rango"
            case .fr: return "Capture Éléphant et inférieurs (sauf Rat); même rang"
            case .de: return "Schlägt Elefant und schwächer (außer Ratte); gleicher Rang"
                        default: return extra("k013", fallback: "Captures Elephant & below (except Rat); captures equal rank")
}
        case .lion:
            switch currentLanguage {
            case .zhHans: return "能吃狮及以下(🦁🐯🐆🐺🐶🐱🐭)；可飞跃小河；同级可互吃"
            case .en: return "Captures Lion & below; jumps across river; captures equal rank"
            case .ja: return "獅子以下を捕獲；川を飛び越え可能；同格捕獲可"
            case .ko: return "사자 이하 포획；강을 뛰어넘음；동급 포획 가능"
            case .es: return "Come León e inferiores; salta el río; come mismo rango"
            case .fr: return "Capture Lion et inférieurs; saute la rivière; même rang"
            case .de: return "Schlägt Löwe und schwächer; springt über Fluss; gleicher Rang"
                        default: return extra("k014", fallback: "Captures Lion & below; jumps across river; captures equal rank")
}
        case .tiger:
            switch currentLanguage {
            case .zhHans: return "能吃虎及以下(🐯🐆🐺🐶🐱🐭)；可飞跃小河；同级可互吃"
            case .en: return "Captures Tiger & below; jumps across river; captures equal rank"
            case .ja: return "虎以下を捕獲；川を飛び越え可能；同格捕獲可"
            case .ko: return "호랑이 이하 포획；강을 뛰어넘음；동급 포획 가능"
            case .es: return "Come Tigre e inferiores; salta el río; come mismo rango"
            case .fr: return "Capture Tigre et inférieurs; saute la rivière; même rang"
            case .de: return "Schlägt Tiger und schwächer; springt über Fluss; gleicher Rang"
                        default: return extra("k015", fallback: "Captures Tiger & below; jumps across river; captures equal rank")
}
        case .leopard:
            switch currentLanguage {
            case .zhHans: return "能吃豹及以下(🐆🐺🐶🐱🐭)；同级可互吃(先手必胜)"
            case .en: return "Captures Leopard & below; captures equal rank"
            case .ja: return "豹以下を捕獲；同格は先手必勝"
            case .ko: return "표범 이하 포획；동급 선공 유리"
            case .es: return "Come Leopardo e inferiores; come mismo rango"
            case .fr: return "Capture Léopard et inférieurs; même rang"
            case .de: return "Schlägt Leopard und schwächer; gleicher Rang"
                        default: return extra("k016", fallback: "Captures Leopard & below; captures equal rank")
}
        case .wolf:
            switch currentLanguage {
            case .zhHans: return "能吃狼及以下(🐺🐶🐱🐭)；同级可互吃(先手必胜)"
            case .en: return "Captures Wolf & below; captures equal rank"
            case .ja: return "狼以下を捕獲；同格は先手必勝"
            case .ko: return "늑대 이하 포획；동급 선공 유리"
            case .es: return "Come Lobo e inferiores; come mismo rango"
            case .fr: return "Capture Loup et inférieurs; même rang"
            case .de: return "Schlägt Wolf und schwächer; gleicher Rang"
                        default: return extra("k017", fallback: "Captures Wolf & below; captures equal rank")
}
        case .dog:
            switch currentLanguage {
            case .zhHans: return "能吃狗及以下(🐶🐱🐭)；同级可互吃(先手必胜)"
            case .en: return "Captures Dog & below; captures equal rank"
            case .ja: return "犬以下を捕獲；同格は先手必勝"
            case .ko: return "개 이하 포획；동급 선공 유리"
            case .es: return "Come Perro e inferiores; come mismo rango"
            case .fr: return "Capture Chien et inférieurs; même rang"
            case .de: return "Schlägt Hund und schwächer; gleicher Rang"
                        default: return extra("k018", fallback: "Captures Dog & below; captures equal rank")
}
        case .cat:
            switch currentLanguage {
            case .zhHans: return "能吃猫及以下(🐱🐭)；同级可互吃(先手必胜)"
            case .en: return "Captures Cat & Rat; captures equal rank"
            case .ja: return "猫と鼠を捕獲；同格は先手必勝"
            case .ko: return "고양이와 쥐 포획；동급 선공 유리"
            case .es: return "Come Gato y Rata; come mismo rango"
            case .fr: return "Capture Chat et Rat; même rang"
            case .de: return "Schlägt Katze und Ratte; gleicher Rang"
                        default: return extra("k019", fallback: "Captures Cat & Rat; captures equal rank")
}
        case .rat:
            switch currentLanguage {
            case .zhHans: return "⭐克制大象(🐘)！能吃同级鼠；唯一能下水游泳"
            case .en: return "⭐ Beats Elephant (🐘)! Can swim in river"
            case .ja: return "⭐ 象(🐘)に勝てる！唯一川を泳げる特権"
            case .ko: return "⭐ 코끼리(🐘)를 이김! 유일하게 강을 헤엄침"
            case .es: return "⭐ ¡Vence al Elefante (🐘)! El único que nada"
            case .fr: return "⭐ Bat l'Éléphant (🐘) ! Le seul qui nage"
            case .de: return "⭐ Besiegt Elefant (🐘)! Einziges Schwimmtier"
                        default: return extra("k020", fallback: "⭐ Beats Elephant (🐘)! Can swim in river")
}
        }
    }
    
    func difficultyName(_ diff: AIDifficulty) -> String {
        switch diff {
        case .easy:
            switch currentLanguage {
            case .zhHans: return "🌱 轻松入门"
            case .en:     return "🌱 Casual"
            case .ja:     return "🌱 初級"
            case .ko:     return "🌱 초급"
            case .es:     return "🌱 Fácil"
            case .fr:     return "🌱 Facile"
            case .de:     return "🌱 Leicht"
                        default: return extra("k021", fallback: "🌱 Casual")
}
        case .normal:
            switch currentLanguage {
            case .zhHans: return "🌿 棋艺进阶"
            case .en:     return "🌿 Balanced"
            case .ja:     return "🌿 中級"
            case .ko:     return "🌿 중급"
            case .es:     return "🌿 Medio"
            case .fr:     return "🌿 Moyen"
            case .de:     return "🌿 Normal"
                        default: return extra("k022", fallback: "🌿 Balanced")
}
        case .hard:
            switch currentLanguage {
            case .zhHans: return "👑 智谋大师"
            case .en:     return "👑 Master"
            case .ja:     return "👑 上級"
            case .ko:     return "👑 상급"
            case .es:     return "👑 Difícil"
            case .fr:     return "👑 Difficile"
            case .de:     return "👑 Schwer"
                        default: return extra("k023", fallback: "👑 Master")
}
        }
    }
    
    func modeName(isVsAI: Bool) -> String {
        if isVsAI {
            switch currentLanguage {
            case .zhHans: return "👤 人机对决"
            case .en:     return "👤 vs AI"
            case .ja:     return "👤 AI対戦"
            case .ko:     return "👤 AI 대전"
            case .es:     return "👤 vs IA"
            case .fr:     return "👤 vs IA"
            case .de:     return "👤 Gegen KI"
                        default: return extra("k024", fallback: "👤 vs AI")
}
        } else {
            switch currentLanguage {
            case .zhHans: return "👥 双人同屏"
            case .en:     return "👥 2 Players"
            case .ja:     return "👥 二人対戦"
            case .ko:     return "👥 2인 대전"
            case .es:     return "👥 2 Jugadores"
            case .fr:     return "👥 2 Joueurs"
            case .de:     return "👥 2 Spieler"
                        default: return extra("k025", fallback: "👥 2 Players")
}
        }
    }
    
    var moveForMeBtn: String {
        switch currentLanguage {
        case .zhHans: return "🚀 帮我走这步\n(破局)"
        case .en:     return "🚀 Smart Move\n(Hint)"
        case .ja:     return "🚀 AIアシスト\n(推薦手)"
        case .ko:     return "🚀 추천 수\n(힌트)"
        case .es:     return "🚀 Sugerencia\n(Movimiento)"
        case .fr:     return "🚀 Coup Clé\n(Conseil)"
        case .de:     return "🚀 Zugtipp\n(Bester Zug)"
                default: return extra("k026", fallback: "🚀 Smart Move\n(Hint)")
}
    }
    
    var undoBtn: String {
        switch currentLanguage {
        case .zhHans: return "悔棋"
        case .en: return "Undo"
        case .ja: return "待った"
        case .ko: return "무르기"
        case .es: return "Deshacer"
        case .fr: return "Annuler"
        case .de: return "Zurück"
                default: return extra("k027", fallback: "Undo")
}
    }
    
    var restartBtn: String {
        switch currentLanguage {
        case .zhHans: return "重来"
        case .en: return "Restart"
        case .ja: return "やり直し"
        case .ko: return "다시하기"
        case .es: return "Reiniciar"
        case .fr: return "Recommencer"
        case .de: return "Neustart"
                default: return extra("k028", fallback: "Restart")
}
    }
    
    var rulePromptHint: String {
        switch currentLanguage {
        case .zhHans: return "📖 点击棋盘上任意动物，实时查看它能吃谁、怎么走。"
        case .en:     return "📖 Tap any piece to view moves & targets."
        case .ja:     return "📖 盤上の駒をタップすると、進路と捕獲対象を確認できます。"
        case .ko:     return "📖 말 선택 시 이동 가능한 위치와 규칙을 확인합니다."
        case .es:     return "📖 Toca una pieza para ver movimientos y capturas."
        case .fr:     return "📖 Touchez une pièce pour voir mouvements et cibles."
        case .de:     return "📖 Figur antippen, um Züge und Schlagziele zu sehen."
                default: return extra("k029", fallback: "📖 Tap any piece to view moves & targets.")
}
    }
    
    var redTrapLabel: String {
        switch currentLanguage {
        case .zhHans: return "红陷"
        case .en:     return "Trap"
        case .ja:     return "赤罠"
        case .ko:     return "함정"
        case .es:     return "Trampa"
        case .fr:     return "Piège"
        case .de:     return "Falle"
                default: return extra("k030", fallback: "Trap")
}
    }
    
    var blueTrapLabel: String {
        switch currentLanguage {
        case .zhHans: return "蓝陷"
        case .en:     return "Trap"
        case .ja:     return "青罠"
        case .ko:     return "함정"
        case .es:     return "Trampa"
        case .fr:     return "Piège"
        case .de:     return "Falle"
                default: return extra("k030", fallback: "Trap")
}
    }
    
    var redDenLabel: String {
        switch currentLanguage {
        case .zhHans: return "红穴"
        case .en:     return "Den"
        case .ja:     return "赤城"
        case .ko:     return "진영"
        case .es:     return "Guarida"
        case .fr:     return "Tanière"
        case .de:     return "Höhle"
                default: return extra("k031", fallback: "Den")
}
    }
    
    var blueDenLabel: String {
        switch currentLanguage {
        case .zhHans: return "蓝穴"
        case .en:     return "Den"
        case .ja:     return "青城"
        case .ko:     return "진영"
        case .es:     return "Guarida"
        case .fr:     return "Tanière"
        case .de:     return "Höhle"
                default: return extra("k031", fallback: "Den")
}
    }
    
    func shieldSkillText(_ count: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 神兽天降守穴 (\(count))"
        case .en:     return "🛡️ Guardian Teleport (\(count))"
        case .ja:     return "🛡️ 神獣防衛ワープ (\(count))"
        case .ko:     return "🛡️ 수호신 소환 (\(count))"
        case .es:     return "🛡️ Teletransporte Guardián (\(count))"
        case .fr:     return "🛡️ Téléportation Défensive (\(count))"
        case .de:     return "🛡️ Wächter-Teleport (\(count))"
                default: return extra("k032", "\(count)", fallback: "🛡️ Guardian Teleport (\(count))")
}
    }
    
    func frenzySkillText(_ count: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "✨ 妙手越级 (\(count))"
        case .en:     return "✨ Master Leap (\(count))"
        case .ja:     return "✨ 妙手跳躍 (\(count))"
        case .ko:     return "✨ 묘수 도약 (\(count))"
        case .es:     return "✨ Salto Magistral (\(count))"
        case .fr:     return "✨ Saut Magistral (\(count))"
        case .de:     return "✨ Meister-Sprung (\(count))"
                default: return extra("k033", "\(count)", fallback: "✨ Master Leap (\(count))")
}
    }
    
    func freezeSkillText(_ count: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "❄️ 寒冰禁锢 (\(count))"
        case .en:     return "❄️ Frost Freeze (\(count))"
        case .ja:     return "❄️ 氷霜結界 (\(count))"
        case .ko:     return "❄️ 빙결 결계 (\(count))"
        case .es:     return "❄️ Congelación (\(count))"
        case .fr:     return "❄️ Gel Glacial (\(count))"
        case .de:     return "❄️ Frosteinfrierung (\(count))"
                default: return extra("k034", "\(count)", fallback: "❄️ Frost Freeze (\(count))")
}
    }

    func shieldSkillCoinText(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 神兽守穴·\(cost)币"
        case .en:     return "🛡️ Guard·\(cost)c"
        case .ja:     return "🛡️ 神獣·\(cost)幣"
        case .ko:     return "🛡️ 수호신·\(cost)c"
        case .es:     return "🛡️ Guard·\(cost)m"
        case .fr:     return "🛡️ Garde·\(cost)p"
        case .de:     return "🛡️ Schutz·\(cost)M"
                default: return extra("k035", "\(cost)", fallback: "🛡️ Guard·\(cost)c")
}
    }

    func frenzySkillCoinText(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "✨ 妙手越级·\(cost)币"
        case .en:     return "✨ Leap·\(cost)c"
        case .ja:     return "✨ 妙手·\(cost)幣"
        case .ko:     return "✨ 묘수·\(cost)c"
        case .es:     return "✨ Salto·\(cost)m"
        case .fr:     return "✨ Saut·\(cost)p"
        case .de:     return "✨ Sprung·\(cost)M"
                default: return extra("k036", "\(cost)", fallback: "✨ Leap·\(cost)c")
}
    }

    func freezeSkillCoinText(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "❄️ 寒冰禁锢·\(cost)币"
        case .en:     return "❄️ Freeze·\(cost)c"
        case .ja:     return "❄️ 氷結·\(cost)幣"
        case .ko:     return "❄️ 빙결·\(cost)c"
        case .es:     return "❄️ Hielo·\(cost)m"
        case .fr:     return "❄️ Gel·\(cost)p"
        case .de:     return "❄️ Frost·\(cost)M"
                default: return extra("k037", "\(cost)", fallback: "❄️ Freeze·\(cost)c")
}
    }
    
    var aiSkillsTitle: String {
        switch currentLanguage {
        case .zhHans: return "AI 绝技"
        case .en:     return "AI Skills"
        case .ja:     return "AI 技"
        case .ko:     return "AI 스킬"
        case .es:     return "Habilidades IA"
        case .fr:     return "Compétences IA"
        case .de:     return "KI-Skills"
                default: return extra("k038", fallback: "AI Skills")
}
    }
    
    var victoryTitle: String {
        switch currentLanguage {
        case .zhHans: return "🎉 对决胜利！"
        case .en: return "🎉 Victory!"
        case .ja: return "🎉 勝利！"
        case .ko: return "🎉 승리!"
        case .es: return "🎉 ¡Victoria!"
        case .fr: return "🎉 Victoire !"
        case .de: return "🎉 Sieg!"
                default: return extra("k039", fallback: "🎉 Victory!")
}
    }
    
    var defeatTitle: String {
        switch currentLanguage {
        case .zhHans: return "💔 遗憾落败"
        case .en: return "💔 Defeat"
        case .ja: return "💔 敗北"
        case .ko: return "💔 패배"
        case .es: return "💔 Derrota"
        case .fr: return "💔 Défaite"
        case .de: return "💔 Niederlage"
                default: return extra("k040", fallback: "💔 Defeat")
}
    }
    
    var playAgainBtn: String {
        switch currentLanguage {
        case .zhHans: return "再来一局"
        case .en: return "Play Again"
        case .ja: return "もう一度"
        case .ko: return "다시 대국"
        case .es: return "Jugar otra vez"
        case .fr: return "Rejouer"
        case .de: return "Nochmal spielen"
                default: return extra("k041", fallback: "Play Again")
}
    }
    
    var ruleSheetTitle: String {
        switch currentLanguage {
        case .zhHans: return "📖 斗兽棋经典对弈规则"
        case .en:     return "📖 Jungle Chess Rules"
        case .ja:     return "📖 闘獣棋の遊び方とルール"
        case .ko:     return "📖 투수기 대국 규칙"
        case .es:     return "📖 Reglas de Ajedrez de la Selva"
        case .fr:     return "📖 Règles du Combat des Animaux"
        case .de:     return "📖 Dschungelschach Regeln"
                default: return extra("k042", fallback: "📖 Jungle Chess Rules")
}
    }
    
    var ruleHierarchyTitle: String {
        switch currentLanguage {
        case .zhHans: return "1. 动物食物链等级 (从大到小)"
        case .en:     return "1. Animal Rank Hierarchy (Highest to Lowest)"
        case .ja:     return "1. 動物の強さ序列 (強い順)"
        case .ko:     return "1. 동물 서열 계급 (높은 순)"
        case .es:     return "1. Jerarquía de Animales (Mayor a Menor)"
        case .fr:     return "1. Hiérarchie des Animaux (Plus Fort au Plus Faible)"
        case .de:     return "1. Tier-Rangfolge (Stärkste zuerst)"
                default: return extra("k043", fallback: "1. Animal Rank Hierarchy (Highest to Lowest)")
}
    }
    
    var ruleSpecialAbilitiesTitle: String {
        switch currentLanguage {
        case .zhHans: return "2. 特殊地形与特殊能力"
        case .en:     return "2. Special Terrain & Abilities"
        case .ja:     return "2. 特殊地形と特殊能力"
        case .ko:     return "2. 특수 지형 및 특수 능력"
        case .es:     return "2. Terrenos y Habilidades Especiales"
        case .fr:     return "2. Terrains et Capacités Spéciales"
        case .de:     return "2. Spezial-Terrain & Fähigkeiten"
                default: return extra("k044", fallback: "2. Special Terrain & Abilities")
}
    }
    
    var ruleWinConditionTitle: String {
        switch currentLanguage {
        case .zhHans: return "3. 胜负判定条件"
        case .en:     return "3. Win / Loss Conditions"
        case .ja:     return "3. 勝敗の判定条件"
        case .ko:     return "3. 승패 결정 조건"
        case .es:     return "3. Condiciones de Victoria"
        case .fr:     return "3. Conditions de Victoire"
        case .de:     return "3. Siegbedingungen"
                default: return extra("k045", fallback: "3. Win / Loss Conditions")
}
    }
    
    var ruleWinConditionDesc: String {
        switch currentLanguage {
        case .zhHans: return "任一方动物进入对方兽穴（大本营）即直接获胜；或将对方全部动物吃光亦可获胜。"
        case .en:     return "Entering the opponent's Den immediately wins the match; capturing all opposing pieces also wins."
        case .ja:     return "相手の獣穴(城)に入城するか、相手の全コマを捕獲すると勝利となります。"
        case .ko:     return "상대방의 진영(동굴)에 들어가거나 모든 적 말을 잡으면 승리합니다."
        case .es:     return "Entrar en la guarida enemiga o capturar todas las piezas rivales otorga la victoria inmediata."
        case .fr:     return "Entrer dans la tanière ennemie ou capturer toutes les pièces adverses assure la victoire immédiate."
        case .de:     return "Das Betreten der gegnerischen Höhle oder das Schlagen aller gegnerischen Figuren führt zum Sieg."
                default: return extra("k046", fallback: "Entering the opponent's Den immediately wins the match; capturing all opposing pieces also wins.")
}
    }
    
    var languagePickerTitle: String {
        switch currentLanguage {
        case .zhHans: return "🌐 切换语言"
        case .en:     return "🌐 Language"
        case .ja:     return "🌐 言語切替"
        case .ko:     return "🌐 언어 변경"
        case .es:     return "🌐 Idioma"
        case .fr:     return "🌐 Langue"
        case .de:     return "🌐 Sprache"
                default: return extra("k047", fallback: "🌐 Language")
}
    }
    
    var closeBtn: String {
        switch currentLanguage {
        case .zhHans: return "我知道了，回到首页"
        case .en: return "Got it, Home"
        case .ja: return "了解・ホームへ戻る"
        case .ko: return "확인 · 홈으로"
        case .es: return "Entendido, Inicio"
        case .fr: return "Compris, Accueil"
        case .de: return "Verstanden, Menü"
                default: return extra("k048", fallback: "Got it, Home")
}
    }

    var backToGameCloseBtn: String {
        switch currentLanguage {
        case .zhHans: return "我知道了，回到游戏"
        case .en: return "Got it, Back to Game"
        case .ja: return "了解・ゲームへ戻る"
        case .ko: return "확인 · 게임으로"
        case .es: return "Entendido, Volver"
        case .fr: return "Compris, Retour"
        case .de: return "Verstanden, Zurück"
                default: return extra("k049", fallback: "Got it, Back to Game")
}
    }
    
    var highlightBtn: String {
        switch currentLanguage {
        case .zhHans: return "高亮显示"
        case .en: return "Highlight"
        case .ja: return "強調表示"
        case .ko: return "강조 표시"
        case .es: return "Resaltar"
        case .fr: return "Surbrillance"
        case .de: return "Hervorheben"
                default: return extra("k050", fallback: "Highlight")
}
    }
    
    var depth3DeductionTitle: String {
        switch currentLanguage {
        case .zhHans: return "🔮 3步深度推演:"
        case .en: return "🔮 3-Step Forecast:"
        case .ja: return "🔮 3手読み予測:"
        case .ko: return "🔮 3수 수읽기 예측:"
        case .es: return "🔮 Predicción a 3 pasos:"
        case .fr: return "🔮 Prévision à 3 coups :"
        case .de: return "🔮 3-Züge Vorschau:"
                default: return extra("k051", fallback: "🔮 3-Step Forecast:")
}
    }
    
    var deducingBestMove: String {
        switch currentLanguage {
        case .zhHans: return "正在推演全局最优路线..."
        case .en: return "Calculating optimal move..."
        case .ja: return "最適手を分析中..."
        case .ko: return "최적의 수를 계산하는 중..."
        case .es: return "Calculando la mejor jugada..."
        case .fr: return "Calcul du meilleur coup en cours..."
        case .de: return "Berechne optimalen Zug..."
                default: return extra("k052", fallback: "Calculating optimal move...")
}
    }
    
    var frenzyBannerText: String {
        switch currentLanguage {
        case .zhHans: return "✨【妙手越级已开启】：2回合内你的所有动物可越级吃掉对方棋子！"
        case .en:     return "✨【Master Leap Activated】: For 2 turns, all your pieces can capture higher-ranked opponents!"
        case .ja:     return "✨【妙手跳躍発動】：2ターンの間、味方全駒が格上の駒を捕獲可能！"
        case .ko:     return "✨【묘수 발동】：2턴 동안 모든 아군 말이 상위 등급의 말을 잡을 수 있습니다!"
        case .es:     return "✨【Salto Magistral Activado】: ¡Durante 2 turnos tus animales pueden comer rangos superiores!"
        case .fr:     return "✨【Saut Magistral Activé】: Pendant 2 tours, vos animaux capturent les rangs supérieurs !"
        case .de:     return "✨【Meister-Sprung Aktiviert】: Für 2 Runden können deine Tiere stärkere Figuren schlagen!"
                default: return extra("k053", fallback: "✨【Master Leap Activated】: For 2 turns, all your pieces can capture higher-ranked opponents!")
}
    }
    
    func shieldBannerText(pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "🛡️【神兽天降】：【\(pieceName)】已瞬间传送回防大本营咽喉要道！"
        case .en:     return "🛡️【Guardian Teleport】: [\(pieceName)] teleported to defend the home den choke point!"
        case .ja:     return "🛡️【神獣防衛ワープ】：[\(pieceName)]が自陣獣穴の要所へ瞬間移動しました！"
        case .ko:     return "🛡️【수호신 소환】：[\(pieceName)] 말이 진영 요충지로 순간이동했습니다!"
        case .es:     return "🛡️【Teletransporte Guardián】: ¡[\(pieceName)] se ha teletransportado para defender la guarida!"
        case .fr:     return "🛡️【Téléportation Défensive】: [\(pieceName)] téléporté pour défendre la tanière !"
        case .de:     return "🛡️【Wächter-Teleport】: [\(pieceName)] zum Schutz der Höhle teleportiert!"
                default: return extra("k054", "\(pieceName)", fallback: "🛡️【Guardian Teleport】: [\(pieceName)] teleported to defend the home den choke point!")
}
    }
    
    func freezeBannerText(pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "❄️【寒冰禁锢】：对方【\(pieceName)】已被冰封 1 回合，无法移动！"
        case .en:     return "❄️【Frost Freeze】: Opponent's [\(pieceName)] is frozen for 1 turn and cannot move!"
        case .ja:     return "❄️【氷霜結界】：相手の[\(pieceName)]が1ターンの間氷結し移動不能！"
        case .ko:     return "❄️【빙결 결계】：상대방의 [\(pieceName)] 말이 1턴 동안 얼어붙어 이동할 수 없습니다!"
        case .es:     return "❄️【Congelación】：¡El [\(pieceName)] enemigo está congelado por 1 turno!"
        case .fr:     return "❄️【Gel Glacial】：[\(pieceName)] ennemi est gelé pendant 1 tour !"
        case .de:     return "❄️【Frosteinfrierung】：Gegnerischer [\(pieceName)] für 1 Zug eingefroren!"
                default: return extra("k055", "\(pieceName)", fallback: "❄️【Frost Freeze】: Opponent's [\(pieceName)] is frozen for 1 turn and cannot move!")
}
    }
    
    func aiShieldBannerText(pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "🤖 敌方 AI 启动【神兽天降】！【\(pieceName)】回防大本营前哨！"
        case .en:     return "🤖 Enemy AI triggered【Guardian Teleport】! [\(pieceName)] recalled to defend den!"
        case .ja:     return "🤖 相手AIが【神獣防衛ワープ】を発動！[\(pieceName)]が自陣獣穴へ回防！"
        case .ko:     return "🤖 상대 AI가 【수호신 소환】을 발동했습니다! [\(pieceName)] 진영 복귀!"
        case .es:     return "🤖 ¡La IA enemiga activó【Teletransporte Guardián】! [\(pieceName)] defiende la guarida!"
        case .fr:     return "🤖 L'IA ennemie a activé【Téléportation Défensive】! [\(pieceName)] défend la tanière !"
        case .de:     return "🤖 Gegnerische KI aktiviert【Wächter-Teleport】! [\(pieceName)] verteidigt Höhle!"
                default: return extra("k056", "\(pieceName)", fallback: "🤖 Enemy AI triggered【Guardian Teleport】! [\(pieceName)] recalled to defend den!")
}
    }
    
    var aiFrenzyBannerText: String {
        switch currentLanguage {
        case .zhHans: return "🤖 敌方 AI 启动【妙手越级】！全员激活逆袭捕食特权！"
        case .en:     return "🤖 Enemy AI triggered【Master Leap】! All red pieces can leapfrog capture!"
        case .ja:     return "🤖 相手AIが【妙手跳躍】を発動！全赤駒が格上捕獲可能に！"
        case .ko:     return "🤖 상대 AI가 【묘수 도약】을 발동했습니다! 전원 역습 포식 가능!"
        case .es:     return "🤖 ¡La IA enemiga activó【Salto Magistral】! ¡Cualquier pieza puede capturar!"
        case .fr:     return "🤖 L'IA ennemie a activé【Saut Magistral】! Les pièces rouges peuvent capturer !"
        case .de:     return "🤖 Gegnerische KI aktiviert【Meister-Sprung】! Alle roten Figuren können schlagen!"
                default: return extra("k057", fallback: "🤖 Enemy AI triggered【Master Leap】! All red pieces can leapfrog capture!")
}
    }
    
    func aiFreezeBannerText(pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "🤖 敌方 AI 启动【寒冰禁锢】！你的【\(pieceName)】被冰封 1 回合无法移动！"
        case .en:     return "🤖 Enemy AI triggered【Frost Freeze】! Your [\(pieceName)] is frozen for 1 turn!"
        case .ja:     return "🤖 相手AIが【氷霜結界】を発動！あなたの[\(pieceName)]が1ターン氷結！"
        case .ko:     return "🤖 상대 AI가 【빙결 결계】를 발동했습니다! 당신의 [\(pieceName)] 말이 1턴 동안 빙결!"
        case .es:     return "🤖 ¡La IA enemiga activó【Congelación】! ¡Tu [\(pieceName)] está congelado!"
        case .fr:     return "🤖 L'IA ennemie a activé【Gel Glacial】! Votre [\(pieceName)] est gelé !"
        case .de:     return "🤖 Gegnerische KI aktiviert【Frosteinfrierung】! Dein [\(pieceName)] ist eingefroren!"
                default: return extra("k058", "\(pieceName)", fallback: "🤖 Enemy AI triggered【Frost Freeze】! Your [\(pieceName)] is frozen for 1 turn!")
}
    }
    
    var eatElephantBadge: String {
        switch currentLanguage {
        case .zhHans: return "吃大象"
        case .en: return "Eat Elephant"
        case .ja: return "象を捕獲"
        case .ko: return "코끼리 잡기"
        case .es: return "Comer Elefante"
        case .fr: return "Capturer Éléphant"
        case .de: return "Elefant schlagen"
                default: return extra("k059", fallback: "Eat Elephant")
}
    }
    
    var protectElephantBadge: String {
        switch currentLanguage {
        case .zhHans: return "灭鼠护象"
        case .en: return "Hunt Rat"
        case .ja: return "鼠退治"
        case .ko: return "쥐 퇴치"
        case .es: return "Cazar Rata"
        case .fr: return "Chasser le Rat"
        case .de: return "Ratte jagen"
                default: return extra("k060", fallback: "Hunt Rat")
}
    }
    
    func captureTargetBadge(_ type: AnimalType) -> String {
        let name = animalName(type)
        switch currentLanguage {
        case .zhHans: return "吃\(name)"
        case .en: return "Eat \(name)"
        case .ja: return "\(name)捕獲"
        case .ko: return "\(name) 잡기"
        case .es: return "Comer \(name)"
        case .fr: return "Capturer \(name)"
        case .de: return "\(name) schlagen"
                default: return extra("k061", "\(name)", fallback: "Eat \(name)")
}
    }
    
    var jumpRiverBadge: String {
        switch currentLanguage {
        case .zhHans: return "飞跃小河"
        case .en: return "Jump River"
        case .ja: return "渡河ジャンプ"
        case .ko: return "강 뛰어넘기"
        case .es: return "Saltar Río"
        case .fr: return "Sauter Rivière"
        case .de: return "Flusssprung"
                default: return extra("k062", fallback: "Jump River")
}
    }
    
    var winGameBadge: String {
        switch currentLanguage {
        case .zhHans: return "制胜赢"
        case .en: return "Checkmate"
        case .ja: return "詰み・勝利"
        case .ko: return "결정타 승리"
        case .es: return "Victoria"
        case .fr: return "Victoire"
        case .de: return "Siegzug"
                default: return extra("k063", fallback: "Checkmate")
}
    }
    
    func doctrineName(_ doctrine: StrategicDoctrine) -> String {
        switch doctrine {
        case .lionBlitz:
            switch currentLanguage {
            case .zhHans: return "🦁 狮王飞河跃进"
            case .en:     return "🦁 Lion River Leap"
            case .ja:     return "🦁 獅子渡河跳躍"
            case .ko:     return "🦁 사자 도하 도약"
            case .es:     return "🦁 Salto de León"
            case .fr:     return "🦁 Saut du Lion"
            case .de:     return "🦁 Löwen-Flusssprung"
                        default: return extra("k064", fallback: "🦁 Lion River Leap")
}
        case .elephantTank:
            switch currentLanguage {
            case .zhHans: return "🐘 象王稳步推进"
            case .en:     return "🐘 Elephant Advance"
            case .ja:     return "🐘 巨象中央推進"
            case .ko:     return "🐘 코끼리 정면 진격"
            case .es:     return "🐘 Avance de Elefante"
            case .fr:     return "🐘 Poussée de l'Éléphant"
            case .de:     return "🐘 Elefanten-Vormarsch"
                        default: return extra("k065", fallback: "🐘 Elephant Advance")
}
        case .ratStealth:
            switch currentLanguage {
            case .zhHans: return "🐭 灵鼠潜河入穴"
            case .en:     return "🐭 Rat River Infiltration"
            case .ja:     return "🐭 鼠の水中潜行"
            case .ko:     return "🐭 쥐 수중 침투"
            case .es:     return "🐭 Infiltración de Rata"
            case .fr:     return "🐭 Infiltration du Rat"
            case .de:     return "🐭 Ratten-Infiltration"
                        default: return extra("k066", fallback: "🐭 Rat River Infiltration")
}
        case .packHunt:
            switch currentLanguage {
            case .zhHans: return "🐺 狼豹多路包抄"
            case .en:     return "🐺 Wolf & Leopard Flank"
            case .ja:     return "🐺 狼豹包囲網"
            case .ko:     return "🐺 늑대 표범 협공"
            case .es:     return "🐺 Flanqueo de Lobos"
            case .fr:     return "🐺 Attaque en Meute"
            case .de:     return "🐺 Wolf-Leopard-Flanken"
                        default: return extra("k067", fallback: "🐺 Wolf & Leopard Flank")
}
        }
    }
    
    var recommendedMoveBadge: String {
        switch currentLanguage {
        case .zhHans: return "🎯 推荐走这"
        case .en: return "🎯 Best Move"
        case .ja: return "🎯 おすすめ"
        case .ko: return "🎯 추천 수"
        case .es: return "🎯 Mejor Jugada"
        case .fr: return "🎯 Meilleur Coup"
        case .de: return "🎯 Bester Zug"
                default: return extra("k068", fallback: "🎯 Best Move")
}
    }
    
    var lastOpponentMoveBadge: String {
        switch currentLanguage {
        case .zhHans: return "⚡敌步"
        case .en: return "⚡Opponent"
        case .ja: return "⚡相手の手"
        case .ko: return "⚡상대의 수"
        case .es: return "⚡Último"
        case .fr: return "⚡Adversaire"
        case .de: return "⚡Gegner"
                default: return extra("k069", fallback: "⚡Opponent")
}
    }
    
    var lastOpponentSourceBadge: String {
        switch currentLanguage {
        case .zhHans: return "起点"
        case .en: return "From"
        case .ja: return "始点"
        case .ko: return "시작"
        case .es: return "Desde"
        case .fr: return "Départ"
        case .de: return "Start"
                default: return extra("k070", fallback: "From")
}
    }
    
    func recommendedMoveHeadline(_ type: AnimalType) -> String {
        let name = animalName(type)
        switch currentLanguage {
        case .zhHans: return "👉 推荐走法: 移动【\(name)】"
        case .en:     return "👉 Best Move: Move [\(name)]"
        case .ja:     return "👉 推奨手: [\(name)]を進める"
        case .ko:     return "👉 추천 수: [\(name)] 이동"
        case .es:     return "👉 Jugada recomendada: Mover [\(name)]"
        case .fr:     return "👉 Coup recommandé : Déplacer [\(name)]"
        case .de:     return "👉 Empfohlener Zug: [\(name)] ziehen"
                default: return extra("k071", "\(name)", fallback: "👉 Best Move: Move [\(name)]")
}
    }
    
    var recommendedMoveDetail: String {
        switch currentLanguage {
        case .zhHans: return "向前推进阵型，压制对手！"
        case .en:     return "Advance pieces to maintain pressure!"
        case .ja:     return "前進して陣形を押し上げ、有利を拡大！"
        case .ko:     return "진형을 전진시켜 상대를 압박하세요!"
        case .es:     return "¡Avanza la formación para presionar al rival!"
        case .fr:     return "Avancez la formation pour maintenir la pression !"
        case .de:     return "Formierung vorrücken und Druck aufbauen!"
                default: return extra("k072", fallback: "Advance pieces to maintain pressure!")
}
    }
    
    func forecastStep1(_ type: AnimalType) -> String {
        let name = animalName(type)
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(name)】向前推进"
        case .en:     return "1️⃣ Advance [\(name)]"
        case .ja:     return "1️⃣ 味方 [\(name)] 前進"
        case .ko:     return "1️⃣ 아군 [\(name)] 전진"
        case .es:     return "1️⃣ Avanza [\(name)]"
        case .fr:     return "1️⃣ Avancer [\(name)]"
        case .de:     return "1️⃣ [\(name)] vorrücken"
                default: return extra("k073", "\(name)", fallback: "1️⃣ Advance [\(name)]")
}
    }
    
    func forecastStep2(_ type: AnimalType?) -> String {
        if let type = type {
            let name = animalName(type)
            switch currentLanguage {
            case .zhHans: return "2️⃣ 对方【\(name)】应对"
            case .en:     return "2️⃣ Opponent [\(name)] reacts"
            case .ja:     return "2️⃣ 敵方 [\(name)] 応戦"
            case .ko:     return "2️⃣ 적 [\(name)] 대응"
            case .es:     return "2️⃣ Rival [\(name)] responde"
            case .fr:     return "2️⃣ L'adversaire [\(name)] réagit"
            case .de:     return "2️⃣ Gegner [\(name)] reagiert"
                        default: return extra("k074", "\(name)", fallback: "2️⃣ Opponent [\(name)] reacts")
}
        } else {
            switch currentLanguage {
            case .zhHans: return "2️⃣ 对方应对"
            case .en:     return "2️⃣ Opponent reacts"
            case .ja:     return "2️⃣ 敵方応戦"
            case .ko:     return "2️⃣ 적 대응"
            case .es:     return "2️⃣ Rival responde"
            case .fr:     return "2️⃣ L'adversaire réagit"
            case .de:     return "2️⃣ Gegner reagiert"
                        default: return extra("k075", fallback: "2️⃣ Opponent reacts")
}
        }
    }
    
    var forecastStep3: String {
        switch currentLanguage {
        case .zhHans: return "3️⃣ 我方掌控主动"
        case .en: return "3️⃣ Seize board control"
        case .ja: return "3️⃣ 主導権を確保"
        case .ko: return "3️⃣ 주도권 장악"
        case .es: return "3️⃣ Tomar la iniciativa"
        case .fr: return "3️⃣ Prendre l'initiative"
        case .de: return "3️⃣ Initiative sichern"
                default: return extra("k076", fallback: "3️⃣ Seize board control")
}
    }
    
    // MARK: - 🎯 妙手建议与对局提示全套国际化

    var adviceWinHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🏆 锁定胜局！直接入穴！"
        case .en:     return "🏆 Winning Move!"
        case .ja:     return "🏆 王手・決勝の一手！"
        case .ko:     return "🏆 승리의 결정타!"
        case .es:     return "🏆 ¡Jugada Ganadora!"
        case .fr:     return "🏆 Coup Gagnant !"
        case .de:     return "🏆 Siegeszug!"
                default: return extra("k077", fallback: "🏆 Winning Move!")
}
    }

    var adviceWinDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方大本营空虚！直接一步走入兽穴，立刻赢得棋局！"
        case .en:     return "Enemy Den is unprotected! Capture it now to win immediately!"
        case .ja:     return "敵の獣穴が空いています！今すぐ占領して勝利を掴みましょう！"
        case .ko:     return "적 진영이 비었습니다! 즉시 진입하여 승리하세요!"
        case .es:     return "¡La guarida enemiga está desprotegida! ¡Ocúpala para ganar ya!"
        case .fr:     return "La tanière ennemie est sans défense ! Capturez-la pour gagner !"
        case .de:     return "Gegnerische Höhle ist ungeschützt! Sofort betreten und gewinnen!"
                default: return extra("k078", fallback: "Enemy Den is unprotected! Capture it now to win immediately!")
}
    }

    func adviceWinForecast(piece: String, winner: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】走入大本营 ➔ 🏆 \(winner)获胜！"
        case .en:     return "1️⃣ [\(piece)] enters Den ➔ 🏆 \(winner) Wins!"
        case .ja:     return "1️⃣ 味方 [\(piece)] 敵城突入 ➔ 🏆 \(winner) 勝利！"
        case .ko:     return "1️⃣ 아군 [\(piece)] 진영 침투 ➔ 🏆 \(winner) 승리!"
        case .es:     return "1️⃣ [\(piece)] entra a guarida ➔ 🏆 ¡\(winner) Gana!"
        case .fr:     return "1️⃣ [\(piece)] pénètre dans la tanière ➔ 🏆 \(winner) Gagne !"
        case .de:     return "1️⃣ [\(piece)] zieht in Höhle ➔ 🏆 \(winner) Siegt!"
                default: return extra("k079", "\(piece)", "\(winner)", fallback: "1️⃣ [\(piece)] enters Den ➔ 🏆 \(winner) Wins!")
}
    }

    var adviceWinBadge: String {
        switch currentLanguage {
        case .zhHans: return "🏆 占穴获胜"
        case .en: return "🏆 Win Game"
        case .ja: return "🏆 入城勝利"
        case .ko: return "🏆 진영 점령"
        case .es: return "🏆 Victoria"
        case .fr: return "🏆 Victoire"
        case .de: return "🏆 Höhlen-Sieg"
                default: return extra("k080", fallback: "🏆 Win Game")
}
    }

    var adviceCounterKillHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🛡️【门前解围·化险为夷】"
        case .en:     return "🛡️【Defend Den·Resolve Threat】"
        case .ja:     return "🛡️【本陣防衛・危機脱出】"
        case .ko:     return "🛡️【진영 방어・위기 극복】"
        case .es:     return "🛡️【¡Defender Entrada!】"
        case .fr:     return "🛡️【Défendre l'Entrée】"
        case .de:     return "🛡️【Höhleneingang sichern】"
                default: return extra("k081", fallback: "🛡️【Defend Den·Resolve Threat】")
}
    }

    func adviceCounterKillDetail(piece: String, inv: String) -> String {
        switch currentLanguage {
        case .zhHans: return "立刻用【\(piece)】吃掉大本营门前的对方【\(inv)】！"
        case .en:     return "Use [\(piece)] to capture [\(inv)] at your Den entrance!"
        case .ja:     return "今すぐ[\(piece)]で本陣前の[\(inv)]を捕獲しましょう！"
        case .ko:     return "[\(piece)] 말로 본진 앞의 [\(inv)] 말을 즉시 포획하세요!"
        case .es:     return "¡Usa tu [\(piece)] para capturar al [\(inv)] frente a la guarida!"
        case .fr:     return "Utilisez [\(piece)] pour intercepter le [\(inv)] !"
        case .de:     return "Schlage [\(inv)] vor der Höhle mit [\(piece)]!"
                default: return extra("k082", "\(piece)", "\(inv)", fallback: "Use [\(piece)] to capture [\(inv)] at your Den entrance!")
}
    }

    var adviceCounterKillBadge: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 门前解围"
        case .en: return "🛡️ Defend Den"
        case .ja: return "🛡️ 本陣防衛"
        case .ko: return "🛡️ 진영 수호"
        case .es: return "🛡️ Defender"
        case .fr: return "🛡️ Défendre"
        case .de: return "🛡️ Verteidigen"
                default: return extra("k083", fallback: "🛡️ Defend Den")
}
    }

    var adviceBlockGateHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🛡️【稳守要道·保卫大本营】"
        case .en:     return "🛡️【Block Choke Point】"
        case .ja:     return "🛡️【要所封鎖・本陣防衛】"
        case .ko:     return "🛡️【길목 차단・진영 방어】"
        case .es:     return "🛡️【¡Bloquear Paso Clave!】"
        case .fr:     return "🛡️【Bloquer l'accès au repaire】"
        case .de:     return "🛡️【Engpass blockieren】"
                default: return extra("k084", fallback: "🛡️【Block Choke Point】")
}
    }

    func adviceBlockGateDetail(piece: String, inv: String) -> String {
        switch currentLanguage {
        case .zhHans: return "对方【\(inv)】直逼大本营！立刻移动【\(piece)】堵住要道！"
        case .en:     return "Opponent [\(inv)] approaches Den! Move [\(piece)] to block the entrance!"
        case .ja:     return "相手の[\(inv)]が本陣へ迫っています！[\(piece)]で要所を塞ぎましょう！"
        case .ko:     return "상대 [\(inv)] 말이 접근 중입니다! [\(piece)] 말로 길목을 차단하세요!"
        case .es:     return "¡[\(inv)] se acerca! Mueve [\(piece)] para bloquear la entrada."
        case .fr:     return "L'adversaire [\(inv)] approche ! Déplacez [\(piece)] pour bloquer l'accès."
        case .de:     return "Gegnerischer [\(inv)] nähert sich! Mit [\(piece)] den Eingang sperren!"
                default: return extra("k085", "\(inv)", "\(piece)", fallback: "Opponent [\(inv)] approaches Den! Move [\(piece)] to block the entrance!")
}
    }

    var adviceBlockGateBadge: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 稳守要道"
        case .en: return "🛡️ Block Den"
        case .ja: return "🛡️ 要所防衛"
        case .ko: return "🛡️ 입구 방어"
        case .es: return "🛡️ Bloquear"
        case .fr: return "🛡️ Bloquer"
        case .de: return "🛡️ Blockieren"
                default: return extra("k086", fallback: "🛡️ Block Den")
}
    }

    var adviceFallBackHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🛡️【全速回防·守护家园】"
        case .en:     return "🛡️【Emergency Fallback】"
        case .ja:     return "🛡️【全力救援・本陣急行】"
        case .ko:     return "🛡️【긴급 회방・진영 복귀】"
        case .es:     return "🛡️【¡Regreso de Emergencia!】"
        case .fr:     return "🛡️【Repli d'Urgence】"
        case .de:     return "🛡️【Notfall-Rückzug】"
                default: return extra("k087", fallback: "🛡️【Emergency Fallback】")
}
    }

    func adviceFallBackDetail(piece: String, inv: String) -> String {
        switch currentLanguage {
        case .zhHans: return "大本营告急！立刻调动【\(piece)】全速回防阻截【\(inv)】！"
        case .en:     return "Den in danger! Rush [\(piece)] back to intercept [\(inv)]!"
        case .ja:     return "本陣が危険です！[\(piece)]を急行させて[\(inv)]を阻止しましょう！"
        case .ko:     return "진영이 위태롭습니다! [\(piece)] 말을 이동시켜 [\(inv)] 말을 저지하세요!"
        case .es:     return "¡Guarida en peligro! Retrocede [\(piece)] para interceptar a [\(inv)]."
        case .fr:     return "Tanière en danger ! Rapatriez [\(piece)] pour intercepter [\(inv)]."
        case .de:     return "Höhle in Gefahr! Mit [\(piece)] zurückeilen und [\(inv)] abfangen!"
                default: return extra("k088", "\(piece)", "\(inv)", fallback: "Den in danger! Rush [\(piece)] back to intercept [\(inv)]!")
}
    }

    var adviceFallBackBadge: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 紧急回防"
        case .en: return "🛡️ Fall Back"
        case .ja: return "🛡️ 緊急帰還"
        case .ko: return "🛡️ 긴급 방어"
        case .es: return "🛡️ Retroceder"
        case .fr: return "🛡️ Repli"
        case .de: return "🛡️ Rückzug"
                default: return extra("k089", fallback: "🛡️ Fall Back")
}
    }

    func adviceHomeDefenseForecast(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】紧急回防 ➔ 2️⃣ 对方推进受阻 ➔ 3️⃣ 稳固大本营"
        case .en:     return "1️⃣ [\(piece)] rushes back ➔ 2️⃣ Enemy attack stalled ➔ 3️⃣ Secure Den"
        case .ja:     return "1️⃣ 味方 [\(piece)] 救援 ➔ 2️⃣ 敵の進撃阻止 ➔ 3️⃣ 本陣防衛"
        case .ko:     return "1️⃣ 아군 [\(piece)] 복귀 ➔ 2️⃣ 적 공격 차단 ➔ 3️⃣ 진영 사수"
        case .es:     return "1️⃣ [\(piece)] retrocede ➔ 2️⃣ Ataque rival frenado ➔ 3️⃣ Guarida segura"
        case .fr:     return "1️⃣ [\(piece)] se replie ➔ 2️⃣ Attaque ennemie bloquée ➔ 3️⃣ Tanière sécurisée"
        case .de:     return "1️⃣ [\(piece)] eilt zurück ➔ 2️⃣ Angriff gestoppt ➔ 3️⃣ Höhle gesichert"
                default: return extra("k090", "\(piece)", fallback: "1️⃣ [\(piece)] rushes back ➔ 2️⃣ Enemy attack stalled ➔ 3️⃣ Secure Den")
}
    }

    var adviceRatSwimEvadeHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🌊【潜水避险·【鼠】遁入水中】"
        case .en:     return "🌊【Dive into River·Safe Escape】"
        case .ja:     return "🌊【水中退避！川へ潜入】"
        case .ko:     return "🌊【잠수 도피! 강으로 입수】"
        case .es:     return "🌊【Bucear en Río·Escape Seguro】"
        case .fr:     return "🌊【Plongée dans la Rivière】"
        case .de:     return "🌊【Ins Wasser tauchen·Sicherer Rückzug】"
                default: return extra("k091", fallback: "🌊【Dive into River·Safe Escape】")
}
    }

    var adviceRatSwimEvadeDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方棋子已贴身逼近！立刻跳入河中避险，陆地动物无法下水，绝对安全！"
        case .en:     return "Threat close by! Jump into the river where land animals cannot follow!"
        case .ja:     return "敵が接近中！陸の猛獣が入れない川へ飛び込み、安全を確保しましょう！"
        case .ko:     return "적이 근접했습니다! 육지 맹수가 들어올 수 없는 강으로 피신하세요!"
        case .es:     return "¡Enemigo cerca! Salta al río donde las fieras terrestres no pueden entrar."
        case .fr:     return "Menace proche ! Sautez dans la rivière, les fauves ne peuvent pas nager !"
        case .de:     return "Gegner nah! Springe in den Fluss, Landtiere können nicht folgen!"
                default: return extra("k092", fallback: "Threat close by! Jump into the river where land animals cannot follow!")
}
    }

    var adviceRatSwimEvadeBadge: String {
        switch currentLanguage {
        case .zhHans: return "🌊 遁水避险"
        case .en: return "🌊 Dive River"
        case .ja: return "🌊 水中退避"
        case .ko: return "🌊 강으로 피신"
        case .es: return "🌊 Al Río"
        case .fr: return "🌊 Nager"
        case .de: return "🌊 Ins Wasser"
                default: return extra("k093", fallback: "🌊 Dive River")
}
    }

    var adviceRatSwimEvadeForecast: String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【鼠】跳入河中 ➔ 2️⃣ 对方无法追赶 ➔ 3️⃣ 伺机渡河推进"
        case .en:     return "1️⃣ Rat dives into river ➔ 2️⃣ Beasts cannot follow ➔ 3️⃣ Flank enemy Den"
        case .ja:     return "1️⃣ 鼠が川へ潜入 ➔ 2️⃣ 敵追撃不能 ➔ 3️⃣ 対岸を伺う"
        case .ko:     return "1️⃣ 쥐 강 입수 ➔ 2️⃣ 적 추격 불가 ➔ 3️⃣ 빈집 기습 노림"
        case .es:     return "1️⃣ Rata salta al río ➔ 2️⃣ Fieras no pueden seguir ➔ 3️⃣ Infiltrar guarida"
        case .fr:     return "1️⃣ Le Rat plonge ➔ 2️⃣ Poursuite impossible ➔ 3️⃣ Contourner le repaire"
        case .de:     return "1️⃣ Ratte taucht ab ➔ 2️⃣ Gegner kann nicht folgen ➔ 3️⃣ Gegenangriff"
                default: return extra("k094", fallback: "1️⃣ Rat dives into river ➔ 2️⃣ Beasts cannot follow ➔ 3️⃣ Flank enemy Den")
}
    }

    var adviceRatFleeHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🚨【猛兽逼近·【鼠】撤离避险】"
        case .en:     return "🚨【Beast Nearby·Rat Retreat】"
        case .ja:     return "🚨【猛獣接近！鼠の緊急回避】"
        case .ko:     return "🚨【맹수 접근! 쥐 긴급 후퇴】"
        case .es:     return "🚨【¡Fiera Cerca! Retirada de Rata】"
        case .fr:     return "🚨【Fauve proche ! Fuite du Rat】"
        case .de:     return "🚨【Raubtier nah! Ratte flieht】"
                default: return extra("k095", fallback: "🚨【Beast Nearby·Rat Retreat】")
}
    }

    var adviceRatFleeDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方棋子就在旁边！立刻向后或向小河方向移动一步脱离危险！"
        case .en:     return "Enemy predator is next to you! Step back towards the river to escape danger!"
        case .ja:     return "敵が隣接しています！川や後方へ一歩下がって危険を回避しましょう！"
        case .ko:     return "적 맹수가 바로 옆에 있습니다! 뒤나 강 방향으로 한 칸 물러나세요!"
        case .es:     return "¡Fiera enemiga al lado! Da un paso atrás o hacia el río para escapar."
        case .fr:     return "Un prédateur est adjacent ! Reculez vers la rivière pour vous sauver !"
        case .de:     return "Raubtier steht neben dir! Nach hinten oder zum Fluss ausweichen!"
                default: return extra("k096", fallback: "Enemy predator is next to you! Step back towards the river to escape danger!")
}
    }

    var adviceRatFleeBadge: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 老鼠快跑"
        case .en: return "🛡️ Rat Flee"
        case .ja: return "🛡️ 鼠逃走"
        case .ko: return "🛡️ 쥐 도망"
        case .es: return "🛡️ Escapar"
        case .fr: return "🛡️ Fuir"
        case .de: return "🛡️ Flucht"
                default: return extra("k097", fallback: "🛡️ Rat Flee")
}
    }

    var adviceRatFleeForecast: String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【鼠】脱离危险区 ➔ 2️⃣ 避开对方捕捉 ➔ 3️⃣ 保全关键棋子"
        case .en:     return "1️⃣ Rat leaves danger zone ➔ 2️⃣ Avoid predator ➔ 3️⃣ Keep piece safe"
        case .ja:     return "1️⃣ 鼠が危険域を脱出 ➔ 2️⃣ 強敵の攻撃回避 ➔ 3️⃣ 貴重な戦力を温存"
        case .ko:     return "1️⃣ 쥐 위험 구역 탈출 ➔ 2️⃣ 적 공격 회피 ➔ 3️⃣ 전력 보존"
        case .es:     return "1️⃣ Rata sale del peligro ➔ 2️⃣ Esquiva al cazador ➔ 3️⃣ Conserva la pieza"
        case .fr:     return "1️⃣ Le Rat s'échappe ➔ 2️⃣ Évite le prédateur ➔ 3️⃣ Préserve la pièce"
        case .de:     return "1️⃣ Ratte entkommt ➔ 2️⃣ Schlag abgewendet ➔ 3️⃣ Figur gerettet"
                default: return extra("k098", fallback: "1️⃣ Rat leaves danger zone ➔ 2️⃣ Avoid predator ➔ 3️⃣ Keep piece safe")
}
    }

    func advicePieceRetreatHeadline(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "🚨【紧急避险·【\(piece)】快撤】"
        case .en:     return "🚨【Tactical Retreat: [\(piece)]】"
        case .ja:     return "🚨【緊急退避！[\(piece)]を引く】"
        case .ko:     return "🚨【긴급 후퇴: [\(piece)] 피신】"
        case .es:     return "🚨【Retirada Táctica: [\(piece)]】"
        case .fr:     return "🚨【Retraite Tactique : [\(piece)]】"
        case .de:     return "🚨【Taktischer Rückzug: [\(piece)]】"
                default: return extra("k099", "\(piece)", fallback: "🚨【Tactical Retreat: [\(piece)]】")
}
    }

    func advicePieceRetreatDetail(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "对方大子正虎视眈眈！立刻将【\(piece)】转移到安全格子避开锋芒！"
        case .en:     return "Enemy predators are lurking! Move [\(piece)] to a safe tile immediately!"
        case .ja:     return "敵が狙っています！今すぐ[\(piece)]を安全なマスへ退避させましょう！"
        case .ko:     return "상위 천적이 노리고 있습니다! [\(piece)] 말을 안전한 곳으로 이동하세요!"
        case .es:     return "¡Te acecha un enemigo superior! Mueve [\(piece)] a una casilla segura."
        case .fr:     return "Un prédateur vous guette ! Mettez [\(piece)] en sécurité immédiatement."
        case .de:     return "Stärkerer Gegner lauert! [\(piece)] sofort auf sicheres Feld ziehen!"
                default: return extra("k100", "\(piece)", fallback: "Enemy predators are lurking! Move [\(piece)] to a safe tile immediately!")
}
    }

    var advicePieceRetreatBadge: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 紧急避险"
        case .en: return "🛡️ Evade Danger"
        case .ja: return "🛡️ 緊急退避"
        case .ko: return "🛡️ 위험 회피"
        case .es: return "🛡️ Esquivar"
        case .fr: return "🛡️ Éviter"
        case .de: return "🛡️ Ausweichen"
                default: return extra("k101", fallback: "🛡️ Evade Danger")
}
    }

    func advicePieceRetreatForecast(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】避险撤退 ➔ 2️⃣ 对方扑空 ➔ 3️⃣ 保留子力"
        case .en:     return "1️⃣ [\(piece)] retreats ➔ 2️⃣ Enemy strike misses ➔ 3️⃣ Preserve army"
        case .ja:     return "1️⃣ [\(piece)] 緊急退避 ➔ 2️⃣ 敵の攻撃空振り ➔ 3️⃣ 戦力維持"
        case .ko:     return "1️⃣ [\(piece)] 후퇴 ➔ 2️⃣ 적 공격 무산 ➔ 3️⃣ 전력 보존"
        case .es:     return "1️⃣ [\(piece)] se retira ➔ 2️⃣ Rival falla ataque ➔ 3️⃣ Conserva fuerza"
        case .fr:     return "1️⃣ [\(piece)] recule ➔ 2️⃣ Attaque adverse déjouée ➔ 3️⃣ Garder la force"
        case .de:     return "1️⃣ [\(piece)] weicht aus ➔ 2️⃣ Gegner schlägt ins Leere ➔ 3️⃣ Kraft bewahrt"
                default: return extra("k102", "\(piece)", fallback: "1️⃣ [\(piece)] retreats ➔ 2️⃣ Enemy strike misses ➔ 3️⃣ Preserve army")
}
    }

    var adviceHuntRiverRatHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🐭【水中清障·打通航道】"
        case .en:     return "🐭【Clear River Rat·Open Path】"
        case .ja:     return "🐭【水中戦！相手の鼠を捕獲し航路開放】"
        case .ko:     return "🐭【수중전! 상대 쥐 포획 및 도하로 개방】"
        case .es:     return "🐭【Despejar Rata en Agua·Abrir Paso】"
        case .fr:     return "🐭【Voie Fluviale·Prendre le Rat】"
        case .de:     return "🐭【Flussratte fangen·Weg frei】"
                default: return extra("k103", fallback: "🐭【Clear River Rat·Open Path】")
}
    }

    var adviceHuntRiverRatDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方老鼠潜伏在水中阻挡猛虎跳河！立刻在水中将其吃掉，打通跳河路线！"
        case .en:     return "Enemy Rat blocks the river! Capture it in water to clear the river-jumping path!"
        case .ja:     return "相手の鼠が水中で跳河を妨害しています！水中で捕獲して渡河航路を開放しましょう！"
        case .ko:     return "상대 쥐가 수중에서 호랑이의 도하를 막고 있습니다! 물속에서 잡아 도하로를 여세요!"
        case .es:     return "¡La rata rival bloquea el río! Captúrala en el agua para despejar el salto fluvial."
        case .fr:     return "Le rat adverse bloque le saut ! Capturez-le dans l'eau pour libérer le passage."
        case .de:     return "Gegnerische Ratte blockiert den Sprung! Im Wasser schlagen und Weg freimachen!"
                default: return extra("k104", fallback: "Enemy Rat blocks the river! Capture it in water to clear the river-jumping path!")
}
    }

    var adviceHuntRiverRatBadge: String {
        switch currentLanguage {
        case .zhHans: return "🌊 破除水障"
        case .en: return "🌊 Clear River"
        case .ja: return "🌊 航路開放"
        case .ko: return "🌊 수로 개방"
        case .es: return "🌊 Despejar Río"
        case .fr: return "🌊 Voie Libre"
        case .de: return "🌊 Fluss frei"
                default: return extra("k105", fallback: "🌊 Clear River")
}
    }

    var adviceHuntRiverRatForecast: String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【鼠】水中吃掉对方老鼠 ➔ 2️⃣ 解除跳河阻挡 ➔ 3️⃣ 猛虎狮王跃河推进！"
        case .en:     return "1️⃣ Rat captures enemy Rat ➔ 2️⃣ Unblock river jump ➔ 3️⃣ Tiger & Lion leap across!"
        case .ja:     return "1️⃣ 鼠が相手の鼠を捕獲 ➔ 2️⃣ 跳河封鎖解除 ➔ 3️⃣ 獅子虎の渡河前進！"
        case .ko:     return "1️⃣ 쥐가 상대 쥐 포획 ➔ 2️⃣ 도하 봉쇄 해제 ➔ 3️⃣ 호랑이 사자 도하 전진!"
        case .es:     return "1️⃣ Rata captura rata rival ➔ 2️⃣ Desbloquea salto ➔ 3️⃣ ¡Tigre y León saltan el río!"
        case .fr:     return "1️⃣ Le Rat capture le rat rival ➔ 2️⃣ Voie libérée ➔ 3️⃣ Tigre et Lion sautent !"
        case .de:     return "1️⃣ Ratte schlägt Ratte ➔ 2️⃣ Flusssprung frei ➔ 3️⃣ Tiger & Löwe springen über!"
                default: return extra("k106", fallback: "1️⃣ Rat captures enemy Rat ➔ 2️⃣ Unblock river jump ➔ 3️⃣ Tiger & Lion leap across!")
}
    }

    var adviceUnderwaterPursuitHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🐭【水下推进·清除水障】"
        case .en:     return "🐭【Underwater Stealth·Pursuit】"
        case .ja:     return "🐭【水中前進！相手の鼠を牽制】"
        case .ko:     return "🐭【수중 전진! 상대 쥐 압박】"
        case .es:     return "🐭【Persecución Submarina】"
        case .fr:     return "🐭【Traque Aquatique】"
        case .de:     return "🐭【Unterwasser-Verfolgung】"
                default: return extra("k107", fallback: "🐭【Underwater Stealth·Pursuit】")
}
    }

    var adviceUnderwaterPursuitDetail: String {
        switch currentLanguage {
        case .zhHans: return "调动老鼠向水中对方老鼠靠近，准备清除水障！"
        case .en:     return "Move your Rat closer to the enemy Rat in the river to clear the waterway!"
        case .ja:     return "鼠を水中へ進め、相手の鼠を牽制して川を開放する準備をしましょう！"
        case .ko:     return "쥐를 움직여 수중의 상대 쥐를 압박하고 수로를 확보하세요!"
        case .es:     return "¡Acerca tu rata al enemigo en el agua para despejar el río!"
        case .fr:     return "Rapprochez votre Rat de l'adversaire pour libérer le fleuve !"
        case .de:     return "Ratte im Fluss näher an Gegner heranführen, um den Fluss zu befreien!"
                default: return extra("k108", fallback: "Move your Rat closer to the enemy Rat in the river to clear the waterway!")
}
    }

    var adviceUnderwaterPursuitBadge: String {
        switch currentLanguage {
        case .zhHans: return "🌊 水下清障"
        case .en: return "🌊 River Pursuit"
        case .ja: return "🌊 水中前進"
        case .ko: return "🌊 수중 전진"
        case .es: return "🌊 Despejar"
        case .fr: return "🌊 Poursuite"
        case .de: return "🌊 Verfolgung"
                default: return extra("k109", fallback: "🌊 River Pursuit")
}
    }

    var adviceUnderwaterPursuitForecast: String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【鼠】下水进逼 ➔ 2️⃣ 化解水中阻碍 ➔ 3️⃣ 打通跳河路线"
        case .en:     return "1️⃣ Rat advances in water ➔ 2️⃣ Corner enemy Rat ➔ 3️⃣ Clear river jump lane"
        case .ja:     return "1️⃣ 鼠が水中へ前進 ➔ 2️⃣ 相手の鼠を牽制 ➔ 3️⃣ 渡河ルート確保"
        case .ko:     return "1️⃣ 쥐 수중 전진 ➔ 2️⃣ 상대 쥐 압박 ➔ 3️⃣ 도하로 확보"
        case .es:     return "1️⃣ Rata avanza en río ➔ 2️⃣ Acorrala a rival ➔ 3️⃣ Abre paso al salto"
        case .fr:     return "1️⃣ Le Rat avance dans l'eau ➔ 2️⃣ Bloque le rival ➔ 3️⃣ Prépare le saut"
        case .de:     return "1️⃣ Ratte rückt im Wasser vor ➔ 2️⃣ Gegner bedrängt ➔ 3️⃣ Sprungweg frei"
                default: return extra("k110", fallback: "1️⃣ Rat advances in water ➔ 2️⃣ Corner enemy Rat ➔ 3️⃣ Clear river jump lane")
}
    }

    var adviceProtectElephantHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🐱【灵巧捕鼠·护卫神象】"
        case .en:     return "🐱【Guard Elephant·Take Rat】"
        case .ja:     return "🐱【象の護衛！鼠を捕獲】"
        case .ko:     return "🐱【코끼리 호위! 쥐 포획】"
        case .es:     return "🐱【Capturar Rata·Proteger Elefante】"
        case .fr:     return "🐱【Prendre le Rat·Protéger l'Éléphant】"
        case .de:     return "🐱【Ratte fangen·Elefant schützen】"
                default: return extra("k111", fallback: "🐱【Guard Elephant·Take Rat】")
}
    }

    func adviceProtectElephantDetail(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "对方老鼠逼近大象！立刻调动【\(piece)】将其吃掉，解除大象危机！"
        case .en:     return "Enemy Rat threatens your Elephant! Use [\(piece)] to eliminate the Rat!"
        case .ja:     return "相手の鼠が象に迫っています！[\(piece)]で捕獲して象の危機を救いましょう！"
        case .ko:     return "상대 쥐가 코끼리를 노립니다! [\(piece)] 말로 즉시 포획하여 위기를 넘기세요!"
        case .es:     return "¡Rata enemiga cerca del Elefante! ¡Usa [\(piece)] para atraparla!"
        case .fr:     return "Le rat adverse menace l'Éléphant ! Utilisez [\(piece)] pour le neutraliser !"
        case .de:     return "Gegnerische Ratte bedroht den Elefanten! Mit [\(piece)] Ratte schlagen!"
                default: return extra("k112", "\(piece)", fallback: "Enemy Rat threatens your Elephant! Use [\(piece)] to eliminate the Rat!")
}
    }

    var adviceProtectElephantBadge: String {
        switch currentLanguage {
        case .zhHans: return "🐱 捕鼠护象"
        case .en: return "🐱 Guard Elephant"
        case .ja: return "🐱 鼠退治護衛"
        case .ko: return "🐱 코끼리 보호"
        case .es: return "🐱 Proteger Elefante"
        case .fr: return "🐱 Protéger l'Éléphant"
        case .de: return "🐱 Elefant beschützen"
                default: return extra("k113", fallback: "🐱 Guard Elephant")
}
    }

    func adviceProtectElephantForecast(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】吃掉对方老鼠 ➔ 2️⃣ 大象危机解除 ➔ 3️⃣ 大象稳步推进！"
        case .en:     return "1️⃣ [\(piece)] captures Rat ➔ 2️⃣ Elephant danger resolved ➔ 3️⃣ Elephant charges freely!"
        case .ja:     return "1️⃣ [\(piece)] 敵鼠捕獲 ➔ 2️⃣ 象の危機解除 ➔ 3️⃣ 巨象が猛進撃！"
        case .ko:     return "1️⃣ [\(piece)] 쥐 처치 ➔ 2️⃣ 코끼리 위기 해소 ➔ 3️⃣ 코끼리 거침없는 진격!"
        case .es:     return "1️⃣ [\(piece)] captura Rata ➔ 2️⃣ Elefante a salvo ➔ 3️⃣ ¡Elefante imparable!"
        case .fr:     return "1️⃣ [\(piece)] élimine le Rat ➔ 2️⃣ Danger écarté ➔ 3️⃣ L'Éléphant est inarrêtable !"
        case .de:     return "1️⃣ [\(piece)] schlägt Ratte ➔ 2️⃣ Gefahr gebannt ➔ 3️⃣ Elefant stürmt ungehindert vor!"
                default: return extra("k114", "\(piece)", fallback: "1️⃣ [\(piece)] captures Rat ➔ 2️⃣ Elephant danger resolved ➔ 3️⃣ Elephant charges freely!")
}
    }

    var adviceElephantEscapeHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🐘【大象避险·紧急脱离】"
        case .en:     return "🐘【Elephant Evade·Flee Rat】"
        case .ja:     return "🐘【巨象脱出！鼠から退避】"
        case .ko:     return "🐘【코끼리 피신! 쥐로부터 탈출】"
        case .es:     return "🐘【Escape de Elefante·Evitar Rata】"
        case .fr:     return "🐘【Évasion de l'Éléphant】"
        case .de:     return "🐘【Elefant weicht Ratte aus】"
                default: return extra("k115", fallback: "🐘【Elephant Evade·Flee Rat】")
}
    }

    var adviceElephantEscapeDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方老鼠近在咫尺！大象立刻退开脱离危险！"
        case .en:     return "Enemy Rat is adjacent! Retreat Elephant immediately to avoid capture!"
        case .ja:     return "相手の鼠が隣にいます！象を一歩引いて危険から逃れましょう！"
        case .ko:     return "상대 쥐가 인접했습니다! 코끼리를 즉시 물러나게 하여 위기를 피하세요!"
        case .es:     return "¡La rata enemiga está al lado! ¡Mueve el Elefante para ponerlo a salvo!"
        case .fr:     return "Le rat adverse est adjacent ! Reculez l'Éléphant immédiatement !"
        case .de:     return "Ratte steht direkt daneben! Elefant sofort außer Reichweite ziehen!"
                default: return extra("k116", fallback: "Enemy Rat is adjacent! Retreat Elephant immediately to avoid capture!")
}
    }

    var adviceElephantEscapeBadge: String {
        switch currentLanguage {
        case .zhHans: return "🐘 大象避险"
        case .en: return "🐘 Elephant Flee"
        case .ja: return "🐘 象退避"
        case .ko: return "🐘 코끼리 피신"
        case .es: return "🐘 Elefante a Salvo"
        case .fr: return "🐘 Éléphant Sauf"
        case .de: return "🐘 Elefant in Sicherheit"
                default: return extra("k117", fallback: "🐘 Elephant Flee")
}
    }

    var adviceElephantEscapeForecast: String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 大象拉开距离 ➔ 2️⃣ 猫狗配合 ➔ 3️⃣ 稳妥吃掉老鼠"
        case .en:     return "1️⃣ Elephant steps back ➔ 2️⃣ Cat/Dog flank ➔ 3️⃣ Eliminate threat"
        case .ja:     return "1️⃣ 象が距離を取る ➔ 2️⃣ 猫犬で連携 ➔ 3️⃣ 確実に鼠を捕獲"
        case .ko:     return "1️⃣ 코끼리 거리 벌림 ➔ 2️⃣ 고양이·개 연계 ➔ 3️⃣ 쥐 안정적 포획"
        case .es:     return "1️⃣ Elefante se aleja ➔ 2️⃣ Gato/Perro flanquean ➔ 3️⃣ Eliminar rata"
        case .fr:     return "1️⃣ L'Éléphant prend distance ➔ 2️⃣ Chat/Chien encerclent ➔ 3️⃣ Neutraliser le rat"
        case .de:     return "1️⃣ Elefant gewinnt Distanz ➔ 2️⃣ Katze/Hund flankieren ➔ 3️⃣ Ratte ausschalten"
                default: return extra("k118", fallback: "1️⃣ Elephant steps back ➔ 2️⃣ Cat/Dog flank ➔ 3️⃣ Eliminate threat")
}
    }

    var adviceFlankRatHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🐺【合围老鼠·护卫大象】"
        case .en:     return "🐺【Flank Rat·Protect Elephant】"
        case .ja:     return "🐺【鼠包囲！象を守護】"
        case .ko:     return "🐺【쥐 포위! 코끼리 호위】"
        case .es:     return "🐺【Acorralar Rata·Guardar Elefante】"
        case .fr:     return "🐺【Encercler le Rat·Garder l'Éléphant】"
        case .de:     return "🐺【Ratte umstellen·Elefant decken】"
                default: return extra("k119", fallback: "🐺【Flank Rat·Protect Elephant】")
}
    }

    func adviceFlankRatDetail(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "调动【\(piece)】向对方老鼠配合合围，保护大象！"
        case .en:     return "Move [\(piece)] closer to pinch the enemy Rat and keep Elephant safe!"
        case .ja:     return "[\(piece)]で相手の鼠に接近して包囲網を敷き、象を守りましょう！"
        case .ko:     return "[\(piece)] 말로 상대 쥐를 압박하여 코끼리를 안전하게 지키세요!"
        case .es:     return "¡Mueve [\(piece)] para cortar el paso a la rata y blindar al Elefante!"
        case .fr:     return "Avancez [\(piece)] pour encercler le rat et sécuriser l'Éléphant !"
        case .de:     return "Mit [\(piece)] die Ratte stellen und den Elefanten absichern!"
                default: return extra("k120", "\(piece)", fallback: "Move [\(piece)] closer to pinch the enemy Rat and keep Elephant safe!")
}
    }

    var adviceFlankRatBadge: String {
        switch currentLanguage {
        case .zhHans: return "🐺 合围老鼠"
        case .en: return "🐺 Flank Rat"
        case .ja: return "🐺 鼠包囲"
        case .ko: return "🐺 쥐 포위"
        case .es: return "🐺 Acorralar"
        case .fr: return "🐺 Encercler"
        case .de: return "🐺 Umstellen"
                default: return extra("k121", fallback: "🐺 Flank Rat")
}
    }

    func adviceFlankRatForecast(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】合围老鼠 ➔ 2️⃣ 逼退老鼠 ➔ 3️⃣ 护卫大象"
        case .en:     return "1️⃣ [\(piece)] corners Rat ➔ 2️⃣ Force Rat back ➔ 3️⃣ Guard Elephant"
        case .ja:     return "1️⃣ [\(piece)] 包囲 ➔ 2️⃣ 相手の鼠を後退させる ➔ 3️⃣ 象を護衛"
        case .ko:     return "1️⃣ [\(piece)] 포위 ➔ 2️⃣ 상대 쥐 격퇴 ➔ 3️⃣ 코끼리 수호"
        case .es:     return "1️⃣ [\(piece)] acorrala a rata ➔ 2️⃣ Rata retrocede ➔ 3️⃣ Elefante a salvo"
        case .fr:     return "1️⃣ [\(piece)] cerne le rat ➔ 2️⃣ Fait fuir le rival ➔ 3️⃣ Éléphant protégé"
        case .de:     return "1️⃣ [\(piece)] bedrängt Ratte ➔ 2️⃣ Ratte weicht zurück ➔ 3️⃣ Elefant sicher"
                default: return extra("k122", "\(piece)", fallback: "1️⃣ [\(piece)] corners Rat ➔ 2️⃣ Force Rat back ➔ 3️⃣ Guard Elephant")
}
    }

    func adviceProfitableTradeHeadline(piece: String, cap: String, isRatElephant: Bool) -> String {
        if isRatElephant {
            switch currentLanguage {
            case .zhHans: return "⚡️【棋局大赚·以鼠换象】"
            case .en:     return "⚡️【High-Value Trade: Rat for Elephant!】"
            case .ja:     return "⚡️【超好手！鼠で敵巨象を相討ち】"
            case .ko:     return "⚡️【대이득! 쥐로 코끼리 교환】"
            case .es:     return "⚡️【¡Gran Canje: Rata por Elefante!】"
            case .fr:     return "⚡️【Échange Royal : Rat contre Éléphant !】"
            case .de:     return "⚡️【Genialer Tausch: Ratte gegen Elefant!】"
                        default: return extra("k123", fallback: "⚡️【High-Value Trade: Rat for Elephant!】")
}
        } else {
            switch currentLanguage {
            case .zhHans: return "⚡️【巧妙兑子·以\(piece)换\(cap)】"
            case .en:     return "⚡️【Favorable Trade: [\(piece)] for [\(cap)]】"
            case .ja:     return "⚡️【有利な交換！[\(piece)]で[\(cap)]を取る】"
            case .ko:     return "⚡️【유리한 교환: [\(piece)]로 [\(cap)] 포획】"
            case .es:     return "⚡️【Intercambio Favorable: [\(piece)] por [\(cap)]】"
            case .fr:     return "⚡️【Échange Favorable : [\(piece)] contre [\(cap)]】"
            case .de:     return "⚡️【Günstiger Abtausch: [\(piece)] gegen [\(cap)]】"
                        default: return extra("k124", "\(piece)", "\(cap)", fallback: "⚡️【Favorable Trade: [\(piece)] for [\(cap)]】")
}
        }
    }

    func adviceProfitableTradeDetail(cap: String, netProfit: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "吃掉【\(cap)】后虽会被反吃，但我方用小换大，净赚 +\(netProfit) 子力优势，大赚！"
        case .en:     return "Trading [\(cap)] will invite counter-attack, but you gain +\(netProfit) net army advantage!"
        case .ja:     return "[\(cap)]捕獲後に反撃を受けますが、戦力差 +\(netProfit) の大幅黒字交換です！"
        case .ko:     return "[\(cap)]을 잡은 후 반격을 받지만, 전투력 +\(netProfit) 이득인 훌륭한 교환입니다!"
        case .es:     return "¡Aunque contraataquen tras comer [\(cap)], ganas +\(netProfit) de ventaja táctica!"
        case .fr:     return "Capturer [\(cap)] provoquera une riposte, mais vous gagnez +\(netProfit) en valeur !"
        case .de:     return "Das Schlagen von [\(cap)] bringt Gegenangriff, aber +\(netProfit) taktischen Vorteil!"
                default: return extra("k125", "\(cap)", "\(netProfit)", fallback: "Trading [\(cap)] will invite counter-attack, but you gain +\(netProfit) net army advantage!")
}
    }

    func adviceProfitableTradeBadge(netProfit: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "🟣 净赚+\(netProfit)"
        case .en: return "🟣 Gain +\(netProfit)"
        case .ja: return "🟣 得+\(netProfit)"
        case .ko: return "🟣 이득+\(netProfit)"
        case .es: return "🟣 Gana +\(netProfit)"
        case .fr: return "🟣 Gain +\(netProfit)"
        case .de: return "🟣 Gewinn+\(netProfit)"
                default: return extra("k126", "\(netProfit)", fallback: "🟣 Gain +\(netProfit)")
}
    }

    var enemyStrongPiece: String {
        switch currentLanguage {
        case .zhHans: return "对方棋子"
        case .en: return "Enemy"
        case .ja: return "相手の駒"
        case .ko: return "상대 말"
        case .es: return "Fiera rival"
        case .fr: return "Fauve ennemi"
        case .de: return "Gegner"
                default: return extra("k127", fallback: "Enemy")
}
    }

    func adviceProfitableTradeForecast(piece: String, cap: String, capVal: Int, oppKiller: String, pieceVal: Int, netProfit: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】吃【\(cap)】(+\(capVal)) ➔ 2️⃣ 对方【\(oppKiller)】吃【\(piece)】(-\(pieceVal)) ➔ 3️⃣ 我方净赚 +\(netProfit) 子力优势！"
        case .en:     return "1️⃣ [\(piece)] eats [\(cap)] (+\(capVal)) ➔ 2️⃣ Opponent [\(oppKiller)] eats [\(piece)] (-\(pieceVal)) ➔ 3️⃣ Net gain +\(netProfit)!"
        case .ja:     return "1️⃣ [\(piece)]が[\(cap)]を捕獲 (+\(capVal)) ➔ 2️⃣ 敵[\(oppKiller)]が反撃 (-\(pieceVal)) ➔ 3️⃣ 差引 +\(netProfit) の大勝利！"
        case .ko:     return "1️⃣ [\(piece)]로 [\(cap)] 잡음 (+\(capVal)) ➔ 2️⃣ 적 [\(oppKiller)] 반격 (-\(pieceVal)) ➔ 3️⃣ 순수 +\(netProfit) 이득!"
        case .es:     return "1️⃣ [\(piece)] come [\(cap)] (+\(capVal)) ➔ 2️⃣ Rival [\(oppKiller)] contraataca (-\(pieceVal)) ➔ 3️⃣ ¡Ganancia neta +\(netProfit)!"
        case .fr:     return "1️⃣ [\(piece)] prend [\(cap)] (+\(capVal)) ➔ 2️⃣ L'adversaire riposte (-\(pieceVal)) ➔ 3️⃣ Gain net +\(netProfit) !"
        case .de:     return "1️⃣ [\(piece)] schlägt [\(cap)] (+\(capVal)) ➔ 2️⃣ Gegnertausch [\(oppKiller)] (-\(pieceVal)) ➔ 3️⃣ Netto-Vorteil +\(netProfit)!"
                default: return extra("k128", "\(piece)", "\(cap)", "\(capVal)", "\(oppKiller)", "\(piece)", "\(pieceVal)", "\(netProfit)", fallback: "1️⃣ [\(piece)] eats [\(cap)] (+\(capVal)) ➔ 2️⃣ Opponent [\(oppKiller)] eats [\(piece)] (-\(pieceVal)) ➔ 3️⃣ Net gain +\(netProfit)!")
}
    }

    var adviceBadTradeHeadline: String {
        switch currentLanguage {
        case .zhHans: return "⚠️【亏本兑子·不建议走】"
        case .en:     return "⚠️【Unfavorable Trade·Caution】"
        case .ja:     return "⚠️【損な交換！非推奨】"
        case .ko:     return "⚠️【손해 교환! 비추천】"
        case .es:     return "⚠️【Intercambio Desfavorable】"
        case .fr:     return "⚠️【Échange Désavantageux】"
        case .de:     return "⚠️【Verlustreicher Abtausch】"
                default: return extra("k129", fallback: "⚠️【Unfavorable Trade·Caution】")
}
    }

    func adviceBadTradeDetail(cap: String, loss: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "吃掉【\(cap)】后会被反吃，损失 \(loss) 点子力！"
        case .en:     return "Capturing [\(cap)] leads to losing valuable piece, net loss -\(loss)!"
        case .ja:     return "[\(cap)]を捕獲すると反撃され、-\(loss) の戦力損失になります！"
        case .ko:     return "[\(cap)]을 잡은 후 반격당해 -\(loss) 손해가 발생합니다!"
        case .es:     return "¡Comer [\(cap)] causará contraataque y pérdida de -\(loss)!"
        case .fr:     return "Prendre [\(cap)] mènera à une riposte avec perte de -\(loss) !"
        case .de:     return "Das Schlagen von [\(cap)] führt zu Gegenangriff und Verlust von -\(loss)!"
                default: return extra("k130", "\(cap)", "\(loss)", fallback: "Capturing [\(cap)] leads to losing valuable piece, net loss -\(loss)!")
}
    }

    var adviceBadTradeBadge: String {
        switch currentLanguage {
        case .zhHans: return "⚠️ 亏损兑子"
        case .en: return "⚠️ Loss Trade"
        case .ja: return "⚠️ 損失交換"
        case .ko: return "⚠️ 손해 교환"
        case .es: return "⚠️ Mal Canje"
        case .fr: return "⚠️ Mauvais Troc"
        case .de: return "⚠️ Verlust-Zug"
                default: return extra("k131", fallback: "⚠️ Loss Trade")
}
    }

    func adviceBadTradeForecast(cap: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 吃【\(cap)】 ➔ 2️⃣ 我方被反吃 ➔ 3️⃣ 损失子力"
        case .en:     return "1️⃣ Eat [\(cap)] ➔ 2️⃣ Countered ➔ 3️⃣ Net army loss"
        case .ja:     return "1️⃣ [\(cap)] 捕獲 ➔ 2️⃣ 反撃を受ける ➔ 3️⃣ 戦力低下"
        case .ko:     return "1️⃣ [\(cap)] 포획 ➔ 2️⃣ 반격당함 ➔ 3️⃣ 전력 손실"
        case .es:     return "1️⃣ Come [\(cap)] ➔ 2️⃣ Contraataque ➔ 3️⃣ Pérdida táctica"
        case .fr:     return "1️⃣ Prendre [\(cap)] ➔ 2️⃣ Contre-attaqué ➔ 3️⃣ Perte nette"
        case .de:     return "1️⃣ [\(cap)] schlagen ➔ 2️⃣ Ausgeschaltet ➔ 3️⃣ Punkteverlust"
                default: return extra("k132", "\(cap)", fallback: "1️⃣ Eat [\(cap)] ➔ 2️⃣ Countered ➔ 3️⃣ Net army loss")
}
    }

    func adviceFreeCaptureHeadline(cap: String, isJumpRiver: Bool) -> String {
        if isJumpRiver {
            switch currentLanguage {
            case .zhHans: return "🌊【飞河巧妙夺取·吃掉\(cap)】"
            case .en:     return "🌊【River Jump Strike: Capture \(cap)】"
            case .ja:     return "🌊【渡河急襲！無傷で[\(cap)]捕獲】"
            case .ko:     return "🌊【도하 급습! [\(cap)] 무손실 포획】"
            case .es:     return "🌊【Salto Fluvial: Captura a \(cap)】"
            case .fr:     return "🌊【Frappe par Saut : Capture \(cap)】"
            case .de:     return "🌊【Flusssprung-Schlag: \(cap) schlagen】"
                        default: return extra("k133", "\(cap)", fallback: "🌊【River Jump Strike: Capture \(cap)】")
}
        } else {
            switch currentLanguage {
            case .zhHans: return "👑【巧妙夺取·吃掉\(cap)】"
            case .en:     return "👑【Free Capture: Take [\(cap)]】"
            case .ja:     return "👑【無傷撃破！[\(cap)]を捕獲】"
            case .ko:     return "👑【무손실 포획: [\(cap)] 잡기】"
            case .es:     return "👑【Captura Gratuita: Come [\(cap)]】"
            case .fr:     return "👑【Capture Sans Risque : Prendre [\(cap)]】"
            case .de:     return "👑【Verlustfreier Schlag: \(cap) fangen】"
                        default: return extra("k134", "\(cap)", fallback: "👑【Free Capture: Take [\(cap)]】")
}
        }
    }

    func adviceFreeCaptureDetail(piece: String, cap: String, value: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "用【\(piece)】吃掉对方【\(cap)】后我方绝对安全，净得 +\(value) 点子力优势！"
        case .en:     return "Use [\(piece)] to take [\(cap)] safely! You gain free +\(value) army value!"
        case .ja:     return "[\(piece)]で[\(cap)]を捕獲後も安全！無傷で +\(value) の戦力獲得！"
        case .ko:     return "[\(piece)]로 적 [\(cap)]을 잡은 후 완전히 안전합니다! +\(value) 이득!"
        case .es:     return "¡Usa [\(piece)] para comer [\(cap)] sin peligro! Ganas +\(value) gratis."
        case .fr:     return "Capturez [\(cap)] avec [\(piece)] en toute sécurité ! +\(value) net !"
        case .de:     return "Mit [\(piece)] [\(cap)] gefahrlos schlagen! Freier Gewinn von +\(value)!"
                default: return extra("k135", "\(piece)", "\(cap)", "\(value)", fallback: "Use [\(piece)] to take [\(cap)] safely! You gain free +\(value) army value!")
}
    }

    func adviceFreeCaptureBadge(cap: String) -> String {
        switch currentLanguage {
        case .zhHans: return "👑 无损吃\(cap)"
        case .en: return "👑 Free \(cap)"
        case .ja: return "👑 \(cap)無傷捕獲"
        case .ko: return "👑 \(cap) 무료포획"
        case .es: return "👑 Come \(cap)"
        case .fr: return "👑 Prendre \(cap)"
        case .de: return "👑 \(cap) schlagen"
                default: return extra("k136", "\(cap)", fallback: "👑 Free \(cap)")
}
    }

    func adviceFreeCaptureForecast(piece: String, cap: String) -> String {
        switch currentLanguage {
        case .zhHans: return "1️⃣ 我方【\(piece)】吃掉【\(cap)】 ➔ 2️⃣ 对方防守受挫 ➔ 3️⃣ 扩大优势！"
        case .en:     return "1️⃣ [\(piece)] captures [\(cap)] safely ➔ 2️⃣ Enemy line breaks ➔ 3️⃣ Total control!"
        case .ja:     return "1️⃣ [\(piece)]が無傷で[\(cap)]捕獲 ➔ 2️⃣ 相手の防衛線崩壊 ➔ 3️⃣ 圧倒的優勢！"
        case .ko:     return "1️⃣ [\(piece)] 무손실 포획 ➔ 2️⃣ 상대 방어선 붕괴 ➔ 3️⃣ 압도적 우위!"
        case .es:     return "1️⃣ [\(piece)] captura [\(cap)] seguro ➔ 2️⃣ Defensa rival rota ➔ 3️⃣ ¡Control total!"
        case .fr:     return "1️⃣ [\(piece)] prend [\(cap)] sans danger ➔ 2️⃣ Ligne ennemie brisée ➔ 3️⃣ Domination !"
        case .de:     return "1️⃣ [\(piece)] schlägt [\(cap)] sicher ➔ 2️⃣ Gegnertruppe wankt ➔ 3️⃣ Totale Dominanz!"
                default: return extra("k137", "\(piece)", "\(cap)", fallback: "1️⃣ [\(piece)] captures [\(cap)] safely ➔ 2️⃣ Enemy line breaks ➔ 3️⃣ Total control!")
}
    }

    var adviceAssaultDenHeadline: String {
        switch currentLanguage {
        case .zhHans: return "🏰【直取兽穴·锁定胜局】"
        case .en:     return "🏰【Den Assault·Final Move】"
        case .ja:     return "🏰【敵本陣到達！勝利の一手】"
        case .ko:     return "🏰【진영 돌파! 최종 입수】"
        case .es:     return "🏰【Entrar a la Guarida·Victoria】"
        case .fr:     return "🏰【Entrée dans le Repaire·Victoire】"
        case .de:     return "🏰【Höhlen-Besetzung·Siegzug】"
                default: return extra("k138", fallback: "🏰【Den Assault·Final Move】")
}
    }

    var adviceAssaultDenDetail: String {
        switch currentLanguage {
        case .zhHans: return "对方大本营就在眼前！稳步走入大本营锁定胜局！"
        case .en:     return "Enemy Den is right ahead! Step in to secure immediate victory!"
        case .ja:     return "相手の本陣は目の前です！堂々と突入して勝利を決めましょう！"
        case .ko:     return "상대 진영이 바로 앞입니다! 진입하여 승리를 확정하세요!"
        case .es:     return "¡La guarida rival está a tiro! ¡Entra y sentencia la partida!"
        case .fr:     return "La tanière adverse est à portée ! Entrez pour sceller la victoire !"
        case .de:     return "Gegnerische Höhle liegt direkt vor dir! Eintreten und Sieg sichern!"
                default: return extra("k139", fallback: "Enemy Den is right ahead! Step in to secure immediate victory!")
}
    }

    var adviceAssaultDenBadge: String {
        switch currentLanguage {
        case .zhHans: return "🏆 进驻兽穴"
        case .en: return "🏆 Enter Den"
        case .ja: return "🏆 本陣到達"
        case .ko: return "🏆 진영 진입"
        case .es: return "🏆 Entrar Guarida"
        case .fr: return "🏆 Entrer"
        case .de: return "🏆 Höhle betreten"
                default: return extra("k140", fallback: "🏆 Enter Den")
}
    }

    var adviceApproachDenHeadline: String {
        switch currentLanguage {
        case .zhHans: return "⚡️【步步为营·逼近兽穴】"
        case .en:     return "⚡️【Strategic Advance·Approach Den】"
        case .ja:     return "⚡️【陣形推進！本陣へ接近】"
        case .ko:     return "⚡️【진형 전진! 진영 압박】"
        case .es:     return "⚡️【Avance Estratégico·Hacia Guarida】"
        case .fr:     return "⚡️【Avancée Stratégique·Vers Repaire】"
        case .de:     return "⚡️【Strategischer Vorstoß·Höhle nah】"
                default: return extra("k141", fallback: "⚡️【Strategic Advance·Approach Den】")
}
    }

    func adviceApproachDenDetail(piece: String) -> String {
        switch currentLanguage {
        case .zhHans: return "【\(piece)】已深入对方区域！继续推进！"
        case .en:     return "[\(piece)] penetrated opponent zone! Keep pressing forward!"
        case .ja:     return "[\(piece)]が相手陣地へ切り込みました！このまま前進！"
        case .ko:     return "[\(piece)] 말이 상대 진영으로 진입했습니다! 전속 전진!"
        case .es:     return "¡[\(piece)] ha penetrado en zona rival! ¡Sigue avanzando!"
        case .fr:     return "[\(piece)] a percé les lignes adverses ! Continuez d'avancer !"
        case .de:     return "[\(piece)] ist im gegnerischen Bereich! Weiter vorrücken!"
                default: return extra("k142", "\(piece)", fallback: "[\(piece)] penetrated opponent zone! Keep pressing forward!")
}
    }

    var adviceApproachDenBadge: String {
        switch currentLanguage {
        case .zhHans: return "🎯 逼近兽穴"
        case .en: return "🎯 Approach Den"
        case .ja: return "🎯 本陣接近"
        case .ko: return "🎯 진영 접근"
        case .es: return "🎯 Hacia Guarida"
        case .fr: return "🎯 Vers Repaire"
        case .de: return "🎯 Höhle nah"
                default: return extra("k143", fallback: "🎯 Approach Den")
}
    }

    // MARK: - 走步攻略与战术卡片 UI 纯正本地化

    var selectedPieceInstruction: String {
        switch currentLanguage {
        case .zhHans: return "💡 点击高亮绿圈走子，或点击其他棋子查看特异技能\n运筹帷幄 · 智勇双全 · 决胜千里"
        case .en: return "💡 Tap green circles to move, or other pieces to view skills\nStrategic Vision · Tactical Mastery · Victorious Play"
        case .de: return "💡 Grüne Kreise antippen zum Ziehen, oder Tiere für Regeln wählen\nWeitsicht · Taktische Meisterschaft · Überlegener Sieg"
        case .fr: return "💡 Touchez les cercles verts pour bouger, ou un fauve pour ses règles\nVision Stratégique · Maîtrise Tactique · Vers la Victoire"
        case .es: return "💡 Toca círculos verdes para mover, u otras piezas para ver reglas\nVisión Estratégica · Dominio Táctico · Hacia la Victoria"
        case .ja: return "💡 緑の丸をタップして移動、他の駒をタップしてルールを確認\n深謀遠慮 · 智勇兼備 · 必勝の手筋"
        case .ko: return "💡 녹색 원을 탭하여 이동하거나 다른 말을 탭하여 규칙을 확인하세요\n심모원려 · 지용겸비 · 필승의 한 수"
                default: return extra("k144", fallback: "💡 Tap green circles to move, or other pieces to view skills\nStrategic Vision · Tactical Mastery · Victorious Play")
}
    }

    var tacticalMotto: String {
        switch currentLanguage {
        case .zhHans: return "运筹帷幄 · 决胜千里"
        case .en: return "Strategic Vision · Tactical Victory"
        case .de: return "Taktische Weitsicht · Sicherer Sieg"
        case .fr: return "Vision Stratégique · Victoire Tactique"
        case .es: return "Visión Estratégica · Victoria Táctica"
        case .ja: return "深謀遠慮 · 必勝の手筋"
        case .ko: return "심모원려 · 결승천리"
                default: return extra("k145", fallback: "Strategic Vision · Tactical Victory")
}
    }

    var depth3DefaultMotto: String {
        switch currentLanguage {
        case .zhHans: return "洞悉先机 · 步步为营"
        case .en: return "Foresee Moves · Advance Strategically"
        case .de: return "Taktische Weitsicht · Schritt für Schritt"
        case .fr: return "Anticiper chaque coup · Pas à pas"
        case .es: return "Anticipar jugadas · Paso a paso"
        case .ja: return "先見の明 · 着実に歩を進める"
        case .ko: return "선견지명 · 한 걸음씩 착실히"
                default: return extra("k146", fallback: "Foresee Moves · Advance Strategically")
}
    }

    var aiThinkingText: String {
        switch currentLanguage {
        case .zhHans: return "智谋大师正在缜密思考对策..."
        case .en: return "Grandmaster is calculating tactics..."
        case .de: return "Großmeister überlegt nächsten Zug..."
        case .fr: return "Le Grand Maître calcule la riposte..."
        case .es: return "Gran maestro calculando tácticas..."
        case .ja: return "AIが最善手を綿密に推演中..."
        case .ko: return "AI가 최선의 수를 정밀 계산 중..."
                default: return extra("k147", fallback: "Grandmaster is calculating tactics...")
}
    }

    var aiRealtimeBadge: String {
        switch currentLanguage {
        case .zhHans: return "AI 实时演算"
        case .en: return "AI Realtime"
        case .de: return "AI Echtzeit"
        case .fr: return "IA Direct"
        case .es: return "IA Directo"
        case .ja: return "AI リアルタイム"
        case .ko: return "AI 실시간 연산"
                default: return extra("k148", fallback: "AI Realtime")
}
    }

    var waitingMoveHint: String {
        switch currentLanguage {
        case .zhHans: return "落子后将在此实时展示 3 步大师级战术推演全流程"
        case .en: return "Make a move to see 3-step master tactical deduction"
        case .de: return "Nach dem Zug wird hier die 3-Schritte-Taktik angezeigt"
        case .fr: return "Jouez un coup pour voir la déduction en 3 étapes"
        case .es: return "Mueve una pieza para ver la deducción en 3 pasos"
        case .ja: return "着手後に3手の戦術推演プロセスをここに表示します"
        case .ko: return "착수 후 3단계 전술 추론 과정이 실시간 표시됩니다"
                default: return extra("k149", fallback: "Make a move to see 3-step master tactical deduction")
}
    }

    var tacticalDeepSearchHint: String {
        switch currentLanguage {
        case .zhHans: return "💡 运筹帷幄 · 智勇双全 · 决胜千里\n每一步均经过多分支深度博弈推演评估"
        case .en: return "💡 Strategic Vision · Tactical Mastery\nEvery move is evaluated via deep minimax game tree"
        case .de: return "💡 Taktische Weitsicht · Höchste Meisterschaft\nJeder Zug wird durch tiefe Spielbaumanalyse berechnet"
        case .fr: return "💡 Vision Stratégique · Maîtrise Tactique\nChaque coup est évalué par déduction approfondie"
        case .es: return "💡 Visión Estratégica · Gran Maestría\nCada jugada es evaluada con análisis profundo"
        case .ja: return "💡 深謀遠慮 · 智勇兼備 · 必勝の手筋\n全手順を多分岐の深層ゲーム木で評価"
        case .ko: return "💡 심모원려 · 지용겸비 · 필승의 한 수\n모든 수는 심층 탐색을 통해 최적화됩니다"
                default: return extra("k150", fallback: "💡 Strategic Vision · Tactical Mastery\nEvery move is evaluated via deep minimax game tree")
}
    }

    func moveCountLabel(_ count: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "第\(count)步"
        case .en: return "M\(count)"
        case .ja: return "\(count)手目"
        case .ko: return "\(count)수"
        case .es: return "T\(count)"
        case .fr: return "C\(count)"
        case .de: return "Z\(count)"
                default: return extra("k151", "\(count)", fallback: "M\(count)")
}
    }

    var soundToggleAccessibility: String {
        switch currentLanguage {
        case .zhHans: return "切换音效"
        case .en: return "Toggle Sound"
        case .ja: return "サウンド切替"
        case .ko: return "사운드 전환"
        case .es: return "Alternar sonido"
        case .fr: return "Activer/Couper le son"
        case .de: return "Ton umschalten"
                default: return extra("k152", fallback: "Toggle Sound")
}
    }

    func pvpShieldBannerText(player: String, pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "🛡️ \(player)【神兽天降】：【\(pieceName)】已回防大本营咽喉要道！"
        case .en: return "🛡️ \(player) [Guardian Teleport]: [\(pieceName)] defended the home den gate!"
        case .ja: return "🛡️ \(player)【神獣防衛ワープ】：[\(pieceName)]が自陣要所へ回防！"
        case .ko: return "🛡️ \(player) 【수호신 소환】：[\(pieceName)] 진영 요충지 방어!"
        case .es: return "🛡️ \(player) [Guardia]: ¡[\(pieceName)] defiende la guarida!"
        case .fr: return "🛡️ \(player) [Garde] : [\(pieceName)] défend la tanière !"
        case .de: return "🛡️ \(player) [Wächter]: [\(pieceName)] schützt die Höhle!"
                default: return extra("k153", "\(player)", "\(pieceName)", fallback: "🛡️ \(player) [Guardian Teleport]: [\(pieceName)] defended the home den gate!")
}
    }

    func pvpFrenzyBannerText(player: String) -> String {
        switch currentLanguage {
        case .zhHans: return "✨ \(player)启动【妙手越级】：2回合内可越级捕食对方棋子！"
        case .en: return "✨ \(player) [Master Leap]: Can capture higher ranks for 2 turns!"
        case .ja: return "✨ \(player)【妙手跳躍】：2ターンの間、格上の駒も捕獲可能！"
        case .ko: return "✨ \(player) 【묘수 도약】：2턴 동안 상위 말 포획 가능!"
        case .es: return "✨ \(player) [Salto Magistral]: ¡Captura rangos superiores 2 turnos!"
        case .fr: return "✨ \(player) [Saut Magistral] : Capture supérieure pendant 2 tours !"
        case .de: return "✨ \(player) [Meister-Sprung]: Schlägt höhere Ränge für 2 Züge!"
                default: return extra("k154", "\(player)", fallback: "✨ \(player) [Master Leap]: Can capture higher ranks for 2 turns!")
}
    }

    func pvpFreezeBannerText(player: String, pieceName: String) -> String {
        switch currentLanguage {
        case .zhHans: return "❄️ \(player)启动【寒冰禁锢】：对手【\(pieceName)】被冰封 1 回合！"
        case .en: return "❄️ \(player) [Frost Freeze]: Opponent's [\(pieceName)] frozen for 1 turn!"
        case .ja: return "❄️ \(player)【氷霜結界】：相手の[\(pieceName)]が1ターン氷結！"
        case .ko: return "❄️ \(player) 【빙결 결계】：상대 [\(pieceName)] 1턴 빙결!"
        case .es: return "❄️ \(player) [Congelación]: ¡[\(pieceName)] rival congelado 1 turno!"
        case .fr: return "❄️ \(player) [Gel] : [\(pieceName)] adverse gelé 1 tour !"
        case .de: return "❄️ \(player) [Frost]: Gegnerischer [\(pieceName)] 1 Zug eingefroren!"
                default: return extra("k155", "\(player)", "\(pieceName)", fallback: "❄️ \(player) [Frost Freeze]: Opponent's [\(pieceName)] frozen for 1 turn!")
}
    }

    func freezeThawedSkipBanner(skippedPlayer: String) -> String {
        switch currentLanguage {
        case .zhHans: return "❄️ \(skippedPlayer)因主力冰封无路可走，跳过本回合后寒冰融化！"
        case .en: return "❄️ \(skippedPlayer) has no unfrozen moves — turn skipped and ice thawed!"
        case .ja: return "❄️ \(skippedPlayer)は氷結で動けずパスし、氷が解けました！"
        case .ko: return "❄️ \(skippedPlayer) 빙결로 이동 불가 — 턴을 넘기고 빙결이 해제됩니다!"
        case .es: return "❄️ \(skippedPlayer) sin jugadas por congelación — ¡turno saltado y deshielo!"
        case .fr: return "❄️ \(skippedPlayer) gelé sans coup légal — tour passé et dégel !"
        case .de: return "❄️ \(skippedPlayer) eingefroren ohne Zug — Zug übersprungen & aufgetaut!"
                default: return extra("k156", "\(skippedPlayer)", fallback: "❄️ \(skippedPlayer) has no unfrozen moves — turn skipped and ice thawed!")
}
    }

    var drawTitle: String {
        switch currentLanguage {
        case .zhHans: return "🤝 双方和棋"
        case .en: return "🤝 Draw"
        case .ja: return "🤝 引き分け"
        case .ko: return "🤝 무승부"
        case .es: return "🤝 Empate"
        case .fr: return "🤝 Match nul"
        case .de: return "🤝 Unentschieden"
                default: return extra("k157", fallback: "🤝 Draw")
}
    }

    var drawReasonRepetition: String {
        switch currentLanguage {
        case .zhHans: return "三次重复局面或连续60回合无吃子进取，依规判和！"
        case .en: return "Game drawn by threefold repetition or 120-ply non-progress rule."
        case .ja: return "同一局面の3回繰り返し（千日手）または120手進展なしにより引き分け！"
        case .ko: return "동일 국면 3회 반복 또는 120수 무진전으로 무승부 처리됩니다."
        case .es: return "Tablas por triple repetición o 120 jugadas sin progreso."
        case .fr: return "Partie nulle par triple répétition ou 120 demi-coups sans progrès."
        case .de: return "Remis durch dreimalige Stellungswiederholung oder 120 Halbzüge ohne Fortschritt."
                default: return extra("k158", fallback: "Game drawn by threefold repetition or 120-ply non-progress rule.")
}
    }

    var winByCaptureDesc: String {
        switch currentLanguage {
        case .zhHans: return "全歼敌军动物，彻底掌控丛林！"
        case .en: return "Eliminated all opposing animals!"
        case .ja: return "相手のコマをすべて捕獲して勝利！"
        case .ko: return "상대방의 모든 동물을 포획하여 승리했습니다!"
        case .es: return "¡Capturaste todas las piezas rivales!"
        case .fr: return "Toutes les pièces adverses ont été capturées !"
        case .de: return "Alle gegnerischen Tiere geschlagen!"
                default: return extra("k159", fallback: "Eliminated all opposing animals!")
}
    }

    var winByStalemateDesc: String {
        switch currentLanguage {
        case .zhHans: return "对手无路可走，围困获胜！"
        case .en: return "Opponent has no legal moves left (stalemate win)!"
        case .ja: return "相手が動けなくなり詰み（ステイルメイト）勝利！"
        case .ko: return "상대가 둘 수 있는 수가 없어 승리했습니다!"
        case .es: return "¡El rival se quedó sin movimientos legales!"
        case .fr: return "L'adversaire n'a plus aucun coup légal !"
        case .de: return "Der Gegner hat keine gültigen Züge mehr!"
                default: return extra("k160", fallback: "Opponent has no legal moves left (stalemate win)!")
}
    }

    var ruleTrapDesc: String {
        switch currentLanguage {
        case .zhHans: return "🪤 陷阱规则：动物踏入敌方陷阱后战力归零，任意敌子皆可捕食（从敌陷阱向外普通攻击亦受削弱）。"
        case .en: return "🪤 Traps: Any animal on an enemy trap loses its rank (becomes vulnerable to all enemy pieces and weakened on normal outward attacks)."
        case .ja: return "🪤 罠（わな）：相手の罠に入ると戦力が0になり、相手のどの駒にも捕獲されます。"
        case .ko: return "🪤 함정 규칙: 상대 함정에 들어가면 서열이 0이 되어 어떤 적 말에게도 잡힐 수 있습니다."
        case .es: return "🪤 Trampas: En la trampa rival, la pieza pierde su rango y puede ser capturada por cualquiera."
        case .fr: return "🪤 Pièges : Sur un piège ennemi, la force tombe à 0 et toute pièce adverse peut capturer."
        case .de: return "🪤 Fallen: Auf gegnerischen Fallen sinkt die Stärke auf 0 – jedes feindliche Tier kann schlagen."
                default: return extra("k161", fallback: "🪤 Traps: Any animal on an enemy trap loses its rank (becomes vulnerable to all enemy pieces and weakened on normal outward attacks).")
}
    }

    var ruleSkillShieldDesc: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 神兽天降（每局1次）：立即召回强力棋子空降己方前哨咽喉点回防兽穴。"
        case .en: return "🛡️ Guardian Teleport (1/game): Teleports a strong defender back to your home den gate."
        case .ja: return "🛡️ 神獣ワープ（1局1回）：主力駒を自陣の要所へ瞬時に帰還させ防衛します。"
        case .ko: return "🛡️ 수호신 소환（국당 1회）：아군 수비수를 진영 요충지로 즉시 귀환시킵니다."
        case .es: return "🛡️ Guardia (1/partida): Teletransporta un defensor clave a la entrada de tu guarida."
        case .fr: return "🛡️ Garde (1/partie) : Téléporte un défenseur clé devant votre tanière."
        case .de: return "🛡️ Wächter-Teleport (1x/Spiel): Teleportiert einen starken Verteidiger vor die eigene Höhle."
                default: return extra("k162", fallback: "🛡️ Guardian Teleport (1/game): Teleports a strong defender back to your home den gate.")
}
    }

    var ruleSkillFrenzyDesc: String {
        switch currentLanguage {
        case .zhHans: return "✨ 妙手越级（每局1次）：持续2回合，我方棋子可无视等级压制越级捕食强敌。"
        case .en: return "✨ Master Leap (1/game): For 2 turns, your pieces can capture higher-ranked enemies."
        case .ja: return "✨ 妙手跳躍（1局1回）：2ターンの間、格上の敵駒も捕獲可能になります。"
        case .ko: return "✨ 묘수 도약（국당 1회）：2턴 동안 상위 서열 적 말도 포획할 수 있습니다."
        case .es: return "✨ Salto Magistral (1/partida): Durante 2 turnos puedes capturar piezas de rango superior."
        case .fr: return "✨ Saut Magistral (1/partie) : Pendant 2 tours, capturez des pièces de rang supérieur."
        case .de: return "✨ Meister-Sprung (1x/Spiel): Erlaubt 2 Züge lang das Schlagen ranghöherer Figuren."
                default: return extra("k163", fallback: "✨ Master Leap (1/game): For 2 turns, your pieces can capture higher-ranked enemies.")
}
    }

    var ruleSkillFreezeDesc: String {
        switch currentLanguage {
        case .zhHans: return "❄️ 寒冰禁锢（每局1次）：冻结敌方最具威胁的主力棋子1回合使其无法行动。"
        case .en: return "❄️ Frost Freeze (1/game): Freezes the opponent's strongest threatening piece for 1 turn."
        case .ja: return "❄️ 氷霜結界（1局1回）：相手の主力駒を1ターン凍結し移動不可にします。"
        case .ko: return "❄️ 빙결 결계（국당 1회）：상대의 핵심 위협 말을 1턴 동안 동결합니다."
        case .es: return "❄️ Congelación (1/partida): Congela 1 turno a la pieza rival más peligrosa."
        case .fr: return "❄️ Gel (1/partie) : Gèle la pièce ennemie la plus menaçante pendant 1 tour."
        case .de: return "❄️ Frost (1x/Spiel): Friert die gefährlichste gegnerische Figur für 1 Zug ein."
                default: return extra("k164", fallback: "❄️ Frost Freeze (1/game): Freezes the opponent's strongest threatening piece for 1 turn.")
}
    }

    var ruleDrawDesc: String {
        switch currentLanguage {
        case .zhHans: return "🤝 困毙与和棋：非冰封状态下无子可动判负；相同局面重复3次或连续60回合无吃子判和。"
        case .en: return "🤝 Stalemate & Draw: Having no legal moves (when unfrozen) loses; threefold repetition or 120 plies without capture is a draw."
        case .ja: return "🤝 詰みと千日手：氷結以外で合法手がないと敗北；同一局面3回・120手無捕獲は引き分け。"
        case .ko: return "🤝 외통과 무승부: 비동결 상태에서 둘 수가 없으면 패배, 3회 반복·120수 무포획 시 무승부입니다."
        case .es: return "🤝 Bloqueo y Tablas: Sin jugadas legales (sin hielo) pierdes; triple repetición o 120 jugadas sin captura es empate."
        case .fr: return "🤝 Pat et Nulle : Sans coup légal (hors gel), défaite ; triple répétition ou 120 coups sans prise font nulle."
        case .de: return "🤝 Zugzwang & Remis: Keine legalen Züge (ohne Frost) bedeuten Niederlage; 3x Wiederholung oder 120 Züge ohne Schlag = Remis."
                default: return extra("k165", fallback: "🤝 Stalemate & Draw: Having no legal moves (when unfrozen) loses; threefold repetition or 120 plies without capture is a draw.")
}
    }

    // MARK: - v2.0 Play Hub, 38-Level Progression & Battle Mode

    var playHubSubtitle: String {
        switch currentLanguage {
        case .zhHans: return "38 阶丛林段位挑战 · 竞技对战 & 智能研习"
        case .en: return "38-Level Jungle Challenge · Ranked Battle & Study"
        case .ja: return "全38段階ランク挑戦・真剣勝負 & 学習モード"
        case .ko: return "38단계 정글 랭크 도전 · 대전 & 학습 모드"
        case .es: return "Desafío de 38 Niveles · Batalla y Aprendizaje"
        case .fr: return "Défi 38 Niveaux · Combat Classé & Apprentissage"
        case .de: return "38-Stufen-Herausforderung · Kampf & Lernmodus"
                default: return extra("k166", fallback: "38-Level Jungle Challenge · Ranked Battle & Study")
}
    }

    var playNowBtn: String {
        switch currentLanguage {
        case .zhHans: return "PLAY"
        case .en: return "PLAY"
        case .ja: return "PLAY"
        case .ko: return "PLAY"
        case .es: return "JUGAR"
        case .fr: return "JOUER"
        case .de: return "SPIELEN"
                default: return extra("k167", fallback: "PLAY")
}
    }

    var battleModeTitle: String {
        switch currentLanguage {
        case .zhHans: return "⚔️ 对战模式"
        case .en: return "⚔️ Battle Mode"
        case .ja: return "⚔️ バトルモード"
        case .ko: return "⚔️ 대전 모드"
        case .es: return "⚔️ Modo Batalla"
        case .fr: return "⚔️ Mode Combat"
        case .de: return "⚔️ Kampfmodus"
                default: return extra("k168", fallback: "⚔️ Battle Mode")
}
    }

    var battleModeDesc: String {
        switch currentLanguage {
        case .zhHans: return "禁止悔棋 · 自己独立下 · 共 8 个免费提示灯泡"
        case .en: return "No Undo · Play On Your Own · 8 Free Hint Bulbs"
        case .ja: return "待った禁止・自力対局・無料ヒント電球 8個"
        case .ko: return "무르기 금지 · 실전 대국 · 무료 힌트 전구 8개"
        case .es: return "Sin deshacer · Juega solo · 8 bombillas gratis"
        case .fr: return "Sans annuler · Jouez seul · 8 ampoules gratuites"
        case .de: return "Kein Zurück · Allein spielen · 8 Gratis-Tipps"
                default: return extra("k169", fallback: "No Undo · Play On Your Own · 8 Free Hint Bulbs")
}
    }

    var battleModeTag: String {
        switch currentLanguage {
        case .zhHans: return "段位闯关"
        case .en: return "Ranked"
        case .ja: return "真剣勝負"
        case .ko: return "랭크전"
        case .es: return "Rango"
        case .fr: return "Classé"
        case .de: return "Rangliste"
                default: return extra("k170", fallback: "Ranked")
}
    }

    var learningModeTitle: String {
        switch currentLanguage {
        case .zhHans: return "🎓 学习模式"
        case .en: return "🎓 Learning Mode"
        case .ja: return "🎓 学習モード"
        case .ko: return "🎓 학습 모드"
        case .es: return "🎓 Modo Aprendizaje"
        case .fr: return "🎓 Mode Apprentissage"
        case .de: return "🎓 Lernmodus"
                default: return extra("k171", fallback: "🎓 Learning Mode")
}
    }

    var learningModeDesc: String {
        switch currentLanguage {
        case .zhHans: return "保留完整辅助 · 实时推演 / 帮我走 / 危步提示"
        case .en: return "Full Assist · Live Forecast / Best Move / Danger Alerts"
        case .ja: return "フルサポート・先読み / 最善手 / 危険警告"
        case .ko: return "전체 보조 · 수읽기 / 추천 수 / 위험 경고"
        case .es: return "Asistencia total · Cálculo / Mejor jugada / Alertas"
        case .fr: return "Aide complète · Calcul / Meilleur coup / Alertes"
        case .de: return "Volle Hilfe · Vorschau / Bester Zug / Warnungen"
                default: return extra("k172", fallback: "Full Assist · Live Forecast / Best Move / Danger Alerts")
}
    }

    var learningModeTag: String {
        switch currentLanguage {
        case .zhHans: return "经典版"
        case .en: return "Classic"
        case .ja: return "クラシック"
        case .ko: return "클래식"
        case .es: return "Clásico"
        case .fr: return "Classique"
        case .de: return "Klassik"
                default: return extra("k173", fallback: "Classic")
}
    }

    var levelProgressHeader: String {
        switch currentLanguage {
        case .zhHans: return "当前出战等级"
        case .en: return "Selected Level"
        case .ja: return "現在の挑戦レベル"
        case .ko: return "현재 도전 레벨"
        case .es: return "Nivel seleccionado"
        case .fr: return "Niveau sélectionné"
        case .de: return "Gewählte Stufe"
                default: return extra("k174", fallback: "Selected Level")
}
    }

    var levelSelectTitle: String {
        switch currentLanguage {
        case .zhHans: return "全部 38 个段位关卡"
        case .en: return "All 38 Battle Levels"
        case .ja: return "全 38 ステージ一覧"
        case .ko: return "전체 38단계 레벨"
        case .es: return "Los 38 Niveles"
        case .fr: return "Les 38 Niveaux"
        case .de: return "Alle 38 Stufen"
                default: return extra("k175", fallback: "All 38 Battle Levels")
}
    }

    func levelClearedCountText(_ cleared: Int) -> String {
        let clamped = max(0, min(38, cleared))
        switch currentLanguage {
        case .zhHans: return "已通关 \(clamped) / 38 关"
        case .en: return "Cleared \(clamped) / 38"
        case .ja: return "クリア済み \(clamped) / 38"
        case .ko: return "클리어 \(clamped) / 38"
        case .es: return "Completados \(clamped) / 38"
        case .fr: return "Terminés \(clamped) / 38"
        case .de: return "Geschafft \(clamped) / 38"
                default: return extra("k176", "\(clamped)", fallback: "Cleared \(clamped) / 38")
}
    }

    var levelLockedMsg: String {
        switch currentLanguage {
        case .zhHans: return "通关上一关后解锁"
        case .en: return "Win previous level to unlock"
        case .ja: return "前のレベルをクリアで解放"
        case .ko: return "이전 레벨 승리 시 잠금 해제"
        case .es: return "Gana el nivel anterior para desbloquear"
        case .fr: return "Gagnez le niveau précédent pour débloquer"
        case .de: return "Vorherige Stufe gewinnen zum Freischalten"
                default: return extra("k177", fallback: "Win previous level to unlock")
}
    }

    var currentBadge: String {
        switch currentLanguage {
        case .zhHans: return "出战"
        case .en: return "Active"
        case .ja: return "挑戦中"
        case .ko: return "도전"
        case .es: return "Activo"
        case .fr: return "Actif"
        case .de: return "Aktiv"
                default: return extra("k178", fallback: "Active")
}
    }

    func hintBulbFraction(_ count: Int) -> String {
        return count <= 8 ? "\(count)/8" : "\(count)"
    }

    func freeHintBulbsBanner(_ count: Int) -> String {
        let frac = hintBulbFraction(count)
        switch currentLanguage {
        case .zhHans: return "免费灯泡: \(frac)"
        case .en: return "Free Bulbs: \(frac)"
        case .ja: return "無料電球: \(frac)"
        case .ko: return "무료 전구: \(frac)"
        case .es: return "Bombillas: \(frac)"
        case .fr: return "Ampoules: \(frac)"
        case .de: return "Tipps: \(frac)"
                default: return extra("k179", "\(frac)", fallback: "Free Bulbs: \(frac)")
}
    }

    func battleHintBulbBtn(_ count: Int) -> String {
        let frac = hintBulbFraction(count)
        switch currentLanguage {
        case .zhHans: return "💡 帮我走 (\(frac))"
        case .en: return "💡 Hint (\(frac))"
        case .ja: return "💡 ヒント (\(frac))"
        case .ko: return "💡 힌트 (\(frac))"
        case .es: return "💡 Pista (\(frac))"
        case .fr: return "💡 Indice (\(frac))"
        case .de: return "💡 Tipp (\(frac))"
                default: return extra("k180", "\(frac)", fallback: "💡 Hint (\(frac))")
}
    }

    var battleHintActiveBtn: String {
        switch currentLanguage {
        case .zhHans: return "✨ 帮我走这一步"
        case .en: return "✨ Execute Hint"
        case .ja: return "✨ この手を指す"
        case .ko: return "✨ 추천 수 두기"
        case .es: return "✨ Jugar pista"
        case .fr: return "✨ Jouer l'indice"
        case .de: return "✨ Tipp ausführen"
                default: return extra("k181", fallback: "✨ Execute Hint")
}
    }

    var battleNoUndoBadge: String {
        switch currentLanguage {
        case .zhHans: return "🚫 无悔棋"
        case .en: return "🚫 No Undo"
        case .ja: return "🚫 待ったなし"
        case .ko: return "🚫 무르기 불가"
        case .es: return "🚫 Sin deshacer"
        case .fr: return "🚫 Sans annuler"
        case .de: return "🚫 Kein Zurück"
                default: return extra("k182", fallback: "🚫 No Undo")
}
    }

    var battleIndependentPrompt: String {
        switch currentLanguage {
        case .zhHans: return "对战模式已关闭自动提示与悔棋，请靠自己落子！可用免费灯泡 (共8个) 求助单步。"
        case .en: return "Battle Mode disables undo and auto-hints. Think for yourself, or spend 1 of 8 free Hint Bulbs for a single turn."
        case .ja: return "バトルモードでは待った・自動ヒント無効。自力で指すか、無料電球(計8個)を1つ使って1手ヒントを得られます。"
        case .ko: return "대전 모드에서는 무르기와 자동 힌트가 꺼집니다. 직접 두거나 무료 전구(총 8개)로 한 수 도움을 받으세요."
        case .es: return "Modo Batalla sin deshacer ni pistas automáticas. Juega por tu cuenta o usa 1 de las 8 bombillas gratis."
        case .fr: return "Mode Combat sans annulation ni aide auto. Jouez seul ou utilisez 1 des 8 ampoules gratuites."
        case .de: return "Kampfmodus ohne Zurücknehmen & Auto-Tipps. Spiele allein oder nutze 1 der 8 Gratis-Tipps."
                default: return extra("k183", fallback: "Battle Mode disables undo and auto-hints. Think for yourself, or spend 1 of 8 free Hint Bulbs for a single turn.")
}
    }

    func battleHintRevealedBanner(_ moveText: String) -> String {
        switch currentLanguage {
        case .zhHans: return "💡 本回合灯泡已解锁建议：\(moveText)（可点「帮我走这一步」）"
        case .en: return "💡 Hint unlocked for this turn: \(moveText) (tap Execute Hint or play it yourself)"
        case .ja: return "💡 このターンのヒント：\(moveText)（「この手を指す」で実行可能）"
        case .ko: return "💡 이번 턴 힌트 활성화: \(moveText) ('추천 수 두기' 또는 직접 이동)"
        case .es: return "💡 Pista desbloqueada: \(moveText) (toca Jugar pista o muévela tú)"
        case .fr: return "💡 Indice débloqué : \(moveText) (touchez Jouer l'indice ou jouez)"
        case .de: return "💡 Tipp für diesen Zug: \(moveText) (auf Tipp ausführen tippen)"
                default: return extra("k184", "\(moveText)", fallback: "💡 Hint unlocked for this turn: \(moveText) (tap Execute Hint or play it yourself)")
}
    }

    var noHintBulbsRemainingMsg: String {
        switch currentLanguage {
        case .zhHans: return "免费灯泡已全部用完 (0/8)，请全神贯注靠自己赢下对局！"
        case .en: return "All 8 free hint bulbs used (0/8). Rely on your own skill now!"
        case .ja: return "無料電球を使い切りました (0/8)。ここからは自力で勝負しましょう！"
        case .ko: return "무료 전구 8개를 모두 사용했습니다 (0/8). 이제 실력으로 승부하세요!"
        case .es: return "Usaste las 8 bombillas gratis (0/8). ¡Ahora confía en tu estrategia!"
        case .fr: return "Les 8 ampoules gratuites sont épuisées (0/8). À vous de jouer !"
        case .de: return "Alle 8 Gratis-Tipps verbraucht (0/8). Jetzt zählt dein eigenes Können!"
                default: return extra("k185", fallback: "All 8 free hint bulbs used (0/8). Rely on your own skill now!")
}
    }

    var backToPlayHubLabel: String {
        switch currentLanguage {
        case .zhHans: return "大厅"
        case .en: return "Hub"
        case .ja: return "ホーム"
        case .ko: return "로비"
        case .es: return "Inicio"
        case .fr: return "Accueil"
        case .de: return "Menü"
                default: return extra("k186", fallback: "Hub")
}
    }

    func battleAiLabel(_ level: Int) -> String {
        return "Lv.\(level) \(levelTitle(level))"
    }

    var battlePvpLabel: String {
        switch currentLanguage {
        case .zhHans: return "双人对战 · 无悔棋"
        case .en: return "2P Battle · No Undo"
        case .ja: return "2人対戦 · 待った禁止"
        case .ko: return "2인 대전 · 무르기 금지"
        case .es: return "2J Batalla · Sin deshacer"
        case .fr: return "2J Combat · Sans annuler"
        case .de: return "2S Kampf · Kein Zurück"
                default: return extra("k187", fallback: "2P Battle · No Undo")
}
    }

    func nextLevelBtn(_ nextLevel: Int) -> String {
        let clamped = min(38, max(1, nextLevel))
        switch currentLanguage {
        case .zhHans: return "挑战 Lv.\(clamped)"
        case .en: return "Next: Lv.\(clamped)"
        case .ja: return "次へ Lv.\(clamped)"
        case .ko: return "다음 Lv.\(clamped)"
        case .es: return "Siguiente Lv.\(clamped)"
        case .fr: return "Suivant Lv.\(clamped)"
        case .de: return "Nächste Lv.\(clamped)"
                default: return extra("k188", "\(clamped)", fallback: "Next: Lv.\(clamped)")
}
    }

    func levelUnlockedToast(_ newLevel: Int) -> String {
        let title = levelTitle(newLevel)
        switch currentLanguage {
        case .zhHans: return "🎉 段位晋升！已解锁 Lv.\(newLevel)「\(title)」"
        case .en: return "🎉 Rank Up! Unlocked Lv.\(newLevel) \(title)"
        case .ja: return "🎉 昇格！Lv.\(newLevel)「\(title)」解放"
        case .ko: return "🎉 승급! Lv.\(newLevel)「\(title)」해금"
        case .es: return "🎉 ¡Subiste de rango! Lv.\(newLevel) \(title)"
        case .fr: return "🎉 Rang supérieur ! Lv.\(newLevel) \(title)"
        case .de: return "🎉 Aufstieg! Lv.\(newLevel) \(title) freigeschaltet"
                default: return extra("k189", "\(newLevel)", "\(title)", fallback: "🎉 Rank Up! Unlocked Lv.\(newLevel) \(title)")
}
    }

    var all38ClearedToast: String {
        switch currentLanguage {
        case .zhHans: return "🏆 至高荣耀！你已通关全部 38 个等级成为终极兽王！"
        case .en: return "🏆 Supreme Glory! You conquered all 38 Jungle Chess levels!"
        case .ja: return "🏆 最高栄誉！全38レベルを制覇し究極の獣王となりました！"
        case .ko: return "🏆 최고 영예! 전체 38단계를 정복한 궁극의 야수왕입니다!"
        case .es: return "🏆 ¡Gloria Suprema! ¡Superaste los 38 niveles del Ajedrez Animal!"
        case .fr: return "🏆 Gloire Suprême ! Vous avez vaincu les 38 niveaux !"
        case .de: return "🏆 Höchster Ruhm! Alle 38 Stufen bezwungen!"
                default: return extra("k190", fallback: "🏆 Supreme Glory! You conquered all 38 Jungle Chess levels!")
}
    }

    var ruleBattleModeDesc: String {
        switch currentLanguage {
        case .zhHans: return "⚔️ 对战与 38 关：包含 Lv.1～Lv.38 渐进段位。对战模式禁止悔棋并隐藏自动提示，需独立对弈；全账号共享 8 个免费提示灯泡，点击即可获得单步最佳建议。"
        case .en: return "⚔️ Battle & 38 Levels: Climb Lv.1–Lv.38! Battle Mode disables Undo and auto-hints for pure play; includes 8 free Hint Bulbs total for emergency 1-turn guidance."
        case .ja: return "⚔️ バトル＆38段階：Lv.1〜38に挑む真剣勝負モードでは待った・自動ヒントが無効。合計8個の無料ヒント電球を要所で活用できます。"
        case .ko: return "⚔️ 대전 & 38레벨: Lv.1~38까지 도전하세요! 대전 모드에서는 무르기와 자동 힌트가 비활성화되며 총 8개의 무료 힌트 전구가 제공됩니다."
        case .es: return "⚔️ Batalla y 38 Niveles: Sube del Nv.1 al 38 sin deshacer ni auto-pistas. Incluye 8 bombillas gratis en total para ayudas puntuales."
        case .fr: return "⚔️ Combat & 38 Niveaux : Grimpez du Nv.1 au 38 sans annuler ni aide auto. Comprend 8 ampoules gratuites au total."
        case .de: return "⚔️ Kampf & 38 Stufen: Steige von St.1 bis 38 ohne Zurück & Auto-Hilfe. Enthält insgesamt 8 kostenlose Tipp-Lampen."
                default: return extra("k191", fallback: "⚔️ Battle & 38 Levels: Climb Lv.1–Lv.38! Battle Mode disables Undo and auto-hints for pure play; includes 8 free Hint Bulbs total for emergency 1-turn guidance.")
}
    }

    func levelTitle(_ level: Int) -> String {
        let clamped = max(1, min(38, level))
        let zhHans = [
            "初探丛林", "灵鼠探路", "灵猫初醒", "幽狼试爪", "孤狼巡夜",
            "疾风猎犬", "赤焰战犬", "暗影猎豹", "奔雷猎豹", "青铜兽卫",
            "斑斓猛虎", "啸林虎将", "赤鬃雄狮", "狮王近卫", "丛林策士",
            "白银统领", "重甲战象", "踏岳巨象", "迷雾渡河", "陷阱大师",
            "黄金前锋", "百兽教头", "秘境猎手", "疾雷奔袭", "铁血统帅",
            "绝境守望", "翡翠棋圣", "御前谋臣", "紫金虎尊", "苍穹狮皇",
            "神象督军", "深算鬼才", "钻石宗师", "无双棋豪", "九霄战尊",
            "皇室御守", "半神棋魂", "终极兽王"
        ]
        let en = [
            "Jungle Novice", "Scout Rat", "Agile Cat", "Wolf Cub", "Prowling Wolf",
            "Swift Dog", "Blaze Hound", "Shadow Leopard", "Thunder Leopard", "Bronze Guardian",
            "Striped Tiger", "Roaring Tiger", "Flame Lion", "Lion Warden", "Jungle Tactician",
            "Silver Commander", "Armored Elephant", "Mountain Elephant", "River Strategist", "Trap Master",
            "Gold Vanguard", "Beast Instructor", "Relic Hunter", "Storm Striker", "Iron Marshal",
            "Citadel Sentinel", "Emerald Sage", "Royal Advisor", "Imperial Tiger", "Sky Lion Lord",
            "Mammoth Warlord", "Deep Mastermind", "Diamond Grandmaster", "Peerless Master", "Celestial Champion",
            "Sovereign Keeper", "Demi-God Mind", "Ultimate Beast King"
        ]
        let ja = [
            "密林見習い", "斥候ネズミ", "敏捷なネコ", "若きオオカミ", "夜巡り狼",
            "疾風イヌ", "炎の番犬", "影ヒョウ", "迅雷ヒョウ", "青銅守護",
            "斑トラ", "咆哮トラ将", "紅蓮ライオン", "獅子の近衛", "密林の策士",
            "白銀司令", "重装ゾウ", "巨岳ゾウ", "渡河の知将", "罠の達人",
            "黄金先鋒", "百獣師範", "秘境ハンター", "雷撃奇襲", "鉄血元帥",
            "絶境の番人", "翡翠棋聖", "王宮参謀", "紫金虎尊", "蒼穹獅皇",
            "神象督軍", "深謀鬼才", "ダイヤ宗師", "無双名人", "九霄覇者",
            "王城守護神", "半神の棋魂", "究極獣王"
        ]
        let ko = [
            "정글 입문자", "정찰 쥐", "날렵한 고양이", "새끼 늑대", "밤의 늑대",
            "질풍 사냥개", "불꽃 투견", "그림자 표범", "번개 표범", "청동 수호자",
            "줄무늬 호랑이", "포효 호장", "붉은 갈기 사자", "사자 근위병", "정글 책사",
            "실버 사령관", "중갑 코끼리", "거산 코끼리", "도하 전략가", "함정 장인",
            "골드 선봉장", "백수 교관", "유적 사냥꾼", "폭풍 기습자", "철혈 원수",
            "절벽 파수꾼", "에메랄드 기성", "왕실 참모", "자금 호존", "창공 사자황",
            "신상 도독", "심산 귀재", "다이아 종사", "무쌍 고수", "구천 패자",
            "황실 수호신", "반신 기혼", "궁극의 야수왕"
        ]
        let es = [
            "Novato", "Rata Exploradora", "Gato Ágil", "Lobo Joven", "Lobo Nocturno",
            "Perro Veloz", "Sabueso Ígneo", "Leopardo Sombra", "Leopardo Trueno", "Guardián Bronce",
            "Tigre Rayado", "Tigre Rugiente", "León Carmesí", "Escolta León", "Táctico Selva",
            "Comandante Plata", "Elefante Blindado", "Elefante Colosal", "Estratega Río", "Maestro Trampas",
            "Vanguardia Oro", "Instructor Bestias", "Cazador Reliquias", "Asalto Tormenta", "Mariscal Hierro",
            "Centinela Real", "Sabio Esmeralda", "Consejero Real", "Tigre Imperial", "Señor León",
            "Caudillo Mamut", "Genio Profundo", "Gran Maestro", "Maestro Sin Par", "Campeón Celeste",
            "Guardián Soberano", "Mente Semidiós", "Rey Bestia Final"
        ]
        let fr = [
            "Novice Jungle", "Rat Éclaireur", "Chat Agile", "Louveteau", "Loup Rôdeur",
            "Chien Vif", "Limier Ardent", "Léopard Ombre", "Léopard Foudre", "Gardien Bronze",
            "Tigre Rayé", "Tigre Rugissant", "Lion Pourpre", "Garde Lion", "Tacticien Jungle",
            "Commandant Argent", "Éléphant Blindé", "Éléphant Monts", "Maître Rivière", "Maître Pièges",
            "Avant-Garde Or", "Instructeur", "Chasseur Reliques", "Frappe Orage", "Maréchal Fer",
            "Sentinelle Citadelle", "Sage Émeraude", "Conseiller Royal", "Tigre Impérial", "Roi Lion Ciel",
            "Seigneur Mammouth", "Génie Profond", "Grand Maître", "Maître Hors Pair", "Champion Céleste",
            "Gardien Souverain", "Esprit Demi-Dieu", "Roi Bête Ultime"
        ]
        let de = [
            "Neuling", "Späher-Ratte", "Flinke Katze", "Wolfsjunges", "Nachtwolf",
            "Flinker Hund", "Glut-Jagdhund", "Schatten-Leopard", "Donner-Leopard", "Bronze-Wächter",
            "Streifen-Tiger", "Brüll-Tiger", "Flammen-Löwe", "Löwen-Wache", "Dschungel-Taktiker",
            "Silber-Kommandeur", "Panzer-Elefant", "Berg-Elefant", "Fluss-Stratege", "Fallen-Meister",
            "Gold-Vorhut", "Bestien-Lehrer", "Relikt-Jäger", "Sturm-Angreifer", "Eisen-Marschall",
            "Zitadellen-Wächter", "Smaragd-Weiser", "Kron-Berater", "Kaiser-Tiger", "Himmels-Löwe",
            "Mammut-Kriegsherr", "Tiefes Genie", "Diamant-Großmeister", "Meister Ohne Gleichen", "Himmels-Champion",
            "Kron-Hüter", "Halbgott-Geist", "Ultimativer König"
        ]
        let idx = clamped - 1
        switch currentLanguage {
        case .zhHans: return zhHans[idx]
        case .en: return en[idx]
        case .ja: return ja[idx]
        case .ko: return ko[idx]
        case .es: return es[idx]
        case .fr: return fr[idx]
        case .de: return de[idx]
                default: return extra("lv_\(clamped)", fallback: en[idx])
}
    }

    func levelOrderSubtitle(_ baseRating: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "我方基准战力 \(baseRating) · 由弱到强递增"
        case .en: return "Base Power \(baseRating) · Weak → Strong"
        case .ja: return "基準戦力 \(baseRating) · 弱→強順"
        case .ko: return "기준 전투력 \(baseRating) · 약→강 순"
        case .es: return "Poder base \(baseRating) · Débil → Fuerte"
        case .fr: return "Force base \(baseRating) · Faible → Fort"
        case .de: return "Basisstärke \(baseRating) · Schwach → Stark"
                default: return extra("k192", "\(baseRating)", fallback: "Base Power \(baseRating) · Weak → Strong")
}
    }

    func levelPowerShortBadge(aiRating: Int, scoreGap: Int) -> String {
        let gapStr = scoreGap >= 0 ? "+\(scoreGap)" : "\(scoreGap)"
        switch currentLanguage {
        case .zhHans: return "战力\(aiRating) (\(gapStr))"
        case .en, .es, .fr, .de: return "⚡\(aiRating) (\(gapStr))"
        case .ja: return "戦力\(aiRating) (\(gapStr))"
        case .ko: return "전투\(aiRating) (\(gapStr))"
                default: return "⚡\(aiRating) (\(gapStr))"
}
    }

    func battlePowerDeltaBadge(aiRating: Int, scoreGap: Int) -> String {
        let gapStr = scoreGap >= 0 ? "+\(scoreGap)" : "\(scoreGap)"
        switch currentLanguage {
        case .zhHans: return "对手战力 \(aiRating) · 分差 \(gapStr)"
        case .en: return "AI \(aiRating) · Gap \(gapStr)"
        case .ja: return "相手 \(aiRating) · 差 \(gapStr)"
        case .ko: return "상대 \(aiRating) · 격차 \(gapStr)"
        case .es: return "IA \(aiRating) · Dif \(gapStr)"
        case .fr: return "IA \(aiRating) · Écart \(gapStr)"
        case .de: return "KI \(aiRating) · Diff \(gapStr)"
                default: return extra("k193", "\(aiRating)", "\(gapStr)", fallback: "AI \(aiRating) · Gap \(gapStr)")
}
    }

    func battleCoinsBarText(total: Int, round: Int, streak: Int = 0) -> String {
        let streakTag: String = streak >= 3 ? " 🔥×2" : (streak == 2 ? " 🔥×1.5" : "")
        switch currentLanguage {
        case .zhHans: return "金币: \(total) · 本局 +\(round)\(streakTag)"
        case .en: return "Coins: \(total) · +\(round)\(streakTag)"
        case .ja: return "コイン: \(total) · 今局 +\(round)\(streakTag)"
        case .ko: return "코인: \(total) · +\(round)\(streakTag)"
        case .es: return "Monedas: \(total) · +\(round)\(streakTag)"
        case .fr: return "Pièces : \(total) · +\(round)\(streakTag)"
        case .de: return "Münzen: \(total) · +\(round)\(streakTag)"
                default: return extra("k194", "\(total)", "\(round)", "\(streakTag)", fallback: "Coins: \(total) · +\(round)\(streakTag)")
}
    }

    func totalCoinsBadge(_ total: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "累计金币 \(total)"
        case .en: return "Coins \(total)"
        case .ja: return "コイン \(total)"
        case .ko: return "코인 \(total)"
        case .es: return "Monedas \(total)"
        case .fr: return "Pièces \(total)"
        case .de: return "Münzen \(total)"
                default: return extra("k195", "\(total)", fallback: "Coins \(total)")
}
    }

    func victoryCoinsSummary(round: Int, total: Int, chestBonus: Int = 0, streak: Int = 0) -> String {
        let multSuffix = streak >= 3 ? " 🔥×2" : (streak == 2 ? " 🔥×1.5" : "")
        if chestBonus > 0 {
            switch currentLanguage {
            case .zhHans: return "本局 +\(round)（含宝箱 +\(chestBonus)\(multSuffix)）· 余额 \(total)"
            case .en: return "Round +\(round) (Chest +\(chestBonus)\(multSuffix)) · Coins \(total)"
            case .ja: return "今局 +\(round)（宝箱 +\(chestBonus)\(multSuffix)）· 所持 \(total)"
            case .ko: return "이번 판 +\(round) (상자 +\(chestBonus)\(multSuffix)) · 보유 \(total)"
            case .es: return "Partida +\(round) (Cofre +\(chestBonus)\(multSuffix)) · Total \(total)"
            case .fr: return "Partie +\(round) (Coffre +\(chestBonus)\(multSuffix)) · Total \(total)"
            case .de: return "Runde +\(round) (Truhe +\(chestBonus)\(multSuffix)) · Gesamt \(total)"
                        default: return extra("k196", "\(round)", "\(chestBonus)", "\(multSuffix)", "\(total)", fallback: "Round +\(round) (Chest +\(chestBonus)\(multSuffix)) · Coins \(total)")
}
        }
        switch currentLanguage {
        case .zhHans: return "本局吃子 +\(round) 金币 · 余额 \(total) 金币"
        case .en: return "Round +\(round) Coins · Coins \(total)"
        case .ja: return "今局 +\(round) コイン · 所持 \(total) コイン"
        case .ko: return "이번 판 +\(round) 코인 · 보유 \(total) 코인"
        case .es: return "Esta partida +\(round) · Total \(total)"
        case .fr: return "Cette partie +\(round) · Total \(total)"
        case .de: return "Diese Runde +\(round) · Gesamt \(total)"
                default: return extra("k197", "\(round)", "\(total)", fallback: "Round +\(round) Coins · Coins \(total)")
}
    }

    var coinsDialogTitle: String {
        switch currentLanguage {
        case .zhHans: return "金币工坊与战绩"
        case .en: return "Coins Workshop & Stats"
        case .ja: return "コイン工房・戦績"
        case .ko: return "코인 공방 & 기록"
        case .es: return "Taller de Monedas"
        case .fr: return "Atelier & Pièces"
        case .de: return "Münzen-Werkstatt"
                default: return extra("k198", fallback: "Coins Workshop & Stats")
}
    }

    var totalCoinsLabel: String {
        switch currentLanguage {
        case .zhHans: return "当前可用金币"
        case .en: return "Available Coins"
        case .ja: return "所持コイン"
        case .ko: return "보유 코인"
        case .es: return "Monedas Actuales"
        case .fr: return "Pièces Disponibles"
        case .de: return "Verfügbare Münzen"
                default: return extra("k199", fallback: "Available Coins")
}
    }

    var roundCoinsLabel: String {
        switch currentLanguage {
        case .zhHans: return "本局赚取金币"
        case .en: return "This Game"
        case .ja: return "今局の獲得"
        case .ko: return "이번 판 획득"
        case .es: return "Esta Partida"
        case .fr: return "Cette Partie"
        case .de: return "Diese Runde"
                default: return extra("k200", fallback: "This Game")
}
    }

    var battleWinsLabel: String {
        switch currentLanguage {
        case .zhHans: return "对战累计胜场"
        case .en: return "Battle Wins"
        case .ja: return "バトル勝利数"
        case .ko: return "대전 승리 수"
        case .es: return "Victorias"
        case .fr: return "Victoires"
        case .de: return "Siege"
                default: return extra("k201", fallback: "Battle Wins")
}
    }

    func streakBadgeText(_ streak: Int) -> String {
        if streak >= 3 {
            switch currentLanguage {
            case .zhHans: return "🔥 \(streak) 连胜（赏金 ×2）"
            case .en: return "🔥 \(streak) Win Streak (×2 Coins)"
            case .ja: return "🔥 \(streak) 連勝（報酬 ×2）"
            case .ko: return "🔥 \(streak)연승 (보상 ×2)"
            case .es: return "🔥 Racha \(streak) (×2)"
            case .fr: return "🔥 Série \(streak) (×2)"
            case .de: return "🔥 \(streak)er Serie (×2)"
                        default: return extra("k202", "\(streak)", fallback: "🔥 \(streak) Win Streak (×2 Coins)")
}
        } else if streak == 2 {
            switch currentLanguage {
            case .zhHans: return "🔥 2 连胜（赏金 ×1.5）"
            case .en: return "🔥 2 Win Streak (×1.5 Coins)"
            case .ja: return "🔥 2連勝（報酬 ×1.5）"
            case .ko: return "🔥 2연승 (보상 ×1.5)"
            case .es: return "🔥 Racha 2 (×1.5)"
            case .fr: return "🔥 Série 2 (×1.5)"
            case .de: return "🔥 2er Serie (×1.5)"
                        default: return extra("k203", fallback: "🔥 2 Win Streak (×1.5 Coins)")
}
        } else {
            switch currentLanguage {
            case .zhHans: return "连胜 \(streak)（连胜2局起享 ×1.5～×2 赏金）"
            case .en: return "Streak \(streak) (2+ wins unlock ×1.5–×2 bonus)"
            case .ja: return "連勝 \(streak)（2連勝以上で報酬 ×1.5〜×2）"
            case .ko: return "연승 \(streak) (2연승 시 ×1.5~×2 보너스)"
            case .es: return "Racha \(streak) (2+ victorias = ×1.5–×2)"
            case .fr: return "Série \(streak) (2+ victoires = ×1.5–×2)"
            case .de: return "Serie \(streak) (ab 2 Siegen ×1.5–×2)"
                        default: return extra("k204", "\(streak)", fallback: "Streak \(streak) (2+ wins unlock ×1.5–×2 bonus)")
}
        }
    }

    func wealthTitle(_ tierIndex: Int) -> String {
        switch tierIndex {
        case 4:
            switch currentLanguage {
            case .zhHans: return "💎 万兽传奇"
            case .en: return "💎 Beast Legend"
            case .ja: return "💎 万獣の伝説"
            case .ko: return "💎 만수의 전설"
            case .es: return "💎 Leyenda Bestia"
            case .fr: return "💎 Légende Jungle"
            case .de: return "💎 Bestien-Legende"
                        default: return extra("k205", fallback: "💎 Beast Legend")
}
        case 3:
            switch currentLanguage {
            case .zhHans: return "👑 黄金领主"
            case .en: return "👑 Gold Lord"
            case .ja: return "👑 黄金領主"
            case .ko: return "👑 황금 영주"
            case .es: return "👑 Señor Dorado"
            case .fr: return "👑 Seigneur d'Or"
            case .de: return "👑 Gold-Fürst"
                        default: return extra("k206", fallback: "👑 Gold Lord")
}
        case 2:
            switch currentLanguage {
            case .zhHans: return "🦁 赏金狮卫"
            case .en: return "🦁 Bounty Guard"
            case .ja: return "🦁 賞金獅子衛"
            case .ko: return "🦁 현상금 사자"
            case .es: return "🦁 Guardia León"
            case .fr: return "🦁 Garde Lion"
            case .de: return "🦁 Prämien-Löwe"
                        default: return extra("k207", fallback: "🦁 Bounty Guard")
}
        case 1:
            switch currentLanguage {
            case .zhHans: return "🐾 丛林猎手"
            case .en: return "🐾 Jungle Hunter"
            case .ja: return "🐾 密林ハンター"
            case .ko: return "🐾 정글 사냥꾼"
            case .es: return "🐾 Cazador Selva"
            case .fr: return "🐾 Chasseur Jungle"
            case .de: return "🐾 Dschungel-Jäger"
                        default: return extra("k208", fallback: "🐾 Jungle Hunter")
}
        default:
            switch currentLanguage {
            case .zhHans: return "🌱 见习小兽"
            case .en: return "🌱 Scout Novice"
            case .ja: return "🌱 見習い獣"
            case .ko: return "🌱 견습 야수"
            case .es: return "🌱 Aprendiz"
            case .fr: return "🌱 Apprenti"
            case .de: return "🌱 Neuling"
                        default: return extra("k209", fallback: "🌱 Scout Novice")
}
        }
    }

    var redeemSectionTitle: String {
        switch currentLanguage {
        case .zhHans: return "🎁 金币兑换实用道具"
        case .en: return "🎁 Redeem Battle Boosts"
        case .ja: return "🎁 コインでアイテム交換"
        case .ko: return "🎁 코인 아이템 교환"
        case .es: return "🎁 Canjear Ventajas"
        case .fr: return "🎁 Échanger des Bonus"
        case .de: return "🎁 Extras freischalten"
                default: return extra("k210", fallback: "🎁 Redeem Battle Boosts")
}
    }

    var redeemBulbTitle: String {
        switch currentLanguage {
        case .zhHans: return "💡 提示灯泡 +1"
        case .en: return "💡 Hint Bulb +1"
        case .ja: return "💡 ヒント電球 +1"
        case .ko: return "💡 힌트 전구 +1"
        case .es: return "💡 Bombilla +1"
        case .fr: return "💡 Ampoule +1"
        case .de: return "💡 Tipp-Lampe +1"
                default: return extra("k211", fallback: "💡 Hint Bulb +1")
}
    }

    func redeemBulbDesc(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "花 \(cost) 金币增加 1 个「帮我走」提示"
        case .en: return "Spend \(cost) Coins for 1 extra Hint Bulb"
        case .ja: return "\(cost)コインでヒント電球を1個追加"
        case .ko: return "\(cost)코인으로 힌트 전구 1개 추가"
        case .es: return "Usa \(cost) monedas para +1 bombilla"
        case .fr: return "\(cost) pièces pour +1 ampoule d'indice"
        case .de: return "\(cost) Münzen für +1 Tipp-Lampe"
                default: return extra("k212", "\(cost)", fallback: "Spend \(cost) Coins for 1 extra Hint Bulb")
}
    }

    var redeemSkillsTitle: String {
        switch currentLanguage {
        case .zhHans: return "⚡ 补满本局三项神技"
        case .en: return "⚡ Refill 3 Superpowers"
        case .ja: return "⚡ 今局の3特技を補充"
        case .ko: return "⚡ 이번 판 3대 스킬 충전"
        case .es: return "⚡ Recargar 3 Poderes"
        case .fr: return "⚡ Recharger 3 Pouvoirs"
        case .de: return "⚡ 3 Kräfte auffüllen"
                default: return extra("k213", fallback: "⚡ Refill 3 Superpowers")
}
    }

    func redeemSkillsDesc(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "花 \(cost) 金币将本局 🛡️/✨/❄️ 补满为 1 次"
        case .en: return "Spend \(cost) Coins to refill 🛡️/✨/❄️ this match"
        case .ja: return "\(cost)コインで今局の🛡️/✨/❄️を各1回に回復"
        case .ko: return "\(cost)코인으로 🛡️/✨/❄️ 1회씩 충전"
        case .es: return "\(cost) monedas para recargar 🛡️/✨/❄️"
        case .fr: return "\(cost) pièces pour recharger 🛡️/✨/❄️"
        case .de: return "\(cost) Münzen für 🛡️/✨/❄️ Nachschub"
                default: return extra("k214", "\(cost)", fallback: "Spend \(cost) Coins to refill 🛡️/✨/❄️ this match")
}
    }

    func skillOwnedBadge(_ count: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "拥有 \(count)"
        case .en: return "Owned \(count)"
        case .ja: return "所持 \(count)"
        case .ko: return "보유 \(count)"
        case .es: return "Tienes \(count)"
        case .fr: return "Stock \(count)"
        case .de: return "Besitz \(count)"
                default: return extra("k215", "\(count)", fallback: "Owned \(count)")
}
    }

    var redeemShieldTitle: String {
        switch currentLanguage {
        case .zhHans: return "🛡️ 神兽天降守穴 +1"
        case .en: return "🛡️ Guardian Teleport +1"
        case .ja: return "🛡️ 神獣防衛ワープ +1"
        case .ko: return "🛡️ 수호신 소환 +1"
        case .es: return "🛡️ Teletransporte Guardián +1"
        case .fr: return "🛡️ Téléportation Défensive +1"
        case .de: return "🛡️ Wächter-Teleport +1"
                default: return extra("k216", fallback: "🛡️ Guardian Teleport +1")
}
    }

    func redeemShieldDesc(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "花 \(cost) 金币兑换 1 次「神兽天降守穴」（对战模式使用）"
        case .en: return "Spend \(cost) Coins for 1 Guardian Teleport in Battle Mode"
        case .ja: return "\(cost)コインで「神獣防衛ワープ」を1回追加（対戦用）"
        case .ko: return "\(cost)코인으로 「수호신 소환」 1회 교환"
        case .es: return "Usa \(cost) monedas para +1 Teletransporte Guardián"
        case .fr: return "\(cost) pièces pour +1 Téléportation Défensive"
        case .de: return "\(cost) Münzen für +1 Wächter-Teleport"
                default: return extra("k217", "\(cost)", fallback: "Spend \(cost) Coins for 1 Guardian Teleport in Battle Mode")
}
    }

    var redeemFrenzyTitle: String {
        switch currentLanguage {
        case .zhHans: return "✨ 妙手越级 +1"
        case .en: return "✨ Master Leap +1"
        case .ja: return "✨ 妙手跳躍 +1"
        case .ko: return "✨ 묘수 도약 +1"
        case .es: return "✨ Salto Magistral +1"
        case .fr: return "✨ Saut Magistral +1"
        case .de: return "✨ Meister-Sprung +1"
                default: return extra("k218", fallback: "✨ Master Leap +1")
}
    }

    func redeemFrenzyDesc(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "花 \(cost) 金币兑换 1 次「妙手越级」（对战模式使用）"
        case .en: return "Spend \(cost) Coins for 1 Master Leap in Battle Mode"
        case .ja: return "\(cost)コインで「妙手跳躍」を1回追加（対戦用）"
        case .ko: return "\(cost)코인으로 「묘수 도약」 1회 교환"
        case .es: return "Usa \(cost) monedas para +1 Salto Magistral"
        case .fr: return "\(cost) pièces pour +1 Saut Magistral"
        case .de: return "\(cost) Münzen für +1 Meister-Sprung"
                default: return extra("k219", "\(cost)", fallback: "Spend \(cost) Coins for 1 Master Leap in Battle Mode")
}
    }

    var redeemFreezeTitle: String {
        switch currentLanguage {
        case .zhHans: return "❄️ 寒冰禁锢 +1"
        case .en: return "❄️ Frost Freeze +1"
        case .ja: return "❄️ 氷霜結界 +1"
        case .ko: return "❄️ 빙결 결계 +1"
        case .es: return "❄️ Congelación +1"
        case .fr: return "❄️ Gel Glacial +1"
        case .de: return "❄️ Frosteinfrierung +1"
                default: return extra("k220", fallback: "❄️ Frost Freeze +1")
}
    }

    func redeemFreezeDesc(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "花 \(cost) 金币兑换 1 次「寒冰禁锢」（对战模式使用）"
        case .en: return "Spend \(cost) Coins for 1 Frost Freeze in Battle Mode"
        case .ja: return "\(cost)コインで「氷霜結界」を1回追加（対戦用）"
        case .ko: return "\(cost)코인으로 「빙결 결계」 1회 교환"
        case .es: return "Usa \(cost) monedas para +1 Congelación"
        case .fr: return "\(cost) pièces pour +1 Gel Glacial"
        case .de: return "\(cost) Münzen für +1 Frosteinfrierung"
                default: return extra("k221", "\(cost)", fallback: "Spend \(cost) Coins for 1 Frost Freeze in Battle Mode")
}
    }

    var themesSectionTitle: String {
        switch currentLanguage {
        case .zhHans: return "🎨 丛林棋盘主题皮肤"
        case .en: return "🎨 Board Themes"
        case .ja: return "🎨 盤面テーマ"
        case .ko: return "🎨 보드 테마"
        case .es: return "🎨 Temas del Tablero"
        case .fr: return "🎨 Thèmes du Plateau"
        case .de: return "🎨 Brett-Designs"
                default: return extra("k222", fallback: "🎨 Board Themes")
}
    }

    func boardThemeName(_ key: String) -> String {
        switch key {
        case "moonlightGrove":
            switch currentLanguage {
            case .zhHans: return "月夜幽林"
            case .en: return "Moonlight Grove"
            case .ja: return "月夜の幽林"
            case .ko: return "달빛 숲"
            case .es: return "Bosque Lunar"
            case .fr: return "Bosquet Lunaire"
            case .de: return "Mondlicht-Hain"
                        default: return extra("k223", fallback: "Moonlight Grove")
}
        case "goldenTemple":
            switch currentLanguage {
            case .zhHans: return "黄金神殿"
            case .en: return "Golden Temple"
            case .ja: return "黄金神殿"
            case .ko: return "황금 신전"
            case .es: return "Templo Dorado"
            case .fr: return "Temple Doré"
            case .de: return "Goldener Tempel"
                        default: return extra("k224", fallback: "Golden Temple")
}
        case "autumnMaple":
            switch currentLanguage {
            case .zhHans: return "秋日枫林"
            case .en: return "Autumn Maple"
            case .ja: return "秋の紅葉林"
            case .ko: return "가을 단풍"
            case .es: return "Otoño Carmesí"
            case .fr: return "Érable d'Automne"
            case .de: return "Herbst-Ahorn"
                        default: return extra("k225", fallback: "Autumn Maple")
}
        default:
            switch currentLanguage {
            case .zhHans: return "翡翠森境"
            case .en: return "Emerald Forest"
            case .ja: return "翡翠の森"
            case .ko: return "에메랄드 숲"
            case .es: return "Bosque Esmeralda"
            case .fr: return "Forêt Émeraude"
            case .de: return "Smaragd-Wald"
                        default: return extra("k226", fallback: "Emerald Forest")
}
        }
    }

    var themeInUseBadge: String {
        switch currentLanguage {
        case .zhHans: return "使用中"
        case .en: return "Active"
        case .ja: return "使用中"
        case .ko: return "적용 중"
        case .es: return "En uso"
        case .fr: return "Actif"
        case .de: return "Aktiv"
                default: return extra("k178", fallback: "Active")
}
    }

    var themeUseBtn: String {
        switch currentLanguage {
        case .zhHans: return "切换"
        case .en: return "Equip"
        case .ja: return "切替"
        case .ko: return "선택"
        case .es: return "Usar"
        case .fr: return "Utiliser"
        case .de: return "Wählen"
                default: return extra("k227", fallback: "Equip")
}
    }

    func redeemActionText(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "兑换 \(cost)"
        case .en: return "Get \(cost)"
        case .ja: return "交換 \(cost)"
        case .ko: return "교환 \(cost)"
        case .es: return "Canjear \(cost)"
        case .fr: return "Obtenir \(cost)"
        case .de: return "Holen \(cost)"
                default: return extra("k228", "\(cost)", fallback: "Get \(cost)")
}
    }

    func unlockThemeActionText(_ cost: Int) -> String {
        switch currentLanguage {
        case .zhHans: return "解锁 \(cost)"
        case .en: return "Unlock \(cost)"
        case .ja: return "解放 \(cost)"
        case .ko: return "해금 \(cost)"
        case .es: return "Abrir \(cost)"
        case .fr: return "Ouvrir \(cost)"
        case .de: return "Frei \(cost)"
                default: return extra("k229", "\(cost)", fallback: "Unlock \(cost)")
}
    }

    var skillsAlreadyFullMsg: String {
        switch currentLanguage {
        case .zhHans: return "技能未消耗"
        case .en: return "Full"
        case .ja: return "満タン"
        case .ko: return "가득 참"
        case .es: return "Lleno"
        case .fr: return "Plein"
        case .de: return "Voll"
                default: return extra("k230", fallback: "Full")
}
    }

    var coinsRuleDesc: String {
        switch currentLanguage {
        case .zhHans: return "赏金规则：鼠/猫/狗/狼 +1 · 豹/虎/狮 +2 · 象 +3 · 鼠吃象暴击 +5！获胜送通关宝箱，连胜赏金 ×1.5～×2；输棋只清连胜，绝不扣币！"
        case .en: return "Bounties: Rat–Wolf +1 · Leopard–Lion +2 · Elephant +3 · Rat-eats-Elephant Crit +5! Win chests & up to ×2 streak bonus. Losses never deduct coins!"
        case .ja: return "報酬：鼠〜狼 +1・豹〜獅 +2・象 +3・鼠が象を撃破で +5！勝利宝箱＆連勝×2倍あり。敗北でもコインは一切減りません！"
        case .ko: return "보상: 쥐~늑대 +1 · 표범~사자 +2 · 코끼리 +3 · 쥐의 코끼리 격파 +5! 승리 보물상자 & 최대 2배 연승! 패배해도 코인은 깎이지 않습니다!"
        case .es: return "Recompensas: Rata–Lobo +1 · Leopardo–León +2 · Elefante +3 · ¡Rata vs Elefante +5! Cofres y racha hasta ×2. ¡Perder nunca resta monedas!"
        case .fr: return "Primes : Rat–Loup +1 · Léopard–Lion +2 · Éléphant +3 · Rat sur Éléphant +5 ! Coffres et série jusqu'à ×2. Aucune perte en cas de défaite !"
        case .de: return "Belohnung: Ratte–Wolf +1 · Leopard–Löwe +2 · Elefant +3 · Ratte schlägt Elefant +5! Truhen & bis ×2 Serie. Niederlagen kosten nie Münzen!"
                default: return extra("k231", fallback: "Bounties: Rat–Wolf +1 · Leopard–Lion +2 · Elephant +3 · Rat-eats-Elephant Crit +5! Win chests & up to ×2 streak bonus. Losses never deduct coins!")
}
    }
}
