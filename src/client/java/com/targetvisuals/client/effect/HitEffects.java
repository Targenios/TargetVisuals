package com.targetvisuals.client.effect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.targetvisuals.client.render.RenderUtil;
import com.targetvisuals.config.Config;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Эффекты попаданий в стиле PulseVisuals:
 * Expanding-кольцо (RING), вспышка (BURST) и восходящий столб (UPWARD),
 * плюс кольца критических ударов. Рисуются в мире ванильными LINES.
 *
 * <p>Повреждённые числа хранятся здесь же (позиции в мире),
 * а рисуются через ProjectionUtil на экране.</p>
 */
public final class HitEffects {

	private static final int MAX_EFFECTS = 24;

	private static final class Effect {
		final double x, y, z;
		final int color;
		final Config.HitEffectStyle style;
		final boolean crit;
		double radius;
		double prevRadius;
		float life;
		float maxLife;
		boolean init;

		Effect(double x, double y, double z, int color, Config.HitEffectStyle style, boolean crit) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
			this.style = style;
			this.crit = crit;
			this.radius = 0.12;
			this.prevRadius = this.radius;
			this.maxLife = style == Config.HitEffectStyle.UPWARD ? 18.0F : 14.0F;
			this.life = this.maxLife;
		}

		float alpha() {
			return Mth.clamp(life / maxLife, 0.0F, 1.0F);
		}
	}

	public static final class DamageNumber {
		public final double x, y, z;
		public final int value;
		public final boolean crit;
		public final int color;
		public float life = 40.0F;

		DamageNumber(double x, double y, double z, int value, boolean crit, int color) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.value = value;
			this.crit = crit;
			this.color = color;
		}
	}

	private static final List<Effect> effects = new ArrayList<>();
	private static final List<DamageNumber> damageNumbers = new ArrayList<>();

	public static void spawnHit(double x, double y, double z, Config.HitEffectStyle style, int color, boolean crit) {
		if (effects.size() >= MAX_EFFECTS) {
			effects.remove(0);
		}
		effects.add(new Effect(x, y, z, color, style, crit));
		if (crit && Config.get().critRing) {
			effects.add(new Effect(x, y, z, Config.get().critRingColor, Config.HitEffectStyle.RING, false));
		}
	}

	public static void spawnDamageNumber(double x, double y, double z, int value, boolean crit) {
		if (damageNumbers.size() >= 12) {
			damageNumbers.remove(0);
		}
		damageNumbers.add(new DamageNumber(x, y, z, value, crit, Config.get().damageNumberColor));
	}

	public static void tick() {
		Iterator<Effect> eit = effects.iterator();
		while (eit.hasNext()) {
			Effect e = eit.next();
			e.prevRadius = e.radius;
			e.life -= 1.0F;
			if (e.style == Config.HitEffectStyle.UPWARD) {
				e.radius += 0.09F;
			} else {
				e.radius += 0.18F;
			}
			if (e.life <= 0.0F || e.radius > 3.2) {
				eit.remove();
			}
		}

		Iterator<DamageNumber> dit = damageNumbers.iterator();
		while (dit.hasNext()) {
			DamageNumber n = dit.next();
			n.life -= 1.0F;
			if (n.life <= 0.0F) {
				dit.remove();
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (effects.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		Vec3 cam = mc.gameRenderer.getMainCamera().position();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		PoseStack pose = context.matrices();
		MultiBufferSource consumers = context.consumers();
		VertexConsumer buf = consumers.getBuffer(RenderTypes.lines());

		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);
		for (Effect e : effects) {
			double radius = e.init ? e.prevRadius + (e.radius - e.prevRadius) * pt : e.radius;
			e.init = true;
			float alpha = e.alpha();
			if (alpha <= 0.01F) {
				continue;
			}
			int color = RenderUtil.argb(alpha, e.color);
			switch (e.style) {
				case RING -> RenderUtil.ring(pose, buf, e.x, e.y, e.z, radius, 0.0, Math.PI * 2.0, color, 2.5F, 48);
				case BURST -> {
					RenderUtil.ring(pose, buf, e.x, e.y, e.z, radius, 0.0, Math.PI * 2.0, color, 2.5F, 48);
					RenderUtil.ring(pose, buf, e.x, e.y, e.z, radius * 0.6, 0.0, Math.PI * 2.0, color, 1.5F, 32);
				}
				case UPWARD -> {
					double h = e.maxLife - e.life;
					double top = e.y + h * 0.14;
					RenderUtil.ring(pose, buf, e.x, e.y + 0.05, e.z, radius, 0.0, Math.PI * 2.0, color, 2.0F, 24);
					RenderUtil.ring(pose, buf, e.x, top, e.z, radius * 0.55, 0.0, Math.PI * 2.0, color, 1.5F, 24);
					for (int i = 0; i < 3; i++) {
						double t = (i + 1) * (h * 0.14 / 3.0);
						double r = radius * (1.0 - t / (h * 0.14)) * 0.6;
						RenderUtil.ring(pose, buf, e.x, e.y + 0.05 + t, e.z, r, 0.0, Math.PI * 2.0, color, 1.2F, 12);
					}
				}
			}
		}
		pose.popPose();
	}

	/** Повреждённые числа для отрисовки на экране (HUD-слой). */
	public static List<DamageNumber> damageNumbers() {
		return damageNumbers;
	}

	public static void clear() {
		effects.clear();
		damageNumbers.clear();
	}

	private HitEffects() {
	}
}
