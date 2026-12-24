package com.astra.studio.media;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.TikTokTag;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.math.Axis;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3x2fStack;

public final class FloatingLyrics {
   public static boolean editing;
   public static boolean testSample;
   public static final List<FloatingLyrics.Palette> PALETTES = List.of(
      new FloatingLyrics.Palette("aurora", "Pink · Purple · Blue", "Pink · Lila · Blau", new int[]{-41016, -6005505, -11556609}),
      new FloatingLyrics.Palette("sunset", "Sunset", "Sonnenuntergang", new int[]{-19641, -41346, -4956929}),
      new FloatingLyrics.Palette("ocean", "Ocean", "Ozean", new int[]{-12654896, -12606721, -9806593}),
      new FloatingLyrics.Palette("candy", "Cotton candy", "Zuckerwatte", new int[]{-28720, -14612, -7354113}),
      new FloatingLyrics.Palette("neon", "Neon", "Neon", new int[]{-4784325, -12845158, -12855041}),
      new FloatingLyrics.Palette("white", "White", "Weiß", new int[]{-1, -1053953, -1}),
      new FloatingLyrics.Palette("cover", "From the cover", "Vom Cover", null)
   );
   private static final FloatingLyrics.Anim WORLD_ANIM = new FloatingLyrics.Anim();
   private static final FloatingLyrics.Anim PREVIEW_ANIM = new FloatingLyrics.Anim();
   private static final float IDLE = 0.7F;
   private static final float GAP = 0.32F;
   private static float followYaw = Float.NaN;
   private static long lastFrame;
   private static final List<FloatingLyrics.Placed> PLACED = new ArrayList<>();
   private static String placedSong = "";
   private static final Random RANDOM = new Random();
   private static final Identifier WALL_LIGHT = Identifier.fromNamespaceAndPath("astrax", "lyrics/wall_light");
   private static boolean wallLightReady;
   private static Boolean drawnFixed;
   private static final int WORD_PX = 64;
   private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
   private static final FloatingLyrics.WordSplit[] WORD_CACHE = new FloatingLyrics.WordSplit[4];
   private static int wordNext;
   private static final String[] SCRIPT_FONTS = new String[]{"Segoe Script", "Ink Free", "Segoe Print", "Brush Script MT"};
   private static final String[] CAPS_FONTS = new String[]{"Segoe UI Black", "Arial Black", "Impact"};
   private static Set<String> installed;
   private static final float WORD_SIZE = 1.45F;
   private static FloatingLyrics.Placed anchorLine;
   private static final List<FloatingLyrics.Placed> ANCHOR_OLD = new ArrayList<>();
   private static long anchorFrame;
   private static FloatingLyrics.Placed previewPlaced;
   private static final Map<String, FloatingLyrics.Img> IMAGES = new LinkedHashMap<>(16, 0.75F, true);
   private static final Set<String> PAINTING = new HashSet<>();
   private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra lyrics painter");
      t.setDaemon(true);
      return t;
   });
   private static volatile String currentStyle = "";
   private static int counter;
   private static final int ACTIVE_PX = 64;
   private static final int IDLE_PX = 44;
   private static String styleKeyCache;
   private static String skFont;
   private static String skColors;
   private static float skGlow;
   private static boolean skShadow;
   private static boolean skOutline;
   private static int skCover;

   public static int[] colors() {
      String id = ModConfig.get().lyricsColors;
      if ("cover".equals(id) && MediaSession.coverReady()) {
         float[] hsb = Color.RGBtoHSB(MediaSession.coverColor() >> 16 & 0xFF, MediaSession.coverColor() >> 8 & 0xFF, MediaSession.coverColor() & 0xFF, null);
         float s = Math.max(0.45F, hsb[1]);
         float b = Math.max(0.9F, hsb[2]);
         return new int[]{
            Color.HSBtoRGB(hsb[0] - 0.08F, s, b) | 0xFF000000, Color.HSBtoRGB(hsb[0], s, b) | 0xFF000000, Color.HSBtoRGB(hsb[0] + 0.08F, s, b) | 0xFF000000
         };
      } else {
         for (FloatingLyrics.Palette p : PALETTES) {
            if (p.id().equals(id) && p.colors() != null) {
               return p.colors();
            }
         }

         return PALETTES.get(0).colors();
      }
   }

   static FloatingLyrics.View currentView() {
      return view();
   }

   static FloatingLyrics.View currentOrSample() {
      FloatingLyrics.View v = view();
      return v != null ? v : sample();
   }

   private static FloatingLyrics.View view() {
      ModConfig c = ModConfig.get();
      MediaSession.Track t = MediaSession.chosen();
      if (!testSample && (!editing || t != null && Lyrics.status() == Lyrics.Status.SYNCED)) {
         if (t == null) {
            return null;
         } else if (c.lyricsHidePaused && !t.playing()) {
            return null;
         } else {
            boolean recent = Util.getMillis() - Lyrics.resultAt() < 6000L;

            return switch (Lyrics.status()) {
               case SYNCED -> {
                  List<Lyrics.Line> lines = Lyrics.lines();
                  double pos = Lyrics.position(t);
                  yield new FloatingLyrics.View(lines, Lyrics.index(lines, pos), null, t.playing(), pos);
               }
               case INSTRUMENTAL -> new FloatingLyrics.View(List.of(), -1, "♪  Instrumental  ♪", t.playing());
               case NOT_FOUND -> recent
                  ? new FloatingLyrics.View(List.of(), -1, Lang.t("No lyrics found for this song", "Keine Lyrics zu diesem Song gefunden"), t.playing())
                  : null;
               case PLAIN_ONLY -> recent
                  ? new FloatingLyrics.View(
                     List.of(), -1, Lang.t("Only lyrics without timing - not shown", "Nur Lyrics ohne Zeiten - werden nicht gezeigt"), t.playing()
                  )
                  : null;
               case ERROR -> recent
                  ? new FloatingLyrics.View(List.of(), -1, Lang.t("Lyrics not reachable right now", "Lyrics gerade nicht erreichbar"), t.playing())
                  : null;
               default -> null;
            };
         }
      } else {
         return sample();
      }
   }

   private static FloatingLyrics.View sample() {
      List<Lyrics.Line> lines = List.of(
         new Lyrics.Line(0.0, Lang.t("Your lyrics float here", "Hier schweben deine Lyrics")),
         new Lyrics.Line(2.6, Lang.t("Line by line, in time with the song", "Zeile für Zeile, passend zum Song")),
         new Lyrics.Line(5.2, Lang.t("The current line glows", "Die aktuelle Zeile leuchtet")),
         new Lyrics.Line(7.8, "♪"),
         new Lyrics.Line(10.4, Lang.t("Past and next lines fade out", "Vorige und nächste Zeilen blenden aus"))
      );
      double pos = Util.getMillis() / 1000.0 % 13.0;
      return new FloatingLyrics.View(lines, Lyrics.index(lines, pos), null, true, pos);
   }

   private static List<FloatingLyrics.Item> layout(FloatingLyrics.View v, float p) {
      ModConfig c = ModConfig.get();
      List<FloatingLyrics.Item> out = new ArrayList<>();
      float e = ease(p);
      String anim = c.lyricsAnimation;
      float base = c.lyricsOpacity * (v.playing() ? 1.0F : 0.6F);
      if (v.message() != null) {
         FloatingLyrics.Img img = image(v.message(), false);
         if (img != null) {
            out.add(new FloatingLyrics.Item(img, 0.0F, 0.0F, 0.7F / img.rowPx(), base * 0.85F));
         }

         return out;
      } else {
         List<Lyrics.Line> lines = v.lines();
         int idx = v.index();
         String curText = idx >= 0 && idx < lines.size() ? shown(lines.get(idx).text()) : "♪ ♪ ♪";
         FloatingLyrics.Img cur = image(curText, true);
         FloatingLyrics.Img curIdle = image(curText, false);

         for (int k = 1; k <= 2; k++) {
            if (idx + k >= 0 && idx + k < lines.size()) {
               image(shown(lines.get(idx + k).text()), true);
            }
         }

         float curH = cur != null ? cur.rows() : (curIdle != null ? curIdle.rows() : 1.0F);
         float slide = 0.0F;
         if ("slide".equals(anim) && p < 1.0F) {
            slide = -(1.0F - e) * (curH * 0.5F + 0.32F + 0.35F);
         }

         float curScale = "pop".equals(anim) ? 0.82F + 0.18F * easeOutBack(p) : ("slide".equals(anim) ? 0.7F + 0.3F * e : 1.0F);
         float curAlpha = !"fade".equals(anim) && !"slide".equals(anim) ? 1.0F : c.lyricsOthersAlpha + (1.0F - c.lyricsOthersAlpha) * e;
         FloatingLyrics.Img dim = c.lyricsKaraoke && idx >= 0 ? image(curText, true, true) : null;
         if (cur != null && dim != null) {
            float kx = karaoke(v);
            out.add(new FloatingLyrics.Item(dim, 0.0F, slide, curScale / dim.rowPx(), base * curAlpha));
            float u = (cur.pad() + kx * (cur.w() - 2.0F * cur.pad())) / cur.w();
            if (kx > 0.001F) {
               out.add(new FloatingLyrics.Item(cur, 0.0F, slide, curScale / cur.rowPx(), base * curAlpha, Math.min(1.0F, u)));
            }
         } else if (cur != null) {
            out.add(new FloatingLyrics.Item(cur, 0.0F, slide, curScale / cur.rowPx(), base * curAlpha));
         } else if (curIdle != null) {
            out.add(new FloatingLyrics.Item(curIdle, 0.0F, slide, curScale / curIdle.rowPx(), base * curAlpha));
         }

         for (int dir : new int[]{-1, 1}) {
            int count = dir < 0 ? c.lyricsPast : c.lyricsNext;
            float y = dir < 0 ? curH * 0.5F + 0.32F : -(curH * 0.5F + 0.32F);

            for (int kx = 1; kx <= count; kx++) {
               int i = idx + dir * kx;
               if (i >= 0 && i < lines.size()) {
                  FloatingLyrics.Img img = image(shown(lines.get(i).text()), false);
                  float h = img == null ? 0.7F : img.rows() * 0.7F;
                  float cy = dir < 0 ? y + h * 0.5F : y - h * 0.5F;
                  float a = base * c.lyricsOthersAlpha * (float)Math.pow(0.68, kx - 1);
                  if (dir < 0 && kx == 1 && p < 1.0F) {
                     a = base * (c.lyricsOthersAlpha + (1.0F - c.lyricsOthersAlpha) * (1.0F - e));
                  }

                  if (img != null) {
                     out.add(new FloatingLyrics.Item(img, 0.0F, cy + slide, 0.7F / img.rowPx(), a));
                  }

                  y = dir < 0 ? y + h + 0.22399999F : y - h - 0.22399999F;
               } else if (dir < 0) {
                  break;
               }
            }
         }

         return out;
      }
   }

   static float karaoke(FloatingLyrics.View v) {
      List<Lyrics.Line> lines = v.lines();
      int i = v.index();
      if (i >= 0 && i < lines.size()) {
         double t0 = lines.get(i).time();
         double t1 = i + 1 < lines.size() ? lines.get(i + 1).time() : t0 + 4.0;
         double need = Math.max(1.2, lines.get(i).text().length() * 0.075);
         double dur = Math.max(0.3, Math.min(t1 - t0 - 0.15, need));
         return (float)Mth.clamp((v.pos() - t0) / dur, 0.0, 1.0);
      } else {
         return 0.0F;
      }
   }

   static String shown(String text) {
      return "♪".equals(text) ? "♪ ♪ ♪" : text;
   }

   private static float ease(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
   }

   private static float easeOutBack(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      return 1.0F + c3 * (float)Math.pow(t - 1.0F, 3.0) + c1 * (float)Math.pow(t - 1.0F, 2.0);
   }

   public static void renderWorld(PoseStack matrices, SubmitNodeCollector collector) {
      ModConfig c = ModConfig.get();
      if ((c.lyricsOn && c.lyricsWorld || editing) && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.level != null) {
            FloatingLyrics.View v = view();
            if (v != null) {
               boolean words = c.lyricsWords && v.message() == null;
               if (words && "wall".equals(c.lyricsFollow)) {
                  renderOnSurface(matrices, collector, mc, mc.gameRenderer.getMainCamera(), null, v);
               } else {
                  List<FloatingLyrics.Item> items = words ? anchoredWords(v) : layout(v, WORLD_ANIM.progress(v));
                  Camera cam = mc.gameRenderer.getMainCamera();
                  long now = Util.getNanos();
                  float dt = lastFrame == 0L ? 0.0F : Math.min(0.25F, (float)(now - lastFrame) / 1.0E9F);
                  lastFrame = now;
                  float camYaw = cam.yRot();
                  float camPitch = cam.xRot();
                  if (Float.isNaN(followYaw)) {
                     followYaw = camYaw;
                  }

                  followYaw = followYaw + Mth.wrapDegrees(camYaw - followYaw) * (1.0F - (float)Math.exp(-dt / 0.45F));
                  if (!items.isEmpty()) {
                     if (!"wall".equals(c.lyricsFollow) || !renderOnSurface(matrices, collector, mc, cam, items, v)) {
                        String sw0 = c.lyricsFollow;
                        float yaw;
                        float elevation;
                        switch (sw0) {
                           case "camera":
                              yaw = camYaw + c.lyricsYaw;
                              elevation = -camPitch + c.lyricsPitch;
                              break;
                           case "world":
                              yaw = c.lyricsWorldYaw + c.lyricsYaw;
                              elevation = c.lyricsPitch;
                              break;
                           default:
                              yaw = followYaw + c.lyricsYaw;
                              elevation = c.lyricsPitch;
                        }

                        float yr = yaw * (float) (Math.PI / 180.0);
                        float er = Mth.clamp(elevation, -85.0F, 85.0F) * (float) (Math.PI / 180.0);
                        float rd = mc.options.getEffectiveRenderDistance() * 16.0F;
                        float fogStart = rd - Mth.clamp(rd / 10.0F, 4.0F, 64.0F);
                        float dist = Math.min(c.lyricsDistance, Math.max(4.0F, fogStart * 0.75F));
                        float dx = -Mth.sin(yr) * Mth.cos(er) * dist;
                        float dy = Mth.sin(er) * dist;
                        float dz = Mth.cos(yr) * Mth.cos(er) * dist;
                        float nx = -dx / dist;
                        float ny = -dy / dist;
                        float nz = -dz / dist;
                        float unit = dist * (float)Math.tan(Math.toRadians(3.2 * c.lyricsSize));
                        matrices.pushPose();
                        matrices.translate(dx, dy, dz);
                        matrices.mulPose(Axis.YP.rotation((float)Math.atan2(nx, nz)));
                        matrices.mulPose(Axis.XP.rotation(-((float)Math.asin(Mth.clamp(ny, -1.0F, 1.0F)))));
                        matrices.scale(unit, unit, unit);
                        boolean through = c.lyricsThroughBlocks;

                        for (FloatingLyrics.Item it : items) {
                           float w = it.img().w() * it.unitPerPx();
                           float h = it.img().h() * it.unitPerPx();
                           float x0 = it.x() - w / 2.0F;
                           float y0 = it.y() - h / 2.0F;
                           int color = Math.round(Mth.clamp(it.alpha(), 0.0F, 1.0F) * 255.0F) << 24 | 16777215;
                           float u = it.uMax();
                           collector.submitCustomGeometry(matrices, Compat.lyricsText(it.img().id(), through), (pose, vc) -> quad(vc, pose, x0, y0, w, h, color, u));
                        }

                        matrices.popPose();
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean toggleFixed() {
      ModConfig c = ModConfig.get();
      if (!"wall".equals(c.lyricsFollow)) {
         c.lyricsFollow = "wall";
         c.lyricsWallFixed = true;
      } else {
         c.lyricsWallFixed = !c.lyricsWallFixed;
      }

      c.save();
      return c.lyricsWallFixed;
   }

   private static boolean renderOnSurface(
      PoseStack matrices, SubmitNodeCollector collector, Minecraft mc, Camera cam, List<FloatingLyrics.Item> ignored, FloatingLyrics.View v
   ) {
      if (v.message() != null) {
         return false;
      } else {
         long now = Util.getMillis();
         ModConfig c = ModConfig.get();
         Vec3 eye = cam.position();
         boolean fixed = c.lyricsWallFixed;
         String song = v.lines().isEmpty() ? "" : v.lines().get(0).text() + v.lines().size();
         if (!song.equals(placedSong)) {
            placedSong = song;
            PLACED.clear();
         }

         if (drawnFixed != null && drawnFixed != fixed) {
            for (FloatingLyrics.Placed p : PLACED) {
               if (fixed) {
                  p.spot = relSpot(p, eye, cam.xRot(), cam.yRot());
               } else {
                  toRelative(p, eye, cam.xRot(), cam.yRot());
               }
            }
         }

         drawnFixed = fixed;
         int idx = v.index();
         long fade = fadeMillis();
         PLACED.removeIf(px -> px.endAt != 0L && now - px.endAt >= fade);
         FloatingLyrics.Placed current = null;

         for (FloatingLyrics.Placed px : PLACED) {
            if (px.index == idx) {
               current = px;
            }
         }

         if (current == null && idx >= 0 && idx < v.lines().size()) {
            PLACED.removeIf(pxx -> pxx.index > idx);

            for (FloatingLyrics.Placed pxx : PLACED) {
               if (pxx.endAt == 0L) {
                  pxx.endAt = now;
               }
            }

            String text = shown(v.lines().get(idx).text());
            FloatingLyrics.Placed fresh = new FloatingLyrics.Placed(idx, text, (RANDOM.nextFloat() * 2.0F - 1.0F) * 9.0F, now);
            if (fixed) {
               fresh.spot = place(mc, eye, cam.xRot(), cam.yRot(), text, fresh.roll);
               fresh.size = lineSize(text, fresh.spot.wall());
            } else {
               placeRelative(fresh);
            }

            FloatingLyrics.Extent mine = extentOf(fresh, eye, fixed);
            PLACED.removeIf(pxxx -> extentOf(pxxx, eye, fixed).overlaps(mine));
            PLACED.add(fresh);
            current = fresh;
         }

         while (PLACED.size() > 5) {
            PLACED.remove(0);
         }

         if (PLACED.isEmpty()) {
            return true;
         } else {
            float base = c.lyricsOpacity * (v.playing() ? 1.0F : 0.6F);

            for (FloatingLyrics.Placed pxxx : PLACED) {
               FloatingLyrics.Spot s = fixed ? pxxx.spot : relSpot(pxxx, eye, cam.xRot(), cam.yRot());
               if (s != null) {
                  if (c.lyricsWords) {
                     boolean script = wordScript(s.wall());
                     List<FloatingLyrics.Item> items = wordItems(pxxx, v, now, pxxx == current, base, script);
                     if (pxxx == current) {
                        prepaintNext(v, script);
                     }

                     if (!items.isEmpty()) {
                        drawAt(matrices, collector, eye, s, pxxx.roll, items, 1.0F, pxxx == current);
                     }
                  } else {
                     List<FloatingLyrics.Item> itemsx = new ArrayList<>();
                     if (pxxx == current) {
                        float e = Mth.clamp((float)(now - pxxx.at) / 380.0F, 0.0F, 1.0F);
                        float scale = "none".equals(c.lyricsAnimation) ? 1.0F : 0.78F + 0.22F * easeOutBack(e);
                        float a = base * ("none".equals(c.lyricsAnimation) ? 1.0F : ease(e));
                        FloatingLyrics.Img cur = image(pxxx.text, true);
                        FloatingLyrics.Img dim = c.lyricsKaraoke ? image(pxxx.text, true, true) : null;
                        if (cur != null && dim != null) {
                           float k = karaoke(v);
                           itemsx.add(new FloatingLyrics.Item(dim, 0.0F, 0.0F, scale / dim.rowPx(), a));
                           if (k > 0.001F) {
                              itemsx.add(
                                 new FloatingLyrics.Item(
                                    cur, 0.0F, 0.0F, scale / cur.rowPx(), a, Math.min(1.0F, (cur.pad() + k * (cur.w() - 2.0F * cur.pad())) / cur.w())
                                 )
                              );
                           }
                        } else if (cur != null) {
                           itemsx.add(new FloatingLyrics.Item(cur, 0.0F, 0.0F, scale / cur.rowPx(), a));
                        }
                     } else {
                        float age = pxxx.endAt == 0L ? 0.0F : (float)(now - pxxx.endAt) / (float)Math.max(1L, fade);
                        float keep = age < 0.35F ? 1.0F : 1.0F - (age - 0.35F) / 0.65F;
                        float a = base * Mth.clamp(0.4F + c.lyricsOthersAlpha, 0.5F, 0.85F) * Mth.clamp(keep, 0.0F, 1.0F);
                        FloatingLyrics.Img img = image(pxxx.text, false);
                        if (img != null) {
                           itemsx.add(new FloatingLyrics.Item(img, 0.0F, 0.0F, 0.92F / img.rowPx(), Math.min(1.0F, a)));
                        }
                     }

                     if (!itemsx.isEmpty()) {
                        drawAt(matrices, collector, eye, s, pxxx.roll, itemsx, 1.0F, pxxx == current);
                     }
                  }
               }
            }

            return true;
         }
      }
   }

   private static long fadeMillis() {
      return Math.round(ModConfig.get().lyricsFade * 1000.0F);
   }

   private static boolean wordScript(boolean wall) {
      String font = ModConfig.get().lyricsWordFont;
      return "script".equals(font) || "auto".equals(font) && !wall;
   }

   private static float[] lineSize(String text, boolean wall) {
      if (!ModConfig.get().lyricsWords) {
         return new float[]{text.length() * 0.5F + 0.6F, 1.2F};
      } else {
         FloatingLyrics.WordLine l = layoutWords(text, wordScript(wall), 1L);
         return new float[]{l.width() * 1.45F + 1.0F, l.height() * 1.45F + 0.6F};
      }
   }

   private static FloatingLyrics.Extent extent(float yaw, float pitch, float degPerU, float[] size, float roll) {
      float sin = Math.abs(Mth.sin(roll * (float) (Math.PI / 180.0)));
      float cos = Math.abs(Mth.cos(roll * (float) (Math.PI / 180.0)));
      return new FloatingLyrics.Extent(yaw, pitch, (size[0] * cos + size[1] * sin) / 2.0F * degPerU, (size[0] * sin + size[1] * cos) / 2.0F * degPerU);
   }

   private static FloatingLyrics.Extent extentAt(FloatingLyrics.Spot s, Vec3 eye, float[] size, float roll) {
      Vec3 to = s.pos().subtract(eye);
      double d = Math.max(1.0, to.length());
      return extent(
         (float)Math.toDegrees(Math.atan2(-to.x, to.z)),
         (float)Math.toDegrees(Math.asin(Mth.clamp(to.y / d, -1.0, 1.0))),
         (float)Math.toDegrees(Math.atan(s.unit() / d)),
         size,
         roll
      );
   }

   private static FloatingLyrics.Extent extentOf(FloatingLyrics.Placed p, Vec3 eye, boolean fixed) {
      return fixed ? extentAt(p.spot, eye, p.size, p.roll) : extent(p.relYaw, p.relPitch, 3.4F * ModConfig.get().lyricsSize, p.size, p.roll);
   }

   static String[] words(String text) {
      FloatingLyrics.WordSplit[] cache = WORD_CACHE;

      for (int i = 0; i < cache.length; i++) {
         FloatingLyrics.WordSplit w = cache[i];
         if (w != null && w.text().equals(text)) {
            return w.words();
         }
      }

      String t = text.trim();
      String[] out = t.isEmpty() ? new String[0] : t.split("\\s+");
      synchronized (cache) {
         cache[wordNext] = new FloatingLyrics.WordSplit(text, out);
         wordNext = (wordNext + 1) % cache.length;
         return out;
      }
   }

   static double[] wordStarts(List<Lyrics.Line> lines, int i, int count) {
      double[] s = new double[count];
      if (i >= 0 && i < lines.size() && count != 0) {
         String[] ws = words(shown(lines.get(i).text()));
         double t0 = lines.get(i).time();
         double t1 = i + 1 < lines.size() ? lines.get(i + 1).time() : t0 + 4.0;
         int total = 0;

         for (String w : ws) {
            total += w.length() + 1;
         }

         double need = Math.max(1.2, total * 0.075);
         double dur = Math.max(0.3, Math.min(t1 - t0 - 0.15, need));
         int acc = 0;

         for (int k = 0; k < count; k++) {
            s[k] = t0 + dur * acc / Math.max(1, total);
            if (k < ws.length) {
               acc += ws[k].length() + 1;
            }
         }

         return s;
      } else {
         return s;
      }
   }

   static int currentWord(FloatingLyrics.View v, int count) {
      double[] s = wordStarts(v.lines(), v.index(), count);
      int k = -1;

      for (int i = 0; i < count; i++) {
         if (v.pos() >= s[i]) {
            k = i;
         }
      }

      return k;
   }

   private static String firstInstalled(String[] names) {
      if (installed == null) {
         installed = new HashSet<>(List.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
      }

      for (String n : names) {
         if (installed.contains(n)) {
            return n;
         }
      }

      return "SansSerif";
   }

   private static Font wordFont(boolean script, String text) {
      Font f = script
         ? new Font(firstInstalled(SCRIPT_FONTS), 1, 64)
         : new Font(firstInstalled(CAPS_FONTS), 2, 64).deriveFont(AffineTransform.getShearInstance(-0.14, 0.0));
      if (f.canDisplayUpTo(text) >= 0) {
         f = new Font("Segoe UI Symbol", 1, 64);
      }

      if (f.canDisplayUpTo(text) >= 0) {
         f = new Font("Dialog", 1, 64);
      }

      return f;
   }

   private static FloatingLyrics.WordLine layoutWords(String text, boolean script, long seed) {
      String[] ws = words(script ? text : text.toUpperCase(Locale.ROOT));
      Random r = new Random(seed);
      float maxRow = script ? 7.6F : 8.4F;
      float gap = script ? 0.22F : 0.3F;
      float slope = -(0.03F + r.nextFloat() * 0.07F);
      List<float[]> raw = new ArrayList<>();
      float x = 0.0F;
      float rowY = 0.0F;
      float rowH = 0.0F;

      for (int k = 0; k < ws.length; k++) {
         String w = ws[k];
         int len = w.replaceAll("[^\\p{L}\\p{N}]", "").length();
         float s = k == 0 ? 1.35F : (len >= 6 ? 1.2F : (len <= 2 ? 0.78F : (len <= 3 ? 0.88F : 1.0F)));
         if (!script) {
            s *= 1.08F;
         }

         s *= 0.94F + r.nextFloat() * 0.12F;
         Font f = wordFont(script, w);
         LineMetrics lm = f.getLineMetrics(w, FRC);
         float wU = (float)f.getStringBounds(w, FRC).getWidth() / (lm.getAscent() + lm.getDescent()) * s;
         if (x > 0.0F && x + wU > maxRow) {
            rowY -= Math.max(rowH, 0.9F) * 0.92F;
            x = 0.3F + r.nextFloat() * 0.6F;
            rowH = 0.0F;
         }

         float cx = x + wU / 2.0F;
         float cy = rowY + (s - 1.0F) * 0.35F + (r.nextFloat() - 0.5F) * 0.08F + cx * slope;
         raw.add(new float[]{cx, cy, wU, s});
         x += wU + gap;
         rowH = Math.max(rowH, s);
      }

      float minX = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;

      for (float[] p : raw) {
         minX = Math.min(minX, p[0] - p[2] / 2.0F);
         maxX = Math.max(maxX, p[0] + p[2] / 2.0F);
         minY = Math.min(minY, p[1] - p[3] / 2.0F);
         maxY = Math.max(maxY, p[1] + p[3] / 2.0F);
      }

      float mx = (minX + maxX) / 2.0F;
      float my = (minY + maxY) / 2.0F;
      List<FloatingLyrics.WordPos> out = new ArrayList<>();

      for (int k = 0; k < raw.size(); k++) {
         float[] p = raw.get(k);
         out.add(new FloatingLyrics.WordPos(ws[k], p[0] - mx, p[1] - my, p[3]));
      }

      return new FloatingLyrics.WordLine(out, script, raw.isEmpty() ? 0.0F : maxX - minX, raw.isEmpty() ? 0.0F : maxY - minY);
   }

   private static List<FloatingLyrics.Item> wordItems(FloatingLyrics.Placed p, FloatingLyrics.View v, long now, boolean current, float base, boolean script) {
      ModConfig c = ModConfig.get();
      if (p.words == null || p.words.script() != script) {
         p.words = layoutWords(p.text, script, p.at * 31L + p.index);
      }

      List<FloatingLyrics.WordPos> ws = p.words.words();
      List<FloatingLyrics.Item> out = new ArrayList<>();
      float lineAlpha = base;
      if (!current) {
         float age = p.endAt == 0L ? 0.0F : (float)(now - p.endAt) / (float)Math.max(1L, fadeMillis());
         lineAlpha = base * Mth.clamp(age < 0.3F ? 1.0F : 1.0F - (age - 0.3F) / 0.7F, 0.0F, 1.0F);
         if (lineAlpha <= 0.01F) {
            return out;
         }
      }

      double[] starts = current ? wordStarts(v.lines(), p.index, ws.size()) : null;
      boolean anim = !"none".equals(c.lyricsAnimation);

      for (int k = 0; k < ws.size(); k++) {
         FloatingLyrics.WordPos w = ws.get(k);
         FloatingLyrics.Img img = wordImage(w.text(), script);
         float age = 10.0F;
         if (current) {
            if (v.pos() < starts[k]) {
               continue;
            }

            age = (float)(v.pos() - starts[k]);
         }

         if (img != null) {
            float a = lineAlpha * (anim ? ease(age / 0.12F) : 1.0F);
            float pop = anim ? 1.0F + 0.45F * (1.0F - ease(age / 0.28F)) : 1.0F;
            float drop = anim ? (1.0F - ease(age / 0.22F)) * 0.18F : 0.0F;
            out.add(new FloatingLyrics.Item(img, w.x() * 1.45F, (w.y() + drop) * 1.45F, w.scale() * 1.45F * pop / img.rowPx(), Math.min(1.0F, a)));
         }
      }

      return out;
   }

   private static List<FloatingLyrics.Item> anchoredWords(FloatingLyrics.View v) {
      ModConfig c = ModConfig.get();
      long now = Util.getMillis();
      int idx = v.index();
      String text = idx >= 0 && idx < v.lines().size() ? shown(v.lines().get(idx).text()) : null;
      if (anchorLine != null && (anchorLine.index != idx || !anchorLine.text.equals(text))) {
         anchorLine.endAt = now;
         ANCHOR_OLD.add(0, anchorLine);
         anchorLine = null;
      }

      if (text != null && anchorLine == null) {
         anchorLine = new FloatingLyrics.Placed(idx, text, 0.0F, now);
      }

      long fade = fadeMillis();
      ANCHOR_OLD.removeIf(ox -> now - ox.endAt >= fade);

      while (ANCHOR_OLD.size() > c.lyricsPast) {
         ANCHOR_OLD.remove(ANCHOR_OLD.size() - 1);
      }

      boolean script = wordScript(false);
      float base = c.lyricsOpacity * (v.playing() ? 1.0F : 0.6F);
      List<FloatingLyrics.Item> out = new ArrayList<>();
      float top = 0.0F;
      if (anchorLine != null) {
         out.addAll(wordItems(anchorLine, v, now, true, base, script));
         prepaintNext(v, script);
         top = anchorLine.words.height() * 1.45F / 2.0F;
      }

      float dt = Math.min(0.25F, (float)(now - anchorFrame) / 1000.0F);
      anchorFrame = now;
      boolean anim = !"none".equals(c.lyricsAnimation);

      for (FloatingLyrics.Placed o : ANCHOR_OLD) {
         List<FloatingLyrics.Item> items = wordItems(o, v, now, false, base * c.lyricsOthersAlpha, script);
         float h = o.words.height() * 1.45F;
         float target = top + h / 2.0F + 0.5F;
         o.lift = anim ? o.lift + (target - o.lift) * (1.0F - (float)Math.exp(-dt * 10.0F)) : target;

         for (FloatingLyrics.Item it : items) {
            out.add(new FloatingLyrics.Item(it.img(), it.x(), it.y() + o.lift, it.unitPerPx(), it.alpha(), it.uMax()));
         }

         top = target + h / 2.0F;
      }

      return out;
   }

   private static void prepaintNext(FloatingLyrics.View v, boolean script) {
      int i = v.index() + 1;
      if (i >= 0 && i < v.lines().size()) {
         for (String w : words(shown(v.lines().get(i).text()))) {
            wordImage(script ? w : w.toUpperCase(Locale.ROOT), script);
         }
      }
   }

   private static FloatingLyrics.Spot relSpot(FloatingLyrics.Placed p, Vec3 eye, float pitch, float yaw) {
      Vec3 dir = Vec3.directionFromRotation(Mth.clamp(pitch + p.relPitch, -89.0F, 89.0F), yaw + p.relYaw);
      return facing(eye, eye.add(dir.scale(p.dist)), p.dist, 0.0F, true);
   }

   private static void toRelative(FloatingLyrics.Placed p, Vec3 eye, float pitch, float yaw) {
      if (p.spot != null) {
         Vec3 to = p.spot.pos().subtract(eye);
         double d = Math.max(3.0, to.length());
         float py = (float)Math.toDegrees(-Math.asin(Mth.clamp(to.y / d, -1.0, 1.0)));
         float yw = (float)Math.toDegrees(Math.atan2(-to.x, to.z));
         p.relYaw = Mth.clamp(Mth.wrapDegrees(yw - yaw), -40.0F, 40.0F);
         p.relPitch = Mth.clamp(py - pitch, -25.0F, 25.0F);
         p.dist = (float)Math.min(d, 18.0);
      }
   }

   private static void placeRelative(FloatingLyrics.Placed p) {
      float bestYaw = 0.0F;
      float bestPitch = 0.0F;
      boolean words = ModConfig.get().lyricsWords;
      float deg = 3.4F * ModConfig.get().lyricsSize;
      p.size = lineSize(p.text, false);
      float bestScore = -1.0F;

      for (int tryNo = 0; tryNo < 24; tryNo++) {
         float yw = tryNo == 0 && PLACED.isEmpty() ? 0.0F : (RANDOM.nextFloat() * 2.0F - 1.0F) * (words ? 30.0F : 26.0F);
         float pt = (RANDOM.nextFloat() * 2.0F - 1.0F) * (words ? 18.0F : 11.0F);
         FloatingLyrics.Extent mine = extent(yw, pt, deg, p.size, p.roll);
         float score = Float.MAX_VALUE;

         for (FloatingLyrics.Placed o : PLACED) {
            score = Math.min(score, mine.clearance(extent(o.relYaw, o.relPitch, deg, o.size, o.roll)));
         }

         if (score > bestScore) {
            bestScore = score;
            bestYaw = yw;
            bestPitch = pt;
         }

         if (score >= 1.0F) {
            break;
         }
      }

      p.relYaw = bestYaw;
      p.relPitch = bestPitch;
      p.dist = 12.0F;
   }

   private static FloatingLyrics.Spot place(Minecraft mc, Vec3 eye, float pitch, float yaw, String text, float roll) {
      ModConfig c = ModConfig.get();
      double reach = maxReach(mc);
      FloatingLyrics.Spot fallback = null;
      float[] wallSize = lineSize(text, true);
      float[] freeSize = lineSize(text, false);
      float spread = c.lyricsWords ? 18.0F : 9.0F;

      for (int tryNo = 0; tryNo < 24; tryNo++) {
         float side = tryNo == 0 && PLACED.isEmpty() ? 0.0F : (RANDOM.nextFloat() * 2.0F - 1.0F) * 32.0F;
         float up = Mth.clamp(pitch, -60.0F, 30.0F) + (RANDOM.nextFloat() * 2.0F - 1.0F) * spread;
         Vec3 dir = Vec3.directionFromRotation(up, yaw + side);
         BlockHitResult hit = mc.level
            .clip(new ClipContext(eye, eye.add(dir.scale(reach)), Block.COLLIDER, Fluid.NONE, mc.player));
         FloatingLyrics.Spot s = null;
         if (hit.getType() == Type.BLOCK) {
            double d = hit.getLocation().distanceTo(eye);
            Direction face = hit.getDirection();
            if (d >= 2.5 && face.getAxis().isHorizontal() && d < 28.0 && flatWall(mc, hit.getBlockPos(), face)) {
               float unit = (float)(0.5 + d * 0.03) * c.lyricsSize;
               Vec3 at = fitOnWall(mc, hit.getBlockPos(), face, hit.getLocation(), wallSize[0] * unit);
               float tall = (wallSize[1] + wallSize[0] * Math.abs(Mth.sin(roll * (float) (Math.PI / 180.0)))) * unit;
               at = at.add(0.0, fitHeight(mc, hit.getBlockPos(), face, at.y, tall), 0.0);
               s = new FloatingLyrics.Spot(
                  at.add(face.getStepX() * 0.04, 0.0, face.getStepZ() * 0.04),
                  (float)face.getStepX(),
                  0.0F,
                  (float)face.getStepZ(),
                  true,
                  unit
               );
            } else if (d >= 14.0) {
               s = facing(eye, hit.getLocation(), d, 1.4F, false);
            }
         } else {
            double d = skyDistance(mc);
            s = facing(eye, eye.add(dir.scale(d)), d, 0.0F, true);
         }

         if (s != null && !crowded(extentAt(s, eye, s.wall() ? wallSize : freeSize, roll), eye)) {
            return s;
         }

         if (s != null && fallback == null) {
            fallback = s;
         }
      }

      if (fallback != null) {
         return fallback;
      } else {
         Vec3 dirx = Vec3.directionFromRotation(Mth.clamp(pitch, -20.0F, 20.0F), yaw);
         return facing(eye, eye.add(dirx.scale(10.0)), 10.0, 0.0F, true);
      }
   }

   private static double skyDistance(Minecraft mc) {
      float rd = mc.options.getEffectiveRenderDistance() * 16.0F;
      float fogStart = rd - Mth.clamp(rd / 10.0F, 4.0F, 64.0F);
      return Mth.clamp(fogStart * 0.7F, 16.0F, 56.0F);
   }

   private static FloatingLyrics.Spot facing(Vec3 eye, Vec3 at, double d, float lift, boolean full) {
      float unit = (float)(d * Math.tan(Math.toRadians(3.4 * ModConfig.get().lyricsSize)));
      Vec3 back = eye.subtract(at);
      if (!full) {
         back = new Vec3(back.x, 0.0, back.z);
      }

      double len = Math.max(1.0E-4, back.length());
      float nx = (float)(back.x / len);
      float ny = (float)(back.y / len);
      float nz = (float)(back.z / len);
      double hl = Math.max(1.0E-4, Math.sqrt(nx * nx + nz * nz));
      return new FloatingLyrics.Spot(at.add(nx / hl * 0.6 * (full ? 0 : 1), lift * unit, nz / hl * 0.6 * (full ? 0 : 1)), nx, ny, nz, false, unit);
   }

   private static boolean crowded(FloatingLyrics.Extent e, Vec3 eye) {
      for (FloatingLyrics.Placed p : PLACED) {
         if (extentOf(p, eye, true).overlaps(e)) {
            return true;
         }
      }

      return false;
   }

   private static double maxReach(Minecraft mc) {
      return Math.min(96.0, mc.options.getEffectiveRenderDistance() * 16 * 0.7);
   }

   private static Vec3 fitOnWall(Minecraft mc, BlockPos pos, Direction face, Vec3 hit, float width) {
      Direction side = face.getClockWise();
      int[] reach = new int[2];

      for (int s = 0; s < 2; s++) {
         int dir = s == 0 ? 1 : -1;

         for (int k = 1; k <= 12; reach[s] = k++) {
            BlockPos b = pos.relative(side, k * dir);
            if (mc.level.getBlockState(b).isAir() || !mc.level.getBlockState(b.relative(face)).isAir()) {
               break;
            }
         }
      }

      double along = (hit.x - (pos.getX() + 0.5)) * side.getStepX() + (hit.z - (pos.getZ() + 0.5)) * side.getStepZ();
      double lo = -reach[1] - 0.5 + width / 2.0;
      double hi = reach[0] + 0.5 - width / 2.0;
      double target = lo <= hi ? Mth.clamp(along, lo, hi) : (lo + hi) / 2.0;
      double shift = target - along;
      return hit.add(side.getStepX() * shift, 0.0, side.getStepZ() * shift);
   }

   private static double fitHeight(Minecraft mc, BlockPos pos, Direction face, double y, float height) {
      int[] reach = new int[2];

      for (int s = 0; s < 2; s++) {
         int dir = s == 0 ? 1 : -1;

         for (int k = 1; k <= 12; reach[s] = k++) {
            BlockPos b = pos.above(k * dir);
            if (mc.level.getBlockState(b).isAir() || !mc.level.getBlockState(b.relative(face)).isAir()) {
               break;
            }
         }
      }

      double along = y - (pos.getY() + 0.5);
      double lo = -reach[1] - 0.5 + height / 2.0;
      double hi = reach[0] + 0.5 - height / 2.0;
      return (lo <= hi ? Mth.clamp(along, lo, hi) : lo) - along;
   }

   private static boolean flatWall(Minecraft mc, BlockPos pos, Direction face) {
      Direction side = face.getClockWise();
      int solid = 0;

      for (int dy = -1; dy <= 1; dy++) {
         for (int k = -2; k <= 2; k++) {
            BlockPos b = pos.relative(side, k).above(dy);
            if (!mc.level.getBlockState(b).isAir() && mc.level.getBlockState(b.relative(face)).isAir()) {
               solid++;
            }
         }
      }

      return solid >= 9;
   }

   private static void drawAt(
      PoseStack matrices, SubmitNodeCollector collector, Vec3 eye, FloatingLyrics.Spot s, float roll, List<FloatingLyrics.Item> items, float alpha, boolean light
   ) {
      if (!(alpha <= 0.01F)) {
         ModConfig c = ModConfig.get();
         matrices.pushPose();
         matrices.translate(s.pos().x - eye.x, s.pos().y - eye.y, s.pos().z - eye.z);
         matrices.mulPose(Axis.YP.rotation((float)Math.atan2(s.nx(), s.nz())));
         matrices.mulPose(Axis.XP.rotation(-((float)Math.asin(Mth.clamp(s.ny(), -1.0F, 1.0F)))));
         matrices.mulPose(Axis.ZP.rotationDegrees(roll));
         matrices.scale(s.unit(), s.unit(), s.unit());
         if (c.lyricsWallLight && light && s.wall()) {
            float minY = 0.0F;
            float maxY = 0.0F;
            float maxW = 2.0F;
            float a0 = 0.0F;

            for (FloatingLyrics.Item it : items) {
               float h = it.img().h() * it.unitPerPx();
               float w = it.img().w() * it.unitPerPx();
               minY = Math.min(minY, it.y() - h / 2.0F);
               maxY = Math.max(maxY, it.y() + h / 2.0F);
               maxW = Math.max(maxW, w);
               a0 = Math.max(a0, it.alpha());
            }

            ensureWallLight();
            float a = 0.42F * alpha * a0;
            int color = Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F) << 24 | colors()[1] & 16777215;
            float lw = maxW * 1.45F;
            float lh = (maxY - minY) * 1.9F + 1.2F;
            float ly = (maxY + minY) / 2.0F - lh / 2.0F;
            matrices.pushPose();
            matrices.translate(0.0F, 0.0F, -0.02F / s.unit());
            collector.submitCustomGeometry(matrices, Compat.glow(WALL_LIGHT), (pose, vc) -> quad(vc, pose, -lw / 2.0F, ly, lw, lh, color, 1.0F));
            matrices.popPose();
         }

         for (FloatingLyrics.Item it : items) {
            float w = it.img().w() * it.unitPerPx();
            float h = it.img().h() * it.unitPerPx();
            float x0 = it.x() - w / 2.0F;
            float y0 = it.y() - h / 2.0F;
            int color = Math.round(Mth.clamp(it.alpha() * alpha, 0.0F, 1.0F) * 255.0F) << 24 | 16777215;
            float u = it.uMax();
            boolean through = !s.wall() && c.lyricsThroughBlocks;
            collector.submitCustomGeometry(matrices, Compat.lyricsText(it.img().id(), through), (pose, vc) -> quad(vc, pose, x0, y0, w, h, color, u));
         }

         matrices.popPose();
      }
   }

   private static void ensureWallLight() {
      if (!wallLightReady) {
         wallLightReady = true;
         int w = 128;
         int h = 64;
         NativeImage img = new NativeImage(w, h, false);

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               float dx = (x + 0.5F - w / 2.0F) / (w / 2.0F);
               float dy = (y + 0.5F - h / 2.0F) / (h / 2.0F);
               float d = (float)Math.sqrt(dx * dx + dy * dy);
               float v = d >= 1.0F ? 0.0F : (float)Math.pow(1.0F - d, 1.8F);
               int a = Math.round(v * 255.0F);
               img.setPixel(x, y, a << 24 | 16777215);
            }
         }

         Minecraft.getInstance().getTextureManager().register(WALL_LIGHT, Compat.smoothTexture("lyrics wall light", img));
      }
   }

   private static void quad(VertexConsumer vc, Pose pose, float x, float y, float w, float h, int color, float uMax) {
      float ww = w * uMax;
      float[][] c = new float[][]{{x, y + h, 0.0F, 0.0F}, {x + ww, y + h, uMax, 0.0F}, {x + ww, y, uMax, 1.0F}, {x, y, 0.0F, 1.0F}};

      for (int side = 0; side < 2; side++) {
         for (int i = 0; i < 4; i++) {
            float[] p = c[side == 0 ? 3 - i : i];
            vc.addVertex(pose, p[0], p[1], 0.0F)
               .setColor(color)
               .setUv(p[2], p[3])
               .setLight(15728880)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setNormal(pose, 0.0F, 0.0F, 1.0F);
         }
      }
   }

   public static void drawPreview(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      ctx.fillGradient(x1, y1, x2, y2, -16052176, -13952179);
      MediaSession.Track t = MediaSession.chosen();
      FloatingLyrics.View v = t != null && Lyrics.status() == Lyrics.Status.SYNCED ? view() : null;
      if (v == null) {
         v = sample();
      }

      float minY = 0.0F;
      float maxY = 0.0F;
      float maxW = 1.0F;
      ModConfig c = ModConfig.get();
      List<FloatingLyrics.Item> items;
      if (c.lyricsWords && v.message() == null) {
         int idx = v.index();
         String text = idx >= 0 && idx < v.lines().size() ? shown(v.lines().get(idx).text()) : "♪ ♪ ♪";
         if (previewPlaced == null || previewPlaced.index != idx || !previewPlaced.text.equals(text)) {
            previewPlaced = new FloatingLyrics.Placed(idx, text, 0.0F, Util.getMillis());
         }

         items = wordItems(previewPlaced, v, Util.getMillis(), idx >= 0, c.lyricsOpacity, !"caps".equals(c.lyricsWordFont));
         FloatingLyrics.WordLine wl = previewPlaced.words;
         maxW = wl.width() * 1.45F + 1.2F;
         minY = -wl.height() * 1.45F / 2.0F - 0.5F;
         maxY = wl.height() * 1.45F / 2.0F + 0.5F;
      } else {
         items = layout(v, PREVIEW_ANIM.progress(v));

         for (FloatingLyrics.Item it : items) {
            float h = it.img().h() * it.unitPerPx();
            float w = it.img().w() * it.unitPerPx();
            minY = Math.min(minY, it.y() - h / 2.0F);
            maxY = Math.max(maxY, it.y() + h / 2.0F);
            maxW = Math.max(maxW, w);
         }
      }

      float bw = x2 - x1 - 8;
      float bh = y2 - y1 - 8;
      float px = Math.min(bh / Math.max(1.0F, maxY - minY), bw / maxW);
      px = Math.min(px, 22.0F * ModConfig.get().lyricsSize);
      float cx = (x1 + x2) / 2.0F;
      float cy = (y1 + y2) / 2.0F + (maxY + minY) / 2.0F * px;
      ctx.enableScissor(x1, y1, x2, y2);

      for (FloatingLyrics.Item it : items) {
         float s = it.unitPerPx() * px;
         float w = it.img().w() * s;
         float h = it.img().h() * s;
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(cx + it.x() * px - w / 2.0F, cy - it.y() * px - h / 2.0F);
         m.scale(s, s);
         int color = Math.round(Mth.clamp(it.alpha(), 0.0F, 1.0F) * 255.0F) << 24 | 16777215;
         int cw = Math.max(1, Math.round(it.img().w() * it.uMax()));
         ctx.blit(RenderPipelines.GUI_TEXTURED, it.img().id(), 0, 0, 0.0F, 0.0F, cw, it.img().h(), cw, it.img().h(), it.img().w(), it.img().h(), color);
         m.popMatrix();
      }

      ctx.disableScissor();
   }

   private static String styleKey() {
      ModConfig c = ModConfig.get();
      int cover = MediaSession.coverReady() ? MediaSession.coverColor() : 0;
      if (styleKeyCache != null
         && Objects.equals(c.lyricsFont, skFont)
         && c.lyricsGlow == skGlow
         && c.lyricsShadow == skShadow
         && c.lyricsOutline == skOutline
         && Objects.equals(c.lyricsColors, skColors)
         && cover == skCover) {
         return styleKeyCache;
      } else {
         int[] col = colors();
         skFont = c.lyricsFont;
         skGlow = c.lyricsGlow;
         skShadow = c.lyricsShadow;
         skOutline = c.lyricsOutline;
         skColors = c.lyricsColors;
         skCover = cover;
         styleKeyCache = c.lyricsFont
            + "|"
            + Math.round(c.lyricsGlow * 20.0F)
            + "|"
            + c.lyricsShadow
            + "|"
            + c.lyricsOutline
            + "|"
            + Integer.toHexString(col[0])
            + Integer.toHexString(col[1])
            + Integer.toHexString(col[2]);
         return styleKeyCache;
      }
   }

   private static FloatingLyrics.Img image(String text, boolean active) {
      return image(text, active, false);
   }

   private static FloatingLyrics.Img image(String text, boolean active, boolean dim) {
      String style = styleKey();
      currentStyle = style;
      String key = style + (dim ? "|D|" : (active ? "|A|" : "|I|")) + text;
      FloatingLyrics.Img ready = IMAGES.get(key);
      if (ready != null) {
         return ready;
      } else {
         ModConfig c = ModConfig.get();
         TikTokTag.FontChoice font = fontChoice(c.lyricsFont);
         int[] col = colors();
         float glow = c.lyricsGlow;
         boolean shadow = c.lyricsShadow;
         boolean outline = c.lyricsOutline;
         return request(key, style, (info, rowPx) -> paint(text, active, dim, TikTokTag.family(font), col, glow, shadow, outline, info, rowPx));
      }
   }

   private static FloatingLyrics.Img wordImage(String text, boolean script) {
      String style = styleKey();
      currentStyle = style;
      String key = style + (script ? "|WS|" : "|WC|") + text;
      FloatingLyrics.Img ready = IMAGES.get(key);
      if (ready != null) {
         return ready;
      } else {
         int[] col = colors();
         float glow = ModConfig.get().lyricsGlow;
         return request(key, style, (info, rowPx) -> paintWord(text, script, col, glow, info, rowPx));
      }
   }

   private static FloatingLyrics.Img request(String key, String style, FloatingLyrics.Painter painter) {
      FloatingLyrics.Img img = IMAGES.get(key);
      if (img != null) {
         return img;
      } else {
         if (PAINTING.size() < 32 && PAINTING.add(key)) {
            Minecraft mc = Minecraft.getInstance();
            PAINTER.submit(() -> {
               if (!style.equals(currentStyle)) {
                  mc.execute(() -> PAINTING.remove(key));
               } else {
                  int[] info = new int[4];
                  float[] rowPx = new float[1];

                  NativeImage ni;
                  try {
                     BufferedImage bi = painter.paint(info, rowPx);
                     ni = new NativeImage(bi.getWidth(), bi.getHeight(), true);

                     for (int y = 0; y < bi.getHeight(); y++) {
                        for (int x = 0; x < bi.getWidth(); x++) {
                           ni.setPixel(x, y, bi.getRGB(x, y));
                        }
                     }
                  } catch (Throwable var10) {
                     mc.execute(() -> PAINTING.remove(key));
                     return;
                  }

                  mc.execute(() -> {
                     PAINTING.remove(key);
                     Identifier id = Identifier.fromNamespaceAndPath("astrax", "lyrics/line_" + counter++);
                     mc.getTextureManager().register(id, Compat.smoothTexture("lyrics line", ni));
                     IMAGES.put(key, new FloatingLyrics.Img(id, info[0], info[1], info[2], rowPx[0], info[3]));
                     Iterator<Entry<String, FloatingLyrics.Img>> it = IMAGES.entrySet().iterator();

                     while (IMAGES.size() > 120 && it.hasNext()) {
                        Identifier old = it.next().getValue().id();
                        it.remove();
                        mc.getTextureManager().release(old);
                     }
                  });
               }
            });
         }

         return null;
      }
   }

   private static TikTokTag.FontChoice fontChoice(String id) {
      for (TikTokTag.FontChoice f : TikTokTag.FONTS) {
         if (f.id().equals(id) && !f.families().isEmpty()) {
            return f;
         }
      }

      return TikTokTag.FONTS.get(1);
   }

   static BufferedImage paint(
      String text, boolean active, boolean dim, String family, int[] col, float glow, boolean shadow, boolean outline, int[] info, float[] rowPx
   ) {
      int px = active ? 64 : 44;
      Font font = new Font(family, 1, px);
      if (font.canDisplayUpTo(text) >= 0) {
         font = new Font("Segoe UI Symbol", 1, px);
      }

      if (font.canDisplayUpTo(text) >= 0) {
         font = new Font("Dialog", 1, px);
      }

      FontRenderContext frc = new FontRenderContext(null, true, true);
      List<String> rows = wrap(text, font, frc, px * 17.0F);
      LineMetrics lm = font.getLineMetrics(text, frc);
      float ascent = lm.getAscent();
      float rowH = lm.getAscent() + lm.getDescent();
      float maxW = 1.0F;
      float[] widths = new float[rows.size()];

      for (int i = 0; i < rows.size(); i++) {
         widths[i] = (float)font.getStringBounds(rows.get(i), frc).getWidth();
         maxW = Math.max(maxW, widths[i]);
      }

      int pad = Math.round(px * (active ? 0.45F : 0.22F));
      int w = (int)Math.ceil(maxW) + pad * 2;
      int h = (int)Math.ceil(rowH * rows.size()) + pad * 2;
      Area shape = new Area();

      for (int i = 0; i < rows.size(); i++) {
         float x = pad + (maxW - widths[i]) / 2.0F;
         float y = pad + ascent + i * rowH;
         shape.add(new Area(font.createGlyphVector(frc, rows.get(i)).getOutline(x, y)));
      }

      int[] fill = (int[])col.clone();
      if (!active) {
         for (int i = 0; i < 3; i++) {
            fill[i] = mix(col[i], -1, 0.5F);
         }
      }

      if (dim) {
         for (int i = 0; i < 3; i++) {
            fill[i] = mix(col[i], -14015424, 0.42F) & 16777215 | -671088640;
         }
      }

      Paint gradient = new LinearGradientPaint(
         pad,
         0.0F,
         Math.max(pad + 1, w - pad),
         0.0F,
         new float[]{0.0F, 0.5F, 1.0F},
         new Color[]{new Color(fill[0], true), new Color(fill[1], true), new Color(fill[2], true)}
      );
      BufferedImage out = new BufferedImage(w, h, 3);
      Graphics2D g = graphics(out);
      if (shadow) {
         BufferedImage sh = new BufferedImage(w, h, 3);
         Graphics2D sg = graphics(sh);
         sg.setColor(new Color(10, 4, 24, active ? 200 : 150));
         sg.fill(AffineTransform.getTranslateInstance(px * 0.04, px * 0.06).createTransformedShape(shape));
         sg.dispose();
         blur(sh, Math.max(2, px / 16));
         g.drawImage(sh, 0, 0, null);
      }

      if (active && !dim && glow > 0.01F) {
         BufferedImage gl = new BufferedImage(w, h, 3);
         Graphics2D gg = graphics(gl);
         gg.setPaint(gradient);
         gg.fill(shape);
         gg.setStroke(new BasicStroke(px * 0.08F, 1, 1));
         gg.draw(shape);
         gg.dispose();
         BufferedImage wide = copy(gl);
         blur(wide, Math.max(3, px / 4));
         blur(gl, Math.max(2, px / 11));
         g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1.0F, glow * 1.15F)));
         g.drawImage(wide, 0, 0, null);
         g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1.0F, glow * 0.8F)));
         g.drawImage(gl, 0, 0, null);
         g.setComposite(AlphaComposite.SrcOver);
      }

      if (outline) {
         g.setColor(new Color(16, 8, 32, 235));
         g.setStroke(new BasicStroke(px * 0.1F, 1, 1));
         g.draw(shape);
      }

      g.setPaint(gradient);
      g.fill(shape);
      if (active && !dim) {
         g.setClip(shape);

         for (int i = 0; i < rows.size(); i++) {
            float top = pad + i * rowH;
            g.setPaint(new GradientPaint(0.0F, top, new Color(255, 255, 255, 105), 0.0F, top + rowH * 0.55F, new Color(255, 255, 255, 0)));
            g.fillRect(0, Math.round(top), w, Math.round(rowH * 0.6F));
         }

         g.setClip(null);
      }

      g.dispose();
      info[0] = w;
      info[1] = h;
      info[2] = rows.size();
      info[3] = pad;
      rowPx[0] = rowH;
      return out;
   }

   static BufferedImage paintWord(String text, boolean script, int[] col, float glow, int[] info, float[] rowPx) {
      Font font = wordFont(script, text);
      LineMetrics lm = font.getLineMetrics(text, FRC);
      float ascent = lm.getAscent();
      float rowH = ascent + lm.getDescent();
      Rectangle2D vb = font.createGlyphVector(FRC, text).getVisualBounds();
      float left = (float)Math.max(0.0, -vb.getMinX());
      float tw = (float)Math.max(font.getStringBounds(text, FRC).getWidth(), vb.getMaxX()) + left;
      int pad = Math.round(32.0F);
      int w = (int)Math.ceil(tw) + pad * 2;
      int h = (int)Math.ceil(rowH) + pad * 2;
      Shape shape = font.createGlyphVector(FRC, text).getOutline(pad + left, pad + ascent);
      float off = 4.8F;
      BufferedImage out = new BufferedImage(w, h, 3);
      Graphics2D g = graphics(out);
      if (glow > 0.01F) {
         BufferedImage gl = new BufferedImage(w, h, 3);
         Graphics2D gg = graphics(gl);
         gg.setColor(new Color(col[1], true));
         gg.fill(shape);
         gg.setStroke(new BasicStroke(6.4F, 1, 1));
         gg.draw(shape);
         gg.dispose();
         blur(gl, Math.max(3, 16));
         g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1.0F, glow * 0.95F)));
         g.drawImage(gl, 0, 0, null);
         g.setComposite(AlphaComposite.SrcOver);
      }

      g.setColor(new Color(col[2] & 16777215 | -436207616, true));
      g.fill(AffineTransform.getTranslateInstance(-off, -off * 0.6F).createTransformedShape(shape));
      g.setColor(new Color(col[0] & 16777215 | -436207616, true));
      g.fill(AffineTransform.getTranslateInstance(off, off * 0.8F).createTransformedShape(shape));
      g.setPaint(new GradientPaint(0.0F, pad, Color.WHITE, 0.0F, pad + rowH, new Color(mix(-1, col[1], 0.22F), true)));
      g.fill(shape);
      g.dispose();
      info[0] = w;
      info[1] = h;
      info[2] = 1;
      info[3] = pad;
      rowPx[0] = rowH;
      return out;
   }

   private static Graphics2D graphics(BufferedImage img) {
      Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
      return g;
   }

   private static List<String> wrap(String text, Font font, FontRenderContext frc, float maxW) {
      if (font.getStringBounds(text, frc).getWidth() <= maxW) {
         return List.of(text);
      } else {
         int mid = text.length() / 2;
         int best = -1;

         for (int d = 0; d < mid; d++) {
            if (mid - d > 0 && text.charAt(mid - d) == ' ') {
               best = mid - d;
               break;
            }

            if (mid + d < text.length() && text.charAt(mid + d) == ' ') {
               best = mid + d;
               break;
            }
         }

         return best < 0 ? List.of(text) : List.of(text.substring(0, best).trim(), text.substring(best + 1).trim());
      }
   }

   private static BufferedImage copy(BufferedImage src) {
      BufferedImage c = new BufferedImage(src.getWidth(), src.getHeight(), 3);
      System.arraycopy(
         ((DataBufferInt)src.getRaster().getDataBuffer()).getData(),
         0,
         ((DataBufferInt)c.getRaster().getDataBuffer()).getData(),
         0,
         src.getWidth() * src.getHeight()
      );
      return c;
   }

   private static void blur(BufferedImage img, int radius) {
      int w = img.getWidth();
      int h = img.getHeight();
      int[] px = ((DataBufferInt)img.getRaster().getDataBuffer()).getData();
      int[] tmp = new int[px.length];
      int r = Math.max(1, radius / 2);

      for (int pass = 0; pass < 3; pass++) {
         boxBlur(px, tmp, w, h, r, true);
         boxBlur(tmp, px, w, h, r, false);
      }
   }

   private static void boxBlur(int[] src, int[] dst, int w, int h, int r, boolean horizontal) {
      int len = horizontal ? w : h;
      int lines = horizontal ? h : w;
      int step = horizontal ? 1 : w;
      int lineStep = horizontal ? w : 1;
      float div = 2 * r + 1;

      for (int l = 0; l < lines; l++) {
         int base = l * lineStep;
         int sa = 0;
         int sr = 0;
         int sg = 0;
         int sb = 0;

         for (int i = -r; i <= r; i++) {
            int p = src[base + Mth.clamp(i, 0, len - 1) * step];
            sa += p >>> 24;
            sr += p >> 16 & 0xFF;
            sg += p >> 8 & 0xFF;
            sb += p & 0xFF;
         }

         for (int i = 0; i < len; i++) {
            dst[base + i * step] = Math.round(sa / div) << 24 | Math.round(sr / div) << 16 | Math.round(sg / div) << 8 | Math.round(sb / div);
            int out = src[base + Mth.clamp(i - r, 0, len - 1) * step];
            int in = src[base + Mth.clamp(i + r + 1, 0, len - 1) * step];
            sa += (in >>> 24) - (out >>> 24);
            sr += (in >> 16 & 0xFF) - (out >> 16 & 0xFF);
            sg += (in >> 8 & 0xFF) - (out >> 8 & 0xFF);
            sb += (in & 0xFF) - (out & 0xFF);
         }
      }
   }

   private static int mix(int a, int b, float t) {
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   private FloatingLyrics() {
   }

   private static final class Anim {
      String key = "";
      int index = Integer.MIN_VALUE;
      long changedAt;

      float progress(FloatingLyrics.View v) {
         String k = v.message() != null ? v.message() : (v.lines().isEmpty() ? "" : v.lines().get(0).text() + v.lines().size());
         if (!k.equals(this.key)) {
            this.key = k;
            this.index = v.index();
            this.changedAt = 0L;
         } else if (v.index() != this.index) {
            this.index = v.index();
            this.changedAt = Util.getMillis();
         }

         return this.changedAt != 0L && !"none".equals(ModConfig.get().lyricsAnimation)
            ? Math.min(1.0F, (float)(Util.getMillis() - this.changedAt) / 420.0F)
            : 1.0F;
      }
   }

   private record Extent(float yaw, float pitch, float halfW, float halfH) {
      float clearance(FloatingLyrics.Extent o) {
         return Math.max(Math.abs(Mth.wrapDegrees(this.yaw - o.yaw)) / (this.halfW + o.halfW), Math.abs(this.pitch - o.pitch) / (this.halfH + o.halfH));
      }

      boolean overlaps(FloatingLyrics.Extent o) {
         return this.clearance(o) < 1.0F;
      }
   }

   private record Img(Identifier id, int w, int h, int rows, float rowPx, int pad) {
   }

   private record Item(FloatingLyrics.Img img, float x, float y, float unitPerPx, float alpha, float uMax) {
      Item(FloatingLyrics.Img img, float x, float y, float unitPerPx, float alpha) {
         this(img, x, y, unitPerPx, alpha, 1.0F);
      }
   }

   private interface Painter {
      BufferedImage paint(int[] var1, float[] var2);
   }

   public record Palette(String id, String en, String de, int[] colors) {
   }

   private static final class Placed {
      final int index;
      final String text;
      final float roll;
      final long at;
      long endAt;
      FloatingLyrics.Spot spot;
      float relYaw;
      float relPitch;
      float dist;
      FloatingLyrics.WordLine words;
      float[] size = new float[]{1.0F, 1.0F};
      float lift;

      Placed(int index, String text, float roll, long at) {
         this.index = index;
         this.text = text;
         this.roll = roll;
         this.at = at;
      }
   }

   private record Spot(Vec3 pos, float nx, float ny, float nz, boolean wall, float unit) {
   }

   record View(List<Lyrics.Line> lines, int index, String message, boolean playing, double pos) {
      View(List<Lyrics.Line> lines, int index, String message, boolean playing) {
         this(lines, index, message, playing, 0.0);
      }
   }

   private record WordLine(List<FloatingLyrics.WordPos> words, boolean script, float width, float height) {
   }

   private record WordPos(String text, float x, float y, float scale) {
   }

   private record WordSplit(String text, String[] words) {
   }
}
