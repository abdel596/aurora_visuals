package dev.aurora.visuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** 2D drawing helpers built only on DrawContext.fill / drawText. */
public final class Draw {
    private Draw() {}

    public static float ease(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    /** Multiply the alpha channel of an ARGB colour. */
    public static int a(int argb, float mul) {
        int al = (int) (((argb >>> 24) & 0xFF) * MathHelper.clamp(mul, 0f, 1f));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int mixRgb(int c1, int c2, float u) {
        u = MathHelper.clamp(u, 0f, 1f);
        int r = (int) (((c1 >> 16) & 255) * (1 - u) + ((c2 >> 16) & 255) * u);
        int g = (int) (((c1 >> 8) & 255) * (1 - u) + ((c2 >> 8) & 255) * u);
        int b = (int) ((c1 & 255) * (1 - u) + (c2 & 255) * u);
        return (r << 16) | (g << 8) | b;
    }

    public static int mixArgb(int c1, int c2, float u) {
        u = MathHelper.clamp(u, 0f, 1f);
        int al = (int) (((c1 >>> 24) & 255) * (1 - u) + ((c2 >>> 24) & 255) * u);
        return (al << 24) | mixRgb(c1, c2, u);
    }

    /** Filled rounded rectangle. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) < 2) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Soft glow made of a few translucent rounded rects around a box. */
    public static void glow(DrawContext c, int x, int y, int w, int h, int r, int argb, float strength) {
        for (int i = 4; i >= 1; i--) {
            rrect(c, x - i, y - i, w + i * 2, h + i * 2, r + i, a(argb, strength / (i * 1.6f)));
        }
    }

    /** Horizontal gradient. */
    public static void hgrad(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            c.fill(x + i, y, x + i + 1, y + h, mixArgb(c1, c2, i / (float) Math.max(1, w - 1)));
        }
    }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        // vanilla treats very low alpha as fully opaque, so skip instead
        if (((color >>> 24) & 0xFF) < 8) return;
        c.drawText(tr, s, x, y, color, shadow);
    }

    public static void scaledText(DrawContext c, TextRenderer tr, String s, float x, float y, float scale, int color, boolean shadow) {
        if (((color >>> 24) & 0xFF) < 8) return;
        var m = c.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        m.scale(scale, scale, 1f);
        c.drawText(tr, s, 0, 0, color, shadow);
        m.pop();
    }

    /** Text with a per-letter animated theme gradient. Returns the drawn width. */
    public static int gradText(DrawContext c, TextRenderer tr, String s, int x, int y, float phase, float alpha) {
        int xx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            text(c, tr, ch, xx, y, a(Theme.cur().at(phase + i * 0.08f), alpha), true);
            xx += tr.getWidth(ch);
        }
        return xx - x;
    }

    public static int gradWidth(TextRenderer tr, String s) {
        return tr.getWidth(s);
    }
}
