package com.targetvisuals.mixin;

import com.targetvisuals.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Прозрачность огненного и водного оверлеев экрана.
 * При opacity = 1 выполняется ванильный код без изменений.
 */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {

	private static final Identifier UNDERWATER_TEXTURE = Identifier.withDefaultNamespace("textures/misc/underwater.png");

	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void targetvisuals$fire(PoseStack poseStack, MultiBufferSource bufferSource, TextureAtlasSprite sprite, CallbackInfo ci) {
		float opacity = Config.get().fireOpacity;
		if (opacity >= 0.999F) {
			return;
		}
		ci.cancel();
		if (opacity <= 0.001F) {
			return;
		}

		// Копия ванильного огня с настраиваемой альфой.
		VertexConsumer builder = bufferSource.getBuffer(RenderTypes.fireScreenEffect(sprite.atlasLocation()));
		float u0 = sprite.getU0();
		float u1 = sprite.getU1();
		float v0 = sprite.getV0();
		float v1 = sprite.getV1();
		float alpha = 0.9F * opacity;

		for (int i = 0; i < 2; ++i) {
			poseStack.pushPose();
			poseStack.translate((float) (-(i * 2 - 1)) * 0.24F, -0.3F, 0.0F);
			poseStack.mulPose(Axis.YP.rotationDegrees((float) (i * 2 - 1) * 10.0F));
			Matrix4fc pose = poseStack.last().pose();
			builder.addVertex(pose, -0.5F, -0.5F, -0.5F).setUv(u1, v1).setColor(1.0F, 1.0F, 1.0F, alpha);
			builder.addVertex(pose, 0.5F, -0.5F, -0.5F).setUv(u0, v1).setColor(1.0F, 1.0F, 1.0F, alpha);
			builder.addVertex(pose, 0.5F, 0.5F, -0.5F).setUv(u0, v0).setColor(1.0F, 1.0F, 1.0F, alpha);
			builder.addVertex(pose, -0.5F, 0.5F, -0.5F).setUv(u1, v0).setColor(1.0F, 1.0F, 1.0F, alpha);
			poseStack.popPose();
		}
	}

	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
	private static void targetvisuals$water(Minecraft minecraft, PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci) {
		float opacity = Config.get().waterOpacity;
		if (opacity >= 0.999F) {
			return;
		}
		ci.cancel();
		if (opacity <= 0.001F || minecraft.player == null) {
			return;
		}

		Player player = minecraft.player;
		BlockPos pos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
		float br = LightTexture.getBrightness(player.level().dimensionType(),
			player.level().getMaxLocalRawBrightness(pos));
		int color = ARGB.colorFromFloat(0.1F * opacity, br, br, br);
		float uo = -player.getYRot() / 64.0F;
		float vo = player.getXRot() / 64.0F;

		VertexConsumer builder = bufferSource.getBuffer(RenderTypes.blockScreenEffect(UNDERWATER_TEXTURE));
		Matrix4fc pose = poseStack.last().pose();
		builder.addVertex(pose, -1.0F, -1.0F, -0.5F).setUv(4.0F + uo, 4.0F + vo).setColor(color);
		builder.addVertex(pose, 1.0F, -1.0F, -0.5F).setUv(0.0F + uo, 4.0F + vo).setColor(color);
		builder.addVertex(pose, 1.0F, 1.0F, -0.5F).setUv(0.0F + uo, 0.0F + vo).setColor(color);
		builder.addVertex(pose, -1.0F, 1.0F, -0.5F).setUv(4.0F + uo, 0.0F + vo).setColor(color);
	}
}
