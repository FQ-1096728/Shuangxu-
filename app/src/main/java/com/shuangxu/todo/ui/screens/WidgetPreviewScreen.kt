package com.shuangxu.todo.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.shuangxu.todo.ui.components.MiCard
import com.shuangxu.todo.ui.components.SoftGlassPageHeader
import com.shuangxu.todo.ui.components.SoftGlassTopChrome
import com.shuangxu.todo.ui.components.rememberGlassHeaderInset
import com.shuangxu.todo.ui.components.swipeBack
import com.shuangxu.todo.ui.glass.glassBackdropSource
import com.shuangxu.todo.ui.glass.rememberGlassBackdrop
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.ui.util.rememberSystemNav
import com.shuangxu.todo.widget.WidgetDataHelper
import com.shuangxu.todo.widget.WidgetKind
import com.shuangxu.todo.widget.WidgetRefresh
import com.shuangxu.todo.ui.nexioui.NexioCornerShape
import com.shuangxu.todo.ui.theme.NexioTheme
import com.shuangxu.todo.ui.theme.rememberNexioPressScale

/**
 * 小组件预览。
 *
 * 这里不是画一张示意mock，而是把真实布局 [WidgetDataHelper.build] 出来的 RemoteViews
 * 交给 AndroidView 解析出来——桌面上长什么样、这里就长什么样。
 * 如果这里正常而桌面空白，基本可以断定是启动器/权限侧的问题，而不是应用内布局问题。
 */
@Composable
fun WidgetPreviewScreen(onBack: () -> Unit) {
    val colors = LocalShuangxuColors.current
    val context = LocalContext.current
    var report by remember { mutableStateOf("") }
    var rebuildTick by remember { mutableIntStateOf(0) }
    val backdrop = rememberGlassBackdrop()
    val headerInset = rememberGlassHeaderInset()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.miBackground)
    ) {
        // 内容层录进采样源：滚动时从玻璃顶栏下方穿过并被渐进模糊
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdropSource(backdrop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .swipeBack(onBack)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = headerInset)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "长按桌面空白处 → 小组件 → 霜序。下面渲染的是真实小组件内容（与桌面同一套布局与数据），" +
                        "点按被禁用，不会误改待办。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.miTextSecondary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                PreviewTitle("速览 · 2×2")
        RealWidgetPreview(WidgetKind.SMALL, 156.dp, rebuildTick)

        Spacer(Modifier.height(18.dp))
        PreviewTitle("清单 · 4×2")
        RealWidgetPreview(WidgetKind.MEDIUM, 300.dp, rebuildTick)

        Spacer(Modifier.height(18.dp))
        PreviewTitle("全景 · 4×4")
        RealWidgetPreview(WidgetKind.LARGE, 300.dp, rebuildTick)

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionPill("运行自检", colors.accent, Color.White, Modifier.weight(1f)) {
                report = WidgetDataHelper.selfCheck(context)
            }
            ActionPill("刷新桌面", colors.miCardAlt, colors.miTextPrimary, Modifier.weight(1f)) {
                WidgetRefresh.updateAll(context, "设置页手动刷新")
                rebuildTick += 1
                report = "已推送一次刷新：\n" + WidgetRefresh.describe(context)
            }
        }

        if (report.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            MiCard(modifier = Modifier.fillMaxWidth(), radius = 16.dp, color = colors.miCardAlt) {
                Text(
                    report,
                    style = NexioTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                    color = colors.miTextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "桌面上添加了却一直空白时：先在这里点「运行自检」。自检正常 → 在桌面删除旧实例重新添加；" +
                "自检报错 → 「设置 → 数据与诊断 → 导出运行日志」把文件发我。",
            style = MaterialTheme.typography.bodySmall,
            color = colors.miTextSecondary
        )

        // 三键导航条会盖住底部说明，按系统导航区让位
        Spacer(Modifier.height(32.dp + rememberSystemNav().bottomSpace))
            }
        }

        // 与主页 / 设置页同一套渐进模糊玻璃顶栏
        SoftGlassTopChrome(
            backdrop = backdrop,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            SoftGlassPageHeader(title = "桌面小部件", onBack = onBack)
        }
    }
}

@Composable
private fun RealWidgetPreview(kind: WidgetKind, width: Dp, rebuildTick: Int) {
    val context = LocalContext.current
    val colors = LocalShuangxuColors.current
    val height = when (kind) {
        WidgetKind.SMALL -> width
        WidgetKind.MEDIUM -> width * 0.5f
        WidgetKind.LARGE -> width
    }

    key(kind, rebuildTick) {
        val views = remember(kind, rebuildTick) {
            runCatching { WidgetDataHelper.build(context, kind) }.getOrNull()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height + 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (views == null) {
                Text(
                    "该布局渲染失败，请点「运行自检」查看原因",
                    style = NexioTheme.textStyles.caption,
                    color = colors.miTextSecondary
                )
            } else {
                Box(modifier = Modifier.width(width).height(height)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                runCatching { addView(views.apply(ctx, this)) }
                            }
                        }
                    )
                    // 预览里屏蔽点击：避免顺手把待办勾掉
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    text: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberNexioPressScale(interaction, pressedScale = 0.96f)
    Box(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(NexioCornerShape(14.dp))
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = NexioTheme.textStyles.body2,
            color = contentColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PreviewTitle(text: String) {
    val colors = LocalShuangxuColors.current
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = colors.miTextPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
