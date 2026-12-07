import SwiftUI

private func tierAccentColor(for tier: BattleTier) -> Color {
    switch tier {
    case .bronze: return Color(red: 0.63, green: 0.53, blue: 0.50)
    case .silver: return Color(red: 0.56, green: 0.64, blue: 0.68)
    case .gold: return Color(red: 1.0, green: 0.70, blue: 0.0)
    case .emerald: return Color(red: 0.15, green: 0.65, blue: 0.60)
    case .diamond: return Color(red: 0.26, green: 0.65, blue: 0.96)
    case .king: return Color(red: 0.67, green: 0.28, blue: 0.74)
    }
}

private struct JungleFireflySeed {
    let xFrac: Double
    let yFrac: Double
    let radius: Double
    let speedMul: Double
    let phase: Double
    let color: Color
}

private let iosFireflies: [JungleFireflySeed] = [
    JungleFireflySeed(xFrac: 0.12, yFrac: 0.28, radius: 3.2, speedMul: 1.0, phase: 0.2, color: Color(red: 1.0, green: 0.88, blue: 0.51)),
    JungleFireflySeed(xFrac: 0.24, yFrac: 0.44, radius: 2.4, speedMul: 1.3, phase: 1.1, color: Color(red: 0.65, green: 0.84, blue: 0.65)),
    JungleFireflySeed(xFrac: 0.38, yFrac: 0.22, radius: 3.6, speedMul: 0.8, phase: 2.3, color: Color(red: 1.0, green: 0.84, blue: 0.31)),
    JungleFireflySeed(xFrac: 0.55, yFrac: 0.34, radius: 2.6, speedMul: 1.2, phase: 0.7, color: Color(red: 1.0, green: 0.93, blue: 0.70)),
    JungleFireflySeed(xFrac: 0.71, yFrac: 0.25, radius: 3.0, speedMul: 0.9, phase: 3.0, color: Color(red: 0.50, green: 0.80, blue: 0.77)),
    JungleFireflySeed(xFrac: 0.84, yFrac: 0.40, radius: 3.4, speedMul: 1.4, phase: 1.8, color: Color(red: 1.0, green: 0.84, blue: 0.31)),
    JungleFireflySeed(xFrac: 0.18, yFrac: 0.62, radius: 2.2, speedMul: 1.1, phase: 4.1, color: Color(red: 0.73, green: 0.96, blue: 0.79)),
    JungleFireflySeed(xFrac: 0.45, yFrac: 0.56, radius: 2.8, speedMul: 0.7, phase: 2.9, color: Color(red: 1.0, green: 0.88, blue: 0.51)),
    JungleFireflySeed(xFrac: 0.67, yFrac: 0.58, radius: 2.5, speedMul: 1.2, phase: 5.2, color: Color(red: 0.50, green: 0.87, blue: 0.92)),
    JungleFireflySeed(xFrac: 0.88, yFrac: 0.64, radius: 3.0, speedMul: 1.0, phase: 3.7, color: Color(red: 1.0, green: 0.84, blue: 0.31)),
    JungleFireflySeed(xFrac: 0.31, yFrac: 0.72, radius: 2.0, speedMul: 1.5, phase: 0.4, color: Color(red: 0.90, green: 0.93, blue: 0.61)),
    JungleFireflySeed(xFrac: 0.76, yFrac: 0.75, radius: 2.4, speedMul: 0.9, phase: 2.1, color: Color(red: 1.0, green: 0.96, blue: 0.62))
]

struct JunglePlayHubView: View {
    @ObservedObject var engine: JungleGameEngine
    @ObservedObject private var lang = JungleLanguageManager.shared
    let onShowRules: () -> Void
    @State private var showLevelGrid = false

