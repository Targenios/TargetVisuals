package com.targetvisuals.client.hud;

import com.targetvisuals.config.Config;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Вотермарк TargetVisuals 2.0 — одна из ключевых фич.
 * Стили: Minimal, Glass, Premium, Compact. Логотип, название, версия,
 * FPS/пинг, полупрозрачная стеклянная панель, фиолетовые акценты,
 * мягкое свечение и плавное появление. Поддерживает перетаскивание.
 */
public final class Watermark {

	private static final int[] BOUNDS = new int[4];
	private static float fadeAnim;

	public static void reset() {
		fadeAnim = 0.0F;
	}

	public static void tick() {
		fadeAnim = Math.min(1.0F, fadeAnim + 0.04F);
	}

	public static void computeBounds(Config cfg, Minecraft mc) {
		int w = width(cfg, mc.font);
		int h = height(cfg);
		int x = cfg.watermarkX >= 0 ? cfg.watermarkX : mc.getWindow().getGuiScaledWidth() - w - 6;
		int y = cfg.watermarkY >= 0 ? cfg.watermarkY : 6;
		BOUNDS[0] = x;
		BOUNDS[1] = y;
		BOUNDS[2] = w;
		BOUNDS[3] = h;
	}

	public static int[] bounds(Config cfg) {
		return BOUNDS;
	}

	private static int width(Config cfg, Font font) {
		float s = cfg.watermarkScale;
		return (int) (font.width("TARGETVISUALS") * s) + 30;
	}

	private static int height(Config cfg) {
		return cfg.watermarkStyle == Config.WatermarkStyle.PREMIUM ? 58 : 24;
	}

	public static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		Config cfg = Config.get();
		if (!cfg.watermark || mc.player == null || mc.options.hideGui) {
			return;
		}
		computeBounds(cfg, mc);
		int x = BOUNDS[0];
		int y = BOUNDS[1];
		int w = BOUNDS[2];
		int h = BOUNDS[3];
		float alpha = cfg.watermarkOpacity * fadeAnim;
		float s = cfg.watermarkScale;
		Font font = mc.font;

		int accent = cfg.watermarkColor;
		switch (cfg.watermarkStyle) {
			case MINIMAL -> {
				drawText(g, font, "TARGETVISUALS", x, y, s, alpha, accent, false);
				if (cfg.watermarkFps || cfg.watermarkPing) {
					String info = infoLine(mc, cfg);
					drawText(g, font, info, x, y + (int) (14 * s), s * 0.8F, alpha * 0.8F, accent, false);
				}
			}
			case COMPACT -> {
				String line = "TARGETVISUALS " + infoLine(mc, cfg);
				drawText(g, font, line, x, y, s * 0.9F, alpha, accent, false);
			}
			case GLASS -> {
				GuiStyleHelper.panel(g, x, y, w, h, alpha, accent);
				drawLogo(g, x + 8, y + 8, (int) (16 * s), alpha, accent);
				drawText(g, font, "TARGETVISUALS", x + 32, y + 6, s, alpha, accent, true);
				if (cfg.watermarkFps || cfg.watermarkPing) {
					drawText(g, font, infoLine(mc, cfg), x + 32, y + (int) (17 * s), s * 0.75F, alpha * 0.85F, accent, false);
				}
			}
			case PREMIUM -> {
				GuiStyleHelper.panel(g, x, y, w, h, alpha, accent);
				// Свечение под панелью.
				g.fill(x - 2, y + h - 3, x + w + 2, y + h - 2, ARGB.colorFromFloat(alpha * 0.25F,
					(accent >> 16 & 255) / 255.0F, (accent >> 8 & 255) / 255.0F, (accent & 255) / 255.0F));
				drawLogo(g, x + 10, y + 10, (int) (20 * s), alpha, accent);
				drawText(g, font, "TARGETVISUALS", x + 40, y + 8, s, alpha, accent, true);
				if (cfg.watermarkVersion) {
					drawText(g, font, "v2.0.0", x + 40 + font.width("TARGETVISUALS") * (int) s + 6, y + 8,
						s * 0.65F, alpha * 0.7F, accent, false);
				}
				if (cfg.watermarkFps) {
					drawText(g, font, "FPS " + mc.getFps(), x + 12, y + (int) (30 * s), s * 0.8F, alpha * 0.9F, accent, false);
				}
				if (cfg.watermarkPing) {
					int ping = -1;
					if (mc.getConnection() != null) {
						var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
						if (info != null) {
							ping = info.getLatency();
						}
					}
					drawText(g, font, "Ping " + (ping >= 0 ? ping + "ms" : "--"),
						x + 12, y + (int) (44 * s), s * 0.8F, alpha * 0.9F, accent, false);
				}
			}
		}
	}

	private static String infoLine(Minecraft mc, Config cfg) {
		StringBuilder sb = new StringBuilder();
		if (cfg.watermarkFps) {
			sb.append("FPS ").append(mc.getFps());
		}
		if (cfg.watermarkPing) {
			int ping = -1;
			if (mc.getConnection() != null) {
				var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
				if (info != null) {
					ping = info.getLatency();
				}
			}
			if (sb.length() > 0) {
				sb.append("  ·  ");
			}
			sb.append("Ping ").append(ping >= 0 ? ping + "ms" : "--");
		}
		return sb.toString();
	}

	/** Логотип: стилизованный крест-ромб. */
	private static void drawLogo(GuiGraphics g, int x, int y, int size, float alpha, int accent) {
		int col = ARGB.colorFromFloat(alpha, (accent >> 16 & 255) / 255.0F, (accent >> 8 & 255) / 255.0F, (accent & 255) / 255.0F);
		int cx = x + size / 2;
		int cy = y + size / 2;
		int arm = size / 2;
		int th = Math.max(2, size / 8);
		// Вертикальная и горизонтальная плечо.
		g.fill(cx - th / 2, cy - arm, cx + th / 2, cy + arm, col);
		g.fill(cx - arm, cy - th / 2, cx + arm, cy + th / 2, col);
		// Диагональные концы (ромб).
		int d = th;
		g.fill(cx - d, cy - arm, cx, cy - arm + d, col);
		g.fill(cx, cy - arm, cx + d, cy - arm + d, col);
		g.fill(cx - d, cy + arm - d, cx, cy + arm, col);
		g.fill(cx, cy + arm - d, cx + d, cy + arm, col);
		g.fill(cx - arm + d, cy - d, cx - arm, cy, col);
		g.fill(cx - arm, cy, cx - arm + d, cy + d, col);
		g.fill(cx + arm - d, cy, cx + arm, cy + d, col);
		g.fill(cx + arm - d, cy - d, cx + arm, cy, col);
	}

	private static void drawText(GuiGraphics g, Font font, String text, int x, int y,
								 float scale, float alpha, int accent, boolean glow) {
		int color = ARGB.colorFromFloat(alpha, (accent >> 16 & 255) / 255.0F, (accent >> 8 & 255) / 255.0F, (accent & 255) / 255.0F);
		int shadow = ARGB.colorFromFloat(alpha * 0.55F, 0, 0, 0);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		if (glow) {
			g.drawString(font, text, -1, 0, shadow, false);
			g.drawString(font, text, 1, 0, shadow, false);
			g.drawString(font, text, 0, -1, shadow, false);
			g.drawString(font, text, 0, 1, shadow, false);
		}
		g.drawString(font, text, 0, 0, color, true);
		g.pose().popMatrix();
	}

	private Watermark() {
	}
}
