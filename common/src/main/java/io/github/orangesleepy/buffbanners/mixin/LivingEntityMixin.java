package io.github.orangesleepy.buffbanners.mixin;

import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Scales damage before armor, enchantments and everything else see it. */
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float buffbanners$modifyDamage(float amount, ServerLevel level, DamageSource source) {
        return BuffTracker.modifyDamage((LivingEntity) (Object) this, source, amount);
    }
}