    var body: some View {
        let selectedLevel = engine.currentBattleLevel
        let tier = JungleLevelSystem.tier(for: selectedLevel)
        let accent = tierAccentColor(for: tier)

        GeometryReader { geo in
            let isCompact = geo.size.height < 690
            TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
                let t = timeline.date.timeIntervalSinceReferenceDate
                let ambientPhase = (t * 0.8).truncatingRemainder(dividingBy: 2.0 * Double.pi)
                let heroPulse = 0.5 + 0.5 * sin(t * 2.2)

                ZStack {
                    // 1. 全屏宏大灵动的丛林秘境背景画布
                    JungleWorldBackdropCanvas(ambientPhase: ambientPhase, heroPulse: heroPulse)
                        .ignoresSafeArea()

                    // 2. 同屏无滚动前台 HUD（左上角现有等级 · 右上角语言/灯泡/音效/规则 · 中央百兽舞台 · 底部操作坞）
                    VStack(spacing: 0) {
                        // Top Bar
                        HStack(alignment: .top, spacing: 6) {
                            // 左上角：现有等级段位徽章（点击可开启 38 关视图）
                            Button(action: { showLevelGrid = true }) {
                                HStack(spacing: 8) {
                                    Text("👑")
                                        .font(.system(size: 16))
                                        .frame(width: 32, height: 32)
                                        .background(
                                            LinearGradient(
                                                colors: [accent, Color(red: 1.0, green: 0.84, blue: 0.31)],
                                                startPoint: .topLeading,
                                                endPoint: .bottomTrailing
                                            )
                                        )
                                        .cornerRadius(9)

                                    VStack(alignment: .leading, spacing: 2) {
                                        HStack(spacing: 4) {
                                            Text("Lv.\(selectedLevel) / 38")
                                                .font(.system(size: 11.5, weight: .black, design: .rounded))
                                                .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51))
                                            Text("· \(lang.levelTitle(selectedLevel))")
                                                .font(.system(size: 11, weight: .bold))
                                                .foregroundColor(.white)
                                                .lineLimit(1)
                                                .minimumScaleFactor(0.7)
                                        }

                                        HStack(spacing: 5) {
                                            ZStack(alignment: .leading) {
                                                Capsule().fill(Color.white.opacity(0.2))
                                                Capsule()
                                                    .fill(Color(red: 1.0, green: 0.84, blue: 0.31))
                                                    .frame(width: max(4, 48 * CGFloat(engine.clearedLevelCount) / 38.0))
                                            }
                                            .frame(width: 48, height: 4)

                                            Text("\(engine.clearedLevelCount)/38")
                                                .font(.system(size: 8.5, weight: .bold))
                                                .foregroundColor(Color(red: 0.65, green: 0.84, blue: 0.65))
                                                .lineLimit(1)
                                        }
                                    }
                                }
                                .padding(.horizontal, 9)
                                .padding(.vertical, 6)
                                .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.84))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 15)
                                        .stroke(accent.opacity(0.85), lineWidth: 1.2)
                                )
                                .cornerRadius(15)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(lang.levelSelectTitle)

                            Spacer(minLength: 4)

