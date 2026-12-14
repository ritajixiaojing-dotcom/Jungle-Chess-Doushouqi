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
    @State private var showCoinsSheet = false

    var body: some View {
        let selectedLevel = engine.currentBattleLevel
        let tier = JungleLevelSystem.tier(for: selectedLevel)
        let accent = tierAccentColor(for: tier)

        GeometryReader { geo in
            let isCompact = geo.size.height < 690
            let bottomMargin = max(CGFloat(isCompact ? 22 : 34), geo.size.height * 0.105)
            ZStack {
                TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
                    hubCanvasLayer(
                        timelineDate: timeline.date,
                        size: geo.size,
                        isCompact: isCompact,
                        selectedLevel: selectedLevel,
                        accent: accent
                    )
                }

                // 顶栏与底部学习模式按钮独立于 30fps TimelineView，避免按钮与语言选择器被高频重建导致失灵
                VStack(spacing: 0) {
                    topBarView(selectedLevel: selectedLevel, accent: accent)
                    Spacer()
                    learningModeButtonView(width: geo.size.width, isCompact: isCompact, bottomMargin: bottomMargin)
                }
                .padding(.horizontal, 14)
                .padding(.top, 8)
            }
        }
        .sheet(isPresented: $showLevelGrid) {
            JungleLevelSelectSheet(engine: engine) { lv in
                showLevelGrid = false
                engine.enterBattleMode(level: lv, vsAI: true)
            }
            .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        }
        .sheet(isPresented: $showCoinsSheet) {
            JungleCoinsSheet(engine: engine)
                .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        }
    }

    @ViewBuilder
    private func hubCanvasLayer(
        timelineDate: Date,
        size: CGSize,
        isCompact: Bool,
        selectedLevel: Int,
        accent: Color
    ) -> some View {
        let t = timelineDate.timeIntervalSinceReferenceDate
        let ambientPhase = (t * 0.8).truncatingRemainder(dividingBy: 2.0 * Double.pi)
        let heroPulse = 0.5 + 0.5 * sin(t * 2.2)
        let stageWidth = max(CGFloat(240), size.width - 12)
        let stageHeight = min(size.height * 0.66, max(CGFloat(isCompact ? 310 : 410), size.width * 1.10))

        ZStack {
            JungleWorldBackdropCanvas(ambientPhase: ambientPhase, heroPulse: heroPulse)
                .ignoresSafeArea()

            // 中央动物舞台：占屏幕约 2/3 并居中屏幕
            VStack(spacing: isCompact ? 4 : 8) {
                VStack(spacing: isCompact ? 3 : 5) {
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
                        .font(.system(size: isCompact ? 22 : 26, weight: .black, design: .rounded))
                        .foregroundColor(.white)
                        .shadow(color: Color.black.opacity(0.75), radius: 8, y: 4)
                        .lineLimit(1)
                        .minimumScaleFactor(0.72)
                }

                JungleLivingAnimalsStageView(
                    ambientPhase: ambientPhase,
                    heroPulse: heroPulse,
                    stageWidth: stageWidth,
                    stageHeight: stageHeight * 0.85,
                    selectedLevel: selectedLevel,
                    playPrompt: "\(lang.playNowBtn) · Lv.\(selectedLevel)",
                    battleAccessibilityLabel: lang.battleModeTitle,
                    onLionClick: { engine.enterBattleMode(level: selectedLevel, vsAI: true) }
                )
                .frame(width: stageWidth, height: stageHeight * 0.85)
            }
            .frame(width: size.width, height: max(stageHeight, size.height * 0.66))
            .position(x: size.width / 2, y: size.height * 0.445)
        }
    }

    @ViewBuilder
    private func topBarView(selectedLevel: Int, accent: Color) -> some View {
        HStack(alignment: .top, spacing: 6) {
            Button(action: { showLevelGrid = true }) {
                HStack(spacing: 7) {
                    Text("👑")
                        .font(.system(size: 15))
                        .frame(width: 30, height: 30)
                        .background(
                            LinearGradient(
                                colors: [accent, Color(red: 1.0, green: 0.84, blue: 0.31)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .cornerRadius(9)

                    VStack(alignment: .leading, spacing: 2) {
                        HStack(spacing: 3) {
                            Text("Lv.\(selectedLevel)/38")
                                .font(.system(size: 11, weight: .black, design: .rounded))
                                .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51))
                                .fixedSize()
                            Text("· \(lang.levelTitle(selectedLevel))")
                                .font(.system(size: 10.5, weight: .bold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                                .minimumScaleFactor(0.65)
                        }

                        HStack(spacing: 4) {
                            ZStack(alignment: .leading) {
                                Capsule().fill(Color.white.opacity(0.2))
                                Capsule()
                                    .fill(Color(red: 1.0, green: 0.84, blue: 0.31))
                                    .frame(width: max(CGFloat(4), 44 * CGFloat(engine.clearedLevelCount) / 38.0))
                            }
                            .frame(width: 44, height: 4)

                            HStack(spacing: 3) {
                                Text("\(engine.clearedLevelCount)/38 ·")
                                    .font(.system(size: 8.5, weight: .bold))
                                    .foregroundColor(Color(red: 0.65, green: 0.84, blue: 0.65))
                                JungleGoldCoinIcon(size: 10.5)
                                Text("\(engine.totalCoins)")
                                    .font(.system(size: 8.5, weight: .black, design: .rounded))
                                    .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.45))
                            }
                            .lineLimit(1)
                            .fixedSize()
                        }
                    }
                }
                .padding(.horizontal, 8)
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

            HStack(spacing: 4) {
                Button(action: { showCoinsSheet = true }) {
                    Text("💡 \(lang.hintBulbFraction(engine.freeHintBulbsRemaining))")
                        .font(.system(size: 10.5, weight: .black, design: .rounded))
                        .foregroundColor(engine.freeHintBulbsRemaining > 0 ? Color(red: 1.0, green: 0.88, blue: 0.51) : Color.gray)
                        .lineLimit(1)
                        .fixedSize()
                        .padding(.horizontal, 7)
                        .frame(height: 30)
                        .background(Color(red: 0.11, green: 0.14, blue: 0.09).opacity(0.84))
                        .overlay(
                            RoundedRectangle(cornerRadius: 13)
                                .stroke(engine.freeHintBulbsRemaining > 0 ? Color(red: 1.0, green: 0.79, blue: 0.16).opacity(0.8) : Color.gray.opacity(0.45), lineWidth: 1)
                        )
                        .cornerRadius(13)
                }
                .buttonStyle(.plain)

                Button(action: { engine.toggleSoundMute() }) {
                    Image(systemName: engine.isSoundMuted ? "speaker.slash.fill" : "speaker.wave.2.fill")
                        .font(.system(size: 11.5, weight: .semibold))
                        .foregroundColor(engine.isSoundMuted ? .gray : Color(red: 0.65, green: 0.84, blue: 0.65))
                        .frame(width: 30, height: 30)
                        .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.84))
                        .overlay(Circle().stroke(Color.white.opacity(0.22), lineWidth: 1))
                        .clipShape(Circle())
                }

                Menu {
                    Button(action: { lang.setFollowSystem() }) {
                        if lang.isFollowingSystem {
                            Label(lang.systemDefaultText, systemImage: "checkmark")
                        } else {
                            Text(lang.systemDefaultText)
                        }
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
                        Text(lang.currentLanguage.flag)
                            .font(.system(size: 13))
                            .fixedSize()
                        Image(systemName: "globe").font(.system(size: 11))
                        Image(systemName: "chevron.down").font(.system(size: 8, weight: .bold))
                            .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51))
                    }
                    .fixedSize()
                    .foregroundColor(.white)
                    .padding(.horizontal, 7)
                    .frame(height: 32)
                    .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.84))
                    .overlay(RoundedRectangle(cornerRadius: 15).stroke(Color.white.opacity(0.28), lineWidth: 1))
                    .cornerRadius(15)
                    .contentShape(RoundedRectangle(cornerRadius: 15))
                }
                .menuStyle(.borderlessButton)
                .accessibilityLabel(lang.languagePickerTitle)

                Button(action: onShowRules) {
                    Image(systemName: "questionmark")
                        .font(.system(size: 11.5, weight: .bold))
                        .foregroundColor(.white)
                        .frame(width: 30, height: 30)
                        .background(Color(red: 0.29, green: 0.08, blue: 0.55).opacity(0.85))
                        .overlay(Circle().stroke(Color.purple.opacity(0.6), lineWidth: 1))
                        .clipShape(Circle())
                }
            }
            .fixedSize()
        }
    }

    @ViewBuilder
    private func learningModeButtonView(width: CGFloat, isCompact: Bool, bottomMargin: CGFloat) -> some View {
        Button(action: { engine.enterLearningMode() }) {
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
            .clipShape(RoundedRectangle(cornerRadius: 17))
            .shadow(color: Color(red: 0.02, green: 0.08, blue: 0.05).opacity(0.65), radius: 8, y: 4)
        }
        .buttonStyle(.plain)
        .frame(maxWidth: min(width * 0.78, 320))
        .padding(.bottom, bottomMargin)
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
    let stageWidth: CGFloat
    let stageHeight: CGFloat
    let selectedLevel: Int
    let playPrompt: String
    let battleAccessibilityLabel: String
    let onLionClick: () -> Void

    var body: some View {
        let unit = min(stageWidth * 0.96, stageHeight * 0.96)
        let ringSize = unit * 0.64
        let lionSize = unit * 0.28
        let titanSize = unit * 0.205
        let hunterSize = unit * 0.145
        let guardSize = unit * 0.13
        let ratSize = unit * 0.14

        ZStack {
            // Outer Sacred Jungle Aura Ring (fills ~2/3 of the screen stage)
            Circle()
                .stroke(
                    Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.18 + heroPulse * 0.12),
                    style: StrokeStyle(lineWidth: 1.5, dash: [6, 6])
                )
                .frame(width: unit * 0.92, height: unit * 0.92)
                .rotationEffect(.radians(ambientPhase * 0.15))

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
                        endRadius: ringSize * 0.56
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
                            lineWidth: 2.2
                        )
                )
                .frame(width: ringSize, height: ringSize)

            // Supporting Jungle Cast
            animalToken("🐆", size: hunterSize, ring: .orange, bob: sin(ambientPhase + 0.6) * 6.5)
                .offset(x: -unit * 0.33, y: -unit * 0.26)
            animalToken("🐺", size: hunterSize, ring: Color(red: 0.56, green: 0.79, blue: 0.98), bob: sin(ambientPhase + 1.8) * 6.5)
                .offset(x: unit * 0.33, y: -unit * 0.26)
            animalToken("🐱", size: guardSize, ring: Color(red: 0.65, green: 0.84, blue: 0.65), bob: cos(ambientPhase + 2.5) * 5.5)
                .offset(x: -unit * 0.36, y: unit * 0.22)
            animalToken("🐶", size: guardSize, ring: Color(red: 1.0, green: 0.80, blue: 0.50), bob: cos(ambientPhase + 4.0) * 5.5)
                .offset(x: unit * 0.36, y: unit * 0.22)

            // Core Guardians & River Raider
            animalToken("🐘", size: titanSize, ring: .blue, bob: sin(ambientPhase + 1.1) * 7.5)
                .offset(x: -unit * 0.28, y: unit * 0.01)
            animalToken("🐯", size: titanSize, ring: .red, bob: sin(ambientPhase + 3.2) * 7.5)
                .offset(x: unit * 0.28, y: unit * 0.01)
            Button(action: onLionClick) {
                VStack(spacing: 4) {
                    animalToken("🦁", size: lionSize, ring: Color(red: 1.0, green: 0.84, blue: 0.31), bob: sin(ambientPhase) * 8.5, showCrown: true)
                    Text("⚔️ \(playPrompt)")
                        .font(.system(size: max(CGFloat(10), unit * 0.032), weight: .black))
                        .foregroundColor(Color(red: 0.17, green: 0.11, blue: 0.02))
                        .padding(.horizontal, 10)
                        .padding(.vertical, 4)
                        .background(Color(red: 1.0, green: 0.79, blue: 0.16))
                        .cornerRadius(11)
                        .shadow(color: .black.opacity(0.32), radius: 4, y: 2)
                }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(battleAccessibilityLabel)
            .offset(y: -unit * 0.02)
            animalToken("🐭", size: ratSize, ring: .cyan, bob: cos(ambientPhase * 1.4) * 6.0)
                .offset(y: unit * 0.295)
        }
        .frame(width: stageWidth, height: stageHeight)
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
    var closeButtonTitle: String? = nil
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
                    HStack(spacing: 6) {
                        Text("\(lang.levelClearedCountText(engine.clearedLevelCount)) · \(lang.levelOrderSubtitle(JungleLevelSystem.playerBaseRating))")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundColor(Color(red: 0.33, green: 0.55, blue: 0.18))
                        Spacer()
                        HStack(spacing: 4) {
                            JungleGoldCoinIcon(size: 12)
                            Text(lang.totalCoinsBadge(engine.totalCoins))
                                .font(.system(size: 10.5, weight: .black))
                                .foregroundColor(Color(red: 0.72, green: 0.43, blue: 0.0))
                        }
                        .padding(.horizontal, 7)
                        .padding(.vertical, 2)
                        .background(Color(red: 1.0, green: 0.96, blue: 0.82))
                        .cornerRadius(6)
                    }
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
                    Button(closeButtonTitle ?? lang.closeBtn) { dismiss() }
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

