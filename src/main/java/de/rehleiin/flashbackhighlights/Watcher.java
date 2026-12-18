package de.rehleiin.flashbackhighlights;

import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/** Runs every client tick while recording and turns what happens into markers. */
public final class Watcher {
    public static KeyMapping highlightKey;

    private static volatile long lastVoiceMillis;
    private static volatile int voiceSegment;
    private static int markedVoiceSegment;

    private static float lastHealth = -1;
    private static boolean wasDead;

    private static String currentBiome;
    private static String markedBiome;
    private static long biomeSince;

    private static final long[] placements = new long[8];
    private static int placementIndex;

    private static boolean zoomTried;
    private static Method zoomActive;
    private static boolean wasZooming;

    private Watcher() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (highlightKey != null) {
            boolean pressed = false;
            while (highlightKey.consumeClick()) pressed = true;
            if (pressed && Markers.set(MarkerType.HIGHLIGHT, "Highlight")) {
                Markers.showOverlay("\u2605 Highlight");
                if (mc.player != null) Directions.remember(mc.player.getYRot());
            }
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !Markers.recording()) {
            lastHealth = -1;
            wasDead = false;
            currentBiome = null;
            return;
        }
        long now = System.currentTimeMillis();

        int segment = voiceSegment;
        if (segment != markedVoiceSegment && now - lastVoiceMillis < 1000) {
            markedVoiceSegment = segment;
            Markers.set(MarkerType.VOICE, "Voice");
        }

        float health = player.getHealth();
        if (lastHealth >= 0 && health < lastHealth - 0.01f && health > 0) Markers.set(MarkerType.DAMAGE, "Hit");
        lastHealth = health;
        boolean dead = player.isDeadOrDying();
        if (dead && !wasDead) Markers.set(MarkerType.DEATH, "Death");
        wasDead = dead;

        if (HighlightsConfig.enabled(MarkerType.BIOME)) {
            String biome = biomeName(mc);
            if (biome != null) {
                if (!biome.equals(currentBiome)) {
                    currentBiome = biome;
                    biomeSince = now;
                } else if (now - biomeSince > 3000 && !biome.equals(markedBiome)) {
                    if (markedBiome == null) {
                        markedBiome = biome;
                    } else if (Markers.set(MarkerType.BIOME, prettyBiome(biome))) {
                        markedBiome = biome;
                    }
                }
            }
        }

        if (HighlightsConfig.enabled(MarkerType.ZOOM)) {
            boolean zooming = zooming();
            if (zooming && !wasZooming) Markers.set(MarkerType.ZOOM, "Zoom");
            wasZooming = zooming;
        }
    }

    /** A new voice segment starts after at least 4 seconds of silence. */
    public static void onOwnVoice() {
        long now = System.currentTimeMillis();
        if (now - lastVoiceMillis > 4000) voiceSegment++;
        lastVoiceMillis = now;
    }

    public static void onBlockPlaced() {
        long now = System.currentTimeMillis();
        placements[placementIndex] = now;
        placementIndex = (placementIndex + 1) % placements.length;
        for (long t : placements) if (t == 0 || now - t > 20000) return;
        Markers.set(MarkerType.BUILDING, "Building");
    }

    private static String biomeName(Minecraft mc) {
        try {
            Holder<Biome> holder = mc.level.getBiome(mc.player.blockPosition());
            return holder == null ? null : holder.getRegisteredName();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String prettyBiome(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder out = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    private static boolean zooming() {
        if (!zoomTried) {
            zoomTried = true;
            try {
                zoomActive = Class.forName("mix.cinematiczoom.ZoomManager").getMethod("isZoomActive");
            } catch (Throwable t) {
                zoomActive = null;
            }
        }
        if (zoomActive == null) return false;
        try {
            return (Boolean) zoomActive.invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }
}