                            // 右上角：灯泡数 · 静音 · 语言选择 · 规则
                            HStack(spacing: 5) {
                                Text("💡 \(engine.freeHintBulbsRemaining)/8")
                                    .font(.system(size: 10.5, weight: .black, design: .rounded))
                                    .foregroundColor(engine.freeHintBulbsRemaining > 0 ? Color(red: 1.0, green: 0.88, blue: 0.51) : Color.gray)
                                    .padding(.horizontal, 8)
                                    .frame(height: 32)
                                    .background(Color(red: 0.11, green: 0.14, blue: 0.09).opacity(0.84))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 13)
                                            .stroke(engine.freeHintBulbsRemaining > 0 ? Color(red: 1.0, green: 0.79, blue: 0.16).opacity(0.8) : Color.gray.opacity(0.45), lineWidth: 1)
                                    )
                                    .cornerRadius(13)

                                Button(action: { engine.toggleSoundMute() }) {
                                    Image(systemName: engine.isSoundMuted ? "speaker.slash.fill" : "speaker.wave.2.fill")
                                        .font(.system(size: 12, weight: .semibold))
                                        .foregroundColor(engine.isSoundMuted ? .gray : Color(red: 0.65, green: 0.84, blue: 0.65))
                                        .frame(width: 32, height: 32)
                                        .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.84))
                                        .overlay(Circle().stroke(Color.white.opacity(0.22), lineWidth: 1))
                                        .clipShape(Circle())
                                }

                                Menu {
                                    Button(action: { lang.setFollowSystem() }) {
                                        Label(lang.systemDefaultText, systemImage: lang.isFollowingSystem ? "checkmark" : "globe")
                                    }
                                    Divider()
                                    ForEach(JungleLanguage.allCases) { item in
                                        Button(action: { lang.setLanguage(item) }) {
                                            if !lang.isFollowingSystem && lang.currentLanguage == item {
                                                Label(item.displayName, systemImage: "checkmark")
                                            } else {
                                                Text(item.displayName)
                                            }
                                        }
                                    }
                                } label: {
                                    HStack(spacing: 3) {
                                        Text(lang.currentLanguage.flag).font(.system(size: 13))
                                        Image(systemName: "globe").font(.system(size: 11))
                                        Image(systemName: "chevron.down").font(.system(size: 8, weight: .bold))
                                            .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51))
                                    }
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 8)
                                    .frame(height: 32)
                                    .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.84))
                                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color.white.opacity(0.28), lineWidth: 1))
                                    .cornerRadius(16)
                                }

                                Button(action: onShowRules) {
                                    Image(systemName: "questionmark")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundColor(.white)
                                        .frame(width: 32, height: 32)
                                        .background(Color(red: 0.29, green: 0.08, blue: 0.55).opacity(0.85))
                                        .overlay(Circle().stroke(Color.purple.opacity(0.6), lineWidth: 1))
                                        .clipShape(Circle())
                                }
                            }
                        }

                        Spacer(minLength: 6)

                        // Center Hero Title & Living Animals Stage
                        VStack(spacing: isCompact ? 5 : 10) {
                            Text(lang.playHubSubtitle)
                                .font(.system(size: isCompact ? 9.5 : 11, weight: .bold))
                                .foregroundColor(Color(red: 1.0, green: 0.93, blue: 0.70))
                                .lineLimit(1)
                                .minimumScaleFactor(0.75)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 4)
                                .background(Color(red: 0.03, green: 0.10, blue: 0.07).opacity(0.65))
                                .overlay(
                                    Capsule().stroke(Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.45), lineWidth: 1)
                                )
                                .clipShape(Capsule())

                            Text(lang.appTitle)
                                .font(.system(size: isCompact ? 23 : 27, weight: .black, design: .rounded))
                                .foregroundColor(.white)
                                .shadow(color: Color.black.opacity(0.75), radius: 8, y: 4)
                                .lineLimit(1)
                                .minimumScaleFactor(0.72)

                            JungleLivingAnimalsStageView(
                                ambientPhase: ambientPhase,
                                heroPulse: heroPulse,
                                compact: isCompact,
                                selectedLevel: selectedLevel,
                                playPrompt: "\(lang.playNowBtn) · Lv.\(selectedLevel)",
                                battleAccessibilityLabel: lang.battleModeTitle,
                                onLionClick: { engine.enterBattleMode(level: selectedLevel, vsAI: true) }
                            )
                            .frame(height: isCompact ? 185 : 245)
                        }

                        Spacer(minLength: 8)

                        // Bottom Centered Action: 仅保留正下方「学习模式」按钮（首页同色系墨绿色）
                        Button(action: { engine.enterLearningMode() }) {
                            ZStack {
                                RoundedRectangle(cornerRadius: 18)
                                    .fill(Color(red: 0.03, green: 0.11, blue: 0.08))
                                    .offset(y: 4)
                                VStack(spacing: 3) {
                                    Text(lang.learningModeTitle)
                                        .font(.system(size: isCompact ? 15 : 16.5, weight: .black, design: .rounded))
                                        .foregroundColor(Color(red: 0.91, green: 0.96, blue: 0.91))
                                        .lineLimit(1)
                                    Text(lang.learningModeDesc)
                                        .font(.system(size: 9.5, weight: .medium))
                                        .foregroundColor(Color(red: 0.65, green: 0.84, blue: 0.65))
                                        .lineLimit(1)
                                        .minimumScaleFactor(0.75)
                                }
                                .frame(maxWidth: .infinity)
                                .padding(.horizontal, 16)
                                .padding(.vertical, isCompact ? 11 : 13)
                                .background(
                                    LinearGradient(
                                        colors: [
                                            Color(red: 0.10, green: 0.32, blue: 0.23),
                                            Color(red: 0.05, green: 0.22, blue: 0.17)
                                        ],
                                        startPoint: .top,
                                        endPoint: .bottom
                                    )
                                )
                                .overlay(
                                    RoundedRectangle(cornerRadius: 17)
                                        .stroke(Color.green.opacity(0.55), lineWidth: 1.2)
                                )
                                .cornerRadius(17)
                            }
                        }
                        .buttonStyle(.plain)
                        .frame(maxWidth: min(geo.size.width * 0.78, 320))
                        .padding(.bottom, isCompact ? 4 : 8)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 8)
                }
            }
        }
        .sheet(isPresented: $showLevelGrid) {
            JungleLevelSelectSheet(engine: engine) { lv in
                showLevelGrid = false
                engine.enterBattleMode(level: lv, vsAI: true)
            }
        }
    }
}

