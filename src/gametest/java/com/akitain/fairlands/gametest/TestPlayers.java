package com.akitain.fairlands.gametest;

import com.akitain.fairlands.world.WorldProgressionRules;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TestPlayers {
    private static final Map<UUID, Connection> CONNECTIONS = new HashMap<>();

    private TestPlayers() {
    }

    static ServerPlayer join(GameTestHelper h, GameProfile profile) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        CONNECTIONS.put(profile.id(), connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = h.absoluteVec(new Vec3(4, 2, 4));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    static ServerPlayer join(GameTestHelper h) {
        UUID id = UUID.randomUUID();
        return join(h, new GameProfile(id, "t" + id.toString().substring(0, 8)));
    }

    static void leave(ServerPlayer player) {
        Connection connection = CONNECTIONS.remove(player.getUUID());
        connection.disconnect(new DisconnectionDetails(Component.literal("test")));
        connection.handleDisconnection();
    }

    static ServerPlayer dieAndRespawn(ServerPlayer player) {
        player.kill(player.level());
        ServerPlayer next = player.level().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        next.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return next;
    }

    static void moveFromSpawn(ServerPlayer player, int blocks) {
        BlockPos spawn = WorldProgressionRules.worldSpawn(player.level());
        player.setPos(spawn.getX() + blocks + 0.5, 100, spawn.getZ() + 0.5);
    }

    static void floor(GameTestHelper h) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(x, 1, z, Blocks.STONE);
    }
}
