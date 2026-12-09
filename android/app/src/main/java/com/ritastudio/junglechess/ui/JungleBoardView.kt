package com.ritastudio.junglechess.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun JungleBoardView(
    engine: JungleGameEngine,
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    modifier: Modifier = Modifier
) {
    // Share a single board-level infinite transition across all 63 tiles instead of 63 independent transitions.
    val infiniteTransition = rememberInfiniteTransition(label = "boardPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val opponentGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "opponentGlowAlpha"
    )
    val naturePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "naturePhase"
    )

    val palette = JungleBoardPalette.forTheme(engine.activeBoardTheme)
    val isScenicTheme = engine.activeBoardTheme != JungleBoardTheme.EMERALD_FOREST
    val pondRenderColors = remember(palette, isScenicTheme) {
        if (isScenicTheme) palette.pondColors.map { it.copy(alpha = 0.82f) } else palette.pondColors
    }

    Card(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (isScenicTheme) palette.boardBg.copy(alpha = 0.42f) else palette.boardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isScenicTheme) 0.dp else 6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val cellW = maxWidth / 7f
            val cellH = maxHeight / 9f

            // 底层连续动态双池塘（波浪滚动 + 锦鲤/游鱼穿行），河道格透出水面，鼠棋可站立在鱼群上方
            LivingPondCanvas(
                phase = naturePhase,
                offsetSeed = 0f,
                pondColors = pondRenderColors,
                modifier = Modifier
                    .offset(x = cellW * 1f, y = cellH * 3f)
                    .size(width = cellW * 2f, height = cellH * 3f)
                    .padding(1.5.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            LivingPondCanvas(
                phase = naturePhase,
                offsetSeed = 2.4f,
                pondColors = pondRenderColors,
                modifier = Modifier
                    .offset(x = cellW * 4f, y = cellH * 3f)
                    .size(width = cellW * 2f, height = cellH * 3f)
                    .padding(1.5.dp)
                    .clip(RoundedCornerShape(10.dp))
            )

            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0..8) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (c in 0..6) {
                            val pos = Position(r, c)
                            val piece = engine.board[pos]
                            val isSelected = engine.selectedPos == pos
                            val isValidMove = engine.validMoves.contains(pos)
                            val isDangerous = engine.dangerousMoves.contains(pos)
                            val isThreatened = engine.threatenedPieces.contains(pos)

                            val selPos = engine.selectedPos
                            val isPlayerTurn = !engine.isVsAI || engine.currentTurn == PlayerColor.BLUE
                            val advice = if (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) engine.optimalAdvice else null
                            val isRecommendedSource = isPlayerTurn && (advice?.from == pos)
                            val isRecommendedTarget = isPlayerTurn && (advice?.to == pos) && (selPos == null || selPos == advice.from)

                            val lastOpMove = engine.lastOpponentMove
                            val isOpponentTarget = (lastOpMove?.to == pos) && (piece != null && piece.owner == lastOpMove.movedPiece.owner && piece.owner != engine.currentTurn)
                            val isOpponentSource = (lastOpMove?.from == pos) && (lastOpMove.movedPiece.owner != engine.currentTurn) && (piece == null)

                            val actionBadge = if (selPos != null) {
                                engine.getActionBadge(pos, selPos)
                            } else if (isPlayerTurn && advice != null && advice.to == pos) {
                                advice.badgeText
                            } else null

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TileCellView(
                                    engine = engine,
                                    pos = pos,
                                    piece = piece,
                                    isSelected = isSelected,
                                    isValidMove = isValidMove,
                                    isDangerous = isDangerous,
                                    isThreatened = isThreatened,
                                    isRecommendedSource = isRecommendedSource,
                                    isRecommendedTarget = isRecommendedTarget,
                                    isOpponentTarget = isOpponentTarget,
                                    isOpponentSource = isOpponentSource,
                                    actionBadge = actionBadge,
                                    pulseAlpha = pulseAlpha,
                                    opponentGlowAlpha = opponentGlowAlpha,
                                    naturePhase = naturePhase,
                                    palette = palette,
                                    isScenicTheme = isScenicTheme,
                                    lang = lang,
                                    onClick = { engine.handleTileTap(pos) }
                                )
                            }
                        }
                    }
                }
            } // end Column

            // 吃子爆金币飘字动画层
            val coinPopup = engine.lastCoinPopup
            if (coinPopup != null) {
                key(coinPopup.id) {
                    FloatingCoinBurstOverlay(
                        popup = coinPopup,
                        cellW = cellW,
                        cellH = cellH
                    )
                }
            }
        } // end BoxWithConstraints
    }
}

