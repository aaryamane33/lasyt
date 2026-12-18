package com.shadowgod;

import com.mojang.logging.LogUtils;
import com.shadowgod.god.GodForm;
import com.shadowgod.power.ShadowGodPower;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/** Common (client + server) entry point. */
@Mod(ShadowGodMod.ID)
public final class ShadowGodMod {
    public static final String ID = "shadowgod";
    public static final Logger LOG = LogUtils.getLogger();

    public ShadowGodMod(IEventBus modBus) {
        modBus.addListener(this::setup);
        modBus.addListener(GodNet::register);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
    }

    private void setup(FMLCommonSetupEvent event) {
        // Runs after Awakened has registered its powers, because the dependency is ordered AFTER.
        event.enqueueWork(ShadowGodPower::install);
    }

    private void onServerTick(ServerTickEvent.Post event) {
        GodForm.onServerTick(event.getServer());
    }
}
