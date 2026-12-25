package com.akitain.fairlands.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import static com.akitain.fairlands.gametest.TestPlayers.dieAndRespawn;
import static com.akitain.fairlands.gametest.TestPlayers.join;
import static com.akitain.fairlands.gametest.TestPlayers.leave;

public final class DeathTests {
    @GameTest
    public void deathKeepsGearDropsRest(GameTestHelper h) {
        ServerPlayer p = join(h);
        p.getInventory().setItem(3, new ItemStack(Items.IRON_SWORD));
        p.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 12));
        p.getInventory().setItem(11, new ItemStack(Items.FILLED_MAP));
        p.getInventory().setItem(12, new ItemStack(Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        ServerPlayer n = dieAndRespawn(p);
        h.assertTrue(n.getInventory().getItem(3).is(Items.IRON_SWORD), "sword kept in its slot");
        h.assertTrue(n.getInventory().getItem(10).isEmpty(), "diamonds dropped");
        h.assertTrue(n.getInventory().getItem(11).is(Items.FILLED_MAP), "map kept");
        h.assertTrue(n.getInventory().getItem(12).isEmpty(), "unworn armour dropped");
        h.assertTrue(n.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "worn helmet kept");
        h.assertTrue(n.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD), "offhand shield kept");
        leave(n);
        h.succeed();
    }

    @GameTest
    public void deathDestroysVanishingTool(GameTestHelper h) {
        ServerPlayer p = join(h);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        p.getInventory().setItem(0, sword);
        ServerPlayer n = dieAndRespawn(p);
        h.assertTrue(n.getInventory().getItem(0).isEmpty(), "vanishing sword destroyed");
        leave(n);
        h.succeed();
    }

    @GameTest
    public void deathKeepsHalfOfUnspentXp(GameTestHelper h) {
        ServerPlayer p = join(h);
        p.giveExperiencePoints(1395);
        h.assertValueEqual(p.experienceLevel, 30, "level before death");
        ServerPlayer n = dieAndRespawn(p);
        h.assertValueEqual(n.totalExperience, 697, "xp kept");
        leave(n);
        h.succeed();
    }

    @GameTest
    public void deathDoesNotRefundSpentXp(GameTestHelper h) {
        ServerPlayer p = join(h);
        p.giveExperiencePoints(1395);
        p.giveExperienceLevels(-30);
        h.assertValueEqual(p.experienceLevel, 0, "level after spending 30 levels");
        ServerPlayer n = dieAndRespawn(p);
        int level = n.experienceLevel;
        leave(n);
        h.assertValueEqual(level, 0, "level after dying with 0 levels");
        h.succeed();
    }

    @GameTest
    public void deathKeepsHalfOfXpGrantedAsLevels(GameTestHelper h) {
        ServerPlayer p = join(h);
        p.giveExperienceLevels(30);
        ServerPlayer n = dieAndRespawn(p);
        int level = n.experienceLevel;
        leave(n);
        h.assertTrue(level > 0, "player with 30 granted levels kept some xp, got level " + level);
        h.succeed();
    }

    @GameTest
    public void deathKeepsHalfOfXpAcrossEveryLevelCurve(GameTestHelper h) {
        for (int points : new int[]{0, 5, 100, 352, 800, 1507, 5000, 50000}) {
            ServerPlayer p = join(h);
            p.giveExperiencePoints(points);
            int dropped = Math.min(p.experienceLevel * 7, 1000);
            ServerPlayer n = dieAndRespawn(p);
            int expected = Math.min(points / 2, Math.max(0, points - dropped));
            h.assertTrue(Math.abs(n.totalExperience - expected) <= 1, points + " points should keep " + expected + ", kept " + n.totalExperience);
            leave(n);
        }
        h.succeed();
    }
}
