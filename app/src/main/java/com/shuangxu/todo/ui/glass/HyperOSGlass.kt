package com.shuangxu.todo.ui.glass

import android.content.Context
import android.graphics.Outline
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import com.shuangxu.todo.ui.theme.LocalCornerRadius
import com.shuangxu.todo.ui.theme.LocalGlassScale
import com.shuangxu.todo.ui.theme.LocalHighContrast
import com.shuangxu.todo.ui.theme.LocalNexioTextStyles
import com.shuangxu.todo.ui.theme.LocalReduceMotion
import com.shuangxu.todo.ui.theme.LocalReduceTransparency
import com.shuangxu.todo.ui.theme.LocalShuangxuColors
import com.shuangxu.todo.util.AppLog

/**
 * HYPEROS_GLASS.md 接入实现：让任意 Android View 使用**框架层真实的柔光玻璃**。
 *
 * 全部步骤按手册第 3.1 节 9 步序列：
 *  1. setMiViewBlurMode(1)
 *  2. setMiBackgroundBlendColors(ArrayList())
 *  3. setMiViewMaterialType(1)
 *  4. setMiGlass(GLASS_DATA)  —— 42 个 float，逐字一致，勿改
 *  5. setMiBackgroundBlurMode(1)
 *  6. setMiBackgroundBlurType(0)
 *  7. setMiBackgroundBlurRadius(0)
 *  8. setPassWindowBlurEnabled(false)
 *  9. setMiGlassBlurRadius(70, 500)
 *
 * 只用反射访问 `android.view.View` 上声明的方法（`View.class.getDeclaredMethod` + `setAccessible`），
 * 不 import 任何 `miuix.*` 类；方法不存在的 ROM（非小米 / 旧系统）直接短路返回 false，
 * 由调用方降级到 Compose 自绘玻璃（SoftGlass / 云母）。
 */
object HyperOSGlass {
    private const val TAG = "HyperOSGlass"

    /** GLASS_DATA：42 个 float，逐字取自 Provision，勿改任何一位。 */
    private val GLASS_DATA = floatArrayOf(
        0.5f, 1.0f, 0.0f, 1.0f, 0.8f, 4.0f,
        0.4f, 0.15f, 0.0f, 1.0f, 0.05f, 1.0f,
        1.0f, 1.0f, 0.1f, 0.1f, 0.7f, 1.2f,
        1.0f, 20.0f, 1.0f, 1000.0f, 400.0f, 0.2f,
        1.0f, -0.3f, 0.5f, 0.0f, 1.0f, 0.7f,
        0.25f, 1.0f, 1.5f, 3.0f, 0.0f, 11.0f,
        0.0f, 1.0f, 1.0f, 0.17f, 0.23f, 0.16f,
    )
    private const val BLUR_SMALL = 70
    private const val BLUR_BIG = 500

    @Volatile
    private var available: Boolean? = null

    /** 只探测方法存在，不做系统属性门禁（第三方 App 读不到 Settings.Secure / SystemProperties）。 */
    fun isAvailable(): Boolean {
        available?.let { return it }
        val ok = runCatching {
            View::class.java.getDeclaredMethod("setMiGlass", FloatArray::class.java)
        }.isSuccess
        available = ok
        if (!ok) AppLog.w(TAG, "platform glass unavailable")
        return ok
    }

    fun apply(view: View): Boolean = runCatching {
        call(view, "setMiViewBlurMode", INT, 1)
        method("setMiBackgroundBlendColors", ArrayList::class.java)
            .invoke(view, ArrayList<Any>())
        call(view, "setMiViewMaterialType", INT, 1)
        method("setMiGlass", FloatArray::class.java).invoke(view, GLASS_DATA)
        call(view, "setMiBackgroundBlurMode", INT, 1)
        call(view, "setMiBackgroundBlurType", INT, 0)
        call(view, "setMiBackgroundBlurRadius", INT, 0)
        call(view, "setPassWindowBlurEnabled", BOOLEAN, false)
        method("setMiGlassBlurRadius", INT, INT).invoke(view, BLUR_SMALL, BLUR_BIG)
        true
    }.onFailure { AppLog.w(TAG, "apply failed: ${it.message}") }.getOrDefault(false)

    /** 3 步关掉，View 复用时先调这个。 */
    fun disable(view: View): Boolean = runCatching {
        call(view, "setMiViewBlurMode", INT, 0)
        call(view, "setMiBackgroundBlurMode", INT, 0)
        call(view, "setMiViewMaterialType", INT, 0)
        true
    }.onFailure { AppLog.w(TAG, "disable failed: ${it.message}") }.getOrDefault(false)

