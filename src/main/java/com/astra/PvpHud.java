package com.astra;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * PvP helpers that only show what you can already see, in a cleaner way: Target HUD, Combo Counter,
 * Cooldown HUD, Low Health Warning, Hit Sound and Armour Break Alert.
 */
public final class PvpHud {
   public static final String[] HIT_SOUNDS = {"Pling", "Bell", "XP orb", "Arrow hit", "Chime", "Click"};
   private static LivingEntity target;
   private static long targetUntil;
   private static long attackAt;
   private static Entity attacked;
   private static int combo;
   private static long comboAt;
   private static float shownHealth = -1.0F;
   private static final Map<Item, long[]> COOLDOWN_SEEN = new LinkedHashMap<>();
   private static final Map<UUID, ItemStack[]> ARMOUR = new HashMap<>();
   private static final EquipmentSlot[] ARMOUR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final String[] ARMOUR_NAMES = {"helmet", "chestplate", "leggings", "boots"};

   private PvpHud() {
   }

   public static void register() {
      net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         if (world.isClientSide() && entity instanceof LivingEntity) {
            attacked = entity;
            attackAt = System.currentTimeMillis();
         }

         return InteractionResult.PASS;
      });
      com.astra.SafeTick.end(PvpHud::tick);
   }

   private static void tick(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         target = null;
         combo = 0;
         ARMOUR.clear();
         return;
      }

      long now = System.currentTimeMillis();
      // a hit landed: the entity we just swung at turned red
      if (attacked instanceof LivingEntity le && now - attackAt < 400L && le.hurtTime == le.hurtDuration && le.hurtDuration > 0) {
         hit(mc, le, now);
         attacked = null;
      }

      // we got hit: combo over
      if (mc.player.hurtTime == mc.player.hurtDuration && mc.player.hurtDuration > 0 || now - comboAt > 3000L) {
         combo = 0;
      }

      if (mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive() && !(le instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
         if (target != le) {
            shownHealth = -1.0F;
         }

         target = le;
         targetUntil = Math.max(targetUntil, now + 1500L);
      }

      if (target != null && (!target.isAlive() || target.isRemoved() || now > targetUntil)) {
         target = null;
      }

      if (Effects.armourBreakAlert) {
         armour(mc);
      }
   }

   private static void hit(Minecraft mc, LivingEntity le, long now) {
      if (target != le) {
         shownHealth = -1.0F;
      }

      target = le;
      targetUntil = now + 4000L;
      combo++;
      comboAt = now;
      if (Effects.hitSound) {
         mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(hitSound(), 0.8F + Effects.hitSoundPitch / 100.0F * 0.8F, Effects.hitSoundVolume / 100.0F));
      }
   }

   public static SoundEvent hitSound() {
      return switch (Effects.hitSoundKind) {
         case 1 -> SoundEvents.NOTE_BLOCK_BELL.value();
         case 2 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
         case 3 -> SoundEvents.ARROW_HIT_PLAYER;
         case 4 -> SoundEvents.AMETHYST_BLOCK_CHIME;
         case 5 -> SoundEvents.UI_BUTTON_CLICK.value();
         default -> SoundEvents.NOTE_BLOCK_PLING.value();
      };
   }

   private static void armour(Minecraft mc) {
      for (AbstractClientPlayer p : mc.level.players()) {
         if (p == mc.player || p.distanceToSqr(mc.player) > 48 * 48) {
            continue;
         }

         ItemStack[] before = ARMOUR.computeIfAbsent(p.getUUID(), u -> new ItemStack[4]);
         for (int i = 0; i < 4; i++) {
            ItemStack now = p.getItemBySlot(ARMOUR_SLOTS[i]);
            ItemStack old = before[i];
            if (old != null && !old.isEmpty() && now.isEmpty() && old.isDamageableItem() && old.getMaxDamage() - old.getDamageValue() <= Math.max(3, old.getMaxDamage() / 12)) {
               mc.player.displayClientMessage(Component.literal(p.getName().getString() + "'s " + ARMOUR_NAMES[i] + " broke!").withStyle(ChatFormatting.GOLD), true);
               if (Effects.armourBreakSound) {
                  mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK.value(), 1.0F, 0.9F));
               }
            }

            before[i] = now.copy();
         }
      }

      if (mc.level.getGameTime() % 200L == 0L) {
         ARMOUR.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
      }
   }

   // --- drawing ----------------------------------------------------------------------------------

   public static void render(GuiGraphics ctx, Minecraft mc, boolean editor) {
      if (mc.options.hideGui && !editor) {
         return;
      }

      if (Effects.lowHealthWarning && !editor) {
         lowHealth(ctx, mc);
      }

      if (Effects.targetHud) {
         targetHud(ctx, mc, editor);
      }

      if (Effects.comboCounter) {
         combo(ctx, mc, editor);
      }

      if (Effects.cooldownHud) {
         cooldowns(ctx, mc, editor);
      }
   }

   private static void targetHud(GuiGraphics ctx, Minecraft mc, boolean editor) {
      LivingEntity t = target;
      if (t == null && editor) {
         t = mc.player;
      }

      if (t == null) {
         return;
      }

      Font font = mc.font;
      int w = 132;
      int h = 40;
      int[] at = HudLayout.place("targethud", ctx, w, h, ctx.guiWidth() / 2 + 20, ctx.guiHeight() / 2 + 20);
      int x = at[0];
      int y = at[1];
      MenuTheme.roundR(ctx, x, y, w, h, 7, 0xC0101418);
      int textX = x + 6;
      if (t instanceof AbstractClientPlayer p) {
         PlayerFaceRenderer.draw(ctx, p.getSkin(), x + 6, y + 6, 28);
         textX = x + 40;
      }

      String name = t.getName().getString();
      if (font.width(name) > x + w - 6 - textX) {
         name = font.plainSubstrByWidth(name, x + w - 12 - textX) + "…";
      }

      ctx.drawString(font, name, textX, y + 6, 0xFFFFFFFF, false);
      String extra = "⛨" + t.getArmorValue() + "  " + String.format(Locale.ROOT, "%.1fm", Math.sqrt(t.distanceToSqr(mc.player)));
      if (t instanceof net.minecraft.world.entity.player.Player) {
         // other players' health stays hidden: only armour and distance
         ctx.drawString(font, extra, textX, y + 22, 0xFFB8C0CC, false);
         HudLayout.done(ctx);
         return;
      }

      float max = Math.max(1.0F, t.getMaxHealth());
      float hp = Math.max(0.0F, t.getHealth());
      float abs = t.getAbsorptionAmount();
      shownHealth = shownHealth < 0.0F ? hp : shownHealth + (hp - shownHealth) * 0.2F;
      int barW = x + w - 6 - textX;
      int by = y + 18;
      ctx.fill(textX, by, textX + barW, by + 5, 0xFF2A2F36);
      float frac = Math.min(1.0F, shownHealth / max);
      int col = frac > 0.6F ? 0xFF4CD964 : frac > 0.3F ? 0xFFFFCC00 : 0xFFFF3B30;
      ctx.fill(textX, by, textX + Math.round(barW * frac), by + 5, col);
      if (abs > 0.0F) {
         ctx.fill(textX, by + 5, textX + Math.round(barW * Math.min(1.0F, abs / max)), by + 6, 0xFFFFD700);
      }

      String hearts = String.format(Locale.ROOT, "%.1f", (hp + abs) / 2.0F) + "❤";
      ctx.drawString(font, hearts, textX, y + 28, 0xFFFF6B6B, false);
      ctx.drawString(font, extra, x + w - 6 - font.width(extra), y + 28, 0xFFB8C0CC, false);
      HudLayout.done(ctx);
   }

   private static void combo(GuiGraphics ctx, Minecraft mc, boolean editor) {
      int c = editor ? 3 : combo;
      if (c < 2 && !editor) {
         return;
      }

      String text = c + " Combo";
      int w = mc.font.width(text);
      int[] at = HudLayout.place("combo", ctx, w, 9, ctx.guiWidth() / 2 - w / 2, ctx.guiHeight() / 2 + 14);
      float pop = Math.max(0.0F, 1.0F - (System.currentTimeMillis() - comboAt) / 200.0F);
      com.astra.compat.Gui.push(ctx);
      float s = 1.0F + pop * 0.3F;
      com.astra.compat.Gui.translate(ctx, at[0] + w / 2.0F, at[1] + 4.5F);
      com.astra.compat.Gui.scale(ctx, s, s);
      ctx.drawString(mc.font, text, -w / 2, -4, 0xFF000000 | Effects.comboColor, true);
      com.astra.compat.Gui.pop(ctx);
      HudLayout.done(ctx);
   }

   private static void cooldowns(GuiGraphics ctx, Minecraft mc, boolean editor) {
      Map<Item, ItemStack> items = new LinkedHashMap<>();
      var inv = mc.player.getInventory();
      for (int i = 0; i < 9; i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty() && mc.player.getCooldowns().isOnCooldown(s)) {
            items.putIfAbsent(s.getItem(), s);
         }
      }

      ItemStack off = mc.player.getOffhandItem();
      if (!off.isEmpty() && mc.player.getCooldowns().isOnCooldown(off)) {
         items.putIfAbsent(off.getItem(), off);
      }

      long now = System.currentTimeMillis();
      COOLDOWN_SEEN.keySet().removeIf(it -> !items.containsKey(it));
      if (items.isEmpty() && editor) {
         items.put(net.minecraft.world.item.Items.ENDER_PEARL, new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL));
      }

      if (items.isEmpty()) {
         return;
      }

      int w = items.size() * 22;
      int[] at = HudLayout.place("cooldowns", ctx, w, 30, ctx.guiWidth() / 2 - w / 2, ctx.guiHeight() - 104);
      int x = at[0];
      for (Map.Entry<Item, ItemStack> e : items.entrySet()) {
         float p = mc.player.getCooldowns().getCooldownPercent(e.getValue(), 0.0F);
         long[] seen = COOLDOWN_SEEN.computeIfAbsent(e.getKey(), k -> new long[]{now, Float.floatToIntBits(p)});
         MenuTheme.roundR(ctx, x, at[1], 20, 20, 5, 0xB0101418);
         ctx.renderItem(e.getValue(), x + 2, at[1] + 2);
         ctx.fill(x + 2, at[1] + 2 + Math.round(16 * (1.0F - p)), x + 18, at[1] + 18, 0x7FFFFFFF);
         // time left, estimated from how fast it went down so far
         float p0 = Float.intBitsToFloat((int)seen[1]);
         long gone = now - seen[0];
         if (p0 - p > 0.02F && gone > 100L) {
            float left = gone / 1000.0F * p / (p0 - p);
            String s = left >= 10.0F ? Math.round(left) + "s" : String.format(Locale.ROOT, "%.1f", left);
            ctx.drawString(mc.font, s, x + 10 - mc.font.width(s) / 2, at[1] + 21, 0xFFFFFFFF, true);
         }

         x += 22;
      }

      HudLayout.done(ctx);
   }

   private static void lowHealth(GuiGraphics ctx, Minecraft mc) {
      if (mc.player.isCreative() || mc.player.isSpectator()) {
         return;
      }

      float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      float limit = Effects.lowHealthHearts * 2.0F;
      if (hp > limit || hp <= 0.0F) {
         return;
      }

      float strength = 1.0F - hp / limit * 0.6F;
      float pulse = 0.65F + 0.35F * (float)Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * (1.2 + strength));
      int a = Math.max(0, Math.min(255, Math.round(170 * strength * pulse * Effects.lowHealthStrength / 100.0F)));
      int c = a << 24 | 0xD01010;
      int w = ctx.guiWidth();
      int h = ctx.guiHeight();
      int e = Math.max(20, Math.min(w, h) / 5);
      ctx.fillGradient(0, 0, w, e, c, 0);
      ctx.fillGradient(0, h - e, w, h, 0, c);
      for (int i = 0; i < e; i += 2) {
         int ca = Math.round(a * (1.0F - i / (float)e)) << 24 | 0xD01010;
         ctx.fill(i, 0, i + 2, h, ca);
         ctx.fill(w - i - 2, 0, w - i, h, ca);
      }
   }

   // --- tests ------------------------------------------------------------------------------------

   public static void hitForTest(LivingEntity le) {
      hit(Minecraft.getInstance(), le, System.currentTimeMillis());
   }

   public static int comboForTest() {
      return combo;
   }

   public static LivingEntity targetForTest() {
      return target;
   }
}
