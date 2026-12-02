package dev.aurora.visuals;

/** Every toggleable visual. Order here is the order in the menu (3 columns x 4 rows). */
public enum Feature {
    WATERMARK("Watermark", "Name, FPS, ping, time", true),
    INFO("Info panel", "Coords, speed, biome", true),
    ARRAYLIST("Module list", "Active features list", true),
    TARGET_HUD("Target HUD", "Card for your target", true),
    HIT_MARKER("Hit marker", "Crosshair hit effect", true),
    VIGNETTE("Pulse vignette", "Reactive screen glow", true),
    JUMP_CIRCLE("Jump circles", "Rings when you jump", true),
    HIT_BURST("Hit burst", "Sparks when you hit", true),
    KILL_FX("Kill effect", "Burst when target dies", true),
    TRAIL("Trail", "Glowing movement trail", true),
    HALO("Halo", "Ring above your head", false),
    ORBITS("Orbs", "Orbs circling you", false);

    public final String label;
    public final String desc;
    public boolean enabled;
    /** 0..1 animation value used by the module list slide-in. */
    public float slide;

    Feature(String label, String desc, boolean def) {
        this.label = label;
        this.desc = desc;
        this.enabled = def;
    }

    public boolean on() {
        return enabled;
    }
}
