package com.akitain.fairlands.mixin;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.akitain.fairlands.health.BonusHeartsRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PotionContents.class)
public abstract class PotionContentsMixin {
    @Inject(method = "onConsume", at = @At("TAIL"))
    private void fairlands$grantBonusHeart(Level level, LivingEntity user, ItemStack stack, Consumable consumable, CallbackInfo callbackInfo) {
        if (user instanceof ServerPlayer player && ((PotionContents) (Object) this).is(FairlandsAlchemy.TIDAL_DRAUGHT)) {
            BonusHeartsRules.grantHeart(player);
        }
    }
}
