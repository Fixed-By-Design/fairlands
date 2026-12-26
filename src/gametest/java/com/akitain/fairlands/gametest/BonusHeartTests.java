package com.akitain.fairlands.gametest;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.akitain.fairlands.health.BonusHeartsRules;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    @GameTest(maxTicks = 60)
    public void splashGrantsOneHeartToEveryPlayerHit(GameTestHelper h) {
        floor(h);
        ServerPlayer first = join(h);
        ServerPlayer second = join(h);
        ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, FairlandsAlchemy.TIDAL_DRAUGHT);
        ThrownSplashPotion potion = new ThrownSplashPotion(h.getLevel(), first.getX(), first.getY() + 1.5, first.getZ(), stack);
        potion.setDeltaMovement(0, -0.6, 0);
        h.getLevel().addFreshEntity(potion);
        h.runAfterDelay(30, () -> {
            int firstHearts = BonusHeartsRules.getHearts(first);
            int secondHearts = BonusHeartsRules.getHearts(second);
            leave(first);
            leave(second);
            h.assertValueEqual(firstHearts, 1, "hearts of the first player");
            h.assertValueEqual(secondHearts, 1, "hearts of the second player");
            h.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void lingeringCloudGrantsOneHeartAtMost(GameTestHelper h) {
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
            h.assertValueEqual(hearts, 1, "hearts after standing in one cloud for seven seconds");
            h.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void tippedArrowGrantsOneHeart(GameTestHelper h) {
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
            h.assertValueEqual(hearts, 1, "hearts from a tipped arrow");
            h.succeed();
        });
    }

    @GameTest
    public void oneLingeringDraughtCraftsOneArrow(GameTestHelper h) {
        ItemStack tides = craftArrows(h, FairlandsAlchemy.TIDAL_DRAUGHT);
        h.assertTrue(FairlandsAlchemy.isTidalDraught(tides), "the arrow keeps the potion");
        h.assertValueEqual(tides.getCount(), 1, "arrows of the tides per lingering draught");
        h.assertValueEqual(craftArrows(h, Potions.HEALING).getCount(), 8, "arrows from any other lingering potion");
        h.succeed();
    }

    private static ItemStack craftArrows(GameTestHelper h, Holder<Potion> potion) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, new ItemStack(Items.ARROW)));
        grid.set(4, PotionContents.createItemStack(Items.LINGERING_POTION, potion));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .orElseThrow().value().assemble(input);
    }
}
