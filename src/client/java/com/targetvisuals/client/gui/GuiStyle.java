package com.targetvisuals.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Единая графическая тема GUI TargetVisuals 2.0:
 * тёмный графит, фиолетово-сиреневые акценты, скруглённые панели.
 * Отрисовка — только ванильные fill/lines (VulkanMod-safe).
 */
public final class GuiStyle {

	// Цвета темы (ARGB).
	public static final int BG_DEEP = 0xFF0E0F14;
	public static final int BG_PANEL = 0xCC14161F;
	public static final int BG_PANEL_HIGHLIGHT = 0x22FFFFFF;
	public static final int ACCENT = 0xFF9B6CFF;
	public static final int ACCENT_SOFT = 0xFFC8A8FF;
	public static final int ACCENT_GLOW = 0x559B6CFF;
	public static final int TEXT = 0xFFE8E8F0;
	public static final int TEXT_DIM = 0xAA9AA0B0;
	public static final int BORDER = 0x664A3A6E;
	public static final int TRACK = 0x33FFFFFF;

	/** Скруглённый прямоугольник (скругление углов по круглым дугам). */
	public static void roundedPanel(GuiGraphics g, int x, int y, int w, int h, float alpha, int fill, int border) {
		int radius = 8;
		int x1 = x + w;
		int y1 = y + h;
		// Фон.
		fillRectRounded(g, x, y, w, h, radius, fill);
		if (border != 0) {
			int col = ARGB.colorFromFloat(alpha, (border >> 16 & 255) / 255.0F, (border >> 8 & 255) / 255.0F, (border & 255) / 255.0F);
			// Верхняя и нижняя грань.
			for (int i = 0; i < radius; i++) {
				float dy = radius - i;
				int dx = (int) Math.round(Mth.sqrt(Mth.clamp((radius * radius - dy * dy), 0.0F, radius * radius)));
				g.fill(x + radius - dx - 1, y + i, x + radius + dx, y + i + 1, col);
				g.fill(x1 - radius - dx, y + i, x1 - radius + dx + 1, y + i + 1, col);
				g.fill(x + radius - dx - 1, y1 - i - 1, x + radius + dx, y1 - i, col);
				g.fill(x1 - radius - dx, y1 - i - 1, x1 - radius + dx + 1, y1 - i, col);
			}
			// Прямые участки.
			g.fill(x + radius, y, x1 - radius, y + 1, col);
			g.fill(x + radius, y1 - 1, x1 - radius, y1, col);
			g.fill(x, y + radius, x + 1, y1 - radius, col);
			g.fill(x1 - 1, y + radius, x1, y1 - radius, col);
		}
	}

	private static void fillRectRounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
		int x1 = x + w;
		int y1 = y + h;
		g.fill(x + radius, y, x1 - radius, y1, color);
		g.fill(x, y + radius, x1, y1 - radius, color);
		// Углы — построчное заполнение по дугам.
		for (int i = 0; i < radius; i++) {
			float dy = radius - i - 0.5F;
			int dx = (int) Math.round(Mth.sqrt(Mth.clamp((radius * radius - dy * dy), 0.0F, radius * radius)));
			g.fill(x, y + i, x + radius - dx, y + i + 1, color);
			g.fill(x1 - radius + dx, y + i, x1, y + i + 1, color);
			g.fill(x, y1 - i - 1, x + radius - dx, y1 - i, color);
			g.fill(x1 - radius + dx, y1 - i - 1, x1, y1 - i, color);
		}
	}

	/** Вертикальная полоса-индикатор значения (для ползунков). */
	public static void sliderTrack(GuiGraphics g, int x, int y, int w, int h, float value, int accent) {
		g.fill(x, y, x + w, y + h, TRACK);
		int filled = (int) (w * Mth.clamp(value, 0.0F, 1.0F));
		if (filled > 0) {
			g.fill(x, y, x + filled, y + h, accent);
			g.fill(x, y, x + filled, y + 1, 0x44FFFFFF);
		}
	}

	/** Кнопка- переключатель (switch): тёрка + ручка с плавной анимацией. */
	public static void toggleSwitch(GuiGraphics g, int x, int y, int w, int h, boolean on, float knob, int accent) {
		int trackColor = on ? accent : 0x33FFFFFF;
		g.fill(x, y, x + w, y + h, 0xFF0A0B10);
		// След ползунка.
		for (int i = 0; i < h; i++) {
			float t = (float) i / (h - 1);
			float alpha = on ? (0.35F + 0.4F * t) : 0.12F;
			g.fill(x + 1, y + i, x + w - 1, y + i + 1, ARGB.colorFromFloat(alpha,
				(trackColor >> 16 & 255) / 255.0F, (trackColor >> 8 & 255) / 255.0F, (trackColor & 255) / 255.0F));
		}
		// Ручка.
		int kx = (int) (x + 2 + knob * (w - h - 2));
		int ky = y + 2;
		g.fill(kx - 1, ky - 1, kx + h - 1, ky + h - 1, 0xFFE8E8F0);
		if (on) {
			g.fill(kx, ky, kx + h - 2, ky + 2, ARGB.colorFromFloat(0.6F,
				(accent >> 16 & 255) / 255.0F, (accent >> 8 & 255) / 255.0F, (accent & 255) / 255.0F));
		}
	}

	/** Мелкий аккуратный значок: скруглённый квадрат с галочкой (включено) или сдержанная клетка (выключено). */
	public static void checkIcon(GuiGraphics g, int x, int y, int size, boolean on, int accent) {
		int r = size / 3;
		fillRectRounded(g, x, y, size, size, r, on ? accent : 0x33FFFFFF);
		if (on) {
			int cx = x + size / 2;
			int cy = y + size / 2;
			int col = 0xFF0E0F14;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate((float) (-Math.PI / 4.0));
			g.fill(-size / 4, -1, size / 4 + 2, 1, col);
			g.pose().rotate((float) (Math.PI / 2.0));
			g.fill(-size / 4, -1, size / 4 + 2, 1, col);
			g.pose().popMatrix();
		}
	}

	private GuiStyle() {
	}
}
