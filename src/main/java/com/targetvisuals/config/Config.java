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
 * Все настройки TargetVisuals 2.0. Хранятся в config/targetvisuals.json (GSON).
 * Значения по умолчанию подобраны так, чтобы клиент выглядел хорошо сразу после установки.
 */
public final class Config {

	public enum JumpCircleStyle { CIRCLE, DOUBLE, SPIRAL, PARTICLE }
	public enum CrosshairStyle { CROSS, DOT, CIRCLE, COMPACT }
	public enum HitEffectStyle { BURST, RING, UPWARD }
	public enum TrailStyle { LINE, GLOW, RAINBOW }
	public enum WatermarkStyle { MINIMAL, GLASS, PREMIUM, COMPACT }
	public enum TargetStyle { CLASSIC, MODERN, COMPACT }

	/** Настройки одного HUD-элемента: вкл/выкл, масштаб, прозрачность, цвет, позиция. */
	public static class HudCfg {
		public boolean enabled = true;
		public float scale = 1.0F;
		public float opacity = 1.0F;
		public int color = 0xFF9BE8FF;
		public int x;
		public int y;

		public HudCfg() {
		}

		public HudCfg(boolean enabled, float scale, float opacity, int color, int x, int y) {
			this.enabled = enabled;
			this.scale = scale;
			this.opacity = opacity;
			this.color = color;
			this.x = x;
			this.y = y;
		}
	}

	private static final Logger LOGGER = LoggerFactory.getLogger("targetvisuals");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("targetvisuals.json");

	private static Config instance = new Config();

	// ---------- Бой (Combat Visuals) ----------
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
	public boolean totemGlow = true;
	public boolean blockBreakParticles = true;
	public int blockBreakColor = 0xFFC8C8E0;

	// ---------- Игрок (Player) ----------
	public boolean customCrosshair = true;
	public CrosshairStyle crosshairStyle = CrosshairStyle.CROSS;
	public float crosshairSize = 4.0F;
	public int crosshairColor = 0xFFFFFFFF;
	public float crosshairOpacity = 1.0F;
	public boolean crosshairDynamicGap = true;
	public boolean armorHud = true;
	public boolean playerTrail = true;
	public int playerTrailColor = 0xFF9BE8FF;

	// ---------- Мир (World) ----------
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
	/** Множитель плотности частиц (0.2 — редкие, 1.0 — нормальные). */
	public float particleDensity = 1.0F;
	/** Множитель дистанции тумана (1.0 — ванильная). */
	public float fogDistance = 1.0F;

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
	public HudCfg fps = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, 6, 4);
	public HudCfg cps = new HudCfg(false, 1.0F, 1.0F, 0xFF9BE8FF, 6, 20);
	public HudCfg ping = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, 6, 36);
	public HudCfg coords = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, 6, 52);
	public HudCfg direction = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, 6, 68);
	public HudCfg keystrokes = new HudCfg(false, 1.0F, 1.0F, 0xFFC8A8FF, 6, 84);
	public HudCfg clock = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, 6, 100);
	public HudCfg ram = new HudCfg(false, 1.0F, 1.0F, 0xFF9BE8FF, 6, 116);
	public HudCfg armor = new HudCfg(true, 1.0F, 1.0F, 0xFF9BE8FF, -1, 4);
	public HudCfg target = new HudCfg(true, 1.0F, 1.0F, 0xFFFF5555, -1, -1);
	public TargetStyle targetStyle = TargetStyle.MODERN;

	// ---------- Watermark ----------
	public boolean watermark = true;
	public WatermarkStyle watermarkStyle = WatermarkStyle.GLASS;
	public float watermarkScale = 1.0F;
	public float watermarkOpacity = 0.85F;
	public int watermarkColor = 0xFFC8A8FF;
	public int watermarkX = -1;
	public int watermarkY = -1;
	public boolean watermarkFps = true;
	public boolean watermarkPing = true;
	public boolean watermarkVersion = true;

	// ---------- Эффекты (Effects) ----------
	public boolean speedLines = true;
	public float speedLinesOpacity = 0.5F;
	public boolean damageFlash = true;
	public float damageFlashOpacity = 0.35F;
	public boolean lowHealthVignette = true;
	public int lowHealthThreshold = 6;
	public int lowHealthColor = 0xFFD02020;
	public boolean infoHud = false;
	public boolean infoFps = true;
	public boolean infoPing = true;
	public boolean infoCoords = true;
	public boolean infoTime = true;

	// ---------- Оптимизация (Optimization) ----------
	/** Имя активного профиля: default / low / balanced / visual. */
	public String activeProfile = "default";

	Config() {
	}

	public static Config get() {
		return instance;
	}

	/** Поиск конфига HUD-элемента по id (fps, cps, ping, coords, direction,
	 *  keystrokes, clock, ram, armor, target). */
	public HudCfg hudOf(String id) {
		return switch (id) {
			case "fps" -> fps;
			case "cps" -> cps;
			case "ping" -> ping;
			case "coords" -> coords;
			case "direction" -> direction;
			case "keystrokes" -> keystrokes;
			case "clock" -> clock;
			case "ram" -> ram;
			case "armor" -> armor;
			case "target" -> target;
			default -> null;
		};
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
			LOGGER.warn("Конфиг TargetVisuals повреждён, используются значения по умолчанию", e);
			try {
				Path backup = FILE.resolveSibling("targetvisuals.json.broken");
				if (Files.exists(FILE)) {
					Files.copy(FILE, backup);
				}
			} catch (IOException ignored) {
				// Не критично — просто сбросьте настройки.
			}
			instance = new Config();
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
