package com.astra;

import java.util.Random;
import java.util.Vector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;

/**
 * Astra's AppleSkin module: the HUD parts of AppleSkin by squeek502 (Unlicense / public domain,
 * see licenses/appleskin-Unlicense.txt), ported to Astra with the same behaviour and icons —
 * saturation over the hunger bar, the hunger / saturation / health held food would give (flashing
 * like the original), the exhaustion underlay, and the same shaking as vanilla's icons.
 */
public final class AppleSkin {
   public static final Identifier ICONS = Identifier.fromNamespaceAndPath("astra", "textures/appleskin/icons.png");
   public static final Identifier HUNGER_OUTLINE = Identifier.fromNamespaceAndPath("astra", "appleskin/tooltip_hunger_outline");
   static final Identifier FOOD_EMPTY_HUNGER = Identifier.withDefaultNamespace("hud/food_empty_hunger");
   static final Identifier FOOD_HALF_HUNGER = Identifier.withDefaultNamespace("hud/food_half_hunger");
   static final Identifier FOOD_FULL_HUNGER = Identifier.withDefaultNamespace("hud/food_full_hunger");
   static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
   static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
   static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
   private static final Identifier HEART_HARDCORE_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container_hardcore");
   private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HEART_HARDCORE_FULL = Identifier.withDefaultNamespace("hud/heart/hardcore_full");
   private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier HEART_HARDCORE_HALF = Identifier.withDefaultNamespace("hud/heart/hardcore_half");
   public static final float REGEN_EXHAUSTION_INCREMENT = 6.0F;
   public static final float MAX_EXHAUSTION = 4.0F;
   private static final float MAX_FLASH_ALPHA = 0.65F;

   private static float unclampedFlashAlpha;
   private static float flashAlpha;
   private static byte alphaDir = 1;

   private AppleSkin() {
   }

   public static boolean on() {
      return MiniMods.foodInfo();
   }

   static int argb(float r, float g, float b, float a) {
      return Mth.floor(a * 255.0) << 24 | Mth.floor(r * 255.0) << 16 | Mth.floor(g * 255.0) << 8 | Mth.floor(b * 255.0);
   }

   static Identifier foodTexture(boolean rotten, int type) {
      return switch (type) {
         case 0 -> rotten ? FOOD_EMPTY_HUNGER : FOOD_EMPTY;
         case 1 -> rotten ? FOOD_HALF_HUNGER : FOOD_HALF;
         default -> rotten ? FOOD_FULL_HUNGER : FOOD_FULL;
      };
   }

   private static Identifier heartTexture(boolean hardcore, int type) {
      return switch (type) {
         case 0 -> hardcore ? HEART_HARDCORE_CONTAINER : HEART_CONTAINER;
         case 1 -> hardcore ? HEART_HARDCORE_FULL : HEART_FULL;
         default -> hardcore ? HEART_HARDCORE_HALF : HEART_HALF;
      };
   }

   private static int guiTicks() {
      //#if MC >= 26.1
      //$$ return Minecraft.getInstance().gui.hud.getGuiTicks();
      //#else
      return Minecraft.getInstance().gui.getGuiTicks();
      //#endif
   }

   // --- food helpers ---------------------------------------------------------------------------------

   public static boolean isFood(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.has(DataComponents.FOOD) && stack.has(DataComponents.CONSUMABLE);
   }

   public static FoodProperties food(ItemStack stack) {
      return stack.get(DataComponents.FOOD);
   }

   static Consumable consumable(ItemStack stack) {
      Consumable c = stack.get(DataComponents.CONSUMABLE);
      return c != null ? c : net.minecraft.world.item.component.Consumables.DEFAULT_FOOD;
   }

