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
