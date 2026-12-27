package com.targetvisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Утилиты рисования на ванильных форматах вершин:
 * LINES (кольца, следы, обводка) и QUADS без отсечения (заливки).
 * Работает и под OpenGL, и под VulkanMod — используются только
 * ванильные RenderType и ванильный путь BufferSource.
 */
public final class RenderUtil {

	/** Кольцо (или дуга) в мировых координатах, плоскость XZ, нормаль вверх. */
	public static void ring(PoseStack pose, VertexConsumer buf,
							double cx, double cy, double cz,
							double radius, double startAngle, double arc,
							int color, float width, int segments) {
		if (segments < 2 || radius <= 0.0) {
			return;
		}
		PoseStack.Pose p = pose.last();
		double step = arc / segments;
		for (int i = 0; i < segments; i++) {
			double a0 = startAngle + i * step;
			double a1 = a0 + step;
			float x0 = (float) (cx + Math.cos(a0) * radius);
			float z0 = (float) (cz + Math.sin(a0) * radius);
			float x1 = (float) (cx + Math.cos(a1) * radius);
			float z1 = (float) (cz + Math.sin(a1) * radius);
			float y = (float) cy;
			buf.addVertex(p, x0, y, z0).setColor(color).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(width);
			buf.addVertex(p, x1, y, z1).setColor(color).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(width);
		}
	}

	/** Полилиния по точкам (для следов снарядов), координаты уже относительно камеры. */
	public static void polyline(PoseStack pose, VertexConsumer buf,
								float[][] points, float[] alphas,
								int rgb, float width) {
		polylineAlpha(pose, buf, points, alphas, 1.0F, rgb, width);
	}

	/** Полилиния со масштабированной альфой (для слоёв свечения). */
	public static void polylineAlpha(PoseStack pose, VertexConsumer buf,
									float[][] points, float[] alphas, float alphaScale,
									int rgb, float width) {
		PoseStack.Pose p = pose.last();
		for (int i = 0; i + 1 < points.length; i++) {
			int color = ARGB.colorFromFloat(Mth.clamp(alphas[i] * alphaScale, 0.0F, 1.0F),
				(rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
			buf.addVertex(p, points[i][0], points[i][1], points[i][2]).setColor(color).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(width);
			buf.addVertex(p, points[i + 1][0], points[i + 1][1], points[i + 1][2]).setColor(color).setNormal(p, 0.0F, 1.0F, 0.0F).setLineWidth(width);
		}
	}

	/** RGB-цвет по хуту 0..1 с альфой 0..1 (радужные следы). */
	public static int rgbFromHue(float hue, float alpha) {
		float h = (hue % 1.0F + 1.0F) % 1.0F * 6.0F;
		float c = 1.0F;
		float x = c * (1.0F - Math.abs(h % 2.0F - 1.0F));
		float r, g, b;
		if (h < 1.0F) { r = c; g = x; b = 0.0F; }
		else if (h < 2.0F) { r = x; g = c; b = 0.0F; }
		else if (h < 3.0F) { r = 0.0F; g = c; b = x; }
		else if (h < 4.0F) { r = 0.0F; g = x; b = c; }
		else if (h < 5.0F) { r = x; g = 0.0F; b = c; }
		else { r = c; g = 0.0F; b = x; }
		return ARGB.colorFromFloat(Mth.clamp(alpha, 0.0F, 1.0F), r, g, b);
	}

	/**
	 * Заливка параллелепипеда (по умолчанию блок 1x1x1 со смещением origin).
	 * Рисуется в формате POSITION_COLOR без отсечения граней.
	 */
	public static void box(PoseStack pose, VertexConsumer buf, AABB box, int color) {
		PoseStack.Pose p = pose.last();
		float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
		float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;

		// нижняя / верхняя
		quad(p, buf, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
		quad(p, buf, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, color);
		// север / юг
		quad(p, buf, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, color);
		quad(p, buf, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
		// запад / восток
		quad(p, buf, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color);
		quad(p, buf, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, color);
	}

	private static void quad(PoseStack.Pose p, VertexConsumer buf,
							 float ax, float ay, float az,
							 float bx, float by, float bz,
							 float cx, float cy, float cz,
							 float dx, float dy, float dz, int color) {
		buf.addVertex(p, ax, ay, az).setColor(color);
		buf.addVertex(p, bx, by, bz).setColor(color);
		buf.addVertex(p, cx, cy, cz).setColor(color);
		buf.addVertex(p, dx, dy, dz).setColor(color);
	}

	/** ARGB из RGB-цвета и альфы 0..1. */
	public static int argb(float alpha, int rgb) {
		return ARGB.colorFromFloat(alpha, (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
	}

	private RenderUtil() {
	}
}
