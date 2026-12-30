package com.targetvisuals.client;

import com.targetvisuals.client.combat.CombatTracker;
import com.targetvisuals.client.hud.CrosshairRenderer;
import com.targetvisuals.client.hud.HudRenderer;
import com.targetvisuals.client.gui.TargetVisualsScreen;
import com.targetvisuals.config.Config;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.Identifier;

/**
 * Клиентская инициализация TargetVisuals 2.0: события тика, рендер мира,
 * HUD, вотермарк, клавиши и GUI.
 *
 * <p>Класс оставлен с публичным конструктором по умолчанию — Fabric Loader
 * создаёт экземпляр через EntryPoint, private-конструктор вызывал
 * IllegalAccessException (фиксировано в 2.0).</p>
 */
public final class TargetVisualsClient implements ClientModInitializer {

	public static KeyMapping openConfigKey;
	public static KeyMapping fullbrightKey;
	public static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		registerKeys();

		ClientTickEvents.START_CLIENT_TICK.register(client -> ClientLogic.startTick());
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientLogic.endTick());

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientLogic.reset());

		AttackEntityCallback.EVENT.register(CombatTracker::onAttack);

		// Частицы при разрушении блока (чистая косметика, только клиент).
		net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents.AFTER.register(
			ClientLogic::onBlockBreak);

		// Мировые эффекты: кольца, следы, подсветка блока, фигуры попаданий.
		// Рисуем в поддерживаемом Fabric-событии через ванильный MultiBufferSource —
		// это гарантирует совместимость с VulkanMod (никакого прямого GL).
		net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_TRANSLUCENT.register(
			context -> ClientLogic.renderWorld(context));

		// Отмена ванильной обводки блока, когда включена кастомная.
		net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(
			(context, outlineState) -> !Config.get().blockOverlay);

		// Весь HUD (включая вотермарк) рисуется после ванильного.
		HudRenderCallback.EVENT.register((GuiGraphics graphics, DeltaTracker tickCounter) ->
			HudRenderer.render(graphics, tickCounter));

		// Кастомный прицел заменяет ванильный только когда включён в конфиге.
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, tickCounter) -> {
			if (Config.get().customCrosshair && Minecraft.getInstance().player != null) {
				CrosshairRenderer.render(graphics, tickCounter);
			} else {
				vanilla.render(graphics, tickCounter);
			}
		});
	}

	private static void registerKeys() {
		KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath("targetvisuals", "main"));

		openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.targetvisuals.config",
			com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
			com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT,
			category));

		fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.targetvisuals.fullbright",
			com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
			com.mojang.blaze3d.platform.InputConstants.KEY_G,
			category));

		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.targetvisuals.zoom",
			com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
			com.mojang.blaze3d.platform.InputConstants.KEY_C,
			category));
	}

	/** Открыть GUI настроек TargetVisuals 2.0. */
	public static void openGui(Minecraft mc) {
		mc.setScreen(new TargetVisualsScreen(mc.screen));
	}
}