@Composable
private fun FloatingCoinBurstOverlay(
    popup: CoinPopupEvent,
    cellW: Dp,
    cellH: Dp
) {
    val t = remember(popup.id) { Animatable(0f) }
    val alpha = remember(popup.id) { Animatable(1f) }
    LaunchedEffect(popup.id) {
        t.animateTo(1f, animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing))
        delay(120L)
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 420))
    }

    val colClamped = popup.position.col.toFloat().coerceIn(0.45f, 5.55f)
    val rowClamped = popup.position.row.toFloat().coerceAtLeast(0.35f)
    val xPos = cellW * colClamped
    val yPos = cellH * rowClamped - (26f * t.value).dp

    Surface(
        shape = CircleShape,
        color = if (popup.isCrit) Color(0xFFE64A19) else Color(0xEE174523),
        border = BorderStroke(1.2.dp, Color(0xFFFFD54F).copy(alpha = alpha.value)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .offset(x = xPos, y = yPos)
            .zIndex(20f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            if (popup.isCrit) {
                Text(text = "⚡", fontSize = 11.sp, color = Color.White.copy(alpha = alpha.value))
            }
            JungleGoldCoinIcon(size = 14.dp)
            Text(
                text = "+${popup.amount}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                color = (if (popup.isCrit) Color.White else Color(0xFFFFEB7A)).copy(alpha = alpha.value)
            )
        }
    }
}

@Composable
private fun LivingPondCanvas(
    phase: Float,
    offsetSeed: Float,
    pondColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val wavePath = remember { Path() }
    val fishPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. 清澈渐层碧波池水底色
        drawRect(brush = Brush.verticalGradient(pondColors))

        // 2. 持续横向滚动的柔光水波纹
        val p = phase + offsetSeed
        for (band in 0..5) {
            wavePath.reset()
            val baseY = h * (0.12f + band * 0.16f)
            val amp = 3.2f
            val scrollOffset = p * 2.0f + band * 1.1f
            wavePath.moveTo(0f, baseY + sin(scrollOffset) * amp)
            val steps = 12
            for (s in 1..steps) {
                val x = w * (s.toFloat() / steps)
                val y = baseY + sin(scrollOffset + s * 0.85f) * amp
                wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = Color(0xFFB2EBF2).copy(alpha = if (band % 2 == 0) 0.28f else 0.16f),
                style = Stroke(width = if (band % 2 == 0) 2.2f else 1.5f, cap = StrokeCap.Round)
            )
        }

        // 3. 池塘里自由游动的小鱼（三条错峰游向与配色各异）
        data class FishSpec(val laneY: Float, val speed: Float, val dir: Int, val color: Color, val phaseShift: Float)
        val fishes = listOf(
            FishSpec(0.24f, 1.0f, 1, Color(0xFFFFB74D), 0.2f),
            FishSpec(0.54f, 0.85f, -1, Color(0xFF80DEEA), 2.1f),
            FishSpec(0.80f, 1.15f, 1, Color(0xFFFF8A65), 4.0f)
        )

        fishes.forEach { f ->
            val progress = (((phase + offsetSeed * 0.5f + f.phaseShift) * f.speed) / (2f * PI.toFloat())) % 1.0f
            val travelFrac = if (f.dir > 0) (-0.18f + progress * 1.36f) else (1.18f - progress * 1.36f)
            val fx = w * travelFrac
            val fy = h * f.laneY + sin(phase * 2.2f + f.phaseShift) * 4.5f
            val tailWag = sin(phase * 6.5f + f.phaseShift) * 3.0f
            val fishLen = w * 0.14f
            val fishHalfH = fishLen * 0.34f
            val facing = f.dir.toFloat()

            fishPath.reset()
            fishPath.moveTo(fx + facing * fishLen * 0.5f, fy) // 鱼头
            fishPath.quadraticTo(fx, fy - fishHalfH, fx - facing * fishLen * 0.45f, fy)
            fishPath.lineTo(fx - facing * fishLen * 0.78f, fy - fishHalfH * 0.9f + tailWag)
            fishPath.lineTo(fx - facing * fishLen * 0.65f, fy)
            fishPath.lineTo(fx - facing * fishLen * 0.78f, fy + fishHalfH * 0.9f + tailWag)
            fishPath.lineTo(fx - facing * fishLen * 0.45f, fy)
            fishPath.quadraticTo(fx, fy + fishHalfH, fx + facing * fishLen * 0.5f, fy)
            fishPath.close()

            drawPath(path = fishPath, color = f.color.copy(alpha = 0.92f))
            drawCircle(
                color = Color(0xFF00251A),
                radius = 1.6f,
                center = Offset(fx + facing * fishLen * 0.28f, fy - fishHalfH * 0.2f)
            )
            // 小气泡
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = 1.8f,
                center = Offset(fx + facing * fishLen * 0.68f, fy - 4f - (progress * 8f) % 6f)
            )
        }
    }
}

