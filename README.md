# Cinematic Wallpaper CPU Fix

一个 libxposed 模块：在 Pixel OS 自定义 ROM上，强制 Google 电影壁纸（`com.google.android.apps.magicportrait`）使用 CPU 生成，绕开无法正确工作的 GPU 路径。

## 背景

Pixel OS 会让设备呈现为 Pixel，电影壁纸应用因此直接走 GPU 生成路径；但实际硬件并非 Pixel 的 Tensor 平台，GPU 调用无法正确完成。应用自带的 CPU 降级判断又因未知原因没有生效，导致生成失败。本模块在 Java 层拦截生成入口，把两个硬件加速开关强制置为 `false`，使 native 代码走 CPU 路径。

代价是生成速度变慢、更耗电发热，这是 CPU 生成的固有取舍。

## 工作方式

- libxposed API 101 模块，静态作用域仅 `com.google.android.apps.magicportrait`，无界面、不申请任何权限。
- 不限制 SoC 厂商与 Android 版本（原模块仅限高通 `qcom` + SDK 37，本重写移除了这两项限制；minSdk 26 为 libxposed API 的最低要求）。
- Hook 目标应用的 `GenerateEffectNativeWrapper.generateCinematicEffect(...)`：两个 boolean 参数只要有一个为 `true`，就都改成 `false` 后调用原方法；都为 `false` 时原样放行。
- 同时对调用方协程方法做 deoptimize，防止内联绕过 Hook。
- Hook 安装失败（例如目标应用更新改名）时只记录警告日志，不影响目标应用运行。
- 无网络访问、无文件读写、无数据收集。

## 使用

需要支持 libxposed API 101 的框架（如 LSPosed 的对应版本）。安装 APK 后在框架中启用本模块，作用域保持默认的电影壁纸应用，重启目标应用即可。

## 故障排查

**空间/电影壁纸的视差移动几秒后停住**

本模块只在壁纸**生成**时介入（强制走 CPU 路径），不参与生成完成后的渲染与陀螺仪视差；视差由系统壁纸服务负责。如果壁纸随手机角度移动几秒后停住，先试着切换到另一张壁纸、再切回来，通常即可恢复——这会刷新壁纸服务的渲染状态。

另外请确认不要同时启用本模块与其它同类模块（作用域相同、Hook 点相同），只保留一个，以免重复 Hook 干扰排查。

如果切换壁纸后仍频繁复现，请在 Issue 中说明：是锁屏还是主屏、壁纸是否为切换模块后重新生成的、息屏再亮屏后是否能短暂恢复移动。

## 下载

[GitHub Releases](https://github.com/cch0928/cinematic-wallpaper-cpu-fix/releases) 中的 APK 已用维护者的发布密钥签名，可直接安装；每个 Release 说明中附有 APK 与签名证书的 SHA-256，可自行核对。

## 构建

需要 JDK 17+、Gradle 9.x 与 Android SDK（platform 37）：

```sh
gradle :app:assembleRelease
```

自行构建默认产物为未签名的 release APK（CI 产物亦然），需要用自己的密钥签名后才能安装。如需在构建时直接签名，通过环境变量（或同名 Gradle 属性 `releaseStoreFile` 等）提供密钥信息：

```sh
RELEASE_STORE_FILE=/path/to/release.keystore \
RELEASE_STORE_PASSWORD=... \
RELEASE_KEY_ALIAS=... \
RELEASE_KEY_PASSWORD=... \
gradle :app:assembleRelease
```

注意：自行签名的 APK 与官方 Release 的签名不同，无法覆盖升级官方版，反之亦然。

## 说明

本项目是依据功能行为规格（见 [`docs/BEHAVIOR.md`](docs/BEHAVIOR.md)）独立重写的实现，未使用任何既有模块的源码；其中目标应用与 libxposed 框架的标识符仅为互操作所必需。

## 许可证

[GPL-3.0-only](LICENSE)
