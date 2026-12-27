package com.shuangxu.todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.shuangxu.todo.ui.nexioui.NexioCapsuleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.theme.animateNexioColor
import com.shuangxu.todo.ui.theme.rememberNexioPressScale
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.ui.theme.NexioIcons
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme

/**
 * 宽屏（平板 / 折叠屏展开）用的左侧竖排导航。
 *
 * 和底部胶囊栏是同一套语义，只是方向换了：一行一个页面，上面图标下面文字，
 * 选中项铺一块强调色底；最下面是新建按钮。底部让位沿用系统导航实测值，
 * 因为平板在三键模式下同样会有一条实心导航条压住屏幕底部。
 */
@Composable
fun WideNavRail(
    order: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    hapticEnabled: Boolean = true,
    /** 新建按钮在窗口里的位置：供新建面板从按钮位置「液化」展开 */
    onAddBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    /** 新建按钮自身的不透明度来源（0..1）：液化展开时真实按钮淡出，由弹层里的圆钮接棒 */
    addButtonAlpha: () -> Float = { 1f },
    modifier: Modifier = Modifier
) {
    val colors = LocalShuangxuColors.current
    val haptic = LocalHapticFeedback.current
    val nav = rememberSystemNav()

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(96.dp)
            .padding(start = 10.dp, top = 6.dp, bottom = nav.bottomSpace)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .softGlass(shape = NexioCornerShape(20.dp), tier = GlassTier.Regular)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
        order.forEach { page ->
            key(page) {
                val (icon, label) = pageMeta(page)
                val active = page == selected
                val itemInteraction = remember { MutableInteractionSource() }
                val itemScale = rememberNexioPressScale(itemInteraction, pressedScale = 0.94f)
                val itemBg by animateNexioColor(
                    targetValue = if (active) colors.accentSoft else Color.Transparent
                )
                val contentColor by animateNexioColor(
                    targetValue = if (active) colors.accent else colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                        }
                        .clip(NexioCornerShape(14.dp))
                        .background(itemBg)
                        .clickable(
                            interactionSource = itemInteraction,
                            indication = null
                        ) {
                            if (active) return@clickable
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(page)
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = label,
                            style = NexioTheme.textStyles.footnote2,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = contentColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        val addInteraction = remember { MutableInteractionSource() }
        val addScale = rememberNexioPressScale(addInteraction, pressedScale = 0.92f)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val v = addButtonAlpha()
                    alpha = v
                    val scale = addScale * (0.9f + 0.1f * v)
                    scaleX = scale
                    scaleY = scale
                }
                .size(48.dp)
                .onGloballyPositioned { onAddBounds(it.boundsInWindow()) }
                .clip(NexioCapsuleShape)
                .background(colors.accent)
                .clickable(
                    interactionSource = addInteraction,
                    indication = null
                ) {
                    if (hapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onAdd()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = NexioIcons.Add,
                contentDescription = "新建事项",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        }
    }
}