private struct JungleWorldBackdropCanvas: View {
    let ambientPhase: Double
    let heroPulse: Double

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            // 1. Deep twilight jungle sky
            let skyRect = CGRect(origin: .zero, size: size)
            context.fill(
                Path(skyRect),
                with: .linearGradient(
                    Gradient(colors: [
                        Color(red: 0.03, green: 0.11, blue: 0.09),
                        Color(red: 0.05, green: 0.22, blue: 0.17),
                        Color(red: 0.10, green: 0.35, blue: 0.23),
                        Color(red: 0.06, green: 0.21, blue: 0.14),
                        Color(red: 0.03, green: 0.10, blue: 0.07)
                    ]),
                    startPoint: .zero,
                    endPoint: CGPoint(x: 0, y: h)
                )
            )

            // 2. Central sunlit canopy glow & shafts
            let sunCenter = CGPoint(x: w * 0.5, y: h * 0.34)
            let sunRadius = w * 0.65
            context.fill(
                Path(ellipseIn: CGRect(
                    x: sunCenter.x - sunRadius,
                    y: sunCenter.y - sunRadius,
                    width: sunRadius * 2,
                    height: sunRadius * 2
                )),
                with: .radialGradient(
                    Gradient(colors: [
                        Color(red: 1.0, green: 0.88, blue: 0.51).opacity(0.26 + heroPulse * 0.14),
                        Color(red: 0.51, green: 0.78, blue: 0.52).opacity(0.12),
                        .clear
                    ]),
                    center: sunCenter,
                    startRadius: 0,
                    endRadius: sunRadius
                )
            )

            let beamShift = sin(ambientPhase) * w * 0.03
            for idx in 0...2 {
                let offsetX = Double(idx - 1) * w * 0.22 + beamShift * Double(idx + 1) * 0.4
                var beamPath = Path()
                beamPath.move(to: CGPoint(x: w * 0.48 + offsetX * 0.3, y: 0))
                beamPath.addLine(to: CGPoint(x: w * 0.50 + offsetX * 1.4, y: h * 0.72))
                context.stroke(
                    beamPath,
                    with: .linearGradient(
                        Gradient(colors: [
                            Color(red: 1.0, green: 0.88, blue: 0.51).opacity(0.20),
                            Color(red: 0.65, green: 0.84, blue: 0.65).opacity(0.06),
                            .clear
                        ]),
                        startPoint: .zero,
                        endPoint: CGPoint(x: 0, y: h * 0.72)
                    ),
                    lineWidth: w * (0.14 + Double(idx) * 0.03)
                )
            }

            // 3. Distant mountains
            var mountainPath = Path()
            mountainPath.move(to: CGPoint(x: 0, y: h * 0.62))
            mountainPath.addLine(to: CGPoint(x: w * 0.18, y: h * 0.44))
            mountainPath.addLine(to: CGPoint(x: w * 0.38, y: h * 0.53))
            mountainPath.addLine(to: CGPoint(x: w * 0.55, y: h * 0.40))
            mountainPath.addLine(to: CGPoint(x: w * 0.76, y: h * 0.51))
            mountainPath.addLine(to: CGPoint(x: w, y: h * 0.43))
            mountainPath.addLine(to: CGPoint(x: w, y: h))
            mountainPath.addLine(to: CGPoint(x: 0, y: h))
            mountainPath.closeSubpath()
            context.fill(mountainPath, with: .color(Color(red: 0.05, green: 0.19, blue: 0.14).opacity(0.85)))

