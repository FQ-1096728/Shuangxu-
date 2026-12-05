package com.shuangxu.todo.update

import com.shuangxu.todo.BuildConfig

/** 选择面板里的分组，只影响展示，不影响逻辑 */
enum class SourceGroup(val label: String) {
    DOMESTIC("国内加速"),
    CDN("CDN 镜像"),
    DIRECT("直连")
}

/**
 * 一条线路如何把 GitHub 地址变成能访问的地址。
 *
 * 三种形态只有「拼地址」这一步不同，检查、下载、校验的流程完全共用，
 * 所以按形态抽象而不是给每个源写一个类。
 */
sealed interface Endpoint {
    /** 直接访问 raw.githubusercontent.com */
    data object Raw : Endpoint

    /** 前置一个转发前缀，对 raw 清单与 github.com 的安装包同时有效 */
    data class Proxy(val prefix: String) : Endpoint

    /** jsDelivr 一类 CDN：只改写清单地址，安装包仍走 GitHub 规范地址 */
    data class Cdn(val host: String) : Endpoint
}

/**
 * 更新源。
 *
 * 版本清单放在仓库根目录的 `version.json`，用 raw 分支而非 Releases API：
 * API 有 60 次/小时的无 Token 限流，还要处理分页与 404，而 raw 只是一次静态文件读取。
 *
 * 国内直连 raw.githubusercontent.com 经常被阻断，所以列了一批转发前缀与 CDN 节点。
 * 这些站点都是第三方公益服务，可用性会此消彼长，因此**不能只挂一条**：
 * 自动模式并行竞速，谁先返回用谁；手动选定的源优先试，失败再回落到其它线路。
 */
enum class UpdateSource(
    val label: String,
    val note: String,
    val group: SourceGroup,
    private val endpoint: Endpoint
) {
    GH_PROXY(
        label = "gh-proxy.com",
        note = "国内成功率最高，优先尝试",
        group = SourceGroup.DOMESTIC,
        endpoint = Endpoint.Proxy("https://gh-proxy.com/")
    ),
    GHPROXY_NET(
        label = "gh-proxy.net",
        note = "同族备用节点，可与上一条互替",
        group = SourceGroup.DOMESTIC,
        endpoint = Endpoint.Proxy("https://gh-proxy.net/")
    ),
    GHFAST(
        label = "ghfast.top",
        note = "备用加速线路，高峰期限速",
        group = SourceGroup.DOMESTIC,
        endpoint = Endpoint.Proxy("https://ghfast.top/")
    ),
    GITPROXY(
        label = "gitproxy.click",
        note = "轻量转发，握手较快",
        group = SourceGroup.DOMESTIC,
        endpoint = Endpoint.Proxy("https://gitproxy.click/")
    ),
    JSDELIVR_TESTINGCF(
        label = "testingcf.jsdelivr.net",
        note = "测试节点，缓存淘汰最快",
        group = SourceGroup.CDN,
        endpoint = Endpoint.Cdn("testingcf.jsdelivr.net")
    ),
    JSDELIVR_FASTLY(
        label = "fastly.jsdelivr.net",
        note = "国内可通，只用于查清单",
        group = SourceGroup.CDN,
        endpoint = Endpoint.Cdn("fastly.jsdelivr.net")
    ),
    JSDELIVR_GCORE(
        label = "gcore.jsdelivr.net",
        note = "Gcore 节点，缓存约 12 小时",
        group = SourceGroup.CDN,
        endpoint = Endpoint.Cdn("gcore.jsdelivr.net")
    ),
    JSDELIVR(
        label = "cdn.jsdelivr.net",
        note = "官方节点，国内常被污染",
        group = SourceGroup.CDN,
        endpoint = Endpoint.Cdn("cdn.jsdelivr.net")
    ),
    GITHUB(
        label = "GitHub 直连",
        note = "raw.githubusercontent.com，最准",
        group = SourceGroup.DIRECT,
        endpoint = Endpoint.Raw
    );

    /** `?t=` 带分钟级时间戳，绕开 CDN 对清单的旧缓存 */
    fun manifestUrl(withNonce: Boolean = true): String {
        val base = when (val e = endpoint) {
            Endpoint.Raw -> RAW_MANIFEST
            is Endpoint.Proxy -> e.prefix + RAW_MANIFEST
            is Endpoint.Cdn -> "https://${e.host}/gh/${BuildConfig.UPDATE_REPO}@main/version.json"
        }
        return if (withNonce) "$base?t=${System.currentTimeMillis() / 60_000L}" else base
    }

    /** 清单里存的是 GitHub 规范地址，加速源只需加前缀 */
    fun downloadUrl(canonical: String): String {
        if (!canonical.startsWith("https://github.com/")) return canonical
        return when (val e = endpoint) {
            is Endpoint.Proxy -> e.prefix + canonical
            // CDN 不托管 Release 资产，只能回落到规范地址
            else -> canonical
        }
    }

    /** CDN 只镜像仓库文件，下载安装包时直接跳过，省掉一次注定失败的尝试 */
    val canDownload: Boolean get() = endpoint !is Endpoint.Cdn

    /**
     * 是否权威线路。
     *
     * 只有 raw.githubusercontent.com 是「官方原始文件」：它返回 404 就说明仓库或
     * 清单文件确实不存在，不必再等别的线路慢慢超时——可以直接下结论。
     */
    val isAuthority: Boolean get() = endpoint is Endpoint.Raw

    companion object {
        private val RAW_MANIFEST =
            "https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/version.json"

        /** 偏好的存储值：表示「自动」 */
        const val AUTO_KEY = "auto"

        /**
         * 自动模式的顺序：国内加速优先，其次 CDN，直连放最后。
         * 检查时会并行竞速，这个顺序主要决定**下载**包时先试哪条。
         *
         * 只保留实测能连通的节点。ghproxy.net / gh.llkk.cc / github.moeyy.xyz /
         * hub.gitmirror.com 这几个流传很广的地址现已失联（域名不存在或连接超时），
         * 留在列表里只会让每次检查多等 6 秒连接超时。
         */
        val AUTO_ORDER: List<UpdateSource> = listOf(
            GH_PROXY, GHPROXY_NET, GHFAST, GITPROXY,
            JSDELIVR_TESTINGCF, JSDELIVR_FASTLY, JSDELIVR_GCORE, GITHUB, JSDELIVR
        )

        fun fromKey(key: String?): UpdateSource? =
            key?.takeIf { it.isNotBlank() && it != AUTO_KEY }?.let { k ->
                entries.firstOrNull { it.name == k }
            }

        /** 老版本按序号存的四个源，迁移时按原顺序还原 */
        val LEGACY_BY_INDEX: List<String> = listOf("GITHUB", "JSDELIVR", "GH_PROXY", "GHFAST")
    }
}
