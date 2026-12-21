package com.targetvisuals.client;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.client.effect.Fullbright;
import com.targetvisuals.client.screen.ConfigScreen;
import com.targetvisuals.client.world.BlockOverlay;
import com.targetvisuals.client.world.JumpEffects;
import com.targetvisuals.client.world.MovementParticles;
import com.targetvisuals.client.world.Trails;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

/**
 * Оркестрация тиков и рендер-вызовов. Разделяет фазы: старт тика,
 * конец тика (состояние изменилось), рендер мира.
 */
public final class ClientLogic {

	public static void startTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			reset();
		}
	}

	public static void endTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}

		// Клавиши
		while (TargetVisualsClient.openConfigKey.consumeClick()) {
			mc.setScreen(new ConfigScreen(mc.screen));
		}
		while (TargetVisualsClient.fullbrightKey.consumeClick()) {
			Fullbright.toggle();
		}

		JumpEffects.tick(player);
		MovementParticles.tick(player);
		CombatTracker.tick();
		Trails.tick();
		Fullbright.tick();
	}

	public static void renderWorld(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		JumpEffects.render(context);
		Trails.render(context);
		BlockOverlay.render(context);
	}

	public static void reset() {
		JumpEffects.clear();
		CombatTracker.clear();
		Trails.clear();
		MovementParticles.reset();
		Fullbright.reset();
	}

	private ClientLogic() {
	}
}
