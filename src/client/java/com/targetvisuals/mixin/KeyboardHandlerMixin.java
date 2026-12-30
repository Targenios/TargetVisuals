package com.targetvisuals.mixin;

import com.targetvisuals.client.hud.HudDrag;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Отслеживание нажатий клавиш для keystrokes-индикатора.
 * Использует событие нажатия (action == PRESS), только в игре (без экранов).
 */
@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

	@Inject(method = "keyPress", at = @At("HEAD"))
	private void targetvisuals$onKeyPress(long handle, int action, KeyEvent event, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null) {
			return;
		}
		if (action == 1) {
			HudDrag.keyPressed(event.key());
		}
	}
}
