package com.targetvisuals.client.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.ARGB;

/** Маленькие хелперы для HUD-рисования. */
final class RenderHudUtil {

	/** ARGB из альфа 0..1 и RGB-цвета. */
	static int argb(float alpha, int rgb) {
		return ARGB.colorFromFloat(alpha, (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
	}

	/**
	 * Плавная панель: полупрозрачный фон + цветная рамка 1px.
	 * Чисто ванильными fill — без прямого GL.
	 */
	static void panel(GuiGraphics g, int x, int y, int w, int h, float alpha, int borderColor) {
		int bg = argb(alpha * 0.62F, 0xFF101018);
		int border = argb(alpha, borderColor);
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);
	}

	/**
	 * Полоса (например, здоровье): тёмный фон, цветная заливка,
	 * цвет по уровню.
	 */
	static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, argb(0.75F, 0xFF000000));
		g.fill(x, y, x + w, y + h, argb(0.35F, 0xFF3A3A44));
		float clamped = Math.max(0.0F, Math.min(1.0F, frac));
		int filled = (int) (w * clamped);
		if (filled > 0) {
			g.fill(x, y, x + filled, y + h, color);
			g.fill(x, y, x + filled, y + 1, argb(0.35F, 0xFFFFFFFF));
		}
	}

	private RenderHudUtil() {
	}
}
