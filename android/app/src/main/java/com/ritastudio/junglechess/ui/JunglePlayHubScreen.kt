package com.ritastudio.junglechess.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ritastudio.junglechess.engine.BattleTier
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.engine.JungleLevelSystem
import com.ritastudio.junglechess.localization.JungleLanguage
import com.ritastudio.junglechess.localization.JungleLanguageManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun tierBadgeColor(tier: BattleTier): Color = when (tier) {
    BattleTier.BRONZE -> Color(0xFFA1887F)
    BattleTier.SILVER -> Color(0xFF90A4AE)
    BattleTier.GOLD -> Color(0xFFFFB300)
    BattleTier.EMERALD -> Color(0xFF26A69A)
    BattleTier.DIAMOND -> Color(0xFF42A5F5)
    BattleTier.KING -> Color(0xFFAB47BC)
}

private data class FireflySeed(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speedMul: Float,
    val phase: Float,
    val color: Color
)

private val JUNGLE_FIREFLIES = listOf(
    FireflySeed(0.12f, 0.28f, 3.2f, 1.0f, 0.2f, Color(0xFFFFE082)),
    FireflySeed(0.24f, 0.44f, 2.4f, 1.3f, 1.1f, Color(0xFFA5D6A7)),
    FireflySeed(0.38f, 0.22f, 3.6f, 0.8f, 2.3f, Color(0xFFFFD54F)),
    FireflySeed(0.55f, 0.34f, 2.6f, 1.2f, 0.7f, Color(0xFFFFECB3)),
    FireflySeed(0.71f, 0.25f, 3.0f, 0.9f, 3.0f, Color(0xFF80CBC4)),
    FireflySeed(0.84f, 0.40f, 3.4f, 1.4f, 1.8f, Color(0xFFFFD54F)),
    FireflySeed(0.18f, 0.62f, 2.2f, 1.1f, 4.1f, Color(0xFFB9F6CA)),
    FireflySeed(0.45f, 0.56f, 2.8f, 0.7f, 2.9f, Color(0xFFFFE082)),
    FireflySeed(0.67f, 0.58f, 2.5f, 1.2f, 5.2f, Color(0xFF80DEEA)),
    FireflySeed(0.88f, 0.64f, 3.0f, 1.0f, 3.7f, Color(0xFFFFD54F)),
    FireflySeed(0.31f, 0.72f, 2.0f, 1.5f, 0.4f, Color(0xFFE6EE9C)),
    FireflySeed(0.76f, 0.75f, 2.4f, 0.9f, 2.1f, Color(0xFFFFF59D))
)

/**
 * 宏大灵动的动物世界单一主界面（AAA 级游戏大厅）：
 * - 左上角常驻「现有等级」段位徽章与进度
 * - 右上角语言选择、音效与规则入口
 * - 中央全屏动态丛林秘境画布与灵动百兽舞台（狮王、巨象、猛虎、猎豹、孤狼、猎犬、灵猫、河流灵鼠）
 * - 底部一体式游戏操作坞：直接进入「对战模式 (38关 · 禁悔棋 · 8免费灯泡)」与「学习模式 (保留完整辅助)」
 */
