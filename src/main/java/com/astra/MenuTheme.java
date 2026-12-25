package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The look of the astra menu, and optionally of every vanilla button and the pause menu. A theme is a
 * palette; every colour the menu draws comes from here, so switching themes recolours everything.
 * Saved in config/astra/menu.json.
 */
public final class MenuTheme {
   public record Palette(
      String id, String name, int panel, int card, int cardHover, int faint, int edge, int edgeSoft, int edgeHover, int edgeStrong,
      int accent, int accentHover, int accent2, int text, int subtext
   ) {
   }

   public static final List<Palette> THEMES = List.of(
      new Palette("astra", "Astra", 0xE0101014, 0x30FFFFFF, 0x50FFFFFF, 0x20FFFFFF, 0x40FFFFFF, 0x60FFFFFF, 0xA0FFFFFF, 0x70FFFFFF,
         0xFFFF7EB6, 0xFFFF9CC8, 0xFFFFB3D5, 0xFFEDEBF2, 0xFFA9A7B6),
      new Palette("midnight", "Midnight", 0xB0060B1A, 0x3047A3FF, 0x5047A3FF, 0x2047A3FF, 0x4066B8FF, 0x6066B8FF, 0xA08CCBFF, 0x7066B8FF,
         0xFF3D9BFF, 0xFF6BB5FF, 0xFF4FE3FF, 0xFFE3EEFF, 0xFF9DB0CC),
      new Palette("crimson", "Crimson", 0xB0180508, 0x30FF4D5E, 0x50FF4D5E, 0x20FF4D5E, 0x40FF6B78, 0x60FF6B78, 0xA0FF9AA3, 0x70FF6B78,
         0xFFFF3B4E, 0xFFFF6B78, 0xFFFF8A3D, 0xFFFFE5E7, 0xFFCCA3A8),
      new Palette("emerald", "Emerald", 0xB0041510, 0x3036E08A, 0x5036E08A, 0x2036E08A, 0x4052E8A0, 0x6052E8A0, 0xA08CF5C2, 0x7052E8A0,
         0xFF22C77A, 0xFF4FE3A0, 0xFFB7F545, 0xFFE3FFF0, 0xFF9CCCB4),
      new Palette("sunset", "Sunset", 0xB01C0A04, 0x30FF9F43, 0x50FF9F43, 0x20FF9F43, 0x40FFB36B, 0x60FFB36B, 0xA0FFD2A3, 0x70FFB36B,
         0xFFFF7A2E, 0xFFFF9F5C, 0xFFFF4D8D, 0xFFFFF1E6, 0xFFCCB09C),
      new Palette("sakura", "Sakura", 0xB01A0812, 0x30FF8FC7, 0x50FF8FC7, 0x20FF8FC7, 0x40FFA8D3, 0x60FFA8D3, 0xA0FFD1E8, 0x70FFA8D3,
         0xFFFF6FB5, 0xFFFF9ACB, 0xFFC38CFF, 0xFFFFEAF4, 0xFFD1A8BE),
      new Palette("ocean", "Ocean", 0xB0021416, 0x302DD4D4, 0x502DD4D4, 0x202DD4D4, 0x4046E0E0, 0x6046E0E0, 0xA09CF5F5, 0x7046E0E0,
         0xFF14B8C7, 0xFF3FD4E0, 0xFF5B8CFF, 0xFFE3FDFF, 0xFF9CC7CC),
      new Palette("mono", "Mono", 0xC0080808, 0x28FFFFFF, 0x48FFFFFF, 0x18FFFFFF, 0x38FFFFFF, 0x58FFFFFF, 0xA0FFFFFF, 0x70FFFFFF,
         0xFFE6E6E6, 0xFFFFFFFF, 0xFFBDBDBD, 0xFFF2F2F2, 0xFFA6A6A6),
      new Palette("glass", "Glass", 0x40101018, 0x22FFFFFF, 0x40FFFFFF, 0x14FFFFFF, 0x50FFFFFF, 0x70FFFFFF, 0xC0FFFFFF, 0x80FFFFFF,
         0xFFC9B8FF, 0xFFE0D6FF, 0xFF9DEBFF, 0xFFFFFFFF, 0xFFD0CCE0),
      make("rainy", "Rainy", 0x0A1018, 0x7FA8D8, 0xA8C8E8, 0xE6EEF8, 0x9AA8BC),
      make("aurora", "Aurora", 0x07161A, 0x2EE6A8, 0x8A7BFF, 0xE3FFF6, 0x9CC7B8),
      make("rosegold", "Rose Gold", 0x1A0F10, 0xF2A7A0, 0xFFD6A5, 0xFFEDEA, 0xCCA8A4),
      make("lava", "Lava", 0x1A0804, 0xFF5A1F, 0xFFC107, 0xFFE9DC, 0xCCA58F),
      make("forest", "Forest", 0x06120A, 0x4CAF50, 0xC6E04A, 0xE5F5E6, 0x9DBBA0),
      make("ice", "Ice", 0x07131C, 0x7FD6FF, 0xC4F1FF, 0xEAF8FF, 0xA5C3D3),
      make("cyber", "Cyber", 0x0A0612, 0xFF2BD6, 0x00F0FF, 0xFBE9FF, 0xB79CC4),
      make("nebula", "Nebula", 0x0D0820, 0x8F5BFF, 0xFF5BA8, 0xEDE6FF, 0xB3A5D6),
      make("coffee", "Coffee", 0x150E09, 0xC58B5A, 0xE8C39E, 0xF3E7DB, 0xBFA58F),
      make("gold", "Gold", 0x14110A, 0xE6B800, 0xFFE066, 0xFFF6D6, 0xC9B880),
      // more presets
      make("style_glass", "Ice Glass", 0x0E1220, 0x75D4FF, 0x9DEBFF, 0xF2F6FF, 0xB7C0D6),
      make("style_christmas", "Christmas", 0x0C1A10, 0xE8364F, 0x3FBF6A, 0xFFF2F2, 0xC9B0B0),
      make("style_crimson", "Scarlet", 0x1A0A0C, 0xFF5A6E, 0xFF9A8A, 0xFFE8E8, 0xCCA6A6),
      make("style_amethyst", "Amethyst", 0x120A1C, 0xB388FF, 0xE0B3FF, 0xF3EAFF, 0xBBA6CC),
      make("style_amber", "Amber", 0x1A1206, 0xFFB547, 0xFFD58A, 0xFFF4E0, 0xCCB48F),
      // the looks of the Design presets
      make("clan", "Clan", 0x0F2A1A, 0x5CE894, 0x3DDC84, 0xEAF6EE, 0x9CBFAA),
      make("studio", "Studio", 0x101116, 0x75D4FF, 0xB4E7FF, 0xF4F4F7, 0xBCBECA),
      make("frost", "Frost", 0x15181D, 0x0A84FF, 0x64D2FF, 0xFFFFFF, 0x98989D)
   );

