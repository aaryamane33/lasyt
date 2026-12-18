package com.shadowgod.god;

import com.awakenedmod.awakened.core.Dmg;
import com.awakenedmod.awakened.core.Harm;
import com.awakenedmod.awakened.core.PowerService;
import com.awakenedmod.awakened.core.data.PowerData;
import com.awakenedmod.awakened.core.power.Ability;
import com.awakenedmod.awakened.core.power.PassiveToggleService;
import com.awakenedmod.awakened.core.power.Power;
import com.awakenedmod.awakened.core.power.PowerRegistry;
import com.awakenedmod.awakened.core.stamina.StaminaSystem;
import com.shadowgod.GodNet;
import com.shadowgod.power.ShadowGodPower;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Shadow God form: the toggle, the continuous effects, and the three god powers
 * (black lightning, portal to base, Meld).
 *
 * The on/off state is Awakened's own passive toggle, so the on-screen toggle button and the
 * keyboard key are the same switch. The form is only available once power 5 is unlocked.
 */
public final class GodForm {
    public static final String TOGGLE_KEY = "god_form";

    private static final float DRAIN_PER_TICK = 0.05f;      // small constant stamina drain
    private static final double LIGHTNING_RANGE = 30.0;
    private static final float LIGHTNING_DAMAGE = 20.0f;    // 10 hearts per strike
    private static final int STORM_TICKS = 100;             // about 5 seconds of strikes
    private static final int STRIKES_PER_ENEMY = 3;

    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final Map<UUID, Long> STORM_END = new HashMap<>();
    private static final Map<UUID, Portal> PORTALS = new HashMap<>();
    private static final List<Strike> STRIKES = new ArrayList<>();

    private record Strike(UUID owner, ResourceKey<Level> dim, Vec3 pos, UUID target, long when) {}

    private record Portal(UUID owner, ResourceKey<Level> dim, Vec3 pos, Vec3 normal,
                          ResourceKey<Level> destDim, Vec3 dest) {}

    private GodForm() {}

    // ---- state ------------------------------------------------------------------------------

    public static boolean isActive(ServerPlayer p) {
        Power power = PowerRegistry.get(ShadowGodPower.activeId());
        if (!(power instanceof ShadowGodPower)) {
            return false;
        }
        PowerData data = PowerService.data(p);
        if (!data.hasPower() || !ShadowGodPower.activeId().equals(data.powerId())) {
            return false;
        }
        return power.ability(4).isUnlocked(data) && PassiveToggleService.enabled(p, TOGGLE_KEY);
    }

    /** Called every tick for a Shadow holder from the power's passiveTick. */
    public static void tick(ServerPlayer p, PowerData data, ShadowGodPower god) {
        boolean on = isActive(p);
        UUID id = p.getUUID();
        if (on) {
            ServerLevel level = p.level();
            if (ACTIVE.add(id)) {
                GodFx.enter(level, p);
            }
            StaminaSystem.drainSustained(data, level.getGameTime(), DRAIN_PER_TICK);
            if (data.stamina() <= 0.5f) {
                PassiveToggleService.toggle(p, TOGGLE_KEY); // out of stamina: turn the form off
                message(p, "Out of stamina. God form ended.");
                return;
            }
            GodFx.aura(level, p);
            Ability meld = god.meld();
            if (meld.isActive(p)) {
                meld.serverTick(p); // Meld is not in the five slots, so it is ticked here
            }
        } else if (ACTIVE.remove(id)) {
            leave(p, god);
        }
    }

    private static void leave(ServerPlayer p, ShadowGodPower god) {
        GodFx.exit(p.level(), p);
        god.meld().clearPlayer(p);
        PORTALS.remove(p.getUUID());
    }

    public static void cleanup(ServerPlayer p, ShadowGodPower god) {
        if (ACTIVE.remove(p.getUUID())) {
            god.meld().clearPlayer(p);
        }
        PORTALS.remove(p.getUUID());
        STORM_END.remove(p.getUUID());
    }

    // ---- key presses from the client -----------------------------------------------------------

    public static void handleAction(ServerPlayer p, int action) {
        PowerData data = PowerService.data(p);
        Power power = PowerRegistry.get(ShadowGodPower.activeId());
        if (!(power instanceof ShadowGodPower god) || !data.hasPower()
                || !ShadowGodPower.activeId().equals(data.powerId())) {
            return;
        }
        if (action == GodNet.ACTION_TOGGLE) {
            if (!god.ability(4).isUnlocked(data)) {
                message(p, "Unlock power 5 to use god form.");
                return;
            }
            PassiveToggleService.toggle(p, TOGGLE_KEY);
            return;
        }
        if (!isActive(p)) {
            message(p, "Turn on god form first.");
            return;
        }
        switch (action) {
            case GodNet.ACTION_LIGHTNING -> blackLightning(p);
            case GodNet.ACTION_PORTAL -> portal(p);
            case GodNet.ACTION_MELD -> meld(p, god);
            default -> { }
        }
    }

