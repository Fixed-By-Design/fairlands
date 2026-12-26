package com.akitain.fairlands.spawn;

import com.akitain.fairlands.combat.CombatLoggingRules;
import com.akitain.fairlands.rule.FairlandsGameRules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells players when they cross the edge of the spawn zone, and which protections change there. */
public final class SpawnZoneTitles {
    private static final int CHECK_INTERVAL_TICKS = 10;
    /** Entering counts a little further in than leaving, so walking along the edge does not flash titles. */
    private static final int EDGE_MARGIN = 5;
    private static final int FADE_IN_TICKS = 10;
    private static final int STAY_TICKS = 50;
    private static final int FADE_OUT_TICKS = 15;

    private static final Map<UUID, Boolean> INSIDE = new HashMap<>();

    private SpawnZoneTitles() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(SpawnZoneTitles::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> INSIDE.remove(handler.getPlayer().getUUID()));
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
        }
    }

    /** Returns the subtitle shown to the player, or null when nothing changed for them. */
    public static Component update(ServerPlayer player) {
        String protections = protections(player.level());
        if (protections == null) {
            INSIDE.remove(player.getUUID());
            return null;
        }

        Boolean wasInside = INSIDE.get(player.getUUID());
        boolean inside = isInside(player, Boolean.TRUE.equals(wasInside));
        // Combat suspends the protection, so wait for it to end before announcing it.
        if (inside && wasInside != null && !wasInside && CombatLoggingRules.isInCombat(player)) {
            return null;
        }

        INSIDE.put(player.getUUID(), inside);
        if (wasInside == null || wasInside == inside) {
            return null;
        }
        return show(player, inside, protections);
    }

    private static boolean isInside(ServerPlayer player, boolean wasInside) {
        int radius = FairlandsGameRules.spawnProtectionRadius(player.level());
        int edge = wasInside ? radius : Math.max(1, radius - EDGE_MARGIN);
        return SpawnAreaRules.isOverworld(player.level()) && radius > 0
                && SpawnAreaRules.isWithinRadius(player.level(), player.blockPosition(), edge);
    }

    private static String protections(ServerLevel level) {
        if (!FairlandsGameRules.spawnProtectionEnabled(level) || !FairlandsGameRules.spawnZoneTitlesEnabled(level)) {
            return null;
        }

        boolean pvp = FairlandsGameRules.spawnProtectionPvpEnabled(level) && level.getGameRules().get(GameRules.PVP);
        boolean explosions = FairlandsGameRules.spawnProtectionExplosionsEnabled(level);
        if (pvp && explosions) {
            return "pvp_and_explosions";
        }
        if (pvp) {
            return "pvp";
        }
        return explosions ? "explosions" : null;
    }

    private static Component show(ServerPlayer player, boolean entered, String protections) {
        String key = "message.fairlands.spawn_zone." + (entered ? "entered" : "left");
        Component title = Component.translatable(key).withStyle(entered ? ChatFormatting.GREEN : ChatFormatting.RED);
        Component subtitle = Component.translatable(key + "." + protections);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(FADE_IN_TICKS, STAY_TICKS, FADE_OUT_TICKS));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        return subtitle;
    }
}
