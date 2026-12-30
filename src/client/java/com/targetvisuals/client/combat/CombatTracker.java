package com.targetvisuals.client.combat;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

import com.targetvisuals.client.effect.Effects;
import com.targetvisuals.client.effect.HitEffects;
import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Отслеживание атак, подтверждение попаданий (по изменению здоровья цели),
 * эффекты попаданий/убийств и данные для Target HUD.
 *
 * <p>Используются только данные, которые клиент и так видит
 * (анимация урона, синхронизированное здоровье) — без преимуществ.</p>
 */
public final class CombatTracker {

	private static final Random RANDOM = new Random();

	private static final class PendingHit {
		final int entityId;
		final float health;
		int ticksLeft;

		PendingHit(int entityId, float health) {
			this.entityId = entityId;
			this.health = health;
			this.ticksLeft = 12;
		}
	}

	private static final class DamagedState {
		double x, y, z;
		int ticks;

		DamagedState(double x, double y, double z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	/** Таймер хитмаркера в тиках (>0 — рисуется). */
	public static int hitmarkerTicks;

	private static PendingHit pending;
	private static final Map<Integer, DamagedState> damaged = new HashMap<>();

	// Target HUD
	private static int targetId = -1;
	private static String targetName;
	private static float targetHealth;
	private static float displayHealth;
	private static float targetMaxHealth;
	private static double targetX, targetY, targetZ;
	private static int targetTicks;

	public static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult) {
		if (!(player instanceof LocalPlayer local) || local != Minecraft.getInstance().player) {
			return InteractionResult.PASS;
		}
		if (!(entity instanceof LivingEntity living)) {
			return InteractionResult.PASS;
		}

		pending = new PendingHit(entity.getId(), living.getHealth());
		damaged.put(entity.getId(), new DamagedState(living.getX(), living.getY(), living.getZ()));

		targetId = entity.getId();
		targetName = entity.getName().getString();
		targetHealth = living.getHealth();
		displayHealth = targetHealth;
		targetMaxHealth = Math.max(1.0F, living.getMaxHealth());
		targetX = living.getX();
		targetY = living.getY();
		targetZ = living.getZ();
		targetTicks = 120;

		return InteractionResult.PASS;
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			clear();
			return;
		}

		// Подтверждение попадания: здоровье цели снизилось (или она погибла) вскоре после атаки.
		if (pending != null) {
			Entity target = mc.level.getEntity(pending.entityId);
			if (target instanceof LivingEntity living) {
				if (living.getHealth() < pending.health || living.deathTime > 0) {
					onHitConfirmed(mc.player, living, pending.health);
					pending = null;
				} else if (--pending.ticksLeft <= 0) {
					pending = null;
				}
			} else {
				pending = null;
			}
		}

		// Слежение за повреждёнными целями: смерть и устаревание.
		Iterator<Map.Entry<Integer, DamagedState>> it = damaged.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, DamagedState> entry = it.next();
			Entity entity = mc.level.getEntity(entry.getKey());
			if (entity == null) {
				it.remove();
				continue;
			}
			DamagedState state = entry.getValue();
			state.x = entity.getX();
			state.y = entity.getY();
			state.z = entity.getZ();
			state.ticks++;

			if (entity instanceof LivingEntity living && living.deathTime > 0) {
				if (living.deathTime >= 19 && Config.get().killEffect) {
					Effects.killEffect(mc, state.x, state.y, state.z, Config.get().killColor);
				}
				if (living.deathTime >= 19) {
					it.remove();
					continue;
				}
			} else if (state.ticks > 200) {
				it.remove();
			}
		}

		// Target HUD: обновление и затухание.
		if (targetTicks > 0) {
			targetTicks--;
			Entity entity = mc.level.getEntity(targetId);
			if (entity instanceof LivingEntity living) {
				targetHealth = living.getHealth();
				targetMaxHealth = Math.max(1.0F, living.getMaxHealth());
				targetX = living.getX();
				targetY = living.getY();
				targetZ = living.getZ();
			}
		}

