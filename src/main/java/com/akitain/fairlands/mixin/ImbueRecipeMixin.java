package com.akitain.fairlands.mixin;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ImbueRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Every arrow of the tides grants a heart, so eight from one draught would make hearts of the sea worthless.
@Mixin(ImbueRecipe.class)
public abstract class ImbueRecipeMixin {
    @ModifyReturnValue(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private ItemStack fairlands$craftOneArrowOfTheTides(ItemStack result) {
        return FairlandsAlchemy.isTidalDraught(result) ? result.copyWithCount(1) : result;
    }
}
