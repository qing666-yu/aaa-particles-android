package me.dsh.aaaparticles.android;

import net.minecraftforge.fml.common.Mod;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Mod("aaa_particles_android")
public class AAAAndroidSupportMod {
    private static final String MOD_ID = "aaa_particles_android";
    private static final String NATIVE_RESOURCE = "assets/aaa_particles_android/libEffekseerNativeForJava.so";
    private static final String NATIVE_DIR = "aaa_particles_android";
    private static final String NATIVE_FILE = "libEffekseerNativeForJava.so";
    private static final long NATIVE_SIZE = 23138408L;

    public AAAAndroidSupportMod() {
        try {
            registerHook();
        } catch (Throwable t) {
            log("Failed to register client setup hook", t);
        }
    }

    private static void log(String msg) {
        System.out.println("[AAAAndroid] " + msg);
        System.out.flush();
        try {
            Object logger = forgeLogger();
            if (logger != null) {
                Class.forName("org.apache.logging.log4j.Logger").getMethod("info", String.class).invoke(logger, msg);
            }
        } catch (Throwable ignored) {
            // 写不进 log4j 就只留 stdout
        }
    }

    private static void log(String msg, Throwable t) {
        System.out.println("[AAAAndroid] " + msg + ": " + t);
        t.printStackTrace(System.out);
        System.out.flush();
        try {
            Object logger = forgeLogger();
            if (logger != null) {
                Class.forName("org.apache.logging.log4j.Logger").getMethod("error", String.class, Throwable.class).invoke(logger, msg, t);
            }
        } catch (Throwable ignored) {
            // 写不进 log4j 就只留 stdout
        }
    }

    private static Object forgeLogger() {
        try {
            Class<?> lm = Class.forName("org.apache.logging.log4j.LogManager");
            return lm.getMethod("getLogger", String.class).invoke(null, "AAAAndroid");
        } catch (Throwable t) {
            return null;
        }
    }

