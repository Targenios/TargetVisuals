package com.targetvisuals.mixin;

import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Прозрачность портал-оверлея, тошноты и скрытие оверлея тыквы.
 * При opacity = 1 работает ванильный код (миксин не вмешивается).
 */
@Mixin(Gui.class)
public class GuiMixin {

	@Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
	private void targetvisuals$portalOverlay(GuiGraphics graphics, float alpha, CallbackInfo ci) {
		float opacity = Config.get().portalOpacity;
		if (opacity >= 0.999F) {
			return;
		}
		ci.cancel();
		if (opacity <= 0.001F) {
			return;
		}

		// Логика ваниллы с масштабированной альфой.
		if (alpha < 1.0F) {
			alpha *= alpha;
			alpha *= alpha;
			alpha = alpha * 0.8F + 0.2F;
		}
		alpha *= opacity;
		int color = ARGB.white(alpha);
		TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper()
			.getParticleIcon(Blocks.NETHER_PORTAL.defaultBlockState());
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 0, 0,
			graphics.guiWidth(), graphics.guiHeight(), color);
	}

	@Inject(method = "renderConfusionOverlay", at = @At("HEAD"), cancellable = true)
	private void targetvisuals$nauseaOverlay(GuiGraphics graphics, float strength, CallbackInfo ci) {
		float opacity = Config.get().nauseaOpacity;
		if (opacity >= 0.999F) {
			return;
		}
		ci.cancel();
		strength *= opacity;
		if (strength <= 0.001F) {
			return;
		}

		int screenWidth = graphics.guiWidth();
		int screenHeight = graphics.guiHeight();
		graphics.pose().pushMatrix();
		float size = Mth.lerp(strength, 2.0F, 1.0F);
		graphics.pose().translate(screenWidth / 2.0F, screenHeight / 2.0F);
		graphics.pose().scale(size, size);
		graphics.pose().translate(-screenWidth / 2.0F, -screenHeight / 2.0F);
		float red = 0.2F * strength;
		float green = 0.4F * strength;
		float blue = 0.2F * strength;
		graphics.blit(RenderPipelines.GUI_NAUSEA_OVERLAY, Gui.NAUSEA_LOCATION, 0, 0, 0.0F, 0.0F,
			screenWidth, screenHeight, screenWidth, screenHeight,
			ARGB.colorFromFloat(1.0F, red, green, blue));
		graphics.pose().popMatrix();
	}

	@Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void targetvisuals$hidePumpkin(GuiGraphics graphics, Identifier texture, float alpha, CallbackInfo ci) {
		if (Config.get().hidePumpkin && texture.getPath().contains("pumpkin")) {
			ci.cancel();
		}
	}
}
