package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.ScreenshotTool;
import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** All your screenshots as a grid; click one to see it big and copy, open or delete it. */
public class ScreenshotsScreen extends Screen {
   private static final Map<Path, Object> THUMBS = new ConcurrentHashMap<>();
   private static final Object LOADING = new Object();
   private static final Object FAILED = new Object();
   private static final Identifier BIG = Identifier.fromNamespaceAndPath("astra", "shot_big");
   /** The picture shown big: made exactly as wide as it is drawn in real pixels, from the full screenshot (sharp, not the small grid thumbnail). */
   private Thumb big;
   private Path bigPath;
   private int bigWanted;
   private boolean bigLoading;
   private boolean closed;
   private Path bigFailed;
   private final Screen parent;
   private List<Path> files = List.of();
   private Path open;
   private int scroll;
   private final Glide glide = new Glide();
   /** The scroll as drawn last frame, in pixels. */
   private int drawn;

   private String message = "";

   private record Thumb(Identifier id, int w, int h) {
   }

   public ScreenshotsScreen(Screen parent) {
      super(Component.literal("Screenshots"));
      this.parent = parent;
   }

   /** Straight to one screenshot, big (from the preview after F2). */
   public ScreenshotsScreen(Screen parent, Path open) {
      this(parent);
      this.open = open;
   }

   /** Game test: the screenshot shown big (null = the grid). */
   public Path openForTest() {
      return this.open;
   }

   private int cols() {
      return Math.max(2, (this.width - 40) / 130);
   }

   private int tileW() {
      return (this.width - 40 - (this.cols() - 1) * 8) / this.cols();
   }

   @Override
   protected void init() {
      this.files = ScreenshotTool.all();
      int cx = this.width / 2;
      if (this.open != null) {
         int y = this.height - 28;
         Path p = this.open;
         this.addRenderableWidget(Button.builder(Component.literal("📋 Copy"), b -> {
            // in the background: copying takes a second or more and froze the game
            this.message = "Copying…";
            Thread t = new Thread(() -> {
               boolean ok = ScreenshotTool.copy(p);
               Minecraft.getInstance().execute(() -> this.message = ok ? "Copied to the clipboard" : "Couldn't copy (Windows only)");
            }, "Astra screenshot copy");
            t.setDaemon(true);
            t.start();
         }).bounds(cx - 206, y, 100, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal("Open"), b -> Util.getPlatform().openPath(p)).bounds(cx - 102, y, 100, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal("🗑 Delete"), b -> {
            try {
               Files.deleteIfExists(p);
            } catch (Exception e) {
               this.message = "Couldn't delete it";
            }

            this.open = null;
            this.rebuildWidgets();
         }).bounds(cx + 2, y, 100, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> {
            this.open = null;
            this.message = "";
            this.rebuildWidgets();
         }).bounds(cx + 106, y, 100, 20).build());
      } else {
         this.addRenderableWidget(Button.builder(Component.literal("Open folder"), b -> Util.getPlatform().openPath(ScreenshotTool.folder()))
            .bounds(cx - 102, this.height - 28, 100, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx + 2, this.height - 28, 100, 20).build());
      }
   }

   /** The open screenshot at the resolution it is shown in (loaded in the background; null until ready). */
   private Thumb bigPicture(int maxW, int maxH) {
      Path p = this.open;
      int scale = (int)Math.max(1.0, Math.round(this.minecraft.getWindow().getGuiScale()));
      int wanted = Math.min(3840, Math.max(1, maxW * scale));
      if (this.big != null && p.equals(this.bigPath) && this.bigWanted == wanted) {
         return this.big;
      }

      if (!this.bigLoading && !p.equals(this.bigFailed)) {
         this.bigLoading = true;
         Thread th = new Thread(() -> {
            try (InputStream in = Files.newInputStream(p)) {
               NativeImage img = NativeImage.read(in);
               // the picture's own size, or smaller when the screen is smaller (averaged, so it stays smooth)
               NativeImage shown = ScreenshotTool.shrink(img, Math.min(wanted, img.getWidth()));
               if (shown != img) {
                  img.close();
               }

               int w = shown.getWidth();
               int h = shown.getHeight();
               Minecraft.getInstance().execute(() -> {
                  Minecraft mc = Minecraft.getInstance();
                  if (this.closed) {
                     shown.close();
                     return;
                  }

                  if (this.big != null) {
                     mc.getTextureManager().release(BIG);
                  }

                  mc.getTextureManager().register(BIG, Gui.dynamicTexture("Astra screenshot big", shown));
                  this.big = new Thumb(BIG, w, h);
                  this.bigPath = p;
                  this.bigWanted = wanted;
                  this.bigLoading = false;
               });
            } catch (Exception e) {
               Minecraft.getInstance().execute(() -> {
                  this.bigFailed = p;
                  this.bigLoading = false;
               });
            }
         }, "Astra screenshot big");
         th.setDaemon(true);
         th.start();
      }

      return null;
   }

   @Override
   public void removed() {
      this.closed = true;
      if (this.big != null) {
         this.minecraft.getTextureManager().release(BIG);
         this.big = null;
      }

      for (Object o : THUMBS.values()) {
         if (o instanceof Thumb t) {
            this.minecraft.getTextureManager().release(t.id());
         }
      }

      THUMBS.clear();

      super.removed();
   }

