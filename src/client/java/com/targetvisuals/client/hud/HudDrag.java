package com.targetvisuals.client.hud;

import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;

/**
 * Логика перетаскивания HUD-элементов и вотермарка мышью.
 * Обрабатывает события из MouseHandlerMixin (в игре, без открытых экранов).
 * Также считает клики для CPS-счётчика.
 */
public final class HudDrag {

	private static String draggedId;
	private static int offsetX;
	private static int offsetY;

	/** Счётчик кликов: количество нажатий левой кнопки за текущую секунду. */
	private static int clicks;
	private static int clickTimer;
	private static int cpsDisplay;

	private static final int[] KEY_TIMERS = new int[256];
	private static final int[] KEY_ORDER = new int[12];
	private static int keyCount;

	public static void onMousePressed(double mouseX, double mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || !mc.options.hideGui) {
			return;
		}
		HudRenderer.beginDrag(mouseX, mouseY);
		clicks++;
	}

	public static void onMouseReleased() {
		HudRenderer.endDrag();
	}

	public static void onMouseMoved(double mouseX, double mouseY) {
		HudRenderer.drag(mouseX, mouseY);
	}

	public static void tick() {
		if (clickTimer > 0) {
			clickTimer--;
			if (clickTimer == 0) {
				cpsDisplay = clicks;
				clicks = 0;
			}
		} else {
			clickTimer = 20;
			cpsDisplay = clicks;
			clicks = 0;
		}
		for (int i = 0; i < KEY_TIMERS.length; i++) {
			if (KEY_TIMERS[i] > 0) {
				KEY_TIMERS[i]--;
			}
		}
	}

	public static int cps() {
		return cpsDisplay;
	}

	/** Отметить нажатую клавишу (keycode 0..255). */
	public static void keyPressed(int key) {
		if (key < 0 || key >= KEY_TIMERS.length) {
			return;
		}
		KEY_TIMERS[key] = 40;
		// Сдвигаем вперёд, старые уходят в конец.
		int k = Math.min(keyCount, KEY_ORDER.length - 1);
		for (int i = k; i > 0; i--) {
			KEY_ORDER[i] = KEY_ORDER[i - 1];
		}
		KEY_ORDER[0] = key;
		keyCount = Math.min(keyCount + 1, KEY_ORDER.length);
	}

	/** Проброшенные клавиши (от новых к старым), без истёкших. */
	public static int[] activeKeys() {
		int[] out = new int[keyCount];
		int n = 0;
		for (int i = 0; i < keyCount; i++) {
			if (KEY_ORDER[i] >= 0 && KEY_TIMERS[KEY_ORDER[i]] > 0) {
				out[n++] = KEY_ORDER[i];
			}
		}
		if (n == 0) {
			return new int[0];
		}
		int[] trimmed = new int[n];
		System.arraycopy(out, 0, trimmed, 0, n);
		return trimmed;
	}

	public static boolean isDragging() {
		return draggedId != null;
	}

	static void start(String id, int mx, int my) {
		draggedId = id;
		offsetX = (int) mx;
		offsetY = (int) my;
	}

	static void move(double mx, double my) {
		if (draggedId == null) {
			return;
		}
		Config cfg = Config.get();
		if ("watermark".equals(draggedId)) {
			int nx = (int) mx - offsetX;
			int ny = (int) my - offsetY;
			Minecraft mc = Minecraft.getInstance();
			nx = Math.max(2, Math.min(mc.getWindow().getGuiScaledWidth() - 80, nx));
			ny = Math.max(2, Math.min(mc.getWindow().getGuiScaledHeight() - 30, ny));
			cfg.watermarkX = nx;
			cfg.watermarkY = ny;
			return;
		}
		Config.HudCfg h = cfg.hudOf(draggedId);
		if (h == null) {
			return;
		}
		int nx = (int) mx - offsetX;
		int ny = (int) my - offsetY;
		Minecraft mc = Minecraft.getInstance();
		nx = Math.max(2, Math.min(mc.getWindow().getGuiScaledWidth() - 60, nx));
		ny = Math.max(2, Math.min(mc.getWindow().getGuiScaledHeight() - 24, ny));
		h.x = nx;
		h.y = ny;
	}

	static void stop() {
		if (draggedId != null) {
			HudRenderer.resolveOverlaps(draggedId);
			Config.save();
		}
		draggedId = null;
	}

	private HudDrag() {
	}
}
