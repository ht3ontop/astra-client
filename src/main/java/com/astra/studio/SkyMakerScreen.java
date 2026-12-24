package com.astra.studio;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import javax.imageio.ImageIO;
import com.astra.studio.StyleCatalog;
import com.astra.studio.StyleSwitcher;
import com.astra.studio.StylesScreen;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.ui.ClipboardImage;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Help;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.CustomSkies;
import com.astra.studio.view.CustomSkyBaker;
import com.astra.studio.view.RealSky;
import com.astra.studio.view.SkyPacks;
import com.astra.studio.view.WorldTweaks;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SkyMakerScreen
extends ScaledScreen {
    private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
    private static final int HEADER = 28;
    private static final int BOTTOM = 58;
    private static final int MAX_IMAGES = 4;
    private static final int FLAT_W = 384;
    private static final int FLAT_H = 192;
    private static final Identifier FLAT_TEX = Identifier.fromNamespaceAndPath((String)"astrax", (String)"skymaker_flat");
    private static final Identifier[] THUMBS = new Identifier[4];
    private static final ExecutorService BAKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Astra Sky-Maker");
        t.setDaemon(true);
        t.setPriority(4);
        return t;
    });
    private final Screen parent;
    private CustomSkies.Sky sky;
    private final List<BufferedImage> images = new ArrayList<BufferedImage>();
    private final List<CustomSkyBaker.Src> srcs = new ArrayList<CustomSkyBaker.Src>();
    private boolean saved;
    private int sel;
    private float time = 12.0f;
    private boolean playing;
    private long lastFrame;
    private String message;
    private boolean messageError;
    private long messageUntil;
    private boolean bakeDirty;
    private boolean flatDirty;
    private boolean baking;
    private boolean savingNow;
    private long changedAt;
    private long lastFlat;
    private int previewSlot;
    private long deleteArmedUntil;
    private final List<Path> pendingFiles;
    private EditBox nameField;
    private final List<Hot> hots = new ArrayList<Hot>();
    private Drag drag;
    private boolean flatDragging;
    private boolean lookDragging;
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
    private float scroll;
    private float scrollTarget;
    /** Smooth scrolling at the same speed as the rest of Astra, at any frame rate. */
    private final long[] glideClock = new long[1];

    private float contentH;
    private int fx;
    private int fy;
    private int fw;
    private int fh;
    private boolean helpOpen;
    private boolean inContent;
    private int[] saveRect = new int[4];
    private int[] backRect = new int[4];
    boolean savedForTest;

    public SkyMakerScreen(Screen parent, String skyId, List<Path> files) {
        super((Component)Component.literal((String)"Astra - Sky-Maker"));
        CustomSkies.Sky loaded;
        this.parent = parent;
        this.pendingFiles = new ArrayList<Path>(files);
        CustomSkies.Sky sky = loaded = skyId == null ? null : CustomSkies.load(skyId);
        if (loaded != null) {
            this.open(loaded);
        } else {
            this.newSky();
        }
    }

    private void newSky() {
        this.sky = new CustomSkies.Sky();
        this.sky.id = "";
        this.sky.name = CustomSkies.nextName(Lang.t("My sky", "Mein Himmel"));
        this.images.clear();
        this.srcs.clear();
        this.saved = false;
        this.sel = 0;
        if (this.nameField != null) {
            this.nameField.setValue(this.sky.name);
        }
        this.changed(true);
    }

    private void open(CustomSkies.Sky s) {
        this.sky = s;
        this.images.clear();
        this.srcs.clear();
        for (BufferedImage img : CustomSkies.images(s)) {
            this.images.add(img);
            this.srcs.add(new CustomSkyBaker.Src(img));
        }
        this.saved = true;
        this.sel = 0;
        if (this.nameField != null) {
            this.nameField.setValue(this.sky.name);
        }
        this.changed(true);
    }

    @Override
    protected void initScaled() {
        int maxH;
        this.pw = Math.max(250, Math.min(330, Math.round((float)this.vw * 0.42f)));
        this.pw = Math.min(this.pw, this.vw - 12);
        this.px = this.vw - this.pw - 6;
        this.py = 6;
        this.ph = this.vh - 12;
        this.cx1 = this.px + 12;
        this.cx2 = this.px + this.pw - 14;
        this.clipY1 = this.py + 28 + 2;
        this.clipY2 = this.py + this.ph - 58;
        this.fw = this.px - 16;
        this.fh = this.fw / 2;
        int n = maxH = this.minecraft.level != null ? Math.round((float)this.vh * 0.42f) : this.vh - 60;
        if (this.fh > maxH) {
            this.fh = maxH;
            this.fw = this.fh * 2;
        }
        this.fx = 8;
        this.fy = this.minecraft.level != null ? this.vh - this.fh - 8 : (this.vh - this.fh) / 2;
        String old = this.nameField != null ? this.nameField.getValue() : this.sky.name;
        this.nameField = new EditBox(this.font, this.cx1 + 34, this.py + this.ph - 24, Math.max(60, this.cx2 - this.cx1 - 34 - 130), 14, (Component)Component.literal((String)Lang.t("Name", "Name")));
        this.nameField.setMaxLength(32);
        this.nameField.setValue(old);
        this.nameField.setResponder(s -> {
            this.sky.name = s;
        });
        this.addRenderableWidget(this.nameField);
        if (this.minecraft.level != null) {
            long t = RealSky.dayTime(this.minecraft);
            if (WorldTweaks.previewTime < 0L) {
                this.time = ((float)Math.floorMod(t, 24000L) / 1000.0f + 6.0f) % 24.0f;
            }
            WorldTweaks.previewTime = SkyMakerScreen.ticks(this.time);
        }
        if (!this.pendingFiles.isEmpty()) {
            ArrayList<Path> files = new ArrayList<Path>(this.pendingFiles);
            this.pendingFiles.clear();
            this.addFiles(files);
        }
    }

    @Override
    protected void onWindowMoved() {
    }

    private static long ticks(float hours) {
        return Math.floorMod(Math.round((hours - 6.0f) * 1000.0f), 24000);
    }

    private void addFiles(List<Path> files) {
        int added = 0;
        for (Path p : files) {
            if (this.images.size() >= 4) {
                this.show(Lang.t("At most 4 images.", "H\u00f6chstens 4 Bilder."), true);
                break;
            }
            String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!n.matches(".*\\.(png|jpe?g)$")) continue;
            try {
                BufferedImage img = ImageIO.read(p.toFile());
                if (img == null) {
                    throw new IllegalArgumentException("kein Bild");
                }
                this.addImage(img);
                ++added;
            }
            catch (Exception | OutOfMemoryError e) {
                LOGGER.warn("Sky-Maker: Bild {} nicht lesbar: {}", (Object)p.getFileName(), (Object)e.toString());
                this.show(Lang.t("Could not read ", "Konnte nicht lesen: ") + String.valueOf(p.getFileName()), true);
            }
        }
        if (added > 0) {
            this.show(Lang.t("Image added. Set it up on the right.", "Bild drin. Rechts einstellen."), false);
        }
    }

    /*
     * WARNING - void declaration
     */
    void addImage(BufferedImage raw) {
        BufferedImage img = CustomSkies.prepare(raw, 4096);
        CustomSkies.Layer l = CustomSkies.layerFor(img);
        CustomSkies.Analysis an = CustomSkies.auto(l, img);
        l.kind = an.kind();
        if (this.sky.layers.isEmpty()) {
            CustomSkies.setRole(l, "always");
        } else {
            for (CustomSkies.Layer layer : this.sky.layers) {
                if (!"always".equals(layer.role)) continue;
                CustomSkies.setRole(layer, layer.kind == null ? "day" : layer.kind);
            }
            HashSet<String> used = new HashSet<String>();
            for (CustomSkies.Layer o : this.sky.layers) {
                used.add(o.role);
            }
            String role = an.kind();
            if (used.contains(role)) {
                for (String r : new String[]{"day", "night", "sunset", "sunrise"}) {
                    if (used.contains(r)) continue;
                    role = r;
                    break;
                }
            }
            CustomSkies.setRole(l, role);
        }
        this.sky.layers.add(l);
        this.images.add(img);
        this.srcs.add(new CustomSkyBaker.Src(img));
        this.sel = this.sky.layers.size() - 1;
        this.sortByRole();
        this.changed(true);
    }

    private void sortByRole() {
        CustomSkies.Layer current = this.sel < this.sky.layers.size() ? this.sky.layers.get(this.sel) : null;
        ArrayList<Integer> order = new ArrayList<Integer>();
        for (int i2 = 0; i2 < this.sky.layers.size(); ++i2) {
            order.add(i2);
        }
        order.sort(Comparator.comparingInt(i -> CustomSkies.roleOrder(this.sky.layers.get((int)i.intValue()).role)));
        ArrayList<CustomSkies.Layer> ls = new ArrayList<CustomSkies.Layer>();
        ArrayList<BufferedImage> is = new ArrayList<BufferedImage>();
        ArrayList<CustomSkyBaker.Src> ss = new ArrayList<CustomSkyBaker.Src>();
        Iterator iterator = order.iterator();
        while (iterator.hasNext()) {
            int i3 = (Integer)iterator.next();
            ls.add(this.sky.layers.get(i3));
            is.add(this.images.get(i3));
            ss.add(this.srcs.get(i3));
        }
        this.sky.layers.clear();
        this.sky.layers.addAll(ls);
        this.images.clear();
        this.images.addAll(is);
        this.srcs.clear();
        this.srcs.addAll(ss);
        if (current != null) {
            this.sel = this.sky.layers.indexOf(current);
        }
    }

    private void autoSelected() {
        if (this.sel >= this.sky.layers.size()) {
            return;
        }
        CustomSkies.Layer l = this.sky.layers.get(this.sel);
        CustomSkies.Analysis an = CustomSkies.auto(l, this.images.get(this.sel));
        l.kind = an.kind();
        this.show(Lang.t("Set up automatically.", "Automatisch eingestellt."), false);
        this.changed(false);
    }

    private static String kindName(String kind) {
        return switch (kind == null ? "" : kind) {
            case "night" -> Lang.t("night picture", "Nachtbild");
            case "sunset" -> Lang.t("sunset picture", "Abendrot-Bild");
            default -> Lang.t("day picture", "Tagbild");
        };
    }

    private void removeSelected() {
        if (this.sel < 0 || this.sel >= this.sky.layers.size()) {
            return;
        }
        this.sky.layers.remove(this.sel);
        this.images.remove(this.sel);
        this.srcs.remove(this.sel);
        this.sel = Math.max(0, Math.min(this.sel, this.sky.layers.size() - 1));
        this.changed(true);
    }

    private void move(int dir) {
        int j = this.sel + dir;
        if (j < 0 || j >= this.sky.layers.size()) {
            return;
        }
        Collections.swap(this.sky.layers, this.sel, j);
        Collections.swap(this.images, this.sel, j);
        Collections.swap(this.srcs, this.sel, j);
        this.sel = j;
        this.changed(true);
    }

    private void paste() {
        if (ClipboardImage.busy()) {
            return;
        }
        this.show(Lang.t("Getting the image from the clipboard \u2026", "Hole das Bild aus der Zwischenablage \u2026"), false);
        ClipboardImage.fetch(r -> {
            if (r.error() != null) {
                this.show(r.error(), true);
                return;
            }
            this.addFiles(r.files());
            ClipboardImage.cleanup();
        });
    }

    public boolean keyPressed(KeyEvent input) {
        if (input.hasControlDown() && input.key() == 86 && (this.nameField == null || !this.nameField.isFocused())) {
            this.paste();
            return true;
        }
        return super.keyPressed(input);
    }

    private void chooseImages() {
        FileDialogs.chooseImages(Lang.t("Choose images for your sky", "Bilder f\u00fcr deinen Himmel w\u00e4hlen"), Lang.t("Images", "Bilder"), this::addFiles);
    }

    public void onFilesDrop(List<Path> paths) {
        this.addFiles(paths);
    }

    private void changed(boolean structural) {
        this.flatDirty = true;
        this.bakeDirty = true;
        this.changedAt = Util.getMillis();
        if (structural && this.minecraft != null) {
            this.rebuildThumbs();
        }
    }

    private void rebuildThumbs() {
        for (int i = 0; i < 4; ++i) {
            if (i >= this.images.size()) {
                this.minecraft.getTextureManager().release(THUMBS[i]);
                continue;
            }
            BufferedImage img = this.images.get(i);
            int s = 64;
            int side = Math.min(img.getWidth(), img.getHeight());
            int ox = (img.getWidth() - side) / 2;
            int oy = (img.getHeight() - side) / 2;
            NativeImage ni = new NativeImage(s, s, false);
            for (int y = 0; y < s; ++y) {
                for (int x = 0; x < s; ++x) {
                    ni.setPixel(x, y, img.getRGB(ox + x * side / s, oy + y * side / s) | 0xFF000000);
                }
            }
            this.minecraft.getTextureManager().register(THUMBS[i], Compat.smoothTexture("sky maker thumb", ni));
        }
    }

    private void rebuildFlat() {
        this.flatDirty = false;
        this.lastFlat = Util.getMillis();
        if (this.sel >= this.sky.layers.size()) {
            return;
        }
        int[] px = CustomSkyBaker.flat(this.sky, this.sky.layers.get(this.sel), this.srcs.get(this.sel), 384, 192);
        NativeImage ni = new NativeImage(384, 192, false);
        for (int y = 0; y < 192; ++y) {
            for (int x = 0; x < 384; ++x) {
                ni.setPixel(x, y, px[y * 384 + x]);
            }
        }
        this.minecraft.getTextureManager().register(FLAT_TEX, Compat.smoothTexture("sky maker flat", ni));
    }

    private void bakePreview() {
        this.bakeDirty = false;
        if (this.minecraft.level == null || this.baking) {
            return;
        }
        if (this.sky.layers.isEmpty()) {
            SkyPacks.preview(null);
            return;
        }
        this.baking = true;
        this.previewSlot ^= 1;
        String id = "_preview" + this.previewSlot;
        CustomSkies.Sky copy = this.copySky();
        ArrayList<BufferedImage> imgs = new ArrayList<BufferedImage>(this.images);
        BAKER.execute(() -> {
            boolean ok = false;
            try {
                CustomSkyBaker.write(CustomSkies.dir(id), copy, imgs, 512);
                ok = true;
            }
            catch (Exception | OutOfMemoryError e) {
                LOGGER.warn("Sky-Maker: Vorschau nicht gerechnet: {}", (Object)e.toString());
            }
            boolean done = ok;
            this.minecraft.execute(() -> {
                this.baking = false;
                if (done && this.minecraft.screen == this) {
                    SkyPacks.preview("sky_custom_" + id);
                }
            });
        });
    }

    private CustomSkies.Sky copySky() {
        CustomSkies.Sky c = new CustomSkies.Sky();
        c.id = this.sky.id;
        c.name = this.sky.name;
        c.rot = this.sky.rot;
        c.bright = this.sky.bright;
        c.sat = this.sky.sat;
        c.showSun = this.sky.showSun;
        c.showMoon = this.sky.showMoon;
        c.created = this.sky.created;
        for (CustomSkies.Layer l : this.sky.layers) {
            c.layers.add(l.copy());
        }
        return c;
    }

    private void save() {
        if (this.sky.layers.isEmpty()) {
            this.show(Lang.t("Add at least one image first.", "Erst mindestens ein Bild reinziehen."), true);
            return;
        }
        if (this.savingNow) {
            return;
        }
        if (this.sky.id == null || this.sky.id.isEmpty()) {
            this.sky.id = CustomSkies.newId();
        }
        if (this.sky.name == null || this.sky.name.isBlank()) {
            this.sky.name = CustomSkies.nextName(Lang.t("My sky", "Mein Himmel"));
        }
        this.savingNow = true;
        this.show(Lang.t("Saving \u2026 (big images take a few seconds)", "Wird gespeichert \u2026 (gro\u00dfe Bilder dauern ein paar Sekunden)"), false);
        CustomSkies.Sky copy = this.copySky();
        ArrayList<BufferedImage> imgs = new ArrayList<BufferedImage>(this.images);
        int face = CustomSkyBaker.faceFor(copy, imgs);
        BAKER.execute(() -> {
            Throwable error = null;
            try {
                CustomSkies.save(copy, imgs, face);
            }
            catch (Throwable e) {
                error = e;
                LOGGER.warn("Sky-Maker: Speichern fehlgeschlagen: {}", (Object)e.toString());
            }
            Throwable err = error;
            this.minecraft.execute(() -> {
                this.savingNow = false;
                if (err != null) {
                    this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + err.getMessage(), true);
                    return;
                }
                this.sky.created = copy.created;
                this.saved = true;
                String pack = this.sky.packName();
                PreviewTextures.forgetPack(pack);
                Screen patt0$temp = this.parent;
                if (patt0$temp instanceof StylesScreen) {
                    StylesScreen styles = (StylesScreen)patt0$temp;
                    styles.pick(StyleCatalog.Category.SKY, pack);
                } else {
                    StyleSwitcher.select(this.minecraft, StyleCatalog.Category.SKY, new StyleCatalog.Style(StyleCatalog.Category.SKY, "custom_" + this.sky.id, this.sky.name, false));
                }
                SkyPacks.reload(pack);
                this.show(Lang.t("Saved and put on! It is in the Sky category now.", "Gespeichert und angezogen! Er ist jetzt in der Himmel-Kategorie."), false);
                this.savedForTest = true;
            });
        });
    }

    private void delete() {
        if (!this.saved || this.sky.id.isEmpty()) {
            return;
        }
        if (Util.getMillis() >= this.deleteArmedUntil) {
            this.deleteArmedUntil = Util.getMillis() + 3000L;
            return;
        }
        String pack = this.sky.packName();
        try {
            CustomSkies.delete(this.sky.id);
        }
        catch (Exception e) {
            this.show(Lang.t("Could not delete: ", "Konnte nicht l\u00f6schen: ") + e.getMessage(), true);
            return;
        }
        PreviewTextures.forgetPack(pack);
        Screen class_4372 = this.parent;
        if (class_4372 instanceof StylesScreen) {
            StylesScreen styles = (StylesScreen)class_4372;
            styles.unpick(pack);
        }
        if (pack.equals(SkyPacks.selected())) {
            StyleSwitcher.select(this.minecraft, StyleCatalog.Category.SKY, null);
        }
        this.show(Lang.t("Deleted.", "Gel\u00f6scht."), false);
        this.newSky();
    }

    private void show(String text, boolean error) {
        this.message = text;
        this.messageError = error;
        this.messageUntil = Util.getMillis() + 7000L;
    }

    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
        boolean world;
        this.mx = mx;
        this.my = my;
        this.hots.clear();
        long now = Util.getMillis();
        if (this.playing && this.minecraft.level != null) {
            float dt = this.lastFrame == 0L ? 0.0f : Math.min(0.1f, (float)(now - this.lastFrame) / 1000.0f);
            this.time = (this.time + dt * 24.0f / 40.0f) % 24.0f;
            WorldTweaks.previewTime = SkyMakerScreen.ticks(this.time);
        }
        this.lastFrame = now;
        if (this.flatDirty && now - this.lastFlat > 40L) {
            this.rebuildFlat();
        }
        if (this.bakeDirty && this.drag == null && !this.flatDragging && now - this.changedAt > 250L) {
            this.bakePreview();
        }
        this.scroll += (this.scrollTarget - this.scroll) * com.astra.gui.Glide.frame(this.glideClock);
        boolean bl = world = this.minecraft.level != null;
        if (!world) {
            ctx.fill(0, 0, this.vw, this.vh, -536081134);
        } else {
            String look = Lang.t("Drag here = look around \u00b7 the sky is live", "Hier ziehen = umsehen \u00b7 der Himmel ist live");
            Theme.smallText(ctx, this.font, look, 10.0f, 10.0f, -788529153, 0.75f, true);
        }
        this.drawFlat(ctx);
        Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
        Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
        int tx = this.px + 10 + 8;
        Theme.gradientText(ctx, this.font, Lang.t("+ Own sky", "+ Eigener Himmel"), tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
        String back = Lang.t("Back", "Zur\u00fcck");
        int bw = this.font.width(back) + 14;
        this.button(ctx, this.px + this.pw - 10 - bw, this.py + 7, bw, 14, back, false, this::onClose);
        this.button(ctx, this.px + this.pw - 10 - bw - 18, this.py + 7, 14, 14, "?", this.helpOpen, () -> {
            this.helpOpen = !this.helpOpen;
        });
        this.backRect = new int[]{this.px + this.pw - 10 - bw, this.py + 7, this.px + this.pw - 10, this.py + 21};
        ctx.enableScissor(this.px + 2, this.clipY1, this.px + this.pw - 2, this.clipY2);
        int y = this.clipY1 + 6 - Math.round(this.scroll);
        this.inContent = true;
        try {
            y = this.drawContent(ctx, y);
        }
        finally {
            this.inContent = false;
        }
        this.contentH = y + Math.round(this.scroll) - this.clipY1;
        ctx.disableScissor();
        float maxScroll = Math.max(0.0f, this.contentH - (float)(this.clipY2 - this.clipY1) + 6.0f);
        this.scrollTarget = Math.max(0.0f, Math.min(maxScroll, this.scrollTarget));
        if (maxScroll > 0.0f) {
            int track = this.clipY2 - this.clipY1 - 8;
            int bar = Math.max(16, Math.round((float)(track * (this.clipY2 - this.clipY1)) / (this.contentH + 6.0f)));
            int by = this.clipY1 + 4 + Math.round((float)(track - bar) * (this.scroll / maxScroll));
            ctx.fill(this.px + this.pw - 6, by, this.px + this.pw - 4, by + bar, Theme.withAlpha(-1, 0.25f));
        }
        this.drawBottom(ctx, world);
        this.renderWidgets(ctx, mx, my, delta);
    }

    private int drawContent(GuiGraphics ctx, int y) {
        int w = this.cx2 - this.cx1;
        if (this.helpOpen) {
            int top = y;
            String[] lines = Help.text("skymaker");
            int yy = y + 6;
            for (String line : lines) {
                yy = this.noteHeight(line, yy);
            }
            Theme.round(ctx, this.cx1 - 4, top, this.cx2 + 4, yy + 2, Theme.withAlpha(Theme.ACCENT_A, 0.16f));
            yy = y + 6;
            for (String line : lines) {
                yy = this.note(ctx, line, yy);
            }
            y = yy + 8;
        }
        y = this.label(ctx, Lang.t("MY SKIES", "MEINE HIMMEL"), y);
        int sx = this.cx1;
        ArrayList<CustomSkies.Sky> all = new ArrayList<CustomSkies.Sky>(CustomSkies.list());
        for (int i2 = -1; i2 < all.size(); ++i2) {
            String text;
            CustomSkies.Sky s = i2 < 0 ? null : (CustomSkies.Sky)all.get(i2);
            String string = text = s == null ? Lang.t("+ New", "+ Neu") : s.name;
            boolean on = s == null ? !this.saved : this.saved && s.id.equals(this.sky.id);
            int cw = Math.min(w, this.font.width(text) + 12);
            if (sx + cw > this.cx2) {
                sx = this.cx1;
                y += 18;
            }
            this.chip(ctx, sx, y, cw, text, on, () -> {
                if (s == null) {
                    this.newSky();
                } else {
                    this.open(CustomSkies.load(s.id) == null ? s : CustomSkies.load(s.id));
                }
            });
            sx += cw + 4;
        }
        y += 22;
        y = this.label(ctx, Lang.t("IMAGES (UP TO 4) \u2013 OR DRAG THEM IN HERE", "BILDER (BIS ZU 4) \u2013 ODER HIER REINZIEHEN"), y);
        int slot = (w - 18) / 4;
        for (int i3 = 0; i3 < 4; ++i3) {
            int x = this.cx1 + i3 * (slot + 6);
            boolean has = i3 < this.images.size();
            boolean hover = this.inside(x, y, x + slot, y + slot);
            if (has) {
                ctx.blit(RenderPipelines.GUI_TEXTURED, THUMBS[i3], x, y, 0.0f, 0.0f, slot, slot, 64, 64, 64, 64);
                CustomSkies.Layer l = this.sky.layers.get(i3);
                if (!l.visible) {
                    ctx.fill(x, y, x + slot, y + slot, -1609559528);
                }
                String role = i3 + 1 + " " + SkyMakerScreen.roleName(l.role);
                ctx.fill(x, y + slot - 10, x + slot, y + slot, -1342177280);
                Theme.smallText(ctx, this.font, Theme.ellipsize(this.font, role, Math.round((float)(slot - 4) / 0.75f)), x + 2, y + slot - 8, -1, 0.75f, false);
                Theme.outline(ctx, x, y, x + slot, y + slot, i3 == this.sel ? Theme.ACCENT_B : (hover ? -1593835521 : 0x40FFFFFF));
                if (i3 == this.sel) {
                    Theme.outline(ctx, x - 1, y - 1, x + slot + 1, y + slot + 1, Theme.ACCENT_A);
                }
                int idx = i3;
                this.hot(x, y, x + slot, y + slot, () -> {
                    this.sel = idx;
                    this.flatDirty = true;
                });
                continue;
            }
            Theme.round(ctx, x, y, x + slot, y + slot, hover ? Theme.CARD_HOVER : Theme.CARD);
            Theme.outline(ctx, x, y, x + slot, y + slot, 0x30FFFFFF);
            ctx.drawString(this.font, "+", x + (slot - this.font.width("+")) / 2, y + slot / 2 - 4, -10525067, false);
            this.hot(x, y, x + slot, y + slot, this::chooseImages);
        }
        y += slot + 4;
        if (this.images.size() < 4) {
            String paste = Lang.t("Paste image (Ctrl+V)", "Bild einf\u00fcgen (Strg+V)");
            this.button(ctx, this.cx1, y, Math.round((float)this.font.width(paste) * 0.75f) + 16, 13, paste, false, this::paste);
            y += 17;
        }
        y += 4;
        if (this.sky.layers.isEmpty()) {
            y = this.note(ctx, Lang.t("Drag 1\u20134 images (PNG, JPG) onto this window or click +. Image 1 becomes day, 2 night, 3 sunset, 4 sunrise \u2013 you can change all of it. A 360\u00b0 panorama (twice as wide as high) goes all around.", "Zieh 1\u20134 Bilder (PNG, JPG) auf dieses Fenster oder klick auf +. Bild 1 wird Tag, 2 Nacht, 3 Abendrot, 4 Morgen \u2013 alles \u00e4nderbar. Ein 360\u00b0-Panorama (doppelt so breit wie hoch) geht rundherum."), y);
            return y;
        }
        CustomSkies.Layer l = this.sky.layers.get(Math.min(this.sel, this.sky.layers.size() - 1));
        String found = Lang.t("Detected: ", "Erkannt: ") + (String)(l.pano ? Lang.t("360\u00b0 panorama", "360\u00b0-Panorama") : SkyMakerScreen.kindName(l.kind) + (String)(l.horizon < 0.999f ? Lang.t(", ground cut off at ", ", Boden ab ") + Math.round(l.horizon * 100.0f) + " %" : Lang.t(", only sky", ", nur Himmel")));
        Theme.smallText(ctx, this.font, Theme.ellipsize(this.font, found, Math.round((float)(this.cx2 - this.cx1) / 0.75f)), this.cx1, y, -10525067, 0.75f, false);
        this.button(ctx, this.cx1, y += 11, this.cx2 - this.cx1, 15, Lang.t("\u2728 Make it beautiful automatically", "\u2728 Automatisch sch\u00f6n machen"), true, this::autoSelected);
        y += 21;
        y = this.label(ctx, Lang.t("IMAGE ", "BILD ") + (this.sel + 1) + " \u2013 " + Lang.t("WHEN", "WANN ZU SEHEN"), y);
        String[] roles = new String[]{"always", "day", "sunset", "night", "sunrise", "custom"};
        int roleIdx = Arrays.asList(roles).indexOf(l.role);
        y = this.seg(ctx, y, new String[]{SkyMakerScreen.roleName("always"), SkyMakerScreen.roleName("day"), SkyMakerScreen.roleName("sunset"), SkyMakerScreen.roleName("night"), SkyMakerScreen.roleName("sunrise"), SkyMakerScreen.roleName("custom")}, roleIdx, i -> {
            if (i == 5) {
                l.role = "custom";
            } else {
                CustomSkies.setRole(l, roles[i]);
            }
        });
        if (!"always".equals(l.role)) {
            y = this.slider(ctx, y, Lang.t("Visible from", "Sichtbar ab"), l.from, 0.0f, 24.0f, 0.25f, this::clock, v -> {
                l.from = v.floatValue();
                l.role = "custom";
            });
            y = this.slider(ctx, y, Lang.t("until", "bis"), l.to, 0.0f, 24.0f, 0.25f, this::clock, v -> {
                l.to = v.floatValue();
                l.role = "custom";
            });
            y = this.slider(ctx, y, Lang.t("Soft fade in and out", "Weiches Ein- und Ausblenden"), l.trans, 0.0f, 180.0f, 5.0f, v -> Math.round(v.floatValue()) + " Min.", v -> {
                l.trans = v.floatValue();
                l.role = "custom";
            });
        }
        y = this.sub(ctx, Lang.t("Blend", "Mischart"), y);
        y = this.seg(ctx, y, new String[]{Lang.t("Replace", "Ersetzen"), "Normal", Lang.t("Glow", "Leuchten"), Lang.t("Lighten", "Aufhellen")}, l.blend, i -> {
            l.blend = i;
        });
        y = this.sub(ctx, Lang.t("Movement", "Bewegung"), y);
        y = this.seg(ctx, y, new String[]{Lang.t("Still", "Steht still"), Lang.t("With the sun", "Mit der Sonne"), Lang.t("Around you", "Um dich")}, l.motion, i -> {
            l.motion = i;
        });
        if (l.motion == 2) {
            y = this.slider(ctx, y, Lang.t("Speed (turns per day)", "Tempo (Runden pro Tag)"), l.speed, 0.25f, 8.0f, 0.25f, v -> String.format(Locale.ROOT, "%.2fx", v), v -> {
                l.speed = v.floatValue();
            });
        }
        y = this.label(ctx, Lang.t("PLACEMENT", "LAGE DES BILDES"), y + 2);
        y = this.seg(ctx, y, new String[]{Lang.t("Photo", "Foto"), Lang.t("360\u00b0 panorama", "360\u00b0-Panorama")}, l.pano ? 1 : 0, i -> {
            l.pano = i == 1;
        });
        y = this.slider(ctx, y, Lang.t("Direction", "Richtung"), l.center, 0.0f, 360.0f, 1.0f, v -> Math.round(v.floatValue()) + "\u00b0", v -> {
            l.center = v.floatValue();
        });
        if (!l.pano) {
            y = this.slider(ctx, y, Lang.t("Width", "Breite"), l.width, 10.0f, 360.0f, 1.0f, v -> Math.round(v.floatValue()) + "\u00b0", v -> {
                l.width = v.floatValue();
            });
            y = this.slider(ctx, y, Lang.t("Height above horizon", "H\u00f6he am Horizont"), l.bottom, -60.0f, 80.0f, 1.0f, v -> (v.floatValue() > 0.0f ? "+" : "") + Math.round(v.floatValue()) + "\u00b0", v -> {
                l.bottom = v.floatValue();
            });
            y = this.slider(ctx, y, Lang.t("Stretch (flat \u2194 tall)", "Strecken (flach \u2194 hoch)"), l.stretch, 0.3f, 3.0f, 0.05f, this::percent, v -> {
                l.stretch = v.floatValue();
            });
            y = this.slider(ctx, y, Lang.t("How often around", "Wie oft rundherum"), l.copies, 1.0f, 8.0f, 1.0f, v -> Math.round(v.floatValue()) + "x", v -> {
                l.copies = Math.round(v.floatValue());
            });
            y = this.slider(ctx, y, Lang.t("Horizon in the picture (ground below is cut)", "Horizont im Bild (Boden darunter weg)"), l.horizon, 0.3f, 1.0f, 0.01f, v -> v.floatValue() >= 0.999f ? Lang.t("none", "keiner") : Math.round(v.floatValue() * 100.0f) + " %", v -> {
                l.horizon = v.floatValue();
            });
            y = this.toggle(ctx, y, Lang.t("Seamless (blend, not mirrored)", "Nahtlos (weich statt gespiegelt)"), l.seamless, v -> {
                l.seamless = v;
            });
            if (!l.seamless) {
                y = this.toggle(ctx, y, Lang.t("Mirror (no edges)", "Spiegeln (keine Kanten)"), l.mirror, v -> {
                    l.mirror = v;
                });
            }
            y = this.slider(ctx, y, Lang.t("Soft edges", "Weiche R\u00e4nder"), l.feather, 0.0f, 0.5f, 0.01f, this::percent, v -> {
                l.feather = v.floatValue();
            });
            y = this.slider(ctx, y, Lang.t("Fade into the sky at the top", "Oben weich in den Himmel"), l.topFade, 0.0f, 1.0f, 0.01f, this::percent, v -> {
                l.topFade = v.floatValue();
            });
        }
        y = this.label(ctx, Lang.t("LOOK", "AUSSEHEN"), y + 2);
        y = this.slider(ctx, y, Lang.t("Opacity", "Deckkraft"), l.opacity, 0.0f, 1.0f, 0.01f, this::percent, v -> {
            l.opacity = v.floatValue();
        });
        y = this.slider(ctx, y, Lang.t("Brightness of this image", "Helligkeit dieses Bildes"), l.bright, 0.3f, 1.6f, 0.05f, this::percent, v -> {
            l.bright = v.floatValue();
        });
        y = this.toggle(ctx, y, Lang.t("Show", "Anzeigen"), l.visible, v -> {
            l.visible = v;
        });
        int third = (w - 8) / 3;
        this.button(ctx, this.cx1, y, third, 15, Lang.t("\u25c0 Back", "\u25c0 Nach hinten"), false, () -> this.move(-1));
        this.button(ctx, this.cx1 + third + 4, y, third, 15, Lang.t("Front \u25b6", "Nach vorne \u25b6"), false, () -> this.move(1));
        this.button(ctx, this.cx1 + 2 * (third + 4), y, third, 15, Lang.t("Remove", "Entfernen"), false, this::removeSelected);
        y += 22;
        y = this.label(ctx, Lang.t("TEMPLATES (LIKE THE BUILT-IN SKIES)", "VORLAGEN (WIE DIE EINGEBAUTEN HIMMEL)"), y);
        int half = (w - 4) / 2;
        this.button(ctx, this.cx1, y, half, 15, Lang.t("Day + night", "Tag + Nacht"), false, () -> this.template(new String[]{"day", "night", "night", "night"}));
        this.button(ctx, this.cx1 + half + 4, y, half, 15, Lang.t("With sunset", "Mit Abendrot"), false, () -> this.template(new String[]{"day", "sunset", "night", "sunrise"}));
        this.button(ctx, this.cx1, y += 19, half, 15, Lang.t("All together", "Alle zusammen"), false, this::allTogether);
        this.button(ctx, this.cx1 + half + 4, y, half, 15, Lang.t("Selected as ring", "Gew\u00e4hltes als Ring"), false, () -> {
            l.copies = 4;
            l.width = 90.0f;
            l.mirror = true;
            l.center = 0.0f;
            l.feather = 0.0f;
            l.pano = false;
            this.changed(false);
        });
        y += 22;
        y = this.label(ctx, Lang.t("WHOLE SKY", "GANZER HIMMEL"), y);
        y = this.slider(ctx, y, Lang.t("Orientation", "Ausrichtung"), this.sky.rot, 0.0f, 360.0f, 1.0f, v -> Math.round(v.floatValue()) + "\u00b0", v -> {
            this.sky.rot = v.floatValue();
        });
        y = this.slider(ctx, y, Lang.t("Brightness", "Helligkeit"), this.sky.bright, 0.3f, 1.6f, 0.05f, this::percent, v -> {
            this.sky.bright = v.floatValue();
        });
        y = this.slider(ctx, y, Lang.t("Color", "Farbe"), this.sky.sat, 0.0f, 1.6f, 0.05f, this::percent, v -> {
            this.sky.sat = v.floatValue();
        });
        y = this.toggle(ctx, y, Lang.t("Show Minecraft's sun (off if your picture has its own)", "Minecraft-Sonne zeigen (aus, wenn dein Bild eine hat)"), this.sky.showSun, v -> {
            this.sky.showSun = v;
        });
        y = this.toggle(ctx, y, Lang.t("Show the moon", "Mond zeigen"), this.sky.showMoon, v -> {
            this.sky.showMoon = v;
        });
        y = this.note(ctx, Lang.t("Later images lie on top of earlier ones. Behind everything is Minecraft's normal sky with sun and moon.", "Sp\u00e4tere Bilder liegen \u00fcber fr\u00fcheren. Hinter allem ist Minecrafts normaler Himmel mit Sonne und Mond."), y);
        return y;
    }

    private void template(String[] roles) {
        for (int i = 0; i < this.sky.layers.size(); ++i) {
            CustomSkies.Layer l = this.sky.layers.get(i);
            CustomSkies.setRole(l, roles[Math.min(i, roles.length - 1)]);
            l.blend = 0;
            l.motion = 0;
        }
        this.sortByRole();
        this.changed(true);
    }

    private void allTogether() {
        List<CustomSkies.Layer> photos = this.sky.layers.stream().filter(l -> !l.pano).toList();
        int n = photos.size();
        for (CustomSkies.Layer l2 : this.sky.layers) {
            l2.role = "always";
            l2.motion = 0;
        }
        for (int i = 0; i < n; ++i) {
            CustomSkies.Layer l2;
            l2 = photos.get(i);
            l2.center = Math.round((float)i * 360.0f / (float)n);
            l2.width = Math.min(360.0f, (float)Math.round(360.0f / (float)n * 1.08f));
            l2.copies = 1;
            l2.mirror = false;
            l2.feather = n > 1 ? 0.12f : 0.0f;
            l2.blend = i == 0 ? 0 : 1;
        }
        this.changed(true);
    }

    private void drawBottom(GuiGraphics ctx, boolean world) {
        int y = this.py + this.ph - 58 + 4;
        ctx.fill(this.px + 8, y - 4, this.px + this.pw - 8, y - 3, Theme.withAlpha(-1, 0.06f));
        if (world) {
            String play = this.playing ? "\u275a\u275a" : "\u25b6";
            this.button(ctx, this.cx1, y, 18, 14, play, true, () -> {
                this.playing = !this.playing;
            });
            int sx1 = this.cx1 + 24;
            int sx2 = this.cx2 - 40;
            this.sliderTrack(ctx, sx1, sx2, y + 5, this.time, 0.0f, 24.0f, 0.05f, v -> {
                this.time = v.floatValue();
                WorldTweaks.previewTime = SkyMakerScreen.ticks(this.time);
            }, false);
            Theme.smallText(ctx, this.font, this.clock(this.time), sx2 + 6, y + 4, -920842, 0.75f, false);
        } else {
            Theme.smallText(ctx, this.font, Lang.t("Join a world to see the sky live (with time of day).", "In einer Welt siehst du den Himmel live (mit Uhrzeit)."), this.cx1, y + 4, -10525067, 0.75f, false);
        }
        int y2 = this.py + this.ph - 24;
        Theme.smallText(ctx, this.font, "Name", this.cx1, y2 + 4, -6511697, 0.75f, false);
        this.nameField.setX(this.cx1 + 30);
        this.nameField.setY(y2);
        int saveW = 92;
        this.nameField.setWidth(Math.max(50, this.cx2 - this.cx1 - 30 - saveW - 6 - (this.saved ? 44 : 0)));
        int bx = this.cx2 - saveW;
        this.saveRect = new int[]{bx, y2, bx + saveW, y2 + 14};
        this.button(ctx, bx, y2, saveW, 14, this.savingNow ? Lang.t("Saving\u2026", "Speichert\u2026") : Lang.t("Save & put on", "Speichern & an"), true, this::save);
        if (this.saved) {
            boolean armed = Util.getMillis() < this.deleteArmedUntil;
            this.button(ctx, bx - 44, y2, 40, 14, armed ? Lang.t("Sure?", "Sicher?") : Lang.t("Delete", "L\u00f6schen"), false, this::delete);
        }
        if (this.message != null && Util.getMillis() < this.messageUntil) {
            String m = Theme.ellipsize(this.font, this.message, Math.round((float)(this.pw - 24) / 0.75f));
            int my1 = this.py + this.ph - 58 - 13;
            ctx.fill(this.px + 6, my1 - 2, this.px + this.pw - 6, my1 + 9, -535817704);
            Theme.smallText(ctx, this.font, m, this.cx1, my1, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75f, false);
        }
    }

    private void drawFlat(GuiGraphics ctx) {
        String[][] dirs;
        if (this.fw < 120 || this.sky.layers.isEmpty() || this.sel >= this.sky.layers.size()) {
            return;
        }
        CustomSkies.Layer l = this.sky.layers.get(this.sel);
        Theme.smallText(ctx, this.font, Lang.t("IMAGE ", "BILD ") + (this.sel + 1) + Lang.t(" ALONE \u2013 DRAG TO MOVE", " ALLEIN \u2013 ZIEHEN ZUM VERSCHIEBEN"), this.fx, this.fy - 10, -520093697, 0.75f, true);
        ctx.fill(this.fx - 1, this.fy - 1, this.fx + this.fw + 1, this.fy + this.fh + 1, -16777216);
        ctx.blit(RenderPipelines.GUI_TEXTURED, FLAT_TEX, this.fx, this.fy, 0.0f, 0.0f, this.fw, this.fh, 384, 192, 384, 192);
        ctx.fill(this.fx, this.fy + this.fh / 2, this.fx + this.fw, this.fy + this.fh / 2 + 1, 0x40FFFFFF);
        for (String[] d : dirs = new String[][]{{"0.02", "N"}, {"0.25", Lang.t("E", "O")}, {"0.5", "S"}, {"0.75", "W"}, {"0.98", "N"}}) {
            float x = (float)this.fx + Float.parseFloat(d[0]) * (float)this.fw;
            Theme.smallText(ctx, this.font, d[1], x - 2.0f, this.fy + 3, -1056964609, 0.75f, true);
        }
        int frame = Theme.withAlpha(-1, 0.85f);
        if (l.pano) {
            Theme.outline(ctx, this.fx, this.fy, this.fx + this.fw, this.fy + this.fh, frame);
        } else {
            float heightDeg = Math.min(180.0f, l.width * l.aspect * l.stretch);
            int y1 = this.fy + Math.round((0.5f - (l.bottom + heightDeg) / 180.0f) * (float)this.fh);
            int y2 = this.fy + Math.round((0.5f - l.bottom / 180.0f) * (float)this.fh);
            int w = Math.round(l.width / 360.0f * (float)this.fw);
            ctx.enableScissor(this.fx, this.fy, this.fx + this.fw, this.fy + this.fh);
            for (int k = 0; k < l.copies; ++k) {
                float c = ((l.center / 360.0f + (float)k / (float)l.copies) % 1.0f + 1.0f) % 1.0f;
                int x = this.fx + Math.round(c * (float)this.fw) - w / 2;
                for (int off : new int[]{-this.fw, 0, this.fw}) {
                    Theme.outline(ctx, x + off, Math.max(this.fy, y1), x + off + w, Math.min(this.fy + this.fh, y2), frame);
                }
            }
            ctx.disableScissor();
        }
    }

    private boolean inside(int x1, int y1, int x2, int y2) {
        return this.mx >= x1 && this.mx < x2 && this.my >= y1 && this.my < y2;
    }

    private void hot(int x1, int y1, int x2, int y2, Runnable action) {
        if (this.inContent && (y2 <= this.clipY1 || y1 >= this.clipY2)) {
            return;
        }
        this.hots.add(new Hot(x1, y1, x2, y2, action));
    }

    private int label(GuiGraphics ctx, String text, int y) {
        Theme.label(ctx, this.font, text, this.cx1, y + 2, Theme.ACCENT_SOFT);
        return y + 14;
    }

    private int sub(GuiGraphics ctx, String text, int y) {
        Theme.smallText(ctx, this.font, text, this.cx1, y + 1, -6511697, 0.75f, false);
        return y + 10;
    }

    private int noteHeight(String text, int y) {
        int maxW = Math.round((float)(this.cx2 - this.cx1) / 0.75f);
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test;
            String string = test = line.isEmpty() ? word : String.valueOf(line) + " " + word;
            if (this.font.width(test) > maxW && !line.isEmpty()) {
                y += 9;
                line = new StringBuilder(word);
                continue;
            }
            line = new StringBuilder(test);
        }
        if (!line.isEmpty()) {
            y += 9;
        }
        return y + 5;
    }

    private int note(GuiGraphics ctx, String text, int y) {
        int maxW = Math.round((float)(this.cx2 - this.cx1) / 0.75f);
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test;
            String string = test = line.isEmpty() ? word : String.valueOf(line) + " " + word;
            if (this.font.width(test) > maxW && !line.isEmpty()) {
                Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, -10525067, 0.75f, false);
                y += 9;
                line = new StringBuilder(word);
                continue;
            }
            line = new StringBuilder(test);
        }
        if (!line.isEmpty()) {
            Theme.smallText(ctx, this.font, line.toString(), this.cx1, y, -10525067, 0.75f, false);
            y += 9;
        }
        return y + 5;
    }

    private void chip(GuiGraphics ctx, int x, int y, int w, String text, boolean on, Runnable action) {
        boolean hover = this.inside(x, y, x + w, y + 15);
        Theme.round(ctx, x, y, x + w, y + 15, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6f : 0.2f) : (hover ? Theme.CARD_HOVER : Theme.CARD));
        String t = Theme.ellipsize(this.font, text, w - 8);
        ctx.drawString(this.font, t, x + (w - this.font.width(t)) / 2, y + 4, on ? -1 : -6511697, false);
        this.hot(x, y, x + w, y + 15, action);
    }

    private int seg(GuiGraphics ctx, int y, String[] labels, int active, IntConsumer pick) {
        int perRow = labels.length > 4 ? (labels.length + 1) / 2 : labels.length;
        int w = this.cx2 - this.cx1;
        int bw = (w - (perRow - 1) * 3) / perRow;
        int i = 0;
        while (i < labels.length) {
            int x = this.cx1 + i % perRow * (bw + 3);
            int yy = y + i / perRow * 17;
            boolean on = i == active;
            boolean hover = this.inside(x, yy, x + bw, yy + 14);
            Theme.round(ctx, x, yy, x + bw, yy + 14, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6f : 0.0f) : (hover ? Theme.CARD_HOVER : Theme.CARD));
            String t = Theme.ellipsize(this.font, labels[i], Math.round((float)(bw - 4) / 0.75f));
            Theme.smallText(ctx, this.font, t, (float)x + ((float)bw - (float)this.font.width(t) * 0.75f) / 2.0f, yy + 4, on ? -1 : -6511697, 0.75f, false);
            int idx = i++;
            this.hot(x, yy, x + bw, yy + 14, () -> {
                pick.accept(idx);
                this.changed(false);
            });
        }
        return y + (labels.length + perRow - 1) / perRow * 17 + 3;
    }

    private int slider(GuiGraphics ctx, int y, String label, float value, float min, float max, float step, Function<Float, String> fmt, Consumer<Float> set) {
        Theme.smallText(ctx, this.font, label, this.cx1, y + 1, -6511697, 0.75f, false);
        String v = fmt.apply(Float.valueOf(value));
        Theme.smallText(ctx, this.font, v, (float)this.cx2 - (float)this.font.width(v) * 0.75f, y + 1, -10525067, 0.75f, false);
        this.sliderTrack(ctx, this.cx1, this.cx2, y + 11, value, min, max, step, set, true);
        return y + 20;
    }

    private void sliderTrack(GuiGraphics ctx, int x1, int x2, int y, float value, float min, float max, float step, Consumer<Float> set, boolean content) {
        float k = Math.max(0.0f, Math.min(1.0f, (value - min) / (max - min)));
        ctx.fill(x1, y, x2, y + 3, Theme.withAlpha(-1, 0.12f));
        int kx = x1 + Math.round((float)(x2 - x1) * k);
        Theme.hGradient(ctx, x1, y, Math.max(x1 + 1, kx), y + 3, Theme.ACCENT_A, Theme.ACCENT_B);
        boolean hover = this.inside(x1 - 2, y - 4, x2 + 2, y + 7);
        ctx.fill(kx - 2, y - 3, kx + 2, y + 6, hover ? -1 : -1776404);
        Runnable start = () -> {
            this.drag = new Drag(x1, x2, min, max, step, v -> {
                set.accept((Float)v);
                if (content) {
                    this.changed(false);
                }
            });
        };
        if (content) {
            this.hot(x1 - 2, y - 4, x2 + 2, y + 7, start);
        } else {
            this.hots.add(new Hot(x1 - 2, y - 4, x2 + 2, y + 7, start));
        }
    }

    private int toggle(GuiGraphics ctx, int y, String label, boolean value, Consumer<Boolean> set) {
        boolean hover = this.inside(this.cx1, y, this.cx2, y + 14);
        Theme.smallText(ctx, this.font, label, this.cx1, y + 4, hover ? -920842 : -6511697, 0.75f, false);
        int sx2 = this.cx2;
        int sx1 = sx2 - 20;
        int sy = y + 2;
        Theme.round(ctx, sx1, sy, sx2, sy + 10, value ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5f) : Theme.withAlpha(-1, 0.14f));
        int knob = value ? sx2 - 9 : sx1 + 1;
        Theme.round(ctx, knob, sy + 1, knob + 8, sy + 9, -1);
        this.hot(this.cx1, y, this.cx2, y + 14, () -> {
            set.accept(!value);
            this.changed(false);
        });
        return y + 17;
    }

    private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, Runnable action) {
        boolean hover = this.inside(x, y, x + w, y + h);
        int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6f : 0.0f) : (hover ? Theme.CARD_HOVER : Theme.CARD);
        Theme.round(ctx, x, y, x + w, y + h, bg);
        String shown = Theme.ellipsize(this.font, label, Math.round((float)(w - 6) / 0.75f));
        Theme.smallText(ctx, this.font, shown, (float)x + ((float)w - (float)this.font.width(shown) * 0.75f) / 2.0f, (float)y + (float)(h - 6) / 2.0f, accent ? -1 : (hover ? -920842 : -6511697), 0.75f, false);
        this.hot(x, y, x + w, y + h, action);
    }

    private String percent(float v) {
        return Math.round(v * 100.0f) + " %";
    }

    private String clock(float hours) {
        int m = Math.floorMod(Math.round(hours * 60.0f), 1440);
        return m / 60 + ":" + String.format(Locale.ROOT, "%02d", m % 60);
    }

    private static String roleName(String role) {
        return switch (role) {
            case "day" -> Lang.t("Day", "Tag");
            case "sunset" -> Lang.t("Sunset", "Abendrot");
            case "night" -> Lang.t("Night", "Nacht");
            case "sunrise" -> Lang.t("Sunrise", "Morgen");
            case "custom" -> Lang.t("Own time", "Eigene Zeit");
            default -> Lang.t("Always", "Immer");
        };
    }

    @Override
    protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
        if (click.button() == 0) {
            double x = click.x();
            double y = click.y();
            if (this.nameField != null && this.nameField.isMouseOver(x, y)) {
                return super.mouseClickedScaled(click, doubled);
            }
            if (this.nameField != null) {
                this.nameField.setFocused(false);
            }
            for (int i = this.hots.size() - 1; i >= 0; --i) {
                Hot h = this.hots.get(i);
                if (!(x >= (double)h.x1()) || !(x < (double)h.x2()) || !(y >= (double)h.y1()) || !(y < (double)h.y2())) continue;
                if (ModConfig.get().sounds) {
                    Compat.playClick();
                }
                h.action().run();
                if (this.drag != null) {
                    this.dragTo(x);
                }
                return true;
            }
            if (!this.sky.layers.isEmpty() && x >= (double)this.fx && x < (double)(this.fx + this.fw) && y >= (double)this.fy && y < (double)(this.fy + this.fh)) {
                this.flatDragging = true;
                return true;
            }
            if (this.minecraft.level != null && x < (double)this.px) {
                this.lookDragging = true;
                return true;
            }
        }
        return super.mouseClickedScaled(click, doubled);
    }

    private void dragTo(double x) {
        Drag d = this.drag;
        float k = (float)Math.max(0.0, Math.min(1.0, (x - (double)d.x1()) / (double)Math.max(1, d.x2() - d.x1())));
        float v = d.min() + k * (d.max() - d.min());
        v = (float)Math.round(v / d.step()) * d.step();
        d.set().accept(Float.valueOf(Math.max(d.min(), Math.min(d.max(), v))));
    }

    @Override
    protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
        if (this.drag != null) {
            this.dragTo(click.x());
            return true;
        }
        if (this.flatDragging && this.sel < this.sky.layers.size()) {
            CustomSkies.Layer l = this.sky.layers.get(this.sel);
            l.center = ((l.center + (float)(dx / (double)this.fw * 360.0)) % 360.0f + 360.0f) % 360.0f;
            if (!l.pano) {
                l.bottom = Math.max(-60.0f, Math.min(80.0f, l.bottom - (float)(dy / (double)this.fh * 180.0)));
            }
            this.changed(false);
            return true;
        }
        if (this.lookDragging && this.minecraft.player != null) {
            LocalPlayer p = this.minecraft.player;
            p.setYRot(p.getYRot() + (float)dx * 0.4f);
            p.setXRot(Math.max(-90.0f, Math.min(90.0f, p.getXRot() + (float)dy * 0.4f)));
            return true;
        }
        return super.mouseDraggedScaled(click, dx, dy);
    }

    @Override
    protected boolean mouseReleasedScaled(MouseButtonEvent click) {
        if (this.drag != null || this.flatDragging || this.lookDragging) {
            this.drag = null;
            this.flatDragging = false;
            this.lookDragging = false;
            this.changedAt = Util.getMillis() - 200L;
            return true;
        }
        return super.mouseReleasedScaled(click);
    }

    @Override
    protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX >= (double)this.px && mouseX < (double)(this.px + this.pw) && mouseY >= (double)this.clipY1 && mouseY < (double)this.clipY2) {
            this.scrollTarget -= (float)vertical * 24.0f;
            return true;
        }
        return true;
    }

    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    public void removed() {
        WorldTweaks.previewTime = -1L;
        SkyPacks.preview(null);
        BAKER.execute(() -> {
            for (int i = 0; i < 2; ++i) {
                try {
                    CustomSkies.delete("_preview" + i);
                    continue;
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
        });
        if (this.minecraft != null) {
            this.minecraft.getTextureManager().release(FLAT_TEX);
            for (Identifier id : THUMBS) {
                this.minecraft.getTextureManager().release(id);
            }
        }
        super.removed();
    }

    void helpForTest() {
        this.helpOpen = true;
    }

    void timeForTest(float hours) {
        this.time = hours;
        WorldTweaks.previewTime = SkyMakerScreen.ticks(hours);
    }

    void saveForTest() {
        this.save();
    }

    boolean clickForTest(int x, int y) {
        for (int i = this.hots.size() - 1; i >= 0; --i) {
            Hot h = this.hots.get(i);
            if (x < h.x1() || x >= h.x2() || y < h.y1() || y >= h.y2()) continue;
            h.action().run();
            return true;
        }
        return false;
    }

    void sunForTest(boolean on) {
        this.sky.showSun = on;
        this.changed(false);
    }

    List<String> layersForTest() {
        ArrayList<String> out = new ArrayList<String>();
        for (int i = 0; i < this.sky.layers.size(); ++i) {
            CustomSkies.Layer l = this.sky.layers.get(i);
            out.add(String.format(Locale.ROOT, "%d rolle=%s art=%s pano=%s horizont=%.2f kopien=%d breite=%.0f strecken=%.2f nahtlos=%s unten=%.0f bild=%dx%d", i + 1, l.role, l.kind, l.pano, Float.valueOf(l.horizon), l.copies, Float.valueOf(l.width), Float.valueOf(l.stretch), l.seamless, Float.valueOf(l.bottom), this.images.get(i).getWidth(), this.images.get(i).getHeight()));
        }
        return out;
    }

    boolean clickSaveForTest() {
        return this.clickForTest((this.saveRect[0] + this.saveRect[2]) / 2, (this.saveRect[1] + this.saveRect[3]) / 2);
    }

    boolean clickBackForTest() {
        return this.clickForTest((this.backRect[0] + this.backRect[2]) / 2, (this.backRect[1] + this.backRect[3]) / 2);
    }

    void selectForTest(int i) {
        this.sel = i;
        this.flatDirty = true;
    }

    void templateForTest(boolean withSunset) {
        String[] stringArray;
        if (withSunset) {
            String[] stringArray2 = new String[4];
            stringArray2[0] = "day";
            stringArray2[1] = "sunset";
            stringArray2[2] = "night";
            stringArray = stringArray2;
            stringArray2[3] = "sunrise";
        } else {
            String[] stringArray3 = new String[4];
            stringArray3[0] = "day";
            stringArray3[1] = "night";
            stringArray3[2] = "night";
            stringArray = stringArray3;
            stringArray3[3] = "night";
        }
        this.template(stringArray);
    }

    boolean idleForTest() {
        return !this.baking && !this.bakeDirty && !this.savingNow;
    }

    String packForTest() {
        return this.sky.packName();
    }

    void deleteForTest() {
        this.deleteArmedUntil = Util.getMillis() + 3000L;
        this.delete();
    }

    static {
        for (int i = 0; i < 4; ++i) {
            SkyMakerScreen.THUMBS[i] = Identifier.fromNamespaceAndPath((String)"astrax", (String)("skymaker_thumb_" + i));
        }
    }

    private record Drag(int x1, int x2, float min, float max, float step, Consumer<Float> set) {
    }

    private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
    }
}
