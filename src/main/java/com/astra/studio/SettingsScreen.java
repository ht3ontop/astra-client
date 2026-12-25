package com.astra.studio;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.CoverCape;
import com.astra.studio.cosmetic.OwnCape;
import com.astra.studio.cosmetic.OwnFx;
import com.astra.studio.cosmetic.OwnWings;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.emote.EmoteMoves;
import com.astra.studio.emote.Emotes;
import com.astra.studio.emote.Seat;
import com.astra.studio.fun.AutoText;
import com.astra.studio.fun.CritEffects;
import com.astra.studio.fun.KillEffects;
import com.astra.studio.fun.KillSounds;
import com.astra.studio.fun.Killstreak;
import com.astra.studio.fun.WalkTrail;
import com.astra.studio.glow.BlastGlint;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.hit.HitColor;
import com.astra.studio.media.FloatingLyrics;
import com.astra.studio.media.Lyrics;
import com.astra.studio.media.LyricsBar;
import com.astra.studio.media.MediaHud;
import com.astra.studio.media.MediaSession;
import com.astra.studio.online.CreatorSetups;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.online.ModBadge;
import com.astra.studio.online.NameFx;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.online.OnlineList;
import com.astra.studio.online.OwnCapes;
import com.astra.studio.online.TextFilter;
import com.astra.studio.perf.FpsBooster;
import com.astra.studio.perf.FpsCheck;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.preview.SettingsPreviews;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.sound.BassBoost;
import com.astra.studio.sound.OwnSounds;
import com.astra.studio.sound.SoundCatalog;
import com.astra.studio.sound.SoundStyles;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.ClickSound;
import com.astra.studio.ui.ColorWheel;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Help;
import com.astra.studio.ui.HubCards;
import com.astra.studio.ui.ItemIcons;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.MenuDeco;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.AncientColor;
import com.astra.studio.view.AntiLeak;
import com.astra.studio.view.Aurora;
import com.astra.studio.view.BlockOverlay;
import com.astra.studio.view.BreakColor;
import com.astra.studio.view.CobwebFrame;
import com.astra.studio.view.CustomCrosshair;
import com.astra.studio.view.GlowOres;
import com.astra.studio.view.HitboxColor;
import com.astra.studio.view.HudToggles;
import com.astra.studio.view.LoadingScreen;
import com.astra.studio.view.Nick;
import com.astra.studio.view.ParticleFilter;
import com.astra.studio.view.QuietReload;
import com.astra.studio.view.RoleSign;
import com.astra.studio.view.SkyPacks;
import com.astra.studio.view.SmoothHotbar;
import com.astra.studio.view.TikTokTag;
import com.astra.studio.view.TotemRings;
import com.astra.studio.zoom.Zoom;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import org.joml.Matrix3x2fStack;

public class SettingsScreen extends ScaledScreen {
   private static final int G_PVP = 0;
   private static final int G_HAND = 1;
   private static final int G_SCREEN = 2;
   private static final int G_SOUND = 3;
   private static final int G_MENU = 4;
   private static final String[][] GROUP_NAMES = new String[][]{
      {"PvP", "PvP"}, {"Hand", "Hand"}, {"Screen", "Bildschirm"}, {"Sounds", "Sounds"}, {"Menu", "Menü"}
   };
   private static final Item[] GROUP_ICONS = new Item[]{
      Items.END_CRYSTAL, Items.DIAMOND_SWORD, Items.SPYGLASS, Items.NOTE_BLOCK, Items.COMPARATOR
   };
   private static boolean soundsView = false;
   private static final int TILE_HEADER_H = 15;
   static final String CREDITS = "credits - discord.gg/mariomods";
   private static String selectedId = "hitcolor";
   private final List<SettingsScreen.Feature> features = new ArrayList<>();
   private static final int NAV_ROW_H = 20;
   private static final int NAV_GAP = 2;
   private static final int HEADER = 30;
   private int tx1;
   private int tx2;
   private int segY;
   private int dx1;
   private int dx2;
   private boolean focused;
   private float pageH;
   private float tileScroll;
   private float tileScrollTarget;
   private float tileContentH;
   private static final String[] LOOK_NAMES = new String[]{"Modern", "Glass", "Flat"};
   private static final String[] LOOK_NAMES_DE = new String[]{"Modern", "Glas", "Flach"};
   private static final int LOOK_CARD_H = 92;
   private static final int TILE_W = 64;
   private static final int TILE_H = 36;
   private final Screen parent;
   private boolean dirty;
   private KeyMapping waitingKey;
   private long resetAllArmedUntil;
   private int deleteArmedSlot;
   private String shownSetupCode;
   private long deleteArmedUntil;
   private long resetAllSettingsArmedUntil;
   private final Map<String, Integer> sectionHeights = new HashMap<>();
   private String openSection;
   private int openSectionY;
   private String toast;
   private long toastUntil;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int cx1;
   private int cy1;
   private int cx2;
   private int cy2;
   private float scroll;
   private float scrollTarget;
   private float contentHeight;
   private long lastFrame;
   private EditBox hexField;
   private EditBox itemSearch;
   private static String itemSearchText = "";
   private EditBox particleSearch;
   private static String particleSearchText = "";
   private EditBox ttField;
   private EditBox nickField;
   private EditBox pocketField;
   private EditBox setupField;
   private static String setupText = "";
   private static boolean setupNameFilled;
   private int ttMax;
   private EditBox profileNameField;
   private int editingProfile;
   private final List<SettingsScreen.Hot> hots = new ArrayList<>();
   private final Set<Runnable> quietActions = new HashSet<>();
   private boolean targetsOpen;
   private boolean helpOpen;
   private int[] targetsBtn;
   private int[] targetsPopup;
   private final List<SettingsScreen.Hot> popupHots = new ArrayList<>();
   private final List<SettingsScreen.SliderHot> sliders = new ArrayList<>();
   private SettingsScreen.SliderHot dragging;
   private final List<SettingsScreen.WheelHot> wheels = new ArrayList<>();
   private SettingsScreen.WheelHot wheelDrag;
   private int wheelPart;
   private static int openWheel = -1;
   private int pickerCounter;
   private boolean inContentPass;
   private Float pendingSize;
   private final Map<String, Float> anims = new HashMap<>();
   private float frameDt;
   private float contentIntro;
   private int revealSelected = 2;
   private long resetSoundsArmedUntil;
   private int countLeft;
   private int countRight;
   private static final String TOTEM_PARTICLE = "minecraft:totem_of_undying";
   private static final String[] POPULAR_ITEMS = new String[]{
      "minecraft:end_crystal",
      "minecraft:obsidian",
      "minecraft:respawn_anchor",
      "minecraft:glowstone",
      "minecraft:totem_of_undying",
      "minecraft:shield",
      "minecraft:golden_apple",
      "minecraft:enchanted_golden_apple",
      "minecraft:ender_pearl",
      "minecraft:wind_charge",
      "minecraft:mace",
      "minecraft:netherite_sword",
      "minecraft:diamond_sword",
      "minecraft:netherite_axe",
      "minecraft:diamond_axe",
      "minecraft:netherite_pickaxe",
      "minecraft:netherite_shovel",
      "minecraft:cobweb",
      "minecraft:experience_bottle",
      "minecraft:bow",
      "minecraft:crossbow",
      "minecraft:trident",
      "minecraft:splash_potion",
      "minecraft:firework_rocket",
      "minecraft:golden_carrot",
      "minecraft:water_bucket",
      "minecraft:lava_bucket",
      "minecraft:flint_and_steel",
      "minecraft:fishing_rod",
      "minecraft:tnt"
   };
   private static final int ITEM_SEARCH_LIMIT = 60;
   private String lastItemQuery;
   private List<Item> lastItemResults = List.of();
   private long shareBackupCheckedAt;
   private boolean shareBackupExists;
   private long shareRestoreArmedUntil;
   private EditBox autoTextField;
   private int autoTextEditing = -1;
   private int autoTextRecording = -1;
   private final List<Integer> recordedKeys = new ArrayList<>();
   private int wingColor;
   private static List<String> beforeSetup;
   static Float pocketYawForTest = null;
   private static int spotifyPage = 0;
   private static final HitColor.Choice[] BASIC_COLORS = new HitColor.Choice[]{
      new HitColor.Choice(-1, "White", "Weiß"),
      new HitColor.Choice(-65536, "Red", "Rot"),
      new HitColor.Choice(-45136, "Pink", "Pink"),
      new HitColor.Choice(-12747777, "Blue", "Blau"),
      new HitColor.Choice(-6595329, "Purple", "Lila"),
      new HitColor.Choice(-13641240, "Cyan", "Cyan"),
      new HitColor.Choice(-13051798, "Green", "Grün"),
      new HitColor.Choice(-7859, "Yellow", "Gelb"),
      new HitColor.Choice(-30166, "Orange", "Orange"),
      new HitColor.Choice(-16777216, "Black", "Schwarz")
   };
   private static final HitColor.Choice[] GLINT_COLORS = Arrays.copyOf(BASIC_COLORS, BASIC_COLORS.length - 1);

   static void openWheelForTest(int n) {
      openWheel = n;
   }

   public SettingsScreen(Screen parent) {
      super(Component.literal(Lang.t("Astra - Settings", "Astra - Einstellungen")));
      this.parent = parent;
      this.buildFeatures();
   }

   private void buildFeatures() {
      this.features
         .add(
            new SettingsScreen.Feature(
               "cleanpvp",
               0,
               Items.GLASS,
               "Clean PvP",
               "Clean PvP",
               "See through a block when you are stuck in it",
               "Durch den Block schauen, wenn du darin steckst",
               null,
               () -> cfg().cleanPvp,
               v -> cfg().cleanPvp = v,
               this::renderCleanPvp
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "hitcolor",
               0,
               Items.RED_DYE,
               "Hit Color",
               "Treffer-Farbe",
               "Color when you hit someone",
               "Farbe, wenn du triffst",
               null,
               () -> cfg().hitTarget != ModConfig.HitTarget.NONE,
               v -> cfg().hitTarget = v ? ModConfig.HitTarget.ALL : ModConfig.HitTarget.NONE,
               this::renderHitColor
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "crystalglow",
               0,
               Items.END_CRYSTAL,
               "Crystal Glow",
               "Crystal-Leuchten",
               "The crystal core glows",
               "Der Crystal-Kern leuchtet",
               null,
               () -> cfg().crystalGlowOn,
               v -> cfg().crystalGlowOn = v,
               this::renderCrystalGlow
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "trimglow",
               0,
               Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE,
               "Trim Glow",
               "Trim-Leuchten",
               "Armor trims glow brightly",
               "Rüstungs-Trims leuchten krass",
               null,
               () -> cfg().trimGlowOn,
               v -> cfg().trimGlowOn = v,
               this::renderTrimGlow
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "killstreak",
               0,
               Items.BLAZE_ROD,
               "Killstreak Styles",
               "Killstreak-Styles",
               "Crystals and fire change with kills",
               "Crystals & Feuer ändern sich mit Kills",
               null,
               () -> cfg().killstreakOn,
               v -> cfg().killstreakOn = v,
               this::renderKillstreak
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "killeffect",
               0,
               Items.WITHER_SKELETON_SKULL,
               "Kill Effects",
               "Kill-Effekte",
               "Effects and neon circles when you kill",
               "Effekte und Neon-Kreise beim Kill",
               () -> KillEffects.ALL.stream().filter(e -> e.id().equals(cfg().killEffect)).findFirst().map(KillEffects.Effect::label).orElse(""),
               () -> cfg().killEffectOn,
               v -> cfg().killEffectOn = v,
               this::renderKillEffect
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "criteffect",
               0,
               Items.NETHER_STAR,
               "Crit Effects",
               "Crit-Effekte",
               "Your own crit particles and animation",
               "Eigene Crit-Partikel und Animation",
               () -> CritEffects.STYLES.stream().filter(s -> s.id().equals(cfg().critStyle)).findFirst().map(CritEffects.Style::label).orElse(""),
               () -> cfg().critEffectOn,
               v -> cfg().critEffectOn = v,
               this::renderCritEffect
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "hitbox",
               0,
               Items.SCAFFOLDING,
               "Hitbox Color",
               "Hitbox-Farbe",
               "Hitboxes (F3+B) in your color",
               "Hitboxen (F3+B) in deiner Farbe",
               null,
               () -> cfg().hitboxColorOn,
               v -> cfg().hitboxColorOn = v,
               this::renderHitbox
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "cobwebframe",
               0,
               Items.COBWEB,
               "Cobweb Frame",
               "Cobweb-Rahmen",
               "A frame around cobwebs in your color",
               "Rahmen um Cobwebs in deiner Farbe",
               null,
               () -> cfg().cobwebFrameOn,
               v -> cfg().cobwebFrameOn = v,
               this::renderCobwebFrame
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "nodeath",
               0,
               Items.SKELETON_SKULL,
               "No Death Animation",
               "Keine Todes-Animation",
               "Dead players stay red instead of falling",
               "Tote bleiben rot stehen statt umzufallen",
               null,
               () -> cfg().noDeathAnim,
               v -> cfg().noDeathAnim = v,
               this::renderNoDeath
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "deathghost",
               0,
               Items.SOUL_LANTERN,
               "Death Effect",
               "Todes-Effekt",
               "Dead players turn into a glowing ghost",
               "Tote Spieler werden zur leuchtenden Gestalt",
               null,
               () -> cfg().deathGhostOn,
               v -> cfg().deathGhostOn = v,
               this::renderDeathGhost
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "hidearmor",
               0,
               Items.LEATHER_CHESTPLATE,
               "Hide Armor",
               "Rüstung ausblenden",
               "Don't see your own armor",
               "Eigene Rüstung nicht sehen",
               null,
               () -> cfg().hideOwnArmor,
               v -> cfg().hideOwnArmor = v,
               this::renderHideArmor
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "shieldstatus",
               0,
               Items.SHIELD,
               "Shield Status",
               "Schild-Status",
               "Green shield = ready, red = disabled",
               "Grünes Schild = bereit, rot = gesperrt",
               null,
               () -> cfg().shieldTint,
               v -> cfg().shieldTint = v,
               this::renderShieldStatus
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "autotext",
               0,
               Items.WRITABLE_BOOK,
               "Autotext",
               "Autotext",
               "A key writes your text in the chat",
               "Eine Taste schreibt deinen Text in den Chat",
               () -> cfg().autoTexts.size() + Lang.t(" texts", " Texte"),
               () -> cfg().autoTextOn,
               v -> cfg().autoTextOn = v,
               this::renderAutoText
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "swing",
               1,
               Items.IRON_SWORD,
               "Swing Animation",
               "Schlag-Animation",
               "How your hand swings",
               "Wie deine Hand schwingt",
               () -> swingName(cfg().swingStyle),
               null,
               null,
               this::renderSwing
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "itemshadow",
               1,
               Items.GRAY_DYE,
               "Item Shadows",
               "Item-Schatten",
               "Shadows under dropped items",
               "Schatten unter Items am Boden",
               null,
               () -> cfg().groundItemShadow,
               v -> cfg().groundItemShadow = v,
               this::renderItemShadow
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "items3d",
               1,
               Items.ITEM_FRAME,
               "3D Items",
               "3D Items",
               "Dropped items always look at you",
               "Items am Boden schauen immer zu dir",
               null,
               () -> cfg().items3d,
               v -> cfg().items3d = v,
               this::renderItems3d
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "itemsize",
               1,
               Items.SHIELD,
               "Item Size",
               "Item-Größe",
               "Every item on its own",
               "Jedes Item einzeln",
               () -> cfg().itemSizes.isEmpty() ? Lang.t("Normal", "Normal") : cfg().itemSizes.size() + Lang.t(" changed", " geändert"),
               null,
               null,
               this::renderItemSizes
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "grounditems",
               1,
               Items.HOPPER,
               "Ground Items & Glow",
               "Boden-Items & Glow",
               "Dropped items: size and glow",
               "Items am Boden: Größe und Leuchten",
               () -> !cfg().groundItemSizes.isEmpty()
                  ? cfg().groundItemSizes.size() + Lang.t(" changed", " geändert")
                  : Math.round(cfg().groundItemSize * 100.0F) + "%",
               null,
               null,
               (ctx, y, mx, my) -> this.renderItemGlow(ctx, this.renderGroundItems(ctx, y, mx, my), mx, my)
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "itempos",
               1,
               Items.ARMOR_STAND,
               "Item Position",
               "Item-Position",
               "Move everything in your hand",
               "Alles in der Hand verschieben",
               () -> changedText(cfg().handX != 0.0F || cfg().handY != 0.0F || cfg().handZ != 0.0F || cfg().handSize != 1.0F),
               null,
               null,
               this::renderItemPosition
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "glint",
               1,
               Items.ENCHANTED_BOOK,
               "Enchant Glint",
               "Verzauberungs-Glint",
               "Color, strength, glint for Blast Prot and Prot",
               "Farbe, Stärke, Glint für Blast Prot und Prot",
               () -> Math.round(cfg().glintStrength * 100.0F)
                  + "%"
                  + (cfg().blastGlint.isEmpty() ? "" : " · Blast: " + BlastGlint.label(cfg().blastGlint))
                  + (cfg().protGlint.isEmpty() ? "" : " · Prot: " + BlastGlint.label(cfg().protGlint)),
               null,
               null,
               this::renderGlint
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "zoom",
               2,
               Items.SPYGLASS,
               "Zoom",
               "Zoom",
               "Zoom in with a key",
               "Mit einer Taste heranzoomen",
               null,
               () -> cfg().zoomEnabled,
               v -> cfg().zoomEnabled = v,
               this::renderZoom
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "hudmenu",
               2,
               Items.ITEM_FRAME,
               "HUD & Menu",
               "HUD & Menü",
               "Choose what you see",
               "Selbst einstellen, was du siehst",
               () -> cfg().hiddenHud.size() + cfg().hiddenMenu.size() + Lang.t(" hidden", " aus"),
               null,
               null,
               this::renderHudMenu
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "clearview",
               2,
               Items.GLASS,
               "No Fog & Clear Water",
               "NoFog & Klares Wasser",
               "No fog, clear water and lava",
               "Kein Nebel, klares Wasser und Lava",
               null,
               () -> cfg().noFog || cfg().clearWater || cfg().clearLava,
               v -> {
                  cfg().noFog = v;
                  cfg().clearWater = v;
                  cfg().clearLava = v;
               },
               this::renderClearView
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "colors",
               2,
               Items.PINK_DYE,
               "Colors",
               "Farben",
               "Hue, saturation, brightness, contrast",
               "Farbton, Sättigung, Helligkeit, Kontrast",
               null,
               () -> cfg().colorGradeOn,
               v -> cfg().colorGradeOn = v,
               this::renderColorGrade
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "smoothhotbar",
               2,
               Items.CLOCK,
               "Smooth Hotbar",
               "Weiche Hotbar",
               "Selection glides between slots",
               "Auswahl gleitet zwischen den Plätzen",
               null,
               () -> cfg().smoothHotbar,
               v -> cfg().smoothHotbar = v,
               this::renderSmoothHotbar
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "blockoverlay",
               2,
               Items.GRASS_BLOCK,
               "Block Overlay",
               "Block-Overlay",
               "Block frame in your color",
               "Block-Rahmen in deiner Farbe",
               null,
               () -> cfg().blockOverlayOn,
               v -> cfg().blockOverlayOn = v,
               this::renderBlockOverlay
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "antileak",
               2,
               Items.DIAMOND_ORE,
               "Anti-Leak",
               "Anti-Leak",
               "Ores look like stone",
               "Erze sehen aus wie Stein",
               null,
               () -> cfg().antiLeak,
               v -> {
                  cfg().antiLeak = v;
                  cfg().save();
                  AntiLeak.sync(this.minecraft);
               },
               this::renderAntiLeak
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "glowores",
               2,
               Items.DEEPSLATE_DIAMOND_ORE,
               "Glowing Ores",
               "Leuchtende Erze",
               "Ores glow in the dark",
               "Erze leuchten im Dunkeln",
               null,
               () -> cfg().glowOres,
               v -> {
                  cfg().glowOres = v;
                  cfg().save();
                  GlowOres.sync(this.minecraft);
               },
               this::renderGlowOres
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "crosshair",
               2,
               Items.TARGET,
               "Crosshair",
               "Crosshair",
               "Size and color",
               "Größe und Farbe",
               () -> Math.round(cfg().crosshairSize * 100.0F) + "%",
               null,
               null,
               this::renderCrosshair
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "fullbright",
               2,
               Items.TORCH,
               "Fullbright",
               "Fullbright",
               "See everything in the dark",
               "Im Dunkeln alles sehen",
               null,
               () -> cfg().fullbright,
               v -> cfg().fullbright = v,
               this::renderFullbright
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "world",
               2,
               Items.CLOCK,
               "Weather & Time",
               "Wetter & Zeit",
               "No rain, fixed time",
               "Kein Regen, feste Zeit",
               () -> timeName(cfg().timeMode),
               null,
               null,
               this::renderWorld
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "aurora",
               2,
               Items.PRISMARINE_CRYSTALS,
               "Northern Lights",
               "Polarlichter",
               "Glowing lights in the sky, any color",
               "Leuchtende Lichter am Himmel, jede Farbe",
               null,
               () -> cfg().auroraOn,
               v -> cfg().auroraOn = v,
               this::renderAurora
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "realsky",
               2,
               Items.ENDER_EYE,
               "Ultra Realistic Sky",
               "Ultra Realistic Sky",
               "Real sky by day and night",
               "Echter Himmel bei Tag und Nacht",
               null,
               () -> cfg().realSkyOn,
               v -> cfg().realSkyOn = v,
               this::renderRealSky
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "skyoptions",
               2,
               Items.CLOCK,
               "Day & Night Sky",
               "Tag- & Nacht-Himmel",
               "Another sky at night, clouds",
               "Nachts ein anderer Himmel, Wolken",
               null,
               () -> cfg().skyDayNight,
               v -> cfg().skyDayNight = v,
               this::renderSkyOptions
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "ancient",
               2,
               Items.ANCIENT_DEBRIS,
               "Ancient Debris",
               "Ancient Debris",
               "Give it a color",
               "In einer Farbe einfärben",
               null,
               () -> cfg().ancientOn,
               v -> cfg().ancientOn = v,
               this::renderAncient
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "tiktok",
               2,
               Items.NAME_TAG,
               "Text above head",
               "Text über dem Kopf",
               "Your own text or TikTok link above your head",
               "Eigener Text oder TikTok-Link über deinem Kopf",
               null,
               () -> cfg().ttOn,
               v -> {
                  cfg().ttOn = v;
                  cfg().ttShared = true;
               },
               this::renderTikTok
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "badge",
               2,
               Items.NAME_TAG,
               "Astra sign",
               "Astra-Zeichen",
               "Color, size and font of your Astra sign",
               "Farbe, Größe und Schriftart von deinem Astra-Zeichen",
               () -> ModBadge.styleName(cfg().badgeStyle),
               null,
               null,
               this::renderBadge
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "discord",
               2,
               Items.LAPIS_LAZULI,
               "Discord",
               "Discord",
               "Your Astra sign in the color of your role",
               "Dein Astra-Zeichen in der Farbe deiner Rolle",
               () -> DiscordLink.linked() ? Lang.t("Connected", "Verbunden") : Lang.t("Connect", "Verbinden"),
               null,
               null,
               this::renderDiscord
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "rolesign",
               2,
               Items.GOLDEN_HELMET,
               "Role & LIVE",
               "Rolle & LIVE",
               "MEDIA or OWNER above your name",
               "MEDIA oder OWNER über deinem Namen",
               null,
               () -> cfg().roleSignOn,
               v -> cfg().roleSignOn = v,
               this::renderRoleSign
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "namefx",
               2,
               Items.AMETHYST_SHARD,
               "Animated name",
               "Bewegter Name",
               "Rainbow, fire, ice, glitter or your own gradient (Premium)",
               "Regenbogen, Feuer, Eis, Glitzer oder eigener Verlauf (Premium)",
               () -> NameFx.label(cfg().nameFx),
               null,
               null,
               this::renderNameFx
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "vipextras",
               2,
               Items.NETHER_STAR,
               "VIP & Premium",
               "VIP & Premium",
               "Ride your pet, throne of light, own cape and wings, group emotes",
               "Auf dem Begleiter sitzen, Thron aus Licht, eigenes Cape, eigene Flügel, Gruppen-Emotes",
               () -> DiscordLink.has(16) ? "VIP" : (DiscordLink.has(32) ? "Premium" : ""),
               null,
               null,
               this::renderVipExtras
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "emotes",
               2,
               Items.JUKEBOX,
               "Emotes",
               "Emotes",
               "Wave, sit, dance",
               "Winken, sitzen, tanzen",
               () -> Emotes.key().getTranslatedKeyMessage().getString(),
               null,
               null,
               this::renderEmotes
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "creators",
               2,
               Items.CHEST,
               "Creator setups",
               "Creator-Setups",
               "Play with the styles of creators",
               "Spiel mit den Styles von Creators",
               null,
               null,
               null,
               this::renderCreators
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "nick",
               2,
               Items.PLAYER_HEAD,
               "Own Name",
               "Eigener Name",
               "Your name, only for you",
               "Dein Name, nur für dich",
               () -> cfg().nickOn && !cfg().nickName.isBlank()
                  ? cfg().nickName
                  : (cfg().ownNametag ? Lang.t("Nametag on", "Nametag an") : Lang.t("Off", "Aus")),
               null,
               null,
               this::renderNick
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "spotify",
               2,
               Items.MUSIC_DISC_CAT,
               "Spotify HUD",
               "Spotify HUD",
               "What is playing, on your screen",
               "Was gerade läuft, auf dem Bildschirm",
               null,
               () -> cfg().mediaOn,
               v -> cfg().mediaOn = v,
               this::renderSpotify
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "pausemusic",
               2,
               Items.MUSIC_DISC_PIGSTEP,
               "Music in Pause Menu",
               "Musik im ESC-Menü",
               "Song, cover and lyrics when you press Esc",
               "Song, Cover und Lyrics, wenn du Esc drückst",
               null,
               () -> cfg().pauseMusicOn,
               v -> cfg().pauseMusicOn = v,
               this::renderPauseMusic
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "pausefigure",
               2,
               Items.ARMOR_STAND,
               "Skin in Pause Menu",
               "Skin im ESC-Menü",
               "Only your skin when you press Esc",
               "Nur dein Skin, wenn du Esc drückst",
               null,
               () -> cfg().pauseFigureOn,
               v -> cfg().pauseFigureOn = v,
               this::renderPauseFigure
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "covercape",
               2,
               Items.MUSIC_DISC_OTHERSIDE,
               "Cover Cape",
               "Cover-Cape",
               "The song's cover as your cape",
               "Das Cover vom Lied als dein Cape",
               null,
               () -> cfg().coverCapeOn,
               v -> cfg().coverCapeOn = v,
               this::renderCoverCape
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "cosmeticsettings",
               2,
               Items.ELYTRA,
               "Cosmetics",
               "Cosmetics",
               "On/off, cape physics, wings, sword on back, companion",
               "An/aus, Cape-Physik, Flügel, Waffe am Rücken, Begleiter",
               null,
               () -> cfg().cosmeticsOn,
               v -> {
                  cfg().cosmeticsOn = v;
                  cfg().saveCosmeticsOnly();
               },
               this::renderCosmeticSettings
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "pocketplayer",
               2,
               Items.PLAYER_HEAD,
               "Pocket Player",
               "Mini-Spieler",
               "A mini player on your hand, head, arm or shoulder",
               "Ein Mini-Spieler an Hand, Kopf, Arm oder Schulter",
               null,
               () -> cfg().pocketOn,
               v -> cfg().pocketOn = v,
               this::renderPocketPlayer
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "particles",
               2,
               Items.BLAZE_POWDER,
               "Particles",
               "Partikel",
               "Turn single particles off",
               "Einzelne Partikel aus",
               () -> cfg().hiddenParticles.isEmpty() ? Lang.t("All on", "Alle an") : cfg().hiddenParticles.size() + Lang.t(" off", " aus"),
               null,
               null,
               this::renderParticles
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "totempop",
               2,
               Items.TOTEM_OF_UNDYING,
               "Totem Pop",
               "Totem Pop",
               "Size, particles and how it moves",
               "Größe, Partikel und Bewegung",
               () -> cfg().totemPopSize <= 0.001F ? Lang.t("Hidden", "Aus") : Math.round(cfg().totemPopSize * 100.0F) + "%",
               null,
               null,
               this::renderTotemPop
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "lowfire",
               2,
               Items.FIRE_CHARGE,
               "Low Fire",
               "Low Fire",
               "Fire on your screen",
               "Feuer auf dem Bildschirm",
               () -> Math.round(cfg().fireHeight * 100.0F) + "%",
               null,
               null,
               this::renderLowFire
            )
         );

      for (SoundCatalog.Category cat : SoundCatalog.Category.values()) {
         int count = SoundStyles.of(cat).size();
         if (count != 0) {
            this.features
               .add(
                  new SettingsScreen.Feature(
                     "sound_" + cat.id,
                     3,
                     soundIcon(cat),
                     cat.en,
                     cat.de,
                     count + Lang.t(count == 1 ? " sound from your packs" : " sounds from your packs", " Sounds aus deinen Packs"),
                     count + Lang.t(count == 1 ? " sound from your packs" : " sounds from your packs", " Sounds aus deinen Packs"),
                     () -> {
                        SoundCatalog.SoundStyle s = SoundStyles.selected(cat);
                        return s == null ? "Minecraft" : s.name();
                     },
                     null,
                     null,
                     (ctx, y, mx, my) -> this.renderSound(ctx, y, mx, my, cat)
                  )
               );
         }
      }

      this.features
         .add(
            new SettingsScreen.Feature(
               "soundmakertile",
               3,
               Items.JUKEBOX,
               "Sound-Maker",
               "Sound-Maker",
               "Your own sounds from your files",
               "Eigene Sounds aus deinen Dateien",
               () -> OwnSounds.list().size() + Lang.t(" own", " eigene"),
               null,
               null,
               this::renderSoundMaker
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "mutesounds",
               3,
               Items.BELL,
               "Mute Minecraft Sounds",
               "Minecraft-Sounds stumm",
               "Hit and hurt sounds off",
               "Schlag- und Aua-Sounds aus",
               null,
               () -> cfg().muteAttackSounds,
               v -> cfg().muteAttackSounds = v,
               this::renderMuteSounds
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "killsound",
               3,
               Items.SKELETON_SKULL,
               "Kill Sounds",
               "Kill-Sounds",
               "A sound when you kill someone",
               "Ein Sound, wenn du jemanden killst",
               () -> KillSounds.selected().label(),
               () -> cfg().killSoundOn,
               v -> cfg().killSoundOn = v,
               this::renderKillSound
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "bassboost",
               3,
               Items.NOTE_BLOCK,
               "Bass Boost",
               "Bass Boost",
               "More bass for the sounds you pick",
               "Mehr Bass für die Sounds, die du auswählst",
               null,
               () -> cfg().bassBoostOn,
               v -> cfg().bassBoostOn = v,
               this::renderBassBoost
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "automatch",
               4,
               Items.RESPAWN_ANCHOR,
               "Auto-Match",
               "Auto-Match",
               "Matching set for your crystal",
               "Passendes Set zu deinem Crystal",
               null,
               () -> cfg().autoMatchOn,
               v -> cfg().autoMatchOn = v,
               this::renderAutoMatch
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "fpscheck",
               4,
               Items.REDSTONE,
               "FPS Check",
               "FPS-Check",
               "How heavy a style is",
               "Wie schwer ein Style ist",
               null,
               () -> cfg().fpsCheckOn,
               v -> cfg().fpsCheckOn = v,
               this::renderFpsCheck
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "fpsbooster",
               4,
               Items.FIREWORK_ROCKET,
               "FPS Booster",
               "FPS-Booster",
               "Makes Minecraft itself faster",
               "Macht Minecraft selbst schneller",
               null,
               () -> cfg().fpsBooster,
               v -> cfg().fpsBooster = v,
               this::renderFpsBooster
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "fpssaver",
               4,
               Items.FEATHER,
               "FPS Saver",
               "FPS-Sparmodus",
               "Turns off what costs FPS in this mod",
               "Schaltet aus, was in der Mod FPS kostet",
               null,
               () -> cfg().fpsSaver,
               v -> cfg().fpsSaver = v,
               this::renderFpsSaver
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "language",
               4,
               Items.BOOK,
               "Language",
               "Sprache",
               "English or German",
               "Englisch oder Deutsch",
               () -> Lang.german() ? "Deutsch" : "English",
               null,
               null,
               this::renderLanguage
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "controls",
               4,
               Items.LEVER,
               "Controls",
               "Steuerung",
               "Keys, sounds, animations",
               "Tasten, Sounds, Animationen",
               () -> StudioClient.openMenuKey().getTranslatedKeyMessage().getString(),
               null,
               null,
               this::renderControls
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "profiles",
               4,
               Items.WRITABLE_BOOK,
               "Profiles",
               "Profile",
               "Save and load your styles",
               "Styles speichern und laden",
               () -> this.savedProfiles() + " / " + cfg().profileCount,
               null,
               null,
               this::renderProfiles
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "share",
               4,
               Items.ENDER_CHEST,
               "Share Settings",
               "Einstellungen teilen",
               "Same styles in NoRisk, Modrinth …",
               "Gleiche Styles in NoRisk, Modrinth …",
               null,
               () -> cfg().shareSettings,
               this::setSharing,
               this::renderShare
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "background",
               4,
               Items.PAINTING,
               "Background & Color",
               "Hintergrund & Farbe",
               "Image, window, size, accent color",
               "Bild, Fenster, Größe, Akzentfarbe",
               () -> cfg().background.isEmpty() ? Lang.t("Game", "Spiel") : Lang.t("Image", "Bild"),
               null,
               null,
               (ctx, y, mx, my) -> this.renderAccent(ctx, this.renderWindow(ctx, this.renderBackground(ctx, y, mx, my), mx, my), mx, my)
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "deco",
               4,
               Items.SNOWBALL,
               "Menu Decoration",
               "Menü-Deko",
               "Snow, rain, leaves, own pictures",
               "Schnee, Regen, Blätter, eigene Bilder",
               () -> {
                  for (String[] p : MenuDeco.PARTICLES) {
                     if (!p[0].isEmpty() && p[0].equals(cfg().decoParticle)) {
                        return Lang.t(p[1], p[2]);
                     }
                  }

                  return MenuDeco.anything() ? Lang.t("On", "An") : Lang.t("Off", "Aus");
               },
               null,
               null,
               this::renderDeco
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "design",
               4,
               Items.BRUSH,
               "Menu Design",
               "Menü-Design",
               "Corners, cards, glass, click sound",
               "Ecken, Karten, Glas, Klick-Sound",
               () -> Lang.t(new String[]{"Angled", "Square", "Round"}[cfg().cornerStyle], new String[]{"Schräg", "Eckig", "Rund"}[cfg().cornerStyle]),
               null,
               null,
               this::renderDesign
            )
         );
      this.features
         .add(
            new SettingsScreen.Feature(
               "reset",
               4,
               Items.BARRIER,
               "Reset",
               "Zurücksetzen",
               "Styles or all settings",
               "Styles oder alle Einstellungen",
               null,
               null,
               null,
               this::renderResetAll
            )
         );
   }

   static Item soundIcon(SoundCatalog.Category cat) {
      return switch (cat) {
         case EXPLOSION -> Items.TNT;
         case HIT -> Items.STONE_SWORD;
         case HURT -> Items.REDSTONE;
         case PEARL -> Items.ENDER_PEARL;
         case THROW -> Items.BOW;
         case TOTEM -> Items.TOTEM_OF_UNDYING;
         case EAT -> Items.GOLDEN_APPLE;
         case MACE -> Items.MACE;
         case SHIELD -> Items.SHIELD;
         case ANCHOR -> Items.RESPAWN_ANCHOR;
         case BREAKING -> Items.GLASS;
         case FIRE -> Items.FLINT_AND_STEEL;
         case WEATHER -> Items.WATER_BUCKET;
         case CAVE -> Items.SCULK_SENSOR;
         case XP -> Items.EXPERIENCE_BOTTLE;
         case OTHER -> Items.JUKEBOX;
      };
   }

   private int renderSound(GuiGraphics ctx, int y, int mx, int my, SoundCatalog.Category cat) {
      int w = this.cx2 - this.cx1;
      String title = Lang.t(cat.en, cat.de).toUpperCase(Locale.ROOT);
      y = this.section(ctx, title, y, mx, my, () -> {
         cfg().soundStyles.remove(cat.id);
         cfg().soundVolumes.remove(cat.id);
         cfg().soundKeepMinecraft.remove(cat.id);
      });
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Click a sound: you hear it once and it is used. Only you hear it.",
            "Klick auf einen Sound: du hörst ihn einmal und er wird benutzt. Nur du hörst ihn."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;
      if (cat != SoundCatalog.Category.OTHER) {
         float vol = cfg().soundVolumes.getOrDefault(cat.id, 1.0F);
         this.slider(ctx, this.cx1, y, w, Lang.t("Volume", "Lautstärke"), vol, mx, my, v -> {
            float r = Math.round(v * 100.0F) / 100.0F;
            if (r >= 0.995F) {
               cfg().soundVolumes.remove(cat.id);
            } else {
               cfg().soundVolumes.put(cat.id, r);
            }

            this.changed();
         });
         y += 22;
         String muteLabel = cat == SoundCatalog.Category.HIT
            ? Lang.t(
               "Mute Minecraft's sound when you pick your own (also the \"ouch\" of whoever you hit)",
               "Minecraft-Sound stumm, wenn du einen eigenen nimmst (auch das \"Aua\" von dem, den du schlägst)"
            )
            : Lang.t("Mute Minecraft's sound when you pick your own", "Minecraft-Sound stumm, wenn du einen eigenen nimmst");
         y = this.toggle(ctx, y, muteLabel, SoundStyles.muteMinecraft(cat), mx, my, v -> {
            SoundStyles.setMuteMinecraft(cat, v);
            this.changed();
         });
      }

      y = this.soundRow(ctx, y, mx, my, cat, null);

      for (SoundCatalog.SoundStyle s : SoundStyles.of(cat)) {
         y = this.soundRow(ctx, y, mx, my, cat, s);
      }

      if (cat != SoundCatalog.Category.OTHER) {
         String make = Lang.t("+ Own sound from your file (Sound-Maker)", "+ Eigener Sound aus deiner Datei (Sound-Maker)");
         this.button(ctx, this.cx1, y + 2, this.font.width(make) + 20, 16, make, false, mx, my, () -> this.openSoundMaker(null, List.of()));
         y += 22;
      }

      return y + 4;
   }

   private int soundRow(GuiGraphics ctx, int y, int mx, int my, SoundCatalog.Category cat, SoundCatalog.SoundStyle style) {
      SoundCatalog.SoundStyle current = SoundStyles.selected(cat);
      boolean selected = current == style;
      boolean hover = inside(mx, my, this.cx1, y, this.cx2, y + 18) && this.visible(y, y + 18);
      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, selected ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.withAlpha(-16777216, 0.22F)));
      if (selected) {
         ctx.fillGradient(this.cx1, y + 3, this.cx1 + 2, y + 15, Theme.ACCENT_A, Theme.ACCENT_B);
      }

      int tx = this.cx1 + 8;
      int ty = y + 5;
      int color = !hover && !selected ? -6511697 : -1;

      for (int i = 0; i < 5; i++) {
         ctx.fill(tx + i, ty + i, tx + i + 1, ty + 9 - i, color);
      }

      String name = style == null ? Lang.t("Minecraft (normal)", "Minecraft (normal)") : style.name();
      ctx.drawString(this.font, name, this.cx1 + 20, y + 5, selected ? -1 : (hover ? -920842 : -6511697), false);
      String right = selected
         ? Lang.t("✔ in use", "✔ aktiv")
         : (
            style == null
               ? ""
               : (
                  OwnSounds.isOwn(style)
                     ? Lang.t("own sound", "eigener Sound")
                     : style.files().length + (style.files().length == 1 ? Lang.t(" file", " Datei") : Lang.t(" files", " Dateien"))
               )
         );
      float sc = 0.75F;
      Theme.smallText(
         ctx, this.font, right, this.cx2 - 6 - this.font.width(right) * sc, y + 6, selected ? Theme.ACCENT_SOFT : -10525067, sc, false
      );
      Runnable action = () -> {
         SoundStyles.select(cat, style);
         this.changed();
         SoundStyles.preview(cat, style);
      };
      this.quietActions.add(action);
      this.hot(this.cx1, y, this.cx2, y + 18, action);
      return y + 21;
   }

   private static String changedText(boolean changed) {
      return changed ? Lang.t("Changed", "Geändert") : Lang.t("Normal", "Normal");
   }

   private int savedProfiles() {
      int n = 0;

      for (int i = 1; i <= cfg().profileCount; i++) {
         if (!cfg().profile(i).isEmpty()) {
            n++;
         }
      }

      return n;
   }

   private List<SettingsScreen.Feature> visibleFeatures() {
      List<SettingsScreen.Feature> out = new ArrayList<>();

      for (SettingsScreen.Feature f : this.features) {
         if (f.group() == 3 == soundsView) {
            out.add(f);
         }
      }

      return out;
   }

   private SettingsScreen.Feature selectedFeature() {
      List<SettingsScreen.Feature> list = this.focused ? this.features : this.visibleFeatures();

      for (SettingsScreen.Feature f : list) {
         if (f.id().equals(selectedId)) {
            return f;
         }
      }

      return list.isEmpty() ? this.features.get(0) : list.get(0);
   }

   private void selectFeature(String id) {
      if (!id.equals(selectedId)) {
         selectedId = id;
         this.scroll = this.scrollTarget = 0.0F;
         this.contentHeight = 0.0F;
         this.contentIntro = 1.0F;
         this.helpOpen = false;
         if (this.revealSelected == 0) {
            this.revealSelected = 1;
         }

         this.targetsOpen = false;
         this.waitingKey = null;
         if (this.hexField != null) {
            this.hexField.setFocused(false);
         }
      }
   }

   private void setView(boolean sounds) {
      if (soundsView != sounds) {
         soundsView = sounds;
         this.tileScroll = this.tileScrollTarget = 0.0F;
         SettingsScreen.Feature f = this.selectedFeature();
         this.selectFeature(f.id());
      }
   }

   private static ModConfig cfg() {
      return ModConfig.get();
   }

   @Override
   protected void initScaled() {
      this.layout();
      this.initWidgets();
   }

   @Override
   protected void onWindowMoved() {
      this.layout();
   }

   private void layout() {
      this.pw = Math.min(this.vw - 10, this.focused ? 560 : 720);
      this.ph = Math.min(this.vh - 10, this.focused && this.pageH > 0.0F ? Math.round(this.pageH) : 430);
      int[] pos = this.windowPos(this.focused ? "settingsPage" : "settings", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.segY = this.py + 30 + 7;
      this.cy1 = this.segY + 26;
      this.cy2 = this.py + this.ph - 42;
      int navW = Math.max(150, Math.min(214, (this.pw - 34) * 31 / 100));
      this.tx1 = this.px + 12;
      this.tx2 = this.tx1 + navW;
      this.dx1 = this.tx2 + 12;
      this.dx2 = this.px + this.pw - 12;
      this.cx1 = this.dx1 + 12;
      this.cx2 = this.dx2 - 16;
      if (this.focused) {
         this.dx1 = this.px + 12;
         this.cx1 = this.dx1 + 12;
         this.cy2 = this.py + this.ph - 28;
      }
   }

   private void initWidgets() {
      this.hexField = new EditBox(this.font, 0, 0, 52, 10, Component.literal(Lang.t("Color", "Farbe")));
      this.hexField.setBordered(false);
      this.hexField.setMaxLength(7);
      this.hexField.setTextColor(-920842);
      this.hexField.setValue(String.format("#%06X", cfg().accentA & 16777215));
      this.addRenderableWidget(this.hexField);
      this.itemSearch = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Search item", "Item suchen")));
      this.itemSearch.setBordered(false);
      this.itemSearch.setMaxLength(32);
      this.itemSearch.setTextColor(-920842);
      this.itemSearch
         .setHint(
            Component.literal(Lang.t("Search any item … (e.g. sword, pearl)", "Jedes Item suchen … (z. B. Schwert, Perle)")).withColor(-10525067)
         );
      this.itemSearch.setValue(itemSearchText);
      this.itemSearch.setResponder(t -> {
         itemSearchText = t;
         this.scroll = this.scrollTarget = 0.0F;
      });
      this.itemSearch.visible = false;
      this.addRenderableWidget(this.itemSearch);
      this.particleSearch = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Search particle", "Partikel suchen")));
      this.particleSearch.setBordered(false);
      this.particleSearch.setMaxLength(32);
      this.particleSearch.setTextColor(-920842);
      this.particleSearch
         .setHint(
            Component.literal(Lang.t("Search all particles … (e.g. gust, crit)", "Alle Partikel suchen … (z. B. gust, crit)")).withColor(-10525067)
         );
      this.particleSearch.setValue(particleSearchText);
      this.particleSearch.setResponder(t -> particleSearchText = t);
      this.particleSearch.visible = false;
      this.addRenderableWidget(this.particleSearch);
      this.ttField = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Text above head", "Text über dem Kopf")));
      this.ttField.setBordered(false);
      this.ttField.setTextColor(-920842);
      this.fillTtField();
      this.ttField.setResponder(t -> {
         String now = cfg().ttCustom ? cfg().ttText : cfg().ttName;
         if (!t.trim().equals(now)) {
            if (cfg().ttCustom) {
               cfg().ttText = t.trim();
            } else {
               cfg().ttName = t.trim();
            }

            this.ttChanged();
         }
      });
      this.ttField.visible = false;
      this.addRenderableWidget(this.ttField);
      this.nickField = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Own name", "Eigener Name")));
      this.nickField.setBordered(false);
      this.nickField.setMaxLength(32);
      this.nickField.setTextColor(-920842);
      this.nickField.setHint(Component.literal(Lang.t("how you see yourself, e.g. Max", "wie du dich siehst, z. B. Max")).withColor(-10525067));
      this.nickField.setValue(cfg().nickName);
      this.nickField.setResponder(t -> {
         cfg().nickName = t.trim();
         if (!cfg().nickName.isEmpty()) {
            cfg().nickOn = true;
         }

         this.changed();
      });
      this.nickField.visible = false;
      this.addRenderableWidget(this.nickField);
      this.pocketField = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Player name", "Spielername")));
      this.pocketField.setBordered(false);
      this.pocketField.setMaxLength(16);
      this.pocketField.setTextColor(-920842);
      this.pocketField
         .setHint(
            Component.literal(Lang.t("player name, e.g. Astra (empty = your skin)", "Spielername, z. B. Astra (leer = dein Skin)"))
               .withColor(-10525067)
         );
      this.pocketField.setValue(cfg().pocketName);
      this.pocketField.setResponder(t -> {
         cfg().pocketName = t.trim();
         this.changed();
      });
      this.pocketField.visible = false;
      this.addRenderableWidget(this.pocketField);
      this.setupField = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Setup name", "Setup-Name")));
      this.setupField.setBordered(false);
      this.setupField.setMaxLength(24);
      this.setupField.setTextColor(-920842);
      this.setupField.setHint(Component.literal(Lang.t("name, e.g. Pink Crystal", "Name, z. B. Pink Crystal")).withColor(-10525067));
      this.setupField.setValue(setupText);
      this.setupField.moveCursorToStart(false);
      this.setupField.setResponder(t -> setupText = t);
      this.setupField.visible = false;
      this.addRenderableWidget(this.setupField);
      this.profileNameField = new EditBox(this.font, 0, 0, 100, 10, Component.literal(Lang.t("Profile name", "Profil-Name")));
      this.profileNameField.setBordered(false);
      this.profileNameField.setMaxLength(24);
      this.profileNameField.setTextColor(-920842);
      this.profileNameField.setHint(Component.literal(Lang.t("Name …", "Name …")).withColor(-10525067));
      this.profileNameField.setResponder(t -> {
         if (this.editingProfile > 0) {
            cfg().setProfileName(this.editingProfile, t);
            cfg().saveProfilesOnly();
         }
      });
      this.profileNameField.visible = false;
      this.addRenderableWidget(this.profileNameField);
      this.autoTextField = new EditBox(this.font, 0, 0, 100, 10, Component.literal("Autotext"));
      this.autoTextField.setBordered(false);
      this.autoTextField.setMaxLength(256);
      this.autoTextField.setTextColor(-920842);
      this.autoTextField.setHint(Component.literal(Lang.t("e.g. I am Max", "z. B. Ich heiße Max")).withColor(-10525067));
      this.autoTextField.setResponder(t -> {
         List<ModConfig.AutoTextEntry> list = cfg().autoTexts;
         if (this.autoTextEditing >= 0 && this.autoTextEditing < list.size()) {
            list.get(this.autoTextEditing).text = t;
            this.changed();
         }
      });
      this.autoTextField.visible = false;
      this.addRenderableWidget(this.autoTextField);
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      long now = Util.getMillis();
      float dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1000.0F);
      this.lastFrame = now;
      this.frameDt = dt;
      this.contentIntro = Math.max(0.0F, this.contentIntro - dt * 5.0F);
      this.hots.clear();
      this.quietActions.clear();
      this.sliders.clear();
      this.wheels.clear();
      this.pickerCounter = 0;
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 30);
      String back = Lang.t("‹ Back", "‹ Zurück");
      int backW = this.font.width(back) + 14;
      int bx = this.px + 10 + 4;
      this.button(ctx, bx, this.py + 7, backW, 16, back, false, mx, my, this::onClose);
      int lx = bx + backW + 10;
      Theme.gradientText(ctx, this.font, "ASTRA", lx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      int sep = lx + this.font.width("ASTRA") + 6;
      String state = this.dirty ? Lang.t("● Saves when you leave", "● Wird beim Verlassen gespeichert") : Lang.t("✔ Saved", "✔ Gespeichert");
      float sc = 0.75F;
      boolean overCount = !this.targetsOpen && Theme.overCount(mx, my, this.countLeft, this.countRight, this.py);
      this.countLeft = sep;
      this.countRight = Theme.logoLabel(
         ctx, this.font, Lang.t("SETTINGS", "EINSTELLUNGEN"), sep, this.py, this.px + this.pw - 18 - this.font.width(state) * sc, overCount
      );
      if (overCount) {
         ctx.setTooltipForNextFrame(this.font, Component.literal(Theme.countTip()), realMx, realMy);
      }

      Theme.smallText(
         ctx,
         this.font,
         state,
         this.px + this.pw - 12 - this.font.width(state) * sc,
         this.py + 13,
         this.dirty ? -680437 : -10525067,
         sc,
         false
      );
      this.hexField.visible = false;
      this.itemSearch.visible = false;
      this.particleSearch.visible = false;
      this.ttField.visible = false;
      this.nickField.visible = false;
      this.pocketField.visible = false;
      this.setupField.visible = false;
      this.autoTextField.visible = false;
      this.profileNameField.visible = false;
      if (!this.focused) {
         int soundCount = 0;

         for (SettingsScreen.Feature f : this.features) {
            if (f.group() == 3) {
               soundCount++;
            }
         }

         int half = (this.tx2 - this.tx1 - 3) / 2;
         this.segTab(
            ctx,
            this.tx1,
            this.segY,
            half,
            Lang.t("Settings", "Einstellungen"),
            this.features.size() - soundCount,
            !soundsView,
            mx,
            my,
            () -> this.setView(false)
         );
         this.segTab(ctx, this.tx1 + half + 3, this.segY, this.tx2 - this.tx1 - half - 3, "Sounds", soundCount, soundsView, mx, my, () -> this.setView(true));
      }

      boolean soundReset = soundsView && (!this.focused || this.selectedFeature().id().startsWith("sound_"));
      int titleRight = soundReset ? this.resetSoundsButton(ctx, mx, my) - 8 : this.dx2;
      if (Help.has(this.selectedFeature().id())) {
         int qx = titleRight - 18;
         boolean qHover = inside(mx, my, qx, this.segY + 1, qx + 16, this.segY + 17);
         Theme.round(
            ctx,
            qx,
            this.segY + 1,
            qx + 16,
            this.segY + 17,
            this.helpOpen ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, qHover ? 0.6F : 0.2F) : (qHover ? Theme.CARD_HOVER : Theme.withAlpha(-1, 0.08F))
         );
         ctx.drawString(this.font, "?", qx + 6, this.segY + 5, !this.helpOpen && !qHover ? -6511697 : -1, false);
         this.hot(qx, this.segY + 1, qx + 16, this.segY + 17, () -> {
            this.helpOpen = !this.helpOpen;
            this.scroll = this.scrollTarget = 0.0F;
         });
         titleRight = qx - 6;
      }

      this.pageTitle(ctx, this.selectedFeature(), this.dx1 + 2, this.segY, titleRight);
      if (!this.focused) {
         this.renderNav(ctx, mx, my, dt);
      }

      Theme.round(ctx, this.dx1, this.cy1 - 2, this.dx2, this.cy2 + 2, Theme.withAlpha(-16777216, 0.18F));
      float max = Math.max(0.0F, this.contentHeight - (this.cy2 - this.cy1));
      if (this.contentHeight > 0.0F) {
         this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      }

      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * (1.0F - (float)Math.exp(-dt * 16.0F));
      if (Math.abs(this.scrollTarget - this.scroll) < 0.2F) {
         this.scroll = this.scrollTarget;
      }

      ctx.enableScissor(this.dx1 + 1, this.cy1, this.dx2 - 1, this.cy2);
      int top = this.cy1 - Math.round(this.scroll) + Math.round(12.0F * this.contentIntro * this.contentIntro);
      this.inContentPass = true;
      this.openSection = null;
      int y = top;
      if (this.helpOpen) {
         y = this.helpBox(ctx, top, this.selectedFeature().id());
      }

      y = this.selectedFeature().render().render(ctx, y, mx, my);
      this.closeSection(y);
      this.inContentPass = false;
      this.contentHeight = y - top + 8;
      if (this.focused) {
         float want = Math.max(150.0F, Math.min(430.0F, this.cy1 - this.py + this.contentHeight + 30.0F));
         this.pageH = this.pageH <= 0.0F ? want : this.pageH + (want - this.pageH) * (1.0F - (float)Math.exp(-dt * 16.0F));
         if (Math.round(this.pageH) != this.ph) {
            this.layout();
         }
      }

      if (this.contentIntro > 0.0F) {
         ctx.fill(this.dx1 + 1, this.cy1, this.dx2 - 1, this.cy2, Theme.withAlpha(Theme.PANEL, this.contentIntro * 0.85F));
      }

      ctx.disableScissor();
      if (max > 0.0F) {
         scrollbar(ctx, this.dx2 - 6, this.cy1, this.cy2, this.scroll, max, mx >= this.dx1 && mx < this.dx2 && my >= this.cy1 && my < this.cy2);
      }

      this.popupHots.clear();
      if (this.targetsOpen && this.targetsBtn != null) {
         this.renderSwingTargets(ctx, mx, my);
      }

      int fy = this.py + this.ph - 23;
      if (this.toast != null && now < this.toastUntil) {
         float a = Math.max(0.05F, Math.min(1.0F, (float)(this.toastUntil - now) / 400.0F));
         ctx.drawString(this.font, this.toast, this.px + 12, fy + 4, Theme.withAlpha(Theme.ACCENT_SOFT, a), false);
      } else if (!this.focused) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t(
               "Pick a feature on the left - its settings open on the right. Each box has its own Reset.",
               "Links eine Funktion wählen - rechts öffnen sich ihre Einstellungen. Jeder Kasten hat ein eigenes Zurücksetzen."
            ),
            this.px + 12,
            fy + 5,
            -10525067,
            0.75F,
            false
         );
      }

      if (!this.focused) {
         this.button(ctx, this.px + this.pw - 12 - 80, fy, 80, 16, Lang.t("Save", "Speichern"), true, mx, my, () -> {
            cfg().save();
            this.dirty = false;
            this.showToast(Lang.t("Settings saved", "Einstellungen gespeichert"));
         });
      }

      if (this.selectedFeature().id().equals("background")) {
         float csc = 0.75F;
         Theme.smallText(
            ctx,
            this.font,
            "credits - discord.gg/mariomods",
            this.px + this.pw - 12 - this.font.width("credits - discord.gg/mariomods") * csc,
            this.focused ? fy + 5 : fy - 14,
            -6511697,
            csc,
            false
         );
      }

      this.renderWidgets(ctx, mx, my, delta);
   }

   private void renderNav(GuiGraphics ctx, int mx, int my, float dt) {
      List<SettingsScreen.Feature> list = this.visibleFeatures();
      SettingsScreen.Feature selected = this.selectedFeature();
      int[] rowY = new int[list.size()];
      List<int[]> headers = new ArrayList<>();
      int ly = 0;
      int lastGroup = -1;

      for (int i = 0; i < list.size(); i++) {
         SettingsScreen.Feature f = list.get(i);
         if (!soundsView && f.group() != lastGroup) {
            if (lastGroup != -1) {
               ly += 4;
            }

            int count = 0;

            for (SettingsScreen.Feature g : list) {
               if (g.group() == f.group()) {
                  count++;
               }
            }

            headers.add(new int[]{ly, f.group(), count});
            ly += 15;
            lastGroup = f.group();
         }

         rowY[i] = ly;
         ly += 22;
      }

      this.tileContentH = ly - 2 + 4;
      float max = Math.max(0.0F, this.tileContentH - (this.cy2 - this.cy1));
      int selIndex = list.indexOf(selected);
      if (this.revealSelected != 0 && selIndex >= 0) {
         float view = this.cy2 - this.cy1;
         float top = rowY[selIndex];
         float bottom = top + 20.0F;
         if (bottom > this.tileScrollTarget + view) {
            this.tileScrollTarget = bottom - view + 4.0F;
         } else if (top < this.tileScrollTarget) {
            this.tileScrollTarget = top - 15.0F - 2.0F;
         }

         if (this.revealSelected == 2) {
            this.tileScroll = Math.max(0.0F, Math.min(max, this.tileScrollTarget));
         }

         this.revealSelected = 0;
      }

      this.tileScrollTarget = Math.max(0.0F, Math.min(max, this.tileScrollTarget));
      this.tileScroll = this.tileScroll + (this.tileScrollTarget - this.tileScroll) * (1.0F - (float)Math.exp(-dt * 16.0F));
      if (Math.abs(this.tileScrollTarget - this.tileScroll) < 0.2F) {
         this.tileScroll = this.tileScrollTarget;
      }

      ctx.enableScissor(this.tx1 - 1, this.cy1 - 2, this.tx2 + 1, this.cy2 + 2);
      this.inContentPass = true;

      for (int[] h : headers) {
         int hy = this.cy1 + h[0] - Math.round(this.tileScroll);
         if (hy <= this.cy2 && hy + 15 >= this.cy1) {
            String name = Lang.t(GROUP_NAMES[h[1]][0], GROUP_NAMES[h[1]][1]).toUpperCase(Locale.ROOT);
            float sc = 0.75F;
            ctx.fillGradient(this.tx1, hy + 2, this.tx1 + 2, hy + 9, Theme.ACCENT_A, Theme.ACCENT_B);
            Theme.smallText(ctx, this.font, name, this.tx1 + 6, hy + 3, Theme.ACCENT_SOFT, sc, false);
            int nameEnd = this.tx1 + 6 + Math.round(this.font.width(name) * sc);
            String count = String.valueOf(h[2]);
            Theme.smallText(ctx, this.font, count, nameEnd + 4, hy + 3, -10525067, sc, false);
            int lineX = nameEnd + 10 + Math.round(this.font.width(count) * sc);
            Theme.hGradient(ctx, lineX, hy + 6, this.tx2, hy + 7, Theme.withAlpha(-1, 0.14F), Theme.withAlpha(-1, 0.02F));
         }
      }

      int x1 = this.tx1;
      int x2 = this.tx2;
      float sc = 0.7F;

      for (int i = 0; i < list.size(); i++) {
         SettingsScreen.Feature f = list.get(i);
         int y = this.cy1 + rowY[i] - Math.round(this.tileScroll);
         if (y <= this.cy2 && y + 20 >= this.cy1) {
            boolean sel = f == selected;
            boolean hover = inside(mx, my, x1, y, x2, y + 20) && this.visible(y, y + 20);
            float hv = this.anim("tilehover:" + f.id(), hover ? 1.0F : 0.0F);
            float sv = this.anim("tilesel:" + f.id(), sel ? 1.0F : 0.0F);
            if (hv > 0.02F || sv > 0.02F) {
               int bg = Theme.lerpColor(Theme.withAlpha(Theme.CARD_HOVER, hv), Theme.ITEM_SELECTED, sv);
               Theme.round(ctx, x1, y, x2, y + 20, bg);
            }

            if (sv > 0.02F) {
               int barH = Math.round(14.0F * sv);
               int mid = y + 10;
               ctx.fillGradient(x1, mid - barH / 2, x1 + 2, mid + barH / 2, Theme.ACCENT_A, Theme.ACCENT_B);
            }

            this.crispItem(ctx, f.icon(), x1 + 13, y + 10.0F, 16.0F);
            this.hot(x1, y, x2, y + 20, () -> this.selectFeature(f.id()));
            int right = x2 - 6;
            if (f.on() == null) {
               if (f.status() != null) {
                  String st = Theme.ellipsize(this.font, f.status().get(), Math.round((x2 - x1) * 0.4F / sc));
                  float sw = this.font.width(st) * sc;
                  Theme.smallText(ctx, this.font, st, x2 - 6 - sw, y + 7, sel ? Theme.ACCENT_SOFT : -10525067, sc, false);
                  right = Math.round(x2 - 6 - sw - 4.0F);
               }
            } else {
               boolean on = f.on().get();
               int sx = x2 - 24;
               int sy = y + 5;
               boolean overSwitch = inside(mx, my, sx - 3, sy - 3, sx + 21, sy + 13) && this.visible(sy, sy + 10);
               switchPill(ctx, sx, sy, 18, 10, this.anim("tileswitch:" + f.id(), on ? 1.0F : 0.0F), overSwitch);
               this.hot(sx - 3, sy - 3, sx + 21, sy + 13, () -> {
                  f.setOn().accept(!on);
                  this.changed();
                  HitColor.refresh();
               });
               right = sx - 4;
            }

            String name = Lang.t(f.en(), f.de());
            int color = sel ? -1 : Theme.lerpColor(-6511697, -920842, hv);
            ctx.drawString(this.font, Theme.ellipsize(this.font, name, right - (x1 + 25)), x1 + 25, y + 6, color, false);
         }
      }

      this.inContentPass = false;
      ctx.disableScissor();
      if (max > 0.0F) {
         scrollbar(ctx, this.tx2 + 4, this.cy1, this.cy2, this.tileScroll, max, mx >= this.tx1 && mx < this.dx1 && my >= this.cy1 && my < this.cy2);
      }
   }

   private void pageTitle(GuiGraphics ctx, SettingsScreen.Feature f, int x, int y, int right) {
      this.crispItem(ctx, f.icon(), x + 8, y + 9, 16.0F);
      String name = Lang.t(f.en(), f.de());
      ctx.drawString(this.font, Theme.ellipsize(this.font, name, right - x - 22), x + 21, y + 1, -1, false);
      float sc = 0.75F;
      String desc = Lang.t(f.descEn(), f.descDe());
      Theme.smallText(ctx, this.font, Theme.ellipsize(this.font, desc, Math.round((right - x - 22) / sc)), x + 21, y + 11, -10525067, sc, false);
   }

   private int helpBox(GuiGraphics ctx, int y, String featureId) {
      String[] lines = Help.text(featureId);
      y += 6;
      Integer h = this.sectionHeights.get("?help");
      if (h != null && h > 0) {
         Theme.round(ctx, this.cx1 - 8, y, this.cx2 + 8, y + h, Theme.withAlpha(Theme.ACCENT_A, 0.16F));
      }

      Theme.label(ctx, this.font, Lang.t("HOW IT WORKS", "SO GEHT'S"), this.cx1, y + 6, Theme.ACCENT_SOFT);
      y += 20;

      for (String line : lines) {
         y = this.note(ctx, line, y, -920842);
      }

      this.sectionHeights.put("?help", y - y + 2);
      return y + 2;
   }

   private void segTab(GuiGraphics ctx, int x, int y, int w, String label, int count, boolean active, int mx, int my, Runnable action) {
      this.button(ctx, x, y, w, 18, "", active, mx, my, action);
      boolean hover = inside(mx, my, x, y, x + w, y + 18);
      String num = String.valueOf(count);
      float sc = 0.75F;
      int badgeW = Math.round(this.font.width(num) * sc) + 9;
      String shown = Theme.ellipsize(this.font, label, w - badgeW - 14);
      int lx = x + (w - this.font.width(shown) - 5 - badgeW) / 2;
      ctx.drawString(this.font, shown, lx, y + 5, active ? -1 : (hover ? -920842 : -6511697), active);
      int bx = lx + this.font.width(shown) + 5;
      pill(ctx, bx, y + 4, bx + badgeW, y + 14, Theme.withAlpha(-1, active ? 0.24F : 0.08F));
      Theme.smallText(ctx, this.font, num, bx + 4.5F, y + 6, active ? -1 : -10525067, sc, false);
   }

   private int resetSoundsButton(GuiGraphics ctx, int mx, int my) {
      boolean armed = Util.getMillis() < this.resetSoundsArmedUntil;
      String normal = Lang.t("Reset all sounds", "Alle Sounds zurücksetzen");
      String sure = Lang.t("Sure? Click again", "Wirklich? Nochmal klicken");
      int w = Math.max(this.font.width(normal), this.font.width(sure)) + 16;
      this.dangerButton(ctx, this.dx2 - w, this.segY, w, 18, armed ? sure : normal, mx, my, () -> {
         if (Util.getMillis() < this.resetSoundsArmedUntil) {
            cfg().resetFields("soundStyles", "soundVolumes", "soundKeepMinecraft", "muteAttackSounds", "muteHurtSounds");
            this.resetSoundsArmedUntil = 0L;
            this.changed();
            this.showToast(Lang.t("All sounds reset to Minecraft", "Alle Sounds auf Minecraft zurückgesetzt"));
         } else {
            this.resetSoundsArmedUntil = Util.getMillis() + 3000L;
         }
      });
      return this.dx2 - w;
   }

   private float anim(String key, float target) {
      Float cur = this.anims.get(key);
      float v = cur == null ? target : cur + (target - cur) * (1.0F - (float)Math.exp(-this.frameDt * 18.0F));
      if (Math.abs(target - v) < 0.01F) {
         v = target;
      }

      this.anims.put(key, v);
      return v;
   }

   private static void pill(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      if (!Theme.pill(ctx, x1, y1, x2, y2, color)) {
         int w = x2 - x1;
         int h = y2 - y1;
         if (w > 0 && h > 0) {
            boolean wide = w >= h;
            int n = wide ? h : w;
            float r = n / 2.0F;

            for (int i = 0; i < n; i++) {
               float d = r - (i + 0.5F);
               int inset = Math.round(r - (float)Math.sqrt(Math.max(0.0F, r * r - d * d)));
               if (wide) {
                  ctx.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
               } else {
                  ctx.fill(x1 + i, y1 + inset, x1 + i + 1, y2 - inset, color);
               }
            }
         }
      }
   }

   private static void switchPill(GuiGraphics ctx, int x, int y, int w, int h, float t, boolean hover) {
      pill(ctx, x, y, x + w, y + h, Theme.lerpColor(hover ? -12959922 : -14012870, hover ? Theme.ACCENT_B : Theme.ACCENT_A, t));
      int k = h - 4;
      int kx = x + 2 + Math.round((w - 4 - k) * t);
      int knob = com.astra.gui.lab.Lab.on() ? Theme.lerpColor(com.astra.gui.lab.Lab.d().knobOff, com.astra.gui.lab.Lab.d().knobOn, t) : -1;
      pill(ctx, kx, y + 2, kx + k, y + 2 + k, knob);
   }

   private static void scrollbar(GuiGraphics ctx, int x, int top, int bottom, float scroll, float max, boolean hover) {
      int trackH = bottom - top;
      int thumbH = Math.max(16, Math.round(trackH * trackH / (trackH + max)));
      int thumbY = top + Math.round((trackH - thumbH) * (scroll / max));
      pill(ctx, x, top, x + 3, bottom, Theme.withAlpha(-1, 0.04F));
      pill(ctx, x, thumbY, x + 3, thumbY + thumbH, hover ? Theme.withAlpha(Theme.ACCENT_SOFT, 0.75F) : -12959920);
   }

   private int renderBackground(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("BACKGROUND", "HINTERGRUND"), y, mx, my, "background", "darken");
      List<String> images = Backgrounds.list();
      int perRow = Math.max(1, (w + 6) / 70);
      List<Backgrounds.Builtin> builtins = Backgrounds.BUILTIN;
      int total = 1 + builtins.size() + images.size() + 1;

      for (int i = 0; i < total; i++) {
         int tx = this.cx1 + i % perRow * 70;
         int ty = y + i / perRow * 42;
         if (i == 0) {
            this.gameTile(ctx, tx, ty, c.background.isEmpty(), mx, my);
         } else if (i <= builtins.size()) {
            Backgrounds.Builtin b = builtins.get(i - 1);
            this.imageTile(ctx, b.key(), Lang.t(b.label(), b.labelDe()), tx, ty, mx, my);
         } else if (i <= builtins.size() + images.size()) {
            this.imageTile(ctx, images.get(i - 1 - builtins.size()), null, tx, ty, mx, my);
         } else {
            this.addTile(ctx, tx, ty, mx, my);
         }
      }

      y += (total + perRow - 1) / perRow * 42;
      float sc = 0.75F;
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("PNG or JPG. You can also just drag images onto this window.", "PNG oder JPG. Du kannst Bilder auch einfach auf dieses Fenster ziehen."),
         this.cx1,
         y + 1,
         -10525067,
         sc,
         false
      );
      this.button(ctx, this.cx2 - 88, y - 3, 88, 14, Lang.t("Open folder", "Ordner öffnen"), false, mx, my, () -> {
         try {
            Files.createDirectories(ModConfig.backgroundsDir());
         } catch (Exception var1) {
         }

         FileDialogs.openFolder(ModConfig.backgroundsDir());
      });
      y += 16;
      this.slider(ctx, this.cx1, y, w, Lang.t("Darken background", "Hintergrund abdunkeln"), c.darken, mx, my, v -> {
         cfg().darken = v;
         this.changed();
      });
      return y + 24;
   }

   private void lookPreview(GuiGraphics ctx, int x, int y, int w, String name, ModConfig.Look look, ModConfig c, int mx, int my) {
      int bottom = y + 92;
      boolean selected = c.look == look;
      boolean hover = inside(mx, my, x, y, x + w, bottom) && this.visible(y, bottom);
      this.hot(x, y, x + w, bottom, () -> {
         cfg().look = look;
         this.changed();
      });
      if (this.visible(y, bottom)) {
         int label = bottom - 16;
         int ground = label - 14;
         ctx.fillGradient(x, y, x + w, ground, -12619823, -5715980);
         ctx.fill(x + w - 22, y + 4, x + w - 6, y + 20, 822081474);
         ctx.fill(x + w - 19, y + 7, x + w - 9, y + 17, -3416);
         ctx.fillGradient(x, ground, x + w, label, -9588664, -12686546);
         int[] col = Theme.lookColors(c, look);
         boolean flat = look == ModConfig.Look.FLAT;
         int wx1 = x + 9;
         int wy1 = y + 7;
         int wx2 = x + w - 9;
         int wy2 = label - 6;
         if (!flat) {
            ctx.fill(wx1 + 2, wy1 + 3, wx2 + 2, wy2 + 3, 1342177280);
         }

         Theme.round(ctx, wx1, wy1, wx2, wy2, col[0]);
         if (!flat) {
            Theme.outline(ctx, wx1, wy1, wx2, wy2, col[1]);
         }

         Theme.hGradient(ctx, wx1 + 5, wy1 + 3, wx1 + 21, wy1 + 5, Theme.ACCENT_SOFT, Theme.ACCENT_B);
         Theme.hGradient(ctx, wx1 + 1, wy1 + 8, wx2 - 1, wy1 + 9, Theme.ACCENT_A, Theme.withAlpha(Theme.ACCENT_B, 0.25F));
         int top = wy1 + 12;
         int end = wy2 - 4;
         int listX2 = wx1 + (wx2 - wx1) * 3 / 10;
         ctx.fill(wx1 + 4, top, listX2, end, col[2]);
         int rowH = Math.max(4, (end - top - 2) / 3);

         for (int r = 0; r < 3; r++) {
            int ry = top + 1 + r * rowH;
            if (r == 0) {
               ctx.fill(wx1 + 5, ry, listX2 - 1, ry + rowH - 1, col[4]);
               ctx.fill(wx1 + 5, ry, wx1 + 6, ry + rowH - 1, Theme.ACCENT_B);
            }

            ctx.fill(wx1 + 8, ry + rowH / 2 - 1, listX2 - 4, ry + rowH / 2, Theme.withAlpha(-1, r == 0 ? 0.65F : 0.28F));
         }

         int cols = 3;
         int gap = 3;
         int cardsX = listX2 + 3;
         int cw = (wx2 - 4 - cardsX - (cols - 1) * gap) / cols;
         int ch = (end - top - gap) / 2;
         int[] tints = new int[]{Theme.ACCENT_B, -11556609, -19641, -12855153, Theme.ACCENT_SOFT, -37941};

         for (int i = 0; i < cols * 2; i++) {
            int cx = cardsX + i % cols * (cw + gap);
            int cy = top + i / cols * (ch + gap);
            ctx.fill(cx, cy, cx + cw, cy + ch, col[3]);
            int m = Math.max(2, Math.min(cw, ch) / 2 - 3);
            int mx0 = cx + cw / 2;
            int my0 = cy + ch / 2;
            ctx.fillGradient(mx0 - m, my0 - m, mx0 + m, my0 + m, tints[i], Theme.lerpColor(tints[i], -16777216, 0.35F));
            if (i == 0) {
               Theme.outline(ctx, cx, cy, cx + cw, cy + ch, Theme.ACCENT_B);
            }
         }

         if (selected) {
            Theme.hGradient(ctx, x, label, x + w, bottom, Theme.withAlpha(Theme.ACCENT_A, 0.75F), Theme.withAlpha(Theme.ACCENT_B, 0.55F));
         } else {
            ctx.fill(x, label, x + w, bottom, hover ? Theme.CARD_HOVER : Theme.CARD);
         }

         String text = selected ? "✔ " + name : name;
         ctx.drawString(
            this.font, text, x + (w - this.font.width(text)) / 2, label + 4, selected ? -1 : (hover ? -920842 : -6511697), false
         );
         if (selected) {
            Theme.accentOutline(ctx, x, y, x + w, bottom, 1.0F);
         } else if (hover) {
            Theme.outline(ctx, x, y, x + w, bottom, -1862270977);
         }
      }
   }

   private int renderWindow(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("WINDOW", "FENSTER"), y, mx, my, "look", "menuSize", "panelOpacity");
      int lookW = (w - 12) / LOOK_NAMES.length;

      for (int i = 0; i < LOOK_NAMES.length; i++) {
         ModConfig.Look look = ModConfig.Look.values()[i];
         this.lookPreview(ctx, this.cx1 + i * (lookW + 6), y, lookW, Lang.t(LOOK_NAMES[i], LOOK_NAMES_DE[i]), look, c, mx, my);
      }

      y += 98;
      float size = this.pendingSize != null ? this.pendingSize : c.menuSize;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Math.abs(size - 0.5F) < 0.005F ? Lang.t("Menu size (default)", "Menügröße (Standard)") : Lang.t("Menu size", "Menügröße"),
         size,
         mx,
         my,
         v -> this.pendingSize = Math.round(v * 100.0F) / 100.0F
      );
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Window opacity", "Deckkraft des Fensters"), c.panelOpacity, mx, my, v -> {
         cfg().panelOpacity = Math.max(0.2F, v);
         this.changed();
      });
      return y + 24;
   }

   private int renderAccent(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ACCENT COLOR", "AKZENTFARBE"), y, mx, my, "accentA", "accentB");
      int x = this.cx1;

      for (int[] preset : Theme.ACCENT_PRESETS) {
         boolean active = (c.accentA | 0xFF000000) == preset[0] && (c.accentB | 0xFF000000) == preset[1];
         boolean hover = inside(mx, my, x, y, x + 18, y + 18);
         Theme.hGradient(ctx, x + 2, y + 2, x + 16, y + 16, preset[0], preset[1]);
         if (active || hover) {
            Theme.outline(ctx, x, y, x + 18, y + 18, active ? -1 : -2130706433);
         }

         this.hot(x, y, x + 18, y + 18, () -> {
            cfg().accentA = preset[0];
            cfg().accentB = preset[1];
            this.hexField.setValue(String.format("#%06X", preset[0] & 16777215));
            this.changed();
         });
         x += 22;
      }

      x += 8;
      Theme.round(ctx, x, y + 1, x + 62, y + 17, Theme.FIELD);
      if (this.hexField.isFocused()) {
         Theme.accentOutline(ctx, x, y + 1, x + 62, y + 17, 1.0F);
      }

      this.placeHexField(x + 5, y + 5);
      String applyLabel = Lang.t("Apply", "Übernehmen");
      this.button(ctx, x + 66, y + 1, this.font.width(applyLabel) + 14, 16, applyLabel, false, mx, my, this::applyHex);
      return y + 26;
   }

   private int renderParticles(GuiGraphics ctx, int y, int mx, int my) {
      List<String> off = cfg().hiddenParticles;
      y = this.section(ctx, Lang.t("PARTICLES", "PARTIKEL"), y, mx, my, "hiddenParticles");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Switch off what you don't want to see. Only for you - the server doesn't notice.",
            "Schalte aus, was du nicht sehen willst. Nur für dich - der Server merkt nichts."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;

      for (ParticleFilter.Group g : ParticleFilter.GROUPS) {
         boolean on = g.ids().stream().noneMatch(off::contains);
         y = this.toggle(ctx, y, Lang.t(g.en(), g.de()), on, mx, my, v -> {
            if (v) {
               cfg().hiddenParticles.removeAll(g.ids());
            } else {
               for (String idx : g.ids()) {
                  if (!cfg().hiddenParticles.contains(idx)) {
                     cfg().hiddenParticles.add(idx);
                  }
               }
            }

            this.changed();
         });
      }

      y += 6;
      y = this.section(ctx, Lang.t("ALL PARTICLES", "ALLE PARTIKEL"), y, mx, my, "hiddenParticles");
      Theme.round(ctx, this.cx1, y, this.cx2, y + 16, Theme.FIELD);
      if (this.particleSearch.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 16, 1.0F);
      }

      this.particleSearch.setX(this.cx1 + 6);
      this.particleSearch.setY(y + 4);
      this.particleSearch.setWidth(this.cx2 - this.cx1 - 12);
      this.particleSearch.visible = this.visible(y, y + 16);
      y += 22;
      String q = this.particleSearch.getValue().trim().toLowerCase(Locale.ROOT).replace(' ', '_');
      List<Identifier> ids = new ArrayList<>(BuiltInRegistries.PARTICLE_TYPE.keySet());
      ids.sort(Comparator.comparing(Identifier::toString));

      for (Identifier id : ids) {
         if (q.isEmpty() || id.getPath().contains(q)) {
            String key = id.toString();
            y = this.toggle(ctx, y, particleName(id), !off.contains(key), mx, my, v -> {
               if (v) {
                  cfg().hiddenParticles.remove(key);
               } else if (!cfg().hiddenParticles.contains(key)) {
                  cfg().hiddenParticles.add(key);
               }

               this.changed();
            });
         }
      }

      return y + 6;
   }

   private int renderTotemPop(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("TOTEM IN YOUR HAND", "TOTEM IN DER HAND"), y, mx, my, "totemSteady");
      y = this.note(
         ctx,
         Lang.t(
            "On: when you look around, the totem moves with you right away. Off: it lags behind a little, like in Minecraft.",
            "An: Schaust du dich um, geht das Totem sofort mit. Aus: Es zieht ein bisschen hinterher, wie bei Minecraft."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Totem moves with the camera", "Totem bewegt sich mit der Kamera mit"), c.totemSteady, mx, my, v -> {
         cfg().totemSteady = v;
         this.changed();
      });
      y += 6;
      y = this.section(ctx, Lang.t("TOTEM POP", "TOTEM POP"), y, mx, my, "totemPopSize");
      y = this.note(
         ctx,
         Lang.t(
            "The totem that flies over your screen when one pops. 0 % = hidden. Only for you.",
            "Das Totem, das beim Auslösen über deinen Bildschirm fliegt. 0 % = ausgeblendet. Nur für dich."
         ),
         y,
         -10525067
      );
      String label = c.totemPopSize <= 0.001F ? Lang.t("Size: hidden", "Größe: aus") : Lang.t("Size: ", "Größe: ") + Math.round(c.totemPopSize * 100.0F) + "%";
      this.slider(ctx, this.cx1, y, w, label, c.totemPopSize / 2.0F, 1.0F, mx, my, v -> {
         cfg().totemPopSize = Math.round(v * 2.0F * 20.0F) / 20.0F;
         this.changed();
      }, false);
      y += 22;
      int popBox = 70;
      if (this.visible(y, y + popBox)) {
         previewScene(ctx, this.cx1, y, this.cx2, y + popBox);
         if (c.totemPopSize > 0.001F) {
            float k = 30.0F * c.totemPopSize / 16.0F;
            float bob = (float)Math.sin(Util.getMillis() / 400.0) * 1.5F;
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate((this.cx1 + this.cx2) / 2.0F - 8.0F * k, y + popBox / 2.0F - 8.0F * k + bob);
            m.scale(k, k);
            ItemIcons.draw(ctx, Items.TOTEM_OF_UNDYING, 0, 0);
            m.popMatrix();
         } else {
            String off = Lang.t("hidden", "ausgeblendet");
            ctx.drawString(this.font, off, (this.cx1 + this.cx2 - this.font.width(off)) / 2, y + popBox / 2 - 4, -788529153, true);
         }

         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
      }

      y += popBox + 6;
      return this.toggle(ctx, y, Lang.t("Totem particles", "Totem-Partikel"), !c.hiddenParticles.contains("minecraft:totem_of_undying"), mx, my, v -> {
         if (v) {
            cfg().hiddenParticles.remove("minecraft:totem_of_undying");
         } else if (!cfg().hiddenParticles.contains("minecraft:totem_of_undying")) {
            cfg().hiddenParticles.add("minecraft:totem_of_undying");
         }

         this.changed();
      });
   }

   private int renderDeco(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      int half = (w - 6) / 2;
      y = this.note(
         ctx,
         Lang.t(
            "Let snow, relaxed rain, blossoms, leaves and more fall in the Astra menu. You see every change right away.",
            "Lass Schnee, entspannten Regen, Blüten, Blätter und mehr im Astra-Menü fallen. Jede Änderung siehst du sofort."
         ),
         y,
         -10525067
      );
      y = this.section(
         ctx, Lang.t("FALLING DOWN", "WAS RUNTERFÄLLT"), y, mx, my, "decoParticle", "decoAmount", "decoSpeed", "decoSize", "decoWind", "decoOpacity"
      );
      List<String[]> parts = new ArrayList<>();

      for (String[] p : MenuDeco.PARTICLES) {
         parts.add(new String[]{p[0], Lang.t(p[1], p[2])});
      }

      y = this.pickChips(ctx, y, mx, my, parts, c.decoParticle, key -> {
         cfg().decoParticle = key;
         this.changed();
      });
      y += 4;
      if (!c.decoParticle.isEmpty()) {
         this.slider(ctx, this.cx1, y, half, Lang.t("Amount: ", "Menge: ") + Math.round(c.decoAmount * 100.0F) + "%", c.decoAmount, 1.0F, mx, my, v -> {
            cfg().decoAmount = Math.round(v * 20.0F) / 20.0F;
            this.changed();
         }, false);
         this.slider(
            ctx,
            this.cx1 + half + 6,
            y,
            w - half - 6,
            Lang.t("Speed: ", "Tempo: ") + String.format(Locale.ROOT, "%.1fx", c.decoSpeed),
            (c.decoSpeed - 0.2F) / 2.8F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().decoSpeed = Math.round((0.2F + v * 2.8F) * 10.0F) / 10.0F;
               this.changed();
            },
            false
         );
         y += 22;
         this.slider(
            ctx,
            this.cx1,
            y,
            half,
            Lang.t("Size: ", "Größe: ") + String.format(Locale.ROOT, "%.1fx", c.decoSize),
            (c.decoSize - 0.5F) / 2.5F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().decoSize = Math.round((0.5F + v * 2.5F) * 10.0F) / 10.0F;
               this.changed();
            },
            false
         );
         String wind = Math.abs(c.decoWind) < 0.05F
            ? Lang.t("none", "keiner")
            : (c.decoWind < 0.0F ? Lang.t("left ", "links ") : Lang.t("right ", "rechts ")) + Math.round(Math.abs(c.decoWind) * 100.0F) + "%";
         this.slider(ctx, this.cx1 + half + 6, y, w - half - 6, Lang.t("Wind: ", "Wind: ") + wind, (c.decoWind + 1.0F) / 2.0F, 1.0F, mx, my, v -> {
            cfg().decoWind = Math.round((v * 2.0F - 1.0F) * 20.0F) / 20.0F;
            this.changed();
         }, false);
         y += 22;
         this.slider(
            ctx,
            this.cx1,
            y,
            w,
            Lang.t("Visibility: ", "Sichtbarkeit: ") + Math.round(c.decoOpacity * 100.0F) + "%",
            (c.decoOpacity - 0.1F) / 0.9F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().decoOpacity = Math.round((0.1F + v * 0.9F) * 20.0F) / 20.0F;
               this.changed();
            },
            false
         );
         y += 22;
      }

      y += 6;
      y = this.section(ctx, Lang.t("YOUR PICTURES", "EIGENE BILDER"), y);
      y = this.note(
         ctx,
         Lang.t(
            "Put your own pictures (PNG, JPG) into the menu. Make them smaller or bigger, move and turn them.",
            "Leg eigene Bilder (PNG, JPG) ins Menü. Mach sie kleiner oder größer, verschiebe und drehe sie."
         ),
         y,
         -10525067
      );
      String add = Lang.t("+ Add picture", "+ Bild hinzufügen");
      this.button(
         ctx,
         this.cx1,
         y,
         this.font.width(add) + 20,
         16,
         add,
         true,
         mx,
         my,
         () -> FileDialogs.chooseImages(Lang.t("Choose pictures", "Bilder wählen"), Lang.t("Images (PNG, JPG)", "Bilder (PNG, JPG)"), paths -> {
            List<String> names = Backgrounds.importStickers(paths);

            for (String name : names) {
               ModConfig.Sticker s = new ModConfig.Sticker();
               s.image = name;
               int n = cfg().decoStickers.size();
               s.x = 0.12F + 0.11F * (n % 8);
               s.y = 0.8F;
               cfg().decoStickers.add(s);
            }

            if (!names.isEmpty()) {
               this.changed();
            }
         })
      );
      y += 22;

      for (int i = 0; i < c.decoStickers.size(); i++) {
         ModConfig.Sticker s = c.decoStickers.get(i);
         int th = 62;
         if (this.visible(y, y + th)) {
            Theme.round(ctx, this.cx1, y, this.cx1 + th, y + th, Theme.CARD);
            Backgrounds.Image img = Backgrounds.get(s.image);
            if (img != null && img.width() > 0 && img.height() > 0) {
               float scale = Math.min((float)(th - 6) / img.width(), (float)(th - 6) / img.height());
               int dw = Math.max(1, Math.round(img.width() * scale));
               int dh = Math.max(1, Math.round(img.height() * scale));
               ctx.blit(
                  RenderPipelines.GUI_TEXTURED,
                  img.id(),
                  this.cx1 + (th - dw) / 2,
                  y + (th - dh) / 2,
                  0.0F,
                  0.0F,
                  dw,
                  dh,
                  img.width(),
                  img.height(),
                  img.width(),
                  img.height(),
                  -1
               );
            }
         }

         int sx = this.cx1 + th + 6;
         int sw = this.cx2 - sx;
         int sh = (sw - 6) / 2;
         this.slider(ctx, sx, y, sh, Lang.t("Size: ", "Größe: ") + Math.round(s.size * 100.0F) + "%", (s.size - 0.02F) / 0.98F, 1.0F, mx, my, v -> {
            s.size = Math.round((0.02F + v * 0.98F) * 100.0F) / 100.0F;
            this.changed();
         }, false);
         this.slider(
            ctx, sx + sh + 6, y, sw - sh - 6, Lang.t("Turn: ", "Drehen: ") + Math.round(s.rotation) + "°", (s.rotation + 180.0F) / 360.0F, 1.0F, mx, my, v -> {
               s.rotation = Math.round(v * 360.0F - 180.0F);
               this.changed();
            }, false
         );
         this.slider(ctx, sx, y + 22, sh, Lang.t("Left/right: ", "Links/rechts: ") + Math.round(s.x * 100.0F) + "%", s.x, 1.0F, mx, my, v -> {
            s.x = Math.round(v * 100.0F) / 100.0F;
            this.changed();
         }, false);
         this.slider(ctx, sx + sh + 6, y + 22, sw - sh - 6, Lang.t("Up/down: ", "Oben/unten: ") + Math.round(s.y * 100.0F) + "%", s.y, 1.0F, mx, my, v -> {
            s.y = Math.round(v * 100.0F) / 100.0F;
            this.changed();
         }, false);
         String remove = Lang.t("Remove", "Entfernen");
         int rw = this.font.width(remove) + 16;
         this.slider(
            ctx,
            sx,
            y + 44,
            sw - rw - 6,
            Lang.t("Visibility: ", "Sichtbarkeit: ") + Math.round(s.opacity * 100.0F) + "%",
            (s.opacity - 0.05F) / 0.95F,
            1.0F,
            mx,
            my,
            v -> {
               s.opacity = Math.round((0.05F + v * 0.95F) * 20.0F) / 20.0F;
               this.changed();
            },
            false
         );
         this.dangerButton(ctx, this.cx2 - rw, y + 44, rw, 16, remove, mx, my, () -> {
            cfg().decoStickers.remove(s);
            if (cfg().decoStickers.stream().noneMatch(o -> o.image.equals(s.image))) {
               Backgrounds.delete(s.image);
            }

            this.changed();
         });
         y += th + 8;
      }

      return y + 4;
   }

   private int renderDesign(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("+ MENU", "+-MENÜ"), y, mx, my, "hubStyle");
      y = this.note(
         ctx,
         Lang.t(
            "New: first big category cards, then the modules as cards. Old: everything in columns like before.",
            "Neu: erst große Kategorie-Karten, dann die Module als Karten. Alt: alles in Spalten wie vorher."
         ),
         y,
         -10525067
      );
      int hx = this.cx1;
      hx = this.segment(ctx, hx, y, Lang.t("New (cards)", "Neu (Karten)"), !"old".equals(c.hubStyle), mx, my, () -> {
         cfg().hubStyle = "new";
         this.changed();
      });
      this.segment(ctx, hx, y, Lang.t("Old (list)", "Alt (Liste)"), "old".equals(c.hubStyle), mx, my, () -> {
         cfg().hubStyle = "old";
         this.changed();
      });
      y += 24;
      y = this.section(ctx, Lang.t("CORNERS", "ECKEN"), y, mx, my, "cornerStyle");
      y = this.note(ctx, Lang.t("For all Astra windows, buttons and cards.", "Für alle Astra-Fenster, Knöpfe und Karten."), y, -10525067);
      String[][] corners = new String[][]{{"Angled (Astra)", "Schräg (Astra)"}, {"Square", "Eckig"}, {"Round", "Rund"}};
      int x = this.cx1;

      for (int i = 0; i < corners.length; i++) {
         int v = i;
         x = this.segment(ctx, x, y, Lang.t(corners[i][0], corners[i][1]), c.cornerStyle == i, mx, my, () -> {
            cfg().cornerStyle = v;
            this.changed();
         });
      }

      y += 24;
      y = this.section(
         ctx,
         Lang.t("CARDS IN THE + MENU", "KARTEN IM +-MENÜ"),
         y,
         mx,
         my,
         "cardColor",
         "cardOpacity",
         "cardSize",
         "cardColumns",
         "cardDescriptions",
         "cardUppercase",
         "cardNewBadge"
      );
      int half = (w - 8) / 2;
      int ph = HubCards.cardHeight();
      if (this.visible(y, y + ph)) {
         boolean h1 = inside(mx, my, this.cx1, y, this.cx1 + half, y + ph);
         boolean h2 = inside(mx, my, this.cx1 + half + 8, y, this.cx2, y + ph);
         HubCards.drawCard(
            ctx,
            this.font,
            this.cx1,
            y,
            half,
            ph,
            true,
            true,
            h1,
            c.cardNewBadge,
            "Zoom",
            Lang.t("Hold the zoom key to look closer, like with a spyglass.", "Halte die Zoom-Taste, um näher hinzuschauen, wie mit einem Fernrohr."),
            (ix, iy, sx) -> this.crispItem(ctx, Items.SPYGLASS, ix, iy, sx)
         );
         HubCards.drawCard(
            ctx,
            this.font,
            this.cx1 + half + 8,
            y,
            w - half - 8,
            ph,
            true,
            false,
            h2,
            false,
            "Fullbright",
            Lang.t("Everything is bright, even in caves and at night.", "Alles ist hell, auch in Höhlen und nachts."),
            (ix, iy, sx) -> this.crispItem(ctx, Items.TORCH, ix, iy, sx)
         );
      }

      y += ph + 8;
      Theme.smallText(ctx, this.font, Lang.t("Color when on / chosen", "Farbe wenn an / gewählt"), this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.cardColor, false, false, mx, my, (col, rb) -> {
         cfg().cardColor = col | 0xFF000000;
         this.changed();
      });
      String accent = Lang.t("Use accent color", "Akzentfarbe nehmen");
      String blue = Lang.t("Default blue", "Standard-Blau");
      this.button(ctx, this.cx1, y, this.font.width(accent) + 16, 16, accent, false, mx, my, () -> {
         cfg().cardColor = Theme.ACCENT_A | 0xFF000000;
         this.changed();
      });
      this.button(ctx, this.cx1 + this.font.width(accent) + 22, y, this.font.width(blue) + 16, 16, blue, false, mx, my, () -> {
         cfg().cardColor = -11891713;
         this.changed();
      });
      y += 24;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Card opacity: ", "Deckkraft der Karten: ") + Math.round(c.cardOpacity * 100.0F) + "%",
         (c.cardOpacity - 0.2F) / 0.8F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().cardOpacity = Math.round((0.2F + v * 0.8F) * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 24;
      Theme.smallText(ctx, this.font, Lang.t("Card size", "Kartengröße"), this.cx1, y, -10525067, 0.75F, false);
      int colsLabelX = this.cx1 + w / 2;
      Theme.smallText(ctx, this.font, Lang.t("Columns", "Spalten"), colsLabelX, y, -10525067, 0.75F, false);
      y += 10;
      String[][] sizes = new String[][]{{"Compact", "Kompakt"}, {"Normal", "Normal"}, {"Large", "Groß"}};
      x = this.cx1;

      for (int i = 0; i < sizes.length; i++) {
         final int ii = i;
         x = this.segment(ctx, x, y, Lang.t(sizes[i][0], sizes[i][1]), c.cardSize == i, mx, my, () -> {
            cfg().cardSize = ii;
            this.changed();
         });
      }

      x = colsLabelX;

      for (int i = 1; i <= 3; i++) {
         final int ii = i;
         x = this.segment(ctx, x, y, String.valueOf(i), c.cardColumns == i, mx, my, () -> {
            cfg().cardColumns = ii;
            this.changed();
         });
      }

      y += 24;
      y = this.toggle(ctx, y, Lang.t("Show descriptions", "Beschreibungen zeigen"), c.cardDescriptions, mx, my, v -> {
         cfg().cardDescriptions = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Names in CAPITAL LETTERS", "Namen in GROSSBUCHSTABEN"), c.cardUppercase, mx, my, v -> {
         cfg().cardUppercase = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Yellow \"NEW\" on new modules", "Gelbes \"NEW\" bei neuen Modulen"), c.cardNewBadge, mx, my, v -> {
         cfg().cardNewBadge = v;
         this.changed();
      });
      y += 6;
      y = this.section(ctx, Lang.t("GLASS EFFECT", "GLAS-EFFEKT"), y, mx, my, "glassOn", "glassStrength");
      y = this.note(
         ctx,
         Lang.t(
            "Windows, cards and buttons look like glass: a bit see-through, light on the top edge, and a shine runs over them when you move the mouse on them.",
            "Fenster, Karten und Knöpfe sehen aus wie Glas: etwas durchsichtig, Licht an der oberen Kante, und ein Glanz läuft darüber, wenn du mit der Maus drauf gehst."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Glass effect", "Glas-Effekt"), c.glassOn, mx, my, v -> {
         cfg().glassOn = v;
         this.changed();
      });
      if (c.glassOn) {
         this.slider(
            ctx,
            this.cx1,
            y,
            w,
            Lang.t("Strength: ", "Stärke: ") + Math.round(c.glassStrength * 100.0F) + "%",
            (c.glassStrength - 0.1F) / 0.9F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().glassStrength = Math.round((0.1F + v * 0.9F) * 20.0F) / 20.0F;
               this.changed();
            },
            false
         );
         y += 22;
      }

      y += 6;
      y = this.section(ctx, Lang.t("CLICK SOUND", "KLICK-SOUND"), y, mx, my, "clickSound", "clickVolume", "clickPitch");
      y = this.note(
         ctx,
         Lang.t(
            "A small sound when you click something in the Astra menu. Choosing one plays it once.",
            "Ein kleiner Ton, wenn du im Astra-Menü auf etwas drückst. Beim Auswählen hörst du ihn einmal."
         ),
         y,
         -10525067
      );
      List<String[]> sounds = new ArrayList<>();

      for (String[] s : ClickSound.CHOICES) {
         sounds.add(new String[]{s[0], Lang.t(s[1], s[2])});
      }

      int hotsBefore = this.hots.size();
      y = this.pickChips(ctx, y, mx, my, sounds, c.clickSound, key -> {
         cfg().clickSound = key;
         this.changed();
         ClickSound.play(key);
      });

      for (int i = hotsBefore; i < this.hots.size(); i++) {
         this.quietActions.add(this.hots.get(i).action());
      }

      y += 4;
      if (!c.clickSound.equals("off")) {
         int sh = (w - 6) / 2;
         this.slider(ctx, this.cx1, y, sh, Lang.t("Volume: ", "Lautstärke: ") + Math.round(c.clickVolume * 100.0F) + "%", c.clickVolume, 1.0F, mx, my, v -> {
            cfg().clickVolume = Math.round(v * 20.0F) / 20.0F;
            this.changed();
         }, false);
         this.slider(
            ctx,
            this.cx1 + sh + 6,
            y,
            w - sh - 6,
            Lang.t("Pitch: ", "Tonhöhe: ") + String.format(Locale.ROOT, "%.2fx", c.clickPitch),
            (c.clickPitch - 0.5F) / 1.5F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().clickPitch = Math.round((0.5F + v * 1.5F) * 20.0F) / 20.0F;
               this.changed();
            },
            false
         );
         y += 22;
         String test = "▶ " + Lang.t("Listen", "Anhören");
         this.button(ctx, this.cx1, y, this.font.width(test) + 16, 16, test, false, mx, my, ClickSound::play);
         this.quietActions.add(this.hots.get(this.hots.size() - 1).action());
         y += 22;
      }

      y += 6;
      y = this.section(ctx, Lang.t("MORE", "MEHR"), y);
      y = this.note(
         ctx,
         Lang.t(
            "Window style, menu size, window opacity, accent color and background image are under \"Background & Color\". The decoration (snow, Christmas ...) is under \"Menu Decoration\".",
            "Fensterstil, Menügröße, Deckkraft des Fensters, Akzentfarbe und Hintergrundbild findest du unter \"Hintergrund & Farbe\". Die Deko (Schnee, Weihnachten ...) unter \"Menü-Deko\"."
         ),
         y,
         -10525067
      );
      String toBg = Lang.t("Background & Color", "Hintergrund & Farbe");
      String toDeco = Lang.t("Menu Decoration", "Menü-Deko");
      this.button(ctx, this.cx1, y, this.font.width(toBg) + 16, 16, toBg, false, mx, my, () -> this.selectFeature("background"));
      this.button(
         ctx,
         this.cx1 + this.font.width(toBg) + 22,
         y,
         this.font.width(toDeco) + 16,
         16,
         toDeco,
         false,
         mx,
         my,
         () -> this.selectFeature("deco")
      );
      y += 22;
      return y + 4;
   }

   private int renderTotemRings(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("NEON CIRCLES", "NEON-KREISE"),
         y,
         mx,
         my,
         "totemRingsOn",
         "totemRingMode",
         "totemRingColor",
         "totemRingRainbow",
         "totemRingAmount",
         "totemRingSpacing",
         "totemRingSpeed",
         "totemRingStartSize",
         "totemRingMaxSize",
         "totemRingDuration",
         "totemRingGlow",
         "totemRingHeight",
         "totemRingVSpacing",
         "totemRingRise"
      );

      y = this.note(
         ctx,
         switch (c.totemRingMode) {
            case 1 -> Lang.t(
               "When you pop someone's totem with the mace, glowing neon circles spread out around them one after another. Only for you.",
               "Poppst du jemanden mit dem Mace, breiten sich um ihn leuchtende Neon-Kreise nacheinander aus. Nur bei dir."
            );
            case 2 -> Lang.t(
               "When someone pops a totem, glowing neon circles spread out around them one after another. Only for you.",
               "Poppt jemand ein Totem, breiten sich um ihn leuchtende Neon-Kreise nacheinander aus. Nur bei dir."
            );
            default -> Lang.t(
               "When you kill someone, glowing neon circles spread out around them one after another. Only for you.",
               "Tötest du jemanden, breiten sich dort leuchtende Neon-Kreise nacheinander aus. Nur bei dir."
            );
         },
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Neon circles", "Neon-Kreise"), c.totemRingsOn, mx, my, v -> {
         cfg().totemRingsOn = v;
         this.changed();
      });
      y = this.choiceRow(
         ctx,
         y,
         List.of(Lang.t("On kill", "Bei Kill"), Lang.t("On mace pop", "Bei Mace-Pop"), Lang.t("On every pop", "Bei jedem Pop")),
         c.totemRingMode,
         mx,
         my,
         i -> {
            cfg().totemRingMode = i;
            this.changed();
         }
      );
      int box = 92;
      if (this.visible(y, y + box)) {
         this.totemRingsPreview(ctx, this.cx1, y, this.cx2, y + box);
      }

      y += box + 6;
      y = this.colorPicker(ctx, y, w, TotemRings.CHOICES, c.totemRingColor, c.totemRingRainbow, mx, my, (col, rb) -> {
         cfg().totemRingRainbow = rb;
         if (!rb) {
            cfg().totemRingColor = col | 0xFF000000;
         }

         this.changed();
      });
      int half = (w - 6) / 2;
      this.slider(ctx, this.cx1, y, half, Lang.t("Circles: ", "Kreise: ") + c.totemRingAmount, (c.totemRingAmount - 1) / 11.0F, 1.0F, mx, my, v -> {
         cfg().totemRingAmount = 1 + Math.round(v * 11.0F);
         this.changed();
      }, false);
      this.slider(
         ctx,
         this.cx1 + half + 6,
         y,
         w - half - 6,
         Lang.t("Spacing: ", "Abstand: ") + String.format(Locale.ROOT, "%.2f", c.totemRingSpacing),
         (c.totemRingSpacing - 0.1F) / 1.9F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingSpacing = Math.round((0.1F + v * 1.9F) * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         half,
         Lang.t("Speed: ", "Geschwindigkeit: ") + String.format(Locale.ROOT, "%.1fx", c.totemRingSpeed),
         (c.totemRingSpeed - 0.2F) / 2.8F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingSpeed = Math.round((0.2F + v * 2.8F) * 10.0F) / 10.0F;
            this.changed();
         },
         false
      );
      this.slider(
         ctx,
         this.cx1 + half + 6,
         y,
         w - half - 6,
         Lang.t("Duration: ", "Dauer: ") + String.format(Locale.ROOT, "%.1f s", c.totemRingDuration),
         (c.totemRingDuration - 0.3F) / 4.7F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingDuration = Math.round((0.3F + v * 4.7F) * 10.0F) / 10.0F;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         half,
         Lang.t("Start size: ", "Startgröße: ") + String.format(Locale.ROOT, "%.1f", c.totemRingStartSize),
         c.totemRingStartSize / 3.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingStartSize = Math.round(v * 3.0F * 10.0F) / 10.0F;
            if (cfg().totemRingMaxSize < cfg().totemRingStartSize + 0.5F) {
               cfg().totemRingMaxSize = cfg().totemRingStartSize + 0.5F;
            }

            this.changed();
         },
         false
      );
      this.slider(
         ctx,
         this.cx1 + half + 6,
         y,
         w - half - 6,
         Lang.t("Max size: ", "Maximalgröße: ") + String.format(Locale.ROOT, "%.1f", c.totemRingMaxSize),
         (c.totemRingMaxSize - 0.5F) / 7.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingMaxSize = Math.max(cfg().totemRingStartSize + 0.5F, Math.round((0.5F + v * 7.5F) * 10.0F) / 10.0F);
            this.changed();
         },
         false
      );
      y += 22;
      int third = (w - 12) / 3;
      this.slider(
         ctx,
         this.cx1,
         y,
         third,
         Lang.t("Height: ", "Höhe: ") + String.format(Locale.ROOT, "%.1f", c.totemRingHeight),
         c.totemRingHeight / 2.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingHeight = Math.round(v * 2.5F * 10.0F) / 10.0F;
            this.changed();
         },
         false
      );
      this.slider(
         ctx,
         this.cx1 + third + 6,
         y,
         third,
         Lang.t("Height gap: ", "Höhen-Abstand: ") + String.format(Locale.ROOT, "%.2f", c.totemRingVSpacing),
         c.totemRingVSpacing,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingVSpacing = Math.round(v * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      this.slider(
         ctx,
         this.cx1 + 2 * third + 12,
         y,
         w - 2 * third - 12,
         Lang.t("Rise: ", "Aufsteigen: ") + String.format(Locale.ROOT, "%.1f/s", c.totemRingRise),
         c.totemRingRise / 2.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().totemRingRise = Math.round(v * 2.0F * 10.0F) / 10.0F;
            this.changed();
         },
         false
      );
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Glow", "Leuchten (Glow)"), c.totemRingGlow, mx, my, v -> {
         cfg().totemRingGlow = v;
         this.changed();
      });
      return y + 4;
   }

   private void totemRingsPreview(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      previewScene(ctx, x1, y1, x2, y2);
      ModConfig c = cfg();
      TotemRings.Shape shape = TotemRings.Shape.now();
      float loop = shape.duration() + 0.5F;
      float t = (float)(Util.getMillis() % Math.round(loop * 1000.0F)) / 1000.0F;
      float cx = (x1 + x2) / 2.0F;
      float cy = (y1 + y2) / 2.0F + 12.0F;
      float scale = Math.min((x2 - x1) / 2.0F - 8.0F, ((y2 - y1) / 2.0F - 4.0F) / 0.38F) / shape.maxSize();
      int rgb = TotemRings.color(t);
      if (c.totemRingsOn && t <= shape.duration()) {
         for (int i = 0; i < shape.amount(); i++) {
            float r = shape.radius(i, t);
            if (!Float.isNaN(r)) {
               float a = shape.alpha(r, t);
               if (!(a < 0.02F)) {
                  float rx = r * scale;
                  float ry = rx * 0.38F;
                  float lift = shape.y(i, t) * scale * 0.9F;
                  int dots = Math.max(24, Math.round(rx * 1.6F));

                  for (int k = 0; k < dots; k++) {
                     double ang = (Math.PI * 2) * k / dots;
                     int px = Math.round(cx + (float)Math.cos(ang) * rx);
                     int py = Math.round(cy - lift + (float)Math.sin(ang) * ry);
                     if (py >= y1 + 2 && py <= y2 - 3) {
                        if (c.totemRingGlow) {
                           ctx.fill(px - 2, py - 2, px + 3, py + 3, Math.round(a * 56.0F) << 24 | rgb);
                        }

                        ctx.fill(px - 1, py, px + 1, py + 1, Math.round(a * 255.0F) << 24 | (c.totemRingGlow ? 16777215 & (rgb | 4210752) : rgb));
                     }
                  }
               }
            }
         }
      }

      ItemIcons.draw(ctx, Items.TOTEM_OF_UNDYING, Math.round(cx) - 8, Math.round(cy) - 22);
      Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), x1 + 4, y1 + 3, -788529153, 0.75F, true);
      if (!c.totemRingsOn) {
         String off = Lang.t("off", "aus");
         ctx.drawString(this.font, off, Math.round(cx) - this.font.width(off) / 2, y2 - 14, -788529153, true);
      }
   }

   private static void squareFrame(GuiGraphics ctx, int x1, int y1, int x2, int y2, int th, int color) {
      ctx.fill(x1 - th, y1 - th, x2 + th, y1, color);
      ctx.fill(x1 - th, y2, x2 + th, y2 + th, color);
      ctx.fill(x1 - th, y1, x1, y2, color);
      ctx.fill(x2, y1, x2 + th, y2, color);
   }

   private static void previewScene(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      int horizon = y1 + (y2 - y1) * 3 / 5;
      ctx.fillGradient(x1, y1, x2, horizon, -12623985, -9333822);
      ctx.fillGradient(x1, horizon, x2, y2, -11831757, -13676769);
   }

   private static String particleName(Identifier id) {
      StringBuilder sb = new StringBuilder();

      for (String part : id.getPath().split("_")) {
         if (!part.isEmpty()) {
            if (!sb.isEmpty()) {
               sb.append(' ');
            }

            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
         }
      }

      return id.getNamespace().equals("minecraft") ? sb.toString() : id.getNamespace() + ": " + sb;
   }

   private int renderItemSizes(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, Lang.t("ITEM SIZE", "ITEM-GRÖSSE"), y, mx, my, "itemSizes");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("Size of every item in your hand (first person). 100% = normal.", "Größe jedes Items in deiner Hand (Ich-Perspektive). 100 % = normal."),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;
      return this.itemSizeList(ctx, y, mx, my, () -> cfg().itemSizes, 2.0F);
   }

   private int renderGroundItems(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ITEMS ON THE GROUND", "ITEMS AM BODEN"), y, mx, my, "groundItemSize", "groundItemSizes");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Dropped items look bigger (or smaller) - all at once or every item on its own. Only for you.",
            "Items am Boden sehen größer (oder kleiner) aus - alle zusammen oder jedes Item einzeln. Nur für dich."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;
      this.slider(ctx, this.cx1, y, w, Lang.t("All items", "Alle Items"), c.groundItemSize / 4.0F, 4.0F, mx, my, v -> {
         cfg().groundItemSize = Math.max(0.25F, Math.round(v * 400.0F) / 100.0F);
         this.changed();
      });
      y += 22;
      y = this.preview(y, 78, py -> SettingsPreviews.groundItems(ctx, this.cx1, py, this.cx2, cfg()));
      return this.itemSizeList(ctx, y, mx, my, () -> cfg().groundItemSizes, 4.0F);
   }

   private int itemSizeList(GuiGraphics ctx, int y, int mx, int my, Supplier<Map<String, Float>> sizes, float max) {
      int w = this.cx2 - this.cx1;
      Theme.round(ctx, this.cx1, y, this.cx2, y + 16, Theme.FIELD);
      if (this.itemSearch.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 16, 1.0F);
      }

      this.itemSearch.setX(this.cx1 + 6);
      this.itemSearch.setY(y + 4);
      this.itemSearch.setWidth(w - 12);
      this.itemSearch.visible = this.visible(y, y + 16);
      y += 22;
      String query = this.itemSearch.getValue().trim().toLowerCase(Locale.ROOT);
      if (!query.isEmpty()) {
         List<Item> results = this.searchItems(query);
         Theme.smallText(
            ctx,
            this.font,
            results.size() + (results.size() >= 60 ? "+" : "") + Lang.t(" items found", " Items gefunden"),
            this.cx1,
            y,
            Theme.ACCENT_SOFT,
            0.75F,
            false
         );
         y += 11;

         for (Item item : results) {
            y = this.itemSizeRow(ctx, y, mx, my, item, sizes, max);
         }
      } else {
         List<Item> changedItems = new ArrayList<>();

         for (String id : sizes.get().keySet()) {
            Item item = (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            if (item != Items.AIR) {
               changedItems.add(item);
            }
         }

         if (!changedItems.isEmpty()) {
            Theme.smallText(
               ctx, this.font, Lang.t("CHANGED", "GEÄNDERT") + " (" + changedItems.size() + ")", this.cx1, y, Theme.ACCENT_SOFT, 0.75F, false
            );
            y += 11;

            for (Item item : changedItems) {
               y = this.itemSizeRow(ctx, y, mx, my, item, sizes, max);
            }

            y += 6;
         }

         Theme.smallText(
            ctx,
            this.font,
            Lang.t("POPULAR ITEMS - search above for any other item", "WICHTIGE ITEMS - oben suchen für jedes andere Item"),
            this.cx1,
            y,
            -10525067,
            0.75F,
            false
         );
         y += 11;

         for (String idx : POPULAR_ITEMS) {
            if (!sizes.get().containsKey(idx)) {
               Item item = (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse(idx));
               if (item != Items.AIR) {
                  y = this.itemSizeRow(ctx, y, mx, my, item, sizes, max);
               }
            }
         }
      }

      return y + 4;
   }

   private List<Item> searchItems(String query) {
      if (query.equals(this.lastItemQuery)) {
         return this.lastItemResults;
      } else {
         List<Item> out = new ArrayList<>();

         for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR) {
               String name = ItemIcons.name(item).toLowerCase(Locale.ROOT);
               String id = BuiltInRegistries.ITEM.getKey(item).getPath();
               if (name.contains(query) || id.contains(query.replace(' ', '_'))) {
                  out.add(item);
                  if (out.size() >= 60) {
                     break;
                  }
               }
            }
         }

         this.lastItemQuery = query;
         this.lastItemResults = out;
         return out;
      }
   }

   private int itemSizeRow(GuiGraphics ctx, int y, int mx, int my, Item item, Supplier<Map<String, Float>> sizes, float max) {
      String id = BuiltInRegistries.ITEM.getKey(item).toString();
      float size = sizes.get().getOrDefault(id, 1.0F);
      boolean changedItem = Math.abs(size - 1.0F) > 0.005F;
      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, Theme.withAlpha(-16777216, changedItem ? 0.32F : 0.18F));
      ItemIcons.draw(ctx, item, this.cx1 + 2, y + 1);
      String name = ItemIcons.name(item);
      int nameW = 96;
      ctx.drawString(this.font, Theme.ellipsize(this.font, name, nameW), this.cx1 + 22, y + 5, changedItem ? -920842 : -6511697, false);
      String pct = Math.round(size * 100.0F) + "%";
      int sx = this.cx1 + 22 + nameW + 34;
      int sw = this.cx2 - 18 - sx;
      ctx.drawString(this.font, pct, sx - 5 - this.font.width(pct), y + 5, changedItem ? Theme.ACCENT_SOFT : -10525067, false);
      this.slider(ctx, sx, y + 1, sw, "", size / max, max, mx, my, v -> {
         float r = Math.max(0.05F, Math.round(v * max * 100.0F) / 100.0F);
         if (Math.abs(r - 1.0F) < 0.01F) {
            sizes.get().remove(id);
         } else {
            sizes.get().put(id, r);
         }

         this.changed();
      }, true);
      if (changedItem) {
         int bx = this.cx2 - 14;
         boolean overX = inside(mx, my, bx, y + 3, bx + 12, y + 15) && this.visible(y, y + 18);
         Theme.round(ctx, bx, y + 3, bx + 12, y + 15, overX ? Theme.withAlpha(-1096636, 0.6F) : Theme.withAlpha(-1, 0.08F));
         ctx.drawString(this.font, "×", bx + 3, y + 5, -1, false);
         this.hot(bx, y + 3, bx + 12, y + 15, () -> {
            sizes.get().remove(id);
            this.changed();
         });
      }

      return y + 20;
   }

   private int renderItemPosition(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ITEM POSITION", "ITEM-POSITION"), y, mx, my, "handX", "handY", "handZ", "handSize");
      int half = (w - 6) / 2;
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Position and size of everything in your hands (left hand is mirrored).", "Position und Größe von allem in deinen Händen (linke Hand gespiegelt)."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      this.slider(ctx, this.cx1, y, half, Lang.t("Size: ", "Größe: ") + Math.round(c.handSize * 100.0F) + "%", (c.handSize - 0.3F) / 1.2F, 1.0F, mx, my, v -> {
         cfg().handSize = Math.round((0.3F + v * 1.2F) * 100.0F) / 100.0F;
         this.changed();
      }, false);
      this.slider(ctx, this.cx1 + half + 6, y, half, offsetText(Lang.t("Left / right", "Links / rechts"), c.handX), c.handX + 0.5F, 1.0F, mx, my, v -> {
         cfg().handX = Math.round((v - 0.5F) * 100.0F) / 100.0F;
         this.changed();
      }, false);
      y += 20;
      this.slider(ctx, this.cx1, y, half, offsetText(Lang.t("Up / down", "Hoch / runter"), c.handY), c.handY + 0.5F, 1.0F, mx, my, v -> {
         cfg().handY = Math.round((v - 0.5F) * 100.0F) / 100.0F;
         this.changed();
      }, false);
      this.slider(ctx, this.cx1 + half + 6, y, half, offsetText(Lang.t("Near / far", "Nah / fern"), c.handZ), c.handZ + 0.5F, 1.0F, mx, my, v -> {
         cfg().handZ = Math.round((v - 0.5F) * 100.0F) / 100.0F;
         this.changed();
      }, false);
      y += 20;
      String resetHand = Lang.t("Reset position", "Position zurücksetzen");
      this.button(ctx, this.cx1, y, this.font.width(resetHand) + 14, 14, resetHand, false, mx, my, () -> {
         cfg().handX = cfg().handY = cfg().handZ = 0.0F;
         cfg().handSize = 1.0F;
         this.changed();
      });
      y += 22;
      return this.preview(y, Math.min(w, 200) * 9 / 16, py -> SettingsPreviews.handPosition(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderGlint(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ENCHANT GLINT", "VERZAUBERUNGS-GLINT"), y, mx, my, "glintStrength", "glintColors");
      float glint = c.glintStrength / 3.0F;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Math.abs(c.glintStrength - 1.0F) < 0.02F
            ? Lang.t("Glint strength (like Minecraft)", "Glint-Stärke (wie Minecraft)")
            : Lang.t("Glint strength", "Glint-Stärke"),
         glint,
         3.0F,
         mx,
         my,
         v -> {
            cfg().glintStrength = Math.round(v * 300.0F) / 100.0F;
            this.changed();
         }
      );
      y += 26;
      String glintNow = GlintChoice.current();
      y = this.note(
         ctx,
         Lang.t("Color of your glint: ", "Farbe von deinem Glint: ")
            + BlastGlint.label(glintNow)
            + Lang.t(". You choose the glint itself in the Styles menu.", ". Den Glint selbst suchst du dir im Styles-Menü aus."),
         y,
         -10525067
      );
      y = this.glintColorPicker(ctx, y, glintNow, GlintColor.value(glintNow), mx, my, GlintChoice::color);
      y = this.preview(y, 52, py -> SettingsPreviews.glint(ctx, this.cx1, py, this.cx2));
      y += 6;
      y = this.section(ctx, Lang.t("GLINT FOR BLAST PROT AND PROT", "GLINT FÜR BLAST PROT UND PROT"), y, mx, my, "blastGlint", "protGlint");
      y = this.note(
         ctx,
         Lang.t(
            "Armor and items with Blast Protection or Protection get the glint you choose here instead of the normal one. So you see at once who wears what - also on other players. Everything else keeps the normal glint.",
            "Rüstung und Items mit Explosionsschutz (Blast Prot) oder Schutz (Prot) bekommen den Glint, den du hier wählst, statt des normalen. So siehst du sofort, wer was trägt - auch bei anderen Spielern. Alles andere behält den normalen Glint."
         ),
         y,
         -10525067
      );
      y = this.enchantGlintPicker(ctx, y, mx, my, "Blast Prot", () -> cfg().blastGlint, v -> cfg().blastGlint = v, "glint_fury#ff0000");
      y = this.enchantGlintPicker(ctx, y, mx, my, "Prot", () -> cfg().protGlint, v -> cfg().protGlint = v, "glint_fury#3d7bff");
      return this.preview(y, SettingsPreviews.ENCHANT_GLINT_H, py -> SettingsPreviews.enchantGlint(ctx, this.cx1, py, this.cx2));
   }

   private int enchantGlintPicker(GuiGraphics ctx, int y, int mx, int my, String title, Supplier<String> get, Consumer<String> set, String first) {
      String v = get.get() == null ? "" : get.get();
      String pack = GlintColor.packOf(v);
      String color = GlintColor.colorOf(v);
      boolean off = v.isEmpty();
      boolean vanilla = "vanilla".equals(pack);
      boolean style = !off && !vanilla;
      if (this.visible(y, y + 16)) {
         ctx.drawString(this.font, title, this.cx1, y + 4, -920842, false);
      }

      int x = this.cx1 + Math.max(64, this.font.width(title) + 8);
      x = this.segment(ctx, x, y, Lang.t("Off", "Aus"), off, mx, my, () -> {
         set.accept("");
         this.changed();
      });
      x = this.segment(ctx, x, y, "Minecraft", vanilla, mx, my, () -> {
         if (!vanilla) {
            set.accept("vanilla");
         }

         this.changed();
      });
      this.segment(ctx, x, y, Lang.t("Own glint", "Eigener Glint"), style, mx, my, () -> {
         if (!style) {
            set.accept(first);
         }

         this.changed();
      });
      y += 20;
      if (off) {
         return y + 2;
      } else {
         if (style) {
            List<StyleCatalog.Style> all = StyleCatalog.of(StyleCatalog.Category.GLINT);
            int idx = 0;

            for (int i = 0; i < all.size(); i++) {
               if (all.get(i).packName().equals(pack)) {
                  idx = i;
               }
            }

            int n = all.size();
            int cur = idx;
            IntConsumer go = step -> {
               set.accept(all.get(Math.floorMod(cur + step, n)).packName() + (color == null ? "" : "#" + color));
               this.changed();
            };
            int bx = this.cx1 + Math.max(64, this.font.width(title) + 8);
            this.button(ctx, bx, y, 18, 16, "‹", false, mx, my, () -> go.accept(-1));
            this.button(ctx, this.cx2 - 18, y, 18, 16, "›", false, mx, my, () -> go.accept(1));
            if (this.visible(y, y + 16)) {
               String name = all.get(idx).label() + "  (" + (idx + 1) + "/" + n + ")";
               int mid = (bx + 21 + this.cx2 - 21) / 2;
               ctx.drawString(this.font, name, mid - this.font.width(name) / 2, y + 4, Theme.ACCENT_SOFT, false);
            }

            y += 20;
         }

         return this.glintColorPicker(ctx, y, pack, color, mx, my, col -> set.accept(col == null ? pack : pack + "#" + col)) + 2;
      }
   }

   private int preview(int y, int h, SettingsScreen.PreviewBox box) {
      if (this.visible(y, y + h)) {
         box.draw(y);
      }

      return y + h + 6;
   }

   private int renderSwing(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("SWING ANIMATION", "SCHLAG-ANIMATION"),
         y,
         mx,
         my,
         "swingStyle",
         "swingSpeed",
         "swingSwords",
         "swingAxes",
         "swingMace",
         "swingTools",
         "swingOther"
      );
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "How the item in your hand swings (first person). Hitting itself stays the same.",
            "Wie das Item in deiner Hand schwingt (Ich-Perspektive). Das Schlagen selbst bleibt gleich."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      int swingX = this.cx1;

      for (ModConfig.SwingStyle st : ModConfig.SwingStyle.values()) {
         String name = swingName(st);
         if (swingX + this.font.width(name) + 14 > this.cx2) {
            swingX = this.cx1;
            y += 20;
         }

         swingX = this.segment(ctx, swingX, y, name, c.swingStyle == st, mx, my, () -> {
            cfg().swingStyle = st;
            this.changed();
         });
      }

      String forLabel = Lang.t("For: ", "Für: ") + swingTargetsSummary() + " ▾";
      int forW = Math.min(170, this.font.width(forLabel) + 14);
      if (swingX + 6 > this.cx2 - forW) {
         y += 20;
      }

      this.targetsBtn = new int[]{this.cx2 - forW, y, this.cx2, y + 16};
      this.button(ctx, this.cx2 - forW, y, forW, 16, forLabel, this.targetsOpen, mx, my, () -> this.targetsOpen = !this.targetsOpen);
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Swing speed", "Schlag-Tempo"), c.swingSpeed / 2.0F, 2.0F, mx, my, v -> {
         cfg().swingSpeed = Math.max(0.5F, Math.round(v * 200.0F) / 100.0F);
         this.changed();
      });
      return y + 26;
   }

   private static String offsetText(String label, float value) {
      return Math.abs(value) < 0.005F ? label + ": normal" : label + ": " + String.format(Locale.ROOT, "%+.2f", value);
   }

   private int renderCleanPvp(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, "CLEAN PVP", y, mx, my, "cleanPvp");
      y = this.toggle(ctx, y, Lang.t("Clean PvP on", "Clean PvP an"), c.cleanPvp, mx, my, v -> {
         cfg().cleanPvp = v;
         this.changed();
      });
      y = this.note(
         ctx,
         Lang.t(
            "When you are stuck in a block, your screen no longer turns black and you look through the block.",
            "Steckst du in einem Block, wird der Bildschirm nicht mehr schwarz und du schaust durch den Block."
         ),
         y,
         -10525067
      );
      return y + 6;
   }

   private int renderBassBoost(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "BASS BOOST", y, mx, my, "bassBoostOn", "bassBoost", "bassBoostSounds");
      y = this.toggle(ctx, y, Lang.t("Bass boost on", "Bass Boost an"), c.bassBoostOn, mx, my, v -> {
         cfg().bassBoostOn = v;
         this.changed();
      });
      this.slider(ctx, this.cx1, y, w, Lang.t("Strength", "Stärke"), c.bassBoost, mx, my, v -> {
         cfg().bassBoost = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      this.button(ctx, this.cx1, y, 150, 16, Lang.t("Play a test sound", "Probe-Sound abspielen"), false, mx, my, BassBoost::playTest);
      y += 22;
      Theme.smallText(ctx, this.font, Lang.t("Which sounds get the bass", "Welche Sounds den Bass bekommen"), this.cx1, y, -10525067, 0.75F, false);
      y += 11;
      int sx = this.cx1;
      sx = this.segment(ctx, sx, y, Lang.t("All", "Alle"), false, mx, my, () -> {
         BassBoost.pickAll(true);
         this.changed();
      });
      this.segment(ctx, sx, y, Lang.t("None", "Keine"), false, mx, my, () -> {
         BassBoost.pickAll(false);
         this.changed();
      });
      y += 20;
      List<String[]> kinds = new ArrayList<>();

      for (SoundCatalog.Category cat : SoundCatalog.Category.values()) {
         kinds.add(new String[]{cat.id, cat.en, cat.de});
      }

      kinds.add(new String[]{"music", "Music", "Musik"});
      sx = this.cx1;

      for (String[] kind : kinds) {
         boolean on = BassBoost.picked(kind[0]);
         String label = (on ? "✔ " : "") + Lang.t(kind[1], kind[2]);
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, on, mx, my, () -> {
            BassBoost.toggle(kind[0]);
            this.changed();
         });
      }

      y += 24;
      y = this.note(
         ctx,
         Lang.t(
            "\"Other Sounds\" means everything else, like steps, blocks and animals. Spotify stays the same: it runs outside the game.",
            "\"Andere Sounds\" ist alles Übrige, zum Beispiel Schritte, Blöcke und Tiere. Spotify bleibt gleich, weil es außerhalb des Spiels läuft."
         ),
         y,
         -10525067
      );
      return y + 6;
   }

   private int renderMuteSounds(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("MINECRAFT SOUNDS", "MINECRAFT-SOUNDS"), y, mx, my, "muteAttackSounds", "muteHurtSounds");
      y = this.toggle(
         ctx,
         y,
         Lang.t("Mute Minecraft's hit sounds (swing, crit, sweep …)", "Minecrafts Schlag-Sounds stumm (Schwung, Krit, Sweep …)"),
         c.muteAttackSounds,
         mx,
         my,
         v -> {
            cfg().muteAttackSounds = v;
            this.changed();
         }
      );
      y = this.toggle(
         ctx,
         y,
         Lang.t("Also mute the hurt sounds (when anyone gets hit, you too)", "Auch die \"Aua\"-Sounds stumm (wenn jemand getroffen wird, auch du)"),
         c.muteHurtSounds,
         mx,
         my,
         v -> {
            cfg().muteHurtSounds = v;
            this.changed();
         }
      );
      return y + 6;
   }

   private int renderCrystalGlow(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "CRYSTAL GLOW", y, mx, my, "crystalGlowOn", "crystalGlow");
      y = this.toggle(
         ctx, y, Lang.t("Crystal glow (the core of the crystal glows)", "Crystal-Leuchten (der Kern des Crystals leuchtet)"), c.crystalGlowOn, mx, my, v -> {
            cfg().crystalGlowOn = v;
            this.changed();
         }
      );
      this.slider(ctx, this.cx1, y, w, Lang.t("Glow strength", "Leucht-Stärke"), c.crystalGlow / 2.0F, 2.0F, mx, my, v -> {
         cfg().crystalGlow = Math.round(v * 200.0F) / 100.0F;
         this.changed();
      });
      y += 26;
      return this.preview(y, 92, py -> SettingsPreviews.crystal(ctx, this.cx1, py, this.cx2));
   }

   private int renderZoom(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "ZOOM", y, mx, my, "zoomEnabled", "zoomLevel", "zoomSmooth", "zoomScroll", "zoomToggle", "zoomCinematic");
      y = this.toggle(ctx, y, Lang.t("Zoom", "Zoom"), c.zoomEnabled, mx, my, v -> {
         cfg().zoomEnabled = v;
         this.changed();
      });
      KeyMapping zoomKey = Zoom.key();
      if (zoomKey != null) {
         y = this.keyRow(ctx, y, Lang.t("Zoom key", "Zoom-Taste"), zoomKey, mx, my);
      }

      ctx.drawString(this.font, Lang.t("Mode", "Modus"), this.cx1, y + 4, -6511697, false);
      int zx = this.segment(ctx, this.cx1 + 90, y, Lang.t("Hold key", "Taste halten"), !c.zoomToggle, mx, my, () -> {
         cfg().zoomToggle = false;
         this.changed();
      });
      this.segment(ctx, zx, y, Lang.t("Press on / off", "Drücken an / aus"), c.zoomToggle, mx, my, () -> {
         cfg().zoomToggle = true;
         this.changed();
      });
      y += 22;
      String zoomText = Lang.t("Zoom strength: ", "Zoom-Stärke: ") + String.format(Locale.ROOT, "%.1fx", c.zoomLevel);
      this.slider(ctx, this.cx1, y, w, zoomText, c.zoomLevel / 15.0F, 15.0F, mx, my, v -> {
         cfg().zoomLevel = Math.max(1.5F, Math.round(v * 150.0F) / 10.0F);
         this.changed();
      }, false);
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Smooth zoom", "Weich zoomen"), c.zoomSmooth, mx, my, v -> {
         cfg().zoomSmooth = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Mouse wheel changes the zoom while zooming", "Mausrad ändert den Zoom beim Zoomen"), c.zoomScroll, mx, my, v -> {
         cfg().zoomScroll = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Cinematic camera while zooming (smooth like a film)", "Filmische Kamera beim Zoomen (weich wie im Film)"),
         c.zoomCinematic,
         mx,
         my,
         v -> {
            cfg().zoomCinematic = v;
            this.changed();
         }
      );
      y += 4;
      return this.preview(y, 72, py -> SettingsPreviews.zoom(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderCrosshair(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "CROSSHAIR", y, mx, my, "crosshairSize", "crosshairColored", "crosshairColor", "crosshairRainbow", "crosshairOpacity");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("Works with every crosshair style from the menu.", "Klappt mit jedem Crosshair-Style aus dem Menü."),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      String sizeText = Lang.t("Crosshair size: ", "Crosshair-Größe: ") + Math.round(c.crosshairSize * 100.0F) + "%";
      this.slider(ctx, this.cx1, y, w, sizeText, (c.crosshairSize - 0.5F) / 2.5F, 1.0F, mx, my, v -> {
         cfg().crosshairSize = Math.round((0.5F + v * 2.5F) * 4.0F) / 4.0F;
         this.changed();
      }, false);
      y += 22;
      ctx.drawString(this.font, Lang.t("Color", "Farbe"), this.cx1, y + 4, -6511697, false);
      int chx = this.segment(ctx, this.cx1 + 58, y, Lang.t("Minecraft (inverted)", "Minecraft (umgekehrt)"), !c.crosshairColored, mx, my, () -> {
         cfg().crosshairColored = false;
         this.changed();
      });
      this.segment(ctx, chx, y, Lang.t("Own color", "Eigene Farbe"), c.crosshairColored, mx, my, () -> {
         cfg().crosshairColored = true;
         this.changed();
      });
      y += 22;
      if (c.crosshairColored) {
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.crosshairColor, c.crosshairRainbow, mx, my, (col, rb) -> {
            cfg().crosshairColor = col | 0xFF000000;
            cfg().crosshairRainbow = rb;
            cfg().crosshairColored = true;
            this.changed();
         });
         this.slider(ctx, this.cx1, y, w, Lang.t("Crosshair opacity", "Crosshair-Deckkraft"), c.crosshairOpacity, mx, my, v -> {
            cfg().crosshairOpacity = Math.max(0.1F, Math.round(v * 100.0F) / 100.0F);
            this.changed();
         });
         y += 22;
      }

      int chS = Math.max(5, Math.round(15.0F * c.crosshairSize * 1.3F));
      int chBox = Math.max(40, chS + 16);
      if (this.visible(y, y + chBox)) {
         previewScene(ctx, this.cx1, y, this.cx2, y + chBox);
         CustomCrosshair.drawPreview(ctx, (this.cx1 + this.cx2) / 2, y + chBox / 2, chS, false);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
      }

      y += chBox + 6;
      y += 4;
      y = this.section(
         ctx,
         Lang.t("TARGET INDICATOR", "ZIEL-ANZEIGE"),
         y,
         mx,
         my,
         "crosshairTarget",
         "crosshairTargetMode",
         "crosshairTargetColor",
         "crosshairTargetRainbow",
         "crosshairTargetPlayers"
      );
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Your crosshair changes a bit when it is on someone you can hit.",
            "Dein Crosshair verändert sich ein bisschen, wenn es auf jemandem ist, den du treffen kannst."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Target indicator", "Ziel-Anzeige"), c.crosshairTarget, mx, my, v -> {
         cfg().crosshairTarget = v;
         this.changed();
      });
      if (c.crosshairTarget) {
         ctx.drawString(this.font, Lang.t("Change", "Ändern"), this.cx1, y + 4, -6511697, false);
         int tx = this.cx1 + 58;

         for (ModConfig.TargetMode tm : ModConfig.TargetMode.values()) {
            tx = this.segment(ctx, tx, y, targetModeName(tm), c.crosshairTargetMode == tm, mx, my, () -> {
               cfg().crosshairTargetMode = tm;
               this.changed();
            });
         }

         y += 22;
         if (c.crosshairTargetMode != ModConfig.TargetMode.GROW) {
            y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.crosshairTargetColor, c.crosshairTargetRainbow, mx, my, (col, rb) -> {
               cfg().crosshairTargetColor = col | 0xFF000000;
               cfg().crosshairTargetRainbow = rb;
               this.changed();
            });
         }

         y = this.toggle(ctx, y, Lang.t("Only on players (not on mobs)", "Nur bei Spielern (nicht bei Mobs)"), c.crosshairTargetPlayers, mx, my, v -> {
            cfg().crosshairTargetPlayers = v;
            this.changed();
         });
         int ph2 = 44;
         int half = (w - 6) / 2;
         if (this.visible(y, y + ph2)) {
            for (int i = 0; i < 2; i++) {
               int bx1 = this.cx1 + i * (half + 6);
               int bx2 = bx1 + half;
               ctx.fillGradient(bx1, y, bx2, y + ph2, -12891549, -14143425);
               CustomCrosshair.drawPreview(ctx, (bx1 + bx2) / 2, y + 18, 22, i == 1);
               String label = i == 0 ? Lang.t("Normal", "Normal") : Lang.t("On target", "Auf dem Ziel");
               float sc = 0.75F;
               Theme.smallText(ctx, this.font, label, (bx1 + bx2) / 2.0F - this.font.width(label) * sc / 2.0F, y + ph2 - 9, -1, sc, true);
            }
         }

         y += ph2 + 6;
      }

      return y + 4;
   }

   private static String targetModeName(ModConfig.TargetMode mode) {
      return switch (mode) {
         case COLOR -> Lang.t("Color", "Farbe");
         case GROW -> Lang.t("Bigger", "Größer");
         case BOTH -> Lang.t("Both", "Beides");
      };
   }

   private int renderFullbright(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("BRIGHTNESS", "HELLIGKEIT"), y, mx, my, "fullbright", "fullbrightStrength");
      y = this.toggle(
         ctx,
         y,
         Lang.t("Fullbright (see everything in the dark, like night vision)", "Fullbright (im Dunkeln alles sehen, wie Nachtsicht)"),
         c.fullbright,
         mx,
         my,
         v -> {
            cfg().fullbright = v;
            this.changed();
         }
      );
      if (c.fullbright) {
         this.slider(ctx, this.cx1, y, w, Lang.t("Fullbright strength", "Fullbright-Stärke"), c.fullbrightStrength, mx, my, v -> {
            cfg().fullbrightStrength = Math.round(v * 100.0F) / 100.0F;
            this.changed();
         });
         y += 22;
      }

      y += 4;
      return this.preview(y, 60, py -> SettingsPreviews.fullbright(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderWorld(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("WORLD (ONLY FOR YOU)", "WELT (NUR FÜR DICH)"), y, mx, my, "hideWeather", "timeMode");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Only changes what you see. The server and other players are not affected.",
            "Ändert nur, was du siehst. Der Server und andere Spieler merken nichts."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Hide rain and snow (sky stays clear)", "Regen und Schnee ausblenden (Himmel bleibt klar)"), c.hideWeather, mx, my, v -> {
         cfg().hideWeather = v;
         this.changed();
      });
      ctx.drawString(this.font, Lang.t("Time", "Tageszeit"), this.cx1, y + 4, -6511697, false);
      int tx = this.cx1 + 58;

      for (ModConfig.TimeMode tm : ModConfig.TimeMode.values()) {
         tx = this.segment(ctx, tx, y, timeName(tm), c.timeMode == tm, mx, my, () -> {
            cfg().timeMode = tm;
            this.changed();
         });
      }

      y += 24;
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Morning = sunrise, Evening = sunset (looks best with Ultra Realistic Sky).",
            "Morgens = Sonnenaufgang, Abends = Sonnenuntergang (am schönsten mit Ultra Realistic Sky)."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 14;
      return this.preview(y, 64, py -> SettingsPreviews.world(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderAurora(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("NORTHERN LIGHTS", "POLARLICHTER"), y, mx, my, "auroraOn", "auroraNightOnly", "auroraEverywhere");
      y = this.note(
         ctx,
         Lang.t(
            "Glowing, moving lights in the sky - in any color. Only you see them.",
            "Leuchtende, wabernde Lichter am Himmel - in jeder Farbe. Nur du siehst sie."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Northern lights", "Polarlichter"), c.auroraOn, mx, my, v -> {
         cfg().auroraOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Only at night", "Nur nachts"), c.auroraNightOnly, mx, my, v -> {
         cfg().auroraNightOnly = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also in the Nether & End", "Auch im Nether & End"), c.auroraEverywhere, mx, my, v -> {
         cfg().auroraEverywhere = v;
         this.changed();
      });
      int boxH = 64;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -16446948, -15458246);
         long ms = Util.getMillis();

         for (int i = 0; i < 26; i++) {
            int sx = this.cx1 + 3 + (int)(i * 7919L % Math.max(1, w - 6));
            int sy = y + 3 + (int)(i * 104729L % (boxH - 20));
            ctx.fill(sx, sy, sx + 1, sy + 1, -1862270977);
         }

         float speed = Math.max(0.1F, c.auroraSpeed);
         float bright = Math.max(0.1F, c.auroraBrightness);
         boolean big = c.auroraStyle == 1;
         int cols = Math.max(1, w / 2);

         for (int i = 0; i < cols; i++) {
            float s = (float)i / cols;
            double tt = ms / 1000.0 * speed;
            int base = y + boxH - 14 - (int)Math.round(6.0 * Math.sin(s * 9.0F + tt * 0.6) + 3.0 * Math.sin(s * 23.0F - tt));
            int h = (int)Math.round((18.0 + 10.0 * Math.sin(s * 13.0F - tt * 0.4)) * Math.max(0.4F, c.auroraSize) * (big ? 1.8F : 1.0F));
            h = Math.min(h, base - y - 2);
            if (big) {
               bright = Math.min(1.2F, Math.max(0.1F, c.auroraBrightness) * 1.2F);
            }

            float pulse = (float)(0.6 + 0.4 * Math.sin(s * 17.0F + tt * 0.8));
            float ends = Math.min(1.0F, Math.min(s, 1.0F - s) / 0.15F);
            int a = Math.max(0, Math.min(255, Math.round(220.0F * bright * pulse * ends)));
            int bottom = Aurora.previewColor(s, 0.0F) & 16777215;
            int top = Aurora.previewColor(s, 1.0F) & 16777215;
            int x0 = this.cx1 + i * 2;
            ctx.fillGradient(x0, base - h, x0 + 2, base, top, a << 24 | bottom);
            ctx.fill(x0, base, x0 + 2, base + 1, Math.min(255, a + 30) << 24 | bottom);
         }

         ctx.fill(this.cx1, y + boxH - 8, this.cx2, y + boxH, -16051184);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
      }

      y += boxH + 8;
      y = this.section(ctx, Lang.t("STYLE", "ART"), y, mx, my, "auroraStyle");
      int sx = this.segment(ctx, this.cx1, y, Lang.t("Classic", "Klassisch"), c.auroraStyle != 1, mx, my, () -> {
         cfg().auroraStyle = 0;
         this.changed();
      });
      this.segment(ctx, sx, y, Lang.t("Big", "Groß"), c.auroraStyle == 1, mx, my, () -> {
         cfg().auroraStyle = 1;
         this.changed();
      });
      y += 24;
      y = this.note(
         ctx,
         c.auroraStyle == 1
            ? Lang.t(
               "Tall, bright curtains across the whole sky - up to right above you.", "Hohe, helle Vorhänge über den ganzen Himmel - bis direkt über dir."
            )
            : Lang.t("A band of light above the horizon.", "Ein Lichtband über dem Horizont."),
         y,
         -10525067
      );
      y = this.section(ctx, Lang.t("COLORS", "FARBEN"), y, mx, my, "auroraColorMode", "auroraColorA", "auroraColorB");
      int x = this.segment(ctx, this.cx1, y, Lang.t("One color", "Eine Farbe"), c.auroraColorMode == 0, mx, my, () -> {
         cfg().auroraColorMode = 0;
         this.changed();
      });
      x = this.segment(ctx, x, y, Lang.t("Two colors", "Zwei Farben"), c.auroraColorMode == 1, mx, my, () -> {
         cfg().auroraColorMode = 1;
         this.changed();
      });
      x = this.segment(ctx, x, y, Lang.t("Rainbow", "Regenbogen"), c.auroraColorMode == 2, mx, my, () -> {
         cfg().auroraColorMode = 2;
         this.changed();
      });
      this.segment(ctx, x, y, Lang.t("Natural", "Natürlich"), c.auroraColorMode == 3, mx, my, () -> {
         cfg().auroraColorMode = 3;
         this.changed();
      });
      y += 24;
      if (c.auroraColorMode == 3) {
         y = this.note(
            ctx,
            Lang.t("Like real northern lights: green, turquoise, blue and violet.", "Wie echte Polarlichter: Grün, Türkis, Blau und Violett."),
            y,
            -10525067
         );
      }

      if (c.auroraColorMode == 0 || c.auroraColorMode == 1) {
         Theme.smallText(
            ctx,
            this.font,
            c.auroraColorMode == 1 ? Lang.t("Bottom color", "Farbe unten") : Lang.t("Color", "Farbe"),
            this.cx1,
            y,
            -6511697,
            0.75F,
            false
         );
         y += 10;
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.auroraColorA, false, false, mx, my, (col, rb) -> {
            cfg().auroraColorA = col | 0xFF000000;
            cfg().auroraOn = true;
            this.changed();
         });
      }

      if (c.auroraColorMode == 1) {
         Theme.smallText(ctx, this.font, Lang.t("Top color", "Farbe oben"), this.cx1, y, -6511697, 0.75F, false);
         y += 10;
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.auroraColorB, false, false, mx, my, (col, rb) -> {
            cfg().auroraColorB = col | 0xFF000000;
            cfg().auroraOn = true;
            this.changed();
         });
      }

      y += 4;
      y = this.section(ctx, Lang.t("LOOK", "AUSSEHEN"), y, mx, my, "auroraBrightness", "auroraSpeed", "auroraSize", "auroraHeight", "auroraBands");
      this.slider(ctx, this.cx1, y, w, Lang.t("Brightness", "Helligkeit"), c.auroraBrightness, mx, my, v -> {
         cfg().auroraBrightness = Math.max(0.05F, Math.round(v * 20.0F) / 20.0F);
         this.changed();
      });
      y += 22;
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Speed: ", "Tempo: ") + Math.round(c.auroraSpeed * 100.0F) + "%", (c.auroraSpeed - 0.2F) / 2.8F, 1.0F, mx, my, v -> {
            cfg().auroraSpeed = Math.round((0.2F + v * 2.8F) * 10.0F) / 10.0F;
            this.changed();
         }, false
      );
      y += 22;
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Size: ", "Größe: ") + Math.round(c.auroraSize * 100.0F) + "%", (c.auroraSize - 0.4F) / 1.6F, 1.0F, mx, my, v -> {
            cfg().auroraSize = Math.round((0.4F + v * 1.6F) * 20.0F) / 20.0F;
            this.changed();
         }, false
      );
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Height in the sky", "Höhe am Himmel"), c.auroraHeight, mx, my, v -> {
         cfg().auroraHeight = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Bands: ", "Bänder: ") + c.auroraBands, (c.auroraBands - 1) / 4.0F, 1.0F, mx, my, v -> {
         cfg().auroraBands = 1 + Math.round(v * 4.0F);
         this.changed();
      }, false);
      return y + 24;
   }

   private int renderRealSky(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "ULTRA REALISTIC SKY", y, mx, my, "realSkyOn", "realSkyColors", "realSkyLighting");
      y = this.note(
         ctx,
         Lang.t(
            "A real sky by day and night: natural blue sky, sunrises and sunsets, sun with rays, a detailed moon with phases, stars, Milky Way and northern lights. Only for you.",
            "Ein echter Himmel bei Tag und Nacht: natürlicher blauer Himmel, Sonnenauf- und -untergänge, Sonne mit Strahlen, detaillierter Mond mit Phasen, Sterne, Milchstraße und Polarlichter. Nur für dich."
         ),
         y,
         -10525067
      );
      int boxH = 70;
      if (this.visible(y, y + boxH)) {
         long ms = Util.getMillis();
         int pw = (w - 8) / 3;
         String[][] labels = new String[][]{{"Day", "Tag"}, {"Sunset", "Sonnenuntergang"}, {"Night", "Nacht"}};

         for (int k = 0; k < 3; k++) {
            int x1 = this.cx1 + k * (pw + 4);
            int x2 = x1 + pw;
            int y1 = y;
            int y2 = y + boxH;
            if (k == 0) {
               ctx.fillGradient(x1, y, x2, y2, -13999400, -4928270);
               int sx = x1 + pw * 2 / 3;
               int sy = y + 18;

               for (int r = 16; r > 0; r -= 2) {
                  ctx.fill(sx - r, sy - r, sx + r, sy + r, (int)(6.0F + (16 - r) * 2.2F) << 24 | 16774876);
               }

               ctx.fill(sx - 3, sy - 3, sx + 3, sy + 3, -12);
            } else if (k == 1) {
               ctx.fillGradient(x1, y, x2, y + boxH / 2, -15065008, -7714184);
               ctx.fillGradient(x1, y + boxH / 2, x2, y2, -7714184, -26038);
               int sx = x1 + pw / 2;
               int sy = y2 - 12;

               for (int r = 20; r > 0; r -= 2) {
                  ctx.fill(sx - r, sy - r / 2, sx + r, sy + r / 2, (int)(5.0F + (20 - r) * 2.0F) << 24 | 16756832);
               }

               ctx.fill(sx - 4, sy - 4, sx + 4, sy + 2, -10080);
            } else {
               ctx.fillGradient(x1, y, x2, y2, -16645108, -15853004);

               for (int i = 0; i < 40; i++) {
                  int px = x1 + 2 + (int)((i * 7919L + 13L) % Math.max(1, pw - 4));
                  int py = y1 + 2 + (int)((i * 104729L + 7L) % (boxH - 14));
                  float tw = c.realSkyTwinkle ? 0.6F + 0.4F * (float)Math.sin(ms / 1000.0 * (1 + i % 4) + i) : 1.0F;
                  int a = Math.max(0, Math.min(255, Math.round((i % 6 == 0 ? 255 : 150) * tw)));
                  ctx.fill(px, py, px + 1, py + 1, a << 24 | (i % 5 == 0 ? 16771272 : (i % 3 == 0 ? 13688063 : 16777215)));
               }

               if (c.auroraOn) {
                  for (int i = 0; i < pw; i += 2) {
                     double tt = ms / 1000.0;
                     int base = y1 + 34 + (int)Math.round(5.0 * Math.sin(i * 0.08 + tt * 0.6));
                     int h = 16 + (int)Math.round(6.0 * Math.sin(i * 0.13 - tt * 0.4));
                     int bottom = Aurora.previewColor((float)i / pw, 0.0F) & 16777215;
                     int top = Aurora.previewColor((float)i / pw, 1.0F) & 16777215;
                     ctx.fillGradient(x1 + i, base - h, x1 + i + 2, base, top, -1879048192 | bottom);
                  }
               }

               if (c.realSkyMoon) {
                  int mx0 = x1 + pw - 18;
                  int my0 = y1 + 14;
                  ctx.fill(mx0 - 6, my0 - 6, mx0 + 6, my0 + 6, 415815935);
                  ctx.fill(mx0 - 4, my0 - 4, mx0 + 4, my0 + 4, -1513762);
                  ctx.fill(mx0 - 2, my0 - 1, mx0, my0 + 1, -4671826);
                  ctx.fill(mx0 + 1, my0 + 1, mx0 + 3, my0 + 3, -3882310);
               }
            }

            ctx.fill(x1, y2 - 8, x2, y2, -16051184);
            Theme.smallText(ctx, this.font, Lang.t(labels[k][0], labels[k][1]), x1 + 4, y1 + 3, -1, 0.75F, true);
         }
      }

      y += boxH + 8;
      y = this.toggle(ctx, y, "Ultra Realistic Sky", c.realSkyOn, mx, my, v -> {
         cfg().realSkyOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Day/Night sky effects", "Tag/Nacht-Himmelseffekte"), c.realSkyColors, mx, my, v -> {
         cfg().realSkyColors = v;
         this.changed();
      });
      y = this.toggle(
         ctx, y, Lang.t("Dynamic lighting (warm at sunset, cool at night)", "Dynamisches Licht (abends warm, nachts kühl)"), c.realSkyLighting, mx, my, v -> {
            cfg().realSkyLighting = v;
            this.changed();
         }
      );
      y += 6;
      y = this.section(ctx, Lang.t("SUN & MOON", "SONNE & MOND"), y, mx, my, "realSkySun", "realSkyMoon");
      y = this.toggle(ctx, y, Lang.t("Realistic sun (glow & sun rays)", "Realistische Sonne (Leuchten & Sonnenstrahlen)"), c.realSkySun, mx, my, v -> {
         cfg().realSkySun = v;
         this.changed();
      });
      y = this.toggle(
         ctx, y, Lang.t("Realistic moon (craters, phases, moonlight)", "Realistischer Mond (Krater, Phasen, Mondschein)"), c.realSkyMoon, mx, my, v -> {
            cfg().realSkyMoon = v;
            this.changed();
         }
      );
      y += 6;
      y = this.section(ctx, Lang.t("OWN SUN & MOON", "EIGENE SONNE & MOND"), y, mx, my, "skySunImage", "skyMoonImage");
      y = this.note(
            ctx,
            Lang.t(
               "Use your own picture as the sun or the moon. Works with every sky, also with Ultra Realistic Sky off.",
               "Nimm dein eigenes Bild als Sonne oder Mond. Geht mit jedem Himmel, auch wenn Ultra Realistic Sky aus ist."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.ownSkyImage(ctx, y, mx, my, Lang.t("Sun", "Sonne"), c.skySunImage, name -> cfg().skySunImage = name);
      y = this.ownSkyImage(ctx, y, mx, my, Lang.t("Moon", "Mond"), c.skyMoonImage, name -> cfg().skyMoonImage = name);
      y += 6;
      y = this.section(ctx, Lang.t("NORTHERN LIGHTS", "POLARLICHTER"), y, mx, my, "auroraOn");
      y = this.toggle(ctx, y, "Aurora Mode", c.auroraOn, mx, my, v -> {
         cfg().auroraOn = v;
         this.changed();
      });
      String more = Lang.t("Colors & look of the northern lights", "Farben & Aussehen der Polarlichter");
      this.button(ctx, this.cx1, y + 2, this.font.width(more) + 16, 16, more, false, mx, my, () -> this.selectFeature("aurora"));
      y += 26;
      y = this.section(ctx, Lang.t("CLOUDS", "WOLKEN"), y, mx, my, "realSkyClouds", "realSkyAutoClouds", "realSkyCloudAmount");
      y = this.note(
         ctx,
         Lang.t(
            "Never double clouds: with realistic clouds, Minecraft's blocky clouds are always off.",
            "Nie doppelte Wolken: Mit realistischen Wolken sind Minecrafts eckige Wolken immer aus."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Realistic clouds", "Realistische Wolken"), c.realSkyClouds, mx, my, v -> {
         cfg().realSkyClouds = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Turn off Minecraft clouds automatically", "Minecraft-Wolken automatisch aus"), c.realSkyAutoClouds, mx, my, v -> {
         cfg().realSkyAutoClouds = v;
         this.changed();
      });
      if (c.realSkyClouds) {
         this.slider(ctx, this.cx1, y, w, Lang.t("Cloud amount", "Wolken-Menge"), c.realSkyCloudAmount, mx, my, v -> {
            cfg().realSkyCloudAmount = Math.round(v * 20.0F) / 20.0F;
            this.changed();
         });
         y += 22;
      }

      y += 6;
      y = this.section(ctx, Lang.t("STARS", "STERNE"), y, mx, my, "realSkyMilkyWay", "realSkyTwinkle", "realSkyStars", "realSkyBrightness");
      y = this.toggle(ctx, y, Lang.t("Milky Way", "Milchstraße"), c.realSkyMilkyWay, mx, my, v -> {
         cfg().realSkyMilkyWay = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Stars twinkle", "Sterne funkeln"), c.realSkyTwinkle, mx, my, v -> {
         cfg().realSkyTwinkle = v;
         this.changed();
      });
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Amount: ", "Menge: ") + Math.round(c.realSkyStars * 100.0F) + "%", (c.realSkyStars - 0.2F) / 1.8F, 1.0F, mx, my, v -> {
            cfg().realSkyStars = Math.round((0.2F + v * 1.8F) * 20.0F) / 20.0F;
            this.changed();
         }, false
      );
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Brightness: ", "Helligkeit: ") + Math.round(c.realSkyBrightness * 100.0F) + "%",
         (c.realSkyBrightness - 0.1F) / 1.4F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().realSkyBrightness = Math.round((0.1F + v * 1.4F) * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      return y + 24;
   }

   private int renderAncient(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "ANCIENT DEBRIS", y, mx, my, "ancientOn", "ancientColor", "ancientStrength");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Ancient Debris gets a color, so you find it faster. Works with every texture pack. Only for you.",
            "Ancient Debris bekommt eine Farbe, damit du ihn schneller findest. Klappt mit jedem Texturepack. Nur für dich."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Color Ancient Debris", "Ancient Debris einfärben"), c.ancientOn, mx, my, v -> {
         cfg().ancientOn = v;
         this.changed();
      });
      int previewSize = 36;
      int previewW = previewSize * 2 + 6;
      int lw = w - previewW - 10;
      y = this.colorPicker(ctx, y, lw, AncientColor.CHOICES, c.ancientColor, false, false, mx, my, (col, rb) -> {
         cfg().ancientColor = col | 0xFF000000;
         cfg().ancientOn = true;
         this.changed();
      });
      this.slider(ctx, this.cx1, y, lw, Lang.t("Color strength", "Farb-Stärke"), c.ancientStrength, mx, my, v -> {
         cfg().ancientStrength = Math.max(0.1F, Math.round(v * 100.0F) / 100.0F);
         this.changed();
      });
      y += 22;
      int px1 = this.cx2 - previewW;
      if (this.visible(y, y + previewSize + 12)) {
         AncientColor.drawPreview(ctx, px1, y + 2, previewSize, 6);
         float sc = 0.75F;
         String before = Lang.t("Normal", "Normal");
         String after = Lang.t("Colored", "Gefärbt");
         Theme.smallText(
            ctx, this.font, before, px1 + (previewSize - this.font.width(before) * sc) / 2.0F, y + previewSize + 5, -10525067, sc, false
         );
         Theme.smallText(
            ctx,
            this.font,
            after,
            px1 + previewSize + 6 + (previewSize - this.font.width(after) * sc) / 2.0F,
            y + previewSize + 5,
            -10525067,
            sc,
            false
         );
      }

      if (AncientColor.needsReload()) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t(
               "● The textures reload when you leave the settings (takes a few seconds).",
               "● Die Texturen laden neu, wenn du die Einstellungen verlässt (dauert ein paar Sekunden)."
            ),
            this.cx1,
            y,
            Theme.ACCENT_SOFT,
            0.75F,
            false
         );
         y += 11;
      }

      return y + 4;
   }

   private int renderItemGlow(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ITEM GLOW", "ITEM-LEUCHTEN"), y, mx, my, "itemGlowOn", "itemGlowColor", "itemGlowRainbow");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Items on the ground get a glowing outline in your color (like the Glowing effect). Only for you.",
            "Items am Boden bekommen einen leuchtenden Umriss in deiner Farbe (wie der Leuchten-Effekt). Nur für dich."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Item glow", "Item-Leuchten"), c.itemGlowOn, mx, my, v -> {
         cfg().itemGlowOn = v;
         this.changed();
      });
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.itemGlowColor, c.itemGlowRainbow, mx, my, (col, rb) -> {
         cfg().itemGlowColor = col | 0xFF000000;
         cfg().itemGlowRainbow = rb;
         cfg().itemGlowOn = true;
         this.changed();
      });
      y += 4;
      return this.preview(y, 78, py -> SettingsPreviews.groundItems(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderTrimGlow(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("TRIM GLOW", "TRIM-LEUCHTEN"), y, mx, my, "trimGlowOn", "trimGlow");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Armor trims glow in the color of their material - on everyone you see and on armor items.",
            "Rüstungs-Trims leuchten in der Farbe ihres Materials - bei allen, die du siehst, und auf Rüstungs-Items."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Trim glow", "Trim-Leuchten"), c.trimGlowOn, mx, my, v -> {
         cfg().trimGlowOn = v;
         this.changed();
      });
      this.slider(ctx, this.cx1, y, w, Lang.t("Glow strength", "Leucht-Stärke"), c.trimGlow / 3.0F, 3.0F, mx, my, v -> {
         cfg().trimGlow = Math.round(v * 300.0F) / 100.0F;
         cfg().trimGlowOn = true;
         this.changed();
      });
      y += 28;
      return this.preview(y, 52, py -> SettingsPreviews.trims(ctx, this.cx1, py, this.cx2));
   }

   private int renderKillstreak(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("KILLSTREAK STYLES", "KILLSTREAK-STYLES"),
         y,
         mx,
         my,
         "killstreakOn",
         "killstreakGold",
         "killstreakRed",
         "killstreakRainbow",
         "killstreakMobs",
         "killstreakCrystal",
         "killstreakFire",
         "killstreakBanner"
      );
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "The more kills in a row, the more your crystals and fire glow. After you die: back to normal.",
            "Je mehr Kills am Stück, desto krasser leuchten deine Crystals und das Feuer. Nach deinem Tod: wieder normal."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Killstreak styles", "Killstreak-Styles"), c.killstreakOn, mx, my, v -> {
         cfg().killstreakOn = v;
         this.changed();
      });
      int third = (w - 12) / 3;
      this.slider(ctx, this.cx1, y, third, Lang.t("Gold from ", "Gold ab ") + c.killstreakGold, (c.killstreakGold - 1) / 19.0F, 1.0F, mx, my, v -> {
         cfg().killstreakGold = 1 + Math.round(v * 19.0F);
         this.fixStreakOrder(0);
         this.changed();
      }, false);
      this.slider(ctx, this.cx1 + third + 6, y, third, Lang.t("Red from ", "Rot ab ") + c.killstreakRed, (c.killstreakRed - 2) / 28.0F, 1.0F, mx, my, v -> {
         cfg().killstreakRed = 2 + Math.round(v * 28.0F);
         this.fixStreakOrder(1);
         this.changed();
      }, false);
      this.slider(
         ctx,
         this.cx1 + 2 * (third + 6),
         y,
         third,
         Lang.t("Rainbow from ", "Regenbogen ab ") + c.killstreakRainbow,
         (c.killstreakRainbow - 3) / 47.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().killstreakRainbow = 3 + Math.round(v * 47.0F);
            this.fixStreakOrder(2);
            this.changed();
         },
         false
      );
      y += 24;
      int bw = (w - 12) / 3;
      int[] cols = new int[]{-14278, -50630, HitColor.rainbow((float)Util.getMillis() / 500.0F)};
      String[] names = new String[]{Lang.t("Gold", "Gold"), Lang.t("Red", "Rot"), Lang.t("Rainbow", "Regenbogen")};
      int[] at = new int[]{c.killstreakGold, c.killstreakRed, c.killstreakRainbow};

      for (int i = 0; i < 3; i++) {
         int bx = this.cx1 + i * (bw + 6);
         if (!this.visible(y, y + 22)) {
            break;
         }

         Theme.round(ctx, bx, y, bx + bw, y + 22, Theme.withAlpha(-16777216, 0.3F));
         Theme.round(ctx, bx + 4, y + 4, bx + 18, y + 18, cols[i]);
         ctx.drawString(this.font, names[i], bx + 22, y + 3, cols[i], false);
         Theme.smallText(ctx, this.font, Lang.t("from " + at[i] + " kills", "ab " + at[i] + " Kills"), bx + 22, y + 13, -10525067, 0.75F, false);
      }

      y += 28;
      y = this.toggle(ctx, y, Lang.t("Crystals glow in the color", "Crystals leuchten in der Farbe"), c.killstreakCrystal, mx, my, v -> {
         cfg().killstreakCrystal = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Fire on your screen in the color", "Feuer am Bildschirm in der Farbe"), c.killstreakFire, mx, my, v -> {
         cfg().killstreakFire = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Show \"3 kills in a row\" when a new level starts", "\"3 Kills in Folge\" zeigen, wenn eine neue Stufe kommt"),
         c.killstreakBanner,
         mx,
         my,
         v -> {
            cfg().killstreakBanner = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Also count mobs (to try it out)", "Auch Mobs zählen (zum Ausprobieren)"), c.killstreakMobs, mx, my, v -> {
         cfg().killstreakMobs = v;
         this.changed();
      });
      int streakNow = Killstreak.streak();
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("Now: " + streakNow + (streakNow == 1 ? " kill in a row" : " kills in a row"), "Gerade: " + streakNow + " Kills in Folge"),
         this.cx1,
         y + 2,
         Theme.ACCENT_SOFT,
         0.75F,
         false
      );
      return y + 14;
   }

   private void fixStreakOrder(int changedIndex) {
      ModConfig c = cfg();
      if (changedIndex == 0) {
         c.killstreakRed = Math.max(c.killstreakRed, c.killstreakGold + 1);
         c.killstreakRainbow = Math.max(c.killstreakRainbow, c.killstreakRed + 1);
      } else if (changedIndex == 1) {
         c.killstreakGold = Math.min(c.killstreakGold, c.killstreakRed - 1);
         c.killstreakRainbow = Math.max(c.killstreakRainbow, c.killstreakRed + 1);
      } else {
         c.killstreakRed = Math.min(c.killstreakRed, c.killstreakRainbow - 1);
         c.killstreakGold = Math.min(c.killstreakGold, c.killstreakRed - 1);
      }

      c.killstreakGold = Math.max(1, c.killstreakGold);
   }

   private int renderClearView(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("FOG & CLEAR VIEW", "NEBEL & KLARSICHT"), y, mx, my, "noFog", "clearWater", "clearLava");
      y = this.note(ctx, Lang.t("See far and clearly. Only changes what you see.", "Weit und klar sehen. Ändert nur, was du siehst."), y, -10525067);
      y = this.toggle(ctx, y, Lang.t("No fog (far away)", "Kein Nebel (in der Ferne)"), c.noFog, mx, my, v -> {
         cfg().noFog = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Clear water (no fog, no blue overlay, sky stays visible)", "Klares Wasser (kein Nebel, kein blaues Bild, Himmel bleibt sichtbar)"),
         c.clearWater,
         mx,
         my,
         v -> {
            cfg().clearWater = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Clear lava (see through lava)", "Klare Lava (durch Lava sehen)"), c.clearLava, mx, my, v -> {
         cfg().clearLava = v;
         this.changed();
      });
      y += 4;
      return this.preview(y, 64, py -> SettingsPreviews.clearView(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderPauseMusic(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(
         ctx,
         Lang.t("MUSIC IN THE PAUSE MENU", "MUSIK IM ESC-MENÜ"),
         y,
         mx,
         my,
         "pauseMusicOn",
         "pauseMusicLyrics",
         "pauseMusicRight",
         "pauseMusicHideIdle",
         "pauseMusicScale"
      );
      y = this.note(
         ctx,
         Lang.t(
            "Press Esc in a world: next to the buttons you see the song, cover, time, buttons and lyrics (Spotify, browser, ...).",
            "Drück in einer Welt Esc: neben den Knöpfen siehst du Song, Cover, Zeit, Knöpfe und Lyrics (Spotify, Browser, ...)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Show it", "Anzeigen"), c.pauseMusicOn, mx, my, v -> {
         cfg().pauseMusicOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Lyrics preview", "Lyrics-Vorschau"), c.pauseMusicLyrics, mx, my, v -> {
         cfg().pauseMusicLyrics = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("On the right instead of the left", "Rechts statt links"), c.pauseMusicRight, mx, my, v -> {
         cfg().pauseMusicRight = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Hide when no music is playing", "Ausblenden, wenn keine Musik läuft"), c.pauseMusicHideIdle, mx, my, v -> {
         cfg().pauseMusicHideIdle = v;
         this.changed();
      });
      if (c.pauseMusicLyrics) {
         y = this.note(
            ctx,
            Lang.t(
               "Lyrics come from lrclib.net like the floating lyrics (only song name and artist are sent).",
               "Die Lyrics kommen wie bei den Floating Lyrics von lrclib.net (geschickt werden nur Songname und Künstler)."
            ),
            y,
            -10525067
         );
      }

      this.slider(
         ctx,
         this.cx1,
         y,
         this.cx2 - this.cx1,
         Lang.t("Size: ", "Größe: ") + Math.round(c.pauseMusicScale * 100.0F) + "%",
         c.pauseMusicScale - 0.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().pauseMusicScale = 0.5F + Math.round(v * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 26;
      float s = c.pauseMusicScale;
      int cardW = Math.min(150, this.cx2 - this.cx1);
      int cardH = PauseMusic.height(MediaHud.sample(), cardW);
      int shownW = Math.min(this.cx2 - this.cx1, Math.round(cardW * s));
      float k = (float)shownW / cardW;
      return this.preview(y, Math.round(cardH * k), top -> {
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(this.cx1 + (this.cx2 - this.cx1 - shownW) / 2.0F, top);
         m.scale(k, k);
         PauseMusic.drawPreview(ctx, 0, 0, cardW);
         m.popMatrix();
         return top + Math.round(cardH * k);
      });
   }

   private int renderPauseFigure(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(
         ctx, Lang.t("YOUR SKIN IN THE PAUSE MENU", "DEIN SKIN IM ESC-MENÜ"), y, mx, my, "pauseFigureOn", "pauseFigureSpin", "pauseFigureCosmetics"
      );
      y = this.note(
         ctx,
         Lang.t(
            "Press Esc in a world: on the right there is only your skin - no background, no buttons. It turns slowly; with the mouse over it, it follows the mouse.",
            "Drück in einer Welt Esc: rechts steht nur dein Skin - ohne Hintergrund, ohne Knöpfe. Er dreht sich langsam; mit der Maus darüber folgt er der Maus."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Show my skin", "Meinen Skin anzeigen"), c.pauseFigureOn, mx, my, v -> {
         cfg().pauseFigureOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Turns slowly", "Dreht sich langsam"), c.pauseFigureSpin, mx, my, v -> {
         cfg().pauseFigureSpin = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("With my cosmetics", "Mit meinen Cosmetics"), c.pauseFigureCosmetics, mx, my, v -> {
         cfg().pauseFigureCosmetics = v;
         this.changed();
      });
      if (c.pauseMusicOn && c.pauseMusicRight) {
         y = this.note(
            ctx,
            Lang.t("The music card is on the right - so your skin is on the left.", "Die Musik-Karte ist rechts - darum steht dein Skin links."),
            y,
            -10525067
         );
      }

      y += 4;
      int figW = Math.min(90, this.cx2 - this.cx1);
      int figH = 140;
      return this.preview(y, figH, top -> {
         PauseFigure.drawPreview(ctx, this.cx1 + (this.cx2 - this.cx1 - figW) / 2, top, figW, figH);
         return top + figH;
      });
   }

   private int renderCoverCape(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("COVER CAPE", "COVER-CAPE"), y, mx, my, "coverCapeOn", "coverCapeOnlyPlaying", "coverCapeText");
      y = this.note(
         ctx,
         Lang.t(
            "While music is playing (Spotify, browser ...), you wear the song's cover as a cape - with the song name and artist below it. It changes with every song. Only you see it (F5 / inventory).",
            "Solange Musik läuft (Spotify, Browser ...), trägst du das Cover vom Lied als Cape - mit Liedname und Künstler darunter. Er wechselt mit jedem Lied. Nur du siehst ihn (F5 / Inventar)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Cover as cape", "Cover als Cape"), c.coverCapeOn, mx, my, v -> {
         cfg().coverCapeOn = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Only while music plays (paused = your normal back cosmetic)", "Nur wenn Musik läuft (bei Pause dein normales Rücken-Cosmetic)"),
         c.coverCapeOnlyPlaying,
         mx,
         my,
         v -> {
            cfg().coverCapeOnlyPlaying = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Song name and artist on the cape", "Liedname und Künstler auf dem Cape"), c.coverCapeText, mx, my, v -> {
         cfg().coverCapeText = v;
         this.changed();
      });
      if (!c.cosmeticsOn) {
         y = this.note(
            ctx, Lang.t("Cosmetics are off - turn them on under \"Cosmetics\".", "Cosmetics sind aus - schalte sie unter \"Cosmetics\" an."), y, -10525067
         );
      } else if (Cosmetics.hidden(Cosmetics.Slot.BACK)) {
         y = this.note(
            ctx,
            Lang.t("Your back slot is hidden - show it under \"Cosmetics\".", "Dein Rücken-Platz ist ausgeblendet - zeig ihn unter \"Cosmetics\"."),
            y,
            -10525067
         );
      }

      y += 4;
      boolean shown = c.coverCapeOn && CoverCape.active();
      if (!shown) {
         y = this.note(
            ctx,
            Lang.t("No music right now - start a song and the cape appears here.", "Gerade läuft keine Musik - starte ein Lied, dann siehst du das Cape hier."),
            y,
            -10525067
         );
      }

      float yaw = 180.0F + (float)Math.sin(Util.getMillis() / 1500.0) * 30.0F;
      String ids = shown ? "spotify_cover_cape" : "";
      return this.preview(y, 140, top -> {
         StylePreviews.cosmeticPreview(ctx, this.cx1, top, this.cx2 - this.cx1, 140, ids, yaw);
         return top + 140;
      });
   }

   private int seeTextToggle(GuiGraphics ctx, int y, int mx, int my) {
      return this.toggle(ctx, y, Lang.t("See the text above other players' heads", "Text über dem Kopf von anderen sehen"), cfg().seeOthersText, mx, my, v -> {
         cfg().seeOthersText = v;
         this.changed();
      });
   }

   private int renderCosmeticSettings(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         "COSMETICS",
         y,
         mx,
         my,
         "cosmeticsOn",
         "cosmeticHidden",
         "capePhysics",
         "capePhysicsStrength",
         "capeSideSway",
         "capeHideElytra",
         "wingJump",
         "backWeaponOn",
         "backWeaponSecond",
         "backWeaponWithCape",
         "petReact",
         "petSleepSeconds",
         "petFirstPerson",
         "petShoulder",
         "petShake",
         "petRunAhead",
         "petSniff",
         "walkTrail",
         "onlineCosmetics",
         "seeOthersCosmetics",
         "seeOthersText",
         "friendNotes"
      );
      y = this.note(
         ctx,
         Lang.t(
            "You see them in F5 / inventory (a walking companion also in first person). With \"Online\" on, others with Astra see them too. Choose them in the cosmetics window.",
            "Du siehst sie in F5 / Inventar (einen laufenden Begleiter auch in der Ich-Ansicht). Mit \"Online\" sehen sie auch andere mit Astra. Aussuchen kannst du sie im Cosmetics-Fenster."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Show cosmetics", "Cosmetics anzeigen"), c.cosmeticsOn, mx, my, v -> {
         cfg().cosmeticsOn = v;
         cfg().saveCosmeticsOnly();
      });
      String open = Lang.t("Open cosmetics window ›", "Cosmetics-Fenster öffnen ›");
      if (this.visible(y, y + 18)) {
         this.button(
            ctx, this.cx1, y, this.font.width(open) + 20, 18, open, true, mx, my, () -> this.minecraft.setScreen(new CosmeticsScreen(this))
         );
      }

      y += 26;
      Theme.smallText(ctx, this.font, "ONLINE", this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.toggle(
         ctx,
         y,
         Lang.t("Others with the mod see my cosmetics (and I see theirs)", "Andere mit der Mod sehen meine Cosmetics (und ich ihre)"),
         c.onlineCosmetics,
         mx,
         my,
         v -> {
            cfg().onlineCosmetics = v;
            this.changed();
         }
      );
      if (c.onlineCosmetics) {
         y = this.toggle(ctx, y, Lang.t("See other players' cosmetics", "Cosmetics von anderen sehen"), c.seeOthersCosmetics, mx, my, v -> {
            cfg().seeOthersCosmetics = v;
            this.changed();
         });
         y = this.seeTextToggle(ctx, y, mx, my);
      }

      y = this.toggle(
         ctx,
         y,
         Lang.t("Show a hint when friends write or add me", "Hinweis zeigen, wenn Freunde schreiben oder mich hinzufügen"),
         c.friendNotes,
         mx,
         my,
         v -> {
            cfg().friendNotes = v;
            this.changed();
         }
      );
      y = this.note(ctx, OnlineCosmetics.statusText(), y, OnlineCosmetics.statusColor());
      String test = Lang.t("Test connection", "Verbindung testen");
      if (this.visible(y, y + 18)) {
         this.button(ctx, this.cx1, y, this.font.width(test) + 20, 18, test, true, mx, my, OnlineCosmetics::testConnection);
      }

      y += 22;
      String result = OnlineCosmetics.testResult();
      if (!result.isEmpty()) {
         y = this.note(ctx, result, y, -10525067);
      }

      y += 4;
      Theme.smallText(ctx, this.font, Lang.t("Each slot", "Jeder Platz einzeln"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;

      for (Cosmetics.Slot s : Cosmetics.Slot.values()) {
         Cosmetics.Def worn = Cosmetics.byId(Cosmetics.selectedId(s));
         String label = s.label() + ": " + (worn == null ? Lang.t("nothing chosen", "nichts gewählt") : worn.label());
         boolean shown = !Cosmetics.hidden(s);
         y = this.toggle(ctx, y, label, shown, mx, my, v -> Cosmetics.setHidden(s, !v));
      }

      y += 6;
      Theme.smallText(ctx, this.font, Lang.t("CAPE", "CAPE"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Cape blows when you run, jump and fall", "Cape weht beim Laufen, Springen und Fallen"), c.capePhysics, mx, my, v -> {
         cfg().capePhysics = v;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Strength: ", "Stärke: ") + Math.round(c.capePhysicsStrength * 100.0F) + "%",
         c.capePhysicsStrength / 2.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().capePhysicsStrength = Math.round(v * 40.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 26;
      y = this.toggle(
         ctx,
         y,
         Lang.t("Cape also swings to the side (off = only backwards)", "Cape schwingt auch zur Seite (aus = nur nach hinten)"),
         c.capeSideSway,
         mx,
         my,
         v -> {
            cfg().capeSideSway = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Hide cape while you wear an elytra", "Cape weg, solange du eine Elytra trägst"), c.capeHideElytra, mx, my, v -> {
         cfg().capeHideElytra = v;
         this.changed();
      });
      y += 6;
      Theme.smallText(ctx, this.font, Lang.t("WINGS", "FLÜGEL"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.toggle(
         ctx,
         y,
         Lang.t("Wings flap when you jump and glide when you fall", "Flügel schlagen beim Springen und gleiten beim Fallen"),
         c.wingJump,
         mx,
         my,
         v -> {
            cfg().wingJump = v;
            this.changed();
         }
      );
      y += 6;
      Theme.smallText(ctx, this.font, Lang.t("SWORD ON YOUR BACK", "WAFFE AM RÜCKEN"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.note(
         ctx,
         Lang.t(
            "Your sword from the hotbar hangs on your back while you don't hold it - with the look of your sword style.",
            "Dein Schwert aus der Hotbar hängt auf deinem Rücken, solange du es nicht in der Hand hältst - im Aussehen deines Schwert-Styles."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Sword on your back", "Schwert am Rücken"), c.backWeaponOn, mx, my, v -> {
         cfg().backWeaponOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also axe or mace (crossed)", "Dazu Axt oder Mace (gekreuzt)"), c.backWeaponSecond, mx, my, v -> {
         cfg().backWeaponSecond = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Also with a cape (off = no weapon while you wear a cape)", "Auch mit Cape (aus = kein Schwert, solange du ein Cape trägst)"),
         c.backWeaponWithCape,
         mx,
         my,
         v -> {
            cfg().backWeaponWithCape = v;
            this.changed();
         }
      );
      y += 6;
      Theme.smallText(ctx, this.font, Lang.t("COMPANION", "BEGLEITER"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.note(
         ctx,
         Lang.t(
            "After a kill it jumps for joy. If you do nothing for a while, it falls asleep - sometimes on the ground in front of you, sometimes on your shoulder. Move and it wakes up.",
            "Nach einem Kill macht er einen Freudensprung. Machst du eine Weile nichts, schläft er ein - mal auf dem Boden vor dir, mal auf deiner Schulter. Bewegst du dich, wacht er auf."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Companion reacts", "Begleiter reagiert"), c.petReact, mx, my, v -> {
         cfg().petReact = v;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Falls asleep after: ", "Schläft ein nach: ") + c.petSleepSeconds + " s",
         (c.petSleepSeconds - 10) / 110.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().petSleepSeconds = 10 + Math.round(v * 22.0F) * 5;
            this.changed();
         },
         false
      );
      y += 26;
      y += 4;
      Theme.smallText(ctx, this.font, Lang.t("TRAIL WHILE WALKING", "SPUR BEIM LAUFEN"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.note(
         ctx,
         Lang.t(
            "Behind your feet: blossoms, sparks or snowflakes. Only you see it.", "Hinter deinen Füßen: Blüten, Funken oder Schneeflocken. Nur du siehst sie."
         ),
         y,
         -10525067
      );
      List<String> trailIds = WalkTrail.KINDS;
      y = this.choiceRow(
         ctx,
         y,
         List.of(
            Lang.t("Off", "Aus"),
            Lang.t("Blossoms", "Blüten"),
            Lang.t("Sparks", "Funken"),
            Lang.t("Snowflakes", "Schneeflocken"),
            Lang.t("Glowing footprints", "Leuchtende Fußspuren"),
            Lang.t("★ Gold", "★ Gold"),
            Lang.t("★ Stars", "★ Sterne")
         ),
         Math.max(0, trailIds.indexOf(c.walkTrail)),
         mx,
         my,
         i -> {
            if (!WalkTrail.locked(trailIds.get(i))) {
               cfg().walkTrail = trailIds.get(i);
               this.changed();
            }
         }
      );
      if (WalkTrail.locked("gold")) {
         y = this.note(ctx, vipNote(), y, -10525067);
      }

      y += 4;
      Theme.smallText(ctx, this.font, Lang.t("WALKING COMPANIONS", "LAUFENDE BEGLEITER"), this.cx1, y, -6511697, 0.75F, false);
      y += 11;
      y = this.note(
         ctx,
         Lang.t(
            "Walks around you on the ground and swims next to you in water. Or it sits on your shoulder all the time.",
            "Läuft auf dem Boden um dich herum und schwimmt im Wasser neben dir. Oder er sitzt immer auf deiner Schulter."
         ),
         y,
         -10525067
      );
      y = this.choiceRow(
         ctx,
         y,
         List.of(Lang.t("Walks around you", "Läuft um dich herum"), Lang.t("Sits on your shoulder", "Sitzt auf deiner Schulter")),
         c.petShoulder ? 1 : 0,
         mx,
         my,
         i -> {
            cfg().petShoulder = i == 1;
            this.changed();
         }
      );
      y = this.toggle(
         ctx,
         y,
         Lang.t("Also in first person (look down and it walks next to you)", "Auch in der Ich-Ansicht (schau nach unten, er läuft neben dir)"),
         c.petFirstPerson,
         mx,
         my,
         v -> {
            cfg().petFirstPerson = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Shakes off the water after swimming", "Schüttelt sich nach dem Schwimmen ab"), c.petShake, mx, my, v -> {
         cfg().petShake = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Runs ahead of you when you sprint", "Rennt vor dir her, wenn du sprintest"), c.petRunAhead, mx, my, v -> {
         cfg().petRunAhead = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Sniffs at items that land near you", "Schnüffelt an Items, die neben dir landen"), c.petSniff, mx, my, v -> {
         cfg().petSniff = v;
         this.changed();
      });
      Cosmetics.Def walker = Cosmetics.byId(Cosmetics.selectedId(Cosmetics.Slot.PET));
      if (walker != null && walker.anchor() == Cosmetics.Anchor.GROUND && walker.dyeable()) {
         Theme.smallText(ctx, this.font, Lang.t("Fur color", "Fellfarbe") + " (" + walker.label() + "):", this.cx1, y, -10525067, 0.75F, false);
         y += 11;
         List<Cosmetics.Dye> fur = Cosmetics.FUR;
         List<String> furLabels = new ArrayList<>();
         furLabels.add(Lang.t("Original", "Original"));

         for (Cosmetics.Dye d : fur) {
            furLabels.add(d.label());
         }

         Integer cur = Cosmetics.color(walker);
         int sel = cur == null ? 0 : -1;

         for (int i = 0; i < fur.size(); i++) {
            if (cur != null && (cur & 16777215) == (fur.get(i).color() & 16777215)) {
               sel = i + 1;
            }
         }

         y = this.choiceRow(ctx, y, furLabels, sel, mx, my, ix -> Cosmetics.setColor(walker, ix == 0 ? null : fur.get(ix - 1).color()));
      } else {
         y = this.note(
            ctx,
            Lang.t(
               "Fur color: choose a walking companion in the cosmetics window first.",
               "Fellfarbe: wähle zuerst im Cosmetics-Fenster einen laufenden Begleiter."
            ),
            y,
            -10525067
         );
      }

      y += 4;
      List<String> ids = new ArrayList<>();
      if (c.cosmeticsOn) {
         for (Cosmetics.Slot s : Cosmetics.Slot.values()) {
            String id = Cosmetics.shownId(s);
            if (!id.isEmpty() && !Cosmetics.hidden(s)) {
               ids.add(id);
            }

            if (s == Cosmetics.Slot.PET && Cosmetics.selectedSecond() != null) {
               ids.add("~" + Cosmetics.selectedPet2Id());
            }
         }
      }

      float yaw = 160.0F + (float)Math.sin(Util.getMillis() / 1500.0) * 40.0F;
      return this.preview(y, 120, top -> {
         StylePreviews.cosmeticPreview(ctx, this.cx1, top, this.cx2 - this.cx1, 120, String.join(",", ids), yaw);
         return top + 120;
      });
   }

   private int renderSmoothHotbar(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("SMOOTH HOTBAR", "WEICHE HOTBAR"), y, mx, my, "smoothHotbar", "smoothHotbarSpeed");
      y = this.note(
         ctx, Lang.t("The selection glides to the new slot instead of jumping.", "Die Auswahl gleitet zum neuen Platz statt zu springen."), y, -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Smooth hotbar", "Weiche Hotbar"), c.smoothHotbar, mx, my, v -> {
         cfg().smoothHotbar = v;
         this.changed();
      });
      this.slider(ctx, this.cx1, y, w, Lang.t("Speed", "Tempo"), c.smoothHotbarSpeed, mx, my, v -> {
         cfg().smoothHotbarSpeed = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      if (this.visible(y, y + 26)) {
         int bx = this.cx1 + (w - 180) / 2;

         for (int i = 0; i < 9; i++) {
            Theme.round(ctx, bx + i * 20, y + 3, bx + i * 20 + 18, y + 21, -1879048192);
         }

         float t = (float)(Util.getMillis() % 3000L) / 3000.0F;
         int target = (int)(t * 9.0F) % 9;
         float sx = c.smoothHotbar ? bx + com.astra.HotbarGlide.PREVIEW.step(target, Util.getMillis(), c.smoothHotbarSpeed) * 20.0F : bx + target * 20;
         Theme.outline(ctx, Math.round(sx) - 1, y + 2, Math.round(sx) + 19, y + 22, -1);
      }

      return y + 30;
   }

   private int renderNoDeath(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("NO DEATH ANIMATION", "KEINE TODES-ANIMATION"), y, mx, my, "noDeathAnim", "deathRedSeconds", "noDeathAnimMobs");
      y = this.note(
         ctx,
         Lang.t(
            "Dead players don't fall over: you see their skin in red for as long as you set, then they are gone. (Servers usually remove dead players after about 1 second.)",
            "Tote Spieler fallen nicht um: du siehst ihren Skin so lange rot, wie du einstellst, dann sind sie weg. (Server entfernen tote Spieler meist nach etwa 1 Sekunde.)"
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("No death animation", "Keine Todes-Animation"), c.noDeathAnim, mx, my, v -> {
         cfg().noDeathAnim = v;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Red for: ", "Rot für: ") + String.format(Locale.ROOT, "%.1f s", c.deathRedSeconds),
         c.deathRedSeconds / 3.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().deathRedSeconds = Math.round(v * 30.0F) / 10.0F;
            this.changed();
         },
         false
      );
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Also for mobs", "Auch bei Mobs"), c.noDeathAnimMobs, mx, my, v -> {
         cfg().noDeathAnimMobs = v;
         this.changed();
      });
      y += 4;
      return this.preview(y, 80, py -> SettingsPreviews.death(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderDeathGhost(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, Lang.t("DEATH EFFECT", "TODES-EFFEKT"), y, mx, my, "deathGhostOn");
      y = this.note(
         ctx,
         Lang.t(
            "When a player dies, they turn into a glowing white ghost that floats up and fades away. Only you see it.",
            "Stirbt ein Spieler, wird er zu einer weiß leuchtenden Gestalt, die hochschwebt und verblasst. Nur du siehst das."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Death effect", "Todes-Effekt"), cfg().deathGhostOn, mx, my, v -> {
         cfg().deathGhostOn = v;
         this.changed();
      });
      return y + 4;
   }

   private int renderColorGrade(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("COLORS", "FARBEN"), y, mx, my, "colorGradeOn", "colorHue", "colorSaturation", "colorBrightness", "colorContrast");
      y = this.note(
         ctx,
         Lang.t(
            "Hue, saturation, brightness and contrast of the game picture (HUD and menus stay normal).",
            "Farbton, Sättigung, Helligkeit und Kontrast vom Spielbild (HUD und Menüs bleiben normal)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Change colors", "Farben ändern"), c.colorGradeOn, mx, my, v -> {
         cfg().colorGradeOn = v;
         this.changed();
      });
      this.slider(ctx, this.cx1, y, w, Lang.t("Hue: ", "Farbton: ") + Math.round(c.colorHue) + "°", (c.colorHue + 180.0F) / 360.0F, 1.0F, mx, my, v -> {
         cfg().colorHue = Math.round(v * 360.0F - 180.0F);
         cfg().colorGradeOn = true;
         this.changed();
      }, false);
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Saturation: ", "Sättigung: ") + Math.round(c.colorSaturation * 100.0F) + "%",
         c.colorSaturation / 2.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().colorSaturation = Math.round(v * 40.0F) / 20.0F;
            cfg().colorGradeOn = true;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Brightness: ", "Helligkeit: ") + Math.round(c.colorBrightness * 100.0F) + "%",
         c.colorBrightness / 2.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().colorBrightness = Math.round(v * 40.0F) / 20.0F;
            cfg().colorGradeOn = true;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Contrast: ", "Kontrast: ") + Math.round(c.colorContrast * 100.0F) + "%", c.colorContrast / 2.0F, 1.0F, mx, my, v -> {
            cfg().colorContrast = Math.round(v * 40.0F) / 20.0F;
            cfg().colorGradeOn = true;
            this.changed();
         }, false
      );
      y += 22;
      y = this.preview(y, 64, py -> SettingsPreviews.colors(ctx, this.cx1, py, this.cx2, cfg().colorGradeOn, rgb -> grade(rgb, cfg())));
      y -= 4;
      int boxH = 10;
      if (this.visible(y, y + boxH)) {
         int parts = 36;

         for (int k = 0; k < parts; k++) {
            int x1 = this.cx1 + k * w / parts;
            int x2 = this.cx1 + (k + 1) * w / parts;
            int a = Color.HSBtoRGB((float)k / parts, 0.75F, 0.85F);
            int b = Color.HSBtoRGB((float)(k + 1) / parts, 0.75F, 0.85F);
            Theme.hGradient(ctx, x1, y, x2, y + boxH, c.colorGradeOn ? grade(a, c) : a | 0xFF000000, c.colorGradeOn ? grade(b, c) : b | 0xFF000000);
         }
      }

      return y + boxH + 6;
   }

   private static int grade(int rgb, ModConfig c) {
      float[] hsb = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
      int shifted = Color.HSBtoRGB(hsb[0] + c.colorHue / 360.0F, hsb[1], hsb[2]);
      float r = (shifted >> 16 & 0xFF) / 255.0F;
      float g = (shifted >> 8 & 0xFF) / 255.0F;
      float b = (shifted & 0xFF) / 255.0F;
      float l = 0.2126F * r + 0.7152F * g + 0.0722F * b;
      float[] out = new float[]{r, g, b};

      for (int i = 0; i < 3; i++) {
         float v = l + (out[i] - l) * c.colorSaturation;
         v *= c.colorBrightness;
         v = (v - 0.5F) * c.colorContrast + 0.5F;
         out[i] = Math.max(0.0F, Math.min(1.0F, v));
      }

      return 0xFF000000 | Math.round(out[0] * 255.0F) << 16 | Math.round(out[1] * 255.0F) << 8 | Math.round(out[2] * 255.0F);
   }

   private int renderHideArmor(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("HIDE ARMOR", "RÜSTUNG AUSBLENDEN"), y, mx, my, "hideOwnArmor");
      y = this.note(
         ctx,
         Lang.t(
            "You don't see your own armor (F5, inventory). Other players still see it.",
            "Du siehst deine eigene Rüstung nicht (F5, Inventar). Andere Spieler sehen sie weiter."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Hide my armor", "Meine Rüstung ausblenden"), c.hideOwnArmor, mx, my, v -> {
         cfg().hideOwnArmor = v;
         this.changed();
      });
      y += 4;
      return this.preview(y, 80, py -> SettingsPreviews.armor(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderShieldStatus(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(
         ctx,
         Lang.t("SHIELD STATUS", "SCHILD-STATUS"),
         y,
         mx,
         my,
         "shieldTint",
         "shieldTintOthers",
         "shieldReadyColor",
         "shieldBlockedColor",
         "shieldOthersSeconds"
      );
      y = this.note(
         ctx,
         Lang.t(
            "The shield itself changes color: ready to block = green, disabled (e.g. after an axe hit) = red. Also the shields of other players and bots (they count as disabled for the time below after the shield-break sound).",
            "Das Schild selbst ändert die Farbe: kann blocken = grün, gesperrt (z. B. nach einem Axt-Treffer) = rot. Auch die Schilde anderer Spieler und Bots (gelten nach dem Schild-Bruch-Sound für die Zeit unten als gesperrt)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Shield status", "Schild-Status"), c.shieldTint, mx, my, v -> {
         cfg().shieldTint = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also shields of other players & bots", "Auch Schilde anderer Spieler & Bots"), c.shieldTintOthers, mx, my, v -> {
         cfg().shieldTintOthers = v;
         this.changed();
      });
      int w = this.cx2 - this.cx1;
      Theme.smallText(ctx, this.font, Lang.t("Color: can block", "Farbe: kann blocken"), this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.shieldReadyColor, false, false, mx, my, (col, rb) -> {
         cfg().shieldReadyColor = col | 0xFF000000;
         cfg().shieldTint = true;
         this.changed();
      });
      Theme.smallText(ctx, this.font, Lang.t("Color: disabled", "Farbe: gesperrt"), this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.shieldBlockedColor, false, false, mx, my, (col, rb) -> {
         cfg().shieldBlockedColor = col | 0xFF000000;
         cfg().shieldTint = true;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Others disabled for: ", "Andere gesperrt für: ") + String.format(Locale.ROOT, "%.1f s", c.shieldOthersSeconds),
         (c.shieldOthersSeconds - 1.0F) / 9.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().shieldOthersSeconds = Math.round((1.0F + v * 9.0F) * 2.0F) / 2.0F;
            this.changed();
         },
         false
      );
      y += 22;
      return this.preview(y, 46, py -> SettingsPreviews.shields(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderItems3d(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, "3D ITEMS", y, mx, my, "items3d");
      y = this.toggle(ctx, y, Lang.t("Items on the ground always look at you", "Items am Boden schauen immer zu dir"), c.items3d, mx, my, v -> {
         cfg().items3d = v;
         this.changed();
      });
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "They stand upright and turn towards you wherever you are, instead of spinning.",
            "Sie stehen aufrecht und drehen sich zu dir, egal wo du bist, statt sich im Kreis zu drehen."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      return y + 16;
   }

   private int renderItemShadow(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("ITEM SHADOWS", "ITEM-SCHATTEN"), y, mx, my, "groundItemShadow");
      y = this.toggle(ctx, y, Lang.t("Shadow under items on the ground", "Schatten unter Items am Boden"), c.groundItemShadow, mx, my, v -> {
         cfg().groundItemShadow = v;
         this.changed();
      });
      y += 4;
      return this.preview(y, 78, py -> SettingsPreviews.groundItems(ctx, this.cx1, py, this.cx2, cfg()));
   }

   private int renderGlowOres(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("GLOWING ORES", "LEUCHTENDE ERZE"), y, mx, my, "glowOres", "glowOreLevel", "glowOreOff");
      y = this.note(
         ctx,
         Lang.t(
            "The ore spots glow in the dark, the stone around them stays normal. Works with every ore style and texture pack. No seeing through walls - only the ores you see anyway get brighter. Only for you.",
            "Die Erz-Punkte leuchten im Dunkeln, der Stein drumherum bleibt normal. Klappt mit jedem Erz-Style und Texturepack. Kein Durch-Wände-Sehen - nur die Erze, die du sowieso siehst, werden heller. Nur bei dir."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Glowing ores", "Leuchtende Erze"), c.glowOres, mx, my, v -> {
         cfg().glowOres = v;
         this.changed();
         cfg().save();
         GlowOres.sync(this.minecraft);
      });
      if (this.visible(y, y + 9)) {
         Theme.smallText(ctx, this.font, Lang.t("Brightness", "Helligkeit"), this.cx1, y, -6511697, 0.75F, false);
      }

      y += 11;
      List<String> levels = new ArrayList<>();

      for (int i = 0; i < 4; i++) {
         levels.add(Lang.t(GlowOres.LEVEL_NAMES_EN[i], GlowOres.LEVEL_NAMES_DE[i]));
      }

      y = this.choiceRow(ctx, y, levels, c.glowOreLevel - 1, mx, my, ix -> {
         cfg().glowOreLevel = ix + 1;
         this.changed();
      });
      if (this.visible(y, y + 9)) {
         Theme.smallText(ctx, this.font, Lang.t("Which ores glow", "Welche Erze leuchten"), this.cx1, y, -6511697, 0.75F, false);
      }

      y += 11;
      y = this.toggleChips(ctx, y, mx, my, GlowOres.KINDS.stream().map(k -> new String[]{k.key(), Lang.t(k.en(), k.de())}).toList(), c.glowOreOff);
      if (GlowOres.pending(this.minecraft)) {
         if (this.visible(y, y + 9)) {
            Theme.smallText(
               ctx,
               this.font,
               Lang.t(
                  "● The textures reload when you leave the settings (takes a few seconds).",
                  "● Die Texturen laden neu, wenn du die Einstellungen verlässt (dauert ein paar Sekunden)."
               ),
               this.cx1,
               y,
               Theme.ACCENT_SOFT,
               0.75F,
               false
            );
         }

         y += 11;
      }

      return y + 4;
   }

   private int renderAntiLeak(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, "ANTI-LEAK", y, mx, my, "antiLeak");
      y = this.note(
         ctx,
         Lang.t(
            "Ores, bedrock, tuff, diorite, granite and andesite look like stone or deepslate - nobody sees ores or caves in your videos. Only the look changes, only for you.",
            "Erze, Bedrock, Tuff, Diorit, Granit und Andesit sehen aus wie Stein oder Deepslate - in deinen Videos sieht niemand Erze oder Höhlen-Hinweise. Nur das Aussehen ändert sich, nur bei dir."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, "Anti-Leak", c.antiLeak, mx, my, v -> {
         cfg().antiLeak = v;
         this.changed();
         cfg().save();
         AntiLeak.sync(this.minecraft);
      });
      return y + 4;
   }

   private int renderBlockOverlay(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("BLOCK OVERLAY", "BLOCK-OVERLAY"),
         y,
         mx,
         my,
         "blockOverlayOn",
         "blockOverlayColor",
         "blockOverlayRainbow",
         "blockOverlayThickness",
         "blockOverlayFill"
      );
      y = this.note(
         ctx,
         Lang.t(
            "The frame around the block you look at - in your color, thicker, with a see-through fill.",
            "Der Rahmen um den Block, den du anschaust - in deiner Farbe, dicker, mit durchsichtiger Füllung."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Own block overlay", "Eigenes Block-Overlay"), c.blockOverlayOn, mx, my, v -> {
         cfg().blockOverlayOn = v;
         this.changed();
      });
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.blockOverlayColor, c.blockOverlayRainbow, mx, my, (colx, rb) -> {
         cfg().blockOverlayColor = colx | 0xFF000000;
         cfg().blockOverlayRainbow = rb;
         cfg().blockOverlayOn = true;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Thickness: ", "Dicke: ") + String.format(Locale.ROOT, "%.1f", c.blockOverlayThickness),
         (c.blockOverlayThickness - 0.5F) / 3.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().blockOverlayThickness = Math.round((0.5F + v * 3.5F) * 2.0F) / 2.0F;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Fill", "Füllung"), c.blockOverlayFill, mx, my, v -> {
         cfg().blockOverlayFill = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      int boxH = 64;
      if (this.visible(y, y + boxH)) {
         previewScene(ctx, this.cx1, y, this.cx2, y + boxH);
         int bs = 40;
         int bx = (this.cx1 + this.cx2) / 2 - bs / 2;
         int by = y + (boxH - bs) / 2;
         PreviewTextures.Lookup stone = PreviewTextures.get(null, "assets/minecraft/textures/block/stone.png");
         if (stone.ready()) {
            PreviewTextures.Tex t = stone.tex();
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(bx, by);
            m.scale((float)bs / t.width(), (float)bs / t.width());
            ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, 0.0F, 0.0F, t.width(), t.width(), t.width(), t.width(), t.width(), t.height());
            m.popMatrix();
         } else {
            ctx.fill(bx, by, bx + bs, by + bs, -8553091);
         }

         if (c.blockOverlayOn) {
            int col = BlockOverlay.color();
            ctx.fill(bx, by, bx + bs, by + bs, Math.round(c.blockOverlayFill * 255.0F) << 24 | col & 16777215);
            squareFrame(ctx, bx, by, bx + bs, by + bs, Math.max(1, Math.round(c.blockOverlayThickness * 1.5F)), col);
         } else {
            squareFrame(ctx, bx, by, bx + bs, by + bs, 1, -1073741824);
         }

         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
      }

      y += boxH + 6;
      return y + 2;
   }

   private int renderHudMenu(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, Lang.t("WHAT YOU SEE", "WAS DU SIEHST"), y, mx, my, "hiddenHud", "hiddenMenu", "chatStack");
      y = this.toggle(
         ctx,
         y,
         Lang.t("Chat: merge the same message in a row into one with ×2, ×3 …", "Chat: gleiche Nachrichten hintereinander zu einer mit ×2, ×3 … zusammenfassen"),
         cfg().chatStack,
         mx,
         my,
         v -> {
            cfg().chatStack = v;
            this.changed();
         }
      );
      y = this.note(ctx, Lang.t("Click to show / hide. Green = visible.", "Anklicken = an / aus. Grün = sichtbar."), y, -10525067);
      Theme.label(ctx, this.font, Lang.t("IN THE GAME (HUD)", "IM SPIEL (HUD)"), this.cx1, y + 2, -6511697);
      y += 14;
      y = this.toggleChips(ctx, y, mx, my, HudToggles.PARTS.stream().map(p -> new String[]{p.key(), p.label()}).toList(), cfg().hiddenHud);
      y += 6;
      Theme.label(ctx, this.font, Lang.t("IN THE STYLES MENU", "IM STYLES-MENÜ"), this.cx1, y + 2, -6511697);
      y += 14;
      List<String[]> menu = List.of(
         new String[]{"search", Lang.t("Search bar", "Suchleiste")},
         new String[]{"favorites", Lang.t("Favorites button", "Favoriten-Knopf")},
         new String[]{"cosmetics", Lang.t("Cosmetics button", "Cosmetics-Knopf")},
         new String[]{"stars", Lang.t("Stars on cards", "Sterne auf Karten")},
         new String[]{"fps", Lang.t("FPS badges", "FPS-Abzeichen")},
         new String[]{"count", Lang.t("Number of styles", "Anzahl Styles")},
         new String[]{"hints", Lang.t("Hints at the bottom", "Hinweise unten")},
         new String[]{"archive", Lang.t("Archive boxes", "Archiv-Kisten")},
         new String[]{"compare", Lang.t("Compare buttons (⇄)", "Vergleichen-Knöpfe (⇄)")},
         new String[]{"recent", Lang.t("Recently used row", "Reihe \"Zuletzt benutzt\"")},
         new String[]{"options", Lang.t("Settings box in categories (size etc.)", "Einstellungs-Kasten in den Kategorien (Größe usw.)")}
      );
      y = this.toggleChips(ctx, y, mx, my, menu, cfg().hiddenMenu);
      y += 6;
      y = this.section(ctx, Lang.t("LOADING SCREEN", "LADEBILDSCHIRM"), y, mx, my, "quietReload", "reloadIndicator");
      y = this.note(
         ctx,
         Lang.t(
            "When styles change, Minecraft reloads its textures. Small: your game stays visible with a small loading bar at the top right and it is done sooner (no extra waiting). Off: no loading display at all, your game simply stays visible. When Minecraft starts, the normal screen stays.",
            "Beim Style-Wechsel lädt Minecraft seine Texturen neu. Klein: dein Spiel bleibt sichtbar, oben rechts nur eine kleine Ladeanzeige, und es ist schneller fertig (ohne Extra-Wartezeit). Aus: gar keine Ladeanzeige, dein Spiel bleibt einfach sichtbar. Beim Start von Minecraft bleibt der normale Bildschirm."
         ),
         y,
         -10525067
      );
      boolean quiet = cfg().quietReload;
      boolean small = quiet && cfg().reloadIndicator;
      boolean off = quiet && !cfg().reloadIndicator;
      ctx.drawString(this.font, Lang.t("Show", "Anzeige"), this.cx1, y + 4, -6511697, false);
      int lx = this.segment(ctx, this.cx1 + 58, y, Lang.t("Small", "Klein"), small, mx, my, () -> {
         cfg().quietReload = true;
         cfg().reloadIndicator = true;
         this.changed();
      });
      lx = this.segment(ctx, lx, y, Lang.t("Off", "Aus"), off, mx, my, () -> {
         cfg().quietReload = true;
         cfg().reloadIndicator = false;
         this.changed();
      });
      this.segment(ctx, lx, y, Lang.t("Minecraft (big)", "Minecraft (groß)"), !quiet, mx, my, () -> {
         cfg().quietReload = false;
         cfg().reloadIndicator = true;
         this.changed();
      });
      y += 22;
      int boxH = 56;
      if (this.visible(y, y + boxH)) {
         float progress = (float)(Util.getMillis() % 2500L) / 2500.0F;
         if (quiet) {
            previewScene(ctx, this.cx1, y, this.cx2, y + boxH);
            if (small) {
               QuietReload.drawAt(ctx, this.cx2 - 4, y + 4, progress);
            }
         } else {
            this.bigLoadingPreview(ctx, this.cx1, y, this.cx2, y + boxH, progress);
         }

         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
      }

      y += boxH + 6;
      y = this.section(
         ctx,
         Lang.t("OWN LOADING SCREEN", "EIGENER LADEBILDSCHIRM"),
         y,
         mx,
         my,
         "loadingCustom",
         "loadingColor",
         "loadingImage",
         "loadingLogo",
         "loadingDarken"
      );
      y = this.note(
         ctx,
         Lang.t(
            "Your color or image instead of Mojang's red screen - when Minecraft starts and when it reloads with \"Minecraft (big)\".",
            "Deine Farbe oder dein Bild statt Mojangs rotem Bildschirm - beim Start von Minecraft und beim Neuladen mit \"Minecraft (groß)\"."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Own loading screen", "Eigener Ladebildschirm"), cfg().loadingCustom, mx, my, v -> {
         cfg().loadingCustom = v;
         LoadingScreen.preload();
         this.changed();
      });
      if (cfg().loadingCustom) {
         Theme.smallText(ctx, this.font, Lang.t("Color", "Farbe"), this.cx1, y, -10525067, 0.75F, false);
         y += 10;
         y = this.colorPicker(ctx, y, this.cx2 - this.cx1, BASIC_COLORS, 0xFF000000 | cfg().loadingColor, false, false, mx, my, (col, rb) -> {
            cfg().loadingColor = col & 16777215;
            this.changed();
         });
         Theme.smallText(
            ctx, this.font, Lang.t("Image (your background images)", "Bild (deine Hintergrundbilder)"), this.cx1, y, -10525067, 0.75F, false
         );
         y += 10;
         List<String[]> images = new ArrayList<>();
         images.add(new String[]{"", Lang.t("No image", "Kein Bild")});

         for (Backgrounds.Builtin b : Backgrounds.BUILTIN) {
            images.add(new String[]{b.key(), Lang.t(b.label(), b.labelDe())});
         }

         for (String name : Backgrounds.list()) {
            images.add(new String[]{name, name.replaceFirst("\\.[^.]*$", "")});
         }

         y = this.pickChips(ctx, y, mx, my, images, cfg().loadingImage, name -> {
            cfg().loadingImage = name;
            LoadingScreen.preload();
            this.changed();
         });
         String add = Lang.t("+ Own image", "+ Eigenes Bild");
         this.button(
            ctx,
            this.cx1,
            y,
            this.font.width(add) + 20,
            16,
            add,
            false,
            mx,
            my,
            () -> FileDialogs.chooseImages(Lang.t("Choose image", "Bild wählen"), Lang.t("Images (PNG, JPG)", "Bilder (PNG, JPG)"), paths -> {
               List<String> names = Backgrounds.importFiles(paths);
               if (!names.isEmpty()) {
                  cfg().loadingImage = names.get(names.size() - 1);
                  LoadingScreen.preload();
                  this.changed();
               }
            })
         );
         y += 22;
         if (!cfg().loadingImage.isEmpty()) {
            this.slider(
               ctx,
               this.cx1,
               y,
               this.cx2 - this.cx1,
               Lang.t("Darken image: ", "Bild abdunkeln: ") + Math.round(cfg().loadingDarken * 100.0F) + "%",
               cfg().loadingDarken,
               1.0F,
               mx,
               my,
               v -> {
                  cfg().loadingDarken = Math.round(v * 20.0F) / 20.0F;
                  this.changed();
               },
               false
            );
            y += 22;
         }

         y = this.toggle(ctx, y, Lang.t("Show the Mojang logo", "Mojang-Logo zeigen"), cfg().loadingLogo, mx, my, v -> {
            cfg().loadingLogo = v;
            this.changed();
         });
         int bh = 70;
         if (this.visible(y, y + bh)) {
            this.bigLoadingPreview(ctx, this.cx1, y, this.cx2, y + bh, (float)(Util.getMillis() % 2500L) / 2500.0F);
            Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
         }

         y += bh + 6;
      }

      return y + 4;
   }

   private void bigLoadingPreview(GuiGraphics ctx, int x1, int y1, int x2, int y2, float progress) {
      boolean own = cfg().loadingCustom;
      ctx.fill(x1, y1, x2, y2, own ? 0xFF000000 | cfg().loadingColor : -1101251);
      ctx.enableScissor(x1, y1, x2, y2);
      if (own) {
         LoadingScreen.drawImage(ctx, x1, y1, x2, y2, 1.0F);
      }

      ctx.disableScissor();
      int bw = Math.min(140, (x2 - x1) / 2);
      int bx = (x1 + x2 - bw) / 2;
      int by = y2 - 16;
      if (own) {
         LoadingScreen.drawBar(ctx, bx, by, bx + bw, by + 6, 1.0F, progress);
      } else {
         Theme.outline(ctx, bx, by, bx + bw, by + 6, -1);
         ctx.fill(bx + 2, by + 2, bx + 2 + Math.round((bw - 4) * progress), by + 4, -1);
      }

      if (!own || cfg().loadingLogo) {
         String logo = "MOJANG STUDIOS";
         ctx.drawString(this.font, logo, (x1 + x2 - this.font.width(logo)) / 2, (y1 + y2) / 2 - 10, -1, false);
      }
   }

   private int toggleChips(GuiGraphics ctx, int y, int mx, int my, List<String[]> items, List<String> hidden) {
      int sx = this.cx1;

      for (String[] it : items) {
         boolean on = !hidden.contains(it[0]);
         String label = (on ? "✔ " : "✖ ") + it[1];
         int bw = this.font.width(label) + 12;
         if (sx + bw > this.cx2) {
            sx = this.cx1;
            y += 20;
         }

         boolean hover = inside(mx, my, sx, y, sx + bw, y + 16) && this.visible(y, y + 16);
         Theme.round(ctx, sx, y, sx + bw, y + 16, on ? Theme.withAlpha(-13722021, hover ? 0.9F : 0.7F) : (hover ? Theme.CARD_HOVER : Theme.CARD));
         ctx.drawString(this.font, label, sx + 6, y + 4, on ? -1 : -10525067, false);
         if (this.visible(y, y + 16)) {
            this.hot(sx, y, sx + bw, y + 16, () -> {
               if (hidden.contains(it[0])) {
                  hidden.remove(it[0]);
               } else {
                  hidden.add(it[0]);
               }

               this.changed();
            });
         }

         sx += bw + 4;
      }

      return y + 22;
   }

   private int pickChips(GuiGraphics ctx, int y, int mx, int my, List<String[]> items, String chosen, Consumer<String> pick) {
      int sx = this.cx1;

      for (String[] it : items) {
         boolean on = it[0].equals(chosen);
         String label = Theme.ellipsize(this.font, it[1], this.cx2 - this.cx1 - 12);
         int bw = this.font.width(label) + 12;
         if (sx + bw > this.cx2) {
            sx = this.cx1;
            y += 20;
         }

         boolean hover = inside(mx, my, sx, y, sx + bw, y + 16) && this.visible(y, y + 16);
         Theme.round(ctx, sx, y, sx + bw, y + 16, on ? Theme.withAlpha(Theme.ACCENT_A, hover ? 0.95F : 0.8F) : (hover ? Theme.CARD_HOVER : Theme.CARD));
         ctx.drawString(this.font, label, sx + 6, y + 4, on ? -1 : -6511697, false);
         if (this.visible(y, y + 16)) {
            this.hot(sx, y, sx + bw, y + 16, () -> pick.accept(it[0]));
         }

         sx += bw + 4;
      }

      return y + 22;
   }

   private static String skyName(String pack) {
      if (pack != null && !pack.isEmpty()) {
         for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.SKY)) {
            if (s.packName().equals(pack)) {
               return s.label();
            }
         }

         return pack;
      } else {
         return Lang.t("Minecraft sky", "Minecraft-Himmel");
      }
   }

   private int renderSkyOptions(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("DAY & NIGHT SKY", "TAG- & NACHT-HIMMEL"), y, mx, my, "skyDayNight", "skyNight");
      y = this.note(
         ctx,
         Lang.t(
            "By day you see your chosen sky, at night the night sky from below. It fades over smoothly at sunset and sunrise, without a loading screen. While it is night, a click on a sky in the styles menu picks the night sky.",
            "Tagsüber siehst du deinen gewählten Himmel, nachts den Nacht-Himmel von unten. Er blendet bei Sonnenuntergang und Sonnenaufgang weich über, ohne Ladebildschirm. Ist es gerade Nacht, wählt ein Klick auf einen Himmel im Styles-Menü den Nacht-Himmel."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Different sky at night", "Nachts anderer Himmel"), c.skyDayNight, mx, my, v -> {
         cfg().skyDayNight = v;
         this.changed();
      });
      Theme.smallText(ctx, this.font, Lang.t("By day: ", "Tagsüber: ") + skyName(SkyPacks.selected()), this.cx1, y, -6511697, 0.75F, false);
      y += 12;
      Theme.label(ctx, this.font, Lang.t("NIGHT SKY", "NACHT-HIMMEL"), this.cx1, y + 2, -6511697);
      y += 14;
      List<String[]> skies = new ArrayList<>();
      skies.add(new String[]{"", Lang.t("Minecraft sky", "Minecraft-Himmel")});

      for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.SKY)) {
         if (!s.imported() && StudioClient.isAvailable(s)) {
            skies.add(new String[]{s.packName(), s.label()});
         }
      }

      y = this.pickChips(ctx, y, mx, my, skies, c.skyNight, pack -> {
         SkyPacks.selectNight(pack);
         if (!cfg().skyDayNight) {
            cfg().skyDayNight = true;
         }

         this.changed();
      });
      y = this.section(ctx, Lang.t("CLOUDS", "WOLKEN"), y, mx, my, "skyHideClouds");
      y = this.note(
         ctx,
         Lang.t(
            "Minecraft's blocky clouds often look odd in front of a sky picture. Your cloud setting in Minecraft stays as it is.",
            "Minecrafts eckige Wolken sehen vor einem Himmelsbild oft komisch aus. Deine Wolken-Einstellung in Minecraft bleibt, wie sie ist."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Clouds off while an own sky is on", "Wolken aus, solange ein eigener Himmel an ist"), c.skyHideClouds, mx, my, v -> {
         cfg().skyHideClouds = v;
         this.changed();
      });
      y = this.section(ctx, Lang.t("SHARPNESS", "SCHÄRFE"), y, mx, my, "skyHd");
      y = this.note(
         ctx,
         Lang.t(
            "Very big skies (e.g. Elden Ring) first load at half size. With this on, the pictures you see right now load again in full sharpness (uses more graphics memory, may stutter once when a new picture comes).",
            "Sehr große Himmel (z. B. Elden Ring) laden erst in halber Größe. Ist das an, laden die Bilder, die du gerade siehst, nochmal in voller Schärfe (braucht mehr Grafikspeicher, kann kurz ruckeln, wenn ein neues Bild kommt)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Big skies sharp (HD)", "Große Himmel scharf (HD)"), c.skyHd, mx, my, v -> {
         cfg().skyHd = v;
         this.changed();
      });
      return y + 4;
   }

   private int renderShare(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("SHARE SETTINGS", "EINSTELLUNGEN TEILEN"), y);
      y = this.note(
         ctx,
         Lang.t(
            "All launchers on this PC with this switch on (NoRisk, Modrinth …) have the same styles and settings, in every version. Switch it on first in the launcher whose settings you want to keep, then in the other one: that one takes over everything (its old settings are saved first). Changes arrive the next time you start the other launcher. Styles you imported yourself only exist where you imported them.",
            "Alle Launcher auf diesem PC, in denen das an ist (NoRisk, Modrinth …), haben dieselben Styles und Einstellungen, in jeder Version. Schalte es zuerst in dem Launcher an, dessen Einstellungen du behalten willst, danach im anderen: Der übernimmt dann alles (seine alten Einstellungen werden vorher gesichert). Änderungen kommen beim nächsten Start des anderen Launchers an. Selbst importierte Styles gibt es nur dort, wo du sie importiert hast."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Share with other launchers", "Mit anderen Launchern teilen"), c.shareSettings, mx, my, this::setSharing);
      y = this.note(
         ctx,
         c.shareSettings
            ? Lang.t("On: saved in %APPDATA%\\astra-styles", "An: gespeichert in %APPDATA%\\astra-styles")
            : Lang.t("Off: this launcher has its own settings", "Aus: dieser Launcher hat eigene Einstellungen"),
         y,
         c.shareSettings ? -11870592 : -10525067
      );
      long now = Util.getMillis();
      if (now - this.shareBackupCheckedAt > 1000L) {
         this.shareBackupCheckedAt = now;
         this.shareBackupExists = Files.isRegularFile(ModConfig.beforeShareBackup());
      }

      if (this.shareBackupExists) {
         boolean armed = now < this.shareRestoreArmedUntil;
         String label = armed
            ? Lang.t("Sure? Click again", "Wirklich? Nochmal klicken")
            : Lang.t("Get back this launcher's old settings", "Alte Einstellungen von hier zurückholen");
         int bw = this.font.width(label) + 16;
         this.button(ctx, this.cx1, y, bw, 16, label, false, mx, my, () -> {
            if (Util.getMillis() >= this.shareRestoreArmedUntil) {
               this.shareRestoreArmedUntil = Util.getMillis() + 3000L;
            } else {
               this.shareRestoreArmedUntil = 0L;
               if (ModConfig.restoreBeforeShare()) {
                  StyleSwitcher.applySaved(this.minecraft);
                  this.afterConfigSwap();
                  this.showToast(Lang.t("Old settings are back, sharing is off", "Alte Einstellungen sind zurück, Teilen ist aus"));
               }
            }
         });
         y += 20;
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("The settings from before you switched sharing on here.", "Die Einstellungen von bevor du hier das Teilen angeschaltet hast."),
            this.cx1,
            y,
            -10525067,
            0.75F,
            false
         );
         y += 12;
      }

      return y + 4;
   }

   private void setSharing(boolean on) {
      if (on != cfg().shareSettings) {
         if (on) {
            if (ModConfig.enableSharing()) {
               StyleSwitcher.applySaved(this.minecraft);
               this.afterConfigSwap();
               this.showToast(Lang.t("Took over the settings of the other launcher", "Einstellungen vom anderen Launcher übernommen"));
            } else {
               this.showToast(Lang.t("Shared. Now switch it on in the other launcher too", "Geteilt. Schalte es jetzt auch im anderen Launcher an"));
            }
         } else {
            ModConfig.disableSharing();
            this.showToast(Lang.t("Sharing off: this launcher keeps the current settings", "Teilen aus: dieser Launcher behält die jetzigen Einstellungen"));
         }

         this.changed();
      }
   }

   private void afterConfigSwap() {
      this.changed();
      HitColor.refresh();
      BreakColor.refresh();
      this.hexField.setValue(String.format("#%06X", cfg().accentA & 16777215));
      this.clearAndInitKeepScroll();
   }

   private int renderAutoText(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "AUTOTEXT", y, mx, my, "autoTextOn", "autoTexts");
      y = this.note(
         ctx,
         Lang.t(
            "Press your key (or a combination like P + I) and your text is sent in the chat. Start with / for a command. Only works in the game, not while you type in the chat.",
            "Drück deine Taste (oder eine Kombi wie P + I) und dein Text wird in den Chat geschrieben. Mit / am Anfang als Befehl. Geht nur im Spiel, nicht während du im Chat schreibst."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, "Autotext", c.autoTextOn, mx, my, v -> {
         cfg().autoTextOn = v;
         this.changed();
      });
      List<ModConfig.AutoTextEntry> list = c.autoTexts;

      for (int i = 0; i < list.size(); i++) {
         ModConfig.AutoTextEntry e = list.get(i);
         int idx = i;
         boolean rec = this.autoTextRecording == i;
         String keys = rec
            ? (this.recordedKeys.isEmpty() ? Lang.t("Press keys …", "Tasten drücken …") : AutoText.keysName(this.recordedKeys) + " …")
            : AutoText.keysName(e.keys);
         this.button(ctx, this.cx1, y, 96, 18, keys, rec, mx, my, () -> {
            this.autoTextRecording = rec ? -1 : idx;
            this.recordedKeys.clear();
         });
         boolean editing = this.autoTextEditing == i;
         int tx1 = this.cx1 + 100;
         int tx2 = this.cx2 - 22;
         Theme.round(ctx, tx1, y, tx2, y + 18, Theme.FIELD);
         if (editing) {
            Theme.accentOutline(ctx, tx1, y, tx2, y + 18, 1.0F);
            this.autoTextField.setX(tx1 + 5);
            this.autoTextField.setY(y + 5);
            this.autoTextField.setWidth(Math.max(30, tx2 - tx1 - 10));
            this.autoTextField.visible = this.visible(y, y + 18);
         } else {
            String shown = e.text.isBlank() ? Lang.t("click and type your text", "anklicken und Text schreiben") : e.text;
            ctx.drawString(
               this.font, Theme.ellipsize(this.font, shown, tx2 - tx1 - 10), tx1 + 5, y + 5, e.text.isBlank() ? -10525067 : -920842, false
            );
            if (this.visible(y, y + 18)) {
               this.hot(tx1, y, tx2, y + 18, () -> {
                  this.autoTextEditing = idx;
                  this.autoTextField.setValue(e.text);
                  this.autoTextField.setFocused(true);
                  this.setFocused(this.autoTextField);
               });
            }
         }

         this.button(ctx, this.cx2 - 18, y, 18, 18, "×", false, mx, my, () -> {
            cfg().autoTexts.remove(idx);
            this.autoTextEditing = -1;
            this.autoTextRecording = -1;
            this.autoTextField.setFocused(false);
            this.changed();
         });
         y += 22;
      }

      if (list.size() < 12) {
         this.button(ctx, this.cx1, y, Math.min(w, 180), 16, Lang.t("+ New autotext", "+ Neuer Autotext"), false, mx, my, () -> {
            ModConfig.AutoTextEntry ex = new ModConfig.AutoTextEntry();
            cfg().autoTexts.add(ex);
            cfg().autoTextOn = true;
            this.autoTextRecording = cfg().autoTexts.size() - 1;
            this.recordedKeys.clear();
            this.changed();
         });
         y += 22;
      }

      return y + 4;
   }

   private boolean recordAutoTextKey(KeyEvent input) {
      if (this.autoTextRecording < 0) {
         return false;
      } else if (input.isEscape()) {
         this.autoTextRecording = -1;
         this.recordedKeys.clear();
         return true;
      } else {
         int k = input.key();
         if (!this.recordedKeys.contains(k) && this.recordedKeys.size() < 3) {
            this.recordedKeys.add(k);
         }

         return true;
      }
   }

   public boolean keyReleased(KeyEvent input) {
      if (this.autoTextRecording >= 0 && !this.recordedKeys.isEmpty()) {
         List<ModConfig.AutoTextEntry> list = cfg().autoTexts;
         if (this.autoTextRecording < list.size()) {
            list.get(this.autoTextRecording).keys = new ArrayList<>(this.recordedKeys);
            this.changed();
            if (list.get(this.autoTextRecording).text.isBlank()) {
               this.autoTextEditing = this.autoTextRecording;
               this.autoTextField.setValue("");
               this.autoTextField.setFocused(true);
               this.setFocused(this.autoTextField);
            }
         }

         this.autoTextRecording = -1;
         this.recordedKeys.clear();
         return true;
      } else {
         return super.keyReleased(input);
      }
   }

   private int choiceRow(GuiGraphics ctx, int y, List<String> labels, int selected, int mx, int my, IntConsumer pick) {
      int x = this.cx1;

      for (int i = 0; i < labels.size(); i++) {
         int bw = this.font.width(labels.get(i)) + 14;
         if (x > this.cx1 && x + bw > this.cx2) {
            x = this.cx1;
            y += 19;
         }

         int idx = i;
         x = this.segment(ctx, x, y, labels.get(i), i == selected, mx, my, () -> pick.accept(idx));
      }

      return y + 22;
   }

   private int renderKillEffect(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      List<KillEffects.Effect> all = KillEffects.ALL;
      y = this.section(
         ctx,
         Lang.t("KILL EFFECTS", "KILL-EFFEKTE"),
         y,
         mx,
         my,
         "killEffectOn",
         "killEffect",
         "killEffectMobs",
         "killEffectSound",
         "killEffectTint",
         "killEffectColor",
         "killEffectRainbow",
         "killEffectRandom",
         "killEffectRandomFavs",
         "killEffectFavs",
         "killEffectMobOwn",
         "killEffectMob",
         "killEffectStreak",
         "killEffectPreview",
         "killEffectSized",
         "killEffectSize"
      );
      y = this.note(
         ctx,
         Lang.t(
            "When you kill someone (your hit or your crystal shortly before), an effect with sound plays where they died. Only you see it.",
            "Wenn du jemanden killst (dein Schlag oder dein Crystal kurz davor), spielt dort ein Effekt mit Sound. Nur du siehst ihn."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Kill effects", "Kill-Effekte"), c.killEffectOn, mx, my, v -> {
         cfg().killEffectOn = v;
         this.changed();
      });
      int sel = 0;

      for (int i = 0; i < all.size(); i++) {
         if (all.get(i).id().equals(c.killEffect)) {
            sel = i;
         }
      }

      y = this.choiceRow(ctx, y, all.stream().map(KillEffects.Effect::label).toList(), sel, mx, my, ix -> {
         if (KillEffects.locked(all.get(ix).id())) {
            KillEffects.show(all.get(ix).id());
         } else {
            cfg().killEffect = all.get(ix).id();
            cfg().killEffectOn = true;
            this.changed();
            KillEffects.show(all.get(ix).id());
         }
      });
      if (KillEffects.locked("prem_krone")) {
         y = this.note(ctx, vipNote() + " " + Lang.t("Click one to look at it.", "Klick sie an, um sie anzuschauen."), y, -10525067);
      }

      y = this.toggle(ctx, y, Lang.t("Own color", "Eigene Farbe"), c.killEffectTint, mx, my, v -> {
         cfg().killEffectTint = v;
         this.changed();
      });
      if (c.killEffectTint) {
         y = this.note(
            ctx,
            Lang.t(
               "For the drawn effects, e.g. neon bolt, black hole, glass, light beam, storm cloud, phoenix (not gold rain, crown, big fireworks, gravestone, flowers, butterflies).",
               "Für die gezeichneten Effekte, z. B. Neon-Blitz, Schwarzes Loch, Glas, Lichtsäule, Gewitterwolke, Phönix (nicht Goldregen, Krone, Großes Feuerwerk, Grabstein, Blumen, Schmetterlinge)."
            ),
            y,
            -10525067
         );
         y = this.colorPicker(ctx, y, this.cx2 - this.cx1, BASIC_COLORS, c.killEffectColor, c.killEffectRainbow, mx, my, (col, rb) -> {
            cfg().killEffectRainbow = rb;
            if (!rb) {
               cfg().killEffectColor = col & 16777215;
            }

            this.changed();
         });
      }

      y = this.toggle(ctx, y, Lang.t("With sound", "Mit Sound"), c.killEffectSound, mx, my, v -> {
         cfg().killEffectSound = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also for mobs", "Auch bei Mobs"), c.killEffectMobs, mx, my, v -> {
         cfg().killEffectMobs = v;
         this.changed();
      });
      if (c.killEffectMobs) {
         y = this.toggle(ctx, y, Lang.t("Different effect for mobs", "Anderer Effekt bei Mobs"), c.killEffectMobOwn, mx, my, v -> {
            cfg().killEffectMobOwn = v;
            this.changed();
         });
         if (c.killEffectMobOwn) {
            int ms = 0;

            for (int ix = 0; ix < all.size(); ix++) {
               if (all.get(ix).id().equals(c.killEffectMob)) {
                  ms = ix;
               }
            }

            y = this.choiceRow(ctx, y, all.stream().map(KillEffects.Effect::label).toList(), ms, mx, my, ixx -> {
               if (!KillEffects.locked(all.get(ixx).id())) {
                  cfg().killEffectMob = all.get(ixx).id();
                  this.changed();
               }

               KillEffects.show(all.get(ixx).id());
            });
         }
      }

      y = this.toggle(ctx, y, Lang.t("Random effect on every kill", "Zufälliger Effekt bei jedem Kill"), c.killEffectRandom, mx, my, v -> {
         cfg().killEffectRandom = v;
         this.changed();
      });
      if (c.killEffectRandom) {
         y = this.toggle(ctx, y, Lang.t("Only from my favorites", "Nur aus meinen Lieblingen"), c.killEffectRandomFavs, mx, my, v -> {
            cfg().killEffectRandomFavs = v;
            this.changed();
         });
         if (c.killEffectRandomFavs) {
            y = this.note(
               ctx,
               Lang.t(
                  "Click the effects that may come (lit = favorite). None chosen = all.",
                  "Klick die Effekte an, die kommen dürfen (leuchtet = Liebling). Keiner gewählt = alle."
               ),
               y,
               -10525067
            );
            y = this.favRow(ctx, y, all, mx, my);
         }
      }

      y = this.toggle(ctx, y, Lang.t("Bigger effect on a killstreak", "Größerer Effekt bei Killstreak"), c.killEffectStreak, mx, my, v -> {
         cfg().killEffectStreak = v;
         this.changed();
      });
      if (c.killEffectStreak) {
         y = this.note(
            ctx,
            Lang.t(
               "3 kills in a row: light beam. 5: storm cloud. 10 and every 5 after: supernova (without Premium: black hole). When you die, it starts again.",
               "3 Kills hintereinander: Lichtsäule. 5: Gewitterwolke. 10 und danach alle 5: Supernova (ohne Premium: Schwarzes Loch). Stirbst du, geht es von vorn los."
            ),
            y,
            -10525067
         );
      }

      y = this.toggle(ctx, y, Lang.t("Preview on a figure", "Vorschau an einer Figur"), c.killEffectPreview, mx, my, v -> {
         cfg().killEffectPreview = v;
         this.changed();
      });
      if (c.killEffectPreview) {
         y = this.note(
            ctx,
            Lang.t(
               "Click an effect: the menu goes away for a moment, the effect plays on a small figure in front of you, then the menu comes back.",
               "Klick auf einen Effekt: Das Menü geht kurz weg, der Effekt spielt an einer kleinen Figur vor dir, dann kommt das Menü zurück."
            ),
            y,
            -10525067
         );
      }

      y = this.toggle(ctx, y, Lang.t("Change size", "Größe ändern"), c.killEffectSized, mx, my, v -> {
         cfg().killEffectSized = v;
         this.changed();
      });
      if (c.killEffectSized) {
         this.slider(
            ctx,
            this.cx1,
            y,
            this.cx2 - this.cx1,
            Lang.t("Size: ", "Größe: ") + Math.round(c.killEffectSize * 100.0F) + "%",
            (c.killEffectSize - 0.5F) / 1.5F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().killEffectSize = Math.round((0.5F + v * 1.5F) * 20.0F) / 20.0F;
               this.changed();
            },
            false
         );
         y += 22;
         y = this.note(
            ctx,
            Lang.t(
               "50 to 200 %. For the drawn effects (not the plain particle ones like lightning, totem, smoke).",
               "50 bis 200 %. Für die gezeichneten Effekte (nicht die reinen Partikel wie Blitz, Totem, Rauch)."
            ),
            y,
            -10525067
         );
      }

      if (this.minecraft != null && this.minecraft.level != null) {
         this.button(
            ctx,
            this.cx1,
            y,
            this.font.width(Lang.t("Test (in front of you)", "Testen (vor dir)")) + 16,
            16,
            Lang.t("Test (in front of you)", "Testen (vor dir)"),
            false,
            mx,
            my,
            () -> KillEffects.show(cfg().killEffect)
         );
         y += 22;
      }

      return this.renderTotemRings(ctx, y + 4, mx, my);
   }

   private int favRow(GuiGraphics ctx, int y, List<KillEffects.Effect> all, int mx, int my) {
      int x = this.cx1;

      for (KillEffects.Effect e : all) {
         if (!KillEffects.locked(e.id())) {
            int bw = this.font.width(e.label()) + 14;
            if (x > this.cx1 && x + bw > this.cx2) {
               x = this.cx1;
               y += 19;
            }

            x = this.segment(ctx, x, y, e.label(), cfg().killEffectFavs.contains(e.id()), mx, my, () -> {
               if (!cfg().killEffectFavs.remove(e.id())) {
                  cfg().killEffectFavs.add(e.id());
               }

               this.changed();
            });
         }
      }

      return y + 22;
   }

   private int renderKillSound(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      List<KillSounds.Choice> vanilla = KillSounds.MINECRAFT;
      List<KillSounds.Choice> packs = KillSounds.FROM_PACKS;
      y = this.section(ctx, Lang.t("KILL SOUNDS", "KILL-SOUNDS"), y, mx, my, "killSoundOn", "killSound", "killSoundVolume", "killSoundPitch", "killSoundMobs");
      y = this.note(
         ctx,
         Lang.t(
            "This sound plays when you kill someone (your hit or your crystal shortly before). Only you hear it. Click a sound to choose and hear it.",
            "Dieser Sound kommt, wenn du jemanden killst (dein Schlag oder dein Crystal kurz davor). Nur du hörst ihn. Klick auf einen Sound = wählen und anhören."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Kill sounds", "Kill-Sounds"), c.killSoundOn, mx, my, v -> {
         cfg().killSoundOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also for mobs", "Auch bei Mobs"), c.killSoundMobs, mx, my, v -> {
         cfg().killSoundMobs = v;
         this.changed();
      });
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Volume: ", "Lautstärke: ") + Math.round(c.killSoundVolume * 100.0F) + "%", c.killSoundVolume, 1.0F, mx, my, v -> {
            cfg().killSoundVolume = Math.round(v * 20.0F) / 20.0F;
            this.changed();
         }, false
      );
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Pitch: ", "Tonhöhe: ") + Math.round(c.killSoundPitch * 100.0F) + "%",
         (c.killSoundPitch - 0.5F) / 1.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().killSoundPitch = Math.round((0.5F + v * 1.5F) * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 22;
      String sel = KillSounds.selected().id();
      Theme.smallText(ctx, this.font, Lang.t("Minecraft sounds", "Minecraft-Sounds"), this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      int a = -1;

      for (int i = 0; i < vanilla.size(); i++) {
         if (vanilla.get(i).id().equals(sel)) {
            a = i;
         }
      }

      y = this.choiceRow(ctx, y, vanilla.stream().map(KillSounds.Choice::label).toList(), a, mx, my, ix -> this.pickKillSound(vanilla.get(ix)));
      if (!packs.isEmpty()) {
         Theme.smallText(ctx, this.font, Lang.t("Sounds from the packs", "Sounds aus den Packs"), this.cx1, y, -10525067, 0.75F, false);
         y += 10;
         int b = -1;

         for (int ix = 0; ix < packs.size(); ix++) {
            if (packs.get(ix).id().equals(sel)) {
               b = ix;
            }
         }

         y = this.choiceRow(ctx, y, packs.stream().map(KillSounds.Choice::label).toList(), b, mx, my, ixx -> this.pickKillSound(packs.get(ixx)));
      }

      List<KillSounds.Choice> own = KillSounds.own();
      Theme.smallText(
         ctx, this.font, Lang.t("Your own sounds (Sound-Maker)", "Deine eigenen Sounds (Sound-Maker)"), this.cx1, y, -10525067, 0.75F, false
      );
      y += 10;
      if (!own.isEmpty()) {
         int o = -1;

         for (int ixx = 0; ixx < own.size(); ixx++) {
            if (own.get(ixx).id().equals(sel)) {
               o = ixx;
            }
         }

         y = this.choiceRow(ctx, y, own.stream().map(KillSounds.Choice::label).toList(), o, mx, my, ixxx -> this.pickKillSound(own.get(ixxx)));
      }

      String make = Lang.t("+ Make your own sound", "+ Eigenen Sound machen");
      this.button(ctx, this.cx1, y, this.font.width(make) + 20, 16, make, false, mx, my, () -> this.openSoundMaker(null, List.of()));
      y += 22;
      return y + 4;
   }

   private int renderSoundMaker(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, "SOUND-MAKER", y);
      y = this.note(
         ctx,
         Lang.t(
            "Make your own sounds from your own files (OGG or WAV): cut them, make them louder or higher, then use them as kill sound or for hits, totem and more. Only you hear them.",
            "Mach eigene Sounds aus deinen Dateien (OGG oder WAV): zuschneiden, lauter oder höher machen, dann als Kill-Sound oder beim Schlagen, Totem und mehr benutzen. Nur du hörst sie."
         ),
         y,
         -10525067
      );
      String open = Lang.t("+ New sound", "+ Neuer Sound");
      this.button(ctx, this.cx1, y, this.font.width(open) + 20, 18, open, true, mx, my, () -> this.openSoundMaker(null, List.of()));
      y += 26;
      List<OwnSounds.Entry> own = OwnSounds.list();
      if (!own.isEmpty()) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("Your sounds (click = listen, pencil = edit)", "Deine Sounds (Klick = anhören, Stift = bearbeiten)"),
            this.cx1,
            y,
            -10525067,
            0.75F,
            false
         );
         y += 12;

         for (OwnSounds.Entry e : own) {
            boolean hover = inside(mx, my, this.cx1, y, this.cx2 - 24, y + 18) && this.visible(y, y + 18);
            Theme.round(ctx, this.cx1, y, this.cx2 - 24, y + 18, hover ? Theme.CARD_HOVER : Theme.withAlpha(-16777216, 0.22F));
            int tx = this.cx1 + 8;
            int ty = y + 5;
            int color = hover ? -1 : -6511697;

            for (int i = 0; i < 5; i++) {
               ctx.fill(tx + i, ty + i, tx + i + 1, ty + 9 - i, color);
            }

            ctx.drawString(
               this.font, Theme.ellipsize(this.font, e.name, this.cx2 - this.cx1 - 60), this.cx1 + 20, y + 5, hover ? -920842 : -6511697, false
            );
            SoundCatalog.SoundStyle style = OwnSounds.playStyle(e);
            Runnable play = () -> SoundStyles.playOnce(style, 1.0F, 1.0F);
            this.quietActions.add(play);
            this.hot(this.cx1, y, this.cx2 - 24, y + 18, play);
            this.button(ctx, this.cx2 - 20, y, 20, 18, "✎", false, mx, my, () -> this.openSoundMaker(e.id, List.of()));
            y += 21;
         }
      }

      return y + 4;
   }

   private void openSoundMaker(String id, List<Path> files) {
      if (this.minecraft != null) {
         this.minecraft.setScreen(new SoundMakerScreen(this, id, files));
      }
   }

   private void pickKillSound(KillSounds.Choice choice) {
      cfg().killSound = choice.id();
      cfg().killSoundOn = true;
      this.changed();
      KillSounds.play();
   }

   private int renderCritEffect(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      List<CritEffects.Style> styles = CritEffects.STYLES;
      y = this.section(
         ctx,
         Lang.t("CRIT EFFECTS", "CRIT-EFFEKTE"),
         y,
         mx,
         my,
         "critEffectOn",
         "critStyle",
         "critAmount",
         "critColor",
         "critRainbow",
         "critEveryHit",
         "critOnlyMine",
         "critSound",
         "critPopup"
      );
      y = this.note(
         ctx,
         Lang.t(
            "Your crits get your own particles (instead of the stars) and a short \"CRIT!\" pop-up. Only you see it.",
            "Deine Crits bekommen eigene Partikel (statt der Sternchen) und ein kurzes \"CRIT!\". Nur du siehst es."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Crit effects", "Crit-Effekte"), c.critEffectOn, mx, my, v -> {
         cfg().critEffectOn = v;
         this.changed();
      });
      int sel = 0;

      for (int i = 0; i < styles.size(); i++) {
         if (styles.get(i).id().equals(c.critStyle)) {
            sel = i;
         }
      }

      y = this.choiceRow(ctx, y, styles.stream().map(CritEffects.Style::label).toList(), sel, mx, my, ix -> {
         cfg().critStyle = styles.get(ix).id();
         cfg().critEffectOn = true;
         this.changed();
         CritEffects.test();
      });
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Amount: ", "Menge: ") + Math.round(c.critAmount * 100.0F) + "%", (c.critAmount - 0.25F) / 3.75F, 1.0F, mx, my, v -> {
            cfg().critAmount = Math.round((0.25F + v * 3.75F) * 4.0F) / 4.0F;
            this.changed();
         }, false
      );
      y += 22;
      Theme.smallText(ctx, this.font, Lang.t("Color (sparks and \"CRIT!\")", "Farbe (Funken und \"CRIT!\")"), this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.critColor, c.critRainbow, mx, my, (col, rb) -> {
         cfg().critColor = col | 0xFF000000;
         cfg().critRainbow = rb;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("\"CRIT!\" pop-up at the crosshair", "\"CRIT!\" am Crosshair einblenden"), c.critPopup, mx, my, v -> {
         cfg().critPopup = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Particles on every hit (not only crits)", "Partikel bei jedem Schlag (nicht nur Crits)"), c.critEveryHit, mx, my, v -> {
         cfg().critEveryHit = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Only my crits (others stay normal)", "Nur meine Crits (andere bleiben normal)"), c.critOnlyMine, mx, my, v -> {
         cfg().critOnlyMine = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Extra crit sound", "Extra Crit-Sound"), c.critSound, mx, my, v -> {
         cfg().critSound = v;
         this.changed();
      });
      if (this.minecraft != null && this.minecraft.level != null) {
         this.button(
            ctx,
            this.cx1,
            y,
            this.font.width(Lang.t("Test (in front of you)", "Testen (vor dir)")) + 16,
            16,
            Lang.t("Test (in front of you)", "Testen (vor dir)"),
            false,
            mx,
            my,
            CritEffects::test
         );
         y += 22;
      }

      return y + 4;
   }

   private int renderCobwebFrame(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("COBWEB FRAME", "COBWEB-RAHMEN"),
         y,
         mx,
         my,
         "cobwebFrameOn",
         "cobwebFrameColor",
         "cobwebFrameRainbow",
         "cobwebFrameThickness",
         "cobwebFrameGlow"
      );
      y = this.note(
         ctx,
         Lang.t(
            "A thick frame around every cobweb near you - easy to see in fights. Only you see it.",
            "Ein dicker Rahmen um jedes Cobweb in deiner Nähe - im Kampf gut zu sehen. Nur du siehst ihn."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Cobweb frame", "Cobweb-Rahmen"), c.cobwebFrameOn, mx, my, v -> {
         cfg().cobwebFrameOn = v;
         this.changed();
      });
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.cobwebFrameColor, c.cobwebFrameRainbow, mx, my, (colx, rb) -> {
         cfg().cobwebFrameColor = colx | 0xFF000000;
         cfg().cobwebFrameRainbow = rb;
         cfg().cobwebFrameOn = true;
         this.changed();
      });
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Thickness: ", "Dicke: ") + String.format(Locale.ROOT, "%.1f", c.cobwebFrameThickness) + " px",
         (c.cobwebFrameThickness - 0.5F) / 2.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().cobwebFrameThickness = Math.round((0.5F + v * 2.5F) * 2.0F) / 2.0F;
            this.changed();
         },
         false
      );
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Glowing (bright in the dark)", "Leuchtend (hell im Dunkeln)"), c.cobwebFrameGlow, mx, my, v -> {
         cfg().cobwebFrameGlow = v;
         this.changed();
      });
      int boxH = 60;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         int s = 40;
         int bx = this.cx1 + w / 2 - s / 2;
         int by = y + 12;
         int th = Math.max(1, Math.round(c.cobwebFrameThickness * 1.5F));
         int col = CobwebFrame.color();
         ctx.fill(bx, by, bx + s, by + th, col);
         ctx.fill(bx, by + s - th, bx + s, by + s, col);
         ctx.fill(bx, by, bx + th, by + s, col);
         ctx.fill(bx + s - th, by, bx + s, by + s, col);

         for (int i = 4; i < s - 4; i += 3) {
            ctx.fill(bx + i, by + i, bx + i + 2, by + i + 2, -1056964609);
         }

         for (int i = 4; i < s - 4; i += 3) {
            ctx.fill(bx + s - i - 2, by + i, bx + s - i, by + i + 2, -1056964609);
         }
      }

      return y + boxH + 6;
   }

   private int renderHitbox(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("HITBOX COLOR", "HITBOX-FARBE"),
         y,
         mx,
         my,
         "hitboxColorOn",
         "hitboxColor",
         "hitboxRainbow",
         "hitboxEyeLine",
         "hitboxViewArrow",
         "hitboxOff"
      );
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "The boxes around players and mobs (F3+B) in your color. Only you see them.",
            "Die Kästen um Spieler und Mobs (F3+B) in deiner Farbe. Nur du siehst sie."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Show hitboxes (like F3+B)", "Hitboxen anzeigen (wie F3+B)"), HitboxColor.shown(), mx, my, v -> HitboxColor.setShown(v));
      y = this.toggle(ctx, y, Lang.t("Own color", "Eigene Farbe"), c.hitboxColorOn, mx, my, v -> {
         cfg().hitboxColorOn = v;
         this.changed();
      });
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.hitboxColor, c.hitboxRainbow, mx, my, (colx, rb) -> {
         cfg().hitboxColor = colx | 0xFF000000;
         cfg().hitboxRainbow = rb;
         cfg().hitboxColorOn = true;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Red eye-height line", "Rote Augenhöhe-Linie"), c.hitboxEyeLine, mx, my, v -> {
         cfg().hitboxEyeLine = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Blue arrow (where they look)", "Blauer Pfeil (wohin sie schauen)"), c.hitboxViewArrow, mx, my, v -> {
         cfg().hitboxViewArrow = v;
         this.changed();
      });
      if (this.visible(y, y + 9)) {
         Theme.smallText(ctx, this.font, Lang.t("Show hitboxes for", "Hitbox zeigen bei"), this.cx1, y, -6511697, 0.75F, false);
      }

      y += 11;
      y = this.toggleChips(ctx, y, mx, my, HitboxColor.KINDS.stream().map(k -> new String[]{k.key(), Lang.t(k.en(), k.de())}).toList(), c.hitboxOff);
      int boxH = 56;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         int bw = 22;
         int bh = 44;
         int bx = this.cx1 + w / 2 - bw / 2;
         int by = y + 8;
         int col = c.hitboxColorOn ? HitboxColor.color() : -1;
         Theme.outline(ctx, bx, by, bx + bw, by + bh, col);
         if (!c.hitboxColorOn || c.hitboxEyeLine) {
            ctx.fill(bx, by + 6, bx + bw, by + 7, -65536);
         }

         if (!c.hitboxColorOn || c.hitboxViewArrow) {
            ctx.fill(bx + bw / 2, by + 6, bx + bw / 2 + 24, by + 7, -13606657);
         }
      }

      return y + boxH + 6;
   }

   private void fillTtField() {
      boolean own = cfg().ttCustom;
      this.ttField
         .setHint(
            Component.literal(own ? Lang.t("write what you like", "schreib, was du willst") : Lang.t("your name, e.g. Astra0", "dein Name, z. B. Astra0"))
               .withColor(-10525067)
         );
      this.ttField.setMaxLength(80);
      this.ttField.setValue(own ? cfg().ttText : cfg().ttName);
      this.ttField.setMaxLength(this.ttMax = ttLimit());
   }

   private static int ttLimit() {
      int normal = 40;
      if (!cfg().ttCustom) {
         return normal;
      } else {
         return DiscordLink.has(1) ? 80 : Math.max(normal, cfg().ttText.length());
      }
   }

   private void ttChanged() {
      cfg().ttShared = true;
      this.changed();
   }

   private int badgeColors(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      ctx.drawString(this.font, Lang.t("Color", "Farbe"), this.cx1, y + 4, -6511697, false);
      int left = this.cx1 + 70;
      int sx = left;
      DiscordLink.Role now = DiscordLink.wanted();
      boolean free = DiscordLink.has(2);
      if (now != null && !free) {
         this.roleDot(ctx, left, y, now);
         if (this.visible(y, y + 16)) {
            ctx.drawString(this.font, Theme.ellipsize(this.font, now.name(), this.cx2 - left - 13), left + 13, y + 4, -920842, false);
         }

         return y + 20;
      } else if (now == null && DiscordLink.fixed()) {
         ctx.drawString(this.font, Lang.t("Like your name", "Wie dein Name"), left, y + 4, -920842, false);
         return y + 20;
      } else {
         boolean colored = false;

         for (DiscordLink.Role r : DiscordLink.roles()) {
            if (r.color() >= 0) {
               colored = true;
               String name = "   " + Theme.ellipsize(this.font, r.name(), this.cx2 - left - 40);
               if (sx > left && sx + this.font.width(name) + 14 > this.cx2) {
                  sx = left;
                  y += 20;
               }

               int x = sx;
               sx = this.segment(ctx, sx, y, name, r == now, mx, my, () -> {
                  cfg().badgeRole = r.id();
                  this.changed();
               });
               this.roleDot(ctx, x + 5, y, r);
            }
         }

         boolean roles = colored;
         String[] names = new String[]{Lang.t("Like your name", "Wie dein Name"), Lang.t("Pick a color", "Selbst aussuchen")};

         for (int i = 0; i < 2; i++) {
            boolean auto = i == 0;
            if (sx > left && sx + this.font.width(names[i]) + 14 > this.cx2) {
               sx = left;
               y += 20;
            }

            sx = this.segment(ctx, sx, y, names[i], now == null && c.badgeAuto == auto, mx, my, () -> {
               cfg().badgeAuto = auto;
               if (roles) {
                  cfg().badgeRole = "-";
               }

               this.changed();
            });
         }

         return y + 22;
      }
   }

   private void roleDot(GuiGraphics ctx, int x, int y, DiscordLink.Role r) {
      if (this.visible(y, y + 16)) {
         ctx.fill(x, y + 4, x + 8, y + 12, -16777216);
         ctx.fill(x + 1, y + 5, x + 7, y + 11, 0xFF000000 | r.color());
         if (r.color2() >= 0) {
            ctx.fill(x + 4, y + 5, x + 7, y + 11, 0xFF000000 | r.color2());
         }
      }
   }

   private int discordButton(GuiGraphics ctx, int y, int mx, int my) {
      String label = Lang.t("To the Discord page", "Zur Discord-Seite");
      this.button(ctx, this.cx1, y, this.font.width(label) + 16, 16, label, false, mx, my, () -> this.selectFeature("discord"));
      return y + 20;
   }

   private int renderDiscord(GuiGraphics ctx, int y, int mx, int my) {
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "DISCORD", y);
      y = this.note(
            ctx,
            Lang.t(
               "Connect your Discord. Your Astra sign then gets the color of your role on Astra's Discord (e.g. Media), the role stands above your name, and everyone with the mod sees it.",
               "Verbinde dein Discord. dann bekommt dein Astra-Zeichen die Farbe deiner Rolle auf dem Discord von Astra (z. B. Media), die Rolle steht über deinem Namen, und alle mit der Mod sehen es."
            ),
            y,
            -10525067
         )
         + 2;
      if (!OnlineCosmetics.connected()) {
         y = this.note(ctx, OnlineCosmetics.statusText(), y, OnlineCosmetics.statusColor());
         return y + 4;
      } else {
         DiscordLink.shown();
         String problem = DiscordLink.problem();
         if (!problem.isEmpty()) {
            y = this.note(ctx, problem, y, -38037) + 2;
         }

         if (!DiscordLink.known()) {
            return (problem.isEmpty() ? this.note(ctx, Lang.t("One moment ...", "Einen Moment ..."), y, -6511697) : y) + 4;
         } else if (DiscordLink.linked()) {
            return this.discordLinked(ctx, y, mx, my);
         } else {
            String code = DiscordLink.code();
            if (code.isEmpty()) {
               this.button(
                  ctx,
                  this.cx1,
                  y,
                  w,
                  20,
                  DiscordLink.busy() ? Lang.t("One moment ...", "Einen Moment ...") : Lang.t("Connect Discord", "Discord verbinden"),
                  true,
                  mx,
                  my,
                  DiscordLink::newCode
               );
               return this.discordPrivacy(ctx, y + 26);
            } else {
               y = this.note(
                  ctx, Lang.t("1. Go to Astra's Discord and type /link there.", "1. Geh auf den Discord von Astra und schreib dort /link"), y, -920842
               );
               y = this.note(ctx, Lang.t("2. Enter this code and send it:", "2. Gib diesen Code ein und schick es ab:"), y, -920842) + 2;
               int boxH = 40;
               if (this.visible(y, y + boxH)) {
                  Theme.round(ctx, this.cx1, y, this.cx2, y + boxH, Theme.FIELD);
                  Matrix3x2fStack m = ctx.pose();
                  m.pushMatrix();
                  m.translate(this.cx1 + w / 2.0F, y + 9);
                  m.scale(3.0F, 3.0F);
                  ctx.drawString(this.font, code, -this.font.width(code) / 2, 0, -1, false);
                  m.popMatrix();
               }

               y += boxH + 4;
               String copy = Lang.t("Copy code", "Code kopieren");
               int cw = this.font.width(copy) + 16;
               this.button(ctx, this.cx1, y, cw, 16, copy, true, mx, my, () -> {
                  this.minecraft.keyboardHandler.setClipboard(code);
                  this.showToast(Lang.t("Code copied", "Code kopiert"));
               });
               int left = DiscordLink.codeSeconds();
               String time = String.format(Locale.ROOT, "%d:%02d", left / 60, left % 60);
               Theme.smallText(
                  ctx,
                  this.font,
                  Lang.t("Valid for " + time + " - this page notices it by itself.", "Noch " + time + " gültig - diese Seite merkt es von selbst."),
                  this.cx1 + cw + 8,
                  y + 5,
                  -10525067,
                  0.75F,
                  false
               );
               return this.discordPrivacy(ctx, y + 22);
            }
         }
      }
   }

   private int discordPrivacy(GuiGraphics ctx, int y) {
      return this.note(
            ctx,
            Lang.t(
               "The server only saves your Discord number and your roles on this Discord. Your Discord unlocks the mod for this one Minecraft account.",
               "Der Server speichert nur deine Discord-Nummer und deine Rollen auf diesem Discord. Dein Discord schaltet die Mod für genau dieses eine Minecraft-Konto frei."
            ),
            y,
            -10525067
         )
         + 4;
   }

   private int discordLinked(GuiGraphics ctx, int y, int mx, int my) {
      int w = this.cx2 - this.cx1;
      List<DiscordLink.Role> roles = DiscordLink.roles();
      y = this.note(
            ctx,
            roles.isEmpty()
               ? Lang.t(
                  "Connected, but you don't have a role that counts yet. When you get one, just open this page again.",
                  "Verbunden, aber du hast noch keine Rolle, die zählt. Bekommst du eine, mach einfach diese Seite nochmal auf."
               )
               : Lang.t("Connected. Your roles:", "Verbunden. Deine Rollen:"),
            y,
            -10755190
         )
         + 2;
      DiscordLink.Role now = DiscordLink.colorRole();

      for (DiscordLink.Role r : roles) {
         if (this.visible(y, y + 12)) {
            int c1 = r.color() < 0 ? -10525067 : 0xFF000000 | r.color();
            int c2 = r.color2() < 0 ? c1 : 0xFF000000 | r.color2();
            ctx.drawString(this.font, "0", this.cx1, y + 2, c1, true);
            ctx.drawString(this.font, "2", this.cx1 + this.font.width("0"), y + 2, c2, true);
            String name = r.name() + (r.color() < 0 ? Lang.t(" (no color)", " (ohne Farbe)") : (r == now ? Lang.t(" (your sign)", " (dein Zeichen)") : ""));
            ctx.drawString(this.font, Theme.ellipsize(this.font, name, w - 20), this.cx1 + 18, y + 2, r == now ? -920842 : -6511697, false);
         }

         y += 13;
      }

      if (DiscordLink.has(2)) {
         y = this.note(ctx, Lang.t("You may change the color of your Astra sign.", "Die Farbe von deinem Astra-Zeichen darfst du selbst ändern."), y + 3, -6511697);
      }

      if (DiscordLink.has(1)) {
         y = this.note(
            ctx,
            Lang.t("The text above your head can be 80 characters long (others: 40).", "Dein Text über dem Kopf darf 80 Zeichen lang sein (sonst 40)."),
            y + 3,
            -6511697
         );
      }

      if (media()) {
         y = this.note(
            ctx,
            Lang.t(
               "Your role also gives you: dances, the LIVE sign, a gradient and shimmer for your text, cosmetics only for creators, and you can show everyone your setup.",
               "Deine Rolle gibt dir dazu: Tänze, das LIVE-Zeichen, Farbverlauf und Schimmern für deinen Text, Cosmetics nur für Creators, und du kannst allen dein Setup zeigen."
            ),
            y + 3,
            -6511697
         );
      }

      y += 5;
      if (!roles.isEmpty()) {
         int half = (w - 6) / 2;
         this.button(ctx, this.cx1, y, half, 18, Lang.t("Astra sign", "Astra-Zeichen"), true, mx, my, () -> this.selectFeature("badge"));
         this.button(ctx, this.cx1 + half + 6, y, half, 18, Lang.t("Text above head", "Text über dem Kopf"), true, mx, my, () -> this.selectFeature("tiktok"));
         y += 22;
         this.button(
            ctx,
            this.cx1,
            y,
            half,
            18,
            media() ? Lang.t("Role & LIVE", "Rolle & LIVE") : Lang.t("Role above my name", "Rolle über dem Namen"),
            true,
            mx,
            my,
            () -> this.selectFeature("rolesign")
         );
         this.button(ctx, this.cx1 + half + 6, y, half, 18, "Emotes", true, mx, my, () -> this.selectFeature("emotes"));
         y += 24;
      }

      return this.discordPrivacy(ctx, y);
   }

   private int renderBadge(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ASTRA SIGN", "ASTRA-ZEICHEN"), y, mx, my, "badgeAuto", "badgeColor", "badgeRainbow", "badgeSize", "badgeStyle");
      y = this.note(
         ctx,
         Lang.t(
            "The Astra sign in front of your name (in the tab list too) shows that you have the mod. Everyone with the mod sees it the way you set it here.",
            "Das Astra-Zeichen vor deinem Namen (auch in der Tab-Liste) zeigt, dass du die Mod hast. Alle mit der Mod sehen es so, wie du es hier einstellst."
         ),
         y,
         -10525067
      );
      int boxH = 46;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         String player = this.minecraft != null ? this.minecraft.getUser().getName() : "Steve";
         Component shown = (Component)(this.minecraft != null && this.minecraft.player != null
            ? this.minecraft.player.getDisplayName()
            : Component.literal(player));
         Component tag = ModBadge.prefix(shown, ModBadge.own(), player);
         int tw = this.font.width(tag);
         float zoom = Math.min(2.0F, (w - 16.0F) / (tw + 4.0F));
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(this.cx1 + w / 2.0F, y + 27 - 4.0F * zoom);
         m.scale(zoom, zoom);
         ctx.fill(-tw / 2 - 2, -2, tw / 2 + 2, 9, 1073741824);
         ctx.drawString(this.font, tag, -tw / 2, 0, -1, false);
         m.popMatrix();
      }

      y += boxH + 8;
      ctx.drawString(this.font, Lang.t("Font", "Schriftart"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;

      for (int i = 0; i < 6; i++) {
         int id = i;
         String name = ModBadge.styleName(i);
         if (sx + this.font.width(name) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, name, c.badgeStyle == i, mx, my, () -> {
            cfg().badgeStyle = id;
            this.changed();
         });
      }

      y += 22;
      ctx.drawString(this.font, Lang.t("Size", "Größe"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;

      for (int i = 0; i < ModBadge.sizes(); i++) {
         int id = i;
         String name = ModBadge.sizeName(i);
         if (sx + this.font.width(name) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, name, c.badgeSize == i, mx, my, () -> {
            cfg().badgeSize = id;
            this.changed();
         });
      }

      y += 22;
      y = this.badgeColors(ctx, y, mx, my);
      if (DiscordLink.wanted() != null) {
         y = this.note(
            ctx,
            DiscordLink.has(2)
               ? Lang.t(
                  "This is the color of your role on Astra's Discord. You may also pick another one.",
                  "Das ist die Farbe deiner Rolle auf dem Discord von Astra. Du darfst dir auch eine andere aussuchen."
               )
               : Lang.t(
                  "This is the color of your role on Astra's Discord. It is fixed.", "Das ist die Farbe deiner Rolle auf dem Discord von Astra. Sie ist fest."
               ),
            y,
            -10525067
         );
      } else if (!c.badgeAuto && !DiscordLink.fixed()) {
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.badgeColor, c.badgeRainbow, mx, my, (col, rb) -> {
            cfg().badgeColor = col | 0xFF000000;
            cfg().badgeRainbow = rb;
            this.changed();
         });
         if (DiscordLink.pickedTaken()) {
            boolean role = DiscordLink.colorRole() != null;
            y = this.note(
                  ctx,
                  Lang.t(
                     "This color belongs to a role on Astra's Discord that you don't have. Pick another one, until then your Astra sign has the color of "
                        + (role ? "your role." : "your name."),
                     "Diese Farbe gehört einer Rolle auf dem Discord von Astra, die du nicht hast. Nimm eine andere, bis dahin hat dein Astra-Zeichen die Farbe von "
                        + (role ? "deiner Rolle." : "deinem Namen.")
                  ),
                  y,
                  -38037
               )
               + 2;
         }
      } else {
         y = this.note(
            ctx, Lang.t("If your name is green on the server, the Astra sign is green too.", "Ist dein Name auf dem Server grün, ist auch das Astra-Zeichen grün."), y, -10525067
         );
      }

      if (!DiscordLink.linked()) {
         y = this.note(
               ctx,
               Lang.t(
                  "Connect your Discord and your Astra sign gets the color of your highest role there.",
                  "Verbinde dein Discord, dann bekommt dein Astra-Zeichen die Farbe deiner höchsten Rolle dort."
               ),
               y + 2,
               -10525067
            )
            + 2;
         y = this.discordButton(ctx, y, mx, my);
      }

      if (!c.onlineCosmetics) {
         y = this.note(
            ctx,
            Lang.t("Online is off (Cosmetics settings), so nobody sees the Astra sign.", "Online ist aus (Cosmetics-Einstellungen), darum sieht niemand das Astra-Zeichen."),
            y,
            -38037
         );
      }

      return y + 4;
   }

   private int rolesKnown(GuiGraphics ctx, int y) {
      if (!OnlineCosmetics.connected()) {
         return -(this.note(ctx, OnlineCosmetics.statusText(), y, OnlineCosmetics.statusColor()) + 4);
      } else {
         DiscordLink.shown();
         if (DiscordLink.known()) {
            return y;
         } else {
            String problem = DiscordLink.problem();
            return -(this.note(ctx, problem.isEmpty() ? Lang.t("One moment ...", "Einen Moment ...") : problem, y, problem.isEmpty() ? -6511697 : -38037) + 4);
         }
      }
   }

   private static boolean media() {
      return DiscordLink.has(8);
   }

   private int renderRoleSign(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("ROLE ABOVE YOUR NAME", "ROLLE ÜBER DEM NAMEN"), y, mx, my, "roleSignOn", "roleSignSize");
      y = this.note(
            ctx,
            Lang.t(
               "Above your name stands your highest role on Astra's Discord, for example MEDIA or OWNER. Only the server gives it out, so nobody can copy it.",
               "Über deinem Namen steht deine höchste Rolle vom Discord von Astra, zum Beispiel MEDIA oder OWNER. Nur der Server vergibt es, darum kann es niemand nachmachen."
            ),
            y,
            -10525067
         )
         + 2;
      int known = this.rolesKnown(ctx, y);
      if (known < 0) {
         return -known;
      } else {
         RoleSign.Look mine = RoleSign.mine();
         if (mine == null && !media()) {
            y = this.note(
                  ctx,
                  DiscordLink.linked()
                     ? Lang.t("You don't have a role that is shown above your name yet.", "Du hast noch keine Rolle, die über dem Namen steht.")
                     : Lang.t("Connect your Discord first, then the mod knows your role.", "Verbinde erst dein Discord, dann kennt die Mod deine Rolle."),
                  y,
                  -920842
               )
               + 2;
            return this.discordButton(ctx, y, mx, my) + 4;
         } else {
            int boxH = 72;
            if (this.visible(y, y + boxH)) {
               ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
               Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
               String player = this.minecraft != null ? this.minecraft.getUser().getName() : "Steve";
               Component shown = (Component)(this.minecraft != null && this.minecraft.player != null
                  ? this.minecraft.player.getDisplayName()
                  : Component.literal(player));
               Component tag = ModBadge.prefix(shown, ModBadge.own(), player);
               float zoom = 1.6F;
               int nw = this.font.width(tag);
               int ny = y + boxH - 8 - Math.round(9.0F * zoom);
               Matrix3x2fStack m = ctx.pose();
               m.pushMatrix();
               m.translate(this.cx1 + w / 2.0F, ny);
               m.scale(zoom, zoom);
               ctx.fill(-nw / 2 - 2, -1, nw / 2 + 2, 9, 1073741824);
               ctx.drawString(this.font, tag, -nw / 2, 0, -1, false);
               m.popMatrix();
               RoleSign.draw(ctx, this.font, RoleSign.own(), RoleSign.live(), this.cx1 + w / 2.0F, ny - 4, zoom * (mine == null ? 1.0F : c.roleSignSize));
            }

            y += boxH + 6;
            if (mine != null) {
               String name = mine.name().toUpperCase(Locale.ROOT);
               y = this.toggle(ctx, y, Lang.t("Show " + name + " above my name", name + " über meinem Namen zeigen"), c.roleSignOn, mx, my, v -> {
                  cfg().roleSignOn = v;
                  this.changed();
               });
            }

            this.slider(
               ctx,
               this.cx1,
               y + 2,
               w,
               Lang.t("Size", "Größe") + ": " + Math.round(c.roleSignSize * 100.0F) + "%",
               (c.roleSignSize - 0.5F) / 1.5F,
               1.0F,
               mx,
               my,
               v -> {
                  cfg().roleSignSize = Math.round((0.5F + v * 1.5F) * 20.0F) / 20.0F;
                  this.changed();
               },
               false
            );
            y += 24;
            if (!media()) {
               return y;
            } else {
               y = this.section(ctx, "LIVE", y);
               y = this.toggle(
                  ctx,
                  y,
                  Lang.t("I'm live right now (red LIVE above my head)", "Ich bin gerade live (rotes LIVE über meinem Kopf)"),
                  RoleSign.live(),
                  mx,
                  my,
                  RoleSign::setLive
               );
               return this.note(
                     ctx,
                     Lang.t(
                        "Turn it on when you stream. It turns off by itself when you close Minecraft.",
                        "Schalte es an, wenn du streamst. Es geht von allein aus, wenn du Minecraft schließt."
                     ),
                     y,
                     -10525067
                  )
                  + 4;
            }
         }
      }
   }

   private static String vipNote() {
      return Lang.t("The ones with a ★ you get with VIP or Premium on Astra's Discord.", "Die mit ★ gibt es mit VIP oder Premium auf dem Discord von Astra.");
   }

   private int renderNameFx(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      boolean mine = DiscordLink.has(32);
      y = this.section(ctx, Lang.t("ANIMATED NAME", "BEWEGTER NAME"), y, mx, my, "nameFx", "nameFxColor1", "nameFxColor2");
      y = this.note(
            ctx,
            Lang.t(
               "Your name above your head moves in color. Everyone with the mod sees it. Your rank and clan from the server stay as they are.",
               "Dein Name über dem Kopf bewegt sich in Farbe. Alle mit der Mod sehen es. Rang und Clan vom Server bleiben, wie sie sind."
            ),
            y,
            -10525067
         )
         + 2;
      String player = this.minecraft != null ? this.minecraft.getUser().getName() : "Steve";
      Component shown = (Component)(this.minecraft != null && this.minecraft.player != null
         ? this.minecraft.player.getDisplayName()
         : Component.literal(player));
      float time = (float)(Util.getMillis() % 3600000L) / 1000.0F;
      int cw = (w - 6) / 2;
      int ch = 44;

      for (int i = 1; i < 7; i++) {
         int id = i;
         int x1 = this.cx1 + (i - 1) % 2 * (cw + 6);
         int y1 = y + (i - 1) / 2 * (ch + 6);
         if (this.visible(y1, y1 + ch)) {
            boolean on = mine && c.nameFx == i;
            ctx.fillGradient(x1, y1, x1 + cw, y1 + ch, -13348738, -14270422);
            if (on) {
               Theme.accentOutline(ctx, x1, y1, x1 + cw, y1 + ch, 1.0F);
            }

            Component name = NameFx.apply(shown, player, i, time, c.nameFxColor1, c.nameFxColor2);
            int nw = this.font.width(name);
            float zoom = Math.min(1.5F, (cw - 12.0F) / (nw + 4.0F));
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(x1 + cw / 2.0F, y1 + 17 - 4.0F * zoom);
            m.scale(zoom, zoom);
            ctx.fill(-nw / 2 - 2, -1, nw / 2 + 2, 9, 1342177280);
            ctx.drawString(this.font, name, -nw / 2, 0, -1, false);
            m.popMatrix();
            String label = (on ? "✔ " : "") + NameFx.label(i);
            Theme.smallText(
               ctx, this.font, label, x1 + (cw - this.font.width(label) * 0.85F) / 2.0F, y1 + ch - 11, on ? -1 : -6511697, 0.85F, true
            );
            if (mine) {
               this.hot(x1, y1, x1 + cw, y1 + ch, () -> {
                  cfg().nameFx = cfg().nameFx == id ? 0 : id;
                  this.changed();
               });
            }
         }
      }

      y += 3 * (ch + 6) + 4;
      if (mine && NameFx.own(c.nameFx)) {
         y = this.note(ctx, Lang.t("First color", "Erste Farbe"), y, -6511697);
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.nameFxColor1, false, false, mx, my, (col, rb) -> {
            cfg().nameFxColor1 = 0xFF000000 | col;
            this.changed();
         }) + 2;
         y = this.note(ctx, Lang.t("Second color", "Zweite Farbe"), y, -6511697);
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.nameFxColor2, false, false, mx, my, (col, rb) -> {
            cfg().nameFxColor2 = 0xFF000000 | col;
            this.changed();
         }) + 2;
      }

      if (mine) {
         return this.note(
               ctx,
               Lang.t(
                  "Click again to turn it off. To see your own name in F5, turn on \"Own name\".",
                  "Noch einmal klicken schaltet es aus. Damit du deinen eigenen Namen in F5 siehst, schalte \"Eigener Name\" an."
               ),
               y,
               -10525067
            )
            + 4;
      } else {
         y = this.note(
               ctx, Lang.t("You get this with Premium or VIP on Astra's Discord.", "Das gibt es mit Premium oder VIP auf dem Discord von Astra."), y, -920842
            )
            + 2;
         return DiscordLink.linked() ? y + 2 : this.discordButton(ctx, y, mx, my) + 4;
      }
   }

   private int roleToggle(GuiGraphics ctx, int y, String label, boolean mine, String role, boolean value, int mx, int my, Consumer<Boolean> set) {
      if (mine) {
         return this.toggle(ctx, y, label, value, mx, my, set);
      } else {
         if (this.visible(y, y + 16)) {
            float sc = 0.75F;
            Theme.smallText(
               ctx,
               this.font,
               Theme.ellipsize(this.font, label, Math.round((this.cx2 - this.cx1 - 50) / 0.85F)),
               this.cx1,
               y + 4,
               -10525067,
               0.85F,
               false
            );
            Theme.smallText(ctx, this.font, role, this.cx2 - this.font.width(role) * sc, y + 5, -1525686, sc, false);
         }

         return y + 20;
      }
   }

   private int renderVipExtras(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      boolean vip = DiscordLink.has(16);
      boolean premium = DiscordLink.has(32);
      if (!vip) {
         y = this.note(
               ctx,
               premium
                  ? Lang.t("What says VIP you get with VIP on Astra's Discord.", "Was mit VIP dasteht, gibt es mit VIP auf dem Discord von Astra.")
                  : Lang.t("You get these with VIP or Premium on Astra's Discord.", "Die gibt es mit VIP oder Premium auf dem Discord von Astra."),
               y + 4,
               -920842
            )
            + 2;
         if (!DiscordLink.linked()) {
            y = this.discordButton(ctx, y, mx, my);
         }
      }

      y = this.section(ctx, Lang.t("GROUP EMOTE", "GRUPPEN-EMOTE"), y, mx, my, "groupEmotes", "groupHint");
      y = this.note(
            ctx,
            Lang.t(
               "You start an emote and everyone with the mod near you can do it too, in the same beat. Starting needs VIP, joining works for everyone: open the emote menu and click \"Join\".",
               "Du startest ein Emote, und alle mit der Mod in deiner Nähe können im selben Takt mitmachen. Starten geht mit VIP, mitmachen können alle: Emote-Menü öffnen und auf \"Mitmachen\" klicken."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.roleToggle(ctx, y, Lang.t("My emotes are group emotes", "Meine Emotes sind Gruppen-Emotes"), vip, "VIP", c.groupEmotes, mx, my, v -> {
         cfg().groupEmotes = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Show on screen when I can join", "Auf dem Bildschirm zeigen, wenn ich mitmachen kann"), c.groupHint, mx, my, v -> {
         cfg().groupHint = v;
         this.changed();
      });
      y = this.section(ctx, Lang.t("COMPANIONS", "BEGLEITER"), y, mx, my, "petPremiumHats", "petTwoItems", "petCopyFirst", "petRide", "petRiding");
      y = this.roleToggle(ctx, y, Lang.t("Premium hats for companions", "Premium-Hüte für Begleiter"), premium, "PREMIUM", c.petPremiumHats, mx, my, v -> {
         cfg().petPremiumHats = v;
         this.changed();
      });
      y = this.note(
            ctx,
            Lang.t(
               "Crown, cap, sunglasses, scarf, bow and halo. You pick them in the cosmetics window at your companion under \"Pet cosmetics\".",
               "Krone, Cap, Sonnenbrille, Schal, Schleife und Heiligenschein. Du wählst sie im Cosmetics-Fenster bei deinem Begleiter unter \"Cosmetics fürs Tier\"."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.roleToggle(
         ctx, y, Lang.t("Hat + glasses/scarf/bow together", "Hut + Brille/Schal/Fliege zusammen"), premium, "PREMIUM", c.petTwoItems, mx, my, v -> {
            cfg().petTwoItems = v;
            this.changed();
         }
      );
      y = this.note(
            ctx,
            Lang.t(
               "Your companion wears a hat and one more thing at the same time. Pick it under \"Pet cosmetics\" (needs the premium hats above).",
               "Dein Begleiter trägt einen Hut und noch etwas dazu. Du wählst es unter \"Cosmetics fürs Tier\" (braucht die Premium-Hüte oben)."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.toggle(ctx, y, Lang.t("Button \"Same as 1st companion\"", "Knopf \"Wie beim 1. Begleiter\""), c.petCopyFirst, mx, my, v -> {
         cfg().petCopyFirst = v;
         this.changed();
      });
      y = this.note(
            ctx,
            Lang.t(
               "In the settings of your 2nd companion: takes color, hat and size from the 1st.",
               "In den Einstellungen deines 2. Begleiters: übernimmt Farbe, Hut und Größe vom 1."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.roleToggle(ctx, y, Lang.t("Sit on the big companion", "Auf dem großen Begleiter sitzen"), vip, "VIP", c.petRide, mx, my, v -> {
         cfg().petRide = v;
         if (!v) {
            cfg().petRiding = false;
         }

         this.changed();
      });
      y = this.note(
            ctx,
            Lang.t(
               "Works with wolf, tiger and dragon. Right-click it or use the key. Sneak to get off. It only looks like riding: you are not faster, and when you fight you get off.",
               "Geht mit Wolf, Tiger und Drache. Rechtsklick auf ihn oder die Taste. Ducken = absteigen. Es ist nur Optik: du bist nicht schneller, und beim Kämpfen steigst du ab."
            ),
            y,
            -10525067
         )
         + 2;
      if (vip && c.petRide) {
         y = this.keyRow(ctx, y, Lang.t("Get on / off", "Auf / ab"), Seat.key(), mx, my) + 2;
      }

      y = this.section(ctx, Lang.t("THRONE OF LIGHT", "THRON AUS LICHT"), y, mx, my, "idleThrone", "idleThroneSeconds", "idleThroneColor");
      y = this.roleToggle(ctx, y, Lang.t("Throne when I stand still", "Thron, wenn ich still stehe"), vip, "VIP", c.idleThrone, mx, my, v -> {
         cfg().idleThrone = v;
         this.changed();
      });
      if (vip && c.idleThrone) {
         this.slider(
            ctx,
            this.cx1,
            y,
            w,
            Lang.t("After ", "Nach ") + c.idleThroneSeconds + Lang.t(" seconds", " Sekunden"),
            (c.idleThroneSeconds - 5) / 55.0F,
            1.0F,
            mx,
            my,
            v -> {
               cfg().idleThroneSeconds = 5 + Math.round(v * 55.0F);
               this.changed();
            },
            false
         );
         y += 22;
         y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.idleThroneColor, false, false, mx, my, (col, rb) -> {
            cfg().idleThroneColor = 0xFF000000 | col;
            this.changed();
         }) + 2;
      }

      y = this.section(ctx, Lang.t("OWN CAPE", "EIGENES CAPE"), y);
      Cosmetics.Slot back = Cosmetics.Slot.BACK;
      String worn = Cosmetics.selectedId(back);
      String capeId = "vip_cape_own";
      String wingsId = "vip_wings_own";
      y = this.roleToggle(
         ctx, y, Lang.t("Wear my own cape", "Mein eigenes Cape tragen"), vip, "VIP", worn.equals(capeId), mx, my, v -> Cosmetics.toggle(Cosmetics.byId(capeId))
      );
      y = this.note(
            ctx,
            Lang.t(
               "You paint it pixel by pixel. The team looks at the picture first, then everyone with the mod sees it.",
               "Du malst ihn Pixel für Pixel. Das Team schaut sich das Bild zuerst an, dann sehen ihn alle mit der Mod."
            ),
            y,
            -10525067
         )
         + 2;
      if (vip) {
         OwnCapes.refresh();
         int ph = 92;
         int pw = 74;
         if (this.visible(y, y + ph)) {
            ctx.fillGradient(this.cx1, y, this.cx1 + pw, y + ph, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
            StylePreviews.cosmeticPreview(ctx, this.cx1, y, pw, ph, capeId, 200.0F);
         }

         int tx = this.cx1 + pw + 8;
         int left = this.cx1;
         this.button(ctx, tx, y, this.cx2 - tx, 18, Lang.t("Paint", "Malen"), true, mx, my, () -> this.minecraft.setScreen(PixelEditorScreen.cape(this)));
         boolean open = OwnCape.painted() && OwnCapes.state() != OwnCapes.State.OK && OwnCapes.state() != OwnCapes.State.WAITING;
         if (open) {
            this.button(ctx, tx, y + 22, this.cx2 - tx, 16, Lang.t("Send to the team", "Ans Team schicken"), false, mx, my, OwnCapes::submit);
         }

         this.cx1 = tx;
         int ty = this.note(ctx, OwnCapes.text(), y + (open ? 43 : 23), OwnCapes.color());
         this.cx1 = left;
         y = Math.max(y + ph, ty) + 6;
         y = this.note(ctx, Lang.t("Movement", "Bewegung"), y, -6511697);
         y = this.choiceRow(ctx, y, fxLabels(), c.ownCapeFx, mx, my, i -> {
            cfg().ownCapeFx = i;
            this.changed();
            OwnCape.refresh();
         }) + 2;
      }

      y = this.section(ctx, Lang.t("OWN WINGS", "EIGENE FLÜGEL"), y, mx, my, () -> {
         cfg().resetFields("ownWings");
         OwnWings.refresh();
      });
      y = this.roleToggle(
         ctx,
         y,
         Lang.t("Wear my own wings", "Meine eigenen Flügel tragen"),
         vip,
         "VIP",
         worn.equals(wingsId),
         mx,
         my,
         v -> Cosmetics.toggle(Cosmetics.byId(wingsId))
      );
      if (!vip) {
         return this.note(ctx, Lang.t("Mix shape, pattern, movement and colors.", "Form, Muster, Bewegung und Farben selbst mischen."), y, -10525067) + 4;
      } else {
         OwnWings.Plan p = OwnWings.read(OwnWings.plan());
         int vh = 120;
         if (this.visible(y, y + vh)) {
            ctx.fillGradient(this.cx1, y, this.cx2, y + vh, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
            StylePreviews.cosmeticPreview(ctx, this.cx1, y, w, vh, wingsId, 200.0F);
         }

         y += vh + 6;
         List<String> shapes = new ArrayList<>();
         List<String> patterns = new ArrayList<>();

         for (int i = 0; i < 7; i++) {
            shapes.add(OwnWings.shape(i));
         }

         for (int i = 0; i < 7; i++) {
            patterns.add(OwnWings.pattern(i));
         }

         y = this.note(ctx, Lang.t("Shape", "Form"), y, -6511697);
         y = this.choiceRow(ctx, y, shapes, p.shape(), mx, my, i -> this.wings(new OwnWings.Plan(i, p.pattern(), p.fx(), p.main(), p.second(), p.edge())));
         y = this.note(ctx, Lang.t("Pattern", "Muster"), y, -6511697);
         y = this.choiceRow(ctx, y, patterns, p.pattern(), mx, my, i -> this.wings(new OwnWings.Plan(p.shape(), i, p.fx(), p.main(), p.second(), p.edge())));
         y = this.note(ctx, Lang.t("Movement", "Bewegung"), y, -6511697);
         y = this.choiceRow(ctx, y, fxLabels(), p.fx(), mx, my, i -> this.wings(new OwnWings.Plan(p.shape(), p.pattern(), i, p.main(), p.second(), p.edge())));
         y = this.note(ctx, Lang.t("Color of", "Farbe von"), y, -6511697);
         y = this.choiceRow(
            ctx,
            y,
            List.of(Lang.t("Wings", "Flügel"), Lang.t("Pattern", "Muster"), Lang.t("Edge and light", "Rand und Licht")),
            this.wingColor,
            mx,
            my,
            i -> this.wingColor = i
         );
         int now = this.wingColor == 0 ? p.main() : (this.wingColor == 1 ? p.second() : p.edge());
         y = this.colorPicker(
            ctx,
            y,
            w,
            BASIC_COLORS,
            0xFF000000 | now,
            false,
            false,
            mx,
            my,
            (col, rb) -> {
               int k = col & 16777215;
               OwnWings.Plan q = OwnWings.read(OwnWings.plan());
               this.wings(
                  new OwnWings.Plan(
                     q.shape(),
                     q.pattern(),
                     q.fx(),
                     this.wingColor == 0 ? k : q.main(),
                     this.wingColor == 1 ? k : q.second(),
                     this.wingColor == 2 ? k : q.edge()
                  )
               );
            }
         );
         return y + 4;
      }
   }

   private static List<String> fxLabels() {
      List<String> out = new ArrayList<>();

      for (int i = 0; i < 7; i++) {
         out.add(OwnFx.label(i));
      }

      return out;
   }

   private void wings(OwnWings.Plan p) {
      if (!p.toString().equals(cfg().ownWings)) {
         cfg().ownWings = p.toString();
         this.changed();
         OwnWings.refresh();
      }
   }

   private int renderEmotes(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, "EMOTES", y);
      y = this.note(
            ctx,
            Lang.t(
               "Press the key in the game, point at an emote and click. Everyone with the mod sees it. It ends when you move.",
               "Drück im Spiel die Taste, zeig auf ein Emote und klick. Alle mit der Mod sehen es. Es hört auf, sobald du dich bewegst."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.keyRow(ctx, y, Lang.t("Emote menu", "Emote-Menü"), Emotes.key(), mx, my) + 2;
      y = this.keyRow(ctx, y, Lang.t("Dance along", "Mittanzen"), Emotes.joinKey(), mx, my) + 2;
      y = this.note(
            ctx,
            Lang.t(
               "Someone near you is dancing: press it and you join in with the same dance.",
               "Tanzt jemand in deiner Nähe: drück die Taste und du tanzt dasselbe mit."
            ),
            y,
            -10525067
         )
         + 2;
      y = this.emoteCards(ctx, y, 0, true) + 2;
      boolean premium = DiscordLink.has(32);
      y = this.section(ctx, "PREMIUM", y);
      if (!premium) {
         y = this.note(
               ctx,
               Lang.t("You get these with VIP or Premium on Astra's Discord.", "Die gibt es mit VIP oder Premium auf dem Discord von Astra."),
               y,
               -10525067
            )
            + 2;
      }

      y = this.emoteCards(ctx, y, 1, premium) + 2;
      y = this.section(ctx, Lang.t("DANCES", "TÄNZE"), y);
      if (!media()) {
         y = this.note(
               ctx,
               Lang.t(
                  "You get the dances with a role like VIP or Media on Astra's Discord.",
                  "Die Tänze gibt es mit einer Rolle wie VIP oder Media auf dem Discord von Astra."
               ),
               y,
               -10525067
            )
            + 2;
         if (!DiscordLink.linked()) {
            y = this.discordButton(ctx, y, mx, my) + 2;
         }
      }

      return this.emoteCards(ctx, y, 2, media()) + 4;
   }

   private int emoteCards(GuiGraphics ctx, int y, int kind, boolean mine) {
      int w = this.cx2 - this.cx1;
      int cols = Math.max(3, (w + 5) / 66);
      int cw = (w + 5) / cols - 5;
      int ch = 78;
      int i = 0;

      for (EmoteMoves.Def d : EmoteMoves.SHOWN) {
         if ((d.media() ? 2 : (d.premium() ? 1 : 0)) == kind) {
            int x1 = this.cx1 + i % cols * (cw + 5);
            int y1 = y + i / cols * (ch + 5);
            i++;
            if (this.visible(y1, y1 + ch)) {
               Theme.round(ctx, x1, y1, x1 + cw, y1 + ch, Theme.CARD);
               StylePreviews.emotePreview(ctx, x1 + 2, y1 + 2, cw - 4, ch - 17, d.id(), (float)(Util.getMillis() % 600000L) / 1000.0F, 0.0F);
               if (!mine) {
                  ctx.fill(x1 + 2, y1 + 2, x1 + cw - 2, y1 + ch - 15, 1880101400);
               }

               float sc = Math.max(0.6F, Math.min(0.85F, (float)(cw - 6) / Math.max(1, this.font.width(d.title()))));
               String name = Theme.ellipsize(this.font, d.title(), Math.round((cw - 6) / sc) + 1);
               Theme.smallText(
                  ctx,
                  this.font,
                  name,
                  x1 + (cw - this.font.width(name) * sc) / 2.0F,
                  y1 + ch - 7.5F - 4.0F * sc,
                  mine ? -920842 : -10525067,
                  sc,
                  false
               );
            }
         }
      }

      return y + (i + cols - 1) / cols * (ch + 5);
   }

   private List<String> stylesNow() {
      return GlintColor.withColor(this.parent instanceof StylesScreen styles ? styles.effectivePackIds() : StyleSwitcher.activePackIds(this.minecraft));
   }

   private int renderCreators(GuiGraphics ctx, int y, int mx, int my) {
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "CREATOR-SETUPS", y);
      y = this.note(
            ctx,
            Lang.t(
               "Creators show their styles here. One click on \"Load\" and you play with them.",
               "Hier zeigen Creators ihre Styles. Ein Klick auf \"Laden\" und du spielst damit."
            ),
            y,
            -10525067
         )
         + 2;
      int known = this.rolesKnown(ctx, y);
      if (known < 0) {
         return -known;
      } else {
         CreatorSetups.refresh();
         String problem = CreatorSetups.problem();
         if (!problem.isEmpty()) {
            y = this.note(ctx, problem, y, -38037) + 2;
         }

         List<CreatorSetups.Setup> all = CreatorSetups.all();
         if (all.isEmpty() && problem.isEmpty()) {
            y = this.note(
                  ctx,
                  CreatorSetups.loading() ? Lang.t("Loading ...", "Lädt ...") : Lang.t("Nobody shows a setup yet.", "Noch zeigt niemand ein Setup."),
                  y,
                  -920842
               )
               + 2;
         }

         if (beforeSetup != null) {
            this.button(ctx, this.cx1, y, w, 18, Lang.t("Back to my own styles", "Zurück zu meinen eigenen Styles"), false, mx, my, this::backFromSetup);
            y += 23;
         }

         for (CreatorSetups.Setup s : all) {
            if (this.visible(y, y + 30)) {
               this.setupCard(ctx, s, y, mx, my);
            }

            y += 34;
         }

         return media() ? this.ownSetup(ctx, y + 2, mx, my) : y + 2;
      }
   }

   private void setupCard(GuiGraphics ctx, CreatorSetups.Setup s, int y, int mx, int my) {
      OnlineList.Person p = OnlineList.person(s.id());
      String load = Lang.t("Load", "Laden");
      int bw = this.font.width(load) + 18;
      int tx = this.cx1 + 30;
      int end = this.cx2 - bw - 14;
      Theme.round(ctx, this.cx1, y, this.cx2, y + 30, p.you() ? Theme.CARD_HOVER : Theme.CARD);
      Identifier skin = p.skin().body().texturePath();
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, this.cx1 + 6, y + 6, 8.0F, 8.0F, 18, 18, 8, 8, 64, 64, -1);
      ctx.blit(RenderPipelines.GUI_TEXTURED, skin, this.cx1 + 6, y + 6, 40.0F, 8.0F, 18, 18, 8, 8, 64, 64, -1);
      ctx.drawString(this.font, Theme.ellipsize(this.font, s.name(), end - tx), tx, y + 6, -920842, false);
      float sc = 0.75F;
      if (s.role() != null) {
         Theme.smallText(ctx, this.font, s.role().name(), tx, y + 18, s.role().color(), sc, false);
         tx += Math.round(this.font.width(s.role().name()) * sc) + 4;
      }

      String who = (p.name() == null ? "..." : (p.name().isEmpty() ? Lang.t("unknown name", "Name nicht gefunden") : p.name()))
         + "  ·  "
         + s.styles()
         + (s.styles() == 1 ? " Style" : " Styles");
      Theme.smallText(ctx, this.font, Theme.ellipsize(this.font, who, Math.round((end - tx) / sc)), tx, y + 18, -6511697, sc, false);
      this.button(ctx, this.cx2 - bw - 7, y + 6, bw, 18, load, true, mx, my, () -> this.loadSetup(s));
   }

   private int ownSetup(GuiGraphics ctx, int y, int mx, int my) {
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("YOUR SETUP", "DEIN SETUP"), y);
      CreatorSetups.Setup mine = CreatorSetups.mine();
      y = this.note(
            ctx,
            mine == null
               ? Lang.t(
                  "Give your setup a name and show it to everyone. It contains the styles you are using right now (not your imported ones).",
                  "Gib deinem Setup einen Namen und zeig es allen. Drin sind die Styles, die du gerade benutzt (keine selbst importierten)."
               )
               : Lang.t(
                  "Everyone sees your setup. Did you change your styles? Then click on \"Update\".",
                  "Alle sehen dein Setup. Hast du deine Styles geändert? Dann klick auf \"Aktualisieren\"."
               ),
            y,
            -10525067
         )
         + 2;
      if (mine != null && !setupNameFilled) {
         setupNameFilled = true;
         this.setupField.setValue(mine.name());
         this.setupField.moveCursorToStart(false);
      }

      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, Theme.FIELD);
      if (this.setupField.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 18, 1.0F);
      }

      this.setupField.setX(this.cx1 + 6);
      this.setupField.setY(y + 5);
      this.setupField.setWidth(w - 12);
      this.setupField.visible = this.visible(y, y + 18);
      y += 23;
      String show = CreatorSetups.sending()
         ? Lang.t("One moment ...", "Einen Moment ...")
         : (mine == null ? Lang.t("Show my setup", "Mein Setup zeigen") : Lang.t("Update", "Aktualisieren"));
      String hide = Lang.t("Don't show it anymore", "Nicht mehr zeigen");
      int hw = mine == null ? 0 : this.font.width(hide) + 18;
      this.button(ctx, this.cx1, y, w - (hw == 0 ? 0 : hw + 6), 18, show, true, mx, my, this::showSetup);
      if (hw > 0) {
         this.dangerButton(ctx, this.cx2 - hw, y, hw, 18, hide, mx, my, CreatorSetups::hide);
      }

      return y + 24;
   }

   private void showSetup() {
      String name = TextFilter.clean(this.setupField.getValue(), 24);
      if (name.isEmpty()) {
         this.showToast(Lang.t("Give your setup a name first", "Gib deinem Setup erst einen Namen"));
      } else {
         SetupCode.Exported code = SetupCode.encode(this.stylesNow());
         if (code.styles() == 0) {
            this.showToast(Lang.t("No built-in styles active", "Keine eingebauten Styles aktiv"));
         } else {
            CreatorSetups.show(name, code.code());
            this.showToast(
               Lang.t("Your setup: " + code.styles(), "Dein Setup: " + code.styles())
                  + (code.styles() == 1 ? " Style" : " Styles")
                  + (code.skipped() == 0 ? "" : Lang.t(" (" + code.skipped() + " imported left out)", " (" + code.skipped() + " importierte fehlen)"))
            );
         }
      }
   }

   private void loadSetup(CreatorSetups.Setup s) {
      SetupCode.Imported in = SetupCode.decode(s.code());
      if (in != null && !in.packIds().isEmpty()) {
         if (beforeSetup == null) {
            beforeSetup = List.copyOf(this.stylesNow());
         }

         this.applyOrQueue(in.packIds());
         this.showToast(
            (
                  this.parent instanceof StylesScreen
                     ? Lang.t("\"" + s.name() + "\" loads when you close the menu", "\"" + s.name() + "\" wird beim Schließen geladen")
                     : Lang.t("\"" + s.name() + "\" is loading", "\"" + s.name() + "\" wird geladen")
               )
               + (in.unknown() == 0 ? "" : Lang.t(" (" + in.unknown() + " unknown)", " (" + in.unknown() + " unbekannt)"))
         );
      }
   }

   private void backFromSetup() {
      this.applyOrQueue(beforeSetup);
      beforeSetup = null;
      this.showToast(
         this.parent instanceof StylesScreen
            ? Lang.t("Your styles are back when you close the menu", "Deine Styles sind wieder da, sobald du das Menü schließt")
            : Lang.t("Your styles are back", "Deine Styles sind wieder da")
      );
   }

   void backFromSetupForTest() {
      this.backFromSetup();
   }

   void loadSetupForTest(int i) {
      this.loadSetup(CreatorSetups.all().get(i));
   }

   static List<String> beforeSetupForTest() {
      return beforeSetup;
   }

   private int renderTikTok(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("TEXT ABOVE HEAD", "TEXT ÜBER DEM KOPF"),
         y,
         mx,
         my,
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
         "ttShimmer",
         "seeOthersText"
      );
      y = this.note(
         ctx,
         Lang.t(
            "Shows a text above your name. Everyone with the mod sees it, you see it in F5. Insults and racism are censored (***).",
            "Zeigt einen Text über deinem Namen. Alle mit der Mod sehen ihn, du selbst in F5. Beleidigungen und Rassismus werden zensiert (***)."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Show above my head", "Über meinem Kopf anzeigen"), c.ttOn, mx, my, v -> {
         cfg().ttOn = v;
         this.ttChanged();
      });
      y = this.toggle(ctx, y, Lang.t("Also show my own name below it", "Auch meinen eigenen Namen darunter zeigen"), c.ownNametag, mx, my, v -> {
         cfg().ownNametag = v;
         this.changed();
      });
      if (c.onlineCosmetics) {
         y = this.seeTextToggle(ctx, y, mx, my);
      }

      ctx.drawString(this.font, "Text", this.cx1, y + 4, -6511697, false);
      int kx = this.segment(ctx, this.cx1 + 70, y, Lang.t("Own text", "Eigener Text"), c.ttCustom, mx, my, () -> {
         cfg().ttCustom = true;
         this.fillTtField();
         this.ttChanged();
      });
      this.segment(ctx, kx, y, Lang.t("TikTok link", "TikTok-Link"), !c.ttCustom, mx, my, () -> {
         cfg().ttCustom = false;
         this.fillTtField();
         this.ttChanged();
      });
      y += 22;
      TikTokTag.Line line = TikTokTag.own();
      String prefix = line.prefix();
      int pw2 = this.font.width(prefix);
      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, Theme.FIELD);
      if (this.ttField.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 18, 1.0F);
      }

      if (!prefix.isEmpty()) {
         ctx.drawString(this.font, prefix, this.cx1 + 6, y + 5, -10525067, false);
      }

      this.ttField.setX(this.cx1 + 6 + pw2);
      this.ttField.setY(y + 5);
      int fieldW = Math.max(40, this.cx2 - this.cx1 - 12 - pw2);
      if (this.ttField.getWidth() != fieldW) {
         int cursor = this.ttField.getCursorPosition();
         this.ttField.setWidth(fieldW);
         this.ttField.moveCursorToStart(false);
         this.ttField.moveCursorTo(cursor, false);
      }

      if (this.ttMax != ttLimit()) {
         this.ttField.setMaxLength(this.ttMax = ttLimit());
      }

      this.ttField.visible = this.visible(y, y + 18);
      y += 24;
      if (c.ttCustom && c.ttText.length() > 40 && DiscordLink.known() && !DiscordLink.has(1)) {
         y = this.note(
               ctx,
               Lang.t(
                  "Only the first 40 characters are shown. A longer text needs a role on Astra's Discord.",
                  "Gezeigt werden nur die ersten 40 Zeichen. Für einen längeren Text brauchst du eine Rolle auf dem Discord von Astra."
               ),
               y - 2,
               -38037
            )
            + 2;
         y = this.discordButton(ctx, y, mx, my);
      }

      if (TikTokTag.roleNameInText()) {
         y = this.note(
               ctx,
               Lang.t(
                  "Names of roles you don't have (like Owner or Media) are censored. The real role stands directly above the name.",
                  "Namen von Rollen, die du nicht hast (wie Owner oder Media), werden zensiert. Die echte Rolle steht direkt über dem Namen."
               ),
               y - 2,
               -38037
            )
            + 2;
      }

      ctx.drawString(this.font, Lang.t("Font", "Schrift"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;

      for (TikTokTag.FontChoice f : TikTokTag.FONTS) {
         String name = Lang.t(f.en(), f.de());
         if (sx + this.font.width(name) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, name, c.ttFont.equals(f.id()), mx, my, () -> {
            cfg().ttFont = f.id();
            this.ttChanged();
         });
      }

      y += 22;
      ctx.drawString(this.font, Lang.t("Background", "Hintergrund"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;

      for (String bg : TikTokTag.BACKGROUNDS) {
         String name = TikTokTag.backgroundName(bg);
         if (sx + this.font.width(name) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, name, c.ttBackground.equals(bg), mx, my, () -> {
            cfg().ttBackground = bg;
            this.ttChanged();
         });
      }

      y += 24;
      Theme.smallText(
         ctx,
         this.font,
         c.ttCustom ? Lang.t("Color", "Farbe") : Lang.t("Color of your name part", "Farbe von deinem Teil"),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.ttColor, c.ttRainbow, mx, my, (col, rb) -> {
         cfg().ttColor = col | 0xFF000000;
         cfg().ttRainbow = rb;
         this.ttChanged();
      });
      if (media()) {
         if (!c.ttRainbow) {
            y = this.toggle(ctx, y, Lang.t("Gradient into a second color", "Farbverlauf in eine zweite Farbe"), c.ttGradient, mx, my, v -> {
               cfg().ttGradient = v;
               this.ttChanged();
            });
            if (c.ttGradient) {
               y = this.colorPicker(ctx, y + 1, w, BASIC_COLORS, c.ttColor2, false, false, mx, my, (col, rb) -> {
                  cfg().ttColor2 = col | 0xFF000000;
                  this.ttChanged();
               });
            }
         }

         y = this.toggle(ctx, y, Lang.t("Shimmer (a light runs over the text)", "Schimmern (ein Licht läuft über die Schrift)"), c.ttShimmer, mx, my, v -> {
            cfg().ttShimmer = v;
            this.ttChanged();
         }) + 2;
      }

      int halfW = (w - 6) / 2;
      this.slider(
         ctx, this.cx1, y, halfW, Lang.t("Size", "Größe") + ": " + Math.round(c.ttScale * 100.0F) + "%", (c.ttScale - 0.5F) / 1.5F, 1.0F, mx, my, v -> {
            cfg().ttScale = Math.round((0.5F + v * 1.5F) * 20.0F) / 20.0F;
            this.ttChanged();
         }, false
      );
      this.slider(
         ctx,
         this.cx1 + halfW + 6,
         y,
         halfW,
         Lang.t("Height", "Höhe") + ": " + (c.ttHeight > 0.0F ? "+" : "") + String.format(Locale.ROOT, "%.2f", c.ttHeight),
         (c.ttHeight + 0.5F) / 1.5F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().ttHeight = Math.round((-0.5F + v * 1.5F) * 20.0F) / 20.0F;
            this.ttChanged();
         },
         false
      );
      y += 26;
      List<String> rows = line.rows();
      int more = (rows.size() - 1) * ("pill".equals(c.ttBackground) ? 14 : 11);
      int boxH = 46 + more;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         int line1 = y + 10;
         TikTokTag.FontChoice f = line.fontChoice();
         if (f.families().isEmpty()) {
            for (int i = 0; i < rows.size(); i++) {
               String nm = rows.get(i);
               int lw = this.font.width(prefix + nm);
               int lx = this.cx1 + (w - lw) / 2;
               int ly = line1 + i * more;
               String sw0 = c.ttBackground;
               switch (sw0) {
                  case "dark":
                     ctx.fill(lx - 2, ly - 1, lx + lw + 2, ly + 9, 1073741824);
                     break;
                  case "pill":
                     Theme.round(ctx, lx - 6, ly - 2, lx + lw + 6, ly + 10, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F));
               }

               boolean shadow = "clean".equals(c.ttBackground) || "outline".equals(c.ttBackground);
               ctx.drawString(this.font, line.text(nm), lx, ly, -1, shadow);
            }
         } else {
            Identifier tex = TikTokTag.labelTexture();
            if (tex != null) {
               int tw = TikTokTag.labelWidth();
               int th = TikTokTag.labelHeight();
               int dh = 14 + more;
               int dw = Math.min(w - 8, Math.round((float)(dh * tw) / th));
               dh = Math.round((float)(dw * th) / tw);
               ctx.blit(
                  RenderPipelines.GUI_TEXTURED, tex, this.cx1 + (w - dw) / 2, line1 - 2, 0.0F, 0.0F, dw, dh, tw, th, tw, TikTokTag.labelTextureHeight()
               );
               TikTokTag.previewShine(ctx, this.cx1 + (w - dw) / 2, line1 - 2, dw, dh);
            }
         }

         String player = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getName().getString() : "Steve";
         int nw = this.font.width(player);
         int nx = this.cx1 + (w - nw) / 2;
         ctx.fill(nx - 2, y + 27 + more, nx + nw + 2, y + 37 + more, 1073741824);
         ctx.drawString(this.font, player, nx, y + 28 + more, -1, false);
      }

      return y + boxH + 6;
   }

   private int renderPocketPlayer(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("POCKET PLAYER", "MINI-SPIELER"), y, mx, my, "pocketOn", "pocketName", "pocketPose", "pocketLeft", "pocketSize");
      y = this.note(
         ctx,
         Lang.t(
            "A little player hangs on your hand, sits on your head, holds on to your arm or sits on your shoulder. Type any player name - it gets that player's skin (empty = your own). Others with the mod see it too.",
            "Ein kleiner Spieler hängt an deiner Hand, sitzt auf deinem Kopf, hält sich an deinem Arm fest oder sitzt auf deiner Schulter. Schreib einen Spielernamen - er bekommt den Skin von diesem Spieler (leer = dein eigener). Andere mit der Mod sehen ihn auch."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Show the pocket player", "Mini-Spieler anzeigen"), c.pocketOn, mx, my, v -> {
         cfg().pocketOn = v;
         this.changed();
      });
      Theme.smallText(ctx, this.font, Lang.t("SKIN OF", "SKIN VON"), this.cx1, y + 1, -10525067, 0.75F, false);
      y += 10;
      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, Theme.FIELD);
      if (this.pocketField.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 18, 1.0F);
      }

      this.pocketField.setX(this.cx1 + 6);
      this.pocketField.setY(y + 5);
      this.pocketField.setWidth(Math.max(40, w - 12));
      this.pocketField.visible = this.visible(y, y + 18);
      y += 21;
      int st = PocketPlayer.status();

      String stText = switch (st) {
         case 1 -> Lang.t("Loading skin ...", "Skin wird geladen ...");
         case 2 -> Lang.t("Skin found", "Skin gefunden");
         case 3 -> Lang.t("No skin found for this name - Minecraft's default skin", "Kein Skin zu diesem Namen - Minecrafts Standard-Skin");
         case 4 -> Lang.t("Only letters, numbers and _ (max. 16)", "Nur Buchstaben, Zahlen und _ (höchstens 16)");
         default -> Lang.t("Your own skin", "Dein eigener Skin");
      };
      Theme.smallText(ctx, this.font, stText, this.cx1, y, st == 2 ? -9508960 : (st >= 3 ? -680437 : -10525067), 0.75F, false);
      y += 11;
      String[] poses = new String[]{"hand", "head", "arm", "shoulder"};
      int sel = Arrays.asList(poses).indexOf(PocketPlayer.pose());
      y = this.choiceRow(
         ctx, y, List.of(Lang.t("Hand", "Hand"), Lang.t("Head", "Kopf"), Lang.t("Arm", "Arm"), Lang.t("Shoulder", "Schulter")), sel, mx, my, i -> {
            cfg().pocketPose = poses[i];
            this.changed();
         }
      );
      if (!"head".equals(c.pocketPose)) {
         y = this.choiceRow(ctx, y, List.of(Lang.t("Right", "Rechts"), Lang.t("Left", "Links")), c.pocketLeft ? 1 : 0, mx, my, i -> {
            cfg().pocketLeft = i == 1;
            this.changed();
         });
      }

      float range = 0.3F;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Size: ", "Größe: ") + Math.round(c.pocketSize / 0.32F * 100.0F) + "%",
         (c.pocketSize - 0.2F) / range,
         1.0F,
         mx,
         my,
         v -> {
            cfg().pocketSize = 0.2F + Math.round(v * range * 100.0F) / 100.0F;
            this.changed();
         },
         false
      );
      y += 26;
      if (!c.cosmeticsOn) {
         y = this.note(
            ctx, Lang.t("Cosmetics are off - turn them on under \"Cosmetics\".", "Cosmetics sind aus - schalte sie unter \"Cosmetics\" an."), y, -680437
         );
      }

      y += 4;
      boolean head = "head".equals(PocketPlayer.pose());
      float sign = c.pocketLeft ? 1.0F : -1.0F;
      float sway = (float)Math.sin(Util.getMillis() / 1400.0) * 12.0F;
      float yawA = pocketYawForTest != null ? 25.0F * sign : 25.0F * sign + sway;
      float yawB = pocketYawForTest != null ? pocketYawForTest : (head ? 150.0F : 75.0F * sign) + sway;
      String ids = (head ? "^" : "") + (c.pocketOn ? "#pocket" : "");
      int figH = 200;
      int gap = 10;
      int figW = Math.min(150, (w - gap) / 2);
      int fx = this.cx1 + (w - 2 * figW - gap) / 2;
      return this.preview(y, figH, top -> {
         StylePreviews.cosmeticPreview(ctx, fx, top, figW, figH, ids, yawA);
         StylePreviews.cosmeticPreview(ctx, fx + figW + gap, top, figW, figH, ids, yawB);
         return top + figH;
      });
   }

   private int renderNick(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("OWN NAME", "EIGENER NAME"), y, mx, my, "ownNametag", "nickOn", "nickName");
      y = this.toggle(ctx, y, Lang.t("See my own nametag above my head (F5)", "Meinen eigenen Namen über dem Kopf sehen (F5)"), c.ownNametag, mx, my, v -> {
         cfg().ownNametag = v;
         this.changed();
      });
      y += 4;
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Change your name - ONLY YOU see it (nametag, chat, tab list). Others still see your real name.",
            "Namen ändern - NUR DU siehst ihn (Namensschild, Chat, Tab-Liste). Alle anderen sehen weiter deinen echten Namen."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      y = this.toggle(ctx, y, Lang.t("Show me with another name", "Mich mit anderem Namen anzeigen"), c.nickOn, mx, my, v -> {
         cfg().nickOn = v;
         this.changed();
      });
      Theme.round(ctx, this.cx1, y, this.cx2, y + 18, Theme.FIELD);
      if (this.nickField.isFocused()) {
         Theme.accentOutline(ctx, this.cx1, y, this.cx2, y + 18, 1.0F);
      }

      this.nickField.setX(this.cx1 + 6);
      this.nickField.setY(y + 5);
      this.nickField.setWidth(Math.max(40, w - 12));
      this.nickField.visible = this.visible(y, y + 18);
      y += 24;
      String real = this.minecraft != null ? this.minecraft.getUser().getName() : "Steve";
      String shown = c.nickOn && !c.nickName.isBlank() ? c.nickName.trim() : real;
      int boxH = 30;
      if (this.visible(y, y + boxH)) {
         Theme.round(ctx, this.cx1, y, this.cx2, y + boxH, Theme.withAlpha(-16777216, 0.25F));
         Theme.smallText(ctx, this.font, Lang.t("Others see", "Andere sehen"), this.cx1 + 8, y + 5, -10525067, 0.75F, false);
         Theme.smallText(ctx, this.font, Lang.t("You see", "Du siehst"), this.cx1 + w / 2 + 8, y + 5, -10525067, 0.75F, false);
         ctx.drawString(this.font, Nick.raw(real), this.cx1 + 8, y + 16, -1, false);
         ctx.drawString(this.font, shown, this.cx1 + w / 2 + 8, y + 16, Theme.ACCENT_SOFT, false);
      }

      return y + boxH + 6;
   }

   private int renderSpotify(GuiGraphics ctx, int y, int mx, int my) {
      MediaHud.peek();

      return switch (spotifyPage) {
         case 1 -> this.renderSpotifyHud(ctx, y, mx, my);
         case 2 -> this.renderLyricsLook(ctx, y, mx, my);
         case 3 -> this.renderLyricsEditor(ctx, y, mx, my);
         case 4 -> this.renderSpotifyKeys(ctx, y, mx, my);
         case 5 -> this.renderLyricsBar(ctx, y, mx, my);
         default -> this.renderSpotifyGeneral(ctx, y, mx, my);
      };
   }

   private int spotifyTabs(GuiGraphics ctx, int y, int mx, int my) {
      String[][] pages = new String[][]{
         {"General", "Allgemein"},
         {"Spotify HUD", "Spotify HUD"},
         {"Floating Lyrics", "Floating Lyrics"},
         {"Lyrics bar", "Lyrics-Leiste"},
         {"Editor", "Editor"},
         {"Controls", "Tasten"}
      };
      int[] ids = new int[]{0, 1, 2, 5, 3, 4};
      int sx = this.cx1;

      for (int i = 0; i < pages.length; i++) {
         int page = ids[i];
         String label = Lang.t(pages[i][0], pages[i][1]);
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, spotifyPage == page, mx, my, () -> spotifyPage = page) + 2;
      }

      return y + 24;
   }

   private int renderSpotifyGeneral(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("SPOTIFY & LYRICS", "SPOTIFY & LYRICS"), y, mx, my, "mediaOn", "lyricsOn", "mediaOnlySpotify", "lyricsOffset");
      y = this.spotifyTabs(ctx, y, mx, my);
      y = this.note(
         ctx,
         Lang.t(
            "Two parts, each on/off: the Spotify HUD (2D on your screen) and the Floating Lyrics (song text as 3D letters in the world).",
            "Zwei Teile, einzeln an/aus: das Spotify HUD (2D auf dem Bildschirm) und die Floating Lyrics (Songtext als 3D-Schrift in der Welt)."
         ),
         y,
         -10525067
      );
      if (!MediaSession.supported()) {
         Theme.smallText(ctx, this.font, Lang.t("Only works on Windows.", "Geht nur unter Windows."), this.cx1, y, -38037, 0.75F, false);
         y += 11;
      }

      y = this.toggle(ctx, y, Lang.t("Spotify HUD (on screen)", "Spotify HUD (auf dem Bildschirm)"), c.mediaOn, mx, my, v -> {
         cfg().mediaOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Lyrics (text in the world and bar at the top)", "Lyrics (Text in der Welt und Leiste oben)"), c.lyricsOn, mx, my, v -> {
         cfg().lyricsOn = v;
         this.changed();
      });
      MediaSession.Track now = MediaSession.chosen();
      String nowText = now == null
         ? Lang.t("Nothing is playing right now - start a song in Spotify.", "Gerade läuft nichts - starte einen Song in Spotify.")
         : Lang.t("Now: ", "Gerade: ") + now.title() + (now.artist().isBlank() ? "" : " – " + now.artist()) + "   (" + now.appName() + ")";
      Theme.smallText(
         ctx,
         this.font,
         Theme.ellipsize(this.font, nowText, Math.round(w / 0.75F)),
         this.cx1,
         y,
         now == null ? -10525067 : Theme.ACCENT_SOFT,
         0.75F,
         false
      );
      y += 11;
      if (now != null) {
         Lyrics.Status st = Lyrics.status();

         String lyrics = switch (st) {
            case SYNCED -> Lang.t("Lyrics: found (", "Lyrics: gefunden (") + Lyrics.lines().size() + Lang.t(" lines)", " Zeilen)");
            case LOADING -> Lang.t("Lyrics: searching …", "Lyrics: werden gesucht …");
            case INSTRUMENTAL -> Lang.t("Lyrics: instrumental song", "Lyrics: Song ohne Gesang");
            case PLAIN_ONLY -> Lang.t("Lyrics: only without timing - not shown", "Lyrics: nur ohne Zeiten - werden nicht gezeigt");
            case NOT_FOUND -> Lang.t("Lyrics: none found for this song", "Lyrics: zu diesem Song keine gefunden");
            case ERROR -> Lang.t("Lyrics: lrclib.net not reachable (tries again)", "Lyrics: lrclib.net nicht erreichbar (versucht es nochmal)");
            default -> Lang.t("Lyrics: off", "Lyrics: aus");
         };
         Theme.smallText(ctx, this.font, lyrics, this.cx1, y, st == Lyrics.Status.SYNCED ? Theme.ACCENT_SOFT : -10525067, 0.75F, false);
         y += 11;
      }

      y += 3;
      y = this.toggle(
         ctx,
         y,
         Lang.t("Only Spotify (ignore browser and other players)", "Nur Spotify (Browser und andere Player ignorieren)"),
         c.mediaOnlySpotify,
         mx,
         my,
         v -> {
            cfg().mediaOnlySpotify = v;
            this.changed();
         }
      );
      String off = (c.lyricsOffset >= 0.0F ? "+" : "") + String.format(Locale.ROOT, "%.1f", c.lyricsOffset) + " s";
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Lyrics timing (+ = earlier): ", "Lyrics-Timing (+ = früher): ") + off,
         (c.lyricsOffset + 3.0F) / 6.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().lyricsOffset = Math.round((v * 6.0F - 3.0F) * 10.0F) / 10.0F;
            this.changed();
         },
         false
      );
      y += 22;
      y = this.note(
         ctx,
         Lang.t(
            "Lyrics come from lrclib.net (free, no account). Only song name, artist, album and length are sent. Found lyrics are saved on your PC. Without timing the mod shows nothing - lyrics are never made up.",
            "Lyrics kommen von lrclib.net (kostenlos, ohne Konto). Geschickt werden nur Songname, Künstler, Album und Länge. Gefundene Lyrics werden auf deinem PC gespeichert. Ohne Zeitangaben zeigt die Mod nichts - Lyrics werden nie erfunden."
         ),
         y,
         -10525067
      );
      this.button(ctx, this.cx1, y, 170, 16, Lang.t("Delete saved lyrics", "Gespeicherte Lyrics löschen"), false, mx, my, () -> {
         Lyrics.clearCache();
         this.showToast(Lang.t("Saved lyrics deleted", "Gespeicherte Lyrics gelöscht"));
      });
      return y + 22;
   }

   private int renderSpotifyHud(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         "SPOTIFY HUD",
         y,
         mx,
         my,
         "mediaOn",
         "mediaStyle",
         "mediaShowCover",
         "mediaShowTitle",
         "mediaShowArtist",
         "mediaShowProgress",
         "mediaShowTime",
         "mediaShowApp",
         "mediaShowState",
         "mediaColor",
         "mediaRainbow",
         "mediaCoverColor",
         "mediaTextColor",
         "mediaBackground",
         "mediaOpacity",
         "mediaScale",
         "mediaX",
         "mediaY",
         "mediaHidePaused",
         "mediaScroll"
      );
      y = this.spotifyTabs(ctx, y, mx, my);
      y = this.toggle(ctx, y, Lang.t("Show on screen", "Auf dem Bildschirm anzeigen"), c.mediaOn, mx, my, v -> {
         cfg().mediaOn = v;
         this.changed();
      });
      MediaSession.Track now = MediaSession.chosen();
      int[] base = MediaHud.baseSize();
      int boxH = Math.max(50, Math.min(120, Math.round(base[1] * c.mediaScale) + 18));
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         float s = Math.min(c.mediaScale, Math.min((w - 12.0F) / base[0], (boxH - 16.0F) / base[1]));
         int dw = Math.round(base[0] * s);
         int dh = Math.round(base[1] * s);
         MediaHud.draw(ctx, now == null ? MediaHud.sample() : now, this.cx1 + (w - dw) / 2, y + 12 + (boxH - 12 - dh) / 2, s, now != null);
      }

      y += boxH + 6;
      this.button(
         ctx,
         this.cx1,
         y,
         150,
         16,
         Lang.t("Move & resize …", "Verschieben & Größe …"),
         true,
         mx,
         my,
         () -> this.minecraft.setScreen(new MediaHudScreen(this))
      );
      int px2 = this.cx1 + 156;
      String[] corners = new String[]{"↖", "↗", "↙", "↘"};
      float[][] spots = new float[][]{{0.01F, 0.02F}, {0.99F, 0.02F}, {0.01F, 0.98F}, {0.99F, 0.98F}};

      for (int i = 0; i < corners.length; i++) {
         float[] spot = spots[i];
         boolean at = Math.abs(c.mediaX - spot[0]) < 0.005F && Math.abs(c.mediaY - spot[1]) < 0.005F;
         px2 = this.segment(ctx, px2, y, corners[i], at, mx, my, () -> {
            cfg().mediaX = spot[0];
            cfg().mediaY = spot[1];
            this.changed();
         });
      }

      y += 22;
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Size", "Größe") + ": " + Math.round(c.mediaScale * 100.0F) + "%", (c.mediaScale - 0.5F) / 2.0F, 1.0F, mx, my, v -> {
            cfg().mediaScale = Math.round((0.5F + v * 2.0F) * 20.0F) / 20.0F;
            this.changed();
         }, false
      );
      y += 22;
      ctx.drawString(this.font, Lang.t("Style", "Stil"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;
      String[][] styles = new String[][]{{"card", "Card", "Karte"}, {"compact", "Compact", "Kompakt"}, {"cover", "Big cover", "Großes Cover"}};

      for (String[] st : styles) {
         sx = this.segment(ctx, sx, y, Lang.t(st[1], st[2]), c.mediaStyle.equals(st[0]), mx, my, () -> {
            cfg().mediaStyle = st[0];
            this.changed();
         });
      }

      y += 22;
      ctx.drawString(this.font, Lang.t("Show", "Zeigen"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;
      String[][] parts = new String[][]{
         {"mediaShowCover", "Cover", "Cover"},
         {"mediaShowTitle", "Song", "Song"},
         {"mediaShowArtist", "Artist", "Künstler"},
         {"mediaShowProgress", "Bar", "Balken"},
         {"mediaShowTime", "Time", "Zeit"},
         {"mediaShowState", "Play/Pause", "Play/Pause"},
         {"mediaShowApp", "Player name", "Player-Name"}
      };

      for (String[] part : parts) {
         boolean on = this.mediaFlag(part[0]);
         String label = (on ? "✔ " : "") + Lang.t(part[1], part[2]);
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, on, mx, my, () -> {
            this.setMediaFlag(part[0], !this.mediaFlag(part[0]));
            this.changed();
         });
      }

      y += 24;
      Theme.smallText(ctx, this.font, Lang.t("Color of the bar and line", "Farbe von Balken und Strich"), this.cx1, y, -10525067, 0.75F, false);
      y += 11;
      y = this.toggle(
         ctx, y, Lang.t("Take the color from the cover (fits every song)", "Farbe vom Cover nehmen (passt zu jedem Song)"), c.mediaCoverColor, mx, my, v -> {
            cfg().mediaCoverColor = v;
            this.changed();
         }
      );
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.mediaColor, c.mediaRainbow, mx, my, (col, rb) -> {
         cfg().mediaColor = col | 0xFF000000;
         cfg().mediaRainbow = rb;
         cfg().mediaCoverColor = false;
         this.changed();
      });
      Theme.smallText(ctx, this.font, Lang.t("Text color", "Textfarbe"), this.cx1, y, -10525067, 0.75F, false);
      y += 11;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.mediaTextColor, false, false, mx, my, (col, rb) -> {
         cfg().mediaTextColor = col | 0xFF000000;
         this.changed();
      });
      ctx.drawString(this.font, Lang.t("Background", "Hintergrund"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;
      String[][] bgs = new String[][]{{"dark", "Dark", "Dunkel"}, {"glass", "Glass", "Glas"}, {"color", "Color", "Farbe"}, {"none", "None", "Keiner"}};

      for (String[] bg : bgs) {
         sx = this.segment(ctx, sx, y, Lang.t(bg[1], bg[2]), c.mediaBackground.equals(bg[0]), mx, my, () -> {
            cfg().mediaBackground = bg[0];
            this.changed();
         });
      }

      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Background opacity", "Hintergrund-Deckkraft"), c.mediaOpacity, mx, my, v -> {
         cfg().mediaOpacity = Math.round(v * 100.0F) / 100.0F;
         this.changed();
      });
      y += 24;
      y = this.toggle(ctx, y, Lang.t("Hide when paused", "Bei Pause ausblenden"), c.mediaHidePaused, mx, my, v -> {
         cfg().mediaHidePaused = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Long names scroll", "Lange Namen laufen durch"), c.mediaScroll, mx, my, v -> {
         cfg().mediaScroll = v;
         this.changed();
      });
      return y + 4;
   }

   private int renderLyricsBar(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("LYRICS BAR", "LYRICS-LEISTE"),
         y,
         mx,
         my,
         "lyricsBar",
         "lyricsBarX",
         "lyricsBarY",
         "lyricsBarScale",
         "lyricsBarWidth",
         "lyricsBarColor",
         "lyricsBarRainbow",
         "lyricsBarCoverColor",
         "lyricsBarTextColor",
         "lyricsBarBackground",
         "lyricsBarOpacity",
         "lyricsBarStripe",
         "lyricsBarLine",
         "lyricsBarUnderline"
      );
      y = this.spotifyTabs(ctx, y, mx, my);
      y = this.toggle(ctx, y, Lang.t("Show the bar", "Leiste anzeigen"), c.lyricsBar, mx, my, v -> {
         cfg().lyricsBar = v;
         this.changed();
      });
      int boxH = 56;
      if (this.visible(y, y + boxH)) {
         ctx.fillGradient(this.cx1, y, this.cx2, y + boxH, -10778928, -12686546);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1, 0.75F, true);
         float s = Math.min(c.lyricsBarScale, Math.min((w - 12.0F) / c.lyricsBarWidth, 2.125F));
         LyricsBar.drawPreview(ctx, this.cx1 + (w - Math.round(c.lyricsBarWidth * s)) / 2, y + 12 + (boxH - 12 - Math.round(16.0F * s)) / 2, s);
      }

      y += boxH + 6;
      this.button(
         ctx,
         this.cx1,
         y,
         150,
         16,
         Lang.t("Move & resize …", "Verschieben & Größe …"),
         true,
         mx,
         my,
         () -> this.minecraft.setScreen(new MediaHudScreen(this, MediaHudScreen.LYRICS_BAR))
      );
      int px2 = this.cx1 + 156;
      String[] spotLabels = new String[]{"↑", "↖", "↗", "↙", "↘", "↓"};
      float[][] spots = new float[][]{{0.5F, 0.0F}, {0.01F, 0.0F}, {0.99F, 0.0F}, {0.01F, 0.98F}, {0.99F, 0.98F}, {0.5F, 0.84F}};

      for (int i = 0; i < spotLabels.length; i++) {
         float[] spot = spots[i];
         boolean at = Math.abs(c.lyricsBarX - spot[0]) < 0.005F && Math.abs(c.lyricsBarY - spot[1]) < 0.005F;
         px2 = this.segment(ctx, px2, y, spotLabels[i], at, mx, my, () -> {
            cfg().lyricsBarX = spot[0];
            cfg().lyricsBarY = spot[1];
            this.changed();
         });
      }

      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Size", "Größe") + ": " + Math.round(c.lyricsBarScale * 100.0F) + "%",
         (c.lyricsBarScale - 0.5F) / 2.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().lyricsBarScale = Math.round((0.5F + v * 2.0F) * 20.0F) / 20.0F;
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Width", "Breite") + ": " + c.lyricsBarWidth, (c.lyricsBarWidth - 160.0F) / 260.0F, 1.0F, mx, my, v -> {
         cfg().lyricsBarWidth = 160 + Math.round(v * 26.0F) * 10;
         this.changed();
      }, false);
      y += 22;
      ctx.drawString(this.font, Lang.t("Show", "Zeigen"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;
      sx = this.segment(ctx, sx, y, (c.lyricsBarStripe ? "✔ " : "") + Lang.t("Stripe", "Streifen"), c.lyricsBarStripe, mx, my, () -> {
         cfg().lyricsBarStripe = !cfg().lyricsBarStripe;
         this.changed();
      });
      sx = this.segment(ctx, sx, y, (c.lyricsBarLine ? "✔ " : "") + Lang.t("Progress line", "Fortschritts-Linie"), c.lyricsBarLine, mx, my, () -> {
         cfg().lyricsBarLine = !cfg().lyricsBarLine;
         this.changed();
      });
      this.segment(ctx, sx, y, (c.lyricsBarUnderline ? "✔ " : "") + Lang.t("Underline", "Unterstrich"), c.lyricsBarUnderline, mx, my, () -> {
         cfg().lyricsBarUnderline = !cfg().lyricsBarUnderline;
         this.changed();
      });
      y += 24;
      Theme.smallText(
         ctx, this.font, Lang.t("Color of the sung word and line", "Farbe von gesungenem Wort und Linie"), this.cx1, y, -10525067, 0.75F, false
      );
      y += 11;
      y = this.toggle(
         ctx,
         y,
         Lang.t("Take the color from the cover (fits every song)", "Farbe vom Cover nehmen (passt zu jedem Song)"),
         c.lyricsBarCoverColor,
         mx,
         my,
         v -> {
            cfg().lyricsBarCoverColor = v;
            this.changed();
         }
      );
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.lyricsBarColor, c.lyricsBarRainbow, mx, my, (col, rb) -> {
         cfg().lyricsBarColor = col | 0xFF000000;
         cfg().lyricsBarRainbow = rb;
         cfg().lyricsBarCoverColor = false;
         this.changed();
      });
      Theme.smallText(ctx, this.font, Lang.t("Text color", "Textfarbe"), this.cx1, y, -10525067, 0.75F, false);
      y += 11;
      y = this.colorPicker(ctx, y, w, BASIC_COLORS, c.lyricsBarTextColor, false, false, mx, my, (col, rb) -> {
         cfg().lyricsBarTextColor = col | 0xFF000000;
         this.changed();
      });
      ctx.drawString(this.font, Lang.t("Style", "Stil"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;
      String[][] looks = new String[][]{
         {"menu", "Like the menu", "Wie das Menü"},
         {"modern", "Modern", "Modern"},
         {"glass", "Glass", "Glas"},
         {"flat", "Flat", "Flach"},
         {"color", "Color", "Farbe"},
         {"none", "None", "Keiner"}
      };

      for (String[] look : looks) {
         String label = Lang.t(look[1], look[2]);
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, c.lyricsBarBackground.equals(look[0]), mx, my, () -> {
            cfg().lyricsBarBackground = look[0];
            this.changed();
         });
      }

      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Background opacity", "Hintergrund-Deckkraft"), c.lyricsBarOpacity, mx, my, v -> {
         cfg().lyricsBarOpacity = Math.round(v * 100.0F) / 100.0F;
         this.changed();
      });
      return y + 24;
   }

   private int renderLyricsLook(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         "FLOATING LYRICS",
         y,
         mx,
         my,
         "lyricsOn",
         "lyricsColors",
         "lyricsFont",
         "lyricsGlow",
         "lyricsShadow",
         "lyricsOutline",
         "lyricsOpacity",
         "lyricsPast",
         "lyricsNext",
         "lyricsOthersAlpha",
         "lyricsAnimation",
         "lyricsHidePaused",
         "lyricsWords",
         "lyricsWordFont",
         "lyricsBar",
         "lyricsWorld",
         "lyricsFade"
      );
      y = this.spotifyTabs(ctx, y, mx, my);
      y = this.toggle(ctx, y, Lang.t("Lyrics on", "Lyrics an"), c.lyricsOn, mx, my, v -> {
         cfg().lyricsOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Text in the world", "Text in der Welt"), c.lyricsWorld, mx, my, v -> {
         cfg().lyricsWorld = v;
         this.changed();
      });
      y = this.toggle(
         ctx, y, Lang.t("Lyrics bar at the top (sung word highlighted)", "Lyrics-Leiste oben (gesungenes Wort markiert)"), c.lyricsBar, mx, my, v -> {
            cfg().lyricsBar = v;
            this.changed();
         }
      );
      int boxH = 96;
      if (this.visible(y, y + boxH)) {
         FloatingLyrics.drawPreview(ctx, this.cx1, y, this.cx2, y + boxH);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -1056964609, 0.75F, true);
      }

      y += boxH + 6;
      ctx.drawString(this.font, Lang.t("Style", "Stil"), this.cx1, y + 4, -6511697, false);
      int wx = this.segment(ctx, this.cx1 + 70, y, Lang.t("Word by word (neon)", "Wort für Wort (Neon)"), c.lyricsWords, mx, my, () -> {
         cfg().lyricsWords = true;
         this.changed();
      });
      this.segment(ctx, wx, y, Lang.t("Whole lines", "Ganze Zeilen"), !c.lyricsWords, mx, my, () -> {
         cfg().lyricsWords = false;
         this.changed();
      });
      y += 22;
      if (c.lyricsWords) {
         y = this.note(
            ctx,
            Lang.t(
               "Every word pops up when it is sung. Where the words stand: \"Moves\" on the Editor page.",
               "Jedes Wort ploppt auf, wenn es gesungen wird. Wo die Wörter stehen: \"Bewegt sich\" auf der Seite Editor."
            ),
            y,
            -10525067
         );
         ctx.drawString(this.font, Lang.t("Word font", "Wort-Schrift"), this.cx1, y + 4, -6511697, false);
         int fx = this.cx1 + 70;
         String[][] fonts = new String[][]{
            {"auto", "Auto (sky curvy, walls CAPS)", "Auto (Himmel geschwungen, Wände GROSS)"}, {"script", "Curvy", "Geschwungen"}, {"caps", "CAPS", "GROSS"}
         };

         for (String[] f : fonts) {
            String label = Lang.t(f[1], f[2]);
            if (fx + this.font.width(label) + 14 > this.cx2) {
               fx = this.cx1 + 70;
               y += 20;
            }

            fx = this.segment(ctx, fx, y, label, c.lyricsWordFont.equals(f[0]), mx, my, () -> {
               cfg().lyricsWordFont = f[0];
               this.changed();
            });
         }

         y += 22;
      }

      if (c.lyricsWords || "wall".equals(c.lyricsFollow)) {
         String fade = c.lyricsFade <= 0.0F ? Lang.t("at once", "sofort") : String.format(Locale.ROOT, "%.1f s", c.lyricsFade);
         this.slider(
            ctx, this.cx1, y, w, Lang.t("Old lyrics disappear after: ", "Alte Lyrics verschwinden nach: ") + fade, c.lyricsFade / 8.0F, 1.0F, mx, my, v -> {
               cfg().lyricsFade = Math.round(v * 80.0F) / 10.0F;
               this.changed();
            }, false
         );
         y += 22;
      }

      ctx.drawString(this.font, Lang.t("Colors", "Farben"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;

      for (FloatingLyrics.Palette p : FloatingLyrics.PALETTES) {
         String label = Lang.t(p.en(), p.de());
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, c.lyricsColors.equals(p.id()), mx, my, () -> {
            cfg().lyricsColors = p.id();
            this.changed();
         });
      }

      y += 22;
      ctx.drawString(this.font, Lang.t("Font", "Schrift"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;

      for (TikTokTag.FontChoice f : TikTokTag.FONTS) {
         if (!f.families().isEmpty()) {
            String label = Lang.t(f.en(), f.de());
            if (sx + this.font.width(label) + 14 > this.cx2) {
               sx = this.cx1 + 70;
               y += 20;
            }

            sx = this.segment(ctx, sx, y, label, c.lyricsFont.equals(f.id()), mx, my, () -> {
               cfg().lyricsFont = f.id();
               this.changed();
            });
         }
      }

      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Glow", "Leuchten"), c.lyricsGlow, mx, my, v -> {
         cfg().lyricsGlow = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Opacity", "Deckkraft"), c.lyricsOpacity, mx, my, v -> {
         cfg().lyricsOpacity = Math.max(0.1F, Math.round(v * 20.0F) / 20.0F);
         this.changed();
      });
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Shadow", "Schatten"), c.lyricsShadow, mx, my, v -> {
         cfg().lyricsShadow = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Dark outline", "Dunkler Umriss"), c.lyricsOutline, mx, my, v -> {
         cfg().lyricsOutline = v;
         this.changed();
      });
      ctx.drawString(this.font, Lang.t("Lines before", "Zeilen davor"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 90;

      for (int n = 0; n <= 3; n++) {
         final int nn = n;
         sx = this.segment(ctx, sx, y, String.valueOf(n), c.lyricsPast == n, mx, my, () -> {
            cfg().lyricsPast = nn;
            this.changed();
         });
      }

      y += 20;
      ctx.drawString(this.font, Lang.t("Lines after", "Zeilen danach"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 90;

      for (int n = 0; n <= 3; n++) {
         int count = n;
         sx = this.segment(ctx, sx, y, String.valueOf(n), c.lyricsNext == n, mx, my, () -> {
            cfg().lyricsNext = count;
            this.changed();
         });
      }

      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Other lines visible", "Andere Zeilen sichtbar"), c.lyricsOthersAlpha, mx, my, v -> {
         cfg().lyricsOthersAlpha = Math.round(v * 20.0F) / 20.0F;
         this.changed();
      });
      y += 22;
      ctx.drawString(this.font, Lang.t("Animation", "Animation"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;
      String[][] anims = new String[][]{{"slide", "Glide", "Gleiten"}, {"fade", "Fade", "Einblenden"}, {"pop", "Pop", "Pop"}, {"none", "None", "Keine"}};

      for (String[] a : anims) {
         sx = this.segment(ctx, sx, y, Lang.t(a[1], a[2]), c.lyricsAnimation.equals(a[0]), mx, my, () -> {
            cfg().lyricsAnimation = a[0];
            this.changed();
         });
      }

      y += 24;
      y = this.toggle(
         ctx, y, Lang.t("Karaoke: the line lights up while it is sung", "Karaoke: die Zeile leuchtet beim Singen auf"), c.lyricsKaraoke, mx, my, v -> {
            cfg().lyricsKaraoke = v;
            this.changed();
         }
      );
      y = this.toggle(ctx, y, Lang.t("Hide when paused", "Bei Pause ausblenden"), c.lyricsHidePaused, mx, my, v -> {
         cfg().lyricsHidePaused = v;
         this.changed();
      });
      return y + 4;
   }

   private int renderLyricsEditor(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(
         ctx,
         Lang.t("LYRICS POSITION", "LYRICS-POSITION"),
         y,
         mx,
         my,
         "lyricsYaw",
         "lyricsPitch",
         "lyricsDistance",
         "lyricsSize",
         "lyricsFollow",
         "lyricsWorldYaw",
         "lyricsThroughBlocks"
      );
      y = this.spotifyTabs(ctx, y, mx, my);
      this.button(ctx, this.cx1, y, Math.min(w, 220), 18, Lang.t("Move in the game …", "Im Spiel verschieben …"), true, mx, my, () -> {
         if (this.minecraft.level == null) {
            this.showToast(Lang.t("Join a world first", "Erst in eine Welt gehen"));
         } else {
            this.minecraft.setScreen(new LyricsEditorScreen(this));
         }
      });
      y += 22;
      y = this.note(
         ctx,
         Lang.t(
            "In the editor: drag = move, mouse wheel = size, Shift + wheel = distance.",
            "Im Editor: ziehen = verschieben, Mausrad = Größe, Shift + Mausrad = Abstand."
         ),
         y,
         -10525067
      );
      ctx.drawString(this.font, Lang.t("Presets", "Vorlagen"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;
      Object[][] presets = new Object[][]{
         {"Sky", "Himmel", 0.0F, 22.0F, 28.0F},
         {"Horizon", "Horizont", 0.0F, 4.0F, 36.0F},
         {"In front of you", "Vor dir", 0.0F, -4.0F, 7.0F},
         {"Top left", "Oben links", -32.0F, 20.0F, 26.0F},
         {"Top right", "Oben rechts", 32.0F, 20.0F, 26.0F}
      };

      for (Object[] p : presets) {
         String label = Lang.t((String)p[0], (String)p[1]);
         boolean at = Math.abs(c.lyricsYaw - (Float)p[2]) < 0.5F
            && Math.abs(c.lyricsPitch - (Float)p[3]) < 0.5F
            && Math.abs(c.lyricsDistance - (Float)p[4]) < 0.5F;
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, at, mx, my, () -> {
            cfg().lyricsYaw = (Float)p[2];
            cfg().lyricsPitch = (Float)p[3];
            cfg().lyricsDistance = (Float)p[4];
            this.changed();
         });
      }

      y += 24;
      ctx.drawString(this.font, Lang.t("Moves", "Bewegt sich"), this.cx1, y + 4, -6511697, false);
      sx = this.cx1 + 70;
      String[][] follow = new String[][]{
         {"smooth", "Follows your view softly", "Folgt deinem Blick weich"},
         {"camera", "Fixed to the camera", "Fest an der Kamera"},
         {"world", "Fixed direction", "Feste Himmelsrichtung"},
         {"wall", "On walls & mountains (scattered)", "Auf Wänden & Bergen (verteilt)"}
      };

      for (String[] f : follow) {
         String label = Lang.t(f[1], f[2]);
         if (sx + this.font.width(label) + 14 > this.cx2) {
            sx = this.cx1 + 70;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, label, c.lyricsFollow.equals(f[0]), mx, my, () -> {
            cfg().lyricsFollow = f[0];
            if ("world".equals(f[0]) && this.minecraft.player != null) {
               cfg().lyricsWorldYaw = this.minecraft.player.getYRot();
            }

            this.changed();
         });
      }

      y += 24;
      if ("wall".equals(c.lyricsFollow)) {
         y = this.note(
            ctx,
            Lang.t(
               "Every new line lands somewhere else - on the wall or mountain you look at, otherwise in the air - slightly tilted. Old lines stay a few seconds and fade, so you often see several at once. Size: slider below.",
               "Jede neue Zeile landet woanders - auf der Wand oder dem Berg, auf den du schaust, sonst in der Luft - leicht schräg. Alte Zeilen bleiben ein paar Sekunden und verblassen, so siehst du oft mehrere auf einmal. Größe: Regler unten."
            ),
            y,
            -10525067
         );
         int fx = this.cx1;
         fx = this.segment(ctx, fx, y, Lang.t("Fixed (walls, mountains, sky)", "Fest (Wände, Berge, Himmel)"), c.lyricsWallFixed, mx, my, () -> {
            cfg().lyricsWallFixed = true;
            this.changed();
         });
         this.segment(ctx, fx, y, Lang.t("Follows you", "Folgt dir"), !c.lyricsWallFixed, mx, my, () -> {
            cfg().lyricsWallFixed = false;
            this.changed();
         });
         y += 20;
         String key = MediaHud.keyLyricsFix() == null ? "K" : MediaHud.keyLyricsFix().getTranslatedKeyMessage().getString();
         y = this.note(
            ctx,
            Lang.t(
               "Switch in the game with the key [" + key + "] (change it under Keys).",
               "Im Spiel umschalten mit der Taste [" + key + "] (änderbar unter Tasten)."
            ),
            y,
            -10525067
         );
         y = this.toggle(ctx, y, Lang.t("Light glow on the wall", "Lichtschein auf der Wand"), c.lyricsWallLight, mx, my, v -> {
            cfg().lyricsWallLight = v;
            this.changed();
         });
      }

      if ("world".equals(c.lyricsFollow)) {
         this.button(ctx, this.cx1, y, Math.min(w, 220), 16, Lang.t("Fix here (where you look)", "Hier festmachen (wo du hinschaust)"), false, mx, my, () -> {
            if (this.minecraft.player == null) {
               this.showToast(Lang.t("Join a world first", "Erst in eine Welt gehen"));
            } else {
               cfg().lyricsWorldYaw = this.minecraft.player.getYRot();
               cfg().lyricsYaw = 0.0F;
               this.changed();
               this.showToast(Lang.t("Lyrics fixed in this direction", "Lyrics in diese Richtung festgemacht"));
            }
         });
         y += 22;
      }

      this.slider(ctx, this.cx1, y, w, Lang.t("Side: ", "Seite: ") + Math.round(c.lyricsYaw) + "°", (c.lyricsYaw + 80.0F) / 160.0F, 1.0F, mx, my, v -> {
         cfg().lyricsYaw = Math.round(v * 160.0F - 80.0F);
         this.changed();
      }, false);
      y += 22;
      this.slider(ctx, this.cx1, y, w, Lang.t("Height: ", "Höhe: ") + Math.round(c.lyricsPitch) + "°", (c.lyricsPitch + 40.0F) / 110.0F, 1.0F, mx, my, v -> {
         cfg().lyricsPitch = Math.round(v * 110.0F - 40.0F);
         this.changed();
      }, false);
      y += 22;
      this.slider(
         ctx,
         this.cx1,
         y,
         w,
         Lang.t("Distance: ", "Abstand: ") + Math.round(c.lyricsDistance) + Lang.t(" blocks", " Blöcke"),
         (c.lyricsDistance - 3.0F) / 61.0F,
         1.0F,
         mx,
         my,
         v -> {
            cfg().lyricsDistance = Math.round(3.0F + v * 61.0F);
            this.changed();
         },
         false
      );
      y += 22;
      this.slider(
         ctx, this.cx1, y, w, Lang.t("Size: ", "Größe: ") + Math.round(c.lyricsSize * 100.0F) + "%", (c.lyricsSize - 0.4F) / 2.6F, 1.0F, mx, my, v -> {
            cfg().lyricsSize = Math.round((0.4F + v * 2.6F) * 20.0F) / 20.0F;
            this.changed();
         }, false
      );
      y += 22;
      y = this.toggle(ctx, y, Lang.t("Visible through blocks", "Durch Blöcke sichtbar"), c.lyricsThroughBlocks, mx, my, v -> {
         cfg().lyricsThroughBlocks = v;
         this.changed();
      });
      return y + 4;
   }

   private int renderSpotifyKeys(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, Lang.t("KEYS", "TASTEN"), y);
      y = this.spotifyTabs(ctx, y, mx, my);
      y = this.note(
         ctx,
         Lang.t("Keys work while playing - pick any key (none by default).", "Tasten gehen beim Spielen - such dir eine aus (Standard: keine)."),
         y,
         -10525067
      );
      if (MediaHud.keyToggle() != null) {
         y = this.keyRow(ctx, y, Lang.t("Pause / Play", "Pause / Weiter"), MediaHud.keyToggle(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Next song", "Nächster Song"), MediaHud.keyNext(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Previous song", "Voriger Song"), MediaHud.keyPrev(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Music louder", "Musik lauter"), MediaHud.keyVolUp(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Music quieter", "Musik leiser"), MediaHud.keyVolDown(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Floating Lyrics on / off", "Floating Lyrics an / aus"), MediaHud.keyLyrics(), mx, my);
         y = this.keyRow(ctx, y, Lang.t("Lyrics: fix / follow you", "Lyrics: fixieren / folgen"), MediaHud.keyLyricsFix(), mx, my);
      }

      return y + 4;
   }

   static void spotifyPageForTest(int page) {
      spotifyPage = page;
   }

   private boolean mediaFlag(String field) {
      try {
         return ModConfig.class.getField(field).getBoolean(cfg());
      } catch (ReflectiveOperationException var3) {
         return false;
      }
   }

   private void setMediaFlag(String field, boolean value) {
      try {
         ModConfig.class.getField(field).setBoolean(cfg(), value);
      } catch (ReflectiveOperationException var4) {
      }
   }

   private int note(GuiGraphics ctx, String text, int y, int color) {
      int maxW = (int)((this.cx2 - this.cx1) / 0.75F);
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (this.font.width(test) > maxW && !line.isEmpty()) {
            if (this.visible(y, y + 8)) {
               Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, color, 0.75F, false);
            }

            y += 9;
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(test);
         }
      }

      if (!line.isEmpty()) {
         if (this.visible(y, y + 8)) {
            Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, color, 0.75F, false);
         }

         y += 9;
      }

      return y + 2;
   }

   private int renderAutoMatch(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, "AUTO-MATCH", y, mx, my, "autoMatchOn", "autoMatchArmor", "autoMatchExtras");
      y = this.note(
         ctx,
         Lang.t(
            "Pick a crystal in the styles menu: anchor, fire and armor in the same color are suggested. One click = whole set.",
            "Wähl im Styles-Menü einen Crystal: Anker, Feuer und Rüstung in derselben Farbe werden vorgeschlagen. Ein Klick = ganzes Set."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("Auto-Match on", "Auto-Match an"), c.autoMatchOn, mx, my, v -> {
         cfg().autoMatchOn = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also armor (netherite & diamond)", "Auch Rüstung (Netherite & Diamant)"), c.autoMatchArmor, mx, my, v -> {
         cfg().autoMatchArmor = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Also obsidian, glowstone, totem, pearl", "Auch Obsidian, Glowstone, Totem, Perle"), c.autoMatchExtras, mx, my, v -> {
         cfg().autoMatchExtras = v;
         this.changed();
      });
      y = this.note(
         ctx,
         Lang.t(
            "Styles from the same pack as the crystal win if their color fits.", "Styles aus demselben Pack wie der Crystal gewinnen, wenn die Farbe passt."
         ),
         y + 2,
         -10525067
      );
      return y + 4;
   }

   private int renderFpsBooster(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, "FPS-BOOSTER", y, mx, my, "fpsBooster");
      y = this.note(
         ctx,
         Lang.t(
            "One switch makes Minecraft itself faster. Switch it off and your old Minecraft settings come back.",
            "Ein Schalter macht Minecraft selbst schneller. Schaltest du ihn aus, kommen deine alten Minecraft-Einstellungen zurück."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("FPS booster on", "FPS-Booster an"), cfg().fpsBooster, mx, my, v -> {
         cfg().fpsBooster = v;
         this.changed();
      });
      y = this.boosterResult(ctx, y);
      Theme.label(ctx, this.font, Lang.t("WHAT IT DOES", "WAS ER MACHT"), this.cx1, y + 2, -6511697);
      y += 14;

      for (String line : List.of(
         Lang.t("• Clouds and shadows under players and mobs off, fewer particles", "• Wolken und Schatten unter Figuren aus, weniger Partikel"),
         Lang.t("• Simple leaves, less rain, no smooth biome colors", "• Einfache Blätter, weniger Regen, keine weichen Biom-Farben"),
         Lang.t("• No FPS limit and no VSync", "• Keine FPS-Grenze und kein VSync"),
         Lang.t("• No texture filtering and no dark screen edges", "• Keine Textur-Filterung und kein dunkler Bildrand"),
         Lang.t(
            "• Mobs and items behind walls are not drawn. Players and crystals always are.",
            "• Tiere, Monster und Items hinter Wänden werden nicht gezeichnet. Spieler und Crystals immer."
         ),
         Lang.t(
            "• Chests, signs and heads behind walls are not drawn either, nor the cosmetics of players behind walls",
            "• Auch Truhen, Schilder und Köpfe hinter Wänden nicht, und keine Cosmetics von Spielern hinter Wänden"
         ),
         Lang.t(
            "• Cosmetics of other players get simpler sooner when they are further away",
            "• Cosmetics anderer werden schon näher vereinfacht, wenn sie weiter weg sind"
         ),
         Lang.t(
            "• Your render distance stays. Lowering it yourself gives the most FPS.",
            "• Deine Sichtweite bleibt. Sie selbst kleiner zu stellen bringt am meisten FPS."
         )
      )) {
         y = this.note(ctx, line, y, -10525067);
      }

      return y + 4;
   }

   private int boosterResult(GuiGraphics ctx, int y) {
      int was = FpsBooster.fpsBefore();
      int now = FpsBooster.fpsAfter();
      Theme.label(ctx, this.font, Lang.t("WHAT IT GIVES YOU", "WAS ER BEI DIR BRINGT"), this.cx1, y + 2, -6511697);
      y += 14;
      if (!cfg().fpsBooster) {
         return this.note(
               ctx,
               FpsBooster.ready()
                  ? Lang.t(
                     "Switch it on and play on for a moment, then the result is here.", "Schalte ihn ein und spiel kurz weiter, dann steht hier das Ergebnis."
                  )
                  : Lang.t(
                     "Play for about 15 seconds first, then switch it on here. After that the result is here.",
                     "Spiel erst etwa 15 Sekunden, dann schalte ihn hier ein. Danach steht hier das Ergebnis."
                  ),
               y,
               -10525067
            )
            + 2;
      } else if (was == 0) {
         return this.note(
               ctx,
               Lang.t(
                  "Not measured yet. Switch it off, play for about 15 seconds and switch it on again.",
                  "Noch nicht gemessen. Schalte ihn aus, spiel etwa 15 Sekunden und schalte ihn wieder ein."
               ),
               y,
               -10525067
            )
            + 2;
      } else if (now == 0) {
         return this.note(
               ctx,
               Lang.t(
                  "Before: " + was + " FPS. Close the menu and play on for about 15 seconds to see the new number.",
                  "Vorher: " + was + " FPS. Schließ das Menü und spiel etwa 15 Sekunden weiter, dann kommt die neue Zahl."
               ),
               y,
               -10525067
            )
            + 2;
      } else {
         int percent = Math.round((now - was) * 100.0F / was);
         String text = Lang.t("before " + was + ", now " + now + " FPS", "vorher " + was + ", jetzt " + now + " FPS");
         String plus = (percent > 0 ? "+" : "") + percent + " %";
         int color = percent >= 5 ? -11870592 : (percent > -5 ? -340971 : -495247);
         ctx.drawString(this.font, text, this.cx1, y + 1, -920842, false);
         ctx.drawString(this.font, plus, this.cx1 + this.font.width(text) + 8, y + 1, color, false);
         y += 13;
         return this.note(
               ctx,
               Lang.t(
                  "Depends on where you are. For a fair test, stay in the same place.",
                  "Hängt davon ab, wo du gerade bist. Für einen fairen Test bleib an derselben Stelle."
               ),
               y,
               -10525067
            )
            + 2;
      }
   }

   private int renderFpsSaver(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("FPS SAVER", "FPS-SPARMODUS"), y, mx, my, "fpsSaver", "fpsSaverKeep");
      y = this.note(
         ctx,
         Lang.t(
            "One switch turns off what costs the most FPS in this mod. Your settings stay saved: switch it off again and everything is back as before.",
            "Ein Schalter schaltet aus, was in der Mod am meisten FPS kostet. Deine Einstellungen bleiben gespeichert: Sparmodus wieder aus, und alles ist wie vorher."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("FPS saver on", "FPS-Sparmodus an"), c.fpsSaver, mx, my, v -> {
         cfg().fpsSaver = v;
         this.changed();
      });
      Theme.label(ctx, this.font, Lang.t("WHAT IT TURNS OFF", "WAS ER AUSSCHALTET"), this.cx1, y + 2, -6511697);
      y += 14;
      y = this.toggleChips(ctx, y, mx, my, FpsSaver.PARTS.stream().map(p -> new String[]{p.key(), p.label()}).toList(), c.fpsSaverKeep);
      y = this.note(ctx, Lang.t("✔ = turned off in saver mode. Click to change.", "✔ = wird im Sparmodus ausgeschaltet. Anklicken zum Ändern."), y, -10525067);
      if (FpsSaver.key() != null) {
         y = this.keyRow(ctx, y, Lang.t("Key", "Taste"), FpsSaver.key(), mx, my);
      }

      return y + 4;
   }

   private int renderFpsCheck(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, "FPS-CHECK", y, mx, my, "fpsCheckOn", "fpsCheckPc");
      y = this.note(
         ctx,
         Lang.t(
            "Shows on every card how heavy a style is (green / yellow / red), skies count their layers. Estimated, not measured. On a weak PC the menu suggests a lighter style in a similar color.",
            "Zeigt auf jeder Karte, wie schwer ein Style ist (grün / gelb / rot), bei Himmeln zählen die Ebenen. Geschätzt, nicht gemessen. Auf einem schwachen PC schlägt das Menü einen leichteren Style in ähnlicher Farbe vor."
         ),
         y,
         -10525067
      );
      y = this.toggle(ctx, y, Lang.t("FPS check on", "FPS-Check an"), c.fpsCheckOn, mx, my, v -> {
         cfg().fpsCheckOn = v;
         this.changed();
      });
      ctx.drawString(this.font, Lang.t("My PC", "Mein PC"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 70;
      sx = this.segment(ctx, sx, y, Lang.t("Detect", "Erkennen"), "auto".equals(c.fpsCheckPc), mx, my, () -> {
         cfg().fpsCheckPc = "auto";
         this.changed();
      });
      sx = this.segment(ctx, sx, y, Lang.t("Weak", "Schwach"), "weak".equals(c.fpsCheckPc), mx, my, () -> {
         cfg().fpsCheckPc = "weak";
         this.changed();
      });
      this.segment(ctx, sx, y, Lang.t("Strong", "Stark"), "strong".equals(c.fpsCheckPc), mx, my, () -> {
         cfg().fpsCheckPc = "strong";
         this.changed();
      });
      y += 22;
      boolean weak = FpsCheck.weakPc();
      y = this.note(
         ctx,
         FpsCheck.pcInfo()
            + " → "
            + (
               weak
                  ? Lang.t("weak: lighter styles are suggested", "schwach: leichtere Styles werden vorgeschlagen")
                  : Lang.t("strong: no suggestions", "stark: keine Vorschläge")
            ),
         y,
         weak ? -340971 : -10525067
      );
      String[][] legend = new String[][]{
         {"●○○", Lang.t("Light - hardly noticeable", "Leicht - kaum spürbar"), "FF4ADE80"},
         {"●●○", Lang.t("Medium - a little on weak PCs", "Mittel - etwas, auf schwachen PCs"), "FFFACC15"},
         {"●●●", Lang.t("Heavy - clearly on weak PCs", "Schwer - deutlich, auf schwachen PCs"), "FFF87171"}
      };

      for (String[] l : legend) {
         int col = (int)Long.parseLong(l[2], 16);
         Theme.smallText(ctx, this.font, "FPS " + l[0], this.cx1, y, col, 0.75F, false);
         Theme.smallText(ctx, this.font, l[1], this.cx1 + 40, y, -6511697, 0.75F, false);
         y += 9;
      }

      return y + 4;
   }

   private int renderLowFire(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, "LOW FIRE", y, mx, my, "fireHeight", "fireOpacity");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("The fire on your screen when you burn.", "Das Feuer auf deinem Bildschirm, wenn du brennst."),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      int halfW = (w - 6) / 2;
      this.slider(ctx, this.cx1, y, halfW, Lang.t("Fire height", "Feuer-Höhe"), c.fireHeight, mx, my, v -> {
         cfg().fireHeight = v;
         this.changed();
      });
      this.slider(ctx, this.cx1 + halfW + 6, y, halfW, Lang.t("Fire opacity", "Feuer-Deckkraft"), c.fireOpacity, mx, my, v -> {
         cfg().fireOpacity = v;
         this.changed();
      });
      y += 24;
      int boxH = 64;
      if (this.visible(y, y + boxH)) {
         previewScene(ctx, this.cx1, y, this.cx2, y + boxH);
         PreviewTextures.Lookup fire = PreviewTextures.get(null, "assets/minecraft/textures/block/fire_1.png");
         if (fire.ready()) {
            PreviewTextures.Tex t = fire.tex();
            int frames = Math.max(1, t.height() / t.width());
            int frame = (int)(Util.getMillis() / 50L % frames);
            float fh = boxH * (0.55F + 0.45F * c.fireHeight);
            float fw = fh;
            int alpha = Math.round(Math.max(0.0F, Math.min(1.0F, c.fireOpacity)) * 255.0F);
            ctx.enableScissor(this.cx1, y, this.cx2, y + boxH);

            for (int side = 0; side < 2; side++) {
               float fx = side == 0 ? (this.cx1 + this.cx2) / 2.0F - fw * 1.05F : (this.cx1 + this.cx2) / 2.0F + fw * 0.05F;
               Matrix3x2fStack m = ctx.pose();
               m.pushMatrix();
               m.translate(fx, y + boxH - fh + boxH * 0.18F);
               m.scale(fw / t.width(), fh / t.width());
               ctx.blit(
                  RenderPipelines.GUI_TEXTURED,
                  t.id(),
                  0,
                  0,
                  0.0F,
                  frame * t.width(),
                  t.width(),
                  t.width(),
                  t.width(),
                  t.width(),
                  t.width(),
                  t.height(),
                  alpha << 24 | 16777215
               );
               m.popMatrix();
            }

            ctx.disableScissor();
         }

         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), this.cx1 + 4, y + 3, -788529153, 0.75F, true);
      }

      return y + boxH + 6;
   }

   private int renderHitColor(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("HIT COLOR", "TREFFER-FARBE"), y, mx, my, "hitColor", "hitTint", "hitTarget", "hitRainbow", "hitFade", "hitSelf");
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "How someone lights up when you hit them (Minecraft: red, only the skin).",
            "Wie jemand aufleuchtet, wenn du ihn triffst (Minecraft: Rot, nur die Haut)."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 11;
      boolean narrow = this.cx2 - this.cx1 < 440;
      int previewW = 96;
      int lw = narrow ? this.cx2 - this.cx1 : this.cx2 - this.cx1 - previewW - 8;
      int top = y;
      ctx.drawString(this.font, Lang.t("Lights up", "Leuchtet"), this.cx1, y + 4, -6511697, false);
      int sx = this.cx1 + 58;
      ModConfig.HitTarget[] order = new ModConfig.HitTarget[]{
         ModConfig.HitTarget.NONE, ModConfig.HitTarget.ALL, ModConfig.HitTarget.BODY, ModConfig.HitTarget.ARMOR
      };

      for (ModConfig.HitTarget t : order) {
         String name = hitTargetName(t);
         if (sx + this.font.width(name) + 14 > this.cx1 + lw) {
            sx = this.cx1 + 58;
            y += 20;
         }

         sx = this.segment(ctx, sx, y, name, c.hitTarget == t, mx, my, () -> {
            cfg().hitTarget = t;
            this.changed();
         });
      }

      y += 22;
      if (c.hitTarget == ModConfig.HitTarget.NONE) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t(
               "Off: like Minecraft (red, only the skin). Pick a color to turn it on.",
               "Aus: wie Minecraft (Rot, nur die Haut). Wähle eine Farbe, um es einzuschalten."
            ),
            this.cx1,
            y - 2,
            Theme.ACCENT_SOFT,
            0.75F,
            false
         );
         y += 10;
      }

      y = this.colorPicker(ctx, y, lw, HitColor.CHOICES, c.hitColor, c.hitRainbow, mx, my, this::setHitColor);
      float sc = 0.75F;
      this.slider(
         ctx,
         this.cx1,
         y,
         lw,
         Math.abs(c.hitTint - 0.3F) < 0.005F ? Lang.t("Strength (like Minecraft)", "Stärke (wie Minecraft)") : Lang.t("Strength", "Stärke"),
         c.hitTint,
         mx,
         my,
         v -> {
            cfg().hitTint = Math.round(v * 100.0F) / 100.0F;
            this.changed();
            HitColor.refresh();
         }
      );
      y += 22;
      int pvx1 = narrow ? this.cx1 : this.cx2 - previewW;
      int pvTop = narrow ? y : top;
      int pvh = narrow ? 92 : y - top - 4;
      if (this.visible(pvTop, pvTop + pvh)) {
         ctx.fillGradient(pvx1, pvTop, this.cx2, pvTop + pvh * 2 / 3, -10778928, -6044690);
         ctx.fillGradient(pvx1, pvTop + pvh * 2 / 3, this.cx2, pvTop + pvh, -10577350, -12752092);
         StylePreviews.hitPreview(ctx, pvx1, pvTop + 2, this.cx2 - pvx1, pvh - 4);
         Theme.smallText(ctx, this.font, Lang.t("Preview", "Vorschau"), pvx1 + 4, pvTop + 3, -1, sc, true);
      }

      if (narrow) {
         y += pvh + 6;
      }

      y = this.toggle(ctx, y, Lang.t("Fade out smoothly (instead of a hard blink)", "Weich ausblenden (statt hartem Blinken)"), c.hitFade, mx, my, v -> {
         cfg().hitFade = v;
         this.changed();
      });
      y = this.toggle(
         ctx,
         y,
         Lang.t("Also on me (when I get hit - visible in F5 and the inventory)", "Auch bei mir (wenn ich getroffen werde - sichtbar in F5 und im Inventar)"),
         c.hitSelf,
         mx,
         my,
         v -> {
            cfg().hitSelf = v;
            this.changed();
         }
      );
      return y + 6;
   }

   private void setHitColor(int color, boolean rainbow) {
      cfg().hitColor = color | 0xFF000000;
      cfg().hitRainbow = rainbow;
      if (cfg().hitTarget == ModConfig.HitTarget.NONE) {
         cfg().hitTarget = ModConfig.HitTarget.ALL;
      }

      this.changed();
   }

   private static String hitTargetName(ModConfig.HitTarget target) {
      return switch (target) {
         case ALL -> Lang.t("Everything", "Alles");
         case BODY -> Lang.t("Only person", "Nur Person");
         case ARMOR -> Lang.t("Only armor", "Nur Rüstung");
         case NONE -> Lang.t("Off", "Aus");
      };
   }

   StylesScreen stylesParent() {
      return this.parent instanceof StylesScreen s ? s : null;
   }

   private int glintColorPicker(GuiGraphics ctx, int y, String pack, String color, int mx, int my, Consumer<String> set) {
      y = this.colorPicker(ctx, y, this.cx2 - this.cx1, GLINT_COLORS, GlintColor.shownColor(pack, color), "rainbow".equals(color), mx, my, (col, rb) -> {
         set.accept(rb ? "rainbow" : GlintColor.hex(col));
         this.changed();
      });
      this.segment(ctx, this.cx1, y, Lang.t("Original colors", "Original-Farben"), color == null, mx, my, () -> {
         set.accept(null);
         this.changed();
      });
      return y + 20;
   }

   private int colorPicker(
      GuiGraphics ctx, int y, int width, HitColor.Choice[] choices, int color, boolean rainbow, int mx, int my, BiConsumer<Integer, Boolean> set
   ) {
      return this.colorPicker(ctx, y, width, choices, color, rainbow, true, mx, my, set);
   }

   private int colorPicker(
      GuiGraphics ctx,
      int y,
      int width,
      HitColor.Choice[] choices,
      int color,
      boolean rainbow,
      boolean rainbowOption,
      int mx,
      int my,
      BiConsumer<Integer, Boolean> set
   ) {
      int hx = this.cx1;
      String name = null;

      for (HitColor.Choice ch : choices) {
         boolean active = !rainbow && (color & 16777215) == (ch.color() & 16777215);
         boolean hover = inside(mx, my, hx, y, hx + 18, y + 18) && this.visible(y, y + 18);
         Theme.round(ctx, hx + 2, y + 2, hx + 16, y + 16, ch.color());
         if (active || hover) {
            Theme.outline(ctx, hx, y, hx + 18, y + 18, active ? -1 : -2130706433);
         }

         if (hover || active && name == null) {
            name = Lang.t(ch.en(), ch.de());
         }

         this.hot(hx, y, hx + 18, y + 18, () -> set.accept(ch.color(), false));
         hx += 22;
      }

      if (rainbowOption) {
         boolean rainbowHover = inside(mx, my, hx, y, hx + 18, y + 18) && this.visible(y, y + 18);

         for (int i = 0; i < 14; i++) {
            ctx.fill(hx + 2 + i, y + 2, hx + 3 + i, y + 16, HitColor.rainbow(i / 14.0F * 3.0F));
         }

         if (rainbow || rainbowHover) {
            Theme.outline(ctx, hx, y, hx + 18, y + 18, rainbow ? -1 : -2130706433);
         }

         if (rainbowHover || rainbow) {
            name = Lang.t("Rainbow (changes all the time)", "Regenbogen (wechselt ständig)");
         }

         this.hot(hx, y, hx + 18, y + 18, () -> set.accept(color, true));
         hx += 22;
      }

      int id = this.pickerCounter++;
      boolean open = openWheel == id;
      boolean wheelHover = inside(mx, my, hx, y, hx + 18, y + 18) && this.visible(y, y + 18);
      ColorWheel.icon(ctx, hx + 2, y + 2, 14);
      if (open || wheelHover) {
         Theme.outline(ctx, hx, y, hx + 18, y + 18, open ? -1 : -2130706433);
      }

      if (wheelHover) {
         name = Lang.t("Color wheel: pick any color", "Farbkreis: jede Farbe wählen");
      }

      this.hot(hx, y, hx + 18, y + 18, () -> openWheel = open ? -1 : id);
      hx += 22;
      if (name == null) {
         name = Lang.t("Custom", "Eigene Farbe");
      }

      float sc = 0.75F;
      Theme.smallText(
         ctx, this.font, Theme.ellipsize(this.font, name, Math.round((this.cx1 + width - hx - 4) / sc)), hx + 4, y + 6, -6511697, sc, false
      );
      y += 22;
      if (!open) {
         return y;
      } else {
         int size = 72;
         ColorWheel.draw(ctx, this.cx1 + 2, y, size, color);
         int tx = this.cx1 + 2 + ColorWheel.width(size) + 12;
         Theme.round(ctx, tx, y, tx + 28, y + 28, color | 0xFF000000);
         Theme.outline(ctx, tx, y, tx + 28, y + 28, 1627389951);
         Theme.smallText(ctx, this.font, String.format("#%06X", color & 16777215), tx, y + 34, -920842, 0.75F, false);
         Theme.smallText(
            ctx, this.font, Lang.t("Circle: color · bar: brightness", "Kreis: Farbe · Balken: Helligkeit"), tx, y + 46, -6511697, 0.75F, false
         );
         if (this.visible(y, y + size)) {
            this.wheels.add(new SettingsScreen.WheelHot(this.cx1 + 2, y, size, new int[]{color}, c -> set.accept(c, false)));
         }

         return y + size + 8;
      }
   }

   private void hueSlider(GuiGraphics ctx, int x, int y, int w, String label, float hue, boolean showKnob, int mx, int my, Consumer<Float> set) {
      int h = 16;
      boolean hover = inside(mx, my, x, y, x + w, y + h) && this.visible(y, y + h);
      Theme.round(ctx, x, y, x + w, y + h, Theme.CARD);
      int steps = 12;

      for (int i = 0; i < steps; i++) {
         int a = x + 1 + (w - 2) * i / steps;
         int b = x + 1 + (w - 2) * (i + 1) / steps;
         Theme.hGradient(
            ctx,
            a,
            y + 1,
            b,
            y + h - 1,
            Color.HSBtoRGB((float)i / steps, 0.75F, 0.85F) | 0xFF000000,
            Color.HSBtoRGB((float)(i + 1) / steps, 0.75F, 0.85F) | 0xFF000000
         );
      }

      if (showKnob) {
         int kx = x + Math.round((w - 2) * hue);
         ctx.fill(kx - 1, y - 1, kx + 2, y + h + 1, -1);
      }

      if (hover) {
         ctx.fill(x, y, x + w, y + h, Theme.withAlpha(-1, 0.06F));
      }

      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 4, -1, true);
      if (this.visible(y, y + h)) {
         this.sliders.add(new SettingsScreen.SliderHot(x, y, x + w, y + h, x, x + w, set));
      }
   }

   private static String timeName(ModConfig.TimeMode mode) {
      return switch (mode) {
         case NORMAL -> Lang.t("Normal", "Normal");
         case DAY -> Lang.t("Always day", "Immer Tag");
         case NIGHT -> Lang.t("Always night", "Immer Nacht");
         case MORNING -> Lang.t("Morning", "Morgens");
         case EVENING -> Lang.t("Evening", "Abends");
      };
   }

   private int renderLanguage(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      y = this.section(ctx, Lang.t("LANGUAGE", "SPRACHE"), y);
      int langX = this.segment(ctx, this.cx1, y, "English", !Lang.german(), mx, my, () -> this.setLanguage("en"));
      this.segment(ctx, langX, y, "Deutsch", Lang.german(), mx, my, () -> this.setLanguage("de"));
      y += 24;
      String tour = Lang.t("Start the tour with Maxi again ›", "Rundgang mit Maxi starten ›");
      if (this.visible(y, y + 18)) {
         this.button(
            ctx, this.cx1, y, this.font.width(tour) + 20, 18, tour, true, mx, my, () -> this.minecraft.setScreen(new TourScreen(this))
         );
      }

      return y + 26;
   }

   private int renderControls(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("CONTROLS & BEHAVIOR", "STEUERUNG & VERHALTEN"), y, mx, my, "animations", "sounds", "pauseGame");
      y = this.keyRow(ctx, y, Lang.t("Menu key", "Menü-Taste"), StudioClient.openMenuKey(), mx, my);
      if (Zoom.key() != null) {
         y = this.keyRow(ctx, y, Lang.t("Zoom key", "Zoom-Taste"), Zoom.key(), mx, my);
      }

      y = this.toggle(ctx, y, Lang.t("Animations (rotating 3D previews)", "Animationen (drehende 3D-Vorschauen)"), c.animations, mx, my, v -> {
         cfg().animations = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Click sounds", "Klick-Sounds"), c.sounds, mx, my, v -> {
         cfg().sounds = v;
         this.changed();
      });
      y = this.toggle(ctx, y, Lang.t("Pause the game while the menu is open", "Spiel pausieren, solange das Menü offen ist"), c.pauseGame, mx, my, v -> {
         cfg().pauseGame = v;
         this.changed();
      });
      return y + 6;
   }

   private int renderProfiles(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("PROFILES", "PROFILE"), y);
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Saves your current style selection so you can load it again later with one click.",
            "Speichert deine aktuelle Style-Auswahl, damit du sie später mit einem Klick wieder laden kannst."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;

      for (int slot = 1; slot <= c.profileCount; slot++) {
         int s = slot;
         List<String> saved = c.profile(slot);
         boolean extra = slot > 3;
         Theme.round(ctx, this.cx1, y, this.cx2, y + 20, Theme.withAlpha(-16777216, 0.22F));
         ctx.drawString(this.font, Lang.t("Profile ", "Profil ") + slot, this.cx1 + 8, y + 6, -920842, false);
         int count = GlintColor.strip(saved).size();
         String info = saved.isEmpty() ? Lang.t("empty", "leer") : count + (count == 1 ? " Style" : " Styles");
         Theme.smallText(ctx, this.font, info, this.cx1 + 60, y + 8, saved.isEmpty() ? -10525067 : Theme.ACCENT_SOFT, 0.75F, false);
         int codeX = this.cx1 + 104;
         int codeW = Math.max(
               this.font.width(Lang.t("Copy code", "Code kopieren")), this.font.width(Lang.t("Paste code", "Code einfügen"))
            )
            + 12;
         if (saved.isEmpty()) {
            this.button(ctx, codeX, y + 2, codeW, 16, Lang.t("Paste code", "Code einfügen"), false, mx, my, () -> this.pasteProfileCode(s));
         } else {
            this.button(ctx, codeX, y + 2, codeW, 16, Lang.t("Copy code", "Code kopieren"), false, mx, my, () -> this.copyProfileCode(s));
         }

         int nameX1 = codeX + codeW + 4;
         int nameX2 = this.cx2 - 212;
         if (!saved.isEmpty()) {
            String pic = Lang.t("Picture", "Bild");
            int picW = this.font.width(pic) + 12;
            this.button(ctx, nameX1, y + 2, picW, 16, pic, false, mx, my, () -> this.minecraft.setScreen(new ProfileCardScreen(this, s)));
            nameX1 += picW + 4;
         }

         if (nameX2 - nameX1 >= 40) {
            boolean editing = this.editingProfile == s && this.profileNameField.isFocused();
            boolean nameHover = inside(mx, my, nameX1, y + 3, nameX2, y + 17) && this.visible(y + 3, y + 17);
            Theme.round(ctx, nameX1, y + 3, nameX2, y + 17, editing ? Theme.FIELD : (nameHover ? Theme.CARD_HOVER : Theme.withAlpha(-16777216, 0.25F)));
            if (editing) {
               Theme.accentOutline(ctx, nameX1, y + 3, nameX2, y + 17, 1.0F);
               this.profileNameField.setX(nameX1 + 5);
               this.profileNameField.setY(y + 6);
               this.profileNameField.setWidth(nameX2 - nameX1 - 10);
               this.profileNameField.visible = this.visible(y + 3, y + 17);
            } else {
               String name = c.profileName(s);
               String shown = name.isEmpty() ? Lang.t("+ Name", "+ Name") : Theme.ellipsize(this.font, name, nameX2 - nameX1 - 10);
               ctx.drawString(
                  this.font,
                  shown,
                  nameX1 + (nameX2 - nameX1 - this.font.width(shown)) / 2,
                  y + 6,
                  name.isEmpty() ? -10525067 : -920842,
                  false
               );
               this.hot(nameX1, y + 3, nameX2, y + 17, () -> {
                  this.editingProfile = s;
                  this.profileNameField.setValue(cfg().profileName(s));
                  this.profileNameField.setFocused(true);
                  this.setFocused(this.profileNameField);
               });
            }
         }

         this.button(
            ctx,
            this.cx2 - 128,
            y + 2,
            60,
            16,
            Lang.t("Save", "Speichern"),
            false,
            mx,
            my,
            () -> {
               cfg()
                  .setProfile(
                     s,
                     GlintColor.withColor(
                        this.parent instanceof StylesScreen styles ? styles.effectivePackIds() : StyleSwitcher.activePackIds(this.minecraft)
                     )
                  );
               cfg().saveProfilesOnly();
               this.showToast(Lang.t("Profile " + s + " saved", "Profil " + s + " gespeichert"));
            }
         );
         if (!saved.isEmpty()) {
            this.button(ctx, this.cx2 - 64, y + 2, 60, 16, Lang.t("Load", "Laden"), true, mx, my, () -> {
               this.applyOrQueue(cfg().profile(s));
               this.showToast(Lang.t("Profile " + s + " loads when you close the menu", "Profil " + s + " wird beim Schließen geladen"));
            });
         }

         if (!saved.isEmpty() || extra) {
            boolean deleteArmed = this.deleteArmedSlot == s && Util.getMillis() < this.deleteArmedUntil;
            String delLabel = deleteArmed ? Lang.t("Sure?", "Sicher?") : Lang.t("Delete", "Löschen");
            int delW = Math.max(this.font.width(Lang.t("Delete", "Löschen")), this.font.width(delLabel)) + 14;
            this.dangerButton(ctx, this.cx2 - 132 - delW, y + 2, delW, 16, delLabel, mx, my, () -> {
               if (this.deleteArmedSlot == s && Util.getMillis() < this.deleteArmedUntil) {
                  cfg().removeProfileSlot(s);
                  cfg().saveProfilesOnly();
                  this.deleteArmedSlot = 0;
                  this.showToast(Lang.t("Profile " + s + " deleted", "Profil " + s + " gelöscht"));
               } else {
                  this.deleteArmedSlot = s;
                  this.deleteArmedUntil = Util.getMillis() + 3000L;
               }
            });
         }

         y += 24;
      }

      if (c.profileCount < 20) {
         String addLabel = Lang.t("+ Add profile", "+ Profil hinzufügen");
         this.button(ctx, this.cx1, y, this.font.width(addLabel) + 16, 18, addLabel, false, mx, my, () -> {
            if (cfg().addProfileSlot()) {
               cfg().saveProfilesOnly();
               this.showToast(Lang.t("Profile " + cfg().profileCount + " added", "Profil " + cfg().profileCount + " hinzugefügt"));
            }
         });
         Theme.smallText(
            ctx, this.font, c.profileCount + " / 20", this.cx1 + this.font.width(addLabel) + 24, y + 6, -10525067, 0.75F, false
         );
         y += 22;
      }

      y += 4;
      return this.renderSetupCodes(ctx, y, mx, my);
   }

   private void copyProfileCode(int slot) {
      SetupCode.Exported code = SetupCode.encode(cfg().profile(slot));
      if (code.styles() == 0) {
         this.showToast(Lang.t("Only imported styles - they can't be shared", "Nur importierte Styles - die lassen sich nicht teilen"));
      } else {
         this.minecraft.keyboardHandler.setClipboard(code.code());
         this.shownSetupCode = code.code();
         String skipped = code.skipped() == 0 ? "" : Lang.t(" (" + code.skipped() + " imported left out)", " (" + code.skipped() + " importierte fehlen)");
         this.showToast(Lang.t("Code of profile " + slot + " copied", "Code von Profil " + slot + " kopiert") + skipped);
      }
   }

   private void pasteProfileCode(int slot) {
      SetupCode.Imported code = SetupCode.decode(this.minecraft.keyboardHandler.getClipboard());
      if (code == null) {
         this.showToast(Lang.t("No valid code in the clipboard", "Kein gültiger Code in der Zwischenablage"));
      } else if (code.packIds().isEmpty()) {
         this.showToast(Lang.t("This code has no styles from this version", "Der Code enthält keine Styles dieser Version"));
      } else {
         int target = slot;

         for (int i = 1; target == 0 && i <= cfg().profileCount; i++) {
            if (cfg().profile(i).isEmpty()) {
               target = i;
            }
         }

         if (target == 0) {
            if (!cfg().addProfileSlot()) {
               this.showToast(Lang.t("All profiles are full - delete one first", "Alle Profile sind voll - lösche zuerst eins"));
               return;
            }

            target = cfg().profileCount;
         }

         cfg().setProfile(target, code.packIds());
         cfg().saveProfilesOnly();
         String unknown = code.unknown() == 0 ? "" : Lang.t(" (" + code.unknown() + " unknown)", " (" + code.unknown() + " unbekannt)");
         this.showToast(Lang.t("Saved as profile " + target, "Als Profil " + target + " gespeichert") + unknown);
      }
   }

   void pasteProfileCodeForTest(int slot) {
      this.pasteProfileCode(slot);
   }

   void copyProfileCodeForTest(int slot) {
      this.copyProfileCode(slot);
   }

   private int renderSetupCodes(GuiGraphics ctx, int y, int mx, int my) {
      y = this.section(ctx, Lang.t("SETUP CODES", "SETUP-CODES"), y);
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Share a profile as a code, e.g. on Discord. A pasted code becomes a new profile - your current styles stay.",
            "Teile ein Profil als Code, z. B. auf Discord. Ein eingefügter Code wird ein neues Profil - deine aktuellen Styles bleiben."
         ),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;
      int half = (this.cx2 - this.cx1 - 6) / 2;
      this.button(
         ctx,
         this.cx1,
         y,
         half,
         18,
         Lang.t("Copy current styles", "Aktuelle Styles kopieren"),
         false,
         mx,
         my,
         () -> {
            SetupCode.Exported code = SetupCode.encode(
               GlintColor.withColor(this.parent instanceof StylesScreen styles ? styles.effectivePackIds() : StyleSwitcher.activePackIds(this.minecraft))
            );
            if (code.styles() == 0) {
               this.showToast(Lang.t("No built-in styles active", "Keine eingebauten Styles aktiv"));
            } else {
               this.minecraft.keyboardHandler.setClipboard(code.code());
               this.shownSetupCode = code.code();
               String skipped = code.skipped() == 0
                  ? ""
                  : Lang.t(" (" + code.skipped() + " imported left out)", " (" + code.skipped() + " importierte fehlen)");
               this.showToast(
                  Lang.t("Code copied: " + code.styles() + (code.styles() == 1 ? " style" : " styles"), "Code kopiert: " + code.styles() + " Styles") + skipped
               );
            }
         }
      );
      this.button(
         ctx,
         this.cx1 + half + 6,
         y,
         half,
         18,
         Lang.t("Paste code as new profile", "Code als neues Profil einfügen"),
         true,
         mx,
         my,
         () -> this.pasteProfileCode(0)
      );
      y += 22;
      if (this.shownSetupCode != null) {
         Theme.smallText(
            ctx,
            this.font,
            Theme.ellipsize(this.font, this.shownSetupCode, (int)((this.cx2 - this.cx1) / 0.75F)),
            this.cx1,
            y,
            Theme.ACCENT_SOFT,
            0.75F,
            false
         );
         y += 12;
      }

      return y;
   }

   private int renderResetAll(GuiGraphics ctx, int y, int mx, int my) {
      ModConfig c = cfg();
      int w = this.cx2 - this.cx1;
      y = this.section(ctx, Lang.t("RESET", "ZURÜCKSETZEN"), y);
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("Every box also has its own Reset button (top right).", "Jeder Kasten hat auch einen eigenen Zurücksetzen-Knopf (oben rechts)."),
         this.cx1,
         y,
         -10525067,
         0.75F,
         false
      );
      y += 12;
      boolean armed = Util.getMillis() < this.resetAllArmedUntil;
      int half = (this.cx2 - this.cx1 - 6) / 2;
      this.dangerButton(
         ctx,
         this.cx1,
         y,
         half,
         18,
         armed ? Lang.t("Sure? Click again", "Wirklich? Nochmal klicken") : Lang.t("Reset all styles to default", "Alle Styles auf Standard setzen"),
         mx,
         my,
         () -> {
            if (Util.getMillis() < this.resetAllArmedUntil) {
               this.applyOrQueue(List.of());
               this.resetAllArmedUntil = 0L;
               this.showToast(Lang.t("All styles reset when you close the menu", "Alle Styles werden beim Schließen zurückgesetzt"));
            } else {
               this.resetAllArmedUntil = Util.getMillis() + 3000L;
            }
         }
      );
      boolean settingsArmed = Util.getMillis() < this.resetAllSettingsArmedUntil;
      this.dangerButton(
         ctx,
         this.cx1 + half + 6,
         y,
         half,
         18,
         settingsArmed ? Lang.t("Sure? Click again", "Wirklich? Nochmal klicken") : Lang.t("Reset all settings", "Alle Einstellungen zurücksetzen"),
         mx,
         my,
         () -> {
            if (Util.getMillis() < this.resetAllSettingsArmedUntil) {
               cfg().resetAll();
               this.resetKey(StudioClient.openMenuKey());
               this.resetKey(Zoom.key());
               this.resetAllSettingsArmedUntil = 0L;
               this.changed();
               HitColor.refresh();
               this.hexField.setValue(String.format("#%06X", cfg().accentA & 16777215));
               this.clearAndInitKeepScroll();
               this.showToast(Lang.t("All settings reset (profiles stay)", "Alle Einstellungen zurückgesetzt (Profile bleiben)"));
            } else {
               this.resetAllSettingsArmedUntil = Util.getMillis() + 3000L;
            }
         }
      );
      y += 24;
      String kept = Lang.t("Profiles, favorites and language are kept.", "Profile, Favoriten und Sprache bleiben erhalten.");
      Theme.smallText(ctx, this.font, kept, this.cx1 + half + 6, y, -10525067, 0.75F, false);
      String creditsLabel = "Credits";
      int creditsW = this.font.width(creditsLabel) + 14;
      boolean fits = this.cx1 + half + 6 + this.font.width(kept) * 0.75F + 6.0F <= this.cx2 - creditsW;
      if (!fits) {
         y += 12;
      }

      this.button(ctx, this.cx2 - creditsW, y - 3, creditsW, 14, creditsLabel, false, mx, my, () -> this.minecraft.setScreen(new CreditsScreen(this)));
      return y + 16;
   }

   private int keyRow(GuiGraphics ctx, int y, String label, KeyMapping key, int mx, int my) {
      ctx.drawString(this.font, label, this.cx1, y + 4, -6511697, false);
      boolean waiting = this.waitingKey == key;
      String keyName = waiting ? Lang.t("> Press a key … <", "> Taste drücken … <") : key.getTranslatedKeyMessage().getString();
      this.button(ctx, this.cx1 + 90, y, 120, 16, keyName, waiting, mx, my, () -> this.waitingKey = waiting ? null : key);
      this.button(ctx, this.cx1 + 216, y, 60, 16, Lang.t("Default", "Standard"), false, mx, my, () -> {
         key.setKey(key.getDefaultKey());
         KeyMapping.resetMapping();
         this.minecraft.options.save();
         this.waitingKey = null;
      });
      if (waiting) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("Mouse buttons work too. Esc = cancel", "Maustasten gehen auch. Esc = abbrechen"),
            this.cx1 + 282,
            y + 5,
            -10525067,
            0.75F,
            false
         );
      }

      return y + 22;
   }

   private void bindWaitingKey(Key newKey) {
      KeyMapping key = this.waitingKey;
      this.waitingKey = null;
      if (key != null) {
         key.setKey(newKey);
         KeyMapping.resetMapping();
         this.minecraft.options.save();
         String name = key == StudioClient.openMenuKey()
            ? Lang.t("New menu key: ", "Neue Menü-Taste: ")
            : (key == Zoom.key() ? Lang.t("New zoom key: ", "Neue Zoom-Taste: ") : Lang.t("New key: ", "Neue Taste: "));
         this.showToast(name + key.getTranslatedKeyMessage().getString());
      }
   }

   private int section(GuiGraphics ctx, String title, int y) {
      this.closeSection(y);
      y += 8;
      Integer h = this.sectionHeights.get(title);
      if (h != null && h > 0) {
         Theme.round(ctx, this.cx1 - 8, y, this.cx2 + 8, y + h, Theme.withAlpha(-1, 0.04F));
      }

      Theme.label(ctx, this.font, title, this.cx1, y + 7, Theme.ACCENT_SOFT);
      Theme.hGradient(ctx, this.cx1, y + 18, this.cx2, y + 19, Theme.withAlpha(Theme.ACCENT_A, 0.45F), Theme.withAlpha(-1, 0.03F));
      this.openSection = title;
      this.openSectionY = y;
      return y + 25;
   }

   private int section(GuiGraphics ctx, String title, int y, int mx, int my, String... resetFields) {
      List<String> fields = Arrays.asList(resetFields);
      return this.section(ctx, title, y, mx, my, () -> {
         cfg().resetFields(resetFields);
         if (fields.contains("zoomEnabled")) {
            this.resetKey(Zoom.key());
         }

         if (fields.contains("animations")) {
            this.resetKey(StudioClient.openMenuKey());
            this.resetKey(Zoom.key());
         }

         if (fields.contains("accentA")) {
            this.hexField.setValue(String.format("#%06X", cfg().accentA & 16777215));
         }

         if (fields.contains("ttText")) {
            this.fillTtField();
         }

         if (fields.contains("menuSize")) {
            this.clearAndInitKeepScroll();
         }
      });
   }

   private int section(GuiGraphics ctx, String title, int y, int mx, int my, Runnable reset) {
      int contentY = this.section(ctx, title, y);
      int hy = contentY - 25;
      String label = Lang.t("Reset", "Zurücksetzen");
      float sc = 0.75F;
      int w = Math.round(this.font.width(label) * sc) + 10;
      int bx2 = this.cx2;
      int bx1 = bx2 - w;
      int by1 = hy + 5;
      int by2 = by1 + 12;
      boolean hover = inside(mx, my, bx1, by1, bx2, by2) && this.visible(by1, by2);
      Theme.round(ctx, bx1, by1, bx2, by2, hover ? Theme.CARD_HOVER : Theme.withAlpha(-1, 0.06F));
      Theme.smallText(ctx, this.font, label, bx1 + 5, by1 + 3, hover ? -920842 : -10525067, sc, false);
      this.hot(bx1, by1, bx2, by2, () -> {
         reset.run();
         this.changed();
         this.showToast(Lang.t(title + " reset to default", title + " auf Standard gesetzt"));
      });
      return contentY;
   }

   private void closeSection(int y) {
      if (this.openSection != null) {
         this.sectionHeights.put(this.openSection, Math.max(0, y - this.openSectionY + 2));
      }

      this.openSection = null;
   }

   private void resetKey(KeyMapping key) {
      if (key != null) {
         key.setKey(key.getDefaultKey());
         KeyMapping.resetMapping();
         this.minecraft.options.save();
      }
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean primary, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h) && this.visible(y, y + h);
      int bg = primary ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 1.0F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      Theme.shine(ctx, x, y, x + w, y + h, hover);
      String shown = Theme.ellipsize(this.font, label, w - 6);
      ctx.drawString(
         this.font, shown, x + (w - this.font.width(shown)) / 2, y + (h - 8) / 2, primary ? -1 : (hover ? -920842 : -6511697), primary
      );
      this.hot(x, y, x + w, y + h, action);
   }

   private void dangerButton(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h) && this.visible(y, y + h);
      Theme.round(ctx, x, y, x + w, y + h, Theme.withAlpha(-1096636, hover ? 0.45F : 0.25F));
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, -11052, false);
      this.hot(x, y, x + w, y + h, action);
   }

   private int segment(GuiGraphics ctx, int x, int y, String label, boolean active, int mx, int my, Runnable action) {
      int w = this.font.width(label) + 14;
      this.button(ctx, x, y, w, 16, label, active, mx, my, action);
      return x + w + 3;
   }

   private int toggle(GuiGraphics ctx, int y, String label, boolean value, int mx, int my, Consumer<Boolean> set) {
      int sx = this.cx2 - 24;
      boolean hover = inside(mx, my, this.cx1, y, this.cx2, y + 16) && this.visible(y, y + 16);
      float hv = this.anim("togglehover:" + label, hover ? 1.0F : 0.0F);
      if (hv > 0.02F) {
         Theme.round(ctx, this.cx1 - 4, y - 1, this.cx2 + 4, y + 17, Theme.withAlpha(-1, 0.05F * hv));
      }

      int maxW = this.cx2 - 32 - this.cx1;
      if (this.font.width(label) <= maxW) {
         ctx.drawString(this.font, label, this.cx1, y + 4, hover ? -920842 : -6511697, false);
      } else {
         Theme.smallText(
            ctx,
            this.font,
            Theme.ellipsize(this.font, label, Math.round(maxW / 0.75F)),
            this.cx1,
            y + 5,
            hover ? -920842 : -6511697,
            0.75F,
            false
         );
      }

      switchPill(ctx, sx, y + 2, 22, 12, this.anim("toggle:" + label, value ? 1.0F : 0.0F), hover);
      this.hot(this.cx1, y, this.cx2, y + 16, () -> set.accept(!value));
      return y + 18;
   }

   private void slider(GuiGraphics ctx, int x, int y, int w, String label, float value, int mx, int my, Consumer<Float> set) {
      this.slider(ctx, x, y, w, label, value, 1.0F, mx, my, set);
   }

   private void slider(GuiGraphics ctx, int x, int y, int w, String label, float value, float factor, int mx, int my, Consumer<Float> set) {
      this.slider(ctx, x, y, w, label + ": " + Math.round(value * factor * 100.0F) + "%", value, factor, mx, my, set, true);
   }

   private void slider(GuiGraphics ctx, int x, int y, int w, String text, float value, float factor, int mx, int my, Consumer<Float> set, boolean showMark) {
      int h = 16;
      boolean hover = inside(mx, my, x, y, x + w, y + h) && this.visible(y, y + h);
      value = Math.max(0.0F, Math.min(1.0F, value));
      Theme.round(ctx, x, y, x + w, y + h, Theme.CARD);
      int fill = x + Math.round((w - 2) * value);
      if (fill > x + 2) {
         Theme.hGradient(ctx, x + 1, y + 1, fill, y + h - 1, Theme.withAlpha(Theme.ACCENT_A, 0.75F), Theme.withAlpha(Theme.ACCENT_B, 0.75F));
      }

      if (showMark && factor > 1.0F) {
         int mark = x + Math.round((w - 2) / factor);
         ctx.fill(mark, y + 2, mark + 1, y + h - 2, Theme.withAlpha(-1, 0.35F));
      }

      int tw = this.font.width(text);
      int tx = x + (w - tw) / 2;
      if (fill + 2 > tx - 2 && fill - 1 < tx + tw + 2) {
         ctx.fill(fill - 1, y - 1, fill + 2, y + 3, -1);
         ctx.fill(fill - 1, y + h - 3, fill + 2, y + h + 1, -1);
      } else {
         ctx.fill(fill - 1, y - 1, fill + 2, y + h + 1, -1);
      }

      if (hover) {
         ctx.fill(x, y, x + w, y + h, Theme.withAlpha(-1, 0.04F));
      }

      ctx.drawString(this.font, text, tx, y + 4, -920842, true);
      if (this.visible(y, y + h)) {
         this.sliders.add(new SettingsScreen.SliderHot(x, y, x + w, y + h, x, x + w, set));
      }
   }

   private void gameTile(GuiGraphics ctx, int x, int y, boolean active, int mx, int my) {
      boolean hover = inside(mx, my, x, y, x + 64, y + 36);
      ctx.fillGradient(x, y, x + 64, y + 24, -10778928, -6044690);
      ctx.fillGradient(x, y + 24, x + 64, y + 36, -10577350, -12752092);
      String label = Lang.t("Game", "Spiel");
      ctx.drawString(this.font, label, x + (64 - this.font.width(label)) / 2, y + 18 - 4, -1, true);
      this.tileFrame(ctx, x, y, active, hover);
      this.hot(x, y, x + 64, y + 36, () -> {
         cfg().background = "";
         this.changed();
      });
   }

   private void imageTile(GuiGraphics ctx, String name, String label, int x, int y, int mx, int my) {
      boolean hover = inside(mx, my, x, y, x + 64, y + 36);
      Backgrounds.Image img = Backgrounds.get(name);
      if (img != null) {
         Backgrounds.drawCover(ctx, img, x, y, 64, 36);
      } else {
         ctx.fill(x, y, x + 64, y + 36, -15065818);
         String t = Backgrounds.failed(name) ? Lang.t("Error", "Fehler") : "…";
         ctx.drawString(this.font, t, x + (64 - this.font.width(t)) / 2, y + 18 - 4, -10525067, false);
      }

      if (label != null) {
         float sc = 0.75F;
         ctx.fill(x, y + 36 - 9, x + 64, y + 36, -1610612736);
         Theme.smallText(ctx, this.font, label, x + (64.0F - this.font.width(label) * sc) / 2.0F, y + 36 - 7.5F, -1, sc, false);
      }

      this.tileFrame(ctx, x, y, name.equals(cfg().background), hover);
      this.hot(x, y, x + 64, y + 36, () -> this.selectBackground(name));
      if (hover && label == null) {
         int bx = x + 64 - 11;
         int by = y + 2;
         boolean overX = inside(mx, my, bx, by, bx + 9, by + 9);
         ctx.fill(bx, by, bx + 9, by + 9, overX ? -1096636 : -1073741824);
         ctx.drawString(this.font, "×", bx + 2, by, -1, false);
         this.hot(bx, by, bx + 9, by + 9, () -> {
            Backgrounds.delete(name);
            if (name.equals(cfg().background)) {
               cfg().background = "";
               this.changed();
            }

            this.showToast(Lang.t("Image deleted", "Bild gelöscht"));
         });
      }
   }

   private void addTile(GuiGraphics ctx, int x, int y, int mx, int my) {
      boolean hover = inside(mx, my, x, y, x + 64, y + 36);
      Theme.round(ctx, x, y, x + 64, y + 36, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, "+", x + (64 - this.font.width("+")) / 2, y + 7, hover ? Theme.ACCENT_SOFT : -6511697, false);
      String t = Lang.t("Add image", "Bild hinzufügen");
      Theme.smallText(ctx, this.font, t, x + (64.0F - this.font.width(t) * 0.75F) / 2.0F, y + 21, -6511697, 0.75F, false);
      this.hot(x, y, x + 64, y + 36, this::openFileDialog);
   }

   private void tileFrame(GuiGraphics ctx, int x, int y, boolean active, boolean hover) {
      if (active) {
         Theme.accentOutline(ctx, x - 1, y - 1, x + 64 + 1, y + 36 + 1, 1.0F);
         Theme.accentOutline(ctx, x, y, x + 64, y + 36, 1.0F);
      } else if (hover) {
         ctx.fill(x, y, x + 64, y + 36, Theme.withAlpha(-1, 0.08F));
      }
   }

   private void placeHexField(int x, int y) {
      this.hexField.setX(x);
      this.hexField.setY(y);
      this.hexField.visible = this.visible(y - 4, y + 12);
   }

   private void changed() {
      this.dirty = true;
      Theme.apply(cfg());
      HitColor.refresh();
      SoundStyles.refresh();
   }

   private void applyHex() {
      Integer color = Theme.parseHex(this.hexField.getValue());
      if (color == null) {
         this.showToast(Lang.t("Enter a color as #RRGGBB, e.g. #8B5CF6", "Farbe als #RRGGBB eingeben, z. B. #8B5CF6"));
      } else {
         cfg().accentA = color;
         cfg().accentB = Theme.partnerColor(color);
         this.changed();
      }
   }

   private static List<SettingsScreen.Target> swingTargets() {
      ModConfig c = cfg();
      return List.of(
         new SettingsScreen.Target("Swords", "Schwerter", () -> c.swingSwords, v -> c.swingSwords = v),
         new SettingsScreen.Target("Axes", "Äxte", () -> c.swingAxes, v -> c.swingAxes = v),
         new SettingsScreen.Target("Mace", "Mace", () -> c.swingMace, v -> c.swingMace = v),
         new SettingsScreen.Target("Pickaxes & Shovels", "Spitzhacken & Schaufeln", () -> c.swingTools, v -> c.swingTools = v),
         new SettingsScreen.Target("Other items", "Andere Items", () -> c.swingOther, v -> c.swingOther = v)
      );
   }

   private static String swingTargetsSummary() {
      List<String> on = new ArrayList<>();

      for (SettingsScreen.Target t : swingTargets()) {
         if (t.get().get()) {
            on.add(Lang.t(t.en(), t.de()));
         }
      }

      if (on.size() == swingTargets().size()) {
         return Lang.t("All items", "Alle Items");
      } else {
         return on.isEmpty() ? Lang.t("Nothing", "Nichts") : String.join(", ", on);
      }
   }

   private void renderSwingTargets(GuiGraphics ctx, int mx, int my) {
      List<SettingsScreen.Target> targets = swingTargets();
      int rowH = 14;
      int w = 150;
      int h = 6 + (targets.size() + 1) * rowH + 4;
      int x = this.targetsBtn[2] - w;
      int y = this.targetsBtn[3] + 2;
      if (y + h > this.py + this.ph - 4) {
         y = this.targetsBtn[1] - h - 2;
      }

      for (int i = 3; i >= 1; i--) {
         Theme.round(ctx, x - i, y - i + 2, x + w + i, y + h + i + 2, 805306368);
      }

      Theme.round(ctx, x, y, x + w, y + h, Theme.withAlpha(-15460835, 0.97F));
      Theme.hGradient(ctx, x + 2, y, x + w - 2, y + 1, Theme.ACCENT_A, Theme.ACCENT_B);
      boolean all = targets.stream().allMatch(tx -> tx.get().get());
      int ry = y + 5;
      this.targetRow(ctx, x, ry, w, Lang.t("All items", "Alle Items"), all, mx, my, () -> {
         for (SettingsScreen.Target tx : targets) {
            tx.set().accept(!all);
         }
      });
      ry += rowH;

      for (SettingsScreen.Target t : targets) {
         boolean on = t.get().get();
         this.targetRow(ctx, x, ry, w, Lang.t(t.en(), t.de()), on, mx, my, () -> t.set().accept(!on));
         ry += rowH;
      }

      this.targetsPopup = new int[]{x, y, x + w, y + h};
   }

   private void targetRow(GuiGraphics ctx, int x, int y, int w, String label, boolean on, int mx, int my, Runnable toggle) {
      boolean hover = inside(mx, my, x + 2, y - 1, x + w - 2, y + 13);
      if (hover) {
         Theme.round(ctx, x + 2, y - 1, x + w - 2, y + 13, Theme.withAlpha(-1, 0.06F));
      }

      Theme.round(ctx, x + 6, y + 2, x + 14, y + 10, on ? Theme.ACCENT_A : -14012870);
      if (on) {
         ctx.drawString(this.font, "✔", x + 7, y + 2, -1, false);
      }

      ctx.drawString(this.font, label, x + 19, y + 2, hover ? -920842 : -6511697, false);
      this.popupHots.add(new SettingsScreen.Hot(x + 2, y - 1, x + w - 2, y + 13, () -> {
         toggle.run();
         this.changed();
      }));
   }

   private static String swingName(ModConfig.SwingStyle style) {
      return switch (style) {
         case DEFAULT -> Lang.t("Default", "Standard");
         case SMOOTH -> Lang.t("Smooth", "Weich");
         case SLASH -> Lang.t("Slash", "Hieb");
         case STAB -> Lang.t("Stab", "Stich");
         case SPIN -> Lang.t("Spin", "Drehung");
         case LIGHT -> Lang.t("Light", "Leicht");
      };
   }

   private void setLanguage(String language) {
      cfg().language = language;
      this.changed();
      this.clearAndInitKeepScroll();
   }

   private void selectBackground(String name) {
      cfg().background = name;
      if (cfg().panelOpacity > 0.75F) {
         cfg().panelOpacity = 0.6F;
      }

      this.changed();
   }

   private void showToast(String text) {
      this.toast = text;
      this.toastUntil = Util.getMillis() + 2500L;
   }

   static SettingsScreen open(Screen parent, String featureId, boolean sounds) {
      soundsView = sounds;
      SettingsScreen s = new SettingsScreen(parent);
      s.focused = featureId != null;
      if (featureId != null) {
         s.selectFeature(featureId);
      } else {
         s.selectFeature(s.selectedFeature().id());
      }

      s.revealSelected = 2;
      return s;
   }

   static List<SettingsScreen.Found> search(String q) {
      if (q.isEmpty()) {
         return List.of();
      } else {
         SettingsScreen s = new SettingsScreen(null);
         List<SettingsScreen.Found> out = new ArrayList<>();

         for (SettingsScreen.Feature f : s.features) {
            String text = f.en() + " " + f.de() + " " + f.descEn() + " " + f.descDe() + " " + String.join(" ", Help.text(f.id()));
            String n = text.toLowerCase(Locale.ROOT)
               .replace("ä", "a")
               .replace("ö", "o")
               .replace("ü", "u")
               .replace("ae", "a")
               .replace("oe", "o")
               .replace("ue", "u")
               .replace("ß", "ss");
            if (n.contains(q)) {
               out.add(new SettingsScreen.Found(f.id(), f.icon(), f.en(), f.de(), f.group() == 3));
            }
         }

         return out;
      }
   }

   void helpForTest() {
      this.helpOpen = true;
   }

   void scrollForTest(float y) {
      this.scroll = this.scrollTarget = y;
   }

   void scrollToEndForTest() {
      this.scrollTarget = 100000.0F;
   }

   static List<String> featureIdsForTest() {
      SettingsScreen s = new SettingsScreen(null);
      return s.features.stream().map(SettingsScreen.Feature::id).toList();
   }

   void scrollBy(float amount) {
      this.scrollTarget += amount;
      this.scroll = this.scrollTarget;
   }

   void setTabForTest(int t) {
      soundsView = false;

      this.selectFeature(switch (t) {
         case 1 -> "background";
         case 2 -> "itemsize";
         case 3 -> "hitcolor";
         case 4 -> "zoom";
         default -> "language";
      });
   }

   void setItemSearchForTest(String text) {
      this.itemSearch.setValue(text);
   }

   void scrollToBottomForTest() {
      this.scroll = this.scrollTarget = 100000.0F;
   }

   static void clearItemSearchForTest() {
      itemSearchText = "";
   }

   void selectFeatureForTest(String id, int group) {
      soundsView = group == 3;
      this.selectFeature(id);
   }

   void openSwingTargetsForTest() {
      this.targetsOpen = true;
   }

   private void clearAndInitKeepScroll() {
      float s = this.scrollTarget;
      this.rebuildWidgets();
      this.scroll = this.scrollTarget = s;
   }

   private int ownSkyImage(GuiGraphics ctx, int y, int mx, int my, String title, String current, Consumer<String> set) {
      Theme.smallText(ctx, this.font, title, this.cx1, y, -10525067, 0.75F, false);
      y += 10;
      List<String[]> images = new ArrayList<>();
      images.add(new String[]{"", Lang.t("Normal", "Normal")});

      for (String name : Backgrounds.list()) {
         images.add(new String[]{name, name.replaceFirst("\\.[^.]*$", "")});
      }

      y = this.pickChips(ctx, y, mx, my, images, current, namex -> {
         set.accept(namex);
         this.changed();
      });
      String add = Lang.t("+ Own image", "+ Eigenes Bild");
      this.button(
         ctx,
         this.cx1,
         y,
         this.font.width(add) + 20,
         16,
         add,
         false,
         mx,
         my,
         () -> FileDialogs.chooseImages(Lang.t("Choose image", "Bild wählen"), Lang.t("Images (PNG, JPG)", "Bilder (PNG, JPG)"), paths -> {
            List<String> names = Backgrounds.importFiles(paths);
            if (!names.isEmpty()) {
               set.accept(names.get(names.size() - 1));
               this.changed();
            }
         })
      );
      return y + 22;
   }

   private void openFileDialog() {
      FileDialogs.chooseImages(
         Lang.t("Choose background image", "Hintergrundbild wählen"),
         Lang.t("Images (PNG, JPG)", "Bilder (PNG, JPG)"),
         paths -> this.imported(Backgrounds.importFiles(paths))
      );
   }

   private void imported(List<String> names) {
      if (names.isEmpty()) {
         this.showToast(Lang.t("No PNG/JPG file found", "Keine PNG/JPG-Datei gefunden"));
      } else {
         this.selectBackground(names.get(names.size() - 1));
         this.showToast(names.size() == 1 ? Lang.t("Image imported", "Bild importiert") : names.size() + Lang.t(" images imported", " Bilder importiert"));
      }
   }

   public void onFilesDrop(List<Path> paths) {
      for (Path p : paths) {
         if (OwnSounds.isAudio(p)) {
            this.openSoundMaker(null, paths);
            return;
         }
      }

      this.imported(Backgrounds.importFiles(paths));
   }

   private void hot(int x1, int y1, int x2, int y2, Runnable action) {
      if (this.visible(y1, y2)) {
         this.hots.add(new SettingsScreen.Hot(x1, y1, x2, y2, action));
      }
   }

   private boolean visible(int y1, int y2) {
      return !this.inContentPass || y2 > this.cy1 && y1 < this.cy2;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (this.waitingKey != null && click.button() != 0) {
         this.bindWaitingKey(Type.MOUSE.getOrCreate(click.button()));
         return true;
      } else if (this.targetsOpen) {
         for (SettingsScreen.Hot h : this.popupHots) {
            if (inside(mx, my, h.x1(), h.y1(), h.x2(), h.y2())) {
               this.playClick();
               h.action().run();
               return true;
            }
         }

         if (this.targetsPopup == null || !inside(mx, my, this.targetsPopup[0], this.targetsPopup[1], this.targetsPopup[2], this.targetsPopup[3])) {
            this.targetsOpen = false;
         }

         return true;
      } else if (click.button() == 1 && Theme.overCount(mx, my, this.countLeft, this.countRight, this.py) && this.minecraft != null) {
         this.playClick();
         this.minecraft.setScreen(new OnlineListScreen(this));
         return true;
      } else {
         if (click.button() == 0) {
            for (SettingsScreen.WheelHot w : this.wheels) {
               int part = ColorWheel.part(mx, my, w.x(), w.y(), w.size());
               if (part >= 0) {
                  this.wheelDrag = w;
                  this.wheelPart = part;
                  this.dragWheel(mx, my);
                  return true;
               }
            }

            for (SettingsScreen.SliderHot s : this.sliders) {
               if (inside(mx, my, s.x1(), s.y1(), s.x2(), s.y2())) {
                  this.dragging = s;
                  s.set().accept(sliderValue(s, mx));
                  return true;
               }
            }

            for (int i = this.hots.size() - 1; i >= 0; i--) {
               SettingsScreen.Hot hx = this.hots.get(i);
               if (inside(mx, my, hx.x1(), hx.y1(), hx.x2(), hx.y2())) {
                  if (!this.hexField.isMouseOver(mx, my)) {
                     this.hexField.setFocused(false);
                  }

                  if (!this.itemSearch.isMouseOver(mx, my)) {
                     this.itemSearch.setFocused(false);
                  }

                  if (!this.particleSearch.isMouseOver(mx, my)) {
                     this.particleSearch.setFocused(false);
                  }

                  if (!this.ttField.isMouseOver(mx, my)) {
                     this.ttField.setFocused(false);
                  }

                  if (!this.nickField.isMouseOver(mx, my)) {
                     this.nickField.setFocused(false);
                  }

                  if (!this.pocketField.isMouseOver(mx, my)) {
                     this.pocketField.setFocused(false);
                  }

                  if (!this.setupField.isMouseOver(mx, my)) {
                     this.setupField.setFocused(false);
                  }

                  if (!this.autoTextField.isMouseOver(mx, my)) {
                     this.autoTextField.setFocused(false);
                  }

                  if (!this.profileNameField.isMouseOver(mx, my)) {
                     this.profileNameField.setFocused(false);
                     this.editingProfile = 0;
                  }

                  if (!this.quietActions.contains(hx.action())) {
                     this.playClick();
                  }

                  hx.action().run();
                  return true;
               }
            }

            if (inside(mx, my, this.px, this.py, this.px + this.pw, this.py + 30)) {
               this.startMove(mx, my);
               return true;
            }
         }

         if (!this.hexField.isMouseOver(mx, my)
            && (!this.itemSearch.visible || !this.itemSearch.isMouseOver(mx, my))
            && (!this.particleSearch.visible || !this.particleSearch.isMouseOver(mx, my))
            && (!this.ttField.visible || !this.ttField.isMouseOver(mx, my))
            && (!this.nickField.visible || !this.nickField.isMouseOver(mx, my))
            && (!this.pocketField.visible || !this.pocketField.isMouseOver(mx, my))
            && (!this.setupField.visible || !this.setupField.isMouseOver(mx, my))
            && (!this.autoTextField.visible || !this.autoTextField.isMouseOver(mx, my))
            && (!this.profileNameField.visible || !this.profileNameField.isMouseOver(mx, my))) {
            this.hexField.setFocused(false);
            this.itemSearch.setFocused(false);
            this.particleSearch.setFocused(false);
            this.ttField.setFocused(false);
            this.nickField.setFocused(false);
            this.pocketField.setFocused(false);
            this.setupField.setFocused(false);
            this.autoTextField.setFocused(false);
            this.autoTextEditing = -1;
            this.profileNameField.setFocused(false);
            this.editingProfile = 0;
            this.setFocused(null);
         }

         return super.mouseClickedScaled(click, doubled);
      }
   }

   private void dragWheel(double mx, double my) {
      SettingsScreen.WheelHot w = this.wheelDrag;
      int col = ColorWheel.pick(this.wheelPart, mx, my, w.x(), w.y(), w.size(), w.current()[0]);
      w.current()[0] = col;
      w.set().accept(col);
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.wheelDrag != null) {
         this.dragWheel(click.x(), click.y());
         return true;
      } else if (this.dragging != null) {
         this.dragging.set().accept(sliderValue(this.dragging, click.x()));
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      this.dragging = null;
      this.wheelDrag = null;
      if (this.pendingSize != null) {
         cfg().menuSize = this.pendingSize;
         this.pendingSize = null;
         this.changed();
         this.clearAndInitKeepScroll();
         return true;
      } else {
         return super.mouseReleasedScaled(click);
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX < this.dx1) {
         this.tileScrollTarget -= (float)vertical * 30.0F;
      } else {
         this.scrollTarget -= (float)vertical * 30.0F;
      }

      return true;
   }

   private static float sliderValue(SettingsScreen.SliderHot s, double mx) {
      return (float)Math.max(0.0, Math.min(1.0, (mx - s.vx1()) / Math.max(1, s.vx2() - s.vx1())));
   }

   public boolean keyPressed(KeyEvent input) {
      if (this.targetsOpen && input.isEscape()) {
         this.targetsOpen = false;
         return true;
      } else if (this.recordAutoTextKey(input)) {
         return true;
      } else if (this.waitingKey != null) {
         if (input.isEscape()) {
            this.waitingKey = null;
         } else {
            this.bindWaitingKey(InputConstants.getKey(input));
         }

         return true;
      } else if (!this.hexField.isFocused() || input.key() != 257 && input.key() != 335) {
         if (!this.profileNameField.isFocused()
               && !this.ttField.isFocused()
               && !this.nickField.isFocused()
               && !this.pocketField.isFocused()
               && !this.setupField.isFocused()
               && !this.autoTextField.isFocused()
            || input.key() != 257 && input.key() != 335) {
            return super.keyPressed(input);
         } else {
            this.profileNameField.setFocused(false);
            this.ttField.setFocused(false);
            this.nickField.setFocused(false);
            this.pocketField.setFocused(false);
            this.setupField.setFocused(false);
            this.autoTextField.setFocused(false);
            this.autoTextEditing = -1;
            this.editingProfile = 0;
            this.setFocused(null);
            return true;
         }
      } else {
         this.applyHex();
         return true;
      }
   }

   public void onClose() {
      if (this.dirty) {
         cfg().save();
         this.dirty = false;
      }

      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }

      if (this.minecraft != null && this.minecraft.getOverlay() == null) {
         boolean reloading = GlowOres.apply(this.minecraft);
         if (!reloading && AncientColor.needsReload()) {
            this.minecraft.reloadResourcePacks();
         }
      }
   }

   private void applyOrQueue(List<String> ids) {
      List<String> packIds = GlintColor.take(ids);
      if (this.parent instanceof StylesScreen styles) {
         styles.queuePackIds(packIds);
      } else {
         StyleSwitcher.applyPackIds(this.minecraft, packIds);
      }
   }

   private void playClick() {
      if (cfg().sounds) {
         Compat.playClick();
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private record Feature(
      String id,
      int group,
      Item icon,
      String en,
      String de,
      String descEn,
      String descDe,
      Supplier<String> status,
      Supplier<Boolean> on,
      Consumer<Boolean> setOn,
      SettingsScreen.Renderer render
   ) {
   }

   record Found(String id, Item icon, String en, String de, boolean sounds) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private interface PreviewBox {
      int draw(int var1);
   }

   private interface Renderer {
      int render(GuiGraphics var1, int var2, int var3, int var4);
   }

   private record SliderHot(int x1, int y1, int x2, int y2, int vx1, int vx2, Consumer<Float> set) {
   }

   private record Target(String en, String de, Supplier<Boolean> get, Consumer<Boolean> set) {
   }

   private record WheelHot(int x, int y, int size, int[] current, IntConsumer set) {
   }
}
