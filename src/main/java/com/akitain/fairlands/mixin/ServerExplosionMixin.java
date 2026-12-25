package com.akitain.fairlands.mixin;

import com.akitain.fairlands.spawn.SpawnProtectionRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Shadow
    @Final
    private ServerLevel level;
    @Shadow
    @Final
    private Explosion.BlockInteraction blockInteraction;

    // Covers both broken blocks and fire. Wind charges only toggle blocks, so they stay usable at spawn.
    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
    private void fairlands$spareSpawnBlocks(CallbackInfoReturnable<List<BlockPos>> callbackInfo) {
        if (this.blockInteraction == Explosion.BlockInteraction.TRIGGER_BLOCK) {
            return;
        }
        callbackInfo.getReturnValue().removeIf(pos -> SpawnProtectionRules.protectsBlock(this.level, pos));
    }
}