@Composable
fun JunglePlayHubScreen(
    engine: JungleGameEngine,
    onShowRules: () -> Unit,
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showLevelGrid by remember { mutableStateOf(false) }

    val selectedLevel = engine.currentBattleLevel
    val tier = JungleLevelSystem.tierFor(selectedLevel)
    val accent = tierBadgeColor(tier)

    val infiniteTransition = rememberInfiniteTransition(label = "jungleWorldAmbient")
    val ambientPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientPhase"
    )
    val heroPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heroPulse"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 680.dp

        // 1. 底层：宏大灵动的丛林世界全景动态画布（阳光穿透林海、远山古庙、流动溪水、漫天萤火）
        JungleWorldScenicCanvas(
            ambientPhase = ambientPhase,
            heroPulse = heroPulse,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 前景：同屏无滚动 UI（左上角现有等级 + 右上角语言/音效/规则 + 中央百兽世界舞台 + 底部游戏模式操作坞）
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── TOP BAR: 左上角现有等级徽章 & 右上角语言/灯泡/音效/规则 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // 左上角：现有段位等级战牌（可点开全部 38 关地图）
                Surface(
                    onClick = { showLevelGrid = true },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC0B261C),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics { contentDescription = lang.levelSelectTitle }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent, Color(0xFFFFD54F))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "👑", fontSize = 17.sp)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Lv.$selectedLevel / 38",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFFE082),
                                    maxLines = 1
                                )
                                Text(
                                    text = "· ${lang.levelTitle(selectedLevel)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { (engine.clearedLevelCount / 38f).coerceIn(0.03f, 1f) },
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = Color(0xFFFFD54F),
                                    trackColor = Color.White.copy(alpha = 0.2f)
                                )
                                Text(
                                    text = "${engine.clearedLevelCount}/38",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA5D6A7),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 右上角：免费灯泡数量 + 静音 + 语言选择 + 规则
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC1B2418),
                        border = BorderStroke(
                            1.dp,
                            if (engine.freeHintBulbsRemaining > 0) Color(0xFFFFCA28).copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "💡 ${engine.freeHintBulbsRemaining}/8",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (engine.freeHintBulbsRemaining > 0) Color(0xFFFFE082) else Color(0xFFB0BEC5)
                            )
                        }
                    }

                    Surface(
                        onClick = { engine.toggleSoundMute() },
                        shape = CircleShape,
                        color = Color(0xCC0B261C),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (engine.isSoundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = lang.soundToggleAccessibility,
                                tint = if (engine.isSoundMuted) Color(0xFF90A4AE) else Color(0xFFA5D6A7),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 语言选择悬浮下拉胶囊
                    Box {
                        Surface(
                            onClick = { showLanguageMenu = true },
                            shape = RoundedCornerShape(17.dp),
                            color = Color(0xCC0B261C),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = lang.currentLanguage.flag, fontSize = 14.sp)
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = "Language",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(lang.systemDefaultText)
                                        if (lang.isFollowingSystem) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50))
                                        }
                                    }
                                },
                                onClick = {
                                    lang.setFollowSystem()
                                    showLanguageMenu = false
                                }
                            )
                            HorizontalDivider()
                            JungleLanguage.entries.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(item.displayName)
                                            if (!lang.isFollowingSystem && lang.currentLanguage == item) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50))
                                            }
                                        }
                                    },
                                    onClick = {
                                        lang.setLanguage(item)
                                        showLanguageMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onShowRules,
                        shape = CircleShape,
                        color = Color(0xCC4A148C),
                        border = BorderStroke(1.dp, Color(0xFFCE93D8).copy(alpha = 0.6f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Rules",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // ── CENTER STAGE: 宏大动物世界标题 + 灵动百兽神殿舞台 ──
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 游戏徽章标语
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0x99071A13),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = lang.playHubSubtitle,
                        fontSize = if (isCompactHeight) 10.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFECB3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 8.dp))

                // 主标题（游戏工作室质感金色投影大标题）
                Text(
                    text = lang.appTitle,
                    fontSize = if (isCompactHeight) 24.sp else 28.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color(0xCC04140D),
                            offset = Offset(0f, 4f),
                            blurRadius = 12f
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 14.dp))

                // 灵动动物世界舞台：八兽齐聚丛林祭坛；点击中央狮王 🦁 直接进入人机对决
                JungleLivingAnimalsStage(
                    ambientPhase = ambientPhase,
                    heroPulse = heroPulse,
                    compact = isCompactHeight,
                    selectedLevel = selectedLevel,
                    playPrompt = "${lang.playNowBtn} · Lv.$selectedLevel",
                    battleAccessibilityLabel = lang.battleModeTitle,
                    onLionClick = { engine.enterBattleMode(level = selectedLevel, vsAI = true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isCompactHeight) 185.dp else 235.dp, max = 310.dp)
                )
            }

            // ── BOTTOM ACTION DOCK: 正下方仅保留「学习模式」按钮（选用首页背景同色系墨绿色） ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isCompactHeight) 4.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .shadow(10.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF071D15)) // 3D 墨绿立体底边
                        .padding(bottom = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF1A523B),
                                        Color(0xFF0E392C) // 取自首页背景的沉稳墨绿色
                                    )
                                )
                            )
                            .border(
                                width = 1.2.dp,
                                color = Color(0xFF66BB6A).copy(alpha = 0.55f),
                                shape = RoundedCornerShape(17.dp)
                            )
                            .clickable { engine.enterLearningMode() }
                            .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 11.dp else 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = lang.learningModeTitle,
                            fontSize = if (isCompactHeight) 15.sp else 16.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFE8F5E9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lang.learningModeDesc,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFA5D6A7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showLevelGrid) {
        JungleLevelSelectDialog(
            engine = engine,
            lang = lang,
            onSelectAndPlay = { lv ->
                showLevelGrid = false
                engine.enterBattleMode(level = lv, vsAI = true)
            },
            onDismiss = { showLevelGrid = false }
        )
    }
}

