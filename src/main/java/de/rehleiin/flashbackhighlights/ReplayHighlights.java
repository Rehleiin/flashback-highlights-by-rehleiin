package de.rehleiin.flashbackhighlights;

import com.mojang.blaze3d.platform.InputConstants;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.ReplayMarker;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.utils.InputHelper;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiIO;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sets a highlight while watching a replay, as if the highlight key (P) had been pressed at that moment of the recording. */
public final class ReplayHighlights {
    private static final Logger LOGGER = LoggerFactory.getLogger("Flashback Highlights");

    /** Two highlights closer together than this would give the same scenes twice. */
    private static final int SAME_SPOT = 20;

    public static KeyMapping key;

    private static long lastRequest;
    private static int pendingTick = -1;
    private static int waitTicks;
    private static int giveUpTicks;

    private ReplayHighlights() {}

    /** Asks for a highlight at the playhead. */
    public static void request() {
        ReplayServer server = Flashback.getReplayServer();
        if (server == null || Flashback.isExporting()) return;
        // The same key press can arrive through the game and through Flashback's editor.
        long now = System.currentTimeMillis();
        if (now - lastRequest < 400) return;
        lastRequest = now;
        int jump = server.jumpToTick;
        if (jump >= 0) pendingTick = jump;
        else pendingTick = ReplayUI.isActive() ? TimelineWindow.getCursorTick() : server.getReplayTick();
        // After a jump, the world needs a moment until the player looks the right way.
        waitTicks = jump >= 0 ? 5 : 0;
        giveUpTicks = 200;
    }

    /** The key does not reach the game while one of Flashback's windows has the focus, so the editor is asked as well. */
    public static void checkEditorKey() {
        if (key == null) return;
        InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(key);
        if (bound.getType() != InputConstants.Type.KEYBOARD) return;
        int imguiKey = InputHelper.sdlScancodeToImguiKey(bound.getValue());
        if (imguiKey < 512) return;
        ImGuiIO io = ImGui.getIO();
        if (io.getWantTextInput() || io.getKeyCtrl() || io.getKeyAlt() || io.getKeySuper()) return;
        if (ImGui.isKeyPressed(imguiKey, false)) request();
    }

    public static void tick() {
        while (key != null && key.consumeClick()) request();
        ReplayServer server = Flashback.getReplayServer();
        if (server == null || !Flashback.isInReplay() || Flashback.isExporting()) {
            pendingTick = -1;
            return;
        }
        if (pendingTick < 0) return;
        if (--giveUpTicks > 0 && (server.jumpToTick >= 0 || waitTicks-- > 0)) return;
        int tick = pendingTick;
        pendingTick = -1;
        try {
            add(server, tick);
        } catch (Throwable t) {
            LOGGER.error("Could not add a highlight at tick {}", tick, t);
            QueueFiller.infoOverlay(I18n.get("flashback_highlights.replay.failed"));
        }
    }

    private static void add(ReplayServer server, int tick) {
        FlashbackMeta meta = server.getMetadata();
        EditorState state = EditorStateManager.getCurrent();
        Entity recorder = recorder(server);
        if (meta == null || meta.replayIdentifier == null || state == null || recorder == null) {
            QueueFiller.infoOverlay(I18n.get("flashback_highlights.replay.no_player"));
            return;
        }
        float yaw = recorder.getYRot();
        int start = SceneBuilder.start(tick);
        int end = SceneBuilder.end(tick, meta.totalTicks);
        int number = 1;
        int added;
        long stamp = state.acquireWrite();
        try {
            List<EditorScene> scenes = state.getScenes(stamp);
            for (EditorScene scene : scenes) {
                int existing = SceneBuilder.number(scene);
                if (existing <= 0) continue;
                number = Math.max(number, existing + 1);
                if (Math.abs(SceneBuilder.start(scene) - start) < SAME_SPOT
                    && Math.abs(SceneBuilder.end(scene, meta.totalTicks) - end) < SAME_SPOT) {
                    QueueFiller.infoOverlay(I18n.get("flashback_highlights.replay.exists", existing));
                    return;
                }
            }
            added = SceneBuilder.addScenes(scenes, number, tick, meta.totalTicks, recorder.getUUID(), yaw);
        } finally {
            state.release(stamp);
        }
        if (added == 0) {
            QueueFiller.infoOverlay(I18n.get("flashback_highlights.replay.no_scenes"));
            return;
        }
        state.markDirty();
        showMarker(meta, tick);
        Directions.rememberReplay(meta.replayIdentifier, tick, yaw);
        QueueFiller.infoOverlay(I18n.get("flashback_highlights.replay.added", number, added));
    }

    /** Markers set in a replay are not part of the replay file, so they are put back whenever it is opened. */
    static void restoreMarkers(FlashbackMeta meta) {
        TreeMap<Integer, Float> saved = Directions.addedInReplay(meta.replayIdentifier);
        if (saved.isEmpty()) return;
        EditorState state = EditorStateManager.get(meta.replayIdentifier);
        long stamp = state.acquireRead();
        try {
            List<EditorScene> scenes = state.getScenes(stamp);
            for (int tick : saved.keySet()) {
                // Deleting all scenes of a highlight also removes its marker.
                for (EditorScene scene : scenes) {
                    if (SceneBuilder.number(scene) > 0 && SceneBuilder.start(scene) <= tick
                        && SceneBuilder.end(scene, meta.totalTicks) >= tick) {
                        showMarker(meta, tick);
                        break;
                    }
                }
            }
        } finally {
            state.release(stamp);
        }
    }

    private static void showMarker(FlashbackMeta meta, int tick) {
        TreeMap<Integer, ReplayMarker> markers = meta.replayMarkers == null ? new TreeMap<>() : new TreeMap<>(meta.replayMarkers);
        markers.putIfAbsent(tick, new ReplayMarker(MarkerType.HIGHLIGHT.colour, null, "Highlight"));
        meta.replayMarkers = markers;
    }

    /** The player who recorded the replay; from the replay server if they are too far away to be loaded. */
    private static Entity recorder(ReplayServer server) {
        int id = server.getLocalPlayerId();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(id) instanceof Player player) return player;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof Player player) return player;
        }
        return null;
    }
}
