package com.targetvisuals.client.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import com.targetvisuals.client.render.RenderUtil;
import com.targetvisuals.config.Config;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/**
 * Тонкие светящиеся следы за летящими стрелами/дротиками.
 * Показывают только уже пройденный путь (видимый и без мода) —
 * это чистая косметика, а не предсказание траектории.
 */
public final class Trails {

	private static final int MAX_POINTS = 14;
	private static final double MIN_MOVE_SQR = 0.02;

	private static final class Track {
		final ArrayDeque<Vec3> points = new ArrayDeque<>();
		int idleTicks;
	}

	private static final Map<Integer, Track> tracks = new HashMap<>();

	public static void tick() {
		// Очистка устаревших следов выполняется при рендер (там же видим список сущностей).
	}

	public static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		Config cfg = Config.get();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

		Set<Integer> seen = new HashSet<>();
		for (Object obj : mc.level.entitiesForRendering()) {
			if (!(obj instanceof AbstractArrow arrow)) {
				continue;
			}
			int id = arrow.getId();
			seen.add(id);

			Track track = tracks.get(id);
			if (track == null) {
				track = new Track();
				tracks.put(id, track);
			}

			double x = Mth.lerp(pt, (float) arrow.xo, (float) arrow.getX());
			double y = Mth.lerp(pt, (float) arrow.yo, (float) arrow.getY());
			double z = Mth.lerp(pt, (float) arrow.zo, (float) arrow.getZ());
			Vec3 pos = new Vec3(x, y, z);

			Vec3 last = track.points.peekLast();
			if (last == null || last.distanceToSqr(pos) > MIN_MOVE_SQR) {
				track.points.addLast(pos);
				track.idleTicks = 0;
				while (track.points.size() > MAX_POINTS) {
					track.points.removeFirst();
				}
			} else {
				track.idleTicks++;
				if (track.idleTicks > 30) {
					track.points.clear();
				}
			}
		}

		Iterator<Map.Entry<Integer, Track>> it = tracks.entrySet().iterator();
		while (it.hasNext()) {
			if (!seen.contains(it.next().getKey())) {
				it.remove();
			}
		}

		if (tracks.isEmpty()) {
			return;
		}

		Vec3 cam = mc.gameRenderer.getMainCamera().position();
		PoseStack pose = context.matrices();
		MultiBufferSource consumers = context.consumers();
		VertexConsumer buf = consumers.getBuffer(RenderTypes.linesTranslucent());

		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);
		for (Track track : tracks.values()) {
			if (track.points.size() < 2) {
				continue;
			}
			int n = track.points.size();
			float[][] points = new float[n][3];
			float[] alphas = new float[n];
			int i = 0;
			for (Vec3 p : track.points) {
				points[i][0] = (float) p.x;
				points[i][1] = (float) p.y;
				points[i][2] = (float) p.z;
				alphas[i] = 0.15F + 0.65F * (i / (float) (n - 1));
				i++;
			}
			int rgb = cfg.trailColor & 0xFFFFFF;
			switch (cfg.trailStyle) {
				case GLOW -> {
					// Широкое свечение + тонкая яркая линия поверх.
					RenderUtil.polylineAlpha(pose, buf, points, alphas, 0.45F, rgb, 4.5F);
					RenderUtil.polyline(pose, buf, points, alphas, rgb, 1.5F);
				}
				case RAINBOW -> {
					PoseStack.Pose p = pose.last();
					float baseHue = (mc.player.tickCount * 0.04F) % 1.0F;
					for (int s = 0; s + 1 < n; s++) {
						float hue = (baseHue + s / (float) n) % 1.0F;
						int col = RenderUtil.rgbFromHue(hue, alphas[s]);
						buf.addVertex(p, points[s][0], points[s][1], points[s][2])
							.setColor(col).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(2.0F);
						buf.addVertex(p, points[s + 1][0], points[s + 1][1], points[s + 1][2])
							.setColor(col).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(2.0F);
					}
				}
				case LINE -> RenderUtil.polyline(pose, buf, points, alphas, rgb, 1.5F);
			}
		}
		pose.popPose();
	}

	public static void clear() {
		tracks.clear();
	}

	private Trails() {
	}
}
