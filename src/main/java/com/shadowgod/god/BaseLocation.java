package com.shadowgod.god;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Where the god portal leads: the player's bed (respawn point) or, without one, the world spawn.
 *
 * This is the one place that touches Minecraft's respawn API, which changed in 1.21.9.
 * If the first build reports an error in this file, send it to me. It is a quick fix.
 */
final class BaseLocation {
    record Spot(ServerLevel level, Vec3 pos) {}

    private BaseLocation() {}

    static Spot of(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();

        ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
        if (bed != null) {
            ServerLevel level = server.getLevel(bed.respawnData().dimension());
            if (level != null) {
                BlockPos pos = bed.respawnData().pos();
                return new Spot(level, Vec3.atBottomCenterOf(pos).add(0.0, 1.0, 0.0));
            }
        }

        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getRespawnData().pos();
        return new Spot(overworld, Vec3.atBottomCenterOf(spawn).add(0.0, 1.0, 0.0));
    }
}
