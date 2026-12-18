package com.shadowgod.god;

import com.awakenedmod.awakened.content.vfx.Vfx;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Visuals for the god form. Where Awakened already has a visual (rings, beams, pillars) this
 * uses Awakened's own {@link Vfx} so it matches the mod's look. The flames, wings, smoke trail
 * and portal swirl are built from particles, in black and purple.
 */
public final class GodFx {
    public static final int PURPLE = 0x52307A; // the same purple Awakened's Shadow uses
    public static final int BLACK = 0x0B0612;

    private static final DustColorTransitionOptions FLAME = new DustColorTransitionOptions(0x7B2FD6, 0x07030C, 1.3f);
    private static final DustParticleOptions EDGE = new DustParticleOptions(PURPLE, 1.0f);
    private static final DustParticleOptions CORE = new DustParticleOptions(BLACK, 1.4f);

    private GodFx() {}

    /** Everything shown every tick while the god form is on. */
    static void aura(ServerLevel level, ServerPlayer p) {
        Vec3 pos = p.position();
        // purple and black flame-like particles licking up from the body
        for (int i = 0; i < 3; i++) {
            double h = p.getRandom().nextDouble() * 1.8;
            level.sendParticles(FLAME, pos.x, pos.y + 0.1 + h, pos.z, 1, 0.3, 0.12, 0.3, 0.0);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 0.9, pos.z, 1, 0.35, 0.6, 0.35, 0.01);
        if (p.tickCount % 2 == 0) {
            wings(level, p);
        }
    }

    /** Six wings (three on each side), drawn as lines of particles behind the shoulders. */
    private static void wings(ServerLevel level, ServerPlayer p) {
        double yaw = Math.toRadians(p.yBodyRot);
        Vec3 back = new Vec3(Math.sin(yaw), 0.0, -Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vec3 shoulder = p.position().add(0.0, 1.35, 0.0).add(back.scale(0.25));

        double[] angle = {70.0, 20.0, -30.0};    // degrees above the horizon
        double[] length = {1.7, 1.5, 1.2};
        for (int k = 0; k < 3; k++) {
            double a = Math.toRadians(angle[k]);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 dir = right.scale(side * Math.cos(a)).add(0.0, Math.sin(a), 0.0).add(back.scale(0.45)).normalize();
                for (int s = 1; s <= 7; s++) {
                    Vec3 q = shoulder.add(dir.scale(length[k] * s / 7.0));
                    level.sendParticles(s % 2 == 0 ? EDGE : CORE, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    public static void smokeTrail(ServerLevel level, ServerPlayer p) {
        Vec3 pos = p.position();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 0.8, pos.z, 6, 0.3, 0.4, 0.3, 0.01);
        level.sendParticles(CORE, pos.x, pos.y + 0.8, pos.z, 4, 0.35, 0.45, 0.35, 0.0);
        level.sendParticles(EDGE, pos.x, pos.y + 0.8, pos.z, 3, 0.4, 0.5, 0.4, 0.0);
    }

    static void enter(ServerLevel level, ServerPlayer p) {
        Vec3 pos = p.position();
        Vfx.ring(level, pos.add(0.0, 0.1, 0.0), 2.4, 24, PURPLE);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_AMBIENT, SoundSource.PLAYERS, 1.2f, 0.5f);
    }

    static void exit(ServerLevel level, ServerPlayer p) {
        Vec3 pos = p.position();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 1.0, pos.z, 40, 0.8, 1.0, 0.8, 0.05);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SNIFF, SoundSource.PLAYERS, 1.0f, 0.5f);
    }

    /** One black lightning bolt falling on {@code ground}. */
    static void bolt(ServerLevel level, Vec3 ground) {
        Vec3 top = ground.add(0.0, 32.0, 0.0);
        Vfx.beam(level, top, ground, 0.5, 8, PURPLE);
        for (int i = 0; i <= 16; i++) {
            Vec3 q = ground.lerp(top, i / 16.0);
            level.sendParticles(CORE, q.x, q.y, q.z, 1, 0.12, 0.0, 0.12, 0.0);
            level.sendParticles(EDGE, q.x, q.y, q.z, 1, 0.3, 0.0, 0.3, 0.0);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, ground.x, ground.y + 0.5, ground.z, 25, 0.7, 0.5, 0.7, 0.05);
        level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0f, 0.5f);
    }

    /** The portal: a black swirl with a purple edge, standing upright facing {@code normal}. */
    static void portalSwirl(ServerLevel level, Vec3 center, Vec3 normal, long time) {
        Vec3 side = new Vec3(-normal.z, 0.0, normal.x).normalize();
        Vec3 mid = center.add(0.0, 1.3, 0.0);
        for (int i = 0; i < 18; i++) {
            double a = time * 0.35 + i * (Math.PI * 2.0 / 18.0);
            double ox = Math.cos(a) * 0.95;
            double oy = Math.sin(a) * 1.4;
            Vec3 q = mid.add(side.scale(ox)).add(0.0, oy, 0.0);
            level.sendParticles(EDGE, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
            Vec3 in = mid.add(side.scale(ox * 0.55)).add(0.0, oy * 0.55, 0.0);
            level.sendParticles(CORE, in.x, in.y, in.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (time % 40 == 0) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 0.6f, 0.5f);
        }
    }

    static void portalOpen(ServerLevel level, Vec3 center) {
        Vfx.ring(level, center.add(0.0, 1.3, 0.0), 1.6, 20, PURPLE);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.8f, 0.5f);
    }
}
