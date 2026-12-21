# MuMoney

MuMoney 是一个本地优先的 Android 记账应用。第一版围绕「多个独立账本」和「更顺手的记一笔」设计：打开应用就能看清当前账本，点一下数字键盘即可记账，所有账目只保存在手机本地。

## 已经实现

- **多个独立账本**：每个账本有自己的名称、代表色、币种、明细与统计；可随时从首页顶部切换，也可新建、编辑和删除。只剩一本账时，应用会保留它。
- **快速记一笔**：支出/收入一键切换，大号自定义数字键盘，常用分类直接点选，支持今天/昨天/任意日期和备注。
- **记账模板与周期自动记账**：模板可保存名称、所属账本、收支类型、金额、分类和备注。明细页右上角有独立的「模板」按钮，点开进入全屏模板页；模板卡片的「用模板记一笔」会把内容带入一笔新账，仍可在保存前修改。重复方式支持「仅作模板、每周、每月、每年」；周期模板到期自动生成账目，并在下次打开或回到应用时补记错过的周期。月末日期会保留原始锚点（例如 1 月 31 日之后是 2 月末，再回到 3 月 31 日），闰年年度模板也会保留 2 月 29 日。
- **完整增删改**：点任意账目即可回填并修改；修改日期后会自动移到对应日期分组，删除前有二次确认。
- **自定义分类**：支出和收入都可以新增分类、自选颜色。图标可以输入任意 emoji，也可以不指定 emoji，直接使用分类名称的第一个字（例如「宠物」显示「宠」，「Coffee」显示「C」）。
- **按月、按周与按日明细**：首页可在「按月／按周／按日」间切换。周视图固定以周一到周日为一周，可前后翻周、点周范围打开日历跳到包含任选日期的周，并支持「回到本周」；周内仍按日期分组，点日期标题可进入当天。周视图只汇总周一至周日的账目；在按周或按日页面点「记一笔」，新账日期会自动带入当前所选日期。
- **月度统计**：统计页用环形图与进度条展示当月各分类的占比和笔数。
- **多币种**：内置人民币、新台币、港币、美元、欧元、日元、英镑、韩元、泰铢、新加坡元、澳元、马来西亚林吉特。日元和韩元会自动隐藏小数点输入。
- **设置页与三种外观**：底部新增「设置」，可选择跟随系统、始终浅色或始终深色，选择会立即生效并在重启后保留。界面文字、日期控件均完整中文化。
- **备份导出与恢复**：设置页可以把全部账本、分类、账目、记账模板、当前账本和外观设置导出成一个 `.mumoney` 文件，并通过 Android 系统文件选择器保存到本机、网盘或电脑。密码可选：留空导出可读 JSON，设置密码后使用 PBKDF2-HMAC-SHA256 派生密钥并以 AES-256-GCM 加密。导入加密文件需先解锁，再显示导出时间、账本数、账目数、模板数等摘要，确认后原子替换现有数据；密码错误或文件损坏不会改动账目。旧版不含模板的备份仍可导入，模板数按 0 处理。

## 界面预览

| 明细首页 · 按月 | 按日明细 · 指定日期 | 按日明细 · 回到今天 |
| --- | --- | --- |
| ![明细首页](docs/screenshots/home.png) | ![按日明细](docs/screenshots/feature-day-previous.png) | ![按日明细当天](docs/screenshots/feature-day-details.png) |

| 按周明细 · 本周 | 按周明细 · 前一周 | 按周明细 · 空周 |
| --- | --- | --- |
| ![本周明细](docs/screenshots/feature-week-details.png) | ![前一周明细](docs/screenshots/feature-week-previous.png) | ![空周](docs/screenshots/feature-week-empty.png) |

| 设置 · 浅色 | 设置 · 深色 | 深色记账面板 |
| --- | --- | --- |
| ![浅色设置](docs/screenshots/feature-settings-light.png) | ![深色设置](docs/screenshots/feature-settings-dark.png) | ![深色记账](docs/screenshots/feature-entry-dark.png) |

| 分类图标 · 名称首字 | 分类图标 · 自定义 Emoji | 深色统计 |
| --- | --- | --- |
| ![名称首字分类](docs/screenshots/feature-category-initial.png) | ![自定义 Emoji](docs/screenshots/feature-category-custom-mode.png) | ![深色统计](docs/screenshots/feature-stats-dark.png) |

| 备份与恢复 | 导出密码（可选） | 导入摘要与覆盖确认 |
| --- | --- | --- |
| ![设置与模板入口](docs/screenshots/feature-templates-settings.png) | ![导出备份](docs/screenshots/feature-backup-export-dialog.png) | ![恢复确认](docs/screenshots/feature-backup-import-confirm.png) |

| 明细页模板按钮 | 模板管理 | 新建每月周期模板 |
| --- | --- | --- |
| ![模板按钮](docs/screenshots/home.png) | ![模板管理](docs/screenshots/feature-templates-list.png) | ![周期模板](docs/screenshots/feature-templates-editor-recurring.png) |

