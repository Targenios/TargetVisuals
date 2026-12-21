package com.targetvisuals.mixin;

import com.targetvisuals.client.effect.Zoom;
import com.targetvisuals.config.Config;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Зум и отключение тряски камеры при уроне.
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

	@Inject(method = "getFov", at = @At("RETURN"))
	private void targetvisuals$applyZoom(Camera camera, float partialTicks, boolean applyEffects, CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Zoom.adjust(cir.getReturnValueF()));
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void targetvisuals$noHurtCam(PoseStack poseStack, float a, CallbackInfo ci) {
		if (Config.get().noHurtCam) {
			ci.cancel();
		}
	}
}
