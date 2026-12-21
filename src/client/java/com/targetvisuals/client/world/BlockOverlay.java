package com.targetvisuals.client.world;

import com.targetvisuals.client.render.RenderUtil;
import com.targetvisuals.config.Config;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Кастомная подсветка блока под прицелом: цветная обводка + полупрозрачная заливка.
 * Ванильная обводка отключается через событие BEFORE_BLOCK_OUTLINE,
 * собственная рисуется ShapeRenderer'ом (тот же путь, что и у ваниллы).
 */
public final class BlockOverlay {

	public static void render(WorldRenderContext context) {
		Config cfg = Config.get();
		if (!cfg.blockOverlay) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)) {
			return;
		}
		if (hit.getType() != HitResult.Type.BLOCK) {
			return;
		}

		BlockPos pos = hit.getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		VoxelShape shape = state.getShape(mc.level, pos);
		if (shape.isEmpty()) {
			return;
		}

		Vec3 cam = mc.gameRenderer.getMainCamera().position();

		PoseStack pose = context.matrices();
		MultiBufferSource consumers = context.consumers();

		// Мировые координаты + смещение позиции камеры (как в ванильном renderHitOutline).
		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);

		if (cfg.blockFill) {
			// Небольшой отступ внутрь, чтобы заливка не мерцала о грани блока.
			AABB box = new AABB(
				pos.getX() + 0.003, pos.getY() + 0.003, pos.getZ() + 0.003,
				pos.getX() + 0.997, pos.getY() + 0.997, pos.getZ() + 0.997);
			VertexConsumer fillBuf = consumers.getBuffer(RenderTypes.debugQuads());
			RenderUtil.box(pose, fillBuf, box, cfg.blockFillColor);
		}

		VertexConsumer lineBuf = consumers.getBuffer(RenderTypes.lines());
		ShapeRenderer.renderShape(pose, lineBuf, shape, pos.getX(), pos.getY(), pos.getZ(),
			cfg.blockOutlineColor, cfg.blockOutlineWidth);

		pose.popPose();
	}

	private BlockOverlay() {
	}
}
