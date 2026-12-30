package com.targetvisuals.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Управление профилями настроек: default / low / balanced / visual.
 * Профили — отдельные JSON-файлы, активный профиль задаётся в главном конфиге.
 * Оптимизация (OPTIMIZE NOW) делает снимок текущих настроек, чтобы их можно было вернуть.
 */
public final class ConfigManager {

	private static final Logger LOGGER = LoggerFactory.getLogger("targetvisuals");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PROFILES_DIR =
			FabricLoader.getInstance().getConfigDir().resolve("targetvisuals-profiles");

	private static Config snapshot;

	public static final String PROFILE_DEFAULT = "default";
	public static final String PROFILE_LOW = "low";
	public static final String PROFILE_BALANCED = "balanced";
	public static final String PROFILE_VISUAL = "visual";

	private ConfigManager() {
	}

	public static List<String> profiles() {
		List<String> names = new ArrayList<>();
		names.add(PROFILE_DEFAULT);
		names.add(PROFILE_LOW);
		names.add(PROFILE_BALANCED);
		names.add(PROFILE_VISUAL);
		try {
			if (Files.exists(PROFILES_DIR)) {
				try (var stream = Files.list(PROFILES_DIR)) {
					stream.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(p -> {
						String name = p.getFileName().toString().substring(0, p.getFileName().toString().length() - 5);
						if (!names.contains(name)) {
							names.add(name);
						}
					});
				}
			}
		} catch (IOException ignored) {
			// Директория профилей не читается — базовые профили всё равно доступны.
		}
		return names;
	}

	public static boolean exists(String profile) {
		if (PROFILE_DEFAULT.equals(profile)) {
			return true;
		}
		return Files.exists(path(profile));
	}

	/** Применить профиль к активной конфигурации. */
	public static void applyProfile(String profile) {
		Config cfg = Config.get();
		if (PROFILE_DEFAULT.equals(profile)) {
			Config.reset();
			cfg.activeProfile = PROFILE_DEFAULT;
			Config.save();
			return;
		}
		Path file = path(profile);
		try {
			Config preset = null;
			if (Files.exists(file)) {
				preset = GSON.fromJson(Files.readString(file), Config.class);
			}
			if (preset == null) {
				preset = presetFor(profile);
				saveProfile(profile, preset);
			}
			applyTo(preset);
		} catch (Exception e) {
			LOGGER.warn("Не удалось применить профиль " + profile, e);
		}
		cfg.activeProfile = profile;
		Config.save();
	}

	private static Config presetFor(String profile) {
		switch (profile) {
			case PROFILE_LOW -> {
				return lowEndProfile();
			}
			case PROFILE_BALANCED -> {
				return balancedProfile();
			}
			case PROFILE_VISUAL -> {
				return visualQualityProfile();
			}
			default -> {
				return new Config();
			}
		}
	}

	private static void applyTo(Config source) {
		Config target = Config.get();
		target.hitMarker = source.hitMarker;
		target.hitMarkerSound = source.hitMarkerSound;
		target.hitMarkerColor = source.hitMarkerColor;
		target.attackSparks = source.attackSparks;
		target.sparkColor = source.sparkColor;
		target.hitEffectStyle = source.hitEffectStyle;
		target.critRing = source.critRing;
		target.critRingColor = source.critRingColor;
		target.damageNumbers = source.damageNumbers;
		target.damageNumberColor = source.damageNumberColor;
		target.killEffect = source.killEffect;
		target.killColor = source.killColor;
		target.totemGlow = source.totemGlow;
		target.blockBreakParticles = source.blockBreakParticles;
		target.blockBreakColor = source.blockBreakColor;

		target.customCrosshair = source.customCrosshair;
		target.crosshairStyle = source.crosshairStyle;
		target.crosshairSize = source.crosshairSize;
		target.crosshairColor = source.crosshairColor;
		target.crosshairOpacity = source.crosshairOpacity;
		target.crosshairDynamicGap = source.crosshairDynamicGap;
		target.armorHud = source.armorHud;
		target.playerTrail = source.playerTrail;
		target.playerTrailColor = source.playerTrailColor;

		target.jumpCircle = source.jumpCircle;
		target.jumpCircleColor = source.jumpCircleColor;
		target.jumpCircleStyle = source.jumpCircleStyle;
		target.jumpCircleSpeed = source.jumpCircleSpeed;
		target.landingRing = source.landingRing;
		target.landingRingColor = source.landingRingColor;
		target.sprintParticles = source.sprintParticles;
		target.sprintParticleColor = source.sprintParticleColor;
		target.footstepDust = source.footstepDust;
		target.projectileTrails = source.projectileTrails;
		target.trailColor = source.trailColor;
		target.trailStyle = source.trailStyle;
		target.selfHalo = source.selfHalo;
		target.haloColor = source.haloColor;
		target.haloSize = source.haloSize;
		target.selfHaloOpacity = source.selfHaloOpacity;
		target.blockOverlay = source.blockOverlay;
		target.blockFill = source.blockFill;
		target.blockOutlineColor = source.blockOutlineColor;
		target.blockFillColor = source.blockFillColor;
		target.blockOutlineWidth = source.blockOutlineWidth;
		target.particleDensity = source.particleDensity;
		target.fogDistance = source.fogDistance;

		target.noHurtCam = source.noHurtCam;
		target.fireOpacity = source.fireOpacity;
		target.waterOpacity = source.waterOpacity;
		target.portalOpacity = source.portalOpacity;
		target.nauseaOpacity = source.nauseaOpacity;
		target.hidePumpkin = source.hidePumpkin;
		target.zoomEnabled = source.zoomEnabled;
		target.zoomFactor = source.zoomFactor;
		target.zoomSmooth = source.zoomSmooth;

		copyHud(source.fps, target.fps);
		copyHud(source.cps, target.cps);
		copyHud(source.ping, target.ping);
		copyHud(source.coords, target.coords);
		copyHud(source.direction, target.direction);
		copyHud(source.keystrokes, target.keystrokes);
		copyHud(source.clock, target.clock);
		copyHud(source.ram, target.ram);
		copyHud(source.armor, target.armor);
		copyHud(source.target, target.target);
		target.targetStyle = source.targetStyle;

		target.watermark = source.watermark;
		target.watermarkStyle = source.watermarkStyle;
		target.watermarkScale = source.watermarkScale;
		target.watermarkOpacity = source.watermarkOpacity;
		target.watermarkColor = source.watermarkColor;
		target.watermarkX = source.watermarkX;
		target.watermarkY = source.watermarkY;
		target.watermarkFps = source.watermarkFps;
		target.watermarkPing = source.watermarkPing;
		target.watermarkVersion = source.watermarkVersion;

		target.speedLines = source.speedLines;
		target.speedLinesOpacity = source.speedLinesOpacity;
		target.damageFlash = source.damageFlash;
		target.damageFlashOpacity = source.damageFlashOpacity;
		target.lowHealthVignette = source.lowHealthVignette;
		target.lowHealthThreshold = source.lowHealthThreshold;
		target.lowHealthColor = source.lowHealthColor;
		target.infoHud = source.infoHud;
		target.infoFps = source.infoFps;
		target.infoPing = source.infoPing;
		target.infoCoords = source.infoCoords;
		target.infoTime = source.infoTime;
	}

