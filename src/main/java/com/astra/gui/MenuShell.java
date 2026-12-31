package com.astra.gui;

import com.astra.Effects;
import com.astra.Group;
import com.astra.MenuTheme;
import com.astra.compat.Gui;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Icon;
import com.astra.gui.lab.Lab;
import com.astra.gui.lab.LabIcons;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The astra menu's frame: a sidebar (Modules, Settings, Social, Wardrobe, Profiles), a top bar
 * (search + category pills, or where you are) and the pages that aren't one of the old editor
 * pages: the module cards, the settings and the wardrobe. Opening a module shows its editor page
 * (AstraScreen draws those) under "Modules › Name".
 */
public final class MenuShell {
   /** Built once: the wardrobe slot icons and the version line are drawn every frame. */
   private static final java.util.Map<Group, ItemStack> ICONS = new java.util.EnumMap<>(Group.class);
   private static final String VERSION = "v" + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("astra").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

   private static final int SIDEBAR = 104;
   /** Height of the tab strip above the frame in the "Top bar" layout. */
   private static final int TABS = 26;

   /** Sidebar width: 0 in the "Top bar" layout (the pages are tabs above the frame then). */
   static int side() {
      return topLayout() ? 0 : SIDEBAR;
   }

   static boolean topLayout() {
      return com.astra.MenuTheme.navLayout == 1 || Lab.on();
   }

   /** Room the tab strip needs above the frame. */
   static int tabBar() {
      if (Lab.on()) {
         return LAB_NAV;
      }

      return topLayout() ? TABS : 0;
   }
   static final int TOP = 38;

   enum Nav {
      MODULES("Modules"),
      EFFECTS("Effects"),
      LOOKS("Looks"),
      DESIGN("Design"),
      ADDON("Add-on"),
      SETTINGS("Settings"),
      SOCIAL("Social"),
      WARDROBE("Wardrobe"),
      PROFILES("Profiles");

      String label;

      Nav(String label) {
         this.label = label;
      }
   }

   /** A card on the Modules page: opens a group's page; the switch (if any) turns it on or off. */
   record Module(String name, String desc, String cat, Group group, BooleanSupplier on, Consumer<Boolean> set, BooleanSupplier shown) {
      boolean toggles() {
         return this.on != null;
      }
   }