            // 4. Shimmering river band
            let riverRect = CGRect(x: 0, y: h * 0.56, width: w, height: h * 0.11)
            context.fill(
                Path(riverRect),
                with: .linearGradient(
                    Gradient(colors: [
                        Color(red: 0.0, green: 0.41, blue: 0.36),
                        Color(red: 0.0, green: 0.67, blue: 0.76),
                        Color(red: 0.15, green: 0.78, blue: 0.85),
                        Color(red: 0.0, green: 0.51, blue: 0.56)
                    ]),
                    startPoint: CGPoint(x: 0, y: riverRect.midY),
                    endPoint: CGPoint(x: w, y: riverRect.midY)
                )
            )

            let waveShift = sin(ambientPhase * 1.5) * 6.0
            for ripple in 0...4 {
                let frac = (Double(ripple) * 0.22 + (ambientPhase / (2.0 * Double.pi))).truncatingRemainder(dividingBy: 1.0)
                let rx = frac * w
                let ry = h * (0.585 + Double(ripple % 2) * 0.03) + waveShift * 0.15
                context.fill(
                    Path(roundedRect: CGRect(x: rx, y: ry, width: w * 0.12, height: 3), cornerRadius: 2),
                    with: .color(Color.white.opacity(0.25))
                )
            }

            // 5. Mid ridge & canopy silhouettes
            var ridgePath = Path()
            ridgePath.move(to: CGPoint(x: 0, y: h * 0.65))
            ridgePath.addQuadCurve(to: CGPoint(x: w * 0.46, y: h * 0.64), control: CGPoint(x: w * 0.22, y: h * 0.57))
            ridgePath.addQuadCurve(to: CGPoint(x: w, y: h * 0.66), control: CGPoint(x: w * 0.72, y: h * 0.58))
            ridgePath.addLine(to: CGPoint(x: w, y: h))
            ridgePath.addLine(to: CGPoint(x: 0, y: h))
            ridgePath.closeSubpath()
            context.fill(
                ridgePath,
                with: .linearGradient(
                    Gradient(colors: [Color(red: 0.08, green: 0.26, blue: 0.17), Color(red: 0.03, green: 0.13, blue: 0.09)]),
                    startPoint: CGPoint(x: 0, y: h * 0.58),
                    endPoint: CGPoint(x: 0, y: h)
                )
            )

            // 6. Glowing fireflies
            for seed in iosFireflies {
                let ft = ambientPhase * seed.speedMul + seed.phase
                let px = w * seed.xFrac + sin(ft) * w * 0.03
                let py = h * seed.yFrac + cos(ft * 0.85) * h * 0.025
                let alpha = 0.45 + 0.50 * (0.5 + 0.5 * sin(ft * 1.6))

                let haloR = seed.radius * 3.0
                context.fill(
                    Path(ellipseIn: CGRect(x: px - haloR, y: py - haloR, width: haloR * 2, height: haloR * 2)),
                    with: .color(seed.color.opacity(alpha * 0.35))
                )
                context.fill(
                    Path(ellipseIn: CGRect(x: px - seed.radius, y: py - seed.radius, width: seed.radius * 2, height: seed.radius * 2)),
                    with: .color(seed.color.opacity(alpha))
                )
            }
        }
    }
}

private struct JungleLivingAnimalsStageView: View {
    let ambientPhase: Double
    let heroPulse: Double
    let compact: Bool
    let selectedLevel: Int
    let playPrompt: String
    let battleAccessibilityLabel: String
    let onLionClick: () -> Void