@Composable
private fun SwayingGrassTileCanvas(
    phase: Float,
    seed: Float,
    palette: JungleBoardPalette,
    modifier: Modifier = Modifier
) {
    val grassPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sway = sin(phase + seed) * 3.0f
        val swayAlt = sin(phase * 1.2f + seed + 1.4f) * 2.5f
        val bladeColor = palette.grassPrimary
        val bladeLight = palette.grassSecondary

        // 左下草丛
        grassPath.reset()
        grassPath.moveTo(w * 0.14f, h * 0.88f)
        grassPath.quadraticTo(w * 0.12f + sway, h * 0.76f, w * 0.08f + sway, h * 0.70f)
        grassPath.moveTo(w * 0.18f, h * 0.90f)
        grassPath.quadraticTo(w * 0.20f + sway, h * 0.75f, w * 0.24f + sway, h * 0.68f)
        drawPath(path = grassPath, color = bladeColor, style = Stroke(width = 1.6f, cap = StrokeCap.Round))

        // 右上细草芽
        grassPath.reset()
        grassPath.moveTo(w * 0.78f, h * 0.26f)
        grassPath.quadraticTo(w * 0.76f + swayAlt, h * 0.17f, w * 0.72f + swayAlt, h * 0.12f)
        grassPath.moveTo(w * 0.83f, h * 0.27f)
        grassPath.quadraticTo(w * 0.85f + swayAlt, h * 0.18f, w * 0.88f + swayAlt, h * 0.13f)
        drawPath(path = grassPath, color = bladeLight, style = Stroke(width = 1.4f, cap = StrokeCap.Round))
    }
}

