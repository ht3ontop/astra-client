package com.astra.styles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class MaceEffect {
    public static final String[][] EFFECTS = new String[][]{{"ring", "Shockwave Ring"}, {"crater", "Crater"}, {"lightning", "Lightning Slam"}, {"anime", "Anime Impact"}, {"meteor", "Meteor Impact"}, {"shatter", "Glass Shatter"}, {"gravity", "Gravity Pulse"}, {"damage", "Damage Number"},
        {"twinwave", "Twin Wave"}, {"circle", "Glow Circle"}, {"firemeteor", "Fire Meteor"}, {"thunder", "Thunder Strike"}, {"cracks", "Ground Cracks"}, {"runes", "Rune Circle"}, {"blackhole", "Black Hole"}, {"crystals", "Ice Crystals"}, {"blades", "Blades"}, {"windburst", "Wind Burst"}, {"nova", "Nova"}};
    private static final List<Fx> FX = new ArrayList<Fx>();
    private static final Random RANDOM = new Random();

    private MaceEffect() {
    }

    public static boolean valid(String effect) {
        for (String[] e : EFFECTS) {
            if (!e[0].equals(effect)) continue;
            return true;
        }
        return false;
    }

    public static void onAttack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !MaceEffect.valid(StyleFx.maceEffect) || !player.getMainHandItem().is(Items.MACE)) {
            return;
        }
        double fall = player.fallDistance;
        if (fall <= 1.5 || player.isFallFlying()) {
            return;
        }
        if (!(target instanceof net.minecraft.world.entity.LivingEntity living)) {
            return;
        }
        // Not yet: only when the hit really does damage (no shield, not still invulnerable from the last hit).
        pending = new Pending(living, fall, living.hurtTime, System.currentTimeMillis());
    }

    private record Pending(net.minecraft.world.entity.LivingEntity target, double fall, int hurtBefore, long at) {
    }

    private static Pending pending;

    /** Every tick: did the slammed target get hurt (the server's damage event starts its hurt animation)? */
    static void checkPending() {
        Pending p = pending;
        if (p == null) {
            return;
        }
        net.minecraft.world.entity.LivingEntity t = p.target();
        if (System.currentTimeMillis() - p.at() > 600L || t.isRemoved() && !t.isDeadOrDying()) {
            pending = null;
            return;
        }
        if (t.hurtTime > p.hurtBefore() || p.hurtBefore() > 0 && t.hurtTime == t.hurtDuration || t.isDeadOrDying()) {
            pending = null;
            if (com.astra.StunSlamStreak.replacesMace()) {
                return;
            }
            MaceEffect.play(StyleFx.maceEffect, new Vec3(t.getX(), t.getY(), t.getZ()), p.fall(), t.getBbHeight());
        }
    }

    static float smashBonus(double fall) {
        if (fall <= 3.0) {
            return (float)(4.0 * fall);
        }
        if (fall <= 8.0) {
            return (float)(12.0 + 2.0 * (fall - 3.0));
        }
        return (float)(22.0 + (fall - 8.0));
    }

    public static void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !MaceEffect.valid(StyleFx.maceEffect)) {
            return;
        }
        Vec3 look = mc.player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(4.0);
        MaceEffect.play(StyleFx.maceEffect, new Vec3(mc.player.getX() + look.x, mc.player.getY(), mc.player.getZ() + look.z), 10.0, 1.8f);
    }

    public static void play(String effect, Vec3 at, double fall, float height) {
        if ("lightning".equals(effect)) {
            KillEffect.play("lightning", at, "", 0);
        }
        if (MaceArt.has(effect)) {
            MaceArt.sound(effect, at);
        }
        if (FX.size() > 16) {
            FX.remove(0);
        }
        FX.add(new Fx(effect, at, fall, height, StyleFx.maceColor & 0xFFFFFF));
    }

    public static void register() {
        com.astra.SafeTick.end(mc -> MaceEffect.checkPending());
        com.astra.SafeTick.afterEntities(context -> {
            if (FX.isEmpty()) {
                return;
            }
            try {
                PoseStack matrices = context.matrices();
                MultiBufferSource consumers = context.consumers();
                Vec3 cam = context.worldState().cameraRenderState.pos;
                Quaternionf look = context.worldState().cameraRenderState.orientation;
                if (matrices != null && consumers != null && cam != null && look != null) {
                    MaceEffect.render(matrices, consumers, cam, look);
                }
            }
            catch (Throwable e) {
                FX.clear();
            }
        });
    }

    private static void render(PoseStack matrices, MultiBufferSource consumers, Vec3 cam, Quaternionf look) {
        long now = System.currentTimeMillis();
        FX.removeIf(fx -> now - fx.start > fx.life());
        Vector3f right = new Vector3f(1.0f, 0.0f, 0.0f).rotate((Quaternionfc)look);
        Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f).rotate((Quaternionfc)look);
        for (Fx fx2 : FX) {
            float sec = (float)(now - fx2.start) / 1000.0f;
            float t = (float)(now - fx2.start) / (float)fx2.life();
            matrices.pushPose();
            matrices.translate(fx2.x - cam.x, fx2.y - cam.y, fx2.z - cam.z);
            float size = StyleFx.maceSize / 100.0F;
            matrices.scale(size, size, size);
            switch (fx2.type) {
                case "ring": {
                    MaceEffect.ring(matrices, consumers, fx2, t);
                    break;
                }
                case "crater": {
                    MaceEffect.crater(matrices, consumers, fx2, sec, t);
                    break;
                }
                case "lightning": {
                    MaceEffect.lightning(matrices, consumers, fx2, t);
                    break;
                }
                case "anime": {
                    MaceEffect.anime(matrices, consumers, fx2, t, right, up);
                    break;
                }
                case "meteor": {
                    MaceEffect.meteor(matrices, consumers, fx2, sec, right, up);
                    break;
                }
                case "shatter": {
                    MaceEffect.shatter(matrices, consumers, fx2, sec, t, right, up);
                    break;
                }
                case "gravity": {
                    MaceEffect.gravity(matrices, consumers, fx2, t);
                    break;
                }
                case "twinwave", "circle", "firemeteor", "thunder", "cracks", "runes", "blackhole", "crystals", "blades", "windburst", "nova": {
                    MaceArt.draw(matrices, consumers, fx2.type, sec, (int)(fx2.start % 100003L), fx2.color,
                        (float)((cam.x - fx2.x) / size), (float)((cam.y - fx2.y) / size), (float)((cam.z - fx2.z) / size));
                    break;
                }
                default: {
                    MaceEffect.damage(matrices, consumers, fx2, t, look);
                }
            }
            matrices.popPose();
        }
    }

    private static void ring(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float p = fx.power;
        for (int r = 0; r < 2; ++r) {
            float k = MaceEffect.clamp((t - (float)r * 0.15f) / 0.75f);
            if (k <= 0.0f || k >= 1.0f) continue;
            float radius = 0.3f + (r == 0 ? 5.5f : 3.8f) * p * MaceEffect.easeOut(k);
            float width = (0.2f + 0.6f * (1.0f - k)) * p;
            int bright = MaceEffect.argb((float)Math.pow(1.0f - k, 1.3), r == 0 ? fx.color : MaceEffect.lighten(fx.color, 0.55f));
            int none = MaceEffect.argb(0.0f, fx.color);
            MaceEffect.annulus(glow, m, 0.03f, Math.max(0.0f, radius - width), radius, none, bright);
            MaceEffect.annulus(glow, m, 0.03f, radius, radius + width * 0.6f, bright, none);
            MaceEffect.wall(glow, m, radius, 0.02f, 0.6f * p * (1.0f - k), bright, none);
        }
        float grow = MaceEffect.easeOut(MaceEffect.clamp(t / 0.18f));
        float fade = 1.0f - MaceEffect.clamp((t - 0.35f) / 0.65f);
        for (float[] c : fx.bits) {
            float len = c[1] * p * grow;
            float a = c[0];
            float px = 0.0f;
            float pz = 0.0f;
            int steps = 6;
            for (int i = 1; i <= steps; ++i) {
                float f = (float)i / (float)steps;
                float wig = (float)Math.sin((double)c[2] + (double)i * 2.3) * 0.35f;
                float nx = (float)Math.cos(a + wig * 0.4f) * len * f;
                float nz = (float)Math.sin(a + wig * 0.4f) * len * f;
                float w = 0.06f * p * (1.0f - f * 0.7f);
                int col = MaceEffect.argb(fade * (1.0f - f * 0.5f), MaceEffect.lighten(fx.color, 0.3f));
                MaceEffect.ribbonFlat(glow, m, px, pz, nx, nz, w, 0.035f, col);
                px = nx;
                pz = nz;
            }
        }
    }

    private static void crater(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, float t) {
        float gravity = 18.0f;
        float fade = sec > 1.3f ? 1.0f - (sec - 1.3f) / 0.6f : 1.0f;
        VertexConsumer solid = consumers.getBuffer(RenderTypes.debugQuads());
        Matrix4f m = matrices.last().pose();
        int[] shades = new int[]{7031342, 0x7A7A7A, 5913634, 0x8C8C8C, 4862496};
        for (float[] b : fx.bits) {
            float land = MaceEffect.landTime(b[1], b[4] * fx.power, gravity);
            float ft = Math.min(sec, land);
            float px = b[0] + b[3] * ft * 0.55f * fx.power;
            float pz = b[2] + b[5] * ft * 0.55f * fx.power;
            float py = Math.max(0.0f, b[1] + b[4] * fx.power * ft - 0.5f * gravity * ft * ft);
            float size = b[6] * (0.7f + 0.5f * fx.power) * fade;
            if (size <= 0.01f) continue;
            matrices.pushPose();
            matrices.translate(px, py + size / 2.0f, pz);
            matrices.mulPose((Quaternionfc)new Quaternionf().rotationXYZ(b[8] * ft * 0.017f, b[8] * ft * 0.012f, 0.0f));
            int col = 0xFF000000 | shades[(int)(b[7] * (float)shades.length) % shades.length];
            MaceEffect.box(solid, matrices.last().pose(), size / 2.0f, size / 2.0f, size / 2.0f, col);
            matrices.popPose();
        }
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        m = matrices.last().pose();
        float k = MaceEffect.easeOut(MaceEffect.clamp(t / 0.7f));
        float radius = (0.5f + 3.2f * k) * fx.power;
        float a = 0.35f * (1.0f - MaceEffect.clamp(t));
        MaceEffect.annulus(glow, m, 0.05f, radius * 0.4f, radius, MaceEffect.argb(0.0f, 14207144), MaceEffect.argb(a, 14207144));
        MaceEffect.annulus(glow, m, 0.05f, radius, radius * 1.25f, MaceEffect.argb(a, 14207144), MaceEffect.argb(0.0f, 14207144));
        MaceEffect.wall(glow, m, radius, 0.05f, 0.9f * fx.power * (1.0f - k * 0.5f), MaceEffect.argb(a * 0.7f, 14207144), MaceEffect.argb(0.0f, 14207144));
    }

    private static void lightning(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float flash = (float)Math.pow(1.0f - MaceEffect.clamp(t / 0.4f), 2.0);
        MaceEffect.annulus(glow, m, 0.04f, 0.0f, 1.8f * fx.power, MaceEffect.argb(flash * 0.9f, 0xDDEEFF), MaceEffect.argb(0.0f, 6990079));
        float k = MaceEffect.easeOut(t);
        float radius = (0.5f + 4.0f * k) * fx.power;
        int c = MaceEffect.argb(1.0f - t, 9095423);
        MaceEffect.annulus(glow, m, 0.04f, radius - 0.15f, radius, MaceEffect.argb(0.0f, 9095423), c);
        MaceEffect.annulus(glow, m, 0.04f, radius, radius + 0.1f, c, MaceEffect.argb(0.0f, 9095423));
    }

    private static void anime(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t, Vector3f right, Vector3f up) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float cy = fx.height * 0.55f;
        float flash = (float)Math.pow(1.0f - MaceEffect.clamp(t / 0.35f), 1.5);
        if (flash > 0.0f) {
            float size = (1.2f + 1.6f * fx.power) * (0.6f + 0.4f * (1.0f - flash));
            for (int i = 0; i < 4; ++i) {
                double a = (double)i * Math.PI / 4.0;
                Vector3f d = new Vector3f((Vector3fc)right).mul((float)Math.cos(a)).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.sin(a)));
                Vector3f n = new Vector3f((Vector3fc)right).mul((float)(-Math.sin(a))).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.cos(a)));
                float w = i % 2 == 0 ? 0.12f : 0.06f;
                MaceEffect.spike(glow, m, 0.0f, cy, 0.0f, d, n, size * (i % 2 == 0 ? 1.0f : 0.6f), w, MaceEffect.argb(flash, 0xFFFFFF));
            }
            MaceEffect.disc(glow, m, 0.0f, cy, 0.0f, right, up, 0.9f * fx.power * flash + 0.2f, MaceEffect.argb(flash * 0.8f, MaceEffect.lighten(fx.color, 0.6f)), MaceEffect.argb(0.0f, fx.color));
        }
        for (float[] l : fx.bits) {
            float k = MaceEffect.clamp((t - l[3]) / 0.5f);
            if (k <= 0.0f || k >= 1.0f) continue;
            Vector3f d = new Vector3f((Vector3fc)right).mul((float)Math.cos(l[0])).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.sin(l[0])));
            Vector3f n = new Vector3f((Vector3fc)right).mul((float)(-Math.sin(l[0]))).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.cos(l[0])));
            float inner = (0.6f + 2.2f * MaceEffect.easeOut(k)) * fx.power;
            float len = l[1] * fx.power * (1.0f - k * 0.5f);
            Vector3f a = new Vector3f((Vector3fc)d).mul(inner);
            Vector3f b = new Vector3f((Vector3fc)d).mul(inner + len);
            int c0 = MaceEffect.argb(0.0f, 0xFFFFFF);
            int c1 = MaceEffect.argb((1.0f - k) * 0.95f, 0xFFFFFF);
            float w = l[2];
            MaceEffect.quad(glow, m, a.x + n.x * w * 0.2f, cy + a.y + n.y * w * 0.2f, a.z + n.z * w * 0.2f, c1, a.x - n.x * w * 0.2f, cy + a.y - n.y * w * 0.2f, a.z - n.z * w * 0.2f, c1, b.x - n.x * w, cy + b.y - n.y * w, b.z - n.z * w, c0, b.x + n.x * w, cy + b.y + n.y * w, b.z + n.z * w, c0);
        }
    }

    private static void meteor(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Vector3f right, Vector3f up) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float fallTime = 0.12f;
        if (sec < fallTime) {
            float k = sec / fallTime;
            float h = 9.0f * (1.0f - k);
            MaceEffect.disc(glow, m, 0.0f, h + 0.3f, 0.0f, right, up, 0.7f, MaceEffect.argb(1.0f, 16769184), MaceEffect.argb(0.0f, 16738842));
            MaceEffect.tube(glow, m, 0.25f, h + 0.3f, h + 5.0f, MaceEffect.argb(0.8f, 16747050), MaceEffect.argb(0.0f, 16726538));
            return;
        }
        float bt = (sec - fallTime) / 1.3f;
        float swell = MaceEffect.easeOut(MaceEffect.clamp(bt / 0.35f));
        float cool = 1.0f - MaceEffect.clamp(bt / 0.6f);
        if (cool > 0.0f) {
            MaceEffect.disc(glow, m, 0.0f, 0.8f, 0.0f, right, up, (0.6f + 2.4f * swell) * fx.power, MaceEffect.argb(cool, MaceEffect.blend(0xFFFFFF, 16747050, 1.0f - cool)), MaceEffect.argb(0.0f, 16726538));
        }
        float ring = (0.4f + 4.5f * MaceEffect.easeOut(MaceEffect.clamp(bt / 0.8f))) * fx.power;
        float rf = 1.0f - MaceEffect.clamp(bt / 0.8f);
        MaceEffect.annulus(glow, m, 0.04f, ring * 0.8f, ring, MaceEffect.argb(0.0f, 16738842), MaceEffect.argb(rf, 16747050));
        MaceEffect.annulus(glow, m, 0.04f, ring, ring * 1.08f, MaceEffect.argb(rf, 16747050), MaceEffect.argb(0.0f, 16738842));
        float es = sec - fallTime;
        for (float[] b : fx.bits) {
            float px = b[0] * b[3] * es * fx.power;
            float pz = b[2] * b[3] * es * fx.power;
            float py = 0.5f + b[1] * b[3] * es * fx.power - 6.0f * es * es;
            if (py < 0.0f) continue;
            float life = 1.0f - MaceEffect.clamp(es / 1.2f);
            MaceEffect.disc(glow, m, px, py, pz, right, up, b[4], MaceEffect.argb(life, 16756816), MaceEffect.argb(0.0f, 16734736));
        }
    }

    private static void shatter(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, float t, Vector3f right, Vector3f up) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float cy = fx.height * 0.55f;
        float crack = 1.0f - MaceEffect.clamp(t / 0.3f);
        if (crack > 0.0f) {
            for (int i = 0; i < 9; ++i) {
                double a = (double)i * Math.PI * 2.0 / 9.0 + 0.3;
                Vector3f d = new Vector3f((Vector3fc)right).mul((float)Math.cos(a)).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.sin(a)));
                Vector3f n = new Vector3f((Vector3fc)right).mul((float)(-Math.sin(a))).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.cos(a)));
                MaceEffect.spike(glow, m, 0.0f, cy, 0.0f, d, n, (1.0f + 0.8f * (float)(i % 3) / 2.0f) * fx.power, 0.025f, MaceEffect.argb(crack, 0xE8F8FF));
            }
        }
        for (float[] b : fx.bits) {
            float life;
            float speed = b[3] * 0.6f * fx.power;
            float px = b[0] * speed * sec;
            float pz = b[2] * speed * sec;
            float py = cy + b[1] * speed * sec - 7.0f * sec * sec;
            if (py < 0.02f) {
                py = 0.02f;
            }
            if ((life = 1.0f - MaceEffect.clamp((sec - 0.6f) / 0.9f)) <= 0.0f) continue;
            float s = b[4] * 1.6f;
            double spin = Math.toRadians(b[5] * sec) + (double)b[6];
            Vector3f d1 = new Vector3f((Vector3fc)right).mul((float)Math.cos(spin) * s).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.sin(spin) * s));
            Vector3f d2 = new Vector3f((Vector3fc)right).mul((float)Math.cos(spin + 2.2) * s * 0.7f).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)Math.sin(spin + 2.2) * s * 0.7f));
            int edge = MaceEffect.argb(life * 0.9f, 0xF0FAFF);
            int fill = MaceEffect.argb(life * 0.35f, 10149119);
            MaceEffect.quad(glow, m, px, py, pz, edge, px + d1.x, py + d1.y, pz + d1.z, fill, px + d2.x, py + d2.y, pz + d2.z, fill, px + d2.x, py + d2.y, pz + d2.z, fill);
        }
    }

    private static void gravity(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        int col = fx.color;
        float pull = 0.3f;
        if (t < pull) {
            float k = t / pull;
            for (int i = 0; i < 3; ++i) {
                float kk = MaceEffect.clamp(k * 1.3f - (float)i * 0.15f);
                float r = (4.2f - 3.9f * MaceEffect.easeIn(kk)) * fx.power;
                float a = (float)Math.sin(Math.PI * (double)kk) * 0.8f;
                MaceEffect.annulus(glow, m, 0.05f + (float)i * 0.02f, Math.max(0.0f, r - 0.12f), r, MaceEffect.argb(0.0f, col), MaceEffect.argb(a, MaceEffect.lighten(col, 0.4f)));
                MaceEffect.annulus(glow, m, 0.05f + (float)i * 0.02f, r, r + 0.12f, MaceEffect.argb(a, MaceEffect.lighten(col, 0.4f)), MaceEffect.argb(0.0f, col));
            }
            MaceEffect.tube(glow, m, 0.15f + 0.2f * k, 0.0f, fx.height * k, MaceEffect.argb(0.6f * k, col), MaceEffect.argb(0.0f, col));
            return;
        }
        float k = (t - pull) / (1.0f - pull);
        float r = (0.3f + 6.0f * MaceEffect.easeOut(k)) * fx.power;
        int bright = MaceEffect.argb((float)Math.pow(1.0f - k, 1.2), MaceEffect.lighten(col, 0.35f));
        MaceEffect.annulus(glow, m, 0.05f, Math.max(0.0f, r - 0.5f * fx.power), r, MaceEffect.argb(0.0f, col), bright);
        MaceEffect.annulus(glow, m, 0.05f, r, r + 0.25f, bright, MaceEffect.argb(0.0f, col));
        MaceEffect.wall(glow, m, r, 0.05f, 1.6f * fx.power * (1.0f - k), bright, MaceEffect.argb(0.0f, col));
        float flash = 1.0f - MaceEffect.clamp(k / 0.25f);
        MaceEffect.tube(glow, m, 0.4f * fx.power, 0.0f, 3.5f * fx.power, MaceEffect.argb(flash, MaceEffect.lighten(col, 0.6f)), MaceEffect.argb(0.0f, col));
    }

    private static void damage(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t, Quaternionf look) {
        Font font = Minecraft.getInstance().font;
        float ms = t * (float)fx.life();
        float pop = ms < 160.0f ? 1.8f - 0.8f * MaceEffect.easeOut(ms / 160.0f) : 1.0f;
        float fade = t > 0.7f ? 1.0f - (t - 0.7f) / 0.3f : 1.0f;
        matrices.pushPose();
        matrices.translate(0.0f, fx.height + 0.6f + 0.8f * MaceEffect.easeOut(t), 0.0f);
        matrices.mulPose((Quaternionfc)look);
        float s = 0.05f * pop * (0.85f + 0.25f * fx.power);
        matrices.scale(s, -s, s);
        int rgb = fx.damage < 12.0f ? 16770138 : (fx.damage < 22.0f ? 16751146 : 0xFF3A3A);
        String value = (double)fx.damage == Math.floor(fx.damage) ? String.valueOf((int)fx.damage) : String.format(Locale.ROOT, "%.1f", Float.valueOf(fx.damage));
        MaceEffect.label(font, matrices, consumers, (Component)Component.literal((String)("+" + value)).withStyle(ChatFormatting.BOLD), 0.0f, rgb, fade);
        matrices.scale(0.5f, 0.5f, 0.5f);
        MaceEffect.label(font, matrices, consumers, (Component)Component.literal((String)"SMASH").withStyle(ChatFormatting.BOLD), 20.0f, 0xFFFFFF, fade);
        matrices.popPose();
    }

    private static void label(Font font, PoseStack matrices, MultiBufferSource consumers, Component text, float y, int rgb, float fade) {
        int alpha = Math.max(5, Math.round(fade * 255.0f));
        float x = (float)(-font.width((FormattedText)text)) / 2.0f;
        font.drawInBatch(text, x + 1.0f, y + 1.0f, Math.max(5, alpha / 2) << 24 | rgb >> 2 & 0x3F3F3F, false, matrices.last().pose(), consumers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        matrices.pushPose();
        matrices.translate(0.0f, 0.0f, -0.02f);
        font.drawInBatch(text, x, y, alpha << 24 | rgb, false, matrices.last().pose(), consumers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        matrices.popPose();
    }

    private static void ribbonFlat(VertexConsumer b, Matrix4f m, float x0, float z0, float x1, float z1, float w, float y, int c) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float len = (float)Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4f) {
            return;
        }
        float nx = -dz / len * w;
        float nz = dx / len * w;
        MaceEffect.quad(b, m, x0 + nx, y, z0 + nz, c, x0 - nx, y, z0 - nz, c, x1 - nx, y, z1 - nz, c, x1 + nx, y, z1 + nz, c);
    }

    private static void spike(VertexConsumer b, Matrix4f m, float x, float y, float z, Vector3f d, Vector3f n, float len, float w, int c) {
        int none = c & 0xFFFFFF;
        MaceEffect.quad(b, m, x + n.x * w, y + n.y * w, z + n.z * w, c, x - n.x * w, y - n.y * w, z - n.z * w, c, x + d.x * len, y + d.y * len, z + d.z * len, none, x + d.x * len, y + d.y * len, z + d.z * len, none);
        MaceEffect.quad(b, m, x + n.x * w, y + n.y * w, z + n.z * w, c, x - n.x * w, y - n.y * w, z - n.z * w, c, x - d.x * len * 0.15f, y - d.y * len * 0.15f, z - d.z * len * 0.15f, none, x - d.x * len * 0.15f, y - d.y * len * 0.15f, z - d.z * len * 0.15f, none);
    }

    private static void disc(VertexConsumer b, Matrix4f m, float x, float y, float z, Vector3f right, Vector3f up, float r, int center, int edge) {
        int seg = 20;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float c0 = (float)Math.cos(a0) * r;
            float s0 = (float)Math.sin(a0) * r;
            float c1 = (float)Math.cos(a1) * r;
            float s1 = (float)Math.sin(a1) * r;
            MaceEffect.quad(b, m, x, y, z, center, x, y, z, center, x + right.x * c1 + up.x * s1, y + right.y * c1 + up.y * s1, z + right.z * c1 + up.z * s1, edge, x + right.x * c0 + up.x * s0, y + right.y * c0 + up.y * s0, z + right.z * c0 + up.z * s0, edge);
        }
    }

    private static void annulus(VertexConsumer b, Matrix4f m, float y, float r1, float r2, int c1, int c2) {
        int seg = 48;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float c0 = (float)Math.cos(a0);
            float s0 = (float)Math.sin(a0);
            float cc = (float)Math.cos(a1);
            float s1 = (float)Math.sin(a1);
            MaceEffect.quad(b, m, c0 * r1, y, s0 * r1, c1, cc * r1, y, s1 * r1, c1, cc * r2, y, s1 * r2, c2, c0 * r2, y, s0 * r2, c2);
        }
    }

    private static void wall(VertexConsumer b, Matrix4f m, float r, float y1, float y2, int c1, int c2) {
        int seg = 48;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float x0 = (float)Math.cos(a0) * r;
            float z0 = (float)Math.sin(a0) * r;
            float x1 = (float)Math.cos(a1) * r;
            float z1 = (float)Math.sin(a1) * r;
            MaceEffect.quad(b, m, x0, y1, z0, c1, x1, y1, z1, c1, x1, y2, z1, c2, x0, y2, z0, c2);
        }
    }

    private static void tube(VertexConsumer b, Matrix4f m, float r, float y0, float y1, int bottom, int top) {
        int seg = 12;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float x0 = (float)Math.cos(a0) * r;
            float z0 = (float)Math.sin(a0) * r;
            float x1 = (float)Math.cos(a1) * r;
            float z1 = (float)Math.sin(a1) * r;
            MaceEffect.quad(b, m, x0, y0, z0, bottom, x1, y0, z1, bottom, x1, y1, z1, top, x0, y1, z0, top);
        }
    }

    private static void box(VertexConsumer b, Matrix4f m, float hx, float hy, float hz, int c) {
        int side = MaceEffect.shade(c, 0.8f);
        int bottom = MaceEffect.shade(c, 0.55f);
        MaceEffect.quad(b, m, -hx, -hy, -hz, side, hx, -hy, -hz, side, hx, hy, -hz, side, -hx, hy, -hz, side);
        MaceEffect.quad(b, m, -hx, -hy, hz, side, hx, -hy, hz, side, hx, hy, hz, side, -hx, hy, hz, side);
        MaceEffect.quad(b, m, -hx, -hy, -hz, side, -hx, -hy, hz, side, -hx, hy, hz, side, -hx, hy, -hz, side);
        MaceEffect.quad(b, m, hx, -hy, -hz, side, hx, -hy, hz, side, hx, hy, hz, side, hx, hy, -hz, side);
        MaceEffect.quad(b, m, -hx, hy, -hz, c, hx, hy, -hz, c, hx, hy, hz, c, -hx, hy, hz, c);
        MaceEffect.quad(b, m, -hx, -hy, -hz, bottom, hx, -hy, -hz, bottom, hx, -hy, hz, bottom, -hx, -hy, hz, bottom);
    }

    private static int shade(int argb, float k) {
        int r = Math.round((float)(argb >> 16 & 0xFF) * k);
        int g = Math.round((float)(argb >> 8 & 0xFF) * k);
        int b = Math.round((float)(argb & 0xFF) * k);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void quad(VertexConsumer b, Matrix4f m, float x1, float y1, float z1, int c1, float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3, float x4, float y4, float z4, int c4) {
        b.addVertex((Matrix4fc)m, x1, y1, z1).setColor(c1);
        b.addVertex((Matrix4fc)m, x2, y2, z2).setColor(c2);
        b.addVertex((Matrix4fc)m, x3, y3, z3).setColor(c3);
        b.addVertex((Matrix4fc)m, x4, y4, z4).setColor(c4);
        b.addVertex((Matrix4fc)m, x4, y4, z4).setColor(c4);
        b.addVertex((Matrix4fc)m, x3, y3, z3).setColor(c3);
        b.addVertex((Matrix4fc)m, x2, y2, z2).setColor(c2);
        b.addVertex((Matrix4fc)m, x1, y1, z1).setColor(c1);
    }

    private static float landTime(float y0, float v, float g) {
        return (float)(((double)v + Math.sqrt(v * v + 2.0f * g * y0)) / (double)g);
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.round(Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f);
        return a << 24 | rgb & 0xFFFFFF;
    }

    private static int lighten(int rgb, float k) {
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        r += Math.round((float)(255 - r) * k);
        g += Math.round((float)(255 - g) * k);
        b += Math.round((float)(255 - b) * k);
        return r << 16 | g << 8 | b;
    }

    private static int blend(int a, int b, float k) {
        int r = Math.round((float)(a >> 16 & 0xFF) + (float)((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
        int g = Math.round((float)(a >> 8 & 0xFF) + (float)((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
        int bl = Math.round((float)(a & 0xFF) + (float)((b & 0xFF) - (a & 0xFF)) * k);
        return r << 16 | g << 8 | bl;
    }

    private static float easeOut(float t) {
        float k = 1.0f - MaceEffect.clamp(t);
        return 1.0f - k * k * k;
    }

    private static float easeIn(float t) {
        float k = MaceEffect.clamp(t);
        return k * k;
    }

    private static float clamp(float t) {
        return Math.max(0.0f, Math.min(1.0f, t));
    }

    private static final class Fx {
        final String type;
        final double x;
        final double y;
        final double z;
        final long start = System.currentTimeMillis();
        final float power;
        final float damage;
        final float height;
        final int color;
        final float[][] bits;

        Fx(String type, Vec3 at, double fall, float height, int color) {
            this.type = type;
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.power = (float)Math.max(0.4, Math.min(1.6, fall / 8.0));
            this.damage = MaceEffect.smashBonus(fall);
            this.height = height;
            this.color = color;
            this.bits = this.makeBits();
        }

        long life() {
            return switch (this.type) {
                case "ring" -> 1200L;
                case "crater" -> 1900L;
                case "lightning" -> 700L;
                case "anime" -> 650L;
                case "meteor" -> 1500L;
                case "shatter" -> 1500L;
                case "gravity" -> 1300L;
                default -> MaceArt.lifeMs(this.type);
            };
        }

        float[][] makeBits() {
            int n = switch (this.type) {
                case "ring" -> 14;
                case "crater" -> 34;
                case "anime" -> 26;
                case "meteor" -> 40;
                case "shatter" -> 30;
                default -> 0;
            };
            float[][] out = new float[n][];
            for (int i = 0; i < n; ++i) {
                float[] fArray;
                double a = RANDOM.nextDouble() * Math.PI * 2.0;
                switch (this.type) {
                    case "ring": {
                        float[] fArray2 = new float[3];
                        fArray2[0] = (float)((double)i * Math.PI * 2.0 / (double)n + RANDOM.nextGaussian() * 0.15);
                        fArray2[1] = 2.0f + RANDOM.nextFloat() * 2.2f;
                        fArray = fArray2;
                        fArray2[2] = RANDOM.nextFloat() * 100.0f;
                        break;
                    }
                    case "crater": {
                        double speed = 1.5 + RANDOM.nextDouble() * 3.5;
                        float[] fArray3 = new float[9];
                        fArray3[0] = (float)(Math.cos(a) * 0.5);
                        fArray3[1] = 0.05f;
                        fArray3[2] = (float)(Math.sin(a) * 0.5);
                        fArray3[3] = (float)(Math.cos(a) * speed);
                        fArray3[4] = (float)(3.5 + RANDOM.nextDouble() * 4.5);
                        fArray3[5] = (float)(Math.sin(a) * speed);
                        fArray3[6] = 0.1f + RANDOM.nextFloat() * 0.16f;
                        fArray3[7] = RANDOM.nextFloat();
                        fArray = fArray3;
                        fArray3[8] = (float)(RANDOM.nextGaussian() * 600.0);
                        break;
                    }
                    case "anime": {
                        float[] fArray4 = new float[4];
                        fArray4[0] = (float)a;
                        fArray4[1] = 1.2f + RANDOM.nextFloat() * 1.6f;
                        fArray4[2] = 0.02f + RANDOM.nextFloat() * 0.05f;
                        fArray = fArray4;
                        fArray4[3] = RANDOM.nextFloat() * 0.25f;
                        break;
                    }
                    case "meteor": 
                    case "shatter": {
                        Vector3f d = new Vector3f((float)RANDOM.nextGaussian(), Math.abs((float)RANDOM.nextGaussian()) + 0.3f, (float)RANDOM.nextGaussian()).normalize();
                        float[] fArray5 = new float[7];
                        fArray5[0] = d.x;
                        fArray5[1] = d.y;
                        fArray5[2] = d.z;
                        fArray5[3] = 3.0f + RANDOM.nextFloat() * 4.0f;
                        fArray5[4] = 0.05f + RANDOM.nextFloat() * 0.12f;
                        fArray5[5] = (float)(RANDOM.nextGaussian() * 720.0);
                        fArray = fArray5;
                        fArray5[6] = RANDOM.nextFloat() * 6.28f;
                        break;
                    }
                    default: {
                        fArray = new float[]{};
                    }
                }
                out[i] = fArray;
            }
            return out;
        }
    }
}
