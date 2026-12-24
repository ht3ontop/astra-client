package com.astra.studio.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.hit.HurtProgress;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.online.TextFilter;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.RoleSign;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionfc;

public final class TikTokTag {
    public static final String PREFIX = "https://www.tiktok.com/";
    public static final List<FontChoice> FONTS = List.of(new FontChoice("minecraft", "Minecraft", "Minecraft", List.of(), false), new FontChoice("clean", "Clean", "Clean", List.of("Segoe UI", "Helvetica Neue", "Arial", "SansSerif"), false), new FontChoice("bold", "Bold", "Fett", List.of("Arial Black", "Segoe UI Black", "Arial", "SansSerif"), true), new FontChoice("serif", "Serif", "Serif", List.of("Georgia", "Times New Roman", "Serif"), false), new FontChoice("mono", "Mono", "Mono", List.of("Consolas", "Courier New", "Monospaced"), false), new FontChoice("fun", "Fun", "Fun", List.of("Comic Sans MS", "Segoe Print", "SansSerif"), true), new FontChoice("impact", "Impact", "Impact", List.of("Impact", "Arial Black", "SansSerif"), false));
    public static final List<String> BACKGROUNDS = List.of("clean", "dark", "pill", "outline");
    private static final float LINE = 0.225f;
    private static final int SPLIT = 4;
    private static final LinkedHashMap<String, Label> LABELS = new LinkedHashMap(16, 0.75f, true);
    private static final int MAX_LABELS = 40;
    private static int nextLabel;
    private static long nextPaint;
    private static final Identifier PILL;
    private static boolean pillReady;
    private static Set<String> families;
    private static final int PAD_Y = 14;

    public static String backgroundName(String id) {
        return switch (id) {
            case "clean" -> Lang.t("Clean (text only)", "Clean (nur Schrift)");
            case "pill" -> Lang.t("Pill", "Pille");
            case "outline" -> Lang.t("Outline", "Umriss");
            default -> Lang.t("Dark box", "Dunkler Kasten");
        };
    }

    static float band() {
        float p = (float)(Util.getMillis() % 2600L) / 1300.0f;
        return p > 1.0f ? 9.0f : -0.25f + p * 1.5f;
    }

    public static Line own() {
        ModConfig c = ModConfig.get();
        boolean media = DiscordLink.has(8);
        return new Line(!c.ttCustom, c.ttCustom ? TikTokTag.ownText() : c.ttName, c.ttFont, c.ttBackground, c.ttColor, c.ttRainbow, c.ttScale, c.ttHeight, media && c.ttGradient ? c.ttColor2 & 0xFFFFFF : -1, media && c.ttShimmer);
    }

    private static String ownText() {
        return TextFilter.maskRoles(TextFilter.clean(ModConfig.get().ttText, DiscordLink.has(1) ? 80 : 40), DiscordLink.otherRoles());
    }

    public static boolean roleNameInText() {
        ModConfig c = ModConfig.get();
        return c.ttCustom && !TikTokTag.ownText().equals(TextFilter.clean(c.ttText, DiscordLink.has(1) ? 80 : 40));
    }

    public static Line shown() {
        String x = OnlineCosmetics.ownTextOverride();
        if (x == null) {
            return TikTokTag.active() ? TikTokTag.own() : null;
        }
        if (x.equals("-")) {
            return null;
        }
        if (ModConfig.get().ttShared && TikTokTag.active()) {
            Line o = TikTokTag.own();
            return new Line(false, x, o.font(), o.background(), o.color(), o.rainbow(), o.scale(), o.height(), o.color2(), o.shimmer());
        }
        return new Line(false, x, "minecraft", "dark", 0xFFFFFF, false, 0.8f, 0.0f, -1, false);
    }

    public static boolean shownActive() {
        String x = OnlineCosmetics.ownTextOverride();
        return x == null ? TikTokTag.active() : !x.equals("-");
    }

    public static boolean active() {
        ModConfig c = ModConfig.get();
        return c.ttOn && AccessControl.isAllowed() && (!c.ttCustom || !TextFilter.clean(c.ttText).isEmpty());
    }

    public static boolean onlyTag(EntityRenderState state) {
        HurtProgress p;
        return state instanceof HurtProgress && (p = (HurtProgress)state).astra$isSelf() && (TikTokTag.shownActive() || RoleSign.active()) && !ModConfig.get().ownNametag;
    }