    /** 尺寸变化 / 切深浅色后重刷：先关再开。 */
    fun reapply(view: View): Boolean {
        if (!isAvailable()) return false
        return disable(view) && apply(view)
    }

    private fun method(name: String, vararg types: Class<*>) =
        View::class.java.getDeclaredMethod(name, *types).also { it.isAccessible = true }

    private fun call(view: View, name: String, type: Class<*>, value: Any) {
        method(name, type).invoke(view, value)
    }

    private val INT = Int::class.javaPrimitiveType!!
    private val BOOLEAN = Boolean::class.javaPrimitiveType!!
}

/**
 * HyperOS 框架玻璃宿主 View：尺寸就绪 / 变化后才 apply（手册第 9 节：宽高为 0 时玻璃不出现），
 * 切形状也只刷新 outline，不重复叠加材质。
 */
internal class HyperOSGlassFrame(
    context: Context,
    private val holder: HyperOSGlassHolder
) : FrameLayout(context) {

    var capsule: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            invalidateOutline()
        }
    var cornerRadiusPx: Float = 24f
        set(value) {
            if (field == value) return
            field = value
            invalidateOutline()
        }

    private var applied = false
    private val composeView: ComposeView

    init {
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val w = view.width
                val h = view.height
                if (w <= 0 || h <= 0) return
                val r = if (capsule) h / 2f else cornerRadiusPx.coerceAtMost(h / 2f)
                outline.setRoundRect(0, 0, w, h, r)
            }
        }
        setWillNotDraw(false)
        composeView = ComposeView(context).apply {
            setContent {
                val content = holder.content.value
                content?.invoke()
            }
        }
        addView(
            composeView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }

    fun refreshContent() {
        // 触发内部 ComposeView 重新读取 holder.content（holder.content 是 State）
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        tryApply()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) tryApply()
    }

    override fun onDetachedFromWindow() {
        if (applied) {
            HyperOSGlass.disable(this)
            applied = false
        }
        super.onDetachedFromWindow()
    }

    private fun tryApply() {
        if (width <= 0 || height <= 0) return
        if (!HyperOSGlass.isAvailable()) return
        // 尺寸变化 / 重挂时 reapply：先 disable 再 9 步 apply
        applied = HyperOSGlass.reapply(this)
    }
}

/** 跨 Compose → 嵌套 ComposeView 的内容持有：用 State 驱动内层重组。 */
internal class HyperOSGlassHolder {
    val content = mutableStateOf<(@Composable () -> Unit)?>(null)
}

/**
 * 框架玻璃容器：底层是 [HyperOSGlassFrame]（真实 View，由系统绘制材质），
 * 内容放在它内部的嵌套 ComposeView 里 —— 这样 View 自己的内容画在玻璃之上，
 * 既用到框架玻璃，又不会被 AndroidView 盖住 Compose 内容。
 *
 * 仅在 [HyperOSGlass.isAvailable] 为真时使用；否则调用方仍走 SoftGlass 自绘。
 */
@Composable
fun HyperOSGlassHost(
    modifier: Modifier = Modifier,
    cornerRadiusPx: Float,
    capsule: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalShuangxuColors.current
    val textStyles = LocalNexioTextStyles.current
    val glassScale = LocalGlassScale.current
    val reduceMotion = LocalReduceMotion.current
    val reduceTransparency = LocalReduceTransparency.current
    val highContrast = LocalHighContrast.current
    val cornerRadius = LocalCornerRadius.current
    val indication = LocalIndication.current
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes

    val holder = remember { HyperOSGlassHolder() }
    val inner: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalShuangxuColors provides colors,
            LocalNexioTextStyles provides textStyles,
            LocalGlassScale provides glassScale,
            LocalReduceMotion provides reduceMotion,
            LocalReduceTransparency provides reduceTransparency,
            LocalHighContrast provides highContrast,
            LocalCornerRadius provides cornerRadius,
            LocalIndication provides indication
        ) {
            MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) {
                Box(modifier = Modifier.fillMaxSize(), content = content)
            }
        }
    }
    // 内容随外层重组刷新（外层状态闭包每次都是最新的）
    SideEffect { holder.content.value = inner }

    AndroidView(
        modifier = modifier,
        factory = { ctx -> HyperOSGlassFrame(ctx, holder).apply {
            this.capsule = capsule
            this.cornerRadiusPx = cornerRadiusPx
        } },
        update = { frame ->
            frame.capsule = capsule
            frame.cornerRadiusPx = cornerRadiusPx
        }
    )
}

/** 供布局层拿到 px 半径（capsule 时忽略）。 */
@Composable
fun hyperosGlassRadiusPx(capsule: Boolean, radius: androidx.compose.ui.unit.Dp): Float {
    val density = LocalDensity.current
    return if (capsule) 0f else with(density) { radius.toPx() }
}