@Composable
private fun JungleWorldScenicCanvas(
    ambientPhase: Float,
    heroPulse: Float,
    modifier: Modifier = Modifier
) {
    val farMountainPath = remember { Path() }
    val midRidgePath = remember { Path() }
    val foregroundJunglePath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. 深邃奇幻雨林天幕渐变
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF071D17),
                    0.28f to Color(0xFF0E392C),
                    0.56f to Color(0xFF1A5A3A),
                    0.82f to Color(0xFF0F3524),
                    1.0f to Color(0xFF071A12)
                )
            )
        )

        // 2. 圣光日晕 + 穿透树冠的丁达尔金光柱
        val sunCenter = Offset(w * 0.5f, h * 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x66FFE082).copy(alpha = 0.28f + heroPulse * 0.14f),
                    Color(0x2281C784),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = sunCenter
        )

        val beamShift = sin(ambientPhase) * w * 0.03f
        for (beamIdx in 0..2) {
            val offsetX = (beamIdx - 1) * w * 0.22f + beamShift * (beamIdx + 1) * 0.4f
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color(0x33FFE082), Color(0x11A5D6A7), Color.Transparent)
                ),
                start = Offset(w * 0.48f + offsetX * 0.3f, 0f),
                end = Offset(w * 0.5f + offsetX * 1.4f, h * 0.72f),
                strokeWidth = w * (0.14f + beamIdx * 0.03f)
            )
        }

        // 3. 远景幽绿重峦山脉
        farMountainPath.reset()
        farMountainPath.moveTo(0f, h * 0.62f)
        farMountainPath.lineTo(w * 0.18f, h * 0.44f)
        farMountainPath.lineTo(w * 0.38f, h * 0.53f)
        farMountainPath.lineTo(w * 0.55f, h * 0.40f)
        farMountainPath.lineTo(w * 0.76f, h * 0.51f)
        farMountainPath.lineTo(w, h * 0.43f)
        farMountainPath.lineTo(w, h)
        farMountainPath.lineTo(0f, h)
        farMountainPath.close()
        drawPath(
            path = farMountainPath,
            color = Color(0xFF0E3024).copy(alpha = 0.85f),
            style = Fill
        )

        // 4. 流动的丛林碧波河谷带
        val waveShift = sin(ambientPhase * 1.5f) * 8f
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF00695C), Color(0xFF00ACC1), Color(0xFF26C6DA), Color(0xFF00838F))
            ),
            topLeft = Offset(0f, h * 0.56f),
            size = Size(w, h * 0.11f)
        )
        for (ripple in 0..4) {
            val rx = ((ripple * 0.22f + (ambientPhase / (2f * PI.toFloat()))) % 1.0f) * w
            val ry = h * (0.585f + (ripple % 2) * 0.03f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(rx, ry + waveShift * 0.15f),
                size = Size(w * 0.12f, 3f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // 5. 中景苍翠崖壁与古兽棋坛阶梯剪影
        midRidgePath.reset()
        midRidgePath.moveTo(0f, h * 0.65f)
        midRidgePath.quadraticTo(w * 0.22f, h * 0.57f, w * 0.46f, h * 0.64f)
        midRidgePath.quadraticTo(w * 0.72f, h * 0.58f, w, h * 0.66f)
        midRidgePath.lineTo(w, h)
        midRidgePath.lineTo(0f, h)
        midRidgePath.close()
        drawPath(
            path = midRidgePath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF14422B), Color(0xFF082116))
            )
        )

        // 前景左右茂密灌木剪影（增强纵深环抱感）
        foregroundJunglePath.reset()
        foregroundJunglePath.moveTo(0f, h * 0.78f)
        foregroundJunglePath.quadraticTo(w * 0.16f, h * 0.69f, w * 0.28f, h * 0.80f)
        foregroundJunglePath.lineTo(0f, h * 0.88f)
        foregroundJunglePath.close()
        drawPath(path = foregroundJunglePath, color = Color(0xFF061B12).copy(alpha = 0.9f))

        foregroundJunglePath.reset()
        foregroundJunglePath.moveTo(w, h * 0.77f)
        foregroundJunglePath.quadraticTo(w * 0.84f, h * 0.68f, w * 0.72f, h * 0.80f)
        foregroundJunglePath.lineTo(w, h * 0.88f)
        foregroundJunglePath.close()
        drawPath(path = foregroundJunglePath, color = Color(0xFF061B12).copy(alpha = 0.9f))

        // 6. 漂浮流光萤火虫粒子
        JUNGLE_FIREFLIES.forEach { seed ->
            val t = ambientPhase * seed.speedMul + seed.phase
            val px = w * seed.xFrac + sin(t) * w * 0.03f
            val py = h * seed.yFrac + cos(t * 0.85f) * h * 0.025f
            val alpha = 0.45f + 0.50f * (0.5f + 0.5f * sin(t * 1.6f))
            drawCircle(
                color = seed.color.copy(alpha = alpha * 0.35f),
                radius = seed.radiusDp * 3.4f,
                center = Offset(px, py)
            )
            drawCircle(
                color = seed.color.copy(alpha = alpha),
                radius = seed.radiusDp * 1.3f,
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun JungleLivingAnimalsStage(
    ambientPhase: Float,
    heroPulse: Float,
    compact: Boolean,
    selectedLevel: Int,
    playPrompt: String,
    battleAccessibilityLabel: String,
    onLionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // 中央远古棋盘祭坛圆盘（体现斗兽棋战场仪式感）
        Box(
            modifier = Modifier
                .size(if (compact) 150.dp else 188.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x55FFD54F),
                            Color(0x442E7D32),
                            Color(0x11000000)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFFFD54F).copy(alpha = 0.65f + heroPulse * 0.25f),
                            Color(0xFF81C784).copy(alpha = 0.45f),
                            Color(0xFFFFD54F).copy(alpha = 0.7f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        // 远侧配角飞禽走兽（狐狼、奔豹、灵敏猫犬、潜行溪鼠）
        FloatingAnimalAvatar(
            emoji = "🐆",
            size = if (compact) 38.dp else 46.dp,
            ringColor = Color(0xFFFFB300),
            bobOffset = sin(ambientPhase + 0.6f) * 5f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 22.dp, y = if (compact) 10.dp else 16.dp)
        )
        FloatingAnimalAvatar(
            emoji = "🐺",
            size = if (compact) 38.dp else 46.dp,
            ringColor = Color(0xFF90CAF9),
            bobOffset = sin(ambientPhase + 1.8f) * 5f,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-22).dp, y = if (compact) 10.dp else 16.dp)
        )
        FloatingAnimalAvatar(
            emoji = "🐱",
            size = if (compact) 32.dp else 38.dp,
            ringColor = Color(0xFFA5D6A7),
            bobOffset = cos(ambientPhase + 2.5f) * 4f,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 12.dp, y = if (compact) (-10).dp else (-14).dp)
        )
        FloatingAnimalAvatar(
            emoji = "🐶",
            size = if (compact) 32.dp else 38.dp,
            ringColor = Color(0xFFFFCC80),
            bobOffset = cos(ambientPhase + 4.0f) * 4f,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-12).dp, y = if (compact) (-10).dp else (-14).dp)
        )

        // 核心三大兽王对峙阵型：左 🐘 巨象 · 中央至尊 🦁 雄狮 · 右 🐯 猛虎 · 前方水域 🐭 奇兵灵鼠
        FloatingAnimalAvatar(
            emoji = "🐘",
            size = if (compact) 52.dp else 64.dp,
            ringColor = Color(0xFF42A5F5),
            bobOffset = sin(ambientPhase + 1.1f) * 6f,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 46.dp, y = 4.dp)
        )
        FloatingAnimalAvatar(
            emoji = "🐯",
            size = if (compact) 52.dp else 64.dp,
            ringColor = Color(0xFFEF5350),
            bobOffset = sin(ambientPhase + 3.2f) * 6f,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-46).dp, y = 4.dp)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = if (compact) (-4).dp else (-6).dp)
                .semantics { contentDescription = battleAccessibilityLabel }
                .clickable { onLionClick() }
        ) {
            FloatingAnimalAvatar(
                emoji = "🦁",
                size = if (compact) 74.dp else 90.dp,
                ringColor = Color(0xFFFFD54F),
                bobOffset = sin(ambientPhase) * 7f,
                showCrown = true
            )
            Spacer(modifier = Modifier.height(2.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFCA28),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "⚔️ $playPrompt",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF2B1B05),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        FloatingAnimalAvatar(
            emoji = "🐭",
            size = if (compact) 34.dp else 40.dp,
            ringColor = Color(0xFF26C6DA),
            bobOffset = cos(ambientPhase * 1.4f) * 5f,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = if (compact) (-2).dp else (-6).dp)
        )
    }
}

