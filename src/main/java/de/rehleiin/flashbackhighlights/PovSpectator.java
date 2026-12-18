package de.rehleiin.flashbackhighlights;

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

    private PovSpectator() {}

    public static void tick() {
        if (!Flashback.isInReplay()) {
            weSpectate = false;
            return;
        }
        if (Flashback.isExporting()) return;
        apply(isPov(EditorStateManager.getCurrent()), false);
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
