package com.targetvisuals.client.effect;

import net.minecraft.client.Minecraft;

/**
 * Полная подсветка (гамма на максимум) с плавным переходом.
 * Состояние сессионное — не сохраняется в конфиге.
 */
public final class Fullbright {

	private static final long SET_INTERVAL_MS = 60L;
	private static final double STEP = 0.08;

	private static boolean active;
	private static double savedGamma = 0.5;
	private static boolean gammaSaved;
	private static long lastSetMs;

	public static void toggle() {
		active = !active;
	}

	public static boolean isActive() {
		return active;
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		double current = (Double) mc.options.gamma().get();
		if (!gammaSaved) {
			savedGamma = current;
			gammaSaved = true;
		}

		double target = active ? 1.0 : savedGamma;
		if (Math.abs(current - target) < 0.005) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastSetMs < SET_INTERVAL_MS) {
			return;
		}
		lastSetMs = now;

		double next = current + Math.copySign(Math.min(STEP, Math.abs(current - target)), target - current);
		// Округляем, чтобы не дёргать опцию на микроскопических изменениях.
		next = Math.round(next * 100.0) / 100.0;
		mc.options.gamma().set(Math.max(0.0, Math.min(1.0, next)));
	}

	public static void reset() {
		Minecraft mc = Minecraft.getInstance();
		if (gammaSaved && mc != null && mc.options != null) {
			mc.options.gamma().set(savedGamma);
		}
		active = false;
		gammaSaved = false;
	}

	private Fullbright() {
	}
}
