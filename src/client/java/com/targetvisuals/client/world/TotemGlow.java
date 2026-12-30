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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Анимация тотема: пульсирующее кольцо вокруг игрока, когда в руке
 * находится Тоtem Неуязвимости (чистая косметика, клиентское зрение).
 */
public final class TotemGlow {

	public static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		Config cfg = Config.get();
		Player player = mc.player;
		if (!cfg.totemGlow || player == null || mc.level == null) {
			return;
		}
		if (!player.getMainHandItem().getItem().equals(Items.TOTEM_OF_UNDYING)
			&& !player.getOffhandItem().getItem().equals(Items.TOTEM_OF_UNDYING)) {
			return;
		}

		Vec3 cam = mc.gameRenderer.getMainCamera().position();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		PoseStack pose = context.matrices();
		MultiBufferSource consumers = context.consumers();
		VertexConsumer buf = consumers.getBuffer(RenderTypes.lines());

		double x = Mth.lerp(pt, (float) player.xo, (float) player.getX());
		double y = Mth.lerp(pt, (float) player.yo, (float) player.getY()) + 0.2;
		double z = Mth.lerp(pt, (float) player.zo, (float) player.getZ());

		float pulse = 0.5F + 0.5F * Mth.sin((player.tickCount + pt) * 0.15F);
		float alpha = 0.35F + 0.4F * pulse;
		int color = RenderUtil.argb(alpha, 0xFF9B6CFF);
		float radius = 0.7F + 0.1F * pulse;

		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);
		RenderUtil.ring(pose, buf, x, y, z, radius, 0.0, Math.PI * 2.0, color, 2.0F, 48);
		RenderUtil.ring(pose, buf, x, y + 0.5, z, radius * 0.7, 0.0, Math.PI * 2.0, color, 1.2F, 32);
		pose.popPose();
	}

	private TotemGlow() {
	}
}