    var body: some View {
        ZStack {
            // Illuminated Ancient Pedestal Ring
            Circle()
                .fill(
                    RadialGradient(
                        colors: [
                            Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.32),
                            Color(red: 0.18, green: 0.49, blue: 0.20).opacity(0.28),
                            Color.black.opacity(0.08)
                        ],
                        center: .center,
                        startRadius: 8,
                        endRadius: compact ? 80 : 100
                    )
                )
                .overlay(
                    Circle()
                        .stroke(
                            LinearGradient(
                                colors: [
                                    Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.65 + heroPulse * 0.25),
                                    Color(red: 0.51, green: 0.78, blue: 0.52).opacity(0.45),
                                    Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.70)
                                ],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            ),
                            lineWidth: 2
                        )
                )
                .frame(width: compact ? 148 : 186, height: compact ? 148 : 186)

            // Supporting Jungle Cast
            animalToken("🐆", size: compact ? 38 : 44, ring: .orange, bob: sin(ambientPhase + 0.6) * 5)
                .offset(x: compact ? -104 : -118, y: compact ? -48 : -64)
            animalToken("🐺", size: compact ? 38 : 44, ring: Color(red: 0.56, green: 0.79, blue: 0.98), bob: sin(ambientPhase + 1.8) * 5)
                .offset(x: compact ? 104 : 118, y: compact ? -48 : -64)
            animalToken("🐱", size: compact ? 32 : 38, ring: Color(red: 0.65, green: 0.84, blue: 0.65), bob: cos(ambientPhase + 2.5) * 4)
                .offset(x: compact ? -118 : -132, y: compact ? 42 : 54)
            animalToken("🐶", size: compact ? 32 : 38, ring: Color(red: 1.0, green: 0.80, blue: 0.50), bob: cos(ambientPhase + 4.0) * 4)
                .offset(x: compact ? 118 : 132, y: compact ? 42 : 54)

            // Core Guardians & River Raider
            animalToken("🐘", size: compact ? 52 : 62, ring: .blue, bob: sin(ambientPhase + 1.1) * 6)
                .offset(x: compact ? -74 : -86, y: 4)
            animalToken("🐯", size: compact ? 52 : 62, ring: .red, bob: sin(ambientPhase + 3.2) * 6)
                .offset(x: compact ? 74 : 86, y: 4)
            Button(action: onLionClick) {
                VStack(spacing: 3) {
                    animalToken("🦁", size: compact ? 74 : 88, ring: Color(red: 1.0, green: 0.84, blue: 0.31), bob: sin(ambientPhase) * 7, showCrown: true)
                    Text("⚔️ \(playPrompt)")
                        .font(.system(size: 10, weight: .black))
                        .foregroundColor(Color(red: 0.17, green: 0.11, blue: 0.02))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Color(red: 1.0, green: 0.79, blue: 0.16))
                        .cornerRadius(10)
                        .shadow(color: .black.opacity(0.3), radius: 3, y: 1)
                }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(battleAccessibilityLabel)
            .offset(y: compact ? -4 : -6)
            animalToken("🐭", size: compact ? 34 : 40, ring: .cyan, bob: cos(ambientPhase * 1.4) * 5)
                .offset(y: compact ? 56 : 74)
        }
        .frame(maxWidth: .infinity)
    }

    private func animalToken(_ emoji: String, size: CGFloat, ring: Color, bob: Double, showCrown: Bool = false) -> some View {
        ZStack {
            Circle()
                .fill(
                    RadialGradient(
                        colors: [ring.opacity(0.42), Color(red: 0.05, green: 0.16, blue: 0.12).opacity(0.84)],
                        center: .center,
                        startRadius: 2,
                        endRadius: size * 0.5
                    )
                )
                .overlay(Circle().stroke(ring.opacity(0.9), lineWidth: 2.2))
                .frame(width: size, height: size)
                .shadow(color: ring.opacity(0.35), radius: 8, y: 3)

            Text(emoji)
                .font(.system(size: size * 0.54))

            if showCrown {
                Text("👑")
                    .font(.system(size: size * 0.28))
                    .offset(y: -size * 0.56)
            }
        }
        .offset(y: bob)
    }
}

struct JungleLevelSelectSheet: View {
    @ObservedObject var engine: JungleGameEngine
    @ObservedObject private var lang = JungleLanguageManager.shared
    let onSelectAndPlay: (Int) -> Void
    @Environment(\.dismiss) private var dismiss

