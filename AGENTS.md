# 霜序（Shuangxu）项目说明（给 AI 编码代理）

## 项目概况
- Android 原生应用：Kotlin + Jetpack Compose，包名 `com.shuangxu.todo`，待办 / 长期任务 / 打卡 / 笔记（霜记）/ 日历 / 桌面小部件 / HyperOS 超级岛 / 系统闹钟联动提醒。
- 当前代码版本：`v1.5.2-1110`（`versionCode 72`），定义在 `app/build.gradle.kts`。
- 已发布线上版本：`v1.5.2-1110`（code 72），仓库根 `version.json` 与之同步。
- 工具链：Gradle 9.9.3 + AGP 9.5.3 + Kotlin Compose 插件 2.5.0 + Compose BOM 2026.12.00（UI 1.13.1）+ compileSdk 37.1 + buildTools 37.0.0 + minSdk 26 / targetSdk 36 + JDK 21。
- 依赖：UI 不使用第三方组件库，而是自建 Nexio 组件（`ui/nexioui/`）与 JitPack 库 `com.github.HaoZai000.SoftGlass:softglass:0.1.12`，另用 Gson。

## 构建与验证（必读）
- **不要用 `./gradlew`**：wrapper 指向 Gradle 8.9，与 AGP 9.5.3 不匹配。系统默认 `java` 是 26，也必须切到 JDK 21。
- 构建命令（工作目录为本仓库根）：
  - Git Bash：
    `JAVA_HOME="C:/Program Files/Java/jdk-21.0.11" ../.buildtools/gradle-9.9.3/bin/gradle :app:compileReleaseKotlin --console=plain`
    （完整打包用 `:app:assembleRelease`）
  - PowerShell：
    `$env:JAVA_HOME="C:\Program Files\Java\jdk-21.0.11"; & "..\.buildtools\gradle-9.9.3\bin\gradle.bat" :app:assembleRelease --console=plain`
- Gradle 与 Android SDK 位于工作区上一级 `../.buildtools/`（Android SDK 路径见 `local.properties`）。工具访问仓库外目录时会触发 external_directory 询问，允许 `.buildtools` 即可。
- 输出 APK：`app/build/outputs/apk/release/app-release.apk`；按约定复制到工作区根目录 `shuangxu-v<versionName>.apk`。
- 校验：`../.buildtools/android-sdk/build-tools/37.0.0/aapt2.exe dump badging <apk>`、`../.buildtools/android-sdk/build-tools/37.0.0/apksigner.bat verify --print-certs <apk>`；签名应为 `CN=Shuangxu`。
- 没有连接设备 / 模拟器时不要声称做过真机验证；只能说明编译与打包通过。

## 目录结构（`app/src/main/java/com/shuangxu/todo/`）
- `MainActivity.kt`、`ShuangxuApp.kt`
- `data/`：`Todo.kt`、`Note.kt`、`TodoRepository`、`NoteRepository`、`PreferencesRepository`（`AppPrefs`、`Pages`）、`BackupManager`（JSON 备份）、`Tutorial.kt`
- `reminder/`：`SystemAlarmPlacer`、`TaskReminderScheduler`、`HabitReminderScheduler`、`ExactAlarmGuard`、`TaskAlarmNotifier`、`HabitNotification` 等
- `island/`：`SuperIslandManager`（HyperOS 超级岛）
- `widget/`：`SmallWidgetProvider`、`MediumWidgetProvider`、`LargeWidgetProvider`、`WidgetDataHelper`、`WidgetRefresh`、`WidgetActionReceiver`
- `update/`：`UpdateChecker`（多源并行竞速）、`UpdateSource`、`UpdatePrefs`
- `viewmodel/`：`MainViewModel`、`UpdateViewModel`、`TutorialViewModel`
- `ui/theme/`：`Color`、`NexioTheme`、`NexioPalette`、`NexioIcons`、`MiuixMotion`、`NexioMotion`、`Accessibility`
- `ui/nexioui/`：本地 Nexio 组件库（按钮 / 开关 / 滑杆 / 弹层 / 偏好行 / 弹窗）
- `ui/glass/`：`SoftGlassKit`、`GlassDrag`、`LiquidLens`、`LiquidCard`、`OverlayTransition`、`HyperOSGlass`
- `ui/components/`：`AppleGlassSurface`、`BackdropGlass`、`DraggableNavBar`、`WideNavRail`、`TodoActionMenu`、`TodoItemCard`、`NoteCard` 等
- `ui/screens/`：`HomeScreen`、`AddTodoDialog`、`TimePickerSheet`、`DayPickerSheet`、`SettingsScreen`、`AboutScreen`、`NoteScreen`、`CalendarScreen`、`AllTodosScreen`、`TodoListScreen`、`WidgetPreviewScreen`、`TutorialOverlay`
- `util/`：`AppLog`、`TimeUtils`；`res/`：`values(-night)/colors.xml` 与 `Color.kt` 保持同步

