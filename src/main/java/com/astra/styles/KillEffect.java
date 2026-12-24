package com.astra.styles;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.client.player.AbstractClientPlayer;
import com.mojang.math.Axis;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class KillEffect {
    public static final String[][] EFFECTS = new String[][]{{"lightning", "Lightning"}, {"blacklightning", "Black Lightning"}, {"thunderstorm", "Thunder Storm"}, {"frostbolt", "Frost Bolt"}, {"sworddrop", "Sword Drop"}, {"shockwave", "Shockwave"}, {"pillar", "Light Pillar"}, {"popup", "Kill Popup"}, {"soul", "Soul Rise"}, {"ufo", "UFO"}, {"blackhole", "Black Hole"}, {"meteor", "Meteor"}, {"grave", "Gravestone"}, {"snap", "Snap"}, {"rocket", "Rocket"}, {"anvil", "Anvil"}, {"tornado", "Tornado"}, {"freeze", "Freeze"}, {"dragon", "Dragon Bite"}, {"reaper", "Grim Reaper"}, {"blades", "Blade Rain"}, {"katana", "Katana Slash"}, {"fireworks", "Firework Show"}, {"nova", "Star Nova"}, {"halo", "Angel Halo"}, {"vortex", "Soul Vortex"}, {"cage", "Light Cage"}, {"heart", "Heart Burst"}};
    private static final Set<String> FIXED_COLORS = Set.of("lightning", "blacklightning", "thunderstorm", "frostbolt", "sworddrop", "grave", "snap", "dragon", "reaper", "katana");
    private static final long MY_KILL_MS = 5000L;
    private static final Map<Integer, Long> HITS = new HashMap<Integer, Long>();
    private static final Map<String, Long> HIT_NAMES = new HashMap<String, Long>();
    private static long lastAnchorUse;
    private static final long ANCHOR_KILL_MS = 3000L;
    public static final Set<Entity> SILENT;
    private static int nextId;
    private static int streak;
    private static final Map<Integer, Long> PLAYED;
    private static final Map<Integer, Integer> MAYBE_DEAD;
    private static final Map<Integer, Long> POPPED;
    private static final int WAIT_TICKS = 10;
    private static final Map<String, ArrayDeque<Vec3>> TRAIL;
    private static final int TRAIL_TICKS = 6;
    private static final Map<String, Skin> SKINS;
    private static final Identifier KILL_SOUND;
    private static final List<double[]> RUNNING;
    private static final int WAVES = 10;
    private static final List<Fx> FX;
    private static final float[][] CUTS;

    public static boolean hasColor(String effect) {
        return KillEffect.valid(effect) && !FIXED_COLORS.contains(effect);
    }

    private KillEffect() {
    }

    public static boolean valid(String effect) {
        for (String[] e : EFFECTS) {
            if (!e[0].equals(effect)) continue;
            return true;
        }
        return false;
    }

    /** You hit this entity within the last ms milliseconds (Crit Effects › only your hits). */
    public static boolean hitRecently(Entity target, long ms) {
        Long t = HITS.get(target.getId());
        return t != null && System.currentTimeMillis() - t <= ms;
    }

    public static void onAttack(Entity target) {
        if (HITS.size() > 128) {
            HITS.clear();
        }
        HITS.put(target.getId(), System.currentTimeMillis());
        if (target instanceof Player) {
            Player player = (Player)target;
            if (HIT_NAMES.size() > 128) {
                HIT_NAMES.clear();
            }
            HIT_NAMES.put(player.getName().getString(), System.currentTimeMillis());
        }
    }

    public static void onHealthZero(Entity entity) {
        if (entity instanceof Player && entity != Minecraft.getInstance().player) {
            MAYBE_DEAD.putIfAbsent(entity.getId(), 10);
        }
    }

    public static void onTotemPop(Entity entity) {
        MAYBE_DEAD.remove(entity.getId());
        if (POPPED.size() > 64) {
            POPPED.clear();
        }
        POPPED.put(entity.getId(), System.currentTimeMillis());
    }

    private static void checkMaybeDead(Minecraft client) {
        if (MAYBE_DEAD.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, Integer>> it = MAYBE_DEAD.entrySet().iterator();
        while (it.hasNext()) {
            LivingEntity living;
            boolean alive;
            Map.Entry<Integer, Integer> e = it.next();
            if (e.getValue() > 1) {
                e.setValue(e.getValue() - 1);
                continue;
            }
            it.remove();
            Entity entity = client.level.getEntity(e.getKey().intValue());
            Long pop = POPPED.get(e.getKey());
            boolean totem = pop != null && now - pop < 1500L;
            boolean bl = alive = entity instanceof LivingEntity && (living = (LivingEntity)entity).getHealth() > 0.0f;
            if (totem || alive || entity == null) continue;
            KillEffect.onDeath(entity);
        }
    }

    public static void onDeath(Entity entity) {
        boolean mine;
        MAYBE_DEAD.remove(entity.getId());
        StyleFx.load();
        Minecraft mc = Minecraft.getInstance();
        if (!(entity instanceof Player) || entity == mc.player) {
            return;
        }
        Long hit = HITS.get(entity.getId());
        if (hit != null && System.currentTimeMillis() - hit <= 5000L) {
            com.astra.CombatTracker.externalKill(entity.getName().getString(), KillEffect.beforeDeath(entity.getName().getString(), entity.position()), entity.getBbHeight());
        }
        com.astra.PvpFx.load();
        boolean streakOn = com.astra.PvpFx.streakStyle != 0;
        if (!KillEffect.valid(StyleFx.killEffect) && !StyleFx.killSound && !com.astra.PvpFx.deathOn() && !streakOn) {
            return;
        }
        boolean bl = mine = hit != null && System.currentTimeMillis() - hit <= 5000L;
        if (!mine && com.astra.PvpFx.deathOn()) {
            // Death Effects: someone else died (not your kill).
            long t0 = System.currentTimeMillis();
            Long seen = PLAYED.get(entity.getId());
            if (seen == null || t0 - seen >= 3000L) {
                PLAYED.put(entity.getId(), t0);
                String n0 = entity.getName().getString();
                KillEffect.play(com.astra.PvpFx.deathEffect, KillEffect.beforeDeath(n0, new Vec3(entity.getX(), entity.getY(), entity.getZ())), n0, 0);
            }
            return;
        }
        if (StyleFx.killOnlyMine && !mine) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = PLAYED.get(entity.getId());
        if (last != null && now - last < 3000L) {
            return;
        }
        if (PLAYED.size() > 64) {
            PLAYED.clear();
        }
        PLAYED.put(entity.getId(), now);
        Vec3 now2 = new Vec3(entity.getX(), entity.getY(), entity.getZ());
        String name = entity.getName().getString();
        Vec3 at = KillEffect.beforeDeath(name, now2);
        if (mine) {
            ++streak;
        }
        if (mine) {
            KillEffect.killSound();
            com.astra.PvpFx.onMyKill(streak);
        }
        if (KillEffect.valid(StyleFx.killEffect)) {
            KillEffect.play(StyleFx.killEffect, at, name, mine ? streak : 0);
        }
    }

    private static Vec3 beforeDeath(String name, Vec3 now) {
        ArrayDeque<Vec3> trail = TRAIL.get(name);
        if (trail == null || trail.isEmpty()) {
            return now;
        }
        Vec3[] seen = trail.toArray(new Vec3[0]);
        Vec3 pick = seen[seen.length - 1];
        for (int i = seen.length - 1; i > 0 && i >= seen.length - 4; --i) {
            if (seen[i].distanceToSqr(seen[i - 1]) > 9.0) {
                return seen[i - 1];
            }
            pick = seen[i - 1];
        }
        return now == null || now.distanceToSqr(pick) > 9.0 ? pick : now;
    }

    private static void track(Minecraft client) {
        HashSet<String> near = new HashSet<String>();
        for (Player player : client.level.players()) {
            Skin skin;
            if (player == client.player || player.distanceToSqr((Entity)client.player) > 4096.0) continue;
            String name = player.getName().getString();
            near.add(name);
            if (!SKINS.containsKey(name) && (skin = KillEffect.skinOf(player)) != null) {
                SKINS.put(name, skin);
            }
            ArrayDeque trail = TRAIL.computeIfAbsent(name, k -> new ArrayDeque());
            trail.addLast(new Vec3(player.getX(), player.getY(), player.getZ()));
            while (trail.size() > 6) {
                trail.removeFirst();
            }
        }
        if (TRAIL.size() > 64) {
            TRAIL.keySet().retainAll(near);
        }
        if (SKINS.size() > 64) {
            SKINS.keySet().retainAll(near);
        }
    }

    private static Skin skinOf(Player player) {
        if (player instanceof AbstractClientPlayer) {
            AbstractClientPlayer client = (AbstractClientPlayer)player;
            return KillEffect.skinOf(client.getSkin());
        }
        return null;
    }

    private static Skin skinOf(PlayerSkin textures) {
        if (textures == null || textures.body() == null) {
            return null;
        }
        return new Skin(textures.body().texturePath(), textures.model() == PlayerModelType.SLIM);
    }

    public static void killSound() {
        if (StyleFx.killSound) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)new SimpleSoundInstance(KILL_SOUND, SoundSource.MASTER, (float)StyleFx.killVolume / 100.0f, 1.0f, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        }
    }

    public static void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Vec3 look = mc.player.getViewVector(1.0f);
        Vec3 at = mc.player.position().add(look.x * 3.5, 0.0, look.z * 3.5);
        String effect = KillEffect.valid(StyleFx.killEffect) ? StyleFx.killEffect : "shockwave";
        KillEffect.killSound();
        KillEffect.play(effect, at, "Test Dummy", Math.max(1, streak + 1));
    }

    public static long testLength() {
        if (!KillEffect.valid(StyleFx.killEffect) || "lightning".equals(StyleFx.killEffect)) {
            return 2500L;
        }
        return Math.max(2500L, new Fx(StyleFx.killEffect, Vec3.ZERO, "", 0, 0).life() + 300L);
    }

    private static void onMessage(Component message) {
        TranslatableContents t;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        String me = mc.player.getName().getString();
        String victim = null;
        boolean mine = false;
        boolean otherKiller = false;
        ComponentContents class_74172 = message.getContents();
        if (class_74172 instanceof TranslatableContents && (t = (TranslatableContents)class_74172).getKey().startsWith("death.")) {
            Object[] args = t.getArgs();
            if (args.length == 0) {
                return;
            }
            victim = KillEffect.argText(args[0]);
            for (int i = 1; i < args.length; ++i) {
                String arg = KillEffect.argText(args[i]);
                if (arg.equals(me)) {
                    mine = true;
                    continue;
                }
                if (i != 1 || arg.isEmpty() || arg.startsWith("[")) continue;
                otherKiller = true;
            }
        } else {
            String plain = message.getString();
            String lower = plain.toLowerCase(Locale.ROOT);
            if (lower.contains("pop") || lower.contains("totem")) {
                return;
            }
            // Duel / practice servers (DuelPrac...): their own kill lines, also with a server prefix and in German.
            com.astra.KillChat.Result kc = com.astra.KillChat.read(plain, me);
            if (kc != null) {
                if (kc.lost()) {
                    streak = 0;
                    return;
                }
                String who = kc.victim().isEmpty() || !TRAIL.containsKey(kc.victim()) ? KillEffect.lastHitName(kc.victim()) : kc.victim();
                if (who == null || who.isEmpty()) {
                    return;
                }
                if (HIT_NAMES.size() > 128) {
                    HIT_NAMES.clear();
                }
                HIT_NAMES.put(who, System.currentTimeMillis());
                KillEffect.chatKill(mc, who);
                return;
            }
            Matcher m = Pattern.compile("^(\\w{1,16}) (?:was|got|has been) .* by (\\w{1,16})").matcher(plain);
            if (!m.find()) {
                return;
            }
            victim = m.group(1);
            mine = m.group(2).equals(me);
            boolean bl = otherKiller = !mine;
        }
        if (victim == null) {
            return;
        }
        if (victim.equals(me)) {
            streak = 0;
            return;
        }
        if (!mine && !otherKiller) {
            long now = System.currentTimeMillis();
            Long hit = HIT_NAMES.get(victim);
            if (hit != null && now - hit <= 5000L) {
                mine = true;
            } else if (now - lastAnchorUse <= 3000L) {
                Vec3 near = KillEffect.beforeDeath(victim, null);
                mine = near != null && near.distanceToSqr(mc.player.position()) < 144.0;
            }
        }
        for (Player player : mc.level.players()) {
            if (!player.getName().getString().equals(victim)) continue;
            Long lastHit = HITS.get(player.getId());
            if (mine && (lastHit == null || System.currentTimeMillis() - lastHit > 5000L)) {
                HITS.put(player.getId(), System.currentTimeMillis());
            }
            if (otherKiller) {
                HITS.remove(player.getId());
            }
            KillEffect.onDeath((Entity)player);
            return;
        }
        if (TRAIL.containsKey(victim) && (mine || !StyleFx.killOnlyMine || com.astra.PvpFx.deathOn())) {
            Vec3 at = KillEffect.beforeDeath(victim, null);
            KillEffect.playOnce(-victim.hashCode(), at, victim, mine);
        }
    }

    /** The player you hit last (within 10 s), or fallback when nobody. */
    private static String lastHitName(String fallback) {
        long now = System.currentTimeMillis();
        String best = null;
        long when = now - 10000L;
        for (Map.Entry<String, Long> e : HIT_NAMES.entrySet()) {
            if (e.getValue() > when) {
                when = e.getValue();
                best = e.getKey();
            }
        }
        return best != null ? best : fallback;
    }

    /** A kill read from a server's own chat line: the player if they're still here, else where they were last seen. */
    private static void chatKill(Minecraft mc, String victim) {
        for (Player player : mc.level.players()) {
            if (!player.getName().getString().equals(victim) || player == mc.player) continue;
            HITS.put(player.getId(), System.currentTimeMillis());
            KillEffect.onDeath((Entity)player);
            return;
        }
        Vec3 at = KillEffect.beforeDeath(victim, null);
        if (at != null) {
            KillEffect.playOnce(-victim.hashCode(), at, victim, true);
        }
    }

    private static String argText(Object arg) {
        String string;
        if (arg instanceof Component) {
            Component text = (Component)arg;
            string = text.getString();
        } else {
            string = String.valueOf(arg);
        }
        return string;
    }

    private static void playOnce(int id, Vec3 at, String name, boolean mine) {
        if (mine) {
            com.astra.CombatTracker.externalKill(name, at, 1.8F);
        }
        StyleFx.load();
        if (!mine && com.astra.PvpFx.deathOn()) {
            long t0 = System.currentTimeMillis();
            Long seen = PLAYED.get(id);
            if (seen == null || t0 - seen >= 3000L) {
                PLAYED.put(id, t0);
                KillEffect.play(com.astra.PvpFx.deathEffect, at, name, 0);
            }
            return;
        }
        com.astra.PvpFx.load();
        if (!KillEffect.valid(StyleFx.killEffect) && !StyleFx.killSound && com.astra.PvpFx.streakStyle == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = PLAYED.get(id);
        if (last != null && now - last < 3000L) {
            return;
        }
        PLAYED.put(id, now);
        if (mine) {
            ++streak;
        }
        if (mine) {
            KillEffect.killSound();
            com.astra.PvpFx.onMyKill(streak);
        }
        if (KillEffect.valid(StyleFx.killEffect)) {
            KillEffect.play(StyleFx.killEffect, at, name, mine ? streak : 0);
        }
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player == Minecraft.getInstance().player && hit != null && world.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
                lastAnchorUse = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                try {
                    KillEffect.onMessage(message);
                }
                catch (RuntimeException e) {
                    com.astra.AstraClient.LOGGER.warn("Kill effect: could not read a message: {}", (Object)e.toString());
                }
            }
        });
        com.astra.SafeTick.end(client -> {
            if (client.level != null && client.player != null) {
                KillEffect.track(client);
                KillEffect.checkMaybeDead(client);
                if (client.player.isDeadOrDying()) {
                    streak = 0;
                }
            }
            if (RUNNING.isEmpty()) {
                return;
            }
            if (client.level == null) {
                RUNNING.clear();
                return;
            }
            Iterator<double[]> it = RUNNING.iterator();
            while (it.hasNext()) {
                double[] run = it.next();
                int left = (int)run[3];
                KillEffect.lightningWave(run[0], run[1], run[2], 10 - left);
                if (left <= 1) {
                    it.remove();
                    continue;
                }
                run[3] = left - 1;
            }
        });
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
                    KillEffect.render(matrices, consumers, cam, look);
                }
            }
            catch (Throwable e) {
                FX.clear();
            }
        });
    }

    public static void play(String effect, Vec3 at, String name, int kills) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (world == null) {
            return;
        }
        if ("lightning".equals(effect)) {
            LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create((Level)world, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.setId(nextId--);
                bolt.snapTo(at.x, at.y, at.z);
                bolt.setVisualOnly(true);
                SILENT.add((Entity)bolt);
                world.addEntity((Entity)bolt);
            }
            KillEffect.lightningWave(at.x, at.y, at.z, 0);
            RUNNING.add(new double[]{at.x, at.y, at.z, 9.0});
            return;
        }
        if (FX.size() > 24) {
            FX.remove(0);
        }
        if ("shatter".equals(effect)) {
            return;
        }
        Fx fx = new Fx(effect, at, name, kills, StyleFx.killColor & 0xFFFFFF);
        Skin skin = mc.player != null && name.equals("Test Dummy") ? KillEffect.skinOf((Player)mc.player) : SKINS.get(name);
        Skin skin2 = fx.skin = skin != null ? skin : KillEffect.skinOf(DefaultPlayerSkin.getDefaultSkin());
        if (mc.player != null) {
            fx.yaw = (float)Math.toDegrees(Math.atan2(-(mc.player.getX() - at.x), -(mc.player.getZ() - at.z)));
        }
        fx.makeBits(world.getRandom());
        FX.add(fx);
    }

    private static void spawn(ClientLevel world, ParticleOptions effect, double x, double y, double z, double vx, double vy, double vz) {
        // Shows on every particle setting (Minimal too), see FxParticles.
        com.astra.FxParticles.spawn(effect, x, y, z, vx, vy, vz);
    }

    private static void lightningWave(double x, double y, double z, int n) {
        int i;
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) {
            return;
        }
        RandomSource r = world.getRandom();
        boolean first = n == 0;
        for (i = 0; i < (first ? 50 : 12); ++i) {
            KillEffect.spawn(world, (ParticleOptions)ParticleTypes.ELECTRIC_SPARK, x + r.nextGaussian() * 0.5, y + r.nextDouble() * 2.2, z + r.nextGaussian() * 0.5, r.nextGaussian() * 0.3, r.nextDouble() * 0.3, r.nextGaussian() * 0.3);
        }
        for (i = 0; i < (first ? 24 : 4); ++i) {
            KillEffect.spawn(world, (ParticleOptions)ParticleTypes.END_ROD, x + r.nextGaussian() * 0.4, y + r.nextDouble() * 2.0, z + r.nextGaussian() * 0.4, r.nextGaussian() * 0.05, r.nextDouble() * 0.08, r.nextGaussian() * 0.05);
        }
    }

    private static void render(PoseStack matrices, MultiBufferSource consumers, Vec3 cam, Quaternionf look) {
        long now = System.currentTimeMillis();
        FX.removeIf(fx -> now - fx.start > fx.life());
        for (Fx fx2 : FX) {
            float t = (float)(now - fx2.start) / (float)fx2.life();
            float ms = now - fx2.start;
            matrices.pushPose();
            matrices.translate(fx2.x - cam.x, fx2.y - cam.y, fx2.z - cam.z);
            switch (fx2.type) {
                case "blacklightning": 
                case "thunderstorm": 
                case "frostbolt": 
                case "sworddrop": {
                    SimpleKills.draw(fx2.type, matrices, consumers, ms / 1000.0f, look, fx2.yaw);
                    break;
                }
                case "shockwave": {
                    KillEffect.shockwave(matrices, consumers, fx2, ms);
                    break;
                }
                case "pillar": {
                    KillEffect.pillar(matrices, consumers, fx2, t);
                    break;
                }
                case "popup": {
                    KillEffect.popup(matrices, consumers, fx2, ms, look);
                    break;
                }
                case "shatter": {
                    KillEffect.shatter(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "ufo": {
                    KillEffect.ufo(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "blackhole": {
                    KillEffect.blackHole(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "meteor": {
                    KillEffect.meteor(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "grave": {
                    KillEffect.grave(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "snap": {
                    KillEffect.snap(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "rocket": {
                    KillEffect.rocket(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "anvil": {
                    KillEffect.anvil(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "tornado": {
                    KillEffect.tornado(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "freeze": {
                    KillEffect.freeze(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "dragon": {
                    KillEffect.dragon(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "reaper": {
                    KillEffect.reaper(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "blades": {
                    KillEffect.blades(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "katana": {
                    KillEffect.katana(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "fireworks": {
                    KillEffect.fireworks(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "nova": {
                    KillEffect.nova(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "halo": {
                    KillEffect.halo(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                case "vortex": {
                    KillEffect.vortex(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "cage": {
                    KillEffect.cage(matrices, consumers, fx2, ms / 1000.0f);
                    break;
                }
                case "heart": {
                    KillEffect.heart(matrices, consumers, fx2, ms / 1000.0f, look);
                    break;
                }
                default: {
                    KillEffect.soul(matrices, consumers, fx2, t, look);
                }
            }
            matrices.popPose();
        }
    }

    private static void shockwave(PoseStack matrices, MultiBufferSource consumers, Fx fx, float ms) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        for (int ring = 0; ring < 2; ++ring) {
            float t = (ms - (float)(ring * 180)) / 900.0f;
            if (t <= 0.0f || t >= 1.0f) continue;
            float radius = 0.4f + (ring == 0 ? 5.0f : 3.6f) * KillEffect.easeOut(t);
            float fade = (float)Math.pow(1.0f - t, 1.4);
            float width = 0.18f + 0.5f * (1.0f - t);
            int bright = KillEffect.argb(fade, ring == 0 ? fx.color : KillEffect.lighten(fx.color, 0.5f));
            int none = KillEffect.argb(0.0f, fx.color);
            KillEffect.annulus(glow, m, 0.03f, radius - width, radius, none, bright);
            KillEffect.annulus(glow, m, 0.03f, radius, radius + width * 0.6f, bright, none);
            KillEffect.wall(glow, m, radius, 0.03f, 0.03f + 0.9f * (1.0f - t), bright, none);
        }
        float flash = 1.0f - ms / 250.0f;
        if (flash > 0.0f) {
            KillEffect.annulus(glow, m, 0.04f, 0.0f, 1.6f, KillEffect.argb(flash, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    private static void pillar(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float grow = KillEffect.easeOut(Math.min(1.0f, t / 0.12f));
        float height = 2.0f + 40.0f * grow;
        float fade = t < 0.25f ? 1.0f : 1.0f - (t - 0.25f) / 0.75f;
        fade *= fade;
        float thin = 1.0f - 0.6f * t;
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(t * 240.0f));
        m = matrices.last().pose();
        KillEffect.tube(glow, m, 0.9f * thin, height, KillEffect.argb(fade * 0.25f, fx.color), KillEffect.argb(0.0f, fx.color));
        KillEffect.tube(glow, m, 0.45f * thin, height, KillEffect.argb(fade * 0.7f, fx.color), KillEffect.argb(0.0f, fx.color));
        KillEffect.tube(glow, m, 0.16f * thin, height, KillEffect.argb(fade, 0xFFFFFF), KillEffect.argb(fade * 0.2f, 0xFFFFFF));
        matrices.popPose();
        m = matrices.last().pose();
        KillEffect.annulus(glow, m, 0.03f, 0.0f, 1.8f * thin, KillEffect.argb(fade * 0.8f, fx.color), KillEffect.argb(0.0f, fx.color));
        if (t < 0.35f) {
            float k = t / 0.35f;
            float r = 0.5f + 2.5f * KillEffect.easeOut(k);
            KillEffect.annulus(glow, m, 0.05f + k * 0.3f, r - 0.15f, r + 0.15f, KillEffect.argb(1.0f - k, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    private static void popup(PoseStack matrices, MultiBufferSource consumers, Fx fx, float ms, Quaternionf look) {
        Font font = Minecraft.getInstance().font;
        float t = ms / (float)fx.life();
        float pop = ms < 180.0f ? 1.6f - 0.6f * KillEffect.easeOut(ms / 180.0f) : 1.0f;
        float fade = t > 0.75f ? 1.0f - (t - 0.75f) / 0.25f : Math.min(1.0f, ms / 120.0f);
        float rise = 2.3f + 0.9f * KillEffect.easeOut(t);
        matrices.pushPose();
        matrices.translate(0.0f, rise, 0.0f);
        matrices.mulPose((Quaternionfc)look);
        float s = 0.045f * pop;
        matrices.scale(s, -s, s);
        MutableComponent big = Component.literal((String)(fx.streak > 0 ? "+1 KILL" : "KILL")).withStyle(ChatFormatting.BOLD);
        KillEffect.label(font, matrices, consumers, (Component)big, 0.0f, fx.color, fade);
        matrices.scale(0.55f, 0.55f, 0.55f);
        KillEffect.label(font, matrices, consumers, (Component)Component.literal((String)fx.name), 20.0f, 0xFFFFFF, fade);
        if (fx.streak >= 2) {
            MutableComponent row = Component.literal((String)(fx.streak + "x STREAK")).withStyle(ChatFormatting.BOLD);
            KillEffect.label(font, matrices, consumers, (Component)row, 32.0f, KillEffect.lighten(fx.color, 0.45f), fade);
        }
        matrices.popPose();
    }

    private static void label(Font font, PoseStack matrices, MultiBufferSource consumers, Component text, float y, int rgb, float fade) {
        int alpha = Math.max(5, Math.round(fade * 255.0f));
        float x = (float)(-font.width((FormattedText)text)) / 2.0f;
        Matrix4f m = matrices.last().pose();
        font.drawInBatch(text, x + 1.0f, y + 1.0f, Math.max(5, alpha / 2) << 24 | KillEffect.darken(rgb), false, m, consumers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        matrices.pushPose();
        matrices.translate(0.0f, 0.0f, -0.02f);
        font.drawInBatch(text, x, y, alpha << 24 | rgb, false, matrices.last().pose(), consumers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        matrices.popPose();
    }

    private static void shatter(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        VertexConsumer solid = consumers.getBuffer(RenderTypes.debugQuads());
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float gravity = 16.0f;
        float fade = sec > 1.9f ? 1.0f - (sec - 1.9f) / 0.7f : 1.0f;
        for (float[] b : fx.bits) {
            float land = KillEffect.landTime(b[1], b[4], gravity);
            float ft = Math.min(sec, land);
            float px = b[0] + b[3] * ft * 0.6f;
            float pz = b[2] + b[5] * ft * 0.6f;
            float py = Math.max(0.0f, b[1] + b[4] * ft - 0.5f * gravity * ft * ft);
            float size = b[6] * (sec > 1.9f ? fade : 1.0f);
            if (size <= 0.005f) continue;
            int rgb = b[7] < 0.25f ? 0xFFFFFF : (b[7] < 0.6f ? fx.color : KillEffect.darken(fx.color));
            matrices.pushPose();
            matrices.translate(px, py + size / 2.0f, pz);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(b[8] * ft));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(b[8] * 0.7f * ft));
            Matrix4f m = matrices.last().pose();
            KillEffect.cube(solid, m, size / 2.0f, KillEffect.argb(fade, rgb));
            if (sec < land) {
                KillEffect.cube(glow, m, size * 0.9f, KillEffect.argb(0.25f * fade, fx.color));
            }
            matrices.popPose();
        }
        if (sec < 0.3f) {
            Matrix4f m = matrices.last().pose();
            float k = sec / 0.3f;
            KillEffect.annulus(glow, m, 0.03f, 0.0f, 1.2f + k * 1.5f, KillEffect.argb(1.0f - k, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    private static void soul(PoseStack matrices, MultiBufferSource consumers, Fx fx, float t, Quaternionf look) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float rise = 3.2f * KillEffect.easeIn(t);
        float fade = t < 0.1f ? t / 0.1f : 1.0f - (t - 0.1f) / 0.9f;
        float sway = (float)Math.sin((double)t * Math.PI * 3.0) * 6.0f;
        Vector3f forward = new Vector3f(0.0f, 0.0f, -1.0f).rotate((Quaternionfc)look);
        float yaw = (float)Math.toDegrees(Math.atan2(forward.x, forward.z));
        matrices.pushPose();
        matrices.translate(0.0f, rise, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(yaw + 180.0f + sway));
        float px = 0.05875f;
        int body = KillEffect.argb(0.55f * fade, fx.color);
        int shell = KillEffect.argb(0.18f * fade, KillEffect.lighten(fx.color, 0.4f));
        float arms = 20.0f + 110.0f * KillEffect.easeOut(Math.min(1.0f, t * 2.0f));
        KillEffect.part(matrices, glow, 0.0f, 28.0f, 0.0f, 4.0f, 4.0f, 4.0f, px, body, shell);
        KillEffect.part(matrices, glow, 0.0f, 18.0f, 0.0f, 4.0f, 6.0f, 2.0f, px, body, shell);
        KillEffect.part(matrices, glow, -2.0f, 6.0f, 0.0f, 2.0f, 6.0f, 2.0f, px, body, shell);
        KillEffect.part(matrices, glow, 2.0f, 6.0f, 0.0f, 2.0f, 6.0f, 2.0f, px, body, shell);
        for (int side = -1; side <= 1; side += 2) {
            matrices.pushPose();
            matrices.translate((float)(side * 6) * px, 23.0f * px, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees((float)side * arms));
            KillEffect.part(matrices, glow, 0.0f, -5.0f, 0.0f, 2.0f, 6.0f, 2.0f, px, body, shell);
            matrices.popPose();
        }
        matrices.popPose();
        Matrix4f m = matrices.last().pose();
        KillEffect.annulus(glow, m, 0.03f, 0.0f, 1.3f, KillEffect.argb(0.6f * (1.0f - t), fx.color), KillEffect.argb(0.0f, fx.color));
    }

    private static void part(PoseStack matrices, VertexConsumer glow, float cx, float cy, float cz, float hx, float hy, float hz, float px, int body, int shell) {
        matrices.pushPose();
        matrices.translate(cx * px, cy * px, cz * px);
        Matrix4f m = matrices.last().pose();
        KillEffect.box(glow, m, hx * px, hy * px, hz * px, body);
        KillEffect.box(glow, m, (hx + 0.6f) * px, (hy + 0.6f) * px, (hz + 0.6f) * px, shell);
        matrices.popPose();
    }

    private static void ufo(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float tilt;
        float uy;
        float ux;
        float hover = 5.5f;
        float k;
        if (sec < 0.12f) {
            k = KillEffect.easeOut(sec / 0.12f);
            ux = 0.0f;
            uy = hover + 2.5f * (1.0f - k);
            tilt = 0.0f;
        } else if (sec < 2.3f) {
            ux = 0.0f;
            uy = hover + (float)Math.sin(sec * 4.0f) * 0.12f;
            tilt = (float)Math.sin(sec * 3.0f) * 4.0f;
        } else {
            k = KillEffect.easeIn((sec - 2.3f) / 0.6f);
            ux = 16.0f * k;
            uy = hover + 24.0f * k;
            tilt = 30.0f * k;
        }
        float beam = Math.min(KillEffect.clamp((sec - 0.04f) / 0.08f), KillEffect.clamp((2.3f - sec) / 0.2f));
        float lift = KillEffect.clamp((sec - 0.05f) / 1.8f);
        if (lift < 1.0f) {
            k = lift * lift * (3.0f - 2.0f * lift);
            float s = 1.0f - 0.65f * k;
            matrices.pushPose();
            matrices.translate(0.0f, (uy - 0.4f - 1.9f * s) * k, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(KillEffect.faceYaw(look) + sec * 200.0f));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees((float)Math.sin(sec * 5.0f) * 8.0f));
            matrices.scale(s, s, s);
            KillEffect.figure(matrices, consumers, fx.skin, 25.0f + 130.0f * KillEffect.easeOut(KillEffect.clamp(sec / 0.4f)));
            matrices.popPose();
        }
        matrices.pushPose();
        matrices.translate(ux, uy, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(tilt));
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(sec * 140.0f));
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        PoseStack.Pose e = matrices.last();
        KillEffect.frustum(e, vc, -0.34f, 1.1f, -0.12f, 1.75f, 24, -11906468, 0, -12959672);
        KillEffect.frustum(e, vc, -0.12f, 1.75f, 0.06f, 2.4f, 24, -7497820, 0, 0);
        KillEffect.frustum(e, vc, 0.06f, 2.4f, 0.2f, 2.2f, 24, -5655874, 0, 0);
        KillEffect.frustum(e, vc, 0.2f, 2.2f, 0.4f, 1.15f, 24, -3945515, -4932410, 0);
        KillEffect.ebox(e, vc, -0.17f, 0.4f, -0.15f, 0.17f, 0.72f, 0.15f, -8660885);
        KillEffect.ebox(e, vc, -0.13f, 0.53f, -0.165f, -0.03f, 0.61f, -0.14f, -15724528);
        KillEffect.ebox(e, vc, 0.03f, 0.53f, -0.165f, 0.13f, 0.61f, -0.14f, -15724528);
        vc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
        e = matrices.last();
        int chase = (int)(sec * 12.0f);
        for (int i = 0; i < 16; ++i) {
            double a = Math.PI * 2 * (double)i / 16.0;
            float lx = (float)Math.cos(a) * 2.42f;
            float lz = (float)Math.sin(a) * 2.42f;
            int col = (i + chase) % 4 == 0 ? 0xFF000000 | KillEffect.lighten(fx.color, 0.25f) : -788533072;
            KillEffect.ebox(e, vc, lx - 0.08f, 0.02f, lz - 0.08f, lx + 0.08f, 0.14f, lz + 0.08f, col);
        }
        KillEffect.frustum(e, vc, -0.36f, 0.85f, -0.35f, 0.85f, 24, 0, 0, KillEffect.argb(0.4f + 0.6f * beam, KillEffect.lighten(fx.color, 0.4f)));
        int glass = -1935677185;
        KillEffect.frustum(e, vc, 0.4f, 1.0f, 0.62f, 0.95f, 24, glass, 0, 0);
        KillEffect.frustum(e, vc, 0.62f, 0.95f, 0.82f, 0.75f, 24, glass, 0, 0);
        KillEffect.frustum(e, vc, 0.82f, 0.75f, 0.95f, 0.45f, 24, glass, glass, 0);
        matrices.popPose();
        if (beam > 0.0f) {
            float flick = beam * (0.85f + 0.15f * (float)Math.sin(sec * 37.0f));
            float top = uy - 0.35f;
            matrices.pushPose();
            matrices.translate(ux, 0.0f, 0.0f);
            Matrix4f m = matrices.last().pose();
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            KillEffect.cone(glow, m, 1.7f, 0.75f, top, KillEffect.argb(0.35f * flick, fx.color), KillEffect.argb(0.12f * flick, fx.color));
            KillEffect.cone(glow, m, 0.9f, 0.4f, top, KillEffect.argb(0.5f * flick, KillEffect.lighten(fx.color, 0.5f)), KillEffect.argb(0.2f * flick, 0xFFFFFF));
            for (int i = 0; i < 4; ++i) {
                float f = (sec * 0.9f + (float)i / 4.0f) % 1.0f;
                float r = 1.7f - 0.95f * f;
                KillEffect.annulus(glow, m, f * top, r - 0.1f, r + 0.06f, KillEffect.argb(0.9f * flick * (1.0f - f), 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
            }
            KillEffect.annulus(glow, m, 0.03f, 0.0f, 2.2f, KillEffect.argb(0.7f * flick, fx.color), KillEffect.argb(0.0f, fx.color));
            matrices.popPose();
        }
    }

    private static void blackHole(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float k;
        float cy = 2.4f;
        float size = sec < 0.08f ? 0.8f * KillEffect.easeOut(sec / 0.08f) : (sec < 2.1f ? 0.8f : 0.8f * (1.0f - KillEffect.easeIn((sec - 2.1f) / 0.3f)));
        float pull = KillEffect.clamp(sec / 1.9f);
        if (pull < 1.0f) {
            k = KillEffect.easeIn(pull);
            float s = 1.0f - k;
            matrices.pushPose();
            matrices.translate(0.0f, 0.94f + (cy - 0.94f) * k, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(KillEffect.faceYaw(look) + sec * sec * 260.0f));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(k * 70.0f));
            matrices.scale(s * (1.0f - 0.5f * k), s * (1.0f + 2.2f * k), s * (1.0f - 0.5f * k));
            matrices.translate(0.0f, -0.94f, 0.0f);
            KillEffect.figure(matrices, consumers, fx.skin, 20.0f + 140.0f * k);
            matrices.popPose();
        }
        matrices.pushPose();
        matrices.translate(0.0f, cy, 0.0f);
        if (size > 0.01f) {
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            KillEffect.sphere(matrices.last(), vc, size, -16777216);
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(18.0f));
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(-sec * 260.0f));
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            KillEffect.swirl(glow, matrices.last().pose(), size * 1.25f, size * 3.4f, fx.color);
            matrices.popPose();
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)look);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0f));
            Matrix4f m = matrices.last().pose();
            KillEffect.annulus(glow, m, 0.0f, size * 0.98f, size * 1.12f, KillEffect.argb(0.9f, KillEffect.lighten(fx.color, 0.6f)), KillEffect.argb(0.6f, fx.color));
            KillEffect.annulus(glow, m, 0.0f, size * 1.12f, size * 1.9f, KillEffect.argb(0.6f, fx.color), KillEffect.argb(0.0f, fx.color));
            matrices.popPose();
            if (sec < 2.2f) {
                for (float[] b : fx.bits) {
                    float p = (sec * b[3] + b[4]) % 1.0f;
                    float r = b[0] * (1.0f - p) * (1.0f - p) + size;
                    float a = b[1] + p * 7.0f;
                    float fade = Math.min(1.0f, p * 5.0f) * Math.min(1.0f, sec * 5.0f) * Math.min(1.0f, (2.2f - sec) * 3.0f);
                    matrices.pushPose();
                    matrices.translate(Math.cos(a) * (double)r, (double)(b[2] * (1.0f - p)), Math.sin(a) * (double)r);
                    KillEffect.cube(glow, matrices.last().pose(), b[5] * (1.0f - 0.5f * p), KillEffect.argb(fade * 0.8f, KillEffect.lighten(fx.color, 0.2f + 0.6f * p)));
                    matrices.popPose();
                }
            }
        }
        if (sec > 2.35f) {
            k = KillEffect.clamp((sec - 2.35f) / 0.4f);
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            float r = 0.3f + 3.2f * KillEffect.easeOut(k);
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)look);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0f));
            Matrix4f m = matrices.last().pose();
            KillEffect.annulus(glow, m, 0.0f, r - 0.35f, r, KillEffect.argb(0.0f, fx.color), KillEffect.argb(1.0f - k, KillEffect.lighten(fx.color, 0.6f)));
            KillEffect.annulus(glow, m, 0.0f, 0.0f, 0.2f + 1.5f * (1.0f - k), KillEffect.argb(1.0f - k, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
            matrices.popPose();
        }
        matrices.popPose();
    }

    private static void meteor(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        float fall = 0.13f;
        float sx = 5.0f;
        float sy = 13.0f;
        float sz = -4.0f;
        if (sec < fall) {
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            for (int i = 12; i >= 1; --i) {
                float k = Math.max(0.0f, sec - (float)i * 0.006f) / fall;
                float f = (float)i / 12.0f;
                matrices.pushPose();
                matrices.translate(sx * (1.0f - k), 0.5f + sy * (1.0f - k), sz * (1.0f - k));
                KillEffect.cube(glow, matrices.last().pose(), 0.55f * (1.0f - f * 0.7f), KillEffect.argb(0.75f * (1.0f - f), KillEffect.blend(16769136, 16723984, f)));
                matrices.popPose();
            }
            float k = sec / fall;
            matrices.pushPose();
            matrices.translate(sx * (1.0f - k), 0.5f + sy * (1.0f - k), sz * (1.0f - k));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(sec * 500.0f));
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(sec * 340.0f));
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            PoseStack.Pose e = matrices.last();
            KillEffect.ebox(e, vc, -0.45f, -0.45f, -0.45f, 0.45f, 0.45f, 0.45f, -13754856);
            KillEffect.ebox(e, vc, -0.3f, 0.4f, -0.35f, 0.25f, 0.55f, 0.2f, -12834272);
            KillEffect.ebox(e, vc, -0.55f, -0.2f, -0.1f, -0.4f, 0.25f, 0.3f, -14411758);
            KillEffect.ebox(e, vc, 0.1f, -0.55f, -0.3f, 0.4f, -0.4f, 0.1f, -1546722);
            glow = consumers.getBuffer(RenderTypes.lightning());
            KillEffect.cube(glow, matrices.last().pose(), 0.62f, KillEffect.argb(0.55f, 16742944));
            matrices.popPose();
            return;
        }
        float t = sec - fall;
        KillEffect.shockwave(matrices, consumers, fx, t * 1000.0f);
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float heat = 1.0f - KillEffect.clamp(t / 1.9f);
        KillEffect.annulus(glow, matrices.last().pose(), 0.04f, 0.0f, 1.7f, KillEffect.argb(0.8f * heat, 16747050), KillEffect.argb(0.0f, 16723984));
        if (t < 0.2f) {
            float k = t / 0.2f;
            matrices.pushPose();
            matrices.translate(0.0f, 0.6f, 0.0f);
            KillEffect.cube(glow, matrices.last().pose(), 0.4f + 0.5f * KillEffect.easeOut(k), KillEffect.argb(0.6f * (1.0f - k) * (1.0f - k), 16760912));
            matrices.popPose();
        }
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        for (float[] b : fx.bits) {
            float size = b[6] * (t > 1.4f ? Math.max(0.0f, 1.0f - (t - 1.4f) / 0.6f) : 1.0f);
            if (!(size > 0.01f)) continue;
            int col = b[7] < 0.3f ? -1546722 : (b[7] < 0.65f ? -12965342 : -10858424);
            KillEffect.flyingBox(matrices, vc, b, t, 18.0f, size, col);
        }
    }

    private static void grave(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        VertexConsumer vc;
        float shake;
        float rise = sec < 0.15f ? KillEffect.easeOut(sec / 0.15f) : (sec > 3.3f ? 1.0f - KillEffect.easeIn((sec - 3.3f) / 0.6f) : 1.0f);
        float f = shake = sec < 0.25f ? (float)Math.sin(sec * 90.0f) * 0.04f * (1.0f - sec / 0.25f) : 0.0f;
        if (sec > 0.1f && sec < 2.5f) {
            KillEffect.soul(matrices, consumers, fx, (sec - 0.1f) / 2.4f, look);
        }
        if (sec < 1.6f) {
            vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            for (float[] b : fx.bits) {
                float size = b[6] * (sec > 1.0f ? Math.max(0.0f, 1.0f - (sec - 1.0f) / 0.6f) : 1.0f);
                if (!(size > 0.01f)) continue;
                int col = b[7] < 0.2f ? -10581446 : (b[7] < 0.6f ? -9745874 : -11651808);
                KillEffect.flyingBox(matrices, vc, b, sec, 16.0f, size, col);
            }
        }
        matrices.pushPose();
        matrices.translate(shake, -1.35f * (1.0f - rise), 0.0f);
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        PoseStack.Pose e = matrices.last();
        int stone = -6513504;
        KillEffect.ebox(e, vc, -0.55f, 0.0f, -0.32f, 0.55f, 0.16f, 0.32f, -9539984);
        KillEffect.ebox(e, vc, -0.4f, 0.16f, -0.11f, 0.4f, 1.12f, 0.11f, stone);
        KillEffect.ebox(e, vc, -0.33f, 1.12f, -0.11f, 0.33f, 1.22f, 0.11f, stone);
        KillEffect.ebox(e, vc, -0.2f, 1.22f, -0.11f, 0.2f, 1.28f, 0.11f, stone);
        KillEffect.ebox(e, vc, -0.41f, 0.16f, -0.125f, -0.16f, 0.3f, 0.0f, -10716618);
        KillEffect.ebox(e, vc, 0.18f, 0.16f, -0.125f, 0.41f, 0.22f, 0.0f, -11572434);
        KillEffect.ebox(e, vc, -0.21f, 1.24f, -0.08f, 0.02f, 1.3f, 0.08f, -10716618);
        Font font = Minecraft.getInstance().font;
        matrices.pushPose();
        matrices.translate(0.0f, 0.9f, -0.113f);
        float s = 0.014f;
        matrices.scale(-s, -s, -s);
        KillEffect.engrave(font, matrices, consumers, (Component)Component.literal((String)"R.I.P").withStyle(ChatFormatting.BOLD), 0x303034);
        matrices.translate(0.0f, 14.0f, 0.0f);
        MutableComponent name = Component.literal((String)fx.name);
        float fit = Math.min(0.62f, 48.0f / (float)Math.max(1, font.width((FormattedText)name)));
        matrices.scale(fit, fit, fit);
        KillEffect.engrave(font, matrices, consumers, (Component)name, 0x2A2A2E);
        matrices.popPose();
        matrices.popPose();
    }

    private static void flyingBox(PoseStack matrices, VertexConsumer vc, float[] b, float sec, float gravity, float size, int col) {
        float land = KillEffect.landTime(b[1], b[4], gravity);
        float ft = Math.min(sec, land);
        float px = b[0] + b[3] * ft * 0.6f;
        float pz = b[2] + b[5] * ft * 0.6f;
        float py = Math.max(0.0f, b[1] + b[4] * ft - 0.5f * gravity * ft * ft);
        matrices.pushPose();
        matrices.translate(px, py + size / 2.0f, pz);
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(b[8] * ft));
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(b[8] * 0.7f * ft));
        float h = size / 2.0f;
        KillEffect.ebox(matrices.last(), vc, -h, -h, -h, h, h, h, col);
        matrices.popPose();
    }

    private static void engrave(Font font, PoseStack matrices, MultiBufferSource consumers, Component text, int rgb) {
        font.drawInBatch(text, (float)(-font.width((FormattedText)text)) / 2.0f, 0.0f, 0xFF000000 | rgb, false, matrices.last().pose(), consumers, Font.DisplayMode.POLYGON_OFFSET, 0, 0xF000F0);
    }

    private static float faceYaw(Quaternionf look) {
        Vector3f forward = new Vector3f(0.0f, 0.0f, -1.0f).rotate((Quaternionfc)look);
        return (float)Math.toDegrees(Math.atan2(forward.x, forward.z));
    }

    private static void snap(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        if (fx.skin == null || fx.bits == null) {
            return;
        }
        float p = 0.05875f;
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityTranslucent((Identifier)fx.skin.texture()));
        float body = 1.0f - KillEffect.clamp((sec - 0.05f) / 0.5f);
        if (body > 0.01f) {
            KillEffect.figureParts(matrices, vc, fx.skin, 6.0f, KillEffect.argb(body, 0xFFFFFF));
        }
        PoseStack.Pose e = matrices.last();
        for (float[] b : fx.bits) {
            float age = sec - b[5];
            float x = b[0] * p;
            float y = b[1] * p;
            float z = b[2] * p;
            float half = p * 0.5f;
            float alpha = 1.0f - body;
            if (age > 0.0f) {
                float swirl = (float)Math.sin(age * 6.0f + b[9]) * 0.15f;
                x += b[6] * age + swirl;
                y += b[7] * age + 0.4f * age * age;
                z += b[8] * age + swirl * 0.5f;
                alpha *= 1.0f - KillEffect.clamp(age / 1.3f);
                half *= 1.0f - 0.6f * KillEffect.clamp(age / 1.3f);
            }
            if (!(alpha > 0.02f)) continue;
            KillEffect.pixelBox(e, vc, x, y, z, half, b[3], b[4], KillEffect.argb(alpha, 0xFFFFFF));
        }
        matrices.popPose();
    }

    private static void rocket(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float up = 1.1f;
        float top = 10.0f;
        if (sec < up) {
            float tau;
            float ry = top * KillEffect.easeIn(sec / up);
            matrices.pushPose();
            matrices.translate(0.0f, ry, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees((float)Math.sin(sec * 30.0f) * 3.0f * (sec / up)));
            matrices.pushPose();
            matrices.translate(0.0f, 0.95f, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw + sec * 120.0f));
            KillEffect.figure(matrices, consumers, fx.skin, 150.0f);
            matrices.popPose();
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            KillEffect.frustum(matrices.last(), vc, 0.0f, 0.24f, 0.95f, 0.24f, 12, -3657684, -1515312, -12961222);
            KillEffect.frustum(matrices.last(), vc, 0.4f, 0.25f, 0.55f, 0.25f, 12, -856346, 0, 0);
            for (int i = 0; i < 4; ++i) {
                matrices.pushPose();
                matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees((float)(i * 90 + 45)));
                KillEffect.ebox(matrices.last(), vc, 0.2f, 0.0f, -0.03f, 0.45f, 0.35f, 0.03f, -7725542);
                matrices.popPose();
            }
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            for (int i = 0; i < 6; ++i) {
                float flick = 0.8f + 0.4f * (float)Math.abs(Math.sin((double)(sec * 47.0f) + (double)i * 1.7));
                matrices.pushPose();
                matrices.translate(0.0f, -0.12f - (float)i * 0.2f, 0.0f);
                KillEffect.cube(glow, matrices.last().pose(), (0.2f - (float)i * 0.025f) * flick, KillEffect.argb(0.9f * (1.0f - (float)i / 6.0f), KillEffect.blend(0xFFF0A0, 16728080, (float)i / 5.0f)));
                matrices.popPose();
            }
            matrices.popPose();
            VertexConsumer smoke = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
            for (int i = 1; i <= 14 && !((tau = sec - (float)i * 0.06f) < 0.0f); ++i) {
                float py = top * KillEffect.easeIn(tau / up) - 0.4f;
                float h = 0.18f + (float)i * 0.05f;
                KillEffect.ebox(matrices.last(), smoke, -h, py - h, -h, h, py + h, h, KillEffect.argb(0.45f * (1.0f - (float)i / 15.0f), 0xC8C8C8));
            }
            if (sec < 0.5f) {
                float k = sec / 0.5f;
                float r = 0.4f + 2.2f * KillEffect.easeOut(k);
                glow = consumers.getBuffer(RenderTypes.lightning());
                KillEffect.annulus(glow, matrices.last().pose(), 0.04f, r - 0.4f, r, KillEffect.argb(0.0f, 0xFFFFFF), KillEffect.argb(0.6f * (1.0f - k), 16767136));
            }
            return;
        }
        float t = sec - up;
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        matrices.pushPose();
        matrices.translate(0.0f, top + 1.4f, 0.0f);
        if (t < 0.2f) {
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)look);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0f));
            float k = t / 0.2f;
            KillEffect.annulus(glow, matrices.last().pose(), 0.0f, 0.0f, 0.5f + 2.0f * k, KillEffect.argb(1.0f - k, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
            matrices.popPose();
        }
        float fade = 1.0f - KillEffect.clamp(t / 1.3f);
        for (float[] b : fx.bits) {
            int col = b[4] < 0.45f ? fx.color : (b[4] < 0.75f ? KillEffect.lighten(fx.color, 0.6f) : 16770720);
            for (int k = 0; k < 3; ++k) {
                float tt = Math.max(0.0f, t - (float)k * 0.05f);
                float d = b[3] * (1.0f - (float)Math.exp(-tt * 3.0f));
                matrices.pushPose();
                matrices.translate(b[0] * d, b[1] * d - 1.2f * tt * tt, b[2] * d);
                KillEffect.cube(glow, matrices.last().pose(), 0.07f * (1.0f - (float)k * 0.3f), KillEffect.argb(fade * (1.0f - (float)k * 0.3f), col));
                matrices.popPose();
            }
        }
        matrices.popPose();
    }

    private static void anvil(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float ay;
        float hit = 0.14f;
        float sink = sec > 2.0f ? 1.4f * KillEffect.easeIn((sec - 2.0f) / 0.5f) : 0.0f;
        matrices.pushPose();
        matrices.translate(0.0f, -sink, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        if (sec < hit) {
            KillEffect.figure(matrices, consumers, fx.skin, 160.0f);
        } else {
            matrices.pushPose();
            matrices.scale(1.45f, 0.11f, 1.45f);
            KillEffect.figure(matrices, consumers, fx.skin, 85.0f);
            matrices.popPose();
        }
        if (sec < hit) {
            float k = sec / hit;
            ay = 0.2f + 9.0f * (1.0f - k * k);
        } else {
            float b = (sec - hit) / 0.28f;
            ay = 0.2f + (b < 1.0f ? 0.35f * (float)Math.sin(Math.PI * (double)b) : 0.0f);
        }
        matrices.pushPose();
        matrices.translate(0.0f, ay, 0.0f);
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        PoseStack.Pose e = matrices.last();
        KillEffect.ebox(e, vc, -0.4f, 0.0f, -0.3f, 0.4f, 0.22f, 0.3f, -12698046);
        KillEffect.ebox(e, vc, -0.2f, 0.22f, -0.18f, 0.2f, 0.5f, 0.18f, -13224390);
        KillEffect.ebox(e, vc, -0.5f, 0.5f, -0.32f, 0.5f, 0.85f, 0.32f, -11513770);
        matrices.popPose();
        matrices.popPose();
        matrices.pushPose();
        matrices.translate(0.0f, -sink, 0.0f);
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        if (sec > hit && sec < hit + 0.5f) {
            float k = (sec - hit) / 0.5f;
            float r = 0.5f + 2.0f * KillEffect.easeOut(k);
            KillEffect.annulus(glow, matrices.last().pose(), 0.04f, r - 0.35f, r, KillEffect.argb(0.0f, 0xFFFFFF), KillEffect.argb(0.7f * (1.0f - k), 0xFFFFFF));
        }
        if (sec > hit) {
            float a = KillEffect.clamp((sec - hit) / 0.15f) * (sec > 1.9f ? 1.0f - KillEffect.clamp((sec - 1.9f) / 0.3f) : 1.0f);
            for (int i = 0; i < 4; ++i) {
                double ang = (double)(sec * 5.0f) + (double)i * Math.PI / 2.0;
                matrices.pushPose();
                matrices.translate(Math.cos(ang) * 0.6, (double)(ay + 1.15f) + (double)0.06f * Math.sin(sec * 9.0f + (float)i), Math.sin(ang) * 0.6);
                matrices.mulPose((Quaternionfc)look);
                KillEffect.star(glow, matrices.last().pose(), 0.2f, KillEffect.argb(a, i % 2 == 0 ? 16769088 : KillEffect.lighten(fx.color, 0.3f)));
                matrices.popPose();
            }
        }
        matrices.popPose();
    }

    private static void tornado(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        float grow = KillEffect.easeOut(KillEffect.clamp(sec / 0.15f)) * (sec > 2.4f ? 1.0f - KillEffect.easeIn(KillEffect.clamp((sec - 2.4f) / 0.45f)) : 1.0f);
        float height = 7.0f * grow;
        if (sec < 2.6f) {
            float lift = KillEffect.clamp(sec / 2.0f);
            float y = 6.0f * (float)Math.pow(lift, 1.4);
            float r = Math.min(1.0f, sec / 0.3f) * (KillEffect.funnel(y) + 0.25f);
            double ang = sec * 8.0f;
            float s = 1.0f;
            if (sec > 2.0f) {
                float k = (sec - 2.0f) / 0.6f;
                r += 10.0f * k;
                y += 4.0f * k;
                s = 1.0f - k;
            }
            Vector3f off = KillEffect.twist(sec, y, height);
            matrices.pushPose();
            matrices.translate((double)off.x + Math.cos(ang) * (double)r, (double)y, (double)off.z + Math.sin(ang) * (double)r);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(sec * 300.0f));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(sec * 260.0f));
            matrices.scale(s, s, s);
            matrices.translate(0.0f, -0.94f, 0.0f);
            KillEffect.figure(matrices, consumers, fx.skin, 120.0f);
            matrices.popPose();
        }
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        for (float[] b : fx.bits) {
            float y = (b[1] + sec * 0.3f) % 1.0f * height;
            double ang = b[0] + sec * b[2] * 5.0f;
            float r = KillEffect.funnel(y) + 0.2f;
            Vector3f off = KillEffect.twist(sec, y, height);
            float h = b[3] * grow / 2.0f;
            int col = b[4] < 0.3f ? -10581446 : (b[4] < 0.7f ? -9745874 : -8750470);
            matrices.pushPose();
            matrices.translate((double)off.x + Math.cos(ang) * (double)r, (double)y, (double)off.z + Math.sin(ang) * (double)r);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(sec * 400.0f + b[0] * 50.0f));
            KillEffect.ebox(matrices.last(), vc, -h, -h, -h, h, h, h, col);
            matrices.popPose();
        }
        if (height > 0.05f) {
            VertexConsumer air = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
            int bands = 14;
            int grey = KillEffect.blend(13160150, fx.color, 0.25f);
            for (int j = 0; j < bands; ++j) {
                float y0 = (float)j * height / (float)bands;
                float y1 = y0 + height / (float)bands * 0.8f;
                Vector3f off = KillEffect.twist(sec, (y0 + y1) / 2.0f, height);
                matrices.pushPose();
                matrices.translate(off.x, 0.0f, off.z);
                matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(sec * 600.0f + (float)(j * 25)));
                KillEffect.frustum(matrices.last(), air, y0, KillEffect.funnel(y0), y1, KillEffect.funnel(y1), 16, KillEffect.argb(0.16f + 0.08f * (float)(j % 2), grey), 0, 0);
                KillEffect.frustum(matrices.last(), air, y0, KillEffect.funnel(y0) * 0.7f, y1, KillEffect.funnel(y1) * 0.7f, 16, KillEffect.argb(0.12f, KillEffect.lighten(grey, 0.5f)), 0, 0);
                matrices.popPose();
            }
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            KillEffect.annulus(glow, matrices.last().pose(), 0.04f, 0.0f, 2.0f, KillEffect.argb(0.45f * grow, fx.color), KillEffect.argb(0.0f, fx.color));
        }
    }

    private static float funnel(float y) {
        return 0.35f + 0.28f * y;
    }

    private static Vector3f twist(float sec, float y, float height) {
        float k = 0.25f * y / Math.max(1.0f, height);
        return new Vector3f((float)Math.sin((double)sec * 2.5 + (double)y * 0.6) * k, 0.0f, (float)Math.cos((double)sec * 2.1 + (double)y * 0.5) * k);
    }

    private static void freeze(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float crack = 1.15f;
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        if (sec < crack) {
            float form = KillEffect.easeOut(KillEffect.clamp(sec / 0.12f));
            float shiver = sec > 0.85f ? (float)Math.sin(sec * 80.0f) * 0.025f : 0.0f;
            matrices.translate(shiver, 0.0f, 0.0f);
            KillEffect.figure(matrices, consumers, fx.skin, 35.0f, -6502160);
            VertexConsumer ice = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
            PoseStack.Pose e = matrices.last();
            float h = 2.05f * form;
            KillEffect.ebox(e, ice, -0.5f, 0.0f, -0.38f, 0.5f, h, 0.38f, KillEffect.argb(0.42f, 11065599));
            int edge = KillEffect.argb(0.75f, 0xE6F6FF);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    float ex = (float)sx * 0.49f;
                    float ez = (float)sz * 0.37f;
                    KillEffect.ebox(e, ice, ex - 0.03f, 0.0f, ez - 0.03f, ex + 0.03f, h, ez + 0.03f, edge);
                }
            }
            KillEffect.ebox(e, ice, -0.52f, h - 0.04f, -0.4f, 0.52f, h + 0.02f, 0.4f, edge);
            float g = sec * 1.6f % 1.0f;
            float gy = g * h;
            KillEffect.ebox(e, ice, -0.5f, gy, -0.4f, 0.5f, Math.min(h, gy + 0.12f), -0.385f, KillEffect.argb(0.5f * (1.0f - g), 0xFFFFFF));
        } else {
            float t = sec - crack;
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            for (float[] b : fx.bits) {
                float size = b[6] * (t > 0.8f ? Math.max(0.0f, 1.0f - (t - 0.8f) / 0.45f) : 1.0f);
                if (!(size > 0.01f)) continue;
                int col = b[7] < 0.3f ? -1 : (b[7] < 0.7f ? -3281921 : -7419664);
                KillEffect.flyingBox(matrices, vc, b, t, 18.0f, size, col);
            }
            if (t < 0.3f) {
                float k = t / 0.3f;
                VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
                KillEffect.annulus(glow, matrices.last().pose(), 0.04f, 0.0f, 0.6f + 2.2f * KillEffect.easeOut(k), KillEffect.argb(0.8f * (1.0f - k), 0xE6F6FF), KillEffect.argb(0.0f, fx.color));
                matrices.pushPose();
                matrices.translate(0.0f, 1.0f, 0.0f);
                matrices.mulPose((Quaternionfc)look);
                matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0f));
                KillEffect.annulus(glow, matrices.last().pose(), 0.0f, 0.0f, 0.5f + 1.2f * k, KillEffect.argb(1.0f - k, 0xFFFFFF), KillEffect.argb(0.0f, 11065599));
                matrices.popPose();
            }
        }
        matrices.popPose();
    }

    // ---- 2.0.63: six more kill animations ----

    /** Firework Show: three rockets shoot up and burst into rays of light. */
    private static void fireworks(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        int[] cols = {fx.color, KillEffect.lighten(fx.color, 0.55f), 0xFFD36B};
        for (int k = 0; k < 3; ++k) {
            float start = k * 0.28f;
            float t = sec - start;
            if (t <= 0.0f) continue;
            float bx = (k - 1) * 1.4f;
            float bz = (k == 1 ? -0.4f : 0.3f);
            float top = 5.5f + k % 2 * 1.5f;
            float up = 0.55f;
            int c = cols[k];
            if (t < up) {
                float y = top * KillEffect.easeOut(t / up);
                KillEffect.glowLine(glow, m, bx * (y / top), Math.max(0.0f, y - 1.4f), bz * (y / top), bx * (y / top), y, bz * (y / top), 0.05f, KillEffect.argb(0.9f, 0xFFF2C0));
                continue;
            }
            float b = t - up;
            float life = 1.3f;
            if (b > life) continue;
            float r = 2.6f * KillEffect.easeOut(b / 0.6f);
            float fade = 1.0f - b / life;
            fade *= fade;
            for (int i = 0; i < 26; ++i) {
                double phi = Math.acos(1.0 - 2.0 * (i + 0.5) / 26.0);
                double th = Math.PI * (1.0 + Math.sqrt(5.0)) * i + k;
                float dx = (float)(Math.sin(phi) * Math.cos(th));
                float dy = (float)Math.cos(phi);
                float dz = (float)(Math.sin(phi) * Math.sin(th));
                float drop = b * b * 1.2f;
                float inner = r * 0.55f;
                KillEffect.glowLine(glow, m, bx + dx * inner, top + dy * inner - drop, bz + dz * inner, bx + dx * r, top + dy * r - drop, bz + dz * r, 0.035f, KillEffect.argb(fade, c));
            }
            if (b < 0.18f) {
                matrices.pushPose();
                matrices.translate(bx, top, bz);
                KillEffect.cube(glow, matrices.last().pose(), 0.35f * (1.0f - b / 0.18f), KillEffect.argb(1.0f - b / 0.18f, 0xFFFFFF));
                matrices.popPose();
            }
        }
    }

    /** Star Nova: a bright star opens on the ground, spins and throws rings. */
    private static void nova(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float t = sec / 2.2f;
        float open = KillEffect.easeOutBack(sec / 0.45f);
        float fade = t < 0.55f ? 1.0f : 1.0f - (t - 0.55f) / 0.45f;
        matrices.pushPose();
        matrices.translate(0.0f, 0.05f, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(sec * 70.0f));
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0f));
        Matrix4f m = matrices.last().pose();
        KillEffect.star(glow, m, 3.2f * open, KillEffect.argb(0.35f * fade, fx.color));
        KillEffect.star(glow, m, 2.0f * open, KillEffect.argb(0.6f * fade, KillEffect.lighten(fx.color, 0.4f)));
        KillEffect.star(glow, m, 0.9f * open, KillEffect.argb(0.9f * fade, 0xFFFFFF));
        matrices.popPose();
        Matrix4f g = matrices.last().pose();
        for (int ring = 0; ring < 3; ++ring) {
            float rt = (sec - 0.2f - ring * 0.3f) / 0.9f;
            if (rt <= 0.0f || rt >= 1.0f) continue;
            float rad = 0.5f + 4.5f * KillEffect.easeOut(rt);
            KillEffect.annulus(glow, g, 0.06f + ring * 0.02f, rad - 0.12f, rad, KillEffect.argb(0.0f, fx.color), KillEffect.argb((1.0f - rt) * fade, KillEffect.lighten(fx.color, 0.3f)));
        }
        float beam = 1.0f - sec / 0.6f;
        if (beam > 0.0f) {
            KillEffect.tube(glow, g, 0.25f + 0.3f * (1.0f - beam), 12.0f, KillEffect.argb(beam, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    /** Angel Halo: the player's ghost rises with a glowing halo, feathers drift down. */
    private static void halo(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float t = sec / 3.0f;
        float rise = KillEffect.easeInOut(KillEffect.clamp((sec - 0.3f) / 2.2f)) * 3.2f;
        float fade = t < 0.7f ? 1.0f : 1.0f - (t - 0.7f) / 0.3f;
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        matrices.pushPose();
        matrices.translate(0.0f, rise, 0.0f);
        KillEffect.figure(matrices, consumers, fx.skin, 70.0f * KillEffect.clamp(sec / 0.6f), KillEffect.argb(0.55f * fade, 0xFFFFFF));
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        float hr = 0.34f + 0.04f * (float)Math.sin(sec * 6.0f);
        KillEffect.annulus(glow, m, 2.25f, hr - 0.06f, hr + 0.06f, KillEffect.argb(fade, 0xFFE9A0), KillEffect.argb(fade, 0xFFE9A0));
        KillEffect.annulus(glow, m, 2.25f, hr + 0.06f, hr + 0.28f, KillEffect.argb(0.5f * fade, 0xFFE9A0), KillEffect.argb(0.0f, 0xFFE9A0));
        // wings: two fans of light behind the back
        for (int side = -1; side <= 1; side += 2) {
            float flap = 25.0f * (float)Math.sin(sec * 7.0f);
            for (int f = 0; f < 6; ++f) {
                double a = Math.toRadians(20.0 + f * 18.0 + flap);
                float len = 0.9f + 0.18f * (5 - f);
                float x2 = side * (float)Math.cos(a) * len;
                float y2 = 1.35f + (float)Math.sin(a) * len * 0.8f;
                KillEffect.glowLine(glow, m, side * 0.12f, 1.4f, 0.2f, x2, y2, 0.35f, 0.05f, KillEffect.argb(0.65f * fade, KillEffect.lighten(fx.color, 0.6f)));
            }
        }
        matrices.popPose();
        // a column of soft light under it
        Matrix4f base = matrices.last().pose();
        VertexConsumer glow2 = consumers.getBuffer(RenderTypes.lightning());
        KillEffect.tube(glow2, base, 0.7f, rise + 2.4f, KillEffect.argb(0.25f * fade, 0xFFF4C8), KillEffect.argb(0.0f, 0xFFF4C8));
        // feathers drifting down
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
        for (float[] b : fx.bits) {
            float ft = sec - b[3];
            if (ft <= 0.0f) continue;
            float y = b[1] + rise - ft * 0.7f;
            if (y < 0.05f) continue;
            matrices.pushPose();
            matrices.translate(b[0] + (float)Math.sin(ft * 3.0f + b[4]) * 0.35f, y, b[2]);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees((float)Math.sin(ft * 4.0f + b[4]) * 40.0f));
            KillEffect.ebox(matrices.last(), vc, -0.03f, -0.12f, -0.01f, 0.03f, 0.12f, 0.01f, KillEffect.argb(fade, 0xFFFFFF));
            matrices.popPose();
        }
        matrices.popPose();
    }

    /** Soul Vortex: lights spin up around the spot in a tightening spiral and shoot into the sky. */
    private static void vortex(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float t = sec / 2.6f;
        float fade = t < 0.75f ? 1.0f : 1.0f - (t - 0.75f) / 0.25f;
        float launch = Math.max(0.0f, sec - 1.6f);
        for (int arm = 0; arm < 3; ++arm) {
            for (int i = 0; i < 18; ++i) {
                float u = i / 18.0f;
                float y = u * 3.2f + launch * launch * 14.0f * u;
                float r = (1.8f - u * 1.4f) * (1.0f - KillEffect.clamp(launch * 1.5f) * 0.7f);
                double a = sec * 6.0 + u * 9.0 + arm * Math.PI * 2.0 / 3.0;
                float x = (float)Math.cos(a) * r;
                float z = (float)Math.sin(a) * r;
                float grow = KillEffect.clamp(sec * 2.5f - u);
                if (grow <= 0.0f) continue;
                matrices.pushPose();
                matrices.translate(x, y, z);
                Matrix4f m = matrices.last().pose();
                int c = arm == 0 ? fx.color : KillEffect.lighten(fx.color, 0.35f * arm);
                KillEffect.cube(glow, m, 0.09f * grow * (1.0f - u * 0.5f), KillEffect.argb(fade, c));
                KillEffect.cube(glow, m, 0.15f * grow * (1.0f - u * 0.5f), KillEffect.argb(0.12f * fade, c));
                matrices.popPose();
            }
        }
        Matrix4f g = matrices.last().pose();
        KillEffect.annulus(glow, g, 0.04f, 0.0f, 2.0f, KillEffect.argb(0.35f * fade, fx.color), KillEffect.argb(0.0f, fx.color));
        if (launch > 0.0f && launch < 0.5f) {
            KillEffect.tube(glow, g, 0.35f, 20.0f, KillEffect.argb(1.0f - launch * 2.0f, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    /** Light Cage: bars of light slam down around the player, hold, then burst outward. */
    private static void cage(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        int bars = 10;
        float burst = Math.max(0.0f, sec - 1.5f);
        float fade = burst <= 0.0f ? 1.0f : Math.max(0.0f, 1.0f - burst / 0.9f);
        for (int i = 0; i < bars; ++i) {
            float drop = KillEffect.clamp((sec - i * 0.06f) / 0.25f);
            if (drop <= 0.0f) continue;
            double a = Math.PI * 2.0 * i / bars + sec * 0.4;
            float r = 1.1f + burst * burst * 9.0f;
            float x = (float)Math.cos(a) * r;
            float z = (float)Math.sin(a) * r;
            float top = 2.6f;
            float bottom = top - 2.6f * KillEffect.easeOut(drop) + burst * 2.0f;
            float tilt = burst * 1.5f;
            KillEffect.glowLine(glow, m, x, top + burst, z, x * (1.0f + tilt * 0.2f), bottom, z * (1.0f + tilt * 0.2f), 0.035f, KillEffect.argb(fade, KillEffect.lighten(fx.color, 0.3f)));
            KillEffect.glowLine(glow, m, x, top + burst, z, x * (1.0f + tilt * 0.2f), bottom, z * (1.0f + tilt * 0.2f), 0.1f, KillEffect.argb(0.12f * fade, fx.color));
        }
        if (sec > 0.6f) {
            float ring = 1.1f + burst * burst * 9.0f;
            KillEffect.annulus(glow, m, 2.6f + burst, ring - 0.08f, ring + 0.08f, KillEffect.argb(fade, fx.color), KillEffect.argb(fade, fx.color));
            KillEffect.annulus(glow, m, 0.05f, ring - 0.08f, ring + 0.08f, KillEffect.argb(fade, fx.color), KillEffect.argb(fade, fx.color));
        }
        if (sec > 0.6f && burst <= 0.0f) {
            float pulse = 0.5f + 0.5f * (float)Math.sin(sec * 18.0f);
            KillEffect.annulus(glow, m, 0.06f, 0.0f, 1.1f, KillEffect.argb(0.35f * pulse, fx.color), KillEffect.argb(0.1f, fx.color));
        }
        float flash = 1.0f - burst / 0.25f;
        if (burst > 0.0f && flash > 0.0f) {
            KillEffect.annulus(glow, m, 1.2f, 0.0f, 3.0f, KillEffect.argb(flash, 0xFFFFFF), KillEffect.argb(0.0f, fx.color));
        }
    }

    /** Heart Burst: a big glowing heart pops up, beats twice and breaks into small hearts. */
    private static void heart(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        float pop = KillEffect.easeOutBack(sec / 0.35f);
        float beat = sec < 1.3f ? 1.0f + 0.12f * (float)Math.max(0.0, Math.sin(sec * 9.0)) : 1.0f;
        float brk = Math.max(0.0f, sec - 1.4f);
        matrices.pushPose();
        matrices.translate(0.0f, 1.6f + sec * 0.3f, 0.0f);
        matrices.mulPose((Quaternionfc)look);
        if (brk <= 0.0f) {
            float s = pop * beat;
            KillEffect.heartShape(glow, matrices.last().pose(), 1.3f * s, KillEffect.argb(0.18f, fx.color));
            KillEffect.heartShape(glow, matrices.last().pose(), 0.95f * s, KillEffect.argb(0.55f, fx.color));
            KillEffect.heartShape(glow, matrices.last().pose(), 0.45f * s, KillEffect.argb(0.6f, KillEffect.lighten(fx.color, 0.7f)));
        } else {
            float fade = Math.max(0.0f, 1.0f - brk / 1.1f);
            for (int i = 0; i < 12; ++i) {
                double a = Math.PI * 2.0 * i / 12.0;
                float d = 2.4f * KillEffect.easeOut(brk / 0.8f);
                matrices.pushPose();
                matrices.translate((float)Math.cos(a) * d, (float)Math.sin(a) * d - brk * brk * 1.5f, 0.0f);
                matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees((float)(brk * 200.0f * (i % 2 == 0 ? 1 : -1))));
                KillEffect.heartShape(glow, matrices.last().pose(), 0.3f, KillEffect.argb(fade, i % 3 == 0 ? KillEffect.lighten(fx.color, 0.5f) : fx.color));
                matrices.popPose();
            }
            if (brk < 0.2f) {
                KillEffect.heartShape(glow, matrices.last().pose(), 1.3f + brk * 3.0f, KillEffect.argb(1.0f - brk / 0.2f, 0xFFFFFF));
            }
        }
        matrices.popPose();
    }

    /** A flat heart (facing +Z) made of a fan of triangles, size = half width. */
    private static void heartShape(VertexConsumer b, Matrix4f m, float s, int c) {
        int n = 40;
        float px = 0.0f;
        float py = 0.0f;
        for (int i = 0; i <= n; ++i) {
            double t = Math.PI * 2.0 * i / n;
            float x = (float)(16.0 * Math.pow(Math.sin(t), 3)) / 16.0f * s;
            float y = (float)(13.0 * Math.cos(t) - 5.0 * Math.cos(2 * t) - 2.0 * Math.cos(3 * t) - Math.cos(4 * t)) / 16.0f * s;
            if (i > 0) {
                KillEffect.quad(b, m, 0.0f, 0.0f, 0.0f, c, px, py, 0.0f, c, x, y, 0.0f, c, x, y, 0.0f, c);
                KillEffect.quad(b, m, 0.0f, 0.0f, 0.0f, c, x, y, 0.0f, c, px, py, 0.0f, c, px, py, 0.0f, c);
            }
            px = x;
            py = y;
        }
    }

    private static void star(VertexConsumer b, Matrix4f m, float r, int c) {
        float ri = r * 0.45f;
        for (int i = 0; i < 5; ++i) {
            double tip = -1.5707963267948966 + (double)i * Math.PI * 2.0 / 5.0;
            double a0 = tip - 0.6283185307179586;
            double a1 = tip + 0.6283185307179586;
            KillEffect.quad(b, m, 0.0f, 0.0f, 0.0f, c, (float)Math.cos(a0) * ri, (float)(-Math.sin(a0)) * ri, 0.0f, c, (float)Math.cos(tip) * r, (float)(-Math.sin(tip)) * r, 0.0f, c, (float)Math.cos(a1) * ri, (float)(-Math.sin(a1)) * ri, 0.0f, c);
        }
    }

    private static void glowLine(VertexConsumer b, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float w, int c) {
        KillEffect.quad(b, m, ax, ay - w, az, c, bx, by - w, bz, c, bx, by + w, bz, c, ax, ay + w, az, c);
        KillEffect.quad(b, m, ax - w, ay, az - w, c, bx - w, by, bz - w, c, bx + w, by, bz + w, c, ax + w, ay, az + w, c);
    }

    private static float easeOutBack(float t) {
        float k = KillEffect.clamp(t) - 1.0f;
        float c = 1.9f;
        return 1.0f + (c + 1.0f) * k * k * k + c * k * k;
    }

    private static float easeInOut(float t) {
        float k = KillEffect.clamp(t);
        return k * k * (3.0f - 2.0f * k);
    }

    static void model(PoseStack matrices, MultiBufferSource consumers, String name, String part, float size, int tint) {
        VoxModels.Part p;
        VoxModels.Model m = VoxModels.get(name);
        VoxModels.Part part2 = p = m == null ? null : m.part(part);
        if (p == null || size < 5.0E-4f) {
            return;
        }
        PoseStack.Pose e = matrices.last();
        if (p.solid().length > 0) {
            VoxModels.quads(e, consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)m.texture())), p.solid(), size, tint, 0xF000F0);
        }
        if (p.glow().length > 0) {
            VoxModels.glow(e, consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)m.texture())), p.glow(), size, tint);
        }
    }

    static void lightSpot(PoseStack matrices, MultiBufferSource consumers, Quaternionf look, float x, float y, float z, float half, int color) {
        matrices.pushPose();
        matrices.translate(x, y, z);
        matrices.mulPose((Quaternionfc)matrices.last().pose().getNormalizedRotation(new Quaternionf()).invert());
        matrices.mulPose((Quaternionfc)look);
        VoxModels.spot(matrices.last(), consumers.getBuffer(RenderTypes.dragonRays()), half, color);
        matrices.popPose();
    }

    private static void dragon(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec) {
        float y;
        float bite = 0.62f;
        float down = 1.45f;
        float heat = Math.min(1.0f, sec / 0.25f) * (1.0f - KillEffect.clamp((sec - 1.7f) / 0.7f));
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f ground = matrices.last().pose();
        KillEffect.annulus(glow, ground, 0.03f, 0.0f, 1.5f, KillEffect.argb(0.75f * heat, 16756800), KillEffect.argb(0.45f * heat, 16726544));
        KillEffect.annulus(glow, ground, 0.03f, 1.5f, 2.3f, KillEffect.argb(0.45f * heat, 16726544), KillEffect.argb(0.0f, 16726544));
        if (sec > bite && sec < bite + 0.4f) {
            float k = (sec - bite) / 0.4f;
            float r = 0.8f + 3.2f * KillEffect.easeOut(k);
            KillEffect.annulus(glow, ground, 0.05f, r - 0.5f, r, KillEffect.argb(0.0f, 16765056), KillEffect.argb(0.9f * (1.0f - k), 16765056));
        }
        if (sec < bite) {
            matrices.pushPose();
            float lift = KillEffect.easeOut((sec - 0.28f) / 0.3f) * 0.45f;
            matrices.translate(0.0f, lift, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
            KillEffect.figure(matrices, consumers, fx.skin, 15.0f + 120.0f * KillEffect.clamp((sec - 0.25f) / 0.25f));
            matrices.popPose();
        }
        y = sec < 0.22f ? -3.4f : (sec < down ? -3.4f + 3.2f * KillEffect.easeOutBack((sec - 0.22f) / 0.3f) : -0.2f - 3.4f * KillEffect.easeIn((sec - down) / 0.4f));
        if (sec > 0.2f && sec < down + 0.42f) {
            float open;
            float f2 = open = sec < bite - 0.1f ? 33.0f * KillEffect.clamp((sec - 0.2f) / 0.2f) : 33.0f * (1.0f - KillEffect.easeIn((sec - bite + 0.1f) / 0.1f));
            if (sec > bite + 0.18f && sec < bite + 0.5f) {
                open = 11.0f * (float)Math.sin((double)((sec - bite - 0.18f) / 0.32f) * Math.PI);
            }
            float shake = sec > bite && sec < down ? (float)Math.sin(sec * 55.0f) * 3.2f * (1.0f - KillEffect.clamp((sec - bite) / 0.7f)) : 0.0f;
            matrices.pushPose();
            matrices.translate(0.0f, y, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw - 62.0f + shake));
            float size = 0.07f;
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(open));
            KillEffect.model(matrices, consumers, "dragon_bite", "upper", size, -1);
            matrices.popPose();
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(-open));
            KillEffect.model(matrices, consumers, "dragon_bite", "lower", size, -1);
            matrices.popPose();
            matrices.popPose();
        }
        if (sec > 0.22f) {
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            for (float[] b : fx.bits) {
                float t = sec - 0.22f;
                float size = b[6] * (t > 1.2f ? Math.max(0.0f, 1.0f - (t - 1.2f) / 0.6f) : 1.0f);
                if (!(size > 0.01f)) continue;
                KillEffect.flyingBox(matrices, vc, b, t, 17.0f, size, b[7] < 0.35f ? -30166 : (b[7] < 0.7f ? -11914204 : -9745874));
            }
        }
    }

    private static void reaper(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float show;
        float hit = 1.12f;
        float leave = 2.45f;
        int violet = 10506495;
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        float fall = KillEffect.clamp((sec - hit - 0.06f) / 0.45f);
        float sink = KillEffect.clamp((sec - 2.0f) / 0.5f);
        if (sink < 1.0f) {
            matrices.pushPose();
            matrices.translate(0.0f, 0.12f * fall - 0.45f * sink, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(-88.0f * KillEffect.easeIn(fall)));
            KillEffect.figure(matrices, consumers, fx.skin, 8.0f + 40.0f * fall, 0xFF000000 | KillEffect.blend(0xFFFFFF, 4864614, fall));
            matrices.popPose();
        }
        if ((show = KillEffect.easeOut(sec / 0.5f) * (1.0f - KillEffect.easeIn((sec - leave) / 0.5f))) > 0.02f) {
            matrices.pushPose();
            matrices.translate(-0.15f, 0.12f + 0.07f * (float)Math.sin(sec * 3.2f) - 1.1f * (1.0f - show), 1.15f);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(180.0f));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(6.0f + 8.0f * KillEffect.clamp((sec - 0.9f) / 0.2f) * (1.0f - KillEffect.clamp((sec - 1.5f) / 0.4f))));
            matrices.scale(0.6f + 0.4f * show, show, 0.6f + 0.4f * show);
            float size = 0.0675f;
            KillEffect.model(matrices, consumers, "reaper", "body", size, -1);
            float wind = KillEffect.easeInOut((sec - 0.5f) / 0.45f);
            float swing = KillEffect.easeInOut((sec - 0.98f) / 0.17f);
            float back = KillEffect.easeInOut((sec - 1.5f) / 0.6f);
            float roll = 14.0f + 34.0f * wind - 128.0f * swing + 80.0f * back;
            matrices.pushPose();
            matrices.translate(9.0f * size, 18.0f * size, 7.5f * size);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(26.0f * swing * (1.0f - back)));
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(roll));
            KillEffect.model(matrices, consumers, "reaper", "scythe", size, -1);
            matrices.popPose();
            for (int i = 0; i < 2; ++i) {
                Vector3f shoulder = new Vector3f(i == 0 ? 5.0f : -4.0f, 22.0f, 2.0f);
                Vector3f to = new Vector3f(0.5f, i == 0 ? 5.0f : -10.0f, 0.5f).rotateZ((float)Math.toRadians(roll)).rotateX((float)Math.toRadians(26.0f * swing * (1.0f - back))).add(9.0f, 18.0f, 7.5f).sub((Vector3fc)shoulder);
                matrices.pushPose();
                matrices.translate(shoulder.x * size, shoulder.y * size, shoulder.z * size);
                matrices.mulPose((Quaternionfc)new Quaternionf().rotationTo((Vector3fc)new Vector3f(0.0f, 1.0f, 0.0f), (Vector3fc)new Vector3f((Vector3fc)to).normalize()));
                matrices.scale(1.0f, to.length() / 16.0f, 1.0f);
                KillEffect.model(matrices, consumers, "reaper", "arm", size, -1);
                matrices.popPose();
            }
            KillEffect.lightSpot(matrices, consumers, look, 0.0f, 31.0f * size, 6.5f * size, 0.5f, KillEffect.argb(0.35f * show, violet));
            matrices.popPose();
        }
        matrices.popPose();
        if (sec > 1.0f && sec < 1.5f) {
            matrices.pushPose();
            matrices.translate(0.0f, 1.15f, 0.0f);
            matrices.mulPose((Quaternionfc)look);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(-22.0f));
            KillEffect.slash(consumers.getBuffer(RenderTypes.lightning()), matrices.last().pose(), KillEffect.clamp((sec - 1.0f) / 0.13f), 1.0f - KillEffect.clamp((sec - 1.15f) / 0.35f), 2.3f, 0.3f, violet);
            matrices.popPose();
        }
        if (sec > hit + 0.25f && sec < leave + 0.3f) {
            float k = KillEffect.clamp((sec - hit - 0.25f) / (leave - hit));
            float fade = Math.min(1.0f, k * 6.0f) * (1.0f - KillEffect.easeIn((k - 0.75f) / 0.25f));
            float sy = 0.5f + 2.1f * KillEffect.easeInOut(k);
            float sx = 0.35f * (float)Math.sin(k * 9.0f) * (1.0f - k);
            KillEffect.lightSpot(matrices, consumers, look, sx, sy, 0.0f, 0.75f, KillEffect.argb(0.6f * fade, violet));
            KillEffect.lightSpot(matrices, consumers, look, sx, sy, 0.0f, 0.3f, KillEffect.argb(fade, 0xF0E0FF));
        }
        float puff = Math.max(1.0f - KillEffect.clamp(sec / 1.1f), KillEffect.clamp((sec - leave + 0.15f) / 0.3f)) * (1.0f - KillEffect.clamp((sec - 2.95f) / 0.35f));
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
        double a0 = Math.toRadians(fx.yaw);
        for (float[] b : fx.bits) {
            float p = (sec * b[3] + b[4]) % 1.0f;
            float s = b[5] * (float)Math.sin((double)p * Math.PI) * (0.35f + 0.95f * puff) * Math.min(1.0f, sec * 5.0f) * (1.0f - KillEffect.clamp((sec - 2.95f) / 0.35f));
            if (!(s > 0.012f)) continue;
            matrices.pushPose();
            matrices.translate(Math.sin(a0) * 1.15 + Math.cos(b[0]) * (double)b[1], (double)(b[2] + p * (0.5f + 1.8f * puff)), Math.cos(a0) * 1.15 + Math.sin(b[0]) * (double)b[1]);
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(b[0] * 57.0f + sec * 90.0f));
            KillEffect.ebox(matrices.last(), vc, -s, -s, -s, s, s, s, b[4] < 0.3f ? -11915405 : (b[4] < 0.65f ? -14411213 : -15528676));
            matrices.popPose();
        }
    }

    private static void blades(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float big = 1.12f;
        int n = 9;
        int tint = 0xFF000000 | KillEffect.lighten(fx.color, 0.4f);
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f ground = matrices.last().pose();
        float on = KillEffect.easeOut(sec / 0.3f) * (1.0f - KillEffect.clamp((sec - 1.9f) / 0.6f));
        KillEffect.annulus(glow, ground, 0.03f, 1.72f * on, 1.82f * on, KillEffect.argb(0.95f * on, KillEffect.lighten(fx.color, 0.5f)), KillEffect.argb(0.95f * on, fx.color));
        KillEffect.annulus(glow, ground, 0.03f, 0.0f, 1.72f * on, KillEffect.argb(0.0f, fx.color), KillEffect.argb(0.35f * on, fx.color));
        for (int i = 0; i < 6; ++i) {
            float a = (float)((double)i * Math.PI / 3.0 + (double)sec * 0.8);
            float b = a + 2.0943952f;
            float r = 1.72f * on;
            KillEffect.glowLine(glow, ground, (float)Math.cos(a) * r, 0.04f, (float)Math.sin(a) * r, (float)Math.cos(b) * r, 0.04f, (float)Math.sin(b) * r, 0.018f, KillEffect.argb(0.7f * on, KillEffect.lighten(fx.color, 0.4f)));
        }
        if (sec > big && sec < big + 0.55f) {
            float k = (sec - big) / 0.55f;
            float r = 0.4f + 4.2f * KillEffect.easeOut(k);
            KillEffect.annulus(glow, ground, 0.05f, r - 0.7f, r, KillEffect.argb(0.0f, fx.color), KillEffect.argb(1.0f - k, KillEffect.lighten(fx.color, 0.5f)));
            KillEffect.wall(glow, ground, r * 0.9f, 0.0f, 0.9f * (1.0f - k), KillEffect.argb(0.6f * (1.0f - k), fx.color), KillEffect.argb(0.0f, fx.color));
        }
        if (sec < big + 0.05f) {
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
            KillEffect.figure(matrices, consumers, fx.skin, 10.0f + 60.0f * KillEffect.clamp((sec - 0.3f) / 0.5f));
            matrices.popPose();
        }
        float gone = KillEffect.clamp((sec - 1.85f) / 0.45f);
        for (int i = 0; i <= n; ++i) {
            boolean last = i == n;
            float land = last ? big : 0.22f + (float)i * 0.075f;
            float t = sec - land;
            if (t < -0.16f || gone >= 1.0f) continue;
            float size = (last ? 5.2f : 2.1f) / 16.0f * (1.0f - KillEffect.easeIn(gone));
            float high = t < 0.0f ? -t / 0.16f * 9.0f : 0.0f;
            float tremble = t > 0.0f && t < 0.3f ? (float)Math.sin(t * 90.0f) * 5.0f * (1.0f - t / 0.3f) : 0.0f;
            matrices.pushPose();
            if (!last) {
                matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees((float)(i * 4 % n) * 360.0f / (float)n));
                matrices.translate(0.0f, 0.0f, 1.25f);
                matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(17.0f + tremble));
            } else {
                matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(KillEffect.faceYaw(look)));
                matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(tremble * 0.4f));
            }
            matrices.translate(0.0f, high + (last ? 13.6f : 13.2f) * size + 1.5f * KillEffect.easeIn(gone), 0.0f);
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(180.0f));
            KillEffect.model(matrices, consumers, "blade_halo", "edge", size, tint);
            KillEffect.model(matrices, consumers, "blade_halo", "core", size, -1);
            matrices.popPose();
            if (!(t >= 0.0f) || !(t < 0.25f)) continue;
            float k = t / 0.25f;
            KillEffect.lightSpot(matrices, consumers, look, last ? 0.0f : (float)Math.sin(Math.toRadians((float)(i * 4 % n) * 360.0f / (float)n)) * 1.25f, 0.15f, last ? 0.0f : (float)Math.cos(Math.toRadians((float)(i * 4 % n) * 360.0f / (float)n)) * 1.25f, (last ? 3.2f : 0.8f) * (0.5f + 0.5f * k), KillEffect.argb(0.9f * (1.0f - k), KillEffect.lighten(fx.color, 0.45f)));
        }
        if (sec > big) {
            float t = sec - big;
            float fade = 1.0f - KillEffect.clamp((t - 0.7f) / 0.8f);
            VertexConsumer sparks = consumers.getBuffer(RenderTypes.lightning());
            for (float[] b : fx.bits) {
                float d = b[3] * (1.0f - (float)Math.exp(-t * 2.2f)) / 2.2f * 2.0f;
                float y = 0.5f + b[1] * d - 1.1f * t * t;
                if (!(fade > 0.02f) || !(y > 0.02f)) continue;
                matrices.pushPose();
                matrices.translate(b[0] * d, y, b[2] * d);
                KillEffect.cube(sparks, matrices.last().pose(), b[4] * fade, KillEffect.argb(0.95f * fade, KillEffect.lighten(fx.color, 0.35f)));
                matrices.popPose();
            }
        }
    }

    private static void slash(VertexConsumer b, Matrix4f m, float grow, float alpha, float half, float thick, int rgb) {
        if (grow <= 0.0f || alpha <= 0.0f) {
            return;
        }
        int seg = 22;
        for (int i = 0; i < seg; ++i) {
            float u0 = (float)i / (float)seg;
            float u1 = (float)(i + 1) / (float)seg;
            if (u0 >= grow) break;
            float x0 = (u0 * 2.0f - 1.0f) * half;
            float x1 = (u1 * 2.0f - 1.0f) * half;
            float w0 = thick * (float)Math.sin((double)u0 * Math.PI) * (0.4f + 0.6f * alpha);
            float w1 = thick * (float)Math.sin((double)u1 * Math.PI) * (0.4f + 0.6f * alpha);
            float y0 = 0.22f * half * (float)Math.sin((double)u0 * Math.PI) - 0.15f * half;
            float y1 = 0.22f * half * (float)Math.sin((double)u1 * Math.PI) - 0.15f * half;
            int edge = KillEffect.argb(0.0f, rgb);
            int mid = KillEffect.argb(alpha * 0.85f, rgb);
            int hot = KillEffect.argb(alpha, 0xFFFFFF);
            KillEffect.quad(b, m, x0, y0 - w0, 0.0f, edge, x1, y1 - w1, 0.0f, edge, x1, y1, 0.0f, mid, x0, y0, 0.0f, mid);
            KillEffect.quad(b, m, x0, y0, 0.0f, mid, x1, y1, 0.0f, mid, x1, y1 + w1, 0.0f, edge, x0, y0 + w0, 0.0f, edge);
            KillEffect.quad(b, m, x0, y0 - w0 * 0.2f, 0.01f, hot, x1, y1 - w1 * 0.2f, 0.01f, hot, x1, y1 + w1 * 0.2f, 0.01f, hot, x0, y0 + w0 * 0.2f, 0.01f, hot);
        }
    }

    private static void katana(PoseStack matrices, MultiBufferSource consumers, Fx fx, float sec, Quaternionf look) {
        float part = 1.05f;
        float t = sec - part;
        float melt = KillEffect.clamp((sec - 2.1f) / 0.45f);
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(fx.yaw));
        if (t < 0.0f) {
            float jolt = 0.0f;
            for (float[] cut : CUTS) {
                float d = sec - cut[0];
                if (!(d > 0.0f) || !(d < 0.1f)) continue;
                jolt = 0.05f * (1.0f - d / 0.1f) * (float)(cut[1] > 0.0f ? 1 : -1);
            }
            matrices.translate(jolt, 0.0f, 0.0f);
            KillEffect.figure(matrices, consumers, fx.skin, 12.0f);
        } else if (melt < 1.0f) {
            float s = 1.0f - melt;
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(-86.0f * KillEffect.easeIn((t - 0.12f) / 0.5f)));
            matrices.scale(s, s, s);
            KillEffect.figureHalf(matrices, consumers, fx.skin, false, 0.0f);
            matrices.popPose();
            matrices.pushPose();
            float slide = KillEffect.easeInOut(t / 0.3f);
            float drop = KillEffect.easeIn((t - 0.1f) / 0.45f);
            matrices.translate(0.55f * slide, -0.5f * drop, -0.25f * drop);
            matrices.translate(0.0f, 0.705f, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(-12.0f * slide - 76.0f * drop));
            matrices.scale(s, s, s);
            matrices.translate(0.0f, -0.705f, 0.0f);
            KillEffect.figureHalf(matrices, consumers, fx.skin, true, 12.0f + 70.0f * drop);
            matrices.popPose();
        }
        if (sec > 0.95f) {
            float in = KillEffect.clamp((sec - 0.95f) / 0.12f);
            float size = 0.059375f;
            float tremble = sec < 1.4f && in >= 1.0f ? (float)Math.sin(sec * 80.0f) * 5.0f * (1.0f - KillEffect.clamp((sec - 1.07f) / 0.33f)) : 0.0f;
            matrices.pushPose();
            matrices.translate(-1.05f, 28.0f * size + 7.0f * (1.0f - in) - 2.6f * KillEffect.easeIn((sec - 2.4f) / 0.45f), 0.2f);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(168.0f + tremble));
            KillEffect.model(matrices, consumers, "katana", "main", size, -1);
            matrices.popPose();
        }
        matrices.popPose();
        if (sec < 1.4f) {
            VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
            for (int i = 0; i < CUTS.length; ++i) {
                boolean last;
                float d = sec - CUTS[i][0];
                boolean bl = last = i == CUTS.length - 1;
                if (!(d > 0.0f)) continue;
                float f = last ? 0.6f : 0.34f;
                if (!(d < f)) continue;
                matrices.pushPose();
                matrices.translate(0.0f, last ? 0.95f : 1.1f, 0.0f);
                matrices.mulPose((Quaternionfc)look);
                matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(CUTS[i][1]));
                matrices.translate(0.0f, 0.0f, 0.5f);
                KillEffect.slash(glow, matrices.last().pose(), KillEffect.clamp(d / 0.06f), 1.0f - KillEffect.clamp((d - 0.08f) / (last ? 0.5f : 0.26f)), last ? 3.1f : 1.9f, last ? 0.3f : 0.16f, last ? 16734840 : 12576511);
                matrices.popPose();
            }
        }
        if (t > -0.25f) {
            float p = t + 0.25f;
            VertexConsumer vc = consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE));
            for (float[] b : fx.bits) {
                float out = (1.0f - (float)Math.exp(-p * 1.9f)) / 1.9f;
                float y = Math.max(0.03f, b[1] + b[4] * out * 1.25f - 0.55f * p * p * 0.6f);
                float s = b[6] * (1.0f - KillEffect.clamp((sec - 2.5f) / 0.45f));
                if (s < 0.008f) continue;
                float sway = y > 0.04f ? (float)Math.sin(p * 4.0f + b[8]) * 0.14f : 0.0f;
                matrices.pushPose();
                matrices.translate(b[0] + b[3] * out * 1.5f + sway, y, b[2] + b[5] * out * 1.5f);
                if (y > 0.04f) {
                    matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(b[8] + p * 160.0f));
                    matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(b[8] * 2.0f + p * 220.0f));
                }
                KillEffect.ebox(matrices.last(), vc, -s, -s * 0.18f, -s * 0.7f, s, s * 0.18f, s * 0.7f, b[7] < 0.4f ? -15658 : (b[7] < 0.8f ? -25155 : -6418));
                matrices.popPose();
            }
        }
    }

    private static void figureHalf(PoseStack matrices, MultiBufferSource consumers, Skin skin, boolean upper, float arms) {
        if (skin != null) {
            KillEffect.figureParts(matrices, consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)skin.texture())), skin, arms, -1, !upper, upper);
        }
    }

    private static void figure(PoseStack matrices, MultiBufferSource consumers, Skin skin, float arms) {
        KillEffect.figure(matrices, consumers, skin, arms, -1);
    }

    private static void figure(PoseStack matrices, MultiBufferSource consumers, Skin skin, float arms, int tint) {
        if (skin == null) {
            return;
        }
        KillEffect.figureParts(matrices, consumers.getBuffer(RenderTypes.entityCutoutNoCull((Identifier)skin.texture())), skin, arms, tint);
    }

    private static void figureParts(PoseStack matrices, VertexConsumer vc, Skin skin, float arms, int tint) {
        KillEffect.figureParts(matrices, vc, skin, arms, tint, true, true);
    }

    private static void figureParts(PoseStack matrices, VertexConsumer vc, Skin skin, float arms, int tint, boolean legs, boolean upper) {
        float p = 0.05875f;
        int aw = skin.slim() ? 3 : 4;
        PoseStack.Pose e = matrices.last();
        if (legs) {
            KillEffect.limb(e, vc, p, 0.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.0f, 16.0f, 0.0f, 32.0f, 0.25f, tint);
            KillEffect.limb(e, vc, p, -4.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 16.0f, 48.0f, 0.0f, 48.0f, 0.25f, tint);
        }
        if (!upper) {
            return;
        }
        KillEffect.limb(e, vc, p, -4.0f, 12.0f, -2.0f, 8.0f, 12.0f, 4.0f, 16.0f, 16.0f, 16.0f, 32.0f, 0.25f, tint);
        KillEffect.limb(e, vc, p, -4.0f, 24.0f, -4.0f, 8.0f, 8.0f, 8.0f, 0.0f, 0.0f, 32.0f, 0.0f, 0.5f, tint);
        for (int side = -1; side <= 1; side += 2) {
            boolean right = side > 0;
            matrices.pushPose();
            matrices.translate((float)side * (4.0f + (float)aw / 2.0f) * p, 22.0f * p, 0.0f);
            matrices.mulPose((Quaternionfc)Axis.ZP.rotationDegrees((float)side * arms));
            KillEffect.limb(matrices.last(), vc, p, (float)(-aw) / 2.0f, -10.0f, -2.0f, aw, 12.0f, 4.0f, right ? 40.0f : 32.0f, right ? 16.0f : 48.0f, right ? 40.0f : 48.0f, right ? 32.0f : 48.0f, 0.25f, tint);
            matrices.popPose();
        }
    }

    private static void limb(PoseStack.Pose e, VertexConsumer vc, float p, float x, float y, float z, float w, float h, float d, float u, float v, float ou, float ov, float grow, int tint) {
        KillEffect.skinBox(e, vc, x * p, y * p, z * p, (x + w) * p, (y + h) * p, (z + d) * p, u, v, w, h, d, tint);
        KillEffect.skinBox(e, vc, (x - grow) * p, (y - grow) * p, (z - grow) * p, (x + w + grow) * p, (y + h + grow) * p, (z + d + grow) * p, ou, ov, w, h, d, tint);
    }

    private static void skinBox(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float u, float v, float w, float h, float d, int c) {
        KillEffect.tface(e, vc, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, u + d, v + d, u + d + w, v + d + h, c, 0.0f, 0.0f, -1.0f);
        KillEffect.tface(e, vc, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, u + 2.0f * d + w, v + d, u + 2.0f * d + 2.0f * w, v + d + h, c, 0.0f, 0.0f, 1.0f);
        KillEffect.tface(e, vc, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, u, v + d, u + d, v + d + h, c, 1.0f, 0.0f, 0.0f);
        KillEffect.tface(e, vc, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, u + d + w, v + d, u + 2.0f * d + w, v + d + h, c, -1.0f, 0.0f, 0.0f);
        KillEffect.tface(e, vc, x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0, u + d, v, u + d + w, v + d, c, 0.0f, 1.0f, 0.0f);
        KillEffect.tface(e, vc, x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1, u + d + w, v, u + d + 2.0f * w, v + d, c, 0.0f, -1.0f, 0.0f);
    }

    private static void pixelBox(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float h, float u, float v, int c) {
        float u0 = u + 0.25f;
        float v0 = v + 0.25f;
        float u1 = u + 0.75f;
        float v1 = v + 0.75f;
        float x0 = x - h;
        float x1 = x + h;
        float y0 = y - h;
        float y1 = y + h;
        float z0 = z - h;
        float z1 = z + h;
        KillEffect.tface(e, vc, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, u0, v0, u1, v1, c, 0.0f, 0.0f, -1.0f);
        KillEffect.tface(e, vc, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, c, 0.0f, 0.0f, 1.0f);
        KillEffect.tface(e, vc, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, c, 1.0f, 0.0f, 0.0f);
        KillEffect.tface(e, vc, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, u0, v0, u1, v1, c, -1.0f, 0.0f, 0.0f);
        KillEffect.tface(e, vc, x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0, u0, v0, u1, v1, c, 0.0f, 1.0f, 0.0f);
        KillEffect.tface(e, vc, x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1, u0, v0, u1, v1, c, 0.0f, -1.0f, 0.0f);
    }

    private static void tface(PoseStack.Pose e, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, int c, float nx, float ny, float nz) {
        float k = 0.015625f;
        KillEffect.ev(e, vc, ax, ay, az, u0 * k, v0 * k, c, nx, ny, nz);
        KillEffect.ev(e, vc, bx, by, bz, u1 * k, v0 * k, c, nx, ny, nz);
        KillEffect.ev(e, vc, cx, cy, cz, u1 * k, v1 * k, c, nx, ny, nz);
        KillEffect.ev(e, vc, dx, dy, dz, u0 * k, v1 * k, c, nx, ny, nz);
    }

    private static void ev(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float u, float v, int color, float nx, float ny, float nz) {
        vc.addVertex(e, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(e, nx, ny, nz);
    }

    private static void eface(PoseStack.Pose e, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int color, float nx, float ny, float nz) {
        KillEffect.ev(e, vc, ax, ay, az, 0.0f, 0.0f, color, nx, ny, nz);
        KillEffect.ev(e, vc, bx, by, bz, 1.0f, 0.0f, color, nx, ny, nz);
        KillEffect.ev(e, vc, cx, cy, cz, 1.0f, 1.0f, color, nx, ny, nz);
        KillEffect.ev(e, vc, dx, dy, dz, 0.0f, 1.0f, color, nx, ny, nz);
    }

    private static void ebox(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        KillEffect.eface(e, vc, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, c, 0.0f, 0.0f, -1.0f);
        KillEffect.eface(e, vc, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, c, 0.0f, 0.0f, 1.0f);
        KillEffect.eface(e, vc, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, c, -1.0f, 0.0f, 0.0f);
        KillEffect.eface(e, vc, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, c, 1.0f, 0.0f, 0.0f);
        KillEffect.eface(e, vc, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, c, 0.0f, 1.0f, 0.0f);
        KillEffect.eface(e, vc, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, c, 0.0f, -1.0f, 0.0f);
    }

    private static void frustum(PoseStack.Pose e, VertexConsumer vc, float y0, float r0, float y1, float r1, int seg, int side, int top, int bottom) {
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float c0 = (float)Math.cos(a0);
            float s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1);
            float s1 = (float)Math.sin(a1);
            float nx = (float)Math.cos((a0 + a1) / 2.0);
            float nz = (float)Math.sin((a0 + a1) / 2.0);
            if (side != 0) {
                KillEffect.eface(e, vc, c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0, c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1, side, nx, 0.0f, nz);
            }
            if (top != 0) {
                KillEffect.eface(e, vc, 0.0f, y1, 0.0f, 0.0f, y1, 0.0f, c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1, top, 0.0f, 1.0f, 0.0f);
            }
            if (bottom == 0) continue;
            KillEffect.eface(e, vc, 0.0f, y0, 0.0f, 0.0f, y0, 0.0f, c1 * r0, y0, s1 * r0, c0 * r0, y0, s0 * r0, bottom, 0.0f, -1.0f, 0.0f);
        }
    }

    private static void sphere(PoseStack.Pose e, VertexConsumer vc, float r, int color) {
        int rings = 10;
        int seg = 18;
        for (int j = 0; j < rings; ++j) {
            double p0 = Math.PI * (double)j / (double)rings - 1.5707963267948966;
            double p1 = Math.PI * (double)(j + 1) / (double)rings - 1.5707963267948966;
            float y0 = (float)Math.sin(p0) * r;
            float y1 = (float)Math.sin(p1) * r;
            float q0 = (float)Math.cos(p0) * r;
            float q1 = (float)Math.cos(p1) * r;
            float ny = (float)Math.sin((p0 + p1) / 2.0);
            for (int i = 0; i < seg; ++i) {
                double a0 = Math.PI * 2 * (double)i / (double)seg;
                double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
                float c0 = (float)Math.cos(a0);
                float s0 = (float)Math.sin(a0);
                float c1 = (float)Math.cos(a1);
                float s1 = (float)Math.sin(a1);
                KillEffect.eface(e, vc, c0 * q0, y0, s0 * q0, c1 * q0, y0, s1 * q0, c1 * q1, y1, s1 * q1, c0 * q1, y1, s0 * q1, color, c0, ny, s0);
            }
        }
    }

    private static void cone(VertexConsumer b, Matrix4f m, float r0, float r1, float h, int bottom, int top) {
        int seg = 24;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float c0 = (float)Math.cos(a0);
            float s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1);
            float s1 = (float)Math.sin(a1);
            KillEffect.quad(b, m, c0 * r0, 0.0f, s0 * r0, bottom, c1 * r0, 0.0f, s1 * r0, bottom, c1 * r1, h, s1 * r1, top, c0 * r1, h, s0 * r1, top);
        }
    }

    private static void swirl(VertexConsumer b, Matrix4f m, float r1, float r2, int rgb) {
        int seg = 48;
        int bands = 6;
        for (int j = 0; j < bands; ++j) {
            float fa = (float)j / (float)bands;
            float fb = (float)(j + 1) / (float)bands;
            float ra = r1 + (r2 - r1) * fa;
            float rb = r1 + (r2 - r1) * fb;
            for (int i = 0; i < seg; ++i) {
                double a0 = Math.PI * 2 * (double)i / (double)seg;
                double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
                float c0 = (float)Math.cos(a0);
                float s0 = (float)Math.sin(a0);
                float c1 = (float)Math.cos(a1);
                float s1 = (float)Math.sin(a1);
                KillEffect.quad(b, m, c0 * ra, 0.0f, s0 * ra, KillEffect.swirlColor(a0, fa, rgb), c1 * ra, 0.0f, s1 * ra, KillEffect.swirlColor(a1, fa, rgb), c1 * rb, 0.0f, s1 * rb, KillEffect.swirlColor(a1, fb, rgb), c0 * rb, 0.0f, s0 * rb, KillEffect.swirlColor(a0, fb, rgb));
            }
        }
    }

    private static int swirlColor(double angle, float out, int rgb) {
        float arm = (float)(0.5 + 0.5 * Math.cos(2.0 * angle + (double)(out * 5.0f)));
        float alpha = (0.25f + 0.75f * arm) * (1.0f - out) * (1.0f - out);
        return KillEffect.argb(alpha, KillEffect.lighten(rgb, 0.7f * (1.0f - out)));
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
            KillEffect.quad(b, m, c0 * r1, y, s0 * r1, c1, cc * r1, y, s1 * r1, c1, cc * r2, y, s1 * r2, c2, c0 * r2, y, s0 * r2, c2);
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
            KillEffect.quad(b, m, x0, y1, z0, c1, x1, y1, z1, c1, x1, y2, z1, c2, x0, y2, z0, c2);
        }
    }

    private static void tube(VertexConsumer b, Matrix4f m, float r, float h, int bottom, int top) {
        int seg = 12;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float x0 = (float)Math.cos(a0) * r;
            float z0 = (float)Math.sin(a0) * r;
            float x1 = (float)Math.cos(a1) * r;
            float z1 = (float)Math.sin(a1) * r;
            KillEffect.quad(b, m, x0, 0.0f, z0, bottom, x1, 0.0f, z1, bottom, x1, h, z1, top, x0, h, z0, top);
        }
    }

    private static void box(VertexConsumer b, Matrix4f m, float hx, float hy, float hz, int c) {
        KillEffect.quad(b, m, -hx, -hy, -hz, c, hx, -hy, -hz, c, hx, hy, -hz, c, -hx, hy, -hz, c);
        KillEffect.quad(b, m, -hx, -hy, hz, c, hx, -hy, hz, c, hx, hy, hz, c, -hx, hy, hz, c);
        KillEffect.quad(b, m, -hx, -hy, -hz, c, -hx, -hy, hz, c, -hx, hy, hz, c, -hx, hy, -hz, c);
        KillEffect.quad(b, m, hx, -hy, -hz, c, hx, -hy, hz, c, hx, hy, hz, c, hx, hy, -hz, c);
        KillEffect.quad(b, m, -hx, hy, -hz, c, hx, hy, -hz, c, hx, hy, hz, c, -hx, hy, hz, c);
        KillEffect.quad(b, m, -hx, -hy, -hz, c, hx, -hy, -hz, c, hx, -hy, hz, c, -hx, -hy, hz, c);
    }

    private static void cube(VertexConsumer b, Matrix4f m, float h, int c) {
        KillEffect.box(b, m, h, h, h, c);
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

    private static int darken(int rgb) {
        return rgb >> 1 & 0x7F7F7F;
    }

    private static float easeOut(float t) {
        float k = 1.0f - Math.max(0.0f, Math.min(1.0f, t));
        return 1.0f - k * k * k;
    }

    private static float clamp(float t) {
        return Math.max(0.0f, Math.min(1.0f, t));
    }

    private static int blend(int a, int b, float k) {
        int r = Math.round((float)(a >> 16 & 0xFF) + (float)((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
        int g = Math.round((float)(a >> 8 & 0xFF) + (float)((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
        int bl = Math.round((float)(a & 0xFF) + (float)((b & 0xFF) - (a & 0xFF)) * k);
        return r << 16 | g << 8 | bl;
    }

    private static float easeIn(float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        return k * k;
    }

    static {
        SILENT = Collections.newSetFromMap(new WeakHashMap());
        nextId = -1000000;
        PLAYED = new HashMap<Integer, Long>();
        MAYBE_DEAD = new HashMap<Integer, Integer>();
        POPPED = new HashMap<Integer, Long>();
        TRAIL = new HashMap<String, ArrayDeque<Vec3>>();
        SKINS = new HashMap<String, Skin>();
        KILL_SOUND = Identifier.fromNamespaceAndPath((String)"astra", (String)"style_kill");
        RUNNING = new ArrayList<double[]>();
        FX = new ArrayList<Fx>();
        CUTS = new float[][]{{0.18f, 24.0f}, {0.3f, -38.0f}, {0.4f, 68.0f}, {0.49f, -8.0f}, {0.78f, -28.0f}};
    }

    private record Skin(Identifier texture, boolean slim) {
    }

    private static final class Fx {
        final String type;
        final double x;
        final double y;
        final double z;
        final long start = System.currentTimeMillis();
        final String name;
        final int streak;
        final int color;
        float[][] bits;
        Skin skin;
        float yaw;

        Fx(String type, Vec3 at, String name, int streak, int color) {
            this.type = type;
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.name = name;
            this.streak = streak;
            this.color = color;
        }

        long life() {
            return switch (this.type) {
                case "blacklightning", "frostbolt" -> 1500L;
                case "thunderstorm", "sworddrop" -> 1400L;
                case "shockwave" -> 1100L;
                case "pillar" -> 1600L;
                case "popup" -> 2400L;
                case "shatter" -> 2600L;
                case "ufo" -> 3000L;
                case "blackhole" -> 2800L;
                case "meteor" -> 2400L;
                case "grave" -> 3900L;
                case "snap" -> 2500L;
                case "rocket" -> 2500L;
                case "anvil" -> 2500L;
                case "tornado" -> 2900L;
                case "freeze" -> 2400L;
                case "dragon" -> 2500L;
                case "reaper" -> 3300L;
                case "blades" -> 2700L;
                case "katana" -> 3000L;
                case "fireworks" -> 2600L;
                case "nova" -> 2200L;
                case "halo" -> 3000L;
                case "vortex" -> 2600L;
                case "cage" -> 2500L;
                case "heart" -> 2600L;
                default -> 2200L;
            };
        }

        void makeBits(RandomSource r) {
            switch (this.type) {
                case "halo": {
                    this.bits = new float[14][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        this.bits[i] = new float[]{(float)(r.nextGaussian() * 0.6), (float)(1.6 + r.nextDouble() * 1.2), (float)(r.nextGaussian() * 0.6), (float)(0.4 + r.nextDouble() * 1.6), (float)(r.nextDouble() * 6.0)};
                    }
                    break;
                }
                case "meteor": {
                    this.bits = new float[30][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        double a = r.nextDouble() * Math.PI * 2.0;
                        double speed = 2.0 + r.nextDouble() * 4.5;
                        this.bits[i] = new float[]{(float)(r.nextGaussian() * 0.3), (float)(0.1 + r.nextDouble() * 0.4), (float)(r.nextGaussian() * 0.3), (float)(Math.cos(a) * speed), (float)(4.0 + r.nextDouble() * 5.0), (float)(Math.sin(a) * speed), (float)(0.12 + r.nextDouble() * 0.16), (float)r.nextDouble(), (float)(r.nextGaussian() * 600.0)};
                    }
                    break;
                }
                case "grave": {
                    this.bits = new float[22][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        double a = r.nextDouble() * Math.PI * 2.0;
                        double speed = 0.8 + r.nextDouble() * 1.6;
                        this.bits[i] = new float[]{(float)(Math.cos(a) * 0.45), 0.05f, (float)(Math.sin(a) * 0.3), (float)(Math.cos(a) * speed), (float)(2.5 + r.nextDouble() * 2.5), (float)(Math.sin(a) * speed), (float)(0.07 + r.nextDouble() * 0.08), (float)r.nextDouble(), (float)(r.nextGaussian() * 500.0)};
                    }
                    break;
                }
                case "blackhole": {
                    this.bits = new float[48][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        this.bits[i] = new float[]{(float)(3.0 + r.nextDouble() * 3.5), (float)(r.nextDouble() * Math.PI * 2.0), (float)(r.nextGaussian() * 0.9), (float)(0.55 + r.nextDouble() * 0.6), (float)r.nextDouble(), (float)(0.02 + r.nextDouble() * 0.03)};
                    }
                    break;
                }
                case "snap": {
                    float[][] parts;
                    ArrayList<float[]> flakes = new ArrayList<float[]>();
                    int aw = this.skin != null && this.skin.slim() ? 3 : 4;
                    for (float[] q : parts = new float[][]{{-4.0f, 24.0f, 8.0f, 8.0f, -4.0f, 0.0f, 0.0f, 8.0f}, {-4.0f, 12.0f, 8.0f, 12.0f, -2.0f, 16.0f, 16.0f, 4.0f}, {0.0f, 0.0f, 4.0f, 12.0f, -2.0f, 0.0f, 16.0f, 4.0f}, {-4.0f, 0.0f, 4.0f, 12.0f, -2.0f, 16.0f, 48.0f, 4.0f}, {4.0f, 12.0f, aw, 12.0f, -2.0f, 40.0f, 16.0f, 4.0f}, {-4 - aw, 12.0f, aw, 12.0f, -2.0f, 32.0f, 48.0f, 4.0f}}) {
                        int i = 0;
                        while ((float)i < q[2]) {
                            int j = 0;
                            while ((float)j < q[3]) {
                                float x = q[0] + q[2] - (float)i - 0.5f;
                                float y = q[1] + q[3] - (float)j - 0.5f;
                                flakes.add(new float[]{x, y, q[4] + 0.5f, q[5] + q[7] + (float)i, q[6] + q[7] + (float)j, 0.15f + 0.55f * (x + 8.0f) / 16.0f + 0.35f * r.nextFloat(), -(0.6f + r.nextFloat() * 1.2f), 0.1f + r.nextFloat() * 0.5f, (float)r.nextGaussian() * 0.3f, r.nextFloat() * 6.0f});
                                ++j;
                            }
                            ++i;
                        }
                    }
                    this.bits = (float[][])flakes.toArray(new float[0][]);
                    break;
                }
                case "rocket": {
                    this.bits = new float[80][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        Vector3f d = new Vector3f((float)r.nextGaussian(), (float)r.nextGaussian(), (float)r.nextGaussian()).normalize();
                        this.bits[i] = new float[]{d.x, d.y, d.z, 3.0f + r.nextFloat() * 2.5f, r.nextFloat()};
                    }
                    break;
                }
                case "tornado": {
                    this.bits = new float[30][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        this.bits[i] = new float[]{(float)(r.nextDouble() * Math.PI * 2.0), r.nextFloat(), 0.6f + r.nextFloat() * 0.8f, 0.08f + r.nextFloat() * 0.12f, r.nextFloat()};
                    }
                    break;
                }
                case "freeze": {
                    this.bits = new float[36][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        double a = r.nextDouble() * Math.PI * 2.0;
                        double speed = 1.5 + r.nextDouble() * 2.5;
                        this.bits[i] = new float[]{(float)(r.nextGaussian() * 0.2), (float)(0.2 + r.nextDouble() * 1.8), (float)(r.nextGaussian() * 0.2), (float)(Math.cos(a) * speed), (float)(2.0 + r.nextDouble() * 3.0), (float)(Math.sin(a) * speed), (float)(0.08 + r.nextDouble() * 0.14), (float)r.nextDouble(), (float)(r.nextGaussian() * 700.0)};
                    }
                    break;
                }
                case "dragon": {
                    this.bits = new float[34][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        double a = r.nextDouble() * Math.PI * 2.0;
                        double speed = 1.0 + r.nextDouble() * 2.6;
                        this.bits[i] = new float[]{(float)(Math.cos(a) * 0.9), 0.05f, (float)(Math.sin(a) * 0.9), (float)(Math.cos(a) * speed), (float)(3.5 + r.nextDouble() * 4.0), (float)(Math.sin(a) * speed), (float)(0.07 + r.nextDouble() * 0.12), (float)r.nextDouble(), (float)(r.nextGaussian() * 600.0)};
                    }
                    break;
                }
                case "reaper": {
                    this.bits = new float[40][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        this.bits[i] = new float[]{(float)(r.nextDouble() * Math.PI * 2.0), 0.2f + r.nextFloat() * 0.75f, r.nextFloat() * 0.5f, 0.5f + r.nextFloat() * 0.7f, r.nextFloat(), 0.08f + r.nextFloat() * 0.13f};
                    }
                    break;
                }
                case "blades": {
                    this.bits = new float[60][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        Vector3f d = new Vector3f((float)r.nextGaussian(), Math.abs((float)r.nextGaussian()) * 0.8f, (float)r.nextGaussian()).normalize();
                        this.bits[i] = new float[]{d.x, d.y, d.z, 2.0f + r.nextFloat() * 3.5f, 0.03f + r.nextFloat() * 0.05f};
                    }
                    break;
                }
                case "katana": {
                    this.bits = new float[52][];
                    for (int i = 0; i < this.bits.length; ++i) {
                        this.bits[i] = new float[]{(float)r.nextGaussian() * 0.35f, 0.5f + r.nextFloat() * 1.3f, (float)r.nextGaussian() * 0.3f, (float)r.nextGaussian() * 1.5f, 0.8f + r.nextFloat() * 1.8f, (float)r.nextGaussian() * 1.5f, 0.045f + r.nextFloat() * 0.045f, r.nextFloat(), r.nextFloat() * 360.0f};
                    }
                    break;
                }
                default: {
                    this.bits = null;
                }
            }
        }
    }
}
