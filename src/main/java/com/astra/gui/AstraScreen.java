package com.astra.gui;

import com.astra.AnchorParts;
import com.astra.Animations;
import com.astra.Announcements;
import com.astra.BlockDrawings;
import com.astra.Category;
import com.astra.Cosmetics;
import com.astra.CrosshairPresets;
import com.astra.Drawings;
import com.astra.DrawnParts;
import com.astra.ExternalPack;
import com.astra.Group;
import com.astra.ImageColours;
import com.astra.ItemTextures;
import com.astra.LegacyGlint;
import com.astra.PackBuilder;
import com.astra.AstraClient;
import com.astra.AstraConfig;
import com.astra.Profiles;
import com.astra.SharedLooks;
import com.astra.SkyTint;
import com.astra.Stats;
import com.astra.Toggle;
import com.astra.UserPacks;
import com.astra.Variant;
import com.astra.VariantRegistry;
import com.astra.WornArmour;
import com.astra.compat.AstraBaseScreen;
import com.mojang.blaze3d.platform.NativeImage;
import com.astra.compat.Gui;
import it.unimi.dsi.fastutil.ints.IntList;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public class AstraScreen extends AstraBaseScreen {
   private static final int CARD_W = 58;
   private static final int CARD_H = 72;
   private static final int GAP = 5;
   private static final int PREVIEW = 40;
   private static final int SIDEBAR_W = 116;
   private static final int PURPLE = com.astra.MenuTheme.accent2();
   private static final int CYAN = -11541505;
   private static final int PINK = -37931;
   private static final int PANEL = com.astra.MenuTheme.panel();
   private static final int CARD = com.astra.MenuTheme.card();
   private static final int CARD_HOVER = com.astra.MenuTheme.cardHover();
   private static final int LINE = com.astra.MenuTheme.cardHover();
   private static final int DIM = com.astra.MenuTheme.subtext();
   private static final int SOFT = com.astra.MenuTheme.text();
   private static int textureCounter;
   private final Screen parent;
   private final Map<Category, String> pending = new EnumMap<>(Category.class);
   private static final Map<Group, Category> lastPiece = new EnumMap<>(Group.class);
   private final List<AstraScreen.Btn> buttons = new ArrayList<>();
   private Map<Category, List<Variant>> variants;
   private int variantsGeneration = VariantRegistry.generation();
   private Group group = Group.END_CRYSTALS;
   private MenuShell shell;
   private Category current = Category.END_CRYSTAL;
   private double scroll;
   private Component status = Component.empty();
   private final long openedAt = System.currentTimeMillis() - 1500L;
   private long rankShownFor;
   private int x0;
   private int y0;
   private int x1;
   private int y1;
   private int tabH;
   private int gridX;
   private int gridY;
   private int gridW;
   private int gridH;
   private int cols;
   private int headlineY;
   private int crosshairSize;
   private ColourPopup colourPopup;
   private Category popupCategory;
   private final Map<Category, Integer> customPreviews = new EnumMap<>(Category.class);
   private static final int CUSTOM_DEFAULT = (com.astra.MenuTheme.accent() & 0xFFFFFF);
   private int cobwebOpacity = 100;
   private int cwX;
   private int cwW;
   private int barY;
   private static final String POP_PARTICLES = "Pop particles";
   private boolean totemCompact;
   private static final String[] TOTEM_STOPS = new String[]{"Very Small", "Small", "Big"};
   private static final String[] TOTEM_STOP_IDS = new String[]{"size:very_small", "size:small", "vanilla"};
   private String confirmDeleteTexture;
   private Section section;
   /** The page open last in each section — kept while the game runs, so the menu reopens where you left it. */
   private static final Map<Section, Group> lastGroup = new EnumMap<>(Section.class);
   private EditBox nameField;
   private EditBox codeField;
   private String nameText = "";
   private String codeText = "";
   private String lastCode;
   private int profileScroll;
   private String confirmDelete;
   private final List<Object[]> configRows = new ArrayList<>();
   private int cfgX;
   private int cfgW;
   private int cfgSaveY;
   private int cfgCodeY;
   private int cfgListY;
   private int cfgRows;
   /** Profiles page in a short window: tabs beside "Save current setup", tighter gaps, the hint beside "Share codes". */
   private boolean cfgCompact;
   private int packScroll;
   private String confirmRemove;
   private final List<Object[]> packRows = new ArrayList<>();
   private int mpX;
   private int mpW;
   private int mpDropY;
   private int mpListY;
   private int mpRows;
   private int restoreW;
   private List<ExternalPack> uploadedPacks;
   private int dropY = -1;
   private boolean dropHover;
   private static final int SLOT = 22;
   private static final Map<Item, ItemStack> STACKS = new HashMap<>();
   private EditBox searchField;
   private String searchText = "";
   private boolean onlyDrawn;
   private boolean itemsDirty;
   private List<ItemTextures.Entry> itemList = List.of();
   private int itX;
   private int itW;
   private int itGridY;
   private int itCols;
   private int itRows;
   private int itScroll;
   private static final int ANIM_W = 70;
   private static final int ANIM_H = 74;
   private static final int ANIM_GAP = 5;
   private List<ItemTextures.Entry> animList = List.of();
   private int animX;
   private int animY;
   private int animCols;
   private int animRows;
   private int animScroll;
   private final Map<String, Object[]> animFrames = new HashMap<>();
   private List<Cosmetics.Cosmetic> cosList = List.of();
   private int cosScroll;
   /** Smooth scrolling of the menu's own grids and lists: what is drawn glides after the scroll value. */
   private final Glide gridGlide = new Glide();
   private int gridDrawn;
   private final Glide itGlide = new Glide();
   private int itDrawn;
   private final Glide animGlide = new Glide();
   private int animDrawn;
   private final Glide cosGlide = new Glide();
   private int cosDrawn;

   private final Map<Integer, int[]> capeFronts = new HashMap<>();
   private final Map<String, Object[]> cardAnims = new HashMap<>();
   private boolean diamond;
   private final Map<Toggle, Boolean> toggles = new EnumMap<>(Toggle.class);
   private static final int[] PRESETS = new int[]{
      16726843, 16747039, 16767291, 8257339, 3066944, 59903, 3909631, 3099647, 9059327, 14236671, 16739285, 16777215, 9079434, 2763306
   };
   private int shieldColor = -1;
   private float hue = 0.52F;
   private float sat = 1.0F;
   private float val = 1.0F;
   private int drag;
   private int pkX;
   private int pkY;
   private int pkW;
   private int pkH;
   private int svX;
   private int svY;
   private int svW;
   private int svH;
   private int hueY;
   private int presetY;
   private int defX;
   private int defY;
   private boolean waitingForLegacyGlint;
   private boolean editingDisabled;
   private int disabledShieldColor = -1;
   private EffectsPanel effects;
   private final java.util.Map<Group, PanelBase> panels = new java.util.EnumMap<>(Group.class);
   private List<Component> effectsTip;
   static final int ACCENT = com.astra.MenuTheme.accent();
   private static final AstraScreen.Preview LOADING = new AstraScreen.Preview(null, 0, 0);
   private static final Map<String, AstraScreen.Preview> PREVIEWS = new HashMap<>();
   private static final Map<String, Future<NativeImage>> MAKING = new HashMap<>();
   private static final ExecutorService PREVIEW_THREAD = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra previews");
      t.setDaemon(true);
      return t;
   });
   private static int previewGeneration = -1;

   private int customPreviewFor(Category c) {
      return this.customPreviews.getOrDefault(c, (com.astra.MenuTheme.accent() & 0xFFFFFF));
   }

   private int customCardColour() {
      String now = this.pending.getOrDefault(this.current, "");
      if (now.startsWith("recolour:") && (this.colourPopup == null || !this.colourPopup.dragging())) {
         Variant.RecolourVariant rv = Variant.RecolourVariant.of(now);
         if (rv != null) {
            return rv.color;
         }
      }

      return this.customPreviewFor(this.current);
   }

   private boolean hasBar() {
      return this.group == Group.TOTEMS || this.group == Group.CROSSHAIR || this.group == Group.ENDER_PEARLS || this.group == Group.COBWEB || this.group == Group.END_CRYSTALS
         || this.oreBar();
   }

   /** Styles › Textures › Ores: the glow switch and its strength. */
   private boolean oreBar() {
      return this.group == Group.TEXTURES && this.current == Category.ORES;
   }

   private static final String[] ORE_GLOW = {"Off", "Soft", "Normal", "Bright", "Max"};
   private static final String[] ORE_GLOW_SHORT = {"Off", "1", "2", "3", "4"};
   /** Narrow menus: the strength buttons without the title (and with numbers when even that's too wide). */
   private boolean oreLabel = true;
   private String[] oreNames = ORE_GLOW;

   private int oreGlowShown() {
      return this.isOn(Toggle.GLOW_ORES) ? Math.max(1, Math.min(4, com.astra.Effects.glowOreLevel)) : 0;
   }

   /** Styles › Crystal: the colours to pick for the glow inside the crystal. */
   private static final int[] CORE_COLOURS = {0, 0xB04CFF, 0xFF4FD8, 0xFF3B3B, 0xFF9A2E, 0xFFE14D, 0x52FF7A, 0x3FE0FF, 0x4C7DFF, 0xFFFFFF};
   private int coreX;
   private int coreSwX;

   private void coreSlide(double mx) {
      int v = (int)Math.round(Math.max(0.0, Math.min(1.0, (mx - this.cwX) / this.cwW)) * 20.0) * 5;
      com.astra.Effects.crystalCoreStrength = v;
   }

   private boolean coreClick(double mx, double my) {
      if (my < this.barY + 1 || my >= this.barY + 19) {
         return false;
      }

      if (mx >= this.coreX && mx < this.coreX + 30) {
         com.astra.Effects.crystalCoreGlow = !com.astra.Effects.crystalCoreGlow;
         com.astra.Effects.save();
         this.playClick();
         return true;
      }

      for (int i = 0; i < CORE_COLOURS.length; i++) {
         int sx = this.coreSwX + i * 13;
         if (mx >= sx && mx < sx + 11) {
            com.astra.Effects.crystalCoreColor = CORE_COLOURS[i];
            com.astra.Effects.crystalCoreGlow = true;
            com.astra.Effects.save();
            this.playClick();
            return true;
         }
      }

      if (mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3) {
         this.drag = 6;
         this.coreSlide(mx);
         return true;
      }

      return false;
   }

   private boolean togglesInBar() {
      return this.group == Group.ENDER_PEARLS;
   }

   private void deleteTexture() {
      String id = this.pending.getOrDefault(this.current, "vanilla");
      Variant v = VariantRegistry.find(this.currentList(), id);
      if (v != null && !v.isVanilla()) {
         String key = this.current.id + "|" + id;
         if (!key.equals(this.confirmDeleteTexture)) {
            this.confirmDeleteTexture = key;
            this.status = Component.literal("Click Sure? to delete '" + v.name + "'").withStyle(ChatFormatting.GOLD);
         } else {
            this.confirmDeleteTexture = null;

            try {
               if (v instanceof Variant.DrawnVariant d) {
                  Drawings.delete(this.current, d.drawingName);
               } else {
                  AstraConfig.delete(this.current, id);
               }
            } catch (IOException e) {
               this.status = Component.literal("Couldn't delete it: " + e.getMessage()).withStyle(ChatFormatting.RED);
               return;
            }

            this.pending.put(this.current, "vanilla");
            this.rescan();
            this.status = v instanceof Variant.DrawnVariant
               ? Component.literal("Deleted your drawing '" + v.name + "' — press Apply").withStyle(ChatFormatting.GRAY)
               : Component.literal("Deleted '" + v.name + "' (My Packs › Restore brings it back) — press Apply").withStyle(ChatFormatting.GRAY);
         }
      } else {
         this.status = Component.literal("Click the texture you want to delete first (Vanilla can't be deleted)").withStyle(ChatFormatting.GOLD);
      }
   }

   private void initBar() {
      this.gridH -= 28;
      this.barY = this.gridY + this.gridH + 8;
      if (this.group == Group.TOTEMS) {
         this.cwX = this.gridX + this.font.width(Component.literal("Totem size").withStyle(ChatFormatting.BOLD)) + 14;
         int pw = this.font.width(POP_PARTICLES) + 14;
         int room = this.x1 - 12 - pw - 6 - this.cwX;
         int textW = this.font.width("90% smaller") + 8;
         // narrow menu: the percentage moves under "Totem size" so the slider and the button both fit
         this.totemCompact = room < 60 + textW;
         this.cwW = Math.max(24, Math.min(180, this.totemCompact ? room : room - textW));
         // Custom Totem Pop Particle lives here now (Styles > Totem), not in the module list.
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.TOTEM_STOP, this.x1 - 12 - pw, this.barY + 3, pw, 16, POP_PARTICLES, null, null, () -> {
            MenuShell.nav = MenuShell.Nav.MODULES;
            MenuShell.openedModule = "Custom Totem Pop Particle";
            this.openGroup(Group.MOD_TOTEM_PARTICLE);
         }));
      } else if (this.group == Group.COBWEB) {
         this.cwX = this.gridX + this.font.width(Component.literal("Opacity").withStyle(ChatFormatting.BOLD)) + 14;
         this.cwW = Math.max(60, Math.min(180, this.x1 - 50 - this.cwX));
      } else if (this.group == Group.END_CRYSTALS) {
         this.coreX = this.gridX + this.font.width(Component.literal("Glow").withStyle(ChatFormatting.BOLD)) + 8;
         this.coreSwX = this.coreX + 36;
         this.cwX = this.coreSwX + CORE_COLOURS.length * 13 + 10;
         this.cwW = Math.max(40, Math.min(140, this.x1 - 50 - this.cwX));
      } else if (this.oreBar()) {
         int title = this.font.width(Component.literal("Glowing ores").withStyle(ChatFormatting.BOLD)) + 10;
         int need = 0;
         for (String l : ORE_GLOW) {
            need += this.font.width(l) + 15;
         }
         int room = this.x1 - 10 - this.gridX;
         this.oreLabel = title + need <= room;
         this.oreNames = this.oreLabel || need <= room ? ORE_GLOW : ORE_GLOW_SHORT;
         int bx = this.gridX + (this.oreLabel ? title : 0);
         for (int n = 0; n < ORE_GLOW.length; n++) {
            int lv = n;
            int w = this.font.width(this.oreNames[n]) + 12;
            this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.ORE_GLOW, bx, this.barY + 3, w, 16, this.oreNames[n], null, null, () -> {
               this.toggles.put(Toggle.GLOW_ORES, lv > 0);
               if (lv > 0) {
                  com.astra.Effects.glowOreLevel = lv;
                  com.astra.Effects.save();
               }

               this.status = Component.literal(lv == 0 ? "Ores won't glow - press Apply" : "Ores glow " + ORE_GLOW[lv].toLowerCase() + " - press Apply")
                  .withStyle(ChatFormatting.GOLD);
            }));
            bx += w + 3;
         }
      } else if (this.group == Group.CROSSHAIR) {
         int bx = this.gridX + this.font.width(Component.literal("Crosshair size").withStyle(ChatFormatting.BOLD)) + 10;

         for (int n = 0; n <= 6; n++) {
            int size = n;
            String label = n == 0 ? "Auto" : "GUI " + n;
            int w = this.font.width(label) + 12;
            this.buttons
               .add(
                  new AstraScreen.Btn(AstraScreen.Kind.CROSSHAIR_SIZE, bx, this.barY + 3, w, 16, label, null, null, () -> {
                     // Saved right away, like GUI Tweaks › Crosshair size (Apply never puts an old size back).
                     this.crosshairSize = size;
                     AstraConfig.setCrosshairSize(size);
                  })
               );
            bx += w + 3;
         }
      }
   }

   private void renderBar(GuiGraphics ctx, int mx, int my, double time) {
      ctx.fill(this.gridX, this.barY - 5, this.x1 - 10, this.barY - 4, com.astra.MenuTheme.cardHover());
      if (this.group == Group.TOTEMS) {
         ctx.drawString(this.font, Component.literal("Totem size").withStyle(ChatFormatting.BOLD), this.gridX, this.barY + 3, -1, true);
         int pct = Variant.SizeVariant.percentOf(this.pending.getOrDefault(Category.TOTEM_SIZE, "vanilla"));
         ctx.drawString(this.font, this.totemCompact ? (pct == 0 ? "Big (0%)" : pct + "% smaller") : "+ small pop", this.gridX, this.barY + 13, -37931, false);
         int ty = this.barY + 10;
         int k = this.cwX + Math.round(pct / 90.0F * this.cwW);
         round(ctx, this.cwX, ty - 1, this.cwW, 3, com.astra.MenuTheme.cardHover());
         ctx.fill(this.cwX, ty - 1, k, ty + 2, accent(time * 0.2));
         boolean hov = mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3 && my >= this.barY + 2 && my < this.barY + 18;
         round(ctx, k - 2, ty - 5, 5, 11, !hov && this.drag != 5 ? com.astra.MenuTheme.text() : -1);
         if (!this.totemCompact) {
            ctx.drawString(this.font, pct == 0 ? "Big (0%)" : pct + "% smaller", this.cwX + this.cwW + 8, this.barY + 7, pct > 0 ? com.astra.MenuTheme.text() : com.astra.MenuTheme.subtext(), false);
         }
         for (AstraScreen.Btn b : this.buttons) {
            if (b.kind == AstraScreen.Kind.TOTEM_STOP && POP_PARTICLES.equals(b.label)) {
               boolean bh = b.contains(mx, my);
               boolean pon = com.astra.Effects.customTotem;
               round(ctx, b.x, b.y, b.w, b.h, pon ? withAlpha(accent(time * 0.15), bh ? 200 : 150) : (bh ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card()));
               outline(ctx, b.x, b.y, b.w, b.h, bh ? com.astra.MenuTheme.edgeHover() : com.astra.MenuTheme.edgeSoft());
               ctx.drawCenteredString(this.font, b.label, b.x + b.w / 2, b.y + 4, -1);
               if (bh) {
                  ctx.setTooltipForNextFrame(this.font, Component.literal("Custom Totem Pop Particle: your own pop particles and pop model"), mx, my);
               }
            }
         }
         if (hov) {
            ctx.setTooltipForNextFrame(this.font, Component.literal("How much smaller your held totem is — press Apply"), mx, my);
         }
      } else if (this.group == Group.COBWEB) {
         ctx.drawString(this.font, Component.literal("Opacity").withStyle(ChatFormatting.BOLD), this.gridX, this.barY + 7, -1, true);
         int ty = this.barY + 10;
         int k = this.cwX + Math.round(this.cobwebOpacity / 100.0F * this.cwW);
         round(ctx, this.cwX, ty - 1, this.cwW, 3, com.astra.MenuTheme.cardHover());
         ctx.fill(this.cwX, ty - 1, k, ty + 2, accent(time * 0.2));
         boolean hov = mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3 && my >= this.barY + 2 && my < this.barY + 18;
         round(ctx, k - 2, ty - 5, 5, 11, !hov && this.drag != 3 ? com.astra.MenuTheme.text() : -1);
         ctx.drawString(
            this.font, this.cobwebOpacity + "%", this.cwX + this.cwW + 8, this.barY + 7, this.cobwebOpacity < 100 ? com.astra.MenuTheme.text() : com.astra.MenuTheme.subtext(), false
         );
         if (hov) {
            ctx.setTooltipForNextFrame(this.font, Component.literal("How see-through cobwebs are (100% = normal) — press Apply"), mx, my);
         }
      } else if (this.group == Group.END_CRYSTALS) {
         boolean on = com.astra.Effects.crystalCoreGlow;
         ctx.drawString(this.font, Component.literal("Glow").withStyle(ChatFormatting.BOLD), this.gridX, this.barY + 7, -1, true);
         boolean hovT = mx >= this.coreX && mx < this.coreX + 30 && my >= this.barY + 1 && my < this.barY + 19;
         // the switch
         round(ctx, this.coreX, this.barY + 5, 26, 12, on ? withAlpha(accent(time * 0.2), 220) : com.astra.MenuTheme.cardHover());
         round(ctx, on ? this.coreX + 15 : this.coreX + 2, this.barY + 7, 9, 8, -1);
         if (hovT) {
            ctx.setTooltipForNextFrame(this.font, Component.literal("The inside of end crystals glows in your colour - easier to see in fights"), mx, my);
         }

         for (int i = 0; i < CORE_COLOURS.length; i++) {
            int sx = this.coreSwX + i * 13;
            boolean sel = on && (com.astra.Effects.crystalCoreColor & 0xFFFFFF) == CORE_COLOURS[i];
            if (sel) {
               round(ctx, sx - 1, this.barY + 4, 13, 14, -1);
            }

            round(ctx, sx, this.barY + 5, 11, 12, 0xFF000000 | (CORE_COLOURS[i] == 0 ? com.astra.CrystalGlow.coreColor() : CORE_COLOURS[i]));
            if (CORE_COLOURS[i] == 0) {
               ctx.drawString(this.font, "A", sx + 3, this.barY + 7, 0xFF000000, false);
               if (mx >= sx && mx < sx + 11 && my >= this.barY + 5 && my < this.barY + 17) {
                  ctx.setTooltipForNextFrame(this.font, Component.literal("Auto: the colour of your crystal style"), mx, my);
               }
            }
         }

         int ty = this.barY + 10;
         int pct = com.astra.Effects.crystalCoreStrength;
         int k = this.cwX + Math.round(pct / 100.0F * this.cwW);
         round(ctx, this.cwX, ty - 1, this.cwW, 3, com.astra.MenuTheme.cardHover());
         ctx.fill(this.cwX, ty - 1, k, ty + 2, on ? com.astra.CrystalGlow.coreColor() : com.astra.MenuTheme.subtext());
         boolean hovS = mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3 && my >= this.barY + 2 && my < this.barY + 18;
         round(ctx, k - 2, ty - 5, 5, 11, !hovS && this.drag != 6 ? com.astra.MenuTheme.text() : -1);
         ctx.drawString(this.font, "Strength " + pct + "%", this.cwX + this.cwW + 8, this.barY + 7, on ? com.astra.MenuTheme.text() : com.astra.MenuTheme.subtext(), false);
         if (hovS) {
            ctx.setTooltipForNextFrame(this.font, Component.literal("How bright the glow is (live, no Apply needed)"), mx, my);
         }
      } else if (this.oreBar()) {
         if (this.oreLabel) {
            ctx.drawString(this.font, Component.literal("Glowing ores").withStyle(ChatFormatting.BOLD), this.gridX, this.barY + 7, -1, true);
         }
         int shown = this.oreGlowShown();
         for (AstraScreen.Btn b : this.buttons) {
            if (b.kind == AstraScreen.Kind.ORE_GLOW) {
               boolean sel = b.label.equals(this.oreNames[shown]);
               boolean hover = b.contains(mx, my);
               if (sel) {
                  ctx.fillGradient(b.x + 1, b.y, b.x + b.w - 1, b.y + b.h, withAlpha(accent(time * 0.15), 144), withAlpha(accent(time * 0.15 + 0.3), 112));
                  outline(ctx, b.x, b.y, b.w, b.h, accent(time * 0.15));
               } else {
                  round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
                  outline(ctx, b.x, b.y, b.w, b.h, hover ? withAlpha(com.astra.MenuTheme.accent2(), 170) : com.astra.MenuTheme.cardHover());
               }

               ctx.drawString(this.font, b.label, b.x + 6, b.y + 4, sel ? -1 : com.astra.MenuTheme.text(), sel);
               if (hover) {
                  int i = java.util.Arrays.asList(this.oreNames).indexOf(b.label);
                  ctx.setTooltipForNextFrame(this.font, Component.literal(i <= 0 ? "Glowing ores: off, ores look normal"
                     : "Glowing ores: " + ORE_GLOW[i].toLowerCase() + " - the specks of every ore light up in dark caves. Press Apply"), mx, my);
               }
            }
         }
      } else if (this.group == Group.CROSSHAIR) {
         ctx.drawString(this.font, Component.literal("Crosshair size").withStyle(ChatFormatting.BOLD), this.gridX, this.barY + 7, -1, true);

         for (AstraScreen.Btn b : this.buttons) {
            if (b.kind == AstraScreen.Kind.CROSSHAIR_SIZE) {
               boolean sel = b.label.equals(this.crosshairSize == 0 ? "Auto" : "GUI " + this.crosshairSize);
               boolean hover = b.contains(mx, my);
               if (sel) {
                  ctx.fillGradient(b.x + 1, b.y, b.x + b.w - 1, b.y + b.h, withAlpha(accent(time * 0.15), 144), withAlpha(accent(time * 0.15 + 0.3), 112));
                  outline(ctx, b.x, b.y, b.w, b.h, accent(time * 0.15));
               } else {
                  round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
                  outline(ctx, b.x, b.y, b.w, b.h, hover ? withAlpha(com.astra.MenuTheme.accent2(), 170) : com.astra.MenuTheme.cardHover());
               }

               ctx.drawString(this.font, b.label, b.x + 6, b.y + 4, sel ? -1 : com.astra.MenuTheme.text(), sel);
               if (hover) {
                  ctx.setTooltipForNextFrame(
                     this.font,
                     Component.literal(
                        b.label.equals("Auto") ? "Follows your GUI scale" : "As big as at GUI scale " + b.label.substring(4) + ", whatever your GUI scale is"
                     ),
                     mx,
                     my
                  );
               }
            }
         }
      }
   }

   private static Section lastSection;
   private String vipMessage = "";

   /** The self-drawn page for this tab (Sounds, Photo, Friends), or null for the classic pages. */
   private PanelBase panel() {
      if (this.group == null || this.section == null) {
         return null;
      }

      return switch (this.group) {
         case SOUNDS -> this.panels.computeIfAbsent(Group.SOUNDS, g -> new SoundsPanel(this, this.font));
         case PHOTO -> this.panels.computeIfAbsent(Group.PHOTO, g -> new PhotoPanel(this, this.font));
         case FRIENDS -> this.panels.computeIfAbsent(Group.FRIENDS, g -> new FriendsPanel(this, this.font));
         case ACCOUNT -> this.panels.computeIfAbsent(Group.ACCOUNT, g -> new AccountPanel(this, this.font));
         case GROUPS -> this.panels.computeIfAbsent(Group.GROUPS, g -> new GroupsPanel(this, this.font));
         case EMOTES -> this.panels.computeIfAbsent(Group.EMOTES, g -> new EmotesPanel(this, this.font));
         case SKIN -> this.panels.computeIfAbsent(Group.SKIN, g -> new SkinPanel(this, this.font));
         case DEBUG -> this.panels.computeIfAbsent(Group.DEBUG, g -> new DebugPanel(this, this.font));
         case MOD_AUTO_TEXT -> this.panels.computeIfAbsent(Group.MOD_AUTO_TEXT, g -> new AutoTextPanel(this, this.font));
         case MOD_COMMAND_KEYS -> this.panels.computeIfAbsent(Group.MOD_COMMAND_KEYS, g -> new CommandKeysPanel(this, this.font));
         case MOD_MUSIC -> this.panels.computeIfAbsent(Group.MOD_MUSIC, g -> new MusicPanel(this, this.font));
         case MOD_BROWSER -> this.panels.computeIfAbsent(Group.MOD_BROWSER, g -> new BrowserPanel(this, this.font));
         case MOD_DROP_GUARD -> this.panels.computeIfAbsent(Group.MOD_DROP_GUARD, g -> new DropGuardPanel(this, this.font));
         case MOD_HOLO -> this.panels.computeIfAbsent(Group.MOD_HOLO, g -> new HoloPanel(this, this.font));
         case MOD_TRAILS -> this.panels.computeIfAbsent(Group.MOD_TRAILS, g -> new TrailsPanel(this, this.font));
         case MOD_RENDERS -> this.panels.computeIfAbsent(Group.MOD_RENDERS, g -> new RendersPanel(this, this.font));
         // Kill and mace effects: the gallery with the big preview (the other modules of these groups keep their rows).
         case EFFECTS_COMBAT -> "Kill Effects".equals(MenuShell.openedModule) ? this.panels.computeIfAbsent(Group.EFFECTS_COMBAT, g -> new EffectGalleryPanel(this, this.font, true)) : null;
         case EFFECTS_WEAPONS -> "Mace Effects".equals(MenuShell.openedModule) ? this.panels.computeIfAbsent(Group.EFFECTS_WEAPONS, g -> new EffectGalleryPanel(this, this.font, false)) : null;
         case MOD_WAYPOINTS -> this.panels.computeIfAbsent(Group.MOD_WAYPOINTS, g -> new WaypointsPanel(this, this.font));
         case MOD_WATCH -> this.panels.computeIfAbsent(Group.MOD_WATCH, g -> new WatchPanel(this, this.font));
         case HITBOX_ENTITIES -> this.panels.computeIfAbsent(Group.HITBOX_ENTITIES, g -> new HitboxEntitiesPanel(this, this.font));
         case ADDON -> addonPage == null ? null : this.panels.computeIfAbsent(Group.ADDON, g -> addonPage.apply(this));
         case CLIENT_KITS -> this.panels.computeIfAbsent(Group.CLIENT_KITS, g -> new ClientKitsPanel(this, this.font));
         case FIGHT_PRESETS -> this.panels.computeIfAbsent(Group.FIGHT_PRESETS, g -> new FightPresetsPanel(this, this.font));
         case PACK_SKY -> this.panels.computeIfAbsent(Group.PACK_SKY, g -> new PackSkyPanel(this, this.font));
         case SOUND_PACKS -> this.panels.computeIfAbsent(Group.SOUND_PACKS, g -> new SoundPacksPanel(this, this.font));
         case MOD_EFFECT_COMBOS -> this.panels.computeIfAbsent(Group.MOD_EFFECT_COMBOS, g -> new EffectCombosPanel(this, this.font));
         case STYLE_COMBOS -> this.panels.computeIfAbsent(Group.STYLE_COMBOS, g -> new StyleCombosPanel(this, this.font));
         case STUDIO_HEAD, STUDIO_FACE, STUDIO_BACK, STUDIO_TAIL, STUDIO_PET, STUDIO_AURA -> this.panels.computeIfAbsent(this.group, g -> new StudioCosmeticsPanel(this, this.font, g));
         case CUSTOM_LOOK -> this.panels.computeIfAbsent(Group.CUSTOM_LOOK, g -> new CustomLooksPanel(this, this.font));
         case CREATOR_CODE -> this.panels.computeIfAbsent(Group.CREATOR_CODE, g -> new CreatorPanel(this, this.font));
         case CONFIGS -> communityTab ? this.panels.computeIfAbsent(Group.CONFIGS, g -> new CommunityPanel(this, this.font)) : null;
         default -> null;
      };
   }

   private ModuleSearch moduleSearch;

   void rebuild() {
      this.rebuildWidgets();
   }

   void addSearchField(net.minecraft.client.gui.components.EditBox f) {
      this.addWidget(f);
      this.setFocused(f);
   }

   /** Jumps to what the module search found. */
   private void openSearchResult(ModuleSearch.Entry e) {
      this.moduleSearch.close();
      this.openGroup(e.group());
      if (e.category() != null && !e.group().isPanel()) {
         Category c = this.matchMaterial(e.category());
         this.current = c;
         lastPiece.put(e.group(), c);
         this.rebuildWidgets();
      }
   }

   /** Lets a panel add a vanilla widget (text fields) to this screen. */
   <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T addPanelWidget(T widget) {
      return this.addRenderableWidget(widget);
   }

   /** For the game test: open the module search with some text. */
   public void searchForTest(String q) {
      if (!this.moduleSearch.isOpen()) {
         this.moduleSearch.toggle(this);
      }

      this.moduleSearch.setQuery(q);
   }

   /** For the game test: jump to a tab. */
   /** Gametest: one of the shell's pages (MODULES, SETTINGS, SOCIAL, WARDROBE, PROFILES), optionally a category. */
   /** The crosshair editor changed Transparent / White: keep the menu's copy in step so Apply doesn't put the old one back. */
   void syncCrosshairInvert(boolean on) {
      this.toggles.put(Toggle.INVERT_CROSSHAIR, on);
   }

   void syncCrosshairSize() {
      this.crosshairSize = AstraConfig.crosshairSize();
   }

   public void hitboxEntityForTest(net.minecraft.world.entity.EntityType<?> type) {
      HitboxEntitiesPanel.selected = type;
      this.openGroup(Group.HITBOX_ENTITIES);
      this.rebuildWidgets();
   }

   public void shellSearchForTest(String q) {
      MenuShell.setQueryForTest(q);
      this.rebuildWidgets();
   }

   /** Every module's name (sent to the backend, so the admin panel can give each one a rank). */
   public static List<String> moduleNames() {
      return MenuShell.modules().stream().map(MenuShell.Module::name).toList();
   }

   /** Game test: a tab like a click on it; returns whether a page is open on the right (Looks drawer). */
   public boolean goNavForTest(String nav) {
      this.shell.goForTest(MenuShell.Nav.valueOf(nav));
      this.rebuildWidgets();
      return MenuShell.detail && MenuShell.drawerX(this.x0, this.x1) > 0;
   }

   /** Game test: show the pop-up of a Design setting (or palette:<id>) without the mouse; null hides it. */
   /** Game test: the hover text of a module. */
   public static List<net.minecraft.util.FormattedCharSequence> moduleTipForTest(net.minecraft.client.gui.Font font, String name) {
      return MenuShell.moduleTipForTest(font, name);
   }

   public static void tipForTest(String tip) {
      MenuShell.testTip = tip;
   }

   /** Game test: switches every module with an on/off switch on (or off); returns how many. */
   public static int setAllModulesForTest(boolean on, java.util.Set<String> skip) {
      int n = 0;
      for (MenuShell.Module m : MenuShell.modules()) {
         if (m.toggles() && m.set() != null && !skip.contains(m.name())) {
            try {
               m.set().accept(on);
               n++;
            } catch (RuntimeException e) {
               System.out.println("[astra-test] could not switch " + m.name() + ": " + e);
            }
         }
      }

      return n;
   }

   /** Game test: the names of all modules. */
   public static java.util.List<String> moduleNamesForTest() {
      return MenuShell.modulesForTest();
   }

   /** Game test: opens a module's page as a click on its card does. */
   public boolean openModuleForTest(String name) {
      MenuShell.Module m = MenuShell.modules().stream().filter(x -> x.name().equals(name)).findFirst().orElse(null);
      if (m == null) {
         return false;
      }

      MenuShell.openedModule = m.name();
      MenuShell.prepare(m);
      this.rebuild();
      this.openGroup(m.group());
      return true;
   }

   public void showNavForTest(String nav, String category) {
      MenuShell.nav = MenuShell.Nav.valueOf(nav);
      MenuShell.detail = false;
      MenuShell.testCategory(category);
      this.rebuildWidgets();
   }

   /** Game test: profiles with real input — click the name box, type, click Save, then Delete twice. */
   public String profilesSelfTest(String name) {
      StringBuilder log = new StringBuilder();
      MenuShell.nav = MenuShell.Nav.PROFILES;
      this.openGroup(Group.CONFIGS);
      this.rebuildWidgets();
      int fx = this.nameField.getX() + 5;
      int fy = this.nameField.getY() + 5;
      this.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(fx, fy, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
      log.append("field focused=").append(this.nameField.isFocused());
      for (char ch : name.toCharArray()) {
         this.charTyped(new net.minecraft.client.input.CharacterEvent(ch, 0));
      }

      log.append(" typed='").append(this.nameText).append("'");
      AstraScreen.Btn save = this.buttons.stream().filter(b -> "Save".equals(b.label)).findFirst().orElse(null);
      if (save == null) {
         return log.append(" no Save button").toString();
      }

      int styleBefore = com.astra.Effects.xhairStyle;
      com.astra.Effects.xhairStyle = 4;
      this.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(save.x + 3, save.y + 3, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
      log.append(" saved=").append(com.astra.Profiles.names().contains(name));
      // The module settings come back with Use.
      com.astra.Effects.xhairStyle = 0;
      AstraScreen.Btn use = null;
      for (Object[] row : this.configRows) {
         if (name.equals(row[0])) {
            int ry = (Integer)row[1];
            use = this.buttons.stream().filter(b -> b.y == ry + 1 && ("Use".equals(b.label) || "Reload".equals(b.label))).findFirst().orElse(null);
         }
      }

      if (use != null) {
         this.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(use.x + 3, use.y + 3, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
      }

      log.append(" modulesBack=").append(com.astra.Effects.xhairStyle == 4);
      com.astra.Effects.xhairStyle = styleBefore;
      for (int i = 0; i < 2; i++) {
         AstraScreen.Btn del = null;
         for (Object[] row : this.configRows) {
            if (name.equals(row[0])) {
               int ry = (Integer)row[1];
               del = this.buttons.stream().filter(b -> b.y == ry + 1 && ("Delete".equals(b.label) || "Sure?".equals(b.label))).findFirst().orElse(null);
            }
         }

         if (del == null) {
            return log.append(" no Delete button (rows ").append(this.configRows.size()).append(")").toString();
         }

         this.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(del.x + 3, del.y + 3, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
      }

      return log.append(" deleted=").append(!com.astra.Profiles.names().contains(name)).append(" status='").append(this.status.getString()).append("'").toString();
   }

   /** Gametest: Looks › Textures › Ores with its glow bar; clicks a strength button by name (null = none). */
   public String oreBarForTest(String click) {
      MenuShell.nav = MenuShell.Nav.LOOKS;
      this.openGroup(Group.TEXTURES);
      this.current = Category.ORES;
      this.rebuildWidgets();
      if (click != null) {
         String want = this.oreNames[java.util.Arrays.asList(ORE_GLOW).indexOf(click)];
         this.buttons.stream().filter(b -> b.kind == AstraScreen.Kind.ORE_GLOW && b.label.equals(want)).findFirst()
            .ifPresent(b -> this.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(b.x + 3, b.y + 3, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false));
      }
      return "bar=" + this.oreBar() + " buttons=" + this.buttons.stream().filter(b -> b.kind == AstraScreen.Kind.ORE_GLOW).count() + " on=" + this.isOn(Toggle.GLOW_ORES)
         + " level=" + com.astra.Effects.glowOreLevel + " status='" + this.status.getString() + "'";
   }

   public void showGroupForTest(Group g) {
      this.openGroup(g);
   }

   /** Gametest: Looks › a style category's card grid (scrolled to the top). */
   public void showCategoryForTest(Category c) {
      MenuShell.nav = MenuShell.Nav.LOOKS;
      this.openGroup(c.group);
      this.current = c;
      this.scroll = 0;
      this.rebuildWidgets();
   }

   /** Gametest: every scroll position of this screen in one string (did a wheel step move anything?). */
   public String scrollStateForTest() {
      return (int)this.scroll + "/" + this.cosScroll + "/" + this.animScroll + "/" + this.itScroll + "/" + MenuShell.scrollStateForTest()
         + (this.panel() != null ? "/" + this.panel().getClass().getSimpleName() : "");
   }

   /** Gametest: a module's own panel, whatever the rank filter says. */
   public void showPanelForTest(Group g, String module) {
      MenuShell.nav = MenuShell.Nav.MODULES;
      MenuShell.openedModule = module;
      this.openGroup(g);
   }

   /** Gametest: a module card clicked (its settings in the drawer, only its own rows). */
   public void showModuleForTest(String name) {
      MenuShell.nav = MenuShell.Nav.MODULES;
      MenuShell.modules().stream().filter(m -> m.name().equals(name)).findFirst().ifPresent(m -> {
         MenuShell.openedModule = name;
         this.openGroup(m.group());
      });
   }

   /** Opens straight on the Account tab (the account button on the title screen and server list). */
   /** Opens on the Social page (the pause menu's Friends button). */
   public void showFriends() {
      MenuShell.nav = MenuShell.Nav.SOCIAL;
      this.openGroup(Group.FRIENDS);
   }

   public void showAccounts() {
      this.openGroup(Group.ACCOUNT);
   }

   /** Jumps to another tab (used by the Photo page's "Open Pixel Edit"). */
   /** The page an add-on opened (see {@link #openAddonPage}). */
   private static java.util.function.Function<AstraScreen, PanelBase> addonPage;

   /**
    * For add-ons: opens one of their settings pages in Astra's menu, in Astra's look. Back / close returns to parent.
    * page builds the page (a PanelBase from the add-on's own classes in this package).
    */
   public static void openAddonPage(net.minecraft.client.gui.screens.Screen parent, String title, java.util.function.Supplier<net.minecraft.world.item.Item> icon,
      java.util.function.Function<AstraScreen, PanelBase> page) {
      addonPage = page;
      Group.ADDON.retitle(title, icon);
      AstraScreen s = new AstraScreen(parent);
      net.minecraft.client.Minecraft.getInstance().setScreen(s);
      s.panels.remove(Group.ADDON);
      s.openGroup(Group.ADDON);
   }

   public void openGroup(Group g) {
      if (!com.astra.Plus.allowed(g, null)) {
         // Locked without Astra+: a short note, and the Astra+ page instead.
         com.astra.Plus.nudge();
         MenuShell.Nav keep = MenuShell.nav;
         this.selectGroup(Group.VIP);
         MenuShell.opened(this.group);
         MenuShell.nav = keep; // stay in Looks / Effects (the Astra+ page opens there), don't jump to Modules
         this.rebuildWidgets();
         return;
      }

      this.selectGroup(g);
      MenuShell.opened(this.group);
      if (this.group == Group.GROUPS) {
         // Social › Groups is a Social page like Friends / Accounts (MenuShell.opened only knows those two).
         MenuShell.nav = MenuShell.Nav.SOCIAL;
         MenuShell.detail = false;
      }
      this.rebuildWidgets();
   }

   /** Switches to a group's page without re-initialising (the shell's own pages call this). */
   private void selectGroup(Group g) {
      if (!Section.of(g).visible() || !g.isPanel() && g.categories(this.diamond).isEmpty()) {
         // hidden, or a page whose looks moved elsewhere (e.g. Rails now under Blocks): the first page instead of a crash
         g = g == Group.RAILS ? Group.BLOCK_LOOKS : Section.PVP.groups.get(0);
      }

      this.openSection(Section.of(g));
      this.group = g;
      lastGroup.put(this.section, g);
      if (!g.isPanel()) {
         this.current = this.matchMaterial(lastPiece.getOrDefault(g, g.categories(this.diamond).get(0)));
      }
   }

   // --- for MenuShell ---------------------------------------------------------------------------

   void reinit() {
      this.rebuildWidgets();
   }

   void playClickSound() {
      this.playClick();
   }

   public Group currentGroup() {
      return this.group;
   }

   void livePreviewAt(GuiGraphics ctx, int x0, int y0, int x1, int y1, int mx, double time) {
      this.livePreview(ctx, x0, y0, x1, y1, mx, time);
   }

   private void openSection(Section s) {
      if (!s.visible()) {
         s = Section.PVP;
      }

      this.section = s;
      lastSection = s;
      Group g = lastGroup.getOrDefault(s, s.groups.get(0));
      this.group = g;
      if (!g.isPanel()) {
         this.current = this.matchMaterial(lastPiece.getOrDefault(g, g.categories(this.diamond).get(0)));
      }

      this.scroll = 0.0;
      this.gridGlide.jump(0);
      this.status = Component.empty();
   }

   private void initHome() {
      List<Section> big = Arrays.stream(Section.values()).filter(s -> s.big).toList();
      int gap = 10;
      int cw = Math.max(54, Math.min(104, (this.width - 40 - gap * (big.size() - 1)) / big.size()));
      int ch = Math.min(cw, Math.max(64, this.height * 3 / 10));
      int rowW = big.size() * cw + (big.size() - 1) * gap;
      int bx = (this.width - rowW) / 2;
      int by = Math.max(this.height * 36 / 100, 76);

      for (int i = 0; i < big.size(); i++) {
         Section s = big.get(i);
         this.buttons
            .add(new AstraScreen.Btn(AstraScreen.Kind.SECTION, bx + i * (cw + gap), by, cw, ch, s.label, null, null, () -> this.openSection(s)));
      }

      int sw = 58;
      int sh = 40;
      int sg = 8;
      int sy = by + ch + 16;
      boolean site = !com.astra.Backend.URL.isEmpty();
      int n = site ? 3 : 2;
      int sx = (this.width - (n * sw + (n - 1) * sg)) / 2;
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.SMALL, sx, sy, sw, sh, "Configs", null, null, () -> this.openSection(Section.CONFIGS)));
      this.buttons
         .add(
            new AstraScreen.Btn(
               AstraScreen.Kind.SMALL, sx + sw + sg, sy, sw, sh, "Cosmetics", null, null, () -> this.openSection(Section.COSMETICS)
            )
         );
      if (site) {
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.SMALL,
                  sx + 2 * (sw + sg),
                  sy,
                  sw,
                  sh,
                  "Website",
                  null,
                  null,
                  () -> ConfirmLinkScreen.confirmLinkNow(this, com.astra.Backend.URL)
               )
            );
      }

      String newer = Announcements.newerVersion();
      String title = Announcements.latestTitle();
      if (title != null) {
         String label = newer != null ? "✦ Update " + newer + " is out: " + title + " — click to download" : "✦ What's new: " + title;
         int bw = Math.min(this.width - 40, this.font.width(label) + 20);
         int byy = sy + sh + 12 + 16 <= this.height - 6 ? sy + sh + 12 : 6;
         String url = newer != null ? (com.astra.Backend.URL + "/#download") : (com.astra.Backend.URL + "/#news");
         this.buttons
            .add(
               new AstraScreen.Btn(
                  newer != null ? AstraScreen.Kind.PRIMARY : AstraScreen.Kind.BUTTON,
                  (this.width - bw) / 2,
                  byy,
                  bw,
                  16,
                  this.font.plainSubstrByWidth(label, bw - 12),
                  null,
                  null,
                  () -> ConfirmLinkScreen.confirmLinkNow(this, url)
               )
            );
      }
   }

   private void renderHome(GuiGraphics ctx, int mx, int my) {
      Component title = Component.literal("Astra Client");
      float scale = Math.max(2.0F, Math.min(4.0F, this.width / 120.0F));
      int ty = Math.max(this.height * 36 / 100, 76) - (int)(scale * 8.0F) - 22;
      Gui.push(ctx);
      Gui.translate(ctx, this.width / 2.0F - this.font.width(title) * scale / 2.0F, ty);
      Gui.scale(ctx, scale, scale);
      ctx.drawString(this.font, title, 0, 0, -1, false);
      Gui.pop(ctx);
      Component sub = this.status.getString().isEmpty() ? Component.literal("Astra Client").withStyle(ChatFormatting.GRAY) : this.status;
      ctx.drawCenteredString(this.font, sub, this.width / 2, ty + (int)(scale * 8.0F) + 4, -1);
      int unsaved = this.unsavedChanges();

      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.PRIMARY || b.kind == AstraScreen.Kind.BUTTON) {
            boolean hover = b.contains(mx, my);
            boolean update = b.kind == AstraScreen.Kind.PRIMARY;
            round(ctx, b.x, b.y, b.w, b.h, update ? withAlpha(com.astra.MenuTheme.accent(), hover ? 224 : 176) : (hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card()));
            outline(ctx, b.x, b.y, b.w, b.h, update ? -1056964609 : (hover ? com.astra.MenuTheme.edgeHover() : com.astra.MenuTheme.edgeSoft()));
            ctx.drawCenteredString(this.font, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, -1);
         } else if (b.kind == AstraScreen.Kind.SECTION || b.kind == AstraScreen.Kind.SMALL) {
            boolean hover = b.contains(mx, my);
            boolean isApply = b.label.equals("Apply");
            int fill = isApply && unsaved > 0 ? withAlpha(com.astra.MenuTheme.accent(), hover ? 192 : 144) : (hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
            round(ctx, b.x, b.y, b.w, b.h, fill);
            outline(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.edgeHover() : com.astra.MenuTheme.edgeSoft());
            if (b.kind == AstraScreen.Kind.SECTION) {
               Section s = Section.byLabel(b.label);
               int iconSpace = b.h - 30;
               float is = Math.max(1.0F, Math.min(2.5F, Math.min(b.w / 40.0F, iconSpace / 17.0F)));
               Gui.push(ctx);
               Gui.translate(ctx, b.x + b.w / 2.0F - 8.0F * is, b.y + 5 + (iconSpace - 16.0F * is) / 2.0F);
               Gui.scale(ctx, is, is);
               ctx.renderItem(new ItemStack(s.icon()), 0, 0);
               Gui.pop(ctx);
               int ly = b.y + b.h - 22;
               ctx.drawCenteredString(this.font, b.label, b.x + b.w / 2, ly, -1);
               ctx.fill(b.x + b.w / 2 - 7, ly + 12, b.x + b.w / 2 + 7, ly + 13, com.astra.MenuTheme.edgeHover());
               if (s.groups.stream().anyMatch(this::groupChanged)) {
                  round(ctx, b.x + b.w - 9, b.y + 5, 4, 4, com.astra.MenuTheme.accent());
               }
            } else {
               Section s = Section.byLabel(b.label);
               if (s != null) {
                  ctx.renderItem(new ItemStack(s.icon()), b.x + b.w / 2 - 8, b.y + 6);
               } else if (b.label.equals("Website")) {
                  ctx.renderItem(new ItemStack(Items.COMPASS), b.x + b.w / 2 - 8, b.y + 6);
               } else {
                  String glyph = isApply ? "✔" : "✕";
                  Component g = Component.literal(glyph).withStyle(ChatFormatting.BOLD);
                  ctx.drawString(this.font, g, b.x + b.w / 2 - this.font.width(g) / 2, b.y + 10, -1, false);
               }

               String label = isApply && applyBusy() != null ? applyBusy() : isApply && justApplied() ? "Applied" : isApply && unsaved > 0 ? "Apply (" + unsaved + ")" : b.label;
               ctx.drawCenteredString(this.font, label, b.x + b.w / 2, b.y + b.h - 13, -1);
            }
         }
      }
   }

   /** switchTo: don't auto save this equip (see there). */
   private boolean noAutosave;

   private Profiles.Setup currentSetup() {
      return new Profiles.Setup(
         new EnumMap<>(this.pending), new EnumMap<>(this.toggles), this.shieldColor, this.crosshairSize, this.disabledShieldColor, this.cobwebOpacity
      );
   }

   /** Style Combos: the looks you have on now, with the crosshair size. */
   public Profiles.Setup comboSetup() {
      return new Profiles.Setup(new EnumMap<>(this.pending), new EnumMap<>(this.toggles), this.shieldColor, this.crosshairSize, this.disabledShieldColor, this.cobwebOpacity);
   }

   /** Puts a combo on and applies it (with its crosshair size; an old combo without one keeps yours); looks that need a pack you don't have, -1 if it failed. */
   public int applyCombo(Profiles.Setup s) {
      int size = s.crosshairSize() < 0 ? AstraConfig.crosshairSize() : s.crosshairSize();
      int missing = this.loadSetup(new Profiles.Setup(s.selections(), s.toggles(), s.shieldColor(), size, s.disabledShieldColor(), s.cobwebOpacity()));
      return this.equip() ? missing : -1;
   }

   private int loadSetup(Profiles.Setup s) {
      this.pending.clear();
      int missing = 0;

      for (Entry<Category, String> e : s.selections().entrySet()) {
         if (VariantRegistry.find(this.variants.get(e.getKey()), e.getValue()) != null) {
            this.pending.put(e.getKey(), e.getValue());
         } else {
            missing++;
         }
      }

      this.toggles.clear();
      this.toggles.putAll(s.toggles());
      this.shieldColor = s.shieldColor();
      if (this.shieldColor >= 0) {
         this.setHsvFrom(this.shieldColor);
      }

      this.crosshairSize = s.crosshairSize();
      AstraConfig.setCrosshairSize(this.crosshairSize);
      this.disabledShieldColor = s.disabledShieldColor();
      this.cobwebOpacity = s.cobwebOpacity();
      this.editingDisabled = false;
      return missing;
   }

   private void switchTo(Profiles.Setup s, String what, String activeName) {
      int missing = this.loadSetup(s);
      AstraConfig.setActiveConfig(activeName);
      // A profile that needs packs you don't have isn't saved over (it would lose those picks).
      this.noAutosave = missing > 0;
      boolean ok = this.equip();
      this.noAutosave = false;
      if (ok) {
         String msg = "✔ " + what + " equipped!";
         if (missing > 0) {
            msg = msg + " (" + missing + " need" + (missing == 1 ? "s a pack" : " packs") + " you don't have)";
         }

         this.status = Component.literal(msg).setStyle(Style.EMPTY.withColor(missing > 0 ? 16762967 : 7332768));
      }
   }

   private void saveConfig() {
      String name = this.nameText.trim();
      if (name.isEmpty()) {
         this.status = Component.literal("Type a name for your config first").withStyle(ChatFormatting.RED);
      } else {
         boolean existed = Profiles.names().contains(name);
         Profiles.save(name, this.currentSetup());
         AstraConfig.setActiveConfig(name);
         this.equip();
         this.nameText = "";
         this.profileScroll = 0;
         this.status = Component.literal("✔ " + (existed ? "Updated" : "Saved") + " '" + name + "'")
            .setStyle(Style.EMPTY.withColor(7332768));
      }
   }

   /** modules: the settings that go with the code (null = only the look). */
   private void copyCode(Profiles.Setup s, String what, com.google.gson.JsonObject modules) {
      this.withLookCode(
         s,
         (code, withLook) -> {
            if (modules == null || com.astra.Backend.URL.isEmpty()) {
               this.copied(code, what, withLook, false);
               return;
            }

            this.status = Component.literal("Uploading your module settings...").withStyle(ChatFormatting.GRAY);
            com.astra.ConfigShare.upload(modules).whenComplete((id, err) -> this.minecraft.execute(() -> {
               if (err == null && id != null) {
                  int sep = code.indexOf('~');
                  // code~look~config (look empty when there are no textures to share)
                  this.copied((sep < 0 ? code + "~" : code) + "~" + id, what, withLook, true);
               } else {
                  this.copied(code, what, withLook, false);
               }
            }));
         }
      );
   }

   private void copied(String code, String what, boolean withLook, boolean withModules) {
      this.minecraft.keyboardHandler.setClipboard(code);
      this.lastCode = code;
      String extra = withLook && withModules ? " — look + all module settings, no packs needed"
         : withModules ? " — look + all module settings" : withLook ? " — friends get the same look, no packs needed" : "";
      this.status = Component.literal("✔ Copied " + what + " code" + extra).setStyle(Style.EMPTY.withColor(7332768));
   }

   private void withLookCode(Profiles.Setup s, BiConsumer<String, Boolean> then) {
      String code = Profiles.shortCode(s);
      if (!com.astra.Backend.URL.isEmpty() && SharedLooks.anyNeedFiles(s.selections())) {
         this.status = Component.literal("Uploading your textures so friends don't need your packs...").withStyle(ChatFormatting.GRAY);
         SharedLooks.upload(s.selections(), this.variants)
            .whenComplete(
               (id, err) -> this.minecraft
                  .execute(
                     () -> {
                        if (err == null && id != null) {
                           then.accept(code + "~" + id, true);
                        } else {
                           String why = err == null ? "" : (err.getCause() != null ? err.getCause().getMessage() : err.getMessage());
                           then.accept(code, false);
                           if (err != null) {
                              this.status = Component.literal("✔ Copied code without textures (" + why + ") — friends need the same packs")
                                 .withStyle(ChatFormatting.GOLD);
                           }
                        }
                     }
                  )
            );
      } else {
         then.accept(code, false);
      }
   }

   /** Profiles › Publish: asks for a short description, then puts the setup (look + modules) in the Community tab. */
   private void publish(String name) {
      Profiles.Setup s = Profiles.get(name);
      if (s == null) {
         return;
      }
      com.google.gson.JsonObject modules = Profiles.modules(name);
      TextPrompt.open("Describe '" + name + "' (optional)", "", 140, desc -> {
         this.status = Component.literal("Publishing '" + name + "'…").withStyle(ChatFormatting.GRAY);
         this.withLookCode(s, (code, withLook) -> {
            java.util.concurrent.CompletableFuture<String> full = modules == null
               ? java.util.concurrent.CompletableFuture.completedFuture(code)
               : com.astra.ConfigShare.upload(modules).thenApply(id -> (code.indexOf('~') < 0 ? code + "~" : code) + "~" + id);
            full.thenCompose(c -> com.astra.Community.publish(name, desc == null ? "" : desc.trim(), c))
               .whenComplete((id, err) -> this.minecraft.execute(() -> {
                  if (err != null) {
                     Throwable t = err.getCause() != null ? err.getCause() : err;
                     this.status = Component.literal("✖ Couldn't publish: " + t.getMessage()).withStyle(ChatFormatting.RED);
                  } else {
                     this.status = Component.literal("✔ '" + name + "' is public now — see Community").setStyle(Style.EMPTY.withColor(7332768));
                  }
               }));
         });
      });
   }

   public void showCommunityForTest(boolean on) {
      communityTab = on;
      this.rebuildWidgets();
   }

   /** Creator setups › Load: keeps your own look as a profile first, then puts the creator's on. */
   public void loadCreatorSetup(String code, String name) {
      Profiles.save(com.astra.CreatorSetups.BACKUP, this.currentSetup());
      this.applyCode(code, name + "'s setup");
   }

   /** Creator setups › My look back. */
   public boolean restoreBeforeCreator() {
      Profiles.Setup mine = Profiles.get(com.astra.CreatorSetups.BACKUP);
      if (mine == null) {
         return false;
      }
      this.switchTo(mine, "Your own look", null);
      return true;
   }

   /** Creator setups › Show my setup: the same code friends paste (with your textures, no packs needed). */
   public void shareCreatorSetup(java.util.function.Consumer<String> done) {
      this.withLookCode(this.currentSetup(), (code, withLook) -> com.astra.CreatorSetups.share(code, "")
         .whenComplete((ok, err) -> this.minecraft.execute(() -> done.accept(err == null ? null : (err.getCause() != null ? err.getCause() : err).getMessage()))));
   }

   /** Community › Use: puts a published profile on (same as pasting its share code). */
   void useCommunityCode(String code, String name) {
      this.applyCode(code, "'" + name + "'");
   }

   private void importCode() {
      String clip = (this.codeText.isEmpty() ? this.minecraft.keyboardHandler.getClipboard() : this.codeText).trim();
      this.codeText = "";
      this.applyCode(clip, "Friend's code");
   }

   private void applyCode(String clip, String who) {
      // code~look~config: the third part is the friend's module settings.
      String[] parts = clip.split("~", -1);
      String configId = parts.length > 2 ? parts[2].trim() : "";
      clip = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[0] + "~" + parts[1] : parts[0];
      if (!configId.isEmpty()) {
         com.astra.ConfigShare.download(configId).whenComplete((mods, err) -> this.minecraft.execute(() -> {
            if (err == null) {
               com.astra.ConfigShare.apply(mods);
               this.status = Component.literal("✔ Equipped your friend's look and module settings").setStyle(Style.EMPTY.withColor(7332768));
            } else {
               String why = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
               this.status = Component.literal("Look equipped, but not their module settings (" + why + ")").withStyle(ChatFormatting.GOLD);
            }
         }));
      }

      int sep = clip.indexOf(126);

      Profiles.Setup setup;
      try {
         setup = Profiles.decode(sep < 0 ? clip : clip.substring(0, sep), this.variants);
      } catch (IllegalArgumentException e) {
         this.status = Component.literal(e.getMessage() + " — copy the whole code first").withStyle(ChatFormatting.RED);
         return;
      }

      if (sep < 0) {
         this.switchTo(setup, who, null);
      } else {
         this.status = Component.literal("Downloading your friend's look...").withStyle(ChatFormatting.GRAY);
         SharedLooks.download(clip.substring(sep + 1).trim())
            .whenComplete(
               (picks, err) -> this.minecraft
                  .execute(
                     () -> {
                        if (err != null) {
                           this.switchTo(setup, who, null);
                           String why = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
                           this.status = Component.literal("Equipped, but couldn't get their textures (" + why + ")").withStyle(ChatFormatting.GOLD);
                        } else {
                           this.rescan();
                           Map<Category, String> sel = new EnumMap<>(Category.class);
                           sel.putAll(setup.selections());
                           sel.putAll(picks);
                           this.switchTo(
                              new Profiles.Setup(
                                 sel, setup.toggles(), setup.shieldColor(), setup.crosshairSize(), setup.disabledShieldColor(), setup.cobwebOpacity()
                              ),
                              who,
                              null
                           );
                        }
                     }
                  )
            );
      }
   }

   /** The first label that fits a button this wide. */
   private String fit(int width, String... labels) {
      for (String l : labels) {
         if (this.font.width(l) + 8 <= width) {
            return l;
         }
      }

      return labels[labels.length - 1];
   }

   private static List<String> configNames() {
      // Your own setups first (with only a few rows on screen they were hidden below the presets).
      List<String> names = new ArrayList<>(Profiles.names());

      for (String p : Profiles.PRESETS.keySet()) {
         if (Profiles.showsPreset(p) && !names.contains(p)) {
            names.add(p);
         }
      }

      return names;
   }

   private void deleteConfig(String name) {
      if (!name.equals(this.confirmDelete)) {
         this.confirmDelete = name;
         this.status = Component.literal("Click Sure? to delete '" + name + "'").withStyle(ChatFormatting.GOLD);
      } else {
         Profiles.delete(name);
         this.confirmDelete = null;
         this.status = Component.literal("Deleted '" + name + "'").withStyle(ChatFormatting.GRAY);
      }
   }

   /** Profiles page: your own setups, or the Community tab with everyone's published ones. */
   static boolean communityTab;

   private void initConfigs(int cx) {
      this.cfgX = cx;
      this.cfgW = this.x1 - 10 - cx;
      // The normal layout leaves (y1 - 32 - (y0 + 152)) / 19 config rows; with fewer than two, squeeze the top part.
      this.cfgCompact = (this.y1 - 32 - (this.y0 + 152)) / 19 < 2;
      int tw = Math.min(110, (this.cfgW - 4) / 2);
      int tabX = cx;
      int tabY = this.y0 + 36;
      int tabH = 16;
      if (this.cfgCompact) {
         tw = Math.min(80, (this.cfgW - 4) / 4);
         tabX = cx + this.cfgW - 2 * tw - 4;
         tabY = this.y0 + 32;
         tabH = 14;
      }

      this.buttons.add(new AstraScreen.Btn(communityTab ? AstraScreen.Kind.BUTTON : AstraScreen.Kind.PRIMARY, tabX, tabY, tw, tabH, "My profiles", null, null, () -> {
         communityTab = false;
         this.rebuildWidgets();
      }));
      this.buttons.add(new AstraScreen.Btn(communityTab ? AstraScreen.Kind.PRIMARY : AstraScreen.Kind.BUTTON, tabX + tw + 4, tabY, tw, tabH, "Community", null, null, () -> {
         communityTab = true;
         this.rebuildWidgets();
      }));
      if (communityTab) {
         return;
      }
      int y = this.cfgCompact ? this.y0 + 35 : this.y0 + 38 + 22;
      this.cfgSaveY = y;
      String statsLabel = "Anonymous player count: " + (Stats.enabled() ? "ON" : "OFF");
      int sbw = this.font.width(statsLabel) + 12;
      this.buttons
         .add(
            new AstraScreen.Btn(
               AstraScreen.Kind.BUTTON, cx + this.cfgW - sbw, (this.cfgCompact ? y + 32 : y + 34) - 3, sbw, 13, statsLabel, null, null, () -> Stats.setEnabled(!Stats.enabled())
            )
         );
      this.nameField = new EditBox(this.font, cx + 1, y + 12, this.cfgW - 66, 14, Component.literal("Config name"));
      this.nameField.setMaxLength(32);
      this.nameField.setValue(this.nameText);
      this.nameField.setResponder(s -> this.nameText = s);
      this.nameField.setHint(Component.literal("Name this setup...").withStyle(ChatFormatting.DARK_GRAY));
      this.addWidget(this.nameField);
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, cx + this.cfgW - 60, y + 11, 60, 16, "Save", null, null, this::saveConfig));
      this.cfgCodeY = this.cfgCompact ? y + 32 : y + 34;
      int cy = this.cfgCodeY + 11;
      boolean site = !com.astra.Backend.URL.isEmpty();
      int third = site ? (this.cfgW - 8) / 3 : (this.cfgW - 4) / 2;
      this.buttons
         .add(
            new AstraScreen.Btn(
               AstraScreen.Kind.BUTTON,
               cx,
               cy,
               third,
               18,
               fit(third, "⎘ Copy My Code", "Copy My Code", "Copy Code", "Copy"),
               null,
               null,
               () -> this.copyCode(this.currentSetup(), "your", com.astra.Effects.toJson())
            )
         );
      this.buttons
         .add(
            new AstraScreen.Btn(
               AstraScreen.Kind.PRIMARY,
               cx + third + 4,
               cy,
               site ? third : this.cfgW - third - 4,
               18,
               fit(site ? third : this.cfgW - third - 4, "↓ Paste Friend's Code", "↓ Paste Code", "Paste Code", "Paste"),
               null,
               null,
               this::importCode
            )
         );
      if (site) {
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.BUTTON,
                  cx + 2 * (third + 4),
                  cy,
                  this.cfgW - 2 * (third + 4),
                  18,
                  fit(this.cfgW - 2 * (third + 4), "Share Online", "Share"),
                  null,
                  null,
                  () -> this.withLookCode(this.currentSetup(), (code, withLook) -> {
                     this.minecraft.keyboardHandler.setClipboard(code);
                     this.lastCode = code;
                     ConfirmLinkScreen.confirmLinkNow(this, (com.astra.Backend.URL + "/#share=") + code);
                  })
               )
            );
      }

      this.codeField = null;
      // compact: the hint line under the code buttons moves up beside "Share codes"
      this.cfgListY = this.cfgCodeY + (this.cfgCompact ? 32 : 46);
      int rowsTop = this.cfgListY + 12;
      // No forced first row: in a short window it was drawn over the Close / Apply buttons.
      this.cfgRows = Math.max(0, (this.y1 - 32 - rowsTop) / 19);
      if (Profiles.anyPresetHidden()) {
         String rl = "Restore presets";
         int rw = this.font.width(rl) + 12;
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, cx + this.cfgW - rw, this.cfgListY - 3, rw, 13, rl, null, null, () -> {
            Profiles.restorePresets();
            this.status = Component.literal("Built-in presets are back").withStyle(ChatFormatting.GRAY);
         }));
      }

      List<String> names = configNames();
      this.profileScroll = Math.max(0, Math.min(this.profileScroll, Math.max(0, names.size() - this.cfgRows)));
      this.configRows.clear();

      for (int i = 0; i < this.cfgRows && this.profileScroll + i < names.size(); i++) {
         String name = names.get(this.profileScroll + i);
         int ry = rowsTop + i * 19;
         this.configRows.add(new Object[]{name, ry});
         int bx = cx + this.cfgW - 4;
         bx -= 46;
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.BUTTON,
                  bx,
                  ry + 1,
                  46,
                  15,
                  name.equals(this.confirmDelete) ? "Sure?" : "Delete",
                  null,
                  null,
                  () -> this.deleteConfig(name)
               )
            );
         bx -= 44;
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.BUTTON, bx, ry + 1, 42, 15, "Code", null, null, () -> this.copyCode(Profiles.get(name), "'" + name + "'", Profiles.modules(name))
               )
            );
         bx -= 50;
         if (!com.astra.Backend.URL.isEmpty()) {
            this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, bx + 2, ry + 1, 46, 15, "Publish", null, null, () -> this.publish(name)));
         }
         bx -= 44;
         boolean active = name.equals(AstraConfig.activeConfig());
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, bx, ry + 1, 42, 15, active ? "Reload" : "Use", null, null, () -> {
            Profiles.Setup s = Profiles.get(name);
            if (s != null) {
               boolean modules = Profiles.applyModules(name);
               this.switchTo(s, "'" + name + "'" + (modules ? " with its modules" : ""), name);
            }
         }));
      }
   }

   private void renderConfigs(GuiGraphics ctx, int mx, int my, float delta, double time) {
      ctx.drawString(
         this.font, Component.literal("Save current setup").withStyle(ChatFormatting.BOLD), this.cfgX, this.cfgSaveY + 1, -1, true
      );
      ctx.drawString(
         this.font,
         this.font.plainSubstrByWidth("textures, modules & settings", this.cfgW - 6 - this.font.width(Component.literal("Save current setup").withStyle(ChatFormatting.BOLD)) - (this.cfgCompact ? 2 * Math.min(80, (this.cfgW - 4) / 4) + 12 : 0)),
         this.cfgX + 4 + this.font.width(Component.literal("Save current setup").withStyle(ChatFormatting.BOLD)),
         this.cfgSaveY + 1,
         com.astra.MenuTheme.subtext(),
         false
      );
      round(ctx, this.cfgX - 1, this.cfgSaveY + 11, this.cfgW - 64, 16, 1342177280);
      outline(ctx, this.cfgX - 1, this.cfgSaveY + 11, this.cfgW - 64, 16, this.nameField.isFocused() ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
      this.nameField.render(ctx, mx, my, delta);
      ctx.drawString(this.font, Component.literal("Share codes").withStyle(ChatFormatting.BOLD), this.cfgX, this.cfgCodeY + 1, -1, true);
      if (this.cfgCompact) {
         // beside the label, left of the player-count button
         int lx = this.cfgX + this.font.width(Component.literal("Share codes").withStyle(ChatFormatting.BOLD)) + 6;
         int room = this.cfgX + this.cfgW - (this.font.width("Anonymous player count: " + (Stats.enabled() ? "ON" : "OFF")) + 12) - 6 - lx;
         if (this.lastCode != null) {
            Component copied = Component.literal("Copied: ")
               .withStyle(ChatFormatting.GRAY)
               .append(Component.literal(this.lastCode).setStyle(Style.EMPTY.withColor(accent(time * 0.15) & 16777215)));
            ctx.drawString(this.font, net.minecraft.locale.Language.getInstance().getVisualOrder(this.font.substrByWidth(copied, Math.max(0, room))), lx, this.cfgCodeY + 1, -1, false);
         } else {
            // whole hint or a shorter one, never cut mid-word
            String hint = "";
            for (String h : new String[]{"Copy a friend's code, then press Paste", "Paste a friend's code", "Paste a code"}) {
               if (this.font.width(h) <= room) {
                  hint = h;
                  break;
               }
            }

            ctx.drawString(this.font, hint, lx, this.cfgCodeY + 1, com.astra.MenuTheme.subtext(), false);
         }
      } else if (this.lastCode != null) {
         Component copied = Component.literal("Copied: ")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(this.lastCode).setStyle(Style.EMPTY.withColor(accent(time * 0.15) & 16777215)));
         ctx.drawString(this.font, copied, this.cfgX, this.cfgCodeY + 33, -1, false);
      } else {
         ctx.drawString(this.font, this.font.plainSubstrByWidth("Copy a friend's code, then press Paste — it's equipped instantly", this.cfgW), this.cfgX, this.cfgCodeY + 33, com.astra.MenuTheme.subtext(), false);
      }

      List<String> names = configNames();
      ctx.drawString(
         this.font,
         Component.literal("Configs")
            .withStyle(ChatFormatting.BOLD)
            .append(
               Component.literal("  " + (names.size() - Profiles.names().size()) + " presets · " + Profiles.names().size() + " saved")
                  .withStyle(ChatFormatting.DARK_GRAY)
            ),
         this.cfgX,
         this.cfgListY + 1,
         -1,
         true
      );
      if (names.isEmpty()) {
         ctx.drawString(this.font, "Nothing saved yet — name your setup above and hit Save.", this.cfgX + 4, this.cfgListY + 17, com.astra.MenuTheme.subtext(), false);
         ctx.drawString(this.font, "Save a few setups, then press Use to switch between them.", this.cfgX + 4, this.cfgListY + 29, com.astra.MenuTheme.subtext(), false);
      }

      for (Object[] row : this.configRows) {
         String name = (String)row[0];
         int ry = (Integer)row[1];
         boolean hover = mx >= this.cfgX && mx < this.cfgX + this.cfgW && my >= ry && my < ry + 17;
         round(ctx, this.cfgX, ry, this.cfgW, 17, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
         outline(ctx, this.cfgX, ry, this.cfgW, 17, hover ? withAlpha(com.astra.MenuTheme.accent2(), 176) : com.astra.MenuTheme.cardHover());
         boolean active = name.equals(AstraConfig.activeConfig());
         if (active) {
            outline(ctx, this.cfgX, ry, this.cfgW, 17, -14505888);
         }

         ctx.fill(this.cfgX + 1, ry + 3, this.cfgX + 3, ry + 14, active ? -14505888 : accent(time * 0.2 + name.hashCode() * 0.001));
         ctx.drawString(this.font, this.font.plainSubstrByWidth(name, this.cfgW - 250), this.cfgX + 8, ry + 5, -1, false);
         if (Profiles.isPreset(name) && !active) {
            int tx = this.cfgX + 12 + this.font.width(this.font.plainSubstrByWidth(name, this.cfgW - 250));
            round(ctx, tx, ry + 4, this.font.width("PRESET") + 6, 10, withAlpha(com.astra.MenuTheme.accent(), 80));
            ctx.drawString(this.font, "PRESET", tx + 3, ry + 5, -3557121, false);
         }

         if (active) {
            int tx = this.cfgX + 12 + this.font.width(this.font.plainSubstrByWidth(name, this.cfgW - 250));
            round(ctx, tx, ry + 4, this.font.width("ACTIVE") + 6, 10, withAlpha(-14505888, 80));
            ctx.drawString(this.font, "ACTIVE", tx + 3, ry + 5, -9444448, false);
         }
      }

      if (this.cfgRows == 0 && !names.isEmpty()) {
         String more = "taller window to list them";
         ctx.drawString(this.font, more, this.cfgX + this.cfgW - this.font.width(more), this.cfgListY + 1, com.astra.MenuTheme.subtext(), false);
      } else if (names.size() > this.cfgRows) {
         String more = this.profileScroll + 1 + "-" + Math.min(names.size(), this.profileScroll + this.cfgRows) + " of " + names.size() + "  (scroll)";
         ctx.drawString(this.font, more, this.cfgX + this.cfgW - this.font.width(more), this.cfgListY + 1, com.astra.MenuTheme.subtext(), false);
      }
   }

   private void rescan() {
      this.variants = VariantRegistry.reloadNow();
      this.uploadedPacks = null;
      this.pending.entrySet().removeIf(e -> VariantRegistry.find(this.variants.get(e.getKey()), e.getValue()) == null);
   }

   private String summaryOf(String fileName) {
      List<String> tabs = new ArrayList<>();

      for (Category c : Category.values()) {
         for (Variant v : this.variants.getOrDefault(c, List.of())) {
            if (v instanceof Variant.PackVariant pv && pv.pack.userAdded && pv.pack.fileName.equals(fileName) && !tabs.contains(c.group.displayName)) {
               tabs.add(c.group.displayName);
            }
         }
      }

      return tabs.isEmpty() ? "nothing this mod uses" : String.join(", ", tabs);
   }

   private void addPacks(List<Path> paths) {
      List<String> added = new ArrayList<>();
      String error = null;

      for (Path p : paths) {
         try {
            added.add(UserPacks.add(p));
         } catch (IOException e) {
            error = e.getMessage();
         }
      }

      if (!added.isEmpty()) {
         this.rescan();
         String first = added.get(0);
         String summary = this.summaryOf(first);
         int tabs = summary.startsWith("nothing") ? 0 : summary.split(", ").length;
         this.status = Component.literal(
               "✔ Added "
                  + (added.size() == 1 ? "'" + first.replaceAll("(?i)\\.zip$", "") + "'" : added.size() + " packs")
                  + (added.size() == 1 ? " to " + tabs + " tab" + (tabs == 1 ? "" : "s") : "")
            )
            .setStyle(Style.EMPTY.withColor(tabs <= 0 && added.size() <= 1 ? 16762967 : 7332768));
      } else if (error != null) {
         this.status = Component.literal(error).withStyle(ChatFormatting.RED);
      }

      this.rebuildWidgets();
   }

   @Override
   protected void onFiles(List<Path> paths) {
      if (this.panel() != null && this.panel().files(paths)) {
         return;
      }

      List<Path> images = paths.stream().filter(ImageColours::isImage).toList();
      if (!images.isEmpty()) {
         this.copyColours(images.get(0));
         List<Path> rest = paths.stream().filter(p -> !images.contains(p)).toList();
         if (rest.isEmpty()) {
            return;
         }

         paths = rest;
      }

      this.addPacks(paths);
   }

   private boolean takesPictures() {
      return this.section != null && !this.group.isPanel() && (this.current.drawable() && this.current != Category.CROSSHAIR || this.current == Category.SKY);
   }

   private String tabThing() {
      return this.current.material() == null ? this.current.displayName : (this.diamond ? "Diamond " : "Netherite ") + this.current.displayName;
   }

   private void renderDropBox(GuiGraphics ctx, double time) {
      if (this.dropY >= 0) {
         int bx = this.gridX;
         int bw = this.x1 - 10 - this.gridX;
         int bh = 16;
         round(ctx, bx, this.dropY, bw, bh, 806489882);

         for (int x = bx; x < bx + bw; x += 6) {
            ctx.fill(x, this.dropY, Math.min(x + 3, bx + bw), this.dropY + 1, withAlpha(accent(time), 160));
            ctx.fill(x, this.dropY + bh - 1, Math.min(x + 3, bx + bw), this.dropY + bh, withAlpha(accent(time), 160));
         }

         for (int y = this.dropY; y < this.dropY + bh; y += 6) {
            ctx.fill(bx, y, bx + 1, Math.min(y + 3, this.dropY + bh), withAlpha(accent(time), 160));
            ctx.fill(bx + bw - 1, y, bx + bw, Math.min(y + 3, this.dropY + bh), withAlpha(accent(time), 160));
         }

         int buttonX = this.buttons.stream().filter(b -> b.label.equals("Choose…")).mapToInt(AstraScreen.Btn::x).findFirst().orElse(bx + bw);
         int room = buttonX - bx - 10;
         String text = null;
         String[] wordings = this.current == Category.SKY
            ? new String[]{
               "⬇ Drop any Minecraft picture (e.g. an item png) to make a sky in its colour",
               "⬇ Drop any Minecraft picture to make a sky in its colour",
               "⬇ Drop a picture → sky colour",
               "⬇ Drop a picture here"
            }
            : new String[]{
               "⬇ Drop a screenshot here to copy its colours onto " + this.tabThing(),
               "⬇ Drop a screenshot to recolour " + this.tabThing(),
               "⬇ Drop screenshot → " + this.tabThing(),
               "⬇ Drop a screenshot here"
            };

         for (String s : wordings) {
            if (this.font.width(s) <= room) {
               text = s;
               break;
            }
         }

         if (text == null) {
            text = this.font.plainSubstrByWidth("⬇ Drop a screenshot here", room);
         }

         ctx.drawString(this.font, text, bx + 5, this.dropY + 4, com.astra.MenuTheme.text(), false);
         this.dropHover = this.mouseInDrop(bx, bw, buttonX);
      }
   }

   private boolean mouseInDrop(int bx, int bw, int buttonX) {
      double[] m = Gui.mouse();
      double mx = m[0];
      double my = m[1];
      return mx >= bx && mx < buttonX && my >= this.dropY && my < this.dropY + 16;
   }

   private List<Component> dropTooltip() {
      return this.current == Category.SKY
         ? List.of(
            Component.literal("Sky colour from a picture").withStyle(ChatFormatting.BOLD),
            Component.literal("Drag any Minecraft png (an item like an end").withStyle(ChatFormatting.GRAY),
            Component.literal("crystal, a block, a screenshot...) onto this").withStyle(ChatFormatting.GRAY),
            Component.literal("window, or press Choose…. Its main colour").withStyle(ChatFormatting.GRAY),
            Component.literal("becomes your sky's Custom colour.").withStyle(ChatFormatting.GRAY)
         )
         : List.of(
            Component.literal("Copy colours from a screenshot").withStyle(ChatFormatting.BOLD),
            Component.literal("Drag a screenshot (png or jpg) of any pack's").withStyle(ChatFormatting.GRAY),
            Component.literal(this.tabThing() + " from your files onto this window,").withStyle(ChatFormatting.GRAY),
            Component.literal("or press Choose…. Only " + this.tabThing() + " changes:").withStyle(ChatFormatting.GRAY),
            Component.literal("the look you picked gets its colours.").withStyle(ChatFormatting.GRAY)
         );
   }

   private void choosePicture() {
      Category forTab = this.current;
      this.status = Component.literal("Choose a picture in the window that opened...").withStyle(ChatFormatting.GRAY);
      Thread t = new Thread(() -> {
         String chosen;
         try {
            MemoryStack stack = MemoryStack.stackPush();

            try {
               PointerBuffer filters = stack.mallocPointer(5);

               for (String ext : new String[]{"*.png", "*.jpg", "*.jpeg", "*.bmp", "*.gif"}) {
                  filters.put(stack.UTF8(ext));
               }

               filters.flip();
               chosen = TinyFileDialogs.tinyfd_openFileDialog("Choose a screenshot to copy colours from", pickerStart(), filters, "Pictures", false);
            } catch (Throwable var10) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (stack != null) {
               stack.close();
            }
         } catch (Throwable e) {
            chosen = null;
            AstraClient.LOGGER.warn("Picture picker failed", e);
         }

         String path = chosen;
         this.minecraft.execute(() -> {
            if (path == null) {
               this.status = Component.literal("No picture chosen").withStyle(ChatFormatting.GRAY);
            } else if (this.current != forTab) {
               this.status = Component.literal("You switched tabs — open " + forTab.displayName + " and try again").withStyle(ChatFormatting.GOLD);
            } else {
               this.copyColours(Path.of(path));
            }

            this.rebuildWidgets();
         });
      }, "Astra picture picker");
      t.setDaemon(true);
      t.start();
   }

   private void copyColours(Path image) {
      if (this.section != null && this.current == Category.SKY) {
         String file = image.getFileName().toString().replaceAll("\\.[^.]+$", "");

         try {
            int colour = ImageColours.mainColour(image);
            this.customPreviews.put(Category.SKY, colour);
            this.pending.put(Category.SKY, (new Variant.RecolourVariant(colour)).id);
            this.status = Component.literal("✔ Sky now uses the colour of '" + file + "' — press Apply")
               .setStyle(Style.EMPTY.withColor(7332768));
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't take a sky colour from {}", image, e);
            this.status = Component.literal("Couldn't use that picture: " + e.getMessage()).withStyle(ChatFormatting.RED);
         }
      } else if (this.section != null && !this.group.isPanel() && this.current.drawable() && this.current != Category.CROSSHAIR) {
         String file = image.getFileName().toString().replaceAll("\\.[^.]+$", "");

         try {
            int[] palette = ImageColours.palette(image);
            Variant base = VariantRegistry.find(this.currentList(), this.pending.getOrDefault(this.current, "vanilla"));
            if (base == null || base instanceof Variant.SizeVariant) {
               base = new Variant.Vanilla();
            }

            String name = this.uniqueDrawingName(Drawings.cleanName("Colours " + file));
            if (this.current == Category.RESPAWN_ANCHOR) {
               for (String[] part : AnchorParts.PARTS) {
                  Category.Target t = this.current.targets.stream().filter(x -> x.path().equals(part[0])).findFirst().orElse(null);
                  if (t != null) {
                     try (NativeImage img = recoloured(base, t, palette)) {
                        if (img != null) {
                           if (part[1] == null) {
                              Drawings.save(this.current, name, img);
                           } else {
                              Drawings.savePart(this.current, name, part[1], img);
                           }
                        }
                     }
                  }
               }
            } else {
               Category.Target main = this.current.targets.get(0);

               try (NativeImage img = recoloured(base, main, palette)) {
                  if (img == null) {
                     throw new IOException("This look has no picture to recolour");
                  }

                  Drawings.save(this.current, name, img);
                  int ticks = frameTime(base.loadMeta(main));
                  if (img.getHeight() > img.getWidth() && img.getHeight() % img.getWidth() == 0) {
                     Drawings.saveFrameTime(this.current, name, Math.max(1, ticks));
                  }
               }
            }

            this.rescan();
            this.pending.put(this.current, "drawn:" + name);
            this.status = Component.literal("✔ " + this.tabThing() + " now uses the colours from '" + file + "' — press Apply")
               .setStyle(Style.EMPTY.withColor(7332768));
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't copy colours from {}", image, e);
            this.status = Component.literal("Couldn't use that picture: " + e.getMessage()).withStyle(ChatFormatting.RED);
         }
      } else {
         this.status = Component.literal("Open a texture tab (e.g. Blocks › Fire), then drop the picture on this window")
            .withStyle(ChatFormatting.GOLD);
      }
   }

   private static NativeImage recoloured(Variant base, Category.Target t, int[] palette) throws IOException {
      NativeImage src = base.loadImage(t);
      if (src == null) {
         src = new Variant.Vanilla().loadImage(t);
      }

      if (src == null) {
         return null;
      }

      int[] px = WornArmour.matchColours(WornArmour.pixels(src), palette);
      NativeImage out = WornArmour.toImage(px, src.getWidth(), src.getHeight());
      src.close();
      return out;
   }

   private static int frameTime(byte[] meta) {
      if (meta == null) {
         return 0;
      }

      Matcher m = Pattern.compile("\"frametime\"\\s*:\\s*(\\d+)").matcher(new String(meta, StandardCharsets.UTF_8));
      return m.find() ? Integer.parseInt(m.group(1)) : 1;
   }

   private String uniqueDrawingName(String wanted) {
      String base = wanted.isEmpty() ? "Colours" : wanted;
      List<String> taken = Drawings.list(this.current);
      if (!taken.contains(base)) {
         return base;
      }

      int i = 2;

      while (true) {
         String n = Drawings.cleanName(base.substring(0, Math.min(base.length(), 21)) + " " + i);
         if (!taken.contains(n)) {
            return n;
         }

         i++;
      }
   }

   private static String pickerStart() {
      Path home = Path.of(System.getProperty("user.home"));
      Path downloads = home.resolve("Downloads");
      Path start = Files.isDirectory(downloads) ? downloads : home;
      return start.toAbsolutePath() + File.separator;
   }

   private void uploadFolder() {
      this.status = Component.literal("Choose the pack's folder in the window that opened...").withStyle(ChatFormatting.GRAY);
      Thread t = new Thread(() -> {
         String chosen;
         try {
            chosen = TinyFileDialogs.tinyfd_selectFolderDialog("Choose your extracted resource pack folder", pickerStart());
         } catch (Throwable e) {
            chosen = null;
            AstraClient.LOGGER.warn("Folder picker failed", e);
         }

         String path = chosen;
         this.minecraft.execute(() -> {
            if (path == null) {
               this.status = Component.literal("No folder chosen").withStyle(ChatFormatting.GRAY);
            } else {
               this.addPacks(List.of(Path.of(path)));
            }
         });
      }, "Astra folder picker");
      t.setDaemon(true);
      t.start();
   }

   private void uploadPack() {
      this.status = Component.literal("Choose a pack in the window that opened...").withStyle(ChatFormatting.GRAY);
      Thread t = new Thread(() -> {
         String chosen;
         try {
            MemoryStack stack = MemoryStack.stackPush();

            try {
               PointerBuffer filters = stack.mallocPointer(1);
               filters.put(stack.UTF8("*.zip"));
               filters.flip();
               chosen = TinyFileDialogs.tinyfd_openFileDialog("Upload a resource pack", pickerStart(), filters, "Resource packs (*.zip)", false);
            } catch (Throwable var6) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (stack != null) {
               stack.close();
            }
         } catch (Throwable e) {
            chosen = null;
            AstraClient.LOGGER.warn("File picker failed", e);
         }

         String path = chosen;
         this.minecraft.execute(() -> {
            if (path == null) {
               this.status = Component.literal("No pack chosen — you can also drag a .zip onto this window").withStyle(ChatFormatting.GRAY);
            } else {
               this.addPacks(List.of(Path.of(path)));
            }
         });
      }, "Astra file picker");
      t.setDaemon(true);
      t.start();
   }

   private void removePack(String fileName) {
      if (!fileName.equals(this.confirmRemove)) {
         this.confirmRemove = fileName;
         this.status = Component.literal("Click Sure? to remove it").withStyle(ChatFormatting.GOLD);
      } else {
         this.confirmRemove = null;

         try {
            UserPacks.remove(fileName);
            this.rescan();
            this.status = Component.literal("Removed '" + fileName.replaceAll("(?i)\\.zip$", "") + "'").withStyle(ChatFormatting.GRAY);
         } catch (IOException e) {
            this.status = Component.literal("Couldn't remove it: " + e.getMessage()).withStyle(ChatFormatting.RED);
         }
      }
   }

   private void initMyPacks(int cx) {
      this.mpX = cx;
      this.mpW = this.x1 - 10 - cx;
      int y = this.y0 + 38;
      int ubw = Math.min(140, (this.mpW - 96 - 92) / 2);
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.PRIMARY, cx, y + 12, ubw, 18, "+ Upload .zip", null, null, this::uploadPack));
      this.buttons
         .add(new AstraScreen.Btn(AstraScreen.Kind.PRIMARY, cx + ubw + 4, y + 12, ubw, 18, "+ Upload Folder", null, null, this::uploadFolder));
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.PRIMARY, cx + 2 * (ubw + 4) + 88, y + 12, 88, 18, "Public Packs", null, null, () -> this.minecraft.setScreen(new PublicPacksScreen(this))));
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, cx + 2 * (ubw + 4), y + 12, 84, 18, "Open Folder", null, null, () -> {
         try {
            Files.createDirectories(UserPacks.dir());
         } catch (IOException var1) {
         }

         Util.getPlatform().openPath(UserPacks.dir());
      }));
      this.mpDropY = y + 36;
      this.mpListY = this.mpDropY + 40;
      int deleted = AstraConfig.deletedCount();
      this.restoreW = 0;
      if (deleted > 0) {
         String label = "Restore deleted (" + deleted + ")";
         this.restoreW = this.font.width(label) + 12;
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.BUTTON,
                  cx + this.mpW - this.restoreW,
                  this.mpListY - 3,
                  this.restoreW,
                  14,
                  label,
                  null,
                  null,
                  () -> {
                     AstraConfig.restoreDeleted();
                     this.rescan();
                     this.status = Component.literal("✔ Brought back " + deleted + " deleted texture" + (deleted == 1 ? "" : "s"))
                        .setStyle(Style.EMPTY.withColor(7332768));
                  }
               )
            );
      }

      int rowsTop = this.mpListY + 12;
      this.mpRows = Math.max(1, (this.y1 - 32 - rowsTop) / 19);
      if (this.uploadedPacks == null) {
         this.uploadedPacks = UserPacks.scan();
      }

      List<ExternalPack> uploaded = this.uploadedPacks;
      this.packScroll = Math.max(0, Math.min(this.packScroll, Math.max(0, uploaded.size() - this.mpRows)));
      this.packRows.clear();

      for (int i = 0; i < this.mpRows && this.packScroll + i < uploaded.size(); i++) {
         ExternalPack p = uploaded.get(this.packScroll + i);
         int ry = rowsTop + i * 19;
         this.packRows.add(new Object[]{p.fileName, p.displayName, this.summaryOf(p.fileName), ry});
         String file = p.fileName;
         this.buttons
            .add(
               new AstraScreen.Btn(
                  AstraScreen.Kind.BUTTON,
                  cx + this.mpW - 50,
                  ry + 1,
                  46,
                  15,
                  file.equals(this.confirmRemove) ? "Sure?" : "Remove",
                  null,
                  null,
                  () -> this.removePack(file)
               )
            );
      }
   }

   private void renderMyPacks(GuiGraphics ctx, int mx, int my, double time) {
      int y = this.y0 + 38;
      Component title = Component.literal("Your own packs").withStyle(ChatFormatting.BOLD);
      ctx.drawString(this.font, title, this.mpX, y + 1, -1, true);
      int subX = this.mpX + this.font.width(title) + 6;
      ctx.drawString(
         this.font,
         this.font.plainSubstrByWidth("any pack works — its textures go into every tab", this.mpX + this.mpW - subX),
         subX,
         y + 1,
         com.astra.MenuTheme.subtext(),
         false
      );
      int dz = this.mpDropY;
      int dh = 32;
      round(ctx, this.mpX, dz, this.mpW, dh, 1074925338);
      int phase = 0;

      for (int x = this.mpX + phase; x < this.mpX + this.mpW; x += 6) {
         int c = accent(time * 0.2 + (double)(x - this.mpX) / this.mpW);
         ctx.fill(x, dz, Math.min(x + 3, this.mpX + this.mpW), dz + 1, c);
         ctx.fill(x, dz + dh - 1, Math.min(x + 3, this.mpX + this.mpW), dz + dh, c);
      }

      for (int yy = dz + phase; yy < dz + dh; yy += 6) {
         ctx.fill(this.mpX, yy, this.mpX + 1, Math.min(yy + 3, dz + dh), accent(time * 0.2));
         ctx.fill(this.mpX + this.mpW - 1, yy, this.mpX + this.mpW, Math.min(yy + 3, dz + dh), accent(time * 0.2 + 0.5));
      }

      String drop = "⬇  Drag & drop pack .zip files (or folders) onto this window";
      ctx.drawCenteredString(this.font, drop, this.mpX + this.mpW / 2, dz + 7, -1);
      ctx.drawCenteredString(this.font, "previews, hotbar icons & armour are made automatically", this.mpX + this.mpW / 2, dz + 19, com.astra.MenuTheme.subtext());
      List<ExternalPack> uploaded = this.uploadedPacks != null ? this.uploadedPacks : List.of();
      ctx.drawString(
         this.font,
         Component.literal("Uploaded")
            .withStyle(ChatFormatting.BOLD)
            .append(Component.literal("  (" + uploaded.size() + ")").withStyle(ChatFormatting.DARK_GRAY)),
         this.mpX,
         this.mpListY + 1,
         -1,
         true
      );
      if (uploaded.isEmpty()) {
         int ty = this.mpListY + 17;

         for (FormattedCharSequence line : this.font
            .split(Component.literal("No packs yet. Uploaded packs show up with a YOURS tag in each tab they change."), Math.max(60, this.mpW - 8))) {
            ctx.drawString(this.font, line, this.mpX + 4, ty, com.astra.MenuTheme.subtext(), false);
            ty += 10;
         }
      }

      for (Object[] row : this.packRows) {
         int ry = (Integer)row[3];
         boolean hover = mx >= this.mpX && mx < this.mpX + this.mpW && my >= ry && my < ry + 17;
         round(ctx, this.mpX, ry, this.mpW, 17, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
         outline(ctx, this.mpX, ry, this.mpW, 17, hover ? withAlpha(-37931, 176) : com.astra.MenuTheme.cardHover());
         ctx.fill(this.mpX + 1, ry + 3, this.mpX + 3, ry + 14, -37931);
         String name = this.font.plainSubstrByWidth((String)row[1], Math.max(40, this.mpW / 3));
         ctx.drawString(this.font, name, this.mpX + 8, ry + 5, -1, false);
         int sx = this.mpX + 14 + this.font.width(name);
         ctx.drawString(this.font, this.font.plainSubstrByWidth("→ " + row[2], this.mpX + this.mpW - 56 - sx), sx, ry + 5, com.astra.MenuTheme.subtext(), false);
      }

      if (uploaded.size() > this.mpRows) {
         String more = this.packScroll + 1 + "-" + Math.min(uploaded.size(), this.packScroll + this.mpRows) + " of " + uploaded.size() + "  (scroll)";
         ctx.drawString(
            this.font,
            more,
            this.mpX + this.mpW - this.restoreW - (this.restoreW > 0 ? 6 : 0) - this.font.width(more),
            this.mpListY + 1,
            com.astra.MenuTheme.subtext(),
            false
         );
      }
   }

   private void filterItems() {
      String q = this.searchText.trim().toLowerCase(Locale.ROOT);
      this.itemList = (this.group == Group.ANIMATIONS ? ItemTextures.everything() : (this.group == Group.BLOCKS ? ItemTextures.blocks() : ItemTextures.all()))
         .stream()
         .filter(e -> {
            if (this.onlyDrawn && !this.marked(e)) {
               return false;
            } else {
               return q.isEmpty() ? true : ItemTextures.searchName(e).contains(q) || e.id().replace('_', ' ').contains(q) || e.id().contains(q);
            }
         })
         .toList();
      this.clampItemScroll();
   }

   private boolean marked(ItemTextures.Entry e) {
      if (this.group == Group.BLOCKS) {
         return BlockDrawings.picked(e.id()) != null;
      } else {
         return this.group == Group.ANIMATIONS ? Animations.get(e.id()) != null : ItemTextures.isDrawn(e.id());
      }
   }

   private void clampItemScroll() {
      int total = (this.itemList.size() + Math.max(1, this.itCols) - 1) / Math.max(1, this.itCols);
      this.itScroll = Math.max(0, Math.min(this.itScroll, total - this.itRows));
   }

   private void initItems(int cx) {
      this.itX = cx;
      this.itW = this.x1 - 10 - cx;
      int y = this.y0 + 38;
      boolean anim = this.group == Group.ANIMATIONS;
      int fw = this.font.width(anim ? "Show: Animated" : "Show: Drawn") + 14;
      this.searchField = new EditBox(this.font, cx + 1, y + 1, this.itW - fw - 6, 14, Component.literal("Search items"));
      this.searchField.setMaxLength(40);
      this.searchField.setValue(this.searchText);
      this.searchField.setResponder(s -> {
         this.searchText = s;
         this.itScroll = 0;
         this.itGlide.jump(0);

         this.filterItems();
      });
      this.searchField.setHint(Component.literal("Search items... (e.g. sword, apple)").withStyle(ChatFormatting.DARK_GRAY));
      this.addWidget(this.searchField);
      this.setFocused(this.searchField);
      this.buttons
         .add(
            new AstraScreen.Btn(
               AstraScreen.Kind.BUTTON,
               cx + this.itW - fw,
               y,
               fw,
               16,
               this.onlyDrawn ? (anim ? "Show: Animated" : "Show: Drawn") : "Show: All",
               null,
               null,
               () -> {
                  this.onlyDrawn = !this.onlyDrawn;
                  this.itScroll = 0;
               }
            )
         );
      this.itGridY = y + 32;
      this.itCols = Math.max(1, (this.itW - 6) / 22);
      this.itRows = Math.max(1, (this.y1 - 32 - this.itGridY) / 22);
      this.filterItems();
   }

   private ItemTextures.Entry itemAt(double mx, double my) {
      if (!(mx < this.itX) && !(my < this.itGridY)) {
         // The same place the items were drawn last frame (they glide when scrolled).
         int col = (int)((mx - this.itX) / 22.0);
         int row = (int)((my - this.itGridY + this.itDrawn) / 22.0);
         if (col < this.itCols && my < this.itGridY + this.itRows * 22) {
            int i = row * this.itCols + col;
            return i < this.itemList.size() ? this.itemList.get(i) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private ItemTextures.Entry renderItems(GuiGraphics ctx, int mx, int my, float delta, double time) {
      round(ctx, this.itX - 1, this.y0 + 38, this.searchField.getWidth() + 2, 16, 1342177280);
      outline(ctx, this.itX - 1, this.y0 + 38, this.searchField.getWidth() + 2, 16, this.searchField.isFocused() ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
      this.searchField.render(ctx, mx, my, delta);
      boolean anim = this.group == Group.ANIMATIONS;
      boolean blk = this.group == Group.BLOCKS;
      int drawnCount = anim ? Animations.all().size() : (blk ? BlockDrawings.allPicked().size() : ItemTextures.drawn().size());
      String info = this.itemList.size()
         + (blk ? " blocks" : " items")
         + (drawnCount > 0 ? " · " + drawnCount + (anim ? " animated" : (blk ? " with your look" : " drawn by you")) : "")
         + (anim ? " — click one to animate it" : (blk ? " — click one for its looks" : " — click one to draw it"));
      ctx.drawString(this.font, this.font.plainSubstrByWidth(info, this.itW), this.itX, this.itGridY - 12, com.astra.MenuTheme.subtext(), false);
      // Smooth scrolling: the item rows glide, cut off at the grid's edges.
      this.itDrawn = this.itGlide.follow(this.itScroll * 22);
      ItemTextures.Entry hovered = this.itemAt(mx, my);
      int itFirst = this.itDrawn / 22;
      ctx.enableScissor(this.itX - 2, this.itGridY, this.itX + this.itCols * 22 + 2, this.itGridY + this.itRows * 22);

      for (int r = 0; r <= this.itRows; r++) {
         for (int c = 0; c < this.itCols; c++) {
            int i = (itFirst + r) * this.itCols + c;
            if (i >= this.itemList.size()) {
               break;
            }

            ItemTextures.Entry e = this.itemList.get(i);
            int sx = this.itX + c * 22;
            int sy = this.itGridY + (itFirst + r) * 22 - this.itDrawn;
            boolean hover = e == hovered;
            boolean drawn = this.marked(e);
            round(ctx, sx, sy, 20, 20, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
            outline(ctx, sx, sy, 20, 20, hover ? accent(time * 0.2) : (drawn ? withAlpha(-24765, 192) : com.astra.MenuTheme.cardHover()));
            ctx.renderItem(STACKS.computeIfAbsent(e.item(), ItemStack::new), sx + 2, sy + 2);
            if (drawn) {
               ctx.fill(sx + 22 - 7, sy + 2, sx + 22 - 4, sy + 5, -24765);
            }
         }
      }

      ctx.disableScissor();
      if (this.itemList.isEmpty()) {
         ctx.drawString(
            this.font,
            this.onlyDrawn && this.searchText.isBlank()
               ? (anim ? "You haven't animated any items yet." : "You haven't drawn any items yet.")
               : "No items match '" + this.searchText + "'",
            this.itX + 4,
            this.itGridY + 6,
            com.astra.MenuTheme.subtext(),
            false
         );
      }

      int total = (this.itemList.size() + this.itCols - 1) / this.itCols;
      if (total > this.itRows) {
         int gh = this.itRows * 22 - 2;
         int barH = Math.max(14, gh * this.itRows / total);
         int barY = this.itGridY + (gh - barH) * this.itDrawn / Math.max(1, (total - this.itRows) * 22);
         round(ctx, this.itX + this.itCols * 22 + 2, this.itGridY, 3, gh, com.astra.MenuTheme.card());
         round(ctx, this.itX + this.itCols * 22 + 2, barY, 3, barH, accent(time * 0.2));
      }

      return hovered;
   }

   private void initAnimations(int cx) {
      this.animX = cx;
      this.animY = this.y0 + 54;
      int w = this.x1 - 10 - cx;
      this.animCols = Math.max(1, (w + 5) / 75);
      this.animRows = Math.max(1, (this.y1 - 32 - this.animY + 5) / 79);
      List<ItemTextures.Entry> l = new ArrayList<>();

      for (String id : Animations.all().keySet()) {
         ItemTextures.Entry e = ItemTextures.anyItem(id);
         if (e != null) {
            l.add(e);
         }
      }

      this.animList = l;
      int total = (this.animList.size() + 1 + this.animCols - 1) / this.animCols;
      this.animScroll = Math.max(0, Math.min(this.animScroll, total - this.animRows));
   }

   private int animAt(double mx, double my) {
      if (!(mx < this.animX) && !(my < this.animY)) {
         // The same place the cards were drawn last frame (they glide when scrolled).
         int c = (int)((mx - this.animX) / 75.0);
         int r = (int)((my - this.animY + this.animDrawn) / 79.0);
         if (c < this.animCols && my < this.animY + this.animRows * 79 - 5) {
            if (!((mx - this.animX) % 75.0 >= 70.0) && !((my - this.animY + this.animDrawn) % 79.0 >= 74.0)) {
               int i = r * this.animCols + c;
               return i <= this.animList.size() ? i : -1;
            } else {
               return -1;
            }
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private void renderAnimations(GuiGraphics ctx, int mx, int my, double time) {
      int n = this.animList.size();
      String head = n == 0
         ? "Add a moving shine, glow, rainbow... to any item, in your colours"
         : (this.isOn(Toggle.NO_ANIMATIONS) ? "Off: kept, but not playing" : n + (n == 1 ? " animation" : " animations") + " — click one to change or reset it");
      int room = this.x1 - 10 - this.animX - this.font.width(Toggle.NO_ANIMATIONS.label) - 52;
      ctx.drawString(this.font, this.font.plainSubstrByWidth(head, room), this.animX, this.y0 + 40, com.astra.MenuTheme.subtext(), false);
      // Smooth scrolling: the card rows glide, cut off at the grid's edges.
      this.animDrawn = this.animGlide.follow(this.animScroll * 79);
      int hovered = this.animAt(mx, my);
      int animFirst = this.animDrawn / 79;
      ctx.enableScissor(this.animX - 2, this.animY - 1, this.animX + this.animCols * 75 + 2, this.animY + this.animRows * 79 - 4);

      for (int r = 0; r <= this.animRows; r++) {
         for (int c = 0; c < this.animCols; c++) {
            int i = (animFirst + r) * this.animCols + c;
            if (i > n) {
               break;
            }

            int x = this.animX + c * 75;
            int y = this.animY + (animFirst + r) * 79 - this.animDrawn;
            boolean hov = i == hovered;
            round(ctx, x, y, 70, 74, hov ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
            if (i == 0) {
               outline(ctx, x, y, 70, 74, hov ? accent(time * 0.2) : withAlpha(com.astra.MenuTheme.accent(), 144));
               Gui.push(ctx);
               Gui.translate(ctx, x + 35.0F, y + 26);
               Gui.scale(ctx, 3.0F, 3.0F);
               ctx.drawCenteredString(this.font, "+", 0, -4, accent(time * 0.2));
               Gui.pop(ctx);
               ctx.drawCenteredString(this.font, "New", x + 35, y + 48, -1);
               ctx.drawCenteredString(this.font, "animation", x + 35, y + 60, com.astra.MenuTheme.subtext());
            } else {
               ItemTextures.Entry e = this.animList.get(i - 1);
               Animations.Anim a = Animations.get(e.id());
               outline(ctx, x, y, 70, 74, hov ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
               if (a != null) {
                  Object[] fr = this.animFrames.get(e.id());
                  if (fr == null || !a.equals(fr[0])) {
                     int[] size = new int[2];
                     int[] base = Animations.previewBase(e, size);
                     fr = base == null ? new Object[]{a, null, 0, 0} : new Object[]{a, Animations.frames(base, size[0], size[1], a), size[0], size[1]};
                     this.animFrames.put(e.id(), fr);
                  }

                  if (fr[1] != null) {
                     int[][] frames = (int[][])fr[1];
                     int w = (Integer)fr[2];
                     int h = (Integer)fr[3];
                     int[] px = this.isOn(Toggle.NO_ANIMATIONS) ? frames[0] : frames[(int)(time * 20.0 / Animations.frameTime(a.speed())) % frames.length];
                     int px0 = x + 15;
                     int py0 = y + 5;

                     for (int sy = 0; sy < h; sy++) {
                        for (int sx = 0; sx < w; sx++) {
                           int col = px[sy * w + sx];
                           if (col >>> 24 != 0) {
                              ctx.fill(px0 + sx * 40 / w, py0 + sy * 40 / h, px0 + (sx + 1) * 40 / w, py0 + (sy + 1) * 40 / h, col);
                           }
                        }
                     }
                  }

                  String name = new ItemStack(e.item()).getHoverName().getString();
                  ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(name, 64), x + 35, y + 49, -1);
                  ctx.drawCenteredString(this.font, a.effect().label, x + 35, y + 61, -24765);
               }
            }
         }
      }

      ctx.disableScissor();
      int total = (n + 1 + this.animCols - 1) / this.animCols;
      if (total > this.animRows) {
         int gh = this.animRows * 79 - 5;
         int barH = Math.max(14, gh * this.animRows / total);
         int barY = this.animY + (gh - barH) * this.animDrawn / Math.max(1, (total - this.animRows) * 79);

         int bx = this.animX + this.animCols * 75;
         round(ctx, bx, this.animY, 3, gh, com.astra.MenuTheme.card());
         round(ctx, bx, barY, 3, barH, accent(time * 0.2));
      }
   }

   /** Kinds whose worn card opens settings on a second click (colour, speed...). */
   private static final java.util.Set<String> SETTING_KINDS = java.util.Set.of("overlay", "nametag", "pet", "cape", "wings", "hat", "aura", "trail", "back", "face", "waist", "costume");
   /** A see-through skin: the cosmetic cards show the cosmetic alone. */
   private static final net.minecraft.core.ClientAsset.Texture CLEAR_SKIN = new net.minecraft.core.ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("astra", "ui/clear_skin"));
   private static final java.util.Set<String> PREVIEW_KINDS = java.util.Set.of("cape", "wings", "hat", "overlay", "mini", "pet", "back", "face", "waist", "costume");
   private Cosmetics.Cosmetic pendingBuy;
   private long pendingBuyAt;

   /**
    * Your own player in the card, wearing only this cosmetic — exactly how it looks in game. Capes
    * and wings turn their back to you; pets get a wider view because they fly around you.
    */
   private void playerPreview(GuiGraphics ctx, Cosmetics.Cosmetic cos, String kind, int x0, int y0, int x1, int y1, double time) {
      // A stand-in that keeps wearing this card's cosmetic (see Cosmetics.standIn), not you.
      net.minecraft.world.entity.player.Player player = Cosmetics.standIn(cos);
      net.minecraft.client.renderer.entity.state.EntityRenderState st;
      Cosmetics.preview = cos;
      try {
         @SuppressWarnings({"unchecked", "rawtypes"})
         net.minecraft.client.renderer.entity.EntityRenderer<net.minecraft.world.entity.Entity, ?> r = (net.minecraft.client.renderer.entity.EntityRenderer)this.minecraft.getEntityRenderDispatcher().getRenderer(player);
         st = r.createRenderState(player, 1.0F);
         st.shadowPieces.clear();
         // The stand-in stands at 0 0 0 of the world, maybe thousands of blocks from you: with the FPS settings'
         // "far cosmetics" limit its wings, auras, back items ... were culled and the cards showed nothing.
         st.distanceToCameraSq = 0.0;
         // Full light like the inventory figure: the stand-in stands nowhere real, and cape mods
         // (WaveyCapes) light the cape from the world there, which made every card's cape near black.
         st.lightCoords = 0xF000F0;
      } finally {
         Cosmetics.preview = null;
      }

      boolean back = kind.equals("cape") || kind.equals("wings") || kind.equals("back") && (com.astra.geo.GeoCosmetics.has(cos) || com.astra.PrestigeCosmetics.has(cos))
         || kind.equals("mini") && cos.data().has("spot") && cos.data().get("spot").getAsString().equals("back");
      boolean aura = kind.equals("aura");
      // Turned a little to the side (you see it in 3D), swaying slowly: the same turn and sway as every
      // other cosmetic card (CardPreview, docs/previews.md).
      if (st instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState ls) {
         ls.bodyRot = com.astra.studio.preview.CardPreview.bodyRot(back, time, com.astra.studio.preview.CardPreview.seed(x0, y0));
         ls.yRot = 0.0F;
         ls.xRot = 0.0F;
      }

      st.nameTag = null;
      // Only the cosmetic on its card, not the player wearing it (the big preview on the left shows you with it).
      // An aura is only something around a body, so that one keeps the figure.
      if (!aura && st instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState as && as.skin != null) {
         // the Mini Me and the player-head pet still wear your skin
         com.astra.MiniMeFeature.CARD_SKIN.put(as, as.skin);
         as.headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
         as.chestEquipment = net.minecraft.world.item.ItemStack.EMPTY;
         as.legsEquipment = net.minecraft.world.item.ItemStack.EMPTY;
         as.feetEquipment = net.minecraft.world.item.ItemStack.EMPTY;
         as.skin = new net.minecraft.world.entity.player.PlayerSkin(CLEAR_SKIN, as.skin.cape(), as.skin.elytra(), as.skin.model(), as.skin.secure());
         as.showHat = as.showJacket = as.showLeftPants = as.showRightPants = as.showLeftSleeve = as.showRightSleeve = false;
         as.showExtraEars = false;
      }

      boolean pet = kind.equals("pet");
      // Auras: bigger than before (13), the rings and runes were hard to see on the small figure.
      // Close up on the part that wears it (like the studio cards): the cosmetic fills the card, not a tiny figure.
      // Pocket Player and the other Mini Me's: close up on the spot where the little you sits.
      String spot = kind.equals("mini") && cos.data().has("spot") ? cos.data().get("spot").getAsString() : "";
      float size = kind.equals("mini") ? switch (spot) {
         case "pocket", "necklace" -> 60.0F;
         case "shoulder", "shoulder_r", "head", "belt" -> 50.0F;
         // at the side of the body: less close, or the little you hangs off the card's edge
         case "hand", "hip" -> 38.0F;
         case "back" -> 42.0F;
         case "float", "hover" -> 36.0F;
         default -> 26.0F;
      } : switch (kind) {
         case "pet" -> 40.0F;
         case "aura" -> 19.0F;
         case "hat" -> 40.0F;
         case "face" -> 46.0F;
         case "cape" -> 37.0F;
         case "back" -> 33.0F;
         case "wings" -> 20.0F;
         case "waist" -> 36.0F;
         default -> 20.0F;
      };
      // the prestige cosmetics are bigger or smaller than the usual item of their kind: fit them to the card
      size *= com.astra.PrestigeCosmetics.cardScale(cos);
      float lift = kind.equals("mini") ? switch (spot) {
         case "pocket" -> 0.42F;
         case "necklace" -> 0.48F;
         case "shoulder", "shoulder_r" -> 0.6F;
         case "head" -> 0.95F;
         case "hand", "hip" -> 0.0F;
         case "belt" -> 0.05F;
         case "back" -> 0.4F;
         case "float", "hover" -> 0.8F;
         default -> 0.0F;
      } : switch (kind) {
         case "hat" -> 1.12F;
         case "face" -> 0.84F;
         case "pet" -> 0.6F;
         case "cape", "back" -> 0.08F;
         case "wings" -> 0.25F;
         case "waist" -> -0.15F;
         default -> 0.0F;
      };
      org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateZ((float)Math.PI);
      // The same camera as every other cosmetic card: looking down a little (CardPreview.TILT).
      org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX((float)Math.toRadians(com.astra.studio.preview.CardPreview.TILT));
      rot.mul(cam);
      ctx.submitEntityRenderState(st, size, new org.joml.Vector3f(0.0F, st.boundingBoxHeight / 2.0F + lift, 0.0F), rot, cam, x0, y0, x1, y1);
   }

   /** "You" preview: mouse wheel zooms, dragging turns you (until the menu closes); where it was drawn last. */
   static float previewZoom = 1.0F;
   static Float previewTurn;
   private boolean previewDragging;
   private int[] previewRect;

   private boolean overPreview(double mx, double my) {
      int[] r = this.previewRect;
      return r != null && mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3];
   }

   /** Game test: zoom / turn the preview as the mouse would. */
   public void previewInputForTest(double wheel, double drag) {
      previewZoom = Math.max(0.6F, Math.min(3.0F, previewZoom * (float)Math.pow(1.12, wheel)));
      if (drag != 0.0) {
         previewTurn = (previewTurn == null ? 0.0F : previewTurn) + (float)drag * 1.4F;
      }
   }

   /** Your player as it looks right now, with everything you wear; turns slowly, follows the mouse a bit. */
   private void livePreview(GuiGraphics ctx, int x0, int y0, int x1, int y1, int mx, double time) {
      net.minecraft.client.player.LocalPlayer player = this.minecraft.player;
      if (player == null || x1 - x0 < 30) {
         return;
      }

      round(ctx, x0, y0, x1 - x0, y1 - y0, withAlpha(com.astra.MenuTheme.panel(), 0x90));
      this.previewRect = new int[]{x0, y0, x1, y1};
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         // Glass / Graphite: the same two lines with the new fonts
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, "You", (x0 + x1) / 2.0F, y0 + 9.0F, d.muted);
         if (y1 - y0 > 90) {
            String hint = previewZoom != 1.0F || previewTurn != null ? "Middle click: reset" : "Wheel: zoom  -  drag: turn";
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 6.5F, hint, x1 - x0 - 4.0F), (x0 + x1) / 2.0F, y1 - 7.0F, com.astra.gui.lab.Lab.fade(d.muted, 0.8F));
         }

         com.astra.gui.lab.Lab.end();
      } else {
      ctx.drawCenteredString(this.font, "You", (x0 + x1) / 2, y0 + 4, com.astra.MenuTheme.subtext());
      if (y1 - y0 > 90) {
         String hint = previewZoom != 1.0F || previewTurn != null ? "middle click: reset" : "wheel: zoom \u00b7 drag: turn";
         ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(hint, x1 - x0 - 4), (x0 + x1) / 2, y1 - 11, 0xFF7A7590);
      }
      }
      @SuppressWarnings({"unchecked", "rawtypes"})
      net.minecraft.client.renderer.entity.EntityRenderer<net.minecraft.world.entity.Entity, ?> r = (net.minecraft.client.renderer.entity.EntityRenderer)this.minecraft.getEntityRenderDispatcher().getRenderer(player);
      net.minecraft.client.renderer.entity.state.EntityRenderState st = r.createRenderState(player, 1.0F);
      com.astra.Emotes.tagPreviewState(st);
      st.shadowPieces.clear();
      st.nameTag = null;
      st.lightCoords = 0xF000F0;
      if (st instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState ls) {
         ls.bodyRot = previewTurn != null ? 180.0F + previewTurn : (float)(180.0 + Math.sin(time * 0.4) * 160.0);
         ls.yRot = 0.0F;
         ls.xRot = 0.0F;
      }

      float size = Math.min((x1 - x0) * 0.42F, (y1 - y0) * 0.36F) * previewZoom;
      org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateZ((float)Math.PI);
      org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX((float)Math.toRadians(8));
      rot.mul(cam);
      // zoomed in: look a little higher (at the upper body and head)
      float focus = st.boundingBoxHeight / 2.0F + Math.max(0.0F, previewZoom - 1.0F) * 0.35F;
      ctx.submitEntityRenderState(st, size, new org.joml.Vector3f(0.0F, Math.min(st.boundingBoxHeight * 0.85F, focus), 0.0F), rot, cam, x0 + 2, y0 + 14, x1 - 2, y1 - 2);
   }

   /** First click on a cosmetic you don't own: ask; second click (within 5 s): buy it. */
   private boolean tryBuy(String kind, Cosmetics.Cosmetic c) {
      if (c == null || com.astra.Shop.owns(kind, c.id())) {
         Cosmetics.tryOn = null;
         return false;
      }

      long now = System.currentTimeMillis();
      // Try it on: you see it on your player in the preview straight away.
      Cosmetics.tryOn = c;
      if (this.pendingBuy != c || now - this.pendingBuyAt > 5000L) {
         this.pendingBuy = c;
         this.pendingBuyAt = now;
         int price = com.astra.Shop.price(kind, c.id());
         this.status = com.astra.Shop.tokens() >= price
            ? Component.literal("Trying on " + c.name() + " · \u26c1 " + price + " tokens — click again to buy").setStyle(Style.EMPTY.withColor(0xFFD25C))
            : Component.literal("\u26c1 " + c.name() + " costs " + price + " tokens, you have " + com.astra.Shop.tokens() + " (ask an admin for tokens)").setStyle(Style.EMPTY.withColor(0xFF6B6B));
         return true;
      }

      this.pendingBuy = null;
      this.status = Component.literal("Buying " + c.name() + "…");
      com.astra.Shop.buy(kind, c.id()).thenAccept(err -> this.minecraft.execute(() -> {
         if (err == null) {
            Cosmetics.pick(kind, c.id());
            this.status = Component.literal("✔ Bought " + c.name() + " — " + com.astra.Shop.tokens() + " tokens left").setStyle(Style.EMPTY.withColor(7332768));
         } else {
            this.status = Component.literal("✖ " + err).setStyle(Style.EMPTY.withColor(0xFF6B6B));
         }
      }));
      return true;
   }

   /** 0 = everything (owned first), 1 = only what you own, 2 = only what you don't own yet. */
   private static int cosFilter;
   private int filterX;
   private int filterW;
   private int previewX = -1;

   private void initCosmetics(int cx) {
      this.initAnimations(cx);
      // Room for the live preview of your player on the right (in a world).
      this.previewX = -1;
      if (this.minecraft.player != null && this.animCols > 2) {
         this.animCols -= this.animCols > 5 ? 2 : 1;
         this.previewX = this.animX + this.animCols * 75 + 4;
      }

      String kind = this.group.cosmeticKind();
      java.util.List<Cosmetics.Cosmetic> all = new java.util.ArrayList<>(Cosmetics.ofKind(kind));
      all.removeIf(c -> com.astra.Shop.disabled(kind, c.id()));
      all.removeIf(c -> Cosmetics.isMcCape(c) && !com.astra.Vip.owner() && !com.astra.Vip.admin());
      all.removeIf(c -> cosFilter == 1 && !com.astra.Shop.owns(kind, c.id()) || cosFilter == 2 && com.astra.Shop.owns(kind, c.id()));
      all.sort(java.util.Comparator.comparing(c -> !com.astra.Shop.owns(kind, c.id())));
      this.cosList = all;
      // pictures of the whole page decoded in the background (like the Wardrobe): no decode per card on the render thread
      Cosmetics.prefetch(all);
      int total = (this.cosList.size() + 1 + this.animCols - 1) / this.animCols;
      this.cosScroll = Math.max(0, Math.min(this.cosScroll, total - this.animRows));
   }

   private int cosAt(double mx, double my) {
      if (!(mx < this.animX) && !(my < this.animY)) {
         // The same place the cards were drawn last frame (they glide when scrolled).
         int c = (int)((mx - this.animX) / 75.0);
         int r = (int)((my - this.animY + this.cosDrawn) / 79.0);
         if (c < this.animCols && my < this.animY + this.animRows * 79 - 5) {
            if (!((mx - this.animX) % 75.0 >= 70.0) && !((my - this.animY + this.cosDrawn) % 79.0 >= 74.0)) {
               int i = r * this.animCols + c;
               return i <= this.cosList.size() ? i : -1;
            } else {
               return -1;
            }
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private static ItemStack dustIcon(int rgb) {
      ItemStack s = new ItemStack(Items.FIREWORK_STAR);
      s.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(Shape.SMALL_BALL, IntList.of(rgb & 16777215), IntList.of(), false, false));
      return s;
   }

   private static Item particleIcon(String particle) {
      return switch (particle) {
         case "flame" -> Items.BLAZE_POWDER;
         case "soul_fire_flame" -> Items.SOUL_TORCH;
         case "end_rod" -> Items.END_ROD;
         case "enchant" -> Items.ENCHANTING_TABLE;
         case "heart" -> Items.RED_DYE;
         case "cherry_leaves" -> Items.CHERRY_LEAVES;
         case "snowflake" -> Items.SNOWBALL;
         case "glow" -> Items.GLOW_INK_SAC;
         case "electric_spark" -> Items.LIGHTNING_ROD;
         case "totem_of_undying" -> Items.TOTEM_OF_UNDYING;
         case "note" -> Items.NOTE_BLOCK;
         case "crit" -> Items.IRON_SWORD;
         case "witch" -> Items.BREWING_STAND;
         case "portal" -> Items.OBSIDIAN;
         case "cloud" -> Items.WHITE_WOOL;
         case "happy_villager" -> Items.EMERALD;
         case "dripping_lava" -> Items.LAVA_BUCKET;
         default -> Items.REDSTONE;
      };
   }

   private void renderCosmetics(GuiGraphics ctx, int mx, int my, double time) {
      String kind = this.group.cosmeticKind();
      int picked = Cosmetics.mine(kind);
      int n = this.cosList.size();
      int total = (n + 1 + this.animCols - 1) / this.animCols;
      String head = n == 0
         ? "None yet: new ones show up when you start the game"
         : (total > this.animRows ? "Pick one: everyone with the mod sees it · scroll for more" : "Pick one: everyone with the mod sees it");
      com.astra.Shop.refresh(false);
      String balance = "\u26c1 " + com.astra.Shop.tokens() + " Tokens";
      int bw = this.font.width(balance);
      String filter = new String[]{"\u25bc All", "\u2714 Owned", "\ud83d\udd12 Not owned"}[cosFilter];
      this.filterW = this.font.width(filter) + 10;
      this.filterX = this.x1 - 24 - bw - this.filterW;
      boolean fh = mx >= this.filterX && mx < this.filterX + this.filterW && my >= this.y0 + 37 && my < this.y0 + 51;
      round(ctx, this.filterX, this.y0 + 37, this.filterW, 14, fh ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
      ctx.drawString(this.font, filter, this.filterX + 5, this.y0 + 40, com.astra.MenuTheme.text(), false);
      ctx.drawString(this.font, this.font.plainSubstrByWidth(head, this.filterX - 8 - this.animX), this.animX, this.y0 + 40, com.astra.MenuTheme.subtext(), false);
      ctx.drawString(this.font, balance, this.x1 - 12 - bw, this.y0 + 40, 0xFFFFD25C, true);
      if (this.previewX > 0) {
         // as tall as the page allows (not just the card rows)
         this.livePreview(ctx, this.previewX, this.animY, this.x1 - 8, Math.max(this.animY + this.animRows * 79 - 5, this.y1 - 34), mx, time);
      }
      // Smooth scrolling: the card rows glide, cut off at the grid's edges.
      this.cosDrawn = this.cosGlide.follow(this.cosScroll * 79);
      int hovered = this.cosAt(mx, my);
      int cosFirst = this.cosDrawn / 79;
      ctx.enableScissor(this.animX - 2, this.animY - 1, this.animX + this.animCols * 75 + 2, this.animY + this.animRows * 79 - 4);

      for (int r = 0; r <= this.animRows; r++) {
         for (int c = 0; c < this.animCols; c++) {
            int i = (cosFirst + r) * this.animCols + c;
            if (i > n) {
               break;
            }

            int x = this.animX + c * 75;
            int y = this.animY + (cosFirst + r) * 79 - this.cosDrawn;
            Cosmetics.Cosmetic cos = i == 0 ? null : this.cosList.get(i - 1);
            boolean sel = cos == null ? picked == 0 : cos.id() == picked;
            boolean hov = i == hovered;
            this.drawCosCard(ctx, cos, kind, x, y, sel, hov, time);
         }
      }

      ctx.disableScissor();
      if (total > this.animRows) {
         int gh = this.animRows * 79 - 5;
         int barH = Math.max(14, gh * this.animRows / total);
         int barY = this.animY + (gh - barH) * this.cosDrawn / Math.max(1, (total - this.animRows) * 79);
         int bx = this.animX + this.animCols * 75;
         round(ctx, bx, this.animY, 3, gh, com.astra.MenuTheme.card());
         round(ctx, bx, barY, 3, barH, accent(time * 0.2));
      }
   }

   /** A click on a cosmetic card: buy it, open its settings, or put it on (c null = take this kind off). */
   void pickCosmetic(String kind, Cosmetics.Cosmetic c) {
      if (this.tryBuy(kind, c)) {
         return;
      }

      if (c != null && kind.equals("nametag") && !com.astra.Vip.active()) {
         this.status = Component.literal("⭐ Nametag styles are Astra+ only (Wardrobe → Item Shop)").setStyle(Style.EMPTY.withColor(0xFFD25C));
         return;
      }

      if (c != null && kind.equals("mini") && !c.data().has("model") && Cosmetics.mine(kind) == c.id()) {
         this.minecraft.setScreen(new MiniSkinScreen(this));
         return;
      }

      if (c != null && SETTING_KINDS.contains(kind) && Cosmetics.mine(kind) == c.id()) {
         this.minecraft.setScreen(new CosmeticSettingsScreen(this, kind));
         return;
      }

      Cosmetics.pick(kind, c == null ? 0 : c.id());
      if (c != null && SETTING_KINDS.contains(kind)) {
         this.status = Component.literal("✔ Wearing " + c.name() + " — click it again for " + (kind.equals("overlay") ? "speed, opacity & colour" : kind.equals("pet") ? "speed, size, head skin & colour" : kind.equals("nametag") ? "animations" : "colours")).setStyle(Style.EMPTY.withColor(7332768));
         return;
      }

      if (c != null && kind.equals("mini") && !c.data().has("model")) {
         this.status = Component.literal("✔ Wearing " + c.name() + " — click it again to give it any player's skin").setStyle(Style.EMPTY.withColor(7332768));
         return;
      }

      this.status = c == null
         ? Component.literal("No " + kind + " now").withStyle(ChatFormatting.GRAY)
         : Component.literal("✔ Wearing " + c.name() + " — everyone with the mod sees it")
            .setStyle(Style.EMPTY.withColor(7332768));
      return;
   }

   /** The last message of a cosmetic click (bought, wearing...), or null. */
   Component cosmeticStatus() {
      return this.status;
   }

   /**
    * A card's name, centred on cx, at most maxW wide: whole when it fits, else a bit smaller (3/4), and a name that
    * is still too long ends in "..." and scrolls through while the mouse is on the card.
    */
   static void cardName(GuiGraphics ctx, net.minecraft.client.gui.Font font, String name, int cx, int y, int maxW, int color, boolean hov) {
      int w = font.width(name);
      if (w <= maxW) {
         ctx.drawCenteredString(font, name, cx, y, color);
         return;
      }

      float k = 0.75F;
      float room = maxW / k;
      Gui.push(ctx);
      if (w <= room) {
         Gui.translate(ctx, cx - w * k / 2.0F, y + 1.0F);
         Gui.scale(ctx, k, k);
         ctx.drawString(font, name, 0, 0, color, true);
      } else if (hov) {
         // scroll from the start to the end and back, with a short stop at both ends
         float over = w - room;
         float run = over / 22.0F;
         float cycle = 2.0F * run + 2.4F;
         float t = (float)(net.minecraft.util.Util.getMillis() % (long)(cycle * 1000.0F)) / 1000.0F;
         float off = t < 1.2F ? 0.0F : t < 1.2F + run ? (t - 1.2F) * 22.0F : t < 2.4F + run ? over : over - (t - 2.4F - run) * 22.0F;
         int left = Math.round(cx - maxW / 2.0F);
         ctx.enableScissor(left, y - 1, left + maxW, y + 9);
         Gui.translate(ctx, cx - maxW / 2.0F - off * k, y + 1.0F);
         Gui.scale(ctx, k, k);
         ctx.drawString(font, name, 0, 0, color, true);
         Gui.pop(ctx);
         ctx.disableScissor();
         return;
      } else {
         String cut = font.plainSubstrByWidth(name, (int)room - font.width("...")).stripTrailing() + "...";
         Gui.translate(ctx, cx - font.width(cut) * k / 2.0F, y + 1.0F);
         Gui.scale(ctx, k, k);
         ctx.drawString(font, cut, 0, 0, color, true);
      }

      Gui.pop(ctx);
   }

   /** One cosmetic card (70 x 74): its picture, name and owned/price line. cos null = the "None" card. */
   void drawCosCard(GuiGraphics ctx, Cosmetics.Cosmetic cos, String kind, int x, int y, boolean sel, boolean hov, double time) {
      com.astra.MenuTheme.shadow(ctx, x, y, 70, 74, 7, 5, hov ? 70 : 45);
      round(ctx, x, y, 70, 74, hov ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
      // A dark blue-black stage with a soft light behind the cosmetic.
      PreviewMotion.stage(ctx, x + 4, y + 3, 62, 44, hov ? 1.0F : 0.0F, sel);
      outline(ctx, x, y, 70, 74, sel ? accent(time * 0.2) : (hov ? withAlpha(com.astra.MenuTheme.accent2(), 176) : com.astra.MenuTheme.cardHover()));
      int cx = x + 35;
      boolean drawn = cos != null && cos.data().has("render");
      if (cos != null && (PREVIEW_KINDS.contains(kind) || (drawn || com.astra.geo.GeoCosmetics.has(cos) || cos.data().has("model3d")) && kind.equals("aura")) && this.minecraft.player != null) {
         this.playerPreview(ctx, cos, kind, x + 2, y + 2, x + 68, y + 47, time);
      } else if (drawn && kind.equals("trail")) {
         // A glowing band in the trail's colours, moving like the ribbon does.
         String style = cos.data().has("style") ? cos.data().get("style").getAsString() : "rainbow";
         for (int px = 0; px < 56; px++) {
            float k = px / 56.0F;
            int tc = switch (style) {
               case "fire" -> java.awt.Color.HSBtoRGB(0.02F + 0.1F * (float)(0.5 + 0.5 * Math.sin(time * 6 + px * 0.3)), 0.9F, 1.0F);
               case "ice" -> java.awt.Color.HSBtoRGB(0.53F, 0.5F * (1 - k), 1.0F);
               case "void" -> java.awt.Color.HSBtoRGB(0.76F, 0.8F, 0.3F + 0.7F * k);
               case "color" -> 0xFF000000 | Cosmetics.color(cos);
               default -> java.awt.Color.HSBtoRGB((float)((k * 0.8 + time * 0.2) % 1.0), 0.75F, 1.0F);
            };
            int wave = (int)(Math.sin(time * 4 + px * 0.2) * 3);
            int alpha = (int)(80 + 175 * k);
            ctx.fill(x + 7 + px, y + 18 + wave, x + 8 + px, y + 30 + wave, alpha << 24 | tc & 0xFFFFFF);
         }
      } else if (cos == null) {
         ctx.drawCenteredString(this.font, "✕", cx, y + 20, com.astra.MenuTheme.subtext());
      } else if (kind.equals("wings")) {
         Identifier tex = Cosmetics.imageTexture(cos);
         int sw = Cosmetics.capeSheetWidth(cos);
         if (tex != null && sw > 0) {
            // Both wings side by side, the left one mirrored, like they sit on the back.
            Gui.region(ctx, tex, cx, y + 6, 26, 38, 0, 0, sw, sw, sw, sw);
            Gui.region(ctx, tex, cx - 26, y + 6, 26, 38, sw, 0, -sw, sw, sw, sw);
         }
      } else if (kind.equals("nametag")) {
         String me = this.minecraft.getUser().getName();
         String style = cos.data().has("style") ? cos.data().get("style").getAsString() : "";
         Gui.push(ctx);
         Gui.translate(ctx, cx, y + 20);
         Gui.scale(ctx, 1.2F, 1.2F);
         ctx.drawCenteredString(this.font, com.astra.Extras.styled(Component.literal(me), style, false), 0, 0, -1);
         Gui.pop(ctx);
         if (!com.astra.Vip.active()) {
            ctx.drawCenteredString(this.font, "⭐ Astra+", cx, y + 34, 0xFFFFD25C);
         }
      } else if (kind.equals("overlay") || kind.equals("mini") || kind.equals("pet")) {
         String pet = cos.data().has("model") ? cos.data().get("model").getAsString() : "";
         ItemStack icon = new ItemStack(pet.equals("ufo") ? net.minecraft.world.item.Items.ENDER_EYE
            : pet.equals("drone") ? net.minecraft.world.item.Items.OBSERVER
            : pet.equals("orb") ? net.minecraft.world.item.Items.GLOWSTONE_DUST
            : pet.equals("planet") ? net.minecraft.world.item.Items.HEART_OF_THE_SEA
            : kind.equals("mini") ? net.minecraft.world.item.Items.PLAYER_HEAD
            : cos.name().contains("Creeper") || cos.name().contains("Lightning") ? net.minecraft.world.item.Items.CREEPER_HEAD
            : cos.name().contains("Wither") ? net.minecraft.world.item.Items.WITHER_SKELETON_SKULL : net.minecraft.world.item.Items.ENCHANTED_BOOK);
         Gui.push(ctx);
         Gui.translate(ctx, cx - 16, y + 9);
         Gui.scale(ctx, 2.0F, 2.0F);
         ctx.renderItem(icon, 0, 0);
         Gui.pop(ctx);
         if (kind.equals("mini") && sel && pet.isEmpty()) {
            String skin = com.astra.Extras.miniSkin();
            ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(skin.isEmpty() ? "your skin" : skin, 64), cx, y + 38, 0xFF9AD8FF);
         }
      } else if (kind.equals("aura") || kind.equals("trail")) {
         ParticlePreview.draw(ctx, cos, kind.equals("trail") ? cx + 14 : cx, y + 2, 42, time);
      } else if (!kind.equals("cape")) {
         String particle =cos.data().has("particle") ? cos.data().get("particle").getAsString() : "";
         ItemStack icon = kind.equals("hat")
            ? Cosmetics.hatStack(cos)
            : (particle.equals("dust") ? dustIcon(Cosmetics.color(cos)) : new ItemStack(particleIcon(particle)));
         Gui.push(ctx);
         Gui.translate(ctx, cx - 16, y + 9);
         Gui.scale(ctx, 2.0F, 2.0F);
         ctx.renderItem(icon, 0, 0);
         Gui.pop(ctx);
         if (!kind.equals("hat") && cos.data().has("particle") && cos.data().get("particle").getAsString().equals("dust")) {
            round(ctx, x + 70 - 16, y + 5, 11, 11, 0xFF000000 | Cosmetics.color(cos));
            outline(ctx, x + 70 - 16, y + 5, 11, 11, -1);
         }
      } else if (Cosmetics.capeSheetWidth(cos) > 0 && Cosmetics.capeTexture(cos) != null) {
         // One textured quad instead of a filled rectangle per pixel: the old way drew thousands
         // of rectangles a frame and dropped the game to single-digit FPS on this page.
         int sw = Cosmetics.capeSheetWidth(cos);
         int k = Math.max(1, sw / 64);
         int dh = 40;
         int dw = 25;
         Gui.region(ctx, Cosmetics.capeTexture(cos), cx - dw / 2, y + 5, dw, dh, k, k, 10 * k, 16 * k, sw, sw / 2);
      } else {
         int[] front = this.capeFronts.computeIfAbsent(cos.id(), k -> {
            int[] f = Cosmetics.capeFront(cos);
            return f == null ? new int[]{0, 0} : f;
         });
         int w = front[0];
         int h = front[1];
         if (w > 0) {
            int dh = 40;
            int dw = Math.max(1, w * dh / h);
            int ox = cx - dw / 2;
            int oy = y + 5;

            for (int yy = 0; yy < h; yy++) {
               for (int xx = 0; xx < w; xx++) {
                  int col = front[2 + yy * w + xx];
                  if (col >>> 24 != 0) {
                     ctx.fill(ox + xx * dw / w, oy + yy * dh / h, ox + (xx + 1) * dw / w, oy + (yy + 1) * dh / h, col);
                  }
               }
            }
         }
      }

      String name = cos == null ? "None" : cos.name();
      boolean owned = cos == null || com.astra.Shop.owns(kind, cos.id());
      boolean offered = cos == null || com.astra.Shop.inShop(kind, cos.id());
      String sub = sel ? "✔ wearing" : cos == null ? "" : !owned ? (offered ? "\u26c1 " + com.astra.Shop.price(kind, cos.id()) : "not in shop") : "owned";
      int subColor = sel ? -9444448 : !owned ? (!offered ? 0xFF808080 : this.pendingBuy == cos ? 0xFF7CE38B : 0xFFFFD25C) : com.astra.MenuTheme.subtext();
      if (!owned && this.pendingBuy == cos) {
         sub = "click to buy";
      }

      // Glass / Graphite on the Wardrobe page: name and price are drawn with the new fonts after all cards
      if (WardrobePage.queueCardText(name, cx, y, sel, sub, subColor, !owned)) {
         return;
      }

      cardName(ctx, this.font, name, cx, y + 49, 64, sel ? -1 : com.astra.MenuTheme.subtext(), hov);

      ctx.drawCenteredString(this.font, sub, cx, y + 61, subColor);
      if (!owned) {
         ctx.drawCenteredString(this.font, "\ud83d\udd12", x + 62, y + 3, 0xFFFFD25C);
      }
   }

   private Object[] animatedCard(Variant v) {
      if (this.current.targets.isEmpty()) {
         return null;
      }

      String path = this.current.targets.get(0).path();
      if (path.startsWith("item/") && !(v instanceof Variant.SizeVariant)) {
         Animations.Anim anim = Animations.get(path.substring(5, path.length() - 4));
         if (anim != null && !this.isOn(Toggle.NO_ANIMATIONS)) {
            String key = this.current.id + "|" + v.id + "|" + anim;
            Object[] cached = this.cardAnims.get(key);
            if (cached != null) {
               return cached.length == 0 ? null : cached;
            }

            Object[] out = new Object[0];

            try (NativeImage img = v.loadImage(this.current.targets.get(0))) {
               if (img != null) {
                  int w = img.getWidth();
                  int h = Math.min(img.getHeight(), w);
                  int[] base = new int[w * h];

                  for (int y = 0; y < h; y++) {
                     for (int x = 0; x < w; x++) {
                        base[y * w + x] = Gui.px(img, x, y);
                     }
                  }

                  out = new Object[]{anim, Animations.frames(base, w, h, anim), w, h};
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't animate the {} card", v.name, e);
            }

            this.cardAnims.put(key, out);
            return out.length == 0 ? null : out;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private void openItemDraw(ItemTextures.Entry e) {
      boolean custom = ItemTextures.isDrawn(e.id());
      NativeImage start = null;

      try {
         start = custom ? ItemTextures.load(e.id()) : null;
         boolean animated = custom && start != null && ItemTextures.frameTime(e.id()) > 0;
         if (start == null) {
            start = ItemTextures.loadVanilla(e);
         }

         if (start != null && !animated) {
            start = PreviewImages.firstFrame(start);
         }
      } catch (Exception ex) {
         AstraClient.LOGGER.warn("Couldn't load {} to draw on", e.id(), ex);
      }

      this.minecraft.setScreen(DrawScreen.forItem(this, e, start, custom));
   }

   void onBlockChanged(ItemTextures.Entry e) {
      this.itemsDirty = true;
   }

   void onGuiColour(String id) {
      this.pending.put(Category.GUI, id);
      this.status = Component.literal("✔ GUI colours set — press Apply to equip").setStyle(Style.EMPTY.withColor(7332768));
   }

   void onAnimated(ItemTextures.Entry e, boolean saved) {
      this.itemsDirty = true;
      String name = new ItemStack(e.item()).getHoverName().getString();
      this.status = saved
         ? Component.literal("✔ Animated your " + name + " — press Apply to equip").setStyle(Style.EMPTY.withColor(7332768))
         : Component.literal(name + " stops animating after Apply").withStyle(ChatFormatting.GRAY);
   }

   void onItemDrawn(ItemTextures.Entry e, boolean saved) {
      this.itemsDirty = true;
      String name = new ItemStack(e.item()).getHoverName().getString();
      this.status = saved
         ? Component.literal("✔ Saved your " + name + " — press Apply to equip").setStyle(Style.EMPTY.withColor(7332768))
         : Component.literal(name + " is back to normal after Apply").withStyle(ChatFormatting.GRAY);
   }

   private boolean groupChanged(Group g) {
      if (g == Group.ITEMS) {
         return !ItemTextures.drawn().isEmpty();
      } else if (g == Group.ANIMATIONS) {
         return !Animations.all().isEmpty();
      } else if (g == Group.BLOCKS) {
         return !BlockDrawings.allPicked().isEmpty();
      } else if (g == Group.TOTEMS && this.customized(Category.TOTEM_SIZE)) {
         return true;
      } else {
         return g == Group.COBWEB && this.cobwebOpacity < 100 ? true : g.categories().stream().anyMatch(this::customized);
      }
   }

   private void openDraw() {
      Category.Target main = this.current.targets.get(0);
      Variant sel = VariantRegistry.find(this.currentList(), this.pending.getOrDefault(this.current, "vanilla"));
      if (this.current == Category.END_CRYSTAL) {
         NativeImage ent = null;

         try {
            if (sel != null) {
               ent = sel.loadImage(main);
            }

            if (ent != null && (ent.getWidth() % 64 != 0 || ent.getWidth() > 256 || ent.getHeight() * 2 != ent.getWidth())) {
               ent.close();
               ent = null;
            }

            if (ent == null) {
               ent = new Variant.Vanilla().loadImage(main);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load crystal to draw on", e);
         }

         if (ent == null) {
            this.status = Component.literal("Couldn't load the crystal texture").withStyle(ChatFormatting.RED);
         } else {
            this.minecraft.setScreen(DrawScreen.forCrystal(this, ent, sel instanceof Variant.DrawnVariant d ? d.drawingName : null));
         }
      } else if (this.current == Category.RESPAWN_ANCHOR) {
         List<String[]> parts = AnchorParts.PARTS;
         NativeImage[] starts = new NativeImage[parts.size()];

         for (int i = 0; i < parts.size(); i++) {
            String path = parts.get(i)[0];
            Category.Target t = this.current.targets.stream().filter(x -> x.path().equals(path)).findFirst().orElse(main);
            starts[i] = editableStart(sel, t);
         }

         this.minecraft.setScreen(DrawScreen.forAnchor(this, starts, sel instanceof Variant.DrawnVariant d ? d.drawingName : null));
      } else if (this.current == Category.GUI) {
         this.minecraft.setScreen(new GuiColourScreen(this, this.pending.get(Category.GUI)));
      } else if (DrawnParts.has(this.current)) {
         List<DrawnParts.Part> parts = DrawnParts.parts(this.current);
         int n = parts.size();
         String[] keys = new String[n];
         String[] labels = new String[n];
         NativeImage[] starts = new NativeImage[n];
         String editing = sel instanceof Variant.DrawnVariant d ? d.drawingName : null;

         for (int i = 0; i < n; i++) {
            keys[i] = parts.get(i).key();
            labels[i] = parts.get(i).label();

            try {
               if (i == 0 && editing != null) {
                  starts[0] = Drawings.load(this.current, editing);
               }

               if (starts[i] == null) {
                  starts[i] = DrawnParts.vanillaPart(parts.get(i));
               }

               if (starts[i] != null && starts[i].getHeight() > starts[i].getWidth() * 2) {
                  starts[i] = PreviewImages.firstFrame(starts[i]);
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't load {} to draw on", labels[i], e);
            }
         }

         this.minecraft.setScreen(DrawScreen.forParts(this, this.current, starts[0], editing, keys, labels, starts));
      } else {
         NativeImage start = null;

         try {
            if (sel != null && !(sel instanceof Variant.SizeVariant)) {
               start = sel.loadImage(main);
            }

            boolean animated = sel instanceof Variant.DrawnVariant dv && Drawings.frameTime(this.current, dv.drawingName) > 0;
            if (start != null && !animated) {
               start = PreviewImages.firstFrame(start);
            }

            if (start != null && (start.getWidth() > 32 || !animated && start.getHeight() > 32)) {
               start.close();
               start = null;
            }

            if (start == null) {
               start = new Variant.Vanilla().loadImage(main);
               if (start != null) {
                  start = PreviewImages.firstFrame(start);
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load texture to draw on", e);
         }

         String editing = sel instanceof Variant.DrawnVariant d ? d.drawingName : null;
         this.minecraft
            .setScreen(
               this.current == Category.OBSIDIAN ? DrawScreen.forBlock(this, this.current, start, editing) : new DrawScreen(this, this.current, start, editing)
            );
      }
   }

   private static NativeImage editableStart(Variant sel, Category.Target t) {
      NativeImage img = null;

      try {
         if (sel != null) {
            img = sel.loadImage(t);
         }

         if (img != null) {
            img = PreviewImages.firstFrame(img);
         }

         if (img != null && (img.getWidth() > 32 || img.getHeight() > 32)) {
            img.close();
            img = null;
         }

         if (img == null) {
            img = new Variant.Vanilla().loadImage(t);
            if (img != null) {
               img = PreviewImages.firstFrame(img);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't load {} to draw on", t.path(), e);
      }

      return img;
   }

   void onDrawingSaved(Category c, String name) {
      this.rescan();
      this.pending.put(c, "drawn:" + name);
      this.status = Component.literal("✔ Saved drawing '" + name + "' — press Apply to equip").setStyle(Style.EMPTY.withColor(7332768));
   }

   void onDrawingDeleted(Category c, String name) {
      this.rescan();
      this.status = Component.literal("Deleted drawing '" + name + "'").withStyle(ChatFormatting.GRAY);
   }

   private static void drawPencil(GuiGraphics ctx, int x, int y, int body) {
      for (int i = 0; i < 7; i++) {
         ctx.fill(x + 3 + i, y + 8 - i, x + 5 + i, y + 10 - i, body);
      }

      ctx.fill(x + 2, y + 9, x + 4, y + 11, -1521248);
      ctx.fill(x + 1, y + 11, x + 2, y + 12, -14013910);
      ctx.fill(x + 10, y + 1, x + 12, y + 3, -37931);
   }

   private Category matchMaterial(Category c) {
      boolean isDiamond = "diamond".equals(c.material());
      return c.material() != null && isDiamond != this.diamond ? c.counterpart() : c;
   }

   private boolean isOn(Toggle t) {
      return this.toggles.getOrDefault(t, false);
   }

   private boolean shownOn(Toggle t) {
      return this.isOn(t) != t.inverted;
   }

   private Toggle toggleFor(AstraScreen.Btn b) {
      for (Toggle t : Toggle.values()) {
         if (t.label.equals(b.label) && (t.group == null || t.group == this.group)) {
            return t;
         }
      }

      for (Toggle t : Toggle.values()) {
         if (t.label.equals(b.label)) {
            return t;
         }
      }

      return null;
   }

   public AstraScreen(Screen parent) {
      super(Component.literal("Astra Client"));
      com.astra.AstraStyles.refresh(false);
      com.astra.CrosshairPresets.refreshIfStale();
      this.parent = parent;
      BlockDrawings.ensureMigrated();
   }

   @Override
   protected void init() {
      MenuOpenSound.opened(this);
      com.astra.Plus.promo();
      this.styleSearch = null;
      this.toggleRow = false;
      if (this.shell == null) {
         this.shell = new MenuShell(this);
      }

      if (this.moduleSearch == null) {
         this.moduleSearch = new ModuleSearch(this.font);
      }

      if (this.effects == null) {
         this.effects = new EffectsPanel(this.font);
      }

      if (this.variants == null) {
         this.variants = VariantRegistry.get();
         this.pending.putAll(AstraConfig.all());
         this.toggles.putAll(AstraConfig.toggles());
         this.shieldColor = AstraConfig.shieldColor();
         this.disabledShieldColor = AstraConfig.disabledShieldColor();
         this.cobwebOpacity = AstraConfig.cobwebOpacity();
         if (this.shieldColor >= 0) {
            this.setHsvFrom(this.shieldColor);
         }

         this.crosshairSize = AstraConfig.crosshairSize();
      }

      this.buttons.clear();
      // A window in the middle, not the whole screen (but never smaller than 540 x 320 when it fits).
      int padX = Math.max(6, Math.min(this.width / 10, (this.width - 540) / 2));
      int padY = Math.max(6, Math.min(this.height / 10, (this.height - 320 - MenuShell.tabBar()) / 2));
      this.x0 = padX;
      this.y0 = padY + MenuShell.tabBar();
      this.x1 = this.width - padX;
      this.y1 = this.height - padY;
      if (this.section == null) {
         this.openSection(lastSection != null ? lastSection : Section.PVP);
      }

      {
         this.initTabs();
         this.shell.init(this.x0, this.frameTop, this.x1, this.y1);
         if (!this.shell.groupPage()) {
            this.moduleSearch.init(this, this.width);
            return;
         }

         int contentX = this.contentLeft;
         int y = this.y0 + 38;
         List<Category> pieces = this.group.categories(this.diamond);
         if (pieces.size() > 1) {
            int px = contentX;
            int switchW = this.group.hasMaterials() ? this.font.width("Netherite") + this.font.width("Diamond") + 52 + 8 : 0;
            int room = this.x1 - 10 - switchW - contentX;
            int full = 0;

            for (Category c : pieces) {
               full += 30 + this.font.width(c.displayName) + 4;
            }

            boolean iconsOnly = full > room;

            for (Category c : pieces) {
               int w = iconsOnly ? 22 : 30 + this.font.width(c.displayName);
               this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.PIECE, px, y, w, 18, iconsOnly ? "" : c.displayName, null, c, () -> {
                  boolean bar = this.oreBar();
                  this.current = c;
                  lastPiece.put(this.group, c);
                  this.scroll = 0.0;
                  this.gridGlide.jump(0);
                  if (bar != this.oreBar()) {
                     this.rebuildWidgets();
                  }
               }));
               px += w + 4;
            }

            y += 22;
         }

         this.headlineY = y + 1;
         this.gridX = contentX;
         this.gridY = y + 14;
         this.gridW = this.x1 - 8 - this.gridX;
         // The switches (Toggle) of this page: next to the title, or in their own row when they don't fit.
         int switches = 0;
         for (Toggle t : Toggle.values()) {
            if (t.group == this.group && this.group != Group.ANIMATIONS && !this.togglesInBar()) {
               switches += this.font.width(t.label) + 50;
            }
         }

         this.toggleRow = switches > 0 && contentX + 60 + switches > this.x1 - 10;
         if (this.toggleRow) {
            // As many rows as they need (very narrow pages: one switch per row).
            int rows = 1;
            int free = this.x1 - 10 - contentX;
            for (Toggle t : Toggle.values()) {
               if (t.group == this.group && this.group != Group.ANIMATIONS && !this.togglesInBar()) {
                  int w = this.font.width(t.label) + 50;
                  if (w > free && free < this.x1 - 10 - contentX) {
                     rows++;
                     free = this.x1 - 10 - contentX;
                  }

                  free -= w;
               }
            }

            this.toggleLeft = contentX;
            this.gridY += 16 * rows;
         }

         // Search the styles of this page by name (e.g. a pack's name) — only on Looks pages with styles.
         boolean styleSearchHere = MenuShell.nav == MenuShell.Nav.LOOKS && !this.group.isEffects() && !pieces.isEmpty();
         if (!styleSearchHere) {
            styleQuery = "";
            styleSearchFocused = false;
         }

         if (this.group != lastSearchGroup) {
            styleQuery = "";
            styleSearchFocused = false;
            lastSearchGroup = this.group;
         }

         if (styleSearchHere) {
         this.styleSearch = new EditBox(this.font, this.gridX + 1, this.gridY, Math.min(170, this.gridW - 2), 14, Component.literal("Search styles"));
         this.styleSearch.setMaxLength(40);
         this.styleSearch.setValue(styleQuery);
         this.styleSearch.setHint(Component.literal("🔍 Search styles…").withStyle(ChatFormatting.DARK_GRAY));
         this.styleSearch.setResponder(q -> {
            styleQuery = q;
            this.scroll = 0.0;
            this.gridGlide.jump(0);
            this.clampScroll();
         });
         this.addRenderableWidget(this.styleSearch);
         // Every click rebuilds the page: keep typing in the search after that.
         if (styleSearchFocused) {
            this.setFocused(this.styleSearch);
            this.styleSearch.setFocused(true);
         }

         this.gridY += 18;
         }

         this.dropY = -1;
         if (this.takesPictures()) {
            this.dropY = this.gridY - 1;
            this.gridY += 18;
            int bw = this.font.width("Choose…") + 10;
            this.buttons
               .add(
                  new AstraScreen.Btn(AstraScreen.Kind.BUTTON, this.x1 - 10 - bw, this.dropY + 2, bw, 12, "Choose…", null, null, this::choosePicture)
               );
         }

         this.gridH = this.y1 - 30 - this.gridY;
         if (this.hasBar()) {
            this.initBar();
         }

         this.cols = Math.max(1, (this.gridW + 5) / 63);
         this.clampScroll();
         if (this.group == Group.SHIELDS) {
            // The colour picker sits under the shield pictures, which get the room above it (they used to run on under it).
            this.pkX = this.gridX;
            this.pkW = Math.min(this.gridW - 8, 310);
            // Never below the button row; a small window gets a shorter picker and a scrolling row of pictures.
            int bottom = Math.min(this.gridY + this.gridH, this.y1 - 32);
            this.svH = Math.max(18, Math.min(48, bottom - this.gridY - 80 - 56));
            this.pkY = bottom - 56 - this.svH;
            this.gridH = this.pkY - 8 - this.gridY;
            this.clampScroll();
            this.svX = this.pkX + 6;
            this.svY = this.pkY + 22;
            this.svW = this.pkW - 12;
            this.hueY = this.svY + this.svH + 5;
            this.presetY = this.hueY + 11;
            this.pkH = this.presetY + 12 + 6 - this.pkY;
            this.defX = this.pkX + this.pkW - 46;
            this.defY = this.presetY - 1;
         }

         if (this.group.hasMaterials()) {
            int nw = this.font.width("Netherite") + 26;
            int dw = this.font.width("Diamond") + 26;
            int mx = this.x1 - 10 - nw - dw;
            int my = this.y0 + 38;
            this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.MATERIAL, mx, my, dw, 18, "Diamond", null, null, () -> {
               this.diamond = true;
               this.current = this.matchMaterial(this.current);
               lastPiece.put(this.group, this.current);
            }));
            this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.MATERIAL, mx + dw, my, nw, 18, "Netherite", null, null, () -> {
               this.diamond = false;
               this.current = this.matchMaterial(this.current);
               lastPiece.put(this.group, this.current);
            }));
         }

         if (this.group == Group.CONFIGS) {
            this.initConfigs(contentX);
         }

         if (this.group == Group.MY_PACKS) {
            this.initMyPacks(contentX);
         }

         if (this.group == Group.ITEMS || this.group == Group.BLOCKS) {
            this.initItems(contentX);
         }

         if (this.group == Group.ANIMATIONS) {
            this.initAnimations(contentX);
         }

         if (this.group.cosmeticKind() != null) {
            this.initCosmetics(contentX);
         }

         if (this.group == Group.THEME) {
            this.initThemePage(contentX);
         }

         if (this.group == Group.VIP) {
            this.initVipPage(contentX);
         }

         if (this.group == Group.SPOTIFY) {
            this.initSpotifyPage(contentX);
         }

         if (this.group.isEffects()) {
            this.effects.layout(this.group, contentX, this.y0 + 38, this.x1 - 10 - contentX, this.y1 - 32);
         }

         if (this.panel() != null) {
            this.panel().layout(contentX, this.y0 + 38, this.x1 - 10 - contentX, this.y1 - 34);
         }

         int rightEdge = this.x1 - 10;
         int barX = this.gridX;
         int toggleLine = 0;

         for (Toggle t : Toggle.values()) {
            if (t.group == this.group) {
               int w = this.font.width(t.label) + 40;
               int ty;
               int tx;
               if (this.group == Group.ANIMATIONS) {
                  tx = rightEdge - w;
                  ty = this.y0 + 37;
                  rightEdge -= w + 10;
               } else if (this.togglesInBar()) {
                  tx = barX;
                  ty = this.barY + 4;
                  barX += w + 18;
               } else {
                  tx = rightEdge - w;
                  // Not enough room next to the page title (Looks list on the left): rows of their own.
                  if (this.toggleRow && tx < this.toggleLeft && rightEdge != this.x1 - 10) {
                     toggleLine++;
                     rightEdge = this.x1 - 10;
                     tx = rightEdge - w;
                  }

                  ty = this.toggleRow ? this.headlineY + 13 + 16 * toggleLine : this.headlineY - 3;
                  rightEdge -= w + 10;
               }

               this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.TOGGLE, tx, ty, w, 14, t.label, null, null, () -> {
                  this.toggles.put(t, !this.isOn(t));
                  if (t == Toggle.LEGACY_GLINT && this.isOn(t) && !Variant.legacyGlintAvailable()) {
                     LegacyGlint.prepare();
                     this.status = Component.literal("Getting the 1.19 glint from Minecraft's servers...").withStyle(ChatFormatting.GRAY);
                     this.waitingForLegacyGlint = true;
                  }
               }));
            }
         }

         if (rightEdge != this.x1 - 10) {
            rightEdge += 4;
         }

         if (!this.group.isPanel() && this.current.drawable()) {
            this.buttons
               .add(
                  new AstraScreen.Btn(
                     AstraScreen.Kind.PENCIL, (this.toggleRow ? this.x1 - 10 : rightEdge) - 22, this.headlineY - 4, 22, 16, "Draw your own", null, null, this::openDraw
                  )
               );
         }

         int by = this.y1 - 23;
         int bx = this.x1 - 6;
         if (this.panel() == null) {
            bx -= 88;
            this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.PRIMARY, bx, by, 88, 18, "✔ Apply", null, null, this::apply));
         }

         bx -= 56;
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, bx, by, 52, 18, "Close", null, null, this::onClose));
         // Reset only where it fits right of the Looks list (picking "Vanilla" does the same).
         if (this.group != Group.ITEMS && !this.group.isEffects() && this.group != Group.THEME && this.group != Group.VIP && this.group != Group.SPOTIFY && this.panel() == null
            && bx - 60 >= this.contentLeft) {
            bx -= 60;
            this.buttons
               .add(
                  new AstraScreen.Btn(AstraScreen.Kind.BUTTON, bx, by, 56, 18, "Reset", null, null, () -> this.pending.put(this.current, "vanilla"))
               );
         }

         if (!this.group.isPanel()) {
            boolean armed = (this.current.id + "|" + this.pending.getOrDefault(this.current, "vanilla")).equals(this.confirmDeleteTexture);
            // Only right of the Looks list (small windows drop the extra buttons).
            if (bx - 56 >= this.contentLeft) {
               bx -= 56;
               this.buttons
                  .add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, bx, by, 52, 18, armed ? "Sure?" : "Delete", null, null, this::deleteTexture));
            }
         }

         if (this.group != Group.MY_PACKS && this.panel() == null && bx - 82 >= this.contentLeft) {
            bx -= 82;
            this.buttons
               .add(
                  new AstraScreen.Btn(
                     AstraScreen.Kind.BUTTON,
                     bx,
                     by,
                     78,
                     18,
                     "Packs Folder",
                     null,
                     null,
                     () -> Util.getPlatform().openPath(this.minecraft.getResourcePackDirectory())
                  )
               );
         }
      }

      this.moduleSearch.init(this, this.width);
   }

   /** When Apply was pressed last: the button says "Applied" for a moment. */
   private static long appliedAt;

   /** The last Apply: the button says "Applying…" until its styles are really in the game. */
   private static java.util.concurrent.CompletableFuture<Integer> lastApply;

   /** "Downloading…" while the Astra server's styles download, "Applying…" while an Apply is still going in; else null. */
   private static String applyBusy() {
      if (com.astra.AstraStyles.syncing()) {
         return "Downloading…";
      }

      return lastApply != null && !lastApply.isDone() ? "Applying…" : null;
   }

   private static boolean justApplied() {
      return System.currentTimeMillis() - appliedAt < 1600L;
   }

   /** Apply: saves and builds in the background, the menu stays open on the same page. */
   /** Builds the looks again (an added item's look changed). */
   void applyLooks() {
      this.apply();
   }

   private void apply() {
      if (this.equip()) {
         appliedAt = System.currentTimeMillis();
         this.status = Component.literal("✔ Applied").setStyle(Style.EMPTY.withColor(7332768));
      }
   }

   private boolean equip() {
      try {
         // The crosshair size is saved the moment it changes; the menu's copy can be old (GUI Tweaks changes it too).
         this.crosshairSize = AstraConfig.crosshairSize();
         AstraConfig.save(this.pending, this.toggles, this.shieldColor, this.crosshairSize, this.disabledShieldColor, this.cobwebOpacity);
      } catch (Exception e) {
         AstraClient.LOGGER.error("Failed to save the config", e);
         this.status = Component.literal("Couldn't apply: " + e.getMessage()).withStyle(ChatFormatting.RED);
         return false;
      }

      this.itemsDirty = false;
      // The profile in use keeps what you change (auto save).
      if (!this.noAutosave) {
         Profiles.autosave(this.currentSetup());
      }
      lastApply = PackBuilder.applyAsync(this.pending, this.variants, this.toggles, this.shieldColor, this.disabledShieldColor, this.cobwebOpacity);
      lastApply
         .whenComplete((n, e) -> {
            if (e == null) {
               // "Applied" counts from when the styles are in, not from the click.
               appliedAt = System.currentTimeMillis();
            }

            if (e == null) {
               AstraClient.LOGGER.info("Applied {} files", n);
               String notice = PackBuilder.lastNotice;
               if (notice != null) {
                  // Applied, but something keeps (part of) it from showing: say what.
                  this.minecraft.execute(() -> {
                     Component msg = Component.literal("⚠ " + notice).withStyle(ChatFormatting.YELLOW);
                     this.status = msg;
                     if (this.minecraft.player != null) {
                        this.minecraft.gui.setOverlayMessage(msg, false);
                     }
                  });
               }
            } else {
               AstraClient.LOGGER.error("Failed to build pack", e);
               Throwable cause = e.getCause() != null ? e.getCause() : e;
               this.minecraft.execute(() -> {
                  Component msg = Component.literal("Couldn't apply: " + cause.getMessage()).withStyle(ChatFormatting.RED);
                  this.status = msg;
                  if (this.minecraft.player != null) {
                     this.minecraft.gui.setOverlayMessage(msg, false);
                  }
               });
            }
         });
      return true;
   }

   /** Auto match: the anchor and fire closest in colour to this crystal get picked too (Apply sets all). */
   private void autoMatch(Variant crystal) {
      com.astra.AutoMatch.suggest(crystal).thenAccept(found -> net.minecraft.client.Minecraft.getInstance().execute(() -> {
         if (found.isEmpty() || !crystal.id.equals(this.pending.get(Category.END_CRYSTAL))) {
            return;
         }
         List<String> names = new java.util.ArrayList<>();
         found.forEach((c, v) -> {
            this.pending.put(c, v.id);
            names.add(c.displayName + ": " + v.name);
         });
         this.status = Component.literal("Auto match: " + String.join(", ", names) + " - press Apply for the whole set");
      }));
   }

   public void autoMatchForTest(Variant crystal) {
      this.pending.put(Category.END_CRYSTAL, crystal.id);
      this.autoMatch(crystal);
   }

   public String pendingForTest(Category c) {
      return this.pending.get(c);
   }

   public List<Variant> listForTest(Category c, String query) {
      Category was = this.current;
      String q = styleQuery;
      this.current = c;
      styleQuery = query;
      try {
         return this.currentList();
      } finally {
         this.current = was;
         styleQuery = q;
      }
   }

   private List<Variant> currentList() {
      List<Variant> all = this.variants.get(this.current);

      String q = styleQuery.trim().toLowerCase(java.util.Locale.ROOT);
      if (all != null && this.current != null && com.astra.StyleArchive.count(this.current) > 0) {
         // Archive: hidden styles leave the list; the search word "hidden" shows only them
         boolean wantHidden = q.equals("hidden");
         Category cat = this.current;
         all = all.stream().filter(v -> v.isVanilla() || com.astra.StyleArchive.isArchived(cat, v) == wantHidden).toList();
         if (wantHidden) {
            return all;
         }
      }

      if (q.isEmpty() || all == null) {
         return all;
      }

      // Style search: by name (pack name, built-in style); "Vanilla" always stays first.
      List<Variant> out = new java.util.ArrayList<>();
      for (Variant v : all) {
         if (v.isVanilla() || v.name.toLowerCase(java.util.Locale.ROOT).contains(q)) {
            out.add(v);
         }
      }

      return out;
   }

   /** Text in the style search above the grid ("" = every style). */
   private static String styleQuery = "";
   private static Group lastSearchGroup;
   private static boolean styleSearchFocused;
   /** The page's switches sit in a row of their own under the title. */
   private boolean toggleRow;
   private int toggleLeft;
   /** Where the last click was (the Spotify ‹ › rows step back or forward by it). */
   private double lastClickX;
   private EditBox styleSearch;

   private int contentHeight() {
      int rows = (this.currentList().size() + this.cols - 1) / this.cols;
      return rows * 77;
   }

   private void clampScroll() {
      this.scroll = Math.max(0.0, Math.min(Math.max(0, this.contentHeight() - this.gridH), this.scroll));
   }

   private boolean customized(Category c) {
      return !this.pending.getOrDefault(c, "vanilla").equals("vanilla");
   }

   private int unsavedChanges() {
      int n = 0;

      for (Category c : Category.values()) {
         if (!this.pending.getOrDefault(c, "vanilla").equals(AstraConfig.get(c))) {
            n++;
         }
      }

      for (Toggle t : Toggle.values()) {
         if (this.isOn(t) != AstraConfig.get(t)) {
            n++;
         }
      }

      if (this.shieldColor != AstraConfig.shieldColor()) {
         n++;
      }

      if (this.disabledShieldColor != AstraConfig.disabledShieldColor()) {
         n++;
      }

      if (this.cobwebOpacity != AstraConfig.cobwebOpacity()) {
         n++;
      }

      if (this.crosshairSize != AstraConfig.crosshairSize()) {
         n++;
      }

      if (this.itemsDirty) {
         n++;
      }

      return n;
   }

   private long slideStart;

   /** The menu eases in: it slides up a few pixels while it appears (about 0.15 s), then stays put. */
   @Override
   public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      // A background pack scan finished: take its new list (the menu never waits for the scan).
      if (this.variants != null && this.variantsGeneration != VariantRegistry.generation()) {
         this.variantsGeneration = VariantRegistry.generation();
         this.variants = VariantRegistry.get();
      }

      long now = System.nanoTime();
      if (this.slideStart == 0L) {
         this.slideStart = now;
      }

      float t = Math.min(1.0F, (now - this.slideStart) / 150_000_000.0F);
      float ease = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
      // The quick tour on top: the menu under it gets no hover (the mouse belongs to the tour's box).
      boolean tour = QuickTour.on(this);
      int tmx = mouseX;
      int tmy = mouseY;
      if (tour) {
         mouseX = -10000;
         mouseY = -10000;
      }

      // Menu Animations does the opening instead
      if (t >= 1.0F || com.astra.MenuAnim.handles(this)) {
         this.renderInner(ctx, mouseX, mouseY, delta);
      } else {
         Gui.push(ctx);
         Gui.translate(ctx, 0.0F, (1.0F - ease) * 8.0F);
         try {
            this.renderInner(ctx, mouseX, mouseY, delta);
         } finally {
            Gui.pop(ctx);
         }
      }

      if (tour) {
         QuickTour.render(this, ctx, tmx, tmy);
      }
   }

   /** The quick tour asks the shell where its pages, search and cards are. */
   MenuShell shellForTour() {
      return this.shell;
   }

   private void renderInner(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      // Opening the menu checks the rank again: say so for a moment when the answer arrives.
      if (com.astra.Vip.checkedAt > this.openedAt && com.astra.Vip.checkedAt != this.rankShownFor) {
         this.rankShownFor = com.astra.Vip.checkedAt;
         this.status = Component.literal("\u2714 Rank checked: " + com.astra.Vip.summary()).setStyle(Style.EMPTY.withColor(7332768));
      }

      // hover sounds: what the mouse was on last frame (cards, rows, buttons)
      HoverSound.endFrame();
      this.previewRect = null;
      for (AstraScreen.Btn b : this.buttons) {
         if (b.contains(mouseX, mouseY)) {
            HoverSound.hover("btn:" + b.kind + ":" + b.label + ":" + b.x + ":" + b.y);
         }
      }

      if (this.waitingForLegacyGlint && Variant.legacyGlintAvailable()) {
         this.waitingForLegacyGlint = false;
         this.status = Component.literal("✔ Legacy Glint ready — press Apply").setStyle(Style.EMPTY.withColor(7332768));
      }

      super.render(ctx, mouseX, mouseY, delta);
      double time = Util.getMillis() / 1000.0;
      {
         this.shell.render(ctx, mouseX, mouseY, time);
         if (!this.shell.groupPage()) {
            if (this.moduleSearch.isOpen()) {
               this.moduleSearch.render(ctx, mouseX, mouseY, this.width, this.height);
            }

            return;
         }

         Variant hovered = null;
         ItemTextures.Entry hoveredItem = null;
         this.effectsTip = null;
         if (this.group == Group.CONFIGS && !communityTab) {
            this.renderConfigs(ctx, mouseX, mouseY, delta, time);
         } else if (this.group == Group.MY_PACKS) {
            this.renderMyPacks(ctx, mouseX, mouseY, time);
         } else if (this.group == Group.ITEMS || this.group == Group.BLOCKS) {
            hoveredItem = this.renderItems(ctx, mouseX, mouseY, delta, time);
         } else if (this.group.cosmeticKind() != null) {
            this.renderCosmetics(ctx, mouseX, mouseY, time);
         } else if (this.group == Group.ANIMATIONS) {
            this.renderAnimations(ctx, mouseX, mouseY, time);
            this.renderToggles(ctx, mouseX, mouseY, time);
         } else if (this.group == Group.THEME) {
            this.renderThemePage(ctx, mouseX, mouseY);
         } else if (this.group == Group.VIP) {
            this.renderVipPage(ctx);
         } else if (this.group == Group.SPOTIFY) {
            this.renderSpotifyPage(ctx, mouseX, mouseY);
         } else if (this.panel() != null) {
            this.panel().render(ctx, mouseX, mouseY);
         } else if (this.group.isEffects()) {
            this.effectsTip = this.effects.render(ctx, mouseX, mouseY, time);
         } else {
            this.renderPieces(ctx, mouseX, mouseY, time);
            this.renderHeadline(ctx, time);
            this.renderDropBox(ctx, time);
            this.renderToggles(ctx, mouseX, mouseY, time);
            hovered = this.renderGrid(ctx, mouseX, mouseY, time);
         }

         if (this.group == Group.SHIELDS) {
            this.renderShieldColor(ctx, mouseX, mouseY, time);
         }

         if (this.hasBar() && !this.group.isPanel()) {
            this.renderBar(ctx, mouseX, mouseY, time);
         }

         this.renderFooter(ctx, mouseX, mouseY, time);
         if (this.colourPopup != null && (this.popupCategory != this.current || this.group.isPanel())) {
            this.colourPopup = null;
         }

         if (this.colourPopup != null) {
            this.colourPopup.render(ctx, this.font, time);
            if (this.colourPopup.contains(mouseX, mouseY)) {
               hovered = null;
            }
         }

         if (this.moduleSearch.isOpen()) {
            this.moduleSearch.render(ctx, mouseX, mouseY, this.width, this.height);
            return;
         }

         if (this.effectsTip != null) {
            ctx.setComponentTooltipForNextFrame(this.font, this.effectsTip, mouseX, mouseY);
         }

         if (this.dropY >= 0 && this.dropHover && !this.group.isPanel()) {
            ctx.setComponentTooltipForNextFrame(this.font, this.dropTooltip(), mouseX, mouseY);
         }

         if (hoveredItem != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(new ItemStack(hoveredItem.item()).getHoverName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            tip.add(Component.literal("minecraft:" + hoveredItem.id()).withStyle(ChatFormatting.DARK_GRAY));
            if (this.group == Group.ANIMATIONS) {
               Animations.Anim a = Animations.get(hoveredItem.id());
               tip.add(
                  a != null
                     ? Component.literal("✦ " + a.effect().label + " — click to change").setStyle(Style.EMPTY.withColor(16752451))
                     : Component.literal("Click to add an animation").withStyle(ChatFormatting.GRAY)
               );
            } else if (this.group == Group.BLOCKS) {
               String p = BlockDrawings.picked(hoveredItem.id());
               int saved = BlockDrawings.list(hoveredItem.id()).size();
               tip.add(
                  p != null
                     ? Component.literal("✎ Using '" + p + "' — click to change").setStyle(Style.EMPTY.withColor(16752451))
                     : Component.literal(saved > 0 ? "Default (" + saved + " saved) — click for its looks" : "Click to draw it (top, sides...)")
                        .withStyle(ChatFormatting.GRAY)
               );
            } else {
               tip.add(
                  ItemTextures.isDrawn(hoveredItem.id())
                     ? Component.literal("✎ Drawn by you — click to edit").setStyle(Style.EMPTY.withColor(16752451))
                     : Component.literal("Click to draw your own").withStyle(ChatFormatting.GRAY)
               );
            }

            if (this.group == Group.ITEMS && WornArmour.wornTarget(hoveredItem.id()) != null) {
               tip.add(Component.literal("Also changes the armour when worn").withStyle(ChatFormatting.GRAY));
            }

            ctx.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
         }

         if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hovered.name).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            tip.add(Component.literal(hovered.source).withStyle(ChatFormatting.GRAY));
            if (com.astra.StyleArchive.canArchive(hovered)) {
               tip.add(Component.literal(com.astra.StyleArchive.isArchived(this.current, hovered) ? "Right-click: show in the list again" : "Right-click: hide from the list").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (hovered instanceof Variant.RecolourVariant) {
               tip.add(Component.literal("Pick any colour").withStyle(ChatFormatting.GRAY));
               if (this.current.drawable() && this.current != Category.CROSSHAIR) {
                  tip.add(Component.literal("Tip: drop a screenshot of a pack on this window").withStyle(ChatFormatting.DARK_GRAY));
                  tip.add(Component.literal("to copy its exact colours").withStyle(ChatFormatting.DARK_GRAY));
               }
            }

            if (hovered.id.equals(AstraConfig.get(this.current))) {
               tip.add(Component.literal("✔ Equipped").withStyle(ChatFormatting.GREEN));
            } else {
               tip.add(Component.literal("Click to select, then press Apply").withStyle(ChatFormatting.GRAY));
            }

            ctx.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
         }
      }
   }

   /** One tab per section across the top, like a client's menu. Icons only when the labels don't fit. */
   private int contentLeft;
   /** Top of the menu frame; y0 moves down below the sub-category row when a section has one. */
   private int frameTop;

   /**
    * Navigation at the top: one tab per section (with its name; icons only when they don't fit),
    * and under it a second row with the open section's pages (Blocks › Obsidian, Glowstone...).
    * Everything below is the page itself, full width.
    */
   /** The frame is the Aurora-style shell (MenuShell): pages start right of its sidebar, under its top bar. */
   private void initTabs() {
      this.frameTop = this.y0;
      this.contentLeft = this.x0 + MenuShell.side() + 12;
      int drawer = MenuShell.drawerX(this.x0, this.x1);
      if (drawer > 0) {
         this.contentLeft = drawer + 10;
      }
      // The shell has its own search; the old button stays out of sight (Ctrl+F still works).
      this.moduleSearch.buttonX = -1000;
      this.moduleSearch.buttonY = -1000;
      this.y0 = this.frameTop + MenuShell.TOP - 32;
      if (MenuShell.nav == MenuShell.Nav.SOCIAL && this.group != Group.FRIENDS && this.group != Group.ACCOUNT && this.group != Group.GROUPS) {
         this.selectGroup(Group.FRIENDS);
      } else if (MenuShell.nav == MenuShell.Nav.PROFILES && this.group != Group.CONFIGS) {
         this.selectGroup(Group.CONFIGS);
      }
   }

   private void renderTabs(GuiGraphics ctx, int mx, int my) {
      AstraScreen.Btn hovered = null;
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind != AstraScreen.Kind.STAB) {
            continue;
         }

         Section s = Section.byLabel(b.label);
         boolean sel = s == this.section;
         boolean hover = b.contains(mx, my);
         if (sel) {
            round(ctx, b.x, b.y, b.w, b.h, withAlpha(com.astra.MenuTheme.accent(), 120));
            outline(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.accent());
         } else if (hover) {
            round(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.cardHover());
            hovered = b;
         }

         boolean label = b.w >= 24 + this.font.width(b.label);
         ctx.renderItem(new ItemStack(s.icon()), label ? b.x + 3 : b.x + (b.w - 16) / 2, b.y + 2);
         if (label) {
            ctx.drawString(this.font, b.label, b.x + 21, b.y + 6, sel || hover ? -1 : com.astra.MenuTheme.text(), false);
         } else if (sel && s.groups.stream().anyMatch(this::groupChanged)) {
            round(ctx, b.x + b.w - 5, b.y + 2, 3, 3, com.astra.MenuTheme.accent2());
         }
      }

      this.moduleSearch.renderButton(ctx, mx, my);
      ctx.fill(this.x0 + 6, this.frameTop + 31, this.x1 - 6, this.frameTop + 32, com.astra.MenuTheme.cardHover());
      if (this.y0 != this.frameTop) {
         ctx.fill(this.x0 + 6, this.y0 + 32, this.x1 - 6, this.y0 + 33, com.astra.MenuTheme.cardHover());
      }

      if (hovered != null && hovered.w < 24 + this.font.width(hovered.label)) {
         ctx.setComponentTooltipForNextFrame(this.font, List.of(Component.literal(hovered.label)), mx, my);
      }
   }

   private int themeX;
   private int themeY;

   private void initThemePage(int cx) {
      this.themeX = cx;
      // Two rows of switches (themes, pause background, update) sit above the theme cards.
      this.themeY = this.y0 + 80;
      int cw = 92;
      int ch = 33;
      int cols = Math.max(1, (this.x1 - 10 - cx + 6) / (cw + 6));
      List<com.astra.MenuTheme.Palette> themes = com.astra.MenuTheme.THEMES;
      for (int i = 0; i < themes.size(); i++) {
         com.astra.MenuTheme.Palette p = themes.get(i);
         int x = cx + i % cols * (cw + 6);
         int y = this.themeY + i / cols * (ch + 5);
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.THEME, x, y, cw, ch, p.id(), null, null, () -> com.astra.MenuTheme.set(p)));
      }

      String b1 = "Themed buttons: " + (com.astra.MenuTheme.themedButtons ? "On" : "Off");
      String b2 = "Pause background: " + com.astra.MenuTheme.PAUSE_STYLES[com.astra.MenuTheme.pauseStyle];
      int w1 = this.font.width(b1) + 16;
      int w2 = this.font.width(b2) + 16;
      // (themed buttons are always on since 2.2.4: no switch)
      String b3 = "Auto-update: " + (com.astra.AutoUpdate.enabled() ? "On" : "Off");
      int w3 = this.font.width(b3) + 16;
      this.builtUpdateLabel = this.updateLabel();
      int w4 = this.font.width(this.builtUpdateLabel) + 16;
      this.buttons.add(new AstraScreen.Btn(this.newerAvailable() ? AstraScreen.Kind.PRIMARY : AstraScreen.Kind.BUTTON, this.x1 - 10 - w3 - 4 - w4, this.y0 + 57, w4, 16, this.builtUpdateLabel, null, null, this::updateButton));
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, this.x1 - 10 - w3, this.y0 + 57, w3, 16, b3, null, null, () -> {
         com.astra.AutoUpdate.setEnabled(!com.astra.AutoUpdate.enabled());
         this.rebuildWidgets();
      }));
      String b0 = "Menu layout: " + com.astra.MenuTheme.NAV_LAYOUTS[com.astra.MenuTheme.navLayout];
      int w0 = this.font.width(b0) + 16;
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, this.x1 - 10 - w2 - 4 - w1 - 4 - w0, this.y0 + 37, w0, 16, b0, null, null, () -> {
         com.astra.MenuTheme.navLayout = (com.astra.MenuTheme.navLayout + 1) % com.astra.MenuTheme.NAV_LAYOUTS.length;
         com.astra.MenuTheme.save();
         this.rebuildWidgets();
      }));
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, this.x1 - 10 - w2, this.y0 + 37, w2, 16, b2, null, null, () -> {
         com.astra.MenuTheme.pauseStyle = (com.astra.MenuTheme.pauseStyle + 1) % com.astra.MenuTheme.PAUSE_STYLES.length;
         com.astra.MenuTheme.save();
      }));
   }

   private String builtUpdateLabel = "";
   private boolean checkingUpdate;
   private boolean checkedUpdate;

   private boolean newerAvailable() {
      String v = com.astra.AutoUpdate.newest();
      return v != null && !v.equals(com.astra.AutoUpdate.ready());
   }

   private String updateLabel() {
      String v = com.astra.AutoUpdate.newest();
      if (v != null && v.equals(com.astra.AutoUpdate.ready())) {
         return "✔ " + v + " ready";
      } else if (com.astra.AutoUpdate.downloading()) {
         return "Downloading…";
      } else if (this.checkingUpdate) {
         return "Checking…";
      } else if (v != null) {
         return "⬇ Update to " + v;
      } else {
         return "Check for update";
      }
   }

   /** Checks the website for a newer astra; when there is one, the same button downloads it. */
   private void updateButton() {
      if (this.newerAvailable() && !com.astra.AutoUpdate.downloading()) {
         com.astra.AutoUpdate.downloadNow();
      } else if (!this.checkingUpdate && com.astra.AutoUpdate.newest() == null) {
         this.checkingUpdate = true;
         com.astra.AutoUpdate.fetchLatest(() -> {
            this.checkingUpdate = false;
            this.checkedUpdate = true;
         });
      }
   }

   private void renderThemePage(GuiGraphics ctx, int mx, int my) {
      if (!this.updateLabel().equals(this.builtUpdateLabel)) {
         this.rebuildWidgets();
      }

      String v = com.astra.AutoUpdate.newest();
      String note = null;
      int noteColor = com.astra.MenuTheme.subtext();
      if (v != null && v.equals(com.astra.AutoUpdate.ready())) {
         note = "Restart Minecraft to use Astra " + v;
         noteColor = 0xFF7CE38B;
      } else if (this.checkedUpdate && Boolean.FALSE.equals(com.astra.AutoUpdate.lastCheckOk())) {
         note = "Couldn't reach the Astra website — try again later";
         noteColor = 0xFFFF6B6B;
      } else if (this.checkedUpdate && v == null) {
         note = "✔ You're up to date (Astra " + com.astra.Announcements.installedVersion() + ")";
         noteColor = 0xFF7CE38B;
      }

      if (note != null) {
         int right = this.buttons.stream().filter(b -> b.y == this.y0 + 57).mapToInt(AstraScreen.Btn::x).min().orElse(this.x1 - 10) - 6;
         ctx.drawString(this.font, this.font.plainSubstrByWidth(note, Math.max(20, right - this.themeX)), this.themeX, this.y0 + 61, noteColor, false);
      }

      ctx.drawString(this.font, "Menu theme", this.themeX, this.y0 + 40, com.astra.MenuTheme.subtext(), false);
      com.astra.MenuTheme.Palette now = com.astra.MenuTheme.current();
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind != AstraScreen.Kind.THEME) {
            continue;
         }

         com.astra.MenuTheme.Palette p = com.astra.MenuTheme.THEMES.stream().filter(t -> t.id().equals(b.label)).findFirst().orElse(now);
         boolean sel = p == now;
         boolean hover = b.contains(mx, my);
         // Each card is drawn in its own theme so you see it before picking it.
         round(ctx, b.x, b.y, b.w, b.h, 0xFF000000 | p.panel() & 0xFFFFFF);
         round(ctx, b.x + 4, b.y + 18, b.w - 8, 12, p.card() | 0x40000000);
         round(ctx, b.x + 6, b.y + 20, 28, 8, p.accent());
         round(ctx, b.x + 38, b.y + 20, 14, 8, p.accent2());
         round(ctx, b.x + 56, b.y + 20, 10, 8, p.text());
         if (sel) {
            ctx.drawString(this.font, "✔", b.x + b.w - 12, b.y + 6, p.accent(), false);
         }
         outline(ctx, b.x, b.y, b.w, b.h, sel ? p.accent() : hover ? p.edgeHover() : p.edgeSoft());
         ctx.drawString(this.font, p.name(), b.x + 6, b.y + 6, p.text(), false);
      }
   }

   private int spotX;

   /** Settings rows: label left, switch or "‹ value ›" right, like the reference card. */
   private void initSpotifyPage(int cx) {
      com.astra.SpotifyOverlay.load();
      this.spotX = cx;
      int w = this.spotRowsWidth();
      int y = this.y0 + 58;
      String[] rows = {"Show the song", "Only when a song starts", "Album cover", "Position", "Size", "Background", "Share my song (Astra+)", "Songs under nametags", "Discord status"};
      for (String r : rows) {
         this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.SPOT, cx, y, w, 14, r, null, null, () -> {
            switch (r) {
               case "Show the song" -> com.astra.SpotifyOverlay.enabled = !com.astra.SpotifyOverlay.enabled;
               case "Only when a song starts" -> com.astra.SpotifyOverlay.onlyOnStart = !com.astra.SpotifyOverlay.onlyOnStart;
               case "Album cover" -> com.astra.SpotifyOverlay.covers = !com.astra.SpotifyOverlay.covers;
               case "Share my song (Astra+)" -> com.astra.Extras.setShareSong(!com.astra.Extras.shareSong());
               case "Songs under nametags" -> com.astra.Extras.setShowSongs(!com.astra.Extras.showSongs());
               case "Discord status" -> com.astra.DiscordRpc.setEnabled(!com.astra.DiscordRpc.enabled());
               case "Position" -> com.astra.SpotifyOverlay.corner = this.spotStep(com.astra.SpotifyOverlay.corner, com.astra.SpotifyOverlay.CORNERS.length, cx + w);
               case "Background" -> {
                  int[] steps = com.astra.SpotifyOverlay.OPACITIES;
                  int at = 0;
                  for (int i = 0; i < steps.length; i++) {
                     if (steps[i] <= com.astra.SpotifyOverlay.opacity) {
                        at = i;
                     }
                  }

                  com.astra.SpotifyOverlay.opacity = steps[this.spotStep(at, steps.length, cx + w)];
               }
               default -> com.astra.SpotifyOverlay.size = this.spotStep(com.astra.SpotifyOverlay.size, com.astra.SpotifyOverlay.SIZES.length, cx + w);
            }

            com.astra.SpotifyOverlay.save();
         }));
         y += 15;
      }
   }

   /**
    * "‹ value ›" rows: a click left of the value's middle goes one step back, otherwise one forward
    * (it always went forward, so the size couldn't go down). right = the row's right edge.
    */
   private int spotStep(int at, int count, int right) {
      int back = this.lastClickX >= right - 90 && this.lastClickX < right - 22 ? -1 : 1;
      return Math.floorMod(at + back, count);
   }

   /** Rows on the left; the preview goes to their right when there's room, else under them. */
   private int spotRowsWidth() {
      int avail = this.x1 - 10 - this.spotX;
      return avail >= 220 + 16 + com.astra.SpotifyOverlay.W ? Math.min(260, avail - 16 - com.astra.SpotifyOverlay.W) : Math.min(300, avail);
   }

   private void renderSpotifyPage(GuiGraphics ctx, int mx, int my) {
      int x = this.spotX;
      int w = this.spotRowsWidth();
      ctx.fill(x, this.y0 + 40, x + 2, this.y0 + 50, com.astra.MenuTheme.accent());
      ctx.drawString(this.font, Component.literal("SPOTIFY").withStyle(ChatFormatting.BOLD), x + 7, this.y0 + 41, -1, false);
      ctx.fill(x, this.y0 + 53, x + w, this.y0 + 54, com.astra.MenuTheme.faint());
      int lastY = this.y0 + 58;
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind != AstraScreen.Kind.SPOT) {
            continue;
         }

         boolean hover = b.contains(mx, my);
         if (hover) {
            round(ctx, b.x - 3, b.y - 1, b.w + 6, b.h + 2, com.astra.MenuTheme.faint());
         }

         ctx.drawString(this.font, b.label, b.x, b.y + 3, b.label.startsWith("Show") ? -1 : com.astra.MenuTheme.text(), false);
         int rx = b.x + b.w;
         Boolean on = switch (b.label) {
            case "Show the song" -> com.astra.SpotifyOverlay.enabled;
            case "Only when a song starts" -> com.astra.SpotifyOverlay.onlyOnStart;
            case "Album cover" -> com.astra.SpotifyOverlay.covers;
            case "Share my song (Astra+)" -> com.astra.Extras.shareSong();
            case "Songs under nametags" -> com.astra.Extras.showSongs();
            case "Discord status" -> com.astra.DiscordRpc.enabled();
            default -> null;
         };
         if (on != null) {
            // A small pill switch: filled accent with the knob on the right when on.
            int sx = rx - 22;
            int sy = b.y + 3;
            round(ctx, sx, sy, 22, 9, on ? com.astra.MenuTheme.accent() : 0x50FFFFFF);
            ctx.fill(on ? sx + 14 : sx + 2, sy + 2, on ? sx + 20 : sx + 8, sy + 7, on ? 0xFFFFFFFF : 0xFF2A2A30);
         } else {
            String v = b.label.equals("Position")
               ? com.astra.SpotifyOverlay.CORNERS[com.astra.SpotifyOverlay.corner]
               : b.label.equals("Background") ? com.astra.SpotifyOverlay.opacity + "%"
               : Math.round(com.astra.SpotifyOverlay.SIZES[com.astra.SpotifyOverlay.size] * 100) + "%";
            String text = "‹ " + v + " ›";
            ctx.drawString(this.font, text, rx - this.font.width(text), b.y + 3, hover ? -1 : com.astra.MenuTheme.subtext(), false);
         }

         lastY = b.y + b.h;
      }

      boolean beside = x + w + 16 + com.astra.SpotifyOverlay.W <= this.x1 - 10;
      int px = beside ? x + w + 16 : x;
      int py = beside ? this.y0 + 58 : lastY + 6;
      x = px;
      com.astra.SpotifyWatcher.Track t = com.astra.SpotifyWatcher.track();
      if (t != null) {
         com.astra.SpotifyOverlay.drawCard(ctx, px, py, t.title(), t.artist(), com.astra.SpotifyWatcher.positionSeconds(), t.lengthSeconds(), t.playing(), com.astra.SpotifyOverlay.cover());
      } else {
         com.astra.SpotifyOverlay.drawCard(ctx, px, py, "Nothing's New", "Rio Romeo", 131, 211, true, null);
      }

      String note = !com.astra.SpotifyWatcher.supported()
         ? "Windows only"
         : t == null ? (com.astra.SpotifyOverlay.enabled ? "Preview — play something in Spotify" : "Preview — switch \"Show the song\" on") : "Live from Spotify";
      boolean room = py + com.astra.SpotifyOverlay.H + 26 < this.y1 - 30;
      if (!room && !beside) {
         return;
      }

      ctx.drawString(this.font, note, x, py + com.astra.SpotifyOverlay.H + 6, com.astra.MenuTheme.subtext(), false);
      if (com.astra.SpotifyOverlay.covers) {
         ctx.drawString(this.font, "Covers: iTunes search", x, py + com.astra.SpotifyOverlay.H + 17, 0xFF7A7590, false);
      }
   }

   private void initVipPage(int cx) {
      int y = this.y0 + 104;
      String label = com.astra.Vip.active() ? "Redeem another key" : "Paste key from clipboard & redeem";
      int bw = this.font.width(Component.literal(label).withStyle(ChatFormatting.BOLD)) + 20;
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.PRIMARY, cx, y, bw, 20, label, null, null, this::redeemVip));
      String rescan = "Rescan my packs";
      int rw = this.font.width(rescan) + 16;
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, cx + bw + 6, y + 2, rw, 16, rescan, null, null, () -> {
         com.astra.Vip.refresh();
         com.astra.VariantRegistry.invalidate();
         countPacks(true);
         this.vipMessage = "§aPacks scanned again";
      }));
      // How to get Astra+: a key from our Discord.
      String buy = "How to get Astra+";
      int buyW = this.font.width(buy) + 16;
      this.buttons.add(new AstraScreen.Btn(AstraScreen.Kind.BUTTON, cx + bw + 6 + rw + 6, y + 2, buyW, 16, buy, null, null, this::howToGetPlus));
      countPacks(false);
   }

   private void howToGetPlus() {
      this.minecraft.keyboardHandler.setClipboard("https://" + com.astra.Plus.DISCORD);
      this.vipMessage = "\u00a7e" + com.astra.Plus.PITCH + " \u00a77(link copied)";
   }

   /** How many packs the VIP scan finds in the resourcepacks folder (counted in the background). */
   private static volatile int packCount = -1;

   private static void countPacks(boolean again) {
      if (packCount >= 0 && !again || packCount == -2) {
         return;
      }

      packCount = -2;
      Thread t = new Thread(() -> packCount = com.astra.ExternalPack.scan(net.minecraft.client.Minecraft.getInstance().getResourcePackDirectory()).size(), "Astra pack count");
      t.setDaemon(true);
      t.start();
   }

   private void redeemVip() {
      String clip = this.minecraft.keyboardHandler.getClipboard().trim();
      if (!clip.toUpperCase().startsWith("ASTRA-") && !clip.toUpperCase().startsWith("ASTRA-")) {
         this.vipMessage = "§cCopy your key first (it starts with ASTRA- or ASTRA-), then click again";
         return;
      }

      this.vipMessage = "§7Checking the key...";
      com.astra.Vip.redeem(clip).whenComplete((err, ex) -> this.minecraft.execute(() -> {
         if (err == null && ex == null) {
            this.vipMessage = "§a✔ Astra+ unlocked! Cosmetics, emotes and the theme are yours";
            this.variants = VariantRegistry.get();
         } else {
            this.vipMessage = "§c" + (err != null ? err : "something went wrong");
         }

         if (this.minecraft.screen == this) {
            this.rebuildWidgets();
         }
      }));
   }

   private void renderVipPage(GuiGraphics ctx) {
      int x = this.buttons.stream().filter(b -> b.kind == AstraScreen.Kind.PRIMARY && b.y == this.y0 + 104).mapToInt(b -> b.x).findFirst().orElse(this.x0 + 140);
      boolean vip = com.astra.Vip.active();
      String ends = com.astra.Vip.until() == 0L
         ? ""
         : " until " + java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy").format(java.time.LocalDate.ofInstant(java.time.Instant.ofEpochSecond(com.astra.Vip.until()), java.time.ZoneId.systemDefault()));
      Component head = vip
         ? Component.literal("★ Astra+ active" + ends).setStyle(Style.EMPTY.withColor(16766720).withBold(true))
         : Component.literal("No Astra+ yet").withStyle(ChatFormatting.BOLD);
      Gui.push(ctx);
      Gui.translate(ctx, x, this.y0 + 42);
      Gui.scale(ctx, 2.0F, 2.0F);
      ctx.drawString(this.font, head, 0, 0, -1, false);
      Gui.pop(ctx);
      ctx.drawString(this.font, "Every style in Looks is free for everyone, also from your packs.", x, this.y0 + 66, com.astra.MenuTheme.text(), false);
      ctx.drawString(this.font, "Astra+ unlocks cosmetics, emotes and the theme.", x, this.y0 + 77, com.astra.MenuTheme.text(), false);
      ctx.drawString(this.font, "A key works once and stays with this Minecraft account.", x, this.y0 + 88, com.astra.MenuTheme.subtext(), false);
      if (!this.vipMessage.isEmpty()) {
         ctx.drawString(this.font, this.vipMessage, x, this.y0 + 132, -1, false);
      }

      // What the VIP scan sees, so a missing pack is easy to explain.
      String folder = net.minecraft.client.Minecraft.getInstance().getResourcePackDirectory().toString();
      String found = packCount < 0 ? "counting packs…" : packCount + " packs found there (sub-folders and switched-off packs count too)";
      ctx.drawString(this.font, "Your resourcepacks folder:", x, this.y0 + 150, com.astra.MenuTheme.subtext(), false);
      ctx.drawString(this.font, this.font.plainSubstrByWidth(folder, this.x1 - 10 - x), x, this.y0 + 161, com.astra.MenuTheme.text(), false);
      ctx.drawString(this.font, found, x, this.y0 + 172, 0xFF7CE38B, false);
   }

   private void renderHeader(GuiGraphics ctx, double time) {
      int lx = this.x0 + 68;
      ctx.renderItem(new ItemStack(this.section.icon()), lx, this.y0 + 10);
      Component title = Component.literal(this.section.label).withStyle(ChatFormatting.BOLD);
      int tx = lx + 22 + this.font.width(title);
      ctx.drawString(this.font, title, lx + 22, this.y0 + 10, -1, false);
      ctx.drawString(
         this.font, this.group.isEffects() ? "Changes apply instantly" : "Pick a look, then press Apply", lx + 22, this.y0 + 20, com.astra.MenuTheme.subtext(), false
      );
      Component right = this.status;
      if (right.getString().isEmpty()) {
         int n = this.unsavedChanges();
         right = n == 0
            ? Component.literal("✔ Everything applied").setStyle(Style.EMPTY.withColor(7332768))
            : Component.literal(n + " change" + (n == 1 ? "" : "s") + " not applied yet").setStyle(Style.EMPTY.withColor(16762967));
      }

      int maxW = this.x1 - 8 - (tx + 12);
      FormattedCharSequence fitted = Language.getInstance().getVisualOrder(this.font.substrByWidth(right, Math.max(20, maxW)));
      ctx.drawString(this.font, fitted, this.x1 - 8 - this.font.width(fitted), this.y0 + 9, -1, false);
      ctx.fill(this.x0 + 6, this.y0 + 32, this.x1 - 6, this.y0 + 33, com.astra.MenuTheme.cardHover());
   }

   /** The second row: the open section's pages. */
   private void renderSidebar(GuiGraphics ctx, int mx, int my, double time) {
      AstraScreen.Btn hovered = null;
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.TAB) {
            boolean sel = b.group == this.group;
            boolean hover = b.contains(mx, my);
            if (sel) {
               round(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.edge());
               outline(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.edgeStrong());
            } else if (hover) {
               round(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.faint());
            }

            boolean label = b.w >= 24 + this.font.width(b.label);
            int ix = label ? b.x + 3 : b.x + (b.w - 16) / 2;
            int iy = b.y + 1;
            ctx.renderItem(new ItemStack(b.group.icon()), ix, iy);
            if (label) {
               ctx.drawString(this.font, b.label, b.x + 21, b.y + 5, sel || hover ? -1 : com.astra.MenuTheme.text(), false);
            } else if (hover) {
               hovered = b;
            }

            if (this.groupChanged(b.group)) {
               ctx.fill(ix + 13, iy - 1, ix + 17, iy + 3, -15922667);
               ctx.fill(ix + 14, iy, ix + 16, iy + 2, accent(time * 0.2 + 0.3));
            }
         }
      }

      if (hovered != null) {
         ctx.setComponentTooltipForNextFrame(this.font, List.of(Component.literal(hovered.label)), mx, my);
      }
   }

   private void renderPieces(GuiGraphics ctx, int mx, int my, double time) {
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.PIECE) {
            boolean sel = b.piece == this.current;
            boolean hover = b.contains(mx, my);
            if (sel) {
               ctx.fillGradient(b.x + 1, b.y, b.x + b.w - 1, b.y + b.h, withAlpha(accent(time * 0.15), 112), withAlpha(accent(time * 0.15 + 0.3), 112));
               outline(ctx, b.x, b.y, b.w, b.h, accent(time * 0.15));
            } else {
               round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
               outline(ctx, b.x, b.y, b.w, b.h, hover ? withAlpha(com.astra.MenuTheme.accent2(), 170) : com.astra.MenuTheme.cardHover());
            }

            Item item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(b.piece.iconItemId()));
            ctx.renderItem(new ItemStack(item), b.x + 3, b.y + 1);
            ctx.drawString(this.font, b.label, b.x + 21, b.y + 5, sel ? -1 : com.astra.MenuTheme.text(), sel);
            if (this.customized(b.piece)) {
               ctx.fill(b.x + b.w - 6, b.y + 8, b.x + b.w - 3, b.y + 11, -37931);
            }

            if (hover && b.label.isEmpty()) {
               ctx.setTooltipForNextFrame(this.font, Component.literal(b.piece.displayName), mx, my);
            }
         }
      }
   }

   private void renderHeadline(GuiGraphics ctx, double time) {
      Variant selected = VariantRegistry.find(this.currentList(), this.pending.getOrDefault(this.current, "vanilla"));
      String piece = this.current.material() == null ? this.current.displayName : (this.diamond ? "Diamond " : "Netherite ") + this.current.displayName;
      String name = this.group.categories().size() > 1 ? this.group.displayName + " › " + piece : this.group.displayName;
      int room = this.buttons
            .stream()
            .filter(
               b -> (b.kind == AstraScreen.Kind.TOGGLE || b.kind == AstraScreen.Kind.PENCIL || b.kind == AstraScreen.Kind.MATERIAL)
                  && b.y <= this.headlineY + 8
                  && b.y + b.h >= this.headlineY
            )
            .mapToInt(AstraScreen.Btn::x)
            .min()
            .orElse(this.x1 - 8)
         - 6
         - this.gridX;
      Component head = null;

      for (String sep : new String[]{"   ·  selected: ", " · ", null}) {
         Component t = Component.literal(name).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
         if (sep != null) {
            t = ((MutableComponent)t)
               .append(Component.literal(sep).setStyle(Style.EMPTY.withBold(false).withColor(6972288)))
               .append(
                  Component.literal(selected != null ? selected.name : "Vanilla")
                     .setStyle(Style.EMPTY.withBold(false).withColor(accent(time * 0.15) & 16777215))
               );
         }

         head = t;
         if (this.font.width(t) <= room) {
            break;
         }
      }

      ctx.drawString(
         this.font, Language.getInstance().getVisualOrder(this.font.substrByWidth(head, Math.max(20, room))), this.gridX, this.headlineY, -1, true
      );
   }

   private int editColor() {
      return this.editingDisabled ? this.disabledShieldColor : this.shieldColor;
   }

   private void setEditColor(int c) {
      if (this.editingDisabled) {
         this.disabledShieldColor = c;
      } else {
         this.shieldColor = c;
      }
   }

   private int[][] shieldTabs() {
      int a = this.font.width("Shield Colour") + 24;
      int b = this.font.width(this.disabledLabel()) + 24;
      return new int[][]{{this.pkX + 4, a}, {this.pkX + 4 + a + 3, b}};
   }

   /** "No block animation" switch, right in the picker's tab row. */
   private int[] animToggle() {
      int w = this.font.width(this.animLabel()) + 10;
      return new int[]{this.pkX + this.pkW - 4 - w, w};
   }

   private String animLabel() {
      return "Block anim: " + (com.astra.Effects.noShieldAnimation ? "Off" : "On");
   }

   private String disabledLabel() {
      int room = this.pkW - 8 - (this.font.width("Shield Colour") + 24) - 3 - (this.font.width("Block anim: Off") + 14);
      return this.font.width("Disabled Shield Colour") + 24 <= room ? "Disabled Shield Colour" : "Disabled";
   }

   private void renderShieldColor(GuiGraphics ctx, int mx, int my, double time) {
      round(ctx, this.pkX, this.pkY, this.pkW, this.pkH, -15593702);
      outline(ctx, this.pkX, this.pkY, this.pkW, this.pkH, com.astra.MenuTheme.cardHover());
      int[][] tabs = this.shieldTabs();
      String[] labels = new String[]{"Shield Colour", this.disabledLabel()};
      int[] colors = new int[]{this.shieldColor < 0 ? 8743230 : this.shieldColor, this.disabledShieldColor};

      for (int i = 0; i < 2; i++) {
         int tx = tabs[i][0];
         int tw = tabs[i][1];
         boolean sel = i == 1 == this.editingDisabled;
         boolean hov = mx >= tx && mx < tx + tw && my >= this.pkY + 3 && my < this.pkY + 18;
         if (sel) {
            ctx.fillGradient(tx + 1, this.pkY + 3, tx + tw - 1, this.pkY + 18, withAlpha(accent(time * 0.15), 144), withAlpha(accent(time * 0.15 + 0.3), 96));
            outline(ctx, tx, this.pkY + 3, tw, 15, accent(time * 0.15));
         } else {
            round(ctx, tx, this.pkY + 3, tw, 15, hov ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
            outline(ctx, tx, this.pkY + 3, tw, 15, hov ? withAlpha(com.astra.MenuTheme.accent2(), 170) : com.astra.MenuTheme.cardHover());
         }

         if (colors[i] >= 0) {
            round(ctx, tx + 4, this.pkY + 6, 11, 9, 0xFF000000 | colors[i]);
         } else {
            ctx.fill(tx + 4, this.pkY + 6, tx + 15, this.pkY + 15, -14015434);
            ctx.fill(tx + 5, this.pkY + 10, tx + 14, this.pkY + 11, -7502429);
         }

         outline(ctx, tx + 4, this.pkY + 6, 11, 9, -1056964609);
         ctx.drawString(this.font, labels[i], tx + 19, this.pkY + 7, sel ? -1 : com.astra.MenuTheme.text(), sel);
         if (hov && i == 1) {
            ctx.setComponentTooltipForNextFrame(
               this.font,
               List.of(
                  Component.literal("Disabled Shield Colour").withStyle(ChatFormatting.BOLD),
                  Component.literal("Shields turn this colour while disabled (hit by an axe),").withStyle(ChatFormatting.GRAY),
                  Component.literal("yours and your opponents', then change back").withStyle(ChatFormatting.GRAY)
               ),
               mx,
               my
            );
         }
      }

      int[] at = this.animToggle();
      boolean animHover = mx >= at[0] && mx < at[0] + at[1] && my >= this.pkY + 3 && my < this.pkY + 18;
      round(ctx, at[0], this.pkY + 3, at[1], 15, com.astra.Effects.noShieldAnimation ? withAlpha(com.astra.MenuTheme.accent2(), 112) : (animHover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card()));
      outline(ctx, at[0], this.pkY + 3, at[1], 15, animHover ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
      ctx.drawString(this.font, this.animLabel(), at[0] + 5, this.pkY + 7, -1, false);
      if (animHover) {
         ctx.setTooltipForNextFrame(this.font, Component.literal("Off: your shield stays where it is while you block"), mx, my);
      }

      int current = this.editColor();
      boolean defHover = mx >= this.defX && mx < this.defX + 40 && my >= this.defY && my < this.defY + 13;
      round(ctx, this.defX, this.defY, 40, 13, current < 0 ? withAlpha(com.astra.MenuTheme.accent2(), 112) : (defHover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card()));
      outline(ctx, this.defX, this.defY, 40, 13, defHover ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
      ctx.drawString(this.font, "Default", this.defX + (40 - this.font.width("Default")) / 2, this.defY + 3, -1, false);
      if (defHover) {
         ctx.setTooltipForNextFrame(this.font, Component.literal(this.editingDisabled ? "No colour change when disabled" : "Normal shield colour"), mx, my);
      }

      for (int i = 0; i < this.svW; i++) {
         int top = 0xFF000000 | hsv(this.hue, (float)i / (this.svW - 1), 1.0F);
         ctx.fillGradient(this.svX + i, this.svY, this.svX + i + 1, this.svY + this.svH, top, -16777216);
      }

      outline(ctx, this.svX - 1, this.svY - 1, this.svW + 2, this.svH + 2, com.astra.MenuTheme.cardHover());
      if (current >= 0) {
         int cx = this.svX + Math.round(this.sat * (this.svW - 1));
         int cy = this.svY + Math.round((1.0F - this.val) * (this.svH - 1));
         outline(ctx, cx - 3, cy - 3, 7, 7, -16777216);
         outline(ctx, cx - 2, cy - 2, 5, 5, -1);
      }

      for (int i = 0; i < this.svW; i++) {
         ctx.fill(this.svX + i, this.hueY, this.svX + i + 1, this.hueY + 6, 0xFF000000 | hsv((float)i / (this.svW - 1), 1.0F, 1.0F));
      }

      int hxk = this.svX + Math.round(this.hue * (this.svW - 1));
      round(ctx, hxk - 2, this.hueY - 2, 5, 10, -1);
      ctx.fill(hxk - 1, this.hueY - 1, hxk + 2, this.hueY + 7, 0xFF000000 | hsv(this.hue, 1.0F, 1.0F));

      for (int i = 0; i < PRESETS.length; i++) {
         int px = this.svX + i * 15;
         if (px + 12 > this.defX - 4) {
            break;
         }

         boolean sel = PRESETS[i] == current;
         boolean hov = mx >= px && mx < px + 12 && my >= this.presetY && my < this.presetY + 12;
         round(ctx, px, this.presetY, 12, 12, 0xFF000000 | PRESETS[i]);
         outline(ctx, px, this.presetY, 12, 12, sel ? -1 : (hov ? accent(time * 0.2) : com.astra.MenuTheme.edgeSoft()));
      }
   }

   private boolean pickerClick(double mx, double my) {
      if (this.group != Group.SHIELDS) {
         return false;
      }

      int[][] tabs = this.shieldTabs();

      for (int i = 0; i < 2; i++) {
         if (mx >= tabs[i][0] && mx < tabs[i][0] + tabs[i][1] && my >= this.pkY + 3 && my < this.pkY + 18) {
            this.editingDisabled = i == 1;
            if (this.editColor() >= 0) {
               this.setHsvFrom(this.editColor());
            }

            return true;
         }
      }

      int[] at = this.animToggle();
      if (mx >= at[0] && mx < at[0] + at[1] && my >= this.pkY + 3 && my < this.pkY + 18) {
         com.astra.Effects.noShieldAnimation = !com.astra.Effects.noShieldAnimation;
         com.astra.Effects.save();
         return true;
      }

      if (mx >= this.defX && mx < this.defX + 40 && my >= this.defY && my < this.defY + 13) {
         this.setEditColor(-1);
         return true;
      }

      if (mx >= this.svX && mx < this.svX + this.svW && my >= this.svY && my < this.svY + this.svH) {
         this.drag = 1;
         this.pickerDrag(mx, my);
         return true;
      }

      if (mx >= this.svX && mx < this.svX + this.svW && my >= this.hueY - 2 && my < this.hueY + 8) {
         this.drag = 2;
         this.pickerDrag(mx, my);
         return true;
      }

      for (int i = 0; i < PRESETS.length; i++) {
         int px = this.svX + i * 15;
         if (px + 12 > this.defX - 4) {
            break;
         }

         if (mx >= px && mx < px + 12 && my >= this.presetY && my < this.presetY + 12) {
            this.setEditColor(PRESETS[i]);
            this.setHsvFrom(PRESETS[i]);
            return true;
         }
      }

      return false;
   }

   private void pickerDrag(double mx, double my) {
      if (this.drag == 1) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - this.svY) / (this.svH - 1)));
      } else {
         if (this.drag != 2) {
            return;
         }

         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
      }

      this.setEditColor(hsv(this.hue, this.sat, this.val));
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.previewDragging) {
         this.previewInputForTest(0.0, dx);
         return true;
      }

      if (this.shell != null && this.shell.drag(click.x(), click.y())) {
         return true;
      } else if (this.colourPopup != null && this.colourPopup.dragging()) {
         this.colourPopup.move(click.x(), click.y());
         return true;
      } else if (this.drag == 3) {
         this.cobwebSlide(click.x());
         return true;
      } else if (this.drag == 5) {
         this.totemSlide(click.x());
         return true;
      } else if (this.drag == 6) {
         this.coreSlide(click.x());
         return true;
      } else if (this.drag != 0) {
         this.pickerDrag(click.x(), click.y());
         return true;
      } else {
         if (this.panel() != null && this.panel().drag(click.x(), click.y())) {
            return true;
         }

         return this.group.isEffects() && this.effects.drag(click.x(), click.y()) ? true : super.onDrag(click, dx, dy);
      }
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      this.previewDragging = false;
      if (this.drag == 6) {
         com.astra.Effects.save();
      }
      this.drag = 0;
      if (this.shell != null) {
         this.shell.release();
      }
      this.effects.release();
      if (this.panel() != null) {
         this.panel().release();
      }
      if (this.colourPopup != null && this.colourPopup.dragging()) {
         this.colourPopup.release();
         String now = this.pending.getOrDefault(this.current, "");
         Variant.RecolourVariant rv = now.startsWith("recolour:") ? Variant.RecolourVariant.of(now) : null;
         if (rv != null) {
            this.customPreviews.put(this.current, rv.color);
         }
      }

      return super.onRelease(click);
   }

   private void totemSlide(double mx) {
      int v = (int)Math.round(Math.max(0.0, Math.min(1.0, (mx - this.cwX) / this.cwW)) * 18.0) * 5;
      this.pending.put(Category.TOTEM_SIZE, v == 0 ? "vanilla" : "size:pct:" + v);
   }

   private void cobwebSlide(double mx) {
      int v = (int)Math.round(Math.max(0.0, Math.min(1.0, (mx - this.cwX) / this.cwW)) * 100.0);
      this.cobwebOpacity = v >= 97 ? 100 : v;
   }

   private static int brighten(int rgb) {
      float k = 1.275F;
      int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * k));
      int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * k));
      int b = Math.min(255, Math.round((rgb & 0xFF) * k));
      return r << 16 | g << 8 | b;
   }

   private static int hsv(float h, float s, float v) {
      float hh = h % 1.0F * 6.0F;
      int i = (int)Math.floor(hh);
      float f = hh - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (i) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   private void setHsvFrom(int rgb) {
      float r = (rgb >> 16 & 0xFF) / 255.0F;
      float g = (rgb >> 8 & 0xFF) / 255.0F;
      float b = (rgb & 0xFF) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float d = max - min;
      float h;
      if (d == 0.0F) {
         h = this.hue;
      } else if (max == r) {
         h = (g - b) / d % 6.0F / 6.0F;
      } else if (max == g) {
         h = ((b - r) / d + 2.0F) / 6.0F;
      } else {
         h = ((r - g) / d + 4.0F) / 6.0F;
      }

      this.hue = h < 0.0F ? h + 1.0F : h;
      this.sat = max == 0.0F ? 0.0F : d / max;
      this.val = max;
   }

   private void renderToggles(GuiGraphics ctx, int mx, int my, double time) {
      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.PENCIL) {
            boolean hover = b.contains(mx, my);
            if (hover) {
               ctx.fillGradient(b.x, b.y, b.x + b.w, b.y + b.h, withAlpha(accent(time * 0.3), 192), withAlpha(accent(time * 0.3 + 0.3), 192));
            } else {
               round(ctx, b.x, b.y, b.w, b.h, com.astra.MenuTheme.card());
            }

            outline(ctx, b.x, b.y, b.w, b.h, hover ? -1 : withAlpha(accent(time * 0.2), 192));
            drawPencil(ctx, b.x + 4, b.y + 2, hover ? -1 : -14249);
            if (hover) {
               ctx.setComponentTooltipForNextFrame(
                  this.font,
                  List.of(
                     Component.literal("Draw your own").withStyle(ChatFormatting.LIGHT_PURPLE),
                     Component.literal("or drop a screenshot on this window to copy its colours").withStyle(ChatFormatting.GRAY)
                  ),
                  mx,
                  my
               );
            }
         }
      }

      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.MATERIAL) {
            boolean isDiamond = b.label.equals("Diamond");
            boolean sel = isDiamond == this.diamond;
            boolean hover = b.contains(mx, my);
            int base = isDiamond ? -12590888 : -9741714;
            if (sel) {
               ctx.fillGradient(b.x, b.y, b.x + b.w, b.y + b.h, withAlpha(base, 192), withAlpha(base, 96));
               outline(ctx, b.x, b.y, b.w, b.h, isDiamond ? -6291464 : -4610116);
            } else {
               round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
               outline(ctx, b.x, b.y, b.w, b.h, hover ? withAlpha(base, 255) : com.astra.MenuTheme.cardHover());
            }

            ItemStack icon = new ItemStack(isDiamond ? Items.DIAMOND : Items.NETHERITE_INGOT);
            ctx.renderItem(icon, b.x + 3, b.y + 1);
            ctx.drawString(this.font, b.label, b.x + 21, b.y + 5, sel ? -1 : com.astra.MenuTheme.text(), sel);
         }
      }

      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.TOGGLE) {
            boolean on = this.shownOn(this.toggleFor(b));
            boolean hover = b.contains(mx, my);
            ctx.drawString(this.font, b.label, b.x, b.y + 3, hover ? -1 : com.astra.MenuTheme.text(), true);
            int sx = b.x + b.w - 30;
            int sy = b.y + 1;
            if (on) {
               ctx.fillGradient(sx + 1, sy, sx + 29, sy + 12, accent(time * 0.2), accent(time * 0.2 + 0.3));
               ctx.fillGradient(sx, sy + 1, sx + 30, sy + 11, accent(time * 0.2), accent(time * 0.2 + 0.3));
            } else {
               round(ctx, sx, sy, 30, 12, -14015434);
            }

            outline(ctx, sx, sy, 30, 12, hover ? -1 : (on ? withAlpha(16777215, 128) : com.astra.MenuTheme.cardHover()));
            int knob = on ? sx + 19 : sx + 2;
            round(ctx, knob, sy + 2, 9, 8, -1);
            ctx.drawString(this.font, on ? "ON" : "OFF", on ? sx + 4 : sx + 12, sy + 2, on ? -1 : com.astra.MenuTheme.subtext(), false);
         }
      }
   }

   private Variant renderGrid(GuiGraphics ctx, int mouseX, int mouseY, double time) {
      String selectedId = this.pending.getOrDefault(this.current, "vanilla");
      String appliedId = AstraConfig.get(this.current);
      Variant hovered = null;
      List<Variant> list = this.currentList();
      ctx.enableScissor(this.gridX - 2, this.gridY - 2, this.gridX + this.gridW + 2, this.gridY + this.gridH + 2);
      // Smooth scrolling: the cards glide; clicks use the same drawn place (gridDrawn).
      this.gridDrawn = this.gridGlide.follow((int)this.scroll);

      for (int i = 0; i < list.size(); i++) {
         Variant v = list.get(i);
         int x = this.gridX + i % this.cols * 63;
         int y = this.gridY + i / this.cols * 77 - this.gridDrawn;
         if (y + 72 >= this.gridY - 2 && y <= this.gridY + this.gridH + 2) {
            boolean custom = v instanceof Variant.RecolourVariant;
            boolean grad = v instanceof Variant.GuiGradientVariant;
            boolean isSel = custom ? selectedId.startsWith("recolour:") : (grad ? selectedId.startsWith("guigrad:") : v.id.equals(selectedId));
            boolean hover = mouseX >= x && mouseX < x + 58 && mouseY >= y && mouseY < y + 72 && mouseY >= this.gridY && mouseY <= this.gridY + this.gridH;
            if (hover) {
               hovered = v;
               y--;
            }

            if (hover || isSel) {
               // Only the card under the mouse and the picked one get a shadow: 9 draws less per card.
               com.astra.MenuTheme.shadow(ctx, x, y, 58, 72, 7, 5, 70);
            }
            round(ctx, x, y, 58, 72, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
            if (isSel) {
               int glow = accent(time * 0.25 + i * 0.04);
               outline(ctx, x - 1, y - 1, 60, 74, withAlpha(glow, 128));
               outline(ctx, x, y, 58, 72, glow);
            } else {
               outline(ctx, x, y, 58, 72, hover ? withAlpha(com.astra.MenuTheme.accent2(), 176) : com.astra.MenuTheme.cardHover());
            }

            int px = x + 9;
            int py = y + 6;
            if (com.astra.MenuTheme.fpsCheck) {
               int wl = com.astra.StyleWeight.of(this.current, v);
               if (wl >= 0) {
                  int dc = com.astra.StyleWeight.colour(wl);
                  ctx.fill(x + 52, y + 3, x + 55, y + 6, dc);
                  if (hover && mouseX >= x + 46 && mouseY <= y + 12) {
                     ctx.setTooltipForNextFrame(this.font, net.minecraft.network.chat.Component.literal(com.astra.StyleWeight.label(wl)), mouseX, mouseY);
                  }
               }
            }
            Variant shown = grad && isSel && Variant.GuiGradientVariant.of(selectedId) != null ? Variant.GuiGradientVariant.of(selectedId) : v;
            // Sky styles Astra tints itself have no sky files of their own: the live preview found none and showed
            // "images missing" on every card. Those cards show their tinted picture (SkyTint.preview) instead.
            boolean tintedSky = this.current == Category.SKY && !v.isVanilla() && !(v instanceof Variant.PackVariant);
            // The Custom card is drawn live too (in the picked colour), framed like its neighbours: as a flat picture
            // it showed raw sheets (elytra), a sliver (fire's first frame) or one sprite (hearts).
            Variant live = custom ? new Variant.RecolourVariant(this.customCardColour()) : v;
            com.astra.looks.StylePreviews.Kind lookKind = grad || tintedSky || v instanceof Variant.SizeVariant
               ? null
               : com.astra.looks.StylePreviews.of(this.current);
            // The finished picture is only made for cards without a live preview (it was made, and uploaded, for
            // every card before, and never drawn).
            AstraScreen.Preview p = v instanceof Variant.SizeVariant || lookKind != null || tintedSky
               ? null
               : this.preview(custom ? new Variant.RecolourVariant(this.customCardColour()) : shown);
            float cardTime = (float)time + i * 0.37F;
            float cardHover = hover ? 1.0F : 0.0F;
            // The card preview stage every style and cosmetic card shares (docs/previews.md); a live preview
            // brings its own light (none behind HUD styles), the others get it here.
            com.astra.studio.preview.CardPreview.stage(ctx, px - 2, py - 2, 44, 44, cardHover, isSel, com.astra.MenuTheme.accent(), lookKind == null);
            if (lookKind != null) {
               // The live look preview: drawn straight from the style's own textures, animated.
               com.astra.looks.StylePreviews.draw(ctx, lookKind, com.astra.looks.PreviewTextures.key(this.current, live), px - 2, py - 2, 44, 44,
                  cardTime, cardHover);
            } else if (tintedSky) {
               // the vanilla sky card in the style's colours (the flat 48 px tint sample was one plain colour)
               com.astra.looks.StylePreviews.skyTinted(ctx, com.astra.SkyTint.opFor(custom ? live : v), px - 2, py - 2, 44, 44);
            } else if (this.current == Category.END_CRYSTAL && !custom && !grad
               && ((hover || isSel) ? CrystalPreview.draw(ctx, v, px + 20, py + 18, 40, time + i * 0.7) : CrystalPreview.drawStill(ctx, v, px + 20, py + 18, 40))) {
               // The card under the mouse and the picked one show the real 3D crystal, spinning like
               // in the world; the rest the same crystal as a still picture (much cheaper).
            } else if (v instanceof Variant.SizeVariant size) {
               float s = 2.5F * size.previewScale;
               Gui.push(ctx);
               Gui.translate(ctx, px + 20.0F - 8.0F * s, py + 40 - 16.0F * s - 2.0F);
               Gui.scale(ctx, s, s);
               ctx.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
               Gui.pop(ctx);
            } else if (p == LOADING) {
               for (int d = 0; d < 3; d++) {
                  boolean lit = (int)(time * 3.0) % 3 == d;
                  ctx.fill(px + 20 - 7 + d * 6, py + 20 - 1, px + 20 - 5 + d * 6, py + 20 + 1, lit ? -1056964609 : com.astra.MenuTheme.cardHover());
               }
            } else if (isSel && this.animatedCard(v) != null) {
               Object[] a = this.animatedCard(v);
               int[][] frames = (int[][])a[1];
               int w = (Integer)a[2];
               int h = (Integer)a[3];
               int[] fpx = frames[(int)(time * 20.0 / Animations.frameTime(((Animations.Anim)a[0]).speed())) % frames.length];
               int s = Math.max(1, 40 / Math.max(w, h));
               int ox = px + (40 - w * s) / 2;
               int oy = py + (40 - h * s) / 2;

               for (int yy = 0; yy < h; yy++) {
                  for (int xx = 0; xx < w; xx++) {
                     int col = fpx[yy * w + xx];
                     if (col >>> 24 != 0) {
                        ctx.fill(ox + xx * s, oy + yy * s, ox + xx * s + s, oy + yy * s + s, col);
                     }
                  }
               }
            } else if (p != null) {
               int tint = -1;
               if (this.current == Category.COBWEB) {
                  tint = Math.max(32, this.cobwebOpacity * 255 / 100) << 24 | 16777215;
               }

               if (this.current == Category.SHIELD) {
                  if (this.shieldColor >= 0) {
                     tint = 0xFF000000 | brighten(this.shieldColor);
                  } else if (v instanceof Variant.PackVariant) {
                     tint = 0xFF000000 | brighten(8743230);
                  }
               }

               // A finished picture (recoloured / drawn styles): framed like a live preview (docs/previews.md).
               com.astra.studio.preview.CardPreview.picture(ctx, p.id, p.w, p.h, px - 2, py - 2, 44, 44, tint, cardTime, cardHover);
            } else {
               ctx.drawCenteredString(this.font, "?", px + 20, py + 20 - 4, com.astra.MenuTheme.subtext());
            }

            PreviewMotion.glass(ctx, x, y, x + 58, y + 72, hover);
            boolean isSize = v instanceof Variant.SizeVariant;
            if (isSize) {
               String size = v.name.substring(0, v.name.lastIndexOf(32));
               ctx.drawCenteredString(this.font, size, x + 29, y + 50, -1);
               ctx.drawCenteredString(this.font, "Totem", x + 29, y + 61, -37931);
               if (v.id.equals(appliedId)) {
                  round(ctx, x + 58 - 12, y + 2, 10, 10, -14505888);
                  ctx.drawString(this.font, "✔", x + 58 - 10, y + 3, -1, false);
               }
            } else {
               ctx.drawCenteredString(this.font, this.font.plainSubstrByWidth(v.name, 54), x + 29, y + 50, -1);
               boolean yours = v instanceof Variant.PackVariant pv && pv.pack.userAdded;
               boolean drawn = v instanceof Variant.DrawnVariant;
               boolean preset = v instanceof CrosshairPresets.PresetVariant;
               // Looks downloaded from the old Style Cloud look like Astra's own styles.
               boolean cloudCard = v instanceof Variant.PackVariant cpv && cpv.pack.path() != null && cpv.pack.path().startsWith(com.astra.styles.CloudLooks.looksDir());
               String tag = cloudCard ? "STYLE" : isSize
                  ? "SIZE"
                  : (
                     drawn
                        ? "DRAWN"
                        : (
                           yours
                              ? "YOURS"
                              : (preset ? "PRESET" : (!custom && !grad ? (v.isVanilla() ? "VANILLA" : (v.id.startsWith("pack:") ? "PACK" : "STYLE")) : "PICK"))
                        )
                  );
               int tagColor = cloudCard ? -14249 : drawn
                  ? -24765
                  : (
                     preset
                        ? com.astra.MenuTheme.accentHover()
                        : (
                           !isSize && !yours
                              ? (
                                 custom
                                    ? 0xFF000000 | Math.max(4210752, this.customCardColour())
                                    : (v.isVanilla() ? -4869950 : (v.id.startsWith("pack:") ? -11541505 : -14249))
                              )
                              : -37931
                        )
                  );
               int tw = this.font.width(tag) + 6;
               round(ctx, x + (58 - tw) / 2, y + 60, tw, 10, withAlpha(tagColor, 48));
               ctx.drawString(this.font, tag, x + (58 - tw) / 2 + 3, y + 61, tagColor, false);
               if (custom ? appliedId.startsWith("recolour:") : v.id.equals(appliedId)) {
                  round(ctx, x + 58 - 12, y + 2, 10, 10, -14505888);
                  ctx.drawString(this.font, "✔", x + 58 - 10, y + 3, -1, false);
               }
            }
         }
      }

      ctx.disableScissor();
      int content = this.contentHeight();
      if (content > this.gridH) {
         int barH = Math.max(14, this.gridH * this.gridH / content);
         int barY = this.gridY + (int)((this.gridH - barH) * ((double)this.gridDrawn / (content - this.gridH)));
         round(ctx, this.gridX + this.gridW + 3, this.gridY, 3, this.gridH, com.astra.MenuTheme.card());
         round(ctx, this.gridX + this.gridW + 3, barY, 3, barH, accent(time * 0.2));
      }

      return hovered;
   }

   private void renderFooter(GuiGraphics ctx, int mx, int my, double time) {
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         this.renderFooterLab(ctx, mx, my);
         return;
      }

      ctx.fill(this.contentLeft, this.y1 - 28, this.x1 - 6, this.y1 - 27, com.astra.MenuTheme.cardHover());
      String version = FabricLoader.getInstance().getModContainer("astra").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
      Component credit = Component.literal("by ")
         .withStyle(ChatFormatting.DARK_GRAY)
         .append(Component.literal("Astra").setStyle(Style.EMPTY.withColor((com.astra.MenuTheme.accent() & 0xFFFFFF))))
         .append(Component.literal("  v" + version).withStyle(ChatFormatting.DARK_GRAY));
      int firstButton = this.buttons.stream().filter(bx -> bx.y == this.y1 - 23).mapToInt(AstraScreen.Btn::x).min().orElse(this.x1);
      Component left = this.status;
      if (left.getString().isEmpty()) {
         int n = this.unsavedChanges();
         left = n == 0 ? credit : Component.literal(n + " change" + (n == 1 ? "" : "s") + " not applied yet").setStyle(Style.EMPTY.withColor(16762967));
      }

      int room = firstButton - 6 - this.contentLeft;
      if (room > 30) {
         FormattedCharSequence fitted = Language.getInstance().getVisualOrder(this.font.substrByWidth(left, room));
         ctx.drawString(this.font, fitted, this.contentLeft, this.y1 - 17, -1, false);
      }

      int unsaved = this.unsavedChanges();

      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.BUTTON || b.kind == AstraScreen.Kind.PRIMARY) {
            boolean hover = b.contains(mx, my);
            if (b.kind == AstraScreen.Kind.PRIMARY) {
               round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.accentHover() : com.astra.MenuTheme.accent());
               String label = b.label.equals("✔ Apply") && applyBusy() != null ? applyBusy() : b.label.equals("✔ Apply") && justApplied() ? "✔ Applied" : b.label.equals("✔ Apply") && unsaved > 0 ? "✔ Apply (" + unsaved + ")" : b.label;
               Component t = Component.literal(label).withStyle(ChatFormatting.BOLD);
               ctx.drawString(this.font, t, b.x + (b.w - this.font.width(t)) / 2, b.y + (b.h - 8) / 2 + 1, -1, false);
            } else {
               round(ctx, b.x, b.y, b.w, b.h, hover ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
               outline(ctx, b.x, b.y, b.w, b.h, hover ? accent(time * 0.2) : com.astra.MenuTheme.cardHover());
               ctx.drawString(
                  this.font, b.label, b.x + (b.w - this.font.width(b.label)) / 2, b.y + (b.h - 8) / 2 + 1, hover ? -1 : com.astra.MenuTheme.text(), false
               );
            }
         }
      }
   }

   /** Glass / Graphite: the footer line, "by Astra" (or the status) and its buttons with the new fonts. */
   private void renderFooterLab(GuiGraphics ctx, int mx, int my) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.rect(this.contentLeft, this.y1 - 28, this.x1 - 6 - this.contentLeft, 1.0F, 0.5F, d.windowLine);
      int firstButton = this.buttons.stream().filter(bx -> bx.y == this.y1 - 23).mapToInt(AstraScreen.Btn::x).min().orElse(this.x1);
      float room = firstButton - 6 - this.contentLeft;
      float cy = this.y1 - 13.0F;
      String st = this.status.getString();
      int n = this.unsavedChanges();
      if (room > 30.0F) {
         if (!st.isEmpty()) {
            net.minecraft.network.chat.TextColor tc = this.status.getStyle().getColor();
            int col = tc == null ? d.text : 0xFF000000 | tc.getValue();
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.5F, PanelBase.labText(st), room), this.contentLeft, cy, col);
         } else if (n > 0) {
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, n + " change" + (n == 1 ? "" : "s") + " not applied yet", this.contentLeft, cy, 0xFFFFC857);
         } else {
            String version = FabricLoader.getInstance().getModContainer("astra").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
            float x = this.contentLeft;
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, "by", x, cy, d.muted);
            x += com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.5F, "by ");
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 7.5F, "Astra", x, cy, d.accent);
            x += com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 7.5F, "Astra ");
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, "v" + version, x + 2.0F, cy, com.astra.gui.lab.Lab.fade(d.muted, 0.7F));
         }
      }

      for (AstraScreen.Btn b : this.buttons) {
         if (b.kind == AstraScreen.Kind.BUTTON || b.kind == AstraScreen.Kind.PRIMARY) {
            boolean primary = b.kind == AstraScreen.Kind.PRIMARY;
            String label = primary && b.label.equals("\u2714 Apply") && applyBusy() != null ? applyBusy() : primary && b.label.equals("\u2714 Apply") && justApplied() ? "Applied" : primary && b.label.equals("\u2714 Apply") && n > 0 ? "Apply (" + n + ")" : PanelBase.labText(b.label);
            com.astra.gui.lab.Icon icon = b.label.startsWith("\u2714") ? com.astra.gui.lab.Icon.CHECK : null;
            LabUi.button("footer:" + b.label, label, icon, b.x, b.y, b.w, b.h, mx, my, primary);
         }
      }

      com.astra.gui.lab.Lab.end();
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      if (QuickTour.on(this)) {
         return QuickTour.click(this, click.x(), click.y());
      }

      if (this.overPreview(click.x(), click.y())) {
         if (click.button() == 2) {
            previewZoom = 1.0F;
            previewTurn = null;
            return true;
         }

         if (click.button() == 0) {
            this.previewDragging = true;
            return true;
         }
      }

      if (click.button() == 1 && this.group != null && !this.group.isPanel() && this.current != null
         && click.x() >= this.gridX && click.x() < this.gridX + this.gridW && click.y() >= this.gridY && click.y() <= this.gridY + this.gridH) {
         // Archive: right-click a style card to hide it (or show it again)
         int col = (int)((click.x() - this.gridX) / 63.0);
         int row = (int)((click.y() - this.gridY + this.gridDrawn) / 77.0);
         int idx = row * this.cols + col;
         List<Variant> list = this.currentList();
         if (col < this.cols && idx >= 0 && idx < list.size() && com.astra.StyleArchive.canArchive(list.get(idx))) {
            Variant v = list.get(idx);
            boolean hiddenNow = com.astra.StyleArchive.toggle(this.current, v);
            this.status = Component.literal(hiddenNow
               ? v.name + " hidden. Type \"hidden\" in the style search to see hidden styles"
               : v.name + " is back in the list");
            this.playClick();
            this.clampScroll();
            return true;
         }
      }

      if (click.button() != 0) {
         return super.onClick(click, doubled);
      }

      double mx = click.x();
      double my = click.y();
      this.lastClickX = mx;
      if (!this.moduleSearch.isOpen() && this.colourPopup == null) {
         if (this.shell.click(mx, my)) {
            return true;
         }

         if (!this.shell.groupPage()) {
            return super.onClick(click, doubled);
         }
      }

      if (this.colourPopup != null) {
         if (this.colourPopup.click(mx, my)) {
            return true;
         }

         this.colourPopup = null;
      }

      if (this.moduleSearch.isOpen()) {
         ModuleSearch.Entry hit = this.moduleSearch.click(mx, my);
         if (hit != null) {
            this.openSearchResult(hit);
         } else if (this.moduleSearch.isOpen()) {
            return super.onClick(click, doubled); // into the text field
         } else {
            this.rebuildWidgets();
         }

         return true;
      }

      if (this.moduleSearch.overButton(mx, my)) {
         this.moduleSearch.toggle(this);
         return true;
      }

      // Style search: the page handles its own clicks, so focus the search box here.
      if (this.styleSearch != null && this.styleSearch.visible) {
         styleSearchFocused = this.styleSearch.isMouseOver(mx, my);
         this.styleSearch.setFocused(styleSearchFocused);
         if (styleSearchFocused) {
            this.setFocused(this.styleSearch);
            return super.onClick(click, doubled);
         }
      }

      if (this.group == Group.TOTEMS && mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3 && my >= this.barY + 2 && my < this.barY + 18) {
         this.drag = 5;
         this.totemSlide(mx);
         return true;
      }

      if (this.group == Group.END_CRYSTALS && this.hasBar() && this.coreClick(mx, my)) {
         return true;
      }

      if (this.group == Group.COBWEB && mx >= this.cwX - 3 && mx <= this.cwX + this.cwW + 3 && my >= this.barY + 2 && my < this.barY + 18) {
         this.drag = 3;
         this.cobwebSlide(mx);
         return true;
      }

      if (this.panel() != null && this.panel().click(mx, my)) {
         return true;
      }

      if (this.group.isEffects() && this.effects.click(mx, my)) {
         this.playClick();
         return true;
      }

      if (this.pickerClick(mx, my)) {
         if (this.drag == 0) {
            this.playClick();
         }

         return true;
      } else {
         for (AstraScreen.Btn b : this.buttons) {
            if (b.contains(mx, my)) {
               this.playClick();
               b.action.run();
               if (this.minecraft.screen == this) {
                  this.rebuildWidgets();
               }

               return true;
            }
         }

         if (this.group.cosmeticKind() != null && mx >= this.filterX && mx < this.filterX + this.filterW && my >= this.y0 + 37 && my < this.y0 + 51) {
            this.playClick();
            cosFilter = (cosFilter + 1) % 3;
            this.cosScroll = 0;
            this.cosGlide.jump(0);

            this.rebuildWidgets();
            return true;
         }

         if (this.group.cosmeticKind() != null) {
            int i = this.cosAt(mx, my);
            if (i >= 0) {
               this.playClick();
               String kind = this.group.cosmeticKind();
               Cosmetics.Cosmetic c = i == 0 ? null : this.cosList.get(i - 1);
               this.pickCosmetic(kind, c);
               return true;
            }
         }

         if (this.group == Group.ANIMATIONS) {
            int i = this.animAt(mx, my);
            if (i >= 0) {
               this.playClick();
               if (i == 0) {
                  this.minecraft.setScreen(new ItemPickScreen(this, e -> this.minecraft.setScreen(new AnimateScreen(this, e))));
               } else {
                  this.minecraft.setScreen(new AnimateScreen(this, this.animList.get(i - 1)));
               }

               return true;
            }
         }

         if (this.group == Group.ITEMS || this.group == Group.BLOCKS) {
            ItemTextures.Entry e = this.itemAt(mx, my);
            if (e != null) {
               this.playClick();
               if (this.group == Group.ANIMATIONS) {
                  this.minecraft.setScreen(new AnimateScreen(this, e));
               } else if (this.group == Group.BLOCKS) {
                  this.minecraft.setScreen(new BlockLooksScreen(this, e));
               } else {
                  this.openItemDraw(e);
               }

               return true;
            }
         }

         if (!this.group.isPanel() && mx >= this.gridX && mx < this.gridX + this.gridW && my >= this.gridY && my <= this.gridY + this.gridH) {
            int col = (int)((mx - this.gridX) / 63.0);
            int row = (int)((my - this.gridY + this.gridDrawn) / 77.0);
            int inX = (int)((mx - this.gridX) % 63.0);
            int inY = (int)((my - this.gridY + this.gridDrawn) % 77.0);
            int idx = row * this.cols + col;
            List<Variant> list = this.currentList();
            if (col < this.cols && inX < 58 && inY < 72 && idx < list.size()) {
               Variant picked = list.get(idx);
               if (!(picked instanceof Variant.RecolourVariant)) {
                  this.pending.put(this.current, picked.id);
                  if (this.current == Category.END_CRYSTAL && com.astra.AutoMatch.on() && com.astra.StyleArchive.canArchive(picked)) {
                     this.autoMatch(picked);
                  }
                  this.status = Component.empty();
                  this.playClick();
                  return true;
               }

               String now = this.pending.getOrDefault(this.current, "");
               int c = now.startsWith("recolour:") && Variant.RecolourVariant.of(now) != null
                  ? Variant.RecolourVariant.of(now).color
                  : this.customPreviewFor(this.current);
               this.pending.put(this.current, (new Variant.RecolourVariant(c)).id);
               this.customPreviews.put(this.current, c);
               int cardX = this.gridX + col * 63;
               int cardY = this.gridY + row * 77 - this.gridDrawn;
               Category forCat = this.current;
               this.colourPopup = new ColourPopup("Custom colour", c, cardX + 58 + 4, cardY, this.gridX, this.x1 - 8, this.gridY, this.y1 - 30, chosen -> {
                  if (this.current == forCat) {
                     this.pending.put(forCat, (new Variant.RecolourVariant(chosen)).id);
                  }

                  if (!this.colourPopup.dragging()) {
                     this.customPreviews.put(forCat, chosen);
                  }
               });
               this.popupCategory = this.current;
               this.status = Component.empty();
               this.playClick();
               return true;
            }
         }

         return super.onClick(click, doubled);
      }
   }

   private void playClick() {
      Gui.clickSound();
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (QuickTour.on(this)) {
         return true;
      }

      if (this.shell != null && MenuShell.overLookTabs(mouseX, mouseY)) {
         // Looks tab row: the wheel moves the tabs sideways, the page below stays where it is.
         MenuShell.scrollLookTabs(horizontal, vertical);
         return true;
      }

      if (this.overPreview(mouseX, mouseY)) {
         this.previewInputForTest(vertical, 0.0);
         return true;
      }

      if (this.shell != null && (!this.shell.groupPage() || this.shell.overGrid(mouseX))) {
         return this.shell.scroll(mouseX, mouseY, vertical);
      }

      if (this.panel() != null && this.panel().scroll(mouseX, mouseY, vertical)) {
         return true;
      }

      if (this.group != null && this.group.isEffects() && this.effects != null && this.effects.scrollRows(mouseX, mouseY, vertical)) {
         return true;
      }

      if (this.group == Group.CONFIGS) {
         this.profileScroll = Math.max(0, this.profileScroll - (int)Math.signum(vertical));
         this.rebuildWidgets();
         return true;
      } else if (this.group == Group.MY_PACKS) {
         this.packScroll = Math.max(0, this.packScroll - (int)Math.signum(vertical));
         this.rebuildWidgets();
         return true;
      } else if (this.group.cosmeticKind() != null) {
         int total = (this.cosList.size() + 1 + this.animCols - 1) / this.animCols;
         this.cosScroll = Math.max(0, Math.min(this.cosScroll - (int)Math.signum(vertical), total - this.animRows));
         return true;
      } else if (this.group == Group.ANIMATIONS) {
         int total = (this.animList.size() + 1 + this.animCols - 1) / this.animCols;
         this.animScroll = Math.max(0, Math.min(this.animScroll - (int)Math.signum(vertical), total - this.animRows));
         return true;
      } else if (this.group != Group.ITEMS && this.group != Group.BLOCKS) {
         this.scroll -= vertical * 24.0;
         this.clampScroll();
         return true;
      } else {
         this.itScroll = this.itScroll - (int)Math.signum(vertical) * 2;
         this.clampItemScroll();
         return true;
      }
   }

   static int accent(double phase) {
      return com.astra.MenuTheme.accent();
   }

   private static int lerp(int a, int b, float f) {
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * f);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * f);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * f);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   public static int withAlpha(int color, int alpha) {
      return alpha << 24 | color & 16777215;
   }

   private static double frac(double d) {
      return d - Math.floor(d);
   }

   public static void round(GuiGraphics c, int x, int y, int w, int h, int color) {
      // Smooth round corners (baked anti-aliased), like the switches.
      com.astra.MenuTheme.roundR(c, x, y, w, h, Math.max(2, Math.min(7, Math.min(w, h) / 3)), color);
   }

   public static void outline(GuiGraphics c, int x, int y, int w, int h, int color) {
      com.astra.MenuTheme.outlineR(c, x, y, w, h, Math.max(2, Math.min(7, Math.min(w, h) / 3)), color);
   }

   @Override
   protected boolean onKey(AstraBaseScreen.Key input) {
      if (QuickTour.on(this)) {
         return QuickTour.key(this, input.key());
      }

      if (this.moduleSearch != null && this.moduleSearch.isOpen()) {
         boolean[] handled = new boolean[1];
         ModuleSearch.Entry hit = this.moduleSearch.key(input, handled);
         if (hit != null) {
            this.openSearchResult(hit);
            return true;
         } else if (handled[0]) {
            if (!this.moduleSearch.isOpen()) {
               this.rebuildWidgets();
            }

            return true;
         }

         return super.onKey(input);
      }

      if (input.key() == com.astra.compat.Keys.of(70) && input.hasCtrl() && this.moduleSearch != null) {
         this.moduleSearch.toggle(this);
         return true;
      }

      if (this.panel() != null && this.panel().key(input)) {
         return true;
      }

      if (this.group != null && this.group.isEffects() && this.section != null && this.effects.keyPressed(input)) {
         return true;
      } else {
         return super.onKey(input);
      }
   }

   private static void gradientBar(GuiGraphics c, int x, int y, int w, int h, double phase) {
      for (int i = 0; i < w; i += 2) {
         c.fill(x + i, y, Math.min(x + w, x + i + 2), y + h, accent(phase + (double)i / w));
      }
   }

   private AstraScreen.Preview preview(Variant v) {
      int gen = VariantRegistry.generation();
      if (gen != previewGeneration) {
         this.clearPreviews();
         previewGeneration = gen;
      }

      Category cat = this.current;
      boolean low = cat == Category.FIRE && this.isOn(Toggle.LOW_FIRE);
      boolean legacy = cat == Category.GLINT && this.isOn(Toggle.LEGACY_GLINT) && Variant.legacyGlintAvailable();
      String key = cat.id + "|" + v.id + (low ? "|low" : "") + (legacy ? "|legacy" : "");
      AstraScreen.Preview done = PREVIEWS.get(key);
      if (done != null && cat == Category.GLINT) {
         animateGlint(key);
      }

      GlintCard card = null;
      if (done == null && !PREVIEWS.containsKey(key)) {
         NativeImage img = null;
         if (cat == Category.GLINT) {
            Variant.legacyGlint = legacy;
            long t0 = System.nanoTime();
            NativeImage raw = rawGlint(v);
            com.astra.PreviewStats.sync(System.nanoTime() - t0);
            if (raw != null) {
               // Moving glint over the armour: redrawn while the card is on screen.
               PreviewImages.GlintAnim anim = new PreviewImages.GlintAnim(raw);
               img = new NativeImage(PreviewImages.GlintAnim.SIZE, PreviewImages.GlintAnim.SIZE, true);
               anim.draw(img, System.currentTimeMillis() / 1000.0);
               card = new GlintCard(anim, new long[1], new DynamicTexture[1]);
               GLINT_CARDS.put(key, card);
            }
         } else {
            Future<NativeImage> f = MAKING.get(key);
            if (f == null) {
               MAKING.put(key, PREVIEW_THREAD.submit(() -> makePreview(cat, v, low)));
               com.astra.PreviewStats.asked("astra", key);
               return LOADING;
            }

            if (!f.isDone()) {
               return LOADING;
            }

            MAKING.remove(key);

            try {
               img = f.get();
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Preview failed for {}: {}", v.name, e.toString());
            }
         }

         AstraScreen.Preview result = null;
         if (img != null) {
            Identifier id = Identifier.fromNamespaceAndPath("astra", "preview/" + textureCounter++);
            int w = img.getWidth();
            int h = img.getHeight();
            DynamicTexture tex = Gui.dynamicTexture("Astra preview", img);
            this.minecraft.getTextureManager().register(id, tex);
            if (card != null) {
               card.tex()[0] = tex;
            }
            result = new AstraScreen.Preview(id, w, h);
         }

         PREVIEWS.put(key, result);
         if (result != null) {
            com.astra.PreviewStats.ready("astra", key);
         } else {
            com.astra.PreviewStats.missing("astra", key);
         }
         return result;
      } else {
         return done;
      }
   }

   private record GlintCard(PreviewImages.GlintAnim anim, long[] last, DynamicTexture[] tex) {
   }

   private static final Map<String, GlintCard> GLINT_CARDS = new HashMap<>();

   /** About 15 times a second: the glint moves on in the card's picture. */
   private static void animateGlint(String key) {
      GlintCard c = GLINT_CARDS.get(key);
      long now = System.currentTimeMillis();
      if (c == null || c.tex()[0] == null || now - c.last()[0] < 66L) {
         return;
      }

      c.last()[0] = now;
      NativeImage img = c.tex()[0].getPixels();
      if (img != null) {
         c.anim().draw(img, now / 1000.0);
         c.tex()[0].upload();
      }
   }

   private static NativeImage rawGlint(Variant v) {
      for (Category.Target t : Category.GLINT.targets.reversed()) {
         try {
            NativeImage img = v.loadImage(t);
            if (img != null) {
               return PreviewImages.firstFrame(img);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Preview failed for {}: {}", v.name, e.toString());
         }
      }

      return null;
   }

   /** The front of a worn armour piece from its 64x32 (or bigger) sheet: helmet face, chest with arms, legs, boots. */
   static NativeImage wornFront(Category cat, NativeImage sheet) {
      int k = Math.max(1, sheet.getWidth() / 64);
      String id = cat.id;
      // {sheet x, y, w, h, out x, out y} in sheet pixels (before k), and the size of the picture
      int[][] parts;
      int ow;
      int oh;
      if (id.endsWith("helmet")) {
         parts = new int[][]{{8, 8, 8, 8, 0, 0}, {40, 8, 8, 8, 0, 0}};
         ow = 8;
         oh = 8;
      } else if (id.endsWith("chestplate")) {
         parts = new int[][]{{44, 20, 4, 12, 0, 0}, {20, 20, 8, 12, 4, 0}, {44, 20, 4, 12, 12, 0}};
         ow = 16;
         oh = 12;
      } else if (id.endsWith("leggings")) {
         parts = new int[][]{{20, 27, 8, 5, 0, 0}, {4, 20, 4, 12, 0, 5}, {4, 20, 4, 12, 4, 5}};
         ow = 8;
         oh = 17;
      } else if (id.endsWith("boots")) {
         parts = new int[][]{{4, 26, 4, 6, 0, 0}, {4, 26, 4, 6, 5, 0}};
         ow = 9;
         oh = 6;
      } else {
         return sheet;
      }

      NativeImage out = new NativeImage(ow * k, oh * k, true);
      for (int[] pt : parts) {
         for (int y = 0; y < pt[3] * k; y++) {
            for (int x = 0; x < pt[2] * k; x++) {
               int sx = pt[0] * k + x;
               int sy = pt[1] * k + y;
               if (sx < sheet.getWidth() && sy < sheet.getHeight()) {
                  int c = sheet.getPixel(sx, sy);
                  if (c >>> 24 != 0) {
                     out.setPixel(pt[4] * k + x, pt[5] * k + y, c);
                  }
               }
            }
         }
      }

      sheet.close();
      return out;
   }

   public static NativeImage wornFrontForTest(Category cat, NativeImage sheet) {
      return wornFront(cat, sheet);
   }

   private static NativeImage makePreview(Category cat, Variant v, boolean low) {
      try {
         NativeImage img = null;
         if (cat == Category.SKY) {
            img = SkyTint.preview(SkyTint.opFor(v));
         }

         if (cat == Category.BLOCK_BREAKING) {
            // The cracks alone are see-through: show a late stage on a stone-grey block.
            NativeImage cracks = v.loadImage(cat.targets.get(7));
            if (cracks == null) {
               cracks = v.loadImage(cat.targets.get(cat.targets.size() - 1));
            }

            if (cracks != null) {
               NativeImage one = PreviewImages.firstFrame(cracks);
               NativeImage out = new NativeImage(one.getWidth(), one.getHeight(), true);
               for (int y = 0; y < one.getHeight(); y++) {
                  for (int x = 0; x < one.getWidth(); x++) {
                     int c = com.astra.compat.Gui.px(one, x, y);
                     int a = c >>> 24;
                     int base = ((x + y) & 3) == 0 ? 0x86 : 0x7A;
                     int r = base + ((c >> 16 & 255) - base) * a / 255;
                     int g = base + ((c >> 8 & 255) - base) * a / 255;
                     int bl = base + ((c & 255) - base) * a / 255;
                     com.astra.compat.Gui.setPx(out, x, y, 0xFF000000 | r << 16 | g << 8 | bl);
                  }
               }

               one.close();
               return out;
            }

            return null;
         }

         for (Category.Target t : cat == Category.GLINT ? cat.targets.reversed() : cat.targets) {
            boolean worn = t.path().startsWith("entity/equipment/");
            if (worn && cat.material() != null) {
               // A pack with only the worn armour: its texture is an unfolded sheet (looked like scattered
               // pieces) - put the front of the piece together like it looks on a player.
               NativeImage sheet = v.loadImage(new Category.Target(t.path(), t.aliases(), null));
               img = sheet == null ? null : wornFront(cat, sheet);
            } else {
               img = v.loadImage(t);
            }

            if (img != null) {
               break;
            }
         }

         if (img == null) {
            return null;
         }

         img = cat == Category.GLINT
            ? PreviewImages.glintArmor(PreviewImages.firstFrame(img))
            : cat == Category.END_CRYSTAL
            ? PreviewImages.crystalIcon(img)
            : (cat == Category.SHIELD ? PreviewImages.shieldFront(img) : PreviewImages.firstFrame(img));
         if (low) {
            NativeImage squashed = PackBuilder.lowFire(img);
            img.close();
            img = squashed;
         }

         return img;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Preview failed for {}: {}", v.name, e.toString());
         return null;
      }
   }

   private void clearPreviews() {
      PreviewMotion.release();
      for (AstraScreen.Preview p : PREVIEWS.values()) {
         if (p != null) {
            this.minecraft.getTextureManager().release(p.id);
         }
      }

      PREVIEWS.clear();
      GLINT_CARDS.values().forEach(c -> c.anim().close());
      GLINT_CARDS.clear();
      MAKING.values().forEach(f -> f.cancel(false));
      MAKING.clear();
   }

   /**
    * In a world: just darken the game behind the menu. The vanilla background blurs the whole
    * screen every frame, which costs a lot of fps at high resolutions.
    */
   @Override
   public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      // The full-screen shade stays still while the menu opens (Menu Animations), only the window moves.
      com.astra.MenuAnim.flat(ctx, () -> {
         if (this.minecraft != null && this.minecraft.level != null) {
            if (MenuShell.holeNext != null) {
               // Live effect preview: the game shows through the window undimmed.
               MenuShell.fillAround(ctx, 0, 0, this.width, this.height, 0x90000000, MenuShell.holeNext);
            } else if (com.astra.MenuTheme.clean()) {
               // Clean look: the game blurred behind a see-through window, only lightly darkened.
               this.renderBlurredBackground(ctx);
               ctx.fillGradient(0, 0, this.width, this.height, 0x30000000, 0x48000000);
            } else {
               // Just a shade: the blur pass costs a lot of fps, and the menu was dropping below 60.
               ctx.fillGradient(0, 0, this.width, this.height, 0x78000000, 0x98000000);
            }
         } else {
            super.renderBackground(ctx, mouseX, mouseY, delta);
         }

         if (!com.astra.Ambience.on() && com.astra.Effects.customTitle && MenuShell.holeNext == null) {
            com.astra.TitleSnow.flakes(ctx, this.width, this.height, 0.6F);
         }
      });

      if (this.shell != null) {
         this.shell.renderBackground(ctx);
      }
   }

   /** The live effect preview needs the world to keep running behind the menu. */
   @Override
   public boolean isPauseScreen() {
      return !com.astra.EffectPreview.live();
   }

   @Override
   public void removed() {
      Cosmetics.tryOn = null;
      super.removed();
   }

   @Override
   public void onClose() {
      // Escape: the search is gone next time the menu opens.
      MenuShell.clearSearch();
      this.panels.values().forEach(PanelBase::closed);
      Profiles.autosaveModules();
      this.minecraft.setScreen(this.parent);
   }

   private record Btn(AstraScreen.Kind kind, int x, int y, int w, int h, String label, Group group, Category piece, Runnable action) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private enum Kind {
      STAB,
      SPOT,
      THEME,
      TAB,
      PIECE,
      BUTTON,
      PRIMARY,
      TOGGLE,
      MATERIAL,
      PENCIL,
      SECTION,
      SMALL,
      TOTEM_STOP,
      CROSSHAIR_SIZE,
      ORE_GLOW;
   }

   private record Preview(Identifier id, int w, int h) {
   }
}
