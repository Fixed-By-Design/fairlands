package com.akitain.fairlands.spawn;

import com.akitain.fairlands.combat.CombatLoggingRules;
import com.akitain.fairlands.rule.FairlandsGameRules;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class SpawnProtectionRules {
    private static final Component PROTECTED_SPAWN_MESSAGE = Component.literal("Spawn is protected.");

    private SpawnProtectionRules() {
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(SpawnProtectionRules::canDamageEntity);
    }

    public static boolean protectsBlock(ServerLevel level, BlockPos pos) {
        return FairlandsGameRules.spawnProtectionExplosionsEnabled(level) && isProtected(level, pos);
    }

    public static boolean blocksWitherSpawn(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        return isProtected(serverLevel, pos);
    }

    private static boolean canDamageEntity(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer victim)) {
            return true;
        }

        ServerPlayer attacker = responsiblePlayer(source.getEntity());
        if (attacker == null || attacker == victim || !FairlandsGameRules.spawnProtectionPvpEnabled(victim.level())) {
            return true;
        }
        if (!isShielded(victim) && !isShielded(attacker)) {
            return true;
        }

        sendProtectedSpawnMessage(attacker);
        return false;
    }

    private static ServerPlayer responsiblePlayer(Entity attacker) {
        if (attacker instanceof ServerPlayer player) {
            return player;
        }
        return attacker instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner ? owner : null;
    }

    // A fight started outside follows both players in, so spawn is no escape from combat.
    private static boolean isShielded(ServerPlayer player) {
        return isProtected(player.level(), player.blockPosition()) && !CombatLoggingRules.isInCombat(player);
    }

    private static boolean isProtected(ServerLevel level, BlockPos pos) {
        if (!SpawnAreaRules.isOverworld(level) || !FairlandsGameRules.spawnProtectionEnabled(level)) {
            return false;
        }

        int radius = FairlandsGameRules.spawnProtectionRadius(level);
        return SpawnAreaRules.isWithinRadius(level, pos, radius);
    }

    private static void sendProtectedSpawnMessage(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(PROTECTED_SPAWN_MESSAGE);
        }
    }
}
