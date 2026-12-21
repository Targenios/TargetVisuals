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
import net.minecraft.world.phys.Vec3;

/**
 * Весь собственный HUD в одном слое (рисуется после ванильного):
 * урон-вспышка, виньетка низкого здоровья, скоростные линии,
 * хитмаркер, инфо-панель, броня и Target HUD.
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
		renderInfoHud(g, mc, cfg, w);
		renderArmorHud(g, mc, player, cfg, w, h);
		renderTargetHud(g, mc, cfg, w, h, pt);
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

	// ---------- Инфо-панель ----------

	private static void renderInfoHud(GuiGraphics g, Minecraft mc, Config cfg, int w) {
		if (!cfg.infoHud) {
			return;
		}
		List<String> lines = new ArrayList<>(4);
		if (cfg.infoFps) {
			lines.add("FPS: " + mc.getFps());
		}
		if (cfg.infoPing) {
			int ping = -1;
			if (mc.getConnection() != null && mc.player != null) {
				var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
				if (info != null) {
					ping = info.getLatency();
				}
			}
			lines.add("Ping: " + (ping >= 0 ? ping + " ms" : "-"));
		}
		if (cfg.infoCoords && mc.player != null) {
			lines.add(String.format("XYZ: %.0f / %.0f / %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
		}
		if (cfg.infoTime && mc.level != null) {
			int hour = (int) ((mc.level.getDayTime() % 24000L) / 1000L + 6) % 24;
			int minute = (int) ((mc.level.getDayTime() % 24000L % 1000L) / 1000.0 * 60.0);
			lines.add(String.format("Time: %02d:%02d", hour, minute));
		}
		if (lines.isEmpty()) {
			return;
		}

		Font font = mc.font;
		int x = 4;
		int y = 4;
		for (String line : lines) {
			int textWidth = font.width(line);
			g.fill(x - 2, y - 2, x + textWidth + 2, y + 10, 0x70000000);
			g.drawString(font, line, x, y, 0xFFFFFFFF, true);
			y += 12;
		}
	}

	// ---------- Броня ----------

	private static void renderArmorHud(GuiGraphics g, Minecraft mc, LocalPlayer player, Config cfg, int w, int h) {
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
				g.fill(x - 1, y + 17, x + 17, y + 19, 0xA0000000);
				int barColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
				g.fill(x, y + 17, x + (int) (16 * frac), y + 18, barColor);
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
		int panelH = 30;
		int x0 = (w - panelW) / 2;
		int y0 = h - 66;

		g.fill(x0, y0, x0 + panelW, y0 + panelH, (int) (alpha * 160) << 24);
		g.fill(x0, y0, x0 + 2, y0 + panelH, (int) (alpha * 255) << 24 | (cfg.hitMarkerColor & 0xFFFFFF));

		int nameColor = (int) (alpha * 255) << 24 | 0xFFFFFF;
		g.drawString(font, name, x0 + 6, y0 + 4, nameColor, true);
		int distWidth = font.width(distText);
		g.drawString(font, distText, x0 + panelW - distWidth - 5, y0 + 4, (int) (alpha * 220) << 24 | 0xAAAAAA, true);

		int barX = x0 + 6;
		int barY = y0 + 17;
		int barW = panelW - 12;
		g.fill(barX, barY, barX + barW, barY + 6, (int) (alpha * 180) << 24);
		int hpColor = frac > 0.5F ? 0xFF55FF55 : frac > 0.25F ? 0xFFFFDD55 : 0xFFFF5555;
		g.fill(barX, barY, barX + (int) (barW * frac), barY + 6, (int) (alpha * 255) << 24 | (hpColor & 0xFFFFFF));

		int hpWidth = font.width(hpText);
		g.drawString(font, hpText, x0 + (panelW - hpWidth) / 2, y0 + 21 - 1, (int) (alpha * 255) << 24 | 0xFFFFFF, true);
	}

	private HudRenderer() {
	}
}
