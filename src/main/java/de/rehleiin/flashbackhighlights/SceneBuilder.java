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
            int before = HighlightsConfig.secondsBefore() * 20;
            int after = HighlightsConfig.secondsAfter() * 20;
            int number = 1;
            for (int tick : highlights) {
                int start = Math.max(0, tick - before);
                int end = Math.min(meta.totalTicks, tick + after);
                if (end - start < 20) continue;
                float yaw = Directions.near(directions, tick, 0f);
                for (CameraStyle style : CameraStyle.ALL) {
                    if (!HighlightsConfig.enabled(style)) continue;
                    EditorScene scene = new EditorScene(PREFIX + number + " - " + style.label);
                    if (style.usesTrack()) {
                        KeyframeTrack track = new KeyframeTrack(TrackEntityKeyframeType.INSTANCE);
                        track.customName = style.label;
                        style.fill(track, player, start, end, yaw);
                        scene.keyframeTracks.add(track);
                    }
                    scene.setExportTicks(start, end, meta.totalTicks);
                    scenes.add(scene);
                }
                number++;
            }
            if (scenes.size() > firstNew) state.setSceneIndex(firstNew, stamp);
        } finally {
            state.release(stamp);
        }
        state.markDirty();
    }

    static Keyframe follow(UUID player, TrackingBodyPart part, float yaw, float pitch, double up, double distance) {
        Keyframe k = new TrackEntityKeyframe(player, part, yaw, pitch, new Vector3d(0, up, 0), new Vector3d(0, 0, distance), 0f);
        k.interpolationType(InterpolationType.LINEAR);
        return k;
    }
}