更多截图：[模板空状态](docs/screenshots/feature-templates-empty.png)、[模板表单](docs/screenshots/feature-templates-editor-empty.png)、[模板带入新账](docs/screenshots/feature-templates-quick-entry.png)、[模板日期选择](docs/screenshots/feature-templates-date-picker.png)、[加密备份解锁](docs/screenshots/feature-backup-import-password.png)、[恢复成功](docs/screenshots/feature-backup-restored.png)、[按日空状态](docs/screenshots/feature-day-empty.png)、[按日日历选择](docs/screenshots/feature-day-date-picker.png)、[按日新账目](docs/screenshots/feature-day-custom-entry.png)、[分类编辑面板](docs/screenshots/feature-category-dialog.png)、[深色首页](docs/screenshots/feature-home-dark.png)、[浅色分类统计](docs/screenshots/stats.png)、[账本管理](docs/screenshots/ledgers.png)、[切换账本](docs/screenshots/switch-ledger.png)、[日元记账](docs/screenshots/entry-jpy.png)、[收入键盘](docs/screenshots/entry-income.png)。

## 在 Android Studio 中运行

1. 打开 Android Studio，选择 **Open**，打开本文件夹 `MuMoney-Bookkeeping-App`。
2. 等待 Gradle Sync 完成。项目使用本机已安装的 Android SDK 37、Gradle 9.6.0 和 Android Gradle Plugin 9.5.3。
3. 选择 `Medium_Phone_API_37.0` 模拟器，或通过 USB 连接一台 Android 8.0（API 26）及以上的手机。
4. 点击工具栏的 **Run ▶**，运行配置选择 `app`。

也可以直接安装已经构建好的调试包：[app-debug.apk](app/build/outputs/apk/debug/app-debug.apk)。

命令行构建与测试（PowerShell）：

```powershell
$env:JAVA_HOME = 'D:\ProgramFiles\Java\jdk-21'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

## 项目结构

```text
app/src/main/java/com/mumoney/app/
├─ MainActivity.kt
├─ data/
│  ├─ Models.kt           账本、分类、账目、模板、币种与时间范围模型
│  ├─ MoneyDatabase.kt    SQLite 表结构、v1→v2 迁移、索引与初始分类
│  ├─ LedgerRepository.kt 数据读写、周期入账、汇总与级联删除
│  ├─ RecurrenceRules.kt  每周／每月／每年及月末锚点规则
│  ├─ MoneyRules.kt       整数金额输入、换算、格式化规则
│  └─ BackupCodec.kt      语义化备份、校验、密码派生与 AES-GCM 加密
└─ ui/
   ├─ AppViewModel.kt     页面状态与所有写操作
   ├─ MuMoneyApp.kt       底部导航、悬浮按钮与各面板协调
   ├─ components/         账本切换、日期中文化、分类徽章等公共组件
   ├─ screens/            明细、统计、账本、设置、模板、记账界面
   └─ theme/              颜色、字体与形状
```

## 数据与验证

- 数据保存在应用私有的 SQLite 数据库 `mumoney.db` 中；没有申请网络权限，也没有第三方账号或广告 SDK。
- 金额以「分」的整数保存，避免浮点误差；日元、韩元等零小数币种同样按最小单位换算后显示。
- 删除账本使用外键级联，账本内的账目和模板会一并清理；单独删除模板不会删除已生成的账目，界面都会明确提示。
- 已在 API 37 模拟器上实际验证：原有账本与记账流程、按月／按日切换、前后翻天、日历选择指定日期、点击日期标题进入当天、按日空状态、按日新建账目自动带入日期并留在当天、名称首字图标、非空自定义图标、跟随系统／浅色／深色即时切换及重启保留。
- 备份已在模拟器上端到端验证：导出未加密 JSON、导出加密二进制文件、核对全部账本／分类／账目与自定义图标、额外新增一笔并切换深色后恢复备份、确认新增账目被移除且外观恢复、错误密码被拒绝、无效文件被拒绝且现有数据不受影响。
- 按周明细已在模拟器上验证：本周 12 月 21–27 日只包含本周四笔账目并得到正确周结余；前一周 12 月 14–20 日只包含两天各一笔支出；选任意日期 12 月 10 日会定位到 12 月 7–13 日并显示空周状态；回到本周、由周视图点日期进入按日、按周新建账目自动带入所选日期均正常。
- 模板已在模拟器上端到端验证：旧数据库自动迁移且原有账目保留；每月订阅保存当天立即自动记入并把下次日期推进一个月；修改下次日期为过去的 10 月 31 日后自动补记 10 月 31 日和 11 月 30 日，下一次回到 12 月 31 日；仅手动收入模板不会自动生成账目，从模板页使用模板会带入收入、金额、工资分类与备注；导出的备份包含模板，恢复后模板和下次日期都回来；旧版无模板字段的备份可正常预览。
- 21 个金额、图标、备份加密与周期规则单元测试全部通过；Android Lint 为 0 个错误。

## 当前边界

这是可日常试用的 MVP，默认从全新的账本开始使用，不包含从其他记账软件导入历史数据的功能。周期模板由应用在每次启动或从后台恢复时结算：即使错过多个周期也会补记，但应用被强制停止或从未打开时不会在后台准点写入，也没有到期通知；目前只支持每周、每月、每年三种固定周期，不支持自定义每 N 天或暂停单个周期。备份目前是手动导出与手动恢复，支持保存到任意系统文件提供方，但尚未做定时自动备份或实时云同步；已允许 Android 系统自动备份作为额外兜底。后续如有需要，可再增加 CSV 导出／导入、预算、账户与信用卡、转账、搜索和云同步。

## 许可

本项目采用 [MIT License](LICENSE)。
