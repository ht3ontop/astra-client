package com.astra.looks;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

public final class StylePreviews {
    private static final String TEX = "assets/minecraft/textures/";
    private static final String CRYSTAL_ENTITY = "assets/minecraft/textures/entity/end_crystal/end_crystal.png";
    private static final String ANCHOR_TOP = "assets/minecraft/textures/block/respawn_anchor_top.png";
    private static final String ANCHOR_TOP_OFF = "assets/minecraft/textures/block/respawn_anchor_top_off.png";
    private static final String ANCHOR_SIDE = "assets/minecraft/textures/block/respawn_anchor_side4.png";
    private static final String FIRE = "assets/minecraft/textures/block/fire_0.png";
    private static final String FIRE_1 = "assets/minecraft/textures/block/fire_1.png";
    private static final String NETHERRACK = "assets/minecraft/textures/block/netherrack.png";
    private static final String ARMOR = "assets/minecraft/textures/entity/equipment/humanoid/";
    private static final String LEGGINGS = "assets/minecraft/textures/entity/equipment/humanoid_leggings/";
    private static final String[] ARMOR_MATERIALS = new String[]{"netherite", "diamond", "iron", "gold", "chainmail", "leather"};
    private static final String SHIELD = "assets/minecraft/textures/entity/shield_base_nopattern.png";
    private static final String SHIELD_BASE = "assets/minecraft/textures/entity/shield_base.png";
    private static final String SHIELD_PATTERN = "assets/minecraft/textures/entity/shield/";
    private static final String SHIELD_26 = "assets/minecraft/textures/entity/shield/shield_base_nopattern.png";
    private static final String SHIELD_BASE_26 = "assets/minecraft/textures/entity/shield/shield_base.png";
    private static final String GLINT = "assets/minecraft/textures/misc/enchanted_glint_armor.png";
    private static final String INVENTORY = "assets/minecraft/textures/gui/container/inventory.png";
    private static final String CHEST_GUI = "assets/minecraft/textures/gui/container/generic_54.png";
    private static final String CROSSHAIR = "assets/minecraft/textures/gui/sprites/hud/crosshair.png";
    private static final String HOTBAR = "assets/minecraft/textures/gui/sprites/hud/hotbar.png";
    private static final String BUTTON = "assets/minecraft/textures/gui/sprites/widget/button.png";
    private static final String BUTTON_HL = "assets/minecraft/textures/gui/sprites/widget/button_highlighted.png";
    private static final String HOTBAR_SELECTION = "assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png";
    private static final String HEART = "assets/minecraft/textures/gui/sprites/hud/heart/";
    private static final String GRASS_TOP = "assets/minecraft/textures/block/grass_block_top.png";
    private static final String GRASS_SIDE = "assets/minecraft/textures/block/grass_block_side.png";
    private static final String GRASS_OVERLAY = "assets/minecraft/textures/block/grass_block_side_overlay.png";
    private static final String GRASS_SNOW = "assets/minecraft/textures/block/grass_block_snow.png";
    private static final String ELYTRA_WINGS = "assets/minecraft/textures/entity/equipment/wings/elytra.png";
    private static final String FONT_ASCII = "assets/minecraft/textures/font/ascii.png";
    private static final String SNOW = "assets/minecraft/textures/block/snow.png";
    private static final String SHIELD_ITEM = "assets/minecraft/textures/item/shield_base_nopattern.png";
    private static final String SHIELD_ITEM_BASE = "assets/minecraft/textures/item/shield_base.png";
    private static final int GRASS_GREEN = -7226023;
    private static final String KATANA_HANDLE = "assets/astra/textures/item/katana_handle.png";
    private static final String KATANA_BLADE = "assets/astra/textures/item/katana_blade.png";
    private static final int WHITE = -1;
    private static final String[] ORES = new String[]{"diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore", "gold_ore", "iron_ore", "redstone_ore", "lapis_ore", "coal_ore", "copper_ore", "deepslate_gold_ore", "deepslate_iron_ore", "deepslate_redstone_ore", "deepslate_lapis_ore", "deepslate_coal_ore", "deepslate_copper_ore", "nether_gold_ore", "nether_quartz_ore"};
    private static final String[] PARTICLES = new String[]{"critical_hit", "enchanted_hit", "damage", "heart", "glint", "angry", "explosion_0", "sweep_0", "flash", "totem_0", "generic_0", "spell_0", "effect_0", "flame", "soul_fire_flame", "note", "lava", "big_smoke_0", "glow", "spark_0", "bubble"};
    private static final Map<String, ParticleInfo> PARTICLE_INFO = new ConcurrentHashMap<String, ParticleInfo>();
    private static final ParticleInfo COUNTING = new ParticleInfo(List.of(), 0);
    private static final ExecutorService PARTICLE_SCAN = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Astra particle preview");
        t.setDaemon(true);
        return t;
    });
    private static final int WATER_BLUE = -12618012;
    private static final String[] OTHER_ARMOR = new String[]{"iron", "gold", "chainmail", "leather", "copper", "turtle_scute"};
    private static final int SPOT = 64;
    private static PreviewTextures.Tex spotTex;
    public static Set<String> missingForTest;
    private static String currentForTest;

    public static void draw(GuiGraphics ctx, StylePreviews.Kind category, String pack, int x, int y, int w, int h, float time, float hover) {
        if (missingForTest != null) {
            currentForTest = category.name() + ":" + pack;
        }
        switch (category) {
            case HOTBAR: 
            case HEARTS: 
            case HUNGER: 
            case CROSSHAIR: 
            case SKY: 
            case INVENTORY: 
            case GUI: {
                break;
            }
            default: {
                float d = (float)Math.min(w, h) * 1.15f;
                StylePreviews.blit(ctx, StylePreviews.spot(), (float)x + ((float)w - d) / 2.0f, (float)y + ((float)h - d) / 2.0f, d, d, 0, 0, 64, 64, LookUi.withAlpha(-1, 0.09f + 0.05f * hover));
            }
        }
        switch (category) {
            case CRYSTAL: {
                StylePreviews.crystal(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case ANCHOR: {
                StylePreviews.anchor(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case OBSIDIAN: {
                StylePreviews.block(ctx, pack, "obsidian", x, y, w, h, time, hover);
                break;
            }
            case GLOWSTONE: {
                StylePreviews.block(ctx, pack, "glowstone", x, y, w, h, time, hover);
                break;
            }
            case GRASS: {
                StylePreviews.grassBlock(ctx, pack, x, y, w, h, time);
                break;
            }
            case STONE: {
                StylePreviews.block(ctx, pack, "stone", x, y, w, h, time, hover);
                break;
            }
            case DEEPSLATE: {
                StylePreviews.block(ctx, pack, "deepslate", x, y, w, h, time, hover);
                break;
            }
            case CROSSHAIR: {
                StylePreviews.crosshair(ctx, pack, x, y, w, h, time);
                break;
            }
            case HOTBAR: {
                StylePreviews.hotbar(ctx, pack, x, y, w, h, time);
                break;
            }
            case HEARTS: {
                StylePreviews.hearts(ctx, pack, x, y, w, h, time);
                break;
            }
            case HUNGER: {
                StylePreviews.hunger(ctx, pack, x, y, w, h, time);
                break;
            }
            case TOTEM: {
                StylePreviews.item(ctx, pack, "totem_of_undying", x, y, w, h, time, hover);
                break;
            }
            case PEARL: {
                StylePreviews.item(ctx, pack, "ender_pearl", x, y, w, h, time, hover);
                break;
            }
            case XPBOTTLE: {
                StylePreviews.item(ctx, pack, "experience_bottle", x, y, w, h, time, hover);
                break;
            }
            case GAPPLE: {
                StylePreviews.item(ctx, pack, "golden_apple", x, y, w, h, time, hover);
                break;
            }
            case EGAPPLE: {
                StylePreviews.item(ctx, pack, "enchanted_golden_apple", x, y, w, h, time, hover);
                break;
            }
            case MACE: {
                StylePreviews.item(ctx, pack, "mace", x, y, w, h, time, hover);
                break;
            }
            case WINDCHARGE: {
                StylePreviews.item(ctx, pack, "wind_charge", x, y, w, h, time, hover);
                break;
            }
            case TRIDENT: {
                StylePreviews.item(ctx, pack, "trident", x, y, w, h, time, hover);
                break;
            }
            case COBWEB: {
                StylePreviews.cobweb(ctx, pack, x, y, w, h, time);
                break;
            }
            case BLOCKBREAK: {
                StylePreviews.blockBreak(ctx, pack, x, y, w, h, time);
                break;
            }
            case SNOW: {
                StylePreviews.snow(ctx, pack, x, y, w, h, time);
                break;
            }
            case NETHERITE_SWORD: {
                StylePreviews.item(ctx, pack, "netherite_sword", x, y, w, h, time, hover);
                break;
            }
            case DIAMOND_SWORD: {
                StylePreviews.item(ctx, pack, "diamond_sword", x, y, w, h, time, hover);
                break;
            }
            case NETHERITE_AXE: {
                StylePreviews.item(ctx, pack, "netherite_axe", x, y, w, h, time, hover);
                break;
            }
            case DIAMOND_AXE: {
                StylePreviews.item(ctx, pack, "diamond_axe", x, y, w, h, time, hover);
                break;
            }
            case NETHERITE_PICKAXE: {
                StylePreviews.item(ctx, pack, "netherite_pickaxe", x, y, w, h, time, hover);
                break;
            }
            case DIAMOND_PICKAXE: {
                StylePreviews.item(ctx, pack, "diamond_pickaxe", x, y, w, h, time, hover);
                break;
            }
            case NETHERITE_SHOVEL: {
                StylePreviews.item(ctx, pack, "netherite_shovel", x, y, w, h, time, hover);
                break;
            }
            case DIAMOND_SHOVEL: {
                StylePreviews.item(ctx, pack, "diamond_shovel", x, y, w, h, time, hover);
                break;
            }
            case BOW: {
                StylePreviews.item(ctx, pack, "bow", x, y, w, h, time, hover);
                break;
            }
            case CROSSBOW: {
                StylePreviews.modelItem(ctx, pack, "minecraft:item/crossbow", x, y, w, h, time, hover);
                break;
            }
            case NETHERITE_ARMOR: {
                StylePreviews.armor(ctx, pack, new String[]{"netherite"}, x, y, w, h, time, hover);
                break;
            }
            case DIAMOND_ARMOR: {
                StylePreviews.armor(ctx, pack, new String[]{"diamond"}, x, y, w, h, time, hover);
                break;
            }
            case ELYTRA: {
                StylePreviews.elytra(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case FIREWORK: {
                StylePreviews.item(ctx, pack, "firework_rocket", x, y, w, h, time, hover);
                break;
            }
            case FONT: {
                StylePreviews.font(ctx, pack, x, y, w, h, time);
                break;
            }
            case FIRE: {
                StylePreviews.fire(ctx, pack, x, y, w, h, time);
                break;
            }
            case ARMOR: {
                StylePreviews.armor(ctx, pack, OTHER_ARMOR, x, y, w, h, time, hover);
                break;
            }
            case GLINT: {
                StylePreviews.glint(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case INVENTORY: {
                StylePreviews.inventory(ctx, pack, x, y, w, h, time);
                break;
            }
            case GUI: {
                StylePreviews.gui(ctx, pack, x, y, w, h, time);
                break;
            }
            case SHIELD: {
                StylePreviews.shield(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case SKY: {
                StylePreviews.sky(ctx, pack, x, y, w, h, time);
                break;
            }
            case ORE: {
                StylePreviews.ore(ctx, pack, x, y, w, h, time, hover);
                break;
            }
            case PARTICLE: {
                StylePreviews.particles(ctx, pack, x, y, w, h, time);
                break;
            }
            case ARROW: {
                StylePreviews.pair(ctx, pack, "arrow", "spectral_arrow", x, y, w, h, time, hover);
                break;
            }
            case LIQUID: {
                StylePreviews.liquid(ctx, pack, x, y, w, h, time);
                break;
            }
            case POTION: {
                StylePreviews.pair(ctx, pack, "splash_potion", "potion", x, y, w, h, time, hover);
                break;
            }
            case TNT: {
                StylePreviews.block(ctx, pack, "tnt", x, y, w, h, time, hover);
                break;
            }
            case LEVER: {
                StylePreviews.item(ctx, pack, "lever", x, y, w, h, time, hover);
            }
        }
    }

    private static void ore(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        String[] paths = new String[ORES.length];
        for (int i = 0; i < ORES.length; ++i) {
            paths[i] = "assets/minecraft/textures/block/" + ORES[i] + ".png";
        }
        PreviewTextures.Lookup l = PreviewTextures.first(pack, true, paths);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        StylePreviews.isoBlock(ctx, l.tex(), l.tex(), x, y, w, h, time, hover);
    }

    private static ParticleInfo particleInfo(String pack) {
        if (pack == null) {
            return new ParticleInfo(List.of(PARTICLES), 0);
        }
        ParticleInfo info = PARTICLE_INFO.get(pack);
        if (info != null) {
            return info;
        }
        PARTICLE_INFO.put(pack, COUNTING);
        PARTICLE_SCAN.execute(() -> PARTICLE_INFO.put(pack, StylePreviews.scanParticles(pack)));
        return COUNTING;
    }

    private static ParticleInfo scanParticles(String pack) {
        ArrayList<String> visible = new ArrayList<String>();
        ArrayList hidden = new ArrayList();
        Path root = PreviewTextures.packRootOf(pack).orElse(null);
        if (root != null) {
            TreeSet files = new TreeSet();
            Path dir = root.resolve("assets/minecraft/textures/particle");
            try (Stream<Path> s2 = Files.list(dir);){
                s2.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".png")).forEach(n -> files.add(n.substring(0, n.length() - 4)));
            }
            catch (Exception s2) {
                // empty catch block
            }
            ArrayList<String> ordered = new ArrayList<String>();
            for (String p : PARTICLES) {
                if (!files.remove(p)) continue;
                ordered.add(p);
            }
            ordered.addAll(files);
            for (String name : ordered) {
                boolean any = true;
                try (InputStream in = java.nio.file.Files.newInputStream(dir.resolve(name + ".png"));){
                    BufferedImage img = ImageIO.read(in);
                    any = false;
                    if (img != null) {
                        block16: for (int y = 0; y < img.getHeight() && !any; ++y) {
                            for (int x = 0; x < img.getWidth(); ++x) {
                                if (img.getRGB(x, y) >>> 24 <= 20) continue;
                                any = true;
                                continue block16;
                            }
                        }
                    }
                }
                catch (Exception e) {
                    any = true;
                }
                (any ? visible : hidden).add(name);
            }
        }
        if (visible.isEmpty() && hidden.isEmpty()) {
            return new ParticleInfo(List.of(PARTICLES), 0);
        }
        return new ParticleInfo(List.copyOf(visible), hidden.size());
    }

    private static void particles(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        ParticleInfo info = StylePreviews.particleInfo(pack);
        if (info == COUNTING) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        ArrayList<PreviewTextures.Tex> shown = new ArrayList<PreviewTextures.Tex>();
        boolean loading = false;
        for (String p : info.names()) {
            if (shown.size() >= 4) break;
            PreviewTextures.Lookup l = PreviewTextures.get(pack, "assets/minecraft/textures/particle/" + p + ".png");
            if (l.loading()) {
                loading = true;
                continue;
            }
            if (!l.ready()) continue;
            shown.add(l.tex());
        }
        Font font = Minecraft.getInstance().font;
        if (shown.isEmpty()) {
            if (loading) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (info.invisible() == 0) {
                StylePreviews.missing(ctx, x, y, w, h);
                return;
            }
            float s = (float)Math.min(w, h) * 0.34f;
            float cx = (float)x + (float)w / 2.0f;
            float cy = (float)y + (float)h / 2.0f;
            LookUi.smallText(ctx, font, "\u2726", cx - (float)font.width("\u2726") * 1.5f, cy - 12.0f, 0x60FFFFFF, 3.0f, false);
            ctx.fill(Math.round(cx - s / 2.0f), Math.round(cy - 1.0f), Math.round(cx + s / 2.0f), Math.round(cy + 1.0f), -1057008299);
        } else {
            int n = shown.size();
            int cols = n == 1 ? 1 : 2;
            int rows = (n + 1) / 2;
            float cell = Math.min((float)w / (float)cols, (float)h / (float)rows) * 0.8f;
            float ox = (float)x + ((float)w - (float)cols * cell) / 2.0f;
            float oy = (float)y + ((float)h - (float)rows * cell) / 2.0f;
            for (int i = 0; i < n; ++i) {
                PreviewTextures.Tex t = (PreviewTextures.Tex)shown.get(i);
                float bob = (float)Math.sin(time * 2.0f + (float)i) * 1.2f;
                int side = Math.min(t.width(), t.height());
                StylePreviews.blit(ctx, t, ox + (float)(i % cols) * cell + cell * 0.1f, oy + (float)(i / cols) * cell + cell * 0.1f + bob, cell * 0.8f, cell * 0.8f, 0, 0, side, side, -1);
            }
        }
    }

    private static void liquid(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup water = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/water_still.png");
        PreviewTextures.Lookup lava = PreviewTextures.first(pack, true, "assets/minecraft/textures/block/lava_still.png");
        if (water.loading() || lava.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!water.ready() && !lava.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float s = Math.min((float)w / 2.0f, (float)h) * 0.78f;
        float gap = s * 0.08f;
        float ox = (float)x + ((float)w - 2.0f * s - gap) / 2.0f;
        float oy = (float)y + ((float)h - s) / 2.0f;
        PreviewTextures.Lookup[] both = new PreviewTextures.Lookup[]{water, lava};
        for (int i = 0; i < 2; ++i) {
            if (!both[i].ready()) continue;
            PreviewTextures.Tex t = both[i].tex();
            int v = StylePreviews.frame(t, time, 8.0f) * t.width();
            StylePreviews.blit(ctx, t, ox + (float)i * (s + gap), oy, s, s, 0, v, t.width(), t.width(), i == 0 ? -12618012 : -1);
        }
    }

    private static void crystal(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup entity = PreviewTextures.get(pack, CRYSTAL_ENTITY);
        if (entity.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!entity.ready()) {
            StylePreviews.item(ctx, pack, "end_crystal", x, y, w, h, time, hover);
            return;
        }
        float scale = (float)Math.min(w, h) * 0.95f;
        StylePreviews.model(ctx, ModelPreviewState.Kind.CRYSTAL, entity.tex().id(), null, null, -1, time, hover, x, y, w, h, scale);
        StylePreviews.hotbarSlot(ctx, pack, "end_crystal", x, y, w, h);
    }

    public static void crystalTexture(GuiGraphics ctx, Identifier tex, int x, int y, int w, int h, float time, float hover) {
        StylePreviews.model(ctx, ModelPreviewState.Kind.CRYSTAL, tex, null, null, -1, time, hover, x, y, w, h, (float)Math.min(w, h) * 0.95f);
    }

    private static void hotbarSlot(GuiGraphics ctx, String pack, String itemId, int x, int y, int w, int h) {
        PreviewTextures.Lookup icon = PreviewTextures.itemIcon(pack, itemId);
        if (!icon.ready()) {
            return;
        }
        int s = 18;
        int sx = x + w - s - 2;
        int sy = y + h - s - 2;
        ctx.fill(sx, sy, sx + s, sy + s, -1073741824);
        LookUi.outline(ctx, sx, sy, sx + s, sy + s, -7631979);
        PreviewTextures.Tex t = icon.tex();
        StylePreviews.blit(ctx, t, sx + 1, sy + 1, 16.0f, 16.0f, 0, 0, t.width(), t.width(), -1);
    }

    private static void anchor(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup top = PreviewTextures.first(pack, true, ANCHOR_TOP, ANCHOR_TOP_OFF);
        PreviewTextures.Lookup side = PreviewTextures.first(pack, true, ANCHOR_SIDE);
        if (top.loading() || side.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!top.ready() || !side.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        StylePreviews.isoBlock(ctx, top.tex(), side.tex(), x, y, w, h, time, hover);
    }

    private static void block(GuiGraphics ctx, String pack, String blockId, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup top = PreviewTextures.blockFace(pack, blockId, "top");
        PreviewTextures.Lookup side = PreviewTextures.blockFace(pack, blockId, "side");
        if (top.loading() || side.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!top.ready() || !side.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        StylePreviews.isoBlock(ctx, top.tex(), side.tex(), x, y, w, h, time, hover);
    }

    private static void crosshair(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup l = PreviewTextures.crosshair(pack, CROSSHAIR);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        int horizon = y + h * 3 / 5;
        ctx.fillGradient(x, y, x + w, horizon, -12623985, -9333822);
        ctx.fillGradient(x, horizon, x + w, y + h, -11831757, -13676769);
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        float s = Math.max(15.0f, (float)Math.round((float)Math.min(w, h) * 0.6f / 15.0f) * 15.0f);
        float cx = (float)x + (float)w / 2.0f;
        float cy = (float)y + (float)h / 2.0f;
        StylePreviews.blit(ctx, t, cx - s / 2.0f + 1.0f, cy - s / 2.0f + 1.0f, s, s, 0, 0, t.width(), t.height(), -1879048192);
        StylePreviews.blit(ctx, t, cx - s / 2.0f, cy - s / 2.0f, s, s, 0, 0, t.width(), t.height(), -1);
    }

    private static void gui(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup normal = PreviewTextures.first(pack, true, BUTTON);
        PreviewTextures.Lookup hover = PreviewTextures.first(pack, true, BUTTON_HL);
        if (normal.loading() || hover.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        StylePreviews.hudScene(ctx, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, -1877995498);
        if (!normal.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float k = Math.max(0.5f, Math.min(1.0f, (float)h / 64.0f));
        int bh = Math.round(20.0f * k);
        int bw = w - 8;
        int bx = x + 4;
        int gap = Math.max(3, Math.round(4.0f * k));
        int top = y + (h - 2 * bh - gap) / 2;
        String[] labels = new String[]{LookUi.t("Back to Game", "Zur\u00fcck zum Spiel"), LookUi.t("Options...", "Optionen...")};
        for (int i = 0; i < 2; ++i) {
            PreviewTextures.Tex t = (i == 1 && hover.ready() ? hover : normal).tex();
            int by = top + i * (bh + gap);
            StylePreviews.nineSlice(ctx, t, bx, by, bw, bh, k);
            Font tr = Minecraft.getInstance().font;
            float ts = Math.min(k, (float)(bw - 6) / (float)Math.max(1, tr.width(labels[i])));
            LookUi.smallText(ctx, tr, labels[i], (float)bx + ((float)bw - (float)tr.width(labels[i]) * ts) / 2.0f, (float)by + ((float)bh - 8.0f * ts) / 2.0f + 0.5f, -1, ts, true);
        }
    }

    private static void nineSlice(GuiGraphics ctx, PreviewTextures.Tex t, int x, int y, int w, int h, float k) {
        int sx = Math.max(1, t.width() / 200);
        int sy = Math.max(1, t.height() / 20);
        float b = 3.0f * k;
        int[] us = new int[]{0, 3 * sx, 197 * sx};
        int[] uw = new int[]{3 * sx, 194 * sx, 3 * sx};
        int[] vs = new int[]{0, 3 * sy, 17 * sy};
        int[] vh = new int[]{3 * sy, 14 * sy, 3 * sy};
        float[] xs = new float[]{x, (float)x + b, (float)(x + w) - b};
        float[] ws = new float[]{b, (float)w - 2.0f * b, b};
        float[] ys = new float[]{y, (float)y + b, (float)(y + h) - b};
        float[] hs = new float[]{b, (float)h - 2.0f * b, b};
        for (int r = 0; r < 3; ++r) {
            for (int c = 0; c < 3; ++c) {
                if (ws[c] <= 0.0f || hs[r] <= 0.0f) continue;
                StylePreviews.blit(ctx, t, xs[c], ys[r], ws[c], hs[r], us[c], vs[r], uw[c], vh[r], -1);
            }
        }
    }

    private static void hudScene(GuiGraphics ctx, int x, int y, int w, int h) {
        int horizon = y + h * 3 / 5;
        ctx.fillGradient(x, y, x + w, horizon, -12623985, -9333822);
        ctx.fillGradient(x, horizon, x + w, y + h, -11831757, -13676769);
    }

    private static void hotbar(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup bar = PreviewTextures.first(pack, true, HOTBAR);
        PreviewTextures.Lookup sel = PreviewTextures.first(pack, true, HOTBAR_SELECTION);
        if (bar.loading() || sel.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        StylePreviews.hudScene(ctx, x, y, w, h);
        if (!bar.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        int slots = 4;
        int cut = 1 + 20 * slots + 1;
        float k = (float)(w - 10) / (float)(cut + 1);
        float bw = (float)cut * k;
        float bh = 22.0f * k;
        float bx = (float)x + ((float)w - bw - k) / 2.0f;
        float by = (float)y + ((float)h - bh) / 2.0f + 2.0f;
        PreviewTextures.Tex t = bar.tex();
        float px = (float)t.width() / 182.0f;
        StylePreviews.blit(ctx, t, bx, by, bw, bh, 0, 0, Math.round((float)cut * px), t.height(), -1);
        StylePreviews.blit(ctx, t, bx + bw, by, k, bh, Math.round(181.0f * px), 0, Math.max(1, Math.round(px)), t.height(), -1);
        Item[] items = new Item[]{Items.NETHERITE_SWORD, Items.END_CRYSTAL, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL};
        Matrix3x2fStack m = ctx.pose();
        for (int i = 0; i < items.length; ++i) {
            m.pushMatrix();
            m.translate(bx + (float)(3 + 20 * i) * k, by + 3.0f * k);
            m.scale(k, k);
            LookUi.item(ctx, items[i], 0, 0);
            m.popMatrix();
        }
        if (sel.ready()) {
            PreviewTextures.Tex s = sel.tex();
            float sw = 24.0f * k;
            float sh = (float)s.height() * 24.0f / (float)s.width() * k;
            StylePreviews.blit(ctx, s, bx - k, by - k, sw, sh, 0, 0, s.width(), s.height(), -1);
        }
    }

    private static void hearts(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup full = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/full.png");
        PreviewTextures.Lookup half = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/half.png");
        PreviewTextures.Lookup cont = PreviewTextures.first(pack, true, "assets/minecraft/textures/gui/sprites/hud/heart/container.png");
        if (full.loading() || half.loading() || cont.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        StylePreviews.hudScene(ctx, x, y, w, h);
        if (!full.ready() || !cont.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float cell = Math.min((float)(w - 8) / 5.0f, (float)h * 0.36f);
        float size = cell * 9.0f / 8.0f;
        float sx = (float)x + ((float)w - cell * 4.0f - size) / 2.0f;
        float sy = (float)y + ((float)h - size) / 2.0f;
        float wobble = (float)Math.sin(time * 6.0f) * cell * 0.04f;
        for (int i = 0; i < 5; ++i) {
            float hx = sx + (float)i * cell;
            float hy = sy + (i % 2 == 0 ? wobble : -wobble);
            PreviewTextures.Tex c = cont.tex();
            StylePreviews.blit(ctx, c, hx, hy, size, size, 0, 0, c.width(), c.height(), -1);
            PreviewTextures.Lookup fill = i < 3 ? full : (i == 3 ? half : null);
            if (fill == null || !fill.ready()) continue;
            PreviewTextures.Tex f = fill.tex();
            StylePreviews.blit(ctx, f, hx, hy, size, size, 0, 0, f.width(), f.height(), -1);
        }
    }

    private static void hunger(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        String hud = "assets/minecraft/textures/gui/sprites/hud/";
        PreviewTextures.Lookup full = PreviewTextures.first(pack, true, hud + "food_full.png");
        PreviewTextures.Lookup half = PreviewTextures.first(pack, true, hud + "food_half.png");
        PreviewTextures.Lookup empty = PreviewTextures.first(pack, true, hud + "food_empty.png");
        if (full.loading() || half.loading() || empty.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        StylePreviews.hudScene(ctx, x, y, w, h);
        if (!full.ready() || !empty.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float cell = Math.min((float)(w - 8) / 5.0f, (float)h * 0.36f);
        float size = cell * 9.0f / 8.0f;
        float sx = (float)x + ((float)w - cell * 4.0f - size) / 2.0f;
        float sy = (float)y + ((float)h - size) / 2.0f;
        for (int i = 0; i < 5; ++i) {
            float hx = sx + (float)i * cell;
            PreviewTextures.Tex e = empty.tex();
            StylePreviews.blit(ctx, e, hx, sy, size, size, 0, 0, e.width(), e.height(), -1);
            PreviewTextures.Lookup fill = i >= 2 ? full : (i == 1 ? half : null);
            if (fill == null || !fill.ready()) continue;
            PreviewTextures.Tex f = fill.tex();
            StylePreviews.blit(ctx, f, hx, sy, size, size, 0, 0, f.width(), f.height(), -1);
        }
    }

    private static void katana(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup handle = PreviewTextures.get(pack, KATANA_HANDLE);
        PreviewTextures.Lookup blade = PreviewTextures.get(pack, KATANA_BLADE);
        if (handle.loading() || blade.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!handle.ready() || !blade.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float s = (float)Math.min(w, h) * 0.8f;
        float bob = (float)Math.sin(time * 2.0f) * 1.5f;
        PreviewTextures.Tex a = handle.tex();
        PreviewTextures.Tex b = blade.tex();
        StylePreviews.blitRotated(ctx, a, 0, 0, a.width(), a.width(), (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f + bob, s, s, 0.0f, -1);
        StylePreviews.blitRotated(ctx, b, 0, 0, b.width(), b.width(), (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f + bob, s, s, 0.0f, -1);
    }

    private static void blockBreak(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup stone = PreviewTextures.get(null, "assets/minecraft/textures/block/stone.png");
        PreviewTextures.Lookup[] stages = new PreviewTextures.Lookup[10];
        boolean loading = stone.loading();
        boolean flat = false;
        for (int i = 0; i < 10; ++i) {
            String path = "assets/minecraft/textures/block/destroy_stage_" + i + ".png";
            stages[i] = flat ? PreviewTextures.flatMask(pack, path) : PreviewTextures.first(pack, true, path);
            loading |= stages[i].loading();
        }
        if (loading) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        PreviewTextures.Lookup crack = stages[(int)(time * 3.0f) % 10];
        if (!stone.ready() || !crack.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float s = (float)Math.min(w, h) * 0.72f;
        float bx = (float)x + ((float)w - s) / 2.0f;
        float by = (float)y + ((float)h - s) / 2.0f;
        PreviewTextures.Tex st = stone.tex();
        PreviewTextures.Tex ct = crack.tex();
        StylePreviews.blit(ctx, st, bx, by, s, s, 0, 0, st.width(), st.width(), -1);
        StylePreviews.blit(ctx, ct, bx, by, s, s, 0, 0, ct.width(), ct.width(), -1);
    }

    private static void snow(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup l = PreviewTextures.first(pack, true, SNOW);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        StylePreviews.isoBlock(ctx, l.tex(), l.tex(), x, y, w, h, time, 0.0f, -1);
    }

    private static void cobweb(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup l = PreviewTextures.itemIcon(pack, "cobweb");
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        float s = (float)Math.min(w, h) * 0.72f;
        StylePreviews.blitRotated(ctx, t, 0, 0, t.width(), t.width(), (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f, s, s, 0.0f, -1);
    }

    private static void grassBlock(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        if (pack != null) {
            PreviewTextures.Lookup snowSide = PreviewTextures.get(pack, GRASS_SNOW);
            PreviewTextures.Lookup ownSide = PreviewTextures.get(pack, GRASS_SIDE);
            PreviewTextures.Lookup ownTop = PreviewTextures.get(pack, GRASS_TOP);
            PreviewTextures.Lookup ownOverlay = PreviewTextures.get(pack, GRASS_OVERLAY);
            if (snowSide.loading() || ownSide.loading() || ownTop.loading() || ownOverlay.loading()) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (snowSide.ready() && !ownSide.ready() && !ownTop.ready() && !ownOverlay.ready()) {
                PreviewTextures.Lookup snow = PreviewTextures.first(pack, true, SNOW);
                if (snow.loading()) {
                    StylePreviews.loading(ctx, x, y, w, h, time);
                    return;
                }
                if (snow.ready()) {
                    StylePreviews.isoBlock(ctx, snow.tex(), snowSide.tex(), x, y, w, h, time, 0.0f);
                    return;
                }
            }
        }
        PreviewTextures.Lookup top = PreviewTextures.first(pack, true, GRASS_TOP);
        PreviewTextures.Lookup side = PreviewTextures.first(pack, true, GRASS_SIDE);
        PreviewTextures.Lookup overlay = PreviewTextures.first(pack, true, GRASS_OVERLAY);
        if (top.loading() || side.loading() || overlay.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!top.ready() || !side.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float size = Math.min((float)w * 0.62f, (float)h * 0.8f / 1.06f);
        float topH = size * 0.5f;
        float sideH = size * 0.56f;
        float cx = (float)x + (float)w / 2.0f;
        float y0 = (float)y + ((float)h - topH - sideH) / 2.0f;
        float lx = cx - size / 2.0f;
        float rx = cx + size / 2.0f;
        float my = y0 + topH / 2.0f;
        float by = y0 + topH;
        PreviewTextures.Tex s = side.tex();
        PreviewTextures.Tex t = top.tex();
        int sw = s.width();
        int tw = t.width();
        StylePreviews.blitAffine(ctx, s, 0, 0, sw, sw, lx, my, cx - lx, by - my, 0.0f, sideH, -2960686);
        StylePreviews.blitAffine(ctx, s, 0, 0, sw, sw, cx, by, rx - cx, my - by, 0.0f, sideH, -6513508);
        if (overlay.ready()) {
            PreviewTextures.Tex o = overlay.tex();
            int ow = o.width();
            int green = -7226023;
            StylePreviews.blitAffine(ctx, o, 0, 0, ow, ow, lx, my, cx - lx, by - my, 0.0f, sideH, StylePreviews.multiply(green, -2960686));
            StylePreviews.blitAffine(ctx, o, 0, 0, ow, ow, cx, by, rx - cx, my - by, 0.0f, sideH, StylePreviews.multiply(green, -6513508));
        }
        StylePreviews.blitAffine(ctx, t, 0, 0, tw, tw, lx, my, cx - lx, y0 - my, cx - lx, by - my, -7226023);
    }

    private static int multiply(int a, int b) {
        int r = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
        int g = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
        int bl = (a & 0xFF) * (b & 0xFF) / 255;
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static void isoBlock(GuiGraphics ctx, PreviewTextures.Tex top, PreviewTextures.Tex side, int x, int y, int w, int h, float time, float hover) {
        StylePreviews.isoBlock(ctx, top, side, x, y, w, h, time, hover, -1);
    }

    private static void isoBlock(GuiGraphics ctx, PreviewTextures.Tex top, PreviewTextures.Tex side, int x, int y, int w, int h, float time, float hover, int tint) {
        float size = Math.min((float)w * 0.62f, (float)h * 0.8f / 1.06f);
        float topH = size * 0.5f;
        float sideH = size * 0.56f;
        float cx = (float)x + (float)w / 2.0f;
        float y0 = (float)y + ((float)h - topH - sideH) / 2.0f;
        float lx = cx - size / 2.0f;
        float rx = cx + size / 2.0f;
        float my = y0 + topH / 2.0f;
        float by = y0 + topH;
        int sf = StylePreviews.frame(side, time, 6.0f);
        int tf = StylePreviews.frame(top, time, 8.0f);
        int sw = side.width();
        int tw = top.width();
        StylePreviews.blitAffine(ctx, side, 0, sf * sw, sw, sw, lx, my, cx - lx, by - my, 0.0f, sideH, StylePreviews.multiply(tint, -2960686));
        StylePreviews.blitAffine(ctx, side, 0, sf * sw, sw, sw, cx, by, rx - cx, my - by, 0.0f, sideH, StylePreviews.multiply(tint, -6513508));
        StylePreviews.blitAffine(ctx, top, 0, tf * tw, tw, tw, lx, my, cx - lx, y0 - my, cx - lx, by - my, tint);
    }

    private static void item(GuiGraphics ctx, String pack, String itemId, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup l = PreviewTextures.itemIcon(pack, itemId);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        float s = (float)Math.min(w, h) * 0.72f;
        float bob = (float)Math.sin(time * 2.0f) * 1.5f;
        float tilt = (float)Math.sin(time * 2.6f) * 0.12f * hover;
        int v = StylePreviews.frame(t, time, 10.0f) * t.width();
        StylePreviews.blitRotated(ctx, t, 0, v, t.width(), t.width(), (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f + bob, s, s, tilt, -1);
    }

    private static void tool(GuiGraphics ctx, String pack, String kind, int x, int y, int w, int h, float time, float hover) {
        StylePreviews.pair(ctx, pack, "netherite_" + kind, "diamond_" + kind, x, y, w, h, time, hover);
    }

    private static void pair(GuiGraphics ctx, String pack, String front, String back, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup a = PreviewTextures.itemIcon(pack, front);
        PreviewTextures.Lookup b = PreviewTextures.itemIcon(pack, back);
        if (a.loading() || b.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!a.ready() && !b.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float wiggle = (float)Math.sin(time * 3.0f) * 0.12f * hover;
        float cx = (float)x + (float)w / 2.0f;
        float cy = (float)y + (float)h / 2.0f;
        float s = Math.min((float)w * 0.56f, (float)h * 0.8f);
        if (b.ready()) {
            PreviewTextures.Tex d = b.tex();
            StylePreviews.blitRotated(ctx, d, 0, 0, d.width(), d.width(), cx - s * 0.26f, cy - s * 0.06f, s * 0.86f, s * 0.86f, -wiggle, -3618616);
        }
        if (a.ready()) {
            PreviewTextures.Tex n = a.tex();
            StylePreviews.blitRotated(ctx, n, 0, 0, n.width(), n.width(), cx + s * 0.22f, cy + s * 0.06f, s, s, wiggle, -1);
        }
    }

    private static void elytra(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup l = PreviewTextures.elytraWing(pack);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.item(ctx, pack, "elytra", x, y, w, h, time, hover);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        float wingH = Math.min((float)h * 0.72f, (float)w * 0.8f);
        float wingW = wingH * 0.5f;
        float flap = 0.16f + (float)Math.sin(time * (2.0f + 6.0f * hover)) * (0.03f + 0.07f * hover);
        float cx = (float)x + (float)w / 2.0f;
        float cy = (float)y + (float)h / 2.0f;
        StylePreviews.blitRotated(ctx, t, 0, 0, t.width(), t.height(), cx - wingW * 0.52f, cy, -wingW, wingH, flap, -1);
        StylePreviews.blitRotated(ctx, t, 0, 0, t.width(), t.height(), cx + wingW * 0.52f, cy, wingW, wingH, -flap, -1);
    }

    private static void font(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup l = PreviewTextures.font(pack);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        int[] widths = PreviewTextures.glyphWidths(pack);
        if (!l.ready() || widths == null) {
            if (pack == null) {
                StylePreviews.missing(ctx, x, y, w, h);
                return;
            }
            PreviewTextures.Lookup v = PreviewTextures.font(null);
            int[] vw = PreviewTextures.glyphWidths(null);
            if (v.loading()) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (!v.ready() || vw == null) {
                StylePreviews.missing(ctx, x, y, w, h);
                return;
            }
            StylePreviews.fontText(ctx, v.tex(), vw, x, y, w, h - 8, -9539976, -14277076);
            Font tr = Minecraft.getInstance().font;
            String tag = LookUi.t("symbols only", "nur Symbole");
            float sc = 0.6f;
            LookUi.smallText(ctx, tr, tag, (float)x + ((float)w - (float)tr.width(tag) * sc) / 2.0f, y + h - 8, -6511697, sc, true);
            return;
        }
        StylePreviews.fontText(ctx, l.tex(), widths, x, y, w, h, -1, -12632257);
    }

    private static void fontText(GuiGraphics ctx, PreviewTextures.Tex t, int[] widths, int x, int y, int w, int h, int color, int shadowColor) {
        int cell = Math.max(1, t.width() / 16);
        String[] lines = new String[]{"Abc", "123!"};
        float gap = (float)cell / 8.0f;
        float widest = 0.0f;
        for (String line : lines) {
            float lw = 0.0f;
            for (char ch : line.toCharArray()) {
                lw += (float)widths[ch & 0xFF] + gap;
            }
            widest = Math.max(widest, lw);
        }
        float s = Math.min((float)w * 0.82f / widest, (float)h * 0.8f / ((float)cell * 2.2f));
        float lineH = (float)cell * s * 1.15f;
        float y0 = (float)y + ((float)h - lineH * 2.0f + (float)cell * s * 0.15f) / 2.0f;
        float shadow = gap * s;
        for (int i = 0; i < lines.length; ++i) {
            float lw = 0.0f;
            for (char ch : lines[i].toCharArray()) {
                lw += (float)widths[ch & 0xFF] + gap;
            }
            float cx = (float)x + ((float)w - lw * s) / 2.0f;
            float cy = y0 + (float)i * lineH;
            for (char ch : lines[i].toCharArray()) {
                int code = ch & 0xFF;
                int gw = Math.max(1, widths[code]);
                int u = code % 16 * cell;
                int v = code / 16 * cell;
                StylePreviews.blit(ctx, t, cx + shadow, cy + shadow, (float)gw * s, (float)cell * s, u, v, gw, cell, shadowColor);
                StylePreviews.blit(ctx, t, cx, cy, (float)gw * s, (float)cell * s, u, v, gw, cell, color);
                cx += ((float)widths[code] + gap) * s;
            }
        }
    }

    private static void fire(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        PreviewTextures.Lookup fire0 = PreviewTextures.first(pack, false, FIRE, FIRE_1);
        PreviewTextures.Lookup fire1 = PreviewTextures.first(pack, false, FIRE_1, FIRE);
        PreviewTextures.Lookup rack = PreviewTextures.get(null, NETHERRACK);
        if (fire0.loading() || fire1.loading() || rack.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!fire0.ready() || !rack.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        float size = Math.min((float)w * 0.6f, (float)h * 0.94f / 1.72f);
        float topH = size * 0.5f;
        float sideH = size * 0.56f;
        float fireH = sideH * 1.15f;
        float cx = (float)x + (float)w / 2.0f;
        float y0 = (float)y + ((float)h - fireH - topH - sideH) / 2.0f + fireH;
        float lx = cx - size / 2.0f;
        float rx = cx + size / 2.0f;
        float my = y0 + topH / 2.0f;
        float by = y0 + topH;
        PreviewTextures.Tex r = rack.tex();
        int rs = r.width();
        StylePreviews.blitAffine(ctx, r, 0, 0, rs, rs, lx, my, cx - lx, by - my, 0.0f, sideH, -3618616);
        StylePreviews.blitAffine(ctx, r, 0, 0, rs, rs, cx, by, rx - cx, my - by, 0.0f, sideH, -6908266);
        StylePreviews.blitAffine(ctx, r, 0, 0, rs, rs, lx, my, cx - lx, y0 - my, cx - lx, by - my, -1);
        PreviewTextures.Tex a = fire0.tex();
        PreviewTextures.Tex b = fire1.ready() ? fire1.tex() : a;
        StylePreviews.flame(ctx, a, time, lx, my, cx, y0, fireH, -4934476);
        StylePreviews.flame(ctx, b, time + 0.37f, cx, y0, rx, my, fireH, -4934476);
        StylePreviews.flame(ctx, b, time + 0.71f, lx, my, cx, by, fireH, -1);
        StylePreviews.flame(ctx, a, time + 0.19f, cx, by, rx, my, fireH, -1);
    }

    private static void flame(GuiGraphics ctx, PreviewTextures.Tex t, float time, float x1, float y1, float x2, float y2, float height, int color) {
        int v = StylePreviews.frame(t, time, 18.0f) * t.width();
        StylePreviews.blitAffine(ctx, t, 0, v, t.width(), t.width(), x1, y1 - height, x2 - x1, y2 - y1, 0.0f, height, color);
    }

    private static final java.util.Map<String, Identifier[]> VANILLA_ARMOR = new java.util.HashMap<String, Identifier[]>();

    /** Minecraft's own armour sheets of a material: {body, leggings}; null where Minecraft has none (turtle leggings). */
    private static Identifier[] vanillaArmor(String material) {
        Identifier[] ids = VANILLA_ARMOR.get(material);
        if (ids == null) {
            boolean legs = !material.startsWith("turtle");
            ids = new Identifier[]{Identifier.withDefaultNamespace("textures/entity/equipment/humanoid/" + material + ".png"),
                legs ? Identifier.withDefaultNamespace("textures/entity/equipment/humanoid_leggings/" + material + ".png") : null};
            VANILLA_ARMOR.put(material, ids);
        }
        return ids;
    }

    private static void armor(GuiGraphics ctx, String pack, String[] materials, int x, int y, int w, int h, float time, float hover) {
        for (String m : materials) {
            PreviewTextures.Lookup body = PreviewTextures.get(pack, ARMOR + m + ".png");
            PreviewTextures.Lookup legs = PreviewTextures.get(pack, LEGGINGS + m + ".png");
            if (body.loading() || legs.loading()) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (!body.ready() && !legs.ready()) continue;
            int tint = "leather".equals(m) ? -6264769 : -1;
            float scale = Math.min((float)h * 0.96f / 2.0f, (float)w * 0.9f);
            // A style with only one sheet (a helmet / chestplate / boots style, or a leggings style): the other pieces
            // are Minecraft's own of that material, as in the game (before, the bare skin showed: jeans or the shirt).
            Identifier[] own = StylePreviews.vanillaArmor(m);
            Identifier bodyId = body.ready() ? body.tex().id() : own[0];
            Identifier legsId = legs.ready() ? legs.tex().id() : own[1];
            StylePreviews.model(ctx, ModelPreviewState.Kind.ARMOR, bodyId, legsId, DefaultPlayerSkin.getDefaultTexture(), tint, time, hover, x, y, w, h, scale);
            return;
        }
        StylePreviews.missing(ctx, x, y, w, h);
    }

    private static void modelItem(GuiGraphics ctx, String pack, String model, int x, int y, int w, int h, float time, float hover) {
        PreviewTextures.Lookup l = PreviewTextures.modelIcon(pack, model);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        float s = (float)Math.min(w, h) * 0.72f;
        float bob = (float)Math.sin(time * 2.0f) * 1.5f;
        float tilt = (float)Math.sin(time * 2.6f) * 0.12f * hover;
        StylePreviews.blitRotated(ctx, t, 0, 0, t.width(), t.width(), (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f + bob, s, s, tilt, -1);
    }

    private static void glint(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        Identifier texture;
        if (false) {
            texture = null;
            if (texture == null) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
        } else {
            PreviewTextures.Lookup l = PreviewTextures.get(pack, GLINT);
            if (l.loading()) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (!l.ready()) {
                StylePreviews.missing(ctx, x, y, w, h);
                return;
            }
            texture = l.tex().id();
        }
        float scale = Math.min((float)h * 0.96f / 2.0f, (float)w * 0.9f);
        StylePreviews.model(ctx, ModelPreviewState.Kind.GLINT, texture, null, DefaultPlayerSkin.getDefaultTexture(), -1, time, hover, x, y, w, h, scale);
    }

    private static void inventory(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        int rh;
        int rw;
        PreviewTextures.Tex t;
        PreviewTextures.Lookup inv = PreviewTextures.get(pack, INVENTORY);
        PreviewTextures.Lookup chest = PreviewTextures.get(pack, CHEST_GUI);
        if (inv.loading() || chest.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (inv.ready()) {
            t = inv.tex();
            rw = 176;
            rh = 166;
        } else if (chest.ready()) {
            t = chest.tex();
            rw = 176;
            rh = 222;
        } else {
            StylePreviews.hudScene(ctx, x, y, w, h);
            ctx.fill(x, y, x + w, y + h, -1609560044);
            Font tr = Minecraft.getInstance().font;
            String msg = LookUi.t("details only", "nur Details");
            float sc = 0.75f;
            LookUi.smallText(ctx, tr, msg, (float)x + ((float)w - (float)tr.width(msg) * sc) / 2.0f, (float)y + (float)h / 2.0f - 3.0f, -6511697, sc, false);
            return;
        }
        StylePreviews.hudScene(ctx, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, -1609560044);
        float k = (float)t.width() / 256.0f;
        float s = Math.min((float)(w - 4) / (float)rw, (float)(h - 4) / (float)rh);
        float dw = (float)rw * s;
        float dh = (float)rh * s;
        float gx = (float)x + ((float)w - dw) / 2.0f;
        float gy = (float)y + ((float)h - dh) / 2.0f;
        StylePreviews.blit(ctx, t, gx, gy, dw, dh, 0, 0, Math.round((float)rw * k), Math.round((float)rh * k), -1);
        boolean chestGui = rh == 222;
        Item[] hotbar = new Item[]{Items.NETHERITE_SWORD, Items.END_CRYSTAL, Items.OBSIDIAN, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE};
        int hotbarY = chestGui ? 198 : 142;
        for (int i = 0; i < hotbar.length; ++i) {
            StylePreviews.slotItem(ctx, hotbar[i], gx, gy, s, 8 + 18 * i, hotbarY);
        }
        if (!chestGui) {
            Item[] armor = new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
            for (int i = 0; i < armor.length; ++i) {
                StylePreviews.slotItem(ctx, armor[i], gx, gy, s, 8, 8 + 18 * i);
            }
            StylePreviews.slotItem(ctx, Items.TOTEM_OF_UNDYING, gx, gy, s, 77, 62);
        }
    }

    private static void slotItem(GuiGraphics ctx, Item item, float gx, float gy, float s, int sx, int sy) {
        Matrix3x2fStack m = ctx.pose();
        m.pushMatrix();
        m.translate(gx + (float)sx * s, gy + (float)sy * s);
        m.scale(s, s);
        LookUi.item(ctx, item, 0, 0);
        m.popMatrix();
    }

    public static void hitPreview(GuiGraphics ctx, int x, int y, int w, int h) {
        float time = (float)Util.getMillis() / 1000.0f;
        float scale = Math.min((float)h * 0.92f / 2.0f, (float)w * 0.9f);
        StylePreviews.model(ctx, ModelPreviewState.Kind.HIT, null, null, DefaultPlayerSkin.getDefaultTexture(), -1, time, 0.0f, x, y, w, h, scale);
    }

    public static void cosmeticPreview(GuiGraphics ctx, int x, int y, int w, int h, String ids, float yaw) {
        float scale;
        float time = (float)Util.getMillis() / 1000.0f;
        Identifier skin = DefaultPlayerSkin.getDefaultTexture();
        int slim = 0;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            PlayerSkin s = player.getSkin();
            skin = s.body().texturePath();
            int n = slim = s.model() == PlayerModelType.SLIM ? 1 : 0;
        }
        scale = ids.startsWith("!") ? Math.min((float)h * 0.85f / 1.25f, (float)w * 0.62f) : (ids.startsWith("^") ? Math.min((float)h * 0.92f / 2.9f, (float)w * 0.7f) : Math.min((float)h * 0.92f / 2.6f, (float)w * 0.7f));
        if (!ids.startsWith("!")) {
            if (ids.contains("wing")) {
                scale = Math.min(scale, (float)w * 0.385f);
            }
        }
        StylePreviews.model(ctx, ModelPreviewState.Kind.COSMETIC, null, null, skin, slim, time, yaw, x, y, w, h, scale, ids);
    }

    public static void petHatPreview(GuiGraphics ctx, int x, int y, int w, int h, String pet, String hat, String extra, float yaw) {
        float time = (float)Util.getMillis() / 1000.0f;
        StylePreviews.model(ctx, ModelPreviewState.Kind.COSMETIC, null, null, DefaultPlayerSkin.getDefaultTexture(), 0, time, yaw, x, y, w, h, Math.min(w, h), "%" + pet + "|" + (hat == null ? "" : hat) + "|" + (extra == null ? "" : extra));
    }

    public static void emotePreview(GuiGraphics ctx, int x, int y, int w, int h, String emote, float time, float yaw) {
        Identifier skin = DefaultPlayerSkin.getDefaultTexture();
        int slim = 0;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            PlayerSkin s = player.getSkin();
            skin = s.body().texturePath();
            slim = s.model() == PlayerModelType.SLIM ? 1 : 0;
        }
        StylePreviews.model(ctx, ModelPreviewState.Kind.EMOTE, null, null, skin, slim, time, yaw, x, y, w, h, Math.min((float)h / 2.62f, (float)w / 2.25f), emote);
    }

    /** Visuals > Armor Glint: a stand-in in diamond armour with the real worn glint of kind 1 (Blast Prot) or 2 (Prot). */
    public static void armorGlintFigure(GuiGraphics ctx, int kind, int x, int y, int w, int h, float time) {
        float scale = Math.min((float)h * 0.80f / 2.0f, (float)w * 0.78f);
        StylePreviews.model(ctx, ModelPreviewState.Kind.ARMOR_GLINT, null, null, DefaultPlayerSkin.getDefaultTexture(), kind, time, 0.0f, x, y, w, h, scale);
    }

    private static void model(GuiGraphics ctx, ModelPreviewState.Kind kind, Identifier tex, Identifier tex2, Identifier skin, int tint, float time, float hover, int x, int y, int w, int h, float scale) {
        StylePreviews.model(ctx, kind, tex, tex2, skin, tint, time, hover, x, y, w, h, scale, null);
    }

    private static void model(GuiGraphics ctx, ModelPreviewState.Kind kind, Identifier tex, Identifier tex2, Identifier skin, int tint, float time, float hover, int x, int y, int w, int h, float scale, String extra) {
        Matrix3x2fStack m = ctx.pose();
        Vector2f a = m.transformPosition((float)x, (float)y, new Vector2f());
        Vector2f b = m.transformPosition((float)(x + w), (float)(y + h), new Vector2f());
        float s = (float)Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01());
        ctx.guiRenderState.submitPicturesInPictureState((PictureInPictureRenderState)new ModelPreviewState(kind, tex, tex2, skin, tint, time, hover, Math.round(a.x), Math.round(a.y), Math.round(b.x), Math.round(b.y), scale * s, extra, ctx.scissorStack.peek()));
    }

    private static void shield(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time, float hover) {
        String tag;
        PreviewTextures.Lookup l = PreviewTextures.first(pack, false, SHIELD, SHIELD_26, SHIELD_BASE, SHIELD_BASE_26, SHIELD_ITEM, SHIELD_ITEM_BASE);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        float tilt = (float)Math.sin(time * 2.0f) * 0.1f * hover;
        if (l.ready()) {
            StylePreviews.shieldLayer(ctx, l.tex(), x, y, w, h, tilt, -1);
            return;
        }
        PreviewTextures.Lookup frame = PreviewTextures.first(null, false, SHIELD_BASE, SHIELD_BASE_26);
        PreviewTextures.Lookup base = PreviewTextures.get(pack, "assets/minecraft/textures/entity/shield/base.png");
        PreviewTextures.Lookup icon = PreviewTextures.get(pack, "assets/minecraft/textures/entity/shield/creeper.png");
        if (frame.loading() || base.loading() || icon.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!frame.ready()) {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        if (base.ready()) {
            StylePreviews.shieldLayer(ctx, frame.tex(), x, y, w, h, tilt, -1);
            StylePreviews.shieldLayer(ctx, base.tex(), x, y, w, h, tilt, -986896);
            if (icon.ready()) {
                StylePreviews.shieldLayer(ctx, icon.tex(), x, y, w, h, tilt, -14013903);
            }
            tag = LookUi.t("Banner patterns", "Banner-Muster");
        } else if (PreviewTextures.has(pack, "assets/minecraft/models/item/shield.json") || PreviewTextures.has(pack, "assets/minecraft/items/shield.json")) {
            PreviewTextures.Lookup plain = PreviewTextures.first(null, false, SHIELD, SHIELD_26);
            if (plain.loading()) {
                StylePreviews.loading(ctx, x, y, w, h, time);
                return;
            }
            if (!plain.ready()) {
                StylePreviews.missing(ctx, x, y, w, h);
                return;
            }
            StylePreviews.shieldLayer(ctx, plain.tex(), x, y, w, h, tilt, -5197640);
            tag = LookUi.t("Position in hand", "Lage in der Hand");
        } else {
            StylePreviews.missing(ctx, x, y, w, h);
            return;
        }
        Font tr = Minecraft.getInstance().font;
        float sc = 0.6f;
        LookUi.smallText(ctx, tr, tag, (float)x + ((float)w - (float)tr.width(tag) * sc) / 2.0f, y + h - 6, -6511697, sc, true);
    }

    private static void shieldLayer(GuiGraphics ctx, PreviewTextures.Tex t, int x, int y, int w, int h, float tilt, int color) {
        int k = Math.max(1, t.width() / 64);
        float sh = (float)h * 0.84f;
        float sw = sh * 12.0f / 22.0f;
        StylePreviews.blitRotated(ctx, t, k, k, 12 * k, 22 * k, (float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f, sw, sh, tilt, color);
    }

    /** A sky style Astra tints itself (no sky files): the vanilla sky card in the style's colours. */
    public static void skyTinted(GuiGraphics ctx, java.util.function.IntUnaryOperator op, int x, int y, int w, int h) {
        java.util.function.IntUnaryOperator o = op == null ? c -> c : op;
        ctx.fillGradient(x, y, x + w, y + h, 0xFF000000 | o.applyAsInt(-12619823), 0xFF000000 | o.applyAsInt(-5715980));
        int sx = x + w - 22;
        int sy = y + 8;
        ctx.fill(sx - 3, sy - 3, sx + 13, sy + 13, 822081474);
        ctx.fill(sx, sy, sx + 10, sy + 10, 0xFF000000 | o.applyAsInt(-3416));
    }

    private static void sky(GuiGraphics ctx, String pack, int x, int y, int w, int h, float time) {
        if (pack == null) {
            ctx.fillGradient(x, y, x + w, y + h, -12619823, -5715980);
            int sx = x + w - 22;
            int sy = y + 8;
            ctx.fill(sx - 3, sy - 3, sx + 13, sy + 13, 822081474);
            ctx.fill(sx, sy, sx + 10, sy + 10, -3416);
            return;
        }
        PreviewTextures.Lookup l = PreviewTextures.sky(pack);
        if (l.loading()) {
            StylePreviews.loading(ctx, x, y, w, h, time);
            return;
        }
        if (!l.ready()) {
            ctx.fillGradient(x, y, x + w, y + h, -14932941, -13813166);
            Font tr = Minecraft.getInstance().font;
            String msg = LookUi.t("images missing", "Bilder fehlen");
            float sc = 0.75f;
            LookUi.smallText(ctx, tr, msg, (float)x + ((float)w - (float)tr.width(msg) * sc) / 2.0f, (float)y + (float)h / 2.0f - 3.0f, -680437, sc, true);
            return;
        }
        PreviewTextures.Tex t = l.tex();
        if (t.width() == t.height() * 3) {
            float cycle = time / 3.0f;
            int cur = Math.floorMod((int)Math.floor(cycle), 3);
            int next = (cur + 1) % 3;
            float f = cycle - (float)Math.floor(cycle);
            float mix = f < 0.8f ? 0.0f : (f - 0.8f) / 0.2f;
            int s = t.height();
            int u0 = Math.max(0, (s - Math.round((float)(s * w) / (float)h)) / 2);
            int uw = s - 2 * u0;
            StylePreviews.blit(ctx, t, x, y, w, h, cur * s + u0, 0, uw, s, -1);
            if (mix > 0.0f) {
                StylePreviews.blit(ctx, t, x, y, w, h, next * s + u0, 0, uw, s, LookUi.withAlpha(-1, mix));
            }
            String[][] names = new String[][]{{"Day", "Tag"}, {"Sunset", "Abend"}, {"Night", "Nacht"}};
            String[] name = names[mix > 0.5f ? next : cur];
            Font tr = Minecraft.getInstance().font;
            LookUi.smallText(ctx, tr, LookUi.t(name[0], name[1]), x + 3, y + h - 8, -520093697, 0.6f, true);
            return;
        }
        ctx.fillGradient(x, y, x + w, y + h, -16052190, -14536614);
        float boxAspect = (float)w / (float)h;
        int rw = t.width();
        int rh = t.height();
        int u = 0;
        int v = 0;
        if ((float)rw / (float)rh > boxAspect) {
            int cw = Math.max(1, Math.round((float)rh * boxAspect));
            u = (rw - cw) / 2;
            rw = cw;
        } else {
            int chh = Math.max(1, Math.round((float)rw / boxAspect));
            v = (rh - chh) / 2;
            rh = chh;
        }
        StylePreviews.blit(ctx, t, x, y, w, h, u, v, rw, rh, -1);
    }

    private static PreviewTextures.Tex spot() {
        if (spotTex == null) {
            NativeImage img = new NativeImage(64, 64, true);
            float c = 31.5f;
            for (int py = 0; py < 64; ++py) {
                for (int px = 0; px < 64; ++px) {
                    float d = (float)Math.sqrt(((float)px - c) * ((float)px - c) + ((float)py - c) * ((float)py - c)) / 32.0f;
                    float a = Math.max(0.0f, 1.0f - d);
                    a = a * a * (3.0f - 2.0f * a);
                    img.setPixel(px, py, Math.round(a * 255.0f) << 24 | 0xFFFFFF);
                }
            }
            Identifier id = Identifier.fromNamespaceAndPath((String)"astra", (String)"look_preview/spot");
            Minecraft.getInstance().getTextureManager().register(id, com.astra.compat.Gui.dynamicTexture("Astra look spot", img));
            spotTex = new PreviewTextures.Tex(id, 64, 64);
        }
        return spotTex;
    }

    private static void loading(GuiGraphics ctx, int x, int y, int w, int h, float time) {
        int cx = x + w / 2;
        int cy = y + h / 2;
        for (int i = 0; i < 3; ++i) {
            float a = 0.25f + 0.75f * (0.5f + 0.5f * (float)Math.sin(time * 6.0f - (float)i * 0.9f));
            int dx = cx - 7 + i * 6;
            ctx.fill(dx, cy - 1, dx + 3, cy + 2, LookUi.withAlpha(LookUi.accentSoft(), a));
        }
    }

    private static void missing(GuiGraphics ctx, int x, int y, int w, int h) {
        if (missingForTest != null && currentForTest != null) {
            missingForTest.add(currentForTest);
        }
        Font tr = Minecraft.getInstance().font;
        ctx.drawString(tr, "?", x + (w - tr.width("?")) / 2, y + h / 2 - 4, -10525067, false);
    }

    private static int frame(PreviewTextures.Tex t, float time, float fps) {
        int frames = t.frames();
        return frames <= 1 ? 0 : (int)(time * fps) % frames;
    }

    private static void blit(GuiGraphics ctx, PreviewTextures.Tex t, float x, float y, float w, float h, int u, int v, int rw, int rh, int color) {
        Matrix3x2fStack m = ctx.pose();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(w / (float)rw, h / (float)rh);
        ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, (float)u, (float)v, rw, rh, rw, rh, t.width(), t.height(), color);
        m.popMatrix();
    }

    private static void blitRotated(GuiGraphics ctx, PreviewTextures.Tex t, int u, int v, int rw, int rh, float cx, float cy, float w, float h, float angle, int color) {
        boolean mirror = w < 0.0f;
        w = Math.abs(w);
        Matrix3x2fStack m = ctx.pose();
        m.pushMatrix();
        m.translate(cx, cy);
        m.rotate(angle);
        m.translate(-w / 2.0f, -h / 2.0f);
        m.scale(w / (float)rw, h / (float)rh);
        if (mirror) {
            ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, (float)(u + rw), (float)v, rw, rh, -rw, rh, t.width(), t.height(), color);
        } else {
            ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, (float)u, (float)v, rw, rh, rw, rh, t.width(), t.height(), color);
        }
        m.popMatrix();
    }

    private static void blitAffine(GuiGraphics ctx, PreviewTextures.Tex t, int u, int v, int rw, int rh, float ox, float oy, float axX, float axY, float ayX, float ayY, int color) {
        Matrix3x2fStack m = ctx.pose();
        m.pushMatrix();
        m.mul((Matrix3x2fc)new Matrix3x2f(axX / (float)rw, axY / (float)rw, ayX / (float)rh, ayY / (float)rh, ox, oy));
        ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, (float)u, (float)v, rw, rh, rw, rh, t.width(), t.height(), color);
        m.popMatrix();
    }

    /** The kinds of preview scene (one per style category). */
    public static enum Kind {
        ANCHOR, ARMOR, ARROW, BLOCKBREAK, BOW, COBWEB, CROSSBOW, CROSSHAIR, CRYSTAL, DEEPSLATE, DIAMOND_ARMOR, DIAMOND_AXE, DIAMOND_PICKAXE, DIAMOND_SHOVEL, DIAMOND_SWORD, EGAPPLE, ELYTRA, FIRE, FIREWORK, FONT, GAPPLE, GLINT, GLOWSTONE, GRASS, GUI, HEARTS, HOTBAR, HUNGER, INVENTORY, LEVER, LIQUID, MACE, NETHERITE_ARMOR, NETHERITE_AXE, NETHERITE_PICKAXE, NETHERITE_SHOVEL, NETHERITE_SWORD, OBSIDIAN, ORE, PARTICLE, PEARL, POTION, SHIELD, SKY, SNOW, STONE, TNT, TOTEM, TRIDENT, WINDCHARGE, XPBOTTLE;
    }

    /** The preview scene for an Astra category (null = none of these). */
    public static Kind of(com.astra.Category c) {
        return switch (c) {
            case END_CRYSTAL -> Kind.CRYSTAL;
            case RESPAWN_ANCHOR -> Kind.ANCHOR;
            case GLOWSTONE -> Kind.GLOWSTONE;
            case COBWEB -> Kind.COBWEB;
            case TOTEM -> Kind.TOTEM;
            case TOTEM_SIZE -> Kind.TOTEM;
            case OBSIDIAN -> Kind.OBSIDIAN;
            case ENDER_PEARL -> Kind.PEARL;
            case GOLDEN_APPLE -> Kind.GAPPLE;
            case FIRE -> Kind.FIRE;
            case GLINT -> Kind.GLINT;
            case SKY -> Kind.SKY;
            case CROSSHAIR -> Kind.CROSSHAIR;
            case SHIELD -> Kind.SHIELD;
            case NETHERITE_SWORD -> Kind.NETHERITE_SWORD;
            case NETHERITE_PICKAXE -> Kind.NETHERITE_PICKAXE;
            case NETHERITE_AXE -> Kind.NETHERITE_AXE;
            case NETHERITE_SHOVEL -> Kind.NETHERITE_SHOVEL;
            case MACE -> Kind.MACE;
            case NETHERITE_HELMET -> Kind.NETHERITE_ARMOR;
            case NETHERITE_CHESTPLATE -> Kind.NETHERITE_ARMOR;
            case NETHERITE_LEGGINGS -> Kind.NETHERITE_ARMOR;
            case NETHERITE_BOOTS -> Kind.NETHERITE_ARMOR;
            case DIAMOND_SWORD -> Kind.DIAMOND_SWORD;
            case DIAMOND_PICKAXE -> Kind.DIAMOND_PICKAXE;
            case DIAMOND_AXE -> Kind.DIAMOND_AXE;
            case DIAMOND_SHOVEL -> Kind.DIAMOND_SHOVEL;
            case DIAMOND_HELMET -> Kind.DIAMOND_ARMOR;
            case DIAMOND_CHESTPLATE -> Kind.DIAMOND_ARMOR;
            case DIAMOND_LEGGINGS -> Kind.DIAMOND_ARMOR;
            case DIAMOND_BOOTS -> Kind.DIAMOND_ARMOR;
            case GUI -> Kind.INVENTORY;
            case HEARTS -> Kind.HEARTS;
            case HUNGER -> Kind.HUNGER;
            case HOTBAR -> Kind.HOTBAR;
            case TNT -> Kind.TNT;
            case SNOW -> Kind.SNOW;
            case WIND_CHARGE -> Kind.WINDCHARGE;
            case XP_BOTTLE -> Kind.XPBOTTLE;
            case TRIDENT -> Kind.TRIDENT;
            case DEEPSLATE -> Kind.DEEPSLATE;
            case STONE -> Kind.STONE;
            case ORES -> Kind.ORE;
            case ELYTRA -> Kind.ELYTRA;
            case FONT -> Kind.FONT;
            case BOW -> Kind.BOW;
            case BLOCK_BREAKING -> Kind.BLOCKBREAK;
            case BUTTONS -> Kind.GUI;
            case WATER_LAVA -> Kind.LIQUID;
            case ARROWS -> Kind.ARROW;
            case POTIONS -> Kind.POTION;
            case PARTICLES -> Kind.PARTICLE;
            case LEVER -> Kind.LEVER;
            default -> null;
        };
    }

    private StylePreviews() {
    }

    private record ParticleInfo(List<String> names, int invisible) {
    }
}
