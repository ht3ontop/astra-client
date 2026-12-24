package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Mods Astra now does itself must go: before Minecraft starts (preLaunch, like Fabric's own error
 * window) a window lists them with "Open mods folder"; the matching Astra modules are switched on
 * in Astra's config, and closing the window always quits the game. There is no "play anyway".
 * Loads no Minecraft classes. Not in a dev run / game test (logged instead).
 */
public final class ReplacedModsGate implements PreLaunchEntrypoint {
   /** Mod id → [Astra module, Astra config key to switch on (empty = always on)]. */
   static final Map<String, String[]> MODS = new LinkedHashMap<>();

   static {
      MODS.put("appleskin", new String[]{"AppleSkin", "food_info"});
      MODS.put("chat_heads", new String[]{"Chat Heads", "chat_heads"});
      MODS.put("statuseffecttimer", new String[]{"Status Effect Timer", "effect_timer"});
      MODS.put("sprintbydefault", new String[]{"Sprint (Sprint By Default)", "sprint_always"});
      MODS.put("clearwaterlava", new String[]{"Clear Water/Lava/Powder Snow", "clear_fluids"});
      MODS.put("joinautosprint", new String[]{"Sprint (Join AutoSprint)", "join_sprint"});
      MODS.put("chattools", new String[]{"Chat Tools", "chat_tools"});
      MODS.put("no-resource-pack-warnings", new String[]{"No Resource Pack Warnings", "no_pack_warnings"});
      MODS.put("simpleblockoverlay", new String[]{"Block Overlay", "block_overlay"});
      MODS.put("pack_folder", new String[]{"Resource pack folders", ""});
      MODS.put("tiers", new String[]{"Tiers", "tiers"});
      MODS.put("tier-tagger", new String[]{"Tier Tagger", "tier_tagger"});
      MODS.put("simpleshulkerpreview", new String[]{"Simple Shulker Preview", "shulker_preview"});
      MODS.put("shulkerboxtooltip", new String[]{"Shulker Box Tooltip", "shulker_tooltip"});
      MODS.put("herosanchoroptimizer", new String[]{"HerosAnchorOptimizer", "anchor_optimizer"});
      MODS.put("itemborders", new String[]{"Item Highlighter", "item_highlight"});
      MODS.put("item_drops_scale", new String[]{"Item Scale", "item_scale"});
      MODS.put("oldpotions", new String[]{"Old Potions", "old_potion_colours"});
      MODS.put("crosshairaddons", new String[]{"Crosshair Addons", "xhair_addons"});
      MODS.put("commandkeys", new String[]{"CommandKeys", "command_keys"});
      MODS.put("clientkits", new String[]{"Client Kits", "client_kits"});
      // only a library for Client Kits / Crosshair Addons: goes too, unless another mod still needs it
      MODS.put("walksylib", new String[]{"(WalksyLib - only needed by mods Astra replaces)", ""});
      MODS.put("keyoverlay", new String[]{"Keystrokes Overlay", "key_overlay"});
      MODS.put("cps-counter", new String[]{"CPS Counter", "cps_counter"});
      MODS.put("advanced_reach_display", new String[]{"Advanced Reach Display", "reach_display"});
      MODS.put("betterscreens", new String[]{"Better Screens", "better_screens"});
      MODS.put("fastquit", new String[]{"FastQuit", "fast_quit"});
      MODS.put("shieldstatus", new String[]{"Shield Status", "shield_status"});
      MODS.put("shieldfixes", new String[]{"Shield Fixes", "shield_fixes"});
      MODS.put("shield_extensions", new String[]{"Shield Fixes", "shield_fixes"});
      MODS.put("nameskinchanger", new String[]{"Name & Skin Changer", "name_skin_changer"});
      MODS.put("noitemswapanimation", new String[]{"No Item Swap Animation", "no_swap_animation"});
      MODS.put("bossbartoggle", new String[]{"BossBar Toggle", "bossbar_toggle"});
      MODS.put("totemtweaks", new String[]{"Totem Options", ""});
   }

