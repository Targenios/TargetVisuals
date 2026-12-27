package com.targetvisuals.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Все настройки мода. Хранятся в config/targetvisuals.json (GSON).
 * Значения по умолчанию подобраны так, чтобы мод выглядел хорошо сразу после установки.
 */
public final class Config {

	public enum JumpCircleStyle { CIRCLE, DOUBLE, SPIRAL, PARTICLE }

	public enum CrosshairStyle { CROSS, DOT, CIRCLE }

	public enum HitEffectStyle { BURST, RING, UPWARD }

	public enum TrailStyle { LINE, GLOW, RAINBOW }

	public enum WatermarkPosition { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

	private static final Logger LOGGER = LoggerFactory.getLogger("targetvisuals");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("targetvisuals.json");

	private static Config instance = new Config();

	// ---------- Бой ----------
	public boolean hitMarker = true;
	public boolean hitMarkerSound = true;
	public int hitMarkerColor = 0xFFFF5555;
	public boolean attackSparks = true;
	public int sparkColor = 0xFF66E0FF;
	public HitEffectStyle hitEffectStyle = HitEffectStyle.RING;
	public boolean critRing = true;
	public int critRingColor = 0xFFFFAA44;
	public boolean damageNumbers = true;
	public int damageNumberColor = 0xFFFFFFFF;
	public boolean killEffect = true;
	public int killColor = 0xFFE0FF66;
	public boolean targetHud = true;
	public boolean blockBreakParticles = true;
	public int blockBreakColor = 0xFFC8C8E0;

	// ---------- Мир ----------
	public boolean jumpCircle = true;
	public int jumpCircleColor = 0xFF3CE0FF;
	public JumpCircleStyle jumpCircleStyle = JumpCircleStyle.DOUBLE;
	public float jumpCircleSpeed = 1.0F;
	public boolean landingRing = true;
	public int landingRingColor = 0xFFFFFFFF;
	public boolean sprintParticles = true;
	public int sprintParticleColor = 0xFF9BE8FF;
	public boolean footstepDust = true;
	public boolean projectileTrails = true;
	public int trailColor = 0xFF7FF0FF;
	public TrailStyle trailStyle = TrailStyle.LINE;
	public boolean selfHalo = false;
	public int haloColor = 0xFF9BE8FF;
	public float haloSize = 1.0F;
	public float selfHaloOpacity = 0.9F;
	public boolean blockOverlay = true;
	public boolean blockFill = true;
	public int blockOutlineColor = 0xFF3CE0FF;
	public int blockFillColor = 0x403CE0FF;
	public float blockOutlineWidth = 2.0F;

	// ---------- Экран и камера ----------
	public boolean noHurtCam = false;
	public float fireOpacity = 1.0F;
	public float waterOpacity = 1.0F;
	public float portalOpacity = 1.0F;
	public float nauseaOpacity = 1.0F;
	public boolean hidePumpkin = true;
	public boolean zoomEnabled = true;
	public float zoomFactor = 3.0F;
	public boolean zoomSmooth = true;

	// ---------- HUD ----------
	public boolean speedLines = true;
	public float speedLinesOpacity = 0.5F;
	public boolean watermark = true;
	public WatermarkPosition watermarkPosition = WatermarkPosition.TOP_RIGHT;
	public boolean watermarkFps = true;
	public boolean watermarkPing = true;
	public float watermarkOpacity = 0.8F;
	public boolean watermarkGlow = true;
	public boolean statusBar = true;
	public boolean potionStatus = true;
	public boolean infoHud = false;
	public boolean infoFps = true;
	public boolean infoPing = true;
	public boolean infoCoords = true;
	public boolean infoTime = true;
	public boolean armorHud = true;
	public boolean damageFlash = true;
	public float damageFlashOpacity = 0.35F;
	public boolean lowHealthVignette = true;
	public int lowHealthThreshold = 6;
	public int lowHealthColor = 0xFFD02020;

	// ---------- Прицел ----------
	public boolean customCrosshair = false;
	public CrosshairStyle crosshairStyle = CrosshairStyle.CROSS;
	public float crosshairSize = 4.0F;
	public boolean crosshairDynamicGap = true;

	private Config() {
	}

	public static Config get() {
		return instance;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
				if (loaded != null) {
					instance = loaded;
				}
			}
		} catch (Exception e) {
			LOGGER.warn("Не удалось загрузить конфиг TargetVisuals, используются значения по умолчанию", e);
		}
		save();
	}

	public static void save() {
		try {
			Path parent = FILE.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			LOGGER.warn("Не удалось сохранить конфиг TargetVisuals", e);
		}
	}

	public static void reset() {
		instance = new Config();
		save();
	}
}
