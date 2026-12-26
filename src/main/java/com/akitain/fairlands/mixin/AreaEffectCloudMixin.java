package com.akitain.fairlands.mixin;

import com.akitain.fairlands.alchemy.FairlandsAlchemy;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Clouds reapply their effects every second, which turned one lingering draught into a full set of hearts.
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin {
    @Unique
    private static final int LONGER_THAN_ANY_CLOUD = 20 * 60 * 60;

    @Shadow
    private PotionContents potionContents;

    @ModifyExpressionValue(method = "serverTick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/AreaEffectCloud;reapplicationDelay:I"))
    private int fairlands$grantOneHeartPerCloud(int delay) {
        return this.potionContents.is(FairlandsAlchemy.TIDAL_DRAUGHT) ? LONGER_THAN_ANY_CLOUD : delay;
    }
}
