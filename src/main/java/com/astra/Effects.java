package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Effects {
   public static boolean popCounter = true;
   public static int popColor = 16767291;
   public static boolean popColorByCount = true;
   /** Totem pop counter: next to the name tag and/or as a list on the HUD. */
   public static boolean popNametag = true;
   public static boolean popHud = false;
   /** Totem Pop Counter on the nametag: icon, how the number is written, left or right of the name, bold/italic. */
   public static int popIcon = 0;
   public static int popFormat = 0;
   public static boolean popLeft = false;
   public static boolean popBold = true;
   public static boolean popItalic = false;
   public static final String[] POP_ICONS = {"None", "Totem", "Golden apple", "End crystal", "Sword", "Nether star", "Fire", "Skull", "Heart"};
   private static final String[] POP_ICON_SPRITES = {null, "totem_of_undying", "golden_apple", "end_crystal", "diamond_sword", "nether_star", "fire_charge", null, null};
   /** Totem Pop Counter HUD panel: on/off, look (0 glass, 1 dark, 2 none) and whose pops (0 the player you last hit, 1 you). */
   public static boolean popPanel = false;
   public static int popPanelStyle = 0;
   public static int popPanelWho = 0;
   public static final String[] POP_PANEL_STYLES = {"Glass", "Dark", "None"};
   public static final String[] POP_FORMATS = {"\u00d73", "x3", "3", "[3]", "3 pops", "-3"};

   /** The pop count as it stands next to a nametag. */
   public static net.minecraft.network.chat.Component popLabel(int pops) {
      String n = Integer.toString(pops);
      String text = switch (Math.floorMod(popFormat, POP_FORMATS.length)) {
         case 1 -> "x" + n;
         case 2 -> n;
         case 3 -> "[" + n + "]";
         case 4 -> n + (pops == 1 ? " pop" : " pops");
         case 5 -> "-" + n;
         default -> "\u00d7" + n;
      };
      net.minecraft.network.chat.MutableComponent out = net.minecraft.network.chat.Component.empty();
      String sprite = POP_ICON_SPRITES[Math.floorMod(popIcon, POP_ICON_SPRITES.length)];
      int icon = Math.floorMod(popIcon, POP_ICON_SPRITES.length);
      if (sprite != null) {
         out.append(net.minecraft.network.chat.Component.object(new net.minecraft.network.chat.contents.objects.AtlasSprite(
            net.minecraft.data.AtlasIds.ITEMS, net.minecraft.resources.Identifier.withDefaultNamespace("item/" + sprite))));
         out.append(" ");
      } else if (icon == 7) {
         // Skull: no flat item texture exists for skulls, so the skull glyph in the pop colour.
         out.append(net.minecraft.network.chat.Component.literal("\u2620 ").setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(popColorFor(pops))));
      } else if (icon == 8) {
         out.append(net.minecraft.network.chat.Component.object(new net.minecraft.network.chat.contents.objects.AtlasSprite(
            net.minecraft.data.AtlasIds.GUI, net.minecraft.resources.Identifier.withDefaultNamespace("hud/heart/full"))));
         out.append(" ");
      }

      out.append(net.minecraft.network.chat.Component.literal(text)
         .setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(popColorFor(pops)).withBold(popBold).withItalic(popItalic)));
      return out;
   }
   public static boolean damageTint;
   public static int tintColor = 10320895;
   public static boolean tintGradient;
   public static int tintColor2 = 59903;
   public static int tintOpacity = 30;
   public static Effects.TintTarget tintTarget = Effects.TintTarget.BOTH;
   public static boolean fpsDisplay;
   public static int fpsColor = 16777215;
   /** 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
   public static int fpsCorner;
   public static boolean fpsBackground = true;
   public static boolean motionBlur = false;
   public static boolean jumpCircles = false;
   /** Shields: no blocking pose (the shield stays put while you block). */
   public static boolean noShieldAnimation = false;
   public static boolean showTags = true;
   public static boolean jumpCirclesAll = false;
   public static int jumpCircleColor = 0x8A6CFF;
   public static int motionBlurStrength = 5;
   /** Client Side Trims: per armour piece (helmet, chestplate, leggings, boots) a pattern and a material; "" = none. */
   public static boolean clientTrims = false;
   public static final String[] trimPattern = {"", "", "", ""};
   public static final String[] trimMaterial = {"amethyst", "amethyst", "amethyst", "amethyst"};
   /** Custom Totem Particle: particle style, second colour, amount and the model that pops up on your screen. */
   public static boolean customTotem = false;
   public static int totemStyle = 0;
   public static int totemColor2 = 0xFF7AE0;
   public static double totemAmount = 1.0;
   public static int totemModel = 0;
   /** Custom Fog per place (overworld, nether, end, water, lava): own colour, distance as a factor of the normal one. */
   public static boolean customFog = false;
   /** No Refresh Scroll: the server list keeps its scroll position on Refresh. */
   public static boolean noRefreshScroll = true;
   /** Rank icons next to names, and your highest rank colouring the menu (Design). */
   public static boolean rankIcons = true;
   public static boolean rankTheme = true;
   /** Modules after Modrinth mods (1.36.0): Food Info, Chat Heads, Status Effect Timer, No Reload Screen, Clear Water & Lava, Chat Tools, No Pack Warnings, Sprint on join. */
   public static boolean foodInfo = false;
   public static boolean foodTooltip = true;
   public static boolean foodSaturation = true;
   public static boolean foodPreview = true;
   /** Like AppleSkin: food values in the tooltip without holding Shift (on by default there too). */
   public static boolean foodTooltipAlways = true;
   public static boolean foodHealth = true;
   public static boolean foodExhaustion = true;
   public static boolean chatHeads = false;
   public static boolean effectTimer = false;
   public static boolean noReloadScreen = false;
   public static boolean clearFluids = false;
   public static boolean clearWater = true;
   public static boolean clearLava = true;
   public static boolean clearSnow = true;
   public static boolean chatTools = false;
   public static boolean commandKeys = false;
   /** Sky Effects module (shooting stars, aurora, comets ...): the master switch. */
   public static boolean skyFx = false;
   public static boolean chatTime = true;
   public static boolean chatStack = true;
   public static boolean chatLonger = true;
   public static boolean chatCopy = true;
   /** Chat Tools › notifier: your name in a message pings you (sound, "Received messages!", gold [!]). */
   public static boolean chatNotify = true;
   public static boolean chatNotifySound = true;
   /** Chat Tools › chat bubbles above players' heads for 8 seconds. */
   public static boolean chatBubbles = true;
   /** Chat Tools › the chat comes back after a disconnect. */
   public static boolean chatRestore = true;
   /** Nostalgia › old round potion bottles. */
   public static boolean oldPotions = false;
   /** Old Potions › effects with their pre-1.19.4 colours. */
   public static boolean oldPotionColours = false;
   /** FastQuit (port of the FastQuit mod, MIT): leaving a world doesn't wait for it to save. */
   public static boolean fastQuit = false;
   /** Nametag Distance: other players' nametags further than this are not drawn (0 = off). */
   public static int perfTagDistance = 0;
   /** Hide Far Particles: particles further than perfFarParticleDistance blocks are not even created. */
   public static boolean perfFarParticles = false;
   public static int perfFarParticleDistance = 32;
   /** Lag Spike Guard: Astra saves its files on a background thread instead of the game thread. */
   public static boolean lagSpikeGuard = true;
   /** Low Memory Mode: menu pictures are let go a while after you close the menu. */
   public static boolean lowMemory = false;
   /** Far Items: items on the ground are drawn up to farItemDistance blocks, whatever the entity distance setting. */
   public static boolean farItems = false;
   public static int farItemDistance = 64;
   /** Freelook: a key turns only the camera around you (hold, or toggle). */
   public static boolean freelook = true;
   public static boolean freelookToggle = false;
   /** Loot Beams: light beams over items on the ground, coloured by rarity. */
   public static boolean lootBeams = false;
   public static boolean lootBeamsRareOnly = false;
   public static int lootBeamHeight = 4;
   /** Color Saturation: 0..200 %, 100 = vanilla. */
   public static boolean colorSaturationOn = false;
   /** Silver Moment: after your own kill a wave turns the world silver for a moment; you keep your colours. */
   public static boolean silverMoment = false;
   /** Silver Moment length in percent of the normal 4.5 s. */
   public static int silverLength = 100;
   public static int colorSaturation = 130;
   /** Numerical Enchantments: Sharpness 5 instead of Sharpness V. */
   public static boolean numericalEnchants = true;
   /** Mount Opacity: the animal you ride is see-through. */
   public static boolean mountOpacity = false;
   public static int mountOpacityValue = 35;
   /** Dark Graph: dark F3 charts. */
   public static boolean darkGraph = true;
   /** FOV Changer: how strongly the view widens per situation, in percent of vanilla. */
   public static boolean fovChanger = false;
   public static int fovSprint = 100;
   public static int fovFly = 100;
   public static int fovBow = 100;
   /** Log Cleaner: delete packed logs older than this many days at start. */
   public static boolean logCleaner = true;
   /** Pause Cards: music, Social, profile and quick buttons in the pause menu. */
   public static boolean pauseCards = true;
   public static boolean pauseCardsMusic = true;
   /** Hitboxes: own colour while the entity was just hit (i-frames) / while you aim at it. */
   public static boolean hitboxHurtColour = false;
   public static int hitboxHurtColor = 0xFF3B3B;
   public static boolean hitboxAimColour = false;
   public static int hitboxAimColor = 0x55FF55;
   /** Nametag look. */
   public static boolean nametagStyle = false;
   public static int nametagScale = 100;
   public static int nametagHeight = 0;
   public static boolean nametagBg = true;
   public static int nametagBgColor = 0x000000;
   public static int nametagBgOpacity = 25;
   public static boolean nametagShadow = false;
   /** Time Changer: 0 fixed, 1 real time, 2 running; speed in tenths of vanilla. Moon: 0 normal, 1 real, 2.. phase+2. */
   public static int timeMode = 0;
   public static int timeSpeed = 10;
   public static int moonPhase = 0;
   /** Weather Changer strength in percent. */
   public static int rainStrength = 100;
   public static int thunderStrength = 100;
   /** Crosshair Tweaks: friends, mobs and elytra colours. */
   public static boolean xhairFriends = true;
   public static int xhairFriendColor = 0x55FF7F;
   public static boolean xhairMobs = false;
   public static int xhairHostileColor = 0xFF9A3B;
   public static int xhairPassiveColor = 0x8FD3FF;
   public static boolean xhairElytraTint = false;
   public static int xhairElytraColor = 0xC58BFF;
   /** Motion Blur: also blur your hand. */
   public static boolean motionBlurHand = true;
   /** Menu Animations: style 0 slide up, 1 zoom, 2 pop, 3 drop; how long; which menus. */
   public static boolean menuAnim = true;
   public static int menuAnimStyle = 2;
   public static int menuAnimMillis = 220;
   public static boolean menuAnimAstra = true;
   public static boolean menuAnimPause = true;
   public static boolean menuAnimChat = true;
   public static boolean menuAnimTab = true;
   public static boolean menuAnimOther = false;
   /** Better Grass: grass sides like the top; mode 0 fancy, 1 fast. */
   public static boolean betterGrass = false;
   public static int betterGrassMode = 0;
   /** Chat Design: smooth new messages, own background, rounded typing box. Opacity -1 = vanilla. */
   public static boolean chatDesign = true;
   public static boolean chatSmooth = true;
   public static int chatSmoothMs = 180;
   public static int chatBgColor = 0x10141A;
   public static int chatBgOpacity = 45;
   public static boolean chatRoundInput = true;
   /** Status Effect Bars: time bars under effect icons, in the effect's colour or the accent. */
   public static boolean effectBars = true;
   public static boolean effectBarsEffectColour = true;
   /** Tooltip Scroll: long tooltips scroll with the mouse wheel. */
   public static boolean tooltipScroll = true;
   /** 3D Skin Layers: outer skin layer as little blocks; range in blocks, thickness in tenths of a pixel. */
   public static boolean skinLayers3d = true;
   public static int skinLayersRange = 16;
   public static int skinLayersThickness = 10;
   /** PvP: Combo Counter, Cooldown HUD, Low Health Warning, Hit Sound, Armour Break Alert. */
   public static boolean comboCounter = true;
   public static int comboColor = 0xFFB040;
   public static boolean cooldownHud = true;
   public static boolean lowHealthWarning = true;
   public static int lowHealthHearts = 4;
   public static int lowHealthStrength = 70;
   public static boolean hitSound = false;
   public static int hitSoundKind = 0;
   public static int hitSoundVolume = 60;
   public static int hitSoundPitch = 50;
   public static boolean armourBreakAlert = true;
   public static boolean armourBreakSound = true;
   /** Dynamic Lights: held/dropped/burning light sources light up the world on your screen. */
   public static boolean dynLights = false;
   public static boolean dynLightsHeld = true;
   public static boolean dynLightsItems = false;
   public static boolean dynLightsFire = true;
   public static boolean dynLightsSelf = true;
   public static int dynLightsSpeed = 1;
   public static int dynLightsRange = 48;
   public static int dynLightsStrength = 100;
   public static int logCleanerDays = 14;
   /** AFK Screen: after this many minutes without input a calm AFK screen shows. */
   public static boolean afkScreen = true;
   public static int afkMinutes = 5;
   /** Taskbar / window icon: the Astra logo (true) or Minecraft's grass block. */
   public static boolean windowLogo = true;
   /** Cursor Center Fix: the mouse always starts in the middle when a menu opens. */
   public static boolean cursorCenter = true;
   /** Shield Status / Shield Fixes (ports, see com.astra.shield). */
   public static boolean shieldStatus = false;
   public static boolean shieldFixes = false;
   /** Name & Skin Changer (com.astra.disguise). */
   public static boolean nameSkinChanger = false;
   /** BossBar Toggle: the module, and whether boss bars are shown (/bossbar toggle | on | off). */
   public static boolean bossBarToggle = true;
   /** No Item Swap Animation: the hand doesn't dip when you switch items (main hand / off hand). */
   public static boolean noSwapAnim = false;
   /** Small Items: everything in your hands is drawn smaller (1.0 = normal). */
   public static boolean smallItems = false;
   public static float smallItemsScale = 0.6F;
   /** Drop Guard: items you locked can't be thrown with Q (drag them out of the inventory to drop them). */
   public static boolean dropGuard = false;
   /** Drop Guard: show the padlock on locked items (and whether also in the hotbar). */
   public static boolean dropGuardIcon = true;
   public static boolean dropGuardIconHotbar = true;
   /** Hologram Text: show the holograms other players (Media and up) put above their nametag. */
   public static boolean holoOthers = true;
   /** Elytra Tweaks: small elytra helpers (armor stand lock). */
   public static boolean elytraTweaks = false;
   public static boolean elytraNoStand = true;
   /** ht3ontop: "Eat!" under the crosshair while you are below 4 hearts. */
   public static boolean ht3ontop = false;
   /** Frame Monitor: FPS, 1% lows and the cause of every stutter (see FrameMonitor). */
   public static boolean frameMonitor = false;
   /** Direction HUD: compass bar at the top with heading and waypoints. */
   public static boolean directionHud = false;
   public static boolean dirHudWaypoints = true;
   public static boolean dirHudDegrees = true;
   /** Inventory Tools: search box, locked slots, result count. */
   public static boolean invTools = false;
   public static boolean invToolsSearch = true;
   public static boolean invToolsLocks = true;
   public static final java.util.List<Integer> invLockedSlots = new java.util.ArrayList<>();
   /** Item Physics: dropped items lie flat and tumble. */
   public static boolean itemPhysics = false;
   public static boolean itemPhysicsTumble = true;
   public static boolean itemPhysicsFlat = true;
   /** Item Counter: counts the listed items in your inventory on the HUD. */
   public static boolean itemCounter = false;
   public static boolean itemCounterBg = true;
   public static final java.util.List<String> itemCounterItems = new java.util.ArrayList<>(java.util.List.of("minecraft:totem_of_undying", "minecraft:golden_apple", "minecraft:ender_pearl"));
   /** Item Highlighter: the listed items glow in slots and on the ground (rarity borders stay on top). */
   public static boolean itemHighlightRarity = true;
   public static boolean itemHighlightList = true;
   public static boolean itemHighlightGround = false;
   public static int itemHighlightColour = 0;
   public static final java.util.List<String> itemHighlightItems = new java.util.ArrayList<>();
   /** Clear Background: remove the dark / blurred background behind GUIs. */
   public static boolean clearBg = false;
   public static boolean clearBgContainers = true;
   public static boolean clearBgPause = true;
   public static boolean clearBgMenus = true;
   public static boolean clearBgBlur = true;
   public static boolean clearBgChat = false;
   /** TNT Timer: countdown above primed TNT. */
   public static boolean tntTimer = false;
   /** Bad Optimizations: experimental FPS tweaks, every one off by default. */
   /** FPS Settings: the one-stop module (master switch + the extra real FPS savers below). */
   public static boolean fpsSettings = false;
   public static boolean fpsConeParticles = true;
   public static boolean fpsCosmeticLod = true;
   public static int fpsCosmeticDist = 32;
   public static boolean fpsTagLod = true;
   public static int fpsTagDist = 40;
   public static boolean fpsAuto = false;
   public static int fpsAutoTarget = 90;
   public static boolean badOpt = false;
   public static boolean badFarParticles = false;
   public static int badFarParticleDistance = 32;
   public static boolean badNoFarShadows = false;
   public static boolean badFarEntityTicks = false;
   public static boolean badSlowAnimTextures = false;
   public static boolean badSlowLightmap = false;
   public static final java.util.List<String> dropGuardItems = new java.util.ArrayList<>();
   /** Drop Guard: only on servers whose address contains one of these (empty = everywhere, also singleplayer). */
   public static final java.util.List<String> dropGuardServers = new java.util.ArrayList<>();
   /** Drop Guard: extra configs, each with its own servers and locked items (the one matching the server you're on is used). */
   public static final java.util.List<DropGuard.Profile> dropGuardProfiles = new java.util.ArrayList<>();
   public static boolean noSwapMain = true;
   public static boolean noSwapOff = true;
   public static boolean bossBarVisible = true;
   /** Menu Sounds: a sound when the mouse moves onto a module, emote or button (0 off, 1 tick, 2 pop, 3 click) and how loud. */
   public static int hoverSound = 4;
   public static int hoverSoundVolume = 60;
   /** Menu Sounds: a short soft chime when Astra's menu opens, and how loud. */
   public static boolean menuOpenSound = true;
   public static int menuOpenSoundVolume = 50;
   /** Better Screens (behaviour like the mod). */
   public static boolean betterScreens = false;
   public static boolean bsPreventClose = true;
   public static boolean bsKeepCursor = true;
   public static int bsCursorTimer = 1000;
   public static boolean bsClickOut = false;
   public static int bsBgOpacity = -1;
   public static int bsTexOpacity = 100;
   public static int bsLabelColor = 0x404040;
   public static int bsInvLabelColor = 0x404040;
   public static boolean bsNoRecipeShift = false;
   /** Keystrokes Overlay / CPS Counter / Advanced Reach Display (HudMods). */
   public static boolean keyOverlay = false;
   public static int keyOverlayLayout = 0;
   public static int keyOverlayTheme = 0;
   public static int keyOverlayAccent = 0xFF00FF00;
   public static float keyOverlayScale = 1.0F;
   public static boolean keyOverlayMouse = true;
   public static boolean cpsCounter = false;
   public static int cpsColor = 0xFFFFFF;
   public static boolean cpsShadow = true;
   public static boolean cpsLabel = false;
   public static boolean reachDisplay = false;
   public static boolean reachLive = true;
   public static boolean reachHit = true;
   public static boolean reachAvg = false;
   public static boolean reachPlayersOnly = true;
   public static int reachDecimals = 2;
   public static int reachColor = 0xFFFFFF;
   public static float reachScale = 1.0F;
   public static boolean reachShadow = false;
   public static int reachAvgCount = 5;
   /** Crosshair Addons (port of the Crosshair Addons mod, MIT). */
   public static boolean xhairAddons = false;
   public static boolean xhairAddonsThirdPerson = false;
   public static boolean xhairBlend = true;
   public static boolean xhairIndicator = true;
   public static boolean xhairIndicatorAll = false;
   public static boolean xhairElytra = true;
   public static boolean xhairHitmarker = true;
   public static boolean xhairHitmarkerOnAttack = false;
   public static boolean xhairHitmarkerStopOnEnd = true;
   public static boolean xhairShieldIndicator = false;
   public static boolean xhairShieldBreak = false;
   public static boolean xhairShieldBreakStopOnEnd = true;
   public static String xhairIndicatorEntities = "player";
   public static int xhairHitmarkerDuration = 20;
   public static int xhairShieldBreakDuration = 15;
   /** Crosshair Addons: where the icons sit (pixels from the crosshair's middle) and how big they are. */
   public static int xhairIconX = 0;
   public static int xhairIconY = 0;
   public static float xhairIconScale = 1.0F;
   /** Item Highlighter: rarity / name colour borders on slots. */
   public static boolean itemHighlight = false;
   public static boolean itemHighlightHotbar = true;
   public static boolean slotHighlight = false;
   public static boolean itemHighlightCommon = false;
   public static boolean itemHighlightFull = false;
   public static boolean itemHighlightGlow = false;
   /** Item Scale: dropped items' size (all, by distance; own sizes in ItemScale.SIZES). */
   public static boolean itemScale = false;
   public static float itemScaleGlobal = 1.0F;
   public static float itemScaleDistance = 0.0F;
   public static boolean chatSearch = true;
   public static boolean noPackWarnings = false;
   public static boolean joinSprint = false;
   /** Toggle Sprint Display: [Sprinting (Toggled)] on the HUD, movable in the HUD editor. */
   public static boolean sprintDisplay = false;
   public static int sprintDisplayStyle = 0;
   public static boolean sprintDisplaySneak = true;
   /** Toggle Sprint Display › Always Sprint: sprint all the time without holding a key. */
   public static boolean sprintDisplayAlways = false;
   public static int sprintDisplayColor = 0xFFFFFF;
   /** Fast Items: dropped items face you instead of spinning, flat items without sides. */
   public static boolean fastItems = false;
   public static boolean fastItemsShadows = true;
   public static boolean fastItemsSides = false;
   public static boolean fastItems3d = true;
   /** Jump circles and the drawn kill effects use Minecraft's own particles instead of drawn shapes. */
   public static boolean vanillaFx = true;
   public static final boolean[] fogOn = {false, false, false, false, false};
   public static final int[] fogColor = {0xC0D8FF, 0x6A1A1A, 0x2A1A40, 0x1E5AA8, 0xC84A10};
   public static final double[] fogDistance = {1.0, 1.0, 1.0, 1.0, 1.0};
   public static boolean hitParticles;
   public static int hitColor = 16739285;
   public static Effects.KillEffect killEffect = Effects.KillEffect.OFF;
   public static int killColor = 10320895;
   /** Lyrics HUD: on, look (LyricsHud.STYLES), colour, lines (0 = 1, 1 = 3, 2 = 5), size %, corner, background %, sync offset (s). */
   public static boolean lyrics = false;
   public static int lyricsStyle = 1;
   public static int lyricsColor = 0xFF8AD0;
   public static int lyricsLines = 1;
   public static int lyricsSize = 100;
   public static int lyricsCorner = 5;
   public static int lyricsBg = 40;
   public static double lyricsOffset = 0.0;
   public static boolean lyricsOnlyPlaying = true;
   public static boolean lyricsStatus = true;
   /** Where the lyrics show: 0 big in the sky, 1 on the screen (HUD), 2 both. */
   public static int lyricsPlace = 0;
   /** Kill sound: KillSounds.NAMES index (0 = off), volume and pitch in %, and whether it rises with your streak. */
   public static int killSound = 0;
   public static int killSoundVolume = 100;
   public static int killSoundPitch = 100;
   public static boolean killSoundStreak = true;
   public static boolean crystalOutline;
   public static int outlineColor = 14236671;
   public static boolean maceRing = true;
   public static int maceColor = 59903;
   public static boolean maceBoom;
   /** Mace smash look: MACE_STYLES (0 = the classic ring). */
   public static int maceStyle = 0;
   public static final String[] MACE_STYLES = {"Classic", "Frost", "Thunder", "Void", "Lava", "Crater", "Anime", "Gravity", "Shatter", "Impact", "Damage", "Moonfall"};
   public static boolean spearCharge = true;
   public static boolean totemParticles;
   public static int totemColor = 10320895;
   public static Effects.PopAnimation popAnimation = Effects.PopAnimation.NORMAL;
   public static boolean durabilityWarning = true;
   /** Your own nametag over your head in F5 (vanilla never shows it). */
   public static boolean ownNametag;
   /** Totem counter (replaces the TotemCounter mod): your totems on the HUD, coloured by how many. */
   public static boolean totemHud = true;
   /** 0 between hearts and hunger, 1 next to the hotbar, 2 top left, 3 top right, 4 bottom left. */
   public static int totemHudPos;
   /** Fine-tuning of where the counter sits (pixels). */
   public static int totemHudX;
   public static int totemHudY;
   public static boolean totemHudOwnPops;
   /** Pops behind names in the tab list. */
   public static boolean popsInTab = true;
   // --- modules (Modules page): fullbright, zoom, time/weather, block overlay, HUD bits, clean view
   public static boolean fullbright;
   public static boolean zoom = true;
   public static float zoomFactor = 4.0F;
   public static boolean zoomScroll = true;
   public static boolean zoomSmooth = true;
   public static boolean zoomSlowMouse = true;
   public static boolean timeChanger;
   public static int timeValue = 6000;
   public static boolean weatherChanger;
   public static int weatherMode;
   public static boolean blockOverlay;
   public static int blockOutlineColor = 0xFF5AB4;
   public static int blockFillColor = 0xFF5AB4;
   public static int blockFillOpacity = 20;
   public static float blockOutlineWidth = 2.5F;
   /** Block Overlay like Simple Block Overlay (1.38.0). */
   public static int blockOutlineOpacity = 40;
   public static boolean blockOutlineChroma = false;
   public static boolean blockFillChroma = false;
   public static float blockChromaSpeed = 0.25F;
   public static boolean blockNoOutline = false;
   public static boolean blockNoFill = false;
   public static boolean blockAlways = false;
   public static boolean blockAdventure = false;
   public static boolean blockSpectator = false;
   public static boolean blockHiddenHud = false;
   public static boolean blockHideBarrier = false;
   public static boolean blockHideGrass = false;
   public static boolean keystrokes;
   public static int keystrokesCorner = 1;
   public static boolean keystrokesCps = true;
   public static boolean keystrokesWasd = true;
   public static boolean keystrokesMouse = true;
   public static boolean keystrokesSpace = true;
   /** Keystrokes size in percent. */
   public static int keystrokesScale = 100;
   /** Totem counter number: 0 inside the totem, 1 above it, 2 under it. */
   public static int totemHudNumber;
   public static boolean pingDisplay;
   /** Ping module: your ping over your head in F5 and next to your bars in the tab list. */
   public static boolean pingF5 = true;
   public static boolean pingTab = true;
   public static boolean sprintAlways;
   public static boolean sprintHud;
   public static int infoCorner;
   public static boolean noHurtCam;
   public static boolean noVignette;
   public static boolean noPumpkin;
   public static boolean noDeathAnim;
   public static boolean potionGlint;
   public static boolean hideHelmet;
   public static boolean hideChest;
   public static boolean hideLegs;
   public static boolean hideBoots;
   public static boolean hideArmorOnlyMe = true;
   public static boolean transparentPlayers;
   public static int transparentOpacity = 40;
   public static boolean popChams;
   public static int popChamsColor = 0xFFD24A;
   /** Pop chams: also your own pops, fade over the life time (seconds), parts drifting apart, fill (colour above) and wireframe. */
   public static boolean popChamsSelf = false;
   public static boolean popChamsFade = true;
   public static double popChamsLife = 2.5;
   public static boolean popChamsDisperse = false;
   public static double popChamsSpeed = 1.5;
   public static double popChamsDistance = 1.0;
   public static boolean popChamsFill = true;
   public static int popChamsFillAlpha = 60;
   public static boolean popChamsWire = true;
   public static int popChamsWireColor = 0x6A2BFF;
   public static double popChamsWireThickness = 2.0;
   public static boolean ambience;
   public static int waterColor = 0x3F76E4;
   public static int grassColor = 0x79C05A;
   public static int foliageColor = 0x59AE30;
   public static boolean antiAlt;
   public static String antiAltName = "";
   public static String antiAltSkin = "";
   public static boolean hideInventoryModel;
   public static boolean crossbowTweaks;
   public static boolean friendNotify = true;
   public static boolean notifySound = true;
   public static boolean notifyRequests = true;
   public static boolean notifyOnline;
   /** Sound with Astra team announcements / messages in chat. */
   public static boolean announceSound = true;
   /** Astra team announcement / message ids already shown (AstraAdmin). */
   public static String announceSeen = "";
   public static boolean screenshotPreview = true;
   public static boolean screenshotCopy = true;
   public static boolean chatMarks = true;
   public static String chatMarkWords = "";
   public static boolean chatMarkSound = true;
   public static boolean chatTranslate;
   public static boolean crosshairAddons;
   public static boolean xhairOffhand = true;
   public static boolean xhairCooldown = true;
   public static int xhairTargetColor = 0xFF3B3B;
   public static boolean handChams;
   public static int handChamsColor = 0x9D7BFF;
   public static int handChamsOpacity = 45;
   public static boolean glowPlayers;
   public static int glowColor = 0xFF5AB4;
   public static boolean nametagPing;
   public static boolean musicKeys = true;
   public static int musicKeyPlay = -1;
   public static int musicKeyNext = -1;
   public static int musicKeyPrev = -1;
   public static int mcMusicKeySkip = -1;
   /** Astra Browser: the page it starts on, sound, downloads, the small HUD window and your bookmarks ("title<TAB>url" per line). */
   public static String browserHome = "https://duckduckgo.com";
   public static boolean browserAudio = true;
   public static boolean browserDownloads = false;
   public static boolean browserHud = false;
   public static int browserHudWidth = 260;
   public static String browserBookmarks = "DuckDuckGo\thttps://duckduckgo.com\nYouTube\thttps://www.youtube.com\nWikipedia\thttps://www.wikipedia.org";
   public static int mcMusicKeyPause = -1;
   public static boolean guiNoBlur;
   public static boolean guiDurability;
   public static boolean guiEffects;
   public static int guiEffectsSide = 0;
   public static boolean customTitle = true;
   /** While emoting: no cosmetics (cape, wings, hats…) and no items in the hands (only on your screen). */
   public static boolean emoteHideCosmetics = true;
   /** Worn cosmetics (back items, wings, hats, scarves, mini figures, pets) swing with your movement and a light wind. */
   public static boolean cosmeticPhysics = true;
   /** Walking or jumping ends an emote (off: you can move while you emote, a left click still ends it). */
   public static boolean emoteWalkStops = false;
   /** Own emote in first person: stay in first person and let the camera move with the emote. */
   public static boolean emoteFirstPerson = true;
   public static boolean emoteHideItems = true;
   /** Title screen: you in your skin with a Wardrobe button right of the buttons. */
   public static boolean titleWardrobe = true;
   /** The old winter look (snow on buttons and menus): removed in 2.1.9, always off. */
   public static boolean winterSnow = false;
   /** What falls in the menus: 0 snow, then MenuDeco.NAMES. */
   public static int menuDeco = 0;
   /** Bass boost: 0 off, then BassBoost.NAMES. */
   public static int bassBoost = 0;
   /** Theme effects behind the Astra menu: Ambience.NAMES (0 = off). */
   public static int menuFx = 0;
   public static boolean openKeyMoved;
   public static boolean pauseWardrobe = true;
   public static boolean hideGrass = false;
   public static boolean hideSeagrass = false;
   public static boolean scoreboardHide = false;
   public static int scoreboardScale = 100;
   public static int scoreboardY = 0;
   public static boolean armorHud = false;
   public static boolean armorHudVertical = true;
   public static boolean armorHudHands = true;
   public static int armorHudMode = 0;
   /** Durability text on the Hotbar and Simple styles: 0 percent, 1 number left, 2 none (just the item bars). */
   public static int armorHudText = 2;
   /** Armor HUD "Bars": the fill colour. */
   public static int armorHudBarColor = 0x55FF00;
   /** Armor HUD size (every style). */
   public static double armorHudScale = 1.0;
   public static boolean inventoryCredits = true;
   public static boolean zoomToggle = false;
   public static boolean zoomCinematic = false;
   public static boolean zoomHideHand = false;
   public static boolean chatHidden = false;
   public static boolean clips = false;
   public static int clipSeconds = 15;
   public static int clipWidth = 640;
   public static String ffmpegPath = "";
   /** GUI Tweaks › GUI scales (0 = the normal GUI scale; between 1 and 4.5, also 2.5 etc.). */
   public static double guiInventoryScale = 0;
   public static double guiHotbarScale = 0;
   public static double guiChatScale = 0;
   /** The HUD in game (crosshair, bars, everything without a screen open). */
   public static double guiHudScale = 0;
   public static int practiceKit = 4;
   public static boolean practiceFight = false;
   public static int practiceMove = 1;
   public static int practiceRetotem = 2;
   public static int practiceTotems = 0;
   public static boolean practiceRepair = true;
   public static String practiceArena = "Plains";
   public static int practiceLevel = 1;
   public static int practiceBots = 1;
   public static boolean practiceAutoRound = true;
   /** The bots' blast protection: 0 none, 1 single (leggings), 2 double (helmet and leggings). */
   public static int practiceBotBlast = 1;
   /** Player setting: resistance V in practice rounds (no damage). */
   public static boolean practiceResistance = false;
   public static int xhairStyle = 0;
   /** The drawn crosshair blends with the ground like the vanilla one (inverts it). */
   public static boolean xhairVanillaBlend = false;
   public static int xhairColor = 0xFFFFFF;
   public static int xhairLength = 6;
   public static int xhairThickness = 2;
   public static int xhairGap = 3;
   public static boolean xhairOutline = true;
   public static int glowStyle = 1;
   /** Glowing players, style Shader: how strongly the body is filled with the colour (%). */
   public static int glowFill = 30;
   /** Renders: second colour (Chams: outline colour; Gradient / Pulse / Rim: the other end). */
   public static int glowColor2 = 0xFF5AB4;
   /** Renders: thickness of the shell (1-10), animation speed (1-10). */
   public static int glowThickness = 3;
   public static int glowSpeed = 4;
   /** Renders: the vanilla outline on top of the style, visible through walls, and on yourself in F5. */
   public static boolean glowOutline = false;
   public static boolean glowSeeThrough = false;
   public static boolean glowSelf = false;
   /** Renders (More tab): only players closer than this many blocks (0 = no limit), not teammates, overall brightness (%). */
   public static int glowDistance = 0;
   public static boolean glowSkipTeam = false;
   public static int glowIntensity = 100;
   /** Renders hands: overall brightness (%). */
   public static int handIntensity = 100;
   /** Renders hands: style (0 Chams, 1 Pulse, 2 Rainbow, 3 Gradient, 4 Wireframe, 5 Rim light, 6 Soft aura), second colour, thickness, speed. */
   public static int handStyle = 0;
   public static int handColor2 = 0x55D6FF;
   public static int handThickness = 3;
   public static int handSpeed = 4;
   public static int crystalStyle = 1;
   /** Styles › Crystal: the inside of end crystals glows in a colour, strength 0-100. */
   public static boolean crystalCoreGlow = false;
   /** 3D Crystals: end crystals in your hand, on the ground and in item frames are the real spinning 3D crystal. */
   public static boolean crystal3d = false;
   /** Armor Glint: Blast Protection and Protection gear get their own glint colour. */
   public static boolean armorGlintBlast = false;
   public static int armorGlintBlastColor = 0xFF0000;
   /** Worn Blast Prot armour glows evenly in its colour all the time (the moving glint on top), not only where the pattern passes. Off until the look is approved. */
   public static boolean armorGlintBlastSteady = true;
   public static boolean armorGlintProt = false;
   public static int armorGlintProtColor = 0x3D7BFF;
   /** Smooth Hotbar: the selection frame glides between slots; speed 0-100. */
   public static boolean smoothHotbar = false;
   /** Trim Glow: armor trims shine at full brightness. */
   public static boolean trimGlow = false;
   /** Item Shadows: bigger, darker shadows under items on the ground; size 0-100. */
   public static boolean itemShadows = false;
   public static int itemShadowSize = 30;
   public static int smoothHotbarSpeed = 50;
   /** 0 = Auto: the colour of the crystal style you use. */
   public static int crystalCoreColor = 0;
   public static int crystalCoreStrength = 50;
   /** Styles › Textures › Ores: how strongly ores glow (1 soft … 4 max). */
   public static int glowOreLevel = 3;
   public static boolean waypoints = true;
   public static boolean waypointBeams = true;
   public static boolean waypointDeath = true;
   public static boolean maceGuard = false;
   public static int maceSize = 55;
   public static boolean autoReconnect = false;
   public static int autoReconnectDelay = 5;
   public static int autoReconnectTries = 3;
   public static float mainX;
   public static float mainY;
   public static float mainZ;
   public static float offX;
   public static float offY;
   public static float offZ;
   public static float mainSize = 1.0F;
   public static float offSize = 1.0F;
   public static boolean hitboxColours;
   /** Show the red eye-height box (the "headbox") and the blue look-direction line of hitboxes. */
   /** The Astra start-up animation over Minecraft's loading screen (and its preview in Design). */
   public static boolean launchAnimation = true;
   public static boolean hitboxEye = true;
   public static boolean hitboxLook = true;
   /** Hitbox line thickness in percent of Minecraft's. */
   public static int hitboxWidth = 100;
   /** Mouse Tweaks module (off by itself while the Mouse Tweaks mod is installed). */
   public static boolean mouseTweaks = true;
   /** Leave Confirm: Disconnect has to be clicked twice. */
   public static boolean leaveConfirm = true;
   /** Performance: FPS cap while Minecraft isn't the focused window (0 = no cap). */
   public static int perfUnfocusedFps = 30;
   /** Performance: FPS in the main menu (vanilla is always 60; 0 = vanilla). */
   /** Main menu FPS: 0 = vanilla 60, MENU_FPS_MONITOR = your monitor's refresh rate (standard). */
   public static int perfMenuFps = 261;
   public static final int MENU_FPS_MONITOR = 261;
   /** Performance: particles don't collide with blocks. */
   public static boolean perfNoParticlePhysics = false;
   /** Performance: block entities further than this many blocks aren't drawn (PERF_BE_OFF = vanilla). */
   public static int perfBlockEntityDistance = 64;
   public static final int PERF_BE_OFF = 64;
   /** Performance: keep NVIDIA's threaded optimization on (Sodium turns it off; Lunar doesn't). Next start. */
   public static boolean perfNvidiaThreaded = false;
   /** Performance › Video Settings: fullscreen mode, Fullscreen.BORDERLESS (0) or EXCLUSIVE (1). */
   public static int fullscreenMode = 0;
   public static boolean fullscreenModeLoaded;
   /** Performance: Sodium may only get 1 frame ahead of the screen (less input delay). */
   public static boolean perfLowLatency = true;
   /** 1.38 setting (anchor_optimizer). */
   public static boolean anchorOptimizer = true;
   /** 1.38 setting (shulker_preview). */
   public static boolean shulkerPreview = true;
   /** 1.38 setting (shulker_preview_bar). */
   public static boolean shulkerPreviewBar = true;
   /** 1.38 setting (shulker_tooltip). */
   public static boolean shulkerTooltip = true;
   /** 1.38 setting (shulker_tooltip_coloured). */
   public static boolean shulkerTooltipColoured = true;
   /** 1.38 setting (tier_tagger). */
   public static boolean tierTagger = false;
   /** 1.38 setting (tier_tagger_mode). */
   public static String tierTaggerMode = "vanilla";
   /** 1.38 setting (tier_tagger_highest). */
   public static int tierTaggerHighest = 1;
   /** 1.38 setting (tier_tagger_icons). */
   public static boolean tierTaggerIcons = true;
   /** 1.38 setting (tier_tagger_tab). */
   public static boolean tierTaggerTab = true;
   /** Tier Tagger: show retired tiers (RHT2), which list (0 MCTiers, 1 SubTiers), tiers in chat. */
   public static boolean tierTaggerRetired = true;
   public static int tierTaggerList = 0;
   public static boolean tierTaggerChat = true;
   /** 1.38 setting (tiers). */
   public static boolean tiers = false;
   /** 1.38 setting (tiers_mode). */
   public static String tiersMode = "crystal";
   /** 1.38 setting (tiers_display). */
   public static int tiersDisplay = 2;
   /** 1.38 setting (tiers_icons). */
   public static boolean tiersIcons = true;
   /** 1.38 setting (tiers_adaptive_separator). */
   public static boolean tiersAdaptiveSeparator = false;
   /** 1.38 setting (tiers_tab). */
   public static boolean tiersTab = true;
   public static boolean tiersChat = true;
   /** Tier icons: 0 Classic, 1 MCTiers, 2 Minecraft item textures. */
   public static int tierIconStyle = 2;
   /** 1.38 setting (perf_entity_limits). */
   public static boolean perfEntityLimits = false;
   /** 1.38 setting (perf_player_distance). */
   public static int perfPlayerDistance = 0;
   /** 1.38 setting (perf_mob_distance). */
   public static int perfMobDistance = 64;
   /** 1.38 setting (perf_item_distance). */
   public static int perfItemDistance = 48;
   /** 1.38 setting (perf_xp_distance). */
   public static int perfXpDistance = 32;
   /** 1.38 setting (perf_armor_stand_distance). */
   public static int perfArmorStandDistance = 48;
   /** 1.38 setting (perf_decoration_distance). */
   public static int perfDecorationDistance = 48;
   /** 1.38 setting (perf_projectile_distance). */
   public static int perfProjectileDistance = 0;
   /** 1.38 setting (perf_entity_culling). */
   public static boolean perfEntityCulling = false;
   /** Piles of dropped items / xp orbs: only a few per block are drawn. */
   public static boolean perfItemPiles = false;
   /** Items lying in or next to each other are drawn spread out, so all of them are seen. */
   public static boolean itemSpread = false;
   /** Modules that only went off because they were locked (no Astra+ at that moment): they come back on with the rank. */
   public static final java.util.Set<String> lockedOff = new java.util.LinkedHashSet<>();
   /** 1.38 setting (perf_particle_amount). */
   public static int perfParticleAmount = 100;
   /** 1.38 setting (perf_block_break_particles). */
   public static boolean perfBlockBreakParticles = true;
   /** 1.38 setting (perf_explosion_particles). */
   public static boolean perfExplosionParticles = true;
   /** InvSee Summary: list of picked items next to an /invsee inventory. */
   public static boolean invseeSummary = true;
   public static boolean invseeNames = true;
   /** InvSee Summary › Show armor durability: the player's armour (every material) with its durability. */
   public static boolean invseeArmor = true;
   /** Player › Client Kits (the Client Kits mod, rebuilt). */
   public static boolean clientKits = true;
   /** Also for every chest / container, not just /invsee. */
   public static boolean invseeEveryChest = false;
   public static int invseeBackground = 70;
   public static String invseeItems = "minecraft:totem_of_undying,minecraft:end_crystal,minecraft:enchanted_golden_apple";
   /** Player Totem Counter: silent /invsee every few seconds, totems above the nametag. */
   public static boolean totemScout = false;
   public static int totemScoutSeconds = 1;
   public static boolean totemScoutHud = false;
   /** Players the Totem Counter never looks up (comma separated, any case). */
   public static String totemScoutExclude = "";
   /** FPS Spoof (admins only): shown FPS = real FPS times this (1 = off). */
   public static double fpsSpoof = 1.0;
   /** Pause menu: Disconnect where Mod Menu's "Mods" button is, "Mods" below. */
   public static boolean pauseDisconnectUp = false;
   /** GUI Tweaks › Menu GUI scale: every menu (not inventories, not the chat) at its own GUI scale. 0 = normal. */
   public static double guiMenuScale = 0;
   /** Astra's own menu always at this GUI scale, whatever the game's GUI scale is (0 = like the rest). */
   /** Astra's menu always has this fixed size (no longer a setting). */
   public static final double guiAstraScale = 2;

   public static int hitboxColor = 16777215;
   public static int eyeColor = 16711680;
   public static int lookColor = 255;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private Effects() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_effects.json");
   }

   /** Settings of add-ons (com.astra.api.Addons), by add-on id. */
   public static JsonObject addonSettings = new JsonObject();
   /** The settings file as it was read at start (add-ons take older settings over from it). */
   public static JsonObject loadedSettings;

   public static void load() {
      Path f = file();
      if (Files.isRegularFile(f)) {
         try {
            JsonObject o = (JsonObject)GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
            if (o != null) {
               loadedSettings = o;
               addonSettings = o.has("addons") && o.get("addons").isJsonObject() ? o.getAsJsonObject("addons").deepCopy() : new JsonObject();
               apply(o);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Could not read effects settings", e);
            AtomicIo.keepBroken(f);
         }
      }
   }

   /** Takes over every setting found in o (missing ones keep their value). Used by load and by profiles. */
   /** A GUI scale setting: 0 (normal) or 1 … 4.5. */
   private static double scale(JsonObject o, String key, double now) {
      if (!o.has(key)) {
         return now;
      }

      double v = o.get(key).getAsDouble();
      return v <= 0 ? 0 : Math.max(1.0, Math.min(GuiScales.MAX, v));
   }

   public static void apply(JsonObject o) {

      popCounter = bool(o, "pop_counter", popCounter);
      popColor = color(o, "pop_color", popColor);
      popColorByCount = bool(o, "pop_color_by_count", popColorByCount);
      popNametag = bool(o, "pop_nametag", popNametag);
      popIcon = o.has("pop_icon") ? Math.floorMod(o.get("pop_icon").getAsInt(), POP_ICONS.length) : popIcon;
      popFormat = o.has("pop_format") ? Math.floorMod(o.get("pop_format").getAsInt(), POP_FORMATS.length) : popFormat;
      popLeft = bool(o, "pop_left", popLeft);
      popBold = bool(o, "pop_bold", popBold);
      popItalic = bool(o, "pop_italic", popItalic);
      popHud = bool(o, "pop_hud", popHud);
      popPanel = bool(o, "pop_panel", popPanel);
      popPanelStyle = o.has("pop_panel_style") ? Math.floorMod(o.get("pop_panel_style").getAsInt(), POP_PANEL_STYLES.length) : popPanelStyle;
      popPanelWho = o.has("pop_panel_who") ? Math.floorMod(o.get("pop_panel_who").getAsInt(), 2) : popPanelWho;
      tintOpacity = Math.max(0, Math.min(100, (int)num(o, "tint_opacity", tintOpacity)));
      tintTarget = o.has("tint_target") ? enumOr(Effects.TintTarget.class, o.get("tint_target").getAsString(), tintTarget) : tintTarget;
      damageTint = bool(o, "damage_tint", damageTint);
      tintColor = color(o, "tint_color", tintColor);
      tintGradient = bool(o, "tint_gradient", tintGradient);
      tintColor2 = color(o, "tint_color_2", tintColor2);
      hitParticles = bool(o, "hit_particles", hitParticles);
      fpsDisplay = bool(o, "fps_display", fpsDisplay);
      fpsColor = color(o, "fps_color", fpsColor);
      fpsBackground = bool(o, "fps_background", fpsBackground);
      motionBlur = bool(o, "motion_blur", motionBlur);
      jumpCircles = bool(o, "jump_circles", jumpCircles);
      noShieldAnimation = bool(o, "no_shield_animation", noShieldAnimation);
      showTags = bool(o, "show_tags", showTags);
      jumpCirclesAll = bool(o, "jump_circles_all", jumpCirclesAll);
      jumpCircleColor = color(o, "jump_circle_color", jumpCircleColor);
      Trails.apply(o);
      motionBlurStrength = o.has("motion_blur_strength") ? Math.max(1, Math.min(9, o.get("motion_blur_strength").getAsInt())) : motionBlurStrength;
      clientTrims = bool(o, "client_trims", clientTrims);
      for (int i = 0; i < 4; i++) {
         trimPattern[i] = o.has("trim_pattern_" + i) ? o.get("trim_pattern_" + i).getAsString() : trimPattern[i];
         trimMaterial[i] = o.has("trim_material_" + i) ? o.get("trim_material_" + i).getAsString() : trimMaterial[i];
      }

      customTotem = bool(o, "custom_totem", customTotem);
      totemStyle = o.has("totem_style") ? o.get("totem_style").getAsInt() : totemStyle;
      totemColor2 = color(o, "totem_color2", totemColor2);
      totemAmount = o.has("totem_amount") ? Math.max(0.25, Math.min(3.0, o.get("totem_amount").getAsDouble())) : totemAmount;
      totemModel = o.has("totem_model") ? o.get("totem_model").getAsInt() : totemModel;
      customFog = bool(o, "custom_fog", customFog);
      noRefreshScroll = bool(o, "no_refresh_scroll", noRefreshScroll);
      rankIcons = true; // always on since 2.2.4
      rankTheme = bool(o, "rank_theme", rankTheme);
      foodInfo = bool(o, "food_info", foodInfo);
      foodTooltip = bool(o, "food_tooltip", foodTooltip);
      foodSaturation = bool(o, "food_saturation", foodSaturation);
      foodPreview = bool(o, "food_preview", foodPreview);
      foodTooltipAlways = bool(o, "food_tooltip_always2", foodTooltipAlways);
      foodHealth = bool(o, "food_health", foodHealth);
      foodExhaustion = bool(o, "food_exhaustion", foodExhaustion);
      chatHeads = bool(o, "chat_heads", chatHeads);
      effectTimer = bool(o, "effect_timer", effectTimer);
      noReloadScreen = false; // RRLS module removed in 2.0.73
      clearFluids = bool(o, "clear_fluids", clearFluids);
      clearWater = bool(o, "clear_water", clearWater);
      clearLava = bool(o, "clear_lava", clearLava);
      clearSnow = bool(o, "clear_snow", clearSnow);
      chatTools = bool(o, "chat_tools", chatTools);
      commandKeys = bool(o, "command_keys", commandKeys);
      skyFx = bool(o, "sky_fx", skyFx);
      chatTime = bool(o, "chat_time", chatTime);
      chatStack = bool(o, "chat_stack", chatStack);
      chatLonger = bool(o, "chat_longer", chatLonger);
      chatCopy = bool(o, "chat_copy", chatCopy);
      chatNotify = bool(o, "chat_notify", chatNotify);
      chatNotifySound = bool(o, "chat_notify_sound", chatNotifySound);
      chatBubbles = bool(o, "chat_bubbles", chatBubbles);
      chatRestore = bool(o, "chat_restore", chatRestore);
      oldPotions = bool(o, "old_potions", oldPotions);
      oldPotionColours = bool(o, "old_potion_colours", oldPotionColours);
      fastQuit = bool(o, "fast_quit", fastQuit);
      perfTagDistance = o.has("perf_tag_distance") ? Math.max(0, Math.min(128, o.get("perf_tag_distance").getAsInt())) : perfTagDistance;
      perfFarParticles = bool(o, "perf_far_particles", perfFarParticles);
      perfFarParticleDistance = o.has("perf_far_particle_distance") ? Math.max(8, Math.min(96, o.get("perf_far_particle_distance").getAsInt())) : perfFarParticleDistance;
      lagSpikeGuard = bool(o, "lag_spike_guard", lagSpikeGuard);
      lowMemory = bool(o, "low_memory", lowMemory);
      farItems = bool(o, "far_items", farItems);
      freelook = bool(o, "freelook", freelook);
      freelookToggle = bool(o, "freelook_toggle", freelookToggle);
      lootBeams = bool(o, "loot_beams", lootBeams);
      lootBeamsRareOnly = bool(o, "loot_beams_rare_only", lootBeamsRareOnly);
      lootBeamHeight = o.has("loot_beam_height") ? Math.max(1, Math.min(12, o.get("loot_beam_height").getAsInt())) : lootBeamHeight;
      colorSaturationOn = bool(o, "color_saturation_on", colorSaturationOn);
      silverMoment = bool(o, "silver_moment", silverMoment);
      silverLength = o.has("silver_length") ? Math.max(50, Math.min(200, o.get("silver_length").getAsInt())) : silverLength;
      colorSaturation = o.has("color_saturation") ? Math.max(0, Math.min(200, o.get("color_saturation").getAsInt())) : colorSaturation;
      numericalEnchants = bool(o, "numerical_enchants", numericalEnchants);
      mountOpacity = bool(o, "mount_opacity", mountOpacity);
      mountOpacityValue = o.has("mount_opacity_value") ? Math.max(5, Math.min(100, o.get("mount_opacity_value").getAsInt())) : mountOpacityValue;
      darkGraph = bool(o, "dark_graph", darkGraph);
      fovChanger = bool(o, "fov_changer", fovChanger);
      fovSprint = o.has("fov_sprint") ? Math.max(0, Math.min(150, o.get("fov_sprint").getAsInt())) : fovSprint;
      fovFly = o.has("fov_fly") ? Math.max(0, Math.min(150, o.get("fov_fly").getAsInt())) : fovFly;
      fovBow = o.has("fov_bow") ? Math.max(0, Math.min(150, o.get("fov_bow").getAsInt())) : fovBow;
      logCleaner = bool(o, "log_cleaner", logCleaner);
      pauseCards = bool(o, "pause_cards", pauseCards);
      pauseCardsMusic = bool(o, "pause_cards_music", pauseCardsMusic);
      hitboxHurtColour = bool(o, "hitbox_hurt_colour", hitboxHurtColour);
      hitboxHurtColor = color(o, "hitbox_hurt_color", hitboxHurtColor);
      hitboxAimColour = bool(o, "hitbox_aim_colour", hitboxAimColour);
      hitboxAimColor = color(o, "hitbox_aim_color", hitboxAimColor);
      nametagStyle = bool(o, "nametag_style", nametagStyle);
      nametagScale = o.has("nametag_scale") ? Math.max(25, Math.min(300, o.get("nametag_scale").getAsInt())) : nametagScale;
      nametagHeight = o.has("nametag_height") ? Math.max(-100, Math.min(200, o.get("nametag_height").getAsInt())) : nametagHeight;
      nametagBg = bool(o, "nametag_bg", nametagBg);
      nametagBgColor = color(o, "nametag_bg_color", nametagBgColor);
      nametagBgOpacity = o.has("nametag_bg_opacity") ? Math.max(0, Math.min(100, o.get("nametag_bg_opacity").getAsInt())) : nametagBgOpacity;
      nametagShadow = bool(o, "nametag_shadow", nametagShadow);
      timeMode = o.has("time_mode") ? Math.max(0, Math.min(2, o.get("time_mode").getAsInt())) : timeMode;
      timeSpeed = o.has("time_speed") ? Math.max(1, Math.min(600, o.get("time_speed").getAsInt())) : timeSpeed;
      moonPhase = o.has("moon_phase") ? Math.max(0, Math.min(9, o.get("moon_phase").getAsInt())) : moonPhase;
      rainStrength = o.has("rain_strength") ? Math.max(0, Math.min(100, o.get("rain_strength").getAsInt())) : rainStrength;
      thunderStrength = o.has("thunder_strength") ? Math.max(0, Math.min(100, o.get("thunder_strength").getAsInt())) : thunderStrength;
      xhairFriends = bool(o, "xhair_friends", xhairFriends);
      xhairFriendColor = color(o, "xhair_friend_color", xhairFriendColor);
      xhairMobs = bool(o, "xhair_mobs", xhairMobs);
      xhairHostileColor = color(o, "xhair_hostile_color", xhairHostileColor);
      xhairPassiveColor = color(o, "xhair_passive_color", xhairPassiveColor);
      xhairElytraTint = bool(o, "xhair_elytra_tint", xhairElytraTint);
      xhairElytraColor = color(o, "xhair_elytra_color", xhairElytraColor);
      motionBlurHand = bool(o, "motion_blur_hand", motionBlurHand);
      menuAnim = bool(o, "menu_anim", menuAnim);
      menuAnimStyle = o.has("menu_anim_style") ? Math.max(0, Math.min(3, o.get("menu_anim_style").getAsInt())) : menuAnimStyle;
      menuAnimMillis = o.has("menu_anim_millis") ? Math.max(60, Math.min(800, o.get("menu_anim_millis").getAsInt())) : menuAnimMillis;
      menuAnimAstra = bool(o, "menu_anim_astra", menuAnimAstra);
      menuAnimPause = bool(o, "menu_anim_pause", menuAnimPause);
      menuAnimChat = bool(o, "menu_anim_chat", menuAnimChat);
      menuAnimTab = bool(o, "menu_anim_tab", menuAnimTab);
      menuAnimOther = bool(o, "menu_anim_other", menuAnimOther);
      betterGrass = bool(o, "better_grass", betterGrass);
      chatDesign = bool(o, "chat_design", chatDesign);
      chatSmooth = bool(o, "chat_smooth", chatSmooth);
      chatSmoothMs = o.has("chat_smooth_ms") ? Math.max(60, Math.min(600, o.get("chat_smooth_ms").getAsInt())) : chatSmoothMs;
      chatBgColor = color(o, "chat_bg_color", chatBgColor);
      chatBgOpacity = o.has("chat_bg_opacity") ? Math.max(-1, Math.min(100, o.get("chat_bg_opacity").getAsInt())) : chatBgOpacity;
      chatRoundInput = bool(o, "chat_round_input", chatRoundInput);
      effectBars = bool(o, "effect_bars", effectBars);
      effectBarsEffectColour = bool(o, "effect_bars_effect_colour", effectBarsEffectColour);
      tooltipScroll = bool(o, "tooltip_scroll", tooltipScroll);
      skinLayers3d = bool(o, "skin_layers_3d", skinLayers3d);
      // new key in 2.0.60: off for everyone once, then the player's own choice
      comboCounter = bool(o, "combo_counter", comboCounter);
      comboColor = color(o, "combo_color", comboColor);
      cooldownHud = bool(o, "cooldown_hud", cooldownHud);
      lowHealthWarning = bool(o, "low_health_warning", lowHealthWarning);
      lowHealthHearts = o.has("low_health_hearts") ? Math.max(1, Math.min(10, o.get("low_health_hearts").getAsInt())) : lowHealthHearts;
      lowHealthStrength = o.has("low_health_strength") ? Math.max(10, Math.min(100, o.get("low_health_strength").getAsInt())) : lowHealthStrength;
      hitSound = bool(o, "hit_sound", hitSound);
      hitSoundKind = o.has("hit_sound_kind") ? Math.max(0, Math.min(5, o.get("hit_sound_kind").getAsInt())) : hitSoundKind;
      hitSoundVolume = o.has("hit_sound_volume") ? Math.max(0, Math.min(100, o.get("hit_sound_volume").getAsInt())) : hitSoundVolume;
      hitSoundPitch = o.has("hit_sound_pitch") ? Math.max(0, Math.min(100, o.get("hit_sound_pitch").getAsInt())) : hitSoundPitch;
      armourBreakAlert = bool(o, "armour_break_alert", armourBreakAlert);
      armourBreakSound = bool(o, "armour_break_sound", armourBreakSound);
      // new key in 2.0.61: off for everyone once (with Sodium it rebuilt chunks too often)
      dynLights = bool(o, "dyn_lights2", dynLights);
      dynLightsHeld = bool(o, "dyn_lights_held", dynLightsHeld);
      dynLightsItems = bool(o, "dyn_lights_items", dynLightsItems);
      dynLightsFire = bool(o, "dyn_lights_fire", dynLightsFire);
      dynLightsSelf = bool(o, "dyn_lights_self", dynLightsSelf);
      dynLightsSpeed = o.has("dyn_lights_speed") ? Math.max(0, Math.min(2, o.get("dyn_lights_speed").getAsInt())) : dynLightsSpeed;
      dynLightsRange = o.has("dyn_lights_range") ? Math.max(8, Math.min(128, o.get("dyn_lights_range").getAsInt())) : dynLightsRange;
      dynLightsStrength = o.has("dyn_lights_strength") ? Math.max(20, Math.min(100, o.get("dyn_lights_strength").getAsInt())) : dynLightsStrength;
      skinLayersRange = o.has("skin_layers_range") ? Math.max(4, Math.min(64, o.get("skin_layers_range").getAsInt())) : skinLayersRange;
      skinLayersThickness = o.has("skin_layers_thickness") ? Math.max(5, Math.min(20, o.get("skin_layers_thickness").getAsInt())) : skinLayersThickness;
      betterGrassMode = o.has("better_grass_mode") ? Math.max(0, Math.min(1, o.get("better_grass_mode").getAsInt())) : betterGrassMode;
      afkScreen = bool(o, "afk_screen", afkScreen);
      afkMinutes = o.has("afk_minutes") ? Math.max(1, Math.min(60, o.get("afk_minutes").getAsInt())) : afkMinutes;
      logCleanerDays = o.has("log_cleaner_days") ? Math.max(1, Math.min(90, o.get("log_cleaner_days").getAsInt())) : logCleanerDays;
      windowLogo = bool(o, "window_logo3", windowLogo);
      cursorCenter = bool(o, "cursor_center", cursorCenter);
      farItemDistance = o.has("far_item_distance") ? Math.max(8, Math.min(128, o.get("far_item_distance").getAsInt())) : farItemDistance;
      shieldStatus = bool(o, "shield_status", shieldStatus);
      shieldFixes = bool(o, "shield_fixes", shieldFixes);
      nameSkinChanger = bool(o, "name_skin_changer", nameSkinChanger);
      bossBarToggle = bool(o, "bossbar_toggle", bossBarToggle);
      launchAnimation = true; // always on since 2.2.4
      noSwapAnim = bool(o, "no_swap_animation", noSwapAnim);
      fpsSettings = bool(o, "fps_settings", fpsSettings);
      fpsConeParticles = bool(o, "fps_cone_particles", fpsConeParticles);
      fpsCosmeticLod = bool(o, "fps_cosmetic_lod", fpsCosmeticLod);
      fpsCosmeticDist = (int)num(o, "fps_cosmetic_dist", fpsCosmeticDist);
      fpsTagLod = bool(o, "fps_tag_lod", fpsTagLod);
      fpsTagDist = (int)num(o, "fps_tag_dist", fpsTagDist);
      fpsAuto = bool(o, "fps_auto", fpsAuto);
      fpsAutoTarget = (int)num(o, "fps_auto_target", fpsAutoTarget);
      smallItems = bool(o, "small_items", smallItems);
      smallItemsScale = num(o, "small_items_scale", smallItemsScale);
      dropGuard = bool(o, "drop_guard", dropGuard);
      dropGuardIcon = bool(o, "drop_guard_icon", dropGuardIcon);
      dropGuardIconHotbar = bool(o, "drop_guard_icon_hotbar", dropGuardIconHotbar);
      holoOthers = bool(o, "holo_others", holoOthers);
      elytraTweaks = bool(o, "elytra_tweaks", elytraTweaks);
      elytraNoStand = bool(o, "elytra_no_stand", elytraNoStand);
      ht3ontop = bool(o, "ht3ontop", ht3ontop);
      frameMonitor = bool(o, "frame_monitor", frameMonitor);
      directionHud = bool(o, "direction_hud", directionHud);
      dirHudWaypoints = bool(o, "dirhud_waypoints", dirHudWaypoints);
      dirHudDegrees = bool(o, "dirhud_degrees", dirHudDegrees);
      invTools = bool(o, "inv_tools", invTools);
      invToolsSearch = bool(o, "inv_tools_search", invToolsSearch);
      invToolsLocks = bool(o, "inv_tools_locks", invToolsLocks);
      if (o.has("inv_locked_slots") && o.get("inv_locked_slots").isJsonArray()) {
         invLockedSlots.clear();
         for (var e : o.getAsJsonArray("inv_locked_slots")) {
            invLockedSlots.add(e.getAsInt());
         }
      }
      itemPhysics = bool(o, "item_physics", itemPhysics);
      itemPhysicsTumble = bool(o, "item_physics_tumble", itemPhysicsTumble);
      itemPhysicsFlat = bool(o, "item_physics_flat", itemPhysicsFlat);
      itemCounter = bool(o, "item_counter", itemCounter);
      itemCounterBg = bool(o, "item_counter_bg", itemCounterBg);
      if (o.has("item_counter_items") && o.get("item_counter_items").isJsonArray()) {
         itemCounterItems.clear();
         for (var e : o.getAsJsonArray("item_counter_items")) {
            itemCounterItems.add(e.getAsString());
         }
      }
      itemHighlightRarity = bool(o, "item_highlight_rarity", itemHighlightRarity);
      itemHighlightList = bool(o, "item_highlight_list", itemHighlightList);
      itemHighlightGround = bool(o, "item_highlight_ground", itemHighlightGround);
      itemHighlightColour = o.has("item_highlight_colour") ? Math.max(0, Math.min(5, o.get("item_highlight_colour").getAsInt())) : itemHighlightColour;
      if (o.has("item_highlight_items") && o.get("item_highlight_items").isJsonArray()) {
         itemHighlightItems.clear();
         for (var e : o.getAsJsonArray("item_highlight_items")) {
            itemHighlightItems.add(e.getAsString());
         }
      }
      clearBg = bool(o, "clear_bg", clearBg);
      clearBgContainers = bool(o, "clear_bg_containers", clearBgContainers);
      clearBgPause = bool(o, "clear_bg_pause", clearBgPause);
      clearBgMenus = bool(o, "clear_bg_menus", clearBgMenus);
      clearBgBlur = bool(o, "clear_bg_blur", clearBgBlur);
      clearBgChat = bool(o, "clear_bg_chat", clearBgChat);
      tntTimer = bool(o, "tnt_timer", tntTimer);
      badOpt = bool(o, "bad_opt", badOpt);
      badFarParticles = bool(o, "bad_far_particles", badFarParticles);
      badFarParticleDistance = o.has("bad_far_particle_distance") ? Math.max(8, Math.min(96, o.get("bad_far_particle_distance").getAsInt())) : badFarParticleDistance;
      badNoFarShadows = bool(o, "bad_no_far_shadows", badNoFarShadows);
      badFarEntityTicks = bool(o, "bad_far_entity_ticks", badFarEntityTicks);
      badSlowAnimTextures = bool(o, "bad_slow_anim_textures", badSlowAnimTextures);
      badSlowLightmap = bool(o, "bad_slow_lightmap", badSlowLightmap);
      dropGuardProfiles.clear();
      if (o.has("drop_guard_profiles") && o.get("drop_guard_profiles").isJsonArray()) {
         for (var pe : o.getAsJsonArray("drop_guard_profiles")) {
            var po = pe.getAsJsonObject();
            DropGuard.Profile pr = new DropGuard.Profile(po.has("name") ? po.get("name").getAsString() : "Profile");
            if (po.has("servers")) {
               po.getAsJsonArray("servers").forEach(x -> pr.servers.add(x.getAsString()));
            }

            if (po.has("items")) {
               po.getAsJsonArray("items").forEach(x -> pr.items.add(x.getAsString()));
            }

            dropGuardProfiles.add(pr);
         }
      }

      if (o.has("drop_guard_servers") && o.get("drop_guard_servers").isJsonArray()) {
         dropGuardServers.clear();
         for (var e : o.getAsJsonArray("drop_guard_servers")) {
            dropGuardServers.add(e.getAsString());
         }
      }

      if (o.has("drop_guard_items") && o.get("drop_guard_items").isJsonArray()) {
         dropGuardItems.clear();
         for (var e : o.getAsJsonArray("drop_guard_items")) {
            dropGuardItems.add(e.getAsString());
         }
      }

      noSwapMain = bool(o, "no_swap_main", noSwapMain);
      noSwapOff = bool(o, "no_swap_off", noSwapOff);
      bossBarVisible = bool(o, "bossbar_visible", bossBarVisible);
      hoverSound = o.has("hover_sound") ? Math.max(0, Math.min(7, o.get("hover_sound").getAsInt())) : hoverSound;
      // 2.1.6: Astra's own softer hover sound for everyone once (Tick, Pop and Click are still there to pick)
      if (!o.has("hover_sound_v2") && hoverSound != 0) {
         hoverSound = 4;
      }
      hoverSoundVolume = o.has("hover_sound_volume") ? Math.max(0, Math.min(100, o.get("hover_sound_volume").getAsInt())) : hoverSoundVolume;
      menuOpenSound = bool(o, "menu_open_sound", menuOpenSound);
      menuOpenSoundVolume = o.has("menu_open_sound_volume") ? Math.max(0, Math.min(100, o.get("menu_open_sound_volume").getAsInt())) : menuOpenSoundVolume;
      betterScreens = bool(o, "better_screens", betterScreens);
      bsPreventClose = bool(o, "bs_prevent_close", bsPreventClose);
      bsKeepCursor = bool(o, "bs_keep_cursor", bsKeepCursor);
      bsCursorTimer = o.has("bs_cursor_timer") ? Math.max(0, Math.min(10000, o.get("bs_cursor_timer").getAsInt())) : bsCursorTimer;
      bsClickOut = bool(o, "bs_click_out", bsClickOut);
      bsBgOpacity = o.has("bs_bg_opacity") ? Math.max(-1, Math.min(100, o.get("bs_bg_opacity").getAsInt())) : bsBgOpacity;
      bsTexOpacity = o.has("bs_tex_opacity") ? Math.max(0, Math.min(100, o.get("bs_tex_opacity").getAsInt())) : bsTexOpacity;
      bsLabelColor = o.has("bs_label_color") ? o.get("bs_label_color").getAsInt() : bsLabelColor;
      bsInvLabelColor = o.has("bs_inv_label_color") ? o.get("bs_inv_label_color").getAsInt() : bsInvLabelColor;
      bsNoRecipeShift = bool(o, "bs_no_recipe_shift", bsNoRecipeShift);
      keyOverlay = bool(o, "key_overlay", keyOverlay);
      keyOverlayLayout = o.has("key_overlay_layout") ? Math.max(0, Math.min(3, o.get("key_overlay_layout").getAsInt())) : keyOverlayLayout;
      keyOverlayTheme = o.has("key_overlay_theme") ? Math.max(0, Math.min(3, o.get("key_overlay_theme").getAsInt())) : keyOverlayTheme;
      keyOverlayAccent = o.has("key_overlay_accent") ? o.get("key_overlay_accent").getAsInt() : keyOverlayAccent;
      keyOverlayScale = o.has("key_overlay_scale") ? Math.max(0.5F, Math.min(5.0F, o.get("key_overlay_scale").getAsFloat())) : keyOverlayScale;
      keyOverlayMouse = bool(o, "key_overlay_mouse", keyOverlayMouse);
      cpsCounter = bool(o, "cps_counter", cpsCounter);
      cpsColor = o.has("cps_color") ? o.get("cps_color").getAsInt() : cpsColor;
      cpsShadow = bool(o, "cps_shadow", cpsShadow);
      cpsLabel = bool(o, "cps_label", cpsLabel);
      reachDisplay = bool(o, "reach_display", reachDisplay);
      reachLive = bool(o, "reach_live", reachLive);
      reachHit = bool(o, "reach_hit", reachHit);
      reachAvg = bool(o, "reach_avg", reachAvg);
      reachPlayersOnly = bool(o, "reach_players_only", reachPlayersOnly);
      reachDecimals = o.has("reach_decimals") ? Math.max(1, Math.min(10, o.get("reach_decimals").getAsInt())) : reachDecimals;
      reachColor = o.has("reach_color") ? o.get("reach_color").getAsInt() : reachColor;
      reachScale = o.has("reach_scale") ? Math.max(0.1F, Math.min(4.0F, o.get("reach_scale").getAsFloat())) : reachScale;
      reachShadow = bool(o, "reach_shadow", reachShadow);
      reachAvgCount = o.has("reach_avg_count") ? Math.max(2, Math.min(1024, o.get("reach_avg_count").getAsInt())) : reachAvgCount;
      xhairAddons = bool(o, "xhair_addons", xhairAddons);
      xhairAddonsThirdPerson = bool(o, "xhair_addons_third_person", xhairAddonsThirdPerson);
      xhairBlend = bool(o, "xhair_blend", xhairBlend);
      xhairIndicator = bool(o, "xhair_indicator", xhairIndicator);
      xhairIndicatorAll = bool(o, "xhair_indicator_all", xhairIndicatorAll);
      xhairElytra = bool(o, "xhair_elytra", xhairElytra);
      xhairHitmarker = bool(o, "xhair_hitmarker", xhairHitmarker);
      xhairHitmarkerOnAttack = bool(o, "xhair_hitmarker_on_attack", xhairHitmarkerOnAttack);
      xhairHitmarkerStopOnEnd = bool(o, "xhair_hitmarker_stop_on_end", xhairHitmarkerStopOnEnd);
      xhairShieldIndicator = bool(o, "xhair_shield_indicator", xhairShieldIndicator);
      xhairShieldBreak = bool(o, "xhair_shield_break", xhairShieldBreak);
      xhairShieldBreakStopOnEnd = bool(o, "xhair_shield_break_stop_on_end", xhairShieldBreakStopOnEnd);
      xhairIndicatorEntities = o.has("xhair_indicator_entities") ? o.get("xhair_indicator_entities").getAsString() : xhairIndicatorEntities;
      xhairHitmarkerDuration = o.has("xhair_hitmarker_duration") ? Math.max(0, Math.min(50, o.get("xhair_hitmarker_duration").getAsInt())) : xhairHitmarkerDuration;
      xhairIconX = o.has("xhair_icon_x") ? Math.max(-40, Math.min(40, o.get("xhair_icon_x").getAsInt())) : xhairIconX;
      xhairIconY = o.has("xhair_icon_y") ? Math.max(-40, Math.min(40, o.get("xhair_icon_y").getAsInt())) : xhairIconY;
      xhairIconScale = o.has("xhair_icon_scale") ? Math.max(0.5F, Math.min(3.0F, o.get("xhair_icon_scale").getAsFloat())) : xhairIconScale;
      xhairShieldBreakDuration = o.has("xhair_shield_break_duration") ? Math.max(0, Math.min(50, o.get("xhair_shield_break_duration").getAsInt())) : xhairShieldBreakDuration;
      itemHighlight = bool(o, "item_highlight", itemHighlight);
      itemHighlightHotbar = bool(o, "item_highlight_hotbar", itemHighlightHotbar);
      slotHighlight = bool(o, "slot_highlight", slotHighlight);
      itemHighlightCommon = bool(o, "item_highlight_common", itemHighlightCommon);
      itemHighlightFull = bool(o, "item_highlight_full", itemHighlightFull);
      itemHighlightGlow = bool(o, "item_highlight_glow", itemHighlightGlow);
      itemScale = bool(o, "item_scale", itemScale);
      itemScaleGlobal = o.has("item_scale_global") ? Math.max(0.1F, Math.min(5.0F, o.get("item_scale_global").getAsFloat())) : itemScaleGlobal;
      itemScaleDistance = o.has("item_scale_distance") ? Math.max(0.0F, Math.min(3.0F, o.get("item_scale_distance").getAsFloat())) : itemScaleDistance;
      ItemScale.load(o);
      chatSearch = bool(o, "chat_search", chatSearch);
      noPackWarnings = bool(o, "no_pack_warnings", noPackWarnings);
      joinSprint = bool(o, "join_sprint", joinSprint);
      sprintDisplay = bool(o, "sprint_display", sprintDisplay);
      sprintDisplaySneak = bool(o, "sprint_display_sneak", sprintDisplaySneak);
      sprintDisplayAlways = bool(o, "sprint_display_always", sprintDisplayAlways);
      sprintDisplayStyle = o.has("sprint_display_style") ? o.get("sprint_display_style").getAsInt() : sprintDisplayStyle;
      sprintDisplayColor = o.has("sprint_display_color") ? o.get("sprint_display_color").getAsInt() : sprintDisplayColor;
      fastItems = bool(o, "fast_items", fastItems);
      fastItemsShadows = bool(o, "fast_items_shadows", fastItemsShadows);
      fastItemsSides = bool(o, "fast_items_sides", fastItemsSides);
      fastItems3d = bool(o, "fast_items_3d", fastItems3d);
      vanillaFx = bool(o, "vanilla_fx", vanillaFx);
      for (int i = 0; i < 5; i++) {
         fogOn[i] = bool(o, "fog_on_" + i, fogOn[i]);
         fogColor[i] = color(o, "fog_color_" + i, fogColor[i]);
         fogDistance[i] = o.has("fog_distance_" + i) ? Math.max(0.05, Math.min(4.0, o.get("fog_distance_" + i).getAsDouble())) : fogDistance[i];
      }
      fpsCorner = Math.max(0, Math.min(3, (int)num(o, "fps_corner", fpsCorner)));
      hitColor = color(o, "hit_color", hitColor);
      killEffect = o.has("kill_effect") ? enumOr(Effects.KillEffect.class, o.get("kill_effect").getAsString(), killEffect) : killEffect;
      killColor = color(o, "kill_color", killColor);
      lyrics = bool(o, "lyrics", lyrics);
      lyricsStyle = o.has("lyrics_style") ? Math.floorMod(o.get("lyrics_style").getAsInt(), LyricsHud.STYLES.length) : lyricsStyle;
      lyricsColor = color(o, "lyrics_color", lyricsColor);
      lyricsLines = o.has("lyrics_lines") ? Math.max(0, Math.min(2, o.get("lyrics_lines").getAsInt())) : lyricsLines;
      lyricsSize = o.has("lyrics_size") ? Math.max(50, Math.min(250, o.get("lyrics_size").getAsInt())) : lyricsSize;
      lyricsCorner = o.has("lyrics_corner") ? Math.max(0, Math.min(7, o.get("lyrics_corner").getAsInt())) : lyricsCorner;
      lyricsBg = o.has("lyrics_bg") ? Math.max(0, Math.min(100, o.get("lyrics_bg").getAsInt())) : lyricsBg;
      lyricsOffset = o.has("lyrics_offset") ? Math.max(-5.0, Math.min(5.0, o.get("lyrics_offset").getAsDouble())) : lyricsOffset;
      lyricsOnlyPlaying = bool(o, "lyrics_only_playing", lyricsOnlyPlaying);
      lyricsStatus = bool(o, "lyrics_status", lyricsStatus);
      lyricsPlace = o.has("lyrics_place") ? Math.max(0, Math.min(2, o.get("lyrics_place").getAsInt())) : lyricsPlace;
      killSound = o.has("kill_sound") ? Math.floorMod(o.get("kill_sound").getAsInt(), KillSounds.NAMES.length) : killSound;
      killSoundVolume = o.has("kill_sound_volume") ? Math.max(0, Math.min(200, o.get("kill_sound_volume").getAsInt())) : killSoundVolume;
      killSoundPitch = o.has("kill_sound_pitch") ? Math.max(50, Math.min(200, o.get("kill_sound_pitch").getAsInt())) : killSoundPitch;
      killSoundStreak = bool(o, "kill_sound_streak", killSoundStreak);
      // The old "Crystal Glow" module is gone: whoever had it on gets Crystal Glow from the Crystal styles instead.
      if (bool(o, "crystal_outline", false)) {
         try {
            com.astra.studio.config.ModConfig c = com.astra.studio.config.ModConfig.get();
            if (!c.crystalGlowOn) {
               c.crystalGlowOn = true;
               c.save();
            }
         } catch (RuntimeException ignored) {
         }
      }

      crystalOutline = false;
      outlineColor = color(o, "outline_color", outlineColor);
      maceRing = bool(o, "mace_ring", maceRing);
      maceColor = color(o, "mace_color", maceColor);
      maceBoom = bool(o, "mace_boom", maceBoom);
      maceStyle = o.has("mace_style") ? Math.floorMod(o.get("mace_style").getAsInt(), MACE_STYLES.length) : maceStyle;
      spearCharge = bool(o, "spear_charge", spearCharge);
      totemParticles = bool(o, "totem_particles", totemParticles);
      totemColor = color(o, "totem_color", totemColor);
      popAnimation = o.has("pop_animation") ? enumOr(Effects.PopAnimation.class, o.get("pop_animation").getAsString(), popAnimation) : popAnimation;
      durabilityWarning = bool(o, "durability_warning", durabilityWarning);
      ownNametag = bool(o, "own_nametag", ownNametag);
      totemHud = bool(o, "totem_hud", totemHud);
      totemHudPos = o.has("totem_hud_pos") ? Math.floorMod(o.get("totem_hud_pos").getAsInt(), 5) : totemHudPos;
      totemHudX = o.has("totem_hud_x") ? o.get("totem_hud_x").getAsInt() : totemHudX;
      totemHudY = o.has("totem_hud_y") ? o.get("totem_hud_y").getAsInt() : totemHudY;
      totemHudOwnPops = bool(o, "totem_hud_own_pops", totemHudOwnPops);
      popsInTab = bool(o, "pops_in_tab", popsInTab);
      fullbright = bool(o, "fullbright", fullbright);
      zoom = bool(o, "zoom", zoom);
      zoomFactor = o.has("zoom_factor") ? o.get("zoom_factor").getAsFloat() : zoomFactor;
      zoomScroll = bool(o, "zoom_scroll", zoomScroll);
      zoomSmooth = bool(o, "zoom_smooth", zoomSmooth);
      zoomSlowMouse = bool(o, "zoom_slow_mouse", zoomSlowMouse);
      timeChanger = bool(o, "time_changer", timeChanger);
      timeValue = o.has("time_value") ? o.get("time_value").getAsInt() : timeValue;
      weatherChanger = bool(o, "weather_changer", weatherChanger);
      weatherMode = o.has("weather_mode") ? Math.floorMod(o.get("weather_mode").getAsInt(), 3) : weatherMode;
      blockOverlay = bool(o, "block_overlay", blockOverlay);
      blockOutlineColor = color(o, "block_outline_color", blockOutlineColor);
      blockFillColor = color(o, "block_fill_color", blockFillColor);
      blockFillOpacity = o.has("block_fill_opacity") ? o.get("block_fill_opacity").getAsInt() : blockFillOpacity;
      blockOutlineWidth = o.has("block_outline_width") ? o.get("block_outline_width").getAsFloat() : blockOutlineWidth;
      blockOutlineOpacity = o.has("block_outline_opacity") ? o.get("block_outline_opacity").getAsInt() : blockOutlineOpacity;
      blockOutlineChroma = bool(o, "block_outline_chroma", blockOutlineChroma);
      blockFillChroma = bool(o, "block_fill_chroma", blockFillChroma);
      blockChromaSpeed = o.has("block_chroma_speed") ? o.get("block_chroma_speed").getAsFloat() : blockChromaSpeed;
      blockNoOutline = bool(o, "block_no_outline", blockNoOutline);
      blockNoFill = bool(o, "block_no_fill", blockNoFill);
      blockAlways = bool(o, "block_always", blockAlways);
      blockAdventure = bool(o, "block_adventure", blockAdventure);
      blockSpectator = bool(o, "block_spectator", blockSpectator);
      blockHiddenHud = bool(o, "block_hidden_hud", blockHiddenHud);
      blockHideBarrier = bool(o, "block_hide_barrier", blockHideBarrier);
      blockHideGrass = bool(o, "block_hide_grass", blockHideGrass);
      keystrokes = bool(o, "keystrokes", keystrokes);
      keystrokesCorner = o.has("keystrokes_corner") ? Math.floorMod(o.get("keystrokes_corner").getAsInt(), 4) : keystrokesCorner;
      keystrokesCps = bool(o, "keystrokes_cps", keystrokesCps);
      keystrokesWasd = bool(o, "keystrokes_wasd", keystrokesWasd);
      keystrokesMouse = bool(o, "keystrokes_mouse", keystrokesMouse);
      keystrokesSpace = bool(o, "keystrokes_space", keystrokesSpace);
      keystrokesScale = o.has("keystrokes_scale") ? Math.max(50, Math.min(200, o.get("keystrokes_scale").getAsInt())) : keystrokesScale;
      totemHudNumber = o.has("totem_hud_number") ? Math.floorMod(o.get("totem_hud_number").getAsInt(), 3) : totemHudNumber;
      pingDisplay = bool(o, "ping_display", pingDisplay);
      pingF5 = bool(o, "ping_f5", pingF5);
      pingTab = bool(o, "ping_tab", pingTab);
      sprintAlways = bool(o, "sprint_always", sprintAlways);
      sprintHud = bool(o, "sprint_hud", sprintHud);
      infoCorner = o.has("info_corner") ? Math.floorMod(o.get("info_corner").getAsInt(), 4) : infoCorner;
      noHurtCam = bool(o, "no_hurt_cam", noHurtCam);
      noVignette = bool(o, "no_vignette", noVignette);
      noPumpkin = bool(o, "no_pumpkin", noPumpkin);
      noDeathAnim = bool(o, "no_death_anim", noDeathAnim);
      potionGlint = bool(o, "potion_glint", potionGlint);
      hideHelmet = bool(o, "hide_helmet", hideHelmet);
      hideChest = bool(o, "hide_chest", hideChest);
      hideLegs = bool(o, "hide_legs", hideLegs);
      hideBoots = bool(o, "hide_boots", hideBoots);
      hideArmorOnlyMe = bool(o, "hide_armor_only_me", hideArmorOnlyMe);
      transparentPlayers = bool(o, "transparent_players", transparentPlayers);
      transparentOpacity = o.has("transparent_opacity") ? o.get("transparent_opacity").getAsInt() : transparentOpacity;
      popChams = bool(o, "pop_chams", popChams);
      popChamsColor = color(o, "pop_chams_color", popChamsColor);
      popChamsSelf = bool(o, "pop_chams_self", popChamsSelf);
      popChamsFade = bool(o, "pop_chams_fade", popChamsFade);
      popChamsLife = o.has("pop_chams_life") ? Math.max(0.5, Math.min(6.0, o.get("pop_chams_life").getAsDouble())) : popChamsLife;
      popChamsDisperse = bool(o, "pop_chams_disperse", popChamsDisperse);
      popChamsSpeed = o.has("pop_chams_speed") ? Math.max(0.0, Math.min(10.0, o.get("pop_chams_speed").getAsDouble())) : popChamsSpeed;
      popChamsDistance = o.has("pop_chams_distance") ? Math.max(0.0, Math.min(8.0, o.get("pop_chams_distance").getAsDouble())) : popChamsDistance;
      popChamsFill = bool(o, "pop_chams_fill", popChamsFill);
      popChamsFillAlpha = o.has("pop_chams_fill_alpha") ? Math.max(5, Math.min(100, o.get("pop_chams_fill_alpha").getAsInt())) : popChamsFillAlpha;
      popChamsWire = bool(o, "pop_chams_wire", popChamsWire);
      popChamsWireColor = color(o, "pop_chams_wire_color", popChamsWireColor);
      popChamsWireThickness = o.has("pop_chams_wire_thickness") ? Math.max(0.0, Math.min(5.0, o.get("pop_chams_wire_thickness").getAsDouble())) : popChamsWireThickness;
      ambience = bool(o, "ambience", ambience);
      waterColor = color(o, "water_color", waterColor);
      grassColor = color(o, "grass_color", grassColor);
      foliageColor = color(o, "foliage_color", foliageColor);
      antiAlt = bool(o, "anti_alt", antiAlt);
      antiAltName = o.has("anti_alt_name") ? o.get("anti_alt_name").getAsString() : antiAltName;
      antiAltSkin = o.has("anti_alt_skin") ? o.get("anti_alt_skin").getAsString() : antiAltSkin;
      hideInventoryModel = bool(o, "hide_inventory_model", hideInventoryModel);
      crossbowTweaks = bool(o, "crossbow_tweaks", crossbowTweaks);
      friendNotify = bool(o, "friend_notify", friendNotify);
      notifySound = bool(o, "notify_sound", notifySound);
      notifyRequests = bool(o, "notify_requests", notifyRequests);
      notifyOnline = bool(o, "notify_online", notifyOnline);
      announceSound = bool(o, "announce_sound", announceSound);
      announceSeen = o.has("announce_seen") ? o.get("announce_seen").getAsString() : announceSeen;
      screenshotPreview = bool(o, "screenshot_preview", screenshotPreview);
      // on for everyone once (1.54): new key, the old "off" doesn't count anymore
      screenshotCopy = bool(o, "screenshot_copy_v2", true);
      chatMarks = bool(o, "chat_marks", chatMarks);
      chatMarkWords = o.has("chat_mark_words") ? o.get("chat_mark_words").getAsString() : chatMarkWords;
      chatMarkSound = bool(o, "chat_mark_sound", chatMarkSound);
      chatTranslate = bool(o, "chat_translate", chatTranslate);
      crosshairAddons = bool(o, "crosshair_addons", crosshairAddons);
      xhairOffhand = bool(o, "xhair_offhand", xhairOffhand);
      xhairCooldown = bool(o, "xhair_cooldown", xhairCooldown);
      xhairTargetColor = color(o, "xhair_target_color", xhairTargetColor);
      handChams = bool(o, "hand_chams", handChams);
      handChamsColor = color(o, "hand_chams_color", handChamsColor);
      handChamsOpacity = o.has("hand_chams_opacity") ? o.get("hand_chams_opacity").getAsInt() : handChamsOpacity;
      glowPlayers = bool(o, "glow_players", glowPlayers);
      glowColor = color(o, "glow_color", glowColor);
      nametagPing = bool(o, "nametag_ping", nametagPing);
      musicKeys = bool(o, "music_keys", musicKeys);
      musicKeyPlay = o.has("music_key_play") ? o.get("music_key_play").getAsInt() : musicKeyPlay;
      musicKeyNext = o.has("music_key_next") ? o.get("music_key_next").getAsInt() : musicKeyNext;
      musicKeyPrev = o.has("music_key_prev") ? o.get("music_key_prev").getAsInt() : musicKeyPrev;
      browserHome = o.has("browser_home") ? o.get("browser_home").getAsString() : browserHome;
      browserAudio = bool(o, "browser_audio", browserAudio);
      browserDownloads = bool(o, "browser_downloads", browserDownloads);
      browserHud = bool(o, "browser_hud", browserHud);
      browserHudWidth = o.has("browser_hud_width") ? o.get("browser_hud_width").getAsInt() : browserHudWidth;
      browserBookmarks = o.has("browser_bookmarks") ? o.get("browser_bookmarks").getAsString() : browserBookmarks;
      mcMusicKeySkip = o.has("mc_music_key_skip") ? o.get("mc_music_key_skip").getAsInt() : mcMusicKeySkip;
      mcMusicKeyPause = o.has("mc_music_key_pause") ? o.get("mc_music_key_pause").getAsInt() : mcMusicKeyPause;
      guiNoBlur = bool(o, "gui_no_blur", guiNoBlur);
      guiDurability = bool(o, "gui_durability", guiDurability);
      guiEffects = bool(o, "gui_effects", guiEffects);
      guiEffectsSide = o.has("gui_effects_side") ? o.get("gui_effects_side").getAsInt() : guiEffectsSide;
      hideGrass = bool(o, "hide_grass", hideGrass);
      hideSeagrass = bool(o, "hide_seagrass", hideSeagrass);
      scoreboardHide = bool(o, "scoreboard_hide", scoreboardHide);
      scoreboardScale = o.has("scoreboard_scale") ? o.get("scoreboard_scale").getAsInt() : scoreboardScale;
      scoreboardY = o.has("scoreboard_y") ? o.get("scoreboard_y").getAsInt() : scoreboardY;
      armorHud = bool(o, "armor_hud", armorHud);
      armorHudVertical = bool(o, "armor_hud_vertical", armorHudVertical);
      armorHudHands = bool(o, "armor_hud_hands", armorHudHands);
      armorHudMode = o.has("armor_hud_mode") ? o.get("armor_hud_mode").getAsInt() : armorHudMode;
      armorHudText = o.has("armor_hud_text") ? Math.max(0, Math.min(2, o.get("armor_hud_text").getAsInt())) : armorHudText;
      armorHudBarColor = color(o, "armor_hud_bar_color", armorHudBarColor);
      armorHudScale = o.has("armor_hud_scale") ? Math.max(0.5, Math.min(2.0, o.get("armor_hud_scale").getAsDouble())) : armorHudScale;
      inventoryCredits = true; // always on since 2.2.4
      zoomToggle = bool(o, "zoom_toggle", zoomToggle);
      zoomCinematic = bool(o, "zoom_cinematic", zoomCinematic);
      zoomHideHand = bool(o, "zoom_hide_hand", zoomHideHand);
      chatHidden = bool(o, "chat_hidden", chatHidden);
      clips = bool(o, "clips", clips);
      clipSeconds = o.has("clip_seconds") ? o.get("clip_seconds").getAsInt() : clipSeconds;
      clipWidth = o.has("clip_width") ? o.get("clip_width").getAsInt() : clipWidth;
      ffmpegPath = o.has("ffmpeg_path") ? o.get("ffmpeg_path").getAsString() : ffmpegPath;
      guiInventoryScale = scale(o, "gui_inventory_scale", guiInventoryScale);
      guiHotbarScale = scale(o, "gui_hotbar_scale", guiHotbarScale);
      guiChatScale = scale(o, "gui_chat_scale", guiChatScale);
      guiHudScale = scale(o, "gui_hud_scale", guiHudScale);
      practiceKit = o.has("practice_kit") ? o.get("practice_kit").getAsInt() : practiceKit;
      practiceFight = bool(o, "practice_fight", practiceFight);
      practiceMove = o.has("practice_move") ? o.get("practice_move").getAsInt() : practiceMove;
      practiceRetotem = o.has("practice_retotem") ? o.get("practice_retotem").getAsInt() : practiceRetotem;
      practiceTotems = o.has("practice_totems") ? o.get("practice_totems").getAsInt() : practiceTotems;
      practiceRepair = bool(o, "practice_repair", practiceRepair);
      practiceArena = o.has("practice_arena") ? o.get("practice_arena").getAsString() : practiceArena;
      practiceLevel = o.has("practice_level") ? o.get("practice_level").getAsInt() : practiceLevel;
      practiceBots = o.has("practice_bots") ? o.get("practice_bots").getAsInt() : practiceBots;
      practiceAutoRound = bool(o, "practice_auto_round", practiceAutoRound);
      practiceBotBlast = o.has("practice_bot_blast") ? o.get("practice_bot_blast").getAsInt() : practiceBotBlast;
      practiceResistance = bool(o, "practice_resistance", practiceResistance);
      xhairStyle = o.has("xhair_style") ? o.get("xhair_style").getAsInt() : xhairStyle;
      xhairColor = o.has("xhair_color") ? o.get("xhair_color").getAsInt() : xhairColor;
      xhairLength = o.has("xhair_length") ? o.get("xhair_length").getAsInt() : xhairLength;
      xhairThickness = o.has("xhair_thickness") ? o.get("xhair_thickness").getAsInt() : xhairThickness;
      xhairGap = o.has("xhair_gap") ? o.get("xhair_gap").getAsInt() : xhairGap;
      xhairOutline = bool(o, "xhair_outline", xhairOutline);
      xhairVanillaBlend = bool(o, "xhair_vanilla_blend", xhairVanillaBlend);
      glowStyle = o.has("glow_style") ? o.get("glow_style").getAsInt() : glowStyle;
      glowFill = o.has("glow_fill") ? Math.max(0, Math.min(100, o.get("glow_fill").getAsInt())) : glowFill;
      // Renders 1.96: older saves had no second colour (the outline was the glow colour) and no see-through switch (only "Outline" went through walls).
      glowColor2 = color(o, "glow_color2", glowColor);
      glowThickness = o.has("glow_thickness") ? Math.max(1, Math.min(10, o.get("glow_thickness").getAsInt())) : glowThickness;
      glowSpeed = o.has("glow_speed") ? Math.max(1, Math.min(10, o.get("glow_speed").getAsInt())) : glowSpeed;
      // "glow_outline2": the looks draw their own clean edges now, so Minecraft's thick outline on top starts off again
      glowOutline = bool(o, "glow_outline2", glowOutline);
      glowSeeThrough = bool(o, "glow_see_through", glowStyle == 0);
      glowSelf = bool(o, "glow_self", glowSelf);
      glowDistance = Math.max(0, Math.min(128, (int)num(o, "glow_distance", glowDistance)));
      glowSkipTeam = bool(o, "glow_skip_team", glowSkipTeam);
      glowIntensity = Math.max(20, Math.min(200, (int)num(o, "glow_intensity", glowIntensity)));
      handIntensity = Math.max(20, Math.min(200, (int)num(o, "hand_intensity", handIntensity)));
      handStyle = o.has("hand_style") ? Math.max(0, Math.min(10, o.get("hand_style").getAsInt())) : handStyle;
      handColor2 = color(o, "hand_color2", handColor2);
      handThickness = o.has("hand_thickness") ? Math.max(1, Math.min(10, o.get("hand_thickness").getAsInt())) : handThickness;
      handSpeed = o.has("hand_speed") ? Math.max(1, Math.min(10, o.get("hand_speed").getAsInt())) : handSpeed;
      glowStyle = Math.max(0, Math.min(11, glowStyle));
      crystalStyle = o.has("crystal_style") ? o.get("crystal_style").getAsInt() : crystalStyle;
      crystalCoreGlow = bool(o, "crystal_core_glow", crystalCoreGlow);
      crystal3d = bool(o, "crystal_3d", crystal3d);
      armorGlintBlast = bool(o, "armor_glint_blast", armorGlintBlast);
      armorGlintBlastColor = color(o, "armor_glint_blast_color", armorGlintBlastColor);
      if ((armorGlintBlastColor & 0xFFFFFF) == 0xFF2B2B) { armorGlintBlastColor = 0xFF0000; } // old default, now a stronger red
      armorGlintBlastSteady = bool(o, "armor_glint_blast_steady", armorGlintBlastSteady);
      armorGlintProt = bool(o, "armor_glint_prot", armorGlintProt);
      armorGlintProtColor = color(o, "armor_glint_prot_color", armorGlintProtColor);
      smoothHotbar = bool(o, "smooth_hotbar", smoothHotbar);
      trimGlow = bool(o, "trim_glow", trimGlow);
      itemShadows = bool(o, "item_shadows", itemShadows);
      itemShadowSize = o.has("item_shadow_size") ? Math.max(0, Math.min(100, o.get("item_shadow_size").getAsInt())) : itemShadowSize;
      smoothHotbarSpeed = o.has("smooth_hotbar_speed") ? Math.max(0, Math.min(100, o.get("smooth_hotbar_speed").getAsInt())) : smoothHotbarSpeed;
      crystalCoreColor = color(o, "crystal_core_color", crystalCoreColor);
      crystalCoreStrength = o.has("crystal_core_strength") ? Math.max(0, Math.min(100, o.get("crystal_core_strength").getAsInt())) : crystalCoreStrength;
      glowOreLevel = o.has("glow_ore_level") ? Math.max(1, Math.min(4, o.get("glow_ore_level").getAsInt())) : glowOreLevel;
      waypoints = bool(o, "waypoints", waypoints);
      waypointBeams = bool(o, "waypoint_beams", waypointBeams);
      waypointDeath = bool(o, "waypoint_death", waypointDeath);
      maceGuard = bool(o, "mace_guard", maceGuard);
      maceSize = o.has("mace_size") ? o.get("mace_size").getAsInt() : maceSize;
      autoReconnect = bool(o, "auto_reconnect", autoReconnect);
      autoReconnectDelay = o.has("auto_reconnect_delay") ? o.get("auto_reconnect_delay").getAsInt() : autoReconnectDelay;
      autoReconnectTries = o.has("auto_reconnect_tries") ? o.get("auto_reconnect_tries").getAsInt() : autoReconnectTries;
      customTitle = true; // always on since 2.2.4 (the title background)
      emoteHideCosmetics = bool(o, "emote_hide_cosmetics", emoteHideCosmetics);
      cosmeticPhysics = bool(o, "cosmetic_physics", cosmeticPhysics);
      emoteWalkStops = bool(o, "emote_walk_stops", emoteWalkStops);
      emoteFirstPerson = bool(o, "emote_first_person", emoteFirstPerson);
      emoteHideItems = bool(o, "emote_hide_items", emoteHideItems);
      titleWardrobe = bool(o, "title_wardrobe", titleWardrobe);
      winterSnow = false;
      bassBoost = o.has("bass_boost") ? Math.floorMod(o.get("bass_boost").getAsInt(), BassBoost.NAMES.length) : 0;
      menuDeco = o.has("menu_deco") ? Math.floorMod(o.get("menu_deco").getAsInt(), MenuDeco.NAMES.length) : 0;
      menuFx = o.has("menu_fx") ? Math.floorMod(o.get("menu_fx").getAsInt(), Ambience.NAMES.length) : menuFx;
      pauseWardrobe = bool(o, "pause_wardrobe", pauseWardrobe);
      openKeyMoved = bool(o, "open_key_rshift", openKeyMoved);
      mainX = num(o, "main_x", 0.0F);
      mainY = num(o, "main_y", 0.0F);
      mainZ = num(o, "main_z", 0.0F);
      offX = num(o, "off_x", 0.0F);
      offY = num(o, "off_y", 0.0F);
      offZ = num(o, "off_z", 0.0F);
      mainSize = num(o, "main_size", 1.0F);
      offSize = num(o, "off_size", 1.0F);
      hitboxColours = bool(o, "hitbox_colours", hitboxColours);
      hitboxEye = bool(o, "hitbox_eye", hitboxEye);
      hitboxLook = bool(o, "hitbox_look", hitboxLook);
      hitboxWidth = o.has("hitbox_width") ? Math.max(25, Math.min(800, o.get("hitbox_width").getAsInt())) : hitboxWidth;
      mouseTweaks = bool(o, "mouse_tweaks", mouseTweaks);
      leaveConfirm = bool(o, "leave_confirm", leaveConfirm);
      perfUnfocusedFps = o.has("perf_unfocused_fps") ? Math.max(0, Math.min(260, o.get("perf_unfocused_fps").getAsInt())) : perfUnfocusedFps;
      perfMenuFps = o.has("perf_menu_fps") ? Math.max(0, Math.min(MENU_FPS_MONITOR, o.get("perf_menu_fps").getAsInt())) : perfMenuFps;
      // 1.28.0: the old standard 120 becomes "your monitor" (smoother on 144/240 Hz).
      if (!o.has("perf_menu_fps_v2") && perfMenuFps == 120) {
         perfMenuFps = MENU_FPS_MONITOR;
      }
      perfNoParticlePhysics = bool(o, "perf_no_particle_physics", perfNoParticlePhysics);
      perfNvidiaThreaded = bool(o, "perf_nvidia_threaded2", perfNvidiaThreaded);
      fullscreenMode = o.has("fullscreen_mode") && o.get("fullscreen_mode").getAsInt() == 1 ? 1 : 0;
      fullscreenModeLoaded = true;
      perfLowLatency = bool(o, "perf_low_latency", perfLowLatency);
      anchorOptimizer = bool(o, "anchor_optimizer", anchorOptimizer);
      shulkerPreview = bool(o, "shulker_preview", shulkerPreview);
      shulkerPreviewBar = bool(o, "shulker_preview_bar", shulkerPreviewBar);
      shulkerTooltip = bool(o, "shulker_tooltip", shulkerTooltip);
      shulkerTooltipColoured = bool(o, "shulker_tooltip_coloured", shulkerTooltipColoured);
      tierTagger = bool(o, "tier_tagger", tierTagger);
      tierTaggerMode = o.has("tier_tagger_mode") ? o.get("tier_tagger_mode").getAsString() : tierTaggerMode;
      tierTaggerHighest = o.has("tier_tagger_highest") ? Math.max(0, Math.min(2, o.get("tier_tagger_highest").getAsInt())) : tierTaggerHighest;
      tierTaggerIcons = bool(o, "tier_tagger_icons", tierTaggerIcons);
      tierTaggerTab = bool(o, "tier_tagger_tab", tierTaggerTab);
      tierTaggerRetired = bool(o, "tier_tagger_retired", tierTaggerRetired);
      tierTaggerList = o.has("tier_tagger_list") ? Math.max(0, Math.min(1, o.get("tier_tagger_list").getAsInt())) : tierTaggerList;
      tierTaggerChat = bool(o, "tier_tagger_chat", tierTaggerChat);
      tiersChat = bool(o, "tiers_chat", tiersChat);
      tiers = bool(o, "tiers", tiers);
      tiersMode = o.has("tiers_mode") ? o.get("tiers_mode").getAsString() : tiersMode;
      tiersDisplay = o.has("tiers_display") ? Math.max(0, Math.min(2, o.get("tiers_display").getAsInt())) : tiersDisplay;
      tiersIcons = bool(o, "tiers_icons", tiersIcons);
      tiersAdaptiveSeparator = bool(o, "tiers_adaptive_separator", tiersAdaptiveSeparator);
      tiersTab = bool(o, "tiers_tab", tiersTab);
      tierIconStyle = o.has("tier_icon_style") ? Math.max(0, Math.min(3, o.get("tier_icon_style").getAsInt())) : tierIconStyle;
      perfEntityLimits = bool(o, "perf_entity_limits", perfEntityLimits);
      perfPlayerDistance = o.has("perf_player_distance") ? Math.max(0, Math.min(256, o.get("perf_player_distance").getAsInt())) : perfPlayerDistance;
      perfMobDistance = o.has("perf_mob_distance") ? Math.max(0, Math.min(256, o.get("perf_mob_distance").getAsInt())) : perfMobDistance;
      perfItemDistance = o.has("perf_item_distance") ? Math.max(0, Math.min(256, o.get("perf_item_distance").getAsInt())) : perfItemDistance;
      perfXpDistance = o.has("perf_xp_distance") ? Math.max(0, Math.min(256, o.get("perf_xp_distance").getAsInt())) : perfXpDistance;
      perfArmorStandDistance = o.has("perf_armor_stand_distance") ? Math.max(0, Math.min(256, o.get("perf_armor_stand_distance").getAsInt())) : perfArmorStandDistance;
      perfDecorationDistance = o.has("perf_decoration_distance") ? Math.max(0, Math.min(256, o.get("perf_decoration_distance").getAsInt())) : perfDecorationDistance;
      perfProjectileDistance = o.has("perf_projectile_distance") ? Math.max(0, Math.min(256, o.get("perf_projectile_distance").getAsInt())) : perfProjectileDistance;
      perfEntityCulling = bool(o, "perf_entity_culling", perfEntityCulling);
      // 2.0.84: thinning out piles hid items people wanted to see, so it starts off again (new key)
      perfItemPiles = bool(o, "perf_item_piles2", perfItemPiles);
      itemSpread = bool(o, "item_spread", itemSpread);
      perfParticleAmount = o.has("perf_particle_amount") ? Math.max(0, Math.min(100, o.get("perf_particle_amount").getAsInt())) : perfParticleAmount;
      perfBlockBreakParticles = bool(o, "perf_block_break_particles", perfBlockBreakParticles);
      perfExplosionParticles = bool(o, "perf_explosion_particles", perfExplosionParticles);
      invseeSummary = bool(o, "invsee_summary", invseeSummary);
      invseeNames = bool(o, "invsee_names", invseeNames);
      invseeArmor = bool(o, "invsee_armor", invseeArmor);
      clientKits = bool(o, "client_kits", clientKits);
      invseeEveryChest = bool(o, "invsee_every_chest", invseeEveryChest);
      invseeBackground = o.has("invsee_background") ? Math.max(0, Math.min(100, o.get("invsee_background").getAsInt())) : invseeBackground;
      invseeItems = o.has("invsee_items") ? o.get("invsee_items").getAsString() : invseeItems;
      totemScout = false; // module removed in 2.0.71
      totemScoutHud = bool(o, "totem_scout_hud", totemScoutHud);
      fpsSpoof = o.has("fps_spoof") ? Math.max(1.0, Math.min(10.0, o.get("fps_spoof").getAsDouble())) : fpsSpoof;
      totemScoutExclude = o.has("totem_scout_exclude") ? o.get("totem_scout_exclude").getAsString() : totemScoutExclude;
      totemScoutSeconds = o.has("totem_scout_seconds") ? Math.max(1, Math.min(60, o.get("totem_scout_seconds").getAsInt())) : totemScoutSeconds;
      if (!o.has("totem_scout_fast")) {
         totemScoutSeconds = 1; // 1.29: looked up every second by default
      }
      pauseDisconnectUp = bool(o, "pause_disconnect_up", pauseDisconnectUp);
      guiMenuScale = scale(o, "gui_menu_scale", guiMenuScale);
      perfBlockEntityDistance = o.has("perf_block_entity_distance") ? Math.max(8, Math.min(PERF_BE_OFF, o.get("perf_block_entity_distance").getAsInt())) : perfBlockEntityDistance;
      if (o.has("hitbox_entities") && o.get("hitbox_entities").isJsonObject()) {
         HitboxSettings.fromJson(o.getAsJsonObject("hitbox_entities"));
      }
      hitboxColor = color(o, "hitbox_color", hitboxColor);
      eyeColor = color(o, "eye_color", eyeColor);
      lookColor = color(o, "look_color", lookColor);
      if (!o.has("hands_reset_v2")) {
         offZ = 0.0F;
         offY = 0.0F;
         offX = 0.0F;
         mainZ = 0.0F;
         mainY = 0.0F;
         mainX = 0.0F;
         offSize = 1.0F;
         mainSize = 1.0F;
         save();
      }
      if (o.has("locked_off") && o.get("locked_off").isJsonArray()) {
         lockedOff.clear();
         o.getAsJsonArray("locked_off").forEach(e -> lockedOff.add(e.getAsString()));
      }
      // Ground items like in normal Minecraft: done once (2.1.3). It ran on every start before, so Item Physics,
      // Item Scale, Item Shadows, Far Items, Loot Beams... switched themselves off again each time.
      if (!o.has("ground_items_once")) {
         groundItemsVanilla();
         save();
      }
      // 2.1.3: the Totem Pop module (particles in your colour, own sound, short pop) is gone: back to normal once.
      if (!o.has("totem_pop_removed")) {
         totemParticles = false;
         popAnimation = PopAnimation.values()[0];
         try {
            com.astra.CustomSounds.remove("totem");
         } catch (Throwable ignored) {
         }
         save();
      }
      // 2.1.1: Fast Items turned the dropped items towards your camera, so they seemed to move while lying still.
      // Switched off once so ground items look like they really are (it can be turned on again).
      if (!o.has("ground_items_v3")) {
         fastItems = false;
         save();
      }
   }

   /**
    * Items on the ground look and behave like in normal Minecraft: no spreading out, physics, sizes, bigger
    * shadows, far drawing, loot beams, ground glow, thinning out or light from dropped items. Only Fast Items
    * (2D items) stays a choice.
    */
   public static void groundItemsVanilla() {
      itemSpread = false;
      itemPhysics = false;
      itemScale = false;
      itemShadows = false;
      farItems = false;
      lootBeams = false;
      itemHighlightGround = false;
      perfItemPiles = false;
      dynLightsItems = false;
}

   private static final java.util.concurrent.ExecutorService SAVER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra settings save");
      t.setDaemon(true);
      return t;
   });
   private static final java.util.concurrent.atomic.AtomicReference<String> PENDING = new java.util.concurrent.atomic.AtomicReference<>();

   /**
    * Saves the settings. Called on clicks (menu switches, items), so the disk is never touched on the game
    * thread: a slow disk froze the game for seconds. The newest state wins when several saves queue up.
    */
   public static void save() {
      String json = GSON.toJson(toJson());
      if (PENDING.getAndSet(json) == null) {
         SAVER.execute(Effects::writePending);
      }
   }

   private static void writePending() {
      String json = PENDING.getAndSet(null);
      if (json == null) {
         return;
      }

      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), json, StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.error("Could not save effects settings", e);
      }
   }

   /** Waits (a little) until the last save is on disk - when the game closes and before the config sync. */
   public static void flush() {
      try {
         SAVER.submit(Effects::writePending).get(3L, java.util.concurrent.TimeUnit.SECONDS);
      } catch (Exception e) {
         writePending();
      }
   }

   /** Every module setting as JSON (what astra_effects.json holds). */
   public static JsonObject toJson() {
      JsonObject o = new JsonObject();
      com.google.gson.JsonArray locked = new com.google.gson.JsonArray();
      lockedOff.forEach(locked::add);
      o.add("locked_off", locked);
      o.add("addons", addonSettings.deepCopy());
      o.addProperty("pop_counter", popCounter);
      o.addProperty("pop_color", popColor);
      o.addProperty("pop_color_by_count", popColorByCount);
      o.addProperty("pop_nametag", popNametag);
      o.addProperty("pop_icon", popIcon);
      o.addProperty("pop_format", popFormat);
      o.addProperty("pop_left", popLeft);
      o.addProperty("pop_bold", popBold);
      o.addProperty("pop_italic", popItalic);
      o.addProperty("pop_hud", popHud);
      o.addProperty("pop_panel", popPanel);
      o.addProperty("pop_panel_style", popPanelStyle);
      o.addProperty("pop_panel_who", popPanelWho);
      o.addProperty("tint_opacity", tintOpacity);
      o.addProperty("tint_target", tintTarget.name());
      o.addProperty("damage_tint", damageTint);
      o.addProperty("tint_color", tintColor);
      o.addProperty("tint_gradient", tintGradient);
      o.addProperty("tint_color_2", tintColor2);
      o.addProperty("hit_particles", hitParticles);
      o.addProperty("fps_display", fpsDisplay);
      o.addProperty("fps_color", fpsColor);
      o.addProperty("fps_corner", fpsCorner);
      o.addProperty("fps_background", fpsBackground);
      o.addProperty("motion_blur", motionBlur);
      o.addProperty("jump_circles", jumpCircles);
      o.addProperty("no_shield_animation", noShieldAnimation);
      o.addProperty("show_tags", showTags);
      o.addProperty("jump_circles_all", jumpCirclesAll);
      o.addProperty("jump_circle_color", jumpCircleColor);
      Trails.write(o);
      o.addProperty("motion_blur_strength", motionBlurStrength);
      o.addProperty("client_trims", clientTrims);
      for (int i = 0; i < 4; i++) {
         o.addProperty("trim_pattern_" + i, trimPattern[i]);
         o.addProperty("trim_material_" + i, trimMaterial[i]);
      }

      o.addProperty("custom_totem", customTotem);
      o.addProperty("totem_style", totemStyle);
      o.addProperty("totem_color2", totemColor2);
      o.addProperty("totem_amount", totemAmount);
      o.addProperty("totem_model", totemModel);
      o.addProperty("custom_fog", customFog);
      o.addProperty("no_refresh_scroll", noRefreshScroll);
      o.addProperty("rank_icons", rankIcons);
      o.addProperty("rank_theme", rankTheme);
      o.addProperty("food_info", foodInfo);
      o.addProperty("food_tooltip", foodTooltip);
      o.addProperty("food_saturation", foodSaturation);
      o.addProperty("food_preview", foodPreview);
      o.addProperty("food_tooltip_always2", foodTooltipAlways);
      o.addProperty("food_health", foodHealth);
      o.addProperty("food_exhaustion", foodExhaustion);
      o.addProperty("chat_heads", chatHeads);
      o.addProperty("effect_timer", effectTimer);
      o.addProperty("no_reload_screen", noReloadScreen);
      o.addProperty("clear_fluids", clearFluids);
      o.addProperty("clear_water", clearWater);
      o.addProperty("clear_lava", clearLava);
      o.addProperty("clear_snow", clearSnow);
      o.addProperty("chat_tools", chatTools);
      o.addProperty("command_keys", commandKeys);
      o.addProperty("sky_fx", skyFx);
      o.addProperty("chat_time", chatTime);
      o.addProperty("chat_stack", chatStack);
      o.addProperty("chat_longer", chatLonger);
      o.addProperty("chat_copy", chatCopy);
      o.addProperty("chat_notify", chatNotify);
      o.addProperty("chat_notify_sound", chatNotifySound);
      o.addProperty("chat_bubbles", chatBubbles);
      o.addProperty("chat_restore", chatRestore);
      o.addProperty("old_potions", oldPotions);
      o.addProperty("old_potion_colours", oldPotionColours);
      o.addProperty("fast_quit", fastQuit);
      o.addProperty("perf_tag_distance", perfTagDistance);
      o.addProperty("perf_far_particles", perfFarParticles);
      o.addProperty("perf_far_particle_distance", perfFarParticleDistance);
      o.addProperty("lag_spike_guard", lagSpikeGuard);
      o.addProperty("low_memory", lowMemory);
      o.addProperty("far_items", farItems);
      o.addProperty("freelook", freelook);
      o.addProperty("freelook_toggle", freelookToggle);
      o.addProperty("loot_beams", lootBeams);
      o.addProperty("loot_beams_rare_only", lootBeamsRareOnly);
      o.addProperty("loot_beam_height", lootBeamHeight);
      o.addProperty("color_saturation_on", colorSaturationOn);
      o.addProperty("silver_moment", silverMoment);
      o.addProperty("silver_length", silverLength);
      o.addProperty("color_saturation", colorSaturation);
      o.addProperty("numerical_enchants", numericalEnchants);
      o.addProperty("mount_opacity", mountOpacity);
      o.addProperty("mount_opacity_value", mountOpacityValue);
      o.addProperty("dark_graph", darkGraph);
      o.addProperty("fov_changer", fovChanger);
      o.addProperty("fov_sprint", fovSprint);
      o.addProperty("fov_fly", fovFly);
      o.addProperty("fov_bow", fovBow);
      o.addProperty("log_cleaner", logCleaner);
      o.addProperty("pause_cards", pauseCards);
      o.addProperty("pause_cards_music", pauseCardsMusic);
      o.addProperty("hitbox_hurt_colour", hitboxHurtColour);
      o.addProperty("hitbox_hurt_color", hitboxHurtColor);
      o.addProperty("hitbox_aim_colour", hitboxAimColour);
      o.addProperty("hitbox_aim_color", hitboxAimColor);
      o.addProperty("nametag_style", nametagStyle);
      o.addProperty("nametag_scale", nametagScale);
      o.addProperty("nametag_height", nametagHeight);
      o.addProperty("nametag_bg", nametagBg);
      o.addProperty("nametag_bg_color", nametagBgColor);
      o.addProperty("nametag_bg_opacity", nametagBgOpacity);
      o.addProperty("nametag_shadow", nametagShadow);
      o.addProperty("time_mode", timeMode);
      o.addProperty("time_speed", timeSpeed);
      o.addProperty("moon_phase", moonPhase);
      o.addProperty("rain_strength", rainStrength);
      o.addProperty("thunder_strength", thunderStrength);
      o.addProperty("xhair_friends", xhairFriends);
      o.addProperty("xhair_friend_color", xhairFriendColor);
      o.addProperty("xhair_mobs", xhairMobs);
      o.addProperty("xhair_hostile_color", xhairHostileColor);
      o.addProperty("xhair_passive_color", xhairPassiveColor);
      o.addProperty("xhair_elytra_tint", xhairElytraTint);
      o.addProperty("xhair_elytra_color", xhairElytraColor);
      o.addProperty("motion_blur_hand", motionBlurHand);
      o.addProperty("menu_anim", menuAnim);
      o.addProperty("menu_anim_style", menuAnimStyle);
      o.addProperty("menu_anim_millis", menuAnimMillis);
      o.addProperty("menu_anim_astra", menuAnimAstra);
      o.addProperty("menu_anim_pause", menuAnimPause);
      o.addProperty("menu_anim_chat", menuAnimChat);
      o.addProperty("menu_anim_tab", menuAnimTab);
      o.addProperty("menu_anim_other", menuAnimOther);
      o.addProperty("better_grass", betterGrass);
      o.addProperty("chat_design", chatDesign);
      o.addProperty("chat_smooth", chatSmooth);
      o.addProperty("chat_smooth_ms", chatSmoothMs);
      o.addProperty("chat_bg_color", chatBgColor);
      o.addProperty("chat_bg_opacity", chatBgOpacity);
      o.addProperty("chat_round_input", chatRoundInput);
      o.addProperty("effect_bars", effectBars);
      o.addProperty("effect_bars_effect_colour", effectBarsEffectColour);
      o.addProperty("tooltip_scroll", tooltipScroll);
      o.addProperty("skin_layers_3d", skinLayers3d);
      o.addProperty("combo_counter", comboCounter);
      o.addProperty("combo_color", comboColor);
      o.addProperty("cooldown_hud", cooldownHud);
      o.addProperty("low_health_warning", lowHealthWarning);
      o.addProperty("low_health_hearts", lowHealthHearts);
      o.addProperty("low_health_strength", lowHealthStrength);
      o.addProperty("hit_sound", hitSound);
      o.addProperty("hit_sound_kind", hitSoundKind);
      o.addProperty("hit_sound_volume", hitSoundVolume);
      o.addProperty("hit_sound_pitch", hitSoundPitch);
      o.addProperty("armour_break_alert", armourBreakAlert);
      o.addProperty("armour_break_sound", armourBreakSound);
      o.addProperty("dyn_lights2", dynLights);
      o.addProperty("dyn_lights_held", dynLightsHeld);
      o.addProperty("dyn_lights_items", dynLightsItems);
      o.addProperty("dyn_lights_fire", dynLightsFire);
      o.addProperty("dyn_lights_self", dynLightsSelf);
      o.addProperty("dyn_lights_speed", dynLightsSpeed);
      o.addProperty("dyn_lights_range", dynLightsRange);
      o.addProperty("dyn_lights_strength", dynLightsStrength);
      o.addProperty("skin_layers_range", skinLayersRange);
      o.addProperty("skin_layers_thickness", skinLayersThickness);
      o.addProperty("better_grass_mode", betterGrassMode);
      o.addProperty("log_cleaner_days", logCleanerDays);
      o.addProperty("afk_screen", afkScreen);
      o.addProperty("afk_minutes", afkMinutes);
      o.addProperty("window_logo3", windowLogo);
      o.addProperty("cursor_center", cursorCenter);
      o.addProperty("far_item_distance", farItemDistance);
      o.addProperty("shield_status", shieldStatus);
      o.addProperty("shield_fixes", shieldFixes);
      o.addProperty("name_skin_changer", nameSkinChanger);
      o.addProperty("bossbar_toggle", bossBarToggle);
      o.addProperty("launch_animation", launchAnimation);
      o.addProperty("no_swap_animation", noSwapAnim);
      o.addProperty("fps_settings", fpsSettings);
      o.addProperty("fps_cone_particles", fpsConeParticles);
      o.addProperty("fps_cosmetic_lod", fpsCosmeticLod);
      o.addProperty("fps_cosmetic_dist", fpsCosmeticDist);
      o.addProperty("fps_tag_lod", fpsTagLod);
      o.addProperty("fps_tag_dist", fpsTagDist);
      o.addProperty("fps_auto", fpsAuto);
      o.addProperty("fps_auto_target", fpsAutoTarget);
      o.addProperty("small_items", smallItems);
      o.addProperty("small_items_scale", smallItemsScale);
      o.addProperty("drop_guard", dropGuard);
      o.addProperty("drop_guard_icon", dropGuardIcon);
      o.addProperty("drop_guard_icon_hotbar", dropGuardIconHotbar);
      o.addProperty("holo_others", holoOthers);
      o.addProperty("elytra_tweaks", elytraTweaks);
      o.addProperty("elytra_no_stand", elytraNoStand);
      o.addProperty("ht3ontop", ht3ontop);
      o.addProperty("frame_monitor", frameMonitor);
      o.addProperty("direction_hud", directionHud);
      o.addProperty("dirhud_waypoints", dirHudWaypoints);
      o.addProperty("dirhud_degrees", dirHudDegrees);
      o.addProperty("inv_tools", invTools);
      o.addProperty("inv_tools_search", invToolsSearch);
      o.addProperty("inv_tools_locks", invToolsLocks);
      com.google.gson.JsonArray lockedSlots = new com.google.gson.JsonArray();
      for (Integer i : invLockedSlots) {
         lockedSlots.add(i);
      }
      o.add("inv_locked_slots", lockedSlots);
      o.addProperty("item_physics", itemPhysics);
      o.addProperty("item_physics_tumble", itemPhysicsTumble);
      o.addProperty("item_physics_flat", itemPhysicsFlat);
      o.addProperty("item_counter", itemCounter);
      o.addProperty("item_counter_bg", itemCounterBg);
      com.google.gson.JsonArray counterItems = new com.google.gson.JsonArray();
      for (String id : itemCounterItems) {
         counterItems.add(id);
      }
      o.add("item_counter_items", counterItems);
      o.addProperty("item_highlight_rarity", itemHighlightRarity);
      o.addProperty("item_highlight_list", itemHighlightList);
      o.addProperty("item_highlight_ground", itemHighlightGround);
      o.addProperty("item_highlight_colour", itemHighlightColour);
      com.google.gson.JsonArray hlItems = new com.google.gson.JsonArray();
      for (String id : itemHighlightItems) {
         hlItems.add(id);
      }
      o.add("item_highlight_items", hlItems);
      o.addProperty("clear_bg", clearBg);
      o.addProperty("clear_bg_containers", clearBgContainers);
      o.addProperty("clear_bg_pause", clearBgPause);
      o.addProperty("clear_bg_menus", clearBgMenus);
      o.addProperty("clear_bg_blur", clearBgBlur);
      o.addProperty("clear_bg_chat", clearBgChat);
      o.addProperty("tnt_timer", tntTimer);
      o.addProperty("bad_opt", badOpt);
      o.addProperty("bad_far_particles", badFarParticles);
      o.addProperty("bad_far_particle_distance", badFarParticleDistance);
      o.addProperty("bad_no_far_shadows", badNoFarShadows);
      o.addProperty("bad_far_entity_ticks", badFarEntityTicks);
      o.addProperty("bad_slow_anim_textures", badSlowAnimTextures);
      o.addProperty("bad_slow_lightmap", badSlowLightmap);
      com.google.gson.JsonArray guarded = new com.google.gson.JsonArray();
      for (String id : dropGuardItems) {
         guarded.add(id);
      }

      o.add("drop_guard_items", guarded);
      com.google.gson.JsonArray guardServers = new com.google.gson.JsonArray();
      for (String s : dropGuardServers) {
         guardServers.add(s);
      }

      o.add("drop_guard_servers", guardServers);
      com.google.gson.JsonArray profs = new com.google.gson.JsonArray();
      for (DropGuard.Profile pr : dropGuardProfiles) {
         com.google.gson.JsonObject po = new com.google.gson.JsonObject();
         po.addProperty("name", pr.name);
         com.google.gson.JsonArray sv = new com.google.gson.JsonArray();
         pr.servers.forEach(sv::add);
         com.google.gson.JsonArray it = new com.google.gson.JsonArray();
         pr.items.forEach(it::add);
         po.add("servers", sv);
         po.add("items", it);
         profs.add(po);
      }

      o.add("drop_guard_profiles", profs);
      o.addProperty("no_swap_main", noSwapMain);
      o.addProperty("no_swap_off", noSwapOff);
      o.addProperty("bossbar_visible", bossBarVisible);
      o.addProperty("hover_sound", hoverSound);
      o.addProperty("hover_sound_v2", true);
      o.addProperty("hover_sound_volume", hoverSoundVolume);
      o.addProperty("menu_open_sound", menuOpenSound);
      o.addProperty("menu_open_sound_volume", menuOpenSoundVolume);
      o.addProperty("better_screens", betterScreens);
      o.addProperty("bs_prevent_close", bsPreventClose);
      o.addProperty("bs_keep_cursor", bsKeepCursor);
      o.addProperty("bs_cursor_timer", bsCursorTimer);
      o.addProperty("bs_click_out", bsClickOut);
      o.addProperty("bs_bg_opacity", bsBgOpacity);
      o.addProperty("bs_tex_opacity", bsTexOpacity);
      o.addProperty("bs_label_color", bsLabelColor);
      o.addProperty("bs_inv_label_color", bsInvLabelColor);
      o.addProperty("bs_no_recipe_shift", bsNoRecipeShift);
      o.addProperty("key_overlay", keyOverlay);
      o.addProperty("key_overlay_layout", keyOverlayLayout);
      o.addProperty("key_overlay_theme", keyOverlayTheme);
      o.addProperty("key_overlay_accent", keyOverlayAccent);
      o.addProperty("key_overlay_scale", keyOverlayScale);
      o.addProperty("key_overlay_mouse", keyOverlayMouse);
      o.addProperty("cps_counter", cpsCounter);
      o.addProperty("cps_color", cpsColor);
      o.addProperty("cps_shadow", cpsShadow);
      o.addProperty("cps_label", cpsLabel);
      o.addProperty("reach_display", reachDisplay);
      o.addProperty("reach_live", reachLive);
      o.addProperty("reach_hit", reachHit);
      o.addProperty("reach_avg", reachAvg);
      o.addProperty("reach_players_only", reachPlayersOnly);
      o.addProperty("reach_decimals", reachDecimals);
      o.addProperty("reach_color", reachColor);
      o.addProperty("reach_scale", reachScale);
      o.addProperty("reach_shadow", reachShadow);
      o.addProperty("reach_avg_count", reachAvgCount);
      o.addProperty("xhair_addons", xhairAddons);
      o.addProperty("xhair_addons_third_person", xhairAddonsThirdPerson);
      o.addProperty("xhair_blend", xhairBlend);
      o.addProperty("xhair_indicator", xhairIndicator);
      o.addProperty("xhair_indicator_all", xhairIndicatorAll);
      o.addProperty("xhair_elytra", xhairElytra);
      o.addProperty("xhair_hitmarker", xhairHitmarker);
      o.addProperty("xhair_hitmarker_on_attack", xhairHitmarkerOnAttack);
      o.addProperty("xhair_hitmarker_stop_on_end", xhairHitmarkerStopOnEnd);
      o.addProperty("xhair_shield_indicator", xhairShieldIndicator);
      o.addProperty("xhair_shield_break", xhairShieldBreak);
      o.addProperty("xhair_shield_break_stop_on_end", xhairShieldBreakStopOnEnd);
      o.addProperty("xhair_indicator_entities", xhairIndicatorEntities);
      o.addProperty("xhair_hitmarker_duration", xhairHitmarkerDuration);
      o.addProperty("xhair_shield_break_duration", xhairShieldBreakDuration);
      o.addProperty("xhair_icon_x", xhairIconX);
      o.addProperty("xhair_icon_y", xhairIconY);
      o.addProperty("xhair_icon_scale", xhairIconScale);
      o.addProperty("item_highlight", itemHighlight);
      o.addProperty("item_highlight_hotbar", itemHighlightHotbar);
      o.addProperty("slot_highlight", slotHighlight);
      o.addProperty("item_highlight_common", itemHighlightCommon);
      o.addProperty("item_highlight_full", itemHighlightFull);
      o.addProperty("item_highlight_glow", itemHighlightGlow);
      o.addProperty("item_scale", itemScale);
      o.addProperty("item_scale_global", itemScaleGlobal);
      o.addProperty("item_scale_distance", itemScaleDistance);
      ItemScale.save(o);
      o.addProperty("chat_search", chatSearch);
      o.addProperty("no_pack_warnings", noPackWarnings);
      o.addProperty("join_sprint", joinSprint);
      o.addProperty("sprint_display", sprintDisplay);
      o.addProperty("sprint_display_sneak", sprintDisplaySneak);
      o.addProperty("sprint_display_always", sprintDisplayAlways);
      o.addProperty("sprint_display_style", sprintDisplayStyle);
      o.addProperty("sprint_display_color", sprintDisplayColor);
      o.addProperty("fast_items", fastItems);
      o.addProperty("ground_items_v3", true);
      o.addProperty("ground_items_once", true);
      o.addProperty("totem_pop_removed", true);
      o.addProperty("fast_items_shadows", fastItemsShadows);
      o.addProperty("fast_items_sides", fastItemsSides);
      o.addProperty("fast_items_3d", fastItems3d);
      o.addProperty("vanilla_fx", vanillaFx);
      for (int i = 0; i < 5; i++) {
         o.addProperty("fog_on_" + i, fogOn[i]);
         o.addProperty("fog_color_" + i, fogColor[i]);
         o.addProperty("fog_distance_" + i, fogDistance[i]);
      }
      o.addProperty("hit_color", hitColor);
      o.addProperty("kill_effect", killEffect.name());
      o.addProperty("kill_color", killColor);
      o.addProperty("lyrics", lyrics);
      o.addProperty("lyrics_style", lyricsStyle);
      o.addProperty("lyrics_color", lyricsColor);
      o.addProperty("lyrics_lines", lyricsLines);
      o.addProperty("lyrics_size", lyricsSize);
      o.addProperty("lyrics_corner", lyricsCorner);
      o.addProperty("lyrics_bg", lyricsBg);
      o.addProperty("lyrics_offset", lyricsOffset);
      o.addProperty("lyrics_only_playing", lyricsOnlyPlaying);
      o.addProperty("lyrics_place", lyricsPlace);
      o.addProperty("lyrics_status", lyricsStatus);
      o.addProperty("kill_sound", killSound);
      o.addProperty("kill_sound_volume", killSoundVolume);
      o.addProperty("kill_sound_pitch", killSoundPitch);
      o.addProperty("kill_sound_streak", killSoundStreak);
      o.addProperty("crystal_outline", crystalOutline);
      o.addProperty("outline_color", outlineColor);
      o.addProperty("mace_ring", maceRing);
      o.addProperty("mace_color", maceColor);
      o.addProperty("mace_boom", maceBoom);
      o.addProperty("mace_style", maceStyle);
      o.addProperty("spear_charge", spearCharge);
      o.addProperty("totem_particles", totemParticles);
      o.addProperty("totem_color", totemColor);
      o.addProperty("pop_animation", popAnimation.name());
      o.addProperty("durability_warning", durabilityWarning);
      o.addProperty("own_nametag", ownNametag);
      o.addProperty("totem_hud", totemHud);
      o.addProperty("totem_hud_pos", totemHudPos);
      o.addProperty("totem_hud_x", totemHudX);
      o.addProperty("totem_hud_y", totemHudY);
      o.addProperty("totem_hud_own_pops", totemHudOwnPops);
      o.addProperty("pops_in_tab", popsInTab);
      o.addProperty("fullbright", fullbright);
      o.addProperty("zoom", zoom);
      o.addProperty("zoom_factor", zoomFactor);
      o.addProperty("zoom_scroll", zoomScroll);
      o.addProperty("zoom_smooth", zoomSmooth);
      o.addProperty("zoom_slow_mouse", zoomSlowMouse);
      o.addProperty("time_changer", timeChanger);
      o.addProperty("time_value", timeValue);
      o.addProperty("weather_changer", weatherChanger);
      o.addProperty("weather_mode", weatherMode);
      o.addProperty("block_overlay", blockOverlay);
      o.addProperty("block_outline_color", blockOutlineColor);
      o.addProperty("block_outline_opacity", blockOutlineOpacity);
      o.addProperty("block_outline_chroma", blockOutlineChroma);
      o.addProperty("block_fill_chroma", blockFillChroma);
      o.addProperty("block_chroma_speed", blockChromaSpeed);
      o.addProperty("block_no_outline", blockNoOutline);
      o.addProperty("block_no_fill", blockNoFill);
      o.addProperty("block_always", blockAlways);
      o.addProperty("block_adventure", blockAdventure);
      o.addProperty("block_spectator", blockSpectator);
      o.addProperty("block_hidden_hud", blockHiddenHud);
      o.addProperty("block_hide_barrier", blockHideBarrier);
      o.addProperty("block_hide_grass", blockHideGrass);
      o.addProperty("block_fill_color", blockFillColor);
      o.addProperty("block_fill_opacity", blockFillOpacity);
      o.addProperty("block_outline_width", blockOutlineWidth);
      o.addProperty("keystrokes", keystrokes);
      o.addProperty("keystrokes_corner", keystrokesCorner);
      o.addProperty("keystrokes_cps", keystrokesCps);
      o.addProperty("keystrokes_wasd", keystrokesWasd);
      o.addProperty("keystrokes_mouse", keystrokesMouse);
      o.addProperty("keystrokes_space", keystrokesSpace);
      o.addProperty("keystrokes_scale", keystrokesScale);
      o.addProperty("totem_hud_number", totemHudNumber);
      o.addProperty("ping_display", pingDisplay);
      o.addProperty("ping_f5", pingF5);
      o.addProperty("ping_tab", pingTab);
      o.addProperty("sprint_always", sprintAlways);
      o.addProperty("sprint_hud", sprintHud);
      o.addProperty("info_corner", infoCorner);
      o.addProperty("no_hurt_cam", noHurtCam);
      o.addProperty("no_vignette", noVignette);
      o.addProperty("no_pumpkin", noPumpkin);
      o.addProperty("no_death_anim", noDeathAnim);
      o.addProperty("potion_glint", potionGlint);
      o.addProperty("hide_helmet", hideHelmet);
      o.addProperty("hide_chest", hideChest);
      o.addProperty("hide_legs", hideLegs);
      o.addProperty("hide_boots", hideBoots);
      o.addProperty("hide_armor_only_me", hideArmorOnlyMe);
      o.addProperty("transparent_players", transparentPlayers);
      o.addProperty("transparent_opacity", transparentOpacity);
      o.addProperty("pop_chams", popChams);
      o.addProperty("pop_chams_color", popChamsColor);
      o.addProperty("pop_chams_self", popChamsSelf);
      o.addProperty("pop_chams_fade", popChamsFade);
      o.addProperty("pop_chams_life", popChamsLife);
      o.addProperty("pop_chams_disperse", popChamsDisperse);
      o.addProperty("pop_chams_speed", popChamsSpeed);
      o.addProperty("pop_chams_distance", popChamsDistance);
      o.addProperty("pop_chams_fill", popChamsFill);
      o.addProperty("pop_chams_fill_alpha", popChamsFillAlpha);
      o.addProperty("pop_chams_wire", popChamsWire);
      o.addProperty("pop_chams_wire_color", popChamsWireColor);
      o.addProperty("pop_chams_wire_thickness", popChamsWireThickness);
      o.addProperty("ambience", ambience);
      o.addProperty("water_color", waterColor);
      o.addProperty("grass_color", grassColor);
      o.addProperty("foliage_color", foliageColor);
      o.addProperty("anti_alt", antiAlt);
      o.addProperty("anti_alt_name", antiAltName);
      o.addProperty("anti_alt_skin", antiAltSkin);
      o.addProperty("hide_inventory_model", hideInventoryModel);
      o.addProperty("crossbow_tweaks", crossbowTweaks);
      o.addProperty("friend_notify", friendNotify);
      o.addProperty("notify_sound", notifySound);
      o.addProperty("notify_requests", notifyRequests);
      o.addProperty("notify_online", notifyOnline);
      o.addProperty("announce_sound", announceSound);
      o.addProperty("announce_seen", announceSeen);
      o.addProperty("screenshot_preview", screenshotPreview);
      o.addProperty("screenshot_copy_v2", screenshotCopy);
      o.addProperty("chat_marks", chatMarks);
      o.addProperty("chat_mark_words", chatMarkWords);
      o.addProperty("chat_mark_sound", chatMarkSound);
      o.addProperty("chat_translate", chatTranslate);
      o.addProperty("crosshair_addons", crosshairAddons);
      o.addProperty("xhair_offhand", xhairOffhand);
      o.addProperty("xhair_cooldown", xhairCooldown);
      o.addProperty("xhair_target_color", xhairTargetColor);
      o.addProperty("hand_chams", handChams);
      o.addProperty("hand_chams_color", handChamsColor);
      o.addProperty("hand_chams_opacity", handChamsOpacity);
      o.addProperty("glow_players", glowPlayers);
      o.addProperty("glow_color", glowColor);
      o.addProperty("nametag_ping", nametagPing);
      o.addProperty("music_keys", musicKeys);
      o.addProperty("music_key_play", musicKeyPlay);
      o.addProperty("music_key_next", musicKeyNext);
      o.addProperty("music_key_prev", musicKeyPrev);
      o.addProperty("browser_home", browserHome);
      o.addProperty("browser_audio", browserAudio);
      o.addProperty("browser_downloads", browserDownloads);
      o.addProperty("browser_hud", browserHud);
      o.addProperty("browser_hud_width", browserHudWidth);
      o.addProperty("browser_bookmarks", browserBookmarks);
      o.addProperty("mc_music_key_skip", mcMusicKeySkip);
      o.addProperty("mc_music_key_pause", mcMusicKeyPause);
      o.addProperty("gui_no_blur", guiNoBlur);
      o.addProperty("gui_durability", guiDurability);
      o.addProperty("gui_effects", guiEffects);
      o.addProperty("gui_effects_side", guiEffectsSide);
      o.addProperty("hide_grass", hideGrass);
      o.addProperty("hide_seagrass", hideSeagrass);
      o.addProperty("scoreboard_hide", scoreboardHide);
      o.addProperty("scoreboard_scale", scoreboardScale);
      o.addProperty("scoreboard_y", scoreboardY);
      o.addProperty("armor_hud", armorHud);
      o.addProperty("armor_hud_vertical", armorHudVertical);
      o.addProperty("armor_hud_hands", armorHudHands);
      o.addProperty("armor_hud_mode", armorHudMode);
      o.addProperty("armor_hud_text", armorHudText);
      o.addProperty("armor_hud_bar_color", armorHudBarColor);
      o.addProperty("armor_hud_scale", armorHudScale);
      o.addProperty("inventory_credits", inventoryCredits);
      o.addProperty("practice_kit", practiceKit);
      o.addProperty("practice_fight", practiceFight);
      o.addProperty("practice_move", practiceMove);
      o.addProperty("practice_retotem", practiceRetotem);
      o.addProperty("practice_totems", practiceTotems);
      o.addProperty("practice_repair", practiceRepair);
      o.addProperty("practice_arena", practiceArena);
      o.addProperty("practice_level", practiceLevel);
      o.addProperty("practice_bots", practiceBots);
      o.addProperty("practice_auto_round", practiceAutoRound);
      o.addProperty("practice_bot_blast", practiceBotBlast);
      o.addProperty("practice_resistance", practiceResistance);
      o.addProperty("xhair_style", xhairStyle);
      o.addProperty("xhair_color", xhairColor);
      o.addProperty("xhair_length", xhairLength);
      o.addProperty("xhair_thickness", xhairThickness);
      o.addProperty("xhair_gap", xhairGap);
      o.addProperty("xhair_outline", xhairOutline);
      o.addProperty("xhair_vanilla_blend", xhairVanillaBlend);
      o.addProperty("zoom_toggle", zoomToggle);
      o.addProperty("zoom_cinematic", zoomCinematic);
      o.addProperty("zoom_hide_hand", zoomHideHand);
      o.addProperty("chat_hidden", chatHidden);
      o.addProperty("clips", clips);
      o.addProperty("clip_seconds", clipSeconds);
      o.addProperty("clip_width", clipWidth);
      o.addProperty("ffmpeg_path", ffmpegPath);
      o.addProperty("gui_inventory_scale", guiInventoryScale);
      o.addProperty("gui_hotbar_scale", guiHotbarScale);
      o.addProperty("gui_chat_scale", guiChatScale);
      o.addProperty("gui_hud_scale", guiHudScale);
      o.addProperty("glow_style", glowStyle);
      o.addProperty("glow_fill", glowFill);
      o.addProperty("glow_color2", glowColor2);
      o.addProperty("glow_thickness", glowThickness);
      o.addProperty("glow_speed", glowSpeed);
      o.addProperty("glow_outline2", glowOutline);
      o.addProperty("glow_see_through", glowSeeThrough);
      o.addProperty("glow_self", glowSelf);
      o.addProperty("glow_distance", glowDistance);
      o.addProperty("glow_skip_team", glowSkipTeam);
      o.addProperty("glow_intensity", glowIntensity);
      o.addProperty("hand_intensity", handIntensity);
      o.addProperty("hand_style", handStyle);
      o.addProperty("hand_color2", handColor2);
      o.addProperty("hand_thickness", handThickness);
      o.addProperty("hand_speed", handSpeed);
      o.addProperty("crystal_style", crystalStyle);
      o.addProperty("crystal_core_glow", crystalCoreGlow);
      o.addProperty("crystal_3d", crystal3d);
      o.addProperty("armor_glint_blast", armorGlintBlast);
      o.addProperty("armor_glint_blast_color", armorGlintBlastColor);
      o.addProperty("armor_glint_blast_steady", armorGlintBlastSteady);
      o.addProperty("armor_glint_prot", armorGlintProt);
      o.addProperty("armor_glint_prot_color", armorGlintProtColor);
      o.addProperty("smooth_hotbar", smoothHotbar);
      o.addProperty("trim_glow", trimGlow);
      o.addProperty("item_shadows", itemShadows);
      o.addProperty("item_shadow_size", itemShadowSize);
      o.addProperty("smooth_hotbar_speed", smoothHotbarSpeed);
      o.addProperty("crystal_core_color", crystalCoreColor);
      o.addProperty("crystal_core_strength", crystalCoreStrength);
      o.addProperty("glow_ore_level", glowOreLevel);
      o.addProperty("waypoints", waypoints);
      o.addProperty("waypoint_beams", waypointBeams);
      o.addProperty("waypoint_death", waypointDeath);
      o.addProperty("mace_guard", maceGuard);
      o.addProperty("mace_size", maceSize);
      o.addProperty("auto_reconnect", autoReconnect);
      o.addProperty("auto_reconnect_delay", autoReconnectDelay);
      o.addProperty("auto_reconnect_tries", autoReconnectTries);
      o.addProperty("custom_title", customTitle);
      o.addProperty("emote_hide_cosmetics", emoteHideCosmetics);
      o.addProperty("cosmetic_physics", cosmeticPhysics);
      o.addProperty("emote_walk_stops", emoteWalkStops);
      o.addProperty("emote_first_person", emoteFirstPerson);
      o.addProperty("emote_hide_items", emoteHideItems);
      o.addProperty("title_wardrobe", titleWardrobe);
      o.addProperty("winter_snow", winterSnow);
      o.addProperty("menu_deco", menuDeco);
      o.addProperty("bass_boost", bassBoost);
      o.addProperty("menu_fx", menuFx);
      o.addProperty("pause_wardrobe", pauseWardrobe);
      o.addProperty("open_key_rshift", openKeyMoved);
      o.addProperty("main_x", mainX);
      o.addProperty("main_y", mainY);
      o.addProperty("main_z", mainZ);
      o.addProperty("off_x", offX);
      o.addProperty("off_y", offY);
      o.addProperty("off_z", offZ);
      o.addProperty("main_size", mainSize);
      o.addProperty("off_size", offSize);
      o.addProperty("hands_reset_v2", true);
      o.addProperty("hitbox_colours", hitboxColours);
      o.addProperty("hitbox_eye", hitboxEye);
      o.addProperty("hitbox_width", hitboxWidth);
      o.addProperty("mouse_tweaks", mouseTweaks);
      o.addProperty("leave_confirm", leaveConfirm);
      o.addProperty("perf_unfocused_fps", perfUnfocusedFps);
      o.addProperty("anchor_optimizer", anchorOptimizer);
      o.addProperty("shulker_preview", shulkerPreview);
      o.addProperty("shulker_preview_bar", shulkerPreviewBar);
      o.addProperty("shulker_tooltip", shulkerTooltip);
      o.addProperty("shulker_tooltip_coloured", shulkerTooltipColoured);
      o.addProperty("tier_tagger", tierTagger);
      o.addProperty("tier_tagger_mode", tierTaggerMode);
      o.addProperty("tier_tagger_highest", tierTaggerHighest);
      o.addProperty("tier_tagger_icons", tierTaggerIcons);
      o.addProperty("tier_tagger_tab", tierTaggerTab);
      o.addProperty("tier_tagger_retired", tierTaggerRetired);
      o.addProperty("tier_tagger_list", tierTaggerList);
      o.addProperty("tier_tagger_chat", tierTaggerChat);
      o.addProperty("tiers_chat", tiersChat);
      o.addProperty("tiers", tiers);
      o.addProperty("tiers_mode", tiersMode);
      o.addProperty("tiers_display", tiersDisplay);
      o.addProperty("tiers_icons", tiersIcons);
      o.addProperty("tiers_adaptive_separator", tiersAdaptiveSeparator);
      o.addProperty("tiers_tab", tiersTab);
      o.addProperty("tier_icon_style", tierIconStyle);
      o.addProperty("perf_entity_limits", perfEntityLimits);
      o.addProperty("perf_player_distance", perfPlayerDistance);
      o.addProperty("perf_mob_distance", perfMobDistance);
      o.addProperty("perf_item_distance", perfItemDistance);
      o.addProperty("perf_xp_distance", perfXpDistance);
      o.addProperty("perf_armor_stand_distance", perfArmorStandDistance);
      o.addProperty("perf_decoration_distance", perfDecorationDistance);
      o.addProperty("perf_projectile_distance", perfProjectileDistance);
      o.addProperty("perf_entity_culling", perfEntityCulling);
      o.addProperty("perf_item_piles2", perfItemPiles);
      o.addProperty("item_spread", itemSpread);
      o.addProperty("perf_particle_amount", perfParticleAmount);
      o.addProperty("perf_block_break_particles", perfBlockBreakParticles);
      o.addProperty("perf_explosion_particles", perfExplosionParticles);
      o.addProperty("perf_menu_fps", perfMenuFps);
      o.addProperty("perf_menu_fps_v2", true);
      o.addProperty("perf_no_particle_physics", perfNoParticlePhysics);
      o.addProperty("perf_nvidia_threaded2", perfNvidiaThreaded);
      o.addProperty("fullscreen_mode", fullscreenMode);
      o.addProperty("perf_low_latency", perfLowLatency);
      o.addProperty("invsee_summary", invseeSummary);
      o.addProperty("invsee_names", invseeNames);
      o.addProperty("invsee_armor", invseeArmor);
      o.addProperty("client_kits", clientKits);
      o.addProperty("invsee_every_chest", invseeEveryChest);
      o.addProperty("invsee_background", invseeBackground);
      o.addProperty("invsee_items", invseeItems);
      o.addProperty("totem_scout", totemScout);
      o.addProperty("totem_scout_hud", totemScoutHud);
      o.addProperty("totem_scout_fast", true);
      o.addProperty("fps_spoof", fpsSpoof);
      o.addProperty("totem_scout_exclude", totemScoutExclude);
      o.addProperty("totem_scout_seconds", totemScoutSeconds);
      o.addProperty("pause_disconnect_up", pauseDisconnectUp);
      o.addProperty("gui_menu_scale", guiMenuScale);
      o.addProperty("perf_block_entity_distance", perfBlockEntityDistance);
      o.add("hitbox_entities", HitboxSettings.toJson());
      o.addProperty("hitbox_look", hitboxLook);
      o.addProperty("hitbox_color", hitboxColor);
      o.addProperty("eye_color", eyeColor);
      o.addProperty("look_color", lookColor);

      // keys Astra no longer uses stay in the file (an add-on may still take them over)
      if (loadedSettings != null) {
         for (var en : loadedSettings.entrySet()) {
            if (!o.has(en.getKey())) {
               o.add(en.getKey(), en.getValue());
            }
         }
      }

      return o;
   }

   private static boolean bool(JsonObject o, String k, boolean def) {
      return o.has(k) ? o.get(k).getAsBoolean() : def;
   }

   private static int color(JsonObject o, String k, int def) {
      return o.has(k) ? o.get(k).getAsInt() & 16777215 : def;
   }

   private static float num(JsonObject o, String k, float def) {
      return o.has(k) ? o.get(k).getAsFloat() : def;
   }

   private static <E extends Enum<E>> E enumOr(Class<E> type, String name, E def) {
      try {
         return Enum.valueOf(type, name);
      } catch (IllegalArgumentException e) {
         return def;
      }
   }

   public static int popColorFor(int pops) {
      if (!popColorByCount) {
         return popColor;
      } else if (pops <= 2) {
         return 5635925;
      } else if (pops <= 4) {
         return 43520;
      } else if (pops <= 6) {
         return 16777045;
      } else {
         return pops <= 8 ? 16755200 : 16733525;
      }
   }

   public static int mix(int a, int b, float t) {
      int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   public enum KillEffect {
      OFF("Off"),
      LIGHTNING("Lightning"),
      FIREWORK("Firework"),
      BOTH("Both"),
      EXPLOSION("Explosion"),
      BLOOD("Blood"),
      SOULS("Souls"),
      HEARTS("Hearts"),
      TOTEM("Totem Burst"),
      ENDER("Ender"),
      CONFETTI("Confetti"),
      FLAMES("Flames"),
      ANGEL("Angel"),
      SONIC_BOOM("Sonic Boom"),
      FROST("Frost"),
      INK("Squid Ink"),
      CHERRY("Cherry Blossom"),
      VORTEX("Vortex"),
      NOTES("Music"),
      // Drawn as glowing geometry (WorldFx), like the rendered auras.
      RUNE_SEAL("✦ Rune Seal", "rune_seal", 2.2F),
      LIGHT_PILLAR("✦ Light Pillar", "light_pillar", 1.8F),
      SHATTER("✦ Crystal Shatter", "shatter", 2.0F),
      SHOCKWAVE("✦ Shockwave", "shockwave", 1.2F),
      BLACK_HOLE("✦ Black Hole", "black_hole", 2.2F),
      ASCENSION("✦ Ascension", "ascension", 2.4F),
      PIXEL_BURST("✦ Pixel Burst", "pixel_burst", 1.6F),
      FLAME_CROWN("✦ Flame Crown", "flame_crown", 2.0F),
      // Winter Update.
      ICE_STATUE("❄ Ice Statue", "ice_statue", 2.6F),
      BLIZZARD("❄ Blizzard", "blizzard", 2.6F),
      GIFT("✦ Gift", "gift", 2.4F),
      METEOR("✦ Meteor", "meteor", 2.0F),
      GRAVESTONE("✦ Gravestone", "gravestone", 3.0F),
      ICE_SPIKES("❄ Ice Spikes", "ice_spikes", 1.6F),
      STARFALL("✦ Starfall", "starfall", 2.4F),
      BALLOON("✦ Balloon", "balloon", 3.2F),
      VAMPIRE("✦ Vampire", "vampire", 3.2F),
      DRONE("✦ Drone Abduction", "drone", 3.4F),
      STONE_STATUE("✦ Stone Statue", "stone_statue", 3.4F),
      WITHERING("✦ Withering", "withering", 3.0F),
      SOUL("✦ Soul", "soul", 3.4F),
      WINGS("✦ Angel Wings", "wings", 3.2F),
      GLITCH("✦ Glitch", "glitch", 2.4F),
      ASHES("✦ Ashes", "ashes", 3.2F),
      ANVIL("✦ Anvil", "anvil", 3.0F),
      // Trails update.
      POPUP("✦ Kill Popup", "popup", 2.0F),
      SNAP("✦ Snap", "snap", 3.0F),
      ROCKET("✦ Rocket", "rocket", 2.4F),
      TORNADO("✦ Tornado", "tornado", 3.0F),
      // Noble drafts (2026-12-24).
      OBSIDIAN_CUT("✦ Obsidian Cut", "obsidian_cut", 2.2F),
      // 2.5 (BeamKillFx).
      SKY_BEAM("✦ Sky Beam", "sky_beam", 2.2F),
      ORBITAL_BEAM("✦ Orbital Beam", "orbital_beam", 2.3F),
      VOID_BEAM("✦ Void Beam", "void_beam", 2.3F),
      ICE_BEAM("❄ Ice Beam", "ice_beam", 2.3F),
      SNOW_CLOUD("❄ Snow Cloud", "snow_cloud", 2.0F),
      STARDUST("✦ Stardust", "stardust", 2.2F),
      FIRE_RING("✦ Fire Ring", "fire_ring", 1.4F);

      public final String label;
      /** For the drawn effects: the WorldFx kind and how long it lasts. */
      public final String render;
      public final float seconds;

      KillEffect(String label) {
         this(label, null, 0.0F);
      }

      KillEffect(String label, String render, float seconds) {
         this.label = label;
         this.render = render;
         this.seconds = seconds;
      }
   }

   public enum PopAnimation {
      NORMAL("Normal"),
      SHORT("Short"),
      NONE("None");

      public final String label;

      PopAnimation(String label) {
         this.label = label;
      }
   }

   public enum TintTarget {
      PLAYER("Player"),
      ARMOUR("Armour"),
      BOTH("Both");

      public final String label;

      TintTarget(String label) {
         this.label = label;
      }
   }
}
