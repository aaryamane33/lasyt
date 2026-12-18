package com.shadowgod.power;

import com.awakenedmod.awakened.content.shadow.ShadowDark;
import com.awakenedmod.awakened.content.shadow.ShadowZones;
import com.awakenedmod.awakened.core.AimUtil;
import com.awakenedmod.awakened.core.power.Ability;
import com.awakenedmod.awakened.core.progression.MasteryScaling;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Shadow pit. This is Awakened's own Devour (same id, same cost, same unlock level, same zone
 * animation through {@link ShadowZones}) with only the damage numbers changed.
 *
 * Damage is in health points per second: 6 = 3 hearts, 16 = 8 hearts.
 * It lasts 4 seconds (80 ticks). If it feels weaker or stronger than you wanted in-game,
 * change DPS_DIM / DPS_DARK here first.
 */
public final class ShadowPitAbility extends Ability {
    private static final float DPS_DIM = 6.0f;    // 3 hearts per second
    private static final float DPS_DARK = 16.0f;  // 8 hearts per second in full darkness
    private static final int TICKS = 80;          // 4 seconds

    public ShadowPitAbility() {
        super("devour", 80.0f, 10);
    }

    @Override
    public boolean activate(ServerPlayer p) {
        ServerLevel level = p.level();
        Vec3 aim = AimUtil.aimedPosition(p, 28.0);
        if (aim == null) {
            return false;
        }
        float dark = ShadowDark.darkness(level, aim);
        float power = 1.0f + MasteryScaling.abilityPower(p);
        double radius = Mth.lerp((double) dark, 3.5, 7.0) * power;
        float dps = Mth.lerp(dark, DPS_DIM, DPS_DARK);
        ShadowZones.open(p, level, aim.add(0.0, 0.2, 0.0), radius, TICKS, dps, true, true, true, balanceKey());
        return true;
    }
}