@Composable
fun TileCellView(
    engine: JungleGameEngine,
    pos: Position,
    piece: Piece?,
    isSelected: Boolean,
    isValidMove: Boolean,
    isDangerous: Boolean,
    isThreatened: Boolean,
    isRecommendedSource: Boolean,
    isRecommendedTarget: Boolean,
    isOpponentTarget: Boolean = false,
    isOpponentSource: Boolean = false,
    actionBadge: String?,
    pulseAlpha: Float,
    opponentGlowAlpha: Float,
    naturePhase: Float,
    palette: JungleBoardPalette = JungleBoardPalette.forTheme(JungleBoardTheme.EMERALD_FOREST),
    isScenicTheme: Boolean = false,
    lang: JungleLanguageManager,
    onClick: () -> Unit
) {
    val tileType = engine.getTileType(pos)

    val tileBgColor = when (tileType) {
        is TileType.Land -> if (isScenicTheme) palette.landBottom.copy(alpha = 0.46f) else palette.landBottom
        is TileType.River -> Color.Transparent
        is TileType.Trap -> {
            val base = if (tileType.owner == PlayerColor.RED) TrapColorRed else TrapColorBlue
            if (isScenicTheme) base.copy(alpha = 0.76f) else base
        }
        is TileType.Den -> {
            val base = if (tileType.owner == PlayerColor.RED) DenColorRed else DenColorBlue
            if (isScenicTheme) base.copy(alpha = 0.80f) else base
        }
    }

    val cellBorderColor = when {
        isSelected -> Color(0xFFFFD54F)
        isRecommendedTarget -> Color(0xFF00E676).copy(alpha = pulseAlpha)
        isOpponentTarget -> Color(0xFFFF5252).copy(alpha = opponentGlowAlpha)
        isOpponentSource -> Color(0xAAFF5252)
        isValidMove -> Color(0xFF69F0AE).copy(alpha = 0.85f)
        tileType is TileType.River -> Color(0x334DD0E1)
        else -> palette.landStroke
    }

    val cellBorderWidth = when {
        isSelected -> 2.5.dp
        isRecommendedTarget -> 2.5.dp
        isOpponentTarget -> 2.dp
        isOpponentSource -> 1.5.dp
        isValidMove -> 1.5.dp
        else -> 0.6.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    tileType is TileType.River -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    isRecommendedTarget && piece == null -> Brush.verticalGradient(listOf(Color(0xFF1B5E20), Color(0xFF2E7D32)))
                    isOpponentSource && piece == null -> {
                        val c1 = if (isScenicTheme) Color(0xFF3E1E24).copy(alpha = 0.78f) else Color(0xFF3E1E24)
                        val c2 = if (isScenicTheme) Color(0xFF2D151B).copy(alpha = 0.78f) else Color(0xFF2D151B)
                        Brush.verticalGradient(listOf(c1, c2))
                    }
                    tileType is TileType.Land -> {
                        val top = if (isScenicTheme) palette.landTop.copy(alpha = 0.46f) else palette.landTop
                        val bot = if (isScenicTheme) palette.landBottom.copy(alpha = 0.46f) else palette.landBottom
                        Brush.verticalGradient(listOf(top, bot))
                    }
                    else -> Brush.verticalGradient(listOf(tileBgColor, tileBgColor))
                }
            )
            .border(
                width = cellBorderWidth,
                color = cellBorderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // 空白处与棋子所在的陆地均配首页同款墨绿色背景与随风轻拂的小草芽
        if (tileType is TileType.Land) {
            SwayingGrassTileCanvas(
                phase = naturePhase,
                seed = pos.row * 0.9f + pos.col * 0.7f,
                palette = palette,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Tile label for Trap & Den (River uses live LivingPondCanvas waves & fish behind tiles)
        when (tileType) {
            is TileType.River -> {}
            is TileType.Trap -> {
                if (piece == null) {
                    Text(
                        text = if (tileType.owner == PlayerColor.RED) lang.redTrapLabel else lang.blueTrapLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tileType.owner == PlayerColor.RED) Color(0xFFFF8A80) else Color(0xFF82B1FF)
                    )
                }
            }
            is TileType.Den -> {
                if (piece == null) {
                    Text(
                        text = if (tileType.owner == PlayerColor.RED) "🏰\n${lang.redDenLabel}" else "🏰\n${lang.blueDenLabel}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        lineHeight = 9.5.sp,
                        color = if (tileType.owner == PlayerColor.RED) Color(0xFFFF8A80) else Color(0xFF82B1FF)
                    )
                }
            }
            else -> {}
        }

        // Piece Token (取自首页墨绿色调圆盘底座 + 鲜明阵营外圈光环)
        if (piece != null) {
            val isRed = piece.owner == PlayerColor.RED
            val borderColor = if (isRed) RedPlayerColor else BluePlayerColor
            val tokenBgBrush = when {
                isRecommendedSource -> Brush.radialGradient(listOf(Color(0xFF2E7D32), Color(0xFF0E392C)))
                isOpponentTarget -> if (isRed) Brush.radialGradient(listOf(Color(0xFF4A1822), Color(0xFF143528))) else Brush.radialGradient(listOf(Color(0xFF133856), Color(0xFF0E392C)))
                isRed -> Brush.radialGradient(listOf(Color(0xFF2E1E24), Color(0xFF0E392C)))
                else -> Brush.radialGradient(listOf(Color(0xFF133648), Color(0xFF0E392C)))
            }

            val tokenBorderColor = when {
                isOpponentTarget -> if (isRed) Color(0xFFFF5252) else BluePlayerColor
                isRecommendedSource -> Color(0xFF00E676)
                isSelected -> Color(0xFFFFD54F)
                else -> borderColor
            }

            val tokenBorderWidth = when {
                isOpponentTarget -> 2.6.dp
                isRecommendedSource -> 2.8.dp
                isSelected -> 2.4.dp
                else -> 1.8.dp
            }

            val tokenElevation = when {
                isOpponentTarget -> 6.dp
                isRecommendedSource -> 5.dp
                isSelected -> 4.dp
                else -> 2.dp
            }

            if (isOpponentTarget && isRed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.98f)
                        .clip(CircleShape)
                        .background(Color(0x22FF5252))
                        .border(
                            width = 2.dp,
                            color = Color(0xFFFF5252).copy(alpha = opponentGlowAlpha),
                            shape = CircleShape
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .shadow(elevation = tokenElevation, shape = CircleShape)
                    .clip(CircleShape)
                    .background(tokenBgBrush)
                    .border(
                        width = tokenBorderWidth,
                        color = tokenBorderColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = piece.type.emoji,
                        fontSize = 14.sp,
                        lineHeight = 14.sp
                    )
                    val animalTitle = lang.animalPieceName(piece.type)
                    val pieceFontSize = when {
                        animalTitle.length >= 7 -> 7.5.sp
                        animalTitle.length >= 5 -> 8.5.sp
                        animalTitle.length >= 3 -> 9.5.sp
                        else -> 11.sp
                    }
                    val pieceLineHeight = when {
                        animalTitle.length >= 7 -> 8.sp
                        animalTitle.length >= 5 -> 9.sp
                        else -> 11.sp
                    }
                    Text(
                        text = animalTitle,
                        fontSize = pieceFontSize,
                        fontWeight = FontWeight.Black,
                        color = if (isRecommendedSource) Color(0xFF69F0AE) else if (isOpponentTarget) (if (isRed) Color(0xFFFF8A80) else Color(0xFF82B1FF)) else if (isRed) Color(0xFFFFCDD2) else Color(0xFFBBDEFB),
                        lineHeight = pieceLineHeight,
                        maxLines = 1
                    )
                }

                // Recommended source badge "💡走它"
                if (isRecommendedSource) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .shadow(2.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00C853))
                            .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = lang.recommendedSourceBadge,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                // Opponent move badge "⚡敌步"
                if (isOpponentTarget) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .shadow(2.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isRed) Color(0xFFFF1744) else BluePlayerColor)
                            .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = lang.lastOpponentMoveBadge,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                // Threatened pulse icon
                if (isThreatened && piece.owner == engine.currentTurn && !isRecommendedSource && !isOpponentTarget) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(1.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("!", fontSize = 7.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Frozen piece indicator "❄️"
                if (pos == engine.frozenPiecePos) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0x5500E5FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "❄️",
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // Opponent Move Origin indicator "📍起点"
        if (isOpponentSource && piece == null && !isRecommendedTarget) {
            Box(
                modifier = Modifier
                    .shadow(1.dp, RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFFFEBEE).copy(alpha = 0.9f))
                    .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(4.dp))
                    .padding(horizontal = 2.5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.lastOpponentSourceBadge,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD32F2F),
                    maxLines = 1
                )
            }
        }

        // Recommended Target empty indicator "🎯走这"
        if (isRecommendedTarget && piece == null) {
            Box(
                modifier = Modifier
                    .shadow(3.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF2E7D32))
                    .border(1.dp, Color(0xFF81C784), RoundedCornerShape(6.dp))
                    .padding(horizontal = 3.dp, vertical = 1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionBadge ?: lang.recommendedTargetBadge,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        // Move destination dot or highlight
        if (isValidMove && !isRecommendedTarget) {
            if (piece == null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xBB4CAF50))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, Color(0xFFE91E63), RoundedCornerShape(6.dp))
                )
            }
        }

        // Dangerous move warning (always prioritized above regular action badge)
        if (isDangerous && isValidMove) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xD9D32F2F))
                    .padding(horizontal = 2.dp)
            ) {
                Text("⚠️", fontSize = 8.sp, color = Color.White)
            }
        }

        // Floating Action Badge for safe capture or destination (kept within tile bounds to prevent clipping)
        if (actionBadge != null && !(isDangerous && isValidMove) && (!isRecommendedTarget || piece != null)) {
            val badgeBg = if (isRecommendedTarget) Color(0xFF00C853) else Color(0xE6263238)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp, start = 1.dp, end = 1.dp)
                    .shadow(2.dp, RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeBg)
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    text = actionBadge,
                    fontSize = 6.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class FireflySpec(
    val bx: Float, val by: Float, val driftX: Float, val driftY: Float,
    val speed: Float, val blinkSpeed: Float, val phase: Float, val radiusDp: Float
)

