package de.rehleiin.flashbackhighlights;

import com.moulberry.flashback.combo_options.TrackingBodyPart;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.TreeMap;
import java.util.UUID;

/** The camera moves the mod can build around a highlight. */
public final class CameraStyle {
    public static final CameraStyle POV = new CameraStyle("pov", "POV", true);
    public static final CameraStyle ORBIT = new CameraStyle("orbit", "Orbit", true);
    public static final CameraStyle SIDE = new CameraStyle("side", "Side", true);
    public static final CameraStyle DRONE = new CameraStyle("drone", "Drone", false);

    public static final CameraStyle[] ALL = {POV, ORBIT, SIDE, DRONE};

    public final String id;
    public final String label;
    public final boolean defaultOn;

    private CameraStyle(String id, String label, boolean defaultOn) {
        this.id = id;
        this.label = label;
        this.defaultOn = defaultOn;
    }

    public String translationKey() {
        return "flashback_highlights.camera." + id;
    }

    /** POV has no camera track: the replay spectates the player instead. */
    boolean usesTrack() {
        return this != POV;
    }

    void fill(KeyframeTrack track, UUID player, int start, int end, float yaw) {
        TreeMap<Integer, Keyframe> keys = track.keyframesByTick;
        if (this == ORBIT) {
            keys.put(start, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw - 60f, 18f, 1.0, 5.5));
            keys.put(end, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw + 60f, 18f, 1.0, 5.5));
        } else if (this == SIDE) {
            keys.put(start, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw + 90f, 4f, 1.1, 3.2));
            keys.put(end, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw + 90f, 4f, 1.1, 3.2));
        } else if (this == DRONE) {
            keys.put(start, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw, 50f, 1.0, 24.0));
            keys.put(end, SceneBuilder.follow(player, TrackingBodyPart.ROOT, yaw + 40f, 25f, 1.0, 7.0));
        }
    }

    private static Keyframe eased(Keyframe k) {
        k.interpolationType(InterpolationType.EASE_IN_OUT);
        return k;
    }
}
