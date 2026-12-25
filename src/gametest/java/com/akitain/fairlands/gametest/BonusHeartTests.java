package com.akitain.fairlands.gametest;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.akitain.fairlands.health.BonusHeartsRules;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import static com.akitain.fairlands.gametest.TestPlayers.dieAndRespawn;
import static com.akitain.fairlands.gametest.TestPlayers.floor;
import static com.akitain.fairlands.gametest.TestPlayers.join;
import static com.akitain.fairlands.gametest.TestPlayers.leave;

public final class BonusHeartTests {
    private static ItemStack draught() {
        return PotionContents.createItemStack(Items.POTION, FairlandsAlchemy.TIDAL_DRAUGHT);
    }

    @GameTest
    public void drinkingGrantsOneHeartUpToTheCapAndDeathWipesThem(GameTestHelper h) {
        ServerPlayer p = join(h);
        for (int i = 1; i <= 7; i++) {
            draught().finishUsingItem(p.level(), p);
            h.assertValueEqual(BonusHeartsRules.getHearts(p), Math.min(i, 5), "hearts after draught " + i);
        }
        h.assertValueEqual(p.getMaxHealth(), 30f, "max health at cap");
        ServerPlayer n = dieAndRespawn(p);
        h.assertValueEqual(BonusHeartsRules.getHearts(n), 0, "hearts after death");
        h.assertValueEqual(n.getMaxHealth(), 20f, "max health after death");
        leave(n);
        h.succeed();
    }

    @GameTest
    public void draughtCannotBecomeSplashOrLingering(GameTestHelper h) {
        PotionBrewing brewing = h.getLevel().potionBrewing();
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        h.assertTrue(brewing.hasMix(water, new ItemStack(Items.GUNPOWDER)), "other potions still brew into splash potions");
        h.assertFalse(brewing.hasMix(draught(), new ItemStack(Items.GUNPOWDER)), "tidal draught refuses gunpowder");
        h.succeed();
    }

    @GameTest(maxTicks = 200)
    public void lingeringCloudGrantsNoHeart(GameTestHelper h) {
        floor(h);
        ServerPlayer p = join(h);
        ItemStack stack = PotionContents.createItemStack(Items.LINGERING_POTION, FairlandsAlchemy.TIDAL_DRAUGHT);
        ThrownLingeringPotion potion = new ThrownLingeringPotion(h.getLevel(), p.getX(), p.getY() + 1.5, p.getZ(), stack);
        potion.setDeltaMovement(0, -0.6, 0);
        h.getLevel().addFreshEntity(potion);
        h.onEachTick(p::doTick);
        h.runAfterDelay(150, () -> {
            int hearts = BonusHeartsRules.getHearts(p);
            leave(p);
            h.assertValueEqual(hearts, 0, "hearts from a lingering cloud");
            h.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void tippedArrowGrantsNoHeart(GameTestHelper h) {
        floor(h);
        ServerPlayer p = join(h);
        ItemStack stack = PotionContents.createItemStack(Items.TIPPED_ARROW, FairlandsAlchemy.TIDAL_DRAUGHT);
        Arrow arrow = new Arrow(h.getLevel(), p.getX(), p.getY() + 3.5, p.getZ(), stack, null);
        arrow.setDeltaMovement(0, -1.5, 0);
        h.getLevel().addFreshEntity(arrow);
        h.runAfterDelay(20, () -> {
            int hearts = BonusHeartsRules.getHearts(p);
            boolean hit = p.getHealth() < p.getMaxHealth() || hearts > 0;
            leave(p);
            h.assertTrue(hit, "setup: the arrow hit the player");
            h.assertValueEqual(hearts, 0, "hearts from a tipped arrow");
            h.succeed();
        });
    }
}
