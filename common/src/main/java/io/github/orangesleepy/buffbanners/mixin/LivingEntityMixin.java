package io.github.orangesleepy.buffbanners.mixin;

import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.buff.KillTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected boolean dead;

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float buffbanners$modifyDamage(float amount, DamageSource source) {
        return BuffTracker.modifyDamage((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void buffbanners$countKill(DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!dead && !self.isRemoved() && !self.level().isClientSide && source.getEntity() instanceof ServerPlayer player) {
            KillTracker.onKill(player, self);
        }
    }
}
