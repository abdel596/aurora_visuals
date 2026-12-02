package dev.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** All 2D overlay elements. */
public final class Hud {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final int PANEL = 0xD90A0C12;

    /** Crosshair hit animation, 1 -> 0. */
    static float hit;
    /** Full-screen flash after a kill, 1 -> 0. */
    static float killFlash;
    /** Seconds since start, drives colour animation. */
    static float time;
    static float speed;

    private static LivingEntity target;
    private static long targetTime;
    private static float targetAppear;
    private static float hpAnim;
    private static float hpTrail;
    private static long lastNs = System.nanoTime();

    private Hud() {}

    // ------------------------------------------------------------------ events

    public static void onHit(LivingEntity le) {
        hit = 1f;
        if (le == null) return;
        if (le != target) {
            target = le;
            float r = ratio(le);
            hpAnim = r;
            hpTrail = r;
        }
        targetTime = System.currentTimeMillis();
    }

    public static void onKill() {
        killFlash = 1f;
        hit = 1f;
    }

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        double dx = p.getX() - p.prevX;
        double dz = p.getZ() - p.prevZ;
        float bps = (float) Math.sqrt(dx * dx + dz * dz) * 20f;
        speed += (bps - speed) * 0.25f;
    }

    // ------------------------------------------------------------------ render

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1.0e9f);
        lastNs = now;
        time += dt;
        hit = Math.max(0f, hit - dt * 2.6f);
        killFlash = Math.max(0f, killFlash - dt * 2.2f);
        for (Feature f : Feature.values()) {
            float goal = f.on() ? 1f : 0f;
            f.slide += (goal - f.slide) * Math.min(1f, dt * 9f);
            if (Math.abs(goal - f.slide) < 0.005f) f.slide = goal;
        }

        TextRenderer tr = mc.textRenderer;
        int sw = c.getScaledWindowWidth();
        int sh = c.getScaledWindowHeight();

        if (Feature.VIGNETTE.on()) vignette(c, sw, sh, mc);

        int y = 6;
        if (Feature.WATERMARK.on()) y += watermark(c, tr, mc, y) + 4;
        if (Feature.INFO.on()) info(c, tr, mc, y);
        if (Feature.ARRAYLIST.slide > 0.01f) arraylist(c, tr, sw);
        if (Feature.TARGET_HUD.on()) targetHud(c, tr, sw, sh, dt);
        if (Feature.HIT_MARKER.on()) hitMarker(c, sw, sh);
    }

    // ------------------------------------------------------------------ watermark

    private static int watermark(DrawContext c, TextRenderer tr, MinecraftClient mc, int y) {
        String brand = "Aurora";
        String rest = "  " + mc.getCurrentFps() + " fps   " + ping(mc) + " ms   " + TIME.format(LocalTime.now());
        int bw = tr.getWidth(brand);
        int rw = tr.getWidth(rest);
        int x = 6;
        int w = bw + rw + 12;
        int h = 17;
        Theme th = Theme.cur();
        Draw.glow(c, x, y, w, h, 4, th.at(time * 0.3f), 0.45f);
        Draw.rrect(c, x, y, w, h, 4, PANEL);
        Draw.gradText(c, tr, brand, x + 6, y + 4, time * 0.6f, 1f);
        Draw.text(c, tr, rest, x + 6 + bw, y + 4, 0xFFB8BFD0, false);
        Draw.hgrad(c, x + 4, y + h - 2, w - 8, 1, th.at(time * 0.3f), th.at(time * 0.3f + 0.4f));
        return h;
    }

    private static int ping(MinecraftClient mc) {
        if (mc.player == null || mc.getNetworkHandler() == null) return 0;
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    // ------------------------------------------------------------------ info panel

    private static void info(DrawContext c, TextRenderer tr, MinecraftClient mc, int y) {
        ClientPlayerEntity p = mc.player;
        String[][] rows = {
                {"XYZ", (int) Math.floor(p.getX()) + "  " + (int) Math.floor(p.getY()) + "  " + (int) Math.floor(p.getZ())},
                {"SPD", String.format(Locale.ROOT, "%.1f b/s", speed)},
                {"DIR", facing(p)},
                {"BIO", biome(mc)}
        };
        int maxV = 0;
        for (String[] r : rows) maxV = Math.max(maxV, tr.getWidth(r[1]));
        int x = 6;
        int labelW = 26;
        int w = 8 + labelW + maxV + 8;
        int h = 6 + rows.length * 11;
        Theme th = Theme.cur();
        Draw.glow(c, x, y, w, h, 4, th.at(time * 0.3f + 0.2f), 0.3f);
        Draw.rrect(c, x, y, w, h, 4, PANEL);
        for (int i = 0; i < rows.length; i++) {
            int ry = y + 4 + i * 11;
            Draw.text(c, tr, rows[i][0], x + 6, ry, th.at(time * 0.4f + i * 0.1f), false);
            Draw.text(c, tr, rows[i][1], x + 6 + labelW, ry, 0xFFE6E9F2, false);
        }
    }

    private static String facing(ClientPlayerEntity p) {
        String s = p.getHorizontalFacing().asString();
        String name = s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
        return name + " " + (int) MathHelper.wrapDegrees(p.getYaw()) + "°";
    }

    private static String biome(MinecraftClient mc) {
        return mc.world.getBiome(mc.player.getBlockPos())
                .getKey()
                .map(k -> k.getValue().getPath().replace('_', ' '))
                .orElse("unknown");
    }

    // ------------------------------------------------------------------ module list

    private static void arraylist(DrawContext c, TextRenderer tr, int sw) {
        List<Feature> list = new ArrayList<>();
        for (Feature f : Feature.values()) if (f.slide > 0.01f) list.add(f);
        list.sort(Comparator.comparingInt((Feature f) -> tr.getWidth(f.label)).reversed());

        float y = 6f;
        int idx = 0;
        for (Feature f : list) {
            float s = Draw.ease(f.slide);
            int tw = tr.getWidth(f.label);
            int w = tw + 11;
            int h = 12;
            int x = Math.round(sw - (w + 6) * s);
            int yy = Math.round(y);
            int accent = Theme.cur().at(time * 0.5f + idx * 0.12f);
            Draw.rrect(c, x, yy, w, h - 1, 2, Draw.a(PANEL, s));
            c.fill(x + w - 2, yy, x + w, yy + h - 1, Draw.a(accent, s));
            Draw.text(c, tr, f.label, x + 4, yy + 2, Draw.a(accent, s), false);
            y += h * s;
            idx++;
        }
    }

    // ------------------------------------------------------------------ target card

    private static float ratio(LivingEntity e) {
        return MathHelper.clamp(e.getHealth() / Math.max(1f, e.getMaxHealth()), 0f, 1f);
    }

    private static void targetHud(DrawContext c, TextRenderer tr, int sw, int sh, float dt) {
        boolean show = target != null && System.currentTimeMillis() - targetTime < 3500;
        targetAppear += ((show ? 1f : 0f) - targetAppear) * Math.min(1f, dt * 9f);
        if (targetAppear < 0.03f || target == null) return;

        float al = targetAppear;
        float r = ratio(target);
        hpAnim += (r - hpAnim) * Math.min(1f, dt * 12f);
        hpTrail += (r - hpTrail) * Math.min(1f, dt * 2.4f);

        int w = 136;
        int h = 40;
        int x = sw / 2 + 36;
        int y = sh / 2 + 24 + (int) ((1f - Draw.ease(al)) * 10f);
        Theme th = Theme.cur();

        Draw.glow(c, x, y, w, h, 5, th.at(time * 0.35f), 0.4f * al);
        Draw.rrect(c, x, y, w, h, 5, Draw.a(PANEL, al));

        // head / avatar
        int hx = x + 7;
        int hy = y + 7;
        if (target instanceof AbstractClientPlayerEntity pl) {
            PlayerSkinDrawer.draw(c, pl.getSkinTextures(), hx, hy, 26);
        } else {
            Draw.rrect(c, hx, hy, 26, 26, 5, Draw.a(th.at(time * 0.3f), al * 0.85f));
            String ini = target.getName().getString();
            ini = ini.isEmpty() ? "?" : ini.substring(0, 1).toUpperCase(Locale.ROOT);
            Draw.scaledText(c, tr, ini, hx + 8, hy + 5, 1.6f, Draw.a(0xFF0A0C12, al), false);
        }

        int tx = x + 39;
        String name = tr.trimToWidth(target.getName().getString(), w - 46);
        Draw.text(c, tr, name, tx, y + 7, Draw.a(0xFFF2F4FA, al), true);
        Draw.text(c, tr, String.format(Locale.ROOT, "%.1f HP", target.getHealth()), tx, y + 18,
                Draw.a(0xFF9AA3B8, al), false);

        // health bar
        int bw = w - 39 - 8;
        int by = y + 30;
        Draw.rrect(c, tx, by, bw, 5, 2, Draw.a(0xFF1B2030, al));
        int trailW = Math.round(bw * hpTrail);
        if (trailW > 0) Draw.rrect(c, tx, by, trailW, 5, 2, Draw.a(0xFFFFFFFF, al * 0.35f));
        int fillW = Math.round(bw * hpAnim);
        if (fillW > 0) {
            int c1 = hpAnim < 0.3f ? 0xFFFF5468 : th.at(time * 0.4f);
            int c2 = hpAnim < 0.3f ? 0xFFFF9A5C : th.at(time * 0.4f + 0.35f);
            Draw.hgrad(c, tx, by, fillW, 5, Draw.a(c1, al), Draw.a(c2, al));
        }
    }

    // ------------------------------------------------------------------ hit marker

    private static void hitMarker(DrawContext c, int sw, int sh) {
        if (hit <= 0.01f) return;
        float p = 1f - hit;
        boolean kill = killFlash > 0.3f;
        int col = kill ? 0xFFFF4D5E : 0xFFFFFFFF;
        int gap = 3 + (int) (p * 7f);
        int len = 5;
        int cc = Draw.a(col, hit);

        var m = c.getMatrices();
        m.push();
        m.translate(sw / 2f, sh / 2f, 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45f + p * 20f));
        c.fill(gap, -1, gap + len, 1, cc);
        c.fill(-gap - len, -1, -gap, 1, cc);
        c.fill(-1, gap, 1, gap + len, cc);
        c.fill(-1, -gap - len, 1, -gap, cc);
        m.pop();

        int accent = Draw.a(Theme.cur().at(time), hit * 0.9f);
        int n = 20;
        float rad = 7f + p * 16f;
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2 * i / n;
            int px = Math.round(sw / 2f + (float) Math.cos(ang) * rad);
            int py = Math.round(sh / 2f + (float) Math.sin(ang) * rad);
            c.fill(px, py, px + 2, py + 2, accent);
        }
    }

    // ------------------------------------------------------------------ vignette

    private static void vignette(DrawContext c, int sw, int sh, MinecraftClient mc) {
        float hp = mc.player.getHealth();
        boolean low = hp <= 6f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * (low ? 6f : 1.2f));
        int col;
        float amt;
        if (low) {
            col = 0xFFE0243C;
            amt = 0.22f + 0.22f * pulse;
        } else {
            col = Theme.cur().at(time * 0.15f);
            amt = 0.10f + 0.04f * pulse;
        }
        if (mc.player.hurtTime > 0) {
            float hurt = mc.player.hurtTime / 10f;
            col = Draw.mixArgb(col, 0xFFFF2A3F, hurt);
            amt = Math.max(amt, hurt * 0.35f);
        }

        int edge = Math.max(24, sh / 7);
        int strong = Draw.a(col, amt);
        int none = Draw.a(col, 0f);
        c.fillGradient(0, 0, sw, edge, strong, none);
        c.fillGradient(0, sh - edge, sw, sh, none, strong);

        int ew = Math.max(24, sw / 9);
        for (int i = 0; i < ew; i++) {
            float f = 1f - i / (float) ew;
            int cc = Draw.a(col, amt * f * f);
            c.fill(i, 0, i + 1, sh, cc);
            c.fill(sw - 1 - i, 0, sw - i, sh, cc);
        }

        if (killFlash > 0.01f) c.fill(0, 0, sw, sh, Draw.a(0xFFFFFFFF, killFlash * 0.14f));
    }
}
