package com.astra.studio.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.fun.CritEffects;
import com.astra.studio.fun.KillEffects;
import com.astra.studio.fun.WalkTrail;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.online.NameFx;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModConfig {
   static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final int PROFILE_SLOTS = 3;
   public static final int MAX_PROFILES = 20;
   public static final String[] HAND_FIELDS = new String[]{
      "itemSizes",
      "itemOpacity",
      "groundItemSize",
      "groundItemSizes",
      "handX",
      "handY",
      "handZ",
      "handSize",
      "glintStrength",
      "glintColors",
      "blastGlint",
      "protGlint",
      "swingStyle",
      "swingSpeed",
      "swingSwords",
      "swingAxes",
      "swingMace",
      "swingTools",
      "swingOther",
      "itemGlowOn",
      "itemGlowColor",
      "itemGlowRainbow",
      "items3d"
   };
   public static final String[] PVP_FIELDS = new String[]{
      "hitColor",
      "hitTint",
      "hitTarget",
      "hitRainbow",
      "hitFade",
      "hitSelf",
      "muteAttackSounds",
      "muteHurtSounds",
      "crystalGlowOn",
      "crystalGlow",
      "trimGlowOn",
      "trimGlow"
   };
   public static final String[] SCREEN_FIELDS = new String[]{
      "zoomEnabled",
      "zoomLevel",
      "zoomSmooth",
      "zoomScroll",
      "zoomToggle",
      "zoomCinematic",
      "crosshairSize",
      "crosshairColored",
      "crosshairColor",
      "crosshairRainbow",
      "crosshairOpacity",
      "crosshairTarget",
      "crosshairTargetMode",
      "crosshairTargetColor",
      "crosshairTargetRainbow",
      "crosshairTargetPlayers",
      "hiddenParticles",
      "fullbright",
      "fullbrightStrength",
      "hideWeather",
      "timeMode",
      "fireHeight",
      "fireOpacity",
      "ancientOn",
      "ancientColor",
      "ancientStrength",
      "ttOn",
      "ttName",
      "ttCustom",
      "ttText",
      "ttFont",
      "ttBackground",
      "ttColor",
      "ttRainbow",
      "ttScale",
      "ttHeight",
      "ttGradient",
      "ttColor2",
      "ttShimmer"
   };
   public static final String[] GENERAL_FIELDS = new String[]{"animations", "sounds", "pauseGame"};
   private static final Set<String> KEEP_ON_RESET = Set.of(
      "profiles",
      "profileCount",
      "favorites",
      "archived",
      "language",
      "activeStyles",
      "cosmeticsOn",
      "cosmeticHead",
      "cosmeticFace",
      "cosmeticBack",
      "cosmeticAura",
      "auraIntensity",
      "cosmeticColors",
      "cosmeticHeights",
      "wingLeft",
      "wingRight",
      "wingSync",
      "shareSettings",
      "cosmeticTail",
      "cosmeticPet",
      "cosmeticHidden",
      "cosmeticPet2",
      "cosmeticFavorites",
      "cosmeticSizes",
      "petHats",
      "petExtras",
      "petBaby",
      "petNames",
      "goldPets",
      "friendsRead",
      "appleSplitDone",
      "allOffDone",
      "tourDone",
      "pocketOn",
      "pocketName",
      "pocketPose",
      "pocketLeft",
      "pocketSize",
      "badgeAuto",
      "badgeColor",
      "badgeRainbow",
      "badgeSize",
      "badgeStyle",
      "ttShared",
      "badgeRole",
      "roleSignOn",
      "roleSignSize",
      "nameFx",
      "nameFxColor1",
      "nameFxColor2",
      "ownCape",
      "ownCapeFx",
      "ownWings",
      "idleThroneColor"
   );
   public String language = "en";
   public float menuSize = 0.45F;
   public ModConfig.Look look = ModConfig.Look.FLAT;
   public int accentA = -7035976;
   public int accentB = -920071;
   public float panelOpacity = 0.2F;
   public String background = "";
   public float darken = 0.0F;
   public Map<String, Float> itemSizes = new LinkedHashMap<>();
   public Map<String, Float> itemOpacity = new LinkedHashMap<>();
   public List<String> hiddenParticles = new ArrayList<>();
   public float totemPopSize = 1.0F;
   public boolean totemSteady = false;
   public String decoParticle = "";
   public float decoAmount = 0.5F;
   public float decoSpeed = 1.0F;
   public float decoSize = 1.0F;
   public float decoWind = 0.0F;
   public float decoOpacity = 0.85F;
   public List<ModConfig.Sticker> decoStickers = new ArrayList<>();
   public boolean totemRingsOn = false;
   public int totemRingMode = 0;
   public boolean totemRingMaceOnly = false;
   public int totemRingColor = -47660;
   public boolean totemRingRainbow = false;
   public int totemRingAmount = 3;
   public float totemRingSpacing = 0.5F;
   public float totemRingSpeed = 1.0F;
   public float totemRingStartSize = 0.3F;
   public float totemRingMaxSize = 2.5F;
   public float totemRingDuration = 2.0F;
   public boolean totemRingGlow = true;
   public float totemRingHeight = 0.0F;
   public float totemRingVSpacing = 0.0F;
   public float totemRingRise = 0.0F;
   public float groundItemSize = 1.0F;
   public Map<String, Float> groundItemSizes = new LinkedHashMap<>();
   public float shieldSize = 1.0F;
   public float totemSize = 1.0F;
   public float gappleSize = 1.0F;
   public float pearlSize = 1.0F;
   public float glintStrength = 1.0F;
   public Map<String, String> glintColors = new LinkedHashMap<>();
   public int glintColor = -1;
   public boolean glintRainbow = false;
   public String blastGlint = "";
   public String protGlint = "";
   public boolean crystalGlowOn = false;
   public float crystalGlow = 1.0F;
   public ModConfig.SwingStyle swingStyle = ModConfig.SwingStyle.DEFAULT;
   public float swingSpeed = 1.0F;
   public boolean swingSwords = true;
   public boolean swingAxes = true;
   public boolean swingMace = true;
   public boolean swingTools = true;
   public boolean swingOther = true;
   public int katanaColor = -12747777;
   public int hitColor = -65536;
   public float hitTint = 0.3F;
   public ModConfig.HitTarget hitTarget = ModConfig.HitTarget.ALL;
   public boolean hitRainbow = false;
   public boolean hitFade = false;
   public boolean hitSelf = true;
   public boolean zoomEnabled = false;
   public float zoomLevel = 4.0F;
   public boolean zoomSmooth = true;
   public boolean zoomScroll = true;
   public boolean zoomToggle = false;
   public boolean zoomCinematic = false;
   public float handX = 0.0F;
   public float handY = 0.0F;
   public float handZ = 0.0F;
   public float handSize = 1.0F;
   public boolean muteAttackSounds = false;
   public boolean muteHurtSounds = false;
   public Map<String, String> soundStyles = new LinkedHashMap<>();
   public Map<String, Float> soundVolumes = new LinkedHashMap<>();
   public List<String> soundKeepMinecraft = new ArrayList<>();
   public boolean fullbright = false;
   public float fullbrightStrength = 1.0F;
   public boolean hideWeather = false;
   public ModConfig.TimeMode timeMode = ModConfig.TimeMode.NORMAL;
   public float crosshairSize = 1.0F;
   public boolean crosshairColored = false;
   public int crosshairColor = -1;
   public boolean crosshairRainbow = false;
   public float crosshairOpacity = 1.0F;
   public boolean crosshairTarget = false;
   public ModConfig.TargetMode crosshairTargetMode = ModConfig.TargetMode.BOTH;
   public int crosshairTargetColor = -65536;
   public boolean crosshairTargetRainbow = false;
   public boolean crosshairTargetPlayers = false;
   public boolean ancientOn = false;
   public int ancientColor = -53714;
   public float ancientStrength = 1.0F;
   public boolean trimGlowOn = false;
   public float trimGlow = 2.0F;
   public boolean ttOn = false;
   public String ttName = "";
   public boolean ttCustom = false;
   public String ttText = "";
   public boolean ttShared = false;
   public String ttFont = "minecraft";
   public String ttBackground = "dark";
   public int ttColor = -41035;
   public boolean ttRainbow = false;
   public float ttScale = 0.8F;
   public float ttHeight = 0.0F;
   public boolean ttGradient = false;
   public int ttColor2 = -8626945;
   public boolean ttShimmer = false;
   public boolean ownNametag = false;
   public boolean killstreakOn = false;
   public int killstreakGold = 3;
   public int killstreakRed = 5;
   public int killstreakRainbow = 10;
   public boolean killstreakMobs = false;
   public boolean killstreakCrystal = true;
   public boolean killstreakFire = true;
   public boolean killstreakBanner = true;
   public boolean hitboxColorOn = false;
   public int hitboxColor = -65536;
   public boolean hitboxRainbow = false;
   public boolean hitboxEyeLine = true;
   public boolean hitboxViewArrow = true;
   public List<String> hitboxOff = new ArrayList<>();
   public boolean cobwebFrameOn = false;
   public int cobwebFrameColor = -1;
   public boolean cobwebFrameRainbow = false;
   public float cobwebFrameThickness = 1.0F;
   public boolean cobwebFrameGlow = false;
   public boolean auroraOn = false;
   public int auroraColorMode = 3;
   public int auroraColorA = -13893752;
   public int auroraColorB = -5222913;
   public float auroraBrightness = 0.7F;
   public float auroraSpeed = 1.0F;
   public float auroraSize = 1.0F;
   public float auroraHeight = 0.5F;
   public int auroraBands = 3;
   public boolean auroraNightOnly = true;
   public boolean auroraEverywhere = false;
   public int auroraStyle = 0;
   public boolean realSkyOn = false;
   public float realSkyStars = 1.0F;
   public float realSkyBrightness = 1.0F;
   public boolean realSkyMilkyWay = true;
   public boolean realSkyTwinkle = true;
   public boolean realSkyColors = true;
   public boolean realSkySun = true;
   public boolean realSkyMoon = true;
   public boolean realSkyClouds = false;
   public boolean realSkyAutoClouds = true;
   public float realSkyCloudAmount = 0.5F;
   public boolean realSkyLighting = true;
   public boolean groundItemShadow = true;
   public boolean items3d = false;
   public boolean noFog = false;
   public boolean clearWater = false;
   public boolean clearLava = false;
   public boolean smoothHotbar = false;
   public float smoothHotbarSpeed = 0.5F;
   public boolean noDeathAnim = false;
   public float deathRedSeconds = 0.5F;
   public boolean noDeathAnimMobs = false;
   public boolean deathGhostOn = false;
   public boolean killEffectOn = false;
   public String killEffect = "lightning";
   public boolean killEffectMobs = false;
   public boolean killEffectSound = true;
   public boolean killEffectTint = false;
   public int killEffectColor = 5042400;
   public boolean killEffectRainbow = false;
   public boolean killEffectRandom = false;
   public boolean killEffectRandomFavs = false;
   public List<String> killEffectFavs = new ArrayList<>();
   public boolean killEffectMobOwn = false;
   public String killEffectMob = "smoke";
   public boolean killEffectStreak = false;
   public boolean killEffectPreview = false;
   public boolean killEffectSized = false;
   public float killEffectSize = 1.0F;
   public boolean killSoundOn = false;
   public String killSound = "levelup";
   public float killSoundVolume = 0.6F;
   public float killSoundPitch = 1.0F;
   public boolean killSoundMobs = false;
   public boolean autoImportPacks = false;
   public boolean snowColorOn = false;
   public int snowColor = -7350017;
   public boolean grassColorOn = false;
   public int grassColor = -10499270;
   public boolean critEffectOn = false;
   public String critStyle = "sparks";
   public float critAmount = 1.5F;
   public int critColor = -10166;
   public boolean critRainbow = false;
   public boolean critEveryHit = false;
   public boolean critOnlyMine = true;
   public boolean critSound = false;
   public boolean critPopup = true;
   public boolean colorGradeOn = false;
   public float colorHue = 0.0F;
   public float colorSaturation = 1.0F;
   public float colorBrightness = 1.0F;
   public float colorContrast = 1.0F;
   public boolean hideOwnArmor = false;
   public boolean shieldTint = false;
   public boolean shieldTintOthers = true;
   public int shieldReadyColor = -9633924;
   public int shieldBlockedColor = -42406;
   public float shieldOthersSeconds = 5.0F;
   public List<String> hiddenHud = new ArrayList<>();
   public List<String> hiddenMenu = new ArrayList<>();
   public boolean quietReload = true;
   public boolean reloadIndicator = true;
   public boolean loadingCustom = false;
   public int loadingColor = 1315356;
   public String loadingImage = "";
   public String skySunImage = "";
   public String skyMoonImage = "";
   public boolean loadingLogo = true;
   public float loadingDarken = 0.2F;
   public boolean skyHideClouds = true;
   public boolean skyDayNight = false;
   public String skyNight = "";
   public boolean skyHd = true;
   public boolean shareSettings = false;
   public String dockMode = "title";
   public boolean dockFreeVertical = false;
   public float dockFreeX = 0.5F;
   public float dockFreeY = 0.04F;
   public int dockSize = 20;
   public int dockGap = 0;
   public String dockBackground = "none";
   public float dockOpacity = 1.0F;
   public boolean dockNames = false;
   public boolean dockCounts = false;
   public boolean autoTextOn = false;
   public List<ModConfig.AutoTextEntry> autoTexts = new ArrayList<>();
   public boolean antiLeak = false;
   public boolean glowOres = false;
   public int glowOreLevel = 4;
   public List<String> glowOreOff = new ArrayList<>();
   public boolean blockOverlayOn = false;
   public int blockOverlayColor = -1;
   public boolean blockOverlayRainbow = false;
   public float blockOverlayThickness = 1.0F;
   public float blockOverlayFill = 0.15F;
   public String cosmeticAura = "";
   public float auraIntensity = 1.0F;
   public boolean autoMatchOn = false;
   public boolean autoMatchArmor = true;
   public boolean autoMatchExtras = false;
   public boolean fpsCheckOn = false;
   public String fpsCheckPc = "auto";
   public boolean fpsSaver = false;
   public List<String> fpsSaverKeep = new ArrayList<>(List.of("cosmetics"));
   public boolean fpsBooster = false;
   public boolean nickOn = false;
   public String nickName = "";
   public boolean mediaOn = false;
   public String mediaStyle = "card";
   public boolean mediaShowCover = true;
   public boolean mediaShowTitle = true;
   public boolean mediaShowArtist = true;
   public boolean mediaShowProgress = true;
   public boolean mediaShowTime = true;
   public boolean mediaShowApp = false;
   public boolean mediaShowState = true;
   public int mediaColor = -14829228;
   public boolean mediaRainbow = false;
   public boolean mediaCoverColor = true;
   public int mediaTextColor = -1;
   public String mediaBackground = "dark";
   public float mediaOpacity = 0.8F;
   public float mediaScale = 1.0F;
   public float mediaX = 0.01F;
   public float mediaY = 0.02F;
   public boolean mediaHidePaused = false;
   public boolean pauseMusicOn = false;
   public boolean pauseMusicLyrics = true;
   public boolean pauseMusicRight = false;
   public boolean pauseMusicHideIdle = false;
   public float pauseMusicScale = 1.0F;
   public boolean mediaOnlySpotify = false;
   public boolean mediaScroll = true;
   public boolean lyricsOn = false;
   public String lyricsColors = "aurora";
   public String lyricsFont = "clean";
   public float lyricsGlow = 0.7F;
   public boolean lyricsShadow = true;
   public boolean lyricsOutline = false;
   public float lyricsOpacity = 1.0F;
   public int lyricsPast = 1;
   public int lyricsNext = 2;
   public float lyricsOthersAlpha = 0.45F;
   public String lyricsAnimation = "slide";
   public float lyricsSize = 1.0F;
   public float lyricsYaw = 0.0F;
   public float lyricsPitch = 18.0F;
   public float lyricsDistance = 24.0F;
   public String lyricsFollow = "smooth";
   public float lyricsWorldYaw = 0.0F;
   public boolean lyricsThroughBlocks = true;
   public boolean lyricsHidePaused = false;
   public boolean lyricsKaraoke = true;
   public boolean lyricsWallLight = true;
   public boolean lyricsWallFixed = true;
   public float lyricsOffset = 0.2F;
   public boolean lyricsWords = true;
   public String lyricsWordFont = "auto";
   public boolean lyricsBar = true;
   public float lyricsBarX = 0.5F;
   public float lyricsBarY = 0.0F;
   public float lyricsBarScale = 1.0F;
   public int lyricsBarWidth = 280;
   public int lyricsBarColor = -37941;
   public boolean lyricsBarRainbow = false;
   public boolean lyricsBarCoverColor = false;
   public int lyricsBarTextColor = -1;
   public String lyricsBarBackground = "menu";
   public float lyricsBarOpacity = 0.9F;
   public boolean lyricsBarStripe = true;
   public boolean lyricsBarLine = true;
   public boolean lyricsBarUnderline = true;
   public boolean lyricsWorld = true;
   public float lyricsFade = 3.2F;
   public boolean breakColorOn = false;
   public int breakColor = -45136;
   public boolean cleanPvp = false;
   public boolean bassBoostOn = false;
   public float bassBoost = 0.5F;
   public String bassBoostSounds = "hit,hurt,explosion,mace";
   public boolean itemGlowOn = false;
   public int itemGlowColor = -1;
   public boolean itemGlowRainbow = false;
   public float fireHeight = 1.0F;
   public float fireOpacity = 0.9F;
   public List<String> favorites = new ArrayList<>();
   public List<String> recentStyles = new ArrayList<>();
   public static final int RECENT_LIMIT = 300;
   public List<String> archived = new ArrayList<>();
   public boolean animations = true;
   public boolean sounds = true;
   public boolean pauseGame = true;
   public Map<String, List<String>> profiles = new LinkedHashMap<>();
   public int profileCount = 3;
   public Map<String, String> profileNames = new LinkedHashMap<>();
   public List<String> activeStyles = new ArrayList<>();
   public boolean cosmeticsOn = true;
   public String cosmeticHead = "";
   public String cosmeticFace = "";
   public String cosmeticBack = "";
   public Map<String, Integer> cosmeticColors = new LinkedHashMap<>();
   public Map<String, Float> cosmeticHeights = new LinkedHashMap<>();
   public Map<String, Float> wingLeft = new LinkedHashMap<>();
   public Map<String, Float> wingRight = new LinkedHashMap<>();
   public List<String> wingSync = new ArrayList<>();
   public String cosmeticTail = "";
   public String cosmeticPet = "";
   public String cosmeticPet2 = "";
   public List<String> cosmeticFavorites = new ArrayList<>();
   public Map<String, Float> cosmeticSizes = new LinkedHashMap<>();
   public Map<String, String> petHats = new LinkedHashMap<>();
   public boolean petPremiumHats = false;
   public boolean petTwoItems = false;
   public Map<String, String> petExtras = new LinkedHashMap<>();
   public boolean petCopyFirst = false;
   public Map<String, Integer> petBaby = new LinkedHashMap<>();
   public Map<String, String> petNames = new LinkedHashMap<>();
   public Set<String> goldPets = new LinkedHashSet<>();
   public Map<String, Long> friendsRead = new LinkedHashMap<>();
   public boolean friendNotes = false;
   public List<String> cosmeticHidden = new ArrayList<>();
   public boolean onlineCosmetics = true;
   public boolean seeOthersCosmetics = true;
   public boolean seeOthersText = true;
   public boolean badgeAuto = true;
   public int badgeColor = -1;
   public boolean badgeRainbow = false;
   public int badgeSize = 1;
   public int badgeStyle = 0;
   public String badgeRole = "";
   public boolean roleSignOn = false;
   public float roleSignSize = 1.0F;
   public int nameFx = 0;
   public int nameFxColor1 = -41054;
   public int nameFxColor2 = -10499841;
   public boolean petRide = false;
   public boolean petRiding = false;
   public boolean idleThrone = false;
   public int idleThroneSeconds = 10;
   public int idleThroneColor = -7350017;
   public boolean groupEmotes = false;
   public boolean groupHint = false;
   public String ownCape = "";
   public int ownCapeFx = 0;
   public String ownWings = "0.1.1.ff5fa2.5fc8ff.ffffff";
   public boolean capePhysics = true;
   public float capePhysicsStrength = 1.0F;
   public boolean capeSideSway = false;
   public boolean capeHideElytra = true;
   public boolean wingJump = true;
   public boolean backWeaponOn = false;
   public boolean backWeaponSecond = false;
   public boolean backWeaponWithCape = false;
   public boolean pauseFigureOn = false;
   public boolean pauseFigureSpin = true;
   public boolean pauseFigureCosmetics = true;
   public boolean petReact = true;
   public int petSleepSeconds = 30;
   public boolean petFirstPerson = true;
   public String walkTrail = "";
   public boolean tourDone = false;
   public boolean tourVoice = false;
   public String hubCategory = "PvP";
   public String hubStyle = "new";
   public int cornerStyle = 2;
   public int cardColor = -1;
   public float cardOpacity = 1.0F;
   public int cardSize = 1;
   public int cardColumns = 2;
   public boolean cardDescriptions = true;
   public boolean cardUppercase = true;
   public boolean cardNewBadge = true;
   public boolean glassOn = true;
   public float glassStrength = 0.5F;
   public String clickSound = "pop";
   public float clickVolume = 1.0F;
   public float clickPitch = 2.0F;
   public boolean appleSplitDone = false;
   public boolean allOffDone = false;
   public static final String[] START_OFF = new String[]{
      "backWeaponOn",
      "totemSteady",
      "totemRingsOn",
      "crystalGlowOn",
      "zoomEnabled",
      "smoothHotbar",
      "autoMatchOn",
      "fpsCheckOn",
      "autoImportPacks",
      "pauseMusicOn",
      "pauseFigureOn",
      "coverCapeOn",
      "chatStack",
      "roleSignOn",
      "tourVoice"
   };
   public boolean chatStack = false;
   public boolean petShoulder = false;
   public boolean pocketOn = false;
   public String pocketName = "";
   public String pocketPose = "shoulder";
   public boolean pocketLeft = true;
   public float pocketSize = 0.32F;
   public boolean petShake = true;
   public boolean petRunAhead = true;
   public boolean petSniff = true;
   public boolean coverCapeOn = false;
   public boolean coverCapeOnlyPlaying = true;
   public boolean coverCapeText = true;
   public Map<String, int[]> windowOffsets = new LinkedHashMap<>();
   private static ModConfig instance;

   public static Path stickersDir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("stickers");
   }

   public static ModConfig get() {
      if (instance == null) {
         instance = load();
      } else if (AccountCosmetics.stale()) {
         // another account is signed in: its own cosmetics
         AccountCosmetics.apply(instance);
      }

      return instance;
   }

   public static ModConfig reload() {
      instance = load();
      return instance;
   }

   public static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax.json");
   }

   public static Path backgroundsDir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("backgrounds");
   }

   private static ModConfig load() {
      ModConfig c = loadFiles();
      AccountCosmetics.apply(c);
      return c;
   }

   private static ModConfig loadFiles() {
      ModConfig local = readFile(file());
      if (local != null && local.shareSettings) {
         ModConfig shared = readFile(sharedFile());
         if (shared != null) {
            shared.shareSettings = true;
            return shared;
         }
      }

      if (local != null) {
         return local;
      } else {
         ModConfig fresh = new ModConfig();
         fresh.allOffDone = true;
         return fresh;
      }
   }

   private static ModConfig readFile(Path file) {
      if (!Files.isRegularFile(file)) {
         return null;
      } else {
         try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            ModConfig c = (ModConfig)GSON.fromJson(r, ModConfig.class);
            if (c != null) {
               return c.sanitize();
            }

            return null;
         } catch (Exception var7) {
            LOGGER.warn("Einstellungen {} konnten nicht gelesen werden, nehme Standardwerte: {}", file.getFileName(), var7.toString());

            try {
               Path keep = file.resolveSibling(file.getFileName() + ".kaputt");
               if (!Files.exists(keep)) {
                  Files.copy(file, keep);
               }
            } catch (IOException var4) {
            }
         }

         return null;
      }
   }

   public static Path sharedFile() {
      Path dir;
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         dir = FabricLoader.getInstance().getGameDir().toAbsolutePath().getParent().resolve("run-shared");
      } else {
         String appData = System.getenv("APPDATA");
         dir = (appData != null && !appData.isBlank() ? Path.of(appData) : Path.of(System.getProperty("user.home"))).resolve("astra-styles");
      }

      return dir.resolve("shared-" + file().getFileName());
   }

   public static Path beforeShareBackup() {
      return file().resolveSibling(file().getFileName() + ".vor-teilen");
   }

   public static boolean enableSharing() {
      ModConfig shared = readFile(sharedFile());
      if (shared == null) {
         get().shareSettings = true;
         get().save();
         return false;
      } else {
         get().save();

         try {
            Files.copy(file(), beforeShareBackup(), StandardCopyOption.REPLACE_EXISTING);
         } catch (IOException var2) {
            LOGGER.warn("Sicherung vor dem Teilen fehlgeschlagen: {}", var2.toString());
         }

         shared.shareSettings = true;
         instance = shared;
         instance.save();
         return true;
      }
   }

   public static void disableSharing() {
      get().shareSettings = false;
      get().save();
   }

   public static boolean restoreBeforeShare() {
      ModConfig old = readFile(beforeShareBackup());
      if (old == null) {
         return false;
      } else {
         old.shareSettings = false;
         instance = old;
         instance.save();
         return true;
      }
   }

   public static void writeSafely(Path file, String text) throws IOException {
      Files.createDirectories(file.getParent());
      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.writeString(tmp, text, StandardCharsets.UTF_8);

      try {
         Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (IOException var4) {
         Files.writeString(file, text, StandardCharsets.UTF_8);
         Files.deleteIfExists(tmp);
      }
   }

   public void save() {
      String json = GSON.toJson(this);
      AccountCosmetics.store(this);

      try {
         writeSafely(file(), json);
      } catch (IOException var4) {
         LOGGER.warn("Einstellungen konnten nicht gespeichert werden: {}", var4.toString());
      }

      if (this.shareSettings) {
         try {
            writeSafely(sharedFile(), json);
         } catch (IOException var3) {
            LOGGER.warn("Geteilte Einstellungen konnten nicht gespeichert werden: {}", var3.toString());
         }
      }
   }

   public void saveProfilesOnly() {
      ModConfig onDisk = load();
      onDisk.profiles = new LinkedHashMap<>(this.profiles);
      onDisk.profileCount = this.profileCount;
      onDisk.profileNames = new LinkedHashMap<>(this.profileNames);
      onDisk.save();
   }

   public void saveAppleSplitDone() {
      this.appleSplitDone = true;
      ModConfig onDisk = load();
      onDisk.appleSplitDone = true;
      onDisk.profiles = new LinkedHashMap<>(this.profiles);
      onDisk.save();
   }

   public void saveActiveStylesOnly(List<String> packIds) {
      this.activeStyles = new ArrayList<>(packIds);
      ModConfig onDisk = load();
      onDisk.activeStyles = new ArrayList<>(packIds);
      onDisk.save();
   }

   public void saveCosmeticsOnly() {
      ModConfig onDisk = load();
      onDisk.cosmeticsOn = this.cosmeticsOn;
      onDisk.cosmeticHead = this.cosmeticHead;
      onDisk.cosmeticFace = this.cosmeticFace;
      onDisk.cosmeticBack = this.cosmeticBack;
      onDisk.cosmeticAura = this.cosmeticAura;
      onDisk.auraIntensity = this.auraIntensity;
      onDisk.cosmeticColors = new LinkedHashMap<>(this.cosmeticColors);
      onDisk.cosmeticHeights = new LinkedHashMap<>(this.cosmeticHeights);
      onDisk.wingLeft = new LinkedHashMap<>(this.wingLeft);
      onDisk.wingRight = new LinkedHashMap<>(this.wingRight);
      onDisk.wingSync = new ArrayList<>(this.wingSync);
      onDisk.cosmeticTail = this.cosmeticTail;
      onDisk.cosmeticPet = this.cosmeticPet;
      onDisk.cosmeticPet2 = this.cosmeticPet2;
      onDisk.cosmeticFavorites = new ArrayList<>(this.cosmeticFavorites);
      onDisk.cosmeticSizes = new LinkedHashMap<>(this.cosmeticSizes);
      onDisk.petHats = new LinkedHashMap<>(this.petHats);
      onDisk.petExtras = new LinkedHashMap<>(this.petExtras);
      onDisk.petBaby = new LinkedHashMap<>(this.petBaby);
      onDisk.petNames = new LinkedHashMap<>(this.petNames);
      onDisk.goldPets = new LinkedHashSet<>(this.goldPets);
      onDisk.friendsRead = new LinkedHashMap<>(this.friendsRead);
      onDisk.cosmeticHidden = new ArrayList<>(this.cosmeticHidden);
      onDisk.petRiding = this.petRiding;
      onDisk.ownCape = this.ownCape;
      onDisk.ownCapeFx = this.ownCapeFx;
      onDisk.ownWings = this.ownWings;
      onDisk.save();
   }

   public void saveWindowOffsetsOnly() {
      ModConfig onDisk = load();
      onDisk.windowOffsets = new LinkedHashMap<>(this.windowOffsets);
      onDisk.save();
   }

   public boolean addProfileSlot() {
      if (this.profileCount >= 20) {
         return false;
      } else {
         this.profileCount++;
         return true;
      }
   }

   public void removeProfileSlot(int slot) {
      if (slot > 3 && slot <= this.profileCount) {
         for (int i = slot; i < this.profileCount; i++) {
            List<String> next = this.profiles.remove(String.valueOf(i + 1));
            if (next != null) {
               this.profiles.put(String.valueOf(i), next);
            } else {
               this.profiles.remove(String.valueOf(i));
            }

            String nextName = this.profileNames.remove(String.valueOf(i + 1));
            if (nextName != null) {
               this.profileNames.put(String.valueOf(i), nextName);
            } else {
               this.profileNames.remove(String.valueOf(i));
            }
         }

         this.profiles.remove(String.valueOf(this.profileCount));
         this.profileNames.remove(String.valueOf(this.profileCount));
         this.profileCount--;
      } else {
         this.profiles.remove(String.valueOf(slot));
         this.profileNames.remove(String.valueOf(slot));
      }
   }

   public String profileName(int slot) {
      return this.profileNames.getOrDefault(String.valueOf(slot), "");
   }

   public void setProfileName(int slot, String name) {
      String n = name == null ? "" : name.trim();
      if (n.isEmpty()) {
         this.profileNames.remove(String.valueOf(slot));
      } else {
         this.profileNames.put(String.valueOf(slot), n);
      }
   }

   public void resetFields(String... names) {
      ModConfig d = new ModConfig();

      for (String name : names) {
         try {
            Field f = ModConfig.class.getField(name);
            f.set(this, f.get(d));
         } catch (ReflectiveOperationException var8) {
            LOGGER.warn("Einstellung {} konnte nicht zurueckgesetzt werden: {}", name, var8.toString());
         }
      }
   }

   public void resetAll() {
      ModConfig d = new ModConfig();

      for (Field f : ModConfig.class.getFields()) {
         if (!Modifier.isStatic(f.getModifiers()) && !KEEP_ON_RESET.contains(f.getName())) {
            try {
               f.set(this, f.get(d));
            } catch (ReflectiveOperationException var7) {
               LOGGER.warn("Einstellung {} konnte nicht zurueckgesetzt werden: {}", f.getName(), var7.toString());
            }
         }
      }
   }

   public String snapshotJson() {
      return GSON.toJson(this);
   }

   public void restoreFrom(String json) {
      ModConfig old;
      try {
         old = (ModConfig)GSON.fromJson(json, ModConfig.class);
      } catch (RuntimeException var10) {
         LOGGER.warn("Alter Stand konnte nicht gelesen werden: {}", var10.toString());
         return;
      }

      if (old != null) {
         old.sanitize();

         for (Field f : ModConfig.class.getFields()) {
            int mod = f.getModifiers();
            if (!Modifier.isStatic(mod) && !Modifier.isFinal(mod) && !f.getName().equals("activeStyles") && !f.getName().equals("windowOffsets")) {
               try {
                  f.set(this, f.get(old));
               } catch (ReflectiveOperationException var9) {
                  LOGGER.warn("Einstellung {} konnte nicht zurueckgeholt werden: {}", f.getName(), var9.toString());
               }
            }
         }
      }
   }

   public void saveBackgroundOnly() {
      ModConfig onDisk = load();
      onDisk.background = this.background;
      onDisk.save();
   }

   public void resetLook() {
      ModConfig d = new ModConfig();
      this.menuSize = d.menuSize;
      this.look = d.look;
      this.accentA = d.accentA;
      this.accentB = d.accentB;
      this.panelOpacity = d.panelOpacity;
      this.background = d.background;
      this.darken = d.darken;
      this.windowOffsets = new LinkedHashMap<>();
   }

   private void migrateSize(String itemId, float size) {
      if (Math.abs(size - 1.0F) > 0.005F) {
         this.itemSizes.putIfAbsent(itemId, Math.max(0.05F, size));
      }
   }

   public List<String> profile(int slot) {
      return this.profiles.getOrDefault(String.valueOf(slot), List.of());
   }

   public void setProfile(int slot, List<String> packIds) {
      this.profiles.put(String.valueOf(slot), new ArrayList<>(packIds));
   }

   public void setStartOff(boolean on) {
      for (String name : START_OFF) {
         try {
            ModConfig.class.getField(name).setBoolean(this, on);
         } catch (ReflectiveOperationException var7) {
            LOGGER.warn("Einstellung {} konnte nicht umgestellt werden: {}", name, var7.toString());
         }
      }
   }

   private ModConfig sanitize() {
      if (!"de".equals(this.language)) {
         this.language = "en";
      }

      if (this.look == null) {
         this.look = ModConfig.Look.FLAT;
      }

      if (this.swingStyle == null) {
         this.swingStyle = ModConfig.SwingStyle.DEFAULT;
      }

      this.swingSpeed = Math.max(0.5F, Math.min(2.0F, this.swingSpeed));
      this.katanaColor |= -16777216;
      this.hitColor |= -16777216;
      this.hitTint = Math.max(0.0F, Math.min(1.0F, this.hitTint));
      if (this.hitTarget == null) {
         this.hitTarget = ModConfig.HitTarget.ALL;
      }

      this.handX = Math.max(-0.5F, Math.min(0.5F, this.handX));
      this.handY = Math.max(-0.5F, Math.min(0.5F, this.handY));
      this.handZ = Math.max(-0.5F, Math.min(0.5F, this.handZ));
      this.handSize = Math.max(0.3F, Math.min(1.5F, this.handSize));
      this.fullbrightStrength = Math.max(0.0F, Math.min(1.0F, this.fullbrightStrength));
      if (this.timeMode == null) {
         this.timeMode = ModConfig.TimeMode.NORMAL;
      }

      this.crosshairSize = Math.max(0.5F, Math.min(3.0F, this.crosshairSize));
      this.crosshairColor |= -16777216;
      this.crosshairOpacity = Math.max(0.1F, Math.min(1.0F, this.crosshairOpacity));
      if (this.crosshairTargetMode == null) {
         this.crosshairTargetMode = ModConfig.TargetMode.BOTH;
      }

      if (this.hiddenParticles == null) {
         this.hiddenParticles = new ArrayList<>();
      }

      if (this.fpsSaverKeep == null) {
         this.fpsSaverKeep = new ArrayList<>(List.of("cosmetics"));
      }

      this.groundItemSize = Math.max(0.25F, Math.min(4.0F, this.groundItemSize));
      if (this.groundItemSizes == null) {
         this.groundItemSizes = new LinkedHashMap<>();
      }

      this.groundItemSizes.replaceAll((kx, v) -> v == null ? 1.0F : Math.max(0.05F, Math.min(4.0F, v)));
      this.crosshairTargetColor |= -16777216;
      this.ancientColor |= -16777216;
      this.ancientStrength = Math.max(0.1F, Math.min(1.0F, this.ancientStrength));
      this.itemGlowColor |= -16777216;
      if (this.favorites == null) {
         this.favorites = new ArrayList<>();
      }

      if (this.recentStyles == null) {
         this.recentStyles = new ArrayList<>();
      }

      this.recentStyles.removeIf(s -> s == null || s.isEmpty());
      if (this.recentStyles.size() > 300) {
         this.recentStyles = new ArrayList<>(this.recentStyles.subList(0, 300));
      }

      if (this.archived == null) {
         this.archived = new ArrayList<>();
      }

      if (this.activeStyles == null) {
         this.activeStyles = new ArrayList<>();
      }

      if (this.skyNight == null) {
         this.skyNight = "";
      }

      if (this.cosmeticHead == null) {
         this.cosmeticHead = "";
      }

      if (this.cosmeticFace == null) {
         this.cosmeticFace = "";
      }

      if (this.cosmeticBack == null) {
         this.cosmeticBack = "";
      }

      if (this.cosmeticColors == null) {
         this.cosmeticColors = new LinkedHashMap<>();
      }

      this.cosmeticColors.values().removeIf(Objects::isNull);
      if (this.cosmeticHeights == null) {
         this.cosmeticHeights = new LinkedHashMap<>();
      }

      this.cosmeticHeights.values().removeIf(Objects::isNull);
      this.cosmeticHeights.replaceAll((kx, v) -> Math.max(-8.0F, Math.min(8.0F, v)));
      if (this.wingLeft == null) {
         this.wingLeft = new LinkedHashMap<>();
      }

      if (this.wingRight == null) {
         this.wingRight = new LinkedHashMap<>();
      }

      for (Map<String, Float> m : List.of(this.wingLeft, this.wingRight)) {
         m.values().removeIf(Objects::isNull);
         m.replaceAll((kx, v) -> Math.max(-8.0F, Math.min(8.0F, v)));
      }

      if (this.wingSync == null) {
         this.wingSync = new ArrayList<>();
      }

      this.wingSync.removeIf(Objects::isNull);
      if (this.cosmeticTail == null) {
         this.cosmeticTail = "";
      }

      if (this.cosmeticPet == null) {
         this.cosmeticPet = "";
      }

      if (this.cosmeticPet2 == null) {
         this.cosmeticPet2 = "";
      }

      if (this.cosmeticFavorites == null) {
         this.cosmeticFavorites = new ArrayList<>();
      }

      if (this.pocketName == null) {
         this.pocketName = "";
      }

      if (this.pocketName.length() > 16) {
         this.pocketName = this.pocketName.substring(0, 16);
      }

      if (this.pocketPose == null || !PocketPlayer.POSES.contains(this.pocketPose)) {
         this.pocketPose = "shoulder";
      }

      if (!(this.pocketSize >= 0.2F) || !(this.pocketSize <= 0.5F)) {
         this.pocketSize = 0.32F;
      }

      this.nameFx = NameFx.limit(this.nameFx);
      this.idleThroneSeconds = Math.max(5, Math.min(60, this.idleThroneSeconds));
      if (this.walkTrail == null || !WalkTrail.KINDS.contains(this.walkTrail)) {
         this.walkTrail = "";
      }

      if (this.petHats == null) {
         this.petHats = new LinkedHashMap<>();
      }

      if (this.petExtras == null) {
         this.petExtras = new LinkedHashMap<>();
      }

      this.petExtras.values().removeIf(Objects::isNull);
      this.petHats.values().removeIf(Objects::isNull);
      if (this.petBaby == null) {
         this.petBaby = new LinkedHashMap<>();
      }

      this.petBaby.values().removeIf(v -> v == null || v < 0);
      if (this.petNames == null) {
         this.petNames = new LinkedHashMap<>();
      }

      if (this.ownCape == null) {
         this.ownCape = "";
      }

      if (this.ownWings == null) {
         this.ownWings = "0.1.1.ff5fa2.5fc8ff.ffffff";
      }

      this.ownCapeFx = Math.max(0, Math.min(6, this.ownCapeFx));
      if (this.goldPets == null) {
         this.goldPets = new LinkedHashSet<>();
      }

      this.goldPets.removeIf(Objects::isNull);
      this.petNames.values().removeIf(v -> v == null || v.isBlank());
      if (this.friendsRead == null) {
         this.friendsRead = new LinkedHashMap<>();
      }

      this.friendsRead.values().removeIf(v -> v == null || v < 0L);
      if (this.cosmeticSizes == null) {
         this.cosmeticSizes = new LinkedHashMap<>();
      }

      this.cosmeticSizes.values().removeIf(Objects::isNull);
      this.cosmeticSizes.replaceAll((kx, v) -> Math.max(1.0F, Math.min(1.5F, v)));
      this.cosmeticSizes.values().removeIf(v -> v < 1.01F);
      if ("fox_tail".equals(this.cosmeticBack)) {
         this.cosmeticBack = "";
         if (this.cosmeticTail.isEmpty()) {
            this.cosmeticTail = "fox_tail";
         }
      }

      if (this.cosmeticHidden == null) {
         this.cosmeticHidden = new ArrayList<>();
      }

      this.cosmeticHidden.removeIf(Objects::isNull);
      this.capePhysicsStrength = Math.max(0.0F, Math.min(2.0F, this.capePhysicsStrength));
      this.pauseMusicScale = Math.max(0.5F, Math.min(1.5F, this.pauseMusicScale));
      this.petSleepSeconds = Math.max(10, Math.min(120, this.petSleepSeconds));
      if (this.windowOffsets == null) {
         this.windowOffsets = new LinkedHashMap<>();
      }

      this.windowOffsets.values().removeIf(v -> v == null || v.length != 2);
      if (this.background == null) {
         this.background = "";
      }

      if (this.profiles == null) {
         this.profiles = new LinkedHashMap<>();
      }

      if (this.profileNames == null) {
         this.profileNames = new LinkedHashMap<>();
      }

      this.profileNames.values().removeIf(v -> v == null || v.isBlank());
      if (this.ttName == null) {
         this.ttName = "";
      }

      if (this.ttText == null) {
         this.ttText = "";
      }

      this.badgeColor |= -16777216;
      this.badgeSize = Math.max(0, Math.min(3, this.badgeSize));
      this.badgeStyle = Math.max(0, Math.min(5, this.badgeStyle));
      if (this.badgeRole == null) {
         this.badgeRole = "";
      }

      this.roleSignSize = Float.isFinite(this.roleSignSize) ? Math.max(0.5F, Math.min(2.0F, this.roleSignSize)) : 1.0F;
      this.ttColor2 |= -16777216;
      if (this.ttFont == null) {
         this.ttFont = "minecraft";
      }

      if (this.ttBackground == null) {
         this.ttBackground = "dark";
      }

      this.ttColor |= -16777216;
      this.ttScale = Math.max(0.5F, Math.min(2.0F, this.ttScale));
      this.ttHeight = Math.max(-0.5F, Math.min(1.0F, this.ttHeight));
      this.hitboxColor |= -16777216;
      if (this.fpsCheckPc == null || !Set.of("auto", "weak", "strong").contains(this.fpsCheckPc)) {
         this.fpsCheckPc = "auto";
      }

      if (this.hiddenHud == null) {
         this.hiddenHud = new ArrayList<>();
      }

      if (this.glowOreOff == null) {
         this.glowOreOff = new ArrayList<>();
      }

      if (this.hitboxOff == null) {
         this.hitboxOff = new ArrayList<>();
      }

      if (this.decoParticle == null) {
         this.decoParticle = "";
      }

      if (this.decoStickers == null) {
         this.decoStickers = new ArrayList<>();
      }

      this.decoStickers.removeIf(s -> s == null || s.image == null || s.image.isEmpty());
      this.cornerStyle = Math.max(0, Math.min(2, this.cornerStyle));
      if (!"old".equals(this.hubStyle)) {
         this.hubStyle = "new";
      }

      this.cardColor |= -16777216;
      this.cardOpacity = Math.max(0.2F, Math.min(1.0F, this.cardOpacity));
      this.cardSize = Math.max(0, Math.min(2, this.cardSize));
      this.cardColumns = Math.max(1, Math.min(3, this.cardColumns));
      this.glassStrength = Math.max(0.1F, Math.min(1.0F, this.glassStrength));
      if (this.clickSound == null || !Set.of("pop", "bubble", "glass", "soft", "minecraft", "off").contains(this.clickSound)) {
         this.clickSound = "pop";
      }

      this.clickVolume = Math.max(0.0F, Math.min(1.0F, this.clickVolume));
      this.clickPitch = Math.max(0.5F, Math.min(2.0F, this.clickPitch));
      if (this.totemRingMaceOnly) {
         this.totemRingMode = 1;
         this.totemRingMaceOnly = false;
      }

      this.totemRingMode = Math.max(0, Math.min(2, this.totemRingMode));
      this.totemRingAmount = Math.max(1, Math.min(12, this.totemRingAmount));
      this.totemRingSpacing = Math.max(0.05F, Math.min(3.0F, this.totemRingSpacing));
      this.totemRingSpeed = Math.max(0.1F, Math.min(5.0F, this.totemRingSpeed));
      this.totemRingStartSize = Math.max(0.0F, Math.min(4.0F, this.totemRingStartSize));
      this.totemRingMaxSize = Math.max(0.2F, Math.min(10.0F, this.totemRingMaxSize));
      this.totemRingDuration = Math.max(0.2F, Math.min(10.0F, this.totemRingDuration));
      this.totemRingColor |= -16777216;
      this.totemRingHeight = Math.max(0.0F, Math.min(3.0F, this.totemRingHeight));
      this.totemRingVSpacing = Math.max(0.0F, Math.min(1.5F, this.totemRingVSpacing));
      this.totemRingRise = Math.max(0.0F, Math.min(3.0F, this.totemRingRise));
      this.glowOreLevel = Math.max(1, Math.min(4, this.glowOreLevel));
      if (this.hiddenMenu == null) {
         this.hiddenMenu = new ArrayList<>();
      }

      if (this.autoTexts == null) {
         this.autoTexts = new ArrayList<>();
      }

      this.autoTexts.removeIf(e -> e == null);

      for (ModConfig.AutoTextEntry e : this.autoTexts) {
         if (e.keys == null) {
            e.keys = new ArrayList<>();
         }

         if (e.text == null) {
            e.text = "";
         }
      }

      if (this.cosmeticAura == null) {
         this.cosmeticAura = "";
      }

      if (this.cosmeticAura.startsWith("lightarmor_")) {
         Integer old = Map.of(
               "lightarmor_violet",
               -6140929,
               "lightarmor_fire",
               -46564,
               "lightarmor_green",
               -13893782,
               "lightarmor_gold",
               -14020,
               "lightarmor_white",
               -1445121,
               "lightarmor_rainbow",
               -16711423
            )
            .get(this.cosmeticAura);
         if (old != null) {
            this.cosmeticColors.putIfAbsent("lightarmor", old);
         }

         this.cosmeticAura = "lightarmor";
      }

      this.colorHue = Math.max(-180.0F, Math.min(180.0F, this.colorHue));
      this.colorSaturation = Math.max(0.0F, Math.min(2.0F, this.colorSaturation));
      this.colorBrightness = Math.max(0.0F, Math.min(2.0F, this.colorBrightness));
      this.colorContrast = Math.max(0.0F, Math.min(2.0F, this.colorContrast));
      this.deathRedSeconds = Math.max(0.0F, Math.min(3.0F, this.deathRedSeconds));
      if (this.killEffect == null || KillEffects.ALL.stream().noneMatch(e -> e.id().equals(this.killEffect))) {
         this.killEffect = "lightning";
      }

      if (this.killEffectMob == null || KillEffects.ALL.stream().noneMatch(e -> e.id().equals(this.killEffectMob))) {
         this.killEffectMob = "smoke";
      }

      if (this.killEffectFavs == null) {
         this.killEffectFavs = new ArrayList<>();
      }

      this.killEffectFavs.removeIf(f -> f == null || KillEffects.ALL.stream().noneMatch(e -> e.id().equals(f)));
      this.killEffectSize = Math.max(0.5F, Math.min(2.0F, this.killEffectSize));
      if (this.critStyle == null || CritEffects.STYLES.stream().noneMatch(s -> s.id().equals(this.critStyle))) {
         this.critStyle = "sparks";
      }

      this.critAmount = Math.max(0.25F, Math.min(4.0F, this.critAmount));
      this.shieldOthersSeconds = Math.max(1.0F, Math.min(10.0F, this.shieldOthersSeconds));
      if (this.dockMode == null || !Set.of("title", "top", "left", "free").contains(this.dockMode)) {
         this.dockMode = "title";
      }

      if (this.dockBackground == null || !Set.of("card", "dark", "glass", "none").contains(this.dockBackground)) {
         this.dockBackground = "card";
      }

      this.dockFreeX = Math.max(0.0F, Math.min(1.0F, this.dockFreeX));
      this.dockFreeY = Math.max(0.0F, Math.min(1.0F, this.dockFreeY));
      this.dockSize = Math.max(20, Math.min(44, this.dockSize));
      this.dockGap = Math.max(0, Math.min(12, this.dockGap));
      this.dockOpacity = Math.max(0.1F, Math.min(1.0F, this.dockOpacity));
      this.blockOverlayThickness = Math.max(0.5F, Math.min(4.0F, this.blockOverlayThickness));
      this.blockOverlayFill = Math.max(0.0F, Math.min(1.0F, this.blockOverlayFill));
      this.auraIntensity = Math.max(0.2F, Math.min(2.0F, this.auraIntensity));
      this.killstreakGold = Math.max(1, Math.min(50, this.killstreakGold));
      this.killstreakRed = Math.max(this.killstreakGold + 1, Math.min(60, this.killstreakRed));
      this.killstreakRainbow = Math.max(this.killstreakRed + 1, Math.min(80, this.killstreakRainbow));
      if (this.nickName == null) {
         this.nickName = "";
      }

      if (this.nickName.length() > 32) {
         this.nickName = this.nickName.substring(0, 32);
      }

      if (this.mediaStyle == null || !Set.of("card", "compact", "cover").contains(this.mediaStyle)) {
         this.mediaStyle = "card";
      }

      if (this.mediaBackground == null || !Set.of("dark", "glass", "color", "none").contains(this.mediaBackground)) {
         this.mediaBackground = "dark";
      }

      this.mediaColor |= -16777216;
      this.mediaTextColor |= -16777216;
      this.mediaOpacity = Math.max(0.0F, Math.min(1.0F, this.mediaOpacity));
      this.mediaScale = Math.max(0.5F, Math.min(2.5F, this.mediaScale));
      this.mediaX = Math.max(0.0F, Math.min(1.0F, this.mediaX));
      this.mediaY = Math.max(0.0F, Math.min(1.0F, this.mediaY));
      if (this.lyricsColors == null || !Set.of("aurora", "sunset", "ocean", "candy", "neon", "white", "cover").contains(this.lyricsColors)) {
         this.lyricsColors = "aurora";
      }

      if (this.lyricsFont == null || !Set.of("clean", "bold", "serif", "mono", "fun", "impact").contains(this.lyricsFont)) {
         this.lyricsFont = "clean";
      }

      if (this.lyricsAnimation == null || !Set.of("slide", "fade", "pop", "none").contains(this.lyricsAnimation)) {
         this.lyricsAnimation = "slide";
      }

      if (this.lyricsFollow == null || !Set.of("smooth", "camera", "world", "wall").contains(this.lyricsFollow)) {
         this.lyricsFollow = "smooth";
      }

      if (this.lyricsWordFont == null || !Set.of("auto", "script", "caps").contains(this.lyricsWordFont)) {
         this.lyricsWordFont = "auto";
      }

      this.lyricsGlow = Math.max(0.0F, Math.min(1.0F, this.lyricsGlow));
      this.lyricsOpacity = Math.max(0.1F, Math.min(1.0F, this.lyricsOpacity));
      this.lyricsOthersAlpha = Math.max(0.0F, Math.min(1.0F, this.lyricsOthersAlpha));
      this.lyricsPast = Math.max(0, Math.min(3, this.lyricsPast));
      this.lyricsNext = Math.max(0, Math.min(3, this.lyricsNext));
      this.lyricsSize = Math.max(0.4F, Math.min(3.0F, this.lyricsSize));
      this.lyricsYaw = Math.max(-80.0F, Math.min(80.0F, this.lyricsYaw));
      this.lyricsPitch = Math.max(-40.0F, Math.min(70.0F, this.lyricsPitch));
      this.lyricsDistance = Math.max(3.0F, Math.min(64.0F, this.lyricsDistance));
      this.lyricsOffset = Math.max(-3.0F, Math.min(3.0F, this.lyricsOffset));
      this.lyricsFade = Math.max(0.0F, Math.min(8.0F, this.lyricsFade));
      this.bassBoost = Math.max(0.0F, Math.min(1.0F, this.bassBoost));
      if (this.bassBoostSounds == null) {
         this.bassBoostSounds = "hit,hurt,explosion,mace";
      }

      this.lyricsBarX = Math.max(0.0F, Math.min(1.0F, this.lyricsBarX));
      this.lyricsBarY = Math.max(0.0F, Math.min(1.0F, this.lyricsBarY));
      this.lyricsBarScale = Math.max(0.5F, Math.min(2.5F, this.lyricsBarScale));
      this.lyricsBarWidth = Math.max(160, Math.min(420, this.lyricsBarWidth));
      this.lyricsBarOpacity = Math.max(0.0F, Math.min(1.0F, this.lyricsBarOpacity));
      if (this.lyricsBarBackground == null || !Set.of("menu", "modern", "glass", "flat", "color", "none").contains(this.lyricsBarBackground)) {
         this.lyricsBarBackground = "menu";
      }

      this.trimGlow = Math.max(0.0F, Math.min(3.0F, this.trimGlow));
      if (this.soundStyles == null) {
         this.soundStyles = new LinkedHashMap<>();
      }

      if (this.loadingImage == null) {
         this.loadingImage = "";
      }

      if (this.skySunImage == null) {
         this.skySunImage = "";
      }

      if (this.skyMoonImage == null) {
         this.skyMoonImage = "";
      }

      this.loadingColor &= 16777215;
      this.loadingDarken = Math.max(0.0F, Math.min(0.9F, this.loadingDarken));
      if (this.soundVolumes == null) {
         this.soundVolumes = new LinkedHashMap<>();
      }

      if (this.soundKeepMinecraft == null) {
         this.soundKeepMinecraft = new ArrayList<>();
      }

      this.soundVolumes.replaceAll((kx, v) -> v == null ? 1.0F : Math.max(0.0F, Math.min(1.0F, v)));

      for (String k : this.profiles.keySet()) {
         try {
            this.profileCount = Math.max(this.profileCount, Integer.parseInt(k));
         } catch (NumberFormatException var4) {
         }
      }

      this.profileCount = Math.max(3, Math.min(20, this.profileCount));
      this.menuSize = Math.max(0.0F, Math.min(1.0F, this.menuSize));
      if (this.itemSizes == null) {
         this.itemSizes = new LinkedHashMap<>();
      }

      this.migrateSize("minecraft:shield", this.shieldSize);
      this.migrateSize("minecraft:totem_of_undying", this.totemSize);
      this.migrateSize("minecraft:golden_apple", this.gappleSize);
      this.migrateSize("minecraft:enchanted_golden_apple", this.gappleSize);
      this.migrateSize("minecraft:ender_pearl", this.pearlSize);
      this.shieldSize = this.totemSize = this.gappleSize = this.pearlSize = 1.0F;
      this.itemSizes.values().removeIf(v -> v == null || Math.abs(v - 1.0F) < 0.005F);
      this.itemSizes.replaceAll((kx, v) -> Math.max(0.05F, Math.min(2.0F, v)));
      this.glintStrength = Math.max(0.0F, Math.min(3.0F, this.glintStrength));
      if (this.activeStyles == null) {
         this.activeStyles = new ArrayList<>();
      }

      if (this.favorites == null) {
         this.favorites = new ArrayList<>();
      }

      if (this.recentStyles == null) {
         this.recentStyles = new ArrayList<>();
      }

      if (this.archived == null) {
         this.archived = new ArrayList<>();
      }

      GlintColor.upgrade(this);
      if (!this.allOffDone) {
         this.setStartOff(false);
         this.allOffDone = true;
      }

      this.crystalGlow = Math.max(0.0F, Math.min(2.0F, this.crystalGlow));
      this.zoomLevel = Math.max(1.5F, Math.min(15.0F, this.zoomLevel));
      this.fireHeight = Math.max(0.0F, Math.min(1.0F, this.fireHeight));
      this.fireOpacity = Math.max(0.0F, Math.min(1.0F, this.fireOpacity));
      this.panelOpacity = Math.max(0.2F, Math.min(1.0F, this.panelOpacity));
      this.darken = Math.max(0.0F, Math.min(1.0F, this.darken));
      return this;
   }

   public static class AutoTextEntry {
      public List<Integer> keys = new ArrayList<>();
      public String text = "";
   }

   public static enum HitTarget {
      ALL,
      BODY,
      ARMOR,
      NONE;
   }

   public static enum Look {
      MODERN,
      GLASS,
      FLAT;
   }

   public static final class Sticker {
      public String image = "";
      public float x = 0.12F;
      public float y = 0.8F;
      public float size = 0.2F;
      public float rotation = 0.0F;
      public float opacity = 1.0F;
   }

   public static enum SwingStyle {
      DEFAULT,
      SMOOTH,
      SLASH,
      STAB,
      SPIN,
      LIGHT;
   }

   public static enum TargetMode {
      COLOR,
      GROW,
      BOTH;
   }

   public static enum TimeMode {
      NORMAL,
      DAY,
      NIGHT,
      MORNING,
      EVENING;
   }
}