@Composable
private fun FloatingAnimalAvatar(
    emoji: String,
    size: Dp,
    ringColor: Color,
    bobOffset: Float,
    showCrown: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .offset(y = bobOffset.dp)
            .size(size),
        contentAlignment = Alignment.Center
    ) {
        // 光环底座
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ringColor.copy(alpha = 0.42f),
                            Color(0xCC0D281E)
                        )
                    )
                )
                .border(2.2.dp, ringColor.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.54f).sp
            )
        }
        if (showCrown) {
            Text(
                text = "👑",
                fontSize = (size.value * 0.28f).sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-10).dp)
            )
        }
    }
}

@Composable
fun JungleLevelSelectDialog(
    engine: JungleGameEngine,
    lang: JungleLanguageManager,
    onSelectAndPlay: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAF4)),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lang.levelSelectTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1B5E20)
                        )
                        Text(
                            text = "${lang.levelClearedCountText(engine.clearedLevelCount)} · ${lang.levelOrderSubtitle(JungleLevelSystem.PLAYER_BASE_RATING)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF558B2F),
                            maxLines = 2
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(lang.closeBtn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..JungleLevelSystem.MAX_LEVEL).toList()) { lv ->
                        val cfg = JungleLevelSystem.configFor(lv)
                        val isUnlocked = lv <= engine.maxUnlockedLevel
                        val isCleared = lv <= engine.clearedLevelCount
                        val isCurrent = lv == engine.currentBattleLevel
                        val tierColor = tierBadgeColor(JungleLevelSystem.tierFor(lv))
                        val gap = cfg.scoreGap

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .then(
                                    if (isCurrent) {
                                        Modifier.border(2.dp, Color(0xFF2E7D32), RoundedCornerShape(12.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(enabled = isUnlocked) {
                                    engine.selectBattleLevel(lv)
                                    onSelectAndPlay(lv)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    isCurrent -> Color(0xFFE8F5E9)
                                    isUnlocked -> Color.White
                                    else -> Color(0xFFECEFF1)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isUnlocked) 2.dp else 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isUnlocked) tierColor else Color(0xFFB0BEC5))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "Lv.$lv",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                    if (!isUnlocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFF90A4AE),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    } else if (isCleared) {
                                        Text(text = "✅", fontSize = 11.sp)
                                    }
                                }

                                Text(
                                    text = lang.levelTitle(lv),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) Color(0xFF212121) else Color(0xFF90A4AE),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    lineHeight = 12.sp,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when {
                                                !isUnlocked -> Color(0xFFE0E0E0)
                                                gap < 0 -> Color(0xFFE8F5E9)
                                                gap <= 600 -> Color(0xFFFFF8E1)
                                                else -> Color(0xFFFFEBEE)
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = lang.levelPowerShortBadge(cfg.aiRating, gap),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            !isUnlocked -> Color(0xFF78909C)
                                            gap < 0 -> Color(0xFF2E7D32)
                                            gap <= 600 -> Color(0xFFE65100)
                                            else -> Color(0xFFC62828)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = if (isCurrent) lang.currentBadge else if (!isUnlocked) "🔒 Lv.${lv - 1}" else "",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) Color(0xFF2E7D32) else Color(0xFF90A4AE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