		// Плавная анимация полосы здоровья Target HUD.
		displayHealth += (targetHealth - displayHealth) * 0.18F;
		if (Math.abs(displayHealth - targetHealth) < 0.02F) {
			displayHealth = targetHealth;
		}

		if (hitmarkerTicks > 0) {
			hitmarkerTicks--;
		}
	}

	private static void onHitConfirmed(LocalPlayer player, LivingEntity target, float previousHealth) {
		Config cfg = Config.get();
		hitmarkerTicks = 6;

		if (cfg.hitMarkerSound) {
			Minecraft.getInstance().getSoundManager().play(
				SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.6F, 0.5F));
		}

		double tx = target.getX();
		double ty = target.getY() + target.getBbHeight() * 0.5;
		double tz = target.getZ();

		boolean crit = !player.onGround() && player.fallDistance > 0.0;

		// PulseVisuals-стиль: фигура попадания + число урона.
		HitEffects.spawnHit(tx, ty, tz, cfg.hitEffectStyle, cfg.sparkColor, crit);
		if (cfg.damageNumbers) {
			int damage = Math.max(1, Math.round(previousHealth - target.getHealth()));
			if (target.deathTime > 0) {
				damage = Math.max(damage, Math.round(target.getMaxHealth()));
			}
			HitEffects.spawnDamageNumber(tx, ty + 0.4, tz, damage, crit);
		}

		if (cfg.attackSparks) {
			// Искры попадания: криты + цветные частицы.
			int count = crit ? 12 : 8;
			for (int i = 0; i < count; i++) {
				if (!com.targetvisuals.client.effect.ParticleUtil.allow()) {
					continue;
				}
				double angle = RANDOM.nextDouble() * Math.PI * 2.0;
				double speed = 0.05 + RANDOM.nextDouble() * 0.12;
				double up = 0.03 + RANDOM.nextDouble() * 0.1;
				if (i % 2 == 0) {
					player.level().addParticle(ParticleTypes.CRIT,
						tx, ty, tz,
						Math.cos(angle) * speed, up, Math.sin(angle) * speed);
				} else {
					player.level().addParticle(new DustParticleOptions(cfg.sparkColor & 0xFFFFFF, 1.2F),
						tx, ty, tz,
						Math.cos(angle) * speed, up, Math.sin(angle) * speed);
				}
			}
		}
	}

	/** Позиция последней цели для Target HUD (или null). */
	public static boolean hasTarget() {
		return targetTicks > 0 && targetName != null;
	}

	public static String targetName() {
		return targetName;
	}

	public static float targetHealth() {
		return targetHealth;
	}

	/** Плавно лемимое здоровье для полосы Target HUD. */
	public static float displayHealth() {
		return displayHealth;
	}

	/** Количество слотов брони нацеленной сущности (то, что клиент видит). */
	public static int targetArmoredSlots() {
		if (targetTicks <= 0) {
			return 0;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return 0;
		}
		Entity entity = mc.level.getEntity(targetId);
		if (!(entity instanceof LivingEntity living)) {
			return 0;
		}
		int count = 0;
		EquipmentSlot[] armor = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (EquipmentSlot slot : armor) {
			if (!living.getItemBySlot(slot).isEmpty()) {
				count++;
			}
		}
		return count;
	}

	public static float targetMaxHealth() {
		return targetMaxHealth;
	}

	public static double targetDistance() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return 0.0;
		}
		return Math.sqrt(mc.player.position().distanceToSqr(new Vec3(targetX, targetY, targetZ)));
	}

	/** Остаток времени жизни Target HUD в тиках (для плавного затухания). */
	public static int targetTicksLeft() {
		return targetTicks;
	}

	public static void clear() {
		pending = null;
		damaged.clear();
		hitmarkerTicks = 0;
		targetId = -1;
		targetName = null;
		targetTicks = 0;
		targetHealth = 0.0F;
		displayHealth = 0.0F;
	}

	private CombatTracker() {
	}
}
