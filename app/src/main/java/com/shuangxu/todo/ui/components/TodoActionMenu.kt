package com.shuangxu.todo.ui.components

import androidx.compose.animation.core.Animatable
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
import com.shuangxu.todo.ui.nexioui.NexioOverlayDialog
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
import com.shuangxu.todo.ui.theme.MiuixPopupMotion
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import kotlinx.coroutines.launch
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape

private val ActionMenuShape: () -> Shape = { ContinuousCapsule() }

/**
 * 长按事项后浮现的小型柔光玻璃浮窗：编辑 / 复制 / 删除。
 *
 * 面板材质沿用 SoftGlass `drawBackdrop`（采样首页列表、6dp 模糊 + 实时柔光着色器），
 * 出入场完全对齐 miuix `ListPopupLayout` / `ListPopupContentImpl`：
 * - 几何进度走 `FractionAnimationSpec`（spring 0.82 / 362.5，阈值 0.001），
 *   缩放从 0.15 → 1（`scale = 0.15 + 0.85 × fraction`）；
 * - 内容透明度 200ms 线性淡入、150ms 线性淡出（退出时以透明度为主时序，淡出即卸载）；
 * - 遮罩 300ms 淡入 / 150ms 淡出，均用 miuix `SinOutEasing`；
 * - 图标保持单色高对比，仅删除保留红色破坏性语义；按压走 miuix pressDown / pressUp。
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

    // miuix ListPopup 三段进度：缩放 / 内容透明度 / 遮罩
    val fraction = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val dim = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(true) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            fraction.snapTo(1f)
            alpha.snapTo(1f)
            dim.snapTo(1f)
        } else {
            launch { fraction.animateTo(1f, MiuixPopupMotion.fraction) }
            launch { dim.animateTo(1f, MiuixPopupMotion.dimIn) }
            launch { alpha.animateTo(1f, MiuixPopupMotion.alphaIn) }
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
                launch { fraction.animateTo(0f, MiuixPopupMotion.fraction) }
                launch { dim.animateTo(0f, MiuixPopupMotion.dimOut) }
                // 透明度是退场主时序：内容淡出后立即卸载（miuix ListPopupLayout）
                alpha.animateTo(0f, MiuixPopupMotion.alphaOut)
                mounted = false
                action()
            }
        }
    }

    if (!mounted) return

    val glyph = colors.textPrimary
    val panelModifier = Modifier.size(width = 196.dp, height = 58.dp)

    NexioOverlayDialog(
        onDismissRequest = { dismissThen(onDismiss) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (colors.isDark) 0.6f else 0.3f) * dim.value))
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
                // 图层变换：miuix ListPopup 缩放 0.15 → 1 + 内容透明度（读取 Animatable，逐帧生效，不触发重组）
                val layerBlock: GraphicsLayerScope.() -> Unit = remember {
                    {
                        val s = MiuixPopupMotion.scale(fraction.value)
                        scaleX = s
                        scaleY = s
                        this.alpha = alpha.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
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
                        val s = MiuixPopupMotion.scale(fraction.value)
                        scaleX = s
                        scaleY = s
                        this.alpha = alpha.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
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
        ActionIcon(NexioIcons.Edit, "编辑", glyph, onEdit)
        ActionIcon(NexioIcons.ContentCopy, "复制", glyph, onDuplicate)
        ActionIcon(NexioIcons.Delete, "删除", danger, onDelete)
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
    // miuix pressDown / pressUp 按压下沉 + navContent 150ms 底色过渡
    val scale = rememberNexioPressScale(interaction, pressedScale = 0.9f)
    val fill by animateNexioColor(
        targetValue = if (pressed) tint.copy(alpha = 0.16f) else Color.Transparent
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(NexioCornerShape(14.dp))
            .background(fill)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}
