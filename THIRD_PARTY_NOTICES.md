# Third-Party Notices

本仓库的兼容层代码（`src/`）采用 MIT License（见 `LICENSE`）。随 Release 分发的 jar 内包含一个预编译的 ARM64 原生库 `libEffekseerNativeForJava.so`，其中包含以下第三方组件：

## Effekseer

- 来源：https://github.com/effekseer/Effekseer
- 许可：MIT License（Copyright (c) 2011 Effekseer Project），完整文本见本仓库 `effekseer-LICENSE.txt`
- 使用部分：Effekseer 核心、EffekseerRendererCommon、EffekseerRendererGL、EffekseerMaterialCompiler（OpenGL/GLSL 生成器）

## EffekseerForMultiLanguages

- 来源：https://github.com/effekseer/EffekseerForMultiLanguages
- 该仓库截至 2026-12-27 没有 LICENSE 文件，且未声明许可。本 Mod 的原生库使用了该仓库的 Java/SWIG 绑定代码（`EffekseerBackendCore.cpp`、`EffekseerEffectCore.cpp`、`EffekseerManagerCore.cpp`、SWIG 生成的 `dll.cpp`），并为其补了 `SetCollisionCallback` 的 JNI 导出（`extra_jni.cpp`）。如该仓库后续补充许可，以该仓库许可为准；如不允许再分发，请自行重新编译原生库或使用其它绑定。

## SWIG

- 生成的 JNI 包装代码由 SWIG 4.2.0 生成。

## 原版 AAAParticles

- 来源：https://github.com/ChloePrime/AAAParticles
- 许可：MIT License（Copyright (c) 2024 ChloePrime）
- **不随本仓库分发**；本 Mod 在运行时依赖用户自行安装的原版 jar。

## MobileGlues

- 来源：https://github.com/Swung0x48/MobileGlues
- **不随本仓库分发**；原生库在运行时依赖启动器提供的 `libmobileglues.so`。

## 未包含的内容

- Minecraft 及其 Forge 的代码未包含在本仓库中。
- 原版 AAAParticles 的代码未包含在本仓库中。
