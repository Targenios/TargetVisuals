package com.targetvisuals.client.effect;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

/**
 * Эффекты частиц общего назначения (убийства, разрушение блоков и т.п.).
 */
public final class Effects {

	private static final Random RANDOM = new Random();

	/** Вспышка при убитой цели: энд-род, криты и цветная пыль. */
	public static void killEffect(Minecraft mc, double x, double y, double z, int color) {
		if (mc.player == null) {
			return;
		}
		for (int i = 0; i < 10; i++) {
			if (!allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double speed = 0.04 + RANDOM.nextDouble() * 0.16;
			double up = 0.05 + RANDOM.nextDouble() * 0.18;
			mc.player.level().addParticle(ParticleTypes.CRIT,
				x, y + 0.5, z,
				Math.cos(angle) * speed, up, Math.sin(angle) * speed);
		}
		for (int i = 0; i < 6; i++) {
			if (!allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double speed = 0.02 + RANDOM.nextDouble() * 0.08;
			mc.player.level().addParticle(ParticleTypes.END_ROD,
				x, y + 0.6, z,
				Math.cos(angle) * speed, 0.06 + RANDOM.nextDouble() * 0.1, Math.sin(angle) * speed);
		}
		for (int i = 0; i < 8; i++) {
			if (!allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double speed = 0.05 + RANDOM.nextDouble() * 0.12;
			mc.player.level().addParticle(new DustParticleOptions(color & 0xFFFFFF, 1.4F),
				x, y + 0.4, z,
				Math.cos(angle) * speed, 0.04 + RANDOM.nextDouble() * 0.1, Math.sin(angle) * speed);
		}
	}

	/** Вспышка при разрушении блока: пыль + цветные криты. */
	public static void blockBreakEffect(Level level, double x, double y, double z, int color) {
		for (int i = 0; i < 8; i++) {
			if (!allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double speed = 0.03 + RANDOM.nextDouble() * 0.1;
			level.addParticle(ParticleTypes.CRIT,
				x + 0.5, y + 0.5, z + 0.5,
				Math.cos(angle) * speed, 0.06 + RANDOM.nextDouble() * 0.12, Math.sin(angle) * speed);
		}
		for (int i = 0; i < 5; i++) {
			if (!allow()) {
				continue;
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2.0;
			double speed = 0.03 + RANDOM.nextDouble() * 0.09;
			level.addParticle(new DustParticleOptions(color & 0xFFFFFF, 1.1F),
				x + 0.5, y + 0.5, z + 0.5,
				Math.cos(angle) * speed, 0.05 + RANDOM.nextDouble() * 0.1, Math.sin(angle) * speed);
		}
	}

	private static boolean allow() {
		return ParticleUtil.allow();
	}

	private Effects() {
	}
}
