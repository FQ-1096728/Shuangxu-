package com.shuangxu.todo.data

/**
 * 新手导览的一条内容。
 *
 * [since] 是这条功能**引入时的 versionCode**，也是「只展示新增功能」的判据：
 * 用户学完一次后记录当前版本号，下次升级只会看到 `since` 大于它的条目。
 * 所以每加一个值得讲的功能，就在这里追加一条并把 since 写成发布版本号，
 * 老用户不会被迫把已经会的东西再看一遍。
 */
data class TutorialStep(
    val id: String,
    /** 该功能首次出现的 versionCode */
    val since: Int,
    val title: String,
    /** 一句话说明这功能解决什么问题 */
    val lead: String,
    val bullets: List<String>,
    val art: TutorialArt
)

/** 配图类型：用 Compose 现场绘制，不依赖图片资源，深浅色都能自动适配 */
enum class TutorialArt { Tasks, Detail, Notes, Widget, Update, Prompt, Growth, Sort, Alarm }

object Tutorial {

    /**
     * 这份导览的基线版本。
     *
     * 教程功能本身是在这个版本引进的。首次升级到含教程的版本时，
     * 已经存有数据的老用户会被标成「已学到基线」，只看到基线之后的新增条目；
     * 全新安装则从 0 开始，能看到全部基础功能。
     */
    const val BASELINE = 24

    val STEPS: List<TutorialStep> = listOf(
        TutorialStep(
            id = "tasks",
            since = 0,
            title = "一条待办，四种形态",
            lead = "点右下角加号新建。单次任务记一件事，长期任务占用一段时间，打卡任务按天累计。",
            bullets = listOf(
                "左侧彩色圆钮就是完成键，点一下即可，不必打开详情",
                "长期任务会显示「第几天 / 共几天」，到期前一直留在今日",
                "打卡任务没有「完成」，只有每天一次打卡，断签会重新计数"
            ),
            art = TutorialArt.Tasks
        ),
        TutorialStep(
            id = "detail",
            since = 0,
            title = "点卡片空白处，向下展开详情",
            lead = "卡片其余部位都能点，详情从卡片下方展开，不跳页面，也不打断你正在做的事。",
            bullets = listOf(
                "详情里能修改、复制、删除，删除前会再确认一次",
                "标签写在详情里，全部页可以按标签筛选",
                "优先级用左侧色条区分：红 / 橙 / 蓝"
            ),
            art = TutorialArt.Detail
        ),
        TutorialStep(
            id = "notes",
            since = 0,
            title = "标题上的「序 ⇄ 记」",
            lead = "主页左上角的「霜序」是个按钮。点一下，「序」会叠层翻页变成「记」，整页切到笔记。",
            bullets = listOf(
                "笔记与待办分两套数据存储，互不影响",
                "笔记卡片同样支持点开查看、长按菜单",
                "再点一次标题就翻回待办"
            ),
            art = TutorialArt.Notes
        ),
        TutorialStep(
            id = "widget",
            since = 0,
            title = "桌面小组件与超级岛",
            lead = "小组件有速览 / 清单 / 全景三种尺寸，可以直接在桌面上勾选完成。",
            bullets = listOf(
                "长按桌面空白 → 小组件 → 霜序，选一种尺寸拖上去",
                "HyperOS 的焦点通知（超级岛）会在有未完成事项时常驻显示",
                "设置页可关闭超级岛，或手动刷新小组件"
            ),
            art = TutorialArt.Widget
        ),
        TutorialStep(
            id = "update_power",
            since = 0,
            title = "更新与省电",
            lead = "应用会自己检查新版本，也可以在「设置 → 关于软件」里手动检查、换下载源。",
            bullets = listOf(
                "自动检查有 12 小时节流，不会每次打开都联网",
                "小组件不再定时唤醒系统，只在数据变化、跨天、亮屏时刷新",
                "设置 → 诊断里可临时打开「详细日志」，排查完记得关掉"
            ),
            art = TutorialArt.Update
        ),
        TutorialStep(
            id = "update_prompt",
            since = 25,
            title = "新版本会直接弹出来",
            lead = "自动检查到新版本时，会弹出一张卡片，把这一版改了什么一条条列清楚。",
            bullets = listOf(
                "卡片上直接点「下载并安装」，带进度，不用再翻到设置页",
                "不想现在看就点右上角关闭；今天都不想了就点「今日不再提示」",
                "「忽略此版本」会让这个版本彻底安静，直到下个版本出现"
            ),
            art = TutorialArt.Prompt
        ),
        TutorialStep(
            id = "tutorial_growth",
            since = 25,
            title = "这份导览会自己长大",
            lead = "以后每次加入值得一说的功能，导览就会多出一条，并且只把新增的那几条推给你。",
            bullets = listOf(
                "已经学过的内容不会重复出现，升级后最多多看一两屏",
                "随时可以在「设置 → 功能导览」从头重看一遍",
                "导览里的插图都是现场画的，深色模式下也不会刺眼"
            ),
            art = TutorialArt.Growth
        ),
        TutorialStep(
            id = "today_sort",
            since = 28,
            title = "今日列表可以换个排法",
            lead = "今日页右上角的「智能排序」是个开关。事情一多，换个排法比翻得更快。",
            bullets = listOf(
                "智能排序：按时间先后走，快到点的自然排前面",
                "按优先级分组：分出置顶和高 / 中 / 低几段，各带小标题，一眼看清今天由什么构成",
                "按任务类型分组：把今天的事分成单次 / 长期 / 打卡三段，三类节奏分开看"
            ),
            art = TutorialArt.Sort
        ),
        TutorialStep(
            id = "system_alarm",
            since = 29,
            title = "提醒联动手机系统闹钟",
            lead = "新建事项时选好时间与提醒，到点会交给系统闹钟准时唤醒，并在通知栏响铃提醒。",
            bullets = listOf(
                "系统闹钟联动：状态栏会显示下一个闹钟，静音、省电模式下也能准点触发",
                "到点按闹钟音量响铃并发通知，点「完成」或「稍后 10 分钟」才停，不打断正在做的事",
                "修改时间会自动更新提醒，完成或删除会自动取消；在「设置 → 提醒与权限」可开启权限并试响一次"
            ),
            art = TutorialArt.Alarm
        )
    )

    /**
     * 本次应该展示哪些条目。
     *
     * @param seenCode 用户上次学到的版本号；0 或负数表示从未看过（全新安装）
     * @param currentCode 当前运行的 versionCode，大于它的条目（来自未来版本）不展示
     */
    fun pending(seenCode: Int, currentCode: Int): List<TutorialStep> {
        val available = STEPS.filter { it.since <= currentCode }
        return if (seenCode <= 0) available else available.filter { it.since > seenCode }
    }
}
