package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.Recorder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/** Remembers which way you were looking when you marked a highlight, so cameras can line up with it. */
public final class Directions {
    private static Field metadataField;
    private static Field ticksField;

    private Directions() {}

    public static void remember(float yaw) {
        try {
            Recorder recorder = Flashback.RECORDER;
            if (recorder == null) return;
            if (metadataField == null) {
                metadataField = Recorder.class.getDeclaredField("metadata");
                metadataField.setAccessible(true);
                ticksField = Recorder.class.getDeclaredField("writtenTicks");
                ticksField.setAccessible(true);
            }
            FlashbackMeta meta = (FlashbackMeta) metadataField.get(recorder);
            int tick = ticksField.getInt(recorder);
            if (meta == null || meta.replayIdentifier == null) return;
            Path file = file(meta.replayIdentifier);
            Properties p = load(file);
            p.setProperty(Integer.toString(tick), Float.toString(yaw));
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                p.store(w, "Flashback Highlights: view direction per highlight tick");
            }
        } catch (Throwable ignored) {
        }
    }

    public static TreeMap<Integer, Float> forReplay(UUID replay) {
        TreeMap<Integer, Float> out = new TreeMap<>();
        Properties p = load(file(replay));
        for (Map.Entry<Object, Object> e : p.entrySet()) {
            try {
                out.put(Integer.parseInt(e.getKey().toString()), Float.parseFloat(e.getValue().toString()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static float near(TreeMap<Integer, Float> map, int tick, float fallback) {
        Map.Entry<Integer, Float> lo = map.floorEntry(tick);
        Map.Entry<Integer, Float> hi = map.ceilingEntry(tick);
        Map.Entry<Integer, Float> best = lo;
        if (hi != null && (best == null || hi.getKey() - tick < tick - best.getKey())) best = hi;
        if (best == null || Math.abs(best.getKey() - tick) > 10) return fallback;
        return best.getValue();
    }

    private static Path file(UUID replay) {
        return FabricLoader.getInstance().getConfigDir().resolve("flashback-highlights").resolve(replay + ".properties");
    }

    private static Properties load(Path file) {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) { p.load(r); } catch (IOException ignored) {}
        }
        return p;
    }
}