private data class MeteorSpec(
    val startX: Float, val startY: Float, val endX: Float, val endY: Float,
    val period: Float, val phaseOffset: Float, val lengthRatio: Float
)

private data class MapleLeafSpec(
    val startX: Float, val period: Float, val phaseOffset: Float,
    val swayAmp: Float, val swaySpeed: Float, val rotSpeed: Float,
    val sizeDp: Float, val paletteIdx: Int
)

private val THEME_FIREFLIES = listOf(
    FireflySpec(0.11f, 0.14f, 0.032f, 0.022f, 0.42f, 1.35f, 0.4f, 14f),
    FireflySpec(0.87f, 0.17f, 0.028f, 0.026f, 0.36f, 1.15f, 1.7f, 13f),
    FireflySpec(0.18f, 0.35f, 0.024f, 0.030f, 0.48f, 1.55f, 2.9f, 12f),
    FireflySpec(0.83f, 0.46f, 0.030f, 0.020f, 0.34f, 1.25f, 4.1f, 14f),
    FireflySpec(0.10f, 0.67f, 0.026f, 0.025f, 0.40f, 1.45f, 5.2f, 12f),
    FireflySpec(0.89f, 0.74f, 0.025f, 0.022f, 0.38f, 1.20f, 0.9f, 13f),
    FireflySpec(0.52f, 0.19f, 0.035f, 0.018f, 0.32f, 1.10f, 3.4f, 11f)
)