   @Override
   public void onPreLaunch() {
      FabricLoader fl = FabricLoader.getInstance();
      if (fl.getEnvironmentType() != EnvType.CLIENT) {
         return;
      }

      Map<String, String> found = new LinkedHashMap<>();
      Map<String, List<Path>> files = new LinkedHashMap<>();
      for (String id : MODS.keySet()) {
         if (id.equals("walksylib") && neededByOthers(fl, id)) {
            continue;
         }

         if (fl.isModLoaded(id)) {
            found.put(id, fl.getModContainer(id).map(c -> c.getMetadata().getName()).orElse(id));
            files.put(id, jars(fl, id));
            fl.getModContainer(id).ifPresent(c -> ICONS.put(id, modIcon(c)));
         }
      }

      if (found.isEmpty()) {
         return;
      }

      if (fl.isDevelopmentEnvironment() || System.getProperty("fabric.client.gametest") != null) {
         System.out.println("[astra] replaced mods gate skipped (dev run): " + found.keySet());
         return;
      }

      enableModules(fl.getConfigDir().resolve("astra_effects.json"), found.keySet());
      System.out.println("[astra] replaced mods installed, Astra modules switched on, game stops: " + found.keySet());
      if (java.awt.GraphicsEnvironment.isHeadless()) {
         System.exit(1);
      }

      CountDownLatch closed = new CountDownLatch(1);
      SwingUtilities.invokeLater(() -> window(found, files, fl.getGameDir().resolve("mods"), closed).setVisible(true));
      try {
         closed.await();
      } catch (InterruptedException ignored) {
      }

      System.exit(1);
   }

   /** Each mod's own icon (from its jar), drawn on its card; missing ones get a coloured letter. */
   static final Map<String, java.awt.image.BufferedImage> ICONS = new java.util.HashMap<>();

   private static java.awt.image.BufferedImage modIcon(net.fabricmc.loader.api.ModContainer c) {
      try {
         var path = c.getMetadata().getIconPath(64);
         if (path.isPresent()) {
            var file = c.findPath(path.get());
            if (file.isPresent()) {
               try (java.io.InputStream in = Files.newInputStream(file.get())) {
                  return javax.imageio.ImageIO.read(in);
               }
            }
         }
      } catch (Exception ignored) {
      }

      return null;
   }

   /** The mod's own .jar files in the mods folder (not jars nested inside other mods). */
   static List<Path> jars(FabricLoader fl, String id) {
      List<Path> out = new java.util.ArrayList<>();
      fl.getModContainer(id).ifPresent(c -> {
         try {
            for (Path p : c.getOrigin().getPaths()) {
               if (p.getFileSystem() == java.nio.file.FileSystems.getDefault() && Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
                  out.add(p);
               }
            }
         } catch (Exception ignored) {
            // nested mod: no own file to switch off
         }
      });
      return out;
   }