    private let columns = [
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8)
    ]

    var body: some View {
        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 8) {
                    Text("\(lang.levelClearedCountText(engine.clearedLevelCount)) · \(lang.levelOrderSubtitle(JungleLevelSystem.playerBaseRating))")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundColor(Color(red: 0.33, green: 0.55, blue: 0.18))
                        .padding(.horizontal, 14)

                    LazyVGrid(columns: columns, spacing: 8) {
                        ForEach(JungleLevelSystem.minLevel...JungleLevelSystem.maxLevel, id: \.self) { lv in
                            levelCard(lv: lv)
                        }
                    }
                    .padding(.horizontal, 14)
                }
                .padding(.vertical, 10)
            }
            .background(Color(red: 0.96, green: 0.97, blue: 0.94))
            .navigationTitle(lang.levelSelectTitle)
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(lang.closeBtn) { dismiss() }
                }
            }
        }
    }

    @ViewBuilder
    private func levelCard(lv: Int) -> some View {
        let cfg = JungleLevelSystem.config(for: lv)
        let isUnlocked = lv <= engine.maxUnlockedLevel
        let isCleared = lv <= engine.clearedLevelCount
        let isCurrent = lv == engine.currentBattleLevel
        let tierColor = tierAccentColor(for: JungleLevelSystem.tier(for: lv))
        let gap = cfg.scoreGap
        let gapTextColor: Color = !isUnlocked ? .secondary : (gap < 0 ? Color(red: 0.18, green: 0.49, blue: 0.20) : (gap <= 600 ? Color.orange : Color.red))
        let gapBgColor: Color = !isUnlocked ? Color.gray.opacity(0.14) : (gap < 0 ? Color.green.opacity(0.12) : (gap <= 600 ? Color.orange.opacity(0.14) : Color.red.opacity(0.12)))
        let cardBg: Color = isCurrent ? Color.green.opacity(0.14) : (isUnlocked ? Color.white : Color.gray.opacity(0.12))
        let borderColor: Color = isCurrent ? Color(red: 0.18, green: 0.49, blue: 0.20) : Color.black.opacity(0.06)

        Button(action: {
            if isUnlocked {
                engine.selectBattleLevel(lv)
                onSelectAndPlay(lv)
            }
        }) {
            VStack(spacing: 3) {
                HStack {
                    Text("Lv.\(lv)")
                        .font(.system(size: 9.5, weight: .black, design: .rounded))
                        .foregroundColor(.white)
                        .padding(.horizontal, 5)
                        .padding(.vertical, 2)
                        .background(isUnlocked ? tierColor : Color.gray.opacity(0.5))
                        .cornerRadius(5)

                    Spacer()

                    if !isUnlocked {
                        Image(systemName: "lock.fill")
                            .font(.system(size: 10))
                            .foregroundColor(.gray)
                    } else if isCleared {
                        Text("✅").font(.system(size: 11))
                    }
                }

                Spacer(minLength: 1)

                Text(lang.levelTitle(lv))
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(isUnlocked ? .primary : .secondary)
                    .lineLimit(2)
                    .multilineTextAlignment(.center)
                    .minimumScaleFactor(0.75)

                Text(lang.levelPowerShortBadge(aiRating: cfg.aiRating, scoreGap: gap))
                    .font(.system(size: 8.5, weight: .bold))
                    .foregroundColor(gapTextColor)
                    .padding(.horizontal, 4)
                    .padding(.vertical, 1)
                    .background(gapBgColor)
                    .cornerRadius(4)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                Spacer(minLength: 1)

                Text(isCurrent ? lang.currentBadge : (!isUnlocked ? "🔒 Lv.\(lv - 1)" : " "))
                    .font(.system(size: 8.5, weight: .bold))
                    .foregroundColor(isCurrent ? Color(red: 0.18, green: 0.49, blue: 0.20) : .secondary)
                    .lineLimit(1)
            }
            .padding(7)
            .frame(height: 98)
            .background(cardBg)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(borderColor, lineWidth: isCurrent ? 2 : 1)
            )
            .cornerRadius(12)
        }
        .disabled(!isUnlocked)
        .buttonStyle(.plain)
    }
}
