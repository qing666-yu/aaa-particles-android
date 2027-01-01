## v1.0.3 — 支持 MobileGL 渲染器

- 支持 MobileGL（DirectVulkan/Magma）渲染器：原生库不再硬链接 `libmobileglues.so`，改为运行时从启动器当前渲染器动态解析 GL 函数；MobileGlues 与 MobileGL 通用
- 修复在 MobileGL 渲染器下误载入旧 MobileGlues、导致 `UnlitAd` 着色器编译失败与启动崩溃的问题
- 重新编译 ARM64 原生库并去除调试符号（约 4.2 MB）
- 两个平台同步更新：`aaa_particles_android-forge-1.20.1-1.0.3.jar`、`aaa_particles_android-fabric-1.20.1-1.0.3.jar`
- 在 Zalith Launcher 2 的 Forge 与 Fabric 实例实测进世界、粒子渲染正常
- 旧版本与旧文件继续保留

### 校验值

见 `sha256sums.txt`。

## v1.0.2 — 兼容 Minecraft 1.20.1 Fabric

- 新增 Minecraft 1.20.1 Fabric 兼容层：`aaa_particles_android-fabric-1.20.1-1.0.2.jar`
- 同样不修改原版 jar；需要原版 AAAParticles Fabric 2.2.3 和 Fabric API
- 修复 Fabric 端初始化顺序问题：原版入口提前调用 `EffekRenderer.init()` 导致 Effekseer 未初始化、创建管理器时崩溃；兼容层现在会检查设备类型并在必要时重新初始化
- 在 Zalith Launcher 2 的 Fabric 实例（Rapid Optimization）实测进世界、粒子渲染正常
- Forge 版保持 1.0.1 不变；旧版本与旧文件继续保留

### 校验值

见 `sha256sums.txt`。

## v1.0.1 — 修复苦力怕爆炸渲染问题

- 修复苦力怕爆炸渲染问题：小爆炸材质的着色器源码改为拼接为单段后再编译，避免 MobileGlues 处理多段 GLSL 源码时触发原生崩溃
- 同步更新内置 ARM64 原生库

### 校验值

见 `sha256sums.txt`。

## v1.0.0 — Android ARM64 兼容层

让 [AAAParticles](https://github.com/ChloePrime/AAAParticles) 能在 Android ARM64 手机（Forge 1.20.1 + MobileGlues）上运行。

### 内容

- `aaa_particles_android-forge-1.20.1-1.0.0.jar`：兼容层 Mod（约 5.7 MB）
- 不修改原版 jar；原版 `aaa_particles-forge-1.20.1-2.2.3.jar` 原样放进 `mods/` 即可

### 已验证

- Zalith Launcher 2（2.9.3）+ MobileGlues 2.0.1：进入世界，原版粒子特效渲染正常（带兼容层出特效，不带则为原版表现）
- FCL：同版本加载成功，启动到主菜单

### 环境要求

- Minecraft 1.20.1 · Forge 47+
- 原版 AAAParticles 2.0.0+（在 1.20.1-2.2.3 上验证）
- Android ARM64，启动器渲染器支持桌面 OpenGL 3（目前仅验证 MobileGlues 2.0.1）

### 已知限制

- 其它渲染器未验证
- 其它原版版本未验证
- 仅 ARM64

### 许可

MIT（本兼容层）。原生库内包含 Effekseer（MIT）与 EffekseerForMultiLanguages 的 Java/SWIG 绑定代码；详情见仓库 `THIRD_PARTY_NOTICES.md`。原版 AAAParticles 与 MobileGlues 不随本仓库分发。

### 校验值

见 `sha256sums.txt`。