    private static void registerHook() throws Exception {
        Class<?> ctxClass = Class.forName("net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext");
        Object ctx = ctxClass.getMethod("get").invoke(null);
        Object modBus = ctxClass.getMethod("getModEventBus").invoke(ctx);
        Class<?> eventClass = Class.forName("net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent");
        Class<?> priorityClass = Class.forName("net.minecraftforge.eventbus.api.EventPriority");
        Object normal = null;
        for (Object c : priorityClass.getEnumConstants()) {
            if ("NORMAL".equals(String.valueOf(c))) {
                normal = c;
            }
        }
        if (normal == null) {
            throw new IllegalStateException("EventPriority.NORMAL not found");
        }
        Class<?> busInterface = Class.forName("net.minecraftforge.eventbus.api.IEventBus");
        Method add = null;
        for (Method m : busInterface.getMethods()) {
            if (!m.getName().equals("addListener") || m.getParameterCount() != 4) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p[0] == priorityClass && p[1] == boolean.class && p[2] == Class.class && p[3] == Consumer.class) {
                add = m;
                break;
            }
        }
        if (add == null) {
            throw new NoSuchMethodException("IEventBus.addListener(EventPriority, boolean, Class, Consumer)");
        }
        Consumer<Object> listener = event -> {
            try {
                install();
            } catch (Throwable t) {
                log("Native library setup failed; original mod will stay no-op", t);
            }
        };
        add.invoke(modBus, normal, Boolean.FALSE, eventClass, listener);
        log("Client setup hook registered");
    }

    private static void install() throws Throwable {
        String arch = System.getProperty("os.arch", "");
        String os = System.getProperty("os.name", "");
        log("Checking platform os=" + os + " arch=" + arch + " version=" + System.getProperty("os.version", ""));
        if (!"aarch64".equals(arch) && !"arm64".equals(arch)) {
            log("Not aarch64, skipping");
            return;
        }
        ClassLoader cl = AAAAndroidSupportMod.class.getClassLoader();
        Class<?> npClass = Class.forName("mod.chloeprime.aaaparticles.client.installer.NativePlatform", false, cl);
        Object current = npClass.getMethod("current").invoke(null);
        String name = (current instanceof Enum) ? ((Enum<?>) current).name() : String.valueOf(current);
        log("NativePlatform.current = " + name);
        if (!"LINUX_NOT_X64".equals(name)) {
            log("Platform is not LINUX_NOT_X64, skipping");
            return;
        }
        loadNativeLibrary(cl);
        log("Native library loaded");
        Field f = npClass.getDeclaredField("unsupported");
        f.setAccessible(true);
        f.setBoolean(current, false);
        boolean stillUnsupported = (Boolean) npClass.getMethod("isUnsupported").invoke(current);
        if (stillUnsupported) {
            throw new IllegalStateException("Failed to mark LINUX_NOT_X64 as supported");
        }
        log("Enabled AAAParticles on Linux ARM64: LINUX_NOT_X64 unsupported=false");
    }

    private static void loadNativeLibrary(ClassLoader cl) throws Throwable {
        Throwable lastError = null;
        for (File dir : candidateDirs()) {
            File target = null;
            try {
                if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
                    continue;
                }
                if (!dir.canWrite()) {
                    continue;
                }
                target = new File(dir, NATIVE_FILE);
                if (!isComplete(target)) {
                    extract(cl, target);
                }
                log("Trying native library at " + target.getAbsolutePath() + " (" + target.length() + " bytes)");
                System.load(target.getAbsolutePath());
                log("Loaded native library from " + target.getAbsolutePath());
                return;
            } catch (Throwable t) {
                lastError = t;
                log("Cannot load from dir " + dir.getAbsolutePath() + ": " + t);
                if (target != null && target.isFile() && NATIVE_FILE.equals(target.getName())) {
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("No writable native library directory found");
    }

    private static boolean isComplete(File f) {
        if (!f.isFile() || f.length() != NATIVE_SIZE) {
            return false;
        }
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[4];
            return in.read(b) == 4 && b[0] == 0x7f && b[1] == 'E' && b[2] == 'L' && b[3] == 'F';
        } catch (IOException e) {
            return false;
        }
    }

    private static void extract(ClassLoader cl, File target) throws IOException {
        File tmp = new File(target.getParentFile(), NATIVE_FILE + ".tmp");
        try (InputStream in = cl.getResourceAsStream(NATIVE_RESOURCE)) {
            if (in == null) {
                throw new FileNotFoundException("Missing resource " + NATIVE_RESOURCE);
            }
            try (OutputStream out = new FileOutputStream(tmp)) {
                in.transferTo(out);
            }
        }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private static List<File> candidateDirs() {
        List<File> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Set<File> roots = new LinkedHashSet<>();
        String[] values = {
            System.getenv("TMPDIR"),
            System.getenv("TEMP"),
            System.getenv("TMP"),
            System.getenv("XDG_RUNTIME_DIR"),
            System.getenv("MOD_ANDROID_RUNTIME"),
            System.getenv("POJAV_NATIVEDIR"),
            System.getProperty("java.io.tmpdir"),
            System.getProperty("org.lwjgl.system.SharedLibraryExtractPath"),
            System.getProperty("org.lwjgl.librarypath"),
            System.getProperty("java.home")
        };
        for (String v : values) {
            add(out, seen, roots, v);
        }
        String ldp = System.getenv("LD_LIBRARY_PATH");
        if (ldp != null) {
            for (String p : ldp.split(":")) {
                add(out, seen, roots, p);
            }
        }
        String cmdline = readProc("cmdline");
        if (cmdline != null) {
            int n = cmdline.indexOf('\0');
            String name = n >= 0 ? cmdline.substring(0, n) : cmdline;
            int c = name.indexOf(':');
            if (c >= 0) {
                name = name.substring(0, c);
            }
            name = name.trim();
            if (!name.isEmpty() && name.indexOf('/') < 0) {
                add(out, seen, roots, "/data/user/0/" + name);
                add(out, seen, roots, "/data/data/" + name);
            }
        }
        for (String p : mappedDirs()) {
            add(out, seen, roots, p);
        }
        for (File root : roots) {
            for (String sub : new String[]{"cache", "code_cache", "files", "no_backup", "app_runtime_mod", "app_runtime"}) {
                addExact(out, seen, new File(root, sub));
            }
        }
        add(out, seen, roots, System.getProperty("user.dir"));
        return out;
    }

    private static void add(List<File> out, Set<String> seen, Set<File> roots, String path) {
        if (path == null || path.isEmpty()) {
            return;
        }
        File f = new File(path);
        addExact(out, seen, f);
        File root = appRootOf(f.getPath());
        if (root != null) {
            roots.add(root);
        }
    }

    private static void addExact(List<File> out, Set<String> seen, File f) {
        if (f == null) {
            return;
        }
        String key;
        try {
            key = f.getCanonicalPath();
        } catch (IOException e) {
            key = f.getAbsolutePath();
        }
        if (seen.add(key)) {
            out.add(f);
        }
    }

    private static File appRootOf(String path) {
        String[] seg = path.split("/");
        if (seg.length >= 5 && "data".equals(seg[1]) && "user".equals(seg[2]) && seg[3].matches("\\d+")) {
            return new File("/data/user/" + seg[3] + "/" + seg[4]);
        }
        if (seg.length >= 4 && "data".equals(seg[1]) && "data".equals(seg[2])) {
            return new File("/data/data/" + seg[3]);
        }
        return null;
    }

    private static List<String> mappedDirs() {
        List<String> dirs = new ArrayList<>();
        for (String line : readLines("/proc/self/maps")) {
            int idx = line.indexOf('/');
            if (idx < 0) {
                continue;
            }
            String p = line.substring(idx).trim();
            if (p.endsWith(" (deleted)")) {
                p = p.substring(0, p.length() - " (deleted)".length()).trim();
            }
            if (!(p.startsWith("/data/user/") || p.startsWith("/data/data/") || p.startsWith("/data/app/"))) {
                continue;
            }
            int slash = p.lastIndexOf('/');
            if (slash > 0) {
                dirs.add(p.substring(0, slash));
            }
        }
        return dirs;
    }

    private static String readProc(String name) {
        try {
            byte[] bytes = Files.readAllBytes(new File("/proc/self/" + name).toPath());
            return new String(bytes, StandardCharsets.ISO_8859_1);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    private static List<String> readLines(String path) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(new File(path).toPath(), StandardCharsets.ISO_8859_1)) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException | SecurityException e) {
            // 读不到就没有额外候选目录，不影响其它来源
        }
        return lines;
    }
}
