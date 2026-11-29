package com.bigdragon.faunasalvaje.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;

import com.bigdragon.faunasalvaje.entity.Griffin;

/**
 * Agacharse desmonta siempre en vanilla. Sobre un grifo en el aire, agacharse es "bajar": no desmonta hasta que el
 * grifo toca el suelo (así no te caes desde las nubes).
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void faunasalvaje$keepRidingFlyingGriffin(CallbackInfoReturnable<Boolean> cir) {
		Player self = (Player) (Object) this;
		if (self.getVehicle() instanceof Griffin griffin && !griffin.onGround() && !griffin.isInWater()) {
			cir.setReturnValue(false);
		}
	}
}
