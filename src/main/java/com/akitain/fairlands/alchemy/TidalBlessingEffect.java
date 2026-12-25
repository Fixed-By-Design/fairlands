package com.akitain.fairlands.alchemy;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

// Only gives the potion its name and colour. The heart is granted when the draught is drunk, never by the
// effect itself, because clouds and arrows can apply an effect many times from a single potion.
public class TidalBlessingEffect extends MobEffect {
    public TidalBlessingEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
