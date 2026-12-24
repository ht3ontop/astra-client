package com.astra.studio.emote;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.emote.EmoteMoves;
import com.astra.studio.emote.Emotes;
import com.astra.studio.emote.Pose;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.GroundFx;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Quaternionfc;

public final class EmoteGames {
    static final List<EmoteMoves.Def> MENU = List.of(new EmoteMoves.Def("dice", "Roll a dice", "W\u00fcrfeln", 2.6f, 0.0f, 0.3f, EmoteGames::throwDice), new EmoteMoves.Def("coin", "Flip a coin", "M\u00fcnze werfen", 2.4f, 0.0f, 0.2f, EmoteGames::flipCoin), new EmoteMoves.Def("rps_r", "Rock", "Stein", 2.8f, 0.0f, 0.8f, EmoteGames::shake), new EmoteMoves.Def("rps_s", "Scissors", "Schere", 2.8f, 0.0f, 0.8f, EmoteGames::shake), new EmoteMoves.Def("rps_p", "Paper", "Papier", 2.8f, 0.0f, 0.8f, EmoteGames::shake));
    private static final List<EmoteMoves.Def> RESULTS = new ArrayList<EmoteMoves.Def>();
    private static final double NEAR = 8.0;
    private static final long WAIT = 10000L;
    private static final long DICE = 1900L;
    private static final long COIN = 1700L;
    private static final long HAND = 1350L;
    private static final long SHOW = 4000L;
    private static final long FADE = 400L;
    private static final Map<UUID, Round> ROUNDS;
    private static final Identifier TILES;
    private static boolean textureReady;
    private static final int HEADS = 6;
    private static final int TAILS = 7;
    private static final int ROCK = 8;
    private static final int SCISSORS = 9;
    private static final int PAPER = 10;
    private static final int ASK = 11;
    private static final int BUBBLE = 12;
    private static final int WHITE = 13;
    private static final String[] HEAD_PIC;
    private static final String[] TAIL_PIC;
    private static final String[] ROCK_PIC;
    private static final String[] SCISSORS_PIC;
    private static final String[] PAPER_PIC;
    private static final String[] ASK_PIC;

    static EmoteMoves.Def byId(String id) {
        for (EmoteMoves.Def d : MENU) {
            if (!d.id().equals(id)) continue;
            return d;
        }
        for (EmoteMoves.Def d : RESULTS) {
            if (!d.id().equals(id)) continue;
            return d;
        }
        return null;
    }

