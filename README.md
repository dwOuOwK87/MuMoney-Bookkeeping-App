# MuMoney

一款可以离线使用的 Android 记账应用。支持多个独立账本，数据保存在本机。

## 功能

- **多账本与多币种。** 每个账本有独立的币种、明细和统计。编辑账目时，可移到另一个同币种账本。
- **快速记账。** 用数字键盘录入收支，选择分类、日期和备注。分类支持自定义颜色、Emoji 或名称首字图标。
- **明细与统计。** 按月、周、日查看账目，用月度图表了解各分类的收支占比。
- **模板与周期记账。** 一键套用模板，或设置每周、每月、每年重复。错过的账目会在下次打开或回到应用时补记。
- **备份与恢复。** 在设置中手动导出或导入 `.mumoney` 文件，可选密码加密。确认恢复后，备份会替换当前数据。
- **外观。** 提供浅色、深色和跟随系统三种模式。

## 界面预览

| 明细首页 | 记一笔 | 深色统计 |
| --- | --- | --- |
| ![明细首页](docs/screenshots/miuix/home-light.png) | ![记一笔](docs/screenshots/miuix/entry-light.png) | ![深色统计](docs/screenshots/miuix/stats-dark.png) |

[查看更多截图](docs/screenshots/miuix/)

## 运行

- 支持 Android 8.0（API 26）及以上。
- 用 Android Studio 打开项目并完成 Gradle Sync，选择模拟器或手机，运行 `app`。
- 构建后的调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

项目结构、命令行构建、测试与调试流程见 [AGENTS.md](AGENTS.md)。

## 许可

[MIT License](LICENSE)
