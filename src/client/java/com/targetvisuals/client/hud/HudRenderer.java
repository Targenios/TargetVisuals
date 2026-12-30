package com.targetvisuals.client.hud;

import java.util.ArrayList;
import java.util.List;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.config.Config;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Полный HUD TargetVisuals 2.0: FPS, CPS, пинг, координаты, направление,
 * keystrokes, часы, RAM, броня и Target HUD. Каждый элемент:
 * вкл/выкл, масштаб, прозрачность, цвет, позиция, перетаскивание мышью.
 */
public final class HudRenderer {

	static final class DragTarget {
		final String id;
		final Config.HudCfg cfg;
		int x, y, w, h;

		DragTarget(String id, Config.HudCfg cfg) {
			this.id = id;
			this.cfg = cfg;
		}
	}

	// Кэшированные значения (обновляются в tick, не каждый кадр).
	private static int cachedFps = -1;
	private static String fpsText;
	private static int cachedPing = -1;
	private static String pingText;
	private static String coordsText;
	private static String clockText;
	private static String ramText;
	private static int ramTimer;

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		if (mc.getFps() != cachedFps) {
			cachedFps = mc.getFps();
			fpsText = "FPS " + cachedFps;
		}
		int ping = -1;
		if (mc.getConnection() != null) {
			var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info != null) {
				ping = info.getLatency();
			}
		}
		if (ping != cachedPing) {
			cachedPing = ping;
			pingText = "Ping " + (ping >= 0 ? ping + " ms" : "--");
		}
		String x = String.format("%.0f", mc.player.getX());
		String y = String.format("%.0f", mc.player.getY());
		String z = String.format("%.0f", mc.player.getZ());
		String coords = x + " / " + y + " / " + z;
		if (!coords.equals(coordsText)) {
			coordsText = coords;
		}
		if (mc.level != null) {
			int dayTime = (int) (mc.level.getDayTime() % 24000L);
			int hour = (dayTime / 1000 + 6) % 24;
			int minute = (int) ((dayTime % 1000) / 1000.0 * 60.0);
			String time = String.format("%02d:%02d", hour, minute);
			if (!time.equals(clockText)) {
				clockText = time;
			}
		}
		if (--ramTimer <= 0) {
			ramTimer = 40;
			Runtime rt = Runtime.getRuntime();
			long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
			long maxMb = rt.maxMemory() / (1024 * 1024);
			ramText = (usedMb / 1024.0) + "G / " + (maxMb / 1024.0) + "G";
		}
	}

	public static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		Config cfg = Config.get();

		renderLeftColumn(g, mc, cfg);
		renderArmor(g, mc, player, cfg);
		renderTarget(g, mc, cfg, tickCounter.getGameTimeDeltaPartialTick(false));
		Watermark.render(g, tickCounter);
	}

	// ---------- Левая колонка ----------

	private static void renderLeftColumn(GuiGraphics g, Minecraft mc, Config cfg) {
		int[] order = {0, 1, 2, 3, 4, 5, 6, 7};
		String[] ids = {"fps", "cps", "ping", "coords", "direction", "keystrokes", "clock", "ram"};
		for (int i : order) {
			Config.HudCfg h = cfg.hudOf(ids[i]);
			if (!h.enabled) {
				continue;
			}
			String text = elementText(ids[i], mc, cfg);
			if (text == null) {
				continue;
			}
			drawText(g, mc.font, h, text, ids[i]);
		}
	}

	private static String elementText(String id, Minecraft mc, Config cfg) {
		return switch (id) {
			case "fps" -> fpsText;
			case "cps" -> "CPS " + HudDrag.cps();
			case "ping" -> pingText;
			case "coords" -> coordsText;
			case "direction" -> directionText(mc);
			case "keystrokes" -> keystrokesText();
			case "clock" -> clockText;
			case "ram" -> "RAM " + ramText;
			default -> null;
		};
	}

	private static String directionText(Minecraft mc) {
		if (mc.player == null) {
			return null;
		}
		float yaw = mc.player.getYRot();
		String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
		int idx = (int) ((((-yaw % 360.0F) + 360.0F) % 360.0F) / 45.0F) % 8;
		return "→ " + dirs[idx];
	}

	private static String keystrokesText() {
		int[] keys = HudDrag.activeKeys();
		if (keys.length == 0) {
			return null;
		}
		StringBuilder sb = new StringBuilder();
		for (int k : keys) {
			sb.append(keyLabel(k)).append(' ');
		}
		return sb.toString().trim();
	}

	private static String keyLabel(int key) {
		if (key >= 'a' && key <= 'z') {
			return String.valueOf((char) ('A' + (key - 'a')));
		}
		if (key >= 'A' && key <= 'Z') {
			return String.valueOf((char) key);
		}
		if (key >= '0' && key <= '9') {
			return String.valueOf((char) key);
		}
		return switch (key) {
			case 300 -> "L";
			case 301 -> "R";
			case 302 -> "M";
			case 256 -> "Esc";
			case 257 -> "Ent";
			case 258 -> "Tab";
			case 259 -> "Bksp";
			case 260 -> "Space";
			default -> "•";
		};
	}

	private static void drawText(GuiGraphics g, Font font, Config.HudCfg h, String text, String id) {
		int x = h.x >= 0 ? h.x : 6;
		int y = h.y >= 0 ? h.y : 6 + 16 * idIndex(id);
		int color = ARGB.colorFromFloat(h.opacity,
			(h.color >> 16 & 255) / 255.0F, (h.color >> 8 & 255) / 255.0F, (h.color & 255) / 255.0F);
		int shadow = ARGB.colorFromFloat(h.opacity * 0.5F, 0, 0, 0);
		float scale = h.scale;
		int w = (int) (font.width(text) * scale);

		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font, text, 0, 0, shadow, false);
		g.drawString(font, text, 0, 0, color, true);
		g.pose().popMatrix();
	}

	private static int idIndex(String id) {
		String[] ids = {"fps", "cps", "ping", "coords", "direction", "keystrokes", "clock", "ram"};
		for (int i = 0; i < ids.length; i++) {
			if (ids[i].equals(id)) {
				return i;
			}
		}
		return 0;
	}

	// ---------- Броня (справа) ----------

	private static void renderArmor(GuiGraphics g, Minecraft mc, LocalPlayer player, Config cfg) {
		Config.HudCfg h = cfg.armor;
		if (!h.enabled) {
			return;
		}
		Font font = mc.font;
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		int slotH = 22;
		int panelW = 84;
		int panelH = slots.length * slotH;
		int x = h.x >= 0 ? h.x : mc.getWindow().getGuiScaledWidth() - panelW - 6;
		int y = h.y >= 0 ? h.y : 4;

		GuiStyleHelper.panel(g, x, y, panelW, panelH, h.opacity * 0.55F, GuiStyleHelper.ACCENT_BORDER);

		int ix = x + 8;
		int iy = y + 6;
		for (EquipmentSlot slot : slots) {
			ItemStack stack = player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				g.renderItem(stack, ix, iy);
				int max = stack.getMaxDamage();
				if (max > 0) {
					int dmg = stack.getDamageValue();
					float frac = Mth.clamp(1.0F - dmg / (float) max, 0.0F, 1.0F);
					int barColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
					GuiStyleHelper.bar(g, ix, iy + 17, 16, 2, frac,
						ARGB.colorFromFloat(h.opacity, (barColor >> 16 & 255) / 255.0F, (barColor >> 8 & 255) / 255.0F, (barColor & 255) / 255.0F));
				}
			}
			iy += slotH;
		}
	}

	// ---------- Target HUD ----------

	private static void renderTarget(GuiGraphics g, Minecraft mc, Config cfg, float pt) {
		Config.HudCfg h = cfg.target;
		if (!h.enabled || !CombatTracker.hasTarget() || mc.player == null) {
			return;
		}
		float alpha = Mth.clamp(CombatTracker.targetTicksLeft() / 20.0F, 0.0F, 1.0F);
		float health = CombatTracker.displayHealth();
		float maxHealth = CombatTracker.targetMaxHealth();
		float frac = Mth.clamp(health / Math.max(1.0F, maxHealth), 0.0F, 1.0F);
		double distance = CombatTracker.targetDistance();
		String name = CombatTracker.targetName();

		Font font = mc.font;
		float scale = Math.max(0.75F, Math.min(1.5F, h.scale));

		int panelW = (int) (150 * scale);
		int panelH = (int) (34 * scale);
		int x = h.x >= 0 ? h.x : (mc.getWindow().getGuiScaledWidth() - panelW) / 2;
		int y = h.y >= 0 ? h.y : mc.getWindow().getGuiScaledHeight() - panelH - 70;

		int accent = h.color;
		GuiStyleHelper.panel(g, x, y, panelW, panelH, alpha * h.opacity, accent);

		float sx = scale;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(sx, sx);

		// Иконка головы.
		int iconSize = 22;
		GuiStyleHelper.headIcon(g, 5, 5, iconSize, accent, alpha * h.opacity);

		g.drawString(font, name, 34, 6, ARGB.colorFromFloat(alpha * h.opacity, 1, 1, 1), true);
		String distText = String.format("%.1f m", distance);
		g.drawString(font, distText, (int) (panelW / scale - font.width(distText) - 6), 6,
			ARGB.colorFromFloat(alpha * h.opacity * 0.85F, 0.66F, 0.66F, 0.66F), true);

		// Полоса здоровья с плавным леммом.
		int barX = 34;
		int barY = 18;
		int barW = (int) (panelW / scale - 44);
		int hpColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
		GuiStyleHelper.bar(g, barX, barY, barW, 5, frac,
			ARGB.colorFromFloat(alpha * h.opacity, (hpColor >> 16 & 255) / 255.0F, (hpColor >> 8 & 255) / 255.0F, (hpColor & 255) / 255.0F));

		String hpText = String.format("%.1f / %.1f", health, maxHealth);
		g.drawString(font, hpText, (int) ((panelW / scale - font.width(hpText)) / 2), 25,
			ARGB.colorFromFloat(alpha * h.opacity, 1, 1, 1), true);

		// Информация о броне.
		int armored = CombatTracker.targetArmoredSlots();
		String armorText = "Armor " + armored + "/4";
		g.drawString(font, armorText, 34, (int) (panelH / scale - 9),
			ARGB.colorFromFloat(alpha * h.opacity * 0.8F, 0.55F, 0.55F, 0.55F), true);

		g.pose().popMatrix();
	}

	// ---------- Drag ----------

	static void beginDrag(double mouseX, double mouseY) {
		if (HudDrag.isDragging()) {
			return;
		}
		int mx = (int) mouseX;
		int my = (int) mouseY;
		for (DragTarget t : dragTargets()) {
			if (mx >= t.x && mx < t.x + t.w && my >= t.y && my < t.y + t.h) {
				Config cfg = Config.get();
				if ("watermark".equals(t.id)) {
					if (cfg.watermarkX < 0) {
						cfg.watermarkX = t.x;
					}
					if (cfg.watermarkY < 0) {
						cfg.watermarkY = t.y;
					}
				} else {
					// Зафиксируем анкорную позицию при первом перетаскивании.
					if (t.cfg.x < 0) {
						t.cfg.x = t.x;
					}
					if (t.cfg.y < 0) {
						t.cfg.y = t.y;
					}
				}
				HudDrag.start(t.id, mx, my);
				return;
			}
		}
	}

	static void drag(double mouseX, double mouseY) {
		HudDrag.move(mouseX, mouseY);
	}

	static void endDrag() {
		HudDrag.stop();
	}

	private static List<DragTarget> dragTargets() {
		List<DragTarget> out = new ArrayList<>();
		Config cfg = Config.get();
		Minecraft mc = Minecraft.getInstance();
		String[] ids = {"fps", "cps", "ping", "coords", "direction", "keystrokes", "clock", "ram", "armor", "target"};
		for (String id : ids) {
			Config.HudCfg h = cfg.hudOf(id);
			if (!h.enabled) {
				continue;
			}
			DragTarget t = new DragTarget(id, h);
			computeBounds(t, id, mc);
			out.add(t);
		}
		// Вотермарк.
		if (cfg.watermark) {
			Watermark.computeBounds(cfg, mc);
			int[] b = Watermark.bounds(cfg);
			DragTarget w = new DragTarget("watermark", null);
			w.x = b[0];
			w.y = b[1];
			w.w = b[2];
			w.h = b[3];
			out.add(w);
		}
		return out;
	}

	private static void computeBounds(DragTarget t, String id, Minecraft mc) {
		Config.HudCfg h = t.cfg;
		Font font = mc.font;
		switch (id) {
			case "armor" -> {
				t.w = 84;
				t.h = 4 * 22;
				t.x = h.x >= 0 ? h.x : mc.getWindow().getGuiScaledWidth() - t.w - 6;
				t.y = h.y >= 0 ? h.y : 4;
			}
			case "target" -> {
				t.w = 150;
				t.h = 34;
				t.x = h.x >= 0 ? h.x : (mc.getWindow().getGuiScaledWidth() - t.w) / 2;
				t.y = h.y >= 0 ? h.y : mc.getWindow().getGuiScaledHeight() - t.h - 70;
			}
			default -> {
				String text = elementText(id, mc, Config.get());
				int tw = text == null ? 40 : font.width(text) + 4;
				t.w = Math.max(40, (int) (tw * h.scale));
				t.h = 14;
				t.x = h.x >= 0 ? h.x : 6;
				t.y = h.y >= 0 ? h.y : 6 + 16 * idIndex(id);
			}
		}
	}

	/** Разрешение наложений: раздвигаем перетащеный элемент по минимальной оси. */
	static void resolveOverlaps(String draggedId) {
		Config cfg = Config.get();
		Minecraft mc = Minecraft.getInstance();
		Config.HudCfg dragged = cfg.hudOf(draggedId);
		if (dragged == null) {
			return;
		}
		int dx = dragged.x;
		int dy = dragged.y;
		int dw = 60;
		int dh = 20;
		if ("armor".equals(draggedId)) {
			dw = 84;
			dh = 88;
		} else if ("target".equals(draggedId)) {
			dw = 150;
			dh = 34;
		}
		for (String id : new String[] {"fps", "cps", "ping", "coords", "direction", "keystrokes", "clock", "ram", "armor", "target", "watermark"}) {
			if (id.equals(draggedId)) {
				continue;
			}
			Config.HudCfg other = "watermark".equals(id) ? null : cfg.hudOf(id);
			int ox, oy, ow, oh;
			if ("watermark".equals(id) && cfg.watermark) {
				Watermark.computeBounds(cfg, mc);
				int[] b = Watermark.bounds(cfg);
				ox = b[0];
				oy = b[1];
				ow = b[2];
				oh = b[3];
			} else if (other != null && other.enabled) {
				DragTarget t = new DragTarget(id, other);
				computeBounds(t, id, mc);
				ox = t.x;
				oy = t.y;
				ow = t.w;
				oh = t.h;
			} else {
				continue;
			}
			if (dx < ox + ow && dx + dw > ox && dy < oy + oh && dy + dh > oy) {
				int overlapX = Math.min(dx + dw, ox + ow) - Math.max(dx, ox);
				int overlapY = Math.min(dy + dh, oy + oh) - Math.max(dy, oy);
				if (overlapX < overlapY) {
					dx = dx + dw <= ox + ow ? ox + ow : ox - dw;
				} else {
					dy = dy + dh <= oy + oh ? oy + oh : oy - dh;
				}
			}
		}
		int maxX = mc.getWindow().getGuiScaledWidth() - dw;
		int maxY = mc.getWindow().getGuiScaledHeight() - dh;
		dragged.x = Math.max(2, Math.min(maxX, dx));
		dragged.y = Math.max(2, Math.min(maxY, dy));
	}

	private HudRenderer() {
	}
}
