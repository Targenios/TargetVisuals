package com.targetvisuals.mixin;

import com.targetvisuals.config.Config;

import net.minecraft.client.renderer.fog.FogRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Кастомный туман: множитель дистанции тумана из настроек.
 * Изменяет только целочисленный параметр (float-множитель из конфига),
 * не трогает графическое устройство — безопасно под VulkanMod.
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {

	@ModifyArg(method = "setupFog", at = @At(value = "HEAD", ordinal = 0))
	private static int targetvisuals$fogDistance(int renderDistanceInChunks) {
		float factor = Config.get().fogDistance;
		if (factor == 1.0F) {
			return renderDistanceInChunks;
		}
		return Math.max(2, Math.round(renderDistanceInChunks * factor));
	}
}
