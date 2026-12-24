package com.astra.studio;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.fun.KillSounds;
import com.astra.studio.sound.OwnSounds;
import com.astra.studio.sound.SoundCatalog;
import com.astra.studio.sound.SoundStyles;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Help;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

public class SoundMakerScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int BOTTOM = 30;
   private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra Sound-Maker");
      t.setDaemon(true);
      return t;
   });
   private final Screen parent;
   private OwnSounds.Entry entry;
   private OwnSounds.Pcm src;
   private boolean dirty;
   private boolean loading;
   private String message;
   private boolean messageError;
   private long messageUntil;
   private long deleteArmedUntil;
   private boolean helpOpen;
   private long playStart;
   private float playLen;
   private float playPitch = 1.0F;
   private float playFrom;
   private final List<Path> pending;
   private EditBox nameField;
   private final List<SoundMakerScreen.Hot> hots = new ArrayList<>();
   private SoundMakerScreen.Drag drag;
   private int waveDrag;
   private float waveDownAt;
   private double waveDownX;
   private int mx;
   private int my;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int cx1;
   private int cx2;
   private int clipY1;
   private int clipY2;
   private int wx1;
   private int wy1;
   private int wx2;
   private int wy2;
   private float scroll;
   private float scrollTarget;
   /** Smooth scrolling at the same speed as the rest of Astra, at any frame rate. */
   private final long[] glideClock = new long[1];

   private float contentH;
   private boolean inContent;
   private float[] peaks;
   private int peaksW;

   public SoundMakerScreen(Screen parent, String entryId, List<Path> files) {
      super(Component.literal("Astra - Sound-Maker"));
      this.parent = parent;
      this.pending = new ArrayList<>(files);
      OwnSounds.Entry e = entryId == null ? null : OwnSounds.get(entryId);
      if (e != null) {
         this.open(e);
      }
   }

   private void open(OwnSounds.Entry e) {
      try {
         this.src = OwnSounds.source(e);
         this.entry = e.copy();
         this.dirty = false;
         this.peaks = null;
         if (this.nameField != null) {
            this.nameField.setValue(this.entry.name);
         }
      } catch (Exception var3) {
         this.show(Lang.t("Could not open: ", "Konnte nicht öffnen: ") + var3.getMessage(), true);
      }
   }

   private void newSound() {
      this.entry = null;
      this.src = null;
      this.peaks = null;
      this.dirty = false;
      if (this.nameField != null) {
         this.nameField.setValue("");
      }
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(400, this.vw - 16);
      this.ph = Math.min(340, this.vh - 16);
      int[] pos = this.windowPos("soundmaker", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.cx1 = this.px + 14;
      this.cx2 = this.px + this.pw - 14;
      this.clipY1 = this.py + 28 + 2;
      this.clipY2 = this.py + this.ph - 30 - 4;
      String old = this.nameField != null ? this.nameField.getValue() : (this.entry != null ? this.entry.name : "");
      this.nameField = new EditBox(this.font, this.cx1 + 30, this.py + this.ph - 22, 100, 14, Component.literal("Name"));
      this.nameField.setMaxLength(32);
      this.nameField.setValue(old);
      this.nameField.setResponder(s -> {
         if (this.entry != null && !s.equals(this.entry.name)) {
            this.entry.name = s;
            this.dirty = true;
         }
      });
      this.addRenderableWidget(this.nameField);
      if (!this.pending.isEmpty()) {
         List<Path> files = new ArrayList<>(this.pending);
         this.pending.clear();
         this.load(files);
      }
   }

   private void choose() {
      FileDialogs.chooseFiles(
         Lang.t("Choose a sound file", "Sounddatei wählen"), Lang.t("Sounds (OGG, WAV)", "Sounds (OGG, WAV)"), List.of("ogg", "wav", "mp3"), this::load
      );
   }

   public void onFilesDrop(List<Path> paths) {
      this.load(paths);
   }

   private void load(List<Path> files) {
      Path file = null;

      for (Path p : files) {
         if (OwnSounds.isAudio(p)) {
            file = p;
            break;
         }
      }

      if (file == null) {
         this.show(Lang.t("That is not a sound file (OGG or WAV).", "Das ist keine Sounddatei (OGG oder WAV)."), true);
      } else if (!this.loading) {
         this.loading = true;
         Path f = file;
         String base = f.getFileName().toString().replaceFirst("\\.[^.]*$", "").replace('_', ' ').strip();
         LOADER.execute(
            () -> {
               OwnSounds.Pcm pcm = null;
               String error = null;

               try {
                  pcm = OwnSounds.decode(f);
                  if (pcm.samples().length < 10) {
                     error = Lang.t("The file is empty.", "Die Datei ist leer.");
                  }
               } catch (OwnSounds.UnsupportedSound var7) {
                  error = var7.mp3
                     ? Lang.t(
                        "MP3 does not work - please save it as WAV or OGG first (e.g. with Audacity).",
                        "MP3 geht leider nicht - speicher sie vorher als WAV oder OGG (z. B. mit Audacity)."
                     )
                     : Lang.t("This file type does not work - please use WAV or OGG.", "Diese Art Datei geht nicht - bitte WAV oder OGG.");
               } catch (OutOfMemoryError | Exception var8) {
                  error = Lang.t("Could not read the file: ", "Konnte die Datei nicht lesen: ") + var8.getMessage();
               }

               OwnSounds.Pcm result = pcm;
               String err = error;
               this.minecraft
                  .execute(
                     () -> {
                        this.loading = false;
                        if (err != null) {
                           this.show(err, true);
                        } else {
                           this.src = result;
                           String name = base.isEmpty() ? Lang.t("My sound", "Mein Sound") : (base.length() > 32 ? base.substring(0, 32) : base);
                           this.entry = OwnSounds.fresh(result, OwnSounds.nextName(name));
                           this.nameField.setValue(this.entry.name);
                           this.peaks = null;
                           this.dirty = true;
                           this.show(
                              result.seconds() > 8.0F
                                 ? Lang.t(
                                    "Loaded. Pick the part you want (max. 8 seconds).", "Geladen. Such dir den Teil aus, den du willst (höchstens 8 Sekunden)."
                                 )
                                 : Lang.t("Loaded! Silence at the start and end was cut away.", "Geladen! Stille am Anfang und Ende wurde weggeschnitten."),
                              false
                           );
                           this.play();
                        }
                     }
                  );
            }
         );
      }
   }

   private void play() {
      if (this.src != null && this.entry != null) {
         short[] baked = OwnSounds.bake(this.src, this.entry);
         if (baked.length != 0) {
            OwnSounds.setPreview(baked, this.src.rate());
            SoundStyles.playOnce(OwnSounds.previewStyle(), 1.0F, 1.0F);
            this.playStart = Util.getMillis();
            this.playLen = (float)baked.length / this.src.rate();
            this.playPitch = Math.max(0.5F, Math.min(2.0F, this.entry.pitch));
            this.playFrom = this.entry.start;
         }
      }
   }

   private boolean save() {
      if (this.src != null && this.entry != null) {
         String name = this.nameField.getValue().strip();
         this.entry.name = name.isEmpty() ? OwnSounds.nextName(Lang.t("My sound", "Mein Sound")) : name;

         try {
            OwnSounds.Entry stored = OwnSounds.save(this.entry.copy(), this.src);
            this.entry = stored.copy();
            this.nameField.setValue(this.entry.name);
            this.dirty = false;
            this.show(Lang.t("Saved! Now pick below where it should play.", "Gespeichert! Jetzt unten wählen, wo er kommen soll."), false);
            return true;
         } catch (Exception var3) {
            this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + var3.getMessage(), true);
            return false;
         }
      } else {
         return false;
      }
   }

   private void delete() {
      if (this.entry != null && !this.entry.id.isEmpty()) {
         if (Util.getMillis() > this.deleteArmedUntil) {
            this.deleteArmedUntil = Util.getMillis() + 3000L;
         } else {
            OwnSounds.delete(this.entry.id);
            this.newSound();
            this.show(Lang.t("Deleted.", "Gelöscht."), false);
         }
      }
   }

   private void use(SoundCatalog.Category category) {
      if (!this.entry.id.isEmpty() && !this.dirty || this.save()) {
         boolean on = !OwnSounds.usedIn(category, this.entry);
         OwnSounds.use(category, this.entry, on);
         if (on) {
            SoundStyles.preview(category, SoundStyles.selected(category));
         }

         this.show(
            on
               ? Lang.t("Now your sound for: ", "Jetzt dein Sound bei: ") + Lang.t(category.en, category.de)
               : Lang.t(category.en, category.de) + Lang.t(": Minecraft again", ": wieder Minecraft"),
            false
         );
      }
   }

   private boolean isKillSound() {
      ModConfig c = ModConfig.get();
      return this.entry != null && !this.entry.id.isEmpty() && c.killSoundOn && c.killSound.equals("own:" + this.entry.id);
   }

   private void useAsKillSound() {
      if (!this.entry.id.isEmpty() && !this.dirty || this.save()) {
         ModConfig c = ModConfig.get();
         boolean on = !this.isKillSound();
         if (on) {
            c.killSound = "own:" + this.entry.id;
            c.killSoundOn = true;
         } else {
            c.killSound = "levelup";
         }

         c.save();
         if (on) {
            KillSounds.play();
         }

         this.show(on ? Lang.t("Now your kill sound!", "Jetzt dein Kill-Sound!") : Lang.t("Kill sound: Minecraft again", "Kill-Sound: wieder Minecraft"), false);
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 7000L;
   }

   private void changed() {
      this.dirty = true;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.mx = mx;
      this.my = my;
      this.hots.clear();
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * com.astra.gui.Glide.frame(this.glideClock);
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      Theme.gradientText(ctx, this.font, "♪ Sound-Maker", tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String back = Lang.t("Back", "Zurück");
      int bw = this.font.width(back) + 14;
      this.button(ctx, this.px + this.pw - 10 - bw, this.py + 7, bw, 14, back, false, this::onClose);
      this.button(ctx, this.px + this.pw - 10 - bw - 18, this.py + 7, 14, 14, "?", this.helpOpen, () -> this.helpOpen = !this.helpOpen);
      ctx.enableScissor(this.px + 2, this.clipY1, this.px + this.pw - 2, this.clipY2);
      int y = this.clipY1 + 6 - Math.round(this.scroll);
      this.inContent = true;

      try {
         y = this.drawContent(ctx, y);
      } finally {
         this.inContent = false;
      }

      this.contentH = y + Math.round(this.scroll) - this.clipY1;
      ctx.disableScissor();
      float maxScroll = Math.max(0.0F, this.contentH - (this.clipY2 - this.clipY1) + 6.0F);
      this.scrollTarget = Math.max(0.0F, Math.min(maxScroll, this.scrollTarget));
      if (maxScroll > 0.0F) {
         int track = this.clipY2 - this.clipY1 - 8;
         int bar = Math.max(16, Math.round(track * (this.clipY2 - this.clipY1) / (this.contentH + 6.0F)));
         int by = this.clipY1 + 4 + Math.round((track - bar) * (this.scroll / maxScroll));
         ctx.fill(this.px + this.pw - 6, by, this.px + this.pw - 4, by + bar, Theme.withAlpha(-1, 0.25F));
      }

      this.drawBottom(ctx);
      this.renderWidgets(ctx, mx, my, delta);
   }

   private int drawContent(GuiGraphics ctx, int y) {
      if (this.helpOpen) {
         y = this.help(ctx, y);
      }

      y = this.label(ctx, Lang.t("MY SOUNDS", "MEINE SOUNDS"), y);
      int sx = this.cx1;
      List<OwnSounds.Entry> all = OwnSounds.list();

      for (int i = -1; i < all.size(); i++) {
         OwnSounds.Entry s = i < 0 ? null : all.get(i);
         String text = s == null ? Lang.t("+ New", "+ Neu") : s.name;
         boolean on = s == null ? this.entry == null || this.entry.id.isEmpty() : this.entry != null && s.id.equals(this.entry.id);
         int cw = Math.min(this.cx2 - this.cx1, this.font.width(text) + 12);
         if (sx + cw > this.cx2) {
            sx = this.cx1;
            y += 18;
         }

         this.chip(ctx, sx, y, cw, text, on, s == null ? this::newSound : () -> this.open(s));
         sx += cw + 4;
      }

      y += 22;
      if (this.src != null && this.entry != null) {
         y = this.label(ctx, Lang.t("CUT", "ZUSCHNEIDEN"), y);
         this.wx1 = this.cx1;
         this.wx2 = this.cx2;
         this.wy1 = y;
         this.wy2 = y + 58;
         this.drawWave(ctx);
         y = this.wy2 + 3;
         float len = (this.entry.end - this.entry.start) / Math.max(0.5F, this.entry.pitch);
         String info = this.seconds(this.entry.start) + " – " + this.seconds(this.entry.end) + "   ·   " + Lang.t("length ", "Länge ") + this.seconds(len);
         Theme.smallText(ctx, this.font, info, this.cx1, y + 1, -10525067, 0.75F, false);
         y += 11;
         y = this.note(
            ctx,
            Lang.t(
               "Drag the edges to cut. Drag in the wave = pick a new part, click = listen.",
               "Ränder ziehen = zuschneiden. In der Welle ziehen = neuen Teil wählen, klicken = anhören."
            ),
            y
         );
         int third = (this.cx2 - this.cx1 - 8) / 3;
         this.button(ctx, this.cx1, y, third, 16, "▶ " + Lang.t("Listen", "Anhören"), true, this::play);
         this.button(ctx, this.cx1 + third + 4, y, third, 16, Lang.t("✂ Cut silence", "✂ Stille weg"), false, () -> {
            float[] cut = OwnSounds.autoTrim(this.src);
            this.entry.start = cut[0];
            this.entry.end = cut[1];
            this.changed();
            this.play();
         });
         this.button(ctx, this.cx1 + 2 * (third + 4), y, this.cx2 - this.cx1 - 2 * (third + 4), 16, Lang.t("Other file", "Andere Datei"), false, this::choose);
         y += 24;
         y = this.label(ctx, Lang.t("SOUND", "KLANG"), y);
         y = this.slider(
            ctx, y, Lang.t("Volume", "Lautstärke"), this.entry.gain, 0.0F, 2.0F, 0.05F, v -> Math.round(v * 100.0F) + " %", v -> this.entry.gain = v
         );
         y = this.toggle(
            ctx,
            y,
            Lang.t("Automatically loud enough (like Minecraft's sounds)", "Automatisch laut genug (wie Minecrafts Sounds)"),
            this.entry.normalize,
            v -> this.entry.normalize = v
         );
         y = this.slider(
            ctx,
            y,
            Lang.t("Pitch (higher = faster)", "Tonhöhe (höher = schneller)"),
            this.entry.pitch,
            0.5F,
            2.0F,
            0.05F,
            v -> Math.round(v * 100.0F) + " %",
            v -> this.entry.pitch = v
         );
         y = this.slider(ctx, y, Lang.t("Fade in", "Einblenden"), this.entry.fadeIn, 0.0F, 0.5F, 0.01F, this::seconds, v -> this.entry.fadeIn = v);
         y = this.slider(ctx, y, Lang.t("Fade out", "Ausblenden"), this.entry.fadeOut, 0.0F, 1.5F, 0.01F, this::seconds, v -> this.entry.fadeOut = v);
         y += 4;
         y = this.label(ctx, Lang.t("USE AS", "BENUTZEN ALS"), y);
         if (this.entry.id.isEmpty()) {
            y = this.note(ctx, Lang.t("Click one - the sound is saved first.", "Klick auf eins - der Sound wird dabei gespeichert."), y);
         }

         List<String> labels = new ArrayList<>();
         List<Runnable> actions = new ArrayList<>();
         List<Boolean> states = new ArrayList<>();
         labels.add(Lang.t("Kill sound", "Kill-Sound"));
         actions.add(this::useAsKillSound);
         states.add(this.isKillSound());

         for (SoundCatalog.Category c : SoundCatalog.Category.values()) {
            if ((!OwnSounds.styles(c).isEmpty() || SoundStyles.ownFiles(c).length != 0) && c != SoundCatalog.Category.OTHER) {
               labels.add(Lang.t(c.en, c.de));
               actions.add(() -> this.use(c));
               states.add(!this.entry.id.isEmpty() && OwnSounds.usedIn(c, this.entry));
            }
         }

         sx = this.cx1;

         for (int i = 0; i < labels.size(); i++) {
            String text = (states.get(i) ? "✔ " : "") + labels.get(i);
            int cw = Math.min(this.cx2 - this.cx1, this.font.width(text) + 12);
            if (sx + cw > this.cx2) {
               sx = this.cx1;
               y += 18;
            }

            this.chip(ctx, sx, y, cw, text, states.get(i), actions.get(i));
            sx += cw + 4;
         }

         return y + 22;
      } else {
         int h = 74;
         boolean hover = this.inside(this.cx1, y, this.cx2, y + h);
         Theme.round(ctx, this.cx1, y, this.cx2, y + h, hover ? Theme.CARD_HOVER : Theme.withAlpha(-1, 0.05F));
         Theme.outline(ctx, this.cx1, y, this.cx2, y + h, Theme.withAlpha(Theme.ACCENT_SOFT, hover ? 0.7F : 0.35F));
         String a = this.loading ? Lang.t("Loading …", "Lädt …") : Lang.t("Drop a sound file here or click", "Sounddatei hier reinziehen oder klicken");
         ctx.drawString(this.font, a, (this.cx1 + this.cx2 - this.font.width(a)) / 2, y + 24, -920842, false);
         String b = Lang.t(
            "OGG or WAV · e.g. a sound you recorded or cut yourself", "OGG oder WAV · z. B. ein Sound, den du selbst aufgenommen oder geschnitten hast"
         );
         Theme.smallText(
            ctx,
            this.font,
            Theme.ellipsize(this.font, b, Math.round((this.cx2 - this.cx1 - 10) / 0.75F)),
            (this.cx1 + this.cx2) / 2.0F - Math.min(this.font.width(b), Math.round((this.cx2 - this.cx1 - 10) / 0.75F)) * 0.375F,
            y + 40,
            -10525067,
            0.75F,
            false
         );
         this.hot(this.cx1, y, this.cx2, y + h, this::choose);
         y += h + 8;
         return this.note(
            ctx,
            Lang.t(
               "Tip: short sounds (under 1 second) feel best for hits. Kill sounds may be longer.",
               "Tipp: Kurze Sounds (unter 1 Sekunde) fühlen sich beim Schlagen am besten an. Kill-Sounds dürfen länger sein."
            ),
            y
         );
      }
   }

   private int help(GuiGraphics ctx, int y) {
      y += 6;
      String[] lines = Help.text("soundmaker");
      int startY = y;

      for (String l : lines) {
         y = this.noteAt(ctx, l, y, this.cx1 + 6, this.cx2 - 6, -6511697);
      }

      int h = y - y + 2;
      Theme.round(ctx, this.cx1, y, this.cx2, y + h, Theme.withAlpha(Theme.ACCENT_A, 0.14F));
      y = startY;

      for (String l : lines) {
         y = this.noteAt(ctx, l, y, this.cx1 + 6, this.cx2 - 6, -920842);
      }

      return y + h + 8;
   }

   private void drawWave(GuiGraphics ctx) {
      int w = this.wx2 - this.wx1;
      int mid = (this.wy1 + this.wy2) / 2;
      int half = (this.wy2 - this.wy1) / 2 - 2;
      if (this.peaks == null || this.peaksW != w) {
         this.buildPeaks(w);
      }

      Theme.round(ctx, this.wx1, this.wy1, this.wx2, this.wy2, -1072688616);
      float total = this.src.seconds();
      int a = this.wx1 + Math.round(this.entry.start / total * w);
      int b = this.wx1 + Math.round(this.entry.end / total * w);
      ctx.fill(a, this.wy1 + 1, Math.max(a + 1, b), this.wy2 - 1, Theme.withAlpha(Theme.ACCENT_A, 0.16F));

      for (int x = 0; x < w; x++) {
         int h = Math.max(1, Math.round(this.peaks[x] * half));
         boolean in = this.wx1 + x >= a && this.wx1 + x < b;
         int col = in ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, (float)x / w) : Theme.withAlpha(-1, 0.22F);
         ctx.fill(this.wx1 + x, mid - h, this.wx1 + x + 1, mid + h, col);
      }

      ctx.fill(this.wx1, mid, this.wx2, mid + 1, Theme.withAlpha(-1, 0.08F));

      for (int hx : new int[]{a, b}) {
         boolean hover = Math.abs(this.mx - hx) <= 4 && this.my >= this.wy1 && this.my < this.wy2;
         ctx.fill(hx - 1, this.wy1, hx + 1, this.wy2, hover ? -1 : -520093697);
         Theme.round(ctx, hx - 3, this.wy1 - 2, hx + 3, this.wy1 + 5, hover ? -1 : Theme.ACCENT_SOFT);
      }

      float t = (float)(Util.getMillis() - this.playStart) / 1000.0F;
      if (this.playLen > 0.0F && t >= 0.0F && t < this.playLen) {
         float at = this.playFrom + t * this.playPitch;
         int lx = this.wx1 + Math.round(at / total * w);
         ctx.fill(lx, this.wy1 + 1, lx + 1, this.wy2 - 1, -1);
      }

      float step = total > 30.0F ? 10.0F : (total > 10.0F ? 2.0F : (total > 3.0F ? 1.0F : 0.25F));

      for (float s = step; s < total; s += step) {
         int x = this.wx1 + Math.round(s / total * w);
         ctx.fill(x, this.wy2 - 3, x + 1, this.wy2 - 1, Theme.withAlpha(-1, 0.25F));
      }
   }

   private void buildPeaks(int w) {
      this.peaks = new float[Math.max(1, w)];
      this.peaksW = w;
      short[] s = this.src.samples();
      float max = 1.0F;

      for (int x = 0; x < w; x++) {
         int from = (int)((long)x * s.length / w);
         int to = Math.max(from + 1, (int)((long)(x + 1) * s.length / w));
         int peak = 0;

         for (int i = from; i < to && i < s.length; i++) {
            peak = Math.max(peak, Math.abs(s[i]));
         }

         this.peaks[x] = peak;
         max = Math.max(max, (float)peak);
      }

      for (int x = 0; x < w; x++) {
         this.peaks[x] = (float)Math.sqrt(this.peaks[x] / max);
      }
   }

   private void drawBottom(GuiGraphics ctx) {
      int y2 = this.py + this.ph - 22;
      ctx.fill(this.px + 8, y2 - 5, this.px + this.pw - 8, y2 - 4, Theme.withAlpha(-1, 0.06F));
      boolean has = this.src != null && this.entry != null;
      this.nameField.visible = has;
      if (has) {
         Theme.smallText(ctx, this.font, "Name", this.cx1, y2 + 4, -6511697, 0.75F, false);
         int saveW = 80;
         boolean saved = !this.entry.id.isEmpty();
         this.nameField.setX(this.cx1 + 26);
         this.nameField.setY(y2);
         this.nameField.setWidth(Math.max(50, this.cx2 - this.cx1 - 26 - saveW - 6 - (saved ? 50 : 0)));
         int bx = this.cx2 - saveW;
         this.button(
            ctx, bx, y2, saveW, 14, !this.dirty && saved ? Lang.t("✔ Saved", "✔ Gespeichert") : Lang.t("Save", "Speichern"), this.dirty || !saved, this::save
         );
         if (saved) {
            boolean armed = Util.getMillis() < this.deleteArmedUntil;
            this.button(ctx, bx - 50, y2, 46, 14, armed ? Lang.t("Sure?", "Sicher?") : Lang.t("Delete", "Löschen"), false, this::delete);
         }
      }

      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, Math.round((this.pw - 24) / 0.75F));
         int my1 = this.py + this.ph - 30 - 12;
         ctx.fill(this.px + 6, my1 - 2, this.px + this.pw - 6, my1 + 9, -535817704);
         Theme.smallText(ctx, this.font, m, this.cx1, my1, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      }
   }

   private String seconds(float s) {
      return s < 10.0F ? String.format(Locale.ROOT, "%.2f s", s) : String.format(Locale.ROOT, "%.1f s", s);
   }

   private boolean inside(int x1, int y1, int x2, int y2) {
      return this.mx >= x1 && this.mx < x2 && this.my >= y1 && this.my < y2;
   }

   private void hot(int x1, int y1, int x2, int y2, Runnable action) {
      if (!this.inContent || y2 > this.clipY1 && y1 < this.clipY2) {
         this.hots.add(new SoundMakerScreen.Hot(x1, y1, x2, y2, action));
      }
   }

   private int label(GuiGraphics ctx, String text, int y) {
      Theme.label(ctx, this.font, text, this.cx1, y + 2, Theme.ACCENT_SOFT);
      return y + 14;
   }

   private int note(GuiGraphics ctx, String text, int y) {
      return this.noteAt(ctx, text, y, this.cx1, this.cx2, -10525067);
   }

   private int noteAt(GuiGraphics ctx, String text, int y, int x1, int x2, int color) {
      int maxW = Math.round((x2 - x1) / 0.75F);
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (this.font.width(test) > maxW && !line.isEmpty()) {
            Theme.smallText(ctx, this.font, line.toString(), x1, y, color, 0.75F, false);
            y += 9;
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(test);
         }
      }

      if (!line.isEmpty()) {
         Theme.smallText(ctx, this.font, line.toString(), x1, y, color, 0.75F, false);
         y += 9;
      }

      return y + 5;
   }

   private void chip(GuiGraphics ctx, int x, int y, int w, String text, boolean on, Runnable action) {
      boolean hover = this.inside(x, y, x + w, y + 15);
      Theme.round(ctx, x, y, x + w, y + 15, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.2F) : (hover ? Theme.CARD_HOVER : Theme.CARD));
      String t = Theme.ellipsize(this.font, text, w - 8);
      ctx.drawString(this.font, t, x + (w - this.font.width(t)) / 2, y + 4, on ? -1 : -6511697, false);
      this.hot(x, y, x + w, y + 15, action);
   }

   private int slider(GuiGraphics ctx, int y, String label, float value, float min, float max, float step, Function<Float, String> fmt, Consumer<Float> set) {
      Theme.smallText(ctx, this.font, label, this.cx1, y + 1, -6511697, 0.75F, false);
      String v = fmt.apply(value);
      Theme.smallText(ctx, this.font, v, this.cx2 - this.font.width(v) * 0.75F, y + 1, -10525067, 0.75F, false);
      int ty = y + 11;
      float k = Math.max(0.0F, Math.min(1.0F, (value - min) / (max - min)));
      ctx.fill(this.cx1, ty, this.cx2, ty + 3, Theme.withAlpha(-1, 0.12F));
      int kx = this.cx1 + Math.round((this.cx2 - this.cx1) * k);
      Theme.hGradient(ctx, this.cx1, ty, Math.max(this.cx1 + 1, kx), ty + 3, Theme.ACCENT_A, Theme.ACCENT_B);
      boolean hover = this.inside(this.cx1 - 2, ty - 4, this.cx2 + 2, ty + 7);
      ctx.fill(kx - 2, ty - 3, kx + 2, ty + 6, hover ? -1 : -1776404);
      this.hot(this.cx1 - 2, ty - 4, this.cx2 + 2, ty + 7, () -> this.drag = new SoundMakerScreen.Drag(this.cx1, this.cx2, min, max, step, val -> {
         set.accept(val);
         this.changed();
      }));
      return y + 20;
   }

   private int toggle(GuiGraphics ctx, int y, String label, boolean value, Consumer<Boolean> set) {
      boolean hover = this.inside(this.cx1, y, this.cx2, y + 14);
      Theme.smallText(ctx, this.font, label, this.cx1, y + 4, hover ? -920842 : -6511697, 0.75F, false);
      int sx2 = this.cx2;
      int sx1 = sx2 - 20;
      int sy = y + 2;
      Theme.round(ctx, sx1, sy, sx2, sy + 10, value ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F) : Theme.withAlpha(-1, 0.14F));
      int knob = value ? sx2 - 9 : sx1 + 1;
      Theme.round(ctx, knob, sy + 1, knob + 8, sy + 9, -1);
      this.hot(this.cx1, y, this.cx2, y + 14, () -> {
         set.accept(!value);
         this.changed();
      });
      return y + 17;
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, Runnable action) {
      boolean hover = this.inside(x, y, x + w, y + h);
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      String shown = Theme.ellipsize(this.font, label, Math.round((w - 6) / 0.75F));
      Theme.smallText(
         ctx,
         this.font,
         shown,
         x + (w - this.font.width(shown) * 0.75F) / 2.0F,
         y + (h - 6) / 2.0F,
         accent ? -1 : (hover ? -920842 : -6511697),
         0.75F,
         false
      );
      this.hot(x, y, x + w, y + h, action);
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         double x = click.x();
         double y = click.y();
         if (this.nameField.visible && this.nameField.isMouseOver(x, y)) {
            return super.mouseClickedScaled(click, doubled);
         }

         this.nameField.setFocused(false);
         if (this.src != null
            && this.entry != null
            && x >= this.wx1 - 4
            && x < this.wx2 + 4
            && y >= this.wy1 - 3
            && y < this.wy2
            && y >= this.clipY1
            && y < this.clipY2) {
            float total = this.src.seconds();
            int w = this.wx2 - this.wx1;
            int a = this.wx1 + Math.round(this.entry.start / total * w);
            int b = this.wx1 + Math.round(this.entry.end / total * w);
            this.waveDownX = x;
            this.waveDownAt = this.timeAt(x);
            if (Math.abs(x - a) <= 4.0 && Math.abs(x - a) <= Math.abs(x - b)) {
               this.waveDrag = 1;
            } else if (Math.abs(x - b) <= 4.0) {
               this.waveDrag = 2;
            } else {
               this.waveDrag = 3;
            }

            return true;
         }

         for (int i = this.hots.size() - 1; i >= 0; i--) {
            SoundMakerScreen.Hot h = this.hots.get(i);
            if (x >= h.x1() && x < h.x2() && y >= h.y1() && y < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               if (this.drag != null) {
                  this.dragTo(x);
               }

               return true;
            }
         }

         if (x >= this.px && x < this.px + this.pw && y >= this.py && y < this.py + 28) {
            this.startMove(x, y);
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   private float timeAt(double x) {
      float k = (float)Math.max(0.0, Math.min(1.0, (x - this.wx1) / Math.max(1, this.wx2 - this.wx1)));
      return k * this.src.seconds();
   }

   private void dragTo(double x) {
      SoundMakerScreen.Drag d = this.drag;
      float k = (float)Math.max(0.0, Math.min(1.0, (x - d.x1()) / Math.max(1, d.x2() - d.x1())));
      float v = d.min() + k * (d.max() - d.min());
      v = Math.round(v / d.step()) * d.step();
      d.set().accept(Math.max(d.min(), Math.min(d.max(), v)));
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.drag != null) {
         this.dragTo(click.x());
         return true;
      } else if (this.waveDrag != 0) {
         float t = this.timeAt(click.x());
         float minLen = 0.02F;
         if (this.waveDrag == 1) {
            this.entry.start = Math.max(0.0F, Math.min(this.entry.end - minLen, Math.max(this.entry.end - 8.0F, t)));
         } else if (this.waveDrag == 2) {
            this.entry.end = Math.min(this.src.seconds(), Math.max(this.entry.start + minLen, Math.min(this.entry.start + 8.0F, t)));
         } else if (Math.abs(click.x() - this.waveDownX) > 2.0) {
            float a = Math.min(this.waveDownAt, t);
            float b = Math.max(this.waveDownAt, t);
            b = Math.min(b, a + 8.0F);
            if (b - a >= minLen) {
               this.entry.start = a;
               this.entry.end = b;
            }
         }

         this.changed();
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      if (this.waveDrag == 0) {
         if (this.drag != null) {
            this.drag = null;
            return true;
         } else {
            return super.mouseReleasedScaled(click);
         }
      } else {
         boolean clicked = this.waveDrag == 3 && Math.abs(click.x() - this.waveDownX) <= 2.0;
         boolean moved = !clicked;
         this.waveDrag = 0;
         if (clicked || moved) {
            this.play();
         }

         return true;
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX >= this.px && mouseX < this.px + this.pw && mouseY >= this.clipY1 && mouseY < this.clipY2) {
         this.scrollTarget -= (float)vertical * 24.0F;
         return true;
      } else {
         return super.mouseScrolledScaled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   void loadForTest(Path file) {
      this.load(List.of(file));
   }

   boolean loadingForTest() {
      return this.loading;
   }

   String messageForTest() {
      return this.message;
   }

   String stateForTest() {
      return this.entry != null && this.src != null
         ? String.format(
            Locale.ROOT,
            "name=%s start=%.3f end=%.3f laenge=%.2fs rate=%d gespeichert=%s",
            this.entry.name,
            this.entry.start,
            this.entry.end,
            this.src.seconds(),
            this.src.rate(),
            !this.entry.id.isEmpty() && !this.dirty
         )
         : "leer";
   }

   boolean saveForTest() {
      return this.save();
   }

   void useForTest(SoundCatalog.Category c) {
      this.use(c);
   }

   void killForTest() {
      this.useAsKillSound();
   }

   void playForTest() {
      this.play();
   }

   String idForTest() {
      return this.entry == null ? null : this.entry.id;
   }

   void deleteForTest() {
      this.deleteArmedUntil = Util.getMillis() + 3000L;
      this.delete();
   }

   private record Drag(int x1, int x2, float min, float max, float step, Consumer<Float> set) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
