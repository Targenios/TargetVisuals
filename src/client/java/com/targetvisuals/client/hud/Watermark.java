package com.targetvisuals.client.hud;

import com.targetvisuals.config.Config;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.Mth;

/**
 * Вотермарк (в стиле PulseVisuals): позиция в углу экрана,
 * название мода, FPS и пинг. Плавная пульсация и светящийся текст.
 */
public final class Watermark {

	private static String buildText(Minecraft mc, Config cfg) {
		StringBuilder sb = new StringBuilder("TargetVisuals 1.1.0");
		if (cfg.watermarkFps) {
			sb.append("  FPS ").append(mc.getFps());
		}
		if (cfg.watermarkPing && mc.getConnection() != null && mc.player != null) {
			var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			int ping = info != null ? info.getLatency() : -1;
			sb.append("  Ping ").append(ping >= 0 ? ping + "ms" : "--");
		}
		return sb.toString();
	}

	public static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		Config cfg = Config.get();
		if (!cfg.watermark || mc.player == null || mc.options.hideGui) {
			return;
		}

		Font font = mc.font;
		String text = buildText(mc, cfg);
		int textWidth = font.width(text);

		float pulse = 0.5F + 0.5F * Mth.sin((mc.player.tickCount + tickCounter.getGameTimeDeltaPartialTick(false)) * 0.06F);
		float alpha = cfg.watermarkOpacity * (0.65F + 0.35F * pulse);

		int x;
		int y;
		switch (cfg.watermarkPosition) {
			case TOP_LEFT -> {
				x = 6;
				y = 6;
			}
			case TOP_RIGHT -> {
				x = g.guiWidth() - textWidth - 6;
				y = 6;
			}
			case BOTTOM_LEFT -> {
				x = 6;
				y = g.guiHeight() - 12;
			}
			case BOTTOM_RIGHT -> {
				x = g.guiWidth() - textWidth - 6;
				y = g.guiHeight() - 12;
			}
			default -> {
				x = 6;
				y = 6;
			}
		}

		int color = RenderHudUtil.argb(alpha, 0xFF9BE8FF);
		int shadowColor = RenderHudUtil.argb(alpha * 0.55F, 0xFF000000);

		// Тёмный фон-панель для читаемости.
		g.fill(x - 4, y - 3, x + textWidth + 5, y + 11, RenderHudUtil.argb(alpha * 0.35F, 0xFF000000));

		if (cfg.watermarkGlow) {
			// Создаём эффект свечения: рисуем текст поверх тёмного отступа.
			g.drawString(font, text, x - 1, y, shadowColor, false);
			g.drawString(font, text, x + 1, y, shadowColor, false);
			g.drawString(font, text, x, y - 1, shadowColor, false);
			g.drawString(font, text, x, y + 1, shadowColor, false);
		}
		g.drawString(font, text, x, y, color, true);
	}

	private Watermark() {
	}
}
