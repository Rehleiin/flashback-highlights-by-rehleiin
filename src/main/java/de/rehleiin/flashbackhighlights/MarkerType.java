package de.rehleiin.flashbackhighlights;

/** Every kind of marker the mod can set, with its colour and default state. */
public final class MarkerType {
    public static final MarkerType HIGHLIGHT = new MarkerType("highlight", 0xFFD54F, true, 0);
    public static final MarkerType VOICE = new MarkerType("voice", 0x55FF55, false, 0);
    public static final MarkerType DAMAGE = new MarkerType("damage", 0xFF5555, false, 5000);
    public static final MarkerType DEATH = new MarkerType("death", 0xAA0000, false, 2000);
    public static final MarkerType ADVANCEMENT = new MarkerType("advancement", 0xFFFF55, false, 0);
    public static final MarkerType BIOME = new MarkerType("biome", 0x55AAFF, false, 0);
    public static final MarkerType BUILDING = new MarkerType("building", 0xFFAA00, false, 60000);
    public static final MarkerType ZOOM = new MarkerType("zoom", 0xAA55FF, false, 3000);

    public static final MarkerType[] ALL = {HIGHLIGHT, VOICE, DAMAGE, DEATH, ADVANCEMENT, BIOME, BUILDING, ZOOM};

    public final String id;
    public final int colour;
    public final boolean defaultOn;
    public final long cooldownMs;
    long lastSet;

    private MarkerType(String id, int colour, boolean defaultOn, long cooldownMs) {
        this.id = id;
        this.colour = colour;
        this.defaultOn = defaultOn;
        this.cooldownMs = cooldownMs;
    }

    public String translationKey() {
        return "flashback_highlights.marker." + id;
    }
}