struct JungleGoldCoinIcon: View {
    var size: CGFloat = 14

    var body: some View {
        ZStack {
            Circle()
                .fill(
                    RadialGradient(
                        colors: [
                            Color(red: 1.0, green: 0.96, blue: 0.60),
                            Color(red: 1.0, green: 0.80, blue: 0.16),
                            Color(red: 0.84, green: 0.52, blue: 0.02)
                        ],
                        center: .topLeading,
                        startRadius: 1,
                        endRadius: size
                    )
                )
            Circle()
                .stroke(Color(red: 0.65, green: 0.36, blue: 0.0), lineWidth: max(0.8, size * 0.08))
            Circle()
                .stroke(Color(red: 1.0, green: 0.95, blue: 0.70).opacity(0.8), lineWidth: max(0.5, size * 0.05))
                .padding(size * 0.16)
            Text("¥")
                .font(.system(size: size * 0.56, weight: .black, design: .rounded))
                .foregroundColor(Color(red: 0.58, green: 0.30, blue: 0.0))
        }
        .frame(width: size, height: size)
        .shadow(color: Color.black.opacity(0.22), radius: 1, y: 0.5)
    }
}

struct JungleCoinsSheet: View {
    @ObservedObject var engine: JungleGameEngine
    @ObservedObject private var lang = JungleLanguageManager.shared
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let wealthTier = JungleLevelSystem.wealthTierIndex(for: engine.lifetimeCoins)
        NavigationView {
            ScrollView {
                VStack(spacing: 12) {
                    // 1. 财富总览与称号、连胜徽章
                    VStack(spacing: 10) {
                        HStack(spacing: 10) {
                            JungleGoldCoinIcon(size: 46)
                            VStack(alignment: .leading, spacing: 4) {
                                Text(lang.wealthTitle(wealthTier))
                                    .font(.system(size: 13, weight: .black))
                                    .foregroundColor(Color(red: 0.72, green: 0.43, blue: 0.0))
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(Color(red: 1.0, green: 0.96, blue: 0.82))
                                    .cornerRadius(8)

                                Text(lang.streakBadgeText(engine.battleWinStreak))
                                    .font(.system(size: 11, weight: .bold))
                                    .foregroundColor(engine.battleWinStreak >= 2 ? Color(red: 0.85, green: 0.28, blue: 0.0) : .secondary)
                                    .lineLimit(2)
                            }
                            Spacer()
                        }

                        Divider()

                        coinMetricRow(useCoinIcon: true, icon: "", title: lang.totalCoinsLabel, value: "\(engine.totalCoins)", highlight: true)
                        coinMetricRow(useCoinIcon: false, icon: "⚔️", title: lang.roundCoinsLabel, value: "+\(engine.battleRoundCoins)", highlight: false)
                        coinMetricRow(useCoinIcon: false, icon: "🏆", title: lang.battleWinsLabel, value: "\(engine.battleWins)", highlight: false)
                    }
                    .padding(14)
                    .background(Color.white)
                    .cornerRadius(16)
                    .shadow(color: .black.opacity(0.05), radius: 6, y: 2)

                    // 2. 金币兑换道具（灯泡 + 补满神技）
                    VStack(alignment: .leading, spacing: 8) {
                        Text(lang.redeemSectionTitle)
                            .font(.system(size: 13.5, weight: .black))
                            .foregroundColor(Color(red: 0.12, green: 0.30, blue: 0.17))

                        // 兑换灯泡
                        let bulbCost = JungleLevelSystem.bulbRedeemCost
                        let canBuyBulb = engine.totalCoins >= bulbCost && engine.freeHintBulbsRemaining < JungleLevelSystem.maxHintBulbsCap
                        HStack(spacing: 8) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("\(lang.redeemBulbTitle) · 💡\(lang.hintBulbFraction(engine.freeHintBulbsRemaining))")
                                    .font(.system(size: 13, weight: .bold))
                                    .foregroundColor(Color(red: 0.12, green: 0.25, blue: 0.16))
                                Text(lang.redeemBulbDesc(bulbCost))
                                    .font(.system(size: 10.5))
                                    .foregroundColor(.secondary)
                            }
                            Spacer()
                            Button(action: { engine.redeemHintBulbWithCoins() }) {
                                HStack(spacing: 4) {
                                    JungleGoldCoinIcon(size: 12)
                                    Text(lang.redeemActionText(bulbCost))
                                        .font(.system(size: 11.5, weight: .black))
                                }
                                .foregroundColor(canBuyBulb ? .white : .secondary)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(canBuyBulb ? Color.orange : Color.gray.opacity(0.22))
                                .cornerRadius(9)
                            }
                            .disabled(!canBuyBulb)
                            .buttonStyle(.plain)
                        }
                        .padding(10)
                        .background(Color(red: 0.97, green: 0.98, blue: 0.95))
                        .cornerRadius(10)

                        // 三大对战神技（各 15 金币单独兑换）
                        let skillCost = JungleLevelSystem.singleSkillRedeemCost
                        let skillItems: [(title: String, desc: String, stock: Int, accent: Color, action: () -> Void)] = [
                            (lang.redeemShieldTitle, lang.redeemShieldDesc(skillCost), engine.battleShieldSkillStock, Color.indigo, { engine.redeemShieldSkillWithCoins() }),
                            (lang.redeemFrenzyTitle, lang.redeemFrenzyDesc(skillCost), engine.battleFrenzySkillStock, Color.purple, { engine.redeemFrenzySkillWithCoins() }),
                            (lang.redeemFreezeTitle, lang.redeemFreezeDesc(skillCost), engine.battleFreezeSkillStock, Color.cyan, { engine.redeemFreezeSkillWithCoins() })
                        ]
                        ForEach(Array(skillItems.enumerated()), id: \.offset) { _, item in
                            let canBuySkill = engine.totalCoins >= skillCost && item.stock < JungleLevelSystem.maxSkillStockCap
                            HStack(spacing: 8) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("\(item.title) · \(lang.skillOwnedBadge(item.stock))")
                                        .font(.system(size: 13, weight: .bold))
                                        .foregroundColor(Color(red: 0.12, green: 0.25, blue: 0.16))
                                    Text(item.desc)
                                        .font(.system(size: 10.5))
                                        .foregroundColor(.secondary)
                                }
                                Spacer()
                                Button(action: item.action) {
                                    HStack(spacing: 4) {
                                        JungleGoldCoinIcon(size: 12)
                                        Text(lang.redeemActionText(skillCost))
                                            .font(.system(size: 11.5, weight: .black))
                                    }
                                    .foregroundColor(canBuySkill ? .white : .secondary)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 6)
                                    .background(canBuySkill ? item.accent : Color.gray.opacity(0.22))
                                    .cornerRadius(9)
                                }
                                .disabled(!canBuySkill)
                                .buttonStyle(.plain)
                            }
                            .padding(10)
                            .background(Color(red: 0.97, green: 0.98, blue: 0.95))
                            .cornerRadius(10)
                        }
                    }
                    .padding(14)
                    .background(Color.white)
                    .cornerRadius(16)
                    .shadow(color: .black.opacity(0.05), radius: 6, y: 2)

                    // 3. 金币解锁棋盘主题皮肤
                    VStack(alignment: .leading, spacing: 8) {
                        Text(lang.themesSectionTitle)
                            .font(.system(size: 13.5, weight: .black))
                            .foregroundColor(Color(red: 0.12, green: 0.30, blue: 0.17))

                        ForEach(JungleBoardTheme.allCases) { theme in
                            let palette = JungleBoardPalette.forTheme(theme)
                            let isUnlocked = engine.unlockedBoardThemes.contains(theme)
                            let isActive = engine.activeBoardTheme == theme
                            let canUnlock = engine.totalCoins >= theme.unlockCost

                            HStack(spacing: 10) {
                                ZStack {
                                    Circle()
                                        .fill(palette.landColor)
                                        .frame(width: 28, height: 28)
                                    Circle()
                                        .fill(palette.pondColors.first ?? palette.landColor)
                                        .frame(width: 14, height: 14)
                                }
                                .overlay(Circle().stroke(palette.borderColor, lineWidth: 1.5))

                                Text(lang.boardThemeName(theme.rawValue))
                                    .font(.system(size: 13, weight: .bold))
                                    .foregroundColor(Color(red: 0.12, green: 0.25, blue: 0.16))

                                Spacer()

                                Button(action: { engine.selectOrUnlockBoardTheme(theme) }) {
                                    HStack(spacing: 4) {
                                        if isActive {
                                            Text("✓ \(lang.themeInUseBadge)")
                                                .font(.system(size: 11, weight: .black))
                                        } else if isUnlocked {
                                            Text(lang.themeUseBtn)
                                                .font(.system(size: 11, weight: .bold))
                                        } else {
                                            Text("🔒")
                                                .font(.system(size: 10))
                                            JungleGoldCoinIcon(size: 11.5)
                                            Text(lang.unlockThemeActionText(theme.unlockCost))
                                                .font(.system(size: 11, weight: .black))
                                        }
                                    }
                                    .foregroundColor(isActive ? Color(red: 0.11, green: 0.45, blue: 0.20) : (isUnlocked || canUnlock ? .white : .secondary))
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 6)
                                    .background(
                                        isActive
                                        ? Color(red: 0.85, green: 0.96, blue: 0.87)
                                        : (isUnlocked ? Color(red: 0.18, green: 0.49, blue: 0.20)
                                           : (canUnlock ? Color(red: 0.82, green: 0.49, blue: 0.0) : Color.gray.opacity(0.22)))
                                    )
                                    .cornerRadius(9)
                                }
                                .disabled(!isUnlocked && !canUnlock)
                                .buttonStyle(.plain)
                            }
                            .padding(9)
                            .background(Color(red: 0.97, green: 0.98, blue: 0.95))
                            .cornerRadius(10)
                        }
                    }
                    .padding(14)
                    .background(Color.white)
                    .cornerRadius(16)
                    .shadow(color: .black.opacity(0.05), radius: 6, y: 2)

                    Text(lang.coinsRuleDesc)
                        .font(.system(size: 11.5, weight: .medium))
                        .foregroundColor(Color(red: 0.15, green: 0.38, blue: 0.22))
                        .multilineTextAlignment(.center)
                        .padding(12)
                        .frame(maxWidth: .infinity)
                        .background(Color(red: 0.90, green: 0.96, blue: 0.91))
                        .cornerRadius(12)
                }
                .padding(16)
            }
            .background(Color(red: 0.96, green: 0.97, blue: 0.94).ignoresSafeArea())
            .navigationTitle(lang.coinsDialogTitle)
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(lang.backToGameCloseBtn) { dismiss() }
                }
            }
        }
    }

    @ViewBuilder
    private func coinMetricRow(useCoinIcon: Bool, icon: String, title: String, value: String, highlight: Bool) -> some View {
        HStack(spacing: 6) {
            if useCoinIcon {
                JungleGoldCoinIcon(size: 17)
            } else {
                Text(icon)
                    .font(.system(size: 14))
            }
            Text(title)
                .font(.system(size: 13.5, weight: .bold))
                .foregroundColor(Color(red: 0.12, green: 0.25, blue: 0.16))
            Spacer()
            Text(value)
                .font(.system(size: highlight ? 19 : 15, weight: .black, design: .rounded))
                .foregroundColor(highlight ? Color(red: 0.80, green: 0.45, blue: 0.0) : Color(red: 0.18, green: 0.49, blue: 0.20))
        }
        .padding(.vertical, 2)
    }
}

