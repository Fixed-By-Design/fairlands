package com.akitain.fairlands.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

import static com.akitain.fairlands.gametest.TestPlayers.dieAndRespawn;
import static com.akitain.fairlands.gametest.TestPlayers.floor;
import static com.akitain.fairlands.gametest.TestPlayers.join;
import static com.akitain.fairlands.gametest.TestPlayers.leave;
import static com.akitain.fairlands.gametest.TestPlayers.moveFromSpawn;

public final class CombatTests {
    @GameTest
    public void damageCapsApplyToPlayers(GameTestHelper h) {
        ServerPlayer p = join(h);
        ServerLevel level = p.level();
        moveFromSpawn(p, 5000);
        var crystal = EntityType.END_CRYSTAL.create(level, EntitySpawnReason.COMMAND);
        var tnt = EntityType.TNT_MINECART.create(level, EntitySpawnReason.COMMAND);
        assertCapped(h, p, source(level, DamageTypes.EXPLOSION, crystal, null), 8);
        assertCapped(h, p, source(level, DamageTypes.EXPLOSION, tnt, null), 8);
        assertCapped(h, p, source(level, DamageTypes.BAD_RESPAWN_POINT, null, null), 8);
        assertCapped(h, p, source(level, DamageTypes.MACE_SMASH, null, null), 16);
        assertCapped(h, p, source(level, DamageTypes.SPEAR, null, null), 14);
        leave(p);
        h.succeed();
    }

    @GameTest
    public void combatLogPenaltyAppliesOnReconnect(GameTestHelper h) {
        ServerPlayer a = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(a, 5000);
        moveFromSpawn(v, 5001);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 2);
        GameProfile profile = v.getGameProfile();
        leave(v);
        ServerPlayer back = join(h, profile);
        h.assertValueEqual(back.getMaxHealth(), 10f, "max health after combat logging");
        leave(back);
        ServerPlayer again = join(h, profile);
        h.assertValueEqual(again.getMaxHealth(), 10f, "penalty survives another reconnect");
        leave(a);
        leave(again);
        h.succeed();
    }

    @GameTest
    public void combatTagClearsOnDeath(GameTestHelper h) {
        ServerPlayer a = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(a, 5000);
        moveFromSpawn(v, 5001);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 2);
        ServerPlayer n = dieAndRespawn(v);
        GameProfile profile = n.getGameProfile();
        leave(n);
        ServerPlayer back = join(h, profile);
        h.assertValueEqual(back.getMaxHealth(), 20f, "no penalty after a fair death");
        leave(a);
        leave(back);
        h.succeed();
    }

    @GameTest(maxTicks = 80)
    public void creeperHurtsButKeepsBlocks(GameTestHelper h) {
        floor(h);
        h.setBlock(5, 2, 4, Blocks.DIRT);
        var creeper = h.spawn(EntityType.CREEPER, new BlockPos(4, 2, 4));
        creeper.ignite();
        h.runAfterDelay(50, () -> {
            h.assertTrue(creeper.isRemoved(), "creeper exploded");
            h.assertBlockPresent(Blocks.DIRT, 5, 2, 4);
            h.succeed();
        });
    }

    private static void assertCapped(GameTestHelper h, ServerPlayer p, DamageSource source, float cap) {
        p.setHealth(20);
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), source, 100);
        h.assertValueEqual(20 - p.getHealth(), cap, "damage from " + source.getMsgId());
    }

    private static DamageSource source(ServerLevel level, net.minecraft.resources.ResourceKey<DamageType> type, Entity direct, Entity cause) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), direct, cause);
    }
}
