package com.shadowgod.power;

import com.awakenedmod.awakened.core.PowerService;
import com.awakenedmod.awakened.core.data.PowerData;
import com.awakenedmod.awakened.core.power.Ability;
import com.awakenedmod.awakened.core.stamina.StaminaSystem;
import com.shadowgod.god.GodFx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Black smoke flight. Press once to fly, press again to land.
 *
 * Version 1: fast flight, a smoke trail and a low stamina drain. Passing through blocks needs
 * a client-side change and is planned for the next round once this build works.
 */
public final class SmokeFlightAbility extends Ability {
    public static final String ID = "smoke_flight";

    private static final float FLY_SPEED = 0.25f;      // vanilla creative flight is 0.05
    private static final float DRAIN_PER_TICK = 0.05f; // much lower than a normal sustained power

    private static final Set<UUID> ON = new HashSet<>();
    private static final Map<UUID, Long> LAST_TICK = new HashMap<>();

    public SmokeFlightAbility() {
        super(ID, 0.0f, 3);
    }

    @Override
    public boolean activate(ServerPlayer p) {
        if (ON.remove(p.getUUID())) {
            stop(p);
        } else {
            ON.add(p.getUUID());
            start(p);
        }
        return true;
    }

    @Override
    public boolean isActive(ServerPlayer p) {
        return ON.contains(p.getUUID());
    }

    @Override
    public void serverTick(ServerPlayer p) {
        if (!ON.contains(p.getUUID())) {
            return;
        }
        ServerLevel level = p.level();
        long now = level.getGameTime();
        Long last = LAST_TICK.put(p.getUUID(), now);
        if (last != null && last == now) {
            return; // already handled this tick (the framework and the power may both call us)
        }
        PowerData data = PowerService.data(p);
        StaminaSystem.drainSustained(data, now, DRAIN_PER_TICK);
        if (data.stamina() <= 0.5f) {
            ON.remove(p.getUUID());
            stop(p);
            return;
        }
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.fallDistance = 0.0f;
        GodFx.smokeTrail(level, p);
    }

    @Override
    public void clearPlayer(ServerPlayer p) {
        if (ON.remove(p.getUUID())) {
            stop(p);
        }
        LAST_TICK.remove(p.getUUID());
    }

    private static void start(ServerPlayer p) {
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.getAbilities().setFlyingSpeed(FLY_SPEED);
        p.onUpdateAbilities();
    }

    private static void stop(ServerPlayer p) {
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().mayfly = false;
            p.getAbilities().flying = false;
        }
        p.getAbilities().setFlyingSpeed(0.05f);
        p.onUpdateAbilities();
    }
}
