package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.UUID;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

/** While a POV highlight scene is selected or exported, the replay spectates the recording player. */
public final class PovSpectator {
    private static boolean weSpectate;
    private static long lastCommand;

    /** Moving the replay viewer back to the recording player when a highlight scene points somewhere far away. */
    private static final double NEAR = 48.0 * 48.0;
    private static boolean recentering;
    private static int recenterTicks;
    private static long lastRecenter;

    private PovSpectator() {}

    public static void tick() {
        if (!Flashback.isInReplay()) {
            weSpectate = false;
            recentering = false;
            return;
        }
        if (Flashback.isExporting()) return;
        EditorState state = EditorStateManager.getCurrent();
        boolean pov = isPov(state);
        if (!pov && recenter(state)) return;
        apply(pov, false);
    }

    /**
     * Camera scenes follow the recording player, but the replay only loads what is near the viewer.
     * If the player is out of reach, the viewer briefly jumps to them so the camera can pick them up again.
     */
    private static boolean recenter(EditorState state) {
        Minecraft mc = Minecraft.getInstance();
        ReplayServer server = Flashback.getReplayServer();
        if (mc.player == null || mc.level == null || server == null) {
            recentering = false;
            return false;
        }
        Entity recorder = mc.level.getEntity(server.getLocalPlayerId());
        boolean near = recorder != null && recorder.distanceToSqr(mc.player) <= NEAR;
        long now = System.currentTimeMillis();
        if (recentering) {
            recenterTicks++;
            if (near || recenterTicks > 40) {
                recentering = false;
                lastRecenter = now;
                AbstractClientPlayer spectating = Flashback.getSpectatingPlayer();
                if (spectating != null && recorder != null && spectating.getId() == recorder.getId()) {
                    mc.player.connection.sendCommand("spectate");
                }
            }
            return true;
        }
        if (near || now - lastRecenter < 1500) return false;
        UUID target = highlightTarget(state);
        if (target == null) return false;
        recentering = true;
        recenterTicks = 0;
        lastCommand = now;
        mc.player.connection.sendCommand("spectate " + target);
        return true;
    }

    /** The followed player of the selected highlight camera scene, if one is selected. */
    private static UUID highlightTarget(EditorState state) {
        if (state == null) return null;
        long stamp = state.acquireRead();
        try {
            EditorScene scene = state.getCurrentScene(stamp);
            if (scene == null || scene.name == null || !scene.name.startsWith(SceneBuilder.PREFIX)) return null;
            for (KeyframeTrack track : scene.keyframeTracks) {
                if (track == null || track.keyframesByTick == null) continue;
                for (Keyframe k : track.keyframesByTick.values()) {
                    if (k instanceof TrackEntityKeyframe follow && follow.target != null) return follow.target;
                }
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            state.release(stamp);
        }
    }

    /** Called right before an export starts, with the scene that is about to be exported. */
    public static void beforeExport(EditorState state) {
        apply(isPov(state), true);
    }

    static boolean isPov(EditorState state) {
        if (state == null) return false;
        long stamp = state.acquireRead();
        try {
            EditorScene scene = state.getCurrentScene(stamp);
            return scene != null && scene.name != null && scene.name.startsWith(SceneBuilder.PREFIX)
                && scene.name.endsWith(" - " + CameraStyle.POV.label);
        } catch (Throwable t) {
            return false;
        } finally {
            state.release(stamp);
        }
    }

    private static void apply(boolean pov, boolean force) {
        Minecraft mc = Minecraft.getInstance();
        ReplayServer server = Flashback.getReplayServer();
        if (mc.player == null || mc.level == null || server == null) return;
        Entity recorder = mc.level.getEntity(server.getLocalPlayerId());
        if (recorder == null) return;
        AbstractClientPlayer spectating = Flashback.getSpectatingPlayer();
        boolean following = spectating != null && spectating.getId() == recorder.getId();
        long now = System.currentTimeMillis();
        if (!force && now - lastCommand < 1000) return;
        if (pov && !following) {
            lastCommand = now;
            weSpectate = true;
            mc.player.connection.sendCommand("spectate " + recorder.getUUID());
        } else if (!pov && weSpectate) {
            lastCommand = now;
            weSpectate = false;
            if (following) mc.player.connection.sendCommand("spectate");
        }
    }
}
