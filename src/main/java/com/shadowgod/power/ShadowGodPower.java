package com.shadowgod.power;

import com.awakenedmod.awakened.content.celestial.CelestialPower;
import com.awakenedmod.awakened.content.shadow.ShadowSlash;
import com.awakenedmod.awakened.core.data.PowerData;
import com.awakenedmod.awakened.core.power.Ability;
import com.awakenedmod.awakened.core.power.PassiveToggle;
import com.awakenedmod.awakened.core.power.Power;
import com.awakenedmod.awakened.core.power.PowerRegistry;
import com.shadowgod.ShadowGodMod;
import com.shadowgod.god.GodForm;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Replaces Awakened's Shadow power in the registry. It keeps the id "shadow", so everything
 * Awakened already ties to Shadow (data, quests, visuals, the day/night blade) keeps working.
 *
 * Slots:  1 Sword (Shadow Blade)   2 Smoke flight (new)   3 Dark ball (Orb)
 *         4 Shadow pit (Devour)    5 Stellar Strike (from the Star power)
 *
 * Everything else a power does (passive ticks, melee bonus, kill hooks...) is handed to the
 * original Shadow instance, which is kept in {@link #original}.
 */
public final class ShadowGodPower extends Power {
    /** The id of Awakened's own Shadow power. */
    public static final String ID = "shadow";
    /** Id used only if Awakened's registry cannot be changed (the power then shows up beside Shadow). */
    public static final String FALLBACK_ID = "shadowgod";

    /** The id this add-on's power really got registered under. */
    private static volatile String activeId = ID;

    public static String activeId() {
        return activeId;
    }

    /** The on-screen toggle button. The god-form key flips this same switch. */
    public static final PassiveToggle GOD_TOGGLE = new PassiveToggle(
            GodForm.TOGGLE_KEY, "shadowgod.toggle.god_form", "shadowgod.toggle.god_form.desc", false);

    /** Right-click slash wave damage in health points: 20 = 10 hearts. */
    private static final float SLASH_DAMAGE = 20.0f;

    private final Power original;
    private final Ability meld;

    private ShadowGodPower(String id, Power original, List<Ability> kit) {
        super(id, kit);
        this.original = original;
        // Original Shadow slots: 0 Blade, 1 Squeeze, 2 Meld, 3 Orb, 4 Devour.
        this.meld = original.ability(2);
    }

    /** Meld is the third god power; it lives outside the five slots. */
    public Ability meld() {
        return meld;
    }

    public static void install() {
        Power orig = PowerRegistry.get(ID);
        Power star = PowerRegistry.get(CelestialPower.ID);
        if (orig == null || star == null) {
            ShadowGodMod.LOG.error("Shadow God: Awakened's Shadow or Star power was not found. Add-on not installed.");
            return;
        }
        if (orig instanceof ShadowGodPower) {
            return;
        }
        patchSlashDamage();
        List<Ability> kit = List.of(
                new WrappedAbility(orig.ability(0), true),   // Sword: free, original animation
                new SmokeFlightAbility(),                    // Smoke flight: new
                new WrappedAbility(orig.ability(3), false),  // Dark ball: original Orb
                new ShadowPitAbility(),                      // Shadow pit: Devour with new numbers
                new WrappedAbility(star.ability(4), false)); // Stellar Strike: Star's 5th ability

        // Awakened throws "Duplicate power id" if the id is already taken, so take the original out first.
        boolean removed = unregister(ID);
        try {
            PowerRegistry.register(new ShadowGodPower(ID, orig, kit));
            activeId = ID;
            ShadowGodMod.LOG.info("Shadow God: Shadow power replaced (old entry removed: {}).", removed);
        } catch (IllegalStateException e) {
            // The registry is locked or immutable. Do not crash the game: register beside Shadow instead.
            ShadowGodMod.LOG.warn("Shadow God: could not replace 'shadow' ({}). Registering as '{}' instead.",
                    e.getMessage(), FALLBACK_ID);
            PowerRegistry.register(new ShadowGodPower(FALLBACK_ID, orig, kit));
            activeId = FALLBACK_ID;
        }
    }

    /** Removes every entry with this power id from Awakened's registry, whatever shape it stores them in. */
    private static boolean unregister(String id) {
        boolean removed = false;
        for (Field f : PowerRegistry.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object v = f.get(null);
                if (v instanceof Map<?, ?> m) {
                    removed |= m.keySet().removeIf(k -> String.valueOf(k).equals(id)
                            || String.valueOf(k).endsWith(":" + id));
                    removed |= m.values().removeIf(o -> id.equals(powerIdOf(o)));
                } else if (v instanceof Collection<?> c) {
                    removed |= c.removeIf(o -> id.equals(powerIdOf(o)));
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                ShadowGodMod.LOG.debug("Shadow God: registry field {} could not be changed", f.getName(), e);
            }
        }
        return removed;
    }

    private static String powerIdOf(Object o) {
        if (o == null) {
            return null;
        }
        for (String name : new String[] {"id", "getId"}) {
            try {
                Method m = o.getClass().getMethod(name);
                Object r = m.invoke(o);
                if (r != null) {
                    return r.toString();
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // try the next name
            }
        }
        return null;
    }

    private static void patchSlashDamage() {
        try {
            Field f = ShadowSlash.class.getDeclaredField("TIER_DAMAGE");
            f.setAccessible(true);
            float[] tiers = (float[]) f.get(null);
            Arrays.fill(tiers, SLASH_DAMAGE);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ShadowGodMod.LOG.warn("Shadow God: could not change the slash wave damage", e);
        }
    }

    // ---- everything below is handed to the original Shadow power -------------------------

    @Override public int themeColor() { return original.themeColor(); }
    @Override public List<String> extraBalanceKeys() { return original.extraBalanceKeys(); }
    @Override public int signatureSlot() { return original.signatureSlot(); }

    @Override
    public List<PassiveToggle> passiveToggles() {
        List<PassiveToggle> all = new ArrayList<>(original.passiveToggles());
        all.add(GOD_TOGGLE);
        return all;
    }

    @Override
    public void passiveTick(ServerPlayer p, PowerData data) {
        try {
            original.passiveTick(p, data);
        } catch (RuntimeException e) {
            ShadowGodMod.LOG.debug("Shadow passive tick failed", e);
        }
        GodForm.tick(p, data, this);
    }

    @Override public void onSuppressed(ServerPlayer p, PowerData data) { original.onSuppressed(p, data); }
    @Override public void onDealDamage(ServerPlayer p, LivingEntity target) { original.onDealDamage(p, target); }
    @Override public void onKill(ServerPlayer p, LivingEntity target) { original.onKill(p, target); }
    @Override public void awakenFlourish(ServerPlayer p) { original.awakenFlourish(p); }
    @Override public void onAwaken(ServerPlayer p) { original.onAwaken(p); }

    @Override
    public void onReplaced(ServerPlayer p) {
        GodForm.cleanup(p, this);
        original.onReplaced(p);
    }

    @Override
    public void onLogout(ServerPlayer p) {
        GodForm.cleanup(p, this);
        super.onLogout(p);
    }
}
