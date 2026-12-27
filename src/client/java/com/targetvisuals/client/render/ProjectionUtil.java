package com.targetvisuals.client.render;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/**
 * Проекция мировых координат в координаты экрана.
 * Использует те же JOML-матрицы, что ванильный GameRenderer при рендеринге:
 * проекция по текущему FOV и обратная вращение камеры.
 * Только для косметического позиционирования (повреждённые числа).
 */
public final class ProjectionUtil {

	private ProjectionUtil() {
	}

	/**
	 * Цветной экранные координаты точки (world) в пикселях (0..guiWidth/0..guiHeight).
	 * Возвращает null, если точка не видна (за камерой, за пределами экрана или дальше фосфора).
	 */
	public static float[] project(double wx, double wy, double wz) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer == null) {
			return null;
		}
		Camera camera = mc.gameRenderer.getMainCamera();
		GameRenderer renderer = mc.gameRenderer;

		float fov = ((Integer) mc.options.fov().get()).floatValue();
		if (fov <= 0.0F) {
			fov = 70.0F;
		}

		Vector3f p = new Vector3f((float) wx, (float) wy, (float) wz);

		Quaternionf inverse = camera.rotation().conjugate(new Quaternionf());
		Matrix4f view = new Matrix4f()
			.translate((float) -camera.position().x(), (float) -camera.position().y(), (float) -camera.position().z())
			.rotate(inverse);
		view.transformPosition(p);

		Matrix4f projection = renderer.getProjectionMatrix(fov);
		projection.transformPosition(p);

		// Плоскость проекции: x и y в [-1, 1], z (глубина) в [-1, 1].
		if (p.z < -1.0F || p.z > 1.0F) {
			return null;
		}
		float ndcX = p.x * 0.5F + 0.5F;
		float ndcY = p.y * 0.5F + 0.5F;
		if (ndcX < -0.05F || ndcX > 1.05F || ndcY < -0.05F || ndcY > 1.05F) {
			return null;
		}

		return new float[] {
			ndcX * mc.getWindow().getGuiScaledWidth(),
			(1.0F - ndcY) * mc.getWindow().getGuiScaledHeight()
		};
	}
}