    public static void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean live;
        RoleSign.Look sign;
        Line l;
        HurtProgress p;
        block19: {
            block18: {
                if (!(state instanceof HurtProgress)) break block18;
                p = (HurtProgress)state;
                if (state.nameTagAttachment != null) break block19;
            }
            return;
        }
        boolean self = p.astra$isSelf();
        if (self) {
            l = TikTokTag.shown();
            sign = RoleSign.own();
            live = RoleSign.live();
        } else {
            if (p.astra$remote() == null || state.nameTag == null) {
                return;
            }
            UUID id = p.astra$remote().id();
            l = OnlineCosmetics.line(id);
            sign = OnlineCosmetics.sign(id);
            live = OnlineCosmetics.live(id);
        }
        if (l == null && sign == null && !live) {
            return;
        }
        boolean nameShown = !self || ModConfig.get().ownNametag;
        Vec3 a = state.nameTagAttachment;
        float bottom = (float)a.y + 0.5f + (nameShown ? 0.08f + TikTokTag.scoreLift(state) : -0.2f);
        bottom += RoleSign.submit(pose, collector, camera, a, bottom, sign, live);
        if (l == null) {
            return;
        }
        bottom += l.height();
        float s = l.scale();
        FontChoice f = l.fontChoice();
        pose.pushPose();
        if (f.families().isEmpty()) {
            Font font = Minecraft.getInstance().font;
            String bg = l.background();
            List<String> rows = l.rows();
            int step = "pill".equals(bg) ? 14 : 10;
            pose.translate(a.x, (double)(bottom + (0.225f + (float)((rows.size() - 1) * step) * 0.025f) * s), a.z);
            pose.mulPose((Quaternionfc)camera.orientation);
            pose.scale(0.025f * s, -0.025f * s, 0.025f * s);
            for (int i = 0; i < rows.size(); ++i) {
                FormattedCharSequence seq = l.text(rows.get(i)).getVisualOrderText();
                int w = font.width(seq);
                int y = i * step;
                if ("pill".equals(bg)) {
                    Identifier pill = TikTokTag.pillTexture();
                    float pw = w + 12;
                    float ph = 13.0f;
                    pose.pushPose();
                    pose.translate(0.0f, 0.0f, -1.0f);
                    collector.submitCustomGeometry(pose, Compat.glow(pill), (entry, vc) -> TikTokTag.quad(vc, entry, -pw / 2.0f, (float)y - 2.5f, pw, ph, -1, true));
                    pose.popPose();
                }
                if ("dark".equals(bg) && state.isDiscrete) {
                    collector.submitText(pose, (float)(-w) / 2.0f, (float)y, seq, false, Font.DisplayMode.NORMAL, 0xF000F0, 0x20FFFFFF, 0x40000000, 0);
                } else if ("dark".equals(bg)) {
                    collector.submitText(pose, (float)(-w) / 2.0f, (float)y, seq, false, Font.DisplayMode.SEE_THROUGH, 0xF000F0, 0x20FFFFFF, 0x40000000, 0);
                }
                collector.submitText(pose, (float)(-w) / 2.0f, (float)y, seq, "clean".equals(bg), Font.DisplayMode.NORMAL, 0xF000F0, -1, 0, "outline".equals(bg) ? -16777216 : 0);
            }
        } else {
            Label label = TikTokTag.label(self ? "" : p.astra$remote().id().toString(), l);
            if (label != null) {
                float h = 0.30375f * s * (float)label.h / (float)label.row;
                float w = h * (float)label.w / (float)label.h;
                pose.translate(a.x, (double)(bottom + h / 2.0f), a.z);
                pose.mulPose((Quaternionfc)camera.orientation);
                if (label.texH == label.h) {
                    collector.submitCustomGeometry(pose, Compat.glow(label.texture), (entry, vc) -> TikTokTag.quad(vc, entry, -w / 2.0f, -h / 2.0f, w, h, -1, false));
                } else {
                    float v = (float)label.h / (float)label.texH;
                    float v2 = (float)(label.h + 4) / (float)label.texH;
                    float half = h * (float)label.row / (float)label.h * 0.55f;
                    float x = (TikTokTag.band() - 0.5f) * w;
                    float lean = h * 0.3f;
                    float u = TikTokTag.band();
                    int glint = l.glint() & 0xFFFFFF;
                    int on = 0xE0000000 | glint;
                    collector.submitCustomGeometry(pose, Compat.glowInOrder(label.texture), (entry, vc) -> {
                        RoleSign.quad(vc, entry, -w / 2.0f, -h / 2.0f, w, h, 0.0f, 0.0f, 1.0f, v, -1, -1, 0.0f);
                        if (u > 2.0f) {
                            return;
                        }
                        RoleSign.quad(vc, entry, x - half - lean / 2.0f, -h / 2.0f, half, h, u - (half + lean / 2.0f) / w, v2, u - lean / 2.0f / w, v2 + v, glint, on, lean);
                        RoleSign.quad(vc, entry, x - lean / 2.0f, -h / 2.0f, half, h, u - lean / 2.0f / w, v2, u + (half - lean / 2.0f) / w, v2 + v, on, glint, lean);
                    });
                }
            }
        }
        pose.popPose();
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private static float scoreLift(EntityRenderState state) {
        if (!(state instanceof AvatarRenderState)) return 0.0f;
        AvatarRenderState v = (AvatarRenderState)state;
        if (v.scoreText == null) return 0.0f;
        return 0.25875f;
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose entry, float x, float y, float w, float h, int color, boolean down) {
        float[][] fArrayArray;
        if (down) {
            float[][] fArrayArray2 = new float[4][];
            fArrayArray2[0] = new float[]{x, y, 0.0f, 0.0f};
            fArrayArray2[1] = new float[]{x + w, y, 1.0f, 0.0f};
            fArrayArray2[2] = new float[]{x + w, y + h, 1.0f, 1.0f};
            fArrayArray = fArrayArray2;
            fArrayArray2[3] = new float[]{x, y + h, 0.0f, 1.0f};
        } else {
            float[][] fArrayArray3 = new float[4][];
            fArrayArray3[0] = new float[]{x, y + h, 0.0f, 0.0f};
            fArrayArray3[1] = new float[]{x + w, y + h, 1.0f, 0.0f};
            fArrayArray3[2] = new float[]{x + w, y, 1.0f, 1.0f};
            fArrayArray = fArrayArray3;
            fArrayArray3[3] = new float[]{x, y, 0.0f, 1.0f};
        }
        float[][] corners = fArrayArray;
        for (int side = 0; side < 2; ++side) {
            for (int i = 0; i < 4; ++i) {
                float[] p = corners[side == 0 ? i : 3 - i];
                vc.addVertex(entry, p[0], p[1], 0.0f).setColor(color).setUv(p[2], p[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, side == 0 ? 1.0f : -1.0f);
            }
        }
    }

    public static Identifier labelTexture() {
        Label l = TikTokTag.label("", TikTokTag.own());
        return l == null ? null : l.texture;
    }

    public static int labelWidth() {
        Label l = LABELS.get("");
        return l == null ? 1 : l.w;
    }

    public static int labelHeight() {
        Label l = LABELS.get("");
        return l == null ? 1 : l.h;
    }

    public static int labelTextureHeight() {
        Label l = LABELS.get("");
        return l == null ? 1 : l.texH;
    }

    public static void previewShine(GuiGraphics ctx, int x, int y, int w, int h) {
        Label l = LABELS.get("");
        float u = TikTokTag.band();
        if (l == null || l.texH == l.h || u > 2.0f) {
            return;
        }
        float half = (float)(h * l.row) / (float)l.h * 0.55f;
        float mid = u * (float)w;
        int glint = TikTokTag.own().glint() & 0xFFFFFF;
        int i = Math.max(0, (int)(mid - half));
        while ((float)i < Math.min((float)w, mid + half)) {
            int a = Math.round(224.0f * Math.max(0.0f, 1.0f - Math.abs((float)i + 0.5f - mid) / half));
            ctx.blit(RenderPipelines.GUI_TEXTURED, l.texture, x + i, y, (float)(i * l.w) / (float)w, (float)(l.h + 4), 1, h, Math.max(1, l.w / w), l.h, l.w, l.texH, a << 24 | glint);
            ++i;
        }
    }

    public static void clearRemote() {
        LABELS.entrySet().removeIf(e -> {
            if (((String)e.getKey()).isEmpty()) {
                return false;
            }
            Minecraft.getInstance().getTextureManager().release(((Label)e.getValue()).texture);
            return true;
        });
    }

    private static Label label(String owner, Line l) {
        FontChoice f = l.fontChoice();
        if (f.families().isEmpty()) {
            return null;
        }
        long now = Util.getMillis();
        int color = l.rainbow() ? HitColor.rainbow((float)Math.round((double)now / 125.0) * 0.125f) : l.color();
        String key = l.prefix() + l.name() + "|" + f.id() + "|" + l.background() + "|" + Integer.toHexString(color) + "|" + l.color2() + "|" + l.shimmer();
        Label old = LABELS.get(owner);
        if (old != null && old.key.equals(key)) {
            return old;
        }
        if (!owner.isEmpty()) {
            if (now < nextPaint || old != null && l.rainbow() && now - old.paintedAt < 250L + 125L * (long)LABELS.size()) {
                return old;
            }
            nextPaint = now + 30L;
        }
        List<String> rows = l.rows();
        BufferedImage img = TikTokTag.render(l.prefix(), rows, f, l.background(), color, l.color2(), false);
        int h = img.getHeight();
        int texH = l.shimmer() ? h * 2 + 4 : h;
        NativeImage ni = new NativeImage(img.getWidth(), texH, true);
        for (int y = 0; y < h; ++y) {
            for (int x = 0; x < img.getWidth(); ++x) {
                ni.setPixel(x, y, img.getRGB(x, y));
            }
        }
        if (l.shimmer()) {
            BufferedImage white = TikTokTag.render(l.prefix(), rows, f, l.background(), color, -1, true);
            for (int y = 0; y < h; ++y) {
                for (int x = 0; x < img.getWidth(); ++x) {
                    ni.setPixel(x, h + 4 + y, white.getRGB(x, y));
                }
            }
        }
        Identifier id = old != null ? old.texture : Identifier.fromNamespaceAndPath((String)"astrax", (String)("tt_label_" + nextLabel++));
        Minecraft.getInstance().getTextureManager().register(id, Compat.smoothTexture("tt label", ni));
        Label made = new Label(id, img.getWidth(), img.getHeight(), texH, (img.getHeight() - 28) / rows.size() + 28, key, now);
        LABELS.put(owner, made);
        if (LABELS.size() > 40) {
            Iterator<Map.Entry<String, Label>> it = LABELS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Label> e = it.next();
                if (e.getKey().isEmpty() || e.getKey().equals(owner)) continue;
                Minecraft.getInstance().getTextureManager().release(e.getValue().texture);
                it.remove();
                break;
            }
        }
        return made;
    }

