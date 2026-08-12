package com.gameway.presentation.screens.game

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gameway.core.GameConstants
import com.gameway.domain.model.Boss
import com.gameway.domain.model.BossState
import com.gameway.domain.model.Chapter
import com.gameway.domain.model.CharacterState
import com.gameway.domain.model.CharacterType
import com.gameway.domain.model.LevelType
import com.gameway.domain.model.PowerUpType
import com.gameway.domain.model.Projectile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameCanvas(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val level = uiState.level
    val boss = uiState.boss

    val screenShakeController = remember { ScreenShakeController() }

    LaunchedEffect(uiState.screenShakeIntensity) {
        if (uiState.screenShakeIntensity > 0) {
            screenShakeController.trigger(uiState.screenShakeIntensity)
        }
    }

    var shakeOffset by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(Unit) {
        while (true) {
            val (sx, sy) = screenShakeController.update()
            if (sx != 0f || sy != 0f) {
                shakeOffset = Offset(sx, sy)
            }
        }
    }

    if (level == null) return

    val chapter = remember(level.chapterId) {
        Chapter.getAllChapters().find { it.id == level.chapterId } ?: Chapter.getAllChapters().first()
    }
    val theme = chapter.theme

    val emojiPaint = remember { Paint().apply { textAlign = Paint.Align.CENTER } }
    val timerPaint = remember {
        Paint().apply {
            textSize = 32f
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 2f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = Modifier.fillMaxSize().offset(x = shakeOffset.x.dp, y = shakeOffset.y.dp).semantics {
            contentDescription = buildString {
                append("遊戲畫面")
                uiState.character.let { c ->
                    append("，角色位置 ${c.position.x.toInt()}")
                }
                append("，分數 ${uiState.score}")
                if (uiState.boss != null) {
                    append("，Boss 戰存活時間 ${uiState.survivalTime.toInt()} 秒")
                }
            }
        }.pointerInput(Unit) {
            detectTapGestures(
                onTap = { viewModel.onTap() }
            )
        }
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        
        val scaleX = canvasWidth / GameConstants.GAME_WORLD_WIDTH
        val scaleY = canvasHeight / GameConstants.GAME_WORLD_HEIGHT
        val scale = minOf(scaleX, scaleY)
        
        val offsetX = (canvasWidth - GameConstants.GAME_WORLD_WIDTH * scale) / 2f
        val offsetY = (canvasHeight - GameConstants.GAME_WORLD_HEIGHT * scale) / 2f
        
        drawRect(color = Color(theme.backgroundColor), size = size)
        
        val CHARACTER_SCREEN_X = canvasWidth * 0.15f
        val CHARACTER_SCREEN_Y = canvasHeight * 0.5f
        
        val viewportX = uiState.character.position.x - (CHARACTER_SCREEN_X - offsetX) / scale
        
        for (platform in level.platforms) {
            val screenX = (platform.x - viewportX) * scale + offsetX
            val screenY = platform.y * scale + offsetY
            val platformWidth = platform.width * scale
            val platformHeight = platform.height * scale
            
            if (screenX > -platformWidth && screenX < canvasWidth + platformWidth) {
                drawRoundRect(
                    color = Color(theme.platformColor),
                    topLeft = Offset(screenX, screenY),
                    size = Size(platformWidth, platformHeight)
                )
            }
        }
        
        for (coin in level.coins) {
            if (!coin.collected) {
                val screenX = (coin.x - viewportX) * scale + offsetX
                val screenY = coin.y * scale + offsetY
                if (screenX > -20f * scale && screenX < canvasWidth + 20f * scale) {
                    drawCircle(color = Color(0xFFFFD700), radius = 8f * scale, center = Offset(screenX, screenY))
                }
            }
        }
        
        for (powerUp in level.powerUps) {
            if (!powerUp.collected) {
                val screenX = (powerUp.x - viewportX) * scale + offsetX
                val screenY = powerUp.y * scale + offsetY
                if (screenX > -20f * scale && screenX < canvasWidth + 20f * scale) {
                    val color = when (powerUp.type) {
                        PowerUpType.FEATHER -> Color(0xFF8BC34A)
                        PowerUpType.BUTTERFLY -> Color(0xFF03A9F4)
                        PowerUpType.LIGHTNING -> Color(0xFFFFEB3B)
                        PowerUpType.SHIELD -> Color(0xFF9E9E9E)
                        PowerUpType.GEM -> Color(0xFFE91E63)
                        PowerUpType.STAR -> Color(0xFFFF9800)
                    }
                    drawCircle(color = color, radius = 10f * scale, center = Offset(screenX, screenY))
                }
            }
        }
        
        val charScreenX = CHARACTER_SCREEN_X
        val charScreenY = CHARACTER_SCREEN_Y
        
        drawCharacterWithAnimation(
            character = uiState.character,
            skinEmoji = uiState.equippedSkin?.emoji,
            screenX = charScreenX,
            screenY = charScreenY,
            scale = scale,
            animationFrame = uiState.animationFrame,
            emojiPaint = emojiPaint
        )

        if (level.type == LevelType.BOSS && boss != null) {
            drawBoss(boss, viewportX, scale, offsetX, offsetY, emojiPaint)
            drawProjectiles(uiState.projectiles, viewportX, scale, offsetX, offsetY)
            if (boss.laserActive) {
                drawLaser(boss.position, boss.laserAngle, viewportX, scale, offsetX, offsetY)
            }
            drawSurvivalTimer(uiState.survivalTime, GameConstants.BOSS_SURVIVAL_TIME, timerPaint)
            drawBossHealthBar(uiState.survivalTime, GameConstants.BOSS_SURVIVAL_TIME, scale)
        }
    }
}

private fun calculateLegEnd(start: Offset, angle: Float, length: Float): Offset {
    val radians = (angle * PI / 180f).toFloat()
    return Offset(
        start.x + sin(radians).toFloat() * length,
        start.y + cos(radians).toFloat() * length
    )
}

private fun DrawScope.drawCharacterWithAnimation(
    character: com.gameway.domain.model.Character,
    skinEmoji: String?,
    screenX: Float,
    screenY: Float,
    scale: Float,
    animationFrame: Int,
    emojiPaint: Paint
) {
    val legAngle = if (character.state == CharacterState.RUNNING) {
        val cycle = (animationFrame % 8) / 8f
        (sin(cycle * PI * 2) * 15f).toFloat()
    } else {
        0f
    }

    val bodyColor = when (character.type) {
        CharacterType.CAT -> Color(0xFFFFB74D)
        CharacterType.DOG -> Color(0xFF8D6E63)
        CharacterType.HORSE -> Color(0xFF9E9E9E)
    }

    val headColor = when (character.type) {
        CharacterType.CAT -> Color(0xFFFFE0B2)
        CharacterType.DOG -> Color(0xFFD7CCC8)
        CharacterType.HORSE -> Color(0xFFBDBDBD)
    }

    val legColor = Color(0xFF333333)

    // 若有已裝備皮膚，用 emoji 取代身體/頭部繪製
    if (skinEmoji != null) {
        emojiPaint.textSize = 50f * scale
        drawContext.canvas.nativeCanvas.drawText(
            skinEmoji,
            screenX,
            screenY - 5f * scale,
            emojiPaint
        )
    } else {
        drawCircle(bodyColor, radius = 20f * scale, center = Offset(screenX, screenY - 15f * scale))
        drawCircle(headColor, radius = 15f * scale, center = Offset(screenX, screenY - 35f * scale))
        drawCircle(Color.Black, radius = 3f * scale, center = Offset(screenX - 6f * scale, screenY - 38f * scale))
        drawCircle(Color.Black, radius = 3f * scale, center = Offset(screenX + 6f * scale, screenY - 38f * scale))
    }

    val leftLegStart = Offset(screenX - 8f * scale, screenY)
    val leftLegEnd = calculateLegEnd(leftLegStart, legAngle, 25f * scale)
    drawLine(legColor, leftLegStart, leftLegEnd, strokeWidth = 6f * scale)

    val rightLegStart = Offset(screenX + 8f * scale, screenY)
    val rightLegEnd = calculateLegEnd(rightLegStart, -legAngle, 25f * scale)
    drawLine(legColor, rightLegStart, rightLegEnd, strokeWidth = 6f * scale)
}

private fun DrawScope.drawBoss(boss: Boss, viewportX: Float, scale: Float, offsetX: Float, offsetY: Float, emojiPaint: Paint) {
    val screenX = (boss.position.x - viewportX) * scale + offsetX
    val screenY = boss.position.y * scale + offsetY

    // 依狀態繪製特效
    when (boss.state) {
        BossState.APPEARING -> {
            // 入場動入場動畫：閃爍警告圓圈
            drawCircle(
                Color.Yellow.copy(alpha = 0.4f),
                radius = 50f * scale,
                center = Offset(screenX, screenY)
            )
        }
        BossState.DASHING -> {
            // 衝刺軌跡線
            val dashTarget = boss.dashTarget
            if (dashTarget != null) {
                val targetX = (dashTarget.x - viewportX) * scale + offsetX
                drawLine(
                    Color.Red.copy(alpha = 0.6f),
                    Offset(screenX, screenY),
                    Offset(targetX, screenY),
                    strokeWidth = 4f * scale
                )
            }
        }
        BossState.LASERING -> {
            // 雷射預警圓圈
            drawCircle(
                Color.Yellow.copy(alpha = 0.5f),
                radius = 35f * scale,
                center = Offset(screenX, screenY)
            )
        }
        else -> {}
    }

    drawContext.canvas.nativeCanvas.drawText(
        boss.config.emoji,
        screenX,
        screenY,
        emojiPaint.apply {
            textSize = 60f * scale
            alpha = if (boss.state == BossState.APPEARING) 180 else 255
        }
    )
}

private fun DrawScope.drawBossHealthBar(currentTime: Float, totalTime: Float, scale: Float) {
    // Boss 戰為存活制，進度條顯示剩餘存活時間
    val progress = (currentTime / totalTime).coerceIn(0f, 1f)
    val barWidth = 200f * scale
    val barHeight = 8f * scale
    val x = (size.width - barWidth) / 2f
    val y = 70f

    drawRect(
        color = Color.White.copy(alpha = 0.2f),
        topLeft = Offset(x, y),
        size = Size(barWidth, barHeight)
    )
    drawRect(
        color = Color(0xFF4CAF50),
        topLeft = Offset(x, y),
        size = Size(barWidth * progress, barHeight)
    )
}

private fun DrawScope.drawProjectiles(projectiles: List<Projectile>, viewportX: Float, scale: Float, offsetX: Float, offsetY: Float) {
    for (projectile in projectiles) {
        val screenX = (projectile.position.x - viewportX) * scale + offsetX
        val screenY = projectile.position.y * scale + offsetY
        drawCircle(
            Color.Red,
            radius = projectile.radius * scale,
            center = Offset(screenX, screenY)
        )
    }
}

private fun DrawScope.drawLaser(bossPosition: com.gameway.domain.model.Vector2, angle: Float, viewportX: Float, scale: Float, offsetX: Float, offsetY: Float) {
    val startX = (bossPosition.x - viewportX) * scale + offsetX
    val startY = bossPosition.y * scale + offsetY
    val endX = startX + cos(angle) * 2000f * scale
    val endY = startY + sin(angle) * 2000f * scale

    drawLine(Color.Red, Offset(startX, startY), Offset(endX, endY), strokeWidth = 8f * scale, cap = StrokeCap.Round)
    drawLine(Color.Yellow.copy(alpha = 0.5f), Offset(startX, startY), Offset(endX, endY), strokeWidth = 16f * scale, cap = StrokeCap.Round)
}

private fun DrawScope.drawSurvivalTimer(currentTime: Float, totalTime: Float, paint: Paint) {
    val remaining = (totalTime - currentTime).coerceAtLeast(0f)
    val text = "存活时间: ${remaining.toInt()}秒"

    drawContext.canvas.nativeCanvas.drawText(
        text,
        size.width / 2,
        50f,
        paint
    )
}