private val THEME_METEORS = listOf(
    MeteorSpec(0.90f, 0.06f, 0.16f, 0.25f, 7.2f, 0.12f, 0.16f),
    MeteorSpec(0.96f, 0.21f, 0.24f, 0.42f, 8.4f, 0.48f, 0.18f),
    MeteorSpec(0.72f, 0.04f, 0.06f, 0.20f, 7.8f, 0.82f, 0.14f)
)

private val THEME_MAPLE_LEAVES = listOf(
    MapleLeafSpec(0.12f, 13.5f, 0.08f, 0.045f, 0.65f, 0.55f, 13f, 0),
    MapleLeafSpec(0.88f, 15.0f, 0.24f, 0.040f, 0.55f, -0.48f, 12f, 1),
    MapleLeafSpec(0.34f, 16.5f, 0.43f, 0.050f, 0.60f, 0.42f, 11f, 2),
    MapleLeafSpec(0.74f, 14.2f, 0.59f, 0.038f, 0.70f, -0.58f, 14f, 0),
    MapleLeafSpec(0.20f, 17.5f, 0.76f, 0.042f, 0.50f, 0.50f, 12f, 1),
    MapleLeafSpec(0.91f, 15.8f, 0.91f, 0.036f, 0.62f, -0.45f, 11f, 2)
)

