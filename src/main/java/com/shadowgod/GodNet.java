package com.shadowgod;

import com.shadowgod.god.GodForm;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** One tiny client-to-server packet: "the player pressed god-form key N". */
public final class GodNet {
    public static final int ACTION_TOGGLE = 0;
    public static final int ACTION_LIGHTNING = 1;
    public static final int ACTION_PORTAL = 2;
    public static final int ACTION_MELD = 3;

    private GodNet() {}

    public record Action(int id) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Action> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShadowGodMod.ID, "action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, Action::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(Action.TYPE, Action.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        GodForm.handleAction(player, payload.id());
                    }
                }));
    }
}