    // ---- god power 1: black lightning ------------------------------------------------------

    private static void blackLightning(ServerPlayer p) {
        ServerLevel level = p.level();
        long now = level.getGameTime();
        Long end = STORM_END.get(p.getUUID());
        if (end != null && end > now) {
            return; // the last storm is still running
        }
        STORM_END.put(p.getUUID(), now + STORM_TICKS);

        double r2 = LIGHTNING_RANGE * LIGHTNING_RANGE;
        List<LivingEntity> enemies = level.getEntitiesOfClass(
                LivingEntity.class,
                p.getBoundingBox().inflate(LIGHTNING_RANGE),
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= r2 && Harm.allowed(p, e));

        // three strikes on every enemy, one after another
        for (LivingEntity enemy : enemies) {
            for (int i = 0; i < STRIKES_PER_ENEMY; i++) {
                STRIKES.add(new Strike(p.getUUID(), level.dimension(), enemy.position(), enemy.getUUID(), now + 2 + i * 8L));
            }
        }
        // many more strikes falling around for about 5 seconds
        RandomSource rnd = p.getRandom();
        for (int i = 0; i < 28; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double dist = 3.0 + rnd.nextDouble() * (LIGHTNING_RANGE - 4.0);
            Vec3 pos = p.position().add(Math.cos(ang) * dist, 0.0, Math.sin(ang) * dist);
            STRIKES.add(new Strike(p.getUUID(), level.dimension(), pos, null, now + rnd.nextInt(STORM_TICKS)));
        }
    }

    // ---- god power 2: portal to base -----------------------------------------------------

    private static void portal(ServerPlayer p) {
        if (PORTALS.remove(p.getUUID()) != null) {
            message(p, "Portal closed.");
            return;
        }
        BaseLocation.Spot spot = BaseLocation.of(p);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        Vec3 normal = flat.lengthSqr() < 1.0e-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
        Vec3 at = p.position().add(normal.scale(2.5));
        ServerLevel level = p.level();
        PORTALS.put(p.getUUID(), new Portal(p.getUUID(), level.dimension(), at, normal,
                spot.level().dimension(), spot.pos()));
        GodFx.portalOpen(level, at);
    }

    // ---- god power 3: Meld -----------------------------------------------------------------

    private static void meld(ServerPlayer p, ShadowGodPower god) {
        Ability meld = god.meld();
        if (!meld.isActive(p) && !PowerService.charge(p, meld, meld.effectiveCost(p))) {
            return;
        }
        meld.activate(p);
    }

    // ---- per-server-tick work: strikes and portals ---------------------------------------

    public static void onServerTick(MinecraftServer server) {
        if (!STRIKES.isEmpty()) {
            tickStrikes(server);
        }
        if (!PORTALS.isEmpty()) {
            tickPortals(server);
        }
    }

    private static void tickStrikes(MinecraftServer server) {
        Iterator<Strike> it = STRIKES.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            ServerLevel level = server.getLevel(s.dim());
            if (level == null) {
                it.remove();
                continue;
            }
            if (level.getGameTime() < s.when()) {
                continue;
            }
            it.remove();

            Vec3 pos = s.pos();
            LivingEntity victim = null;
            if (s.target() != null) {
                Entity found = level.getEntity(s.target());
                if (!(found instanceof LivingEntity living) || !living.isAlive()) {
                    continue; // the enemy is already gone
                }
                victim = living;
                pos = living.position();
            } else {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(pos));
                pos = new Vec3(pos.x, top.getY(), pos.z);
            }

            GodFx.bolt(level, pos);
            ServerPlayer owner = server.getPlayerList().getPlayer(s.owner());
            if (victim != null && owner != null) {
                Dmg.hurt(victim, level, Dmg.ability(owner), LIGHTNING_DAMAGE);
            }
        }
    }

    private static void tickPortals(MinecraftServer server) {
        Iterator<Portal> it = PORTALS.values().iterator();
        while (it.hasNext()) {
            Portal portal = it.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(portal.owner());
            ServerLevel level = server.getLevel(portal.dim());
            ServerLevel dest = server.getLevel(portal.destDim());
            // The portal closes when its owner closes it, leaves god form, or logs out.
            if (owner == null || level == null || dest == null || !isActive(owner)) {
                it.remove();
                continue;
            }
            GodFx.portalSwirl(level, portal.pos(), portal.normal(), level.getGameTime());

            for (ServerPlayer walker : new ArrayList<>(level.players())) {
                Vec3 d = walker.position().subtract(portal.pos());
                if (d.horizontalDistanceSqr() <= 1.2 * 1.2 && Math.abs(d.y) <= 2.0) {
                    walker.teleportTo(dest, portal.dest().x, portal.dest().y, portal.dest().z,
                            Set.of(), walker.getYRot(), walker.getXRot(), true);
                }
            }
        }
    }

    private static void message(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