@Composable
fun AmbientThemeParticlesOverlay(
    theme: JungleBoardTheme,
    modifier: Modifier = Modifier
) {
    if (theme == JungleBoardTheme.EMERALD_FOREST) return

    val infiniteTransition = rememberInfiniteTransition(label = "themeParticles")
    val elapsedSec by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "themeElapsedSec"
    )
    val leafPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = elapsedSec

        when (theme) {
            JungleBoardTheme.MOONLIGHT_GROVE -> {
                for (spec in THEME_FIREFLIES) {
                    val cx = w * (spec.bx + sin(t * spec.speed + spec.phase) * spec.driftX)
                    val cy = h * (spec.by + kotlin.math.cos(t * spec.speed * 0.82f + spec.phase * 1.3f) * spec.driftY)
                    val blink = 0.34f + 0.66f * (0.5f + 0.5f * sin(t * spec.blinkSpeed + spec.phase))
                    val haloR = spec.radiusDp.dp.toPx() * (0.92f + 0.16f * blink)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFC7FF73).copy(alpha = 0.45f * blink),
                                Color(0xFF8CF259).copy(alpha = 0.14f * blink),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFFFFAB8).copy(alpha = 0.95f * blink),
                        radius = 2.6.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }

            JungleBoardTheme.GOLDEN_TEMPLE -> {
                val activeSpan = 0.82f
                for (spec in THEME_METEORS) {
                    val cycle = ((t / spec.period + spec.phaseOffset) % 1f + 1f) % 1f
                    if (cycle > activeSpan) continue
                    val p = cycle / activeSpan
                    val envelope = sin(PI.toFloat() * p)
                    if (envelope <= 0.02f) continue

                    val headX = w * (spec.startX + (spec.endX - spec.startX) * p)
                    val headY = h * (spec.startY + (spec.endY - spec.startY) * p)
                    val tailP = (p - spec.lengthRatio).coerceAtLeast(0f)
                    val tailX = w * (spec.startX + (spec.endX - spec.startX) * tailP)
                    val tailY = h * (spec.startY + (spec.endY - spec.startY) * tailP)
                    val twinkle = 0.78f + 0.22f * sin(t * 7.5f + spec.phaseOffset * 10f)
                    val alpha = envelope * twinkle

                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFFC740).copy(alpha = 0.32f * alpha),
                                Color(0xFFFFF2AD).copy(alpha = 0.85f * alpha)
                            ),
                            start = Offset(tailX, tailY),
                            end = Offset(headX, headY)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(headX, headY),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val glowR = 11.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF7C7).copy(alpha = 0.90f * alpha),
                                Color(0xFFFFC238).copy(alpha = 0.32f * alpha),
                                Color.Transparent
                            ),
                            center = Offset(headX, headY),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(headX, headY)
                    )
                    drawCircle(
                        color = Color(0xFFFFFDE0).copy(alpha = 0.95f * alpha),
                        radius = 2.4.dp.toPx(),
                        center = Offset(headX, headY)
                    )
                }
            }

            JungleBoardTheme.AUTUMN_MAPLE -> {
                val leafColors = listOf(Color(0xFFE03D2E), Color(0xFFF06B24), Color(0xFFF5A829))
                for (spec in THEME_MAPLE_LEAVES) {
                    val p = ((t / spec.period + spec.phaseOffset) % 1f + 1f) % 1f
                    val yNorm = -0.04f + p * 1.08f
                    val xNorm = spec.startX + sin(t * spec.swaySpeed + spec.phaseOffset * 9f) * spec.swayAmp
                    val fadeIn = (p / 0.08f).coerceAtMost(1f)
                    val fadeOut = ((1f - p) / 0.10f).coerceAtMost(1f)
                    val alpha = 0.82f * minOf(fadeIn, fadeOut)
                    if (alpha <= 0.02f) continue

                    val cx = w * xNorm
                    val cy = h * yNorm
                    val deg = sin(t * spec.rotSpeed + spec.phaseOffset * 6f) * 32f
                    val s = spec.sizeDp.dp.toPx()
                    val color = leafColors[spec.paletteIdx % leafColors.size].copy(alpha = alpha)

                    leafPath.reset()
                    leafPath.moveTo(0f, -s)
                    leafPath.lineTo(s * 0.16f, -s * 0.42f)
                    leafPath.lineTo(s * 0.58f, -s * 0.62f)
                    leafPath.lineTo(s * 0.38f, -s * 0.18f)
                    leafPath.lineTo(s * 0.88f, -s * 0.08f)
                    leafPath.lineTo(s * 0.42f, s * 0.24f)
                    leafPath.lineTo(s * 0.56f, s * 0.52f)
                    leafPath.lineTo(s * 0.12f, s * 0.42f)
                    leafPath.lineTo(s * 0.04f, s * 0.84f)
                    leafPath.lineTo(-s * 0.04f, s * 0.84f)
                    leafPath.lineTo(-s * 0.12f, s * 0.42f)
                    leafPath.lineTo(-s * 0.56f, s * 0.52f)
                    leafPath.lineTo(-s * 0.42f, s * 0.24f)
                    leafPath.lineTo(-s * 0.88f, -s * 0.08f)
                    leafPath.lineTo(-s * 0.38f, -s * 0.18f)
                    leafPath.lineTo(-s * 0.58f, -s * 0.62f)
                    leafPath.lineTo(-s * 0.16f, -s * 0.42f)
                    leafPath.close()

                    withTransform({
                        translate(left = cx, top = cy)
                        rotate(degrees = deg, pivot = Offset.Zero)
                    }) {
                        drawPath(path = leafPath, color = color)
                        drawPath(
                            path = leafPath,
                            color = Color(0xFF731F0D).copy(alpha = 0.35f * alpha),
                            style = Stroke(width = 0.7.dp.toPx())
                        )
                    }
                }
            }

            JungleBoardTheme.EMERALD_FOREST -> Unit
        }
    }
}
