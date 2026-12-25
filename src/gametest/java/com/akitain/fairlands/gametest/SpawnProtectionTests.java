package com.akitain.fairlands.gametest;

import com.akitain.fairlands.rule.FairlandsGameRules;
import com.akitain.fairlands.spawn.SpawnProtectionRules;
import com.akitain.fairlands.spawn.SpawnSetupRules;
import com.akitain.fairlands.world.WorldProgressionRules;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.storage.LevelData;

import static com.akitain.fairlands.gametest.TestPlayers.floor;
import static com.akitain.fairlands.gametest.TestPlayers.join;
import static com.akitain.fairlands.gametest.TestPlayers.leave;
import static com.akitain.fairlands.gametest.TestPlayers.moveFromSpawn;

public final class SpawnProtectionTests {
    @GameTest
    public void spawnBlocksPvpInsideAllowsOutside(GameTestHelper h) {
        ServerPlayer a = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(a, 100);
        moveFromSpawn(v, 101);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 5);
        h.assertValueEqual(v.getHealth(), 20f, "health inside spawn");
        moveFromSpawn(a, 5000);
        moveFromSpawn(v, 5001);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 5);
        h.assertTrue(v.getHealth() < 20f, "damage applies outside spawn");
        leave(a);
        leave(v);
        h.succeed();
    }

    @GameTest
    public void protectedAttackerCannotHitOutside(GameTestHelper h) {
        ServerPlayer a = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(a, 699);
        moveFromSpawn(v, 702);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 5);
        float victim = v.getHealth();
        a.hurtServer(a.level(), a.damageSources().playerAttack(v), 5);
        float attacker = a.getHealth();
        leave(a);
        leave(v);
        h.assertTrue(victim == 20f || attacker < 20f, "attacker in spawn deals damage (victim " + victim + ") while immune (attacker " + attacker + ")");
        h.succeed();
    }

    @GameTest
    public void spawnBlocksPetAttacks(GameTestHelper h) {
        ServerPlayer owner = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(v, 50);
        var wolf = EntityType.WOLF.create(h.getLevel(), EntitySpawnReason.COMMAND);
        wolf.tame(owner);
        v.hurtServer(v.level(), v.damageSources().mobAttack(wolf), 5);
        float health = v.getHealth();
        leave(owner);
        leave(v);
        h.assertValueEqual(health, 20f, "health after another player's wolf bites inside spawn");
        h.succeed();
    }

    @GameTest
    public void taggedPlayerCannotHideInSpawn(GameTestHelper h) {
        ServerPlayer a = join(h);
        ServerPlayer v = join(h);
        moveFromSpawn(a, 705);
        moveFromSpawn(v, 704);
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 2);
        moveFromSpawn(v, 699);
        v.invulnerableTime = 0;
        float before = v.getHealth();
        v.hurtServer(v.level(), v.damageSources().playerAttack(a), 2);
        float after = v.getHealth();
        leave(a);
        leave(v);
        h.assertTrue(after < before, "a player tagged in combat became immune by stepping into spawn");
        h.succeed();
    }

    @GameTest
    public void spawnExplosionKeepsBlocksAndStartsNoFire(GameTestHelper h) {
        floor(h);
        h.setBlock(4, 2, 4, Blocks.DIRT);
        BlockPos c = h.absolutePos(new BlockPos(4, 3, 4));
        h.assertTrue(SpawnProtectionRules.protectsBlock(h.getLevel(), c), "setup: test area is in the protected zone");
        h.getLevel().explode(null, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 5f, true, Level.ExplosionInteraction.BLOCK);
        h.assertBlockPresent(Blocks.DIRT, 4, 2, 4);
        int fire = 0;
        for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(7, 5, 7)))) {
            if (h.getLevel().getBlockState(p).is(Blocks.FIRE)) {
                fire++;
                h.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
        h.assertValueEqual(fire, 0, "fire blocks left by a protected explosion");
        h.succeed();
    }

    @GameTest
    public void windChargeStillTriggersBlocksInSpawn(GameTestHelper h) {
        floor(h);
        h.setBlock(4, 2, 4, Blocks.OAK_TRAPDOOR);
        BlockPos c = h.absolutePos(new BlockPos(4, 3, 4));
        h.getLevel().explode(null, c.getX() + 0.5, c.getY() + 0.2, c.getZ() + 0.5, 1.2f, false, Level.ExplosionInteraction.TRIGGER);
        h.assertBlockProperty(new BlockPos(4, 2, 4), TrapDoorBlock.OPEN, true);
        h.succeed();
    }

    @GameTest
    public void explosionJustOutsideCannotBreakSpawnBlocks(GameTestHelper h) {
        h.setBlock(3, 2, 4, Blocks.DIRT);
        ServerLevel level = h.getLevel();
        BlockPos inside = h.absolutePos(new BlockPos(3, 2, 4));
        BlockPos spawn = WorldProgressionRules.worldSpawn(level);
        double dist = Math.sqrt(Math.pow(inside.getX() - spawn.getX(), 2) + Math.pow(inside.getZ() - spawn.getZ(), 2));
        int radius = (int) Math.ceil(dist);
        BlockPos outside = inside;
        double best = dist;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos q = inside.offset(dx, 0, dz);
            double d = Math.sqrt(Math.pow(q.getX() - spawn.getX(), 2) + Math.pow(q.getZ() - spawn.getZ(), 2));
            if (d > best) { best = d; outside = q; }
        }
        var rules = level.getGameRules();
        rules.set(FairlandsGameRules.SPAWN_PROTECTION_RADIUS, radius, level.getServer());
        boolean centreFree = !SpawnProtectionRules.protectsBlock(level, outside);
        level.explode(null, outside.getX() + 0.5, outside.getY() + 0.5, outside.getZ() + 0.5, 4f, false, Level.ExplosionInteraction.TNT);
        rules.set(FairlandsGameRules.SPAWN_PROTECTION_RADIUS, 700, level.getServer());
        h.assertTrue(centreFree, "setup: explosion centre is outside");
        h.assertBlockPresent(Blocks.DIRT, 3, 2, 4);
        h.succeed();
    }

    @GameTest
    public void respawnPointRules(GameTestHelper h) {
        ServerPlayer p = join(h);
        BlockPos spawn = WorldProgressionRules.worldSpawn(p.level());
        SpawnSetupRules.trySetRespawnPosition(p, config(Level.OVERWORLD, spawn.offset(2100, 0, 0)), false);
        h.assertTrue(p.getRespawnConfig() == null, "bed at 2100 blocks refused");
        SpawnSetupRules.trySetRespawnPosition(p, config(Level.OVERWORLD, spawn.offset(1900, 0, 0)), false);
        h.assertTrue(p.getRespawnConfig() != null, "bed at 1900 blocks accepted");
        leave(p);
        h.succeed();
    }

    @GameTest
    public void explosionOutsideSpawnStillBreaksBlocks(GameTestHelper h) {
        h.setBlock(3, 2, 4, Blocks.DIRT);
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(4, 2, 4));
        level.getGameRules().set(FairlandsGameRules.SPAWN_PROTECTION, false, level.getServer());
        level.explode(null, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 4f, false, Level.ExplosionInteraction.TNT);
        level.getGameRules().set(FairlandsGameRules.SPAWN_PROTECTION, true, level.getServer());
        h.assertBlockNotPresent(Blocks.DIRT, 3, 2, 4);
        h.succeed();
    }

    private static ServerPlayer.RespawnConfig config(net.minecraft.resources.ResourceKey<Level> dim, BlockPos pos) {
        return new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(dim, pos, 0, 0), true);
    }
}
