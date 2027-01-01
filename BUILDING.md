# 构建说明

## 编译兼容层 Mod（Fabric 1.20.1）

- `fabric.mod.json`：id `aaa_particles_android`，入口 `me.dsh.aaaparticles.android.AAAAndroidSupportFabric`，依赖 `fabricloader >=0.14`、`minecraft ~1.20.1`、`aaa_particles >=2.0.0`、`java >=17`
- 用 ECJ 编译 `AAAAndroidSupportFabric`（需要 stub 的 `net.fabricmc.api.ClientModInitializer`），打包内嵌同一份原生库为 `assets/aaa_particles_android/libEffekseerNativeForJava.so`
- 只需要 `fabric.mod.json`、`me/dsh/aaaparticles/android/AAAAndroidSupportFabric.class`、`assets/aaa_particles_android/libEffekseerNativeForJava.so`
- Fabric 适配点：在客户端入口 `onInitializeClient()` 里加载原生库并翻转 `NativePlatform.LINUX_NOT_X64.unsupported=false`，然后检查 `Effekseer.getDeviceType()`；若还不是 `OPENGL`，复位 `EffekRenderer.INIT`（`AtomicBoolean`）再调用 `EffekRenderer.init()`

## 编译兼容层 Mod（Java）

需要 JDK 17+（或 ECJ）。

```bash
# 源目录里附带了一个最小 stub，只有 @Mod 注解，方便脱离 Forge jar 编译
mkdir -p out
javac -d out src/stub/net/minecraftforge/fml/common/Mod.java src/me/dsh/aaaparticles/android/AAAAndroidSupportMod.java
# 或使用 ECJ：
java -jar ecj.jar -17 -nowarn -d out src/stub/net/minecraftforge/fml/common/Mod.java src/me/dsh/aaaparticles/android/AAAAndroidSupportMod.java
```

打包：

- `me/dsh/aaaparticles/android/AAAAndroidSupportMod.class`（不要放入 stub 的 `Mod.class`）
- `assets/aaa_particles_android/libEffekseerNativeForJava.so`（见下）
- `META-INF/mods.toml`（本目录的 `mods.toml`）
- `pack.mcmeta`

## 构建 ARM64 原生库

原生库为 JNI 共享库，面向 Android ARM64，走的是 EffekseerRendererGL 的**桌面 OpenGL 3** 路径。GL 函数**不硬链接** `libmobileglues.so`（否则在 MobileGL 渲染器下会误载入启动器里的旧 MobileGlues，导致着色器编译失败、启动崩溃），而是运行时从启动器当前渲染器（MobileGL 的 `libRendererProxy.so` / MobileGlues 等）动态解析。

- 编译工具：NDK r31-beta1 的 clang（`aarch64-linux-android24-clang++`），C++17，`-O2`
- 源：
  - Effekseer（`Dev/Cpp/Effekseer`、`EffekseerRendererCommon`、`EffekseerRendererGL`、`EffekseerMaterialCompiler`）
  - EffekseerForMultiLanguages：`src/cpp/Core/*.cpp` + `java/dll.cpp`（用 `swig -c++ -java -package Effekseer.swig -o cpp/java/dll.cpp -outdir java/swig/ EffekseerCore.i` 生成）
  - `java/extra_jni.cpp`（新增，导出 `Java_Effekseer_swig_EffekseerCoreJNI_EffekseerManagerCore_1SetCollisionCallback`）
  - 自写 glshim：`glshim/gl_trampolines.S`（83 个 AArch64 GL 跳板，`.hidden`）+ `glshim/gl_loader.c`（按 `SDL_OPENGL_LIBRARY`/`LIB_MESA_NAME`/`POJAVEXEC_EGL`/`SDL_EGL_LIBRARY`/`LIBGL_NAME`/`LIBGL`/`POJAV_GL_LIBRARY` 环境变量、`/proc/self/maps`、`RTLD_DEFAULT` 顺序 dlopen/dlsym 解析 83 个 GL 函数，日志标签 `AAAAndroidGL`）
- 对 Effekseer 的改动：
  - `Dev/Cpp/EffekseerRendererGL/EffekseerRendererGL/GraphicsDevice.cpp` 的 `Shader::Compile()`：将顶点/片段源码的多段字符串各自拼接成单段后再调用 `glShaderSource`（规避 MobileGlues 多段源码在 Adreno 驱动上触发 NULL 指针而崩溃，修复苦力怕小爆炸材质渲染）
- 对 EffekseerForMultiLanguages 的改动：
  - `EffekseerManagerCore.h` 增加 `using RawCollisionCallback = bool(*)(const double*, double*);`（按 AAAParticles 调用约定）以及 `SetCollisionCallbackRaw(RawCollisionCallback)` 方法
- 需要的额外头文件：桌面 GL 头（`GL/gl.h`、`GL/glext.h`、`GL/glcorearb.h`、`KHR/khrplatform.h`，来自 Mesa 的 libgl-dev）
- 链接：`-llog -landroid -ldl -Wl,--no-undefined`（不再链接 `libmobileglues.so`）
- 编译后可用 NDK `llvm-strip --strip-debug` 去掉调试段
- 产物大小：4159544 字节（已去调试符号）。大小被写死在 `AAAAndroidSupportMod.NATIVE_SIZE` 与 Fabric 版的同一常量，重新编译后如大小变化需要同步修改。

（完整 CMakeLists 和补丁没有放进本仓库；以上是能复现的要点。需要的话可以另外补。）
