package com.shuangxu.todo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.shadow.Shadow
import com.haooz.softglass.shape.ContinuousCapsule
import com.shuangxu.todo.data.Todo
import com.shuangxu.todo.ui.glass.isLiveGlassSupported
import com.shuangxu.todo.ui.glass.rememberControlGlassStyle
import com.shuangxu.todo.ui.glass.rememberLiveGlassEffects
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import kotlinx.coroutines.launch

/** 进场缓动：带一点过冲（参考 ShortcutMenu 的 MenuEnterEasing）。 */
private val MenuEnterEasing = CubicBezierEasing(0.3f, 1.25f, 0.32f, 1f)

/** 退场缓动（参考 MenuExitEasing）。 */
private val MenuExitEasing = CubicBezierEasing(0.3f, 1f, 0.3f, 1f)

private val ActionMenuShape: () -> Shape = { ContinuousCapsule() }

/**
 * 长按事项后浮现的小型柔光玻璃浮窗：编辑 / 复制 / 删除。
 *
 * 与参考项目 ShortcutMenu 同一套做法：
 * - 面板走 SoftGlass `drawBackdrop` —— 采样首页列表内容（跨窗口由库按屏幕坐标对齐），
 *   6dp 模糊 + 实时柔光着色器，连续胶囊形状裁剪，库自己画投影；
 * - 进场：缩放 0.24 → 1（420ms，带轻微过冲的贝塞尔）+ 透明度 0 → 1（240ms），
 *   而不是单纯淡入；退场：缩放回到 0.24（240ms）+ 透明度归零（120ms）后再关闭；
 * - 图标保持单色高对比，仅删除保留红色破坏性语义。
 */
@Composable
fun TodoActionMenu(
    todo: Todo,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    backdrop: GlassBackdrop? = null
) {
    val colors = LocalShuangxuColors.current
    val reduceMotion = LocalReduceMotion.current
    val highContrast = LocalHighContrast.current
    val reduceTransparency = LocalReduceTransparency.current
    val scope = rememberCoroutineScope()

    val glassActive = backdrop != null &&
        isLiveGlassSupported() &&
        !reduceTransparency && !highContrast

    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(true) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            scale.snapTo(1f)
            alpha.snapTo(1f)
        } else {
            launch { scale.animateTo(1f, tween(420, easing = MenuEnterEasing)) }
            launch { alpha.animateTo(1f, tween(240)) }
        }
    }

    // 先播退场，再真正关闭（回调 HomeScreen 清掉 menuTodo）
    fun dismissThen(action: () -> Unit) {
        if (dismissing) return
        dismissing = true
        scope.launch {
            if (reduceMotion) {
                mounted = false
                action()
            } else {
                launch { scale.animateTo(0.24f, tween(240, easing = MenuExitEasing)) }
                alpha.animateTo(0f, tween(120))
                mounted = false
                action()
            }
        }
    }

    if (!mounted) return

    val glyph = colors.textPrimary
    val panelModifier = Modifier.size(width = 196.dp, height = 58.dp)

    Dialog(
        onDismissRequest = { dismissThen(onDismiss) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * alpha.value))
                .clickable(interactionSource = null, indication = null) { dismissThen(onDismiss) },
            contentAlignment = Alignment.Center
        ) {
            if (glassActive) {
                val style = rememberControlGlassStyle(colors.isDark)
                val effects = rememberLiveGlassEffects(
                    style = style,
                    key = "shuangxu_action_menu",
                    blurRadius = 6.dp
                )
                val shadowBlock: () -> Shadow? = remember {
                    {
                        Shadow(
                            radius = 20.dp,
                            offset = DpOffset(0.dp, 6.dp),
                            color = Color.Black.copy(alpha = 0.16f)
                        )
                    }
                }
                // 图层变换：进场 / 退场缩放 + 淡入淡出（读取 Animatable，逐帧生效，不触发重组）
                val layerBlock: GraphicsLayerScope.() -> Unit = remember {
                    {
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = alpha.value
                    }
                }
                Box(
                    modifier = panelModifier.drawBackdrop(
                        backdrop = backdrop!!,
                        shape = ActionMenuShape,
                        effects = effects,
                        shadow = shadowBlock,
                        layerBlock = layerBlock,
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    ActionMenuRow(
                        glyph = glyph,
                        danger = colors.danger,
                        onEdit = { dismissThen(onEdit) },
                        onDuplicate = { dismissThen(onDuplicate) },
                        onDelete = { dismissThen(onDelete) },
                    )
                }
            } else {
                AppleGlassSurface(
                    modifier = panelModifier.graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = alpha.value
                    },
                    radius = 29.dp,
                    glowEnabled = true,
                    backdrop = null,
                    capsule = true,
                ) {
                    ActionMenuRow(
                        glyph = glyph,
                        danger = colors.danger,
                        onEdit = { dismissThen(onEdit) },
                        onDuplicate = { dismissThen(onDuplicate) },
                        onDelete = { dismissThen(onDelete) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionMenuRow(
    glyph: Color,
    danger: Color,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionIcon(Icons.Rounded.Edit, "编辑", glyph, onEdit)
        ActionIcon(Icons.Rounded.ContentCopy, "复制", glyph, onDuplicate)
        ActionIcon(Icons.Rounded.Delete, "删除", danger, onDelete)
    }
}

@Composable
private fun ActionIcon(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "action-press"
    )
    val fill by animateColorAsState(
        targetValue = if (pressed) tint.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "action-bg"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}