	private static void copyHud(Config.HudCfg from, Config.HudCfg to) {
		to.enabled = from.enabled;
		to.scale = from.scale;
		to.opacity = from.opacity;
		to.color = from.color;
		to.x = from.x;
		to.y = from.y;
	}

	public static void saveProfile(String profile, Config source) {
		if (PROFILE_DEFAULT.equals(profile)) {
			return;
		}
		try {
			Files.createDirectories(PROFILES_DIR);
			Files.writeString(path(profile), GSON.toJson(source));
		} catch (IOException e) {
			LOGGER.warn("Не удалось сохранить профиль " + profile, e);
		}
	}

	private static Path path(String profile) {
		return PROFILES_DIR.resolve(profile + ".json");
	}

	private static Config currentSnapshot() {
		return GSON.fromJson(GSON.toJson(Config.get()), Config.class);
	}

	/** Снимок текущих настроек (для возврата после OPTIMIZE NOW). */
	public static void captureSnapshot() {
		snapshot = currentSnapshot();
	}

	public static boolean hasSnapshot() {
		return snapshot != null;
	}

	/** Восстановить настройки, взятые перед OPTIMIZE NOW. */
	public static boolean restoreSnapshot() {
		if (snapshot == null) {
			return false;
		}
		applyTo(snapshot);
		Config.get().activeProfile = PROFILE_DEFAULT;
		Config.save();
		snapshot = null;
		return true;
	}

	/** Профили оптимизации: реальные значения, без фиктивных флажков. */
	public static Config lowEndProfile() {
		Config c = new Config();
		c.particleDensity = 0.3F;
		c.jumpCircle = false;
		c.landingRing = false;
		c.sprintParticles = false;
		c.footstepDust = false;
		c.projectileTrails = false;
		c.selfHalo = false;
		c.attackSparks = false;
		c.killEffect = false;
		c.blockBreakParticles = false;
		c.speedLines = false;
		c.damageFlash = false;
		c.lowHealthVignette = false;
		c.critRing = false;
		c.zoomSmooth = false;
		c.fps.enabled = true;
		c.cps.enabled = false;
		c.keystrokes.enabled = false;
		c.ram.enabled = false;
		return c;
	}

	public static Config balancedProfile() {
		Config c = new Config();
		c.particleDensity = 0.65F;
		c.jumpCircle = true;
		c.landingRing = false;
		c.sprintParticles = true;
		c.footstepDust = true;
		c.projectileTrails = true;
		c.selfHalo = false;
		c.attackSparks = true;
		c.killEffect = true;
		c.blockBreakParticles = false;
		c.speedLines = true;
		c.damageFlash = true;
		c.lowHealthVignette = true;
		c.critRing = true;
		c.zoomSmooth = true;
		return c;
	}

	public static Config visualQualityProfile() {
		Config c = new Config();
		c.particleDensity = 1.0F;
		c.jumpCircle = true;
		c.jumpCircleStyle = Config.JumpCircleStyle.PARTICLE;
		c.landingRing = true;
		c.sprintParticles = true;
		c.footstepDust = true;
		c.projectileTrails = true;
		c.trailStyle = Config.TrailStyle.GLOW;
		c.selfHalo = true;
		c.attackSparks = true;
		c.killEffect = true;
		c.blockBreakParticles = true;
		c.speedLines = true;
		c.speedLinesOpacity = 0.7F;
		c.damageFlash = true;
		c.lowHealthVignette = true;
		c.critRing = true;
		c.watermark = true;
		c.watermarkStyle = Config.WatermarkStyle.PREMIUM;
		return c;
	}
}
