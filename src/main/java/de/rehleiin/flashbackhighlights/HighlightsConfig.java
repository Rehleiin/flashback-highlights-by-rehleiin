package de.rehleiin.flashbackhighlights;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class HighlightsConfig {
    private static final Map<String, Boolean> ENABLED = new HashMap<>();
    private static boolean loaded;
    private static int before = 10;
    private static int after = 5;
    private static boolean autoQueue = true;

    private HighlightsConfig() {}

    public static boolean enabled(MarkerType type) {
        ensure();
        Boolean on = ENABLED.get(type.id);
        return on != null ? on : type.defaultOn;
    }

    public static boolean enabled(CameraStyle style) {
        ensure();
        Boolean on = ENABLED.get("camera_" + style.id);
        return on != null ? on : style.defaultOn;
    }

    public static void set(CameraStyle style, boolean on) {
        ensure();
        ENABLED.put("camera_" + style.id, on);
        save();
    }

    public static boolean autoQueue() { ensure(); return autoQueue; }
    public static void setAutoQueue(boolean v) { ensure(); autoQueue = v; save(); }
    public static int secondsBefore() { ensure(); return before; }
    public static int secondsAfter() { ensure(); return after; }
    public static void setSecondsBefore(int v) { ensure(); before = v; save(); }
    public static void setSecondsAfter(int v) { ensure(); after = v; save(); }

    public static void set(MarkerType type, boolean on) {
        ensure();
        ENABLED.put(type.id, on);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("flashback-highlights.properties");
    }

    private static void save() {
        Properties p = new Properties();
        for (MarkerType t : MarkerType.ALL) p.setProperty(t.id, Boolean.toString(enabled(t)));
        for (CameraStyle c : CameraStyle.ALL) p.setProperty("camera_" + c.id, Boolean.toString(enabled(c)));
        p.setProperty("seconds_before", Integer.toString(before));
        p.setProperty("seconds_after", Integer.toString(after));
        p.setProperty("auto_queue", Boolean.toString(autoQueue));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Flashback Highlights: which markers are set while recording");
        } catch (IOException ignored) {}
    }

    private static int readInt(java.util.Properties p, String key, int fallback) {
        try {
            int v = Integer.parseInt(p.getProperty(key, "").trim());
            return Math.max(1, Math.min(60, v));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static synchronized void ensure() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (Files.exists(f)) {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f)) { p.load(r); } catch (IOException ignored) {}
            for (MarkerType t : MarkerType.ALL) {
                String v = p.getProperty(t.id);
                if (v != null) ENABLED.put(t.id, "true".equalsIgnoreCase(v.trim()));
            }
            for (CameraStyle c : CameraStyle.ALL) {
                String v = p.getProperty("camera_" + c.id);
                if (v != null) ENABLED.put("camera_" + c.id, "true".equalsIgnoreCase(v.trim()));
            }
            before = readInt(p, "seconds_before", 10);
            after = readInt(p, "seconds_after", 5);
            autoQueue = !"false".equalsIgnoreCase(p.getProperty("auto_queue", "true").trim());
        }
        save();
    }
}
