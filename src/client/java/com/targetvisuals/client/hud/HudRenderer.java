package com.targetvisuals.client.hud;

import java.util.ArrayList;
import java.util.List;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.client.effect.HitEffects;
import com.targetvisuals.client.render.ProjectionUtil;
import com.targetvisuals.config.Config;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Весь собственный HUD в одном слое (рисуется после ванильного):
 * вотермарк, урон-вспышка, виньетка низкого здоровья, скоростные линии,
 * хитмаркер, повреждённые числа, инфо-панель, броня, панель состояния,
 * эффекты и Target HUD.
 */
public final class HudRenderer {

	public static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		Config cfg = Config.get();
		int w = g.guiWidth();
		int h = g.guiHeight();
		float pt = tickCounter.getGameTimeDeltaPartialTick(false);

		renderDamageFlash(g, player, cfg, w, h, pt);
		renderLowHealthVignette(g, player, cfg, w, h, pt);
		renderSpeedLines(g, player, cfg, w, h, pt);
		renderHitmarker(g, cfg, w, h, pt);
		renderDamageNumbers(g, mc, cfg, pt);
		renderInfoHud(g, mc, cfg);
		renderStatusBar(g, mc, player, cfg);
		renderPotionStatus(g, mc, player, cfg);
		renderArmorHud(g, mc, player, cfg, w);
		renderTargetHud(g, mc, cfg, w, h, pt);
		Watermark.render(g, tickCounter);
	}

	// ---------- Урон ----------

	private static void renderDamageFlash(GuiGraphics g, LocalPlayer player, Config cfg, int w, int h, float pt) {
		if (!cfg.damageFlash || player.hurtTime <= 0 || player.hurtDuration <= 0) {
			return;
		}
		float progress = Mth.clamp((player.hurtTime - pt) / player.hurtDuration, 0.0F, 1.0F);
		float alpha = progress * cfg.damageFlashOpacity;
		g.fill(0, 0, w, h, ARGB.colorFromFloat(alpha * 0.7F, 1.0F, 0.12F, 0.12F));
	}

	private static void renderLowHealthVignette(GuiGraphics g, LocalPlayer player, Config cfg, int w, int h, float pt) {
		if (!cfg.lowHealthVignette || cfg.lowHealthThreshold <= 0) {
			return;
		}
		float health = player.getHealth() + player.getAbsorptionAmount();
		float threshold = cfg.lowHealthThreshold * 2.0F;
		if (health >= threshold) {
			return;
		}
		float missing = 1.0F - Mth.clamp(health / threshold, 0.0F, 1.0F);
		float pulse = 0.8F + 0.2F * Mth.sin(((player.tickCount + pt) * 0.35));
		float baseAlpha = 0.25F + 0.45F * missing;
		baseAlpha *= pulse;

		int rgb = cfg.lowHealthColor & 0xFFFFFF;
		int frames = 6;
		int band = Math.max(20, (int) (Math.min(w, h) * 0.12));
		int seg = Math.max(3, band / frames);
		for (int i = 0; i < frames; i++) {
			int inset = i * seg;
			float alpha = baseAlpha * (1.0F - i / (float) frames);
			int col = RenderHudUtil.argb(alpha, rgb);
			g.fill(inset, inset, w - inset, inset + seg, col);
			g.fill(inset, h - inset - seg, w - inset, h - inset, col);
			g.fill(inset, inset + seg, inset + seg, h - inset - seg, col);
			g.fill(w - inset - seg, inset + seg, w - inset, h - inset - seg, col);
		}
	}

	// ---------- Скорость ----------

	private static void renderSpeedLines(GuiGraphics g, LocalPlayer player, Config cfg, int w, int h, float pt) {
		if (!cfg.speedLines) {
			return;
		}
		Vec3 velocity = player.getDeltaMovement();
		double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
		float intensity = Mth.clamp((float) ((speed - 0.16) / 0.16), 0.0F, 1.0F);
		if (intensity <= 0.01F) {
			return;
		}

		float baseAlpha = cfg.speedLinesOpacity * intensity;
		int rgb = 0xFFFFFF;
		float cx = w / 2.0F;
		float cy = h / 2.0F;
		float maxR = (float) Math.sqrt(w * w + h * h) / 2.0F;

		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		int lines = 10;
		for (int i = 0; i < lines; i++) {
			float angle = (i / (float) lines) * ((float) Math.PI * 2.0F) + (i * 0.7F);
			float flicker = 0.55F + 0.45F * Mth.sin((player.tickCount + pt) * 0.45F + i * 1.9F);
			float alpha = baseAlpha * flicker;
			if (alpha <= 0.02F) {
				continue;
			}
			float r0 = maxR * (0.74F + (i % 3) * 0.04F);
			float r1 = r0 + maxR * 0.16F;
			g.pose().pushMatrix();
			g.pose().rotate(angle);
			int col = RenderHudUtil.argb(alpha, rgb);
			g.fill((int) r0, -1, (int) r1, 1, col);
			g.pose().popMatrix();
		}
		g.pose().popMatrix();
	}

	// ---------- Хитмаркер ----------

	private static void renderHitmarker(GuiGraphics g, Config cfg, int w, int h, float pt) {
		if (!cfg.hitMarker || CombatTracker.hitmarkerTicks <= 0) {
			return;
		}
		float progress = Mth.clamp((CombatTracker.hitmarkerTicks - pt) / 6.0F, 0.0F, 1.0F);
		float alpha = progress;
		float grow = Mth.lerp(1.0F - progress, 1.7F, 1.0F);
		int rgb = cfg.hitMarkerColor & 0xFFFFFF;
		int col = RenderHudUtil.argb(alpha, rgb);

		float cx = w / 2.0F;
		float cy = h / 2.0F;
		int gap = (int) (2.0F * grow);
		int len = (int) (5.0F * grow);
		int halfTh = 1;

		float[] angles = {(float) (Math.PI / 4.0), (float) (Math.PI * 3.0 / 4.0)};
		for (float angle : angles) {
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(angle);
			g.fill(gap, -halfTh, gap + len, halfTh, col);
			g.fill(-gap - len, -halfTh, -gap, halfTh, col);
			g.pose().popMatrix();
		}
	}

	// ---------- Повреждённые числа (PulseVisuals-стиль) ----------

	private static void renderDamageNumbers(GuiGraphics g, Minecraft mc, Config cfg, float pt) {
		if (!cfg.damageNumbers || HitEffects.damageNumbers().isEmpty()) {
			return;
		}
		Font font = mc.font;
		for (HitEffects.DamageNumber n : HitEffects.damageNumbers()) {
			float[] screen = ProjectionUtil.project(n.x, n.y, n.z);
			if (screen == null) {
				continue;
			}
			float lifeF = Mth.clamp(n.life / 40.0F, 0.0F, 1.0F);
			// Всплытие: поднимаемся и прозрачность.
			int rise = (int) ((1.0F - lifeF) * 26.0F);
			float alpha = lifeF;
			String text = String.valueOf(n.value);
			int color = RenderHudUtil.argb(alpha, n.crit ? cfg.hitMarkerColor : n.color);
			int shadow = RenderHudUtil.argb(alpha * 0.5F, 0xFF000000);
			int x = (int) screen[0] - font.width(text) / 2;
			int y = (int) screen[1] - 8 - rise;
			g.drawString(font, text, x, y + 1, shadow, false);
			g.drawString(font, text, x, y - 1, shadow, false);
			g.drawString(font, text, x, y, color, true);
		}
	}

	// ---------- Инфо-панель ----------

	private static void renderInfoHud(GuiGraphics g, Minecraft mc, Config cfg) {
		if (!cfg.infoHud) {
			return;
		}
		List<int[]> lines = new ArrayList<>();
		List<String> texts = new ArrayList<>();
		if (cfg.infoFps) {
			texts.add("FPS: " + mc.getFps());
			lines.add(new int[] {0xFF66FF66});
		}
		if (cfg.infoPing) {
			int ping = -1;
			if (mc.getConnection() != null && mc.player != null) {
				var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
				if (info != null) {
					ping = info.getLatency();
				}
			}
			texts.add("Ping: " + (ping >= 0 ? ping + " ms" : "-"));
			int pingColor = ping < 50 ? 0xFF66FF66 : ping < 100 ? 0xFFFFDD55 : 0xFFFF6666;
			lines.add(new int[] {pingColor});
		}
		if (cfg.infoCoords && mc.player != null) {
			texts.add(String.format("XYZ: %.0f / %.0f / %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
			lines.add(new int[] {0xFF66E0FF});
		}
		if (cfg.infoTime && mc.level != null) {
			int dayTime = (int) (mc.level.getDayTime() % 24000L);
			int hour = (dayTime / 1000 + 6) % 24;
			int minute = (int) ((dayTime % 1000) / 1000.0 * 60.0);
			texts.add(String.format("Time: %02d:%02d", hour, minute));
			lines.add(new int[] {0xFFFFFFFF});
		}
		if (texts.isEmpty()) {
			return;
		}

		Font font = mc.font;
		int x = 4;
		int y = 4;
		int widest = 0;
		for (String line : texts) {
			widest = Math.max(widest, font.width(line));
		}
		RenderHudUtil.panel(g, x - 2, y - 2, widest + 8, texts.size() * 12 + 4, 0.55F, 0xFF3CE0FF);
		for (int i = 0; i < texts.size(); i++) {
			g.drawString(font, texts.get(i), x, y + i * 12, lines.get(i)[0], true);
		}
	}

	// ---------- Панель состояния (здоровье/еда/воздух) ----------

	private static void renderStatusBar(GuiGraphics g, Minecraft mc, LocalPlayer player, Config cfg) {
		if (!cfg.statusBar) {
			return;
		}
		Font font = mc.font;
		int barW = 160;
		int barH = 8;
		int x = 4;
		int y = mc.getWindow().getGuiScaledHeight() - 12 * 4 - 6;

		// Здоровье (с поглощением).
		float health = player.getHealth() + player.getAbsorptionAmount();
		float maxHealth = Math.max(1.0F, player.getMaxHealth());
		int hpColor = health / maxHealth > 0.5F ? 0xFF55FF55 : health / maxHealth > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
		RenderHudUtil.bar(g, x, y, barW, barH, health / maxHealth, RenderHudUtil.argb(1.0F, hpColor));
		drawBarLabel(g, font, x, y - 11, "HP " + (int) health + "/" + (int) maxHealth, 0xFFFFFFFF);
		y += 20;

		// Еда.
		int food = player.getFoodData().getFoodLevel();
		float saturation = player.getFoodData().getSaturationLevel();
		float foodFrac = Mth.clamp(food / 20.0F, 0.0F, 1.0F);
		RenderHudUtil.bar(g, x, y, barW, barH, foodFrac, RenderHudUtil.argb(1.0F, 0xFFFFDD55));
		drawBarLabel(g, font, x, y - 11, "Food " + food, 0xFFFFDD55);
		y += 20;

		// Воздух.
		int air = player.getAirSupply();
		int maxAir = Math.max(1, player.getMaxAirSupply());
		if (air < maxAir) {
			RenderHudUtil.bar(g, x, y, barW, barH, air / (float) maxAir, RenderHudUtil.argb(1.0F, 0xFF66C8FF));
			drawBarLabel(g, font, x, y - 11, "Air " + air, 0xFF66C8FF);
		}
	}

	private static void drawBarLabel(GuiGraphics g, Font font, int x, int y, String text, int color) {
		g.drawString(font, text, x, y, color, true);
	}

	// ---------- Эффекты (зелье) ----------

	private static void renderPotionStatus(GuiGraphics g, Minecraft mc, LocalPlayer player, Config cfg) {
		if (!cfg.potionStatus) {
			return;
		}
		var effects = player.getActiveEffects();
		if (effects.isEmpty()) {
			return;
		}
		Font font = mc.font;
		List<MobEffectInstance> list = new ArrayList<>(effects);

		int iconSize = 20;
		int x = 4;
		int y = 4;
		int rows = Math.min(list.size(), 6);
		for (int i = 0; i < rows; i++) {
			MobEffectInstance effect = list.get(i);
			MobEffect mob = effect.getEffect().value();
			int effectRgb = mob.getColor() & 0xFFFFFF;
			int color = RenderHudUtil.argb(1.0F, effectRgb);
			RenderHudUtil.panel(g, x, y, iconSize, iconSize, 0.55F, effectRgb);
			// Значок эффекта — просвечиваемая точка цвета эффекта.
			g.fill(x + iconSize / 2 - 4, y + iconSize / 2 - 4, x + iconSize / 2 + 4, y + iconSize / 2 + 4, color);
			String name = mob.getDisplayName().getString();
			int duration = effect.getDuration();
			String time = duration >= 20 * 60 ? "∞" : formatDuration(duration);
			String text = name + " " + time;
			g.drawString(font, text, x + iconSize + 5, y + 5, 0xFFEEEEEE, true);
			x += iconSize + 5 + font.width(text) + 8;
			if (x > mc.getWindow().getGuiScaledWidth() - 60) {
				x = 4;
				y += iconSize + 2;
			}
		}
	}

	private static String formatDuration(int ticks) {
		int total = Math.max(0, ticks) / 20;
		int m = total / 60;
		int s = total % 60;
		return String.format("%d:%02d", m, s);
	}

	// ---------- Броня ----------

	private static void renderArmorHud(GuiGraphics g, Minecraft mc, LocalPlayer player, Config cfg, int w) {
		if (!cfg.armorHud) {
			return;
		}
		Font font = mc.font;
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		int x = w - 24;
		int y = 4;
		for (EquipmentSlot slot : slots) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.isEmpty()) {
				y += 22;
				continue;
			}
			g.renderItem(stack, x, y);
			int max = stack.getMaxDamage();
			int dmg = stack.getDamageValue();
			if (max > 0) {
				float frac = Mth.clamp(1.0F - dmg / (float) max, 0.0F, 1.0F);
				int barColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
				RenderHudUtil.bar(g, x, y + 17, 16, 2, frac, RenderHudUtil.argb(1.0F, barColor));
				int percent = Mth.floor(frac * 100.0F);
				String text = percent + "%";
				g.drawString(font, text, x - font.width(text) - 3, y + 5, 0xFFDDDDDD, true);
			}
			y += 22;
		}
	}

	// ---------- Target HUD ----------

	private static void renderTargetHud(GuiGraphics g, Minecraft mc, Config cfg, int w, int h, float pt) {
		if (!cfg.targetHud || !CombatTracker.hasTarget() || mc.player == null) {
			return;
		}
		int ticksLeft = CombatTracker.targetTicksLeft();
		float alpha = Mth.clamp(ticksLeft / 20.0F, 0.0F, 1.0F);
		float health = CombatTracker.targetHealth();
		float maxHealth = CombatTracker.targetMaxHealth();
		float frac = Mth.clamp(health / maxHealth, 0.0F, 1.0F);
		double distance = CombatTracker.targetDistance();

		Font font = mc.font;
		String name = CombatTracker.targetName();
		String hpText = String.format("%.1f / %.1f", health, maxHealth);
		String distText = String.format("%.1f m", distance);

		int panelW = 150;
		int panelH = 32;
		int x0 = (w - panelW) / 2;
		int y0 = h - 68;

		int borderColor = cfg.hitMarkerColor & 0xFFFFFF;
		// Пульсация рамки от хитмаркера.
		if (CombatTracker.hitmarkerTicks > 0) {
			borderColor = cfg.critRingColor & 0xFFFFFF;
		}
		RenderHudUtil.panel(g, x0, y0, panelW, panelH, alpha, borderColor);

		int nameColor = RenderHudUtil.argb(alpha, 0xFFFFFFFF);
		g.drawString(font, name, x0 + 6, y0 + 5, nameColor, true);
		int distWidth = font.width(distText);
		g.drawString(font, distText, x0 + panelW - distWidth - 5, y0 + 5, RenderHudUtil.argb(alpha * 0.85F, 0xFFAAAAAA), true);

		int barX = x0 + 6;
		int barY = y0 + 19;
		int barW = panelW - 12;
		int hpColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
		RenderHudUtil.bar(g, barX, barY, barW, 5, frac, RenderHudUtil.argb(alpha, hpColor));

		int hpWidth = font.width(hpText);
		g.drawString(font, hpText, x0 + (panelW - hpWidth) / 2, y0 + 22, RenderHudUtil.argb(alpha, 0xFFFFFFFF), true);
	}

	private HudRenderer() {
	}
}
