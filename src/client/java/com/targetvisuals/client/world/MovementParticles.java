package com.targetvisuals.client.world;

import java.util.Random;

import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Частицы при беге и пыль шагов (цвет берётся из блока под ногами).
 * Используется ванильный ParticleEngine — полностью совместимо с VulkanMod.
 */
public final class MovementParticles {

	private static final Random RANDOM = new Random();

	private static int tickCounter;
	private static double lastX;
	private static double lastZ;
	private static double stepAccumulator;
	private static boolean positionInitialized;

	public static void tick(LocalPlayer player) {
		Config cfg = Config.get();
		tickCounter++;

		Vec3 velocity = player.getDeltaMovement();
		double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);

		// Частицы за спиной при спринте.
		if (cfg.sprintParticles && player.isSprinting() && player.onGround() && horizontalSpeed > 0.15) {
			if (tickCounter % 2 == 0 && com.targetvisuals.client.effect.ParticleUtil.allow()) {
				player.level().addParticle(
					new DustParticleOptions(cfg.sprintParticleColor & 0xFFFFFF, 1.1F),
					player.getX() - velocity.x * 0.6 + (RANDOM.nextDouble() - 0.5) * 0.3,
					player.getY() + 0.15 + RANDOM.nextDouble() * 0.15,
					player.getZ() - velocity.z * 0.6 + (RANDOM.nextDouble() - 0.5) * 0.3,
					-velocity.x * 0.1, 0.02, -velocity.z * 0.1);
			}
		}

		// Пыль шагов.
		if (!positionInitialized) {
			lastX = player.getX();
			lastZ = player.getZ();
			positionInitialized = true;
		}
		double dx = player.getX() - lastX;
		double dz = player.getZ() - lastZ;
		stepAccumulator += Math.sqrt(dx * dx + dz * dz);
		lastX = player.getX();
		lastZ = player.getZ();

		if (cfg.footstepDust && player.onGround() && stepAccumulator >= 1.1) {
			stepAccumulator = 0.0;
			spawnFootstepDust(player);
		}
	}

	private static void spawnFootstepDust(LocalPlayer player) {
		BlockPos pos = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
		Minecraft mc = Minecraft.getInstance();
		BlockState state = mc.level.getBlockState(pos);
		int rgb = mc.getBlockColors().getColor(state, mc.level, pos);
		if (rgb < 0) {
			rgb = 0x9A9A9A;
		}
		for (int i = 0; i < 3; i++) {
			if (!com.targetvisuals.client.effect.ParticleUtil.allow()) {
				continue;
			}
			player.level().addParticle(
				new DustParticleOptions(rgb & 0xFFFFFF, 0.9F),
				player.getX() + (RANDOM.nextDouble() - 0.5) * 0.4,
				player.getY() + 0.06,
				player.getZ() + (RANDOM.nextDouble() - 0.5) * 0.4,
				(RANDOM.nextDouble() - 0.5) * 0.02, 0.02, (RANDOM.nextDouble() - 0.5) * 0.02);
		}
	}

	public static void reset() {
		tickCounter = 0;
		stepAccumulator = 0.0;
		positionInitialized = false;
	}

	private MovementParticles() {
	}
}
