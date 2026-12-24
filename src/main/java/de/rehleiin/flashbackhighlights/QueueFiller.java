package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * When the export window is opened, every highlight scene is added to Flashback's export queue
 * with the export settings you used last. Nothing is rendered until you press Start in the queue.
 */
public final class QueueFiller {
    private static final Logger LOGGER = LoggerFactory.getLogger("Flashback Highlights");

    private QueueFiller() {}

    /** Number of highlight scenes in the open replay, for the menu bar button. */
    public static int highlightScenes() {
        EditorState state = EditorStateManager.getCurrent();
        if (state == null) return 0;
        long read = state.acquireRead();
        try {
            int count = 0;
            for (EditorScene scene : state.getScenes(read)) {
                if (scene.name != null && scene.name.startsWith(SceneBuilder.PREFIX)) count++;
            }
            return count;
        } catch (Throwable t) {
            return 0;
        } finally {
            state.release(read);
        }
    }

    /** Brings the queue up to date and opens Flashback's export queue window. */
    public static void exportAll() {
        try {
            Class.forName("com.moulberry.flashback.editor.ui.windows.ExportQueueWindow").getMethod("open").invoke(null);
        } catch (Throwable t) {
            LOGGER.error("Could not open the export queue", t);
        }
    }

    @SuppressWarnings("unchecked")
    public static void refresh() {
        if (Flashback.isExporting()) return;
        EditorState state = EditorStateManager.getCurrent();
        if (state == null) return;
        try {
            Class<?> window = Class.forName("com.moulberry.flashback.editor.ui.windows.StartExportWindow");
            Class<?> queue = Class.forName("com.moulberry.flashback.exporting.ExportJobQueue");
            List<Object> queued = (List<Object>) queue.getField("queuedJobs").get(null);

            Object config = Flashback.class.getMethod("getConfig").invoke(null);
            Object export = config.getClass().getField("internalExport").get(config);
            boolean maxBitrate = export.getClass().getField("useMaximumBitrate").getBoolean(export);
            String folder = (String) export.getClass().getField("defaultExportPath").get(export);
            Object container = export.getClass().getField("container").get(export);
            String extension = (String) container.getClass().getMethod("extension").invoke(container);
            if (extension == null) extension = "";
            if (!extension.isEmpty() && !extension.startsWith(".")) extension = "." + extension;

            int bitrate = 0;
            if (!maxBitrate) {
                Field bitrateField = window.getDeclaredField("bitrate");
                bitrateField.setAccessible(true);
                Object imString = bitrateField.get(null);
                Class<?> helper = Class.forName("com.moulberry.flashback.editor.ui.ImGuiHelper");
                String text = (String) helper.getMethod("getString", imString.getClass()).invoke(null, imString);
                Method toBitrate = window.getDeclaredMethod("stringToBitrate", String.class);
                toBitrate.setAccessible(true);
                bitrate = (Integer) toBitrate.invoke(null, text);
            }

            Field rangeField = window.getDeclaredField("startEndTick");
            rangeField.setAccessible(true);
            int[] range = (int[]) rangeField.get(null);
            Method build = window.getDeclaredMethod("lambda$createExportSettings$0", config.getClass(), String.class, int.class, String.class);
            build.setAccessible(true);
            Method jobName = null;

            // Replace earlier highlight entries with the current state of the scenes.
            java.util.Iterator<Object> it = queued.iterator();
            while (it.hasNext()) {
                Object job = it.next();
                try {
                    if (jobName == null) jobName = job.getClass().getMethod("name");
                    String name = (String) jobName.invoke(job);
                    if (name != null && name.startsWith(SceneBuilder.PREFIX)) it.remove();
                } catch (Throwable ignored) {
                }
            }

            List<Integer> indices = new ArrayList<>();
            List<String> names = new ArrayList<>();
            List<int[]> ranges = new ArrayList<>();
            int totalTicks = Flashback.getReplayServer().getTotalReplayTicks();
            long read = state.acquireRead();
            try {
                List<EditorScene> scenes = state.getScenes(read);
                for (int i = 0; i < scenes.size(); i++) {
                    EditorScene scene = scenes.get(i);
                    if (scene.name == null || !scene.name.startsWith(SceneBuilder.PREFIX)) continue;
                    indices.add(i);
                    names.add(scene.name);
                    ranges.add(new int[]{SceneBuilder.start(scene), SceneBuilder.end(scene, totalTicks)});
                }
            } finally {
                state.release(read);
            }
            if (indices.isEmpty()) return;

            int originalScene = state.getSceneIndex();
            int originalStart = range[0];
            int originalEnd = range[1];
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            int added = 0;
            try {
                for (int n = 0; n < indices.size(); n++) {
                    long write = state.acquireWrite();
                    try {
                        state.setSceneIndex(indices.get(n), write);
                    } finally {
                        state.release(write);
                    }
                    range[0] = ranges.get(n)[0];
                    range[1] = ranges.get(n)[1];
                    String file = names.get(n).replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_|_$", "") + "_" + stamp + extension;
                    String path = Path.of(folder == null || folder.isBlank() ? "." : folder).resolve(file).toString();
                    Object settings = build.invoke(null, config, names.get(n), bitrate, path);
                    if (settings != null) {
                        queued.add(settings);
                        added++;
                    }
                }
            } finally {
                long write = state.acquireWrite();
                try {
                    state.setSceneIndex(originalScene, write);
                } finally {
                    state.release(write);
                }
                range[0] = originalStart;
                range[1] = originalEnd;
            }
            if (added > 0) infoOverlay(added + " highlight scenes in the export queue (up to date)");
        } catch (Throwable t) {
            LOGGER.error("Could not add highlight scenes to the export queue", t);
        }
    }

    static void infoOverlay(String text) {
        try {
            Class.forName("com.moulberry.flashback.editor.ui.ReplayUI").getMethod("setInfoOverlay", String.class).invoke(null, text);
        } catch (Throwable ignored) {
        }
    }
}
