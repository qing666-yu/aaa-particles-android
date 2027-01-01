# AAAParticles Android ARM64

![cover](cover.png)

让 [AAAParticles](https://github.com/ChloePrime/AAAParticles) 在 Android ARM64 手机上运行的兼容层 Mod。支持 **Forge 1.20.1** 与 **Fabric 1.20.1**。

- **不修改原版 AAAParticles 的 jar**，原版文件原样放进 `mods/` 即可
- 自带 ARM64 版 Effekseer 原生库（JNI），运行时解压并加载；GL 函数在运行时从启动器当前渲染器动态解析，兼容 MobileGlues 与 MobileGL
- 运行时把原版识别出的 `LINUX_NOT_X64` 平台标记为受支持，原版随后自行完成粒子初始化与渲染

## 环境要求

| 项目 | 要求 |
|---|---|
| 游戏（Forge 版） | Minecraft 1.20.1 + Forge 47+ |
| 游戏（Fabric 版） | Minecraft 1.20.1 + Fabric Loader，另需安装 Fabric API |
| 原版 Mod（Forge 版） | AAAParticles 2.0.0+（在 `aaa_particles-forge-1.20.1-2.2.3.jar` 上验证） |
| 原版 Mod（Fabric 版） | AAAParticles Fabric 2.2.3（在 `aaa_particles-fabric-1.20.1-2.2.3.jar` 上验证） |
| 设备 | Android ARM64 / aarch64 |
| 渲染器 | 能把桌面 OpenGL 3 转到 GLES 的启动器渲染器；已验证 **MobileGlues 2.0.1** 与 **MobileGL 26.12-dev（DirectVulkan/Magma）** |
| 已验证启动器 | Zalith Launcher 2（2.9.3，Forge 与 Fabric 实例均进世界且粒子渲染正常；MobileGlues 与 MobileGL 渲染器均已验证）、FCL（同版本，Forge 启动到主菜单，MobileGlues） |

非 ARM64 设备上本 Mod 会自动跳过，不影响原版。

## 安装

**Forge 1.20.1**

1. 放好原版 `aaa_particles-forge-1.20.1-2.2.3.jar`（保持作者原样，不要改名或改内容）。
2. 把本 Release 里的 `aaa_particles_android-forge-1.20.1-1.0.3.jar` 放进同一个 `mods/` 目录。

**Fabric 1.20.1**

1. 放好原版 `aaa_particles-fabric-1.20.1-2.2.3.jar` 和 Fabric API（保持作者原样）。
2. 把本 Release 里的 `aaa_particles_android-fabric-1.20.1-1.0.3.jar` 放进同一个 `mods/` 目录。

启动游戏。日志里出现下面这行即生效：
```
[AAAAndroid] Enabled AAAParticles on Linux ARM64: LINUX_NOT_X64 unsupported=false
```
Fabric 版随后还会打印 `[AAAAndroid] EffekRenderer.init() called by compat layer, deviceType=OPENGL`，随后原版打印 `[AAAParticles] Initializing global Effekseer managers`。

## 工作原理

1. 数据包/Mod 构造时，通过反射向 Forge 注册 `FMLClientSetupEvent` 监听器（此时原版所有 Mod 的构造已经结束，原版 `installNativeLibrary` 正常早退）。
2. 在 `FMLClientSetupEvent` 时：
   - 从一系列候选目录（环境变量 `TMPDIR`/`POJAV_NATIVEDIR` 等、`java.io.tmpdir`、LWJGL 提取路径、`LD_LIBRARY_PATH`、`/proc/self/cmdline` 推出的包名私有目录、`/proc/self/maps` 已加载库所在的 app 目录、`user.dir` 以及这些 app 目录下的 `cache`/`code_cache`/`files`/`no_backup`/`app_runtime` 等）里找可写的目录；
   - 把 `assets/aaa_particles_android/libEffekseerNativeForJava.so` 解压出来（校验大小和 ELF 头），`System.load` 加载，失败就删掉换下一个目录；
   - 用反射把 `NativePlatform.LINUX_NOT_X64` 枚举实例的 `unsupported` 字段改成 `false`；
   - 原生库不再硬链接 `libmobileglues.so`：GL 函数由自带的 AArch64 跳板在运行时从启动器当前渲染器（`SDL_OPENGL_LIBRARY` 等环境变量或已加载库，如 MobileGL 的 `libRendererProxy.so`）动态解析，因此 MobileGlues 与 MobileGL 都能用；
   - 之后原版 Mod 自己继续初始化 Effekseer 与渲染。
   - 目的：不同手机/启动器的数据目录、tmp 目录不同，`user.dir` 也不一定可写，靠多候选目录适配。
3. Fabric 版：原版客户端入口会比兼容层入口先运行，提前调用 `EffekRenderer.init()` 并因平台不受支持而早退；兼容层在入口里加载原生库并翻转平台标记后，若检测到 Effekseer 尚未初始化，会复位 `EffekRenderer` 的 `INIT` 标记并重新调用一次 `init()`。

## 已知限制

- 只验证了 **MobileGlues 2.0.1** 与 **MobileGL 26.12-dev（DirectVulkan）** 渲染器；其它渲染器（GL4ES、Angle、Turnip 直通等）未验证，可能失败或崩溃。
- 原生库按原版 2.2.3 需要的 JNI 接口编译（含 `SetCollisionCallback`）；原版以后改接口可能需要重新编译。
- Fabric 版在 Fabric Loader 0.17.3 上验证，需要 Fabric API。
- 只支持 MC 1.20.1（Forge 47 或 Fabric Loader）、ARM64。
- 启动时出现 `WARNING: java.lang.System::load has been called by ... in module ...` 是 Java/Forge 的正常警告，不影响。
- `aaa_particles_world` 等数据/内容扩展 Mod 没有测试。
- 原版在 Android 上会打印 `AAAParticles is running on an unsupported platform LINUX_NOT_X64, this mod will be no-op!` —— 这是原版在兼容层生效前的正常早退信息，本 Mod 加载成功后会继续初始化。

## 许可

- 本兼容层 Mod：MIT，见 [LICENSE](LICENSE)。
- 随 Mod 分发的原生库内含：Effekseer（MIT，Effekseer Project）、EffekseerForMultiLanguages 的 Java/SWIG 绑定代码；详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- **原版 AAAParticles 不随本仓库分发**（MIT，作者 ChloePrime），请从作者发布页获取。
- **MobileGlues 不随本仓库分发**，由启动器提供。

## 构建

见 [BUILDING.md](BUILDING.md)。

## Credits

- [AAAParticles](https://github.com/ChloePrime/AAAParticles) by ChloePrime (MIT)
- [Effekseer](https://github.com/effekseer/Effekseer) (MIT)
- [MobileGlues](https://github.com/Swung0x48/MobileGlues) 渲染器
- [MobileGL](https://github.com/MobileGL-Dev/MobileGL) 渲染器
- 验证环境：Zalith Launcher 2（Forge 与 Fabric）、Fold Craft Launcher
