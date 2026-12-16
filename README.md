# Fleeep for Android

一款面向创作者的**离线优先** Android 原生笔记与灵感收集应用（Kotlin + Jetpack Compose），灵感来自 [fleeep.app](https://fleeep.app/)，采用 **Soft Agent UI** 柔性极简视觉风格，支持浅色、深色与跟随系统三种主题模式。

## 核心功能

- **8 种灵感卡片随手收集**：笔记、待办清单、图片、网页链接、色卡、摘录、语音备忘、手绘草图，无需预先分类。
- **搜索与视觉筛色**：支持关键词、类型筛选与 11 色视觉筛选，可将筛选结果一键「存为看板」。
- **看板与自由情绪板画布**：支持在整齐网格与点阵自由画布间切换；画布支持自由拖拽、缩放卡片宽度、视图缩放，并可导出情绪板高清图片到相册或直接分享。
- **图片取色与 WCAG 对比度检查**：自动从导入图片提取主色并一键生成色卡；色卡内置实时对比度计算（`AA / AAA / 大字`）与 PNG 导出。
- **原生录音与手绘画板**：基于 `MediaRecorder` / `MediaPlayer` 的语音波形录制与播放，以及平滑贝塞尔曲线手绘画板。
- **纯本地离线与系统分享直达**：使用本地 SQLite 存储；JSON 备份支持合并笔记、看板和排版资料，不含图片和录音原文件，也不覆盖同 ID 的本机记录。可从浏览器、相册等通过系统「分享 → Fleeep」收藏。

## 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3（Soft Agent UI 语义令牌体系，支持深浅色与系统减少动效）
- **存储**：Android 原生 `SQLiteOpenHelper` + 私有媒体存储 + Storage Access Framework JSON 备份
- **最低版本**：Android 8.0（API 26），目标版本 Android 16（API 36）

## 本地构建

```bash
./gradlew :app:assembleDebug
```

预览 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。它使用独立的 `app.fleeep.android.preview` 包名，不会覆盖日常安装。工具版本、CI 和设备验收限制见 [Android 构建与预览包](docs/android-preview.zh-CN.md)。
