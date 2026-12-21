package com.targetvisuals.client.effect;

import com.targetvisuals.client.TargetVisualsClient;
import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Плавное увеличение (зум) по удержанию клавиши.
 * Вызывается из миксина GameRenderer.getFov и работает от времени
 * (идемпотентно — безопасно при нескольких вызовах за кадр).
 */
public final class Zoom {

	private static final long DURATION_MS = 140L;

	private static boolean active;
	private static long lastChangeMs;

	public static float adjust(float baseFov) {
		Config cfg = Config.get();
		if (!cfg.zoomEnabled) {
			active = false;
			return baseFov;
		}

		Minecraft mc = Minecraft.getInstance();
		boolean held = TargetVisualsClient.zoomKey != null
			&& TargetVisualsClient.zoomKey.isDown()
			&& mc.player != null
			&& mc.screen == null;

		long now = System.currentTimeMillis();
		if (held != active) {
			active = held;
			lastChangeMs = now;
		}

		float progress;
		if (!cfg.zoomSmooth) {
			progress = active ? 1.0F : 0.0F;
		} else {
			float t = Mth.clamp((now - lastChangeMs) / (float) DURATION_MS, 0.0F, 1.0F);
			progress = active ? t : 1.0F - t;
		}
		// Smoothstep для мягкой анимации.
		float eased = progress * progress * (3.0F - 2.0F * progress);

		float zoomed = baseFov / Math.max(1.1F, cfg.zoomFactor);
		return Mth.lerp(eased, baseFov, zoomed);
	}

	private Zoom() {
	}
}