   private Thumb thumb(Path p) {
      Object have = THUMBS.get(p);
      if (have instanceof Thumb t) {
         return t;
      }

      if (have == null) {
         THUMBS.put(p, LOADING);
         Thread th = new Thread(() -> {
            try (InputStream in = Files.newInputStream(p)) {
               NativeImage img = NativeImage.read(in);
               // Shrink (averaged, so it stays smooth) to at most 480 wide so the grid stays light on memory.
               NativeImage small = ScreenshotTool.shrink(img, Math.min(480, img.getWidth()));
               if (small != img) {
                  img.close();
               }

               int w = small.getWidth();
               int h = small.getHeight();
               Minecraft.getInstance().execute(() -> {
                  if (this.closed) {
                     small.close();
                     THUMBS.remove(p);
                     return;
                  }

                  Identifier id = Identifier.fromNamespaceAndPath("astra", "shot/" + Integer.toHexString(p.hashCode()));
                  Minecraft.getInstance().getTextureManager().register(id, Gui.dynamicTexture("Astra screenshot", small));
                  THUMBS.put(p, new Thumb(id, w, h));
               });
            } catch (Exception e) {
               THUMBS.put(p, FAILED);
            }
         }, "Astra screenshot thumb");
         th.setDaemon(true);
         th.start();
      }

      return null;
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      boolean lab = com.astra.gui.lab.Lab.on();
      if (lab) {
         LabUi.frame();
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.centered(com.astra.gui.lab.Lab.BOLD, 10.0F, this.title.getString(), this.width / 2.0F, 13.0F, com.astra.gui.lab.Lab.d().text);
         if (this.open == null && this.files.isEmpty()) {
            LabUi.well(com.astra.gui.lab.Icon.CAMERA, this.width / 2.0F - 16.0F, this.height / 2.0F - 40.0F, 32.0F, false);
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 8.0F, "No screenshots yet (F2 takes one)", this.width / 2.0F, this.height / 2.0F + 4.0F, com.astra.gui.lab.Lab.d().muted);
         }

         com.astra.gui.lab.Lab.end();
      } else {
         ctx.drawCenteredString(this.font, this.title, this.width / 2, 10, -1);
      }

      if (this.open != null) {
         int maxW = this.width - 40;
         int maxH = this.height - 70;
         Thumb t = this.bigPicture(maxW, maxH);
         if (t == null) {
            // while the sharp one loads: the small one
            t = this.thumb(this.open);
         }

         if (t != null) {
            int w = maxW;
            int h = w * t.h / t.w;
            if (h > maxH) {
               h = maxH;
               w = h * t.w / t.h;
            }

            Gui.texture(ctx, t.id, (this.width - w) / 2, 26, w, h, w, h, -1);
         }

         String caption = this.open.getFileName() + (this.message.isEmpty() ? "" : "  -  " + this.message);
         if (lab) {
            com.astra.gui.lab.Lab.begin(ctx);
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.2F, caption, this.width / 2.0F, this.height - 38.0F, com.astra.gui.lab.Lab.d().muted);
            com.astra.gui.lab.Lab.end();
            return;
         }

         ctx.drawCenteredString(this.font, Component.literal(this.open.getFileName() + (this.message.isEmpty() ? "" : "  ·  " + this.message)), this.width / 2, this.height - 42, MenuTheme.subtext());
         return;
      }

      if (this.files.isEmpty()) {
         if (lab) {
            return;
         }

         ctx.drawCenteredString(this.font, Component.literal("No screenshots yet (F2 takes one)"), this.width / 2, this.height / 2, MenuTheme.subtext());
         return;
      }

      int cols = this.cols();
      int w = this.tileW();
      int h = w * 9 / 16;
      ctx.enableScissor(0, 24, this.width, this.height - 34);
      // Smooth scrolling: the tiles glide; clicks use the same drawn place.
      this.drawn = this.glide.follow(this.scroll);
      for (int i = 0; i < this.files.size(); i++) {
         int x = 20 + i % cols * (w + 8);
         int y = 26 + i / cols * (h + 8) - this.drawn;
         if (y + h < 24 || y > this.height - 34) {
            continue;
         }

         boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
         if (lab) {
            com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
            float hv = LabUi.hover("shot" + i, hover && my >= 24 && my < this.height - 34);
            com.astra.gui.lab.Lab.begin(ctx);
            com.astra.gui.lab.Lab.shadow(x - 3, y - 3, w + 6, h + 6, 7.0F, 6.0F + 4.0F * hv, d.softShadow, false);
            com.astra.gui.lab.Lab.rect(x - 3, y - 3, w + 6, h + 6, 7.0F, com.astra.gui.lab.Lab.mix(d.card, d.cardHover, hv), d.cardLow);
            com.astra.gui.lab.Lab.border(x - 3, y - 3, w + 6, h + 6, 7.0F, 1.0F + hv * 0.5F, com.astra.gui.lab.Lab.mix(d.cardLine, d.accent, hv), d.cardLineLow);
            com.astra.gui.lab.Lab.end();
         } else {
            ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, hover ? 0xFFFFFFFF : 0x40FFFFFF);
         }

         Thumb t = this.thumb(this.files.get(i));
         if (t != null) {
            Gui.texture(ctx, t.id, x, y, w, h, w, h, -1);
         } else {
            ctx.fill(x, y, x + w, y + h, 0xFF202026);
         }
      }

      ctx.disableScissor();
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }

      if (this.open == null) {
         double mx = click.x();
         double my = click.y();
         int cols = this.cols();
         int w = this.tileW();
         int h = w * 9 / 16;
         for (int i = 0; i < this.files.size(); i++) {
            int x = 20 + i % cols * (w + 8);
            int y = 26 + i / cols * (h + 8) - this.drawn;
            if (mx >= x && mx < x + w && my >= y && my < y + h && my >= 24 && my < this.height - 34) {
               this.open = this.files.get(i);
               this.rebuildWidgets();
               return true;
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      int rows = (this.files.size() + this.cols() - 1) / this.cols();
      int tileH = this.tileW() * 9 / 16 + 8;
      int max = Math.max(0, rows * tileH - (this.height - 60));
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)Math.signum(v) * 30));
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