   /** A palette from a few colours: the see-through card and line tints are made from the accent. */
   private static Palette make(String id, String name, int panelRgb, int accentRgb, int accent2Rgb, int textRgb, int subRgb) {
      int light = mixRgb(accentRgb, 0xFFFFFF, 0.35F);
      int lighter = mixRgb(accentRgb, 0xFFFFFF, 0.6F);
      return new Palette(id, name, 0xB0000000 | panelRgb, 0x30000000 | accentRgb, 0x50000000 | accentRgb, 0x20000000 | accentRgb,
         0x40000000 | light, 0x60000000 | light, 0xA0000000 | lighter, 0x70000000 | light,
         0xFF000000 | accentRgb, 0xFF000000 | light, 0xFF000000 | accent2Rgb, 0xFF000000 | textRgb, 0xFF000000 | subRgb);
   }

   /** The menu's own look (shell style) as [background, card, card hover, line, grey text], without the rank tint. */
   public static int[] shellColors(int style) {
      return SHELL[Math.floorMod(style, SHELL.length)].clone();
   }

   private static Palette current = THEMES.get(0);
   /** Draw vanilla buttons (pause menu, title screen, every other screen) in the theme. */
   public static boolean themedButtons = true;
   /** Behind the pause menu: 0 = the game, lightly dimmed and not blurred; 1 = the starry title background; 2 = vanilla blur. */
   public static int pauseStyle = 0;
   /** Title screen / server list background: AuroraScene.NAMES (0 = rotate through the aurora scenes). */
   public static int titleScene = 4;
   /** Astra's own calm background (AstraBackdrop) behind the server list and other menus without a world. */
   public static boolean menuBackdrop = true;
   /** Astra menu layout: 0 = pages in a sidebar on the left, 1 = pages as tabs along the top. */
   public static int navLayout = 0;
   public static final String[] NAV_LAYOUTS = {"Sidebar", "Top bar"};
   public static final String[] PAUSE_STYLES = {"See-through", "Stars", "Vanilla"};
   /** The menu's own look (right shift / O menu): background, cards, lines, grey text. */
   public static final String[] SHELL_STYLES = {"Dark", "OLED", "Glass", "Slate", "Contrast", "Mint Glass", "Studio", "Frost", "Clean Glass", "Clean"};
   private static final int[][] SHELL = {
      {0xE00A0A0E, 0xFF141418, 0xFF1C1C22, 0x1AFFFFFF, 0xFF8C8C98},
      {0xFF000000, 0xFF050506, 0xFF0E0E11, 0x16FFFFFF, 0xFF7C7C86},
      {0x9A0A0A10, 0x22FFFFFF, 0x34FFFFFF, 0x26FFFFFF, 0xFFB4B4C0},
      {0xE0111522, 0xFF1A1F2E, 0xFF222839, 0x22FFFFFF, 0xFF94A0B8},
      // Contrast: clear card edges and bright grey text, easier to read.
      {0xFF0B0B10, 0xFF1E1E27, 0xFF2C2C38, 0x55FFFFFF, 0xFFD2D2DC},
      // Mint Glass: dark green see-through glass with light mint edges.
      {0x8C153622, 0x3A34D06A, 0x5234D06A, 0x59A8F0C4, 0xFF9CBFAA},
      // Studio: near-black, slightly see-through frame with solid graphite cards and clear grey lines.
      {0xD1101116, 0xFF1B1C22, 0xFF25262D, 0x6034363F, 0xFF9C9EAA},
      // Frost: frosted dark glass, faint white cards and hairline edges.
      {0x8C15181D, 0x10FFFFFF, 0x24FFFFFF, 0x24FFFFFF, 0xFF98989D},
      // Clean Glass: see-through navy glass, calm slate cards and light hairline edges.
      {0x7A0B111D, 0x701B2232, 0x92273147, 0x6ED2DAEA, 0xFFAFB8CA},
      // Clean: the studio look. A very see-through window over the blurred game, half see-through grey cards, hairline edges.
      {0x2E18191F, 0x7D22232B, 0x922B2D37, 0x26FFFFFF, 0xFF9CA3AF}
   };

   /** The menu style that matches the studio look (Clean). */
   public static final int CLEAN = 9;

   public static boolean clean() {
      load();
      return shellStyle == CLEAN;
   }

   /**
    * A Design preset: a whole look in one click (theme, menu style, accent, pages, layout and the vanilla buttons).
    * accent -1 = the theme's own.
    */
   public record Preset(String name, String desc, String theme, int shell, int accent, int nav, int layout,
                        int btnColor, int btnOpacity, int btnRound, int btnBorder, int btnGrow, int btnAnim) {
      public Palette palette() {
         return THEMES.stream().filter(t -> t.id().equals(this.theme)).findFirst().orElse(THEMES.get(0));
      }

      /** True when the menu looks like this preset right now. */
      public boolean active() {
         load();
         return current.id().equals(this.theme) && shellStyle == this.shell && customAccent == this.accent && navLayout == this.nav
            && layout == this.layout && btnColor == this.btnColor && btnRound == this.btnRound && btnBorder == this.btnBorder;
      }
   }

   public static final List<Preset> PRESETS = List.of(
      new Preset("Astra", "The default look: dark, pink accent", "astra", 0, -1, 0, 0, 0, 2, 2, 1, 1, 1),
      new Preset("Clan", "Green glass with a mint accent and soft corners", "clan", 5, -1, 0, 0, 7, 2, 2, 1, 1, 1),
      new Preset("Studio", "Graphite and ice blue, crisp lines and small corners", "studio", 6, -1, 0, 0, 2, 3, 1, 2, 0, 2),
      new Preset("Frost", "Frosted glass, system blue and big round corners", "frost", 7, -1, 0, 0, 1, 1, 3, 1, 1, 1)
   );

