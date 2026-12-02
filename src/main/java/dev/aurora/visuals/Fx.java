package dev.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * World-space effects. Everything is drawn with vanilla client-side particles
 * (coloured dust + end rod), so it is purely cosmetic and needs no custom rendering.
 */
public final class Fx {
    private static final Random R = new Random();
    private static final List<Ring> rings = new ArrayList<>();
    private static final List<Spark> sparks = new ArrayList<>();

    private static int tick;
    private static boolean wasOnGround = true;
    private static double lastVy;
    private static Vec3d lastPos;

    private static LivingEntity target;
    private static boolean killed;
    private static int lastHitTick;

    private Fx() {}

    private static final class Ring {
        final double x, y, z;
        final int max;
        final float maxR;
        int age;

        Ring(double x, double y, double z, int max, float maxR) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.max = max;
            this.maxR = maxR;
        }
    }

    private static final class Spark {
        double x, y, z, vx, vy, vz;
        int age, life, c1, c2;
        boolean sparkle;

        Spark(double x, double y, double z, double vx, double vy, double vz, int life, int c1, int c2) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.life = life;
            this.c1 = c1;
            this.c2 = c2;
            this.sparkle = R.nextInt(5) == 0;
        }
    }

    private static void dust(ClientWorld w, double x, double y, double z, int rgb, float scale) {
        w.addParticle(new DustParticleEffect(rgb & 0xFFFFFF, scale), x, y, z, 0, 0, 0);
    }

    // ------------------------------------------------------------------ events

    public static void onAttack(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld w = mc.world;
        if (w == null) return;

        if (e instanceof LivingEntity le) {
            target = le;
            killed = false;
            lastHitTick = tick;
            Hud.onHit(le);
        } else {
            Hud.onHit(null);
        }

        if (Feature.HIT_BURST.on()) {
            burst(e.getX(), e.getBodyY(0.55), e.getZ(), 26, 0.30f, 0.05f);
            rings.add(new Ring(e.getX(), e.getY() + 0.05, e.getZ(), 14, 1.1f));
        }
    }

    private static void killEffect(LivingEntity e) {
        double x = e.getX();
        double y = e.getBodyY(0.5);
        double z = e.getZ();
        burst(x, y, z, 90, 0.55f, 0.08f);
        burst(x, y, z, 40, 0.20f, 0.20f);
        rings.add(new Ring(x, e.getY() + 0.05, z, 26, 2.6f));
        Theme th = Theme.cur();
        for (int i = 0; i < 22; i++) {
            float t = R.nextFloat();
            sparks.add(new Spark(x + (R.nextDouble() - 0.5) * 0.4, e.getY(), z + (R.nextDouble() - 0.5) * 0.4,
                    (R.nextDouble() - 0.5) * 0.04, 0.22 + R.nextDouble() * 0.2, (R.nextDouble() - 0.5) * 0.04,
                    14 + R.nextInt(6), th.rgb(t), th.rgb(t + 0.35f)));
        }
        Hud.onKill();
    }

    private static void burst(double x, double y, double z, int count, float speed, float up) {
        Theme th = Theme.cur();
        for (int i = 0; i < count && sparks.size() < 3500; i++) {
            double a = R.nextDouble() * Math.PI * 2;
            double b = Math.acos(2 * R.nextDouble() - 1);
            double sp = speed * (0.4 + R.nextDouble() * 0.6);
            double vx = Math.sin(b) * Math.cos(a) * sp;
            double vy = Math.cos(b) * sp + up;
            double vz = Math.sin(b) * Math.sin(a) * sp;
            float t = R.nextFloat();
            sparks.add(new Spark(x, y, z, vx, vy, vz, 10 + R.nextInt(8), th.rgb(t), th.rgb(t + 0.35f)));
        }
    }

    // ------------------------------------------------------------------ tick

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null) {
            rings.clear();
            sparks.clear();
            lastPos = null;
            target = null;
            return;
        }
        tick++;
        Theme th = Theme.cur();

        // ---- jump / landing rings
        boolean ground = p.isOnGround();
        if (Feature.JUMP_CIRCLE.on()) {
            if (wasOnGround && !ground && p.getVelocity().y > 0.1) {
                rings.add(new Ring(p.getX(), p.getY(), p.getZ(), 22, 1.9f));
            }
            if (!wasOnGround && ground && lastVy < -0.55) {
                rings.add(new Ring(p.getX(), p.getY(), p.getZ(), 16, 1.3f));
            }
        }
        wasOnGround = ground;
        lastVy = p.getVelocity().y;

        // ---- rings
        Iterator<Ring> ri = rings.iterator();
        while (ri.hasNext()) {
            Ring r = ri.next();
            float t = r.age / (float) r.max;
            float e = 1f - (1f - t) * (1f - t) * (1f - t);
            float rad = e * r.maxR;
            int n = Math.max(10, (int) (rad * 16));
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + r.age * 0.15;
                double px = r.x + Math.cos(ang) * rad;
                double pz = r.z + Math.sin(ang) * rad;
                dust(w, px, r.y + 0.08, pz, th.rgb(i / (float) n + tick * 0.01f), 0.85f - 0.35f * t);
                if (i % 5 == 0) w.addParticle(ParticleTypes.END_ROD, px, r.y + 0.1, pz, 0, 0.012, 0);
            }
            if (++r.age >= r.max) ri.remove();
        }

        // ---- sparks
        Iterator<Spark> si = sparks.iterator();
        while (si.hasNext()) {
            Spark s = si.next();
            s.x += s.vx;
            s.y += s.vy;
            s.z += s.vz;
            s.vy -= 0.018;
            s.vx *= 0.93;
            s.vy *= 0.93;
            s.vz *= 0.93;
            s.age++;
            float f = s.age / (float) s.life;
            dust(w, s.x, s.y, s.z, Draw.mixRgb(s.c1, s.c2, f), 0.75f * (1f - 0.4f * f));
            if (s.sparkle && s.age % 3 == 0) w.addParticle(ParticleTypes.END_ROD, s.x, s.y, s.z, 0, 0, 0);
            if (s.age >= s.life) si.remove();
        }

        // ---- trail
        Vec3d cur = p.getPos();
        if (Feature.TRAIL.on() && lastPos != null) {
            double d = cur.distanceTo(lastPos);
            if (d > 0.04 && d < 5.0) {
                int steps = Math.max(1, (int) (d * 6));
                for (int s = 0; s < steps; s++) {
                    double f = (s + 0.5) / steps;
                    double x = lastPos.x + (cur.x - lastPos.x) * f;
                    double y = lastPos.y + (cur.y - lastPos.y) * f;
                    double z = lastPos.z + (cur.z - lastPos.z) * f;
                    int col = th.rgb(tick * 0.02f + (float) f * 0.1f);
                    dust(w, x + (R.nextDouble() - 0.5) * 0.15, y + 0.12, z + (R.nextDouble() - 0.5) * 0.15, col, 0.9f);
                    dust(w, x + (R.nextDouble() - 0.5) * 0.2, y + 0.9, z + (R.nextDouble() - 0.5) * 0.2,
                            th.rgb(tick * 0.02f + 0.3f), 0.6f);
                }
                if (tick % 3 == 0) w.addParticle(ParticleTypes.END_ROD, cur.x, cur.y + 0.1, cur.z, 0, 0.01, 0);
            }
        }
        lastPos = cur;

        // ---- halo (only visible in third person)
        if (Feature.HALO.on() && !mc.options.getPerspective().isFirstPerson() && tick % 3 == 0) {
            double cy = p.getY() + p.getHeight() + 0.25;
            int n = 16;
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n;
                dust(w, p.getX() + Math.cos(ang) * 0.38, cy, p.getZ() + Math.sin(ang) * 0.38,
                        th.rgb(i / (float) n + tick * 0.01f), 0.7f);
            }
        }

        // ---- orbs
        if (Feature.ORBITS.on()) {
            for (int k = 0; k < 3; k++) {
                double ang = tick * 0.09 + k * 2.0944;
                double oy = p.getY() + 1.0 + 0.45 * Math.sin(tick * 0.07 + k * 2.0);
                double ox = p.getX() + Math.cos(ang) * 0.95;
                double oz = p.getZ() + Math.sin(ang) * 0.95;
                dust(w, ox, oy, oz, th.rgb(k * 0.3f + tick * 0.01f), 1.1f);
                if (tick % 4 == 0) w.addParticle(ParticleTypes.END_ROD, ox, oy, oz, 0, 0, 0);
            }
        }

        // ---- kill detection
        if (target != null) {
            if (!killed && target.getHealth() <= 0f && tick - lastHitTick < 100) {
                killed = true;
                if (Feature.KILL_FX.on()) killEffect(target);
            }
            if (tick - lastHitTick > 100) target = null;
        }
    }
}
