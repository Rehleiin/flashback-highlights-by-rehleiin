package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.TrackingBodyPart;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.keyframe.types.TrackEntityKeyframeType;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.ReplayMarker;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3d;

/** When a replay is opened, builds camera scenes around every highlight marker – once per replay. */
public final class SceneBuilder {
    public static final String PREFIX = "Highlight ";

    private static UUID handledReplay;
    private static int waitTicks;

    private SceneBuilder() {}

    public static void tick() {
        if (!Flashback.isInReplay()) {
            handledReplay = null;
            waitTicks = 0;
            return;
        }
        ReplayServer server = Flashback.getReplayServer();
        if (server == null) return;
        FlashbackMeta meta = server.getMetadata();
        if (meta == null || meta.replayIdentifier == null || meta.replayIdentifier.equals(handledReplay)) return;
        if (++waitTicks < 40) return;

        Minecraft mc = Minecraft.getInstance();
        Entity player = mc.level == null ? null : mc.level.getEntity(server.getLocalPlayerId());
        if (player == null) {
            if (waitTicks > 400) handledReplay = meta.replayIdentifier;
            return;
        }
        handledReplay = meta.replayIdentifier;
        try {
            ReplayHighlights.restoreMarkers(meta);
            build(meta, player.getUUID());
        } catch (Throwable ignored) {
        }
    }

    private static void build(FlashbackMeta meta, UUID player) {
        EditorState state = EditorStateManager.getCurrent();
        if (state == null || meta.replayMarkers == null) return;

        List<Integer> highlights = new ArrayList<>();
        for (Map.Entry<Integer, ReplayMarker> e : meta.replayMarkers.entrySet()) {
            ReplayMarker m = e.getValue();
            if (m != null && m.colour() == MarkerType.HIGHLIGHT.colour) highlights.add(e.getKey());
        }
        if (highlights.isEmpty()) return;

        java.util.TreeMap<Integer, Float> directions = Directions.forReplay(meta.replayIdentifier);
        long stamp = state.acquireWrite();
        try {
            List<EditorScene> scenes = state.getScenes(stamp);
            int firstNew = scenes.size();
            for (EditorScene scene : scenes) {
                if (scene.name != null && scene.name.startsWith(PREFIX)) return;
            }
            int number = 1;
            for (int tick : highlights) {
                if (end(tick, meta.totalTicks) - start(tick) < 20) continue;
                addScenes(scenes, number, tick, meta.totalTicks, player, Directions.near(directions, tick, 0f));
                number++;
            }
            if (scenes.size() > firstNew) state.setSceneIndex(firstNew, stamp);
        } finally {
            state.release(stamp);
        }
        state.markDirty();
    }

    /** Adds one scene per enabled camera around a highlight and returns how many were added. */
    static int addScenes(List<EditorScene> scenes, int number, int tick, int totalTicks, UUID player, float yaw) {
        int start = start(tick);
        int end = end(tick, totalTicks);
        if (end - start < 20) return 0;
        int added = 0;
        for (CameraStyle style : CameraStyle.ALL) {
            if (!HighlightsConfig.enabled(style)) continue;
            EditorScene scene = new EditorScene(PREFIX + number + " - " + style.label);
            if (style.usesTrack()) {
                KeyframeTrack track = new KeyframeTrack(TrackEntityKeyframeType.INSTANCE);
                track.customName = style.label;
                style.fill(track, player, start, end, yaw);
                scene.keyframeTracks.add(track);
            }
            scene.setExportTicks(start, end, totalTicks);
            scenes.add(scene);
            added++;
        }
        return added;
    }

    static int start(int tick) {
        return Math.max(0, tick - HighlightsConfig.secondsBefore() * 20);
    }

    static int end(int tick, int totalTicks) {
        return Math.min(totalTicks, tick + HighlightsConfig.secondsAfter() * 20);
    }

    /** Flashback stores -1 when a scene covers the whole replay. */
    static int start(EditorScene scene) {
        return Math.max(0, scene.exportStartTicks);
    }

    static int end(EditorScene scene, int totalTicks) {
        return scene.exportEndTicks < 0 ? totalTicks : scene.exportEndTicks;
    }

    /** The number of the highlight a scene belongs to, or 0 if it is not a highlight scene. */
    static int number(EditorScene scene) {
        if (scene.name == null || !scene.name.startsWith(PREFIX)) return 0;
        int end = PREFIX.length();
        while (end < scene.name.length() && Character.isDigit(scene.name.charAt(end))) end++;
        try {
            return Integer.parseInt(scene.name.substring(PREFIX.length(), end));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static Keyframe follow(UUID player, TrackingBodyPart part, float yaw, float pitch, double up, double distance) {
        Keyframe k = new TrackEntityKeyframe(player, part, yaw, pitch, new Vector3d(0, up, 0), new Vector3d(0, 0, distance), 0f);
        k.interpolationType(InterpolationType.LINEAR);
        return k;
    }
}
