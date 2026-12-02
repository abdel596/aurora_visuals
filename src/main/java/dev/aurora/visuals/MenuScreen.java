package dev.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Animated settings menu (opens with Right Shift by default). */
public class MenuScreen extends Screen {
    private static final int PW = 372;
    private static final int PH = 246;
    private static final int CW = 112;
    private static final int CH = 34;
    private static final int SWATCH_W = 40;
    private static final int SWATCH_H = 12;

    private float open;
    private float time;
    private long lastNs = System.nanoTime();
    private final float[] knob = new float[Feature.values().length];
    private final float[] hov = new float[Feature.values().length];
    private final float[] themeHov = new float[Theme.values().length];

    public MenuScreen() {
        super(Text.literal("Aurora"));
        Feature[] fs = Feature.values();
        for (int i = 0; i < fs.length; i++) knob[i] = fs[i].enabled ? 1f : 0f;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static int cardX(int i) {
        return 10 + (i % 3) * 120;
    }

    private static int cardY(int i) {
        return 46 + (i / 3) * 42;
    }

    private static int swatchX(int i) {
        return 62 + i * 46;
    }

    private static final int SWATCH_Y = 213;

    private float curScale() {
        float fit = Math.min(1f, Math.min(width / (PW + 20f), height / (PH + 20f)));
        return fit * (0.94f + 0.06f * Draw.ease(open));
    }

    private double lx(double mx) {
        return (mx - width / 2.0) / curScale() + PW / 2.0;
    }

    private double ly(double my) {
        return (my - height / 2.0) / curScale() + PH / 2.0;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1.0e9f);
        lastNs = now;
        time += dt;
        open += (1f - open) * Math.min(1f, dt * 10f);
        float al = Draw.ease(open);
        Theme th = Theme.cur();
        TextRenderer tr = this.textRenderer;

        // backdrop
        c.fillGradient(0, 0, width, height, Draw.a(0xFF05060B, al * 0.60f), Draw.a(th.at(time * 0.1f), al * 0.30f));

        float s = curScale();
        var m = c.getMatrices();
        m.push();
        m.translate(width / 2f, height / 2f, 0f);
        m.scale(s, s, 1f);
        m.translate(-PW / 2f, -PH / 2f, 0f);

        double mx = lx(mouseX);
        double my = ly(mouseY);

        // panel
        Draw.glow(c, 0, 0, PW, PH, 8, th.at(time * 0.25f), 0.55f * al);
        Draw.rrect(c, 0, 0, PW, PH, 8, Draw.a(0xFF0B0D15, al * 0.96f));
        Draw.hgrad(c, 12, 0, PW - 24, 1, Draw.a(th.at(time * 0.3f), al), Draw.a(th.at(time * 0.3f + 0.4f), al));

        // header
        int tx = 14;
        var hm = c.getMatrices();
        hm.push();
        hm.translate(tx, 10, 0f);
        hm.scale(1.6f, 1.6f, 1f);
        Draw.gradText(c, tr, "AURORA", 0, 0, time * 0.6f, al);
        hm.pop();
        Draw.scaledText(c, tr, "visuals  |  fabric 1.21.4", 15, 29, 0.8f, Draw.a(0xFF7C859C, al), false);

        int active = 0;
        for (Feature f : Feature.values()) if (f.enabled) active++;
        String cnt = active + "/" + Feature.values().length + " active";
        Draw.text(c, tr, cnt, PW - 14 - tr.getWidth(cnt), 16, Draw.a(th.at(time * 0.4f), al), false);

        // cards
        Feature[] fs = Feature.values();
        for (int i = 0; i < fs.length; i++) {
            Feature f = fs[i];
            int cx = cardX(i);
            int cy = cardY(i);
            boolean hover = in(mx, my, cx, cy, CW, CH);
            hov[i] += ((hover ? 1f : 0f) - hov[i]) * Math.min(1f, dt * 14f);
            knob[i] += ((f.enabled ? 1f : 0f) - knob[i]) * Math.min(1f, dt * 14f);
            float k = knob[i];

            if (k > 0.05f) Draw.glow(c, cx, cy, CW, CH, 5, th.at(time * 0.3f + i * 0.07f), 0.30f * k * al);
            Draw.rrect(c, cx, cy, CW, CH, 5, Draw.a(Draw.mixArgb(0xFF141824, 0xFF1D2335, hov[i]), al));
            if (k > 0.05f) {
                Draw.rrect(c, cx, cy + 6, 2, CH - 12, 1, Draw.a(th.at(time * 0.3f + i * 0.07f), al * k));
            }

            int labelCol = Draw.mixArgb(0xFF8E97AD, 0xFFFFFFFF, k);
            Draw.text(c, tr, f.label, cx + 9, cy + 7, Draw.a(labelCol, al), false);
            String d = tr.trimToWidth(f.desc, (int) ((CW - 44) / 0.75f));
            Draw.scaledText(c, tr, d, cx + 9, cy + 20, 0.75f, Draw.a(0xFF6C758C, al), false);

            // switch
            int sx = cx + CW - 30;
            int sy = cy + 12;
            int track = Draw.mixArgb(0xFF2A3042, th.at(time * 0.3f + i * 0.07f), k);
            Draw.rrect(c, sx, sy, 20, 10, 5, Draw.a(track, al));
            Draw.rrect(c, sx + 2 + Math.round(k * 10f), sy + 2, 6, 6, 3, Draw.a(0xFFFFFFFF, al));
        }

        // themes
        Draw.text(c, tr, "Theme", 12, SWATCH_Y + 2, Draw.a(0xFF8E97AD, al), false);
        Theme[] ts = Theme.values();
        for (int i = 0; i < ts.length; i++) {
            int sx = swatchX(i);
            boolean hover = in(mx, my, sx, SWATCH_Y, SWATCH_W, SWATCH_H);
            themeHov[i] += ((hover ? 1f : 0f) - themeHov[i]) * Math.min(1f, dt * 14f);
            boolean sel = Math.floorMod(Config.theme, ts.length) == i;
            if (sel) {
                Draw.rrect(c, sx - 2, SWATCH_Y - 2, SWATCH_W + 4, SWATCH_H + 4, 4, Draw.a(0xFFFFFFFF, al * 0.9f));
            } else if (themeHov[i] > 0.05f) {
                Draw.rrect(c, sx - 1, SWATCH_Y - 1, SWATCH_W + 2, SWATCH_H + 2, 3, Draw.a(0xFFFFFFFF, al * 0.35f * themeHov[i]));
            }
            Draw.rrect(c, sx, SWATCH_Y, SWATCH_W, SWATCH_H, 3, Draw.a(0xFF0B0D15, al));
            Draw.hgrad(c, sx + 1, SWATCH_Y + 1, SWATCH_W - 2, SWATCH_H - 2,
                    Draw.a(0xFF000000 | ts[i].a, al), Draw.a(0xFF000000 | ts[i].b, al));
        }
        String tn = th.label;
        Draw.text(c, tr, tn, PW - 14 - tr.getWidth(tn), SWATCH_Y + 2, Draw.a(th.at(time * 0.4f), al), false);

        // footer
        String key = AuroraClient.menuKey == null ? "Right Shift" : AuroraClient.menuKey.getBoundKeyLocalizedText().getString();
        Draw.scaledText(c, tr, key + " or Esc to close", 12, PH - 12, 0.75f, Draw.a(0xFF5B647A, al), false);

        m.pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            double mx = lx(mouseX);
            double my = ly(mouseY);
            Feature[] fs = Feature.values();
            for (int i = 0; i < fs.length; i++) {
                if (in(mx, my, cardX(i), cardY(i), CW, CH)) {
                    fs[i].enabled = !fs[i].enabled;
                    Config.save();
                    click();
                    return true;
                }
            }
            Theme[] ts = Theme.values();
            for (int i = 0; i < ts.length; i++) {
                if (in(mx, my, swatchX(i), SWATCH_Y, SWATCH_W, SWATCH_H)) {
                    Config.theme = i;
                    Config.save();
                    click();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (AuroraClient.menuKey != null && AuroraClient.menuKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void click() {
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }
}
