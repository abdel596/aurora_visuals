package dev.aurora.visuals;

/** Two-colour animated palettes. */
public enum Theme {
    AURORA("Aurora", 0x5CF2C0, 0x8A5CFF),
    SUNSET("Sunset", 0xFFB347, 0xFF3D7F),
    OCEAN("Ocean", 0x4FD8FF, 0x3A5BFF),
    TOXIC("Toxic", 0xC6FF3D, 0x00C98D),
    SAKURA("Sakura", 0xFFB7D8, 0xB27CFF);

    public final String label;
    public final int a;
    public final int b;

    Theme(String label, int a, int b) {
        this.label = label;
        this.a = a;
        this.b = b;
    }

    public static Theme cur() {
        Theme[] v = values();
        return v[Math.floorMod(Config.theme, v.length)];
    }

    /** 24-bit RGB, smoothly ping-ponging between the two colours as t grows. */
    public int rgb(float t) {
        float u = 0.5f + 0.5f * (float) Math.sin(t * 6.2831853f);
        return Draw.mixRgb(a, b, u);
    }

    /** Opaque ARGB version of {@link #rgb(float)}. */
    public int at(float t) {
        return 0xFF000000 | rgb(t);
    }
}