   /**
    * A ready-made style: a colour palette plus a menu style, one click in Design › Styles. glass = the
    * see-through glass menu style, otherwise a solid dark one.
    */
   public record Style(String name, String desc, Palette palette, int shell, boolean glass, int fx) {
      public Style(String name, String desc, Palette palette, int shell, boolean glass) {
         this(name, desc, palette, shell, glass, 0);
      }

      /** The five colours of its swatch strip: background, deeper background, accent, accent shade, card. */
      public int[] swatches() {
         int bg = this.palette.panel() & 0xFFFFFF;
         int acc = this.palette.accent() & 0xFFFFFF;
         return new int[]{
            0xFF000000 | mixRgb(bg, 0x000000, 0.25F),
            0xFF000000 | mixRgb(bg, acc, 0.08F),
            0xFF000000 | acc,
            0xFF000000 | mixRgb(acc, bg, 0.45F),
            0xFF000000 | mixRgb(bg, acc, 0.18F)
         };
      }

      /** True when the menu uses this style right now. */
      public boolean active() {
         load();
         return current.id().equals(this.palette.id()) && shellStyle == this.shell && customAccent == -1 && Effects.menuFx == this.fx;
      }
   }

   /** An animated style: a theme's colours plus a moving effect inside the menu (Ambience). */
   private static Style animated(String name, String desc, String paletteId, int fx) {
      Palette p = THEMES.stream().filter(t -> t.id().equals(paletteId)).findFirst().orElse(THEMES.get(0));
      return new Style(name, desc, p, 0, false, fx);
   }

   private static Style style(String name, String desc, int bg, int accent, int accent2, boolean glass) {
      String id = "s_" + name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
      int text = mixRgb(accent, 0xFFFFFF, 0.9F);
      int sub = mixRgb(accent, 0x9AA0AA, 0.75F);
      return new Style(name, desc, make(id, name, bg, accent, accent2, text, sub), glass ? 2 : 0, glass);
   }

   public static final List<Style> STYLES = List.of(
      new Style("Clean", "Glassy and clean: see-through window over the blurred game, soft cards, light edges", THEMES.get(0), CLEAN, true),
      animated("Rainy", "Rain, mist and far lightning", "rainy", 1),
      animated("Sakura", "Cherry petals in the wind", "sakura", 2),
      animated("Polar Lights", "Northern lights over stars", "aurora", 3),
      new Style("Clean Glass", "See-through navy glass, light edges, clean and calm", make("s_clean_glass", "Clean Glass", 0x0B111D, 0xE6ECF7, 0x9FB2D6, 0xEEF2F9, 0xA9B3C6), 8, true),
      style("Violet Haze", "Soft violet behind glass", 0x0B0D1A, 0x7C6CFF, 0xB3A6FF, true),
      style("Synth Cyan", "Bright cyan, retro night", 0x07101A, 0x22D3EE, 0x7DE8F7, true),
      style("Peony", "Warm pink petals", 0x140A10, 0xEC4899, 0xF9A8D4, true),
      style("Campfire", "Glowing orange embers", 0x140C06, 0xF97316, 0xFDBA74, true),
      style("Jade", "Calm green stone", 0x06120D, 0x10B981, 0x6EE7B7, true),
      style("Dusk", "Deep blue-violet evening", 0x0B0B1A, 0x6366F1, 0xA5B4FC, true),
      style("Orchid", "Electric purple bloom", 0x12081A, 0xD946EF, 0xF0ABFC, true),
      style("Deep Sea", "Clear sapphire water", 0x060C1A, 0x3B82F6, 0x93C5FD, true),
      style("Ruby", "Rich red gemstone", 0x140808, 0xEF4444, 0xFCA5A5, true),
      style("Toxic", "Acid green glow", 0x0B1006, 0x84CC16, 0xD9F99D, true),
      style("Honey", "Golden and sweet", 0x141006, 0xFBBF24, 0xFDE68A, true),
      style("Polar", "Icy mint light", 0x061210, 0x5EEAD4, 0xCCFBF1, true),
      style("Graphite", "Clean neutral dark", 0x0E0E10, 0xE5E7EB, 0x9CA3AF, false),
      style("Steel", "Cool grey with a blue spark", 0x111318, 0x3B82F6, 0x60A5FA, false),
      style("Latte", "Coffee brown and cream", 0x140D0A, 0xFDBA8C, 0xC08A6A, false),
      style("Lagoon", "One calm deep blue", 0x0B1220, 0x4F86F7, 0x9DB8F9, false),
      style("Lavender", "Quiet dusty lilac", 0x130F17, 0xD0A0E8, 0xE8CFF3, false),
      style("Moss", "Soft forest green", 0x0D130E, 0x8BC48F, 0xC3E3C5, false),
      style("Desert", "Sand and warm gold", 0x15110C, 0xE0AA5E, 0xF0D3A3, false),
      style("Inkwell", "Pitch black with cyan ink", 0x050508, 0x06B6D4, 0x67E8F9, false),
      style("Merlot", "Dark wine and bronze", 0x140A0A, 0xE08A4A, 0xF0B88A, false),
      style("Iron", "Brushed metal grey-blue", 0x121417, 0xB8CADB, 0xDCE6F0, false),
      style("Army", "Muted field green", 0x111108, 0xB8B84A, 0xDADA8C, false),
      style("Velvet", "Royal deep purple", 0x150C17, 0x9B4FB0, 0xC99AD8, false)
   );

   /** Switches the menu to this style (theme colours + menu style, the theme's own accent). */
   public static void apply(Style st) {
      load();
      current = st.palette();
      shellStyle = st.shell();
      customAccent = -1;
      if (st.shell() == CLEAN && glass < 2) {
         // The clean look needs its glass sheen.
         glass = 2;
      }
      Ambience.pick(st.fx());
      save();
   }

