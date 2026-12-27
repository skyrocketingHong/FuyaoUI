# FuyaoUI 项目约定

Apply the [Android integration rules](skills/fuyao-app-ui/SKILL.md#android-contract) and relevant [design](docs/AppDesign.md). Check component source, deps & consumers. Maintain shared requirements in that skill with matching references and acceptance criteria. Keep preview changes local and implementation details expanded. Report library build, consumer verification and manual QA separately.
Keep theme sources and IDs flat. Group selectors by era on one page. Preserve IDs/preferences, share drawing by capability. MD3 follows official Compose Material 3, miuix follows Fuyao Keyboard settings. Retain vintage assets, provenance, licenses & conversion notes.
Reuse the app shell or embed shared settings in the host graph. One measured title per screen. Keep primary actions on the same row and consume top insets once. Pin sampling workspaces. Check miuix compile and runtime versions.
Progressive blur reaches the status edge, follows scroll offset, persists mid-list and clears at the top. Keep titles/actions/fixed previews sharp. No divider, hard shadow, solid mask, theme gradient or duplicate native fade.
Use shared glass toolbar actions and the original Photos glass tabs. Host owns routes, edits and eligible sampling layers. Never sample HDR originals, video, export canvas or bar itself. Plain navigation must build and work without effects.

Public-safe rules only: relative paths, sanitized examples. Keep personal settings, credentials, device IDs, internal endpoints and ops notes out. Check diff and references before commit. Preserve safety checks.

Android 版本接入以[打包规范](docs/Integration_ZH.md#packaging)、`apk` 插件与 `catalog` 为准。按宿主已核验基线构建，公共 About 读取 APK 的 versionName 展示完整 Build Number。versionCode 仅作安装顺序校验。稳定标签前运行 `python3 tools/android_ci.py baseline FuyaoUI . --tag vY.M.P`。验证两个渠道实包及签名。发布后用同一命令去掉标签参数并加 `--write` 同步正式基线。改编号同步插件、校验和 `tools/test_android_ci.py`。

## 版本号与升级规则
- 本地默认打包签名 Beta（Gradle 的 debug 变体），仅按明确要求或正式发布流程构建 Release。推送到 `main`、`beta`、`beta/**` 或推送 `vY.M.P-beta…` 标签时，GitHub Actions 仅打包可调试的签名 Beta，产物保存在 Actions，不创建 Release。只有正式版本标签 `vY.M.P` 进入发布流程。
- 核对最近正式发布、当前批次、指定目标、冻结与项目特例。声明公开 API，按 [SemVer 2.0.0](https://semver.org/) 校验 `Y.M.P[-预发布][+元数据]`，首段改用年度，首个稳定版确立公开 API。沿用传统 SemVer 的项目以 0.y.z 为初期开发，1.0.0 确立公开 API。新建或获准换年按目标发布日期取 Y，1–5 月取当年末两位，6–12 月取次年末两位。既有 Y 仅明确换年或指定目标才改，换年清零 M、P。破坏兼容须说明影响与迁移方案，确认新年度或保持兼容，不得降作 M/P。
- 三段非负十进制，不补零、不进位。后缀由非空标识以点分隔，仅含 ASCII 字母、数字、连字符，纯数字预发布段禁前导零。三段逐项按数值比较，同版本预发布低于正式，预发布逐段比较，数字按值且低于非数字，其余按 ASCII，同前缀段多者高，忽略元数据。仅无后缀的展示值逐级省略末尾零段，至少保留 Y。已发布内容不可覆盖。
- 按成熟度、累计未发布行为变化、架构与数据兼容性、影响、风险及验证定级，不按数量或标签。每批只升最高一级一次。兼容新增或弃用公开功能升 M，重大内部改进可提议升 M。先给可审查变更、前后版本、依据与影响，获准才 M+1、P 清零。已授权不重问，待批继续授权工作，保持原版，禁改升 P。仅兼容修复在发版或获准升版时自动 P+1。提交、构建、重试及非产品改动不触发升版。
- 未获准升版只推进构建。按最近正式回执 T、序号 r，第 k 批 n=r+k−1，同批一次。Beta 固定 T 拼接 9 和 n。新正式版字母按目标 M 从 0 起取 A…Z、AA…，同年禁倒退。升 P 用 max(r+1,n)，纠正历史字母不重置序号。升 M 或换年用 k，换年数字加一回 A。历史回执不可改。
- 按渠道识别标记，不凭数字含 9 判断。Beta 用独立包名后缀 `.beta` 和应用名后缀 ` Beta`，仅替换 Debug 对外名称，保留调试能力、诊断与签名隔离。末版 Beta 和正式版使用同一份业务源码，正式版关闭调试。Android versionCode 后缀对应构建号数字部分（含 Beta 标记 9），同包递增，跨包不强求递增。
- 用项目权威工具同步清单、锁与派生文件，核对新发布标题、日志、提交与标签。项目特例优先，自动化冲突先说明。协议、API、数据、内容与依赖版本独立。交代前后版本或未改、依据与验证。