   /** Food that gives a harmful effect (rotten flesh, raw chicken…): drawn with the hunger icons. */
   static boolean isRotten(Consumable consumable) {
      for (ConsumeEffect effect : consumable.onConsumeEffects()) {
         if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
            for (MobEffectInstance e : apply.effects()) {
               if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   /** Exhaustion: singleplayer reads the server player, servers with AppleSkin sync send it (else 0). */
   public static float exhaustion(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getSingleplayerServer() != null) {
         net.minecraft.server.level.ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
         if (sp != null) {
            return ((com.astra.mixin.FoodDataAccessor)sp.getFoodData()).astra$exhaustion();
         }
      }

      return Math.max(0.0F, AppleSkinSync.exhaustion());
   }

   public static float estimatedHealthIncrement(Player player, FoodProperties food, Consumable consumable) {
      if (!player.isHurt()) {
         return 0.0F;
      }

      FoodData stats = player.getFoodData();
      int foodLevel = Math.min(stats.getFoodLevel() + food.nutrition(), 20);
      float health = 0.0F;
      if (foodLevel >= 18.0F && AppleSkinSync.naturalRegen()) {
         float saturation = Math.min(stats.getSaturationLevel() + food.saturation(), (float)foodLevel);
         health = estimatedHealthIncrement(foodLevel, saturation, exhaustion(player));
      }

      outer:
      for (ConsumeEffect effect : consumable.onConsumeEffects()) {
         if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
            for (MobEffectInstance e : apply.effects()) {
               if (e.getEffect() == MobEffects.REGENERATION) {
                  health += (float)Math.floor(e.getDuration() / (double)Math.max(50 >> e.getAmplifier(), 1));
                  continue outer;
               }
            }
         }
      }

      return health;
   }

   static float estimatedHealthIncrement(int foodLevel, float saturationLevel, float exhaustionLevel) {
      float health = 0.0F;
      if (!Float.isFinite(exhaustionLevel) || !Float.isFinite(saturationLevel)) {
         return 0.0F;
      }

      while (foodLevel >= 18) {
         while (exhaustionLevel > MAX_EXHAUSTION) {
            exhaustionLevel -= MAX_EXHAUSTION;
            if (saturationLevel > 0.0F) {
               saturationLevel = Math.max(saturationLevel - 1.0F, 0.0F);
            } else {
               --foodLevel;
            }
         }

         if (foodLevel >= 20 && Float.compare(saturationLevel, Float.MIN_NORMAL) > 0) {
            float limited = Math.min(saturationLevel, REGEN_EXHAUSTION_INCREMENT);
            float untilAboveMax = Math.nextUp(MAX_EXHAUSTION) - exhaustionLevel;
            int iterations = Math.max(1, (int)Math.ceil(untilAboveMax / limited));
            health += limited / REGEN_EXHAUSTION_INCREMENT * iterations;
            exhaustionLevel += limited * iterations;
         } else if (foodLevel >= 18) {
            health += 1.0F;
            exhaustionLevel += REGEN_EXHAUSTION_INCREMENT;
         }
      }

      return health;
   }

   // --- flashing (client tick) ------------------------------------------------------------------------

   public static void tick() {
      unclampedFlashAlpha += alphaDir * 0.125F;
      if (unclampedFlashAlpha >= 1.5F) {
         alphaDir = -1;
      } else if (unclampedFlashAlpha <= -0.5F) {
         alphaDir = 1;
      }

      flashAlpha = Math.max(0.0F, Math.min(1.0F, unclampedFlashAlpha)) * MAX_FLASH_ALPHA;
   }

   private static void resetFlash() {
      flashAlpha = 0.0F;
      unclampedFlashAlpha = 0.0F;
      alphaDir = 1;
   }

   // --- the food held (main hand, else off hand) ---------------------------------------------------------

   private record Held(ItemStack stack, FoodProperties food, Consumable consumable) {
   }

   private static Held held;
   private static int heldTick = -1;

   private static Held held(Player player) {
      int t = guiTicks();
      if (t != heldTick) {
         heldTick = t;
         held = null;
         ItemStack item = player.getMainHandItem();
         boolean can = isFood(item) && player.canEat(food(item).canAlwaysEat());
         if (!can) {
            item = player.getOffhandItem();
            can = isFood(item) && player.canEat(food(item).canAlwaysEat());
         }

         if (can && !item.isEmpty()) {
            held = new Held(item, food(item), consumable(item));
         }
      }

      return held;
   }

   // --- where each icon is (vanilla's rows and shaking) ------------------------------------------------

   private static final class Point {
      int x;
      int y;
   }

   private static final Vector<Point> FOOD_OFFSETS = new Vector<>();
   private static final Vector<Point> HEALTH_OFFSETS = new Vector<>();
   private static final Random RANDOM = new Random();
   private static int offsetsTick = -1;

   private static void offsets(Player player) {
      int guiTicks = guiTicks();
      if (guiTicks == offsetsTick) {
         return;
      }

      offsetsTick = guiTicks;
      float absorption = (float)Math.ceil(player.getAbsorptionAmount());
      int healthBars = (int)Math.ceil((player.getMaxHealth() + absorption) / 2.0F);
      if (healthBars < 0 || healthBars > 1000) {
         healthBars = 0;
      }

      int healthRows = (int)Math.ceil(healthBars / 10.0F);
      int rowHeight = Math.max(10 - (healthRows - 2), 3);
      FoodData stats = player.getFoodData();
      boolean shakeFood = stats.getSaturationLevel() <= 0.0F && guiTicks % (stats.getFoodLevel() * 3 + 1) == 0;
      boolean shakeHealth = Math.ceil(player.getHealth()) <= 4.0;
      RANDOM.setSeed(guiTicks * 312871L);
      HEALTH_OFFSETS.setSize(healthBars);
      FOOD_OFFSETS.setSize(10);
      for (int i = healthBars - 1; i >= 0; --i) {
         int row = (int)Math.ceil((i + 1) / 10.0F) - 1;
         Point p = HEALTH_OFFSETS.get(i);
         if (p == null) {
            p = new Point();
            HEALTH_OFFSETS.set(i, p);
         }

         p.x = i % 10 * 8;
         p.y = -(row * rowHeight) + (shakeHealth ? RANDOM.nextInt(2) : 0);
      }

      for (int i = 0; i < 10; ++i) {
         Point p = FOOD_OFFSETS.get(i);
         if (p == null) {
            p = new Point();
            FOOD_OFFSETS.set(i, p);
         }

         p.x = -(i * 8) - 9;
         p.y = shakeFood ? RANDOM.nextInt(3) - 1 : 0;
      }
   }

   // --- HUD hooks ----------------------------------------------------------------------------------------

   /** Before the hunger bar is drawn: exhaustion as the underlay. */
   public static void preFood(GuiGraphics ctx, Player player, int top, int right) {
      if (!on() || !Effects.foodExhaustion || player == null) {
         return;
      }

      float ratio = Math.min(1.0F, Math.max(0.0F, exhaustion(player) / MAX_EXHAUSTION));
      int width = (int)(ratio * 81.0F);
      com.astra.compat.Gui.region(ctx, ICONS, right - width, top, width, 9, 81 - width, 18.0F, width, 9, 256, 256, argb(1.0F, 1.0F, 1.0F, 0.75F));
   }

   /** After the hunger bar: saturation, then what the held food would add (flashing). */
   public static void postFood(GuiGraphics ctx, Player player, int top, int right) {
      if (!on() || player == null || !(Effects.foodPreview || Effects.foodSaturation || Effects.foodHealth)) {
         return;
      }

      offsets(player);
      FoodData stats = player.getFoodData();
      if (Effects.foodSaturation) {
         saturation(ctx, 0.0F, stats.getSaturationLevel(), right, top, 1.0F);
      }

      Held h = held(player);
      if (h == null) {
         resetFlash();
         return;
      }

      if (Effects.foodPreview) {
         int hunger = h.food().nutrition();
         float satIncrement = h.food().saturation();
         hunger(ctx, hunger, stats.getFoodLevel(), right, top, flashAlpha, isRotten(h.consumable()));
         int newFood = stats.getFoodLevel() + hunger;
         float newSat = stats.getSaturationLevel() + satIncrement;
         if (Effects.foodSaturation) {
            float gained = newSat > newFood ? newFood - stats.getSaturationLevel() : satIncrement;
            saturation(ctx, gained, stats.getSaturationLevel(), right, top, flashAlpha);
         }
      }
   }

   /** After the hearts: the health the held food would regenerate (flashing). */
   public static void postHealth(GuiGraphics ctx, Player player, int left, int top) {
      if (!on() || player == null || !(Effects.foodPreview || Effects.foodSaturation || Effects.foodHealth)) {
         return;
      }

      offsets(player);
      Held h = held(player);
      if (h == null) {
         resetFlash();
         return;
      }

      if (!showEstimatedHealth(player)) {
         return;
      }

      float increment = estimatedHealthIncrement(player, h.food(), h.consumable());
      float current = player.getHealth();
      float modified = Math.min(current + increment, player.getMaxHealth());
      if (current < modified) {
         health(ctx, current, modified, left, top, flashAlpha);
      }
   }

   private static boolean showEstimatedHealth(Player player) {
      if (!Effects.foodHealth || HEALTH_OFFSETS.isEmpty()) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.level.getDifficulty() == Difficulty.PEACEFUL) {
         return false;
      }

      if (player.getFoodData().getFoodLevel() >= 18) {
         return false;
      }

      return !player.hasEffect(MobEffects.POISON) && !player.hasEffect(MobEffects.WITHER) && !player.hasEffect(MobEffects.REGENERATION);
   }

