package com.targetvisuals.client.world;

import com.targetvisuals.client.render.RenderUtil;
import com.targetvisuals.config.Config;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * нимб (halo) над головой самого игрока — чистая косметика,
 * рисуется ванильными LINES над игроком.
 */
public final class SelfHalo {

	public static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		Config cfg = Config.get();
		LocalPlayer player = mc.player;
		if (!cfg.selfHalo || player == null || mc.level == null || mc.options.hideGui) {
			return;
		}

		Vec3 cam = mc.gameRenderer.getMainCamera().position();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		PoseStack pose = context.matrices();
		MultiBufferSource consumers = context.consumers();
		VertexConsumer buf = consumers.getBuffer(RenderTypes.lines());

		double x = Mth.lerp(pt, (float) player.xo, (float) player.getX());
		double y = Mth.lerp(pt, (float) player.yo, (float) player.getY()) + player.getBbHeight() + 0.35;
		double z = Mth.lerp(pt, (float) player.zo, (float) player.getZ());

		float pulse = 0.5F + 0.5F * Mth.sin((player.tickCount + pt) * 0.12F);
		float alpha = (0.55F + 0.35F * pulse) * cfg.selfHaloOpacity;
		int color = RenderUtil.argb(alpha, cfg.haloColor);
		float radius = 0.45F * cfg.haloSize * (0.9F + 0.1F * pulse);

		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);
		RenderUtil.ring(pose, buf, x, y, z, radius, 0.0, Math.PI * 2.0, color, 2.0F, 48);
		RenderUtil.ring(pose, buf, x, y, z, radius * 0.62, 0.0, Math.PI * 2.0, color, 1.2F, 32);
		pose.popPose();
	}

	private SelfHalo() {
	}
}
