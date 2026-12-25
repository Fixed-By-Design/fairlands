package com.akitain.fairlands.mixin;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// A thrown tidal draught grants nothing, so refuse the brew instead of wasting a heart of the sea.
@Mixin(PotionBrewing.class)
public abstract class PotionBrewingMixin {
    @Inject(method = "hasContainerMix", at = @At("HEAD"), cancellable = true)
    private void fairlands$keepTidalDraughtDrinkable(ItemStack potion, ItemStack ingredient, CallbackInfoReturnable<Boolean> callbackInfo) {
        if (FairlandsAlchemy.isTidalDraught(potion)) {
            callbackInfo.setReturnValue(false);
        }
    }
}