struct JungleLanguagePickerSheet: View {
    @ObservedObject private var lang = JungleLanguageManager.shared
    @Environment(\.dismiss) private var dismiss
    var onLanguageChanged: (() -> Void)? = nil

    var body: some View {
        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Button(action: {
                        lang.setFollowSystem()
                        onLanguageChanged?()
                        dismiss()
                    }) {
                        HStack(spacing: 10) {
                            Text(lang.systemDefaultText)
                                .font(.system(size: 15, weight: .bold))
                                .foregroundColor(Color(red: 0.08, green: 0.24, blue: 0.14))
                            Spacer()
                            if lang.isFollowingSystem {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundColor(Color(red: 0.14, green: 0.55, blue: 0.26))
                            }
                        }
                        .padding(13)
                        .background(
                            RoundedRectangle(cornerRadius: 12)
                                .fill(lang.isFollowingSystem ? Color(red: 0.87, green: 0.96, blue: 0.89) : Color.white)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 12)
                                .stroke(lang.isFollowingSystem ? Color(red: 0.18, green: 0.60, blue: 0.30) : Color.black.opacity(0.08), lineWidth: 1.2)
                        )
                    }
                    .buttonStyle(.plain)

                    ForEach(JungleLanguageRegion.allCases) { region in
                        VStack(alignment: .leading, spacing: 6) {
                            Text("\(lang.regionTitle(region)) (\(region.languages.count))")
                                .font(.system(size: 13, weight: .black))
                                .foregroundColor(Color(red: 0.14, green: 0.38, blue: 0.22))
                                .padding(.horizontal, 4)

                            VStack(spacing: 6) {
                                ForEach(region.languages) { item in
                                    let isSelected = !lang.isFollowingSystem && lang.currentLanguage == item
                                    Button(action: {
                                        lang.setLanguage(item)
                                        onLanguageChanged?()
                                        dismiss()
                                    }) {
                                        HStack(spacing: 10) {
                                            Text(item.displayName)
                                                .font(.system(size: 14.5, weight: .semibold))
                                                .foregroundColor(Color(red: 0.10, green: 0.18, blue: 0.14))
                                            Spacer()
                                            if item.isRTL {
                                                Text("RTL")
                                                    .font(.system(size: 10, weight: .bold))
                                                    .foregroundColor(Color(red: 0.60, green: 0.38, blue: 0.0))
                                                    .padding(.horizontal, 6)
                                                    .padding(.vertical, 2)
                                                    .background(Color.orange.opacity(0.16))
                                                    .cornerRadius(6)
                                            }
                                            if isSelected {
                                                Image(systemName: "checkmark.circle.fill")
                                                    .foregroundColor(Color(red: 0.14, green: 0.55, blue: 0.26))
                                            }
                                        }
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 10)
                                        .background(
                                            RoundedRectangle(cornerRadius: 10)
                                                .fill(isSelected ? Color(red: 0.87, green: 0.96, blue: 0.89) : Color.white)
                                        )
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 10)
                                                .stroke(isSelected ? Color(red: 0.18, green: 0.60, blue: 0.30) : Color.black.opacity(0.06), lineWidth: 1)
                                        )
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                }
                .padding(16)
            }
            .background(Color(red: 0.95, green: 0.97, blue: 0.94))
            .navigationTitle(lang.languagePickerTitle)
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(lang.closeBtn) { dismiss() }
                        .font(.system(size: 14, weight: .bold))
                }
            }
        }
    }
}
