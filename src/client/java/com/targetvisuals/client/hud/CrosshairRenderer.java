package com.targetvisuals.client.hud;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.config.Config;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Кастомный прицел: стили CROSS / DOT / CIRCLE, динамический зазор
 * при движении и подсветка цветом хитмаркера при попадании.
 * Подключается заменой ванильного элемента CROSSHAIR через HudElementRegistry.
 */
public final class CrosshairRenderer {

	public static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Config cfg = Config.get();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		float pt = tickCounter.getGameTimeDeltaPartialTick(false);

		int cx = w / 2;
		int cy = h / 2;
		float size = Mth.clamp(cfg.crosshairSize, 1.0F, 12.0F);

		// Динамический зазор: чем быстрее движение, тем шире прицел.
		float gap = 2.0F;
		if (cfg.crosshairDynamicGap) {
			Vec3 velocity = mc.player.getDeltaMovement();
			double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z + velocity.y * velocity.y);
			gap += Mth.clamp((float) speed * 14.0F, 0.0F, 4.0F);
		}

		// При подтверждённом попадании прицел подсвечивается цветом хитмаркера.
		boolean hit = cfg.hitMarker && CombatTracker.hitmarkerTicks > 0;
		int rgb = hit ? cfg.hitMarkerColor & 0xFFFFFF : cfg.crosshairColor & 0xFFFFFF;
		float alpha = cfg.crosshairOpacity;
		if (hit) {
			alpha = Mth.clamp((CombatTracker.hitmarkerTicks - pt) / 6.0F, 0.4F, 1.0F) * cfg.crosshairOpacity;
		}
		int color = RenderHudUtil.argb(alpha, rgb);

		switch (cfg.crosshairStyle) {
			case CROSS -> {
				int thickness = 1;
				int length = Mth.floor(size);
				// верх, низ, лево, право
				g.fill(cx - thickness, cy - (int) gap - length, cx + thickness + 1, cy - (int) gap, color);
				g.fill(cx - thickness, cy + (int) gap + 1, cx + thickness + 1, cy + (int) gap + length + 1, color);
				g.fill(cx - (int) gap - length, cy - thickness, cx - (int) gap, cy + thickness + 1, color);
				g.fill(cx + (int) gap + 1, cy - thickness, cx + (int) gap + length + 1, cy + thickness + 1, color);
				// точка в центре
				g.fill(cx, cy, cx + 1, cy + 1, color);
			}
			case DOT -> {
				int r = Math.max(1, Mth.floor(size * 0.35F));
				g.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, color);
			}
			case CIRCLE -> {
				float radius = gap + size * 0.8F;
				int segments = 28;
				for (int i = 0; i < segments; i++) {
					float angle = (i / (float) segments) * ((float) Math.PI * 2.0F);
					g.pose().pushMatrix();
					g.pose().translate(cx, cy);
					g.pose().rotate(angle);
					g.fill(Mth.floor(radius), -1, Mth.ceil(radius) + 1, 1, color);
					g.pose().popMatrix();
				}
			}
			case COMPACT -> {
				int dot = Math.max(1, Mth.floor(size * 0.4F));
				g.fill(cx - dot, cy - dot, cx + dot + 1, cy + dot + 1, color);
				float radius = gap + size;
				int segments = 20;
				for (int i = 0; i < segments; i++) {
					float angle = (i / (float) segments) * ((float) Math.PI * 2.0F);
					g.pose().pushMatrix();
					g.pose().translate(cx, cy);
					g.pose().rotate(angle);
					g.fill(Mth.floor(radius), -1, Mth.ceil(radius) + 1, 1, color);
					g.pose().popMatrix();
				}
			}
		}
	}

	private CrosshairRenderer() {
	}
}