   private record Hit(int x, int y, int w, int h, Runnable run) {
      boolean in(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   static final String[] CATS = {"All", "Active", "Favorites", "PvP", "HUD", "Visuals", "Player"};

   /** Whether a module belongs in a tab: Active = switched on, Favorites = has the heart. */
   static boolean inCat(Module m, String c) {
      return switch (c) {
         case "All" -> true;
         case "Active" -> m.toggles() && m.on().getAsBoolean();
         case "Favorites" -> com.astra.ModuleFavorites.has(m.name());
         default -> m.cat().equals(c);
      };
   }

   static Nav nav = Nav.MODULES;
   /** Quick tour: where each page's tab, the search box and the cards were drawn last (x, y, w, h; w 0 = not shown). */
   static final float[][] TOUR_NAV = new float[Nav.values().length][4];
   static final float[] TOUR_SEARCH = new float[4];
   static final float[] TOUR_CARDS = new float[4];
   /** A module's (or wardrobe slot's) own page is open. */
   static boolean detail;
   static String detailName = "";
   /** The module card that opened the page (several modules share one page; only its rows show). */
   static String openedModule;

   /** Which rows of a shared settings page belong to which module (top-level row labels). */
   private static final java.util.Map<String, List<String>> ROWS = java.util.Map.ofEntries(
      java.util.Map.entry("Totem Pop Counter", List.of("Totem pop counter", "Your totems on HUD", "Pops in tab list")),
      java.util.Map.entry("Hit Color", List.of("Hit colour")),
      java.util.Map.entry("Hit Particles", List.of("Hit particles")),
      java.util.Map.entry("Kill Effects", List.of("Kill effect", "Kill sound")),
      java.util.Map.entry("Mace Effects", List.of("Mace smash ring", "Heavy smash boom")),
      java.util.Map.entry("Lunge Ring", List.of("Lunge ring")),
      java.util.Map.entry("FPS", List.of("FPS display")),
      java.util.Map.entry("Durability Warning", List.of("Armour durability warning")),
      java.util.Map.entry("Nametag in F5", List.of("Nametag in F5"))
   );

   /** The module whose toggle key goes on this page (the opened card, or the only switchable module of the page). */
   static String keyModuleFor(Group g) {
      if (openedModule != null && modules().stream().anyMatch(m -> m.name().equals(openedModule) && m.group() == g && m.toggles())) {
         return openedModule;
      }

      List<Module> mine = modules().stream().filter(m -> m.group() == g && m.toggles()).toList();
      return mine.size() == 1 ? mine.get(0).name() : null;
   }

   /** The rows to show on a group's page, or null for all of them. */
   static List<String> rowFilter(Group g) {
      if (!detail || openedModule == null) {
         return null;
      }

      boolean match = modules().stream().anyMatch(m -> m.name().equals(openedModule) && m.group() == g);
      return match ? ROWS.get(openedModule) : null;
   }
   private static String cat = "All";
   private static String query = "";
   private static int scroll;

   private final AstraScreen screen;
   private final List<Hit> hits = new ArrayList<>();
   private EditBox search;
   private int fx0;
   private int fy0;
   private int fx1;
   private int fy1;
   private int maxScroll;

   MenuShell(AstraScreen screen) {
      this.screen = screen;
      Lab.set("lab:open", 0.0F);
      current = this;
   }

   private static MenuShell current;

   /** Game test: the new menu (0 Glass, 1 Graphite, 2 Classic) on a page, or a module's page when module is set. */
   public static void labTest(int look, String page, String module) {
      MenuTheme.menuLook = look;
      nav = Nav.valueOf(page);
      detail = false;
      if (Minecraft.getInstance().screen instanceof AstraScreen s) {
         if (module != null && current != null) {
            modules().stream().filter(m -> m.name().equals(module)).findFirst().ifPresent(current::labOpen);
         }

         s.reinit();
      }
   }

   private static void save() {
      Effects.save();
   }

   /** Gametest: the shell's scroll positions. */
   static String scrollStateForTest() {
      return scroll + "/" + (int)labScrollTarget;
   }

   static void testCategory(String c) {
      cat = c == null ? "All" : c;
      query = "";
      scroll = 0;
   }

   /** The card that opens the list of all items (Looks › Add Item). */
   static final String ADD_ITEM = "+ Add Item";

   /** An added item's card opens that item's page, "+ Add Item" the list of all items. */
   static void prepare(Module m) {
      if (m.group() != Group.CUSTOM_LOOK) {
         return;
      }

      com.astra.CustomLooks.opened = null;
      if (!m.name().equals(ADD_ITEM)) {
         java.util.Set<String> taken = new java.util.HashSet<>();
         modules().stream().filter(x -> x.group() != Group.CUSTOM_LOOK).forEach(x -> taken.add(x.name()));
         for (String id : com.astra.CustomLooks.items()) {
            if (com.astra.CustomLooks.moduleName(id, taken).equals(m.name())) {
               com.astra.CustomLooks.opened = id;
            }
         }
      }
   }

   private static List<Module> modulesCache;
   private static long modulesCacheAt;

   /**
    * The module list is rebuilt at most four times a second. It was rebuilt dozens of times per frame (every tab, pill
    * and search call asked for it), which made the menu stutter; the switches inside are live lambdas, so nothing goes stale.
    */
   /** Game test: the names of all modules. */
   public static List<String> modulesForTest() {
      return modules().stream().map(Module::name).toList();
   }

   static List<Module> modules() {
      long now = System.nanoTime();
      List<Module> have = modulesCache;
      if (have == null || now - modulesCacheAt > 250_000_000L) {
         have = buildModules();
         modulesCache = have;
         modulesCacheAt = now;
      }

      return have;
   }

   private static List<Module> buildModules() {
      List<Module> m = new ArrayList<>();
      BooleanSupplier always = () -> true;
      // Modules
      m.add(new Module("Fullbright", "Max brightness everywhere", "Visuals", Group.MOD_FULLBRIGHT, () -> Effects.fullbright, v -> Effects.fullbright = v, always));
      m.add(new Module("Zoom", "Hold a key to zoom in", "Player", Group.MOD_ZOOM, () -> Effects.zoom, v -> Effects.zoom = v, always));
      m.add(new Module("Time Changer", "Override world time", "Visuals", Group.MOD_TIME, () -> Effects.timeChanger, v -> Effects.timeChanger = v, always));
      m.add(new Module("Weather Changer", "Override world weather", "Visuals", Group.MOD_WEATHER, () -> Effects.weatherChanger, v -> Effects.weatherChanger = v, always));
      m.add(new Module("Block Overlay", "Colour and fill the block outline", "Visuals", Group.MOD_BLOCK_OVERLAY, () -> Effects.blockOverlay, v -> Effects.blockOverlay = v, always));
      m.add(new Module("Keystrokes", "Keys and CPS on the HUD", "HUD", Group.MOD_KEYSTROKES, () -> Effects.keystrokes, v -> Effects.keystrokes = v, always));
      m.add(new Module("Ping", "Server latency", "HUD", Group.MOD_PING, () -> Effects.pingDisplay, v -> Effects.pingDisplay = v, always));
      m.add(new Module("Sprint", "Always sprint and a sprint readout", "Player", Group.MOD_SPRINT, () -> Effects.sprintAlways, v -> Effects.sprintAlways = v, always));
      m.add(new Module("Clean View", "Remove screen clutter", "Visuals", Group.MOD_CLEAN_VIEW, () -> Effects.noHurtCam || Effects.noVignette || Effects.noPumpkin, v -> {
         Effects.noHurtCam = v;
         Effects.noVignette = v;
         Effects.noPumpkin = v;
      }, always));
      m.add(new Module("No Death Animation", "Players and mobs don't fall over when they die", "PvP", Group.MOD_DEATH, () -> Effects.noDeathAnim, v -> Effects.noDeathAnim = v, always));
      m.add(new Module("Nostalgia", "Potion glint, old potions and old hurt camera", "Visuals", Group.MOD_NOSTALGIA, () -> Effects.potionGlint, v -> Effects.potionGlint = v, always));
      m.add(new Module("3D Crystals", "End crystals in your hand, on the ground and in item frames are the real spinning 3D crystal", "Visuals", Group.MOD_CRYSTAL_3D, () -> Effects.crystal3d, v -> Effects.crystal3d = v, always));
      m.add(new Module("Armor Glint", "Blast Protection and Protection armour get their own glint colour", "Visuals", Group.MOD_ARMOR_GLINT, () -> Effects.armorGlintBlast || Effects.armorGlintProt, v -> {
         Effects.armorGlintBlast = v;
         Effects.armorGlintProt = v;
      }, always));
      m.add(new Module("Trim Glow", "Armor trims shine at full brightness, even in the dark", "Visuals", Group.MOD_TRIM_GLOW, () -> Effects.trimGlow, v -> Effects.trimGlow = v, always));
      m.add(new Module("Hide Armor", "Hide armor by slot", "Visuals", Group.MOD_HIDE_ARMOR, () -> Effects.hideHelmet || Effects.hideChest || Effects.hideLegs || Effects.hideBoots, v -> {
         Effects.hideHelmet = v;
         Effects.hideChest = v;
         Effects.hideLegs = v;
         Effects.hideBoots = v;
      }, always));
      m.add(new Module("Transparent Players", "See-through player models", "Visuals", Group.MOD_TRANSPARENT, () -> Effects.transparentPlayers, v -> Effects.transparentPlayers = v, always));
      m.add(new Module("Pop Chams", "A ghost where a player popped a totem", "Effects", Group.MOD_POP_CHAMS, () -> Effects.popChams, v -> Effects.popChams = v, always));
      m.add(new Module("Ambience", "Recolour water, grass and leaves", "Visuals", Group.MOD_AMBIENCE, () -> Effects.ambience, v -> {
         Effects.ambience = v;
         com.astra.Modules.ambienceChanged();
      }, always));
      m.add(new Module("Anti Alt", "Spoof name and skin", "Player", Group.MOD_ANTI_ALT, () -> Effects.antiAlt, v -> Effects.antiAlt = v, always));
      m.add(new Module("Hide Inventory Model", "No player in the inventory", "Visuals", Group.MOD_HIDE_INV_MODEL, () -> Effects.hideInventoryModel, v -> Effects.hideInventoryModel = v, always));
      m.add(new Module("Crossbow Tweaks", "Show loaded arrow type", "PvP", Group.MOD_CROSSBOW, () -> Effects.crossbowTweaks, v -> Effects.crossbowTweaks = v, always));
      m.add(new Module("Auto Text", "Chat macros and auto GG", "Player", Group.MOD_AUTO_TEXT, () -> com.astra.AutoText.autoGg, v -> {
         com.astra.AutoText.load();
         com.astra.AutoText.autoGg = v;
         com.astra.AutoText.save();
      }, always));
      m.add(new Module("Command Keys", "Keys that send chats and commands (replaces the CommandKeys mod)", "Player", Group.MOD_COMMAND_KEYS, () -> Effects.commandKeys, v -> Effects.commandKeys = v, always));
      m.add(new Module("Crosshair Tweaks", "Crosshair colours on players, friends, mobs and while flying", "HUD", Group.MOD_CROSSHAIR_ADDONS, () -> Effects.crosshairAddons, v -> Effects.crosshairAddons = v, always));
      m.add(new Module("Motion Blur", "Smooth trails when you move the camera", "Visuals", Group.MOD_MOTION_BLUR, () -> Effects.motionBlur, v -> Effects.motionBlur = v, always));
      m.add(new Module("Jump Circles", "A ring on the ground where you jump", "Visuals", Group.MOD_JUMP_CIRCLES, () -> Effects.jumpCircles, v -> Effects.jumpCircles = v, always));
      m.add(new Module("Lyrics", "The words of the song Spotify plays, live on your screen with animated looks", "HUD", Group.MOD_LYRICS, () -> Effects.lyrics, v -> Effects.lyrics = v, always));
      m.add(new Module("Trails", "Glowing ribbon trail behind players", "Effects", Group.MOD_TRAILS, () -> com.astra.Trails.on, v -> com.astra.Trails.on = v, always));
      m.add(new Module("Client Side Trims", "Armour trims on your armour, only you see them", "Visuals", Group.MOD_TRIMS, () -> Effects.clientTrims, v -> Effects.clientTrims = v, always));
      m.add(new Module("Custom Totem Pop Particle", "Your own totem pop particles and pop model", "Effects", Group.MOD_TOTEM_PARTICLE, () -> Effects.customTotem, v -> Effects.customTotem = v, () -> false)); // opened from Styles > Totem
      m.add(new Module("Custom Fog", "Fog colour and distance per dimension", "Visuals", Group.MOD_FOG, () -> Effects.customFog, v -> Effects.customFog = v, always));
      m.add(new Module("No Refresh Scroll", "The server list stays where you scrolled after Refresh", "Player", Group.MOD_NO_REFRESH_SCROLL, () -> Effects.noRefreshScroll, v -> Effects.noRefreshScroll = v, always));
      m.add(new Module("Fast Items", "Dropped items face you and are flat", "Visuals", Group.MOD_FAST_ITEMS, () -> Effects.fastItems, v -> Effects.fastItems = v, always));
      m.add(new Module("Toggle Sprint Display", "[Sprinting (Toggled)] on your HUD, move it in the HUD editor", "HUD", Group.MOD_SPRINT_DISPLAY, () -> Effects.sprintDisplay, v -> Effects.sprintDisplay = v, always));
      m.add(new Module("AppleSkin", "Hunger and saturation of food, and what it fills on your bar", "HUD", Group.MOD_FOOD_INFO, () -> Effects.foodInfo, v -> Effects.foodInfo = v, always));
      m.add(new Module("Tier Tagger", "MCTiers tier in front of player names, /tiertagger <name>", "PvP", Group.MOD_TIER_TAGGER, () -> Effects.tierTagger, v -> Effects.tierTagger = v, always));
      m.add(new Module("Tiers", "PvPTiers tier after player names, /tiers <name>", "PvP", Group.MOD_TIERS, () -> Effects.tiers, v -> Effects.tiers = v, always));
      m.add(new Module("Simple Shulker Preview", "First item and fill bar on shulker box icons", "HUD", Group.MOD_SHULKER_PREVIEW, () -> Effects.shulkerPreview, v -> Effects.shulkerPreview = v, always));
      m.add(new Module("Shulker Box Tooltip", "Contents of shulkers and containers as a grid in the tooltip", "HUD", Group.MOD_SHULKER_TOOLTIP, () -> Effects.shulkerTooltip, v -> Effects.shulkerTooltip = v, always));
      m.add(new Module("HerosAnchorOptimizer", "Respawn anchors explode instantly on high ping", "PvP", Group.MOD_ANCHOR_OPTIMIZER, () -> Effects.anchorOptimizer, v -> Effects.anchorOptimizer = v, always));
      m.add(new Module("Neon Outline", "A neon glow outline around you and other players, own colour, width or rainbow", "Visuals", Group.MOD_STYLE_OUTLINE, () -> com.astra.styles.StyleFx.outline, v -> {
         com.astra.styles.StyleFx.outline = v;
         com.astra.styles.StyleFx.save();
      }, always));
      m.add(new Module("Social Badge", "Your YouTube, TikTok, Twitch ... logo on the recipe book button, your name next to it", "Visuals", Group.MOD_STYLE_SOCIAL, () -> com.astra.styles.SocialBadge.valid(com.astra.styles.StyleFx.socialLogo), v -> {
         com.astra.styles.StyleFx.socialLogo = v ? (com.astra.styles.SocialBadge.valid(com.astra.styles.StyleFx.socialLogo) ? com.astra.styles.StyleFx.socialLogo : "youtube") : "off";
         com.astra.styles.StyleFx.save();
      }, always));
      // Style Combos is the first Looks entry (first tab on the Looks page, first in the list).
      m.add(new Module("Style Combos", "Your own presets: all your looks with their colours and sizes", "Looks", Group.STYLE_COMBOS, null, null, always));
      m.add(new Module("Styles over Server Packs", "Your Astra styles stay visible on servers with their own resource pack", "Looks", Group.MOD_STYLES_OVER_SERVER, () -> com.astra.styles.StyleFx.stylesOverServer, v -> {
         com.astra.styles.StyleFx.stylesOverServer = v;
         com.astra.styles.StyleFx.save();
         com.astra.styles.ServerPacks.apply();
      }, always));
      m.add(new Module("Sky Effects", "Shooting stars, meteor showers, aurora, comets, milky way, blood moon, fireworks and more in the night sky", "Visuals", Group.MOD_SKY_FX, () -> Effects.skyFx, v -> Effects.skyFx = v, always));
      m.add(new Module("Highlighter", "A coloured square behind totems, pearls, crystals, crossbows and maces in your inventory", "Visuals", Group.MOD_SLOT_COLOURS, () -> Effects.slotHighlight, v -> Effects.slotHighlight = v, always));
      m.add(new Module("Item Highlighter", "Coloured borders by rarity, plus your own list of items highlighted in slots and on the ground", "Visuals", Group.MOD_ITEM_HIGHLIGHT, () -> Effects.itemHighlight, v -> Effects.itemHighlight = v, always));
      m.add(new Module("Crosshair Addons", "Icons around the crosshair: target, hitmarker, elytra, shields", "HUD", Group.MOD_XHAIR_ADDONS, () -> Effects.xhairAddons, v -> Effects.xhairAddons = v, always));
      m.add(new Module("Keystrokes Overlay", "A keyboard and mouse on your HUD in four themes", "HUD", Group.MOD_KEY_OVERLAY, () -> Effects.keyOverlay, v -> Effects.keyOverlay = v, always));
      m.add(new Module("CPS Counter", "Left | right clicks per second", "HUD", Group.MOD_CPS_COUNTER, () -> Effects.cpsCounter, v -> Effects.cpsCounter = v, always));
      m.add(new Module("Advanced Reach Display", "Distance to your target, last hit and average reach", "HUD", Group.MOD_REACH_DISPLAY, () -> Effects.reachDisplay, v -> Effects.reachDisplay = v, always));
      m.add(new Module("Shield Status", "Shields turn green when they can block and red while an axe has disabled them", "PvP", Group.MOD_SHIELD_STATUS, () -> Effects.shieldStatus, v -> Effects.shieldStatus = v, always));
      m.add(new Module("Shield Fixes", "Shield raise indicator, the right shield sounds when you hit and other players' shields shown correctly", "PvP", Group.MOD_SHIELD_FIXES, () -> Effects.shieldFixes, v -> Effects.shieldFixes = v, always));
      m.add(new Module("Menu Sounds", "A soft sound when the mouse moves onto a module, emote or button", "Player", Group.MOD_MENU_SOUNDS, () -> Effects.hoverSound > 0, v -> Effects.hoverSound = v ? Math.max(1, Effects.hoverSound) : 0, always));
      m.add(new Module("BossBar Toggle", "Hide boss bars - /bossbar toggle, on, off, status", "HUD", Group.MOD_BOSSBAR, () -> Effects.bossBarToggle, v -> Effects.bossBarToggle = v, always));
      m.add(new Module("Frame Monitor", "Shows your FPS, 1% lows and WHY the game stutters (GC pause, crowded scene, other) - also saved to config/astra/framemonitor.txt", "HUD", Group.MOD_FRAME_MONITOR, () -> Effects.frameMonitor, v -> {
         Effects.frameMonitor = v;
         com.astra.FrameMonitor.reset();
      }, always));
      m.add(new Module("Direction HUD", "Compass bar showing your heading, waypoints and degrees at the top of the screen", "HUD", Group.MOD_DIRECTION_HUD, () -> Effects.directionHud, v -> Effects.directionHud = v, always));
      m.add(new Module("Inventory Tools", "Search your inventory, lock slots so items there can't be moved or dropped, and see how many matches you have", "Player", Group.MOD_INV_TOOLS, () -> Effects.invTools, v -> Effects.invTools = v, always));
      m.add(new Module("Item Counter", "Count the amount of listed items in your inventory on the HUD, with icon and number", "HUD", Group.MOD_ITEM_COUNTER, () -> Effects.itemCounter, v -> Effects.itemCounter = v, always));
      m.add(new Module("Clear Background", "Allows you to remove the background of different things (inventories, pause menu, menus, blur, chat)", "Visuals", Group.MOD_CLEAR_BG, () -> Effects.clearBg, v -> Effects.clearBg = v, always));
      m.add(new Module("TNT Timer", "Shows a timer that indicates when the TNT explodes", "PvP", Group.MOD_TNT_TIMER, () -> Effects.tntTimer, v -> Effects.tntTimer = v, always));
      m.add(new Module("ht3ontop2", "Every real FPS saver in one place: one-click boost, fewer particles and cosmetics at a distance, auto low-FPS mode and more - no fake FPS", "Performance", Group.MOD_FPS_SETTINGS, () -> Effects.fpsSettings, v -> Effects.fpsSettings = v, always));
      m.add(new Module("Bad Optimizations", "Experimental tweaks that squeeze out extra FPS - every switch is off by default and can be turned off again at any time", "Performance", Group.MOD_BAD_OPT, () -> Effects.badOpt, v -> Effects.badOpt = v, always));
      m.add(new Module("Smooth Hotbar", "The selection frame glides to the new slot instead of jumping", "HUD", Group.MOD_SMOOTH_HOTBAR, () -> Effects.smoothHotbar, v -> Effects.smoothHotbar = v, always));
      m.add(new Module("ht3ontop", "Shows \"EAT!\" under your crosshair while you are below 4 hearts", "HUD", Group.MOD_HT3ONTOP, () -> Effects.ht3ontop, v -> Effects.ht3ontop = v, always));
      m.add(new Module("Elytra Tweaks", "Small elytra helpers - your elytra can't be put on an armor stand by accident", "Player", Group.MOD_ELYTRA_TWEAKS, () -> Effects.elytraTweaks, v -> Effects.elytraTweaks = v, always));
      m.add(new Module("Drop Guard", "Lock items so Q can't throw them away (hold the lock key, Alt by default, and click an item in your inventory) - drag them out of the inventory to drop", "Player", Group.MOD_DROP_GUARD, () -> Effects.dropGuard, v -> Effects.dropGuard = v, always));
      m.add(new Module("Hologram Text", "Media: a text floating above your nametag like a hologram (e.g. twitch.tv/name) - everyone with Astra sees it", "Visuals", Group.MOD_HOLO, () -> !com.astra.Extras.holoText().isEmpty(), v -> com.astra.Extras.setHoloText(v ? (com.astra.Extras.holoText().isEmpty() ? "twitch.tv/example" : com.astra.Extras.holoText()) : ""), () -> com.astra.Ranks.media("Hologram Text")));
      m.add(new Module("Small Items", "Everything in your hand is drawn smaller - as small as you want", "Player", Group.MOD_SMALL_ITEMS, () -> Effects.smallItems, v -> Effects.smallItems = v, always));
      m.add(new Module("No Item Swap Animation", "The hand doesn't dip when you switch items", "Player", Group.MOD_NO_SWAP, () -> Effects.noSwapAnim, v -> Effects.noSwapAnim = v, always));
      m.add(new Module("Name & Skin Changer", "Other names, skins, tiers and trims for players - only on your screen", "Visuals", Group.MOD_NAME_SKIN, () -> Effects.nameSkinChanger, v -> Effects.nameSkinChanger = v, always));
      m.add(new Module("FastQuit", "Leave singleplayer worlds at once, they save in the background", "Performance", Group.MOD_FAST_QUIT, () -> Effects.fastQuit, v -> Effects.fastQuit = v, always));
      m.add(new Module("Better Screens", "See-through containers, keep the cursor, click out to close", "Visuals", Group.MOD_BETTER_SCREENS, () -> Effects.betterScreens, v -> Effects.betterScreens = v, always));
      m.add(new Module("Old Potions", "Old potion colours, glint and the 1.8.9 bottles", "Visuals", Group.MOD_OLD_POTIONS, () -> Effects.oldPotionColours, v -> Effects.oldPotionColours = v, always));
      m.add(new Module("Chat Heads", "The sender's head in front of chat messages", "Player", Group.MOD_CHAT_HEADS, () -> Effects.chatHeads, v -> Effects.chatHeads = v, always));
      m.add(new Module("Status Effect Timer", "Time left inside the effect icons at the top right", "HUD", Group.MOD_EFFECT_TIMER, () -> Effects.effectTimer, v -> Effects.effectTimer = v, always));
      m.add(new Module("Clear Water/Lava/Powder Snow", "No thick fog under water, in lava and powder snow", "Visuals", Group.MOD_CLEAR_FLUIDS, () -> Effects.clearFluids, v -> Effects.clearFluids = v, always));
      m.add(new Module("Chat Tools", "Times, stacked messages, search and copy in the chat", "Player", Group.MOD_CHAT_TOOLS, () -> Effects.chatTools, v -> Effects.chatTools = v, always));
      m.add(new Module("No Resource Pack Warnings", "No warnings for packs made for other versions", "Visuals", Group.MOD_NO_PACK_WARNINGS, () -> Effects.noPackWarnings, v -> Effects.noPackWarnings = v, always));
      m.add(new Module("Sidekick", "An animal that follows you, with its own name - everyone sees it", "Player", Group.MOD_SIDEKICK, () -> !com.astra.Extras.sidekick().isEmpty(), v -> com.astra.Extras.setSidekick(v ? "fox" : ""), always));
      m.add(new Module("Renders", "Hand shader and glowing players", "Effects", Group.MOD_RENDERS, () -> Effects.handChams || Effects.glowPlayers, v -> {
         Effects.handChams = v;
         Effects.glowPlayers = v;
      }, always));
      m.add(new Module("Nametags", "Custom nametag display", "Visuals", Group.MOD_NAMETAGS, () -> Effects.nametagPing || Effects.nametagStyle, v -> {
         Effects.nametagPing = v;
         Effects.nametagStyle = v;
      }, always));
      m.add(new Module("Browser", "A real web browser inside the game, with a small HUD window", "Player", Group.MOD_BROWSER, () -> Effects.browserHud, v -> Effects.browserHud = v, always));
      m.add(new Module("Music Player", "Play, pause and skip your music", "Player", Group.MOD_MUSIC, () -> Effects.musicKeys, v -> Effects.musicKeys = v, always));
      m.add(new Module("GUI Tweaks", "No blur, durability, effect timers, crosshair", "HUD", Group.MOD_GUI_TWEAKS, () -> Effects.guiNoBlur || Effects.guiDurability || Effects.guiEffects, v -> {
         Effects.guiNoBlur = v;
         Effects.guiDurability = v;
         Effects.guiEffects = v;
      }, always));
      m.add(new Module("Hide Grass", "No grass, ferns or bushes (only for you)", "Visuals", Group.MOD_HIDE_GRASS, () -> Effects.hideGrass, v -> {
         Effects.hideGrass = v;
         com.astra.Modules.ambienceChanged();
      }, always));
      m.add(new Module("Scoreboard", "Smaller, bigger, moved or hidden", "HUD", Group.MOD_SCOREBOARD, () -> Effects.scoreboardScale != 100 || Effects.scoreboardY != 0 || Effects.scoreboardHide, v -> {
         if (!v) {
            Effects.scoreboardScale = 100;
            Effects.scoreboardY = 0;
            Effects.scoreboardHide = false;
         } else if (Effects.scoreboardScale == 100) {
            Effects.scoreboardScale = 80;
         }
      }, always));
      m.add(new Module("Armor HUD", "Your armour and its durability", "HUD", Group.MOD_ARMOR_HUD, () -> Effects.armorHud, v -> Effects.armorHud = v, always));
      m.add(new Module("Client Kits", "Save your inventory as kits and put one on with a key or /ck (like the Client Kits mod)", "Player", Group.CLIENT_KITS, () -> Effects.clientKits, v -> Effects.clientKits = v, always));
      m.add(new Module("Mouse Tweaks", "Drag and scroll to move items in inventories", "Player", Group.MOD_MOUSE_TWEAKS, () -> Effects.mouseTweaks, v -> Effects.mouseTweaks = v, com.astra.Ranks::mouseTweaks));
      m.add(new Module("Leave Confirm", "Click Disconnect twice, no misclicks in a fight", "Player", Group.MOD_LEAVE_CONFIRM, () -> Effects.leaveConfirm, v -> Effects.leaveConfirm = v, always));
      // Performance tab (only what Sodium, ImmediatelyFast, EntityCulling & co. don't already do, plus vanilla's own video settings)
      m.add(new Module("FPS Boost", "One click: the settings that cost FPS, off", "Performance", Group.MOD_PERF_BOOST, null, null, always));
      m.add(new Module("Video Settings", "Render distance, max FPS, VSync, fullscreen", "Performance", Group.MOD_PERF_VIDEO, null, null, always));
      m.add(new Module("Details", "Clouds, particles, shadows, biome blend…", "Performance", Group.MOD_PERF_DETAILS, null, null, always));
      m.add(new Module("FPS Limits", "Main menu FPS and a cap while tabbed out", "Performance", Group.MOD_PERF_FPS, () -> Effects.perfUnfocusedFps > 0 || Effects.perfMenuFps > 0, v -> {
         Effects.perfUnfocusedFps = v ? 30 : 0;
         Effects.perfMenuFps = v ? Effects.MENU_FPS_MONITOR : 0;
      }, always));
      m.add(new Module("Particle Physics", "Off: particles skip block collisions", "Performance", Group.MOD_PERF_PARTICLES, () -> Effects.perfNoParticlePhysics, v -> Effects.perfNoParticlePhysics = v, always));
      m.add(new Module("Cursor Center Fix", "The mouse always starts in the middle when you open a menu or your inventory", "Player", Group.MOD_CURSOR_CENTER, () -> Effects.cursorCenter, v -> Effects.cursorCenter = v, always));
      m.add(new Module("Freelook", "Hold a key to look around you in third person, your aim stays where it is", "Player", Group.MOD_FREELOOK, () -> Effects.freelook, v -> Effects.freelook = v, always));
      m.add(new Module("Color Saturation", "More or less colour in the whole world", "Visuals", Group.MOD_SATURATION, () -> Effects.colorSaturationOn, v -> Effects.colorSaturationOn = v, always));
      m.add(new Module("Silver Moment", "After your kill a wave turns the world silver for a moment; you keep your colours", "PvP", Group.MOD_SILVER_MOMENT, () -> Effects.silverMoment, v -> Effects.silverMoment = v, always));
      m.add(new Module("Numerical Enchantments", "Sharpness 5 instead of Sharpness V in tooltips", "Visuals", Group.MOD_NUM_ENCHANTS, () -> Effects.numericalEnchants, v -> Effects.numericalEnchants = v, always));
      m.add(new Module("Mount Opacity", "The horse or animal you ride becomes see-through", "Visuals", Group.MOD_MOUNT_OPACITY, () -> Effects.mountOpacity, v -> Effects.mountOpacity = v, always));
      m.add(new Module("Dark Graph", "The F3 debug charts in a dark theme", "Visuals", Group.MOD_DARK_GRAPH, () -> Effects.darkGraph, v -> Effects.darkGraph = v, always));
      m.add(new Module("FOV Changer", "Choose how much your view widens when sprinting, flying or pulling a bow", "Player", Group.MOD_FOV_CHANGER, () -> Effects.fovChanger, v -> Effects.fovChanger = v, always));
      m.add(new Module("Combo Counter", "How many hits in a row you landed without getting hit", "PvP", Group.MOD_COMBO, () -> Effects.comboCounter, v -> Effects.comboCounter = v, always));
      m.add(new Module("Cooldown HUD", "Time left for pearls, wind charges, shields and other item cooldowns", "PvP", Group.MOD_COOLDOWN_HUD, () -> Effects.cooldownHud, v -> Effects.cooldownHud = v, always));
      m.add(new Module("Low Health Warning", "Red pulse at the screen edges when you're low", "PvP", Group.MOD_LOW_HEALTH, () -> Effects.lowHealthWarning, v -> Effects.lowHealthWarning = v, always));
      m.add(new Module("Hit Sound", "Your own sound when you hit someone", "PvP", Group.MOD_HIT_SOUND, () -> Effects.hitSound, v -> Effects.hitSound = v, always));
      m.add(new Module("Armour Break Alert", "Tells you when an opponent's armour piece breaks", "PvP", Group.MOD_ARMOUR_BREAK, () -> Effects.armourBreakAlert, v -> Effects.armourBreakAlert = v, always));
      m.add(new Module("Dynamic Lights", "Torches, lanterns and lava buckets light up the world while you hold them", "Visuals", Group.MOD_DYN_LIGHTS, () -> Effects.dynLights, v -> {
         Effects.dynLights = v;
         com.astra.BetterGrass.refresh();
      }, always));
      m.add(new Module("3D Skin Layers", "The outer layer of skins (hat, jacket, sleeves, trousers) in real 3D", "Visuals", Group.MOD_SKIN_LAYERS, () -> Effects.skinLayers3d, v -> Effects.skinLayers3d = v, always));
      m.add(new Module("Status Effect Bars", "A small bar under each effect icon shows how much time is left", "HUD", Group.MOD_EFFECT_BARS, () -> Effects.effectBars, v -> Effects.effectBars = v, always));
      m.add(new Module("Tooltip Scroll", "Tooltips too long for the screen scroll with the mouse wheel", "HUD", Group.MOD_TOOLTIP_SCROLL, () -> Effects.tooltipScroll, v -> Effects.tooltipScroll = v, always));
      m.add(new Module("Chat Design", "A fresh chat look: messages slide in smoothly, own background, rounded typing box", "HUD", Group.MOD_CHAT_DESIGN, () -> Effects.chatDesign, v -> Effects.chatDesign = v, always));
      m.add(new Module("Better Grass", "Grass, mycelium and podzol sides look like their top, slopes look connected", "Visuals", Group.MOD_BETTER_GRASS, () -> Effects.betterGrass, v -> {
         Effects.betterGrass = v;
         com.astra.BetterGrass.refresh();
      }, always));
      m.add(new Module("Menu Animations", "Menus open smoothly: Astra menu, pause menu, chat and the Tab list", "HUD", Group.MOD_MENU_ANIM, () -> Effects.menuAnim, v -> Effects.menuAnim = v, always));
      m.add(new Module("Pause Cards", "Music, Social, your profile and quick buttons as clean cards in the pause menu", "HUD", Group.MOD_PAUSE_CARDS, () -> Effects.pauseCards, v -> Effects.pauseCards = v, always));
      m.add(new Module("Totem Options", "Disable the equip animation, size of the totem in your hand, and the pop: on/off, length, size, no spin, centred", "PvP", Group.MOD_TOTEM_CUSTOMIZER, com.astra.TotemCustomizer::on, v -> {
         com.astra.TotemCustomizer.enabled = v;
         com.astra.TotemCustomizer.save();
      }, always));
      m.add(new Module("AFK Screen", "After a few minutes without input a calm AFK screen shows - any key brings you back", "HUD", Group.MOD_AFK_SCREEN, () -> Effects.afkScreen, v -> Effects.afkScreen = v, always));
      m.add(new Module("Log Cleaner", "Deletes old packed log files at start to free disk space", "Performance", Group.MOD_LOG_CLEANER, () -> Effects.logCleaner, v -> Effects.logCleaner = v, always));
      m.add(new Module("Nametag Distance", "Don't draw other players' nametags far away - big win in full lobbies", "Performance", Group.MOD_PERF_TAGS, () -> Effects.perfTagDistance > 0, v -> Effects.perfTagDistance = v ? 32 : 0, always));
      m.add(new Module("Hide Far Particles", "Particles far away are not even created - crystal PvP, explosions", "Performance", Group.MOD_PERF_FAR_PARTICLES, () -> Effects.perfFarParticles, v -> Effects.perfFarParticles = v, always));
      m.add(new Module("Lag Spike Guard", "Astra saves its files in the background, so a slow disk never freezes a frame", "Performance", Group.MOD_PERF_SPIKES, () -> Effects.lagSpikeGuard, v -> Effects.lagSpikeGuard = v, always));
      m.add(new Module("Low Memory Mode", "Menu pictures are let go after you close the menu - less RAM", "Performance", Group.MOD_PERF_MEMORY, () -> Effects.lowMemory, v -> Effects.lowMemory = v, always));
      m.add(new Module("Block Entity Distance", "Don't draw far chests, signs, banners, heads", "Performance", Group.MOD_PERF_BLOCK_ENTITIES, () -> Effects.perfBlockEntityDistance < Effects.PERF_BE_OFF, v -> Effects.perfBlockEntityDistance = v ? 48 : Effects.PERF_BE_OFF, always));
      // Admins only (the admin role from the admin panel), whatever rank the panel gives it.
      m.add(new Module("FPS Spoof", "Every FPS counter shows more: 1.2x, 1.5x, 2x…", "Player", Group.MOD_FPS_SPOOF, () -> Effects.fpsSpoof > 1.001, v -> Effects.fpsSpoof = v ? 2.0 : 1.0, com.astra.Vip::admin));
      m.add(new Module("Auto Reconnect", "Back onto the server after a kick or crash", "Player", Group.MOD_RECONNECT, () -> Effects.autoReconnect, v -> Effects.autoReconnect = v, always));
      m.add(new Module("Stun Slam Guard", "Mace too early or too late? It tells you", "PvP", Group.MOD_MACE_GUARD, () -> Effects.maceGuard, v -> Effects.maceGuard = v, always));
      m.add(new Module("Stun Slam Streak", "Counts your stun slams in a row, with effects that get better the longer your streak is", "PvP", Group.MOD_STUN_STREAK, () -> { com.astra.StunSlamStreak.load(); return com.astra.StunSlamStreak.on; }, com.astra.StunSlamStreak::set, always));
      m.add(new Module("Waypoints", "Beams and markers, J adds one", "Player", Group.MOD_WAYPOINTS, () -> Effects.waypoints, v -> Effects.waypoints = v, always));
      m.add(new Module("Watch Together", "YouTube and Twitch with friends, in sync", "Player", Group.MOD_WATCH, null, null, always));
      // PvP
      m.add(new Module("Totem Pop Counter", "Pops next to the nametag, your totems on the HUD", "PvP", Group.EFFECTS_COMBAT, () -> Effects.popCounter, v -> Effects.popCounter = v, always));
      m.add(new Module("Hit Color", "Recolour the hurt flash", "PvP", Group.EFFECTS_COMBAT, () -> Effects.damageTint, v -> Effects.damageTint = v, always));
      m.add(new Module("Hit Particles", "Crit and sweep particles in your colour", "PvP", Group.EFFECTS_COMBAT, () -> Effects.hitParticles, v -> Effects.hitParticles = v, always));
      m.add(new Module("Clean PvP", "A calm screen for fights: no hurt tilt, no vignette, no pumpkin, fewer explosion and break particles, no view bobbing", "PvP", Group.MOD_CLEAN_PVP, com.astra.CleanPvp::on, com.astra.CleanPvp::set, always));
      m.add(new Module("Killstreak Styles", "A big announcer when your kills chain up: Double Kill, Triple Kill, Rampage...", "PvP", Group.MOD_KILLSTREAK, () -> { com.astra.PvpFx.load(); return com.astra.PvpFx.streakStyle != 0; }, v -> {
         com.astra.PvpFx.load();
         com.astra.PvpFx.streakStyle = v ? (com.astra.PvpFx.streakStyle == 0 ? 1 : com.astra.PvpFx.streakStyle) : 0;
         com.astra.PvpFx.save();
      }, always));
      m.add(new Module("Crit Effects", "Your own particles on critical hits: sparks, stars, hearts, flames, cherry, snow and more", "PvP", Group.MOD_CRIT_FX, () -> { com.astra.PvpFx.load(); return com.astra.PvpFx.critStyle != 0; }, v -> {
         com.astra.PvpFx.load();
         com.astra.PvpFx.critStyle = v ? (com.astra.PvpFx.critStyle == 0 ? 1 : com.astra.PvpFx.critStyle) : 0;
         com.astra.PvpFx.save();
      }, always));
      m.add(new Module("Death Effects", "An effect where other players die (your own kills keep their Kill Effect)", "PvP", Group.MOD_DEATH_FX, com.astra.PvpFx::deathOn, v -> {
         com.astra.PvpFx.load();
         com.astra.PvpFx.deathEffect = v ? (com.astra.PvpFx.deathOn() ? com.astra.PvpFx.deathEffect : "soul") : "off";
         com.astra.PvpFx.save();
      }, always));
      m.add(new Module("Kill Effects", "60+ kill effects and animations: lightning, black hole, grim reaper, dragon bite, UFO and more, with sounds", "Effects", Group.EFFECTS_COMBAT, null, null, always));
      m.add(new Module("Mace Effects", "Mace slam effects and animations: shockwave ring, crater, lightning slam, anime impact and more", "Effects", Group.EFFECTS_WEAPONS, () -> Effects.maceRing || com.astra.styles.MaceEffect.valid(com.astra.styles.StyleFx.maceEffect), v -> {
         Effects.maceRing = v;
         if (!v) {
            com.astra.styles.StyleFx.maceEffect = "off";
            com.astra.styles.StyleFx.save();
         }
      }, always));
      m.add(new Module("Lunge Ring", "Shows when your spear can lunge again", "PvP", Group.EFFECTS_WEAPONS, () -> Effects.spearCharge, v -> Effects.spearCharge = v, always));
      m.add(new Module("Hitbox Color", "Hitbox colours, thickness, head box and facing line", "PvP", Group.EFFECTS_HITBOXES, null, null, always));
      m.add(new Module("Hitbox Entities", "Colour, size and on/off for every entity, with preview", "PvP", Group.HITBOX_ENTITIES, null, null, always));
      m.add(new Module("Fight Presets", "Inventory presets with a slot overlay", "PvP", Group.FIGHT_PRESETS, null, null, () -> com.astra.Ranks.friend("Fight Presets")));
      // HUD
      m.add(new Module("FPS", "Frames per second in a corner", "HUD", Group.EFFECTS_TOTEMS, () -> Effects.fpsDisplay, v -> Effects.fpsDisplay = v, always));
      m.add(new Module("Durability Warning", "Armour under 10% flashes", "HUD", Group.EFFECTS_TOTEMS, () -> Effects.durabilityWarning, v -> Effects.durabilityWarning = v, always));
      m.add(new Module("Nametag in F5", "Your own nametag in third person", "HUD", Group.EFFECTS_TOTEMS, () -> Effects.ownNametag, v -> Effects.ownNametag = v, always));
      m.add(new Module("Effect Combos", "Your own presets: trails, renders, kill and mace effects together", "Effects", Group.MOD_EFFECT_COMBOS, null, null, always));
      m.add(new Module("Spotify", "The song you play, on the HUD", "HUD", Group.SPOTIFY, () -> com.astra.SpotifyOverlay.enabled, v -> {
         com.astra.SpotifyOverlay.enabled = v;
         com.astra.SpotifyOverlay.save();
      }, always));
      // Visuals
      m.add(new Module("Hand Tweaks", "Position, size and swing of your hands", "Visuals", Group.EFFECTS_HANDS, null, null, always));
      // Looks (textures): the Styles list, in this order
      m.add(new Module("Obsidian", "Obsidian looks", "Looks", Group.OBSIDIAN, null, null, always));
      m.add(new Module("Crystal", "End crystal looks, and a glow inside them in your colour", "Looks", Group.END_CRYSTALS, null, null, always));
      m.add(new Module("Anchor", "Respawn anchor looks", "Looks", Group.RESPAWN_ANCHORS, null, null, always));
      m.add(new Module("Glowstone", "Glowstone looks", "Looks", Group.GLOWSTONE, null, null, always));
      m.add(new Module("Blocks", "Deepslate, stone, cobblestone, grass, snow and rails", "Looks", Group.BLOCK_LOOKS, null, null, always));
      m.add(new Module("Totem", "Totem looks and sizes", "Looks", Group.TOTEMS, null, null, always));
      m.add(new Module("Pearls", "Ender pearl looks", "Looks", Group.ENDER_PEARLS, null, null, always));
      m.add(new Module("XP Bottle", "Bottle o' enchanting looks", "Looks", Group.XP_BOTTLES, null, null, always));
      m.add(new Module("Golden Apple", "Golden apple looks", "Looks", Group.GOLDEN_APPLES, null, null, always));
      m.add(new Module("Netherite Tools", "Sword, pickaxe, axe, shovel and spear (netherite and diamond)", "Looks", Group.NETHERITE_TOOLS, null, null, always));
      m.add(new Module("Mace", "Mace looks", "Looks", Group.MACES, null, null, always));
      m.add(new Module("Trident", "Trident looks (item and thrown)", "Looks", Group.TRIDENTS, null, null, always));
      m.add(new Module("Bow", "Bow looks, also while you pull it", "Looks", Group.BOWS, null, null, always));
      m.add(new Module("Wind Charge", "Wind charge looks", "Looks", Group.WIND_CHARGES, null, null, always));
      m.add(new Module("Cobweb", "Cobweb looks and see-through", "Looks", Group.COBWEB, null, null, always));
      m.add(new Module("Block Breaking", "The cracks when you break a block", "Looks", Group.BLOCK_BREAKING, null, null, always));
      m.add(new Module("Fire", "Fire looks and low fire", "Looks", Group.FIRE, null, null, always));
      m.add(new Module("Armor", "Armor looks (netherite and diamond)", "Looks", Group.NETHERITE_ARMOUR, null, null, always));
      m.add(new Module("Elytra", "Elytra looks", "Looks", Group.ELYTRAS, null, null, always));
      m.add(new Module("Glint", "Enchant glint colour and style", "Looks", Group.GLINT, null, null, always));
      m.add(new Module("Shield", "Shield looks and colour", "Looks", Group.SHIELDS, null, null, always));
      m.add(new Module("Inventory", "The look of your inventory and chests", "Looks", Group.INVENTORY, null, null, always));
      m.add(new Module("GUI & Buttons", "Buttons, sliders, text boxes and tabs", "Looks", Group.GUI_BUTTONS, null, null, always));
      m.add(new Module("Hotbar", "Hotbar looks", "Looks", Group.HOTBARS, null, null, always));
      m.add(new Module("Hearts", "Heart looks", "Looks", Group.HEARTS, null, null, always));
      m.add(new Module("Hunger", "Hunger bar looks", "Looks", Group.HUNGER, null, null, always));
      m.add(new Module("Crosshair", "Your own crosshair", "Looks", Group.CROSSHAIR, null, null, always));
      m.add(new Module("Font", "The lettering of the whole game", "Looks", Group.FONTS, null, null, always));
      m.add(new Module("Textures", "Ores, water & lava, arrows, potions, rockets, fishing rods and particles", "Looks", Group.TEXTURES, null, null, always));
      m.add(new Module("TNT", "TNT and TNT minecart looks", "Looks", Group.TNT, null, null, always));
      m.add(new Module("Lever", "Lever looks", "Looks", Group.LEVERS, null, null, always));
      // after the list
      m.add(new Module("Spears", "Spear looks of every material", "Looks", Group.SPEARS, null, null, always));
      m.add(new Module("Pack Skies", "Skies from your resource packs", "Looks", Group.PACK_SKY, null, null, always));
      m.add(new Module("Sound Packs", "Sounds for hits, crits, explosions, totem pops, the mace and more", "Looks", Group.SOUND_PACKS, null, null, always));
      m.add(new Module("Item Animations", "Animated item textures", "Looks", Group.ANIMATIONS, null, null, always));
      // Items you added yourself (Add Item), each with its looks from your packs
      java.util.Set<String> taken = new java.util.HashSet<>();
      m.forEach(x -> taken.add(x.name()));
      for (String id : com.astra.CustomLooks.items()) {
         m.add(new Module(com.astra.CustomLooks.moduleName(id, taken), "Your added item - looks from your resource packs", "Looks", Group.CUSTOM_LOOK, null, null, always));
      }
      m.add(new Module(ADD_ITEM, "Any other item: pick it from the list and change its look", "Looks", Group.CUSTOM_LOOK, null, null, always));
      m.add(new Module("Pixel Edit: Items", "Draw your own item textures", "Looks", Group.ITEMS, null, null, always));
      m.add(new Module("Pixel Edit: Blocks", "Draw your own block textures", "Looks", Group.BLOCKS, null, null, always));
      // Player
      m.add(new Module("Sounds", "Louder or quieter, any sound", "Player", Group.SOUNDS, null, null, always));
      m.add(new Module("Photo", "Photo cape and photo sky", "Player", Group.PHOTO, null, null, always));
      m.add(new Module("Debug Keys", "F3 combos on one key", "Player", Group.DEBUG, null, null, always));
      m.add(new Module("Astra+", "Redeem your Astra+ key (get it on our Discord): cosmetics, emotes and the theme", "Player", Group.VIP, null, null, always));
      // Media (own tab; media role unless the admin panel says otherwise)
      // Any other module can get a rank in the admin panel too.
      return m.stream().map(x -> new Module(x.name(), x.desc(), x.cat(), x.group(), x.on(), x.set(),
         x.group() == Group.MOD_FPS_SPOOF ? x.shown() : () -> com.astra.Ranks.allowed(x.name(), x.shown()))).toList();
   }

   /** Gametest: types into the search box of the Modules / Looks page. */
   static void setQueryForTest(String q) {
      query = q;
      scroll = 0;
   }

   /** The sidebar; an add-on's entry (com.astra.api.Addons) only when one is installed and yours. */
   private static List<Nav> navs() {
      com.astra.api.Addons.MenuEntry addon = com.astra.api.Addons.menuEntry();
      if (addon != null) {
         Nav.ADDON.label = addon.label();
      }

      return java.util.Arrays.stream(Nav.values())
         .filter(n -> n != Nav.ADDON || addon != null)
         .toList();
   }

   /** Tabs with their own module cards (not in Modules). */
   private static boolean ownTab(String cat) {
      return cat.equals("Looks") || cat.equals("Effects");
   }

   /** Sidebar row spacing: 26 px, closer together when the window is short. */
   private int navStep(int count) {
      return Math.max(13, Math.min(28, (this.fy1 - 42 - (this.fy0 + NAV_Y)) / Math.max(1, count)));
   }

   private static String navCat() {
      return switch (nav) {
         case LOOKS -> "Looks";
         case EFFECTS -> "Effects";
         default -> null;
      };
   }

   private static List<Module> shownModules() {
      String q = query.trim().toLowerCase(Locale.ROOT);
      String own = navCat();
      if (!q.isEmpty()) {
         // Typing searches everything: every tab, modules and looks, and the settings inside each module.
         String[] words = q.split("\\s+");
         return modules().stream().filter(m -> m.shown().getAsBoolean()).filter(m -> {
            String hay = haystack(m);
            for (String w : words) {
               if (!hay.contains(w)) {
                  return false;
               }
            }

            return true;
         }).sorted(java.util.Comparator.comparingInt(m -> m.name().toLowerCase(Locale.ROOT).contains(q) ? 0 : 1)).toList();
      }

      return modules().stream()
         .filter(m -> m.shown().getAsBoolean())
         .filter(m -> own != null ? m.cat().equals(own) : !ownTab(m.cat()))
         .filter(m -> own != null || inCat(m, cat))
         .sorted(java.util.Comparator.comparingInt(m -> own == null && cat.equals("All") ? (java.util.Arrays.asList(CATS).indexOf(m.cat()) < 0 ? 99 : java.util.Arrays.asList(CATS).indexOf(m.cat())) : 0))
         // New modules are pinned on top until opened once.
         .sorted(java.util.Comparator.comparingInt(m -> NewModules.isNew(m.name()) ? 0 : 1))
         // Style Combos always first, above the new ones too.
         .sorted(java.util.Comparator.comparingInt(m -> m.group() == com.astra.Group.STYLE_COMBOS ? 0 : 1))
         .toList();
   }

   private static final java.util.Map<String, String> HAYSTACKS = new java.util.HashMap<>();

   /** Name, description, tab and the setting names of a module, lower case (what the search looks through). */
   private static String haystack(Module m) {
      return HAYSTACKS.computeIfAbsent(m.name(), k -> {
         StringBuilder b = new StringBuilder(m.name()).append(' ').append(m.desc()).append(' ').append(m.cat());
         if (m.group() != null) {
            b.append(' ').append(m.group().displayName);
            try {
               if (m.group().isEffects() || m.group().isPanel()) {
                  for (String label : EffectsPanel.rowLabels(Minecraft.getInstance().font, m.group())) {
                     b.append(' ').append(label);
                  }
               }

               for (boolean diamond : new boolean[]{false, true}) {
                  for (com.astra.Category c : m.group().categories(diamond)) {
                     b.append(' ').append(c.displayName);
                  }
               }
            } catch (RuntimeException ignored) {
               // A page that can't list its settings yet is still found by name.
            }
         }

         return b.toString().toLowerCase(Locale.ROOT);
      });
   }

   /** The editor pages (drawn by AstraScreen) instead of a shell page. */
   boolean groupPage() {
      return detail || nav == Nav.SOCIAL || nav == Nav.PROFILES;
   }

   /** Module cards (Modules or Looks page). */
   private static boolean grid() {
      return nav == Nav.MODULES || nav == Nav.LOOKS || nav == Nav.EFFECTS;
   }

   /**
    * Left edge of the settings drawer: a module's settings open on the right while its cards stay
    * visible on the left. -1 when there is no drawer (other pages, or the window is too narrow).
    */
   static int drawerX(int fx0, int fx1) {
      if (Lab.on()) {
         // The new menus open a module's settings as a full page (with a way back), like the Menu Lab.
         return -1;
      }

      if (!detail || nav != Nav.MODULES && nav != Nav.LOOKS && nav != Nav.EFFECTS) {
         return -1;
      }

      int left = fx0 + side() + 10;
      int full = fx1 - 10 - left;
      // Looks and Modules: a slim list on the left, the picked one's settings get the rest.
      if (nav == Nav.LOOKS || nav == Nav.EFFECTS || nav == Nav.MODULES) {
         int lw = nav == Nav.MODULES ? Math.max(100, Math.min(Math.min(190, full * 42 / 100), full - 160)) : Math.max(100, Math.min(Math.min(LOOKS_LIST, full * 42 / 100), full - 160));
         return full - lw >= 160 ? left + lw + 8 : -1;
      }

      int dw = Math.max(340, full * 3 / 5);
      return full - dw >= 170 ? fx1 - 4 - dw : -1;
   }

   private int drawerX() {
      return drawerX(this.fx0, this.fx1);
   }

   /** Right edge of the module cards. */
   private int gridRight() {
      int d = this.drawerX();
      return d > 0 ? d - 12 : this.fx1 - 10;
   }

   private boolean showsGrid() {
      return grid() && (!detail || this.drawerX() > 0);
   }

   // --- layout ------------------------------------------------------------------------------------

   void init(int x0, int y0, int x1, int y1) {
      this.fx0 = x0;
      this.fy0 = y0;
      this.fx1 = x1;
      this.fy1 = y1;
      this.hits.clear();
      this.search = null;
      com.astra.Rewards.refresh(false);
      com.astra.Advent.refresh();
      Font font = Minecraft.getInstance().font;
      // Sidebar (or the tabs along the top).
      int ny = this.fy0 + NAV_Y;
      List<Nav> navs = navs();
      int step = this.navStep(navs.size());
      int tx0 = this.fx0 + this.tabsLeft(font);
      for (float[] r : TOUR_NAV) {
         r[2] = 0.0F;
      }

      TOUR_SEARCH[2] = 0.0F;
      TOUR_CARDS[2] = 0.0F;
      for (Nav n : Lab.on() ? List.<Nav>of() : navs) {
         Nav target = n;
         Hit h;
         if (topLayout()) {
            int w = font.width(n.label) + this.tabPad(font);
            this.hits.add(h = new Hit(tx0, this.fy0 - TABS, w, TABS - 4, () -> this.go(target)));
            tx0 += w + this.tabGap(font);
         } else {
            this.hits.add(h = new Hit(this.fx0 + 8, ny, side() - 16, Math.min(NAV_H, step - 2), () -> this.go(target)));
         }

         tourSet(TOUR_NAV[n.ordinal()], h.x(), h.y(), h.w(), h.h());

         ny += step;
      }

      // Close (the new menus have it in the top bar).
      if (!Lab.on()) {
         this.hits.add(new Hit(this.fx1 - TOP, this.fy0, TOP, TOP, this.screen::onClose));
      }
      int tx = this.fx0 + side() + 10;
      if (this.groupPage() && detail && this.drawerX() < 0) {
         this.hits.add(new Hit(tx, this.fy0 + 10, font.width(nav.label) + 6, 18, () -> {
            detail = false;
            this.screen.reinit();
         }));
      } else if (grid()) {
         // Modules with a module open on the right: a shorter search, so the pills still fit on top.
         boolean slimDrawer = nav == Nav.MODULES && detail && this.drawerX() > 0;
         int sw = Math.min(slimDrawer ? 130 : 200, (this.fx1 - TOP - tx) / 2 - 10);
         this.search = new EditBox(font, tx + 26, this.fy0 + 15, sw - 34, 12, Component.literal("Search"));
         this.search.setBordered(false);
         this.search.setMaxLength(40);
         this.search.setValue(query);
         this.search.setHint(Component.literal("Search everything…").withStyle(ChatFormatting.DARK_GRAY));
         this.search.setResponder(t -> {
            query = t;
            scroll = 0;
            labScroll = labScrollTarget = 0.0F;
            this.updateScroll();
         });
         this.screen.addPanelWidget(this.search);
         if (Lab.on()) {
            // The new menus draw the field themselves; the box only takes the typing (out of sight).
            this.search.setX(-4000);
            this.initPage();
            return;
         }

         if (nav != Nav.MODULES) {
            this.pillRow = false;
            this.initPage();
            return;
         }

         // Category pills, right-aligned before the close button (own row if there is no room).
         this.compactPills = slimDrawer;
         this.pillRow = this.pillsWidth(font) > this.fx1 - TOP - 8 - (tx + sw + 12);
         this.compactPills = slimDrawer || this.pillRow && this.pillsWidth(font) > this.fx1 - 10 - tx;
         for (int[] r : this.pillRects(font)) {
            String c = CATS[r[3]];
            this.hits.add(new Hit(r[0], r[1], r[2], 18, () -> {
               cat = c;
               scroll = 0;
            }));
         }
      } else if (nav == Nav.WARDROBE && !detail) {
         int tw = font.width("◆ " + com.astra.Shop.tokens() + " Tokens");
         int dw = font.width(dailyLabel()) + 14;
         this.hits.add(new Hit(this.fx1 - TOP - 10 - tw - 10 - dw, this.fy0 + 10, dw, 18, MenuShell::claimDaily));
      } else if (nav == Nav.SOCIAL) {
         int px = tx;
         for (Group g : new Group[]{Group.FRIENDS, Group.GROUPS, Group.ACCOUNT}) {
            int w = font.width(g == Group.FRIENDS ? "Friends" : g == Group.GROUPS ? "Groups" : "Accounts") + 16;
            this.hits.add(new Hit(px, this.fy0 + 10, w, 18, () -> this.screen.openGroup(g)));
            px += w + 6;
         }
      }

      if (!this.groupPage()) {
         this.initPage();
      } else if (this.drawerX() > 0) {
         this.initModules();
      }
   }

   private static String dailyLabel() {
      return com.astra.Rewards.canClaim() ? "✦ Daily +250" : "Streak " + com.astra.Rewards.streak();
   }

   /** Pills without the counts when even their own row is too narrow. */
   private boolean compactPills;

   /** The little heart on a module card: click it to add the module to Favorites (or take it out). */
   private void heart(GuiGraphics ctx, Module m, int hx, int hy, int mx, int my, int accent) {
      boolean fav = com.astra.ModuleFavorites.has(m.name());
      boolean over = mx >= hx - 2 && mx < hx + 9 && my >= hy - 2 && my < hy + 9;
      int c = fav ? 0xFF000000 | accent : over ? 0xC0FFFFFF : 0x40FFFFFF;
      // 7 x 6 pixel heart: filled when it is a favorite, an outline otherwise
      int[][] fill = {{1, 3}, {4, 6}, {0, 7}, {0, 7}, {1, 6}, {2, 5}, {3, 4}};
      int[] fillRow = {0, 0, 1, 2, 3, 4, 5};
      int[][] edge = {{1, 2, 4, 5}, {0, 3, 6}, {0, 6}, {1, 5}, {2, 4}, {3}};
      if (fav) {
         for (int k = 0; k < fill.length; k++) {
            ctx.fill(hx + fill[k][0], hy + fillRow[k], hx + fill[k][1], hy + fillRow[k] + 1, c);
         }
      } else {
         for (int r = 0; r < edge.length; r++) {
            for (int px : edge[r]) {
               ctx.fill(hx + px, hy + r, hx + px + 1, hy + r + 1, c);
            }
         }
      }

      // Per frame (cleared in renderModules): these used to pile up in the init hits, so after scrolling a click on a
      // card could still hit a heart drawn there earlier and favorite the wrong module.
      this.heartHits.add(new Hit(hx - 2, hy - 2, 11, 11, () -> com.astra.ModuleFavorites.toggle(m.name())));
   }

   /** The hearts drawn in the last frame of the module list. */
   private final List<Hit> heartHits = new ArrayList<>();

   private String pillLabel(String c) {
      if (this.compactPills) {
         return c;
      }

      long n = modules().stream().filter(m -> m.shown().getAsBoolean() && !ownTab(m.cat()) && inCat(m, c)).count();
      return c + "  " + n;
   }

   /** Leaving the page (another tab, Escape): the search box empties. */
   static void clearSearch() {
      query = "";
   }

   public static String navName() {
      return nav.name();
   }

   private static void tourSet(float[] r, float x, float y, float w, float h) {
      r[0] = x;
      r[1] = y;
      r[2] = w;
      r[3] = h;
   }

   /**
    * Quick tour: the box a step points at, in GUI units (x, y, w, h) written into out (no allocation).
    * 0 = the page bar (top bar or sidebar), 1 = the page itself, 2 = the search box, 3 = the cards.
    */
   void tourBox(int what, float[] out) {
      boolean lab = Lab.on();
      if (what == 2 && lab && TOUR_SEARCH[2] > 0.0F) {
         tourSet(out, TOUR_SEARCH[0], TOUR_SEARCH[1], TOUR_SEARCH[2], TOUR_SEARCH[3]);
      } else if (what == 2 && !lab && this.search != null) {
         tourSet(out, this.contentX0(), this.fy0 + 7, this.search.getWidth() + 34, 24);
      } else if (what == 3 && lab && TOUR_CARDS[2] > 0.0F) {
         tourSet(out, TOUR_CARDS[0], TOUR_CARDS[1], TOUR_CARDS[2], TOUR_CARDS[3]);
      } else if (what == 3 && !lab && grid()) {
         int y = this.contentY0();
         tourSet(out, this.contentX0() - 4, y - 4, this.gridRight() - this.contentX0() + 8, this.fy1 - 6 - y);
      } else if (what == 0) {
         if (lab) {
            tourSet(out, this.fx0 + LAB_P, this.fy0 - LAB_NAV + LAB_P, this.fx1 - this.fx0 - 2.0F * LAB_P, LAB_NAV - LAB_P - 4.0F);
         } else if (topLayout()) {
            tourSet(out, this.fx0, this.fy0 - TABS, this.fx1 - this.fx0, TABS - 4);
         } else {
            tourSet(out, this.fx0, this.fy0, side(), this.fy1 - this.fy0);
         }
      } else if (lab) {
         tourSet(out, this.fx0 + LAB_P, this.fy0, this.fx1 - this.fx0 - 2.0F * LAB_P, this.fy1 - this.fy0 - LAB_P);
      } else {
         tourSet(out, this.fx0 + side(), this.fy0, this.fx1 - this.fx0 - side(), this.fy1 - this.fy0);
      }
   }

   /** For the game test: switch tabs exactly like clicking one. */
   void goForTest(Nav n) {
      this.go(n);
   }

   private void go(Nav n) {
      if (n == Nav.ADDON) {
         // an add-on's own screen
         com.astra.api.Addons.MenuEntry e = com.astra.api.Addons.menuEntry();
         if (e != null) {
            e.open().run();
         }

         return;
      }

      // Another tab: the search starts empty again.
      if (n != nav) {
         query = "";
      }

      if (n != nav) {
         switchAt = System.nanoTime();
      }

      nav = n;
      detail = false;
      scroll = 0;
      switch (n) {
         case SOCIAL -> this.screen.openGroup(this.screen.currentGroup() == Group.ACCOUNT ? Group.ACCOUNT : Group.FRIENDS);
         case PROFILES -> this.screen.openGroup(Group.CONFIGS);
         case LOOKS, EFFECTS, MODULES -> {
            if (Lab.on() && n != Nav.LOOKS) {
               // The new menus: the full grid; a card opens its module's page (Looks opens its last page with tabs on top).
               labScroll = labScrollTarget = 0.0F;
               labSortOpen = false;
               break;
            }

            // Looks / Modules: the list stays on the left and the last one picked is open on the right.
            GRID_GLIDE.jump(0);
            String last = n == Nav.LOOKS ? lastLook : n == Nav.EFFECTS ? lastEffect : lastModule;
            List<Module> looks = n == Nav.LOOKS
               ? modules().stream().filter(m -> m.cat().equals("Looks") && m.shown().getAsBoolean()).toList()
               : n == Nav.EFFECTS
                  ? modules().stream().filter(m -> m.cat().equals("Effects") && m.shown().getAsBoolean()).toList()
                  : shownModules();
            // Without Astra+ only pages you may open are picked; if none, the list stays with its ASTRA+ tags.
            List<Module> open = looks.stream().filter(m -> com.astra.Plus.allowed(m.group(), m.name())).toList();
            Module pick = open.stream().filter(m -> m.name().equals(last)).findFirst().orElse(open.isEmpty() ? null : open.get(0));
            if (pick == null && !looks.isEmpty()) {
               com.astra.Plus.nudge();
               return;
            }
            if (pick != null) {
               openedModule = pick.name();
               prepare(pick);
               this.screen.openGroup(pick.group());
               return;
            }
         }
         default -> {
         }
      }

      detail = false;
   }

   /** Called by AstraScreen.openGroup: a module's page (from a card, the search or a jump). */
   static void opened(Group g) {
      if (g == Group.FRIENDS || g == Group.ACCOUNT) {
         nav = Nav.SOCIAL;
         detail = false;
      } else if (g == Group.CONFIGS) {
         nav = Nav.PROFILES;
         detail = false;
      } else {
         boolean looks = modules().stream().anyMatch(m -> m.group() == g && m.cat().equals("Looks"));
         String mine = modules().stream().filter(m -> m.group() == g && m.name().equals(openedModule)).map(Module::cat).findFirst()
            .orElseGet(() -> modules().stream().filter(m -> m.group() == g).map(Module::cat).findFirst().orElse(""));
         boolean effects = mine.equals("Effects");
         if (g.cosmeticKind() != null || g == Group.EMOTES || g == Group.SKIN || g == Group.CREATOR_CODE) {
            nav = Nav.WARDROBE;
         } else if (effects) {
            nav = Nav.EFFECTS;
         } else if (looks) {
            nav = Nav.LOOKS;
         } else if (nav != Nav.WARDROBE) {
            nav = Nav.MODULES;
         }

         detail = true;
         String mod = openedModule;
         if (mod == null || modules().stream().noneMatch(m -> m.name().equals(mod) && m.group() == g)) {
            openedModule = null;
         }

         detailName = openedModule != null ? openedModule : modules().stream().filter(m -> m.group() == g).map(Module::name).findFirst().orElse(g.displayName);
      }
   }

   // --- pages ---------------------------------------------------------------------------------

   private int contentX0() {
      return this.fx0 + side() + 10;
   }

   /** Category pills in their own row under the top bar when they do not fit next to the search. */
   private boolean pillRow;

   private int contentY0() {
      return this.fy0 + TOP + 10 + (nav == Nav.MODULES && this.pillRow && this.search != null ? 2 + 22 * this.pillRows : 0);
   }

   /** Rows the pills take under the top bar (0 = they sit in the top bar). */
   private int pillRows = 1;

   /**
    * Where each category pill goes: {x, y, w, index}. In the top bar right-aligned; without room in
    * their own row; next to an open module (slim list) they wrap above the list, never over the settings.
    */
   private List<int[]> pillRects(Font font) {
      List<int[]> out = new ArrayList<>();
      int tx = this.contentX0();
      boolean wrap = this.pillRow && nav == Nav.MODULES && detail && this.drawerX() > 0;
      if (wrap) {
         int x = tx;
         int y = this.pillY();
         int right = this.gridRight() + 8;
         int rows = 1;
         for (int i = 0; i < CATS.length; i++) {
            int w = font.width(this.pillLabel(CATS[i])) + 14;
            if (x + w > right && x > tx) {
               x = tx;
               y += 22;
               rows++;
            }

            out.add(new int[]{x, y, w, i});
            x += w + 4;
         }

         this.pillRows = rows;
         return out;
      }

      this.pillRows = 1;
      int px = this.pillRow ? tx + this.pillsWidth(font) : this.fx1 - TOP - 8;
      for (int i = CATS.length - 1; i >= 0; i--) {
         int w = font.width(this.pillLabel(CATS[i])) + 14;
         px -= w;
         out.add(new int[]{px, this.pillY(), w, i});
         px -= 4;
      }

      return out;
   }

   private int pillY() {
      return this.pillRow ? this.fy0 + TOP + 8 : this.fy0 + 10;
   }

   private int pillsWidth(Font font) {
      int w = 0;
      for (String c : CATS) {
         w += font.width(this.pillLabel(c)) + 14 + 4;
      }

      return w;
   }

   private void initPage() {
      if (grid()) {
         this.initModules();
      } else if (nav == Nav.SETTINGS || nav == Nav.DESIGN) {
         this.initSettings();
      } else if (nav == Nav.WARDROBE) {
         this.initWardrobe();
      }
   }

   private int cols() {
      return !slimList() && this.gridRight() - this.contentX0() >= (list() ? 300 : 420) ? 2 : 1;
   }

   /** Slim rows: the List layout, and always on Looks (one under the other). */
   private static boolean list() {
      return MenuTheme.layout == 1 || slimList();
   }

   /** Looks and Modules: one slim list on the left, the picked entry open on the right (stays picked). */
   private static boolean slimList() {
      return nav == Nav.LOOKS || nav == Nav.EFFECTS || nav == Nav.MODULES;
   }

   /** Widest the Looks list on the left gets (narrower in small windows). */
   private static final int LOOKS_LIST = 150;
   /** The look picked last, shown again when Looks opens. */
   private static String lastLook;
   private static String lastEffect;
   /** The module picked last, open again when Modules opens. */
   private static String lastModule;
   /** Smooth scrolling of the card list: drawn position glides after {@link #scroll}. */
   private static final Glide GRID_GLIDE = new Glide();
   private int shownScroll;
   /** When a card was clicked (a short light flash, ~120 ms). */
   private static final java.util.Map<String, Long> PRESSED = new java.util.HashMap<>();

   /** 1 right after a click on this card, fading to 0 in about 120 ms. */
   static float pressGlow(String key) {
      Long at = PRESSED.get(key);
      if (at == null) {
         return 0.0F;
      }

      float t = (System.nanoTime() - at) / 120_000_000.0F;
      if (t >= 1.0F) {
         PRESSED.remove(key);
         return 0.0F;
      }

      return 1.0F - t * t;
   }

   /** Height of one module card (the List layout has slim rows). */
   private static int cardH() {
      return list() ? 30 : 56;
   }

   private static int gap() {
      return list() ? 8 : 12;
   }

   private void initModules() {
      this.updateScroll();
   }

   private void updateScroll() {
      int cols = this.cols();
      int rows = (shownModules().size() + cols - 1) / cols;
      int viewH = this.fy1 - 10 - this.contentY0();
      this.moduleYs(shownModules(), cols);
      this.maxScroll = Math.max(0, this.modTotal - viewH);
      scroll = Math.max(0, Math.min(scroll, this.maxScroll));
   }

   /** Cards are hit-tested from the current list, so typing in the search needs no rebuild. */
   private boolean clickModule(double mx, double my) {
      if (my < this.contentY0() || my >= this.fy1 - 10) {
         return false;
      }

      List<Module> list = shownModules();
      int cols = this.cols();
      int w = (this.gridRight() - this.contentX0() - (cols - 1) * gap()) / cols;
      int[] ys = this.moduleYs(list, cols);
      boolean hd = cols == 1 && headers();
      for (int i = 0; i < list.size(); i++) {
         int x = this.contentX0() + (hd ? 0 : i % cols * (w + gap()));
         int y = this.contentY0() + ys[i] - this.shownScroll;
         if (mx >= x && mx < x + w && my >= y && my < y + cardH()) {
            Module m = list.get(i);
            if (!com.astra.Plus.allowed(m.group(), m.name())) {
               com.astra.Plus.nudge();
               this.screen.openGroup(Group.VIP);
            } else if (m.toggles() && mx >= x + w - 48) {
               m.set().accept(!m.on().getAsBoolean());
               save();
            } else if (detail && m.name().equals(openedModule) && !slimList()) {
               // The open module's card again: stay in the split view (it used to jump back to the plain page).
               PRESSED.put(m.name(), System.nanoTime());
            } else {
               openedModule = m.name();
               NewModules.markSeen(m.name());
               if (nav == Nav.LOOKS) {
                  lastLook = m.name();
               } else if (nav == Nav.EFFECTS) {
                  lastEffect = m.name();
               } else if (nav == Nav.MODULES) {
                  lastModule = m.name();
               }

               PRESSED.put(m.name(), System.nanoTime());
               prepare(m);
               this.screen.rebuild();
               this.screen.openGroup(m.group());
            }

            return true;
         }
      }

      return false;
   }

   private record Setting(String title, String desc, BooleanSupplier on, Consumer<Boolean> set, String button, Runnable press) {
   }

   private static List<Setting> general() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Taskbar icon", "On: the Astra logo in the taskbar and window. Off: Minecraft's grass block", () -> Effects.windowLogo, v -> {
         Effects.windowLogo = v;
         Effects.save();
         com.astra.WindowIcon.apply();
      }, null, null));
      // Owners and admins only: Astra's logos and names over the game and menus (inventory corner, title, pause bar).
      if (com.astra.Watermarks.allowed()) {
         s.add(new Setting("Watermarks", "Staff only. Off: no Astra logo or name in inventories, on the title screen, in the menu background and on the pause screen",
            com.astra.Watermarks::enabled, com.astra.Watermarks::setEnabled, null, null));
      }
      s.add(new Setting("Auto-update", "New Astra versions download by themselves", com.astra.AutoUpdate::enabled, com.astra.AutoUpdate::setEnabled, null, null));
      s.add(new Setting("Player count", "Anonymously count how many play Astra", com.astra.Stats::enabled, com.astra.Stats::setEnabled, null, null));
      s.add(new Setting("Daily reward", com.astra.Rewards.loaded() ? "250 tokens a day · streak " + com.astra.Rewards.streak() + " (bonus every 7th day)" : "250 tokens every day",
         null, null, com.astra.Rewards.canClaim() ? "Claim" : "Claimed", MenuShell::claimDaily));
      s.add(new Setting("Key lookup", "Press a key and see every control bound to it, from every mod", null, null, "Open",
         () -> Minecraft.getInstance().setScreen(new KeyLookupScreen(Minecraft.getInstance().screen))));
      s.add(new Setting("Advent calendar", com.astra.Advent.openable() > 0 ? "A door is waiting for you! Tokens, Astra+, emotes and cosmetics" : "24 doors: tokens, Astra+, emotes and cosmetics",
         null, null, com.astra.Advent.openable() > 0 ? "Open (" + com.astra.Advent.openable() + ")" : "Open",
         () -> Minecraft.getInstance().setScreen(new AdventScreen(Minecraft.getInstance().screen))));
      s.add(new Setting("Discord RPC", "Show your session on Discord", com.astra.DiscordRpc::enabled, com.astra.DiscordRpc::setEnabled, null, null));
      s.add(new Setting("Share my song", "Others see your Spotify song under your name", com.astra.Extras::shareSong, com.astra.Extras::setShareSong, null, null));
      s.add(new Setting("Others' songs", "Show the songs of other players", com.astra.Extras::showSongs, com.astra.Extras::setShowSongs, null, null));
      return s;
   }

   /** Design › Menu: how the Astra menu itself looks and is laid out. */
   private static List<Setting> menuDesign() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Menu", "Glass, Graphite or Classic (the menu before)", null, null, MenuTheme.MENU_LOOKS[MenuTheme.menuLook], () -> {
         MenuTheme.menuLook = (MenuTheme.menuLook + 1) % MenuTheme.MENU_LOOKS.length;
         MenuTheme.save();
         Lab.forget("lab:");
         if (Minecraft.getInstance().screen instanceof AstraScreen m) {
            m.reinit();
         }
      }));
      if (MenuTheme.lab()) {
         menuRanks(s);
         return s;
      }

      s.add(new Setting("Pages", "In a sidebar on the left, or as tabs along the top", null, null, MenuTheme.NAV_LAYOUTS[MenuTheme.navLayout], () -> {
         MenuTheme.navLayout = (MenuTheme.navLayout + 1) % MenuTheme.NAV_LAYOUTS.length;
         MenuTheme.save();
         // The frame moves (the tabs need room above it): lay the whole screen out again.
         if (Minecraft.getInstance().screen instanceof AstraScreen m) {
            m.reinit();
         }
      }));
      s.add(new Setting("Module layout", "Cards, or a compact List with more modules on screen at once", null, null, MenuTheme.LAYOUTS[MenuTheme.layout], () -> {
         MenuTheme.layout = (MenuTheme.layout + 1) % MenuTheme.LAYOUTS.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Menu style", "Dark, OLED, Glass, Slate, Contrast, Mint Glass, Studio or Frost", null, null, MenuTheme.SHELL_STYLES[MenuTheme.shellStyle], () -> {
         MenuTheme.shellStyle = (MenuTheme.shellStyle + 1) % MenuTheme.SHELL_STYLES.length;
         MenuTheme.save();
      }));
      menuRanks(s);
      return s;
   }

   private static void menuRanks(List<Setting> s) {
      com.astra.PlayerRanks.Rank rank = com.astra.PlayerRanks.mine();
      s.add(new Setting("Rank colours", rank == null ? "Your highest Astra rank colours the menu (you have no rank yet)"
            : "Your rank " + rank.label + " colours the whole menu", () -> com.astra.Effects.rankTheme, v -> {
         com.astra.Effects.rankTheme = v;
         com.astra.Effects.save();
      }, null, null));
   }

   /** Design › Pause menu. */
   private static List<Setting> pauseDesign() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Background", "What's behind the pause menu", null, null, MenuTheme.PAUSE_STYLES[MenuTheme.pauseStyle], () -> {
         MenuTheme.pauseStyle = (MenuTheme.pauseStyle + 1) % MenuTheme.PAUSE_STYLES.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Edit layout", "Move the escape menu's buttons and add your own (in a world)", null, null, "Edit",
         () -> PauseEditor.startEditing(Minecraft.getInstance())));
      s.add(new Setting("Disconnect on top", "Disconnect where Mod Menu's \"Mods\" button is, \"Mods\" at the bottom", () -> Effects.pauseDisconnectUp, v -> {
         Effects.pauseDisconnectUp = v;
         save();
      }, null, null));
      s.add(new Setting("Leave Confirm", "Disconnect needs a second click within 3 seconds", () -> Effects.leaveConfirm, v -> {
         Effects.leaveConfirm = v;
         save();
      }, null, null));
      return s;
   }

   /** Design › HUD & screens. */
   private static List<Setting> hudDesign() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("HUD Editor", "Drag keystrokes, FPS, ping and the totem counter anywhere", null, null, "Open",
         () -> Minecraft.getInstance().setScreen(new HudEditorScreen(Minecraft.getInstance().screen))));
      s.add(new Setting("Crosshair", "Your own crosshair", null, null, "Open", () -> {
         if (Minecraft.getInstance().screen instanceof AstraScreen m) {
            m.openGroup(com.astra.Group.CROSSHAIR);
         }
      }));
      s.add(new Setting("Inventory looks", "Hotbar, hearts, hunger and GUI looks", null, null, "Open", () -> {
         if (Minecraft.getInstance().screen instanceof AstraScreen m) {
            m.openGroup(com.astra.Group.INVENTORY);
         }
      }));
      return s;
   }

   private static List<Setting> appearance() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Accent colour", "Your own accent instead of the theme's", null, null, MenuTheme.accentName(), () -> {
         MenuTheme.customAccent = MenuTheme.ACCENTS[(MenuTheme.accentIndex() + 1) % MenuTheme.ACCENTS.length];
         MenuTheme.save();
      }));
      s.add(new Setting("Custom colour", "Pick any colour (presets, hex or RGB) with a live preview", null, null, "Open",
         () -> Minecraft.getInstance().setScreen(new ColourSetupScreen(Minecraft.getInstance().screen, false))));
      s.add(new Setting("Button colour", "The colour of every Astra button", null, null, MenuTheme.BTN_COLOR_NAMES[MenuTheme.btnColor], () -> {
         MenuTheme.btnColor = (MenuTheme.btnColor + 1) % MenuTheme.BTN_COLORS.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Button opacity", "How see-through the buttons are", null, null, MenuTheme.BTN_OPACITY_NAMES[MenuTheme.btnOpacity], () -> {
         MenuTheme.btnOpacity = (MenuTheme.btnOpacity + 1) % MenuTheme.BTN_OPACITY.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Glass", "A glassy sheen on every card, with a shine sweeping over the one under the mouse", null, null, MenuTheme.GLASS_NAMES[MenuTheme.glass], () -> {
         MenuTheme.glass = MenuTheme.glass % (MenuTheme.GLASS.length - 1) + 1;
         MenuTheme.save();
      }));
      s.add(new Setting("Auto match", "Pick a crystal style and the anchor and fire in the same colour are picked too (one click = whole set)", null, null, MenuTheme.autoMatch ? "On" : "Off", () -> {
         MenuTheme.autoMatch = !MenuTheme.autoMatch;
         MenuTheme.save();
      }));
      s.add(new Setting("FPS check", "A dot on every style card: green = light, yellow = medium, red = heavy for your FPS", null, null, MenuTheme.fpsCheck ? "On" : "Off", () -> {
         MenuTheme.fpsCheck = !MenuTheme.fpsCheck;
         MenuTheme.save();
      }));
      s.add(new Setting("Button corners", "Square to pill-shaped (smooth, anti-aliased)", null, null, MenuTheme.BTN_ROUND_NAMES[MenuTheme.btnRound], () -> {
         MenuTheme.btnRound = (MenuTheme.btnRound + 1) % MenuTheme.BTN_ROUND_NAMES.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Button border", "The thin line around the buttons", null, null, MenuTheme.BTN_BORDER_NAMES[MenuTheme.btnBorder], () -> {
         MenuTheme.btnBorder = MenuTheme.btnBorder % (MenuTheme.BTN_BORDER.length - 1) + 1;
         MenuTheme.save();
      }));
      s.add(new Setting("Button hover grow", "Buttons get a little bigger while the mouse is over them", null, null, MenuTheme.BTN_GROW_NAMES[MenuTheme.btnGrow], () -> {
         MenuTheme.btnGrow = MenuTheme.btnGrow % (MenuTheme.BTN_GROW.length - 1) + 1;
         MenuTheme.save();
      }));
      s.add(new Setting("Button smoothness", "How fast the hover fades in and out", null, null, MenuTheme.BTN_ANIM_NAMES[MenuTheme.btnAnim], () -> {
         MenuTheme.btnAnim = (MenuTheme.btnAnim + 1) % MenuTheme.BTN_ANIM.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Wardrobe on title screen", "You in your skin with a Wardrobe button next to the buttons", () -> Effects.titleWardrobe, v -> {
         Effects.titleWardrobe = v;
         save();
      }, null, null));
      s.add(new Setting("Menu decoration", "What falls in the menus: nothing, relaxed rain, blossoms, leaves, hearts, stars or confetti", null, null,
         com.astra.MenuDeco.NAMES[Effects.menuDeco], () -> {
         Effects.menuDeco = (Effects.menuDeco + 1) % com.astra.MenuDeco.NAMES.length;
         save();
      }));
      s.add(new Setting("Wardrobe in escape menu", "You in your skin with a Wardrobe button in the escape menu", () -> Effects.pauseWardrobe, v -> {
         Effects.pauseWardrobe = v;
         save();
      }, null, null));
      s.add(new Setting("Title background", "Northern lights over snow: rotate, one scene, or the old stars", null, null,
         com.astra.AuroraScene.NAMES[MenuTheme.titleScene], () -> {
         MenuTheme.titleScene = (MenuTheme.titleScene + 1) % com.astra.AuroraScene.NAMES.length;
         MenuTheme.save();
      }));
      s.add(new Setting("Play the launch animation", "See it now (click or press a key to close it)", null, null, "Play",
         () -> Minecraft.getInstance().setScreen(new LaunchPreviewScreen(Minecraft.getInstance().screen, -1.0))));
      return s;
   }

   private static List<Setting> features() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Screenshot preview", "A small preview in the corner after F2", () -> Effects.screenshotPreview, v -> {
         Effects.screenshotPreview = v;
         save();
      }, null, null));
      s.add(new Setting("Copy screenshots", "Every new screenshot goes to the clipboard too", () -> Effects.screenshotCopy, v -> {
         Effects.screenshotCopy = v;
         save();
      }, null, null));
      s.add(new Setting("HUD Editor", "Drag keystrokes, FPS, ping and the totem counter anywhere", null, null, "Open",
         () -> Minecraft.getInstance().setScreen(new HudEditorScreen(Minecraft.getInstance().screen))));
      s.add(new Setting("Screenshots", "Look at, copy and delete your screenshots", null, null, "Open",
         () -> Minecraft.getInstance().setScreen(new ScreenshotsScreen(Minecraft.getInstance().screen))));
      return s;
   }

   private static List<Setting> chat() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Marks", "Lines with your name get a mark", () -> Effects.chatMarks, v -> {
         Effects.chatMarks = v;
         save();
      }, null, null));
      s.add(new Setting("Mark words", Effects.chatMarkWords.isBlank() ? "Also mark these words (none yet)" : Effects.chatMarkWords, null, null, "Edit",
         () -> TextPrompt.open("Words to mark (comma separated)", Effects.chatMarkWords, 200, t -> {
            Effects.chatMarkWords = t;
            save();
         })));
      s.add(new Setting("Mark sound", "A ding when a line is marked", () -> Effects.chatMarkSound, v -> {
         Effects.chatMarkSound = v;
         save();
      }, null, null));
      s.add(new Setting("Translate", "[T] behind chat lines translates them (uses Google Translate)", () -> Effects.chatTranslate, v -> {
         Effects.chatTranslate = v;
         save();
      }, null, null));
      s.add(new Setting("Hide chat key", "Key: " + com.astra.ChatExtras.hideKeyName() + " (change it in Controls)", null, null, null, null));
      return s;
   }

   static void claimDaily() {
      if (!com.astra.Rewards.canClaim()) {
         com.astra.Social.toast("Daily reward", "Already claimed today — come back tomorrow");
         return;
      }

      com.astra.Rewards.claim().thenAccept(msg -> Minecraft.getInstance().execute(() -> com.astra.Social.toast("Daily reward", msg)));
   }

   private static void report(String kind, String title) {
      TextPrompt.open(title, "", 500, text -> {
         if (text != null && !text.isBlank()) {
            com.astra.Rewards.report(kind, text).thenAccept(msg -> Minecraft.getInstance().execute(() -> com.astra.Social.toast(title, msg)));
         }
      });
   }

   private static List<Setting> notifications() {
      List<Setting> s = new ArrayList<>();
      s.add(new Setting("Friend notifications", "Pop-ups in the corner while you play", () -> Effects.friendNotify, v -> {
         Effects.friendNotify = v;
         save();
      }, null, null));
      s.add(new Setting("   Play a sound", "A short sound with each pop-up", () -> Effects.notifySound, v -> {
         Effects.notifySound = v;
         save();
      }, null, null));
      s.add(new Setting("   Friend requests", "New requests and accepted ones", () -> Effects.notifyRequests, v -> {
         Effects.notifyRequests = v;
         save();
      }, null, null));
      s.add(new Setting("   A friend comes online", "When a friend starts playing", () -> Effects.notifyOnline, v -> {
         Effects.notifyOnline = v;
         save();
      }, null, null));
      s.add(new Setting("Astra team message sound", "A short sound with Astra announcements and messages in chat", () -> Effects.announceSound, v -> {
         Effects.announceSound = v;
         save();
      }, null, null));
      return s;
   }

   private static boolean checkingUpdate;
   private static boolean checkedUpdate;

   private static String updateLabel() {
      String v = com.astra.AutoUpdate.newest();
      if (v != null && v.equals(com.astra.AutoUpdate.ready())) {
         return "✔ Restart";
      } else if (com.astra.AutoUpdate.downloading()) {
         return "Downloading…";
      } else if (checkingUpdate) {
         return "Checking…";
      } else {
         return v != null ? "⬇ Update" : "Search";
      }
   }

   private static String updateText() {
      String v = com.astra.AutoUpdate.newest();
      if (v != null && v.equals(com.astra.AutoUpdate.ready())) {
         return v + " is downloaded: restart the game to use it";
      } else if (v != null) {
         return "Astra " + v + " is out";
      } else if (checkedUpdate) {
         return "You have the newest version";
      } else {
         return "Search for a newer Astra";
      }
   }

   /** Searches the website for a newer Astra; when there is one, the same button downloads it. */
   private static void updateButton() {
      String v = com.astra.AutoUpdate.newest();
      if (v != null && !v.equals(com.astra.AutoUpdate.ready()) && !com.astra.AutoUpdate.downloading()) {
         com.astra.AutoUpdate.downloadNow();
      } else if (v == null && !checkingUpdate) {
         checkingUpdate = true;
         com.astra.AutoUpdate.fetchLatest(() -> {
            checkingUpdate = false;
            checkedUpdate = true;
            if (net.minecraft.client.Minecraft.getInstance().screen instanceof AstraScreen s) {
               s.rebuild();
            }
         });
      }
   }

   private static boolean checkingVip;
   /** The last "Check" answer: null = not checked yet, true = answered, false = couldn't reach it. */
   private static Boolean vipChecked;

   private static String vipText() {
      if (Boolean.FALSE.equals(vipChecked)) {
         return "Couldn't reach Astra's server — try again later";
      }

      return (Boolean.TRUE.equals(vipChecked) ? "Checked: " : "") + com.astra.Vip.summary();
   }

   /** Asks the backend again for VIP and roles (when they didn't show up by themselves). */
   private static void vipButton() {
      if (checkingVip) {
         return;
      }

      checkingVip = true;
      com.astra.Vip.refresh(ok -> {
         checkingVip = false;
         vipChecked = ok;
         if (ok) {
            // VIP styles from your packs appear or disappear with it.
            com.astra.VariantRegistry.invalidate();
         }

         if (net.minecraft.client.Minecraft.getInstance().screen instanceof AstraScreen s) {
            s.rebuild();
         }
      });
      if (net.minecraft.client.Minecraft.getInstance().screen instanceof AstraScreen s) {
         s.rebuild();
      }
   }

   /** Pinned at the very top of Settings: check for an update and check your rank. */
   private static List<Setting> pinned() {
      return List.of(
         new Setting("Check for update", updateText(), null, null, updateLabel(), MenuShell::updateButton),
         new Setting("Check for rank", vipText(), null, null, checkingVip ? "Checking…" : "Check", MenuShell::vipButton)
      );
   }

   private static List<Setting> about() {
      return List.of(
         new Setting("Astra Client " + com.astra.Announcements.installedVersion(), "Menu key: " + com.astra.AstraClient.openKeyName(), null, null, null, null),
         new Setting("Is Astra safe?", "What Astra does on your PC, and the checksum of every release to check your file", null, null, "Open",
            () -> com.astra.compat.Links.uri(com.astra.Backend.URL + "/#safe")),
         new Setting("Report a bug", "Something broken? The admins read every report", null, null, "Report", () -> report("bug", "Report a bug")),
         new Setting("Suggest something", "An idea for Astra", null, null, "Suggest", () -> report("idea", "Your suggestion")),
         new Setting("Quick start guide", "The five cards from your first start: menu, modules, looks, wardrobe and help", null, null, "Open", () -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            mc.setScreen(new GetStartedScreen(mc.screen));
         }),
         new Setting("Take the tour", "A walk through this menu, page by page", null, null, "Start", () -> QuickTour.start(net.minecraft.client.Minecraft.getInstance().screen)),
         new Setting("What's new", "The changes of every update", null, null, "Open", () -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            mc.setScreen(new ChangelogScreen(mc.screen));
         })
      );
   }

   /** A settings card: a title, its rows, and (Appearance) the theme swatches on top. */
   private record Block(String title, List<Setting> rows, boolean theme, boolean presets, boolean styles) {
      Block(String title, List<Setting> rows, boolean theme) {
         this(title, rows, theme, false, false);
      }

      Block(String title, List<Setting> rows, boolean theme, boolean presets) {
         this(title, rows, theme, presets, false);
      }

      int height() {
         return (this.styles ? stylesH : 0) + (this.presets ? presetsH : 0) + (this.theme ? themeRowH : 0) + this.rows.size() * ROW;
      }
   }

   /** Design › Styles: ready-made colour styles as small cards (swatch strip, name, one line). */
   private static int stylesH = 120;
   private static int stylePer = 2;
   private static int styleW = 110;
   private static final int STYLE_H = 50;

   private void styleGeometry() {
      int w = this.setW() - 20;
      stylePer = Math.max(1, (w + 6) / (104 + 6));
      styleW = (w - 6 * (stylePer - 1)) / stylePer;
      int rows = (MenuTheme.STYLES.size() + stylePer - 1) / stylePer;
      stylesH = 26 + rows * (STYLE_H + 6) + 4;
   }

   private static int[] styleAt(int x, int y, int i) {
      return new int[]{x + 10 + i % stylePer * (styleW + 6), y + 26 + i / stylePer * (STYLE_H + 6)};
   }

   /** Smooth hover per style card. */
   private static final float[] styleHover = new float[64];

   /** Design presets: cards per row, card size, and the block height (set in settingsLayout). */
   private static int presetsH = 120;
   private static int presetPer = 3;
   private static int presetW = 100;
   private static int presetH = 62;

   private void presetGeometry() {
      int w = this.setW() - 20;
      presetPer = Math.max(1, Math.min(MenuTheme.PRESETS.size(), (w + 8) / (104 + 8)));
      presetW = (w - 8 * (presetPer - 1)) / presetPer;
      presetH = Math.max(48, presetW * 62 / 100);
      int rows = (MenuTheme.PRESETS.size() + presetPer - 1) / presetPer;
      presetsH = 26 + rows * (presetH + 18) + 4;
   }

   /** Top left of preset card i inside a block at (x, y). */
   private static int[] presetAt(int x, int y, int i) {
      return new int[]{x + 10 + i % presetPer * (presetW + 8), y + 26 + i / presetPer * (presetH + 18)};
   }

   private record Placed(Block block, int x, int y) {
   }

   private boolean twoCols() {
      if (this.labRail()) {
         return false;
      }

      return (this.fx1 - 10 - this.contentX0() - 12) / 2 >= 230;
   }

   private int setW() {
      int full = this.fx1 - 10 - this.settingsX0();
      return this.twoCols() ? (full - 12) / 2 : full;
   }

   private static final int ROW = 46;
   /** Height of the theme swatch block: the swatches wrap into rows (there are 18 themes now). */
   private static int themeRowH = 46;

   private int swatchesPerRow() {
      return Math.max(1, (this.setW() - 20) / 17);
   }

   /** Left: general, features, chat. Right: appearance, notifications, about (one column when narrow). */
   private List<Placed> settingsLayout() {
      themeRowH = 26 + (MenuTheme.THEMES.size() + this.swatchesPerRow() - 1) / this.swatchesPerRow() * 17 + 3;
      List<Block> left;
      List<Block> right;
      if (nav == Nav.DESIGN) {
         this.presetGeometry();
         this.styleGeometry();
         left = List.of(new Block("STYLES", List.of(), false, false, true), new Block("PRESETS", List.of(), false, true), new Block("THEME", appearance(), true), new Block("MENU", menuDesign(), false));
         right = List.of(new Block("PAUSE MENU", pauseDesign(), false), new Block("HUD & SCREENS", hudDesign(), false));
      } else {
         left = List.of(new Block("PINNED", pinned(), false), new Block("GENERAL", general(), false), new Block("FEATURES", features(), false), new Block("CHAT", chat(), false));
         right = List.of(new Block("NOTIFICATIONS", notifications(), false), new Block("ABOUT", about(), false));
      }
      List<Placed> out = new ArrayList<>();
      int x0 = this.settingsX0();
      int y = this.contentY0() + 12;
      if (this.twoCols()) {
         for (Block b : left) {
            out.add(new Placed(b, x0, y));
            y += b.height() + 34;
         }

         int rx = x0 + this.setW() + 12;
         int ry = this.contentY0() + 12;
         for (Block b : right) {
            out.add(new Placed(b, rx, ry));
            ry += b.height() + 34;
         }
      } else {
         for (Block b : left) {
            out.add(new Placed(b, x0, y));
            y += b.height() + 34;
         }

         for (Block b : right) {
            out.add(new Placed(b, x0, y));
            y += b.height() + 34;
         }
      }

      return out;
   }

   private int settingsHeight() {
      int bottom = 0;
      for (Placed p : this.settingsLayout()) {
         bottom = Math.max(bottom, p.y() + p.block().height());
      }

      return bottom - this.contentY0();
   }

   private boolean visible(int y, int h) {
      return y >= this.contentY0() && y + h <= this.fy1 - 8;
   }

   private void initSettings() {
      this.maxScroll = Math.max(0, this.settingsHeight() - (this.fy1 - 10 - this.contentY0()));
      scroll = Math.max(0, Math.min(scroll, this.maxScroll));
      int w = this.setW();
      for (Placed p : this.settingsLayout()) {
         int y = p.y() - scroll;
         if (p.block().styles()) {
            for (int i = 0; i < MenuTheme.STYLES.size(); i++) {
               MenuTheme.Style st = MenuTheme.STYLES.get(i);
               int[] at = styleAt(p.x(), y, i);
               if (this.visible(at[1], STYLE_H)) {
                  this.hits.add(new Hit(at[0], at[1], styleW, STYLE_H, () -> MenuTheme.apply(st)));
               }
            }

            y += stylesH;
         }

         if (p.block().presets()) {
            for (int i = 0; i < MenuTheme.PRESETS.size(); i++) {
               MenuTheme.Preset pr = MenuTheme.PRESETS.get(i);
               int[] at = presetAt(p.x(), y, i);
               if (this.visible(at[1], presetH)) {
                  this.hits.add(new Hit(at[0], at[1], presetW, presetH + 14, () -> MenuTheme.apply(pr)));
               }
            }

            y += presetsH;
         }

         if (p.block().theme()) {
            int per = this.swatchesPerRow();
            for (int i = 0; i < MenuTheme.THEMES.size(); i++) {
               MenuTheme.Palette pal = MenuTheme.THEMES.get(i);
               int sx = p.x() + 10 + i % per * 17;
               int sy = y + 26 + i / per * 17;
               if (this.visible(sy, 13)) {
                  this.hits.add(new Hit(sx, sy, 13, 13, () -> MenuTheme.set(pal)));
               }
            }

            y += themeRowH;
         }

         for (Setting st : p.block().rows()) {
            this.settingHit(st, p.x(), y, w);
            y += ROW;
         }
      }
   }

   private void settingHit(Setting st, int x, int y, int w) {
      if (!this.visible(y, ROW)) {
         return;
      }

      if (st.on() != null) {
         this.hits.add(new Hit(x + w - 44, y + 12, 40, 22, () -> st.set().accept(!st.on().getAsBoolean())));
      } else if (st.press() != null) {
         this.hits.add(new Hit(x + w - 90, y + 13, 84, 20, () -> {
            Lab.press("set:" + st.title());
            st.press().run();
         }));
      }
   }

   private void block(GuiGraphics ctx, Font font, String title, int x, int y, int w, int h) {
      if (Lab.on()) {
         Design d = Lab.d();
         float r = d.cardRadius * 0.5F;
         Lab.begin(ctx);
         Lab.text(Lab.SEMIBOLD, 8.5F, title(title), x + 3.0F, y - 8.0F, d.muted);
         Lab.rect(x, y, w, h, r, d.card, d.cardLow);
         Lab.border(x, y, w, h, r, 1.0F, d.cardLine, d.cardLineLow);
         Lab.end();
         return;
      }

      ctx.drawString(font, Component.literal(title).withStyle(ChatFormatting.BOLD), x + 2, y - 14, SUB, false);
      rnd(ctx, x, y, w, h, CARD);
   }

   /** The pop-up with pictures for the setting under the mouse (drawn last, over everything). */
   private Runnable tip;

   private void renderSettings(GuiGraphics ctx, int mx, int my, int accent) {
      Font font = Minecraft.getInstance().font;
      int w = this.setW();
      this.tip = null;
      ctx.enableScissor(this.settingsX0() - 2, this.contentY0() - 2, this.fx1 - 4, this.fy1 - 8);
      for (Placed p : this.settingsLayout()) {
         int x = p.x();
         int y = p.y() - scroll;
         this.block(ctx, font, p.block().title(), x, y, w, p.block().height());
         if (p.block().styles()) {
            this.renderStyles(ctx, font, x, y, mx, my);
            y += stylesH;
         }

         if (p.block().presets()) {
            ctx.drawString(font, Component.literal("Presets").withStyle(ChatFormatting.BOLD), x + 10, y + 8, -1, false);
            ctx.drawString(font, "A whole look in one click", x + 16 + font.width(Component.literal("Presets").withStyle(ChatFormatting.BOLD)), y + 8, SUB, false);
            for (int i = 0; i < MenuTheme.PRESETS.size(); i++) {
               MenuTheme.Preset pr = MenuTheme.PRESETS.get(i);
               int[] at = presetAt(x, y, i);
               if (!this.visible(at[1], presetH)) {
                  continue;
               }

               boolean on = pr.active();
               boolean hover = mx >= at[0] && mx < at[0] + presetW && my >= at[1] && my < at[1] + presetH + 14;
               ThemePreview.menu(ctx, at[0], at[1], presetW, presetH, ThemePreview.Spec.of(pr));
               if (on || hover) {
                  line(ctx, at[0] - 2, at[1] - 2, presetW + 4, presetH + 4, on ? 0xFFFFFFFF : accent | 0xFF000000);
               }

               String label = (on ? "\u2714 " : "") + pr.name();
               ctx.drawString(font, label, at[0] + (presetW - font.width(label)) / 2, at[1] + presetH + 5, on || hover ? -1 : SUB, false);
               if (hover) {
                  this.tip = () -> this.presetTip(ctx, font, mx, my, pr);
               }
            }

            y += presetsH;
         }

         if (p.block().theme()) {
            ctx.drawString(font, Component.literal("Theme").withStyle(ChatFormatting.BOLD), x + 10, y + 8, -1, false);
            ctx.drawString(font, MenuTheme.current().name(), x + 50, y + 8, SUB, false);
            int per = this.swatchesPerRow();
            for (int i = 0; i < MenuTheme.THEMES.size(); i++) {
               MenuTheme.Palette pal = MenuTheme.THEMES.get(i);
               int sx = x + 10 + i % per * 17;
               int sy = y + 26 + i / per * 17;
               rnd(ctx, sx, sy, 13, 13, pal.accent());
               if (pal == MenuTheme.current()) {
                  line(ctx, sx - 2, sy - 2, 17, 17, 0xFFFFFFFF);
               }

               if (mx >= sx - 2 && mx < sx + 15 && my >= sy - 2 && my < sy + 15 && this.visible(sy - 2, 17)) {
                  this.tip = () -> this.paletteTip(ctx, font, mx, my, pal);
               }
            }

            y += themeRowH;
         }

         boolean first = !p.block().theme() && !p.block().presets() && !p.block().styles();
         for (Setting st : p.block().rows()) {
            if (!first) {
               ctx.fill(x + 12, y, x + w - 12, y + 1, 0x0AFFFFFF);
            }

            first = false;
            this.settingRow(ctx, font, st, x, y, w, mx, my, accent);
            y += ROW;
         }
      }

      ctx.disableScissor();
      if (testTip != null) {
         // game test: show this pop-up as if the mouse were on it
         String t = testTip;
         int tx = this.contentX0() + 160;
         int ty = this.contentY0() + 170;
         this.tip = t.startsWith("preset:")
            ? () -> this.presetTip(ctx, font, tx, ty, MenuTheme.PRESETS.stream().filter(pr -> pr.name().equals(t.substring(7))).findFirst().orElse(MenuTheme.PRESETS.get(0)))
            : t.startsWith("palette:")
            ? () -> this.paletteTip(ctx, font, tx, ty, MenuTheme.THEMES.stream().filter(pl -> pl.id().equals(t.substring(8))).findFirst().orElse(MenuTheme.current()))
            : () -> this.settingTip(ctx, font, tx, ty, t);
      }

      if (this.tip != null) {
         this.tip.run();
      }
   }

   private long styleFrame;

   /** The Styles grid: per card a strip of its five colours, a GLASS tag, its name and a short line. */
   private void renderStyles(GuiGraphics ctx, Font font, int x, int y, int mx, int my) {
      ctx.drawString(font, Component.literal("Styles").withStyle(ChatFormatting.BOLD), x + 10, y + 8, -1, false);
      ctx.drawString(font, "Ready colour looks, one click", x + 16 + font.width(Component.literal("Styles").withStyle(ChatFormatting.BOLD)), y + 8, SUB, false);
      long now = System.nanoTime();
      float dt = this.styleFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.styleFrame) / 1.0E9F);
      this.styleFrame = now;
      for (int i = 0; i < MenuTheme.STYLES.size(); i++) {
         MenuTheme.Style st = MenuTheme.STYLES.get(i);
         int[] at = styleAt(x, y, i);
         if (!this.visible(at[1], STYLE_H)) {
            continue;
         }

         int cx = at[0];
         int cy = at[1];
         boolean on = st.active();
         boolean hover = mx >= cx && mx < cx + styleW && my >= cy && my < cy + STYLE_H;
         int k = Math.min(i, styleHover.length - 1);
         styleHover[k] = com.astra.HudCard.approach(styleHover[k], hover ? 1.0F : 0.0F, dt);
         float h = styleHover[k];
         int acc = st.palette().accent() | 0xFF000000;
         int bg = MenuTheme.lerp(0xFF161A22, 0xFF1D2330, h);
         if (on) {
            bg = MenuTheme.lerp(bg, acc, 0.16F);
            MenuTheme.shadow(ctx, cx, cy, styleW, STYLE_H, 7, 4, 40);
         }

         rnd(ctx, cx, cy, styleW, STYLE_H, bg);
         int edge = on ? acc : MenuTheme.lerp(0x22FFFFFF, 0x66FFFFFF, h);
         MenuTheme.outlineR(ctx, cx, cy, styleW, STYLE_H, 7, edge);
         // swatch strip
         int sx = cx + 5;
         int sy = cy + 5;
         int sw = styleW - 10;
         int[] cols = st.swatches();
         int seg = sw / cols.length;
         for (int c = 0; c < cols.length; c++) {
            int x0 = sx + c * seg;
            int x1 = c == cols.length - 1 ? sx + sw : x0 + seg;
            ctx.fill(x0, sy, x1, sy + 14, cols[c]);
         }

         if (st.fx() > 0) {
            // animated style: its effect plays live in the strip
            ctx.enableScissor(sx, sy, sx + sw, sy + 14);
            ctx.fill(sx, sy, sx + sw, sy + 14, 0xFF000000 | st.palette().panel() & 0xFFFFFF);
            ctx.pose().pushMatrix();
            ctx.pose().translate(sx, sy);
            com.astra.Ambience.draw(ctx, sw, 14, st.fx());
            ctx.pose().popMatrix();
            ctx.disableScissor();
         }

         MenuTheme.outlineR(ctx, sx, sy, sw, 14, 3, 0x18FFFFFF);
         if (st.fx() > 0 || st.glass()) {
            String tag = st.fx() > 0 ? "ANIMATED" : "GLASS";
            int tw = Math.round(font.width(tag) * 0.6F) + 6;
            int tx = sx + sw - tw - 3;
            MenuTheme.roundR(ctx, tx, sy + 3, tw, 8, 2, 0x70000000 | acc & 0xFFFFFF);
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, tx + 3, sy + 5);
            com.astra.compat.Gui.scale(ctx, 0.6F, 0.6F);
            ctx.drawString(font, tag, 0, 0, MenuTheme.lerp(acc, 0xFFFFFFFF, 0.55F), false);
            com.astra.compat.Gui.pop(ctx);
         }

         ctx.drawString(font, font.plainSubstrByWidth(st.name(), styleW - 22), cx + 6, cy + 24, 0xFFFFFFFF, false);
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, cx + 6, cy + 36);
         com.astra.compat.Gui.scale(ctx, 0.75F, 0.75F);
         ctx.drawString(font, font.plainSubstrByWidth(st.desc(), Math.round((styleW - 12) / 0.75F)), 0, 0, SUB, false);
         com.astra.compat.Gui.pop(ctx);
         if (on) {
            // a round check mark bottom right
            int ox = cx + styleW - 15;
            int oy = cy + 24;
            MenuTheme.roundR(ctx, ox, oy, 10, 10, 5, acc);
            ctx.fill(ox + 2, oy + 5, ox + 4, oy + 6, 0xFFFFFFFF);
            ctx.fill(ox + 3, oy + 6, ox + 5, oy + 7, 0xFFFFFFFF);
            ctx.fill(ox + 4, oy + 5, ox + 6, oy + 6, 0xFFFFFFFF);
            ctx.fill(ox + 5, oy + 4, ox + 7, oy + 5, 0xFFFFFFFF);
            ctx.fill(ox + 6, oy + 3, ox + 8, oy + 4, 0xFFFFFFFF);
         }
      }
   }

   /** Game test: the pop-up to show (a setting title, or palette:<id>); null = only what the mouse is on. */
   static String testTip;

   private void settingRow(GuiGraphics ctx, Font font, Setting st, int x, int y, int w, int mx, int my, int accent) {
      if (mx >= x && mx < x + w && my >= y && my < y + ROW && this.visible(y, ROW) && previewed(st.title())) {
         String title = st.title();
         this.tip = () -> this.settingTip(ctx, font, mx, my, title);
      }

      int right = st.on() != null ? 44 : st.button() != null ? 96 : 10;
      if (Lab.on()) {
         Design d = Lab.d();
         Lab.begin(ctx);
         if (y > this.contentY0() + 4) {
            Lab.rect(x + 12.0F, y, w - 24.0F, Lab.px(), 0.0F, Lab.fade(d.cardLine, 0.7F));
         }

         Lab.text(Lab.SEMIBOLD, 9.0F, Lab.fit(Lab.SEMIBOLD, 9.0F, st.title(), w - 22 - right), x + 14.0F, y + 16.0F, d.text);
         Lab.text(Lab.MEDIUM, 7.5F, Lab.fit(Lab.MEDIUM, 7.5F, st.desc(), w - 22 - right), x + 14.0F, y + 29.0F, d.muted);
         if (st.on() != null) {
            labSwitch(x + w - 36.0F, y + 23.0F, Lab.anim("lab:set" + st.title(), st.on().getAsBoolean() ? 1.0F : 0.0F, 14.0F));
         } else if (st.button() != null) {
            String key = "set:" + st.title();
            labButton(key, x + w - 90.0F, y + 13.0F, 84.0F, 20.0F, mx, my);
            String b = Lab.fit(Lab.MEDIUM, 7.5F, st.button(), 76.0F);
            Lab.text(Lab.MEDIUM, 7.5F, b, x + w - 48.0F - Lab.width(Lab.MEDIUM, 7.5F, b) / 2.0F, y + 23.0F, d.text);
         }

         Lab.end();
         return;
      }

      ctx.drawString(font, Component.literal(st.title()).withStyle(ChatFormatting.BOLD), x + 14, y + 12, -1, false);
      ctx.drawString(font, font.plainSubstrByWidth(st.desc(), w - 22 - right), x + 14, y + 26, SUB, false);
      if (st.on() != null) {
         drawSwitch(ctx, x + w - 38, y + 16, st.on().getAsBoolean(), accent, st.title());
      } else if (st.button() != null) {
         boolean hover = mx >= x + w - 90 && mx < x + w - 6 && my >= y + 13 && my < y + 33;
         flatButton(ctx, x + w - 90, y + 13, 84, 20, hover, accent);
         ctx.drawCenteredString(font, st.button(), x + w - 48, y + 19, -1);
      }
   }

   /** Design settings that show a picture of every choice while the mouse is over them. */
   private static final java.util.Set<String> PREVIEWED = java.util.Set.of(
      "Pages", "Module layout", "Menu style", "Accent colour", "Background", "Title background", "Themed buttons");

   private static boolean previewed(String title) {
      return PREVIEWED.contains(title) || DesignPreviews.has(title);
   }

   private static int[] guiSize() {
      var window = Minecraft.getInstance().getWindow();
      return new int[]{window.getGuiScaledWidth(), window.getGuiScaledHeight()};
   }

   /** A theme under the mouse: the menu in that theme, big. */
   private void paletteTip(GuiGraphics ctx, Font font, int mx, int my, MenuTheme.Palette pal) {
      int[] sz = guiSize();
      ThemePreview.Spec spec = ThemePreview.Spec.now().palette(pal);
      ThemePreview.popup(ctx, font, mx, my, sz[0], sz[1], pal.name() + (pal == MenuTheme.current() ? "  (on)" : ""),
         List.of(new ThemePreview.Tile("Click to use", t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], spec))), -1, 150, 92);
   }

   /** A preset under the mouse: the menu in that look, big, with what it changes. */
   private void presetTip(GuiGraphics ctx, Font font, int mx, int my, MenuTheme.Preset pr) {
      int[] sz = guiSize();
      ThemePreview.Spec spec = ThemePreview.Spec.of(pr);
      ThemePreview.popup(ctx, font, mx, my, sz[0], sz[1], pr.name() + " - " + pr.desc(),
         List.of(new ThemePreview.Tile(pr.active() ? "In use" : "Click to use", t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], spec))), -1, 220, 136);
   }

   /** A setting under the mouse: a picture of each of its choices, the one you have marked. */
   private void settingTip(GuiGraphics ctx, Font font, int mx, int my, String title) {
      int[] sz = guiSize();
      if (DesignPreviews.has(title)) {
         DesignPreviews.Set set = DesignPreviews.of(ctx, title);
         ThemePreview.popup(ctx, font, mx, my, sz[0], sz[1], title, set.tiles(), set.current(), set.tw(), set.th());
         return;
      }

      ThemePreview.Spec now = ThemePreview.Spec.now();
      List<ThemePreview.Tile> tiles = new ArrayList<>();
      int current;
      int tw = 76;
      int th = 46;
      switch (title) {
         case "Pages" -> {
            current = MenuTheme.navLayout;
            for (int i = 0; i < MenuTheme.NAV_LAYOUTS.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.NAV_LAYOUTS[i], t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], now.nav(k == 1))));
            }
         }
         case "Module layout" -> {
            current = MenuTheme.layout;
            for (int i = 0; i < MenuTheme.LAYOUTS.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.LAYOUTS[i], t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], now.list(k == 1))));
            }
         }
         case "Menu style" -> {
            current = MenuTheme.shellStyle;
            for (int i = 0; i < MenuTheme.SHELL_STYLES.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.SHELL_STYLES[i], t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3], now.shell(k))));
            }

            tw = 62;
            th = 38;
         }
         case "Accent colour" -> {
            current = MenuTheme.accentIndex();
            for (int i = 0; i < MenuTheme.ACCENTS.length; i++) {
               int rgb = MenuTheme.ACCENTS[i];
               tiles.add(new ThemePreview.Tile(MenuTheme.ACCENT_NAMES[i], t -> ThemePreview.menu(ctx, t[0], t[1], t[2], t[3],
                  rgb == -1 ? now.accent(MenuTheme.current().accent() & 0xFFFFFF) : now.accent(rgb))));
            }

            tw = 52;
            th = 32;
         }
         case "Background" -> {
            current = MenuTheme.pauseStyle;
            for (int i = 0; i < MenuTheme.PAUSE_STYLES.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(MenuTheme.PAUSE_STYLES[i], t -> ThemePreview.pause(ctx, t[0], t[1], t[2], t[3], k)));
            }

            tw = 80;
            th = 46;
         }
         case "Title background" -> {
            current = MenuTheme.titleScene;
            for (int i = 0; i < com.astra.AuroraScene.NAMES.length; i++) {
               int k = i;
               tiles.add(new ThemePreview.Tile(com.astra.AuroraScene.NAMES[i], t -> {
                  int saved = MenuTheme.titleScene;
                  MenuTheme.titleScene = k;
                  // the clip first (it follows the pose), then move to the tile and draw the scene in its size
                  ctx.enableScissor(t[0], t[1], t[0] + t[2], t[1] + t[3]);
                  com.astra.compat.Gui.push(ctx);
                  com.astra.compat.Gui.translate(ctx, t[0], t[1]);
                  com.astra.AuroraScene.render(ctx, t[2], t[3]);
                  com.astra.compat.Gui.pop(ctx);
                  ctx.disableScissor();
                  MenuTheme.titleScene = saved;
                  line(ctx, t[0], t[1], t[2], t[3], 0x50FFFFFF);
               }));
            }

            tw = 80;
            th = 46;
         }
         default -> {
            current = MenuTheme.themedButtons ? 1 : 0;
            tiles.add(new ThemePreview.Tile("Vanilla", t -> {
               rnd(ctx, t[0], t[1] + t[3] / 2 - 8, t[2], 16, 0xFF6C6C6C);
               ctx.fill(t[0] + 2, t[1] + t[3] / 2 - 6, t[0] + t[2] - 2, t[1] + t[3] / 2 + 6, 0xFF8B8B8B);
               ctx.drawCenteredString(Minecraft.getInstance().font, "Button", t[0] + t[2] / 2, t[1] + t[3] / 2 - 4, 0xFFFFFFFF);
            }));
            tiles.add(new ThemePreview.Tile("Astra look", t -> {
               rnd(ctx, t[0], t[1] + t[3] / 2 - 8, t[2], 16, MenuTheme.current().card() | 0xFF202028);
               line(ctx, t[0], t[1] + t[3] / 2 - 8, t[2], 16, MenuTheme.accent() | 0xFF000000);
               ctx.drawCenteredString(Minecraft.getInstance().font, "Button", t[0] + t[2] / 2, t[1] + t[3] / 2 - 4, 0xFFFFFFFF);
            }));
            tw = 80;
            th = 30;
         }
      }

      ThemePreview.popup(ctx, font, mx, my, sz[0], sz[1], title, tiles, current, tw, th);
   }

   private record Slot(String label, Group group, String kind) {
   }

   private static final String[][] SLOT_SECTIONS = {{"OUTFIT"}, {"MORE COSMETICS"}, {"COMPANIONS"}, {"EFFECTS"}, {"IDENTITY"}};

   private static List<List<Slot>> slots() {
      return List.of(
         List.of(new Slot("Cape", Group.COSMETIC_CAPES, "cape"), new Slot("Wings", Group.COSMETIC_WINGS, "wings"), new Slot("Head", Group.COSMETIC_HATS, "hat"),
            new Slot("Face", Group.COSMETIC_FACE, "face"), new Slot("Back", Group.COSMETIC_BACK, "back"),
            new Slot("Nametag", Group.COSMETIC_NAMETAGS, "nametag")),
         List.of(new Slot("Hats", Group.STUDIO_HEAD, null), new Slot("Face Wear", Group.STUDIO_FACE, null), new Slot("Capes & Wings", Group.STUDIO_BACK, null),
            new Slot("Tails & More", Group.STUDIO_TAIL, null), new Slot("Pets", Group.STUDIO_PET, null), new Slot("Auras", Group.STUDIO_AURA, null)),
         List.of(new Slot("Pocket Player", Group.COSMETIC_MINI, "mini"), new Slot("Companion", Group.COSMETIC_PETS, "pet"), new Slot("Sidekick", Group.MOD_SIDEKICK, null)),
         List.of(new Slot("Aura", Group.COSMETIC_AURAS, "aura")),
         List.of(new Slot("Skin", Group.SKIN, null), new Slot("Emotes", Group.EMOTES, null), new Slot("Creator code", Group.CREATOR_CODE, null))
      );
   }

   /** Slots on the left, your figure on the right (a third of the width, so the slots get the room). */
   private int wardrobeSplit() {
      return this.contentX0() + (this.fx1 - 10 - this.contentX0()) * 68 / 100;
   }

   private static final java.util.Set<String> EDITABLE = java.util.Set.of("overlay", "nametag", "pet", "cape", "wings", "hat", "aura", "trail", "back", "face", "waist", "costume");

   /** A worn cosmetic with settings (colour, size...) gets a ✎ button on its slot. */
   private static boolean editable(Slot s) {
      return s.kind() != null && EDITABLE.contains(s.kind())
         && com.astra.Cosmetics.picked(Minecraft.getInstance().getUser().getProfileId(), s.kind()) != null;
   }

   private static final int SLOT = 66;

   private int wardrobeHeight() {
      int y = 12;
      for (List<Slot> sec : slots()) {
         int x = this.contentX0();
         for (Slot s : sec) {
            if (x + SLOT > this.wardrobeSplit() - 8) {
               x = this.contentX0();
               y += SLOT + 6;
            }

            x += SLOT + 6;
         }

         y += SLOT + 20;
      }

      return y;
   }

   private WardrobePage wardrobePage;

   private void initWardrobe() {
      this.maxScroll = 0;
      if (this.wardrobePage == null) {
         this.wardrobePage = new WardrobePage(this, this.screen);
      }

      this.wardrobePage.init(this.contentX0(), this.contentY0() + 2, this.fx1 - 10, this.fy1 - 10);
   }

   // --- drawing -------------------------------------------------------------------------------

   // The menu style's colours (Settings › Appearance), refreshed every frame.
   static int BG = 0xF407070A;
   static int CARD = 0xFF111115;
   static int CARD_HOVER = 0xFF17171C;
   static int LINE = 0x1CFFFFFF;
   static int SUB = 0xFF8C8C98;

   private static void style() {
      BG = MenuTheme.shellBg();
      CARD = MenuTheme.shellCard();
      CARD_HOVER = MenuTheme.shellCardHover();
      LINE = MenuTheme.shellLine();
      SUB = MenuTheme.shellSub();
   }

   /** Smooth hover and switch movement: each value eases towards its target. */
   private static final java.util.Map<String, Float> EASE = new java.util.HashMap<>();
   private static long lastFrame;
   private static float frameStep = 0.2F;

   static float ease(String key, boolean target) {
      float now = EASE.getOrDefault(key, target ? 1.0F : 0.0F);
      float goal = target ? 1.0F : 0.0F;
      now += (goal - now) * frameStep;
      if (Math.abs(goal - now) < 0.01F) {
         now = goal;
      }

      EASE.put(key, now);
      return now;
   }

   /** Rounder corners than the old menu. */
   static void rnd(GuiGraphics ctx, int x, int y, int w, int h, int color) {
      // Cards (not small buttons or lines) get a soft shadow underneath.
      if (h >= 28 && w >= 80 && (color >>> 24) >= 0x30 && !MenuTheme.clean()) {
         MenuTheme.shadow(ctx, x, y, w, h, Math.max(1, Math.min(10, Math.min(w, h) / 3)), 6, 40);
      }

      MenuTheme.roundR(ctx, x, y, w, h, Math.max(1, Math.min(10, Math.min(w, h) / 3)), color);
      if (MenuTheme.glass > 0 && h >= 20 && w >= 40 && (color >>> 24) >= 0x20) {
         MenuTheme.glassSheen(ctx, x, y, w, h, Math.max(1, Math.min(10, Math.min(w, h) / 3)), color == CARD_HOVER);
      }
   }

   static void line(GuiGraphics ctx, int x, int y, int w, int h, int color) {
      MenuTheme.outlineR(ctx, x, y, w, h, Math.max(1, Math.min(10, Math.min(w, h) / 3)), color);
   }

   /** Under everything (before the widgets): the frame, the bars and the search box. */
   /** A see-through window in the frame for this frame (live effect preview), set while drawing the last one. */
   static int[] holeNext;
   static int[] hole;

   /** Fills x..x+w, y..y+h except the hole (if it's inside). */
   static void fillAround(GuiGraphics ctx, int x0, int y0, int x1, int y1, int color, int[] h) {
      if (h == null) {
         ctx.fill(x0, y0, x1, y1, color);
         return;
      }
      ctx.fill(x0, y0, x1, h[1], color);
      ctx.fill(x0, h[3], x1, y1, color);
      ctx.fill(x0, h[1], h[0], h[3], color);
      ctx.fill(h[2], h[1], x1, h[3], color);
   }

   void renderBackground(GuiGraphics ctx) {
      style();
      hole = holeNext;
      holeNext = null;
      long t = System.nanoTime();
      // Easing per frame, the same speed at any frame rate.
      frameStep = lastFrame == 0L ? 0.2F : Glide.step(t - lastFrame);
      lastFrame = t;
      Lab.frame();
      if (Lab.on() && hole == null) {
         this.labBackground(ctx);
         return;
      }

      int fw = this.fx1 - this.fx0;
      int fh = this.fy1 - this.fy0;
      if (hole == null) {
         // A soft shadow under the whole window.
         // Four layers instead of eight: the same look, half the overdraw.
         if (!MenuTheme.clean()) {
            MenuTheme.shadow(ctx, this.fx0, this.fy0, fw, fh, R, 16, 90);
         }

         MenuTheme.roundR(ctx, this.fx0, this.fy0, fw, fh, R, BG);
      } else {
         // Round top and bottom bands, the middle around the window.
         MenuTheme.roundR(ctx, this.fx0, this.fy0, fw, 2 * R, R, BG);
         MenuTheme.roundR(ctx, this.fx0, this.fy1 - 2 * R, fw, 2 * R, R, BG);
         fillAround(ctx, this.fx0, this.fy0 + 2 * R, this.fx1, this.fy1 - 2 * R, BG, hole);
      }
      // One thin frame; the areas inside are told apart by tone, not by lines.
      MenuTheme.outlineR(ctx, this.fx0, this.fy0, fw, fh, R, LINE);
      if (hole == null && com.astra.Ambience.on()) {
         // Theme effects play inside the menu window, behind the pages; outside the window stays clear.
         ctx.enableScissor(this.fx0 + 2, this.fy0 + 2, this.fx1 - 2, this.fy1 - 2);
         ctx.pose().pushMatrix();
         ctx.pose().translate(this.fx0, this.fy0);
         com.astra.Ambience.draw(ctx, fw, fh);
         ctx.pose().popMatrix();
         ctx.disableScissor();
      }

      if (!topLayout()) {
         // The sidebar: a darker panel (rounded on the left, straight where it meets the content).
         int sw = side();
         MenuTheme.roundR(ctx, this.fx0 + 1, this.fy0 + 1, sw, fh - 2, R - 1, 0x3A000000);
         ctx.fill(this.fx0 + sw - R, this.fy0 + 1, this.fx0 + sw + 1, this.fy1 - 1, 0x3A000000);
         ctx.fill(this.fx0 + sw + 1, this.fy0 + 8, this.fx0 + sw + 2, this.fy1 - 8, LINE);
      }

      int d = this.drawerX();
      if (d > 0) {
         // The settings drawer on the right: its own, lighter panel.
         MenuTheme.roundR(ctx, d, this.fy0 + TOP, this.fx1 - 6 - d, this.fy1 - 6 - this.fy0 - TOP, 10, 0x0CFFFFFF);
      }

      if (this.search != null) {
         int x = this.contentX0();
         int w = this.search.getWidth() + 34;
         boolean foc = this.search.isFocused();
         rnd(ctx, x, this.fy0 + 7, w, 24, foc ? 0x66000000 : 0x55000000);
         line(ctx, x, this.fy0 + 7, w, 24, foc ? AstraScreen.withAlpha(MenuTheme.accent(), 0x90) : LINE);
         // Magnifier icon.
         int col = foc ? 0xFFE8E8EE : SUB;
         line(ctx, x + 9, this.fy0 + 14, 8, 8, col);
         ctx.fill(x + 16, this.fy0 + 21, x + 18, this.fy0 + 23, col);
         ctx.fill(x + 18, this.fy0 + 23, x + 20, this.fy0 + 25, col);
      }
   }

   private static final int R = 12;

   /** Padding inside each tab: smaller until all tabs fit the window. */
   private int tabPad(Font font) {
      List<Nav> navs = navs();
      int labels = navs.stream().mapToInt(n -> font.width(n.label)).sum();
      int room = this.fx1 - 10 - (this.fx0 + this.tabsLeft(font)) - navs.size() * 4;
      return Math.max(2, Math.min(18, (room - labels) / Math.max(1, navs.size())));
   }

   /** Gap between tabs: 4, or 1 when even the tightest padding doesn't fit. */
   private int tabGap(Font font) {
      return this.tabPad(font) <= 2 ? 1 : 4;
   }

   /** Where the first tab starts: right of the logo, or at the edge when the window is too narrow for both. */
   private int tabsLeft(Font font) {
      int logo = 12 + Math.round(font.width(Component.empty().append(com.astra.Badges.mark(-1)).append(" Astra")) * 1.3F) + 14;
      return this.logoFits(font, logo) ? logo : 8;
   }

   private boolean logoFits(Font font, int logo) {
      List<Nav> navs = navs();
      int need = navs.stream().mapToInt(n -> font.width(n.label) + 12).sum();
      return this.fx1 - this.fx0 - 10 - logo >= need;
   }

   /** "Top bar" layout: logo and the pages as tabs above the frame. */
   private void renderTabs(GuiGraphics ctx, Font font, int mx, int my) {
      int y = this.fy0 - TABS;
      rnd(ctx, this.fx0, y, this.fx1 - this.fx0, TABS - 4, BG);
      line(ctx, this.fx0, y, this.fx1 - this.fx0, TABS - 4, LINE);
      if (this.tabsLeft(font) > 8) {
         Gui.push(ctx);
         Gui.translate(ctx, this.fx0 + 12, y + 6);
         Gui.scale(ctx, 1.3F, 1.3F);
         ctx.drawString(font, Component.empty().append(com.astra.Badges.mark(MenuTheme.accent())).append(Component.literal(" Astra").withColor(0xFFFFFF)), 0, 0, -1, false);
         Gui.pop(ctx);
      }
      int x = this.fx0 + this.tabsLeft(font);
      for (Nav n : navs()) {
         int w = font.width(n.label) + this.tabPad(font);
         boolean sel = n == nav;
         boolean hover = mx >= x && mx < x + w && my >= y && my < y + TABS - 4;
         if (hover) {
            HoverSound.hover("tab:" + n.label);
         }
         if (sel) {
            // The active tab: an accent underline, not a box.
            rnd(ctx, x + w / 2 - Math.min(14, w / 2 - 2), y + TABS - 8, Math.min(28, w - 4), 2, MenuTheme.accent() | 0xFF000000);
         }

         ctx.drawString(font, sel ? Component.literal(n.label).withStyle(ChatFormatting.BOLD) : Component.literal(n.label), x + (w - font.width(n.label)) / 2, y + 7, sel || hover ? -1 : 0xFFB8B8C2, false);
         x += w + this.tabGap(font);
      }

      String v = "v" + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("astra").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
      if (x + font.width(v) + 12 < this.fx1) {
         ctx.drawString(font, v, this.fx1 - 10 - font.width(v), y + 7, SUB, false);
      }
   }

   void render(GuiGraphics ctx, int mx, int my, double time) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      int accent = MenuTheme.accent() | 0xFF000000;
      if (Lab.on()) {
         this.labHits.clear();
         this.labNav(ctx, mx, my);
         if (grid() && !detail) {
            this.labModules(ctx, mx, my);
         } else {
            this.renderRest(ctx, mx, my, time, mc, font, accent);
         }

         return;
      }

      if (topLayout()) {
         this.renderTabs(ctx, font, mx, my);
      } else {
         this.renderSidebar(ctx, font, mx, my);
      }

      this.renderRest(ctx, mx, my, time, mc, font, accent);
      float st = switchT();
      if (st < 1.0F) {
         // Page change: the new page fades in.
         ctx.fill(this.fx0 + side() + 2, this.fy0 + TOP, this.fx1 - 2, this.fy1 - 12, AstraScreen.withAlpha(0x0A0A0E, (int)(0xB0 * (1.0F - st))));
      }

   }

   private void renderSidebar(GuiGraphics ctx, Font font, int mx, int my) {
      int accent = MenuTheme.accent() | 0xFF000000;
      // Logo.
      Gui.push(ctx);
      Gui.translate(ctx, this.fx0 + side() / 2.0F, this.fy0 + 16);
      Gui.scale(ctx, 1.4F, 1.4F);
      Component logo = Component.empty().append(com.astra.Badges.mark(accent)).append(Component.literal(" Astra").withStyle(ChatFormatting.BOLD).withColor(0xFFFFFF));
      ctx.drawString(font, logo, -font.width(logo) / 2, 0, -1, false);
      Gui.pop(ctx);
      // Navigation: every row the same height and padding.
      int ny = this.fy0 + NAV_Y;
      List<Nav> navs = navs();
      int step = this.navStep(navs.size());
      int rowH = Math.min(NAV_H, step - 2);
      for (Nav n : navs) {
         boolean sel = n == nav;
         boolean hover = mx >= this.fx0 + 8 && mx < this.fx0 + side() - 8 && my >= ny && my < ny + rowH;
         if (hover) {
            HoverSound.hover("nav:" + n.label);
         }

         float he = ease("nav:" + n.label, hover || sel);
         float se = ease("navsel:" + n.label, sel);
         int rx = this.fx0 + 8;
         int rw = side() - 16;
         if (he > 0.0F) {
            rnd(ctx, rx, ny, rw, rowH, AstraScreen.withAlpha(0xFFFFFF, (int)(0x0E * he)));
         }

         if (se > 0.0F) {
            rnd(ctx, rx, ny, rw, rowH, AstraScreen.withAlpha(accent, (int)(0x26 * se)));
            line(ctx, rx, ny, rw, rowH, AstraScreen.withAlpha(accent, (int)(0x66 * se)));
         }

         int ic = sel ? accent : hover ? 0xFFE8E8EE : 0xFF8E8E9A;
         navIcon(ctx, n, rx + 9, ny + (rowH - 10) / 2, ic);
         ctx.drawString(font, sel ? Component.literal(n.label).withStyle(ChatFormatting.BOLD) : Component.literal(n.label), rx + 26, ny + (rowH - 8) / 2, sel || hover ? -1 : 0xFFA4A4B0, false);
         ny += step;
      }

      // Footer: branding and version.
      int fy = this.fy1 - 34;
      ctx.fill(this.fx0 + 14, fy, this.fx0 + side() - 14, fy + 1, LINE);
      String ver = VERSION;
      ctx.drawString(font, Component.empty().append(com.astra.Badges.mark(accent)).append(Component.literal(" Astra Client").withColor(0xC8C8D2)), this.fx0 + 16, fy + 9, -1, false);
      ctx.drawString(font, ver, this.fx0 + 16, fy + 20, SUB, false);
      if (!com.astra.Plus.has()) {
         ctx.drawString(font, "Get Astra+", this.fx0 + 20 + font.width(ver), fy + 20, 0xFFD9A520, false);
      }
   }

   /** The module card that opens this page (for the admin panel's rank), or null. */
   /** Game test: every module's name. */
   public static java.util.List<String> moduleNamesForTest() {
      return modules().stream().map(Module::name).toList();
   }

   /** Game test: a module's page. */
   public static Group groupOfForTest(String name) {
      return modules().stream().filter(m -> m.name().equals(name)).map(Module::group).findFirst().orElse(null);
   }

   public static String moduleNameOf(Group g) {
      for (Module m : modules()) {
         if (m.group() == g) {
            return m.name();
         }
      }

      return null;
   }

   /**
    * Without Astra+: every locked module that is switched on goes off, and is remembered. As soon as the rank is
    * back (Astra+, Owner, Admin, another account, a slow backend that answered late) those modules switch on
    * again by themselves, so no setting is ever lost.
    */
   public static void lockedOff() {
      boolean changed = false;
      if (!com.astra.Plus.has()) {
         for (Module m : modules()) {
            if (m.toggles() && !com.astra.Plus.allowed(m.group(), m.name()) && m.on().getAsBoolean()) {
               m.set().accept(false);
               Effects.lockedOff.add(m.name());
               changed = true;
            }
         }
      }

      // Back on: what was only switched off because it was locked, now that it is allowed again.
      if (!Effects.lockedOff.isEmpty()) {
         for (Module m : modules()) {
            if (m.toggles() && Effects.lockedOff.contains(m.name()) && com.astra.Plus.allowed(m.group(), m.name())) {
               if (!m.on().getAsBoolean()) {
                  m.set().accept(true);
               }

               Effects.lockedOff.remove(m.name());
               changed = true;
            }
         }
      }

      if (changed) {
         save();
      }
   }

   private static final int NAV_Y = 46;
   private static final int NAV_H = 24;

   /** One icon style for the whole navigation: 10 x 10, a single colour, built from plain shapes. */
   private static void navIcon(GuiGraphics ctx, Nav n, int x, int y, int c) {
      switch (n) {
         case MODULES -> {
            rnd(ctx, x, y, 4, 4, c);
            rnd(ctx, x + 6, y, 4, 4, c);
            rnd(ctx, x, y + 6, 4, 4, c);
            rnd(ctx, x + 6, y + 6, 4, 4, c);
         }
         case LOOKS -> {
            for (int i = 0; i < 5; i++) {
               int w = i < 3 ? 2 + i * 2 : 2 + (4 - i) * 2;
               ctx.fill(x + 5 - w / 2, y + i * 2, x + 5 + (w + 1) / 2, y + i * 2 + 2, c);
            }
         }
         case DESIGN -> {
            ctx.fill(x, y + 1, x + 10, y + 2, c);
            ctx.fill(x, y + 5, x + 10, y + 6, c);
            ctx.fill(x, y + 9, x + 10, y + 10, c);
            rnd(ctx, x + 6, y, 3, 3, c);
            rnd(ctx, x + 2, y + 4, 3, 3, c);
            rnd(ctx, x + 5, y + 8, 3, 3, c);
         }
         case EFFECTS -> {
            ctx.fill(x + 4, y, x + 6, y + 10, c);
            ctx.fill(x, y + 4, x + 10, y + 6, c);
            ctx.fill(x + 2, y + 2, x + 8, y + 8, c);
         }
         case ADDON -> {
            ctx.fill(x + 4, y, x + 6, y + 10, c);
            ctx.fill(x, y + 4, x + 10, y + 6, c);
         }
         case SETTINGS -> {
            line(ctx, x, y, 10, 10, c);
            ctx.fill(x + 4, y + 4, x + 6, y + 6, c);
         }
         case SOCIAL -> {
            rnd(ctx, x + 3, y, 4, 4, c);
            rnd(ctx, x, y + 5, 10, 5, c);
         }
         case WARDROBE -> {
            ctx.fill(x + 3, y, x + 7, y + 2, c);
            rnd(ctx, x, y + 2, 10, 3, c);
            ctx.fill(x + 2, y + 5, x + 8, y + 10, c);
         }
         case PROFILES -> {
            ctx.fill(x, y + 1, x + 10, y + 3, c);
            ctx.fill(x, y + 4, x + 7, y + 6, c);
            ctx.fill(x, y + 7, x + 9, y + 9, c);
         }
         default -> {
         }
      }
   }

   private void renderRest(GuiGraphics ctx, int mx, int my, double time, Minecraft mc, Font font, int accent) {
      // Close.
      boolean hx = mx >= this.fx1 - TOP && my < this.fy0 + TOP && my >= this.fy0;
      if (!Lab.on()) {
         ctx.drawCenteredString(font, "✕", this.fx1 - TOP / 2, this.fy0 + 15, hx ? -1 : SUB);
      }
      // Top bar.
      int tx = this.contentX0();
      if (Lab.on() && nav == Nav.LOOKS && detail && this.search == null) {
         this.labLookTabs(ctx, mx, my);
      } else if (Lab.on() && this.groupPage() && detail && this.search == null) {
         this.labCrumb(ctx, mx, my);
      } else if (this.groupPage() && detail && this.search == null) {
         Component crumb = Component.literal(nav.label).withStyle(ChatFormatting.GRAY)
            .append(Component.literal("  ›  ").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(detailName).withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.WHITE));
         ctx.drawString(font, crumb, tx + 2, this.fy0 + 15, -1, false);
      } else if (grid() && this.search != null) {
                  if (nav != Nav.MODULES) {
            String t = nav == Nav.LOOKS ? "Textures and looks of your items and blocks" : nav == Nav.EFFECTS ? "Renders, trails, kill and mace effects" : "";
            int lx = tx + this.search.getWidth() + 48;
            if (this.fx1 - TOP - 10 - lx >= 110) {
               ctx.drawString(font, font.plainSubstrByWidth(t, this.fx1 - TOP - 10 - lx), lx, this.fy0 + 15, SUB, false);
            }
         }

         for (int[] r : nav != Nav.MODULES ? java.util.List.<int[]>of() : this.pillRects(font)) {
            String c = CATS[r[3]];
            String label = this.pillLabel(c);
            int px = r[0];
            int py = r[1];
            int w = r[2];
            boolean sel = c.equals(cat);
            boolean hover = mx >= px && mx < px + w && my >= py && my < py + 18;
            rnd(ctx, px, py, w, 18, sel ? AstraScreen.withAlpha(accent, 0x38) : hover ? 0x18FFFFFF : 0x0AFFFFFF);
            if (sel) {
               line(ctx, px, py, w, 18, AstraScreen.withAlpha(accent, 0x80));
            }

            ctx.drawString(font, sel ? Component.literal(label).withStyle(ChatFormatting.BOLD) : Component.literal(label), px + 7, py + 5, sel ? -1 : 0xFFB4B4C0, false);
         }
      } else if (nav == Nav.SOCIAL) {
         int px = tx;
         Group cur = this.screen.currentGroup();
         for (Group g : new Group[]{Group.FRIENDS, Group.GROUPS, Group.ACCOUNT}) {
            String label = g == Group.FRIENDS ? "Friends" : g == Group.GROUPS ? "Groups" : "Accounts";
            int w = font.width(label) + 16;
            boolean sel = g == cur;
            if (Lab.on()) {
               // Glass / Graphite: the same click areas, drawn as pills with the new fonts
               boolean hv = mx >= px && mx < px + w && my >= this.fy0 + 10 && my < this.fy0 + 28;
               float k = LabUi.hover("social:" + label, hv);
               Lab.begin(ctx);
               com.astra.gui.lab.Design d = Lab.d();
               Lab.rect(px, this.fy0 + 10.0F, w, 18.0F, 9.0F, sel ? d.selected : Lab.mix(Lab.fade(d.control, 0.0F), d.cardHover, k), sel ? d.selectedLow : Lab.mix(Lab.fade(d.control, 0.0F), d.cardHover, k));
               if (sel) {
                  Lab.border(px, this.fy0 + 10.0F, w, 18.0F, 9.0F, 1.2F, d.accent, Lab.fade(d.accent, 0.5F));
               }

               LabUi.centered(sel ? Lab.SEMIBOLD : Lab.MEDIUM, 8.0F, label, px + w / 2.0F, this.fy0 + 19.0F, sel ? d.selectedText : d.muted);
               Lab.end();
               px += w + 6;
               continue;
            }

            ctx.drawString(font, label, px + 8, this.fy0 + 15, sel ? -1 : SUB, false);
            if (sel) {
               ctx.fill(px + 4, this.fy0 + 29, px + w - 4, this.fy0 + 31, accent);
            }

            px += w + 6;
         }
      } else {
         if (Lab.on()) {
            Lab.begin(ctx);
            Lab.text(Lab.BOLD, 15.0F, nav.label, this.fx0 + LAB_P + 14.0F, this.fy0 + 20.0F, Lab.d().text);
            Lab.end();
         } else {
            ctx.drawString(font, Component.literal(nav.label).withStyle(ChatFormatting.BOLD), tx + 2, this.fy0 + 15, -1, false);
         }
         if (nav == Nav.WARDROBE && Lab.on()) {
            // same places as below (the click areas are made in init), drawn as pills with the new fonts
            String t = "◆ " + com.astra.Shop.tokens() + " Tokens";
            int dw = font.width(dailyLabel()) + 14;
            int dx = this.fx1 - TOP - 10 - font.width(t) - 10 - dw;
            WardrobePage.labPills(ctx, this.fx1 - TOP - 10 - font.width(t) - 4, this.fy0 + 10, font.width(t) + 8, dx, dw, com.astra.Rewards.canClaim(), com.astra.Rewards.streak(), mx, my);
         } else if (nav == Nav.WARDROBE) {
            String t = "◆ " + com.astra.Shop.tokens() + " Tokens";
            ctx.drawString(font, t, this.fx1 - TOP - 10 - font.width(t), this.fy0 + 15, 0xFFFFD25C, false);
            String d = dailyLabel();
            int dw = font.width(d) + 14;
            int dx = this.fx1 - TOP - 10 - font.width(t) - 10 - dw;
            boolean claim = com.astra.Rewards.canClaim();
            rnd(ctx, dx, this.fy0 + 10, dw, 18, claim ? AstraScreen.withAlpha(accent, 0xC0) : 0x14FFFFFF);
            ctx.drawString(font, d, dx + 7, this.fy0 + 15, claim ? -1 : SUB, false);
         }
      }

      if (this.groupPage() && this.showsGrid()) {
         this.renderModules(ctx, mx, my, accent);
      }

      if (!this.groupPage()) {
         switch (nav) {
            case MODULES, LOOKS, EFFECTS -> this.renderModules(ctx, mx, my, accent);
            case SETTINGS, DESIGN -> {
               this.renderSettings(ctx, mx, my, accent);
               if (this.labRail()) {
                  this.labRail(ctx, mx, my);
               }
            }
            case WARDROBE -> this.renderWardrobe(ctx, mx, my, time);
            default -> {
            }
         }
      }
   }

   /** A fitting item for the card (the page's own icon when there is none). */
   private static ItemStack icon(Module m) {
      if (m.group() == Group.CUSTOM_LOOK && !m.name().equals(ADD_ITEM)) {
         java.util.Set<String> taken = new java.util.HashSet<>();
         modules().stream().filter(x -> x.group() != Group.CUSTOM_LOOK).forEach(x -> taken.add(x.name()));
         for (String id : com.astra.CustomLooks.items()) {
            if (com.astra.CustomLooks.moduleName(id, taken).equals(m.name())) {
               return new ItemStack(com.astra.CustomLooks.item(id));
            }
         }
      }

      net.minecraft.world.item.Item item = switch (m.name()) {
         case "Totem Pop Counter", "Custom Totem Pop Particle" -> net.minecraft.world.item.Items.TOTEM_OF_UNDYING;
         case "Hit Color" -> net.minecraft.world.item.Items.RED_DYE;
         case "Hit Particles" -> net.minecraft.world.item.Items.NETHER_STAR;
         case "Crystal Glow" -> net.minecraft.world.item.Items.END_CRYSTAL;
         case "Kill Effects" -> net.minecraft.world.item.Items.WITHER_SKELETON_SKULL;
         case "Mace Effects" -> net.minecraft.world.item.Items.MACE;
         case "Lunge Ring" -> net.minecraft.world.item.Items.TRIDENT;
         case "FPS" -> net.minecraft.world.item.Items.CLOCK;
         case "Durability Warning" -> net.minecraft.world.item.Items.NETHERITE_CHESTPLATE;
         case "Nametag in F5" -> net.minecraft.world.item.Items.NAME_TAG;
         case "Spotify" -> net.minecraft.world.item.Items.MUSIC_DISC_13;
         case "Crosshair Tweaks", "Crosshair Addons", "Crosshair" -> net.minecraft.world.item.Items.TARGET;
         case "Motion Blur" -> net.minecraft.world.item.Items.PHANTOM_MEMBRANE;
         case "Fast Items" -> net.minecraft.world.item.Items.RABBIT_FOOT;
         case "Item Scale" -> net.minecraft.world.item.Items.ITEM_FRAME;
         case "InvSee Summary" -> net.minecraft.world.item.Items.CHEST;
         case "Elytra Tweaks" -> net.minecraft.world.item.Items.ELYTRA;
         case "ht3ontop" -> net.minecraft.world.item.Items.COOKED_BEEF;
         case "Frame Monitor" -> net.minecraft.world.item.Items.CLOCK;
         case "Direction HUD" -> net.minecraft.world.item.Items.COMPASS;
         case "Inventory Tools" -> net.minecraft.world.item.Items.CHEST;
         case "Item Physics" -> net.minecraft.world.item.Items.FEATHER;
         case "Item Counter" -> net.minecraft.world.item.Items.HOPPER;
         case "Clear Background" -> net.minecraft.world.item.Items.GLASS;
         case "TNT Timer" -> net.minecraft.world.item.Items.TNT;
         case "Bad Optimizations" -> net.minecraft.world.item.Items.REDSTONE_TORCH;
         case "Auto Librarian" -> net.minecraft.world.item.Items.LECTERN;
         case "Drop Guard" -> net.minecraft.world.item.Items.DROPPER;
         default -> m.group().icon();
      };
      return new ItemStack(item);
   }

   /**
    * The module's own icon: the item that fits it, on a tile that looks the same for every module
    * (dark, with a faint accent tint), the same size and alignment everywhere.
    */
   static void iconTile(GuiGraphics ctx, Module m, int x, int y, int size, int accent) {
      rnd(ctx, x, y, size, size, MenuTheme.lerp(0xFF1E1E24, accent | 0xFF000000, 0.12F));
      // The same line icon the new menus use, tinted with a touch of the accent.
      Lab.begin(ctx);
      Lab.icon(LabIcons.module(m.name(), m.cat()), x + size / 2.0F, y + size / 2.0F, size * 0.6F, 1.6F,
         MenuTheme.lerp(0xFFE8EAF0, accent | 0xFF000000, 0.35F));
      Lab.end();
   }

   static void drawSwitch(GuiGraphics ctx, int x, int y, boolean on, int accent) {
      drawSwitch(ctx, x, y, on, accent, null);
   }

   /** A switch (26 x 14) whose knob slides and whose colour fades (key = what it belongs to). */
   static void drawSwitch(GuiGraphics ctx, int x, int y, boolean on, int accent, String key) {
      float t = key == null ? (on ? 1.0F : 0.0F) : ease("sw:" + key, on);
      t = t * t * (3.0F - 2.0F * t);
      MenuTheme.roundR(ctx, x, y, 26, 14, 7, MenuTheme.lerp(0xFF2A2A31, MenuTheme.lerp(accent | 0xFF000000, 0xFF000000, 0.3F), t));
      int kx = x + 2 + Math.round(12 * t);
      MenuTheme.roundR(ctx, kx, y + 3, 10, 10, 5, 0x40000000);
      MenuTheme.roundR(ctx, kx, y + 2, 10, 10, 5, MenuTheme.lerp(0xFF9A9AA6, 0xFFFFFFFF, t));
   }

   /** The menu's own button: a soft filled pill, no outline, the accent when the mouse is on it. */
   static void flatButton(GuiGraphics ctx, int x, int y, int w, int h, boolean hover, int accent) {
      rnd(ctx, x, y, w, h, hover ? AstraScreen.withAlpha(accent, 0xB0) : 0x1CFFFFFF);
   }

   // --- module list layout (section headings between categories) ----------------------------------

   private static final int HDR = 24;
   private int modTotal;

   /** Headings only on the plain Modules list (All, no search): PvP, HUD, Visuals, Player. */
   private static boolean headers() {
      return nav == Nav.MODULES && cat.equals("All") && query.isBlank();
   }

   /** Top of every card, from the top of the list (no scroll), with room for the headings; sets modTotal. */
   /** Heading a module sits under: its tab, or "New" while it is new. */
   private static String headKey(Module m) {
      return NewModules.isNew(m.name()) ? "New" : m.cat();
   }

   /** A small accent "NEW" pill after a new module's name. */
   private static void newTag(GuiGraphics ctx, Font font, int x, int y, int accent, Module m) {
      boolean locked = !com.astra.Plus.allowed(m.group(), m.name());
      if (!NewModules.isNew(m.name()) && !locked) {
         return;
      }

      String label = locked ? "ASTRA+" : "NEW";
      ctx.pose().pushMatrix();
      ctx.pose().translate(x, y);
      ctx.pose().scale(0.75F, 0.75F);
      int tw = font.width(label);
      rnd(ctx, 0, 0, tw + 6, 12, locked ? 0xE0D9A520 : AstraScreen.withAlpha(accent, 0xE0));
      ctx.drawString(font, label, 3, 2, 0xFFFFFFFF, false);
      ctx.pose().popMatrix();
   }

   private int[] moduleYs(List<Module> list, int cols) {
      int[] ys = new int[list.size()];
      boolean hd = cols == 1 && headers();
      int y = 0;
      String prev = null;
      for (int i = 0; i < ys.length; i++) {
         if (hd) {
            if (!headKey(list.get(i)).equals(prev)) {
               prev = headKey(list.get(i));
               y += i == 0 ? 0 : 6;
               y += HDR;
            }

            ys[i] = y;
            y += cardH() + gap();
         } else {
            ys[i] = i / cols * (cardH() + gap());
         }
      }

      this.modTotal = ys.length == 0 ? 0 : ys[ys.length - 1] + cardH();
      return ys;
   }

   /** Tab switch fade/slide: when the page changed. */
   private static long switchAt;
   private static String hoverKey;
   private static long hoverSince;

   private static float switchT() {
      float t = (System.nanoTime() - switchAt) / 220_000_000.0F;
      if (t >= 1.0F) {
         return 1.0F;
      }

      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   /** Game test: a module by name, and its hover text. */
   static List<net.minecraft.util.FormattedCharSequence> moduleTipForTest(Font font, String name) {
      return moduleTip(font, modules().stream().filter(m -> m.name().equals(name)).findFirst().orElseThrow(), MenuTheme.accent());
   }

   /** The hover explanation of a module: name, what it does (the long text from its page), and what a click does. */
   static List<net.minecraft.util.FormattedCharSequence> moduleTip(Font font, Module m, int accent) {
      List<net.minecraft.util.FormattedCharSequence> out = new ArrayList<>();
      out.add(Component.literal(m.name()).withStyle(s -> s.withBold(true).withColor(accent & 0xFFFFFF)).getVisualOrderText());
      String[] ex = EffectsPanel.explain(font, m.group());
      String text = ex[0].length() > m.desc().length() ? ex[0] : m.desc();
      if (!text.isEmpty()) {
         out.addAll(font.split(Component.literal(text), 220));
      }

      if (!ex[0].isEmpty() && !text.equals(m.desc()) && !m.desc().isEmpty()) {
         out.addAll(font.split(Component.literal(m.desc()).withStyle(ChatFormatting.GRAY), 220));
      }

      int n = Integer.parseInt(ex[1]);
      String how = m.toggles() ? "Click the switch to turn it on or off" : "Click to open";
      if (n > 1) {
         how += " · " + n + " settings inside";
      }

      out.add(net.minecraft.util.FormattedCharSequence.EMPTY);
      out.add(Component.literal(m.cat() + " · " + how).withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
      return out;
   }

   private void renderModules(GuiGraphics ctx, int mx, int my, int accent) {
      Font font = Minecraft.getInstance().font;
      this.heartHits.clear();
      this.updateScroll();
      List<Module> list = shownModules();
      if (list.isEmpty()) {
         ctx.drawCenteredString(font, "Nothing found", (this.contentX0() + this.fx1) / 2, this.contentY0() + 30, SUB);
         return;
      }

      this.shownScroll = GRID_GLIDE.follow(scroll);
      int cols = this.cols();
      int w = (this.gridRight() - this.contentX0() - (cols - 1) * gap()) / cols;
      int CARD_H = cardH();
      int[] ys = this.moduleYs(list, cols);
      boolean hd = cols == 1 && headers();
      int slide = Math.round(10 * (1.0F - switchT()));
      Group open = detail ? this.screen.currentGroup() : null;
      boolean anyHover = false;
      ctx.enableScissor(this.contentX0(), this.contentY0(), this.gridRight() + 8, this.fy1 - 10);
      for (int i = 0; i < list.size(); i++) {
         Module m = list.get(i);
         int x = this.contentX0() + (hd ? 0 : i % cols * (w + gap()));
         int y = this.contentY0() + ys[i] - this.shownScroll + slide;
         if (hd && (i == 0 || !headKey(list.get(i - 1)).equals(headKey(m))) && y - HDR + 18 >= this.contentY0() - 18 && y - HDR < this.fy1 - 10) {
            // Section heading: a small accent dot, the name, and a hairline.
            int hy = y - HDR + 4;
            String head = (headKey(m) + " modules").toUpperCase(Locale.ROOT);
            rnd(ctx, x + 2, hy + 3, 4, 4, accent);
            ctx.drawString(font, Component.literal(head).withStyle(ChatFormatting.BOLD), x + 11, hy + 1, 0xFFB8B8C4, false);
            int lx = x + 11 + font.width(Component.literal(head).withStyle(ChatFormatting.BOLD)) + 8;
            ctx.fill(lx, hy + 5, x + w, hy + 6, LINE);
         }

         if (y + CARD_H < this.contentY0() || y > this.fy1 - 10) {
            continue;
         }

         boolean on = m.toggles() && m.on().getAsBoolean();
         boolean hover = mx >= x && mx < x + w && my >= Math.max(y, this.contentY0()) && my < y + CARD_H && my < this.fy1 - 10;
         if (hover) {
            HoverSound.hover("module:" + m.name());
            anyHover = true;
            if (!m.name().equals(hoverKey)) {
               hoverKey = m.name();
               hoverSince = System.nanoTime();
            }

            if (System.nanoTime() - hoverSince > 250_000_000L) {
               ctx.setTooltipForNextFrame(font, moduleTip(font, m, accent), mx, my);
            }
         }

         float he = ease("card:" + m.name(), hover);
         float oe = ease("on:" + m.name(), on);
         rnd(ctx, x, y, w, CARD_H, MenuTheme.lerp(CARD, CARD_HOVER, he));
         float glow = pressGlow(m.name());
         if (glow > 0.0F) {
            rnd(ctx, x, y, w, CARD_H, AstraScreen.withAlpha(accent, (int)(70 * glow)));
         }

         if (oe > 0.0F) {
            // Active module: a faint pink wash and a thin pink edge.
            rnd(ctx, x, y, w, CARD_H, AstraScreen.withAlpha(accent, (int)(0x0E * oe)));
            line(ctx, x, y, w, CARD_H, AstraScreen.withAlpha(accent, (int)(0x6A * oe)));
         }

         boolean picked = open != null && m.name().equals(detailName);
         if (picked) {
            rnd(ctx, x, y, w, CARD_H, AstraScreen.withAlpha(accent, 0x22));
            line(ctx, x, y, w, CARD_H, AstraScreen.withAlpha(accent, 0xB0));
         }

         if (list()) {
            // List layout: icon, name and switch in one slim row; the description is a tooltip.
            iconTile(ctx, m, x + 8, y + (CARD_H - 20) / 2, 20, accent);
            // The NEW tag only when the name still fits next to it (the slim list beside an open page is narrow).
            // The heart takes room only when it is a favorite or the mouse is on the card (the list can be slim).
            // Room on the right: the switch (or the "›" of a page without one), and the heart before it.
            // A narrow list shows the heart on hover only for favorites, so the name doesn't shrink under the mouse.
            int right = m.toggles() ? 42 : 20;
            boolean showHeart = com.astra.ModuleFavorites.has(m.name()) || hover && w >= 150 || w > 220;
            int room = w - 36 - right - (showHeart ? 14 : 2);
            if (showHeart) {
               this.heart(ctx, m, x + w - right - 12, y + (CARD_H - 7) / 2, mx, my, accent);
            }
            boolean tag = (NewModules.isNew(m.name()) || !com.astra.Plus.allowed(m.group(), m.name())) && font.width(m.name()) + 40 <= room;
            String shortName = m.name();
            int nameRoom = room - (tag ? 26 : 0);
            int nw = font.width(shortName);
            if (nw > nameRoom && nw * 0.8F <= nameRoom) {
               // A bit too long: a little smaller instead of cut off.
               float k = nameRoom / (float)nw;
               com.astra.compat.Gui.push(ctx);
               com.astra.compat.Gui.translate(ctx, x + 36, y + CARD_H / 2.0F - 4.0F * k);
               com.astra.compat.Gui.scale(ctx, k, k);
               ctx.drawString(font, shortName, 0, 0, -1, false);
               com.astra.compat.Gui.pop(ctx);
            } else {
               if (nw > nameRoom) {
                  shortName = font.plainSubstrByWidth(shortName, nameRoom - font.width("…")) + "…";
               }

               ctx.drawString(font, shortName, x + 36, y + (CARD_H - 8) / 2, -1, false);
            }
            if (tag) {
               newTag(ctx, font, x + 36 + font.width(shortName) + 4, y + (CARD_H - 8) / 2 - 1, accent, m);
            }
            if (m.toggles()) {
               drawSwitch(ctx, x + w - 38, y + (CARD_H - 14) / 2, on, accent, m.name());
            } else {
               ctx.drawString(font, "›", x + w - 16, y + (CARD_H - 8) / 2, hover ? -1 : SUB, false);
            }

            continue;
         }

         iconTile(ctx, m, x + 12, y + (CARD_H - 32) / 2, 32, accent);
         this.heart(ctx, m, x + w - 13, y + CARD_H - 11, mx, my, accent);
         ctx.drawString(font, Component.literal(m.name()).withStyle(ChatFormatting.BOLD), x + 56, y + 16, -1, false);
         newTag(ctx, font, x + 56 + font.width(Component.literal(m.name()).withStyle(ChatFormatting.BOLD)) + 5, y + 15, accent, m);
         ctx.drawString(font, font.plainSubstrByWidth(m.desc(), w - 56 - 54), x + 56, y + 31, SUB, false);
         if (m.toggles()) {
            drawSwitch(ctx, x + w - 40, y + (CARD_H - 14) / 2, on, accent, m.name());
         } else {
            ctx.drawString(font, "›", x + w - 20, y + (CARD_H - 8) / 2, hover ? -1 : SUB, false);
         }
      }

      ctx.disableScissor();
      if (!anyHover) {
         hoverKey = null;
      }

      if (this.maxScroll > 0) {
         int viewH = this.fy1 - 10 - this.contentY0();
         int barH = Math.max(16, viewH * viewH / (viewH + this.maxScroll));
         int barY = this.contentY0() + (int)((viewH - barH) * (this.shownScroll / (double)this.maxScroll));
         boolean hot = this.draggingBar || mx >= this.gridRight() && mx < this.gridRight() + 8 && my >= this.contentY0() && my < this.fy1 - 10;
         rnd(ctx, this.gridRight() + 3, barY, 2, barH, hot ? 0x80FFFFFF : 0x30FFFFFF);
      }
   }

   private void renderWardrobe(GuiGraphics ctx, int mx, int my, double time) {
      if (this.wardrobePage != null) {
         this.wardrobePage.render(ctx, mx, my, time);
      }
   }

   // --- input ---------------------------------------------------------------------------------

   boolean click(double mx, double my) {
      if (Lab.on()) {
         for (int i = this.labHits.size() - 1; i >= 0; i--) {
            LHit h = this.labHits.get(i);
            if (h.in(mx, my)) {
               if (h.key() != null) {
                  Lab.press(h.key());
               }

               h.run().run();
               if (Minecraft.getInstance().screen == this.screen) {
                  this.screen.playClickSound();
                  if (h.reinit()) {
                     this.screen.reinit();
                  }
               }

               return true;
            }
         }

         if (labSortOpen) {
            labSortOpen = false;
            return true;
         }
      }

      if (nav == Nav.WARDROBE && !detail && this.wardrobePage != null && this.wardrobePage.click(mx, my)) {
         if (Minecraft.getInstance().screen == this.screen) {
            this.screen.playClickSound();
            this.screen.reinit();
         }

         return true;
      }

      if (!Lab.on() && this.showsGrid() && my >= this.contentY0() && my < this.fy1 - 10) {
         for (Hit h : this.heartHits) {
            if (h.in(mx, my)) {
               h.run().run();
               this.screen.playClickSound();
               return true;
            }
         }
      }

      for (Hit h : this.hits) {
         if (h.in(mx, my)) {
            h.run().run();
            if (Minecraft.getInstance().screen == this.screen) {
               this.screen.playClickSound();
               this.screen.reinit();
            }

            return true;
         }
      }

      if (!Lab.on() && this.showsGrid() && this.maxScroll > 0 && mx >= this.gridRight() && mx < this.gridRight() + 8 && my >= this.contentY0() && my < this.fy1 - 10) {
         this.draggingBar = true;
         this.drag(mx, my);
         return true;
      }

      if (!Lab.on() && this.showsGrid() && mx < this.gridRight() && this.clickModule(mx, my)) {
         this.screen.playClickSound();
         this.screen.reinit();
         return true;
      }

      return false;
   }

   /** Dragging the module list's scrollbar. */
   private boolean draggingBar;

   boolean drag(double mx, double my) {
      if (labDrag >= 0.0F) {
         labScrollTarget = labScroll = Math.max(0.0F, Math.min(1.0F, ((float)my - labDrag - labTrackY) / Math.max(1.0F, labTrackH - labBarH))) * labScrollMax;
         return true;
      }

      if (!this.draggingBar) {
         return false;
      }

      int viewH = this.fy1 - 10 - this.contentY0();
      int barH = Math.max(16, viewH * viewH / (viewH + this.maxScroll));
      double t = (my - this.contentY0() - barH / 2.0) / Math.max(1, viewH - barH);
      scroll = (int)Math.round(Math.max(0.0, Math.min(1.0, t)) * this.maxScroll);
      return true;
   }

   void release() {
      this.draggingBar = false;
      labDrag = -1.0F;
   }

   /** True when the mouse is over the module cards next to an open drawer (they scroll on their own). */
   boolean overGrid(double mx) {
      return this.showsGrid() && detail && mx < this.gridRight() + 8;
   }

   boolean scroll(double mx, double my, double v) {
      if (overLookTabs(mx, my)) {
         scrollLookTabs(0.0, v);
         return true;
      }

      if (Lab.on() && grid() && !detail) {
         if (!labSortOpen) {
            labScrollTarget = Math.max(0.0F, Math.min(labScrollMax, labScrollTarget - (float)v * 44.0F));
         }

         return true;
      }

      if (nav == Nav.WARDROBE && !detail && this.wardrobePage != null) {
         return this.wardrobePage.scroll(v);
      }

      if (grid() && (!detail || this.overGrid(mx))) {
         scroll = Math.max(0, Math.min(this.maxScroll, scroll - (int)Math.signum(v) * 26));
         return true;
      }

      if (!this.groupPage() && this.maxScroll > 0) {
         scroll = Math.max(0, Math.min(this.maxScroll, scroll - (int)Math.signum(v) * 26));
         this.screen.reinit();
         return true;
      }

      return false;
   }

   /** Typing in the search field keeps focus through the menu's re-inits. */
   void focusSearch() {
      if (this.search != null) {
         this.search.setFocused(true);
         this.screen.setFocused(this.search);
      }
   }

   // --- Glass and Graphite (the new menus) ---------------------------------------------------------

   /** Height of the top bar above the content panel in the new menus. */
   static final int LAB_NAV = 40;
   /** Room between the window's edge and its two panels. */
   private static final float LAB_P = 6.0F;
   private static final String[] LAB_SORTS = {"Recommended", "Name A–Z", "Name Z–A", "Enabled first"};

   /** A click area of the new menus; key gets the press animation, reinit lays the screen out again. */
   private record LHit(float x, float y, float w, float h, String key, boolean reinit, Runnable run) {
      boolean in(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private final List<LHit> labHits = new ArrayList<>();
   private static int labSort;
   private static boolean labSortOpen;
   private static float labScroll;
   private static float labScrollTarget;
   private static float labScrollMax;
   private static float labDrag = -1.0F;
   private static float labTrackY;
   private static float labTrackH;
   private static float labBarH;

   private void labHit(float x, float y, float w, float h, String key, Runnable run) {
      this.labHits.add(new LHit(x, y, w, h, key, true, run));
   }

   private static boolean over(int mx, int my, float x, float y, float w, float h) {
      return !labSortOpen && labDrag < 0.0F && mx >= x && my >= y && mx < x + w && my < y + h;
   }

   private void labPanel(float x, float y, float w, float h, float r) {
      Design d = Lab.d();
      Lab.shadow(x, y + (d.seeThrough ? 0.0F : 2.0F), w, h, r, 9.0F, d.softShadow, d.seeThrough);
      Lab.rect(x, y, w, h, r, d.panel, d.panelLow);
      Lab.border(x, y, w, h, r, 1.0F, d.panelLine, d.panelLineLow);
   }

   /** The window and its two panels (top bar and page). */
   private void labBackground(GuiGraphics ctx) {
      Design d = Lab.d();
      float open = Lab.anim("lab:open", 1.0F, 11.0F);
      float wx = this.fx0;
      float wy = this.fy0 - LAB_NAV;
      float ww = this.fx1 - this.fx0;
      float wh = this.fy1 - wy;
      Lab.begin(ctx);
      Lab.alpha(open);
      float r = d.windowRadius * 0.5F;
      Lab.shadow(wx, wy + (d.seeThrough ? 0.0F : 7.0F), ww, wh, r, 30.0F, d.shadow, d.seeThrough);
      Lab.rect(wx, wy, ww, wh, r, d.window, d.windowLow);
      Lab.border(wx, wy, ww, wh, r, 1.0F, d.windowLine, d.windowLineLow);
      this.labPanel(wx + LAB_P, wy + LAB_P, ww - 2.0F * LAB_P, LAB_NAV - LAB_P - 4.0F, d.panelRadius * 0.5F);
      this.labPanel(wx + LAB_P, this.fy0, ww - 2.0F * LAB_P, this.fy1 - this.fy0 - LAB_P, d.panelRadius * 0.5F);
      Lab.end();
   }

   /** A round or pill button: lights up on hover and gives a little when pressed. */
   private static void labButton(String key, float x, float y, float w, float h, int mx, int my) {
      Design d = Lab.d();
      float hover = Lab.anim("btn:" + key, over(mx, my, x, y, w, h) ? 1.0F : 0.0F, 14.0F);
      float in = Lab.pressed(key) * 1.2F;
      float r = (h - 2.0F * in) / 2.0F;
      Lab.rect(x + in, y + in, w - 2.0F * in, h - 2.0F * in, r, Lab.mix(d.control, d.cardHover, hover));
      Lab.border(x + in, y + in, w - 2.0F * in, h - 2.0F * in, r, 1.0F, Lab.mix(d.controlLine, d.muted, hover * 0.35F), d.controlLine);
   }

   /** The highlight behind the chosen tab; it glides to its new place. */
   private static void labSelection(String key, float origin, float x, float y, float w, float h, float r) {
      Design d = Lab.d();
      float ax = origin + Lab.anim(key + "X", x - origin, 18.0F);
      float aw = Lab.anim(key + "W", w, 18.0F);
      Lab.shadow(ax, y + 1.0F, aw, h, r, 5.0F, d.softShadow, d.seeThrough);
      Lab.rect(ax, y, aw, h, r, d.selected, d.selectedLow);
      Lab.border(ax, y, aw, h, r, 1.0F, d.selectedLine, Lab.mix(d.selectedLine, d.selectedLow, 0.6F));
   }

   /** Top bar: logo, the pages in the middle, Edit HUD and close on the right. */
   private void labNav(GuiGraphics ctx, int mx, int my) {
      Design d = Lab.d();
      float nx = this.fx0 + LAB_P;
      float ny = this.fy0 - LAB_NAV + LAB_P;
      float nw = this.fx1 - this.fx0 - 2.0F * LAB_P;
      float nh = LAB_NAV - LAB_P - 4.0F;
      float cy = ny + nh / 2.0F;
      float ih = nh - 7.0F;
      float r = Math.min(d.navRadius * 0.5F, ih / 2.0F);
      Lab.begin(ctx);
      Lab.alpha(Lab.anim("lab:open", 1.0F, 11.0F));
      Lab.logo(nx + 7.0F + 7.5F, cy, 15.0F, d.accent);
      float left = nx + 7.0F + 15.0F + 10.0F;
      float right = nx + nw - 3.5F - ih;
      labButton("close", right, cy - ih / 2.0F, ih, ih, mx, my);
      Lab.icon(Icon.CLOSE, right + ih / 2.0F, cy, 9.5F, d.iconStroke, d.text);
      this.labHit(right, cy - ih / 2.0F, ih, ih, "close", this.screen::onClose);
      String eh = "Edit HUD";
      float ew = 9.0F + 8.5F + 4.5F + Lab.width(Lab.MEDIUM, 8.0F, eh) + 10.0F;
      if (nw >= 430.0F) {
         right -= 4.0F + ew;
         labButton("edithud", right, cy - ih / 2.0F, ew, ih, mx, my);
         Lab.icon(Icon.MONITOR, right + 9.0F + 4.25F, cy, 8.5F, d.iconStroke, d.text);
         Lab.text(Lab.MEDIUM, 8.0F, eh, right + 9.0F + 8.5F + 4.5F, cy, d.text);
         this.labHit(right, cy - ih / 2.0F, ew, ih, "edithud", () -> Minecraft.getInstance().setScreen(new HudEditorScreen(this.screen)));
      }

      List<Nav> navs = navs();
      float size = 8.5F;
      float pad = 9.0F;
      float icon = 8.5F;
      boolean icons = true;
      float gap = d.navGap * 0.5F;
      float room = right - 8.0F - left;
      float[] ws = new float[navs.size()];
      for (int pass = 0; pass < 3; pass++) {
         float total = -gap;
         for (int i = 0; i < ws.length; i++) {
            ws[i] = 2.0F * pad + (icons ? icon + 4.0F : 0.0F) + Lab.width(Lab.SEMIBOLD, size, navs.get(i).label);
            total += ws[i] + gap;
         }

         if (total <= room) {
            break;
         }

         if (pass == 0) {
            icons = false;
         } else {
            size = 7.5F;
            pad = 5.5F;
         }
      }

      float total = -gap;
      for (float w : ws) {
         total += w + gap;
      }

      float start = Math.max(left, Math.min(nx + (nw - total) / 2.0F, right - 8.0F - total));
      float[] xs = new float[ws.length];
      for (int i = 0; i < xs.length; i++) {
         xs[i] = i == 0 ? start : xs[i - 1] + ws[i - 1] + gap;
      }

      int sel = navs.indexOf(nav);
      if (sel >= 0) {
         labSelection("lab:nav", start, xs[sel], cy - ih / 2.0F, ws[sel], ih, r);
      }

      for (int i = 0; i < xs.length; i++) {
         Nav n = navs.get(i);
         boolean active = i == sel;
         boolean hover = over(mx, my, xs[i], cy - ih / 2.0F, ws[i], ih);
         if (hover) {
            HoverSound.hover("labnav:" + n.label);
         }

         float glow = Lab.anim("lab:nav" + i, active ? 1.0F : 0.0F, 14.0F);
         int idle = Lab.mix(d.muted, d.text, Lab.anim("lab:navh" + i, hover ? 1.0F : 0.0F, 14.0F));
         int color = Lab.mix(idle, d.selectedText, glow);
         float tx = xs[i] + pad;
         if (icons) {
            Lab.icon(n == Nav.ADDON ? Icon.CUBE : LabIcons.page(n.label), tx + icon / 2.0F, cy, icon, active ? d.iconStroke + 0.3F : d.iconStroke, color);
            tx += icon + 4.0F;
         }

         Lab.text(active ? Lab.SEMIBOLD : Lab.MEDIUM, size, n.label, tx, cy, color);
         this.labHit(xs[i], cy - ih / 2.0F, ws[i], ih, null, () -> this.go(n));
         tourSet(TOUR_NAV[n.ordinal()], xs[i], cy - ih / 2.0F, ws[i], ih);
      }

      Lab.end();
   }

   /** Categories of the Modules page (Performance gets a tab too). */
   private static List<String> labCats() {
      List<String> c = new ArrayList<>(java.util.Arrays.asList(CATS));
      c.add("Performance");
      return c;
   }

   private static List<Module> labSorted(List<Module> list) {
      java.util.Comparator<Module> byName = java.util.Comparator.comparing(m -> m.name().toLowerCase(Locale.ROOT));
      return switch (labSort) {
         case 1 -> list.stream().sorted(byName).toList();
         case 2 -> list.stream().sorted(byName.reversed()).toList();
         case 3 -> list.stream().sorted(java.util.Comparator.<Module>comparingInt(m -> m.toggles() && m.on().getAsBoolean() ? 0 : 1).thenComparing(byName)).toList();
         default -> list;
      };
   }

   /** Modules, Looks and Effects: title, sort, category tabs, search and the cards. */
   private void labModules(GuiGraphics ctx, int mx, int my) {
      Design d = Lab.d();
      float px0 = this.fx0 + LAB_P;
      float pw = this.fx1 - this.fx0 - 2.0F * LAB_P;
      float ph = this.fy1 - this.fy0 - LAB_P;
      float pad = pw >= 420.0F ? 14.0F : 9.0F;
      float left = px0 + pad;
      float inner = pw - 2.0F * pad;
      float cyT = this.fy0 + pad + 6.0F;
      Lab.begin(ctx);
      Lab.alpha(Lab.anim("lab:open", 1.0F, 11.0F));
      Lab.text(Lab.BOLD, 15.0F, nav.label, left, cyT, d.text);
      // Sort.
      float sw = Math.min(86.0F, inner * 0.3F);
      float sh = 19.0F;
      float sx = left + inner - sw;
      float sy = cyT - sh / 2.0F;
      float sortHover = Lab.anim("lab:sort", over(mx, my, sx, sy, sw, sh) || labSortOpen ? 1.0F : 0.0F, 14.0F);
      float sr = Math.min(d.rowRadius * 0.4F, sh / 2.0F);
      Lab.rect(sx, sy, sw, sh, sr, Lab.mix(d.control, d.cardHover, sortHover));
      Lab.border(sx, sy, sw, sh, sr, 1.0F, d.controlLine, d.controlLine);
      Lab.text(Lab.MEDIUM, 7.5F, Lab.fit(Lab.MEDIUM, 7.5F, LAB_SORTS[labSort], sw - 22.0F), sx + 7.0F, cyT, d.text);
      Lab.icon(Icon.CHEVRON, sx + sw - 9.5F, cyT, 8.5F, 2.0F, d.muted);
      this.labHits.add(new LHit(sx, sy, sw, sh, null, false, () -> labSortOpen = !labSortOpen));
      // Category tabs and search.
      float rowY = cyT + 16.0F;
      float rowH = 25.0F;
      float barW = 0.0F;
      if (nav == Nav.MODULES && this.search != null) {
         barW = this.labCategories(left, rowY, rowH, inner, mx, my);
      }

      if (barW > inner - 90.0F) {
         // The tabs take the whole row: the search goes on its own row.
         rowY += rowH + 6.0F;
         barW = -6.0F;
      }

      this.labSearch(left + barW + 6.0F, rowY, inner - barW - 6.0F, rowH, mx, my);
      float listY = rowY + rowH + 7.0F;
      float listH = this.fy0 + ph - 3.0F - listY;
      tourSet(TOUR_CARDS, left, listY, inner, listH - 4.0F);
      this.labCards(left, listY, inner, listH, px0, pw, mx, my);
      this.labScrollbar(px0 + pw - pad / 2.0F - 1.5F, listY, listH - 6.0F, mx, my);
      if (labSortOpen) {
         this.labSortList(sx, sy + sh + 3.0F, sw, mx, my);
      }

      Lab.end();
   }

   private float labCategories(float x, float y, float h, float inner, int mx, int my) {
      Design d = Lab.d();
      List<String> cats = labCats();
      float size = 8.0F;
      float itemPad = 7.5F;
      float icon = 8.5F;
      boolean icons = true;
      float inset = 2.5F;
      float[] ws = new float[cats.size()];
      float max = inner * 0.66F;
      float w = 0.0F;
      for (int pass = 0; pass < 4; pass++) {
         w = 2.0F * inset - 1.0F;
         for (int i = 0; i < ws.length; i++) {
            ws[i] = 2.0F * itemPad + (icons ? icon + 3.5F : 0.0F) + Lab.width(Lab.MEDIUM, size, cats.get(i));
            w += ws[i] + 1.0F;
         }

         if (w <= max || pass == 1 && w <= inner) {
            break;
         }

         if (pass == 0) {
            icons = false;
         } else if (pass == 2) {
            size = 7.0F;
            itemPad = 5.0F;
         }
      }

      float r = d.rowRadius * 0.5F;
      float cy = y + h / 2.0F;
      Lab.rect(x, y, w, h, r, d.control);
      Lab.border(x, y, w, h, r, 1.0F, d.controlLine, d.controlLine);
      float[] xs = new float[ws.length];
      float pen = x + inset;
      int sel = Math.max(0, cats.indexOf(cat));
      for (int i = 0; i < ws.length; i++) {
         xs[i] = pen;
         pen += ws[i] + 1.0F;
      }

      labSelection("lab:cat", x, xs[sel], y + inset, ws[sel], h - 2.0F * inset, Math.max(r - inset, 1.5F));
      for (int i = 0; i < ws.length; i++) {
         String c = cats.get(i);
         boolean hover = over(mx, my, xs[i], y, ws[i], h);
         int idle = Lab.mix(d.muted, d.text, Lab.anim("lab:cath" + c, hover ? 1.0F : 0.0F, 14.0F));
         int color = Lab.mix(idle, d.selectedText, Lab.anim("lab:cat" + c, i == sel ? 1.0F : 0.0F, 14.0F));
         float tx = xs[i] + itemPad;
         if (icons) {
            Lab.icon(LabIcons.category(c), tx + icon / 2.0F, cy, icon, d.iconStroke, color);
            tx += icon + 3.5F;
         }

         Lab.text(Lab.MEDIUM, size, c, tx, cy, color);
         this.labHit(xs[i], y, ws[i], h, null, () -> {
            cat = c;
            labScroll = labScrollTarget = 0.0F;
         });
      }

      return w;
   }

   private void labSearch(float x, float y, float w, float h, int mx, int my) {
      tourSet(TOUR_SEARCH, x, y, w, h);
      Design d = Lab.d();
      boolean focused = this.search != null && this.search.isFocused();
      float focus = Lab.anim("lab:search", focused ? 1.0F : 0.0F, 14.0F);
      float cy = y + h / 2.0F;
      float r = d.rowRadius * 0.5F;
      int edge = Lab.mix(d.controlLine, d.accent, focus * 0.7F);
      Lab.rect(x, y, w, h, r, Lab.mix(d.control, d.cardHover, Math.max(focus, over(mx, my, x, y, w, h) ? 0.5F : 0.0F)));
      Lab.border(x, y, w, h, r, 1.0F, edge, edge);
      this.labHits.add(new LHit(x, y, w, h, null, false, this::focusSearch));
      Lab.icon(Icon.SEARCH, x + 12.0F, cy, 9.5F, d.iconStroke, Lab.mix(d.muted, d.text, focus));
      float tx = x + 22.0F;
      float room = w - 22.0F - 20.0F;
      float end = tx;
      if (query.isEmpty()) {
         String hint = "Search " + (nav == Nav.MODULES ? "everything" : nav.label.toLowerCase(Locale.ROOT)) + "...";
         Lab.text(Lab.MEDIUM, 8.0F, Lab.fit(Lab.MEDIUM, 8.0F, hint, room), tx, cy, d.muted);
      } else {
         String shown = query;
         while (shown.length() > 1 && Lab.width(Lab.MEDIUM, 8.0F, shown) > room) {
            shown = shown.substring(1);
         }

         end = Lab.text(Lab.MEDIUM, 8.0F, shown, tx, cy, d.text);
         float clearX = x + w - 18.0F;
         Lab.icon(Icon.CLOSE, clearX + 7.0F, cy, 8.0F, 2.0F, over(mx, my, clearX, y, 14.0F, h) ? d.text : d.muted);
         this.labHits.add(new LHit(clearX, y, 14.0F, h, null, false, () -> {
            if (this.search != null) {
               this.search.setValue("");
            }

            query = "";
         }));
      }

      if (focused && System.currentTimeMillis() / 530L % 2L == 0L) {
         Lab.rect(end + 0.5F, cy - 5.0F, Math.max(Lab.px(), 0.75F), 10.0F, 0.0F, d.accent);
      }
   }

   private void labCards(float x, float y, float w, float h, float clipX, float clipW, int mx, int my) {
      Design d = Lab.d();
      List<Module> list = labSorted(shownModules());
      int cols = w >= 430.0F ? 3 : w >= 250.0F ? 2 : 1;
      float gap = 7.0F;
      float cardH = 40.0F;
      float cardW = (w - (cols - 1) * gap) / cols;
      int rows = (list.size() + cols - 1) / cols;
      labScrollMax = Math.max(0.0F, rows * (cardH + gap) - gap + 8.0F - h);
      labScrollTarget = Math.max(0.0F, Math.min(labScrollMax, labScrollTarget));
      labScroll += (labScrollTarget - labScroll) * (1.0F - (float)Math.exp(-Lab.dt * 16.0F));
      if (Math.abs(labScrollTarget - labScroll) < 0.2F) {
         labScroll = labScrollTarget;
      }

      Lab.clip(clipX, y - 2.0F, clipW, h + 2.0F);
      boolean inList = my >= y && my < y + h;
      for (int i = 0; i < list.size(); i++) {
         float cx = x + i % cols * (cardW + gap);
         float cy = y + i / cols * (cardH + gap) - labScroll;
         if (cy + cardH < y || cy > y + h) {
            continue;
         }

         Module m = list.get(i);
         float top = Math.max(cy, y);
         float bottom = Math.min(cy + cardH, y + h);
         this.labCard(m, cx, cy, cardW, cardH, inList, mx, my);
         this.labHit(cx, top, cardW, bottom - top, "card:" + m.name(), () -> this.labOpen(m));
         boolean allowed = com.astra.Plus.allowed(m.group(), m.name());
         if (allowed && m.toggles()) {
            this.labHit(cx + cardW - 46.0F, top, 46.0F, bottom - top, "card:" + m.name(), () -> {
               m.set().accept(!m.on().getAsBoolean());
               save();
            });
         }

         if (inList && over(mx, my, cx, cy, cardW, cardH) || com.astra.ModuleFavorites.has(m.name())) {
            float hx = cx + cardW - (m.toggles() ? 46.0F : 12.0F) - 12.0F;
            // Only where the heart is inside the list (a card half scrolled out left it hanging over the footer).
            float hy0 = Math.max(cy + 4.0F, y);
            float hy1 = Math.min(cy + 16.0F, y + h);
            if (hy1 > hy0) {
               this.labHit(hx - 2.0F, hy0, 14.0F, hy1 - hy0, null, () -> com.astra.ModuleFavorites.toggle(m.name()));
            }
         }
      }

      Lab.unclip();
      if (list.isEmpty()) {
         String none = "Nothing found";
         Lab.text(Lab.SEMIBOLD, 9.5F, none, x + (w - Lab.width(Lab.SEMIBOLD, 9.5F, none)) / 2.0F, y + 50.0F, d.text);
         String hint = cat.equals("Favorites") && query.isEmpty() ? "Click the heart on a module to keep it here" : "Try another word or category";
         Lab.text(Lab.MEDIUM, 8.0F, hint, x + (w - Lab.width(Lab.MEDIUM, 8.0F, hint)) / 2.0F, y + 64.0F, d.muted);
      }
   }

   private void labCard(Module m, float x, float y, float w, float h, boolean inList, int mx, int my) {
      Design d = Lab.d();
      String k = m.name();
      boolean hovered = inList && over(mx, my, x, y, w, h);
      if (hovered) {
         HoverSound.hover("labcard:" + k);
      }

      boolean allowed = com.astra.Plus.allowed(m.group(), m.name());
      float hover = Lab.anim("lab:card" + k, hovered ? 1.0F : 0.0F, 14.0F);
      float on = Lab.anim("lab:on" + k, m.toggles() && m.on().getAsBoolean() ? 1.0F : 0.0F, 14.0F);
      float in = Lab.pressed("card:" + k) * 1.6F;
      x += in;
      y += in;
      w -= 2.0F * in;
      h -= 2.0F * in;
      float r = d.cardRadius * 0.5F;
      float cy = y + h / 2.0F;
      int top = Lab.mix(d.card, d.cardHover, hover);
      int bottom = Lab.mix(d.cardLow, d.cardHover, hover);
      int edge = d.cardLine;
      int edgeLow = d.cardLineLow;
      if (d.cardOn != 0) {
         top = Lab.mix(top, d.cardOn, on);
         bottom = Lab.mix(bottom, d.cardOnLow, on);
         edge = Lab.mix(edge, d.cardOnLine, on);
         edgeLow = Lab.mix(edgeLow, d.cardOnLine, on * 0.6F);
      }

      Lab.shadow(x, y + (d.seeThrough ? 0.0F : 1.5F), w, h, r, 6.0F, d.softShadow, d.seeThrough);
      Lab.rect(x, y, w, h, r, top, bottom);
      Lab.border(x, y, w, h, r, 1.0F, Lab.mix(edge, d.muted, hover * 0.3F), Lab.mix(edgeLow, d.muted, hover * 0.3F));
      float well = Math.min(26.0F, h - 12.0F);
      float wellX = x + 8.0F;
      float wellY = cy - well / 2.0F;
      float wr = Math.min(d.wellRadius * 0.5F, well / 2.0F);
      Lab.rect(wellX, wellY, well, well, wr, Lab.mix(d.wellFill, d.wellOn, on));
      Lab.border(wellX, wellY, well, well, wr, 1.0F, d.wellLine, d.wellLine);
      Lab.icon(LabIcons.module(m.name(), m.cat()), wellX + well / 2.0F, cy, 11.5F, d.iconStroke, Lab.mix(d.wellIcon, d.wellOnIcon, on));
      boolean fav = com.astra.ModuleFavorites.has(m.name());
      float right = x + w - 8.0F - (m.toggles() || !allowed ? 30.0F : 0.0F) - (hovered || fav ? 16.0F : 0.0F);
      float tx = wellX + well + 7.0F;
      String title = Lab.fit(Lab.MEDIUM, 9.0F, m.name(), right - tx);
      float end = Lab.text(Lab.MEDIUM, 9.0F, title, tx, cy - 4.5F, d.text);
      Lab.text(Lab.MEDIUM, 6.8F, Lab.fit(Lab.MEDIUM, 6.8F, m.desc(), right - tx), tx, cy + 6.0F, d.muted);
      if (NewModules.isNew(m.name()) && end + 26.0F < right) {
         Lab.rect(end + 4.0F, cy - 9.0F, 20.0F, 9.0F, 4.5F, Lab.fade(d.accent, 0.22F));
         Lab.text(Lab.SEMIBOLD, 5.8F, "NEW", end + 6.5F, cy - 4.5F, d.accent);
      }

      if (hovered || fav) {
         float hx = x + w - (m.toggles() || !allowed ? 46.0F : 12.0F) - 12.0F + 5.0F;
         Lab.icon(Icon.HEART, hx, y + 10.0F, 8.5F, fav ? 2.6F : d.iconStroke, fav ? 0xFFFF6F8E : d.muted);
      }

      if (!allowed) {
         Lab.icon(Icon.LOCK, x + w - 8.0F - 11.5F, cy, 10.0F, d.iconStroke, d.muted);
      } else if (m.toggles()) {
         labSwitch(x + w - 8.0F - 23.0F, cy, on);
      }
   }

   private static void labSwitch(float x, float cy, float on) {
      Design d = Lab.d();
      float w = d.switchW * 0.5F;
      float h = d.switchH * 0.5F;
      float y = cy - h / 2.0F;
      float inset = 2.0F;
      float knob = h - 2.0F * inset;
      Lab.rect(x, y, w, h, h / 2.0F, Lab.mix(d.trackOff, d.trackOn, on));
      Lab.rect(x + inset + (w - 2.0F * inset - knob) * on, y + inset, knob, knob, knob / 2.0F, Lab.mix(d.knobOff, d.knobOn, on));
   }

   /** A card was clicked: its module's page opens. */
   private void labOpen(Module m) {
      if (!com.astra.Plus.allowed(m.group(), m.name())) {
         com.astra.Plus.nudge();
         this.screen.openGroup(Group.VIP);
         return;
      }

      openedModule = m.name();
      NewModules.markSeen(m.name());
      if (nav == Nav.LOOKS) {
         lastLook = m.name();
      } else if (nav == Nav.EFFECTS) {
         lastEffect = m.name();
      } else if (nav == Nav.MODULES) {
         lastModule = m.name();
      }

      prepare(m);
      this.screen.rebuild();
      this.screen.openGroup(m.group());
   }

   private void labScrollbar(float x, float y, float h, int mx, int my) {
      if (labScrollMax <= 0.0F) {
         return;
      }

      Design d = Lab.d();
      float w = 3.0F;
      labTrackY = y;
      labTrackH = h;
      labBarH = Math.max(24.0F, h * h / (h + labScrollMax));
      float barY = y + (h - labBarH) * labScroll / labScrollMax;
      boolean hot = labDrag >= 0.0F || over(mx, my, x - 4.0F, y, w + 8.0F, h);
      Lab.rect(x, y, w, h, w / 2.0F, Lab.fade(d.controlLine, 0.6F));
      Lab.rect(x, barY, w, labBarH, w / 2.0F, Lab.mix(Lab.fade(d.muted, 0.6F), d.text, Lab.anim("lab:bar", hot ? 1.0F : 0.0F, 14.0F) * 0.7F));
      this.labHits.add(new LHit(x - 4.0F, y, w + 8.0F, h, null, false, () -> {
         float m = (float)this.mouseY();
         labDrag = m >= barY && m <= barY + labBarH ? m - barY : labBarH / 2.0F;
      }));
   }

   private double mouseY() {
      Minecraft mc = Minecraft.getInstance();
      return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
   }

   private void labSortList(float x, float y, float w, int mx, int my) {
      Design d = Lab.d();
      float rowH = 17.0F;
      float inset = 3.0F;
      float lw = Math.max(w, 92.0F);
      float h = rowH * LAB_SORTS.length + 2.0F * inset;
      float r = Math.min(7.0F, d.rowRadius * 0.5F);
      x += w - lw;
      int fill = d.seeThrough ? 0xF2182033 : d.cardLow;
      Lab.shadow(x, y + 3.0F, lw, h, r, 12.0F, d.shadow, false);
      Lab.rect(x, y, lw, h, r, fill);
      Lab.border(x, y, lw, h, r, 1.0F, d.cardLine, d.cardLineLow);
      // The open list takes every click (a click outside closes it).
      this.labHits.add(new LHit(-10000.0F, -10000.0F, 20000.0F, 20000.0F, null, false, () -> labSortOpen = false));
      for (int i = 0; i < LAB_SORTS.length; i++) {
         float ry = y + inset + i * rowH;
         float cy = ry + rowH / 2.0F;
         if (mx >= x && mx < x + lw && my >= ry && my < ry + rowH) {
            Lab.rect(x + inset, ry, lw - 2.0F * inset, rowH, Math.max(r - inset, 1.5F), Lab.fade(d.muted, 0.18F));
         }

         Lab.text(Lab.MEDIUM, 7.5F, LAB_SORTS[i], x + inset + 6.0F, cy, d.text);
         if (i == labSort) {
            Lab.icon(Icon.CHECK, x + lw - inset - 9.0F, cy, 8.0F, 2.2F, d.accent);
         }

         int pick = i;
         this.labHits.add(new LHit(x, ry, lw, rowH, null, false, () -> {
            labSort = pick;
            labSortOpen = false;
            labScroll = labScrollTarget = 0.0F;
         }));
      }
   }

   /** Settings and Design: the sections in a list on the left; the one you are reading lights up. */
   private static final int RAIL = 108;

   private boolean labRail() {
      return Lab.on() && !this.groupPage() && (nav == Nav.SETTINGS || nav == Nav.DESIGN) && this.fx1 - this.fx0 >= 380;
   }

   private int settingsX0() {
      return this.contentX0() + (this.labRail() ? RAIL : 0);
   }

   private static String title(String upper) {
      StringBuilder b = new StringBuilder();
      boolean start = true;
      for (char ch : upper.toCharArray()) {
         b.append(start ? ch : Character.toLowerCase(ch));
         start = ch == ' ';
      }

      return b.toString().replace("Hud", "HUD");
   }

   private static Icon sectionIcon(String t) {
      return switch (t) {
         case "GENERAL" -> Icon.SLIDERS;
         case "FEATURES" -> Icon.STAR;
         case "CHAT" -> Icon.CHAT;
         case "NOTIFICATIONS" -> Icon.BELL;
         case "ABOUT" -> Icon.GLOBE;
         case "STYLES" -> Icon.PALETTE;
         case "PRESETS" -> Icon.FOLDER;
         case "THEME" -> Icon.SUN;
         case "MENU" -> Icon.GRID;
         case "PAUSE MENU" -> Icon.CLOCK;
         default -> Icon.MONITOR;
      };
   }

   private void labRail(GuiGraphics ctx, int mx, int my) {
      Design d = Lab.d();
      List<Placed> ps = this.settingsLayout();
      if (ps.isEmpty()) {
         return;
      }

      int top = this.contentY0() + 12;
      int active = 0;
      for (int i = 0; i < ps.size(); i++) {
         if (ps.get(i).y() - scroll <= top + 40) {
            active = i;
         }
      }

      if (this.maxScroll > 0 && scroll >= this.maxScroll) {
         active = ps.size() - 1;
      }

      float x = this.fx0 + LAB_P + 8.0F;
      float w = RAIL - 14.0F;
      float y = this.contentY0() + 4.0F;
      float rowH = 20.0F;
      float gap = 2.0F;
      Lab.begin(ctx);
      float ay = y + Lab.anim("lab:railY" + nav, active * (rowH + gap), 18.0F);
      float r = Math.min(d.navRadius * 0.5F, rowH / 2.0F);
      Lab.shadow(x, ay + 1.0F, w, rowH, r, 5.0F, d.softShadow, d.seeThrough);
      Lab.rect(x, ay, w, rowH, r, d.selected, d.selectedLow);
      Lab.border(x, ay, w, rowH, r, 1.0F, d.selectedLine, Lab.mix(d.selectedLine, d.selectedLow, 0.6F));
      for (int i = 0; i < ps.size(); i++) {
         Placed p = ps.get(i);
         float ry = y + i * (rowH + gap);
         float cy = ry + rowH / 2.0F;
         String key = "lab:rail" + nav + i;
         boolean hover = over(mx, my, x, ry, w, rowH);
         if (hover) {
            HoverSound.hover(key);
         }

         int idle = Lab.mix(d.muted, d.text, Lab.anim(key + "h", hover ? 1.0F : 0.0F, 14.0F));
         int color = Lab.mix(idle, d.selectedText, Lab.anim(key, i == active ? 1.0F : 0.0F, 14.0F));
         Lab.icon(sectionIcon(p.block().title()), x + 11.0F, cy, 8.5F, d.iconStroke, color);
         Lab.text(i == active ? Lab.SEMIBOLD : Lab.MEDIUM, 8.0F, Lab.fit(Lab.MEDIUM, 8.0F, title(p.block().title()), w - 26.0F), x + 20.0F, cy, color);
         int target = p.y() - top;
         this.labHit(x, ry, w, rowH, key, () -> scroll = Math.max(0, Math.min(this.maxScroll, target)));
      }

      Lab.end();
   }

   /** A module's page: "Modules > Name", the first part takes you back. */
   private static float labTabsScroll;
   private static float labTabsTarget;
   private static float labTabsMax;
   private static float labTabsX;
   private static float labTabsY;
   private static float labTabsW;
   private static float labTabsH;
   private static boolean labTabsFollow = true;
   private static String labTabsShown;
   private static long labTabsDrawnAt;

   /** Looks: every look as a tab along the top (like the categories on Modules); the picked one's page below. */
   private void labLookTabs(GuiGraphics ctx, int mx, int my) {
      Design d = Lab.d();
      List<Module> looks = modules().stream().filter(m -> m.cat().equals("Looks") && m.shown().getAsBoolean()).toList();
      float x = this.fx0 + LAB_P + 10.0F;
      float w = this.fx1 - LAB_P - 10.0F - x;
      float h = 24.0F;
      float y = this.fy0 + 20.0F - h / 2.0F;
      labTabsX = x;
      labTabsY = y;
      labTabsW = w;
      labTabsH = h;
      labTabsDrawnAt = System.nanoTime();
      float size = 8.0F;
      float pad = 7.0F;
      float icon = 10.0F;
      float inset = 2.5F;
      float[] ws = new float[looks.size()];
      float total = 2.0F * inset - 1.0F;
      int sel = 0;
      for (int i = 0; i < ws.length; i++) {
         ws[i] = 2.0F * pad + icon + 3.5F + Lab.width(Lab.MEDIUM, size, looks.get(i).name());
         total += ws[i] + 1.0F;
         if (looks.get(i).name().equals(openedModule)) {
            sel = i;
         }
      }

      if (ws.length > 0 && !looks.get(sel).name().equals(openedModule)) {
         // Opened another way (search, a jump): the tab of the page that is showing.
         Group g = this.screen.currentGroup();
         for (int i = 0; i < ws.length; i++) {
            if (looks.get(i).group() == g) {
               sel = i;
               break;
            }
         }
      }

      float[] xs = new float[ws.length];
      float pen = inset;
      for (int i = 0; i < ws.length; i++) {
         xs[i] = pen;
         pen += ws[i] + 1.0F;
      }

      labTabsMax = Math.max(0.0F, total - w);
      String shown = ws.length == 0 ? null : looks.get(sel).name();
      if (shown != null && !shown.equals(labTabsShown)) {
         labTabsShown = shown;
         labTabsFollow = true;
      }

      if (labTabsFollow && ws.length > 0) {
         // The picked tab is always in view: it glides to the middle when it changes.
         labTabsTarget = xs[sel] + ws[sel] / 2.0F - w / 2.0F;
      }

      labTabsTarget = Math.max(0.0F, Math.min(labTabsMax, labTabsTarget));
      labTabsScroll += (labTabsTarget - labTabsScroll) * (1.0F - (float)Math.exp(-Lab.dt * 14.0F));
      if (Math.abs(labTabsTarget - labTabsScroll) < 0.2F) {
         labTabsScroll = labTabsTarget;
      }

      float bw = Math.min(w, total);
      float r = d.rowRadius * 0.5F;
      float cy = y + h / 2.0F;
      Lab.begin(ctx);
      Lab.rect(x, y, bw, h, r, d.control);
      Lab.border(x, y, bw, h, r, 1.0F, d.controlLine, d.controlLine);
      Lab.clip(x + 1.0F, y, bw - 2.0F, h);
      float ox = x - labTabsScroll;
      if (ws.length > 0) {
         labSelection("lab:looktab", ox, ox + xs[sel], y + inset, ws[sel], h - 2.0F * inset, Math.max(r - inset, 1.5F));
      }

      for (int i = 0; i < ws.length; i++) {
         Module m = looks.get(i);
         float tx0 = ox + xs[i];
         if (tx0 + ws[i] < x || tx0 > x + bw) {
            continue;
         }

         boolean hover = over(mx, my, Math.max(x, tx0), y, Math.min(tx0 + ws[i], x + bw) - Math.max(x, tx0), h);
         int idle = Lab.mix(d.muted, d.text, Lab.anim("lab:lth" + m.name(), hover ? 1.0F : 0.0F, 14.0F));
         int color = Lab.mix(idle, d.selectedText, Lab.anim("lab:lt" + m.name(), i == sel ? 1.0F : 0.0F, 14.0F));
         float tx = tx0 + pad;
         Lab.text(Lab.MEDIUM, size, m.name(), tx + icon + 3.5F, cy, color);
         float hx = Math.max(x, tx0);
         float hw = Math.min(tx0 + ws[i], x + bw) - hx;
         if (hw > 2.0F) {
            this.labHit(hx, y, hw, h, null, () -> {
               labTabsFollow = true;
               this.labOpen(m);
            });
         }
      }

      Lab.unclip();
      Lab.end();
      // The Minecraft item of each look left of its name: real items go on top of the menu's own drawing.
      ctx.nextStratum();
      ctx.enableScissor((int)Math.ceil(x + 1.0F), (int)Math.floor(y), (int)Math.floor(x + bw - 1.0F), (int)Math.ceil(y + h));
      float sc = icon / 16.0F;
      for (int i = 0; i < ws.length; i++) {
         float tx0 = ox + xs[i];
         if (tx0 + ws[i] < x || tx0 > x + bw) {
            continue;
         }

         ItemStack st = lookStack(looks.get(i));
         if (st.isEmpty()) {
            continue;
         }

         Gui.push(ctx);
         Gui.translate(ctx, tx0 + pad, cy - icon / 2.0F);
         Gui.scale(ctx, sc, sc);
         ctx.renderFakeItem(st, 0, 0);
         Gui.pop(ctx);
      }

      ctx.disableScissor();
      ctx.nextStratum();
      Lab.begin(ctx);
      if (labTabsMax > 0.0F) {
         // Arrows show there is more to scroll to.
         if (labTabsScroll > 0.5F) {
            Lab.icon(Icon.BACK, x + 6.0F, cy, 7.0F, 2.0F, Lab.fade(d.muted, 0.9F));
         }
         if (labTabsScroll < labTabsMax - 0.5F) {
            Lab.icon(Icon.NEXT, x + bw - 6.0F, cy, 7.0F, 2.0F, Lab.fade(d.muted, 0.9F));
         }
      }

      Lab.end();
   }

   private static final java.util.Map<String, ItemStack> LOOK_STACKS = new java.util.HashMap<>();

   /** The vanilla item a look's tab shows (its group's item, a few picked by hand; added items show themselves). */
   static ItemStack lookStack(Module m) {
      return LOOK_STACKS.computeIfAbsent(m.name(), n -> {
         net.minecraft.world.item.Item it = switch (n) {
            case "Blocks" -> net.minecraft.world.item.Items.GRASS_BLOCK;
            case "Block Breaking" -> net.minecraft.world.item.Items.NETHERITE_PICKAXE;
            case "Hotbar" -> net.minecraft.world.item.Items.GLOW_ITEM_FRAME;
            case "Hearts" -> net.minecraft.world.item.Items.RED_DYE;
            case "Font" -> net.minecraft.world.item.Items.NAME_TAG;
            case "Textures" -> net.minecraft.world.item.Items.DIAMOND_ORE;
            case "Pack Skies" -> net.minecraft.world.item.Items.SUNFLOWER;
            case "Item Animations" -> net.minecraft.world.item.Items.CLOCK;
            case "Pixel Edit: Items" -> net.minecraft.world.item.Items.PAINTING;
            case "Pixel Edit: Blocks" -> net.minecraft.world.item.Items.BRUSH;
            case ADD_ITEM -> net.minecraft.world.item.Items.ITEM_FRAME;
            default -> null;
         };
         if (it == null && m.group() == Group.CUSTOM_LOOK) {
            for (String id : com.astra.CustomLooks.items()) {
               String name = com.astra.CustomLooks.name(id);
               if (n.equals(name) || n.equals(name + " (item)")) {
                  it = com.astra.CustomLooks.item(id);
                  break;
               }
            }
         }

         if (it == null && m.group() != null) {
            it = m.group().icon();
         }

         return it == null ? ItemStack.EMPTY : new ItemStack(it);
      });
   }

   /** True when the mouse is over the Looks tab row (it scrolls sideways there, the page below stays). */
   static boolean overLookTabs(double mx, double my) {
      return Lab.on() && nav == Nav.LOOKS && detail && labTabsW > 0.0F && System.nanoTime() - labTabsDrawnAt < 250_000_000L && mx >= labTabsX && mx < labTabsX + labTabsW && my >= labTabsY && my < labTabsY + labTabsH;
   }

   /** Wheel over the tab row: down goes right, up goes left; a sideways trackpad swipe is used as it is. */
   static void scrollLookTabs(double horizontal, double vertical) {
      double v = horizontal != 0.0 ? horizontal : vertical;
      labTabsTarget = Math.max(0.0F, Math.min(labTabsMax, labTabsTarget - (float)v * 40.0F));
      labTabsFollow = false;
   }

   /** Gametest: the tab row {x, y, w, h, scroll, max}. */
   public static float[] lookTabsForTest() {
      return new float[]{labTabsX, labTabsY, labTabsW, labTabsH, labTabsScroll, labTabsMax};
   }

   private void labCrumb(GuiGraphics ctx, int mx, int my) {
      Design d = Lab.d();
      float x = this.fx0 + LAB_P + 14.0F;
      float cy = this.fy0 + 20.0F;
      Lab.begin(ctx);
      float bw = Lab.width(Lab.MEDIUM, 10.0F, nav.label) + 16.0F;
      boolean hover = over(mx, my, x - 4.0F, cy - 10.0F, bw, 20.0F);
      int back = Lab.mix(d.muted, d.text, Lab.anim("lab:crumb", hover ? 1.0F : 0.0F, 14.0F));
      Lab.icon(Icon.BACK, x + 3.0F, cy, 9.0F, d.iconStroke + 0.2F, back);
      float end = Lab.text(Lab.MEDIUM, 10.0F, nav.label, x + 11.0F, cy, back);
      this.labHit(x - 4.0F, cy - 10.0F, end - x + 8.0F, 20.0F, "crumb", () -> detail = false);
      Lab.icon(Icon.NEXT, end + 8.0F, cy, 8.0F, 2.0F, Lab.fade(d.muted, 0.7F));
      Lab.text(Lab.BOLD, 13.0F, Lab.fit(Lab.BOLD, 13.0F, detailName, this.fx1 - 60.0F - end), end + 17.0F, cy, d.text);
      Lab.end();
   }
}