   private static void saturation(GuiGraphics ctx, float gained, float level, int right, int top, float alpha) {
      if (level + gained < 0.0F) {
         return;
      }

      int color = argb(1.0F, 1.0F, 1.0F, alpha);
      float modified = Math.max(0.0F, Math.min(level + gained, 20.0F));
      int start = gained != 0.0F ? (int)Math.max(level / 2.0F, 0.0F) : 0;
      int end = (int)Math.ceil(modified / 2.0F);
      for (int i = start; i < end; ++i) {
         Point o = i < FOOD_OFFSETS.size() ? FOOD_OFFSETS.get(i) : null;
         if (o == null) {
            continue;
         }

         float bar = modified / 2.0F - i;
         int u = bar >= 1.0F ? 27 : bar > 0.5 ? 18 : bar > 0.25 ? 9 : 0;
         com.astra.compat.Gui.region(ctx, ICONS, right + o.x, top + o.y, 9, 9, u, 0.0F, 9, 9, 256, 256, color);
      }
   }

   private static void hunger(GuiGraphics ctx, int restored, int foodLevel, int right, int top, float alpha, boolean rotten) {
      if (restored <= 0) {
         return;
      }

      int color = argb(1.0F, 1.0F, 1.0F, alpha);
      int bg = argb(1.0F, 1.0F, 1.0F, alpha * 0.25F);
      int modified = Math.max(0, Math.min(20, foodLevel + restored));
      int start = Math.max(0, foodLevel / 2);
      int end = (int)Math.ceil(modified / 2.0F);
      for (int i = start; i < end; ++i) {
         Point o = i < FOOD_OFFSETS.size() ? FOOD_OFFSETS.get(i) : null;
         if (o == null) {
            continue;
         }

         int x = right + o.x;
         int y = top + o.y;
         ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, foodTexture(rotten, 0), x, y, 9, 9, bg);
         boolean half = i * 2 + 1 == modified;
         ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, foodTexture(rotten, half ? 1 : 2), x, y, 9, 9, color);
      }
   }

   private static void health(GuiGraphics ctx, float health, float modified, int left, int top, float alpha) {
      Minecraft mc = Minecraft.getInstance();
      int color = argb(1.0F, 1.0F, 1.0F, alpha);
      int bg = argb(1.0F, 1.0F, 1.0F, alpha * 0.25F);
      int fixed = (int)Math.ceil(modified);
      boolean hardcore = mc.level != null && mc.level.getLevelData().isHardcore();
      int start = (int)Math.max(0.0, Math.ceil(health) / 2.0);
      int end = (int)Math.max(0.0, Math.ceil(modified / 2.0F));
      for (int i = start; i < end; ++i) {
         Point o = i < HEALTH_OFFSETS.size() ? HEALTH_OFFSETS.get(i) : null;
         if (o == null) {
            continue;
         }

         int x = left + o.x;
         int y = top + o.y;
         ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, heartTexture(hardcore, 0), x, y, 9, 9, bg);
         boolean half = i * 2 + 1 == fixed;
         ctx.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, heartTexture(hardcore, half ? 2 : 1), x, y, 9, 9, color);
      }
   }
}
