# Fleeep Android 构建与预览包

项目锁定 Gradle 9.6.0、Android Gradle Plugin 9.5.3 和 Compile/Target SDK 36。
需要 JDK 17、Android SDK Platform 36 / Build Tools 36.0.0，并通过 Android Studio 或 `ANDROID_HOME` 指定已安装 SDK。第一次构建需要从官方 Gradle、Google Maven、Maven Central 和 Gradle Plugin Portal 获取依赖；不要关闭 TLS 校验。Wrapper 校验固定的 Gradle 分发 SHA-256，CI 亦核对官方 Wrapper JAR 的 SHA-256。

    ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug

APK 预览产物：`app/build/outputs/apk/debug/app-debug.apk`。Debug 清单使用 `app.fleeep.android.preview`，界面显示 **Fleeep Preview**；它与生产 `app.fleeep.android` 包身份不同，不能覆盖、升级或访问旧包数据。最低 API 26，target API 36。预览关闭系统自动备份，并排除预览应用域的自动云端与设备迁移。旧生产版清单及备份策略不因预览变动；旧数据只能由用户主动通过受支持的备份导入功能迁入。请不要先卸载或清数据来尝试升级。

预览使用临时或开发环境的 debug 证书，**不是正式发行签名**。如果不同批次使用不同测试密钥，可能不能覆盖已有的预览；这不影响生产版本。CI 只执行构建、单元测试入口和 Lint，不上传 APK 或推送标签、Release，也不使用正式签名。若框架显示 `NO-SOURCE`，该测试任务没有执行测试，不应记为通过测试。构建成功不能代替 Android 16 实机测量：安装、旋转、权限拒绝、录音/分享、导入恢复与存储都需在隔离设备操作确认。
