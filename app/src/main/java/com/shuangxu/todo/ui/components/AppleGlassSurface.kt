package com.shuangxu.todo.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors

/**
 * 功能层玻璃表面（底部导航胶囊、添加圆钮、宽屏侧栏、动作菜单等浮动操作层）。
 *
 * 渲染分三层（v1.3.7 起，层与层严格分离，模糊绝不作用到内容上）：
 * 1. 背景层：Android 12+ 且页面提供了 [LocalBackdropState] 时，单独用一个子层画
 *    「正下方真实内容的实时模糊」——列表从导航胶囊后面滚过时，胶囊里透出被揉成色团的
 *    卡片与文字（[backdropBlur]，见 GlassBackdrop.kt）；
 * 2. 玻璃叠层：半透明竖向填充（浅色白 / 深色深灰，压得很透让背后色团若隐若现）、
 *    顶部镜面高光与渐变发丝描边；
 * 3. 内容层：图标、文字等原样绘制在最上面，保持锐利不被模糊。
 *
 * 无法模糊时（API < 31、系统降低透明度、高对比度、没有提供背景源）跳过背景层，
 * 叠层改用较高不透明度的磨砂填充保证可读；高对比度额外补 1.5dp 实线描边。
 *
 * 仅用于导航栏、添加按钮等功能层控件，不用于列表或卡片等内容层。
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = LocalCornerRadius.current,
    glowEnabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    blurRadius: Dp = 46.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val shape = RoundedCornerShape(radius)
    val scale = LocalGlassScale.current
    val backdrop = LocalBackdropState.current

    // 背景模糊只在 Android 12+ 的 RenderEffect 上可用；其余情况走半透明磨砂回退
    val blurActive = backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !reduceTransparency && !highContrast

    // 有真实模糊时玻璃填充压得很低，让背后内容模糊成若隐若现的色团（参考 Nexio 底栏）；
    // 无法模糊的回退路径则用较高不透明度保持可读
    val topAlpha = when {
        blurActive -> if (colors.isDark) 0.42f else 0.34f
        colors.isDark -> 0.76f
        else -> 0.68f
    }
    val bottomAlpha = when {
        blurActive -> if (colors.isDark) 0.24f else 0.16f
        colors.isDark -> 0.60f
        else -> 0.50f
    }
    val glassFill = Brush.verticalGradient(
        listOf(
            (if (colors.isDark) Color(0xFF3A3A3E) else Color(0xFFFDFEFF)).copy(alpha = topAlpha),
            (if (colors.isDark) Color(0xFF202024) else Color(0xFFEDF3FF)).copy(alpha = bottomAlpha)
        )
    )
    val glassSheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.28f),
        0.34f to Color.Transparent
    )
    val glassBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.34f else 0.95f),
            Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.36f),
            (if (colors.isDark) Color.White else Color.Black).copy(alpha = if (colors.isDark) 0.14f else 0.08f)
        )
    )

    // 按压反馈：pointer-down 即生效，临界阻尼收尾
    val fallbackSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: fallbackSource
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1400f),
        label = "nav-press"
    )

    val elevation = if (colors.isDark) 14.dp else 8.dp

    // 背景模糊需要知道玻璃自身的屏幕位置，用来把源内容图层平移到玻璃下面
    var glassPos by remember { mutableStateOf(IntOffset.Zero) }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (glowEnabled && !highContrast) {
                    Modifier.shadow(
                        elevation = shadowElevation(elevation, scale),
                        shape = shape,
                        clip = false,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow
                    )
                } else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot().toIntOffset()
                    if (glassPos != pos) glassPos = pos
                }
        ) {
            // 第 1 层：背景模糊。必须单独成层，只模糊源内容，不影响上面的图标与文字
            if (blurActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .backdropBlur(
                            state = backdrop!!,
                            glassPos = glassPos,
                            blurRadius = blurRadius
                        )
                )
            }

            // 第 2 层：半透明玻璃填充 + 顶部高光 + 发丝描边，叠在模糊背景之上、内容之下
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glassFill, shape)
                    .background(glassSheen, shape)
                    .border(1.dp, glassBorder, shape)
                    .then(
                        if (highContrast) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = if (colors.isDark) Color.White else Color.Black,
                                shape = shape
                            )
                        } else Modifier
                    )
            )

            // 第 3 层：内容（图标、文字、选中胶囊），保持锐利
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
