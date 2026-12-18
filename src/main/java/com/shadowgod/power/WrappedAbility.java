package com.shadowgod.power;

import com.awakenedmod.awakened.core.PowerService;
import com.awakenedmod.awakened.core.data.PowerData;
import com.awakenedmod.awakened.core.power.Ability;
import com.awakenedmod.awakened.core.progression.AbilityScaling;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Hands every call to an ability that already exists inside Awakened, so its animation,
 * visuals, sounds and behaviour stay exactly the original. Awakened's ability classes are
 * final, so wrapping is the only way to reuse them.
 *
 * With {@code free = true} the ability costs no stamina.
 */
public final class WrappedAbility extends Ability {
    private final Ability d;
    private final boolean free;

    public WrappedAbility(Ability delegate, boolean free) {
        super(delegate.id(), free ? 0f : delegate.staminaCost(), delegate.unlockLevel());
        this.d = delegate;
        this.free = free;
    }

    public Ability delegate() {
        return d;
    }

    @Override
    public boolean activate(ServerPlayer p) {
        return d.activate(p);
    }

    @Override
    public void onSecondaryAction(ServerPlayer p, int action) {
        if (!free) {
            d.onSecondaryAction(p, action);
            return;
        }
        // Some actions (the Sword's right-click slash) may charge stamina themselves: refund it.
        PowerData data = PowerService.data(p);
        float before = data.stamina();
        d.onSecondaryAction(p, action);
        if (data.stamina() < before) {
            data.setStamina(before);
            PowerService.sync(p);
        }
    }

    @Override public void serverTick(ServerPlayer p) { d.serverTick(p); }
    @Override public void onRelease(ServerPlayer p) { d.onRelease(p); }
    @Override public void clearPlayer(ServerPlayer p) { d.clearPlayer(p); }
    @Override public void suppressPlayer(ServerPlayer p) { d.suppressPlayer(p); }
    @Override public void onDimensionChange(ServerPlayer p, ServerLevel level) { d.onDimensionChange(p, level); }
    @Override public boolean isActive(ServerPlayer p) { return d.isActive(p); }
    @Override public boolean occupiesHands(ServerPlayer p) { return d.occupiesHands(p); }
    @Override public boolean ownsBody(ServerPlayer p) { return d.ownsBody(p); }

    @Override
    public float onIncomingDamage(ServerPlayer p, DamageSource source, float amount) {
        return d.onIncomingDamage(p, source, amount);
    }

    @Override public boolean usesGripControls() { return d.usesGripControls(); }
    @Override public boolean clientDriven() { return d.clientDriven(); }
    @Override public boolean usesSneakActivate() { return d.usesSneakActivate(); }
    @Override public boolean keepsKeyBehindScreens(Player p) { return d.keepsKeyBehindScreens(p); }
    @Override public boolean requiresFootingWhenRealistic() { return d.requiresFootingWhenRealistic(); }
    @Override public boolean ignoresSealWhileActive() { return d.ignoresSealWhileActive(); }
    @Override public boolean refusesPressWhileCooling() { return d.refusesPressWhileCooling(); }

    @Override public int cooldownRemainingTicks(ServerPlayer p) { return d.cooldownRemainingTicks(p); }
    @Override public int cooldownLengthTicks(ServerPlayer p) { return d.cooldownLengthTicks(p); }
    @Override public String activationAnimation(ServerPlayer p) { return d.activationAnimation(p); }

    @Override public float staminaCost(Player p) { return free ? 0f : d.staminaCost(p); }
    @Override public float staminaCost(ServerPlayer p) { return free ? 0f : d.staminaCost(p); }

    @Override public String costLabel() { return free ? "0" : d.costLabel(); }
    @Override public String costLabel(Player p) { return free ? "0" : d.costLabel(p); }
    @Override public String trayLabel(int slot) { return d.trayLabel(slot); }

    @Override public Component displayName() { return d.displayName(); }
    @Override public Component displayName(Player p) { return d.displayName(p); }
    @Override public Component description() { return d.description(); }
    @Override public AbilityScaling scalingInfo() { return d.scalingInfo(); }
    @Override public boolean isUnlocked(PowerData data) { return d.isUnlocked(data); }
}
