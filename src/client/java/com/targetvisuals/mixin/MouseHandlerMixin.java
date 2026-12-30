package com.targetvisuals.mixin;

import com.mojang.blaze3d.platform.Window;
import com.targetvisuals.client.hud.HudDrag;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * События мыши для перетаскивания HUD-элементов и вотермарка
 * и для CPS-счётчика. Координаты приводятся к GUI-пространству.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

	@Shadow
	private double xpos;

	@Shadow
	private double ypos;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void targetvisuals$onButton(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || !mc.isWindowActive()) {
			return;
		}
		Window window = mc.getWindow();
		if (action == 1 && rawButtonInfo.button() == 0) {
			HudDrag.onMousePressed(MouseHandler.getScaledXPos(window, xpos),
				MouseHandler.getScaledYPos(window, ypos));
		} else if (action == 0) {
			HudDrag.onMouseReleased();
		}
	}

	@Inject(method = "onMove", at = @At("HEAD"))
	private void targetvisuals$onMove(long handle, double xpos, double ypos, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || !mc.isWindowActive()) {
			return;
		}
		Window window = mc.getWindow();
		HudDrag.onMouseMoved(MouseHandler.getScaledXPos(window, xpos),
			MouseHandler.getScaledYPos(window, ypos));
	}
}
