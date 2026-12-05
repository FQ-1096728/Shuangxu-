package com.shuangxu.todo.update

import com.shuangxu.todo.BuildConfig

/**
 * 更新源。
 *
 * 版本清单放在仓库根目录的 `version.json`，用 raw 分支而非 Releases API：
 * API 有 60 次/小时的无 Token 限流，还要处理分页与 404，而 raw 只是一次静态文件读取。
 *
 * 国内直连 raw.githubusercontent.com 经常被阻断，所以另外挂了两个加速前缀。
 * 加速前缀对 `https://github.com/...` 的下载地址同样生效，因此换源同时管「查」和「下」。
 */
enum class UpdateSource(
    val label: String,
    val note: String,
    private val manifestUrl: String,
    private val proxyPrefix: String
) {
    GITHUB(
        label = "GitHub 直连",
        note = "最准，国内可能连不上",
        manifestUrl = "https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/version.json",
        proxyPrefix = ""
    ),
    JSDELIVR(
        label = "jsDelivr",
        note = "CDN 缓存，清单更新可能滞后约 12 小时",
        manifestUrl = "https://cdn.jsdelivr.net/gh/${BuildConfig.UPDATE_REPO}@main/version.json",
        proxyPrefix = ""
    ),
    GH_PROXY(
        label = "gh-proxy 加速",
        note = "国内可用性较好，清单与下载都走同一前缀",
        manifestUrl = "https://gh-proxy.com/https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/version.json",
        proxyPrefix = "https://gh-proxy.com/"
    ),
    GHFAST(
        label = "ghfast.top 加速",
        note = "备用加速线路，主线路不通时用",
        manifestUrl = "https://ghfast.top/https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/version.json",
        proxyPrefix = "https://ghfast.top/"
    );

    /** 带时间戳，绕开 CDN 对清单的旧缓存 */
    fun manifestUrl(): String = "$manifestUrl?t=${System.currentTimeMillis() / 60000L}"

    /** 清单里存的是 GitHub 规范地址，加速源只需加前缀 */
    fun downloadUrl(canonical: String): String =
        if (proxyPrefix.isEmpty() || !canonical.startsWith("https://github.com/")) canonical
        else proxyPrefix + canonical

    companion object {
        /** 「自动」模式的尝试顺序：先直连，再走两个加速线路，最后是 CDN */
        val AUTO_ORDER = listOf(GH_PROXY, GITHUB, GHFAST, JSDELIVR)

        fun fromIndex(index: Int): UpdateSource? = entries.getOrNull(index)
    }
}