   /** Switches the whole look to this preset. */
   public static void apply(Preset p) {
      load();
      current = p.palette();
      shellStyle = p.shell;
      customAccent = p.accent;
      navLayout = p.nav;
      layout = p.layout;
      btnColor = p.btnColor;
      btnOpacity = p.btnOpacity;
      btnRound = p.btnRound;
      btnBorder = Math.max(1, p.btnBorder);
      btnGrow = Math.max(1, p.btnGrow);
      btnAnim = p.btnAnim;
      Ambience.pick(0);
      save();
   }
   /** How the Modules / Looks pages lay out modules: big cards, or a compact list (more on screen at once). */
   public static final String[] LAYOUTS = {"Cards", "List"};
   public static int layout;
   public static int shellStyle = CLEAN;
   /** The whole menu: Glass (default), Graphite, or Classic (the menu before 2.2, with all its own styles). */
   public static int menuLook = 0;
   public static final String[] MENU_LOOKS = {"Glass", "Graphite", "Classic"};

   /** Glass or Graphite (the new menus), not Classic. */
   public static boolean lab() {
      load();
      return menuLook < 2;
   }
   /** Your own accent colour instead of the theme's (-1 = the theme's). */
   public static int customAccent = -1;

   // Button look (Appearance settings): colour, opacity, corner roundness, border, hover growth and hover speed.
   public static final String[] BTN_COLOR_NAMES = {"Navy", "Black", "Slate", "Theme accent", "Purple", "Blue", "Green", "Red", "Pink", "White"};
   public static final int[] BTN_COLORS = {0x0D1424, 0x050505, 0x1B1F2A, -1, 0x1C1238, 0x0C2038, 0x0C2A1C, 0x30101A, 0x341326, 0xE8ECF4};
   public static final String[] BTN_OPACITY_NAMES = {"25%", "40%", "60%", "80%", "100%"};
   public static final float[] BTN_OPACITY = {0.25F, 0.40F, 0.60F, 0.80F, 1.0F};
   public static final String[] BTN_ROUND_NAMES = {"Square", "Slight", "Soft", "Round", "Pill"};
   public static final String[] BTN_BORDER_NAMES = {"Off", "Soft", "Bright"};
   public static final float[] BTN_BORDER = {0.0F, 1.0F, 1.9F};
   public static final String[] BTN_GROW_NAMES = {"Off", "Small", "Medium", "Big"};
   public static final float[] BTN_GROW = {0.0F, 0.04F, 0.07F, 0.11F};
   public static final String[] BTN_ANIM_NAMES = {"Slow", "Smooth", "Fast", "Instant"};
   public static final float[] BTN_ANIM = {7.0F, 16.0F, 34.0F, 200.0F};
   public static int btnColor = 1;
   public static int btnOpacity = 1;
   public static int btnRound = 3;
   public static int btnBorder = 1;
   public static int btnGrow = 1;
   public static int btnAnim = 1;
   /** Glass look on the menu cards: a light sheen at the top, a bright edge, and a shine sweeping over hovered cards. */
   public static final String[] GLASS_NAMES = {"Off", "Light", "Medium", "Strong"};
   public static final float[] GLASS = {0.0F, 0.35F, 0.65F, 1.0F};
   public static int glass = 2;
   private static boolean cleanLookSet;
   /** FPS check: a green / yellow / red dot on every style card (how heavy it is for your FPS). */
   public static boolean fpsCheck = true;
   /** Auto match: picking a crystal style picks the anchor and fire in the same colour too. */
   public static boolean autoMatch = true;
   public static final int[] ACCENTS = {-1, 0xFF7EB6, 0x9D7BFF, 0x3D9BFF, 0x2DD4D4, 0x36E08A, 0xFFD25C, 0xFF9F43, 0xFF3B4E, 0xFF8FC7, 0xFFFFFF};
   public static final String[] ACCENT_NAMES = {"Theme", "Rose", "Violet", "Blue", "Cyan", "Green", "Gold", "Orange", "Red", "Pink", "White"};
   private static boolean loaded;

