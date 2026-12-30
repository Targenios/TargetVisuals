package com.targetvisuals.client.world;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.targetvisuals.client.render.RenderUtil;
import com.targetvisuals.config.Config;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;

/**
 * Круги на прыжке и ударная волна при приземлении.
 * Рисуются линиями ванильного RenderType LINES в событии BEFORE_TRANSLUCENT.
 */
public final class JumpEffects {

	private static final Random RANDOM = new Random();
	private static final int MAX_RINGS = 24;

	private static final List<Ring> rings = new ArrayList<>();
	private static boolean wasOnGround = true;
	private static double airborneFallDistance;

	private static final class Ring {
		final double x, y, z;
		final int color;
		final Config.JumpCircleStyle style;
		final double speed;
		final double maxRadius;
		final float width;
		final boolean landing;
		double prevRadius;
		double radius;
		double age;
		boolean prevInit;

		Ring(double x, double y, double z, int color, Config.JumpCircleStyle style,
			 double speed, double maxRadius, float width, boolean landing) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
			this.style = style;
			this.speed = speed;
			this.maxRadius = maxRadius;
			this.width = width;
			this.landing = landing;
			this.radius = landing ? 0.3 : 0.2;
			this.prevRadius = this.radius;
		}

		float alpha() {
			return (float) Math.max(0.0, 1.0 - radius / maxRadius);
		}
	}

	public static void tick(LocalPlayer player) {
		Config cfg = Config.get();
		boolean onGround = player.onGround();

		// Приземление: фиксировали высоту падения, пока игрок был в воздухе.
		if (!wasOnGround && onGround && cfg.landingRing && airborneFallDistance >= 2.0) {
			spawnLanding(player);
		}

		// Прыжок: с земли вверх с положительной вертикальной скоростью.
		if (wasOnGround && !onGround && cfg.jumpCircle && player.getDeltaMovement().y > 0.0) {
			spawnJump(player, cfg);
		}

		if (!onGround) {
			airborneFallDistance = player.fallDistance;
		} else {
			airborneFallDistance = 0.0;
		}
		wasOnGround = onGround;

		// Анимация колец: рост радиуса и затухание.
		Iterator<Ring> it = rings.iterator();
		while (it.hasNext()) {
			Ring ring = it.next();
			ring.prevRadius = ring.radius;
			ring.radius += ring.speed * cfg.jumpCircleSpeed;
			ring.age += 1.0;
			if (ring.radius >= ring.maxRadius) {
				it.remove();
			}
		}
		while (rings.size() > MAX_RINGS) {
			rings.remove(0);
		}
	}

	private static void spawnJump(LocalPlayer player, Config cfg) {
		rings.add(new Ring(
			player.getX(), player.getY() + 0.03, player.getZ(),
			cfg.jumpCircleColor, cfg.jumpCircleStyle,
			0.09, 2.4, 2.0F, false));

		// Стиль PARTICLE: кольцо из частиц вокруг игрока.
		if (cfg.jumpCircleStyle == Config.JumpCircleStyle.PARTICLE) {
			int rgb = cfg.jumpCircleColor;
			for (int i = 0; i < 14; i++) {
				if (!com.targetvisuals.client.effect.ParticleUtil.allow()) {
					continue;
				}
				double angle = (i / 14.0) * Math.PI * 2.0 + RANDOM.nextDouble() * 0.2;
				double r = 0.6 + RANDOM.nextDouble() * 0.4;
				player.level().addParticle(new DustParticleOptions(rgb & 0xFFFFFF, 1.2F),
					player.getX() + Math.cos(angle) * r,
					player.getY() + 0.2 + RANDOM.nextDouble() * 0.3,
					player.getZ() + Math.sin(angle) * r,
					0.0, 0.05 + RANDOM.nextDouble() * 0.08, 0.0);
			}
		}
	}

	private static void spawnLanding(LocalPlayer player) {
		Config cfg = Config.get();
		rings.add(new Ring(
			player.getX(), player.getY() + 0.03, player.getZ(),
			cfg.landingRingColor, Config.JumpCircleStyle.CIRCLE,
			0.16, 3.2, 2.5F, true));

		// Пыль при приземлении.
		int rgb = cfg.landingRingColor;
		for (int i = 0; i < 8; i++) {
			if (!com.targetvisuals.client.effect.ParticleUtil.allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double force = 0.06 + RANDOM.nextDouble() * 0.08;
			player.level().addParticle(
				new DustParticleOptions(rgb & 0xFFFFFF, 1.3F),
				player.getX() + Math.cos(angle) * 0.3,
				player.getY() + 0.05,
				player.getZ() + Math.sin(angle) * 0.3,
				Math.cos(angle) * force, 0.04 + RANDOM.nextDouble() * 0.04, Math.sin(angle) * force);
		}
	}

	public static void render(WorldRenderContext context) {
		if (rings.isEmpty()) {
			return;
		}
		Config cfg = Config.get();
		if (!cfg.jumpCircle && !cfg.landingRing) {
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
		for (Ring ring : rings) {
			boolean jumpVisible = cfg.jumpCircle && !ring.landing;
			boolean landingVisible = cfg.landingRing && ring.landing;
			if (!jumpVisible && !landingVisible) {
				continue;
			}
			double radius = ring.prevInit ? ring.prevRadius + (ring.radius - ring.prevRadius) * pt : ring.radius;
			ring.prevInit = true;
			int color = RenderUtil.argb(ring.alpha(), ring.color);
			drawRing(pose, buf, ring, radius, color);
		}
		pose.popPose();
	}

	private static void drawRing(PoseStack pose, VertexConsumer buf, Ring ring, double radius, int color) {
		switch (ring.style) {
			case CIRCLE -> RenderUtil.ring(pose, buf, ring.x, ring.y, ring.z,
				radius, 0.0, Math.PI * 2.0, color, ring.width, 48);
			case DOUBLE -> {
				RenderUtil.ring(pose, buf, ring.x, ring.y, ring.z,
					radius, 0.0, Math.PI * 2.0, color, ring.width, 48);
				RenderUtil.ring(pose, buf, ring.x, ring.y, ring.z,
					radius * 0.72, 0.0, Math.PI * 2.0, color, ring.width, 40);
			}
			case SPIRAL -> {
				double spin = ring.age * 0.12;
				for (int arm = 0; arm < 3; arm++) {
					double start = spin + arm * (Math.PI * 2.0 / 3.0);
					RenderUtil.ring(pose, buf, ring.x, ring.y, ring.z,
						radius, start, Math.PI * 0.55, color, ring.width, 14);
				}
			}
		}
	}

	public static void clear() {
		rings.clear();
		wasOnGround = true;
		airborneFallDistance = 0.0;
	}

	private JumpEffects() {
	}
}
