package com.targetvisuals.client.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.ARGB;

/** Вспомогательная отрисовка для HUD: панели, бары, иконки. */
final class GuiStyleHelper {

	static final int ACCENT_BORDER = 0xFF9B6CFF;

	/** Полупрозрачная панель с тонкой фиолетовой рамкой. */
	static void panel(GuiGraphics g, int x, int y, int w, int h, float alpha, int border) {
		int bg = ARGB.colorFromFloat(alpha * 0.6F, 0.05F, 0.05F, 0.08F);
		int col = ARGB.colorFromFloat(alpha, (border >> 16 & 255) / 255.0F, (border >> 8 & 255) / 255.0F, (border & 255) / 255.0F);
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w, y + 1, col);
		g.fill(x, y + h - 1, x + w, y + h, col);
		g.fill(x, y, x + 1, y + h, col);
		g.fill(x + w - 1, y, x + w, y + h, col);
	}

	/** Полоса с фоном, заливкой и подсветкой сверху. */
	static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, ARGB.colorFromFloat(0.75F, 0, 0, 0));
		g.fill(x, y, x + w, y + h, ARGB.colorFromFloat(0.35F, 0.22F, 0.22F, 0.27F));
		float clamped = Math.max(0.0F, Math.min(1.0F, frac));
		int filled = (int) (w * clamped);
		if (filled > 0) {
			g.fill(x, y, x + filled, y + h, color);
			g.fill(x, y, x + filled, y + 1, ARGB.colorFromFloat(0.35F, 1, 1, 1));
		}
	}

	/** Аккуратная иконка головы игрока (чистая GUI-отрисовка). */
	static void headIcon(GuiGraphics g, int x, int y, int size, int accent, float alpha) {
		int cx = x + size / 2;
		int headH = (int) (size * 0.62);
		int headW = (int) (size * 0.5);
		int headX = cx - headW / 2;
		int headY = y + (int) (size * 0.18);
		int face = ARGB.colorFromFloat(alpha, (accent >> 16 & 255) / 255.0F, (accent >> 8 & 255) / 255.0F, (accent & 255) / 255.0F);
		int dark = ARGB.colorFromFloat(alpha * 0.5F, 0.1F, 0.1F, 0.15F);
		// Голова.
		g.fill(headX, headY, headX + headW, headY + headH, face);
		g.fill(headX, headY, headX + headW, headY + 2, dark);
		// Глаза.
		int eyeY = headY + headH / 3;
		g.fill(headX + headW / 4, eyeY, headX + headW / 4 + 3, eyeY + 2, dark);
		g.fill(headX + headW * 3 / 4 - 3, eyeY, headX + headW * 3 / 4, eyeY + 2, dark);
	}

	private GuiStyleHelper() {
	}
}