   private MenuTheme() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("menu.json");
   }

   public static Palette current() {
      load();
      return current;
   }

   /** A theme swatch in Design: its colours, its own accent too (an accent picked earlier, e.g. at first start, would hide the change). */
   public static void set(Palette p) {
      load();
      current = p;
      customAccent = -1;
      Ambience.pick(0);
      save();
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            String id = o.has("theme") ? o.get("theme").getAsString() : "astra";
            // Themes saved under an older id prefix (x_glass, x_amber ...) are the style_ themes now.
            String alt = id.contains("_") ? "style_" + id.substring(id.indexOf('_') + 1) : id;
            current = THEMES.stream().filter(t -> t.id().equals(id)).findFirst()
               .or(() -> STYLES.stream().map(Style::palette).filter(t -> t.id().equals(id)).findFirst())
               .or(() -> THEMES.stream().filter(t -> t.id().equals(alt)).findFirst()).orElse(THEMES.get(0));
            themedButtons = !o.has("themed_buttons") || o.get("themed_buttons").getAsBoolean();
            pauseStyle = o.has("pause_style") ? Math.floorMod(o.get("pause_style").getAsInt(), PAUSE_STYLES.length) : 0;
            titleScene = o.has("title_scene") ? Math.floorMod(o.get("title_scene").getAsInt(), AuroraScene.NAMES.length) : 4;
            // 2.2.1: the Astra background becomes the title background once for everyone; a later pick stays.
            if (!o.has("astra_title_v1")) {
               titleScene = 4;
            }
            menuBackdrop = !o.has("menu_backdrop") || o.get("menu_backdrop").getAsBoolean();
            navLayout = o.has("nav_layout") ? Math.floorMod(o.get("nav_layout").getAsInt(), NAV_LAYOUTS.length) : 0;
            menuLook = o.has("menu_look") ? Math.floorMod(o.get("menu_look").getAsInt(), MENU_LOOKS.length) : 0;
            shellStyle = o.has("shell_style") ? Math.floorMod(o.get("shell_style").getAsInt(), SHELL_STYLES.length) : 0;
            layout = o.has("layout") ? Math.floorMod(o.get("layout").getAsInt(), LAYOUTS.length) : 0;
            customAccent = o.has("accent") ? o.get("accent").getAsInt() : -1;
            btnColor = idx(o, "btn_color", btnColor, BTN_COLORS.length);
            btnOpacity = idx(o, "btn_opacity", btnOpacity, BTN_OPACITY.length);
            btnRound = idx(o, "btn_round", btnRound, BTN_ROUND_NAMES.length);
            btnBorder = idx(o, "btn_border", btnBorder, BTN_BORDER.length);
            btnGrow = idx(o, "btn_grow", btnGrow, BTN_GROW.length);
            btnAnim = idx(o, "btn_anim", btnAnim, BTN_ANIM.length);
            glass = idx(o, "glass", glass, GLASS.length);
            if (!o.has("design_v2")) {
               // 2.2.4 defaults (black, 40%, round, soft, small, smooth, medium glass) for every value still at the old default.
               if (btnColor == 0) btnColor = 1;
               if (btnOpacity == 2) btnOpacity = 1;
               if (btnRound == 2) btnRound = 3;
            }
            // These can't be off any more: the lowest choice is the first one that is on.
            btnBorder = Math.max(1, btnBorder);
            btnGrow = Math.max(1, btnGrow);
            glass = Math.max(1, glass);
            themedButtons = true;
            fpsCheck = !o.has("fps_check") || o.get("fps_check").getAsBoolean();
            if (!o.has("clean_look")) {
               // Once for everyone: the new clean look (see-through window, blurred game, glass sheen).
               shellStyle = CLEAN;
               glass = 2;
               cleanLookSet = true;
            }
            autoMatch = !o.has("auto_match") || o.get("auto_match").getAsBoolean();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read menu.json: {}", e.toString());
      }

      if (cleanLookSet) {
         cleanLookSet = false;
         save();
      }
   }

   private static int idx(JsonObject o, String key, int def, int n) {
      return o.has(key) ? Math.floorMod(o.get(key).getAsInt(), n) : def;
   }

   /** Whether the menus without a world use Astra's own background (AstraBackdrop). */
   public static boolean menuBackdrop() {
      load();
      return menuBackdrop;
   }

   /** Hover speed of the buttons (higher = faster). */
   public static float btnAnimSpeed() {
      load();
      return BTN_ANIM[btnAnim];
   }

   /** How much a button grows at full hover (fraction of its size). */
   public static float btnGrowAmount() {
      load();
      return BTN_GROW[btnGrow];
   }

   public static void save() {
      load();
      try {
         JsonObject o = new JsonObject();
         o.addProperty("theme", current.id());
         o.addProperty("themed_buttons", themedButtons);
         o.addProperty("pause_style", pauseStyle);
         o.addProperty("title_scene", titleScene);
         o.addProperty("astra_title_v1", true);
         o.addProperty("design_v2", true);
         o.addProperty("menu_backdrop", menuBackdrop);
         o.addProperty("nav_layout", navLayout);
         o.addProperty("shell_style", shellStyle);
         o.addProperty("menu_look", menuLook);
         o.addProperty("layout", layout);
         o.addProperty("accent", customAccent);
         o.addProperty("btn_color", btnColor);
         o.addProperty("btn_opacity", btnOpacity);
         o.addProperty("btn_round", btnRound);
         o.addProperty("btn_border", btnBorder);
         o.addProperty("btn_grow", btnGrow);
         o.addProperty("btn_anim", btnAnim);
         o.addProperty("glass", glass);
         o.addProperty("clean_look", true);
         o.addProperty("fps_check", fpsCheck);
         o.addProperty("auto_match", autoMatch);
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save menu.json: {}", e.toString());
      }
   }

   public static int panel() { return current().panel(); }
   public static int card() { return current().card(); }
   public static int cardHover() { return current().cardHover(); }
   public static int faint() { return current().faint(); }
   public static int edge() { return current().edge(); }
   public static int edgeSoft() { return current().edgeSoft(); }
   public static int edgeHover() { return current().edgeHover(); }
   public static int edgeStrong() { return current().edgeStrong(); }
   /** A theme or accent was picked in Design (not the standard look). */
   public static boolean themePicked() {
      load();
      return current != THEMES.get(0) || customAccent >= 0;
   }

   public static int accent() {
      int rank = rankColour();
      return rank >= 0 ? 0xFF000000 | rank : customAccent >= 0 ? 0xFF000000 | customAccent : current().accent();
   }
   public static int shellBg() { load(); return rankTint(SHELL[shellStyle][0], 0.10F); }
   public static int shellCard() { load(); return rankTint(SHELL[shellStyle][1], 0.14F); }
   public static int shellCardHover() { load(); return rankTint(SHELL[shellStyle][2], 0.18F); }
   public static int shellLine() { load(); return rankTint(SHELL[shellStyle][3], 0.35F); }

   private static int cachedRank = -1;
   private static long rankCheckedAt;

   /**
    * Rank design: your highest Astra rank (Owner, Administrator…) colours the menu. -1 = none or
    * switched off (Design › Rank colours). Checked once a second, not on every draw.
    */
   public static int rankColour() {
      if (!Effects.rankTheme) {
         return -1;
      }

      // A theme, style or accent you picked yourself in Design wins over the rank colour.
      load();
      if (current != THEMES.get(0) || customAccent >= 0) {
         return -1;
      }

      long now = System.currentTimeMillis();
      if (now - rankCheckedAt > 1000L) {
         rankCheckedAt = now;
         PlayerRanks.Rank r = PlayerRanks.mine();
         cachedRank = r == null ? -1 : r.colour;
      }

      return cachedRank;
   }

   /** The colour moved a bit towards the rank colour (alpha kept). */
   private static int rankTint(int c, float t) {
      int rank = rankColour();
      return rank < 0 ? c : (c & 0xFF000000) | (lerp(c, rank, t) & 0xFFFFFF);
   }
   public static int shellSub() { load(); return SHELL[shellStyle][4]; }

   /** Index of the current accent in ACCENTS (0 = the theme's own). */
   public static int accentIndex() {
      load();
      for (int i = 0; i < ACCENTS.length; i++) {
         if (ACCENTS[i] == customAccent) {
            return i;
         }
      }

      // An own colour (setup screen) isn't in the list: cycling then starts again at "Theme".
      return 0;
   }

   /** Blends a towards b by t (0..1), alpha included. */
   public static int lerp(int a, int b, float t) {
      int out = 0;
      for (int sh = 0; sh < 32; sh += 8) {
         int x = a >>> sh & 255;
         int y = b >>> sh & 255;
         out |= Math.round(x + (y - x) * t) << sh;
      }

      return out;
   }
   public static int accentHover() {
      int rank = rankColour();
      if (rank < 0 && customAccent >= 0) {
         return 0xFF000000 | lerp(customAccent, 0xFFFFFF, 0.25F) & 0xFFFFFF;
      }

      return rank >= 0 ? (current().accentHover() & 0xFF000000) | (lerp(rank, 0xFFFFFF, 0.2F) & 0xFFFFFF) : current().accentHover();
   }
   public static int accent2() {
      return rankColour() < 0 && customAccent >= 0 ? 0xFF000000 | lerp(customAccent, 0xFFFFFF, 0.5F) & 0xFFFFFF : current().accent2();
   }

   /** The colour presets of the setup screen (RGB). */
   public static final int[] SETUP_COLOURS = {0x3D9BFF, 0xFF3B4E, 0x9D7BFF, 0x36E08A, 0x2DD4D4, 0xFF8FC7, 0xFF9F43, 0xFFD25C, 0xFFFFFF};
   public static final String[] SETUP_NAMES = {"Blue", "Red", "Purple", "Green", "Cyan", "Pink", "Orange", "Gold", "White"};

   /** Sets the one accent colour every Astra screen uses (RGB; -1 = the theme's own) and saves it. */
   public static void setAccent(int rgb) {
      load();
      customAccent = rgb < 0 ? -1 : rgb & 0xFFFFFF;
      save();
   }

   /** The accent as RGB without alpha, also when it is the theme's. */
   public static int accentRgb() {
      return accent() & 0xFFFFFF;
   }

   /** Name for the Appearance setting: a preset's name, "Custom" for an own colour, "Theme" for none. */
   public static String accentName() {
      load();
      if (customAccent < 0) {
         return "Theme";
      }

      int i = accentIndex();
      return i > 0 ? ACCENT_NAMES[i] : "Custom";
   }
   public static int text() { return current().text(); }
   public static int subtext() { return current().subtext(); }

   /** A vanilla button drawn in the theme: dark fill, rounded corners, accent rim when hovered. */
   public static void drawButton(GuiGraphics c, int x, int y, int w, int h, boolean hovered, boolean active) {
      int fill = !active ? 0x60000000 : hovered ? withAlpha(accent(), 150) : mix(panel(), 0xC0000000);
      round(c, x, y, w, h, fill);
      int rim = !active ? 0x30FFFFFF : hovered ? accentHover() : edgeSoft();
      outline(c, x, y, w, h, rim);
   }

   /**
    * Glass buttons (title screen, pause menu, every vanilla button): see-through white with a soft
    * rim and round corners; danger = the quit / disconnect button, with a warm rim.
    */
   public static void drawGlass(GuiGraphics c, int x, int y, int w, int h, boolean hovered, boolean active, boolean danger) {
      drawGlass(c, x, y, w, h, hovered ? 1.0F : 0.0F, active, danger, 1.0F);
   }

   /** Glass button with a smooth hover (0..1) and a fade (alpha 0..1, the title screen fade-in), set up in Appearance. */
   public static void drawGlass(GuiGraphics c, int x, int y, int w, int h, float hover, boolean active, boolean danger, float alpha) {
      load();
      float k = Math.max(0.0F, Math.min(1.0F, hover));
      float grow = active ? BTN_GROW[btnGrow] * k : 0.0F;
      float gw = w * grow;
      float gh = h * grow;
      float fx = x - gw / 2.0F;
      float fy = y - gh / 2.0F;
      float fw = w + gw;
      float fh = h + gh;
      float r = switch (btnRound) {
         case 0 -> 0.0F;
         case 1 -> 2.0F;
         case 2 -> Math.min(4.5F, fh * 0.24F);
         case 3 -> Math.min(7.0F, fh * 0.34F);
         default -> fh / 2.0F;
      };
      int base = BTN_COLORS[btnColor] == -1 ? accent() & 0xFFFFFF : BTN_COLORS[btnColor];
      // With the standard button colour, a theme or accent picked in Design colours the buttons too
      // (pause menu, title screen, options): a dark shade of the theme's accent, and a rim in its colour.
      // Navy and Black (the default since 2.2.4) are the standard colours; before, only Navy took the tint.
      boolean themed = (btnColor == 0 || btnColor == 1) && (current != THEMES.get(0) || customAccent >= 0);
      int tint = accent() & 0xFFFFFF;
      if (themed) {
         base = mixRgb(base, tint, 0.30F);
      }

      boolean light = ((base >> 16 & 255) + (base >> 8 & 255) + (base & 255)) / 3 > 150;
      float op = BTN_OPACITY[btnOpacity];
      float bd = BTN_BORDER[btnBorder];
      if (active) {
         int fill = fadeA(mixRgb(base, light ? 0xFFFFFF : mixRgb(base, 0xFFFFFF, 0.16F), k), Math.min(1.0F, op * (0.78F + 0.26F * k)) * alpha);
         int rim = danger ? fadeA(mixRgb(0xE07A5A, 0xFF9A72, k), Math.min(1.0F, (0.55F + 0.35F * k) * Math.max(0.4F, bd)) * alpha * (bd == 0.0F ? 0.0F : 1.0F))
            : fadeA(mixRgb(themed ? mixRgb(0xBFD0F0, tint, 0.6F) : 0xBFD0F0, 0xFFFFFF, k * (themed ? 0.5F : 1.0F)), Math.min(1.0F, (0.14F + 0.30F * k + (themed ? 0.08F : 0.0F)) * bd) * alpha);
         smooth(c, fx, fy, fw, fh, r, fill, rim, bd > 0.0F);
         return;
      }

      smooth(c, x, y, w, h, r, fadeA(base, 0.40F * op * alpha), fadeA(0xBFD0F0, 0.08F * bd * alpha), bd > 0.0F);
   }

   /**
    * A rounded box with a 1-pixel border, drawn in real screen pixels (not GUI pixels) with soft anti-aliased
    * corners and edges. r = corner radius in GUI pixels.
    */
   public static void smooth(GuiGraphics c, int x, int y, int w, int h, float r, int fill, int border) {
      smooth(c, (float)x, (float)y, (float)w, (float)h, r, fill, border, true);
   }

   public static void smooth(GuiGraphics c, float x, float y, float w, float h, float r, int fill, int border, boolean hasBorder) {
      // Baked corners (one disc / one ring texture) instead of one fill per screen-pixel row: a glass button used to be
      // hundreds of GUI elements, and Minecraft checks each against all earlier ones - pause and options menus ran at ~70 fps.
      int iw = Math.max(1, Math.round(w));
      int ih = Math.max(1, Math.round(h));
      com.astra.compat.Gui.push(c);
      com.astra.compat.Gui.translate(c, x, y);
      if ((fill >>> 24) != 0) {
         soft(c, 0, 0, iw, ih, Math.max(0.0F, r), fill);
      }

      if (hasBorder && (border >>> 24) != 0) {
         if (r >= 1.0F) {
            softRing(c, 0, 0, iw, ih, r, border);
         } else {
            c.fill(0, 0, iw, 1, border);
            c.fill(0, ih - 1, iw, ih, border);
            c.fill(0, 1, 1, ih - 1, border);
            c.fill(iw - 1, 1, iw, ih - 1, border);
         }
      }

      com.astra.compat.Gui.pop(c);
   }

   /** A filled rounded box with anti-aliased corners: only the corner rows are drawn one by one, the middle in one go. */
   public static void soft(GuiGraphics c, int x, int y, int w, int h, float r, int fill) {
      double s = Math.max(1.0, Math.round(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale()));
      int W = (int)(w * s);
      int H = (int)(h * s);
      float R = Math.min((float)(r * s), Math.min(W, H) / 2.0F);
      int jr = Math.max(0, Math.min(Math.round(R), Math.min(W, H) / 2));
      com.astra.compat.Gui.push(c);
      com.astra.compat.Gui.translate(c, x, y);
      com.astra.compat.Gui.scale(c, (float)(1.0 / s), (float)(1.0 / s));
      if (jr > 0) {
         // Four corners from one baked disc, the rest in three fills: 7 draws instead of one per pixel row.
         net.minecraft.resources.Identifier disc = Baked.disc(jr);
         int d = 2 * jr;
         com.astra.compat.Gui.region(c, disc, 0, 0, jr, jr, 0.0F, 0.0F, jr, jr, d, d, fill);
         com.astra.compat.Gui.region(c, disc, W - jr, 0, jr, jr, jr, 0.0F, jr, jr, d, d, fill);
         com.astra.compat.Gui.region(c, disc, 0, H - jr, jr, jr, 0.0F, jr, jr, jr, d, d, fill);
         com.astra.compat.Gui.region(c, disc, W - jr, H - jr, jr, jr, jr, jr, jr, jr, d, d, fill);
         if (W - jr > jr) {
            c.fill(jr, 0, W - jr, jr, fill);
            c.fill(jr, H - jr, W - jr, H, fill);
         }
      }

      if (H - jr > jr) {
         c.fill(0, jr, W, H - jr, fill);
      }

      com.astra.compat.Gui.pop(c);
   }

   /** A smooth 1 px outline with round corners (corners from a baked anti-aliased ring). */
   public static void softRing(GuiGraphics c, int x, int y, int w, int h, float r, int color) {
      double s = Math.max(1.0, Math.round(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale()));
      int W = (int)(w * s);
      int H = (int)(h * s);
      int t = (int)Math.max(1, Math.round(s));
      int jr = Math.max(t, Math.min(Math.round((float)(r * s)), Math.min(W, H) / 2));
      int d = 2 * jr;
      net.minecraft.resources.Identifier ring = Baked.ring(jr, t);
      com.astra.compat.Gui.push(c);
      com.astra.compat.Gui.translate(c, x, y);
      com.astra.compat.Gui.scale(c, (float)(1.0 / s), (float)(1.0 / s));
      com.astra.compat.Gui.region(c, ring, 0, 0, jr, jr, 0.0F, 0.0F, jr, jr, d, d, color);
      com.astra.compat.Gui.region(c, ring, W - jr, 0, jr, jr, jr, 0.0F, jr, jr, d, d, color);
      com.astra.compat.Gui.region(c, ring, 0, H - jr, jr, jr, 0.0F, jr, jr, jr, d, d, color);
      com.astra.compat.Gui.region(c, ring, W - jr, H - jr, jr, jr, jr, jr, jr, jr, d, d, color);
      if (W - jr > jr) {
         c.fill(jr, 0, W - jr, t, color);
         c.fill(jr, H - t, W - jr, H, color);
      }

      if (H - jr > jr) {
         c.fill(0, jr, t, H - jr, color);
         c.fill(W - t, jr, W, H - jr, color);
      }

      com.astra.compat.Gui.pop(c);
   }

   /** A soft drop shadow under a box (layers of growing, fading rounded boxes), offset down a little. */
   public static void shadow(GuiGraphics c, int x, int y, int w, int h, int r, int spread, int alpha) {
      // One blurred box from a baked glow (9 slices: corners, stretched edges, solid middle) - smooth like a
      // real drop shadow and only 9 draws, instead of stacked hard-edged layers.
      int k = Math.max(2, spread + r / 2);
      int X = x - spread;
      int Y = y - spread + Math.max(1, spread / 2);
      int W = w + 2 * spread;
      int H = h + 2 * spread;
      k = Math.min(k, Math.min(W, H) / 2);
      if (k < 2) {
         return;
      }

      int col = Math.min(255, alpha * 2) << 24;
      net.minecraft.resources.Identifier g = Baked.glow(k);
      int d = 2 * k;
      com.astra.compat.Gui.region(c, g, X, Y, k, k, 0.0F, 0.0F, k, k, d, d, col);
      com.astra.compat.Gui.region(c, g, X + W - k, Y, k, k, k, 0.0F, k, k, d, d, col);
      com.astra.compat.Gui.region(c, g, X, Y + H - k, k, k, 0.0F, k, k, k, d, d, col);
      com.astra.compat.Gui.region(c, g, X + W - k, Y + H - k, k, k, k, k, k, k, d, d, col);
      if (W > 2 * k) {
         com.astra.compat.Gui.region(c, g, X + k, Y, W - 2 * k, k, k - 1, 0.0F, 1, k, d, d, col);
         com.astra.compat.Gui.region(c, g, X + k, Y + H - k, W - 2 * k, k, k - 1, k, 1, k, d, d, col);
      }

      if (H > 2 * k) {
         com.astra.compat.Gui.region(c, g, X, Y + k, k, H - 2 * k, 0.0F, k - 1, k, 1, d, d, col);
         com.astra.compat.Gui.region(c, g, X + W - k, Y + k, k, H - 2 * k, k, k - 1, k, 1, d, d, col);
         if (W > 2 * k) {
            c.fill(X + k, Y + k, X + W - k, Y + H - k, col);
         }
      }
   }

   private static float inset(float r, float row) {
      float d = r - row;
      return r - (float)Math.sqrt(Math.max(0.0, r * r - d * d));
   }

   /** One pixel row j from a to b (fractional ends are blended in by coverage). */
   private static void span(GuiGraphics c, int j, float a, float b, int color) {
      if (b <= a) {
         return;
      }

      int alpha = color >>> 24;
      int rgb = color & 0xFFFFFF;
      int ia = (int)Math.ceil(a);
      int ib = (int)Math.floor(b);
      if (ia <= ib) {
         c.fill(ia, j, ib, j + 1, color);
      } else {
         ib = ia;
      }

      if (ia > a) {
         int al = Math.round(alpha * (ia - a));
         if (al > 0) {
            c.fill(ia - 1, j, ia, j + 1, al << 24 | rgb);
         }
      }

      if (b > ib && ib >= ia) {
         int al = Math.round(alpha * (b - ib));
         if (al > 0) {
            c.fill(ib, j, ib + 1, j + 1, al << 24 | rgb);
         }
      }
   }

   private static int fadeA(int rgb, float a) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   /** The colour mixed towards black (k = how much black). */
   public static int mixDark(int rgb, float k) {
      return mixRgb(rgb, 0x000000, k);
   }

   private static int mixRgb(int a, int b, float t) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * t);
      return r << 16 | g << 8 | bl;
   }

   /** How far row i (0 = top edge) of a corner with radius r is pulled in. */
   private static int inset(int r, int i) {
      double d = r - i - 0.5;
      return (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - d * d)));
   }

   /** The glass sheen over a card (see GLASS): call after drawing the card. */
   private static final com.astra.compat.QuadBatch SHINE = new com.astra.compat.QuadBatch();

   public static void glassSheen(GuiGraphics c, int x, int y, int w, int h, int r, boolean hover) {
      float s = GLASS[glass];
      if (s <= 0.0F || w < 12 || h < 10) {
         return;
      }

      int in = Math.min(r, Math.min(w, h) / 2);
      int top = Math.round(255.0F * 0.16F * s);
      int hh = Math.max(3, Math.min(24, h / 2));
      c.fillGradient(x + 1 + in / 2, y + 2, x + w - 1 - in / 2, y + hh, top << 24 | 0xFFFFFF, 0x00FFFFFF);
      int edge = Math.min(255, Math.round(top * 1.7F));
      c.fill(x + in, y + 1, x + w - in, y + 2, edge << 24 | 0xFFFFFF);
      if (hover && w >= 8 && h >= 8) {
         float tt = (net.minecraft.util.Util.getMillis() % 1600L) / 1600.0F;
         int band = Math.max(14, Math.min(44, w / 4));
         int bx = x - band + Math.round(tt * (w + band));
         int ga = Math.min(255, Math.round(56.0F * s));
         c.enableScissor(x + 1, y + Math.max(1, in), x + w - 1, y + h - Math.max(1, in));
         com.astra.compat.QuadBatch q = SHINE.clear();
         int half = Math.max(1, band / 2);
         for (int i = 0; i < band; i += 2) {
            float k = i < half ? i / (float)half : (band - i) / (float)half;
            q.fill(bx + i, y, bx + i + 2, y + h, Math.round(ga * k) << 24 | 0xFFFFFF);
         }
         q.submit(c);
         c.disableScissor();
      }
   }

   public static void roundR(GuiGraphics c, int x, int y, int w, int h, int r, int color) {
      if (w <= 0 || h <= 0) {
         return;
      }

      if (r >= 2 && (color >>> 24) != 0) {
         soft(c, x, y, w, h, r, color);
         return;
      }

      for (int i = 0; i < r; i++) {
         int in = inset(r, i);
         c.fill(x + in, y + i, x + w - in, y + i + 1, color);
         c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
      }

      c.fill(x, y + r, x + w, y + h - r, color);
   }

   public static void outlineR(GuiGraphics c, int x, int y, int w, int h, int r, int color) {
      if (r >= 2 && w > 2 && h > 2 && (color >>> 24) != 0) {
         softRing(c, x, y, w, h, r, color);
         return;
      }

      c.fill(x, y + r, x + 1, y + h - r, color);
      c.fill(x + w - 1, y + r, x + w, y + h - r, color);
      int prev = 0;
      for (int i = 0; i < r; i++) {
         int in = inset(r, i);
         // Row i of each corner: from where the curve is now to where it was a row before.
         int from = in;
         if (i == 0) {
            // The straight top and bottom edge in one piece (two halves overlapped in the middle).
            c.fill(x + in, y, x + w - in, y + 1, color);
            c.fill(x + in, y + h - 1, x + w - in, y + h, color);
            prev = in;
            continue;
         }

         int to = Math.max(in + 1, prev);
         c.fill(x + from, y + i, x + to, y + i + 1, color);
         c.fill(x + w - to, y + i, x + w - from, y + i + 1, color);
         c.fill(x + from, y + h - 1 - i, x + to, y + h - i, color);
         c.fill(x + w - to, y + h - 1 - i, x + w - from, y + h - i, color);
         prev = in;
      }
   }

   private static int mix(int a, int b) {
      int alpha = Math.max(a >>> 24, b >>> 24);
      return alpha << 24 | a & 0xFFFFFF;
   }

   static int withAlpha(int color, int alpha) {
      return alpha << 24 | color & 0xFFFFFF;
   }

   static void round(GuiGraphics c, int x, int y, int w, int h, int color) {
      c.fill(x + 1, y, x + w - 1, y + h, color);
      c.fill(x, y + 1, x + 1, y + h - 1, color);
      c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
   }

   static void outline(GuiGraphics c, int x, int y, int w, int h, int color) {
      c.fill(x + 1, y, x + w - 1, y + 1, color);
      c.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
      c.fill(x, y + 1, x + 1, y + h - 1, color);
      c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
   }
}
