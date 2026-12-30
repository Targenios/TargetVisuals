package com.targetvisuals.client;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.client.effect.Effects;
import com.targetvisuals.client.effect.Fullbright;
import com.targetvisuals.client.effect.HitEffects;
import com.targetvisuals.client.hud.HudDrag;
import com.targetvisuals.client.hud.HudRenderer;
import com.targetvisuals.client.hud.Watermark;
import com.targetvisuals.client.world.BlockOverlay;
import com.targetvisuals.client.world.JumpEffects;
import com.targetvisuals.client.world.MovementParticles;
import com.targetvisuals.client.world.SelfHalo;
import com.targetvisuals.client.world.Trails;
import com.targetvisuals.client.world.TotemGlow;
import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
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

		// Клавиши.
		while (TargetVisualsClient.openConfigKey.consumeClick()) {
			TargetVisualsClient.openGui(mc);
		}
		while (TargetVisualsClient.fullbrightKey.consumeClick()) {
			Fullbright.toggle();
		}

		JumpEffects.tick(player);
		MovementParticles.tick(player);
		CombatTracker.tick();
		Trails.tick();
		HitEffects.tick();
		Fullbright.tick();

		// HUD-обновления (кэш значений — без пересчёта каждый кадр).
		HudRenderer.tick();
		HudDrag.tick();
		Watermark.tick();
	}

	public static void renderWorld(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		JumpEffects.render(context);
		Trails.render(context);
		HitEffects.render(context);
		SelfHalo.render(context);
		TotemGlow.render(context);
		BlockOverlay.render(context);
	}

	/** Частицы при разрушении блока (косметика, клиентский событие). */
	public static void onBlockBreak(Level world, LocalPlayer player, BlockPos pos,
			net.minecraft.world.level.block.state.BlockState state) {
		Config cfg = Config.get();
		if (!cfg.blockBreakParticles || !(player == Minecraft.getInstance().player)) {
			return;
		}
		Effects.blockBreakEffect(world, pos.getX(), pos.getY(), pos.getZ(), cfg.blockBreakColor);
	}

	public static void reset() {
		JumpEffects.clear();
		CombatTracker.clear();
		Trails.clear();
		HitEffects.clear();
		MovementParticles.reset();
		Fullbright.reset();
		Watermark.reset();
	}

	private ClientLogic() {
	}
}
