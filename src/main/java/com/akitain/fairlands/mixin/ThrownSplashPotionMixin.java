package com.akitain.fairlands.mixin;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Splash potions skip effects shorter than a second, and the tidal blessing lasts a single tick.
@Mixin(ThrownSplashPotion.class)
public abstract class ThrownSplashPotionMixin {
    @WrapOperation(method = "onHitAsPotion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;endsWithin(I)Z"))
    private boolean fairlands$keepTidalBlessing(MobEffectInstance effect, int ticks, Operation<Boolean> original) {
        return !effect.is(FairlandsAlchemy.TIDAL_BLESSING) && original.call(effect, ticks);
    }
}