   /**
    * Switches the mods off the way launchers do: "name.jar" becomes "name.jar.disabled" (nothing is
    * deleted; rename it back to use it again). A file Windows won't let go of yet is renamed by a
    * small script right after the game has closed. Returns how many mods are off (or will be).
    */
   static int disable(Map<String, List<Path>> files) {
      int done = 0;
      StringBuilder later = new StringBuilder();
      for (List<Path> list : files.values()) {
         boolean ok = !list.isEmpty();
         for (Path p : list) {
            Path to = p.resolveSibling(p.getFileName() + ".disabled");
            try {
               Files.move(p, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
               later.append("move /Y \"").append(p).append("\" \"").append(to).append("\" >nul 2>&1\r\n");
            }
         }

         if (ok) {
            done++;
         }
      }

      if (later.length() > 0) {
         try {
            Path script = Files.createTempFile("astra-disable-mods", ".cmd");
            Files.writeString(script, "@echo off\r\ntimeout /t 3 /nobreak >nul\r\n" + later + "del \"%~f0\"\r\n", StandardCharsets.UTF_8);
            new ProcessBuilder("cmd", "/c", "start", "\"\"", "/min", script.toString()).start();
         } catch (Exception e) {
            System.out.println("[astra] couldn't switch mods off: " + e);
         }
      }

      System.out.println("[astra] switched replaced mods off: " + files.keySet());
      return done;
   }

   /** A library some mod that Astra doesn't replace still depends on (that mod would break without it). */
   static boolean neededByOthers(FabricLoader fl, String lib) {
      for (var mod : fl.getAllMods()) {
         String id = mod.getMetadata().getId();
         if (id.equals(lib) || MODS.containsKey(id)) {
            continue;
         }

         for (var dep : mod.getMetadata().getDependencies()) {
            if (dep.getModId().equals(lib) && (dep.getKind() == net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS || dep.getKind() == net.fabricmc.loader.api.metadata.ModDependency.Kind.RECOMMENDS)) {
               return true;
            }
         }
      }

      return false;
   }

   /** Switches the Astra modules of these mods on in Astra's config file (kept as it is otherwise). */
   static void enableModules(Path file, Iterable<String> ids) {
      try {
         JsonObject o = Files.isRegularFile(file) ? JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
         for (String id : ids) {
            String key = MODS.get(id)[1];
            if (!key.isEmpty()) {
               o.addProperty(key, true);
            }
         }

         Gson gson = new GsonBuilder().setPrettyPrinting().create();
         Files.createDirectories(file.getParent());
         com.astra.AtomicIo.writeString(file, gson.toJson(o), StandardCharsets.UTF_8);
      } catch (Exception e) {
         System.out.println("[astra] couldn't switch the Astra modules on: " + e);
      }
   }

   public static void enableModulesForTest(Path file, Iterable<String> ids) {
      enableModules(file, ids);
   }

   // ---------------------------------------------------------------- the window, in Astra's look
   private static final Color BG_TOP = new Color(0x1A1726);
   private static final Color BG_BOTTOM = new Color(0x0E0D15);
   private static final Color ACCENT = new Color(0x9D7BFF);
   private static final Color ACCENT_HOVER = new Color(0xB59CFF);
   private static final Color TEXT = new Color(0xE6E3EF);
   private static final Color MUTED = new Color(0xB4B0C4);
   private static final Color CARD = new Color(255, 255, 255, 14);
   private static final Color CARD_LINE = new Color(255, 255, 255, 26);
   private static final int RADIUS = 22;
   private static final int W = 560;

   private static Font font(int style, float size) {
      Font f = new Font("Segoe UI", style, 12);
      if (!"Segoe UI".equals(f.getFamily())) {
         f = new Font(Font.SANS_SERIF, style, 12);
      }

      return f.deriveFont(size);
   }

   private static java.awt.Graphics2D smooth(java.awt.Graphics g) {
      java.awt.Graphics2D g2 = (java.awt.Graphics2D)g.create();
      g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
      g2.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
      g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      return g2;
   }

   private static java.awt.image.BufferedImage icon() {
      try (java.io.InputStream in = ReplacedModsGate.class.getResourceAsStream("/assets/astra/icon.png")) {
         return in == null ? null : javax.imageio.ImageIO.read(in);
      } catch (Exception e) {
         return null;
      }
   }

   /** Text that wraps inside a given width. */
   private static JLabel text(String html, Font f, Color c, int width) {
      JLabel l = new JLabel("<html><div style='width:" + width + "px'>" + html + "</div></html>");
      l.setFont(f);
      l.setForeground(c);
      return l;
   }

   /** A rounded button that lights up smoothly under the mouse. */
   static final class AstraButton extends javax.swing.JComponent {
      private final String label;
      private final boolean primary;
      private float hover;
      private boolean in;
      private boolean down;
      /** Round button with a drawn X (the font may not have one). */
      boolean closeIcon;

      AstraButton(String label, boolean primary, Runnable action) {
         this.label = label;
         this.primary = primary;
         this.setFont(font(Font.BOLD, 14.0F));
         this.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
         javax.swing.Timer t = new javax.swing.Timer(15, e -> {
            float target = this.in ? 1.0F : 0.0F;
            if (Math.abs(this.hover - target) > 0.01F) {
               this.hover += (target - this.hover) * 0.22F;
               this.repaint();
            }
         });
         t.start();
         this.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
               AstraButton.this.in = true;
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
               AstraButton.this.in = false;
               AstraButton.this.down = false;
               AstraButton.this.repaint();
            }

            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
               AstraButton.this.down = true;
               AstraButton.this.repaint();
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
               boolean was = AstraButton.this.down;
               AstraButton.this.down = false;
               AstraButton.this.repaint();
               if (was && AstraButton.this.in) {
                  action.run();
               }
            }
         });
      }

      @Override
      public Dimension getPreferredSize() {
         if (this.closeIcon) {
            return new Dimension(36, 40);
         }

         java.awt.FontMetrics fm = this.getFontMetrics(this.getFont());
         return new Dimension(fm.stringWidth(this.label) + 44, 42);
      }

      private static Color mix(Color a, Color b, float k) {
         return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * k), Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
            Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k), Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * k));
      }

      @Override
      protected void paintComponent(java.awt.Graphics g) {
         java.awt.Graphics2D g2 = smooth(g);
         int w = this.getWidth();
         int h = this.getHeight();
         float lift = this.down ? 0.0F : this.hover * 2.0F;
         g2.translate(0.0, 2.0 - lift);
         h -= 4;
         if (this.primary) {
            if (this.hover > 0.02F) {
               // soft glow under the button
               for (int i = 4; i >= 1; i--) {
                  g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), Math.round(18 * this.hover / i)));
                  g2.fill(new java.awt.geom.RoundRectangle2D.Float(-i * 2, -i * 2 + 2, w + i * 4, h + i * 4, h + i * 4, h + i * 4));
               }
            }

            g2.setPaint(new java.awt.GradientPaint(0, 0, mix(ACCENT, ACCENT_HOVER, this.hover), 0, h, mix(new Color(0x7E5CF0), ACCENT, this.hover)));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
            g2.setColor(Color.WHITE);
         } else {
            g2.setColor(mix(new Color(255, 255, 255, 16), new Color(255, 255, 255, 34), this.hover));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
            g2.setColor(mix(new Color(255, 255, 255, 40), new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 160), this.hover));
            g2.draw(new java.awt.geom.RoundRectangle2D.Float(0.5F, 0.5F, w - 1, h - 1, h, h));
            g2.setColor(TEXT);
         }

         if (this.closeIcon) {
            g2.setStroke(new java.awt.BasicStroke(2.0F, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g2.setColor(mix(MUTED, Color.WHITE, this.hover));
            int c = w / 2;
            int m = h / 2;
            g2.drawLine(c - 5, m - 5, c + 5, m + 5);
            g2.drawLine(c + 5, m - 5, c - 5, m + 5);
            g2.dispose();
            return;
         }

         g2.setFont(this.getFont());
         java.awt.FontMetrics fm = g2.getFontMetrics();
         g2.drawString(this.label, (w - fm.stringWidth(this.label)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
         g2.dispose();
      }
   }

   /** Cards that turn green with a check mark once their mod is switched off. */
   private static final List<javax.swing.JComponent> CARDS = new java.util.ArrayList<>();
   private static volatile float doneAnim = -1.0F;

   /** One installed mod: its icon, name and id, and the Astra module that replaces it. */
   private static javax.swing.JComponent card(String id, String name) {
      String module = MODS.get(id)[0];
      java.awt.image.BufferedImage img = ICONS.get(id);
      javax.swing.JComponent c = new javax.swing.JComponent() {
         @Override
         public Dimension getPreferredSize() {
            return new Dimension(W - 72, 56);
         }

         @Override
         protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = smooth(g);
            int w = this.getWidth();
            int h = this.getHeight() - 8;
            float done = Math.max(0.0F, doneAnim);
            Color green = new Color(0x3DDC84);
            g2.setColor(AstraButton.mix(CARD, new Color(61, 220, 132, 26), done));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 16, 16));
            g2.setColor(AstraButton.mix(CARD_LINE, new Color(61, 220, 132, 90), done));
            g2.draw(new java.awt.geom.RoundRectangle2D.Float(0.5F, 0.5F, w - 1, h - 1, 16, 16));
            // the mod's icon in a rounded tile
            int is = h - 16;
            java.awt.Shape tile = new java.awt.geom.RoundRectangle2D.Float(10, 8, is, is, 10, 10);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(tile);
            if (img != null) {
               java.awt.Shape old = g2.getClip();
               g2.clip(tile);
               g2.drawImage(img, 10, 8, is, is, null);
               g2.setClip(old);
            } else {
               g2.setFont(font(Font.BOLD, 16.0F));
               java.awt.FontMetrics im = g2.getFontMetrics();
               String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
               g2.setColor(ACCENT_HOVER);
               g2.drawString(letter, 10 + (is - im.stringWidth(letter)) / 2, 8 + (is - im.getHeight()) / 2 + im.getAscent());
            }

            // status dot on the icon: red = has to go, green = switched off
            int dx = 10 + is - 7;
            int dy = 8 + is - 7;
            g2.setColor(BG_BOTTOM);
            g2.fillOval(dx - 2, dy - 2, 13, 13);
            g2.setColor(AstraButton.mix(new Color(0xFF5A6E), green, done));
            g2.fillOval(dx, dy, 9, 9);
            int tx = 10 + is + 12;
            g2.setFont(font(Font.BOLD, 14.0F));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int y = h / 2 - 2;
            g2.setColor(TEXT);
            g2.drawString(name, tx, y);
            g2.setFont(font(Font.PLAIN, 11.5F));
            g2.setColor(MUTED);
            g2.drawString(done > 0.5F ? "Switched off · file renamed to .disabled" : id, tx, y + 16);
            // right side: the Astra module (pill)
            g2.setFont(font(Font.BOLD, 12.0F));
            fm = g2.getFontMetrics();
            String pill = "Astra: " + module;
            int pw = fm.stringWidth(pill) + 20;
            int px = w - pw - 12;
            g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 46));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(px, h / 2 - 11, pw, 22, 22, 22));
            g2.setColor(ACCENT_HOVER);
            g2.drawString(pill, px + 10, h / 2 - 11 + (22 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
         }
      };
      CARDS.add(c);
      c.setToolTipText(name + " (" + id + ") → Astra: " + module);
      return c;
   }

   /** The window's content (also drawn by the game test). */
   public static JPanel panel(Map<String, String> found, Runnable openFolder, Runnable quit) {
      return panel(found, openFolder, quit, null);
   }

   /** {@code disable}: switches the mods off and says how many; null = no such button. */
   public static JPanel panel(Map<String, String> found, Runnable openFolder, Runnable quit, java.util.function.IntSupplier disable) {
      java.awt.image.BufferedImage logo = icon();
      JPanel root = new JPanel(new BorderLayout(0, 16)) {
         @Override
         protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = smooth(g);
            int w = this.getWidth();
            int h = this.getHeight();
            java.awt.Shape box = new java.awt.geom.RoundRectangle2D.Float(0, 0, w - 1, h - 1, RADIUS * 2, RADIUS * 2);
            // Fill everything first: the window is opaque, every repaint starts from a clean background.
            g2.setColor(BG_BOTTOM);
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new java.awt.GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
            g2.fill(box);
            // purple glow at the top
            g2.setClip(box);
            g2.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Float(w * 0.25F, -40), w * 0.7F,
               new float[]{0.0F, 1.0F}, new Color[]{new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 70), new Color(0, 0, 0, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.setClip(null);
            g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 90));
            g2.draw(box);
            g2.dispose();
         }
      };
      root.setOpaque(true);
      root.setBorder(BorderFactory.createEmptyBorder(26, 30, 24, 30));

      // header: logo, title, close button
      JPanel head = new JPanel(new BorderLayout(14, 0));
      head.setOpaque(false);
      javax.swing.JComponent mark = new javax.swing.JComponent() {
         @Override
         public Dimension getPreferredSize() {
            return new Dimension(48, 48);
         }

         @Override
         protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = smooth(g);
            if (logo != null) {
               g2.drawImage(logo, 0, 0, 48, 48, null);
            } else {
               g2.setColor(ACCENT);
               g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, 48, 48, 16, 16));
            }

            g2.dispose();
         }
      };
      head.add(mark, BorderLayout.WEST);
      JPanel titles = new JPanel();
      titles.setOpaque(false);
      titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
      JLabel kicker = new JLabel("ASTRA CLIENT");
      kicker.setFont(font(Font.BOLD, 11.0F));
      kicker.setForeground(ACCENT_HOVER);
      JLabel title = new JLabel(found.size() == 1 ? "This mod has to go" : "These mods have to go");
      title.setFont(font(Font.BOLD, 22.0F));
      title.setForeground(Color.WHITE);
      titles.add(kicker);
      titles.add(javax.swing.Box.createVerticalStrut(2));
      titles.add(title);
      head.add(titles, BorderLayout.CENTER);
      AstraButton close = new AstraButton("", false, quit);
      close.closeIcon = true;
      JPanel closeBox = new JPanel(new BorderLayout());
      closeBox.setOpaque(false);
      closeBox.add(close, BorderLayout.NORTH);
      head.add(closeBox, BorderLayout.EAST);

      JPanel top = new JPanel(new BorderLayout(0, 12));
      top.setOpaque(false);
      top.add(head, BorderLayout.NORTH);
      JLabel info = text("Astra now has these features built in, so " + (found.size() == 1 ? "this mod" : "these mods")
         + " would get in the way. The matching Astra modules are already turned on for you."
         + (disable != null ? "<br><br>Press <b>Turn them off for me</b> and Astra switches " + (found.size() == 1 ? "it" : "them")
            + " off: the file gets <b>.disabled</b> at the end, nothing is deleted." : " Delete " + (found.size() == 1 ? "it" : "them") + " from your <b>mods</b> folder."),
         font(Font.PLAIN, 13.5F), MUTED, W - 185);
      top.add(info, BorderLayout.CENTER);
      root.add(top, BorderLayout.NORTH);

      // the mods
      JPanel list = new JPanel();
      list.setOpaque(false);
      list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
      for (Map.Entry<String, String> e : found.entrySet()) {
         javax.swing.JComponent c = card(e.getKey(), e.getValue());
         c.setAlignmentX(0.0F);
         c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
         list.add(c);
      }

      JScrollPane scroll = new JScrollPane(list, javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
      scroll.setOpaque(false);
      scroll.getViewport().setOpaque(false);
      scroll.setBorder(BorderFactory.createEmptyBorder());
      scroll.getVerticalScrollBar().setUnitIncrement(16);
      scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
      scroll.getVerticalScrollBar().setOpaque(false);
      scroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
         @Override
         protected void configureScrollBarColors() {
            this.thumbColor = new Color(255, 255, 255, 60);
            this.trackColor = new Color(0, 0, 0, 0);
         }

         @Override
         protected JButton createDecreaseButton(int o) {
            return zero();
         }

         @Override
         protected JButton createIncreaseButton(int o) {
            return zero();
         }

         private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
         }

         @Override
         protected void paintThumb(java.awt.Graphics g, javax.swing.JComponent c, java.awt.Rectangle r) {
            java.awt.Graphics2D g2 = smooth(g);
            g2.setColor(this.thumbColor);
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(r.x, r.y, r.width, r.height, 6, 6));
            g2.dispose();
         }

         @Override
         protected void paintTrack(java.awt.Graphics g, javax.swing.JComponent c, java.awt.Rectangle r) {
         }
      });
      scroll.setPreferredSize(new Dimension(W - 60, Math.min(5, found.size()) * 56 + 2));
      root.add(scroll, BorderLayout.CENTER);

      // buttons
      JPanel buttons = new JPanel(new BorderLayout());
      buttons.setOpaque(false);
      JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
      right.setOpaque(false);
      if (disable == null) {
         right.add(new AstraButton("Quit game", false, quit));
         right.add(new AstraButton("Open mods folder", true, openFolder));
      } else {
         right.add(new AstraButton("Open mods folder", false, openFolder));
         right.add(new AstraButton(found.size() == 1 ? "Turn it off for me" : "Turn them off for me", true, () -> {
            int n = disable.getAsInt();
            // the cards turn green, then the window says what to do next
            long start = System.currentTimeMillis();
            javax.swing.Timer anim = new javax.swing.Timer(15, null);
            anim.addActionListener(e -> {
               doneAnim = Math.min(1.0F, (System.currentTimeMillis() - start) / 400.0F);
               for (javax.swing.JComponent c : CARDS) {
                  c.repaint();
               }

               if (doneAnim >= 1.0F) {
                  anim.stop();
               }
            });
            anim.start();
            title.setText("All done!");
            info.setText("<html><div style='width:" + (W - 185) + "px'>" + (n == found.size() ? (n == 1 ? "The mod is" : "All " + n + " mods are") : n + " of " + found.size() + " mods are")
               + " switched off. <b>Start Minecraft again</b> and play with Astra."
               + (n < found.size() ? " The rest sit inside other mods: remove those by hand (Open mods folder)." : "") + "</div></html>");
            right.removeAll();
            if (n < found.size()) {
               right.add(new AstraButton("Open mods folder", false, openFolder));
            }

            right.add(new AstraButton("Close", true, quit));
            right.revalidate();
            right.repaint();
            java.awt.Window win = javax.swing.SwingUtilities.getWindowAncestor(right);
            if (win != null) {
               win.pack();
               try {
                  win.setShape(new java.awt.geom.RoundRectangle2D.Double(0, 0, win.getWidth(), win.getHeight(), RADIUS * 2, RADIUS * 2));
               } catch (Exception ignored) {
               }
            }
         }));
      }

      buttons.add(right, BorderLayout.EAST);
      root.add(buttons, BorderLayout.SOUTH);
      root.setPreferredSize(new Dimension(W, root.getPreferredSize().height));
      return root;
   }

   private static JFrame window(Map<String, String> found, Map<String, List<Path>> files, Path mods, CountDownLatch closed) {
      System.setProperty("awt.useSystemAAFontSettings", "lcd");
      JFrame f = new JFrame("Astra Client");
      f.setUndecorated(true);
      // Opaque window with a rounded shape: a per-pixel transparent window piled every repaint on top of the last.
      f.setBackground(BG_BOTTOM);
      f.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
      f.addWindowListener(new java.awt.event.WindowAdapter() {
         @Override
         public void windowClosed(java.awt.event.WindowEvent e) {
            closed.countDown();
         }
      });
      // closing slides the window down a bit and fades it out
      Runnable quit = () -> {
         javax.swing.Timer out = new javax.swing.Timer(15, null);
         long start = System.currentTimeMillis();
         java.awt.Point from = f.getLocation();
         out.addActionListener(e -> {
            float k = Math.min(1.0F, (System.currentTimeMillis() - start) / 160.0F);
            setOpacity(f, 1.0F - k);
            f.setLocation(from.x, from.y + Math.round(10 * k * k));
            if (k >= 1.0F) {
               out.stop();
               f.dispose();
            }
         });
         out.start();
      };
      JPanel content = panel(found, () -> {
         try {
            Desktop.getDesktop().open(mods.toFile());
         } catch (Exception e) {
            try {
               new ProcessBuilder(List.of("explorer.exe", mods.toString())).start();
            } catch (Exception ignored) {
            }
         }
      }, quit, () -> disable(files));
      // drag the window anywhere
      java.awt.Point[] grab = new java.awt.Point[1];
      content.addMouseListener(new java.awt.event.MouseAdapter() {
         @Override
         public void mousePressed(java.awt.event.MouseEvent e) {
            grab[0] = e.getPoint();
         }
      });
      content.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
         @Override
         public void mouseDragged(java.awt.event.MouseEvent e) {
            if (grab[0] != null) {
               java.awt.Point p = f.getLocation();
               f.setLocation(p.x + e.getX() - grab[0].x, p.y + e.getY() - grab[0].y);
            }
         }
      });
      f.setContentPane(content);
      java.awt.image.BufferedImage logo = icon();
      if (logo != null) {
         f.setIconImage(logo);
      }

      f.pack();
      try {
         f.setShape(new java.awt.geom.RoundRectangle2D.Double(0, 0, f.getWidth(), f.getHeight(), RADIUS * 2, RADIUS * 2));
      } catch (Exception ignored) {
         // no shaped windows on this system: square corners
      }

      f.setLocationRelativeTo(null);
      f.setAlwaysOnTop(true);
      // fade + rise in
      java.awt.Point to = f.getLocation();
      setOpacity(f, 0.0F);
      f.setLocation(to.x, to.y + 14);
      javax.swing.Timer in = new javax.swing.Timer(15, null);
      long start = System.currentTimeMillis();
      in.addActionListener(e -> {
         float k = Math.min(1.0F, (System.currentTimeMillis() - start) / 260.0F);
         float ease = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
         setOpacity(f, ease);
         f.setLocation(to.x, to.y + Math.round(14 * (1.0F - ease)));
         if (k >= 1.0F) {
            in.stop();
         }
      });
      in.start();
      return f;
   }

   private static void setOpacity(JFrame f, float o) {
      try {
         f.setOpacity(Math.max(0.0F, Math.min(1.0F, o)));
      } catch (Exception ignored) {
         // no translucent windows on this system: just show it
      }
   }
}
