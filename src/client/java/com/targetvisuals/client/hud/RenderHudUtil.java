package com.targetvisuals.client.hud;

import net.minecraft.util.ARGB;

/** Маленькие хелперы для HUD-рисования. */
final class RenderHudUtil {

	/** ARGB из альфы 0..1 и RGB-цвета. */
	static int argb(float alpha, int rgb) {
		return ARGB.colorFromFloat(alpha, (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
	}

	private RenderHudUtil() {
	}
}