    public static synchronized String family(FontChoice f) {
        if (families == null) {
            families = new HashSet<String>();
            try {
                families.addAll(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        for (String fam : f.families()) {
            if (!families.contains(fam)) continue;
            return fam;
        }
        return f.families().get(f.families().size() - 1);
    }

    static BufferedImage render(String prefix, List<String> rows, FontChoice f, String bg, int color, int color2, boolean letters) {
        java.awt.Font font = new java.awt.Font(TikTokTag.family(f), f.bold() ? 1 : 0, 56);
        BufferedImage probe = new BufferedImage(1, 1, 2);
        Graphics2D pg = probe.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FontMetrics fm = pg.getFontMetrics(font);
        int pw = fm.stringWidth(prefix);
        int nw = 0;
        for (String row : rows) {
            nw = Math.max(nw, fm.stringWidth(row));
        }
        int padX = "pill".equals(bg) ? 34 : 20;
        int lineH = fm.getAscent() + fm.getDescent();
        int w = Math.max(8, pw + nw + padX * 2);
        int h = lineH * rows.size() + 28;
        int arc = lineH + 28;
        pg.dispose();
        BufferedImage img = new BufferedImage(w, h, 2);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        if (!letters) {
            switch (bg) {
                case "dark": {
                    g.setColor(new Color(0, 0, 0, 120));
                    g.fillRoundRect(0, 0, w, h, 22, 22);
                    break;
                }
                case "pill": {
                    g.setPaint(new GradientPaint(0.0f, 0.0f, new Color(-7643914, true), w, h, new Color(-1292135, true)));
                    g.fillRoundRect(0, 0, w, h, arc, arc);
                    g.setColor(new Color(255, 255, 255, 90));
                    g.setStroke(new BasicStroke(3.0f));
                    g.drawRoundRect(2, 2, w - 5, h - 5, arc - 4, arc - 4);
                    break;
                }
            }
        }
        g.setFont(font);
        for (int i = 0; i < rows.size(); ++i) {
            int baseline = 14 + i * lineH + fm.getAscent();
            int x = (w - pw - fm.stringWidth(rows.get(i))) / 2;
            GlyphVector gvPrefix = font.createGlyphVector(g.getFontRenderContext(), prefix);
            GlyphVector gvName = font.createGlyphVector(g.getFontRenderContext(), rows.get(i));
            Shape sp = gvPrefix.getOutline(x, baseline);
            Shape sn = gvName.getOutline(x + pw, baseline);
            if (letters) {
                g.setColor(Color.WHITE);
                g.fill(sn);
                continue;
            }
            if ("outline".equals(bg)) {
                g.setColor(new Color(0, 0, 0, 230));
                g.setStroke(new BasicStroke(9.0f, 1, 1));
                g.draw(sp);
                g.draw(sn);
            } else if ("clean".equals(bg)) {
                g.setColor(new Color(0, 0, 0, 110));
                g.fill(AffineTransform.getTranslateInstance(3.0, 3.0).createTransformedShape(sp));
                g.fill(AffineTransform.getTranslateInstance(3.0, 3.0).createTransformedShape(sn));
            }
            g.setColor(new Color(-1, true));
            g.fill(sp);
            float from = x + pw;
            float to = from + (float)Math.max(1, fm.stringWidth(rows.get(i)));
            g.setPaint(color2 == -1 ? new Color(color | 0xFF000000, true) : new GradientPaint(from, 0.0f, new Color(color), to, 0.0f, new Color(color2)));
            g.fill(sn);
        }
        g.dispose();
        return img;
    }

    private static Identifier pillTexture() {
        if (!pillReady) {
            BufferedImage img = new BufferedImage(256, 52, 2);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0.0f, 0.0f, new Color(-7643914, true), 256.0f, 52.0f, new Color(-1292135, true)));
            g.fillRoundRect(0, 0, 256, 52, 52, 52);
            g.dispose();
            NativeImage ni = new NativeImage(256, 52, true);
            for (int y = 0; y < 52; ++y) {
                for (int x = 0; x < 256; ++x) {
                    ni.setPixel(x, y, img.getRGB(x, y));
                }
            }
            Minecraft.getInstance().getTextureManager().register(PILL, Compat.smoothTexture("tt pill", ni));
            pillReady = true;
        }
        return PILL;
    }

    private TikTokTag() {
    }

    static {
        PILL = Identifier.fromNamespaceAndPath((String)"astrax", (String)"tt_pill");
    }

    public record Line(boolean link, String name, String font, String background, int color, boolean rainbow, float scale, float height, int color2, boolean shimmer) {
        public Line {
            name = TextFilter.clean(name, link ? 40 : 80);
            background = BACKGROUNDS.contains(background) ? background : "dark";
            color |= 0xFF000000;
            color2 = rainbow || color2 == -1 ? -1 : color2 & 0xFFFFFF;
            scale = Float.isFinite(scale) ? Math.max(0.5f, Math.min(2.0f, scale)) : 0.8f;
            height = Float.isFinite(height) ? Math.max(-0.5f, Math.min(1.0f, height)) : 0.0f;
        }

        public String prefix() {
            return this.link ? TikTokTag.PREFIX : "";
        }

        public int shownColor() {
            return this.rainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0f) : this.color;
        }

        public Component text(String row) {
            MutableComponent out = Component.literal((String)this.prefix());
            if (this.color2 == -1 && !this.shimmer) {
                return out.append((Component)Component.literal((String)row).withColor(this.shownColor() & 0xFFFFFF));
            }
            int n = row.length();
            for (int i = 0; i < n; ++i) {
                int c;
                float t = n == 1 ? 0.5f : (float)i / ((float)n - 1.0f);
                int n2 = c = this.color2 == -1 ? this.shownColor() : Theme.lerpColor(this.color, 0xFF000000 | this.color2, t);
                if (this.shimmer) {
                    c = Theme.lerpColor(c, this.glint(), 0.9f * Math.max(0.0f, 1.0f - Math.abs(t - TikTokTag.band()) / Math.max(0.12f, 1.6f / (float)n)));
                }
                out.append((Component)Component.literal((String)String.valueOf(row.charAt(i))).withColor(c & 0xFFFFFF));
            }
            return out;
        }

        int glint() {
            int c = this.shownColor();
            return 0.299 * (double)(c >> 16 & 0xFF) + 0.587 * (double)(c >> 8 & 0xFF) + 0.114 * (double)(c & 0xFF) > 195.0 ? -15821 : -1;
        }

        public List<String> rows() {
            if (this.name.length() <= 40) {
                return List.of(this.name);
            }
            int mid = this.name.length() / 2;
            for (int d = 0; d < mid; ++d) {
                for (int at : new int[]{mid - d, mid + d}) {
                    if (at >= this.name.length() || this.name.charAt(at) != ' ') continue;
                    return List.of(this.name.substring(0, at), this.name.substring(at + 1));
                }
            }
            return List.of(this.name.substring(0, mid), this.name.substring(mid));
        }

        public FontChoice fontChoice() {
            for (FontChoice f : FONTS) {
                if (!f.id().equals(this.font)) continue;
                return f;
            }
            return FONTS.get(0);
        }
    }

    public record FontChoice(String id, String en, String de, List<String> families, boolean bold) {
    }

    private record Label(Identifier texture, int w, int h, int texH, int row, String key, long paintedAt) {
    }
}