## 数据与关键流程
- Todo / Note 存 SharedPreferences + Gson（`shuangxu_todos` / `shuangxu_notes`）；Repository 持 StateFlow；写操作 `save()` 后走 `afterChange()` 统一刷新小组件、超级岛与提醒。
- 提醒统一走系统闹钟联动：`SystemAlarmPlacer` 优先 `setAlarmClock`，未授权 / 异常回退 `setAndAllowWhileIdle`；`ExactAlarmGuard` 在授权变化与 `onResume` 时 force 重排；`alarmStyle` 仅为历史兼容字段。无全屏提醒页。
- 备份：`BackupManager` JSON 信封（`format=shuangxu-backup`、`formatVersion=1`）；SAF 导出 / 恢复，恢复前确认弹窗，整体替换，失败回滚，成功后 force 重排提醒。
- 更新：`UpdateChecker` 多源并行竞速（raw / gh-proxy / jsDelivr 等）；版本清单是仓库根 `version.json`。jsDelivr 缓存较旧，推送后需 purge。
- 桌面小部件三种尺寸：2×2 速览 / 4×2 清单 / 4×4 全景，`WidgetDataHelper.build` 生成 RemoteViews。

## 设计与行为硬约束（改 UI 前必读）
- 参考项目 `HaoZai000/NexioSchedule`（NexioUI / SoftGlass，AGPL）。默认纯色背景、顶栏无边框。
- 保持既有布局结构、位置 / 比例、信息层级与交互流程；不新增无关功能、不删既有功能、不顺手重构风格。
- 色彩：浅色 bg `#F4F4F4` / 深色 `#000000`，主色 `#3482FF` / `#277AF7`；卡片 20dp 连续圆角扁平；字号阶梯 32/24/20/17/17/14/12。优先用 `NexioTheme` / `NexioPalette` 与 `res/values(-night)/colors.xml`，避免散落硬编码色值。
- 动效统一取自 `ui/theme/MiuixMotion.kt`（`folmeSpring` 等 miuix 规格），并支持「减弱动态」降级；高对比度 / 降低透明度要有回退。
- 玻璃：`HomeScreen` 建 `rememberGlassBackdrop()`，内容层 `Modifier.glassBackdropSource(backdrop)`；玻璃浮层用 `AppleGlassSurface(backdrop = …)`、`SoftGlassTopChrome`、`SoftGlassPageHeader`。`drawBackdrop` 的 shape / effects / shadow / layerBlock 必须 remember；玻璃节点不能放进被录制子树；纯色静止≈背景，滚动才有模糊。
- 新建面板 `AddTodoDialog` 是「按钮液化卡片」弹出：从触发按钮（`addOrigin`，`boundsInWindow`）缩放 + 平移到面板，无坐标时从底部居中 56dp 虚拟按钮出发；返回弹簧 `Collapse` 为临界阻尼。
- 其余既有行为不要顺手改掉：日历宽屏双栏 / 上划自动收起、主页宽屏 760dp 居中、霜记标签筛选状态条、设置 4 分类 + 搜索等。

## 版本与发布纪律
- 未经用户明确要求：不改 `versionCode` / `versionName`，不改 `version.json`，不 `git commit` / `git push`，不创建 GitHub Release。
- 需要新版本号时先问用户（此前约定：下一版从 `v1.5.2-1111` / code 73 起，但以用户当次说法为准）。
- 发布流程在 `scripts/`（`make_version_json.py`、`publish_release.py` 等）与上级 `.buildtools/push_via_api.py`；仅在用户明确要求时执行。
- 本环境 `git push` / `git fetch` 需加 `-c http.sslVerify=false -c http.schannelCheckRevoke=false`，否则 schannel 吊销检查会失败。
- 打包后把 APK 归档到工作区根目录，并报告文件大小与 SHA-256；确认签名证书为 `CN=Shuangxu`。

## 凭据与范围
- `keystore.properties` 与 `app/shuangxu.jks` 是 release 签名凭据（已在 `.gitignore`）。不要打印、复制、提交或外传其内容；不要把它们写进日志或回复。把仓库交给云端模型时如不放心，可临时移走这两个文件——缺少它们时 release 仍可构建，只是产出未签名 APK。
- 只在本仓库 `Shuangxu/` 内工作；上级目录里的历史 APK、`design/`、`harmony/`、`ShuangxuMiuix/`、`.workbuddy/` 等其他项目 / 记忆内容不属于本次任务，不要读取或修改（`../.buildtools/` 除外）。

## 工作方式
- 先读相关代码再改；小步提交式修改，每轮至少运行 `:app:compileReleaseKotlin`，需要验证打包时运行 `:app:assembleRelease`。
- 完成后汇报：改动文件、行为变化、构建结果、未验证项与风险。