    static EmoteMoves.Def roll(EmoteMoves.Def d) {
        if (d == null) {
            return null;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (d.id().equals("dice")) {
            return EmoteGames.byId("dice_" + (1 + r.nextInt(6)));
        }
        if (d.id().equals("coin")) {
            return EmoteGames.byId(r.nextBoolean() ? "coin_h" : "coin_t");
        }
        return d;
    }

    static void started(UUID who, EmoteMoves.Def d) {
        Player me;
        if (!d.id().startsWith("rps_") && !RESULTS.contains(d)) {
            return;
        }
        Round now = new Round(who, d.id(), Util.getMillis());
        ROUNDS.put(who, now);
        if (!now.hand()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player class_16572 = me = mc.level == null ? null : mc.level.getPlayerByUUID(who);
        if (me == null) {
            return;
        }
        Round best = null;
        double near = 64.0;
        for (Round o : ROUNDS.values()) {
            Player p;
            if (o == now || !o.hand() || o.open != 0L || now.start - o.start > 10000L || (p = mc.level.getPlayerByUUID(o.who)) == null || p.distanceToSqr((Entity)me) > near) continue;
            near = p.distanceToSqr((Entity)me);
            best = o;
        }
        if (best == null) {
            return;
        }
        now.open = best.open = now.start + 1350L;
        now.result = EmoteGames.beats(now.id, best.id);
        best.result = -now.result;
        Emotes.again(best.who);
    }

    static int beats(String a, String b) {
        if (a.equals(b)) {
            return 0;
        }
        boolean win = a.equals("rps_r") && b.equals("rps_s") || a.equals("rps_s") && b.equals("rps_p") || a.equals("rps_p") && b.equals("rps_r");
        return win ? 1 : -1;
    }

    public static void tick(Minecraft mc) {
        if (ROUNDS.isEmpty()) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            ROUNDS.clear();
            return;
        }
        long now = Util.getMillis();
        for (Round r : ROUNDS.values()) {
            if (r.hand() && r.open == 0L) {
                if (r.who.equals(mc.player.getUUID()) && !r.told && now - r.start > 2000L) {
                    r.told = true;
                    EmoteGames.say(mc, Lang.t("Waiting for an opponent nearby ...", "Warte auf jemanden in der N\u00e4he ..."));
                }
                if (now - r.start > 10000L) {
                    r.open = now;
                }
            }
            if (!r.said && now > r.at() && r.who.equals(mc.player.getUUID())) {
                r.said = true;
                EmoteGames.tell(mc, r);
            }
            if (r.at() == Long.MAX_VALUE || now - r.at() <= 4000L) continue;
            ROUNDS.remove(r.who, r);
        }
    }

    private static void tell(Minecraft mc, Round r) {
        Object text = r.id.startsWith("dice_") ? Lang.t("You rolled a ", "Du hast gew\u00fcrfelt: ") + r.id.charAt(5) : (r.id.startsWith("coin_") ? (r.id.equals("coin_h") ? Lang.t("Heads!", "Kopf!") : Lang.t("Tails!", "Zahl!")) : (r.result == 9 ? Lang.t("Nobody played along.", "Niemand hat mitgespielt.") : (r.result > 0 ? Lang.t("You won!", "Gewonnen!") : (r.result < 0 ? Lang.t("You lost!", "Verloren!") : Lang.t("Draw!", "Unentschieden!")))));
        EmoteGames.say(mc, (String)text);
    }

    private static void say(Minecraft mc, String text) {
        mc.player.displayClientMessage((Component)Component.literal((String)text), true);
    }

    private static float sin(float turns) {
        return (float)Math.sin((double)turns * Math.PI * 2.0);
    }

    private static float ease(float x) {
        x = Math.max(0.0f, Math.min(1.0f, x));
        return x * x * (3.0f - 2.0f * x);
    }

    private static void stand(Pose p) {
        p.right.set(0.0f, 0.0f, 4.0f);
        p.left.set(0.0f, 0.0f, 4.0f);
        p.legL.out = 2.0f;
        p.legR.out = 2.0f;
    }

    private static void throwDice(Pose p, float t) {
        EmoteGames.stand(p);
        float toss = EmoteGames.ease((t - 0.8f) / 0.25f);
        float down = EmoteGames.ease((t - 1.7f) / 0.5f);
        p.right.set(72.0f + 9.0f * EmoteGames.sin(t * 4.5f) * (1.0f - toss) + 80.0f * toss * (1.0f - down) - 66.0f * down, -16.0f * (1.0f - toss), 4.0f + 8.0f * toss);
        p.nod = -24.0f * toss * (1.0f - down) + 8.0f * (1.0f - toss);
        p.lean = -3.0f * (1.0f - toss);
        p.squat = 0.04f * (1.0f - toss);
        p.lift = 1.2f * toss * (1.0f - EmoteGames.ease((t - 1.05f) / 0.2f));
    }

    private static void flipCoin(Pose p, float t) {
        EmoteGames.stand(p);
        float flick = EmoteGames.ease((t - 0.45f) / 0.12f) * (1.0f - EmoteGames.ease((t - 0.57f) / 0.25f));
        float down = EmoteGames.ease((t - 1.6f) / 0.5f);
        p.right.set((66.0f + 22.0f * flick) * (1.0f - down), -18.0f * (1.0f - down), 4.0f);
        p.nod = (12.0f - 34.0f * EmoteGames.ease((t - 0.5f) / 0.2f)) * (1.0f - down);
    }

    private static void shake(Pose p, float t) {
        EmoteGames.stand(p);
        float beat = t < 1.35f ? Math.abs((float)Math.sin((double)(t / 1.35f) * Math.PI * 3.0)) : 0.0f;
        float back = EmoteGames.ease((t - 2.3f) / 0.5f);
        p.right.set((58.0f + 34.0f * beat + (t >= 1.35f ? 18.0f * EmoteGames.ease((t - 1.35f) / 0.1f) : 0.0f)) * (1.0f - back), -10.0f * (1.0f - back), 4.0f);
        p.left.set(40.0f * (1.0f - back), 22.0f * (1.0f - back), 4.0f);
        p.bend = 5.0f * (1.0f - back);
        p.nod = 6.0f * (1.0f - back);
    }

    public static void render(PoseStack matrices, SubmitNodeCollector collector) {
        if (ROUNDS.isEmpty() || !AccessControl.isAllowed()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        EmoteGames.texture(mc);
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        RenderType type = Compat.entityCutoutNoCull(TILES);
        long now = Util.getMillis();
        for (Round r : ROUNDS.values()) {
            double z;
            double y;
            double x;
            Player p = mc.level.getPlayerByUUID(r.who);
            if (p == null || p.isInvisible() || p.isSpectator() || p == mc.player && mc.options.getCameraType().isFirstPerson() || (x = Mth.lerp((double)pt, (double)p.xOld, (double)p.getX()) - cam.x) * x + (y = Mth.lerp((double)pt, (double)p.yOld, (double)p.getY()) - cam.y) * y + (z = Mth.lerp((double)pt, (double)p.zOld, (double)p.getZ()) - cam.z) * z > 2304.0) continue;
            float t = (float)(now - r.start) / 1000.0f;
            float size = r.at() == Long.MAX_VALUE ? 1.0f : Math.min(1.0f, Math.max(0.0f, (float)(4000L - (now - r.at())) / 400.0f));
            float up = p.getBbHeight() + 1.15f;
            float hand = p.getBbHeight() * 0.7f;
            matrices.pushPose();
            if (r.hand()) {
                matrices.translate(x, y + (double)up + 0.02 * Math.sin(t * 3.0f), z);
                EmoteGames.toCamera(matrices, x, y + (double)up, z);
                EmoteGames.hand(matrices, collector, type, r, now, size * Math.min(1.0f, t / 0.2f));
            } else {
                boolean dice = r.id.startsWith("dice");
                float from = dice ? 0.85f : 0.5f;
                float land = (float)(dice ? 1900L : 1700L) / 1000.0f;
                if (t < from) {
                    matrices.popPose();
                    continue;
                }
                float f = Math.min(1.0f, (t - from) / (land - from));
                float rise = 1.0f - (1.0f - f) * (1.0f - f);
                float h = hand + (up - hand) * rise + (float)Math.sin((double)f * Math.PI) * 0.55f;
                matrices.translate(x, y + (double)h, z);
                EmoteGames.toCamera(matrices, x, y + (double)h, z);
                float left = (1.0f - f) * (1.0f - f);
                float pop = f < 1.0f ? 1.0f : 1.0f + 0.22f * (float)Math.max(0.0, Math.sin((double)Math.min(1.0f, (t - land) / 0.25f) * Math.PI));
                float s = size * pop * (0.45f + 0.55f * f);
                matrices.scale(s, s, s);
                if (dice) {
                    matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(left * 1080.0f + 14.0f));
                    matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(left * 720.0f - 16.0f));
                    EmoteGames.dice(matrices, collector, type, r.id.charAt(5) - 48);
                } else {
                    matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(left * 2160.0f));
                    matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(f < 1.0f ? 0.0f : 14.0f * (float)Math.sin((double)(t - land) * 2.2)));
                    EmoteGames.coin(matrices, collector, type, r.id.equals("coin_h"));
                }
            }
            matrices.popPose();
        }
    }

    private static void toCamera(PoseStack m, double x, double y, double z) {
        m.mulPose((Quaternionfc)Axis.YP.rotation((float)Math.atan2(-x, -z)));
        m.mulPose((Quaternionfc)Axis.XP.rotation((float)Math.atan2(y, Math.sqrt(x * x + z * z))));
    }

    private static void tile(VertexConsumer vc, PoseStack.Pose pose, int tile, float half, float z, int c) {
        float u = (float)(tile % 8) / 8.0f;
        float v = (float)(tile / 8) / 2.0f;
        float e = 0.00125f;
        float u0 = u + e;
        float u1 = u + 0.125f - e;
        float v0 = v + e;
        float v1 = v + 0.5f - e;
        GroundFx.vertex(vc, pose, -half, -half, z, u0, v1, c);
        GroundFx.vertex(vc, pose, half, -half, z, u1, v1, c);
        GroundFx.vertex(vc, pose, half, half, z, u1, v0, c);
        GroundFx.vertex(vc, pose, -half, half, z, u0, v0, c);
    }

    private static void dice(PoseStack m, SubmitNodeCollector out, RenderType type, int n) {
        int side = n == 1 || n == 6 ? 2 : 1;
        int top = n == 3 || n == 4 ? 2 : 3;
        int[] faces = new int[]{n, side, 7 - n, 7 - side, top, 7 - top};
        for (int i = 0; i < 6; ++i) {
            m.pushPose();
            if (i < 4) {
                m.mulPose((Quaternionfc)Axis.YP.rotationDegrees((float)(90 * i)));
            } else {
                m.mulPose((Quaternionfc)Axis.XP.rotationDegrees(i == 4 ? -90.0f : 90.0f));
            }
            int face = faces[i];
            int shade = i == 0 ? -1 : (i == 4 ? -986890 : (i == 5 ? -7434596 : -3881774));
            out.submitCustomGeometry(m, type, (pose, vc) -> EmoteGames.tile(vc, pose, face - 1, 0.24f, 0.24f, shade));
            m.popPose();
        }
    }

    private static void coin(PoseStack m, SubmitNodeCollector out, RenderType type, boolean heads) {
        float d = 0.03f;
        out.submitCustomGeometry(m, type, (pose, vc) -> EmoteGames.tile(vc, pose, heads ? 6 : 7, 0.3f, d, -1));
        m.pushPose();
        m.mulPose((Quaternionfc)Axis.XP.rotationDegrees(180.0f));
        out.submitCustomGeometry(m, type, (pose, vc) -> EmoteGames.tile(vc, pose, heads ? 7 : 6, 0.3f, d, -1));
        m.popPose();
        float u = 0.6875f;
        float v = 0.75f;
        float r = 0.29f;
        out.submitCustomGeometry(m, type, (pose, vc) -> {
            for (int i = 0; i < 16; ++i) {
                double a = Math.PI * 2 * (double)i / 16.0;
                double b = Math.PI * 2 * (double)(i + 1) / 16.0;
                float ax = (float)Math.cos(a) * r;
                float ay = (float)Math.sin(a) * r;
                float bx = (float)Math.cos(b) * r;
                float by = (float)Math.sin(b) * r;
                int c = i % 2 == 0 ? -3569125 : -2054866;
                GroundFx.vertex(vc, pose, ax, ay, d, u, v, c);
                GroundFx.vertex(vc, pose, ax, ay, -d, u, v, c);
                GroundFx.vertex(vc, pose, bx, by, -d, u, v, c);
                GroundFx.vertex(vc, pose, bx, by, d, u, v, c);
            }
        });
    }

    private static void hand(PoseStack m, SubmitNodeCollector out, RenderType type, Round r, long now, float size) {
        boolean open = now >= r.at();
        float since = open ? (float)(now - r.at()) / 1000.0f : 0.0f;
        float win = !open || r.result == 9 ? 0.0f : (float)r.result;
        float s = size * (1.0f + 0.18f * win * Math.min(1.0f, since / 0.25f));
        if (open && since < 0.3f) {
            s *= 1.0f + 0.35f * (float)Math.sin((double)(since / 0.3f) * Math.PI);
        }
        if (!open && r.open != 0L) {
            m.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(9.0f * (float)Math.sin((double)now / 45.0)));
        }
        if (open && r.result == 1) {
            m.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(5.0f * (float)Math.sin(since * 7.0f)));
        }
        m.scale(s, s, s);
        int back = open && r.result != 9 ? (r.result > 0 ? -8655988 : (r.result < 0 ? -1015680 : -8336)) : -1;
        int pic = !open ? 11 : (r.id.equals("rps_r") ? 8 : (r.id.equals("rps_s") ? 9 : 10));
        int tint = open && r.result == -1 ? -4673360 : -1;
        out.submitCustomGeometry(m, type, (pose, vc) -> {
            EmoteGames.tile(vc, pose, 12, 0.36f, 0.0f, back);
            EmoteGames.tile(vc, pose, pic, 0.27f, 0.02f, tint);
        });
    }

    private static int color(char c) {
        return switch (c) {
            case 'O' -> -4688620;
            case 'Y' -> -12475;
            case 'D' -> -2517985;
            case 'S' -> -868717;
            case 'K' -> -13950413;
            case 'W' -> -1;
            default -> 0;
        };
    }

    private static void paint(NativeImage img, int tile, String[] pic) {
        for (int y = 0; y < 16; ++y) {
            for (int x = 0; x < 16; ++x) {
                img.setPixel(tile % 8 * 16 + x, tile / 8 * 16 + y, EmoteGames.color(pic[y].charAt(x)));
            }
        }
    }

    private static void texture(Minecraft mc) {
        if (textureReady) {
            return;
        }
        textureReady = true;
        NativeImage img = new NativeImage(128, 32, true);
        int[] AT = new int[]{2, 6, 11};
        int[][] dots = new int[][]{{4}, {2, 6}, {2, 4, 6}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};
        for (int n = 0; n < 6; ++n) {
            int edge;
            int x;
            for (int y = 0; y < 16; ++y) {
                for (x = 0; x < 16; ++x) {
                    edge = x == 0 || y == 0 || x == 15 || y == 15 ? 1 : 0;
                    img.setPixel(n * 16 + x, y, edge != 0 ? -3552810 : -328961);
                }
            }
            int[] y = dots[n];
            x = y.length;
            for (edge = 0; edge < x; ++edge) {
                int d = y[edge];
                int px = AT[d % 3];
                int py = AT[d / 3];
                int big = n == 0 ? 4 : 3;
                for (int y2 = 0; y2 < big; ++y2) {
                    for (int x2 = 0; x2 < big; ++x2) {
                        img.setPixel(n * 16 + px + x2, py + y2, n == 0 ? -2083509 : -14475218);
                    }
                }
            }
        }
        EmoteGames.paint(img, 6, HEAD_PIC);
        EmoteGames.paint(img, 7, TAIL_PIC);
        EmoteGames.paint(img, 8, ROCK_PIC);
        EmoteGames.paint(img, 9, SCISSORS_PIC);
        EmoteGames.paint(img, 10, PAPER_PIC);
        EmoteGames.paint(img, 11, ASK_PIC);
        for (int y = 0; y < 16; ++y) {
            for (int x = 0; x < 16; ++x) {
                boolean edge;
                int cy;
                int cx = Math.min(x, 15 - x);
                boolean gone = cx + (cy = Math.min(y, 15 - y)) < 2;
                boolean bl = edge = !gone && (cx == 0 || cy == 0 || cx + cy == 2);
                img.setPixel(64 + x, 16 + y, gone ? 0 : (edge ? -13950413 : -1));
                img.setPixel(80 + x, 16 + y, -1);
            }
        }
        mc.getTextureManager().register(TILES, Compat.previewTexture("fx games", img));
    }

    public static void forTest(UUID who, String id, long ago) {
        Round r = new Round(who, id, Util.getMillis() - ago);
        ROUNDS.put(who, r);
    }

    public static void startForTest(UUID who, String id) {
        EmoteGames.started(who, EmoteGames.byId(id));
    }

    public static String stateForTest(UUID who) {
        Round r = ROUNDS.get(who);
        return r == null ? "-" : r.id + " " + (r.open == 0L ? "wartet" : "offen") + " " + r.result;
    }

    private EmoteGames() {
    }

    static {
        for (int i = 1; i <= 6; ++i) {
            RESULTS.add(new EmoteMoves.Def("dice_" + i, "Roll a dice", "W\u00fcrfeln", 2.6f, 0.0f, 0.3f, EmoteGames::throwDice));
        }
        RESULTS.add(new EmoteMoves.Def("coin_h", "Flip a coin", "M\u00fcnze werfen", 2.4f, 0.0f, 0.2f, EmoteGames::flipCoin));
        RESULTS.add(new EmoteMoves.Def("coin_t", "Flip a coin", "M\u00fcnze werfen", 2.4f, 0.0f, 0.2f, EmoteGames::flipCoin));
        ROUNDS = new ConcurrentHashMap<UUID, Round>();
        TILES = Identifier.fromNamespaceAndPath((String)"astrax", (String)"fx/games");
        HEAD_PIC = new String[]{"................", ".....OOOOOO.....", "...OOYYYYYYOO...", "..OYYYYYYYYYYO..", "..OYYDDDDDYYYO..", ".OYYDDDDDDDYYYO.", ".OYYDDDDDDDYYYO.", ".OYYDDDDDDDDYYO.", ".OYYDDDDDDDYYYO.", ".OYYDDDDDDDYYYO.", ".OYYYDDDDDYYYYO.", "..OYYYDDDYYYYO..", "..OYDDDDDDDYYO..", "...OODDDDDDOO...", ".....OOOOOO.....", "................"};
        TAIL_PIC = new String[]{"................", ".....OOOOOO.....", "...OOYYYYYYOO...", "..OYYYYYYYYYYO..", "..OYYYYDDYYYYO..", ".OYYYYDDDYYYYYO.", ".OYYYDDDDYYYYYO.", ".OYYYYYDDYYYYYO.", ".OYYYYYDDYYYYYO.", ".OYYYYYDDYYYYYO.", ".OYYYYYDDYYYYYO.", "..OYYYDDDDYYYO..", "..OYYYDDDDYYYO..", "...OOYYYYYYOO...", ".....OOOOOO.....", "................"};
        ROCK_PIC = new String[]{"................", "................", "................", "....KKKKKKK.....", "...KSSKSSKSSK...", "..KSSSKSSKSSKK..", "..KSSSKSSKSSKSK.", "..KSSSKSSKSSKSK.", "..KKKKKKKKKKSSK.", "..KSSSSSSSKSSSK.", "..KSSSSSSSKSSSK.", "...KKKKKKKSSSK..", "....KSSSSSSSK...", ".....KSSSSSSK...", ".....KKKKKKKK...", "................"};
        SCISSORS_PIC = new String[]{"..KK.......KK...", ".KSSK.....KSSK..", ".KSSK.....KSSK..", "..KSSK...KSSK...", "..KSSK...KSSK...", "...KSSK.KSSK....", "...KSSK.KSSK....", "....KSSKSSKKK...", "...KKKKSSKSSKK..", "..KSSSKKKKSSKSK.", "..KSSSSSSKSSKSK.", "..KKKKKKKSSSSSK.", "...KSSSSSSSSSK..", "....KSSSSSSSK...", "....KKKKKKKKK...", "................"};
        PAPER_PIC = new String[]{"......KK........", "...KKKSSKKK.....", "..KSSKSSKSSK....", "..KSSKSSKSSKKK..", "..KSSKSSKSSKSSK.", "..KSSKSSKSSKSSK.", "..KSSKSSKSSKSSK.", "..KSSKSSKSSKSSK.", "KKKSSSSSSSSSSSK.", "KSSKSSSSSSSSSSK.", "KSSSSSSSSSSSSSK.", ".KSSSSSSSSSSSSK.", "..KSSSSSSSSSSK..", "...KSSSSSSSSSK..", "....KSSSSSSSK...", "....KKKKKKKKK..."};
        ASK_PIC = new String[]{"................", "................", ".....KKKKKK.....", "....KKKKKKKK....", "....KKK..KKK....", "....KKK..KKK....", ".........KKK....", "........KKK.....", ".......KKK......", ".......KKK......", "................", ".......KKK......", ".......KKK......", "................", "................", "................"};
    }

    private static final class Round {
        final UUID who;
        final String id;
        final long start;
        long open;
        int result = 9;
        boolean told;
        boolean said;

        Round(UUID who, String id, long start) {
            this.who = who;
            this.id = id;
            this.start = start;
        }

        boolean hand() {
            return this.id.startsWith("rps_");
        }

        long at() {
            return this.hand() ? (this.open == 0L ? Long.MAX_VALUE : this.open) : this.start + (this.id.startsWith("dice") ? 1900L : 1700L);
        }
    }
}
