package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.record.Recorder;
import com.moulberry.flashback.record.ReplayMarker;

/** Sets markers in the Flashback recording that is currently running. */
public final class Markers {
    public static volatile long overlayUntil;
    public static volatile String overlayText;

    private Markers() {}

    public static boolean recording() {
        Recorder recorder = Flashback.RECORDER;
        return recorder != null && !recorder.isPaused();
    }

    public static boolean set(MarkerType type, String description) {
        if (!HighlightsConfig.enabled(type)) return false;
        Recorder recorder = Flashback.RECORDER;
        if (recorder == null || recorder.isPaused()) return false;
        long now = System.currentTimeMillis();
        if (type.cooldownMs > 0 && now - type.lastSet < type.cooldownMs) return false;
        type.lastSet = now;
        try {
            recorder.addMarker(new ReplayMarker(type.colour, null, description));
        } catch (Throwable t) {
            return false;
        }
        return true;
    }

    public static void showOverlay(String text) {
        overlayText = text;
        overlayUntil = System.currentTimeMillis() + 1200;
    }
}
