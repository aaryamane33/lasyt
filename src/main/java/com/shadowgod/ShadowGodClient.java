package com.shadowgod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Client-only entry point: the four god-form keys. All of them can be rebound in Controls. */
@Mod(value = ShadowGodMod.ID, dist = Dist.CLIENT)
public final class ShadowGodClient {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(ShadowGodMod.ID, "main"));

    private static final KeyMapping TOGGLE = key("toggle", GLFW.GLFW_KEY_G);
    private static final KeyMapping LIGHTNING = key("lightning", GLFW.GLFW_KEY_V);
    private static final KeyMapping PORTAL = key("portal", GLFW.GLFW_KEY_B);
    private static final KeyMapping MELD = key("meld", GLFW.GLFW_KEY_N);

    public ShadowGodClient(IEventBus modBus) {
        modBus.addListener(this::registerKeys);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private static KeyMapping key(String name, int glfwKey) {
        return new KeyMapping("key." + ShadowGodMod.ID + "." + name, InputConstants.Type.KEYSYM, glfwKey, CATEGORY);
    }

    private void registerKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(TOGGLE);
        event.register(LIGHTNING);
        event.register(PORTAL);
        event.register(MELD);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        while (TOGGLE.consumeClick()) send(GodNet.ACTION_TOGGLE);
        while (LIGHTNING.consumeClick()) send(GodNet.ACTION_LIGHTNING);
        while (PORTAL.consumeClick()) send(GodNet.ACTION_PORTAL);
        while (MELD.consumeClick()) send(GodNet.ACTION_MELD);
    }

    private static void send(int action) {
        ClientPacketDistributor.sendToServer(new GodNet.Action(action));
    }
}
