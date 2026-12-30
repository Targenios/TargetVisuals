package com.targetvisuals.client.effect;

import java.util.Random;

import com.targetvisuals.config.Config;

/**
 * Контроль плотности частиц из настроек оптимизации.
 * Позволяет уменьшать количество косметических частиц на слабом ПК.
 */
public final class ParticleUtil {

	private static final Random RANDOM = new Random();

	/** Вернуть true, если частицу можно spawn-нуть при текущей плотности. */
	public static boolean allow() {
		return Config.get().particleDensity >= RANDOM.nextFloat();
	}

	private ParticleUtil() {
	}
}
