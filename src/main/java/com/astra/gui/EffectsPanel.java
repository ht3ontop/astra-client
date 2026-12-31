package com.astra.gui;

import com.astra.CombatTracker;
import com.astra.Effects;
import com.astra.KillSounds;
import com.astra.Group;
import com.astra.AstraClient;
import com.astra.compat.AstraBaseScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

final class EffectsPanel {
   private static final int ROW = 20;
   private static final int[] PRESETS = new int[]{
      16726843, 16747039, 16767291, 8257339, 3066944, 59903, 3909631, 3099647, 9059327, 14236671, 16739285, 16777215, 9079434, 2763306
   };
   private final Font tr;
   /** All rows, also when a module shows only its own (the module search lists every setting). */
   private boolean allRows;
   private final List<EffectsPanel.Row> rows = new ArrayList<>();
   private final List<EffectsPanel.Hit> hits = new ArrayList<>();
   private int x;
   private int y;
   private int w;
   private int bottom;
   private String message;
   private long messageUntil;
   private EffectsPanel.Swatch editing;
   private int pkX;
   private int pkY;
   private float hue;
   private float sat;
   private float val;
   private EffectsPanel.Slider draggingSlider;
   private EffectsPanel.Hit draggingHit;
   private int pickerDrag;
   private boolean capturingKey;
   /** The key mapping the capturing button belongs to. */
   private java.util.function.Supplier<KeyMapping> capturingFor;
   private static final int PW = 132;
   private static final int PH = 92;

   EffectsPanel(Font tr) {
      this.tr = tr;
   }

   /** The setting names on an Effects tab (for the module search). */
   static List<String> rowLabels(Font tr, Group group) {
      try {
         EffectsPanel p = new EffectsPanel(tr);
         p.allRows = true;
         p.layout(group, 0, 0, 400, 100000);
         return p.rows.stream().filter(r -> !r.heading && r.label != null && !r.label.isBlank()).map(r -> r.label).toList();
      } catch (Exception e) {
         return List.of();
      }
   }

   /** Module hover explanation: the longest text on the module's page and how many settings it has (cached). */
   private static final java.util.Map<Group, String[]> EXPLAIN = new java.util.concurrent.ConcurrentHashMap<>();

   static String[] explain(Font tr, Group group) {
      if (group == null) {
         return new String[]{"", "0"};
      }

      return EXPLAIN.computeIfAbsent(group, g -> {
         try {
            EffectsPanel p = new EffectsPanel(tr);
            p.allRows = true;
            p.layout(g, 0, 0, 400, 100000);
            String best = "";
            int settings = 0;
            for (Row r : p.rows) {
               if (r.heading || r.label == null || r.label.isBlank()) {
                  continue;
               }

               settings++;
               if (r.tip != null && r.tip.length() > best.length() && !r.label.startsWith(" ")) {
                  best = r.tip;
               }
            }

            return new String[]{best, String.valueOf(settings)};
         } catch (Exception e) {
            return new String[]{"", "0"};
         }
      });
   }

   private Group scrolledGroup;

   void layout(Group group, int x, int y, int w, int bottom) {
      this.bottom = bottom;
      if (group != this.scrolledGroup) {
         // Another module's page starts at the top.
         this.scrolledGroup = group;
         this.scroll = 0;
         this.glide.jump(0);
      }
      this.x = x;
      this.y = y;
      this.w = w;
      // Kill effect / mace pages in a world: a live preview window on the right.
      this.previewKind = null;
      if ((group == Group.EFFECTS_COMBAT || group == Group.EFFECTS_WEAPONS || group == Group.MOD_RENDERS || group == Group.MOD_POP_CHAMS
         || group == Group.MOD_DEATH_FX || group == Group.MOD_KILLSTREAK || group == Group.MOD_ARMOR_GLINT || group == Group.MOD_STUN_STREAK)) {
         this.previewKind = group == Group.EFFECTS_COMBAT ? "kill" : group == Group.MOD_RENDERS ? "render" : group == Group.MOD_POP_CHAMS ? "pop"
            : group == Group.MOD_DEATH_FX ? "death" : group == Group.MOD_KILLSTREAK ? "streak" : group == Group.MOD_ARMOR_GLINT ? "armorglint" : group == Group.MOD_STUN_STREAK ? "stunslam" : "mace";
         if (w > 330) {
            // Wide page: the window on the right of the rows.
            int pw = Math.min(170, w * 2 / 5);
            this.previewX = x + w - pw;
            this.previewW = pw;
            this.previewY = y;
            this.w = w - pw - 10;
         } else {
            // Narrow (the drawer): the window under the rows, which scroll above it.
            int ph = Math.max(60, Math.min(120, (bottom - y) * 2 / 5));
            this.previewX = x;
            this.previewW = w;
            this.previewY = bottom - ph;
            this.bottom = bottom - ph - 6;
         }
         this.previewBottom = bottom;
      }
      this.rows.clear();
      this.editing = null;
      this.capturingKey = false;
      this.capturingFor = null;
      switch (group) {
         case EFFECTS_COMBAT:
            // Totem Pop Counter: the module row, then General / HUD / Nametag sections (headings count as sub-rows, see the filter below).
            this.rows
               .add(
                  new EffectsPanel.Row(
                        "Totem pop counter",
                        "Shows ×3 next to the name of anyone who popped totems (resets when they die). Key: set a key that resets the counts (Esc clears it)"
                     )
                     .toggle(() -> Effects.popCounter, v -> {
                        Effects.popCounter = v;
                        if (!v) {
                           CombatTracker.resetPops();
                        }
                     })
                     .button("Reset", () -> {
                        CombatTracker.resetPops();
                        this.flash("Pop counts reset");
                     })
                     .keyButton()
                     .dropdown(() -> Effects.popCounter)
               );
            EffectsPanel.Row popGeneral = new EffectsPanel.Row("General", null);
            popGeneral.heading = true;
            this.rows.add(popGeneral);
            this.rows.add(new EffectsPanel.Row("  Toggle key", "Turns Totem Pop Counter on or off in game (also under Controls › Astra Modules)")
               .keyButton(() -> ModuleKeys.key("Totem Pop Counter")));
            this.rows.add(new EffectsPanel.Row("  Colour", "The colour of the pop number (nametag, tab list, HUD). Used when \"Colour by pops\" is off")
               .swatch("Pop counter", () -> Effects.popColor, c -> Effects.popColor = c).when(() -> Effects.popCounter));
            this.rows
               .add(
                  new EffectsPanel.Row("  Colour by pops", "Lime for 1-2 pops, dark green 3-4, yellow 5-6, orange 7-8, red 9+. Off: your own colour")
                     .toggle(() -> Effects.popColorByCount, v -> Effects.popColorByCount = v)
                     .when(() -> Effects.popCounter)
               );
            this.rows.add(new EffectsPanel.Row("  Icon", "The little picture in front of the number (nametag and HUD panel)")
               .choices(Effects.POP_ICONS, () -> Effects.popIcon, i -> Effects.popIcon = i).when(() -> Effects.popCounter));
            this.rows.add(new EffectsPanel.Row("  Panel style", "The background of the HUD panel: see-through glass, dark, or none")
               .choices(Effects.POP_PANEL_STYLES, () -> Effects.popPanelStyle, i -> Effects.popPanelStyle = i).when(() -> Effects.popCounter));
            EffectsPanel.Row popHudHead = new EffectsPanel.Row("HUD", null);
            popHudHead.heading = true;
            this.rows.add(popHudHead);
            this.rows.add(new EffectsPanel.Row("  Pop panel", "A panel on your HUD with the icon and a big pop number - move and size it in the HUD editor")
               .toggle(() -> Effects.popPanel, v -> Effects.popPanel = v).when(() -> Effects.popCounter));
            this.rows.add(new EffectsPanel.Row("  Panel shows", "Opponent: the player you hit last (30 s). You: your own pops")
               .choices(new String[]{"Opponent", "You"}, () -> Effects.popPanelWho, i -> Effects.popPanelWho = i).when(() -> Effects.popCounter && Effects.popPanel));
            this.rows.add(new EffectsPanel.Row("  Show HUD list", "A list of everyone who popped (totem, name, pops) on your HUD - move it in the HUD editor")
               .toggle(() -> Effects.popHud, v -> Effects.popHud = v).when(() -> Effects.popCounter));
            this.rows.add(hudEditorRow().when(() -> Effects.popCounter && (Effects.popPanel || Effects.popHud)));
            this.rows
               .add(
                  new EffectsPanel.Row("Your totems on HUD", "How many totems you carry, on the HUD: green 9+, dark green 7-8, yellow 5-6, orange 3-4, red 0-2 (no TotemCounter mod needed)")
                     .toggle(() -> Effects.totemHud, v -> Effects.totemHud = v)
                     .choices(new String[]{"Hearts", "Hotbar", "Top left", "Top right", "Bottom left"}, () -> Effects.totemHudPos, i -> Effects.totemHudPos = i)
               );
            this.rows.add(new EffectsPanel.Row("  Left / right", "Move the counter (Hearts = between the hearts and the hunger bar)")
               .slider(-200.0, 200.0, 0.0, v -> Math.round(v) + " px", () -> Effects.totemHudX, v -> Effects.totemHudX = (int)Math.round(v)).when(() -> Effects.totemHud));
            this.rows.add(new EffectsPanel.Row("  Up / down", null)
               .slider(-150.0, 30.0, 0.0, v -> Math.round(v) + " px", () -> Effects.totemHudY, v -> Effects.totemHudY = (int)Math.round(v)).when(() -> Effects.totemHud));
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Number", "Where the number of totems goes (Hearts position): inside the totem, above or under it")
                     .choices(new String[]{"Inside", "Above", "Under"}, () -> Effects.totemHudNumber, i -> Effects.totemHudNumber = i)
                     .when(() -> Effects.totemHud && Effects.totemHudPos == 0)
               );
            this.rows.add(hudEditorRow().when(() -> Effects.totemHud));
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Your own pops", "Off: only how many totems you have. On: also ×N for the totems you popped")
                     .toggle(() -> Effects.totemHudOwnPops, v -> Effects.totemHudOwnPops = v)
                     .when(() -> Effects.totemHud)
               );
            EffectsPanel.Row popTagHead = new EffectsPanel.Row("Nametag", null);
            popTagHead.heading = true;
            this.rows.add(popTagHead);
            this.rows.add(new EffectsPanel.Row("  Show on nametag", "The pops next to the player's name over their head").toggle(() -> Effects.popNametag, v -> Effects.popNametag = v).when(() -> Effects.popCounter));
            this.rows.add(new EffectsPanel.Row("  Text", "How the number is written on the nametag").choices(Effects.POP_FORMATS, () -> Effects.popFormat, i -> Effects.popFormat = i).when(() -> Effects.popCounter && Effects.popNametag));
            this.rows.add(new EffectsPanel.Row("  Side", "Left or right of the player's name").choices(new String[]{"Right", "Left"}, () -> Effects.popLeft ? 1 : 0, i -> Effects.popLeft = i == 1).when(() -> Effects.popCounter && Effects.popNametag));
            this.rows.add(new EffectsPanel.Row("  Bold", "Bold number on the nametag").toggle(() -> Effects.popBold, v -> Effects.popBold = v).when(() -> Effects.popCounter && Effects.popNametag));
            this.rows.add(new EffectsPanel.Row("  Italic", "Slanted number on the nametag").toggle(() -> Effects.popItalic, v -> Effects.popItalic = v).when(() -> Effects.popCounter && Effects.popNametag));
            this.rows
               .add(
                  new EffectsPanel.Row("Pops in tab list", "×N behind the names of players who popped totems")
                     .toggle(() -> Effects.popsInTab, v -> Effects.popsInTab = v)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("Hit colour", "The colour players and mobs flash when they're hit (also on their armour, see \"Show on\")")
                     .toggle(() -> Effects.damageTint, v -> Effects.damageTint = v)
                     .swatch("Damage tint", () -> Effects.tintColor, c -> Effects.tintColor = c)
                     .dropdown(() -> Effects.damageTint)
               );
            this.rows
               .add(
                  new EffectsPanel.Row(
                        "↳ Gradient", "Two colours at once: your first colour at the head fading into this one at the feet (not with Iris shaderpacks)"
                     )
                     .toggle(() -> Effects.tintGradient, v -> Effects.tintGradient = v)
                     .swatch("Gradient colour", () -> Effects.tintColor2, c -> Effects.tintColor2 = c)
                     .when(() -> Effects.damageTint)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Opacity", "How strong the tint is: 0% invisible, 100% solid colour (vanilla red is about 30%)")
                     .slider(0.0, 100.0, 30.0, v -> Math.round(v) + "%", () -> Effects.tintOpacity, v -> Effects.tintOpacity = (int)Math.round(v))
                     .when(() -> Effects.damageTint)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Show on", "Tint the player, their armour, or both")
                     .choices(
                        new String[]{"Player", "Armour", "Both"}, () -> Effects.tintTarget.ordinal(), i -> Effects.tintTarget = Effects.TintTarget.values()[i]
                     )
                     .when(() -> Effects.damageTint)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("Hit particles", "Crit, sweep and sharpness particles in your colour")
                     .toggle(() -> Effects.hitParticles, v -> Effects.hitParticles = v)
                     .swatch("Hit particles", () -> Effects.hitColor, c -> Effects.hitColor = c)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("Kill effect", "Plays on your screen when a player you hit dies (▶ = preview on a stand-in player)")
                     .choices(
                        java.util.Arrays.stream(Effects.KillEffect.values()).map(e -> e.label).toArray(String[]::new),
                        () -> Effects.killEffect.ordinal(),
                        i -> Effects.killEffect = Effects.KillEffect.values()[i]
                     )
                     .swatch(
                        "Colour",
                        () -> Effects.killColor,
                        c -> Effects.killColor = c,
                        () -> Effects.killEffect == Effects.KillEffect.FIREWORK || Effects.killEffect == Effects.KillEffect.BOTH
                           || Effects.killEffect == Effects.KillEffect.VORTEX
                           || Effects.killEffect.render != null
                     )
                     .button("▶", () -> com.astra.EffectPreview.start("kill"))
               );
            this.rows.add(new EffectsPanel.Row("↳ Minecraft particles", "The ✦/❄ kill effects made of Minecraft's own particles instead of drawn shapes")
               .toggle(() -> Effects.vanillaFx, v -> Effects.vanillaFx = v).when(() -> Effects.killEffect.render != null));
            this.rows.add(new EffectsPanel.Row("Kill sound", "A sound when you kill a player (▶ = hear it)")
               .choices(KillSounds.NAMES, () -> Effects.killSound, i -> Effects.killSound = i)
               .button("▶", KillSounds::test));
            this.rows.add(new EffectsPanel.Row("↳ Volume", "How loud the kill sound is")
               .slider(0.0, 200.0, 5.0, v -> Math.round(v) + "%", () -> Effects.killSoundVolume, v -> Effects.killSoundVolume = (int)Math.round(v)).when(() -> Effects.killSound != 0));
            this.rows.add(new EffectsPanel.Row("↳ Pitch", "Higher or lower")
               .slider(50.0, 200.0, 5.0, v -> Math.round(v) + "%", () -> Effects.killSoundPitch, v -> Effects.killSoundPitch = (int)Math.round(v)).when(() -> Effects.killSound != 0));
            this.rows.add(new EffectsPanel.Row("↳ Rises with streak", "Each kill within 8 seconds of the last one is a semitone higher")
               .toggle(() -> Effects.killSoundStreak, v -> Effects.killSoundStreak = v).when(() -> Effects.killSound != 0));
            break;
         case EFFECTS_WEAPONS:
            this.rows
               .add(
                  new EffectsPanel.Row("Mace smash ring", "A glowing shockwave with cracks and flying debris where a mace smash lands (▶ = preview on a stand-in player)")
                     .toggle(() -> Effects.maceRing, v -> Effects.maceRing = v)
                     .swatch("Mace ring", () -> Effects.maceColor, c -> Effects.maceColor = c)
                     .button("▶", () -> com.astra.EffectPreview.start("mace"))
               );
            this.rows.add(new EffectsPanel.Row("  Smash style", "Classic ring, Frost (ice shards), Thunder (bolts), Void (implosion) or Lava (magma cracks)")
               .choices(Effects.MACE_STYLES, () -> Effects.maceStyle, i -> Effects.maceStyle = i));
            this.rows
               .add(
                  new EffectsPanel.Row("Heavy smash boom", "Smashes from high up: a flash, a big shock dome and a wall of dust, with a deeper boom (▶ = preview on a stand-in player)")
                     .toggle(() -> Effects.maceBoom, v -> Effects.maceBoom = v)
                     .button("▶", () -> com.astra.EffectPreview.start("heavy"))
               );
            this.rows.add(new EffectsPanel.Row("  Effect size", "How big the ring, the cracks and the boom are")
               .slider(25.0, 150.0, 55.0, v -> Math.round(v) + "%", () -> Effects.maceSize, v -> Effects.maceSize = (int)Math.round(v)));
            this.rows
               .add(
                  new EffectsPanel.Row(
                        "Lunge ring",
                        "Spears with Lunge: a see-through ring under your crosshair fills white until your next jab can lunge (resets the moment you swap items, like the game)"
                     )
                     .toggle(() -> Effects.spearCharge, v -> Effects.spearCharge = v)
               );
            break;
         case EFFECTS_TOTEMS:
            this.rows
               .add(
                  new EffectsPanel.Row("FPS display", "Your frames per second in a corner of the screen")
                     .toggle(() -> Effects.fpsDisplay, v -> Effects.fpsDisplay = v)
                     .swatch("FPS colour", () -> Effects.fpsColor, c -> Effects.fpsColor = c)
                     .dropdown(() -> Effects.fpsDisplay)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Corner", "Where the FPS show up")
                     .choices(new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}, () -> Effects.fpsCorner, i -> Effects.fpsCorner = i)
                     .when(() -> Effects.fpsDisplay)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Background", "The dark box behind the FPS. Off = just the number")
                     .toggle(() -> Effects.fpsBackground, v -> Effects.fpsBackground = v)
                     .when(() -> Effects.fpsDisplay)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("Armour durability warning", "Armour under 10% flashes next to your hotbar")
                     .toggle(() -> Effects.durabilityWarning, v -> Effects.durabilityWarning = v)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("Nametag in F5", "See your own nametag (with its style, icon and song) over your head in third person")
                     .toggle(() -> Effects.ownNametag, v -> Effects.ownNametag = v)
               );
            break;
         case EFFECTS_HANDS:
            EffectsPanel.Row main = new EffectsPanel.Row("Main hand", null);
            main.heading = true;
            this.rows.add(main);
            this.rows.add(new EffectsPanel.Row("  Left / right", null).slider(-0.5, 0.5, () -> Effects.mainX, v -> Effects.mainX = (float)v));
            this.rows.add(new EffectsPanel.Row("  Up / down", null).slider(-0.5, 0.5, () -> Effects.mainY, v -> Effects.mainY = (float)v));
            this.rows.add(new EffectsPanel.Row("  Near / far", null).slider(-0.5, 0.5, () -> Effects.mainZ, v -> Effects.mainZ = (float)v));
            this.rows.add(new EffectsPanel.Row("  Size", null).slider(0.3, 1.5, () -> Effects.mainSize, v -> Effects.mainSize = (float)v));
            EffectsPanel.Row off = new EffectsPanel.Row("Off hand", null).button("Reset both", () -> {
               Effects.offZ = 0.0F;
               Effects.offY = 0.0F;
               Effects.offX = 0.0F;
               Effects.mainZ = 0.0F;
               Effects.mainY = 0.0F;
               Effects.mainX = 0.0F;
               Effects.offSize = 1.0F;
               Effects.mainSize = 1.0F;
               this.flash("Hands back to normal");
            });
            off.heading = true;
            this.rows.add(off);
            this.rows.add(new EffectsPanel.Row("  Left / right", null).slider(-0.5, 0.5, () -> Effects.offX, v -> Effects.offX = (float)v));
            this.rows.add(new EffectsPanel.Row("  Up / down", null).slider(-0.5, 0.5, () -> Effects.offY, v -> Effects.offY = (float)v));
            this.rows.add(new EffectsPanel.Row("  Near / far", null).slider(-0.5, 0.5, () -> Effects.offZ, v -> Effects.offZ = (float)v));
            this.rows.add(new EffectsPanel.Row("  Size", null).slider(0.3, 1.5, () -> Effects.offSize, v -> Effects.offSize = (float)v));
            break;
         case MOD_HIDE_ARMOR:
            this.rows.add(new EffectsPanel.Row("Helmet", "Hide the helmet").toggle(() -> Effects.hideHelmet, v -> Effects.hideHelmet = v));
            this.rows.add(new EffectsPanel.Row("Chestplate", "Hide the chestplate").toggle(() -> Effects.hideChest, v -> Effects.hideChest = v));
            this.rows.add(new EffectsPanel.Row("Leggings", "Hide the leggings").toggle(() -> Effects.hideLegs, v -> Effects.hideLegs = v));
            this.rows.add(new EffectsPanel.Row("Boots", "Hide the boots").toggle(() -> Effects.hideBoots, v -> Effects.hideBoots = v));
            this.rows.add(new EffectsPanel.Row("Only on me", "On: only your armour is hidden. Off: on every player").toggle(() -> Effects.hideArmorOnlyMe, v -> Effects.hideArmorOnlyMe = v));
            break;
         case MOD_TRANSPARENT:
            this.rows.add(new EffectsPanel.Row("Transparent Players", "Other players are see-through (their armour and items stay solid)").toggle(() -> Effects.transparentPlayers, v -> Effects.transparentPlayers = v));
            this.rows.add(new EffectsPanel.Row("  Opacity", null).slider(5.0, 100.0, 40.0, v -> Math.round(v) + "%", () -> Effects.transparentOpacity, v -> Effects.transparentOpacity = (int)Math.round(v)).when(() -> Effects.transparentPlayers));
            break;
         case MOD_LYRICS:
            this.rows.add(new EffectsPanel.Row("Lyrics", "The words of your Spotify song, in time with the music (needs Spotify on this PC, words from lrclib.net)")
               .toggle(() -> Effects.lyrics, v -> Effects.lyrics = v)
               .swatch("Lyrics colour", () -> Effects.lyricsColor, c -> Effects.lyricsColor = c));
            this.rows.add(new EffectsPanel.Row("Where", "Sky: the line big in the sky ahead of you, word by word, with the artist under it. Screen: the lines on your HUD").choices(com.astra.SkyLyrics.PLACES, () -> Effects.lyricsPlace, i -> Effects.lyricsPlace = i));
            this.rows.add(new EffectsPanel.Row("Look", "Fade, Glow, Karaoke (fills as the line plays), Scatter (letters fly in), Wave or 3D").choices(com.astra.LyricsHud.STYLES, () -> Effects.lyricsStyle, i -> Effects.lyricsStyle = i));
            this.rows.add(new EffectsPanel.Row("Lines", "How many lines you see").choices(com.astra.LyricsHud.LINE_COUNTS, () -> Effects.lyricsLines, i -> Effects.lyricsLines = i));
            this.rows.add(new EffectsPanel.Row("Position", "Where the lyrics sit").choices(com.astra.LyricsHud.CORNERS, () -> Effects.lyricsCorner, i -> Effects.lyricsCorner = i));
            this.rows.add(new EffectsPanel.Row("Size", null).slider(50.0, 250.0, 10.0, v -> Math.round(v) + "%", () -> Effects.lyricsSize, v -> Effects.lyricsSize = (int)Math.round(v)));
            this.rows.add(new EffectsPanel.Row("Background", "A dark panel behind the lines").slider(0.0, 100.0, 5.0, v -> Math.round(v) + "%", () -> Effects.lyricsBg, v -> Effects.lyricsBg = (int)Math.round(v)));
            this.rows.add(new EffectsPanel.Row("Sync", "Move the words earlier (-) or later (+) if they are not in time").slider(-5.0, 5.0, 0.1, v -> String.format(java.util.Locale.ROOT, "%+.1f s", v), () -> Effects.lyricsOffset, v -> Effects.lyricsOffset = v));
            this.rows.add(new EffectsPanel.Row("Only while playing", "Hide the lyrics when the song is paused").toggle(() -> Effects.lyricsOnlyPlaying, v -> Effects.lyricsOnlyPlaying = v));
            this.rows.add(new EffectsPanel.Row("Show 'No lyrics found'", "A small note when a song has no synced lyrics").toggle(() -> Effects.lyricsStatus, v -> Effects.lyricsStatus = v));
            break;
         case MOD_POP_CHAMS:
            this.rows.add(new EffectsPanel.Row("Pop Chams", "A glowing ghost of the player where someone pops a totem").toggle(() -> Effects.popChams, v -> Effects.popChams = v)
               .swatch("Ghost", () -> Effects.popChamsColor, c -> Effects.popChamsColor = c)
               .button("▶", () -> com.astra.EffectPreview.start("pop")));
            this.rows.add(new EffectsPanel.Row("Show own pops", "Also a ghost where you pop your own totem").toggle(() -> Effects.popChamsSelf, v -> Effects.popChamsSelf = v));
            this.rows.add(new EffectsPanel.Row("Fade out", "The ghost fades away at the end of its life").toggle(() -> Effects.popChamsFade, v -> Effects.popChamsFade = v));
            this.rows.add(new EffectsPanel.Row("  Life time", "How long the ghost stays").slider(0.5, 6.0, 0.5, v -> String.format(java.util.Locale.ROOT, "%.1f s", v), () -> Effects.popChamsLife, v -> Effects.popChamsLife = v));
            this.rows.add(new EffectsPanel.Row("Disperse", "The body parts drift apart while the ghost fades").toggle(() -> Effects.popChamsDisperse, v -> Effects.popChamsDisperse = v));
            this.rows.add(new EffectsPanel.Row("  Disperse speed", null).slider(0.0, 10.0, 0.5, v -> String.format(java.util.Locale.ROOT, "%.1f", v), () -> Effects.popChamsSpeed, v -> Effects.popChamsSpeed = v).when(() -> Effects.popChamsDisperse));
            this.rows.add(new EffectsPanel.Row("  Disperse distance", null).slider(0.0, 8.0, 0.5, v -> String.format(java.util.Locale.ROOT, "%.1f", v), () -> Effects.popChamsDistance, v -> Effects.popChamsDistance = v).when(() -> Effects.popChamsDisperse));
            this.rows.add(new EffectsPanel.Row("Filled model", "The solid ghost in the colour above").toggle(() -> Effects.popChamsFill, v -> Effects.popChamsFill = v));
            this.rows.add(new EffectsPanel.Row("  Fill opacity", null).slider(5.0, 100.0, 5.0, v -> Math.round(v) + "%", () -> Effects.popChamsFillAlpha, v -> Effects.popChamsFillAlpha = (int)Math.round(v)).when(() -> Effects.popChamsFill));
            this.rows.add(new EffectsPanel.Row("Wireframe", "Glowing edges around every body part").toggle(() -> Effects.popChamsWire, v -> Effects.popChamsWire = v)
               .swatch("Wireframe", () -> Effects.popChamsWireColor, c -> Effects.popChamsWireColor = c));
            this.rows.add(new EffectsPanel.Row("  Wireframe thickness", null).slider(0.0, 5.0, 0.5, v -> String.format(java.util.Locale.ROOT, "%.1f", v), () -> Effects.popChamsWireThickness, v -> Effects.popChamsWireThickness = v).when(() -> Effects.popChamsWire));
            break;
         case MOD_AMBIENCE:
            this.rows.add(new EffectsPanel.Row("Ambience", "Your colours for water, grass and leaves (sky colours: Visuals › Sky)").toggle(() -> Effects.ambience, v -> {
               Effects.ambience = v;
               com.astra.Modules.ambienceChanged();
            }));
            this.rows.add(new EffectsPanel.Row("  Water", null).swatch("Water", () -> Effects.waterColor, c -> {
               Effects.waterColor = c;
               com.astra.Modules.ambienceChanged();
            }).when(() -> Effects.ambience));
            this.rows.add(new EffectsPanel.Row("  Grass", null).swatch("Grass", () -> Effects.grassColor, c -> {
               Effects.grassColor = c;
               com.astra.Modules.ambienceChanged();
            }).when(() -> Effects.ambience));
            this.rows.add(new EffectsPanel.Row("  Leaves", null).swatch("Leaves", () -> Effects.foliageColor, c -> {
               Effects.foliageColor = c;
               com.astra.Modules.ambienceChanged();
            }).when(() -> Effects.ambience));
            break;
         case MOD_ANTI_ALT:
            this.rows.add(new EffectsPanel.Row("Anti Alt", "Only on your screen: your name and skin replaced (for recording or streaming). Set the name and skin below").toggle(() -> Effects.antiAlt, v -> Effects.antiAlt = v));
            this.rows.add(new EffectsPanel.Row("  Name: " + (Effects.antiAltName.isBlank() ? "—" : Effects.antiAltName), "Shown instead of your name in chat, the tab list and your nametag")
               .button("Set", () -> com.astra.gui.TextPrompt.open("Fake name", Effects.antiAltName, 16, t -> {
                  Effects.antiAltName = t;
                  Effects.save();
               })));
            this.rows.add(new EffectsPanel.Row("  Skin of: " + (Effects.antiAltSkin.isBlank() ? "—" : Effects.antiAltSkin), "Any Minecraft name: you wear their skin (only you see it)")
               .button("Set", () -> com.astra.gui.TextPrompt.open("Skin of (Minecraft name)", Effects.antiAltSkin, 16, t -> {
                  Effects.antiAltSkin = t;
                  Effects.save();
               })));
            break;
         case MOD_HIDE_INV_MODEL:
            this.rows.add(new EffectsPanel.Row("Hide Inventory Model", "No player figure in your inventory").toggle(() -> Effects.hideInventoryModel, v -> Effects.hideInventoryModel = v));
            break;
         case MOD_CROSSBOW:
            this.rows.add(new EffectsPanel.Row("Crossbow Tweaks", "What a loaded crossbow holds (arrow, firework...): next to the crosshair and on the crossbow in your hotbar").toggle(() -> Effects.crossbowTweaks, v -> Effects.crossbowTweaks = v));
            break;
         case MOD_JUMP_CIRCLES:
            this.rows.add(new EffectsPanel.Row("Jump Circles", "A ring spreads out on the ground every time you jump")
               .toggle(() -> Effects.jumpCircles, v -> Effects.jumpCircles = v)
               .swatch("Ring colour", () -> Effects.jumpCircleColor, c -> Effects.jumpCircleColor = c));
            this.rows.add(new EffectsPanel.Row("  Everyone's jumps", "Also for other players near you (only you see the rings)")
               .toggle(() -> Effects.jumpCirclesAll, v -> Effects.jumpCirclesAll = v).when(() -> Effects.jumpCircles));
            this.rows.add(new EffectsPanel.Row("  Minecraft particles", "A ring of Minecraft dust instead of the drawn ring")
               .toggle(() -> Effects.vanillaFx, v -> Effects.vanillaFx = v).when(() -> Effects.jumpCircles));
            break;
         case MOD_TRIMS:
            this.rows.add(new EffectsPanel.Row("Client Side Trims", "Armour trims on the armour you wear — only you see them, your items stay as they are")
               .toggle(() -> Effects.clientTrims, v -> Effects.clientTrims = v));
            for (int i = 0; i < 4; i++) {
               int piece = i;
               String[] patterns = java.util.Arrays.stream(com.astra.ClientTrims.PATTERNS).map(com.astra.ClientTrims::label).toArray(String[]::new);
               String[] materials = java.util.Arrays.stream(com.astra.ClientTrims.MATERIALS).map(com.astra.ClientTrims::label).toArray(String[]::new);
               this.rows.add(new EffectsPanel.Row("  " + com.astra.ClientTrims.PIECES[i], "Trim pattern on your " + com.astra.ClientTrims.PIECES[i].toLowerCase(java.util.Locale.ROOT))
                  .choices(patterns, () -> java.util.Arrays.asList(com.astra.ClientTrims.PATTERNS).indexOf(Effects.trimPattern[piece]), c -> Effects.trimPattern[piece] = com.astra.ClientTrims.PATTERNS[c])
                  .when(() -> Effects.clientTrims));
               this.rows.add(new EffectsPanel.Row("    Material", "The trim's colour (its material)")
                  .choices(materials, () -> Math.max(0, java.util.Arrays.asList(com.astra.ClientTrims.MATERIALS).indexOf(Effects.trimMaterial[piece])), c -> Effects.trimMaterial[piece] = com.astra.ClientTrims.MATERIALS[c])
                  .when(() -> Effects.clientTrims && !Effects.trimPattern[piece].isEmpty()));
            }
            break;
         case MOD_TOTEM_PARTICLE:
            this.rows.add(new EffectsPanel.Row("Pop particles", "Your own totem pop: Minecraft particles in your colours and another model flying up your screen")
               .toggle(() -> Effects.customTotem, v -> Effects.customTotem = v)
               .swatch("Colour 1", () -> Effects.totemColor, c -> Effects.totemColor = c, com.astra.TotemFx::tinted)
               .swatch("Colour 2", () -> Effects.totemColor2, c -> Effects.totemColor2 = c, com.astra.TotemFx::tinted));
            this.rows.add(new EffectsPanel.Row("  Particles", "Which particle sprays out (Hearts, Flames, Soul flames and Petals keep their own colour)")
               .choices(com.astra.TotemFx.STYLES, () -> Effects.totemStyle, i -> Effects.totemStyle = i).when(() -> Effects.customTotem));
            this.rows.add(new EffectsPanel.Row("  Amount", "How long the burst keeps spraying")
               .slider(0.25, 3.0, 0.25, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> Effects.totemAmount, v -> Effects.totemAmount = v)
               .when(() -> Effects.customTotem));
            this.rows.add(new EffectsPanel.Row("  Pop model", "The 3D model that flies up your screen when a totem pops")
               .choices(com.astra.TotemFx.MODELS, () -> Effects.totemModel, i -> Effects.totemModel = i).when(() -> Effects.customTotem));
            this.rows.add(new EffectsPanel.Row("  Try it", "Plays the pop on your screen (only you see it)").button("Pop!", () -> {
               Minecraft mc = Minecraft.getInstance();
               if (mc.player != null) {
                  mc.particleEngine.createTrackingEmitter(mc.player, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 30);
                  //#if MC >= 26.3
                  //$$ mc.player.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
                  //#else
                  mc.gameRenderer.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
                  //#endif
               }
            }).when(() -> Effects.customTotem && Minecraft.getInstance().player != null));
            break;
         case MOD_FOG:
            this.rows.add(new EffectsPanel.Row("Custom Fog", "Your own fog colour and distance, separately for each place")
               .toggle(() -> Effects.customFog, v -> Effects.customFog = v));
            for (int i = 0; i < 5; i++) {
               int place = i;
               this.rows.add(new EffectsPanel.Row("  " + com.astra.FogTweaks.PLACES[i], "Own fog in " + (i < 3 ? "the " : "") + com.astra.FogTweaks.PLACES[i].toLowerCase(java.util.Locale.ROOT))
                  .toggle(() -> Effects.fogOn[place], v -> Effects.fogOn[place] = v)
                  .swatch(com.astra.FogTweaks.PLACES[i] + " fog", () -> Effects.fogColor[place], c -> Effects.fogColor[place] = c, () -> Effects.fogOn[place])
                  .when(() -> Effects.customFog));
               this.rows.add(new EffectsPanel.Row("    Distance", "Below 1: fog closer to you · above 1: further away")
                  .slider(0.05, 4.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> Effects.fogDistance[place], v -> Effects.fogDistance[place] = v)
                  .when(() -> Effects.customFog && Effects.fogOn[place]));
            }
            break;
         case MOD_SPRINT_DISPLAY:
            this.rows.add(new EffectsPanel.Row("Toggle Sprint Display", "Shows [Sprinting (Toggled)], [Sprinting (Key Held)], [Sneaking]... on your HUD")
               .toggle(() -> Effects.sprintDisplay, v -> Effects.sprintDisplay = v)
               .swatch("Colour", () -> Effects.sprintDisplayColor, c -> Effects.sprintDisplayColor = c));
            this.rows.add(new EffectsPanel.Row("  Style", "Plain text, or a small pill with an icon")
               .choices(com.astra.SprintDisplay.STYLES, () -> Effects.sprintDisplayStyle, i -> Effects.sprintDisplayStyle = i).when(() -> Effects.sprintDisplay));
            this.rows.add(new EffectsPanel.Row("  Show sneaking", "[Sneaking] / [Sneaking (Toggled)] while you sneak")
               .toggle(() -> Effects.sprintDisplaySneak, v -> Effects.sprintDisplaySneak = v).when(() -> Effects.sprintDisplay));
            this.rows.add(new EffectsPanel.Row("  Always Sprint", "Sprint all the time without holding a key - sneaking, eating and water stop it like in vanilla, then it goes on by itself. Shows [Sprinting (Always)]")
               .toggle(() -> Effects.sprintDisplayAlways, v -> Effects.sprintDisplayAlways = v).when(() -> Effects.sprintDisplay));
            this.rows.add(hudEditorRow());
            break;
         case MOD_FOOD_INFO:
            this.rows.add(replacedRow("appleskin"));
            this.rows.add(new EffectsPanel.Row("AppleSkin", "Food values in tooltips, saturation, held food preview, exhaustion").toggle(() -> Effects.foodInfo, v -> Effects.foodInfo = v));
            this.rows.add(new EffectsPanel.Row("  Food values in tooltip", "Hunger as drumsticks and saturation icons under every food").toggle(() -> Effects.foodTooltip, v -> Effects.foodTooltip = v).when(() -> Effects.foodInfo));
            this.rows.add(new EffectsPanel.Row("  Without holding the key", "Off: only while you hold the tooltip key (Shift unless you change it)").toggle(() -> Effects.foodTooltipAlways, v -> Effects.foodTooltipAlways = v).when(() -> Effects.foodInfo && Effects.foodTooltip));
            this.rows.add(new EffectsPanel.Row("  Tooltip key", "Hold it to see the food values in the tooltip").keyButton(() -> com.astra.HoldKeys.foodTooltip).when(() -> Effects.foodInfo && Effects.foodTooltip && !Effects.foodTooltipAlways));
            this.rows.add(new EffectsPanel.Row("  Saturation overlay", "Your saturation as a golden outline over the hunger bar").toggle(() -> Effects.foodSaturation, v -> Effects.foodSaturation = v).when(() -> Effects.foodInfo));
            this.rows.add(new EffectsPanel.Row("  Hunger restored by held food", "The drumsticks (and saturation) the food in your hand would fill blink").toggle(() -> Effects.foodPreview, v -> Effects.foodPreview = v).when(() -> Effects.foodInfo));
            this.rows.add(new EffectsPanel.Row("  Estimated health", "The hearts the held food would heal (by regenerating) blink").toggle(() -> Effects.foodHealth, v -> Effects.foodHealth = v).when(() -> Effects.foodInfo));
            this.rows.add(new EffectsPanel.Row("  Exhaustion underlay", "Your exhaustion as a bar behind the hunger bar (singleplayer, or servers with AppleSkin / AppleSkinSpigot)").toggle(() -> Effects.foodExhaustion, v -> Effects.foodExhaustion = v).when(() -> Effects.foodInfo));
            break;
         case MOD_ITEM_HIGHLIGHT:
            this.rows.add(replacedRow("itemborders"));
            this.rows.add(new EffectsPanel.Row("Item Highlighter", "Like Item Borders: a thin border in the item's rarity or name colour on its slot").toggle(() -> Effects.itemHighlight, v -> Effects.itemHighlight = v));
            this.rows.add(new EffectsPanel.Row("  Hotbar", "Borders on the hotbar too").toggle(() -> Effects.itemHighlightHotbar, v -> Effects.itemHighlightHotbar = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("  Common items", "White borders for normal items too").toggle(() -> Effects.itemHighlightCommon, v -> Effects.itemHighlightCommon = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("  Full border", "Off: the border fades out towards the top").toggle(() -> Effects.itemHighlightFull, v -> Effects.itemHighlightFull = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("  Glow", "A soft second ring inside").toggle(() -> Effects.itemHighlightGlow, v -> Effects.itemHighlightGlow = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("  Rarity borders", "The borders in the item's rarity colour (the rows above)").toggle(() -> Effects.itemHighlightRarity, v -> Effects.itemHighlightRarity = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("  Listed items", "Highlight the items you pick in inventories, containers and the hotbar so you find them fast").toggle(() -> Effects.itemHighlightList, v -> Effects.itemHighlightList = v).when(() -> Effects.itemHighlight));
            this.rows.add(new EffectsPanel.Row("    Pick items", "Pick the items to highlight (green = highlighted)").button("Pick", () -> {
               net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
               mc.setScreen(new ItemPickScreen(mc.screen, e -> com.astra.ItemHighlighter.toggle(com.astra.DropGuard.id(e.item())))
                  .allItems().marking(i -> Effects.itemHighlightItems.contains(com.astra.DropGuard.id(i)), "click to add / remove", "Done"));
            }).when(() -> Effects.itemHighlight && Effects.itemHighlightList));
            this.rows.add(new EffectsPanel.Row("    Clear list", "Stop highlighting everything").button("Clear", () -> {
               Effects.itemHighlightItems.clear();
               Effects.save();
            }).when(() -> Effects.itemHighlight && Effects.itemHighlightList));
            this.rows.add(new EffectsPanel.Row("    Colour", "The colour of the listed items' frame").choices(new String[]{"Gold", "Green", "Cyan", "Red", "Pink", "White"}, () -> Effects.itemHighlightColour, i -> Effects.itemHighlightColour = i).when(() -> Effects.itemHighlight && Effects.itemHighlightList));
            break;
         case MOD_ITEM_SCALE:
            this.rows.add(replacedRow("item_drops_scale"));
            this.rows.add(new EffectsPanel.Row("Item Scale", "Dropped items in the world bigger or smaller").toggle(() -> Effects.itemScale, v -> Effects.itemScale = v));
            this.rows.add(new EffectsPanel.Row("  All items", "Size of every dropped item without its own size")
               .slider(0.2, 4.0, 1.0, v -> String.format(java.util.Locale.ROOT, "%.2f×", v), () -> Effects.itemScaleGlobal, v -> Effects.itemScaleGlobal = (float)(Math.round(v * 20.0) / 20.0)).when(() -> Effects.itemScale));
            this.rows.add(new EffectsPanel.Row("  Bigger far away", "Items grow with distance so you still see them")
               .slider(0.0, 3.0, 0.0, v -> v <= 0.0 ? "Off" : String.format(java.util.Locale.ROOT, "+%.0f%% / 16 blocks", v * 100.0), () -> Effects.itemScaleDistance, v -> Effects.itemScaleDistance = (float)(Math.round(v * 10.0) / 10.0)).when(() -> Effects.itemScale));
            this.rows.add(new EffectsPanel.Row("  Every item", "The list of all items with an own size for each").button("Open", () -> {
               net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
               mc.setScreen(new ItemScaleScreen(mc.screen));
            }).when(() -> Effects.itemScale));
            break;
         case MOD_MENU_SOUNDS:
            this.rows.add(new EffectsPanel.Row("Hover sound", "A soft sound when the mouse moves onto a module, an emote card, a menu entry or a button")
               .choices(HoverSound.SOUNDS, () -> Effects.hoverSound, i -> Effects.hoverSound = i));
            this.rows.add(new EffectsPanel.Row("  Volume", null).slider(0.0, 100.0, 60.0, v -> Math.round(v) + "%", () -> Effects.hoverSoundVolume, v -> Effects.hoverSoundVolume = (int)Math.round(v)).when(() -> Effects.hoverSound > 0));
            this.rows.add(new EffectsPanel.Row("Open sound", "A short soft chime when Astra's menu opens").toggle(() -> Effects.menuOpenSound, v -> Effects.menuOpenSound = v));
            this.rows.add(new EffectsPanel.Row("  Volume", null).slider(0.0, 100.0, 50.0, v -> Math.round(v) + "%", () -> Effects.menuOpenSoundVolume, v -> Effects.menuOpenSoundVolume = (int)Math.round(v)).when(() -> Effects.menuOpenSound));
            break;
         case MOD_BOSSBAR:
            this.rows.add(replacedRow("bossbartoggle"));
            this.rows.add(new EffectsPanel.Row("BossBar Toggle", "Port of the BossBar Toggle mod (MIT): show or hide boss bars, also with /bossbar toggle | on | off | status").toggle(() -> Effects.bossBarToggle, v -> Effects.bossBarToggle = v));
            this.rows.add(new EffectsPanel.Row("  Show boss bars", "Off: no boss bar at the top (Wither, Ender Dragon, raids, server bars)").toggle(() -> Effects.bossBarVisible, v -> Effects.bossBarVisible = v).when(() -> Effects.bossBarToggle));
            break;
         case MOD_DIRECTION_HUD:
            this.rows.add(new EffectsPanel.Row("Direction HUD", "A compass bar at the top: your heading (N, E, S, W), the degrees and your waypoints. Move it in the HUD editor").toggle(() -> Effects.directionHud, v -> Effects.directionHud = v));
            this.rows.add(new EffectsPanel.Row("  Waypoints", "Your Astra waypoints as markers on the bar").toggle(() -> Effects.dirHudWaypoints, v -> Effects.dirHudWaypoints = v).when(() -> Effects.directionHud));
            this.rows.add(new EffectsPanel.Row("  Degrees", "The exact heading under the bar").toggle(() -> Effects.dirHudDegrees, v -> Effects.dirHudDegrees = v).when(() -> Effects.directionHud));
            break;
         case MOD_INV_TOOLS:
            this.rows.add(new EffectsPanel.Row("Inventory Tools", "Search your inventory and lock slots").toggle(() -> Effects.invTools, v -> Effects.invTools = v));
            this.rows.add(new EffectsPanel.Row("  Search box", "A box above every inventory: slots that do not match are dimmed and the matches are counted").toggle(() -> Effects.invToolsSearch, v -> Effects.invToolsSearch = v).when(() -> Effects.invTools));
            this.rows.add(new EffectsPanel.Row("  Lock slots", "Lock key (Alt) + click a slot of your inventory to lock it: its item can't be moved, shift-clicked, swapped or thrown. Again to unlock").toggle(() -> Effects.invToolsLocks, v -> Effects.invToolsLocks = v).when(() -> Effects.invTools));
            this.rows.add(new EffectsPanel.Row("  Lock key", "Hold it and click a slot to lock or unlock it").keyButton(() -> com.astra.HoldKeys.invToolsLock).when(() -> Effects.invTools && Effects.invToolsLocks));
            this.rows.add(new EffectsPanel.Row("  Unlock all slots", "Removes every lock").button("Unlock", () -> {
               Effects.invLockedSlots.clear();
               Effects.save();
            }).when(() -> Effects.invTools && Effects.invToolsLocks));
            break;
         case MOD_ITEM_PHYSICS:
            this.rows.add(new EffectsPanel.Row("Item Physics", "Dropped items lie flat on the ground and tumble through the air").toggle(() -> Effects.itemPhysics, v -> Effects.itemPhysics = v));
            this.rows.add(new EffectsPanel.Row("  Lie flat", "Flat items (tools, food, ingots...) lie on the ground. Off: they stand still").toggle(() -> Effects.itemPhysicsFlat, v -> Effects.itemPhysicsFlat = v).when(() -> Effects.itemPhysics));
            this.rows.add(new EffectsPanel.Row("  Tumble in the air", "Thrown or falling items spin and flip until they land").toggle(() -> Effects.itemPhysicsTumble, v -> Effects.itemPhysicsTumble = v).when(() -> Effects.itemPhysics));
            break;
         case MOD_ITEM_COUNTER:
            this.rows.add(new EffectsPanel.Row("Item Counter", "Shows how many of the items you pick you carry, with icon and number. Move it in the HUD editor").toggle(() -> Effects.itemCounter, v -> Effects.itemCounter = v));
            this.rows.add(new EffectsPanel.Row("  Items", "Pick the items to count (green = counted)").button("Pick", () -> {
               net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
               mc.setScreen(new ItemPickScreen(mc.screen, e -> com.astra.ItemCounter.toggle(com.astra.DropGuard.id(e.item())))
                  .allItems().marking(i -> Effects.itemCounterItems.contains(com.astra.DropGuard.id(i)), "click to add / remove", "Done"));
            }).when(() -> Effects.itemCounter));
            this.rows.add(new EffectsPanel.Row("  Clear list", "Stop counting everything").button("Clear", () -> {
               Effects.itemCounterItems.clear();
               Effects.save();
            }).when(() -> Effects.itemCounter));
            this.rows.add(new EffectsPanel.Row("  Background", "A dark panel behind the list").toggle(() -> Effects.itemCounterBg, v -> Effects.itemCounterBg = v).when(() -> Effects.itemCounter));
            break;
         case MOD_CLEAR_BG:
            this.rows.add(new EffectsPanel.Row("Clear Background", "Allows you to remove the background of different things - pick which below").toggle(() -> Effects.clearBg, v -> Effects.clearBg = v));
            this.rows.add(new EffectsPanel.Row("  Inventories & containers", "No dark shade behind your inventory, chests, crafting tables...").toggle(() -> Effects.clearBgContainers, v -> Effects.clearBgContainers = v).when(() -> Effects.clearBg));
            this.rows.add(new EffectsPanel.Row("  Pause menu", "No dark shade behind the pause menu").toggle(() -> Effects.clearBgPause, v -> Effects.clearBgPause = v).when(() -> Effects.clearBg));
            this.rows.add(new EffectsPanel.Row("  Other menus", "No dark shade behind other screens in a world (options, signs, books...)").toggle(() -> Effects.clearBgMenus, v -> Effects.clearBgMenus = v).when(() -> Effects.clearBg));
            this.rows.add(new EffectsPanel.Row("  Blur", "No blur behind screens in a world").toggle(() -> Effects.clearBgBlur, v -> Effects.clearBgBlur = v).when(() -> Effects.clearBg));
            this.rows.add(new EffectsPanel.Row("  Chat background", "No dark strip behind chat lines").toggle(() -> Effects.clearBgChat, v -> Effects.clearBgChat = v).when(() -> Effects.clearBg));
            break;
         case MOD_TNT_TIMER:
            this.rows.add(new EffectsPanel.Row("TNT Timer", "A countdown above every lit TNT: green, then yellow, then red right before it explodes").toggle(() -> Effects.tntTimer, v -> Effects.tntTimer = v));
            break;
         case MOD_FPS_SETTINGS: {
            java.util.function.BooleanSupplier on = () -> Effects.fpsSettings;
            this.rows.add(new EffectsPanel.Row("ht3ontop2", "Master switch for the savers below (real savings only: things that are not drawn or calculated at all, no fake FPS counter)").toggle(() -> Effects.fpsSettings, v -> Effects.fpsSettings = v));
            this.rows.add(new EffectsPanel.Row("One-click boost", "Video settings that cost FPS (VSync, clouds, shadows, biome blend, weather, menu blur...) set to fast, your old ones are saved")
               .button("Boost", () -> {
                  com.astra.PerfVideo.boost();
                  Effects.fpsSettings = true;
                  Effects.badOpt = true;
                  Effects.badFarParticles = true;
                  Effects.badNoFarShadows = true;
                  Effects.badFarEntityTicks = true;
                  Effects.badSlowAnimTextures = true;
                  Effects.perfEntityCulling = true;
                  Effects.perfEntityLimits = true;
                  Effects.save();
                  this.flash("Boost on - Restore puts the video settings back");
               }));
            this.rows.add(new EffectsPanel.Row("  Restore", "Back to the video settings from before the boost")
               .button("Restore", () -> this.flash(com.astra.PerfVideo.restore() ? "Old settings back" : "Nothing to restore"))
               .when(com.astra.PerfVideo::hasBackup));
            this.rows.add(new EffectsPanel.Row("Particles behind you", "Particles that would appear behind your back are not created at all").toggle(() -> Effects.fpsConeParticles, v -> Effects.fpsConeParticles = v).when(on));
            this.rows.add(new EffectsPanel.Row("Cosmetics at a distance", "Wings, hats, auras, trails and Renders looks of players further away are not drawn").toggle(() -> Effects.fpsCosmeticLod, v -> Effects.fpsCosmeticLod = v).when(on));
            this.rows.add(new EffectsPanel.Row("    Distance", null).slider(8.0, 96.0, 4.0, v -> Math.round(v) + " blocks", () -> Effects.fpsCosmeticDist, v -> Effects.fpsCosmeticDist = (int)Math.round(v)).when(() -> Effects.fpsSettings && Effects.fpsCosmeticLod));
            this.rows.add(new EffectsPanel.Row("Nametags at a distance", "Nametags, holograms and chat bubbles of far players are not drawn").toggle(() -> Effects.fpsTagLod, v -> Effects.fpsTagLod = v).when(on));
            this.rows.add(new EffectsPanel.Row("    Distance", null).slider(8.0, 96.0, 4.0, v -> Math.round(v) + " blocks", () -> Effects.fpsTagDist, v -> Effects.fpsTagDist = (int)Math.round(v)).when(() -> Effects.fpsSettings && Effects.fpsTagLod));
            this.rows.add(new EffectsPanel.Row("Auto low-FPS mode", "Below your target for 3 seconds: cosmetics and nametags are only drawn within 20 blocks and half of the particles are dropped. Back to normal once FPS recover").toggle(() -> Effects.fpsAuto, v -> Effects.fpsAuto = v).when(on));
            this.rows.add(new EffectsPanel.Row("    Target FPS", null).slider(30.0, 240.0, 5.0, v -> Math.round(v) + " FPS", () -> Effects.fpsAutoTarget, v -> Effects.fpsAutoTarget = (int)Math.round(v)).when(() -> Effects.fpsSettings && Effects.fpsAuto));
            this.rows.add(new EffectsPanel.Row("NVIDIA Threaded Optimization", "Off by default. Stops Sodium from forcing NVIDIA's driver onto the render thread - often the biggest jump. Takes effect after a restart")
               .toggle(() -> Effects.perfNvidiaThreaded, v -> Effects.perfNvidiaThreaded = v));
            this.rows.add(new EffectsPanel.Row("Entity culling", "Entities behind walls are not drawn").toggle(() -> Effects.perfEntityCulling, v -> Effects.perfEntityCulling = v));
            this.rows.add(new EffectsPanel.Row("Particle physics off", "Particles fly through blocks (cheaper)").toggle(() -> Effects.perfNoParticlePhysics, v -> Effects.perfNoParticlePhysics = v));
            this.rows.add(new EffectsPanel.Row("  More", "Far particles, shadows, entity ticks, animated textures and the entity distances are in the Bad Optimizations and Performance modules"));
            break;
         }
         case MOD_BAD_OPT:
            this.rows.add(new EffectsPanel.Row("Bad Optimizations", "Experimental FPS tweaks. Everything is off by default - switch on what helps, switch it off again if something looks odd").toggle(() -> Effects.badOpt, v -> Effects.badOpt = v));
            this.rows.add(new EffectsPanel.Row("  Far particles", "Particles further away than this are not created at all").toggle(() -> Effects.badFarParticles, v -> Effects.badFarParticles = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("    Distance", null).slider(8.0, 96.0, 4.0, v -> Math.round(v) + " blocks", () -> Effects.badFarParticleDistance, v -> Effects.badFarParticleDistance = (int)Math.round(v)).when(() -> Effects.badOpt && Effects.badFarParticles));
            this.rows.add(new EffectsPanel.Row("  No far shadows", "Entities more than 24 blocks away get no shadow").toggle(() -> Effects.badNoFarShadows, v -> Effects.badNoFarShadows = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Slow far entities", "Entities more than 48 blocks away are updated every second tick only (they may look a little jerky)").toggle(() -> Effects.badFarEntityTicks, v -> Effects.badFarEntityTicks = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Freeze animated textures", "Water, lava, fire... stand still while a menu is open or the window is in the background").toggle(() -> Effects.badSlowAnimTextures, v -> Effects.badSlowAnimTextures = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Slower lightmap", "The light texture is rebuilt every third frame only (light changes can lag a moment)").toggle(() -> Effects.badSlowLightmap, v -> Effects.badSlowLightmap = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Particle physics off", "From Performance: particles fly through blocks (cheaper)").toggle(() -> Effects.perfNoParticlePhysics, v -> Effects.perfNoParticlePhysics = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Hide entities behind walls", "From Performance: entities you can't see are not drawn").toggle(() -> Effects.perfEntityCulling, v -> Effects.perfEntityCulling = v).when(() -> Effects.badOpt));
            this.rows.add(new EffectsPanel.Row("  Entity distance limits", "From Performance: mobs, items and XP orbs far away are not drawn (set the distances on the Performance pages)").toggle(() -> Effects.perfEntityLimits, v -> Effects.perfEntityLimits = v).when(() -> Effects.badOpt));
            break;
         case MOD_FRAME_MONITOR:
            this.rows.add(new EffectsPanel.Row("Frame Monitor", "Measures FPS, 1% lows and the cause of each stutter (GC pause / crowded scene / other). Move it in the HUD editor").toggle(() -> Effects.frameMonitor, v -> {
               Effects.frameMonitor = v;
               com.astra.FrameMonitor.reset();
            }));
            break;
         case MOD_HT3ONTOP:
            this.rows.add(new EffectsPanel.Row("ht3ontop", "Shows a pulsing \"EAT!\" under the crosshair while you are below 4 hearts").toggle(() -> Effects.ht3ontop, v -> Effects.ht3ontop = v));
            break;
         case MOD_ELYTRA_TWEAKS:
            this.rows.add(new EffectsPanel.Row("Elytra Tweaks", "Small helpers for your elytra").toggle(() -> Effects.elytraTweaks, v -> Effects.elytraTweaks = v));
            this.rows.add(new EffectsPanel.Row("  No armor stands", "Right-clicking an armor stand with an elytra in your hand does nothing, so it never lands on one").toggle(() -> Effects.elytraNoStand, v -> Effects.elytraNoStand = v).when(() -> Effects.elytraTweaks));
            break;
         case MOD_SMALL_ITEMS:
            this.rows.add(new EffectsPanel.Row("Small Items", "Every item in your hands is drawn smaller (only how it looks to you)").toggle(() -> Effects.smallItems, v -> Effects.smallItems = v));
            this.rows.add(new EffectsPanel.Row("  Size", "How big the items are: 5% = tiny, 100% = normal").slider(0.05, 1.0, () -> Effects.smallItemsScale, v -> Effects.smallItemsScale = (float)v).when(() -> Effects.smallItems));
            break;
         case MOD_NO_SWAP:
            this.rows.add(replacedRow("noitemswapanimation"));
            this.rows.add(new EffectsPanel.Row("No Item Swap Animation", "The hand stays up when you switch items instead of dipping down and back").toggle(() -> Effects.noSwapAnim, v -> Effects.noSwapAnim = v));
            this.rows.add(new EffectsPanel.Row("  Main hand", "No dip for the item in your main hand").toggle(() -> Effects.noSwapMain, v -> Effects.noSwapMain = v).when(() -> Effects.noSwapAnim));
            this.rows.add(new EffectsPanel.Row("  Off hand", "No dip for the item in your off hand").toggle(() -> Effects.noSwapOff, v -> Effects.noSwapOff = v).when(() -> Effects.noSwapAnim));
            break;
         case MOD_NAME_SKIN:
            this.rows.add(replacedRow("nameskinchanger"));
            this.rows.add(new EffectsPanel.Row("Name & Skin Changer", "Give players (or yourself) another name, skin, tier and trims - only on your screen. Profiles go on the nearest player with their key (Controls) or on anyone you pick")
               .toggle(() -> Effects.nameSkinChanger, v -> {
                  Effects.nameSkinChanger = v;
                  if (!v) {
                     com.astra.disguise.Disguises.clearAll();
                  }
               }));
            this.rows.add(new EffectsPanel.Row("  Profiles", "Make and edit profiles, pick who wears them (also /nameskinchangergui)").button("Open", () -> {
               net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
               mc.setScreen(new com.astra.disguise.NameSkinScreen(mc.screen));
            }).when(() -> Effects.nameSkinChanger));
            this.rows.add(new EffectsPanel.Row("  Clear everyone", "Everyone looks like themselves again").button("Clear", com.astra.disguise.Disguises::clearAll).when(() -> Effects.nameSkinChanger));
            break;
         case MOD_SHIELD_STATUS:
            this.rows.add(replacedRow("shieldstatus"));
            this.rows.add(new EffectsPanel.Row("Shield Status", "Port of the Shield Status mod (MIT): shields are coloured by what they can do right now").toggle(() -> Effects.shieldStatus, v -> Effects.shieldStatus = v));
            this.rows.add(new EffectsPanel.Row("  Shown players", "Whose shields get coloured").choices(new String[]{"All", "Self Only", "Other Players Only"}, () -> com.astra.shield.ShieldStatusSettings.shownPlayers.ordinal(), i -> {
               com.astra.shield.ShieldStatusSettings.shownPlayers = com.astra.shield.ShieldStatusSettings.ShownPlayers.values()[i];
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Transparency", "How see-through the shield is (0% = solid)").slider(0.0, 95.0, 5.0, v -> Math.round(v) + "%", () -> com.astra.shield.ShieldStatusSettings.transparency, v -> {
               com.astra.shield.ShieldStatusSettings.transparency = (int)Math.round(v);
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Can block", "Colour while the shield can block").toggle(() -> com.astra.shield.ShieldStatusSettings.customEnabledShieldColor, v -> {
               com.astra.shield.ShieldStatusSettings.customEnabledShieldColor = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).swatch("Can block", () -> com.astra.shield.ShieldStatusSettings.enabledColor & 0xFFFFFF, c -> {
               com.astra.shield.ShieldStatusSettings.enabledColor = 0xFF000000 | c;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Disabled", "Colour while an axe has disabled the shield").toggle(() -> com.astra.shield.ShieldStatusSettings.customDisabledShieldColor, v -> {
               com.astra.shield.ShieldStatusSettings.customDisabledShieldColor = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).swatch("Disabled", () -> com.astra.shield.ShieldStatusSettings.disabledColor & 0xFFFFFF, c -> {
               com.astra.shield.ShieldStatusSettings.disabledColor = 0xFF000000 | c;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Raising", "Colour while the shield is being raised").toggle(() -> com.astra.shield.ShieldStatusSettings.customRisingShieldColor, v -> {
               com.astra.shield.ShieldStatusSettings.customRisingShieldColor = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).swatch("Raising", () -> com.astra.shield.ShieldStatusSettings.risingColor & 0xFFFFFF, c -> {
               com.astra.shield.ShieldStatusSettings.risingColor = 0xFF000000 | c;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Blocking", "Colour while the shield blocks").toggle(() -> com.astra.shield.ShieldStatusSettings.customUsingShieldColor, v -> {
               com.astra.shield.ShieldStatusSettings.customUsingShieldColor = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).swatch("Blocking", () -> com.astra.shield.ShieldStatusSettings.usingColor & 0xFFFFFF, c -> {
               com.astra.shield.ShieldStatusSettings.usingColor = 0xFF000000 | c;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Fade back", "Fade from the disabled colour back as the cooldown runs out").toggle(() -> com.astra.shield.ShieldStatusSettings.colorInterpolation, v -> {
               com.astra.shield.ShieldStatusSettings.colorInterpolation = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            this.rows.add(new EffectsPanel.Row("  Grey texture", "Grey the shield first so the colours show truly").toggle(() -> com.astra.shield.ShieldStatusSettings.grayscaleTexture, v -> {
               com.astra.shield.ShieldStatusSettings.grayscaleTexture = v;
               com.astra.shield.ShieldStatusSettings.save();
            }).when(() -> Effects.shieldStatus));
            break;
         case MOD_SHIELD_FIXES:
            this.rows.add(replacedRow("shieldfixes"));
            this.rows.add(new EffectsPanel.Row("Shield Fixes", "Port of Shield Fixes (MIT) and Shield Extensions: a shield icon under the crosshair, the right sounds when you hit a shield and other players' blocking shown correctly").toggle(() -> Effects.shieldFixes, v -> Effects.shieldFixes = v));
            this.rows.add(new EffectsPanel.Row("  Count raise delay", "Only count a shield as up after vanilla's short raise delay").toggle(() -> com.astra.shield.ShieldFixesSettings.factorDelay, v -> {
               com.astra.shield.ShieldFixesSettings.factorDelay = v;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Crosshair icon", "The little shield under your crosshair while you raise or block").toggle(() -> com.astra.shield.ShieldFixesSettings.crosshairIcon, v -> {
               com.astra.shield.ShieldFixesSettings.crosshairIcon = v;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Show raise delay", "The icon fills up while your shield is being raised").toggle(() -> com.astra.shield.ShieldFixesSettings.showDelay, v -> {
               com.astra.shield.ShieldFixesSettings.showDelay = v;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Cooldown icon", "When to show the icon while your shield is disabled").choices(new String[]{"Never", "Shield in off hand", "Always"}, () -> com.astra.shield.ShieldFixesSettings.cooldownMode.ordinal(), i -> {
               com.astra.shield.ShieldFixesSettings.cooldownMode = com.astra.shield.ShieldFixesSettings.CooldownMode.values()[i];
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Icon colour", "Colour of the shield icon").swatch("Icon colour", () -> com.astra.shield.ShieldFixesSettings.indicatorColor & 0xFFFFFF, c -> {
               com.astra.shield.ShieldFixesSettings.indicatorColor = 0xFF000000 | c;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Disable sound", "The shield-break sound when your axe disables a shield").toggle(() -> com.astra.shield.ShieldFixesSettings.disablingSound, v -> {
               com.astra.shield.ShieldFixesSettings.disablingSound = v;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            this.rows.add(new EffectsPanel.Row("  Block sound", "The block sound when you hit a blocking shield").toggle(() -> com.astra.shield.ShieldFixesSettings.blockedSound, v -> {
               com.astra.shield.ShieldFixesSettings.blockedSound = v;
               com.astra.shield.ShieldFixesSettings.save();
            }).when(() -> Effects.shieldFixes));
            break;
         case MOD_FAST_QUIT:
            this.rows.add(replacedRow("fastquit"));
            this.rows.add(new EffectsPanel.Row("FastQuit", "Port of the FastQuit mod: leaving a singleplayer world takes you to the title screen at once while it saves in the background").toggle(() -> Effects.fastQuit, v -> Effects.fastQuit = v));
            this.rows.add(new EffectsPanel.Row("  Show toasts", "A toast when a world has finished saving").toggle(() -> com.astra.fastquit.FastQuitSettings.showToasts, v -> {
               com.astra.fastquit.FastQuitSettings.showToasts = v;
               com.astra.fastquit.FastQuitSettings.save();
            }).when(() -> Effects.fastQuit));
            this.rows.add(new EffectsPanel.Row("  Show saving time", "How long saving took, on toasts and in the world list")
               .choices(java.util.Arrays.stream(com.astra.fastquit.FastQuitSettings.ShowSavingTime.values()).map(t -> t.label).toArray(String[]::new),
                  () -> com.astra.fastquit.FastQuitSettings.showSavingTime.ordinal(), i -> {
                     com.astra.fastquit.FastQuitSettings.showSavingTime = com.astra.fastquit.FastQuitSettings.ShowSavingTime.values()[i];
                     com.astra.fastquit.FastQuitSettings.save();
                  }).when(() -> Effects.fastQuit));
            this.rows.add(new EffectsPanel.Row("  Render saving screen", "With a high render distance clearing the chunks can take a moment: show the saving screen meanwhile").toggle(() -> com.astra.fastquit.FastQuitSettings.renderSavingScreen, v -> {
               com.astra.fastquit.FastQuitSettings.renderSavingScreen = v;
               com.astra.fastquit.FastQuitSettings.save();
            }).when(() -> Effects.fastQuit));
            this.rows.add(new EffectsPanel.Row("  Several worlds at once", "Join another world while the last one is still saving").toggle(() -> com.astra.fastquit.FastQuitSettings.allowMultipleServers, v -> {
               com.astra.fastquit.FastQuitSettings.allowMultipleServers = v;
               com.astra.fastquit.FastQuitSettings.save();
            }).when(() -> Effects.fastQuit));
            this.rows.add(new EffectsPanel.Row("  Saving thread priority", "Priority of the world saving in the background (0 = unchanged)")
               .slider(0.0, 10.0, 2.0, v -> com.astra.fastquit.FastQuitSettings.priorityLabel((int)Math.round(v)), () -> com.astra.fastquit.FastQuitSettings.backgroundPriority, v -> {
                  com.astra.fastquit.FastQuitSettings.backgroundPriority = (int)Math.round(v);
                  com.astra.fastquit.FastQuitSettings.save();
               }).when(() -> Effects.fastQuit));
            break;
         case MOD_BETTER_SCREENS:
            this.rows.add(replacedRow("betterscreens"));
            this.rows.add(new EffectsPanel.Row("Better Screens", "Small improvements to menus and containers").toggle(() -> Effects.betterScreens, v -> Effects.betterScreens = v));
            this.rows.add(new EffectsPanel.Row("  Prevent closing screens", "The server can't close your chat (e.g. when a game starts)").toggle(() -> Effects.bsPreventClose, v -> Effects.bsPreventClose = v).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("  Don't reset cursor", "A menu opened right after the last one keeps the mouse where it was").toggle(() -> Effects.bsKeepCursor, v -> Effects.bsKeepCursor = v).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("    Cursor reset timer", "How soon the next menu has to open (0 = always keep it)")
               .slider(0.0, 5000.0, 1000.0, v -> v <= 0 ? "Always" : Math.round(v) + " ms", () -> Effects.bsCursorTimer, v -> Effects.bsCursorTimer = (int)(Math.round(v / 50.0) * 50)).when(() -> Effects.betterScreens && Effects.bsKeepCursor));
            this.rows.add(new EffectsPanel.Row("  Click out of containers", "Clicking next to a chest or inventory closes it").toggle(() -> Effects.bsClickOut, v -> Effects.bsClickOut = v).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("  Background opacity", "How dark it gets behind menus")
               .slider(-1.0, 100.0, -1.0, v -> v < 0 ? "Vanilla" : Math.round(v) + "%", () -> Effects.bsBgOpacity, v -> Effects.bsBgOpacity = (int)Math.round(v)).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("  Container texture opacity", "The picture of chests and inventories see-through")
               .slider(0.0, 100.0, 100.0, v -> Math.round(v) + "%", () -> Effects.bsTexOpacity, v -> Effects.bsTexOpacity = (int)Math.round(v)).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("  Label colours", "Container name and \"Inventory\"").swatch("Container name", () -> Effects.bsLabelColor, c -> Effects.bsLabelColor = c)
               .swatch("Inventory", () -> Effects.bsInvLabelColor, c -> Effects.bsInvLabelColor = c).when(() -> Effects.betterScreens));
            this.rows.add(new EffectsPanel.Row("  Remove recipe book shift", "The recipe book doesn't push the inventory to the side").toggle(() -> Effects.bsNoRecipeShift, v -> Effects.bsNoRecipeShift = v).when(() -> Effects.betterScreens));
            break;
         case MOD_KEY_OVERLAY:
            this.rows.add(replacedRow("keyoverlay"));
            this.rows.add(new EffectsPanel.Row("Keystrokes Overlay", "Your keyboard and mouse on the HUD, pressed keys light up. Move it in the HUD editor").toggle(() -> Effects.keyOverlay, v -> Effects.keyOverlay = v));
            this.rows.add(new EffectsPanel.Row("  Layout", "Whole keyboard, without numpad, the hotbar keys or the PvP keys").choices(com.astra.HudMods.LAYOUTS, () -> Effects.keyOverlayLayout, i -> Effects.keyOverlayLayout = i).when(() -> Effects.keyOverlay));
            this.rows.add(new EffectsPanel.Row("  Theme", "Classic, Modern, Apple or Rounded").choices(com.astra.HudMods.THEMES, () -> Effects.keyOverlayTheme, i -> {
               Effects.keyOverlayTheme = i;
               Effects.keyOverlayAccent = com.astra.HudMods.THEME_ACCENT[i];
            }).swatch("Pressed keys", () -> Effects.keyOverlayAccent & 0xFFFFFF, c -> Effects.keyOverlayAccent = 0xFF000000 | c).when(() -> Effects.keyOverlay));
            this.rows.add(new EffectsPanel.Row("  Size", null).slider(0.5, 5.0, 1.0, v -> String.format(java.util.Locale.ROOT, "%.1fx", v), () -> Effects.keyOverlayScale, v -> Effects.keyOverlayScale = (float)(Math.round(v * 10.0) / 10.0)).when(() -> Effects.keyOverlay));
            this.rows.add(new EffectsPanel.Row("  Mouse", "Mouse buttons in their own box").toggle(() -> Effects.keyOverlayMouse, v -> Effects.keyOverlayMouse = v).when(() -> Effects.keyOverlay));
            this.rows.add(hudEditorRow());
            break;
         case MOD_CPS_COUNTER:
            this.rows.add(replacedRow("cps-counter"));
            this.rows.add(new EffectsPanel.Row("CPS Counter", "\"Left | right\" clicks per second. Move it in the HUD editor").toggle(() -> Effects.cpsCounter, v -> Effects.cpsCounter = v)
               .swatch("Text", () -> Effects.cpsColor, c -> Effects.cpsColor = c));
            this.rows.add(new EffectsPanel.Row("  Shadow", null).toggle(() -> Effects.cpsShadow, v -> Effects.cpsShadow = v).when(() -> Effects.cpsCounter));
            this.rows.add(new EffectsPanel.Row("  \"CPS\" in front", null).toggle(() -> Effects.cpsLabel, v -> Effects.cpsLabel = v).when(() -> Effects.cpsCounter));
            this.rows.add(hudEditorRow());
            break;
         case MOD_REACH_DISPLAY:
            this.rows.add(replacedRow("advanced_reach_display"));
            this.rows.add(new EffectsPanel.Row("Advanced Reach Display", "How far you are from what you aim at and how far your hits were (eyes to the hitbox)").toggle(() -> Effects.reachDisplay, v -> Effects.reachDisplay = v)
               .swatch("Text", () -> Effects.reachColor, c -> Effects.reachColor = c));
            this.rows.add(new EffectsPanel.Row("  Distance", "To the player under your crosshair, live").toggle(() -> Effects.reachLive, v -> Effects.reachLive = v).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("  Last hit", "How far your last hit was").toggle(() -> Effects.reachHit, v -> Effects.reachHit = v).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("  Average", "Average of your last hits").toggle(() -> Effects.reachAvg, v -> Effects.reachAvg = v).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("    Hits counted", null).slider(2.0, 50.0, 5.0, v -> Math.round(v) + "", () -> Effects.reachAvgCount, v -> Effects.reachAvgCount = (int)Math.round(v)).when(() -> Effects.reachDisplay && Effects.reachAvg));
            this.rows.add(new EffectsPanel.Row("  Players only", "Off: every entity").toggle(() -> Effects.reachPlayersOnly, v -> Effects.reachPlayersOnly = v).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("  Decimals", null).slider(1.0, 4.0, 2.0, v -> Math.round(v) + "", () -> Effects.reachDecimals, v -> Effects.reachDecimals = (int)Math.round(v)).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("  Size", null).slider(0.5, 4.0, 1.0, v -> String.format(java.util.Locale.ROOT, "%.1fx", v), () -> Effects.reachScale, v -> Effects.reachScale = (float)(Math.round(v * 10.0) / 10.0)).when(() -> Effects.reachDisplay));
            this.rows.add(new EffectsPanel.Row("  Shadow", null).toggle(() -> Effects.reachShadow, v -> Effects.reachShadow = v).when(() -> Effects.reachDisplay));
            this.rows.add(hudEditorRow());
            break;
         case MOD_XHAIR_ADDONS:
            this.rows.add(replacedRow("crosshairaddons"));
            this.rows.add(new EffectsPanel.Row("Crosshair Addons", "Small icons around your crosshair. They grow with GUI Tweaks > Crosshair size").toggle(() -> Effects.xhairAddons, v -> Effects.xhairAddons = v));
            this.rows.add(new EffectsPanel.Row("  Entity indicator", "Brackets while your crosshair is on a player").toggle(() -> Effects.xhairIndicator, v -> Effects.xhairIndicator = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("    All entities", "Not only players").toggle(() -> Effects.xhairIndicatorAll, v -> Effects.xhairIndicatorAll = v).when(() -> Effects.xhairAddons && Effects.xhairIndicator));
            this.rows.add(new EffectsPanel.Row("  Hitmarker", "An X when your arrow hits a player").toggle(() -> Effects.xhairHitmarker, v -> Effects.xhairHitmarker = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("    On every hit", "Also when you hit a player with a weapon").toggle(() -> Effects.xhairHitmarkerOnAttack, v -> Effects.xhairHitmarkerOnAttack = v).when(() -> Effects.xhairAddons && Effects.xhairHitmarker));
            this.rows.add(new EffectsPanel.Row("  Elytra", "A small elytra under the crosshair while you wear one").toggle(() -> Effects.xhairElytra, v -> Effects.xhairElytra = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Shield indicator", "A shield under the crosshair while the player you aim at is blocking").toggle(() -> Effects.xhairShieldIndicator, v -> Effects.xhairShieldIndicator = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Shield break", "A breaking shield when you disable a shield").toggle(() -> Effects.xhairShieldBreak, v -> Effects.xhairShieldBreak = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Shadow", "A soft shadow so the icons stay readable on bright ground").toggle(() -> Effects.xhairBlend, v -> Effects.xhairBlend = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  In third person", "Also when the camera is behind you").toggle(() -> Effects.xhairAddonsThirdPerson, v -> Effects.xhairAddonsThirdPerson = v).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Icons left / right", "Moves the icons away from the crosshair's middle (all icons show while you move it)")
               .slider(-40.0, 40.0, 0.0, v -> Math.round(v) + " px", () -> Effects.xhairIconX, v -> {
                  Effects.xhairIconX = (int)Math.round(v);
                  com.astra.CrosshairAddons.previewUntil = System.currentTimeMillis() + 2500L;
               }).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Icons up / down", "Below the crosshair: more; above it: less")
               .slider(-40.0, 40.0, 0.0, v -> Math.round(v) + " px", () -> Effects.xhairIconY, v -> {
                  Effects.xhairIconY = (int)Math.round(v);
                  com.astra.CrosshairAddons.previewUntil = System.currentTimeMillis() + 2500L;
               }).when(() -> Effects.xhairAddons));
            this.rows.add(new EffectsPanel.Row("  Icon size", "The icons alone, on top of GUI Tweaks > Crosshair size")
               .slider(0.5, 3.0, 1.0, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> Effects.xhairIconScale, v -> {
                  Effects.xhairIconScale = (float)(Math.round(v * 4.0) / 4.0);
                  com.astra.CrosshairAddons.previewUntil = System.currentTimeMillis() + 2500L;
               }).when(() -> Effects.xhairAddons));
            break;
         case MOD_OLD_POTIONS:
            this.rows.add(replacedRow("oldpotions"));
            this.rows.add(new EffectsPanel.Row("Old Potions", "Every effect gets its colour from before 1.19.4 (potions, arrows, particles)").toggle(() -> Effects.oldPotionColours, v -> Effects.oldPotionColours = v));
            this.rows.add(new EffectsPanel.Row("  Potion glint", "Potions shimmer with the enchantment glint like in old versions").toggle(() -> Effects.potionGlint, v -> Effects.potionGlint = v));
            this.rows.add(new EffectsPanel.Row("  1.8.9 bottles", "Round potion bottles like in 1.8.9").toggle(() -> Effects.oldPotions, com.astra.OldPotions::set));
            break;
         case MOD_TIER_TAGGER:
            this.rows.add(replacedRow("tier-tagger"));
            this.rows.add(new EffectsPanel.Row("Tier Tagger", "The MCTiers tier in front of names (nametag, chat), /tiertagger <name> shows the profile")
               .toggle(() -> Effects.tierTagger, v -> Effects.tierTagger = v));
            this.rows.add(new EffectsPanel.Row("  Game mode", "Which tier is shown (a key in Controls › Astra tiers cycles through them)")
               .choices(com.astra.TierLists.titles(com.astra.TierLists.MCTIERS_MODES), () -> com.astra.TierLists.index(com.astra.TierLists.MCTIERS_MODES, Effects.tierTaggerMode), i -> Effects.tierTaggerMode = com.astra.TierLists.MCTIERS_MODES.get(i).id())
               .when(() -> Effects.tierTagger && Effects.tierTaggerList == 0));
            this.rows.add(new EffectsPanel.Row("  Game mode", "Which tier is shown (a key in Controls › Astra tiers cycles through them)")
               .choices(com.astra.TierLists.titles(com.astra.TierLists.SUBTIERS_MODES), () -> com.astra.TierLists.index(com.astra.TierLists.SUBTIERS_MODES, Effects.tierTaggerMode), i -> Effects.tierTaggerMode = com.astra.TierLists.SUBTIERS_MODES.get(i).id())
               .when(() -> Effects.tierTagger && Effects.tierTaggerList == 1));
            this.rows.add(new EffectsPanel.Row("  Show highest", "Never / if not ranked in the chosen mode / always the best tier")
               .choices(com.astra.TierLists.TAGGER_HIGHEST, () -> Effects.tierTaggerHighest, i -> Effects.tierTaggerHighest = i).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  Icons", "Game mode icon in front of the tier").toggle(() -> Effects.tierTaggerIcons, v -> Effects.tierTaggerIcons = v).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  Icon style", "Classic, MCTiers or the Minecraft items")
               .choices(com.astra.TierLists.ICON_STYLES, () -> Effects.tierIconStyle, i -> Effects.tierIconStyle = i).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  Tierlist", "Which list the tiers come from (Tier Tagger's Tierlist setting)")
               .choices(com.astra.TierLists.TAGGER_LISTS, () -> Effects.tierTaggerList, i -> {
                  Effects.tierTaggerList = i;
                  Effects.tierTaggerMode = com.astra.TierLists.taggerModes().get(0).id();
               }).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  Show retired", "Retired players keep their peak tier as RHT2 / RLT3").toggle(() -> Effects.tierTaggerRetired, v -> Effects.tierTaggerRetired = v).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  In chat", "The sender's tier in front of chat messages").toggle(() -> Effects.tierTaggerChat, v -> Effects.tierTaggerChat = v).when(() -> Effects.tierTagger));
            this.rows.add(new EffectsPanel.Row("  In the tab list", "Tier in the player list too").toggle(() -> Effects.tierTaggerTab, v -> Effects.tierTaggerTab = v).when(() -> Effects.tierTagger));
            break;
         case MOD_TIERS:
            this.rows.add(replacedRow("tiers"));
            this.rows.add(new EffectsPanel.Row("Tiers", "The PvPTiers tier after names (nametag, chat), /tiers <name> shows the profile")
               .toggle(() -> Effects.tiers, v -> Effects.tiers = v));
            this.rows.add(new EffectsPanel.Row("  Game mode", "The mode for \"Selected\"")
               .choices(com.astra.TierLists.titles(com.astra.TierLists.PVPTIERS_MODES), () -> com.astra.TierLists.index(com.astra.TierLists.PVPTIERS_MODES, Effects.tiersMode), i -> Effects.tiersMode = com.astra.TierLists.PVPTIERS_MODES.get(i).id())
               .when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  Display", "Highest tier, the selected mode, or the selected mode and else the highest")
               .choices(com.astra.TierLists.TIERS_DISPLAY, () -> Effects.tiersDisplay, i -> Effects.tiersDisplay = i).when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  Icons", "Game mode icon in front of the tier").toggle(() -> Effects.tiersIcons, v -> Effects.tiersIcons = v).when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  Icon style", "Classic, MCTiers or the Minecraft items")
               .choices(com.astra.TierLists.ICON_STYLES, () -> Effects.tierIconStyle, i -> Effects.tierIconStyle = i).when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  Coloured separator", "The | in the tier's colour").toggle(() -> Effects.tiersAdaptiveSeparator, v -> Effects.tiersAdaptiveSeparator = v).when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  In chat", "The sender's tier in front of chat messages").toggle(() -> Effects.tiersChat, v -> Effects.tiersChat = v).when(() -> Effects.tiers));
            this.rows.add(new EffectsPanel.Row("  In the tab list", "Tier in the player list too").toggle(() -> Effects.tiersTab, v -> Effects.tiersTab = v).when(() -> Effects.tiers));
            break;
         case MOD_SHULKER_PREVIEW:
            this.rows.add(replacedRow("simpleshulkerpreview"));
            this.rows.add(new EffectsPanel.Row("Simple Shulker Preview", "The first item inside small on the shulker box icon (a box named like an item id shows that item)")
               .toggle(() -> Effects.shulkerPreview, v -> Effects.shulkerPreview = v));
            this.rows.add(new EffectsPanel.Row("  Fill bar", "How full the box is, as a bar under the icon").toggle(() -> Effects.shulkerPreviewBar, v -> Effects.shulkerPreviewBar = v).when(() -> Effects.shulkerPreview));
            break;
         case MOD_SHULKER_TOOLTIP:
            this.rows.add(replacedRow("shulkerboxtooltip"));
            this.rows.add(new EffectsPanel.Row("Shulker Box Tooltip", "The contents key (Shift) shows the contents of shulkers and containers as a grid, with the every slot key (Alt) every slot")
               .toggle(() -> Effects.shulkerTooltip, v -> Effects.shulkerTooltip = v));
            this.rows.add(new EffectsPanel.Row("  Contents key", "Hold it over a shulker box to see what is inside").keyButton(() -> com.astra.HoldKeys.shulkerContents).when(() -> Effects.shulkerTooltip));
            this.rows.add(new EffectsPanel.Row("  Every slot key", "Hold it together with the contents key to see every slot, also the empty ones").keyButton(() -> com.astra.HoldKeys.shulkerEverySlot).when(() -> Effects.shulkerTooltip));
            this.rows.add(new EffectsPanel.Row("  Keep in place key", "In an inventory: hold it over a box and its preview stays where it is, the items under the mouse get their own tooltip").keyButton(() -> com.astra.HoldKeys.shulkerHold).when(() -> Effects.shulkerTooltip));
            this.rows.add(new EffectsPanel.Row("  Coloured preview", "The grid in the shulker box's colour").toggle(() -> Effects.shulkerTooltipColoured, v -> Effects.shulkerTooltipColoured = v).when(() -> Effects.shulkerTooltip));
            break;
         case MOD_ANCHOR_OPTIMIZER:
            this.rows.add(replacedRow("herosanchoroptimizer"));
            this.rows.add(new EffectsPanel.Row("HerosAnchorOptimizer", "On a server with high ping a charged respawn anchor you click is removed right away on your side, so the next one can be placed instantly")
               .toggle(() -> Effects.anchorOptimizer, v -> Effects.anchorOptimizer = v));
            break;
         case MOD_CHAT_HEADS:
            this.rows.add(replacedRow("chat_heads"));
            this.rows.add(new EffectsPanel.Row("Chat Heads", "The sender's skin head in front of their chat message").toggle(() -> Effects.chatHeads, v -> Effects.chatHeads = v));
            break;
         case MOD_EFFECT_TIMER:
            this.rows.add(replacedRow("statuseffecttimer"));
            this.rows.add(new EffectsPanel.Row("Status Effect Timer", "The time left small inside each effect icon at the top right, the level (II, III) in its corner").toggle(() -> Effects.effectTimer, v -> Effects.effectTimer = v));
            break;
         case MOD_NO_RELOAD:
            this.rows.add(replacedRow("rrls"));
            this.rows.add(new EffectsPanel.Row("RRLS", "Like RRLS (Remove Reloading Screen): changing packs (or F3+T) loads in the background with no loading screen, just \"Loading packs... %\" at the bottom right").toggle(() -> Effects.noReloadScreen, v -> Effects.noReloadScreen = v));
            break;
         case MOD_CLEAR_FLUIDS:
            this.rows.add(replacedRow("clearwaterlava"));
            this.rows.add(new EffectsPanel.Row("Clear Water/Lava/Powder Snow", "Like Clear Water/Lava/Powder Snow: no thick fog in them").toggle(() -> Effects.clearFluids, v -> Effects.clearFluids = v));
            this.rows.add(new EffectsPanel.Row("  Water", null).toggle(() -> Effects.clearWater, v -> Effects.clearWater = v).when(() -> Effects.clearFluids));
            this.rows.add(new EffectsPanel.Row("  Lava", null).toggle(() -> Effects.clearLava, v -> Effects.clearLava = v).when(() -> Effects.clearFluids));
            this.rows.add(new EffectsPanel.Row("  Powder snow", null).toggle(() -> Effects.clearSnow, v -> Effects.clearSnow = v).when(() -> Effects.clearFluids));
            break;
         case MOD_CHAT_TOOLS:
            this.rows.add(replacedRow("chattools"));
            this.rows.add(new EffectsPanel.Row("Chat Tools", "Handy extras for the chat").toggle(() -> Effects.chatTools, v -> Effects.chatTools = v));
            this.rows.add(new EffectsPanel.Row("  Time stamps", "[12:30:05] in front of every message - hover for the date, click for the copy menu").toggle(() -> Effects.chatTime, v -> Effects.chatTime = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Stack repeats", "The same message again becomes one line with (2), (3)...").toggle(() -> Effects.chatStack, v -> Effects.chatStack = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Notifier", "Your name in someone's message: \"Received messages!\" and a gold [!] in front").toggle(() -> Effects.chatNotify, v -> Effects.chatNotify = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("    Ping sound", "A note block ping when your name comes").toggle(() -> Effects.chatNotifySound, v -> Effects.chatNotifySound = v).when(() -> Effects.chatTools && Effects.chatNotify));
            this.rows.add(new EffectsPanel.Row("  Chat bubbles", "Players' chat messages above their heads for 8 seconds").toggle(() -> Effects.chatBubbles, v -> Effects.chatBubbles = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Restore chat", "After a disconnect the old messages come back").toggle(() -> Effects.chatRestore, v -> Effects.chatRestore = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Longer history", "Keeps 1000 messages instead of 100").toggle(() -> Effects.chatLonger, v -> Effects.chatLonger = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Right-click copies", "Right-click a line in the open chat to copy its message").toggle(() -> Effects.chatCopy, v -> Effects.chatCopy = v).when(() -> Effects.chatTools));
            this.rows.add(new EffectsPanel.Row("  Search box", "A search box in the open chat: only matching messages stay").toggle(() -> Effects.chatSearch, v -> Effects.chatSearch = v).when(() -> Effects.chatTools));
            break;
         case MOD_NO_PACK_WARNINGS:
            this.rows.add(replacedRow("no-resource-pack-warnings"));
            this.rows.add(new EffectsPanel.Row("No Resource Pack Warnings", "Like No Resource Pack Warnings: packs for older or newer versions are not red and need no \"are you sure?\"").toggle(() -> Effects.noPackWarnings, v -> Effects.noPackWarnings = v));
            break;
         case MOD_FAST_ITEMS:
            this.rows.add(new EffectsPanel.Row("Fast Items", "Dropped items don't spin: they face you, and flat items (swords, potions...) are drawn as a flat picture")
               .toggle(() -> Effects.fastItems, v -> Effects.fastItems = v));
            this.rows.add(new EffectsPanel.Row("  Shadows", "Dropped items still cast a shadow").toggle(() -> Effects.fastItemsShadows, v -> Effects.fastItemsShadows = v).when(() -> Effects.fastItems));
            this.rows.add(new EffectsPanel.Row("  Sides of flat items", "Keep the thin edges of flat items").toggle(() -> Effects.fastItemsSides, v -> Effects.fastItemsSides = v).when(() -> Effects.fastItems));
            this.rows.add(new EffectsPanel.Row("  Blocks too", "Blocks and other 3D items also face you instead of spinning").toggle(() -> Effects.fastItems3d, v -> Effects.fastItems3d = v).when(() -> Effects.fastItems));
            break;
         case MOD_SIDEKICK:
            this.rows.add(new EffectsPanel.Row("Sidekick", "A Minecraft animal that walks next to you — everyone with Astra sees it")
               .choices(java.util.Arrays.stream(com.astra.Sidekicks.KINDS).map(com.astra.Sidekicks::label).toArray(String[]::new),
                  () -> Math.max(0, java.util.Arrays.asList(com.astra.Sidekicks.KINDS).indexOf(com.astra.Extras.sidekick())),
                  i -> com.astra.Extras.setSidekick(com.astra.Sidekicks.KINDS[i])));
            this.rows.add(new EffectsPanel.Row("  Name", "A name over your sidekick - everyone with Astra sees it (empty = no name)").button("Rename", () ->
               TextPrompt.open("Name your sidekick", com.astra.Extras.sidekickName(), 24, com.astra.Extras::setSidekickName)).when(() -> !com.astra.Extras.sidekick().isEmpty()));
            this.rows.add(new EffectsPanel.Row("  Tip", "Crouch next to it to pet it. Stand still and it sits down."));
            break;
         case MOD_NO_REFRESH_SCROLL:
            this.rows.add(new EffectsPanel.Row("No Refresh Scroll", "Press Refresh in the server list and it stays where you had scrolled to, instead of jumping back to the top")
               .toggle(() -> Effects.noRefreshScroll, v -> Effects.noRefreshScroll = v));
            break;
         case MOD_MOTION_BLUR:
            this.rows.add(new EffectsPanel.Row("Motion Blur", "Each frame fades into the next, so fast camera turns leave a soft trail. The HUD stays sharp")
               .toggle(() -> Effects.motionBlur, v -> Effects.motionBlur = v));
            this.rows.add(new EffectsPanel.Row("  Strength", "How much of the last frame stays on screen")
               .slider(1.0, 9.0, 1.0, v -> Math.round(v * 10) + " %", () -> Effects.motionBlurStrength, v -> Effects.motionBlurStrength = (int)Math.round(v)).when(() -> Effects.motionBlur));
            this.rows.add(new EffectsPanel.Row("  Blur hand", "Off: your hand and item stay sharp, only the world blurs").toggle(() -> Effects.motionBlurHand, v -> Effects.motionBlurHand = v).when(() -> Effects.motionBlur));
            break;
         case MOD_CROSSHAIR_ADDONS:
            this.rows.add(new EffectsPanel.Row("Crosshair Tweaks", "Your crosshair changes colour while you look at a player")
               .toggle(() -> Effects.crosshairAddons, v -> Effects.crosshairAddons = v)
               .swatch("Colour on a player", () -> Effects.xhairTargetColor, c -> Effects.xhairTargetColor = c));
            this.rows.add(new EffectsPanel.Row("  Friends", "Own colour on players in your Astra friends list")
               .toggle(() -> Effects.xhairFriends, v -> Effects.xhairFriends = v)
               .swatch("Friends", () -> Effects.xhairFriendColor, c -> Effects.xhairFriendColor = c).when(() -> Effects.crosshairAddons));
            this.rows.add(new EffectsPanel.Row("  Mobs", "Colour on mobs: hostile (zombies, creepers...) and others")
               .toggle(() -> Effects.xhairMobs, v -> Effects.xhairMobs = v)
               .swatch("Hostile mobs", () -> Effects.xhairHostileColor, c -> Effects.xhairHostileColor = c).when(() -> Effects.crosshairAddons));
            this.rows.add(new EffectsPanel.Row("  Other mobs", "Animals and other friendly mobs")
               .swatch("Other mobs", () -> Effects.xhairPassiveColor, c -> Effects.xhairPassiveColor = c).when(() -> Effects.crosshairAddons && Effects.xhairMobs));
            this.rows.add(new EffectsPanel.Row("  Elytra", "Own colour while you fly with an elytra")
               .toggle(() -> Effects.xhairElytraTint, v -> Effects.xhairElytraTint = v)
               .swatch("Elytra", () -> Effects.xhairElytraColor, c -> Effects.xhairElytraColor = c).when(() -> Effects.crosshairAddons));
            break;
         case MOD_RENDERS:
            // --- Players ---
            EffectsPanel.Row ph = new EffectsPanel.Row("Players", null);
            ph.heading = true;
            this.rows.add(ph);
            this.rows.add(new EffectsPanel.Row("Glowing players", "Astra's own looks around other players (live preview on the right)").toggle(() -> Effects.glowPlayers, v -> Effects.glowPlayers = v)
               .swatch("Colour", () -> Effects.glowColor, c -> Effects.glowColor = c));
            this.rows.add(new EffectsPanel.Row("  Style", "Outline: Minecraft's outline. Soft aura: a light shell. Chams: see-through fill + outline in its own colour. Pulse: breathing glow. Rainbow / Gradient: colours that flow. Wireframe: the model's mesh. Rim light: bright edges")
               .choices(com.astra.Looks.PLAYER_STYLES, () -> Effects.glowStyle, i -> Effects.glowStyle = i).when(() -> Effects.glowPlayers));
            this.rows.add(new EffectsPanel.Row("  Second colour", "Chams: the outline. Pulse, Gradient, Rim light: the other end of the colour").swatch("Colour 2", () -> Effects.glowColor2, c -> Effects.glowColor2 = c)
               .when(() -> Effects.glowPlayers && (Effects.glowStyle == com.astra.Looks.CHAMS || Effects.glowStyle >= com.astra.Looks.PULSE && Effects.glowStyle != com.astra.Looks.RAINBOW && Effects.glowStyle != com.astra.Looks.WIRE)));
            this.rows.add(new EffectsPanel.Row("  Fill", "How strongly the body is filled / how bright the lines are").slider(0.0, 100.0, 5.0, v -> Math.round(v) + "%", () -> Effects.glowFill, v -> Effects.glowFill = (int)Math.round(v))
               .when(() -> Effects.glowPlayers && Effects.glowStyle >= com.astra.Looks.CHAMS));
            this.rows.add(new EffectsPanel.Row("  Thickness", "How far the glow reaches out from the body").slider(1.0, 10.0, 1.0, v -> String.valueOf(Math.round(v)), () -> Effects.glowThickness, v -> Effects.glowThickness = (int)Math.round(v))
               .when(() -> Effects.glowPlayers && Effects.glowStyle != com.astra.Looks.OUTLINE && Effects.glowStyle != com.astra.Looks.CHAMS));
            this.rows.add(new EffectsPanel.Row("  Speed", "How fast it pulses / flows").slider(1.0, 10.0, 1.0, v -> String.valueOf(Math.round(v)), () -> Effects.glowSpeed, v -> Effects.glowSpeed = (int)Math.round(v))
               .when(() -> Effects.glowPlayers && (Effects.glowStyle == com.astra.Looks.AURA || Effects.glowStyle >= com.astra.Looks.PULSE)));
            this.rows.add(new EffectsPanel.Row("  Outline", "Minecraft's outline on top of the look, in the look's colour").toggle(() -> Effects.glowOutline, v -> Effects.glowOutline = v)
               .when(() -> Effects.glowPlayers && Effects.glowStyle >= com.astra.Looks.CHAMS));
            this.rows.add(new EffectsPanel.Row("  See through walls", "Off: only players you can actually see. On: also behind walls").toggle(() -> Effects.glowSeeThrough, v -> Effects.glowSeeThrough = v)
               .when(() -> Effects.glowPlayers));
            this.rows.add(new EffectsPanel.Row("  On yourself (F5)", "Also on your own body in third person").toggle(() -> Effects.glowSelf, v -> Effects.glowSelf = v).when(() -> Effects.glowPlayers));
            // --- Hands ---
            EffectsPanel.Row hh = new EffectsPanel.Row("Hands", null);
            hh.heading = true;
            this.rows.add(hh);
            this.rows.add(new EffectsPanel.Row("Hand chams", "Your first-person hands in Astra's looks (the preview only shows players)").toggle(() -> Effects.handChams, v -> Effects.handChams = v)
               .swatch("Hands", () -> Effects.handChamsColor, c -> Effects.handChamsColor = c));
            this.rows.add(new EffectsPanel.Row("  Style", "Chams: plain see-through colour. Pulse, Rainbow, Gradient, Wireframe, Rim light, Soft aura")
               .choices(com.astra.Looks.HAND_STYLES, () -> Effects.handStyle, i -> Effects.handStyle = i).when(() -> Effects.handChams));
            this.rows.add(new EffectsPanel.Row("  Second colour", "Pulse, Gradient, Rim light: the other end of the colour").swatch("Colour 2", () -> Effects.handColor2, c -> Effects.handColor2 = c)
               .when(() -> Effects.handChams && (Effects.handStyle == 1 || Effects.handStyle == 3 || Effects.handStyle == 5)));
            this.rows.add(new EffectsPanel.Row("  Opacity", null).slider(5.0, 100.0, 45.0, v -> Math.round(v) + "%", () -> Effects.handChamsOpacity, v -> Effects.handChamsOpacity = (int)Math.round(v)).when(() -> Effects.handChams));
            this.rows.add(new EffectsPanel.Row("  Thickness", "How far the glow reaches out from the hand").slider(1.0, 10.0, 1.0, v -> String.valueOf(Math.round(v)), () -> Effects.handThickness, v -> Effects.handThickness = (int)Math.round(v))
               .when(() -> Effects.handChams && Effects.handStyle != 0 && Effects.handStyle != 4));
            this.rows.add(new EffectsPanel.Row("  Speed", "How fast it pulses / flows").slider(1.0, 10.0, 1.0, v -> String.valueOf(Math.round(v)), () -> Effects.handSpeed, v -> Effects.handSpeed = (int)Math.round(v))
               .when(() -> Effects.handChams && Effects.handStyle != 0 && Effects.handStyle != 4));
            break;
         case MOD_NAMETAGS:
            this.rows.add(new EffectsPanel.Row("Ping", "Their ping behind their name").toggle(() -> Effects.nametagPing, v -> Effects.nametagPing = v));
            this.rows.add(new EffectsPanel.Row("Your own nametag", "Switch on \"Nametag in F5\" under HUD to see yours"));
            this.rows.add(new EffectsPanel.Row("Custom look", "All nametags (players, mobs, armor stands) with your own size, height and background").toggle(() -> Effects.nametagStyle, v -> Effects.nametagStyle = v));
            this.rows.add(new EffectsPanel.Row("  Size", "How big nametags are")
               .slider(25.0, 300.0, 100.0, v -> Math.round(v) + " %", () -> Effects.nametagScale, v -> Effects.nametagScale = (int)Math.round(v)).when(() -> Effects.nametagStyle));
            this.rows.add(new EffectsPanel.Row("  Height", "Moves nametags up or down")
               .slider(-100.0, 200.0, 0.0, v -> String.format(java.util.Locale.ROOT, "%+.2f blocks", v / 100.0), () -> Effects.nametagHeight, v -> Effects.nametagHeight = (int)Math.round(v)).when(() -> Effects.nametagStyle));
            this.rows.add(new EffectsPanel.Row("  Background", "The box behind the name")
               .toggle(() -> Effects.nametagBg, v -> Effects.nametagBg = v)
               .swatch("Background", () -> Effects.nametagBgColor, c -> Effects.nametagBgColor = c).when(() -> Effects.nametagStyle));
            this.rows.add(new EffectsPanel.Row("  Background opacity", "0 % = invisible")
               .slider(0.0, 100.0, 25.0, v -> Math.round(v) + " %", () -> Effects.nametagBgOpacity, v -> Effects.nametagBgOpacity = (int)Math.round(v)).when(() -> Effects.nametagStyle && Effects.nametagBg));
            this.rows.add(new EffectsPanel.Row("  Text shadow", "A shadow under the letters, easier to read").toggle(() -> Effects.nametagShadow, v -> Effects.nametagShadow = v).when(() -> Effects.nametagStyle));
            break;
         case MOD_GUI_TWEAKS:
            this.rows.add(new EffectsPanel.Row("No menu blur", "Menus don't blur the game behind them (also more fps)").toggle(() -> Effects.guiNoBlur, v -> Effects.guiNoBlur = v));
            this.rows.add(new EffectsPanel.Row("Durability numbers", "Durability in % over damageable items in your hotbar").toggle(() -> Effects.guiDurability, v -> Effects.guiDurability = v));
            this.rows.add(new EffectsPanel.Row("Effect timers", "Your potion effects with the time left, at the screen edge").toggle(() -> Effects.guiEffects, v -> Effects.guiEffects = v)
               .choices(new String[]{"Left", "Right"}, () -> Effects.guiEffectsSide, i -> Effects.guiEffectsSide = i));
            if (com.astra.GuiScales.otherMod()) {
               this.rows.add(new EffectsPanel.Row("GUI scales", "The Precise GUI Scale mod is installed, so its own settings are used (remove it to use Astra's)"));
            } else {
               EffectsPanel.Row head = new EffectsPanel.Row("GUI scales", "Each part at its own size, also between the steps (2.5…) — after Precise GUI Scale by Zexn (MIT). Far left = Normal");
               head.heading = true;
               this.rows.add(head);
               this.rows.add(scaleRow("  HUD", "Everything on screen in game: crosshair, scoreboard, effects…", () -> Effects.guiHudScale, v -> Effects.guiHudScale = v));
               this.rows.add(scaleRow("  Hotbar", "Hotbar, hearts, hunger and XP", () -> Effects.guiHotbarScale, v -> Effects.guiHotbarScale = v));
               this.rows.add(scaleRow("  Chat", "The chat, closed and open", () -> Effects.guiChatScale, v -> Effects.guiChatScale = v));
               this.rows.add(scaleRow("  Inventories", "Inventories, chests and every other container", () -> Effects.guiInventoryScale, v -> Effects.guiInventoryScale = v));
               this.rows.add(scaleRow("  Menus", "Pause menu, options, server list…", () -> Effects.guiMenuScale, v -> Effects.guiMenuScale = v));
            }
            this.rows.add(new EffectsPanel.Row("Astra menu background", "Astra's own calm background behind the server list, options and other menus outside a world (off = as before)")
               .toggle(() -> com.astra.MenuTheme.menuBackdrop(), v -> {
                  com.astra.MenuTheme.menuBackdrop = v;
                  com.astra.MenuTheme.save();
               }));
            this.rows.add(new EffectsPanel.Row("Pause menu", "What's behind the pause (escape) menu")
               .choices(com.astra.MenuTheme.PAUSE_STYLES, () -> com.astra.MenuTheme.pauseStyle, i -> {
                  com.astra.MenuTheme.pauseStyle = i;
                  com.astra.MenuTheme.save();
               }));
            this.rows.add(new EffectsPanel.Row("  Disconnect on top", "Disconnect where Mod Menu's \"Mods\" button is, \"Mods\" at the bottom")
               .toggle(() -> Effects.pauseDisconnectUp, v -> Effects.pauseDisconnectUp = v));
            this.rows.add(new EffectsPanel.Row("  Leave Confirm", "Disconnect needs a second click within 3 seconds")
               .toggle(() -> Effects.leaveConfirm, v -> Effects.leaveConfirm = v));
            this.rows.add(new EffectsPanel.Row("Crosshair size", "The crosshair as big as at that GUI scale (Normal = like the rest of the GUI)")
               .choices(new String[]{"Normal", "1", "2", "3", "4", "5", "6"}, com.astra.AstraConfig::crosshairSize, i -> {
                  com.astra.AstraConfig.setCrosshairSize(i);
                  // The menu keeps its own copy for Apply; keep it in step.
                  if (net.minecraft.client.Minecraft.getInstance().screen instanceof AstraScreen m) {
                     m.syncCrosshairSize();
                  }
               }));
            this.rows.add(new EffectsPanel.Row("Crosshair", "Your own drawn crosshair instead of the picture (Off = the normal / Looks crosshair)")
               .choices(com.astra.CustomCrosshair.STYLES, () -> Effects.xhairStyle, i -> Effects.xhairStyle = i)
               .swatch("Colour", () -> Effects.xhairColor, v -> Effects.xhairColor = v, () -> Effects.xhairStyle > 0));
            this.rows.add(new EffectsPanel.Row("  Length", null)
               .slider(1.0, 20.0, 6.0, v -> Math.round(v) + " px", () -> Effects.xhairLength, v -> Effects.xhairLength = (int)Math.round(v))
               .when(() -> Effects.xhairStyle == 1 || Effects.xhairStyle == 3 || Effects.xhairStyle == 4 || Effects.xhairStyle == 5));
            this.rows.add(new EffectsPanel.Row("  Thickness", null)
               .slider(1.0, 6.0, 2.0, v -> Math.round(v) + " px", () -> Effects.xhairThickness, v -> Effects.xhairThickness = (int)Math.round(v))
               .when(() -> Effects.xhairStyle > 0));
            this.rows.add(new EffectsPanel.Row("  Gap", "Space in the middle")
               .slider(0.0, 15.0, 3.0, v -> Math.round(v) + " px", () -> Effects.xhairGap, v -> Effects.xhairGap = (int)Math.round(v))
               .when(() -> Effects.xhairStyle == 1 || Effects.xhairStyle == 3 || Effects.xhairStyle == 4 || Effects.xhairStyle == 5));
            this.rows.add(new EffectsPanel.Row("  Vanilla see-through", "Blends with the ground like the normal crosshair (inverts it), so it is never a solid block of colour")
               .toggle(() -> Effects.xhairVanillaBlend, v -> Effects.xhairVanillaBlend = v)
               .when(() -> Effects.xhairStyle > 0));
            this.rows.add(new EffectsPanel.Row("  Black outline", "Easier to see on bright blocks")
               .toggle(() -> Effects.xhairOutline, v -> Effects.xhairOutline = v)
               .when(() -> Effects.xhairStyle > 0));
            break;
         case MOD_STYLE_KILL: {
            com.astra.styles.StyleFx.load();
            String[][] fx = com.astra.styles.KillEffect.EFFECTS;
            String[] names = new String[fx.length];
            for (int i = 0; i < fx.length; i++) {
               names[i] = fx[i][1];
            }

            this.rows.add(new EffectsPanel.Row("Effect", "What happens when a player dies").choices(names, () -> Math.max(0, indexOf(fx, com.astra.styles.StyleFx.killEffect)), i -> {
               com.astra.styles.StyleFx.killEffect = fx[i][0];
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Preview", "Plays the effect in front of you (join a world)").button("Preview", () -> PreviewHide.play(com.astra.styles.KillEffect::test, com.astra.styles.KillEffect.testLength())));
            this.rows.add(new EffectsPanel.Row("Colour", null).swatch("Colour", () -> com.astra.styles.StyleFx.killColor, c -> {
               com.astra.styles.StyleFx.killColor = c & 0xFFFFFF;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Only my kills", "Off: on every player that dies near you").toggle(() -> com.astra.styles.StyleFx.killOnlyMine, v -> {
               com.astra.styles.StyleFx.killOnlyMine = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Kill sound", "A sound on every kill").toggle(() -> com.astra.styles.StyleFx.killSound, v -> {
               com.astra.styles.StyleFx.killSound = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("  Volume", null)
               .slider(5.0, 100.0, 5.0, v -> Math.round(v) + " %", () -> com.astra.styles.StyleFx.killVolume, v -> {
                  com.astra.styles.StyleFx.killVolume = (int)Math.round(v);
                  com.astra.styles.StyleFx.save();
               }).when(() -> com.astra.styles.StyleFx.killSound));
            break;
         }
         case MOD_STYLE_OUTLINE: {
            com.astra.styles.StyleFx.load();
            this.rows.add(new EffectsPanel.Row("Player outline", "Neon glow around players").toggle(() -> com.astra.styles.StyleFx.outline, v -> {
               com.astra.styles.StyleFx.outline = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("  Yourself", "In third person").toggle(() -> com.astra.styles.StyleFx.outlineSelf, v -> {
               com.astra.styles.StyleFx.outlineSelf = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("  Other players", "Only players you can see").toggle(() -> com.astra.styles.StyleFx.outlineOthers, v -> {
               com.astra.styles.StyleFx.outlineOthers = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Width", null).slider(1.0, 6.0, 1.0, v -> String.valueOf(Math.round(v)), () -> com.astra.styles.StyleFx.outlineWidth, v -> {
               com.astra.styles.StyleFx.outlineWidth = (int)Math.round(v);
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Rainbow", null).toggle(() -> com.astra.styles.StyleFx.outlineRainbow, v -> {
               com.astra.styles.StyleFx.outlineRainbow = v;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Colour", null).swatch("Colour", () -> com.astra.styles.StyleFx.outlineColor, c -> {
               com.astra.styles.StyleFx.outlineColor = c & 0xFFFFFF;
               com.astra.styles.StyleFx.save();
            }, () -> !com.astra.styles.StyleFx.outlineRainbow));
            break;
         }
         case MOD_STYLE_SOCIAL: {
            com.astra.styles.StyleFx.load();
            this.rows.add(new EffectsPanel.Row("Logo", "Shown on the recipe book button").choices(com.astra.styles.SocialBadge.NAMES, com.astra.styles.SocialBadge::index, i -> {
               com.astra.styles.StyleFx.socialLogo = i == 0 ? "off" : com.astra.styles.SocialBadge.SOCIALS[i - 1];
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Name", "Next to the logo (max 16)").button("Edit", () -> TextPrompt.open("Your name", com.astra.styles.StyleFx.socialName, 16, s -> {
               com.astra.styles.StyleFx.socialName = s.trim();
               com.astra.styles.StyleFx.save();
            })));
            break;
         }
         case MOD_STYLES_OVER_SERVER: {
            com.astra.styles.StyleFx.load();
            this.rows.add(new EffectsPanel.Row("Styles on top", "Your styles lie above the server's pack (it may lose some of its own textures)").toggle(() -> com.astra.styles.StyleFx.stylesOverServer, v -> {
               com.astra.styles.StyleFx.stylesOverServer = v;
               com.astra.styles.StyleFx.save();
               com.astra.styles.ServerPacks.apply();
            }));
            this.rows.add(new EffectsPanel.Row("Server pack covers your styles", "Turn on \"Styles on top\" to see them").when(com.astra.styles.ServerPacks::covering));
            break;
         }
         case MOD_STYLE_MACE: {
            com.astra.styles.StyleFx.load();
            String[][] fx = com.astra.styles.MaceEffect.EFFECTS;
            String[] names = new String[fx.length];
            for (int i = 0; i < fx.length; i++) {
               names[i] = fx[i][1];
            }

            this.rows.add(new EffectsPanel.Row("Effect", "What a mace slam looks like").choices(names, () -> Math.max(0, indexOf(fx, com.astra.styles.StyleFx.maceEffect)), i -> {
               com.astra.styles.StyleFx.maceEffect = fx[i][0];
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Preview", "Plays the effect in front of you (join a world)").button("Preview", () -> PreviewHide.play(com.astra.styles.MaceEffect::test, 2200L)));
            this.rows.add(new EffectsPanel.Row("Colour", null).swatch("Colour", () -> com.astra.styles.StyleFx.maceColor, c -> {
               com.astra.styles.StyleFx.maceColor = c & 0xFFFFFF;
               com.astra.styles.StyleFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Size", "How big the effect is (100% = normal)")
               .slider(25.0, 300.0, 25.0, v -> Math.round(v) + "%", () -> com.astra.styles.StyleFx.maceSize, v -> {
                  com.astra.styles.StyleFx.maceSize = (int)Math.round(v / 25.0) * 25;
                  com.astra.styles.StyleFx.save();
               }));
            break;
         }
         case MOD_SKY_FX:
            com.astra.styles.SkyConfig.load();
            this.rows.add(new EffectsPanel.Row("Preview", "Night for a few seconds with the effects you turned on (all of them when none is on)")
               .button("Preview", () -> com.astra.styles.SkyEffects.preview()));
            for (String[] fx : com.astra.styles.SkyEffects.EFFECTS) {
               String key = fx[0];
               this.rows.add(new EffectsPanel.Row(fx[1], null)
                  .toggle(() -> com.astra.styles.SkyEffects.on(key), v -> {
                     if (v != com.astra.styles.SkyEffects.on(key)) {
                        com.astra.styles.SkyEffects.toggle(key);
                        com.astra.styles.SkyConfig.save();
                     }
                  }));
            }
            break;
         case MOD_SLOT_COLOURS:
            com.astra.SlotColours.load();
            this.rows.add(new EffectsPanel.Row("Colour the hotbar", "Also colour the items on your hotbar, not only in the inventory")
               .toggle(() -> com.astra.SlotColours.hotbar, v -> {
                  com.astra.SlotColours.hotbar = v;
                  com.astra.SlotColours.save();
               }));
            for (int ci = 0; ci < com.astra.SlotColours.NAMES.length; ci++) {
               int idx = ci;
               this.rows.add(new EffectsPanel.Row(com.astra.SlotColours.NAMES[ci], "Switch off to not highlight this item")
                  .toggle(() -> com.astra.SlotColours.ENABLED[idx], v -> {
                     com.astra.SlotColours.ENABLED[idx] = v;
                     com.astra.SlotColours.save();
                  })
                  .swatch("Colour", () -> com.astra.SlotColours.COLOURS[idx], c -> {
                     com.astra.SlotColours.COLOURS[idx] = c & 0xFFFFFF;
                     com.astra.SlotColours.save();
                  }));
            }
            break;
         case MOD_HIDE_GRASS:
            this.rows.add(new EffectsPanel.Row("Hide Grass", "Grass, tall grass, ferns and bushes aren't drawn — only on your screen").toggle(() -> Effects.hideGrass, v -> {
               Effects.hideGrass = v;
               com.astra.Modules.ambienceChanged();
            }));
            this.rows.add(new EffectsPanel.Row("  Seagrass too", "Also the grass under water").toggle(() -> Effects.hideSeagrass, v -> {
               Effects.hideSeagrass = v;
               com.astra.Modules.ambienceChanged();
            }).when(() -> Effects.hideGrass));
            break;
         case MOD_SCOREBOARD:
            this.rows.add(new EffectsPanel.Row("Hide scoreboard", "No sidebar scoreboard at all").toggle(() -> Effects.scoreboardHide, v -> Effects.scoreboardHide = v));
            this.rows.add(new EffectsPanel.Row("  Size", null)
               .slider(40.0, 150.0, 100.0, v -> Math.round(v) + "%", () -> Effects.scoreboardScale, v -> Effects.scoreboardScale = (int)Math.round(v)).when(() -> !Effects.scoreboardHide));
            this.rows.add(new EffectsPanel.Row("  Up / down", null)
               .slider(-150.0, 150.0, 0.0, v -> Math.round(v) + " px", () -> Effects.scoreboardY, v -> Effects.scoreboardY = (int)Math.round(v)).when(() -> !Effects.scoreboardHide));
            break;
         case MOD_ARMOR_HUD:
            this.rows.add(new EffectsPanel.Row("Armor HUD", "Your armour (and held items) with how much durability is left, as a list, bars, a small hotbar or a simple row").toggle(() -> Effects.armorHud, v -> Effects.armorHud = v));
            // The styles get their own row (next to the name they covered it up).
            // Style = the layout, Durability = how much is left is shown (List keeps its old modes 0-2).
            this.rows.add(new EffectsPanel.Row("  Style", "List = items with durability next to them, Bars = just durability bars, Hotbar = a small armour hotbar left of the hotbar, Simple = your four pieces in a row above the hunger bar")
               .choices(new String[]{"List", "Bars", "Hotbar", "Simple"}, () -> Effects.armorHudMode <= 2 ? 0 : Effects.armorHudMode - 2, i -> {
                  // Picking a style also turns the HUD on (picking one with it off showed nothing).
                  Effects.armorHudMode = i == 0 ? Math.min(2, Effects.armorHudText) : i + 2;
                  Effects.armorHud = true;
               })
               .swatch("Bar colour", () -> Effects.armorHudBarColor, c -> Effects.armorHudBarColor = c, () -> Effects.armorHudMode == 3));
            this.rows.add(new EffectsPanel.Row("  Durability", "How much is left: in percent, as a number, or only the bar")
               .choices(new String[]{"Percent", "Number", "Bar only"}, () -> Effects.armorHudMode <= 2 ? Effects.armorHudMode : Effects.armorHudText, i -> {
                  Effects.armorHudText = i;
                  if (Effects.armorHudMode <= 2) {
                     Effects.armorHudMode = i;
                  }
               })
               .when(() -> Effects.armorHud && Effects.armorHudMode != 3));
            this.rows.add(new EffectsPanel.Row("  Size", "Bigger or smaller (every style)")
               .slider(0.5, 2.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> Effects.armorHudScale, v -> Effects.armorHudScale = v)
               .when(() -> Effects.armorHud));
            this.rows.add(new EffectsPanel.Row("  Vertical", "Off: in a row").toggle(() -> Effects.armorHudVertical, v -> Effects.armorHudVertical = v).when(() -> Effects.armorHud));
            this.rows.add(new EffectsPanel.Row("  Held items", "Also main hand and off hand").toggle(() -> Effects.armorHudHands, v -> Effects.armorHudHands = v).when(() -> Effects.armorHud));
            this.rows.add(hudEditorRow().when(() -> Effects.armorHud));
            break;
         case MOD_RECONNECT:
            this.rows.add(new EffectsPanel.Row("Auto Reconnect", "After a disconnect, join the same server again by itself (click anything to stop it). The Reconnect button is always there").toggle(() -> Effects.autoReconnect, v -> Effects.autoReconnect = v));
            this.rows.add(new EffectsPanel.Row("  Wait", null)
               .slider(1.0, 30.0, 5.0, v -> Math.round(v) + " s", () -> Effects.autoReconnectDelay, v -> Effects.autoReconnectDelay = (int)Math.round(v)).when(() -> Effects.autoReconnect));
            this.rows.add(new EffectsPanel.Row("  Tries in a row", null)
               .slider(1.0, 10.0, 3.0, v -> String.valueOf(Math.round(v)), () -> Effects.autoReconnectTries, v -> Effects.autoReconnectTries = (int)Math.round(v)).when(() -> Effects.autoReconnect));
            this.rows.add(new EffectsPanel.Row("Fix session", "On \"Invalid session\": a button on the disconnect screen signs you in again (accounts added in Astra)"));
            break;
         case MOD_MACE_GUARD:
            this.rows.add(new EffectsPanel.Row("Stun Slam Guard", "After each axe → mace try: perfect, good, too late, too early (shield still up) or too low, and the distance, under your crosshair").toggle(() -> Effects.maceGuard, v -> Effects.maceGuard = v));
            break;
         case MOD_INVSEE_SUMMARY: {
            this.rows.add(new EffectsPanel.Row("InvSee Summary", "After /invsee (or the InvSee key) a list left of the inventory counts the items below")
               .toggle(() -> Effects.invseeSummary, v -> Effects.invseeSummary = v));
            this.rows.add(new EffectsPanel.Row("  Item names", "Names next to the icons").toggle(() -> Effects.invseeNames, v -> Effects.invseeNames = v));
            this.rows.add(new EffectsPanel.Row("  Show armor durability", "The player's armour (leather to netherite, elytra, turtle helmet) with how much durability is left")
               .toggle(() -> Effects.invseeArmor, v -> Effects.invseeArmor = v));
            this.rows.add(new EffectsPanel.Row("  Every chest", "Also next to chests, shulkers and every other container")
               .toggle(() -> Effects.invseeEveryChest, v -> Effects.invseeEveryChest = v));
            this.rows.add(new EffectsPanel.Row("  Background", "How dark the list's background is")
               .slider(0.0, 100.0, 70.0, v -> Math.round(v) + "%", () -> Effects.invseeBackground, v -> Effects.invseeBackground = (int)Math.round(v)));
            java.util.List<net.minecraft.world.item.Item> counted = com.astra.InvSee.items();
            this.rows.add(new EffectsPanel.Row("Counted items " + counted.size() + "/" + com.astra.InvSee.MAX_ITEMS, "Pick up to " + com.astra.InvSee.MAX_ITEMS + " items to count (more than fit: scroll the list with the mouse wheel)")
               .button("Add item…", () -> {
                  net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                  net.minecraft.client.gui.screens.Screen back = mc.screen;
                  mc.setScreen(new ItemPickScreen(back, e -> {
                     com.astra.InvSee.addItem(e.item());
                     mc.setScreen(back);
                  }).allItems());
               }));
            for (net.minecraft.world.item.Item item : counted) {
               this.rows.add(new EffectsPanel.Row("  " + new net.minecraft.world.item.ItemStack(item).getHoverName().getString(), com.astra.InvSee.id(item))
                  .button("Remove", () -> {
                     com.astra.InvSee.removeItem(item);
                     this.flash("Removed — reopen the page to see the list");
                  }));
            }
            break;
         }
         case MOD_FPS_SPOOF:
            this.rows.add(new EffectsPanel.Row("FPS Spoof", "Admins only. F3, Astra's FPS display, the pause menu and other mods show your FPS times this factor. Only the number changes, not how the game runs")
               .choices(new String[]{"Off", "1.2x", "1.5x", "2x", "3x"}, () -> {
                  double f = Effects.fpsSpoof;
                  return f >= 2.5 ? 4 : f >= 1.75 ? 3 : f >= 1.35 ? 2 : f > 1.001 ? 1 : 0;
               }, i -> Effects.fpsSpoof = new double[]{1.0, 1.2, 1.5, 2.0, 3.0}[i]));
            this.rows.add(new EffectsPanel.Row("  Custom factor", null)
               .slider(1.0, 5.0, 1.0, v -> v < 1.01 ? "Off" : String.format(java.util.Locale.ROOT, "%.2fx", v), () -> Effects.fpsSpoof, v -> Effects.fpsSpoof = Math.round(v * 20.0) / 20.0));
            break;
         case MOD_TOTEM_SCOUT:
            this.rows.add(new EffectsPanel.Row("Player Totem Counter", "Every second — and right after someone pops a totem — Astra quietly runs /invsee on them (the player you look at, else the nearest), reads it without opening it and shows their totems above the nametag. Needs the /invsee permission")
               .toggle(() -> Effects.totemScout, v -> Effects.totemScout = v));
            this.rows.add(new EffectsPanel.Row("  HUD list", "Who has how many totems and how often they popped. Move it in the HUD editor")
               .toggle(() -> Effects.totemScoutHud, v -> Effects.totemScoutHud = v));
            this.rows.add(new EffectsPanel.Row("  Every", "How often a player is looked up. Shorter = more commands to the server")
               .slider(1.0, 30.0, 1.0, v -> Math.round(v) + " s", () -> Effects.totemScoutSeconds, v -> Effects.totemScoutSeconds = (int)Math.round(v)));
            this.rows.add(new EffectsPanel.Row("  Excluded players", Effects.totemScoutExclude.isBlank() ? "Nobody yet — these players are never looked up (e.g. your team)" : Effects.totemScoutExclude)
               .button("Edit", () -> com.astra.gui.TextPrompt.open("Never look up (names, comma separated)", Effects.totemScoutExclude, 400, t -> {
                  Effects.totemScoutExclude = t == null ? "" : t.trim();
                  Effects.save();
               })));
            this.rows.add(new EffectsPanel.Row("  Player you look at", "Puts the player in your crosshair on the list (or takes them off again)")
               .button("Exclude", () -> {
                  net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                  if (mc.crosshairPickEntity instanceof net.minecraft.world.entity.player.Player pl && pl != mc.player) {
                     String n = pl.getGameProfile().name();
                     this.flash(com.astra.InvSee.toggleExcluded(n) ? n + " won't be looked up" : n + " is looked up again");
                  } else {
                     this.flash("Look at a player first (close the menu, aim, open it again)");
                  }
               }));
            break;
         case MOD_PERF_BOOST:
            this.rows.add(new EffectsPanel.Row("FPS Boost", "Sets everything that costs FPS but barely changes the game: VSync off, max FPS unlimited, clouds off, fewer particles, no entity shadows, biome blend off, no chunk fade-in, smaller weather, no menu blur, particle physics off, far block entities hidden, 30 FPS while tabbed out. Your render distance stays")
               .button("Boost", () -> {
                  com.astra.PerfVideo.boost();
                  this.flash("FPS Boost on — Restore puts your old settings back");
               }));
            this.rows.add(new EffectsPanel.Row("  Restore", "Back to the settings from before the last FPS Boost")
               .button("Restore", () -> this.flash(com.astra.PerfVideo.restore() ? "Old settings back" : "Nothing to restore"))
               .when(com.astra.PerfVideo::hasBackup));
            this.rows.add(new EffectsPanel.Row("NVIDIA Threaded Optimization", "Off by default. Sodium makes NVIDIA's driver do all its work on Minecraft's render thread; on, Astra stops it from doing that so the driver works in parallel — often the biggest FPS jump. Takes effect after a restart. Turn off if you get crashes or stutters")
               .toggle(() -> Effects.perfNvidiaThreaded, v -> Effects.perfNvidiaThreaded = v));
            this.rows.add(new EffectsPanel.Row("  Tip", "Sodium turns NVIDIA's \"Threaded Optimization\" off. More FPS often come from the GPU driver: NVIDIA Control Panel › Manage 3D settings › javaw.exe › Power management: Prefer maximum performance"));
            break;
         case MOD_PERF_VIDEO: {
            net.minecraft.client.Options o = com.astra.PerfVideo.options();
            this.rows.add(new EffectsPanel.Row("Render Distance", "Chunks you see. The biggest FPS setting there is")
               .slider(2.0, 32.0, 12.0, v -> Math.round(v) + " chunks", () -> o.renderDistance().get(), v -> com.astra.PerfVideo.set(o.renderDistance(), (int)Math.round(v))));
            this.rows.add(new EffectsPanel.Row("Simulation Distance", "Chunks where mobs and redstone run (only singleplayer and your own server)")
               .slider(5.0, 32.0, 8.0, v -> Math.round(v) + " chunks", () -> o.simulationDistance().get(), v -> com.astra.PerfVideo.set(o.simulationDistance(), (int)Math.round(v))));
            this.rows.add(new EffectsPanel.Row("Entity Distance", "How far away mobs, players and items are drawn")
               .slider(50.0, 500.0, 100.0, v -> Math.round(v) + "%", () -> o.entityDistanceScaling().get() * 100.0, v -> com.astra.PerfVideo.set(o.entityDistanceScaling(), Math.round(v / 25.0) * 0.25)));
            this.rows.add(new EffectsPanel.Row("Max FPS", "260 = unlimited")
               .slider(10.0, 260.0, 260.0, v -> v >= 260.0 ? "Unlimited" : Math.round(v) + " FPS", () -> o.framerateLimit().get(), v -> com.astra.PerfVideo.set(o.framerateLimit(), (int)(Math.round(v / 10.0) * 10))));
            this.rows.add(new EffectsPanel.Row("VSync", "Off = more FPS (and no input delay)")
               .toggle(() -> o.enableVsync().get(), v -> com.astra.PerfVideo.set(o.enableVsync(), v)));
            this.rows.add(new EffectsPanel.Row("Fullscreen Mode", com.astra.Fullscreen.live()
                  ? "Borderless: Discord overlay and other windows show over the game. Exclusive: Minecraft's normal fullscreen"
                  : "Borderless: Discord overlay and other windows show over the game. Exclusive: Minecraft's normal fullscreen. Applies after a restart")
               .choices(com.astra.Fullscreen.MODES, com.astra.Fullscreen::shown, com.astra.Fullscreen::set));
            this.rows.add(new EffectsPanel.Row("Mipmap Levels", "Smoother far-away textures. Changing it reloads textures")
               .slider(0.0, 4.0, 4.0, v -> Math.round(v) == 0 ? "Off" : String.valueOf(Math.round(v)), () -> o.mipmapLevels().get(), v -> com.astra.PerfVideo.set(o.mipmapLevels(), (int)Math.round(v))));
            break;
         }
         case MOD_PERF_DETAILS: {
            net.minecraft.client.Options o = com.astra.PerfVideo.options();
            this.rows.add(new EffectsPanel.Row("Clouds", "Off saves FPS")
               .choices(new String[]{"Off", "Fast", "Fancy"}, com.astra.PerfVideo::clouds, com.astra.PerfVideo::clouds));
            this.rows.add(new EffectsPanel.Row("Particles", "Fewer particles = more FPS in fights")
               .choices(new String[]{"All", "Decreased", "Minimal"}, com.astra.PerfVideo::particles, com.astra.PerfVideo::particles));
            this.rows.add(new EffectsPanel.Row("Entity Shadows", "The round shadow under mobs and players")
               .toggle(() -> o.entityShadows().get(), v -> com.astra.PerfVideo.set(o.entityShadows(), v)));
            this.rows.add(new EffectsPanel.Row("Smooth Lighting", "Soft light and shadows on blocks")
               .toggle(() -> o.ambientOcclusion().get(), v -> com.astra.PerfVideo.set(o.ambientOcclusion(), v)));
            this.rows.add(new EffectsPanel.Row("Biome Blend", "Smooth grass and water colours between biomes. 0 = fastest chunk loading")
               .slider(0.0, 7.0, 0.0, v -> Math.round(v) == 0 ? "Off" : Math.round(v) * 2 + 1 + "x" + (Math.round(v) * 2 + 1), () -> o.biomeBlendRadius().get(), v -> com.astra.PerfVideo.set(o.biomeBlendRadius(), (int)Math.round(v))));
            this.rows.add(new EffectsPanel.Row("Chunk Fade-in", "New chunks fade in. 0 = instantly there")
               .slider(0.0, 1.0, 0.0, v -> v < 0.05 ? "Off" : String.format(java.util.Locale.ROOT, "%.1f s", v), () -> o.chunkSectionFadeInTime().get(), v -> com.astra.PerfVideo.set(o.chunkSectionFadeInTime(), Math.round(v * 10.0) / 10.0)));
            this.rows.add(new EffectsPanel.Row("Weather Radius", "How far rain and snow are drawn")
               .slider(3.0, 10.0, 5.0, v -> Math.round(v) + " blocks", () -> o.weatherRadius().get(), v -> com.astra.PerfVideo.set(o.weatherRadius(), (int)Math.round(v))));
            this.rows.add(new EffectsPanel.Row("Menu Blur", "Blur behind menus. 0 = none")
               .slider(0.0, 10.0, 0.0, v -> Math.round(v) == 0 ? "Off" : String.valueOf(Math.round(v)), () -> o.menuBackgroundBlurriness().get(), v -> com.astra.PerfVideo.set(o.menuBackgroundBlurriness(), (int)Math.round(v))));
            this.rows.add(new EffectsPanel.Row("Vignette", "Dark screen edges")
               .toggle(() -> o.vignette().get(), v -> com.astra.PerfVideo.set(o.vignette(), v)));
            break;
         }
         case MOD_PERF_FPS:
            this.rows.add(new EffectsPanel.Row("Unfocused FPS", "While another window is in front (Discord, browser…) Minecraft draws at most this many FPS — less heat, more FPS for the other app. Off = no cap")
               .slider(0.0, 120.0, 30.0, v -> v < 1 ? "Off" : Math.round(v) + " FPS", () -> Effects.perfUnfocusedFps, v -> Effects.perfUnfocusedFps = (int)Math.round(v)));
            this.rows.add(new EffectsPanel.Row("Main Menu FPS", "Vanilla always draws menus outside a world at 60 FPS. Far right = your monitor's refresh rate, Off = vanilla")
               .slider(0.0, Effects.MENU_FPS_MONITOR, Effects.MENU_FPS_MONITOR, v -> v < 1 ? "Off" : v >= Effects.MENU_FPS_MONITOR - 0.5 ? "Monitor" : Math.round(v) + " FPS", () -> Effects.perfMenuFps, v -> Effects.perfMenuFps = (int)Math.round(v)));
            break;
         case MOD_PERF_PARTICLES:
            this.rows.add(new EffectsPanel.Row("No Particle Physics", "Particles don't check for blocks to bounce off or land on — much cheaper with lots of crystal and explosion particles (they can fly through walls)")
               .toggle(() -> Effects.perfNoParticlePhysics, v -> Effects.perfNoParticlePhysics = v));
            break;
         case MOD_CURSOR_CENTER:
            this.rows.add(new EffectsPanel.Row("Cursor Center Fix", "Opening a menu or your inventory puts the mouse in the middle. Without it Windows sometimes leaves it at the edge or where it was. Does nothing if the CursorCentered Fix mod is installed").toggle(() -> Effects.cursorCenter, v -> Effects.cursorCenter = v));
            break;
         case MOD_FREELOOK:
            this.rows.add(new EffectsPanel.Row("Freelook", "While the key is held the camera turns around you in third person. Your body, aim and movement stay where they are. Some servers don't allow freelook").toggle(() -> Effects.freelook, v -> Effects.freelook = v));
            this.rows.add(new EffectsPanel.Row("  Key", "The key for Freelook").keyButton(com.astra.Freelook::key).when(() -> Effects.freelook));
            this.rows.add(new EffectsPanel.Row("  Toggle", "Off: only while you hold the key. On: press once to start, again to stop").toggle(() -> Effects.freelookToggle, v -> Effects.freelookToggle = v).when(() -> Effects.freelook));
            break;
         case MOD_LOOT_BEAMS:
            this.rows.add(new EffectsPanel.Row("Loot Beams", "A light beam rises from items on the ground: white = common, yellow = uncommon, aqua = rare or enchanted, purple = epic. Only on your screen").toggle(() -> Effects.lootBeams, v -> Effects.lootBeams = v));
            this.rows.add(new EffectsPanel.Row("  Rare items only", "No beam for common items (dirt, cobblestone...)").toggle(() -> Effects.lootBeamsRareOnly, v -> Effects.lootBeamsRareOnly = v).when(() -> Effects.lootBeams));
            this.rows.add(new EffectsPanel.Row("  Height", "How tall the beams are")
               .slider(1.0, 12.0, 4.0, v -> Math.round(v) + " blocks", () -> Effects.lootBeamHeight, v -> Effects.lootBeamHeight = (int)Math.round(v)).when(() -> Effects.lootBeams));
            break;
         case MOD_STUN_STREAK:
            com.astra.StunSlamStreak.load();
            this.rows.add(new EffectsPanel.Row("Stun Slam Streak", "Axe breaks the shield, the mace smash lands right after: that is one. Levels at 1, 2, 3, 5, 7 and 10 in a row").toggle(() -> com.astra.StunSlamStreak.on, com.astra.StunSlamStreak::set));
            this.rows.add(new EffectsPanel.Row("Show on HUD", "The crest with your streak. Move it in the HUD editor").toggle(() -> com.astra.StunSlamStreak.hud, v -> {
               com.astra.StunSlamStreak.hud = v;
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("Effects in the world", "Where the slam landed. Every level adds something. Only you see it").toggle(() -> com.astra.StunSlamStreak.worldFx, v -> {
               com.astra.StunSlamStreak.worldFx = v;
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("  Size", "How big the effects are").slider(50.0, 150.0, 100.0, v -> Math.round(v / 5.0) * 5 + " %", () -> com.astra.StunSlamStreak.size, v -> {
               com.astra.StunSlamStreak.size = (int)(Math.round(v / 5.0) * 5);
               com.astra.StunSlamStreak.save();
            }).when(() -> com.astra.StunSlamStreak.worldFx));
            this.rows.add(new EffectsPanel.Row("  Strength", "How bright the effects are").slider(20.0, 100.0, 100.0, v -> Math.round(v / 5.0) * 5 + " %", () -> com.astra.StunSlamStreak.strength, v -> {
               com.astra.StunSlamStreak.strength = (int)(Math.round(v / 5.0) * 5);
               com.astra.StunSlamStreak.save();
            }).when(() -> com.astra.StunSlamStreak.worldFx));
            this.rows.add(new EffectsPanel.Row("  Instead of Mace Effects", "A stun slam shows only this effect, not your Mace Effect on top of it").toggle(() -> com.astra.StunSlamStreak.replaceMace, v -> {
               com.astra.StunSlamStreak.replaceMace = v;
               com.astra.StunSlamStreak.save();
            }).when(() -> com.astra.StunSlamStreak.worldFx));
            this.rows.add(new EffectsPanel.Row("Sound", "A deep hit that gets richer with every level").toggle(() -> com.astra.StunSlamStreak.sound, v -> {
               com.astra.StunSlamStreak.sound = v;
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("  Volume", "How loud it is").slider(0.0, 100.0, 70.0, v -> Math.round(v / 5.0) * 5 + " %", () -> com.astra.StunSlamStreak.volume, v -> {
               com.astra.StunSlamStreak.volume = (int)(Math.round(v / 5.0) * 5);
               com.astra.StunSlamStreak.save();
            }).when(() -> com.astra.StunSlamStreak.sound));
            this.rows.add(new EffectsPanel.Row("Time limit", "Off: only a missed slam or your death ends the streak. Else it also ends when the next stun slam takes longer than this").choices(com.astra.StunSlamStreak.TIMES, () -> com.astra.StunSlamStreak.timeLimit, v -> {
               com.astra.StunSlamStreak.timeLimit = v;
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("A missed slam ends it", "You break the shield while falling, but no mace smash hits. Normal hits don't matter. Your own death always ends the streak").toggle(() -> com.astra.StunSlamStreak.endOnMiss, v -> {
               com.astra.StunSlamStreak.endOnMiss = v;
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("Best streak", "Your longest streak so far: " + com.astra.StunSlamStreak.best).button("Reset", () -> {
               com.astra.StunSlamStreak.best = com.astra.StunSlamStreak.streak();
               com.astra.StunSlamStreak.save();
            }));
            this.rows.add(new EffectsPanel.Row("Try it", "Plays all six levels in front of you").button("Play", () -> {
               com.astra.StunSlamStreak.playAll();
               net.minecraft.client.Minecraft.getInstance().setScreen(null);
            }));
            break;
         case MOD_SILVER_MOMENT:
            this.rows.add(new EffectsPanel.Row("Silver Moment", "After your own kill a wave runs out from the body and turns the world silver. You and your weapon keep your colours, then the colour flows back. Only you see it").toggle(() -> Effects.silverMoment, v -> Effects.silverMoment = v));
            this.rows.add(new EffectsPanel.Row("  Length", "How long the world stays silver")
               .slider(50.0, 200.0, 10.0, v -> String.format(java.util.Locale.ROOT, "%.1f s", 4.5 * v / 100.0), () -> Effects.silverLength, v -> Effects.silverLength = (int)Math.round(v)).when(() -> Effects.silverMoment));
            this.rows.add(new EffectsPanel.Row("  Try it", "Plays it once in front of you").button("Play", () -> {
               net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
               if (mc.player != null) {
                  net.minecraft.world.phys.Vec3 look = mc.player.getLookAngle();
                  com.astra.SilverMoment.start(mc.player.position().add(look.x * 4.0, 0.0, look.z * 4.0));
                  mc.setScreen(null);
               }
            }).when(() -> Effects.silverMoment));
            break;
         case MOD_SATURATION:
            this.rows.add(new EffectsPanel.Row("Color Saturation", "Makes the world more colourful or greyer. The HUD and menus keep their colours").toggle(() -> Effects.colorSaturationOn, v -> Effects.colorSaturationOn = v));
            this.rows.add(new EffectsPanel.Row("  Saturation", "0 % = black and white, 100 % = normal, 200 % = very colourful")
               .slider(0.0, 200.0, 130.0, v -> Math.round(v / 10.0) * 10 + " %", () -> Effects.colorSaturation, v -> Effects.colorSaturation = (int)(Math.round(v / 10.0) * 10)).when(() -> Effects.colorSaturationOn));
            break;
         case MOD_NUM_ENCHANTS:
            this.rows.add(new EffectsPanel.Row("Numerical Enchantments", "Enchantment levels as numbers: Sharpness 5, Protection 4 instead of V and IV").toggle(() -> Effects.numericalEnchants, v -> Effects.numericalEnchants = v));
            break;
         case MOD_MOUNT_OPACITY:
            this.rows.add(new EffectsPanel.Row("Mount Opacity", "The horse, camel, pig or strider you ride is drawn see-through, so you can see past it").toggle(() -> Effects.mountOpacity, v -> Effects.mountOpacity = v));
            this.rows.add(new EffectsPanel.Row("  Opacity", "How visible the mount still is")
               .slider(5.0, 100.0, 35.0, v -> Math.round(v) + " %", () -> Effects.mountOpacityValue, v -> Effects.mountOpacityValue = (int)Math.round(v)).when(() -> Effects.mountOpacity));
            break;
         case MOD_DARK_GRAPH:
            this.rows.add(new EffectsPanel.Row("Dark Graph", "The FPS, TPS and ping charts in F3 get a dark background and cyan, purple and pink bars").toggle(() -> Effects.darkGraph, v -> Effects.darkGraph = v));
            break;
         case MOD_FOV_CHANGER:
            this.rows.add(new EffectsPanel.Row("FOV Changer", "How much your view widens or narrows, per situation. 0 % = it stays still, 100 % = like vanilla").toggle(() -> Effects.fovChanger, v -> Effects.fovChanger = v));
            this.rows.add(new EffectsPanel.Row("  Sprint & speed", "When sprinting or with Speed / Slowness")
               .slider(0.0, 150.0, 100.0, v -> Math.round(v) + " %", () -> Effects.fovSprint, v -> Effects.fovSprint = (int)Math.round(v)).when(() -> Effects.fovChanger));
            this.rows.add(new EffectsPanel.Row("  Flying", "When flying or gliding with an elytra")
               .slider(0.0, 150.0, 100.0, v -> Math.round(v) + " %", () -> Effects.fovFly, v -> Effects.fovFly = (int)Math.round(v)).when(() -> Effects.fovChanger));
            this.rows.add(new EffectsPanel.Row("  Bow", "The zoom while pulling a bow or crossbow")
               .slider(0.0, 150.0, 100.0, v -> Math.round(v) + " %", () -> Effects.fovBow, v -> Effects.fovBow = (int)Math.round(v)).when(() -> Effects.fovChanger));
            break;
         case MOD_COMBO:
            this.rows.add(new EffectsPanel.Row("Combo Counter", "\"3 Combo\" under the crosshair while you keep hitting without getting hit (from 2 hits)").toggle(() -> Effects.comboCounter, v -> Effects.comboCounter = v));
            this.rows.add(new EffectsPanel.Row("  Colour", "Colour of the text").swatch("Combo", () -> Effects.comboColor, c -> Effects.comboColor = c).when(() -> Effects.comboCounter));
            break;
         case MOD_COOLDOWN_HUD:
            this.rows.add(new EffectsPanel.Row("Cooldown HUD", "Items in your hotbar that are on cooldown (pearl, wind charge, shield, chorus...) with the time left above the hotbar").toggle(() -> Effects.cooldownHud, v -> Effects.cooldownHud = v));
            break;
         case MOD_LOW_HEALTH:
            this.rows.add(new EffectsPanel.Row("Low Health Warning", "The screen edges pulse red when your health (with absorption) is low").toggle(() -> Effects.lowHealthWarning, v -> Effects.lowHealthWarning = v));
            this.rows.add(new EffectsPanel.Row("  From", "Starts at this many hearts")
               .slider(1.0, 10.0, 4.0, v -> Math.round(v) + " ❤", () -> Effects.lowHealthHearts, v -> Effects.lowHealthHearts = (int)Math.round(v)).when(() -> Effects.lowHealthWarning));
            this.rows.add(new EffectsPanel.Row("  Strength", "How strong the red is")
               .slider(10.0, 100.0, 70.0, v -> Math.round(v) + " %", () -> Effects.lowHealthStrength, v -> Effects.lowHealthStrength = (int)Math.round(v)).when(() -> Effects.lowHealthWarning));
            break;
         case MOD_HIT_SOUND:
            this.rows.add(new EffectsPanel.Row("Hit Sound", "Plays when one of your hits lands (only you hear it)").toggle(() -> Effects.hitSound, v -> Effects.hitSound = v));
            this.rows.add(new EffectsPanel.Row("  Sound", "Which sound").choices(com.astra.PvpHud.HIT_SOUNDS, () -> Effects.hitSoundKind, i -> {
               Effects.hitSoundKind = i;
               net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(com.astra.PvpHud.hitSound(), 1.0F, Effects.hitSoundVolume / 100.0F));
            }).when(() -> Effects.hitSound));
            this.rows.add(new EffectsPanel.Row("  Volume", "How loud").slider(0.0, 100.0, 60.0, v -> Math.round(v) + " %", () -> Effects.hitSoundVolume, v -> Effects.hitSoundVolume = (int)Math.round(v)).when(() -> Effects.hitSound));
            this.rows.add(new EffectsPanel.Row("  Pitch", "Lower or higher").slider(0.0, 100.0, 50.0, v -> Math.round(v) + " %", () -> Effects.hitSoundPitch, v -> Effects.hitSoundPitch = (int)Math.round(v)).when(() -> Effects.hitSound));
            break;
         case MOD_ARMOUR_BREAK:
            this.rows.add(new EffectsPanel.Row("Armour Break Alert", "\"Name's helmet broke!\" above the hotbar when a nearby player's armour piece breaks").toggle(() -> Effects.armourBreakAlert, v -> Effects.armourBreakAlert = v));
            this.rows.add(new EffectsPanel.Row("  Sound", "Plays the item break sound too").toggle(() -> Effects.armourBreakSound, v -> Effects.armourBreakSound = v).when(() -> Effects.armourBreakAlert));
            break;
         case MOD_DYN_LIGHTS:
            this.rows.add(new EffectsPanel.Row("Dynamic Lights", "Light sources you or others hold, drop or that burn light up the area around them. Only on your screen - mobs still spawn like before").toggle(() -> Effects.dynLights, v -> {
               Effects.dynLights = v;
               com.astra.BetterGrass.refresh();
            }));
            this.rows.add(new EffectsPanel.Row("  Held items", "Torches, lanterns, glowstone, lava buckets... in a hand").toggle(() -> Effects.dynLightsHeld, v -> Effects.dynLightsHeld = v).when(() -> Effects.dynLights));
            this.rows.add(new EffectsPanel.Row("  Fire & explosives", "Burning mobs, lit TNT, fireballs and rockets").toggle(() -> Effects.dynLightsFire, v -> Effects.dynLightsFire = v).when(() -> Effects.dynLights));
            this.rows.add(new EffectsPanel.Row("  Your own light", "Also in first person").toggle(() -> Effects.dynLightsSelf, v -> Effects.dynLightsSelf = v).when(() -> Effects.dynLights));
            this.rows.add(new EffectsPanel.Row("  Update speed", "Realtime looks smoothest. Fast/Slow redraw less often and save FPS")
               .choices(com.astra.DynamicLights.SPEEDS, () -> Effects.dynLightsSpeed, i -> Effects.dynLightsSpeed = i).when(() -> Effects.dynLights));
            this.rows.add(new EffectsPanel.Row("  Range", "Lights further away from you are left out")
               .slider(8.0, 128.0, 48.0, v -> Math.round(v) + " blocks", () -> Effects.dynLightsRange, v -> Effects.dynLightsRange = (int)Math.round(v)).when(() -> Effects.dynLights));
            this.rows.add(new EffectsPanel.Row("  Brightness", "How bright the lights are")
               .slider(20.0, 100.0, 100.0, v -> Math.round(v) + " %", () -> Effects.dynLightsStrength, v -> Effects.dynLightsStrength = (int)Math.round(v)).when(() -> Effects.dynLights));
            break;
         case MOD_SKIN_LAYERS:
            this.rows.add(new EffectsPanel.Row("3D Skin Layers", "Hat, jacket, sleeves and trousers of skins are built from little blocks and stand off the body. Under armour the flat layer stays").toggle(() -> Effects.skinLayers3d, v -> Effects.skinLayers3d = v));
            this.rows.add(new EffectsPanel.Row("  Range", "Players further away keep the flat layer (saves FPS)")
               .slider(4.0, 64.0, 16.0, v -> Math.round(v) + " blocks", () -> Effects.skinLayersRange, v -> Effects.skinLayersRange = (int)Math.round(v)).when(() -> Effects.skinLayers3d));
            this.rows.add(new EffectsPanel.Row("  Thickness", "How far the layer stands out")
               .slider(5.0, 20.0, 10.0, v -> String.format(java.util.Locale.ROOT, "%.1f px", v / 10.0), () -> Effects.skinLayersThickness, v -> {
                  Effects.skinLayersThickness = (int)Math.round(v);
                  com.astra.SkinLayers3D.clear();
               }).when(() -> Effects.skinLayers3d));
            break;
         case MOD_EFFECT_BARS:
            this.rows.add(new EffectsPanel.Row("Status Effect Bars", "A small bar under each effect icon at the top right shows the time left. Blinks red near the end").toggle(() -> Effects.effectBars, v -> Effects.effectBars = v));
            this.rows.add(new EffectsPanel.Row("  Effect colour", "On: the bar has the effect's colour. Off: your accent colour").toggle(() -> Effects.effectBarsEffectColour, v -> Effects.effectBarsEffectColour = v).when(() -> Effects.effectBars));
            break;
         case MOD_TOOLTIP_SCROLL:
            this.rows.add(new EffectsPanel.Row("Tooltip Scroll", "Mouse wheel moves a tooltip up and down, hold the sideways key (Shift) for sideways. Handy for shulker boxes and long item texts").toggle(() -> Effects.tooltipScroll, v -> Effects.tooltipScroll = v));
            this.rows.add(new EffectsPanel.Row("  Sideways key", "Hold it while scrolling to move the tooltip sideways").keyButton(() -> com.astra.HoldKeys.tooltipSideways).when(() -> Effects.tooltipScroll));
            break;
         case MOD_CHAT_DESIGN:
            this.rows.add(new EffectsPanel.Row("Chat Design", "A fresh look for the chat. Works together with Chat Tools").toggle(() -> Effects.chatDesign, v -> Effects.chatDesign = v));
            this.rows.add(new EffectsPanel.Row("  Smooth messages", "New messages push the chat up smoothly instead of jumping").toggle(() -> Effects.chatSmooth, v -> Effects.chatSmooth = v).when(() -> Effects.chatDesign));
            this.rows.add(new EffectsPanel.Row("    Speed", "How long a new message takes to slide in")
               .slider(60.0, 600.0, 180.0, v -> Math.round(v / 10.0) * 10 + " ms", () -> Effects.chatSmoothMs, v -> Effects.chatSmoothMs = (int)(Math.round(v / 10.0) * 10)).when(() -> Effects.chatDesign && Effects.chatSmooth));
            this.rows.add(new EffectsPanel.Row("  Background", "The colour behind the chat lines")
               .swatch("Chat background", () -> Effects.chatBgColor, c -> Effects.chatBgColor = c).when(() -> Effects.chatDesign));
            this.rows.add(new EffectsPanel.Row("  Background opacity", "Vanilla = Minecraft's own setting")
               .slider(-1.0, 100.0, 45.0, v -> v < 0 ? "Vanilla" : Math.round(v) + " %", () -> Effects.chatBgOpacity, v -> Effects.chatBgOpacity = (int)Math.round(v)).when(() -> Effects.chatDesign));
            this.rows.add(new EffectsPanel.Row("  Rounded typing box", "The box you type in becomes a rounded card with an accent edge").toggle(() -> Effects.chatRoundInput, v -> Effects.chatRoundInput = v).when(() -> Effects.chatDesign));
            break;
         case MOD_BETTER_GRASS:
            this.rows.add(new EffectsPanel.Row("Better Grass", "Grass, mycelium, podzol and nylium get green (or snowy) sides, so hills look like one surface").toggle(() -> Effects.betterGrass, v -> {
               Effects.betterGrass = v;
               com.astra.BetterGrass.refresh();
            }));
            this.rows.add(new EffectsPanel.Row("  Mode", "Fancy: only sides where the next block one lower is the same (slopes). Fast: every side")
               .choices(com.astra.BetterGrass.MODES, () -> Effects.betterGrassMode, i -> {
                  Effects.betterGrassMode = i;
                  com.astra.BetterGrass.refresh();
               }).when(() -> Effects.betterGrass));
            break;
         case MOD_MENU_ANIM:
            this.rows.add(new EffectsPanel.Row("Menu Animations", "Menus open smoothly instead of popping up. Only the look while opening changes").toggle(() -> Effects.menuAnim, v -> Effects.menuAnim = v));
            this.rows.add(new EffectsPanel.Row("  Style", "Slide up: comes up a little. Zoom: grows in. Pop: grows a bit past and settles. Drop: falls in from above. Chat always slides up from the bottom")
               .choices(com.astra.MenuAnim.STYLES, () -> Effects.menuAnimStyle, i -> Effects.menuAnimStyle = i).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Speed", "How long opening takes")
               .slider(60.0, 800.0, 220.0, v -> Math.round(v / 10.0) * 10 + " ms", () -> Effects.menuAnimMillis, v -> Effects.menuAnimMillis = (int)(Math.round(v / 10.0) * 10)).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Astra menu", "Right Shift").toggle(() -> Effects.menuAnimAstra, v -> Effects.menuAnimAstra = v).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Pause menu", "Escape").toggle(() -> Effects.menuAnimPause, v -> Effects.menuAnimPause = v).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Chat", "The chat box slides up from the bottom").toggle(() -> Effects.menuAnimChat, v -> Effects.menuAnimChat = v).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Tab list", "The player list unfolds from the top").toggle(() -> Effects.menuAnimTab, v -> Effects.menuAnimTab = v).when(() -> Effects.menuAnim));
            this.rows.add(new EffectsPanel.Row("  Other menus", "Inventory, chests, options and every other menu").toggle(() -> Effects.menuAnimOther, v -> Effects.menuAnimOther = v).when(() -> Effects.menuAnim));
            break;
         case MOD_PAUSE_CARDS:
            this.rows.add(new EffectsPanel.Row("Pause Cards", "Bottom left in the pause menu: what's playing (play, pause, skip), Enter opens Social, your profile with add-friend, friend requests, screenshots and mute").toggle(() -> Effects.pauseCards, v -> Effects.pauseCards = v));
            this.rows.add(new EffectsPanel.Row("  Music card", "Shows the song playing on your PC (Spotify, browser...) with its cover").toggle(() -> Effects.pauseCardsMusic, v -> Effects.pauseCardsMusic = v).when(() -> Effects.pauseCards));
            break;
         case MOD_TOTEM_CUSTOMIZER: {
            com.astra.TotemCustomizer.load();
            Runnable save = com.astra.TotemCustomizer::save;
            java.util.function.BooleanSupplier on = com.astra.TotemCustomizer::on;
            this.rows.add(new EffectsPanel.Row("Totem Options", "Your totem in hand and the totem pop, your way").toggle(on, v -> {
               com.astra.TotemCustomizer.enabled = v;
               save.run();
            }));
            this.rows.add(new EffectsPanel.Row("  Disable equip animation", "A totem coming into your hand is there at once: no dip down and back up").toggle(() -> com.astra.TotemCustomizer.noEquipDip, v -> {
               com.astra.TotemCustomizer.noEquipDip = v;
               save.run();
            }).when(on));
            this.rows.add(new EffectsPanel.Row("  Totem size in hand", "How big the totem in your hand is")
               .slider(0.1, 2.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> com.astra.TotemCustomizer.heldSize, v -> {
                  com.astra.TotemCustomizer.heldSize = (float)v;
                  save.run();
               }).when(() -> on.getAsBoolean() && !com.astra.TotemCustomizer.sizeWave));
            this.rows.add(new EffectsPanel.Row("  Breathing size", "The totem in your hand slowly grows and shrinks between two sizes").toggle(() -> com.astra.TotemCustomizer.sizeWave, v -> {
               com.astra.TotemCustomizer.sizeWave = v;
               save.run();
            }).when(on));
            this.rows.add(new EffectsPanel.Row("    Speed", "How fast it breathes")
               .slider(0.1, 5.0, 0.1, v -> String.format(java.util.Locale.ROOT, "%.1fx", v), () -> com.astra.TotemCustomizer.waveSpeed, v -> {
                  com.astra.TotemCustomizer.waveSpeed = (float)v;
                  save.run();
               }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.sizeWave));
            this.rows.add(new EffectsPanel.Row("    Smallest", "The smallest size")
               .slider(0.1, 2.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> com.astra.TotemCustomizer.waveMin, v -> {
                  com.astra.TotemCustomizer.waveMin = (float)v;
                  save.run();
               }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.sizeWave));
            this.rows.add(new EffectsPanel.Row("    Biggest", "The biggest size")
               .slider(0.1, 2.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> com.astra.TotemCustomizer.waveMax, v -> {
                  com.astra.TotemCustomizer.waveMax = (float)v;
                  save.run();
               }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.sizeWave));
            this.rows.add(new EffectsPanel.Row("  Pop animation", "The totem flying up your screen when one pops").toggle(() -> com.astra.TotemCustomizer.popOn, v -> {
               com.astra.TotemCustomizer.popOn = v;
               save.run();
            }).when(on));
            this.rows.add(new EffectsPanel.Row("    Length", "How long the pop shows (normal: 40 ticks = 2 s)")
               .slider(5.0, 120.0, 1.0, v -> Math.round(v) + " ticks", () -> com.astra.TotemCustomizer.popTicks, v -> {
                  com.astra.TotemCustomizer.popTicks = (int)Math.round(v);
                  save.run();
               }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.popOn));
            this.rows.add(new EffectsPanel.Row("    Size", "How big the pop is")
               .slider(0.05, 2.0, 0.05, v -> String.format(java.util.Locale.ROOT, "%.2fx", v), () -> com.astra.TotemCustomizer.popSize, v -> {
                  com.astra.TotemCustomizer.popSize = (float)v;
                  save.run();
               }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.popOn));
            this.rows.add(new EffectsPanel.Row("    No spinning", "The pop doesn't turn around").toggle(() -> com.astra.TotemCustomizer.noSpin, v -> {
               com.astra.TotemCustomizer.noSpin = v;
               save.run();
            }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.popOn));
            this.rows.add(new EffectsPanel.Row("    Always centred", "The pop always shows in the middle of the screen").toggle(() -> com.astra.TotemCustomizer.centred, v -> {
               com.astra.TotemCustomizer.centred = v;
               save.run();
            }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.popOn));
            this.rows.add(new EffectsPanel.Row("    Fixed size", "The pop stays the same size instead of flying at you").toggle(() -> com.astra.TotemCustomizer.fixedSize, v -> {
               com.astra.TotemCustomizer.fixedSize = v;
               save.run();
            }).when(() -> on.getAsBoolean() && com.astra.TotemCustomizer.popOn));
            this.rows.add(new EffectsPanel.Row("  Try it", "Plays a pop on your screen (only you see it) - also /astra:pop").button("Pop!", com.astra.TotemCustomizer::testPop)
               .when(() -> on.getAsBoolean() && Minecraft.getInstance().player != null));
            break;
         }
         case MOD_AFK_SCREEN:
            this.rows.add(new EffectsPanel.Row("AFK Screen", "When you don't touch the keyboard or mouse for a while, a calm AFK screen shows. Any key or mouse move brings you back").toggle(() -> Effects.afkScreen, v -> Effects.afkScreen = v));
            this.rows.add(new EffectsPanel.Row("  After", "Minutes without any input")
               .slider(1.0, 60.0, 1.0, v -> Math.round(v) + " min", () -> Effects.afkMinutes, v -> Effects.afkMinutes = (int)Math.round(v)).when(() -> Effects.afkScreen));
            break;
         case MOD_LOG_CLEANER:
            this.rows.add(new EffectsPanel.Row("Log Cleaner", "At start, packed log files (logs/*.log.gz) older than the days below are deleted. latest.log and crash reports stay").toggle(() -> Effects.logCleaner, v -> Effects.logCleaner = v));
            this.rows.add(new EffectsPanel.Row("  Keep", "Logs younger than this stay")
               .slider(1.0, 90.0, 14.0, v -> Math.round(v) + " days", () -> Effects.logCleanerDays, v -> Effects.logCleanerDays = (int)Math.round(v)).when(() -> Effects.logCleaner));
            break;
         case MOD_FAR_ITEMS:
            this.rows.add(new EffectsPanel.Row("Far Items", "Vanilla hides items on the ground after a few blocks when Entity Distance is below 100 %. With this on they are drawn up to the distance below. Only on your screen").toggle(() -> Effects.farItems, v -> Effects.farItems = v));
            this.rows.add(new EffectsPanel.Row("  Distance", "How far items on the ground are drawn")
               .slider(8.0, 128.0, 64.0, v -> Math.round(v) + " blocks", () -> Effects.farItemDistance, v -> Effects.farItemDistance = (int)Math.round(v)).when(() -> Effects.farItems));
            break;
         case MOD_PERF_TAGS:
            this.rows.add(new EffectsPanel.Row("Nametag Distance", "Other players' nametags further away than this aren't drawn. Lots of nametags (lobbies, spawn) cost real FPS")
               .slider(0.0, 128.0, 32.0, v -> v < 1 ? "Off" : Math.round(v) + " blocks", () -> Effects.perfTagDistance, v -> Effects.perfTagDistance = (int)Math.round(v)));
            break;
         case MOD_PERF_FAR_PARTICLES:
            this.rows.add(new EffectsPanel.Row("Hide Far Particles", "Particles further away than the distance below are not even created").toggle(() -> Effects.perfFarParticles, v -> Effects.perfFarParticles = v));
            this.rows.add(new EffectsPanel.Row("  Distance", "How far particles still show")
               .slider(8.0, 96.0, 32.0, v -> Math.round(v) + " blocks", () -> Effects.perfFarParticleDistance, v -> Effects.perfFarParticleDistance = (int)Math.round(v)).when(() -> Effects.perfFarParticles));
            break;
         case MOD_PERF_SPIKES:
            this.rows.add(new EffectsPanel.Row("Lag Spike Guard", "Astra writes its settings, stats and caches on a background thread. On a slow or full disk a save on the game thread froze a frame for up to a second").toggle(() -> Effects.lagSpikeGuard, v -> Effects.lagSpikeGuard = v));
            break;
         case MOD_PERF_MEMORY:
            this.rows.add(new EffectsPanel.Row("Low Memory Mode", "30 seconds after you close the Astra menu, its pictures (looks, styles, friends, accounts) are freed. They load again when you open it").toggle(() -> Effects.lowMemory, v -> Effects.lowMemory = v));
            break;
         case MOD_PERF_BLOCK_ENTITIES:
            this.rows.add(new EffectsPanel.Row("Block Entity Distance", "Chests, signs, banners, heads, beds… further away than this aren't drawn. Big win in bases and spawn areas. 64 = vanilla")
               .slider(8.0, 64.0, 48.0, v -> v >= Effects.PERF_BE_OFF ? "Vanilla" : Math.round(v) + " blocks", () -> Effects.perfBlockEntityDistance, v -> Effects.perfBlockEntityDistance = (int)Math.round(v)));
            break;
         case MOD_LEAVE_CONFIRM:
            this.rows.add(new EffectsPanel.Row("Leave Confirm", "Disconnect / Save and Quit in the pause menu needs a second click within 3 seconds")
               .toggle(() -> Effects.leaveConfirm, v -> Effects.leaveConfirm = v));
            this.rows.add(new EffectsPanel.Row("Disconnect on top", "Pause menu: Disconnect moves up to where Mod Menu's \"Mods\" button is, \"Mods\" goes to the bottom")
               .toggle(() -> Effects.pauseDisconnectUp, v -> Effects.pauseDisconnectUp = v));
            break;
         case MOD_MOUSE_TWEAKS: {
            com.astra.mousetweaks.Config mt = com.astra.mousetweaks.Main.config;
            if (com.astra.mousetweaks.MouseTweaks.modInstalled() || mt == null) {
               this.rows.add(new EffectsPanel.Row("Mouse Tweaks", "The Mouse Tweaks mod is installed, so Astra leaves this to it (remove the mod to use Astra's)"));
               break;
            }

            Runnable save = mt::save;
            this.rows.add(new EffectsPanel.Row("Mouse Tweaks", "Drag and scroll to move items")
               .toggle(() -> Effects.mouseTweaks, v -> Effects.mouseTweaks = v));
            this.rows.add(new EffectsPanel.Row("  Right-click drag", "Holding a stack: right-drag drops one item into every slot you cross")
               .toggle(() -> mt.rmbTweak, v -> { mt.rmbTweak = v; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Left-click drag with item", "Holding a stack: left-drag picks up matching items from the slots you cross")
               .toggle(() -> mt.lmbTweakWithItem, v -> { mt.lmbTweakWithItem = v; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Left-click drag, empty hand", "Shift + left-drag moves every stack you cross to the other inventory")
               .toggle(() -> mt.lmbTweakWithoutItem, v -> { mt.lmbTweakWithoutItem = v; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Scroll wheel", "Scroll over a stack to move items one by one between inventories")
               .toggle(() -> mt.wheelTweak, v -> { mt.wheelTweak = v; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Scroll search order", "Where scrolled items come from")
               .choices(new String[]{"First to last", "Last to first"}, () -> mt.wheelSearchOrder.ordinal(),
                  i -> { mt.wheelSearchOrder = com.astra.mousetweaks.WheelSearchOrder.values()[i]; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Scroll direction", "Which way moves items up / down")
               .choices(new String[]{"Normal", "Inverted", "By position", "By position, inverted"}, () -> mt.wheelScrollDirection.ordinal(),
                  i -> { mt.wheelScrollDirection = com.astra.mousetweaks.WheelScrollDirection.values()[i]; save.run(); }));
            this.rows.add(new EffectsPanel.Row("  Scroll amount", "How many items one scroll step moves")
               .choices(new String[]{"Proportional", "Always one"}, () -> mt.scrollItemScaling.ordinal(),
                  i -> { mt.scrollItemScaling = com.astra.mousetweaks.ScrollItemScaling.values()[i]; save.run(); }));
            break;
         }
         case MOD_FULLBRIGHT:
            this.rows.add(new EffectsPanel.Row("Fullbright", "Everything as bright as in daylight, even caves and night").toggle(() -> Effects.fullbright, v -> Effects.fullbright = v));
            break;
         case MOD_ZOOM:
            this.rows.add(new EffectsPanel.Row("Zoom", "Hold " + com.astra.Modules.zoomKeyName() + " to zoom (change the key in Controls)").toggle(() -> Effects.zoom, v -> Effects.zoom = v));
            this.rows.add(new EffectsPanel.Row("  Zoom level", "How far it zooms in").slider(1.5, 20.0, 4.0, v -> String.format(java.util.Locale.ROOT, "%.1fx", v), () -> Effects.zoomFactor, v -> Effects.zoomFactor = (float)v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Scroll to zoom", "The mouse wheel zooms further in or out while you hold the key").toggle(() -> Effects.zoomScroll, v -> Effects.zoomScroll = v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Smooth", "Glide in and out instead of jumping").toggle(() -> Effects.zoomSmooth, v -> Effects.zoomSmooth = v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Slower mouse", "The mouse turns slower the more you zoom in, so aiming stays calm").toggle(() -> Effects.zoomSlowMouse, v -> Effects.zoomSlowMouse = v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Zoom key", "The key that zooms").keyButton(com.astra.Modules::zoomKey).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Toggle instead of hold", "Press once to zoom in, again to zoom out").toggle(() -> Effects.zoomToggle, v -> Effects.zoomToggle = v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Cinematic camera", "Smooth, slow mouse while zoomed in").toggle(() -> Effects.zoomCinematic, v -> Effects.zoomCinematic = v).when(() -> Effects.zoom));
            this.rows.add(new EffectsPanel.Row("  Hide hand", "No hand or item while zoomed in").toggle(() -> Effects.zoomHideHand, v -> Effects.zoomHideHand = v).when(() -> Effects.zoom));
            break;
         case MOD_TIME:
            this.rows.add(new EffectsPanel.Row("Time Changer", "Your own time of day (only you see it)").toggle(() -> Effects.timeChanger, v -> Effects.timeChanger = v));
            this.rows.add(new EffectsPanel.Row("  Mode", "Fixed: always the time below. Real time: the sky follows your PC clock. Running: the day goes on from the time below at your own speed")
               .choices(com.astra.TimeMoon.MODES, () -> Effects.timeMode, i -> Effects.timeMode = i).when(() -> Effects.timeChanger));
            this.rows.add(new EffectsPanel.Row("  Time", "0 = sunrise, 6000 = noon, 13000 = night, 18000 = midnight").slider(0.0, 24000.0, 6000.0, v -> timeLabel((int)Math.round(v)), () -> Effects.timeValue, v -> Effects.timeValue = (int)Math.round(v)).when(() -> Effects.timeChanger && Effects.timeMode != 1));
            this.rows.add(new EffectsPanel.Row("  Speed", "How fast the day runs. 1x = like vanilla (20 minutes per day)")
               .slider(1.0, 600.0, 10.0, v -> String.format(java.util.Locale.ROOT, "%.1fx", v / 10.0), () -> Effects.timeSpeed, v -> Effects.timeSpeed = (int)Math.round(v)).when(() -> Effects.timeChanger && Effects.timeMode == 2));
            this.rows.add(new EffectsPanel.Row("  Wind forward", "Hold to move the time forward").keyButton(com.astra.TimeMoon::forwardKey).when(() -> Effects.timeChanger && Effects.timeMode != 1));
            this.rows.add(new EffectsPanel.Row("  Wind back", "Hold to move the time back").keyButton(com.astra.TimeMoon::backKey).when(() -> Effects.timeChanger && Effects.timeMode != 1));
            this.rows.add(new EffectsPanel.Row("Moon", "Your own moon phase. Real moon: the phase the moon has tonight in reality. Works without the Time Changer too")
               .choices(com.astra.TimeMoon.MOONS, () -> Effects.moonPhase, i -> Effects.moonPhase = i));
            break;
         case MOD_WEATHER:
            this.rows.add(new EffectsPanel.Row("Weather Changer", "Your own weather (only you see it)").toggle(() -> Effects.weatherChanger, v -> Effects.weatherChanger = v)
               .choices(new String[]{"Clear", "Rain", "Thunder"}, () -> Effects.weatherMode, i -> Effects.weatherMode = i));
            this.rows.add(new EffectsPanel.Row("  Rain / snow strength", "How heavy the rain or snow is")
               .slider(5.0, 100.0, 100.0, v -> Math.round(v) + " %", () -> Effects.rainStrength, v -> Effects.rainStrength = (int)Math.round(v)).when(() -> Effects.weatherChanger && Effects.weatherMode >= 1));
            this.rows.add(new EffectsPanel.Row("  Thunder strength", "How dark the thunderstorm sky gets")
               .slider(5.0, 100.0, 100.0, v -> Math.round(v) + " %", () -> Effects.thunderStrength, v -> Effects.thunderStrength = (int)Math.round(v)).when(() -> Effects.weatherChanger && Effects.weatherMode == 2));
            break;
         case MOD_BLOCK_OVERLAY:
            this.rows.add(replacedRow("simpleblockoverlay"));
            this.rows.add(new EffectsPanel.Row("Simple Block Overlay", "A see-through box and lines in your colours instead of the thin black outline").toggle(() -> Effects.blockOverlay, v -> Effects.blockOverlay = v));
            this.rows.add(new EffectsPanel.Row("  Outline", "The lines around the block").toggle(() -> !Effects.blockNoOutline, v -> Effects.blockNoOutline = !v)
               .swatch("Colour", () -> Effects.blockOutlineColor, c -> Effects.blockOutlineColor = c).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("    Opacity", null).slider(0.0, 100.0, 40.0, v -> Math.round(v) + "%", () -> Effects.blockOutlineOpacity, v -> Effects.blockOutlineOpacity = (int)Math.round(v)).when(() -> Effects.blockOverlay && !Effects.blockNoOutline));
            this.rows.add(new EffectsPanel.Row("    Line width", null).slider(0.5, 10.0, 2.5, v -> String.format(java.util.Locale.ROOT, "%.1f", v), () -> Effects.blockOutlineWidth, v -> Effects.blockOutlineWidth = (float)v).when(() -> Effects.blockOverlay && !Effects.blockNoOutline));
            this.rows.add(new EffectsPanel.Row("    Chroma", "The lines cycle through the rainbow").toggle(() -> Effects.blockOutlineChroma, v -> Effects.blockOutlineChroma = v).when(() -> Effects.blockOverlay && !Effects.blockNoOutline));
            this.rows.add(new EffectsPanel.Row("  Overlay", "The see-through box over the block").toggle(() -> !Effects.blockNoFill, v -> Effects.blockNoFill = !v)
               .swatch("Colour", () -> Effects.blockFillColor, c -> Effects.blockFillColor = c).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("    Opacity", null).slider(0.0, 100.0, 40.0, v -> Math.round(v) + "%", () -> Effects.blockFillOpacity, v -> Effects.blockFillOpacity = (int)Math.round(v)).when(() -> Effects.blockOverlay && !Effects.blockNoFill));
            this.rows.add(new EffectsPanel.Row("    Chroma", "The box cycles through the rainbow").toggle(() -> Effects.blockFillChroma, v -> Effects.blockFillChroma = v).when(() -> Effects.blockOverlay && !Effects.blockNoFill));
            this.rows.add(new EffectsPanel.Row("  Chroma speed", null).slider(0.05, 2.0, 0.25, v -> String.format(java.util.Locale.ROOT, "%.2f", v), () -> Effects.blockChromaSpeed, v -> Effects.blockChromaSpeed = (float)v).when(() -> Effects.blockOverlay && (Effects.blockOutlineChroma || Effects.blockFillChroma)));
            this.rows.add(new EffectsPanel.Row("  Always show", "Show it on every block you look at, even when Minecraft wouldn't").toggle(() -> Effects.blockAlways, v -> Effects.blockAlways = v).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("  In adventure mode", null).toggle(() -> Effects.blockAdventure, v -> Effects.blockAdventure = v).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("  In spectator mode", null).toggle(() -> Effects.blockSpectator, v -> Effects.blockSpectator = v).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("  With the HUD hidden (F1)", null).toggle(() -> Effects.blockHiddenHud, v -> Effects.blockHiddenHud = v).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("  Hide on barriers", null).toggle(() -> Effects.blockHideBarrier, v -> Effects.blockHideBarrier = v).when(() -> Effects.blockOverlay));
            this.rows.add(new EffectsPanel.Row("  Hide on grass", "No outline on short and tall grass").toggle(() -> Effects.blockHideGrass, v -> Effects.blockHideGrass = v).when(() -> Effects.blockOverlay));
            break;
         case MOD_KEYSTROKES:
            this.rows.add(new EffectsPanel.Row("Keystrokes", "WASD, mouse buttons and jump on the HUD, lit while pressed").toggle(() -> Effects.keystrokes, v -> Effects.keystrokes = v)
               .choices(new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}, () -> Effects.keystrokesCorner, i -> Effects.keystrokesCorner = i));
            this.rows.add(new EffectsPanel.Row("  WASD", "The movement keys").toggle(() -> Effects.keystrokesWasd, v -> Effects.keystrokesWasd = v).when(() -> Effects.keystrokes));
            this.rows.add(new EffectsPanel.Row("  Mouse buttons", "LMB and RMB").toggle(() -> Effects.keystrokesMouse, v -> Effects.keystrokesMouse = v).when(() -> Effects.keystrokes));
            this.rows.add(new EffectsPanel.Row("  Space bar", "The jump key").toggle(() -> Effects.keystrokesSpace, v -> Effects.keystrokesSpace = v).when(() -> Effects.keystrokes));
            this.rows.add(new EffectsPanel.Row("  Clicks per second", "CPS under LMB and RMB. Everything else off: only a small CPS box").toggle(() -> Effects.keystrokesCps, v -> Effects.keystrokesCps = v).when(() -> Effects.keystrokes));
            this.rows.add(new EffectsPanel.Row("  Size", null)
               .slider(50.0, 200.0, 100.0, v -> Math.round(v) + "%", () -> Effects.keystrokesScale, v -> Effects.keystrokesScale = (int)Math.round(v)).when(() -> Effects.keystrokes));
            this.rows.add(hudEditorRow());
            break;
         case MOD_PING:
            this.rows.add(new EffectsPanel.Row("Ping", "Your latency to the server on the HUD").toggle(() -> Effects.pingDisplay, v -> Effects.pingDisplay = v)
               .choices(new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}, () -> Effects.infoCorner, i -> Effects.infoCorner = i));
            this.rows.add(new EffectsPanel.Row("  Over your head (F5)", "Your nametag with your ping in third person").toggle(() -> Effects.pingF5, v -> Effects.pingF5 = v).when(() -> Effects.pingDisplay));
            this.rows.add(new EffectsPanel.Row("  In the tab list", "Your ping in ms next to your ping bars").toggle(() -> Effects.pingTab, v -> Effects.pingTab = v).when(() -> Effects.pingDisplay));
            this.rows.add(hudEditorRow());
            break;
         case MOD_SPRINT:
            this.rows.add(replacedRow("sprintbydefault"));
            this.rows.add(replacedRow("joinautosprint"));
            this.rows.add(new EffectsPanel.Row("Sprint By Default", "Sprints whenever you walk forwards (no need to hold the sprint key), like Sprint By Default").toggle(() -> Effects.sprintAlways, v -> Effects.sprintAlways = v));
            this.rows.add(new EffectsPanel.Row("Always Sprint", "Sprint all the time without holding a key - sneaking, eating and water stop it like in vanilla, then it goes on by itself (the same switch as in Toggle Sprint Display)")
               .toggle(() -> Effects.sprintDisplayAlways, v -> Effects.sprintDisplayAlways = v));
            this.rows.add(new EffectsPanel.Row("Join AutoSprint", "Sprinting is switched on when you join a world or server, like Join AutoSprint").toggle(() -> Effects.joinSprint, v -> Effects.joinSprint = v));
            this.rows.add(new EffectsPanel.Row("Sprint readout", "[Sprinting] / [Sneaking] on the HUD (same corner as Ping)").toggle(() -> Effects.sprintHud, v -> Effects.sprintHud = v)
               .choices(new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}, () -> Effects.infoCorner, i -> Effects.infoCorner = i));
            break;
         case MOD_CLEAN_VIEW:
            this.rows.add(new EffectsPanel.Row("No hurt camera", "The screen doesn't tilt when you take damage").toggle(() -> Effects.noHurtCam, v -> Effects.noHurtCam = v));
            this.rows.add(new EffectsPanel.Row("No vignette", "No dark edges around the screen").toggle(() -> Effects.noVignette, v -> Effects.noVignette = v));
            this.rows.add(new EffectsPanel.Row("No pumpkin overlay", "See normally with a carved pumpkin on your head").toggle(() -> Effects.noPumpkin, v -> Effects.noPumpkin = v));
            break;
         case MOD_ITEM_SHADOWS:
            this.rows.add(new EffectsPanel.Row("Item Shadows", "Bigger, darker shadows under items on the ground").toggle(() -> Effects.itemShadows, v -> Effects.itemShadows = v));
            this.rows.add(new EffectsPanel.Row("Size", "How big the shadow is").slider(0.0, 100.0, 5.0, d -> Math.round(d) + "%", () -> Effects.itemShadowSize, v -> Effects.itemShadowSize = (int)Math.round(v)));
            break;
         case MOD_CRYSTAL_3D:
            this.rows.add(new EffectsPanel.Row("3D Crystals", "End crystals in your hand, on the ground and in item frames are the real spinning crystal (the hotbar keeps the icon)").toggle(() -> Effects.crystal3d, v -> Effects.crystal3d = v));
            break;
         case MOD_ARMOR_GLINT:
            this.rows.add(new EffectsPanel.Row("Blast Prot glint", "Armour and books with Blast Protection get a glint in this colour")
               .toggle(() -> Effects.armorGlintBlast, v -> Effects.armorGlintBlast = v)
               .swatch("Blast Prot colour", () -> Effects.armorGlintBlastColor, c -> Effects.armorGlintBlastColor = c & 0xFFFFFF));
            this.rows.add(new EffectsPanel.Row("Steady Blast Protection glow", "Worn Blast Protection armour glows evenly in its colour all the time, the moving glint on top")
               .toggle(() -> Effects.armorGlintBlastSteady, v -> Effects.armorGlintBlastSteady = v));
            this.rows.add(new EffectsPanel.Row("Prot glint", "Armour and books with Protection get a glint in this colour")
               .toggle(() -> Effects.armorGlintProt, v -> Effects.armorGlintProt = v)
               .swatch("Prot colour", () -> Effects.armorGlintProtColor, c -> Effects.armorGlintProtColor = c & 0xFFFFFF));
            break;
         case MOD_TRIM_GLOW:
            this.rows.add(new EffectsPanel.Row("Trim Glow", "Armor trims shine at full brightness, even in the dark").toggle(() -> Effects.trimGlow, v -> Effects.trimGlow = v));
            break;
         case MOD_SMOOTH_HOTBAR:
            this.rows.add(new EffectsPanel.Row("Smooth Hotbar", "The selection frame glides between slots").toggle(() -> Effects.smoothHotbar, v -> Effects.smoothHotbar = v));
            this.rows.add(new EffectsPanel.Row("Speed", "How fast it glides").slider(0.0, 100.0, 5.0, d -> Math.round(d) + "%", () -> Effects.smoothHotbarSpeed, v -> Effects.smoothHotbarSpeed = (int)Math.round(v)));
            break;
         case MOD_CLEAN_PVP:
            this.rows.add(new EffectsPanel.Row("Clean PvP", "Everything below in one switch").toggle(com.astra.CleanPvp::on, com.astra.CleanPvp::set));
            this.rows.add(new EffectsPanel.Row("No hurt camera", "The screen doesn't tilt when you take damage").toggle(() -> Effects.noHurtCam, v -> Effects.noHurtCam = v));
            this.rows.add(new EffectsPanel.Row("No vignette", "No dark edges around the screen").toggle(() -> Effects.noVignette, v -> Effects.noVignette = v));
            this.rows.add(new EffectsPanel.Row("No pumpkin overlay", "See normally with a carved pumpkin on your head").toggle(() -> Effects.noPumpkin, v -> Effects.noPumpkin = v));
            this.rows.add(new EffectsPanel.Row("Fewer explosion particles", "Crystal and anchor blasts don't fill your screen").toggle(() -> !Effects.perfExplosionParticles, v -> Effects.perfExplosionParticles = !v));
            this.rows.add(new EffectsPanel.Row("No block break particles", "No crumbs when blocks break").toggle(() -> !Effects.perfBlockBreakParticles, v -> Effects.perfBlockBreakParticles = !v));
            this.rows.add(new EffectsPanel.Row("No view bobbing", "Your view doesn't bounce while you walk").toggle(com.astra.CleanPvp::noBobbing, com.astra.CleanPvp::setNoBobbing));
            break;
         case MOD_KILLSTREAK:
            this.rows.add(new EffectsPanel.Row("Style", "How the announcer looks").choices(com.astra.PvpFx.STREAK_STYLES, () -> { com.astra.PvpFx.load(); return com.astra.PvpFx.streakStyle; }, v -> {
               com.astra.PvpFx.streakStyle = v;
               com.astra.PvpFx.save();
               com.astra.PvpFx.preview(3);
            }));
            this.rows.add(new EffectsPanel.Row("Sound", "A rising chime with every kill in the row").toggle(() -> com.astra.PvpFx.streakSound, v -> {
               com.astra.PvpFx.streakSound = v;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Single kills too", "Also show \"KILL\" for the first kill, not only from two on").toggle(() -> com.astra.PvpFx.streakSingle, v -> {
               com.astra.PvpFx.streakSingle = v;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Try it", "Shows the announcer once").button("Test", () -> com.astra.PvpFx.preview(2 + (int)(System.currentTimeMillis() / 1000L % 5L))));
            break;
         case MOD_CRIT_FX:
            this.rows.add(new EffectsPanel.Row("Style", "The particles of a critical hit").choices(com.astra.PvpFx.CRIT_STYLES, () -> { com.astra.PvpFx.load(); return com.astra.PvpFx.critStyle; }, v -> {
               com.astra.PvpFx.critStyle = v;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Colour", "For Sparks, Flash, Pixels and Colour").swatch("Colour", () -> com.astra.PvpFx.critColor, v -> {
               com.astra.PvpFx.critColor = v & 0xFFFFFF;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Amount", "How many particles").slider(10.0, 100.0, 5.0, d -> Math.round(d) + "%", () -> com.astra.PvpFx.critAmount, v -> {
               com.astra.PvpFx.critAmount = (int)Math.round(v);
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Hide vanilla crits", "Only Astra's particles, not the vanilla stars").toggle(() -> com.astra.PvpFx.critHideVanilla, v -> {
               com.astra.PvpFx.critHideVanilla = v;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Only your hits", "Off: also when others crit").toggle(() -> com.astra.PvpFx.critOnlyMine, v -> {
               com.astra.PvpFx.critOnlyMine = v;
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Try it", "A crit in front of you").button("Test", () -> {
               var mc = net.minecraft.client.Minecraft.getInstance();
               if (mc.player != null) {
                  int keep = com.astra.PvpFx.critStyle;
                  com.astra.PvpFx.critStyle = keep == 0 ? 1 : keep;
                  com.astra.PvpFx.spawnCrit(mc.player.getEyePosition().add(mc.player.getViewVector(1.0F).scale(2.5)), 0.6F);
                  com.astra.PvpFx.critStyle = keep;
               }
            }));
            break;
         case MOD_DEATH_FX: {
            String[][] fx = com.astra.styles.KillEffect.EFFECTS;
            String[] names = new String[fx.length + 1];
            names[0] = "Off";
            for (int i = 0; i < fx.length; i++) {
               names[i + 1] = fx[i][1];
            }

            this.rows.add(new EffectsPanel.Row("Effect", "Plays where another player dies").choices(names, () -> {
               com.astra.PvpFx.load();
               for (int i = 0; i < fx.length; i++) {
                  if (fx[i][0].equals(com.astra.PvpFx.deathEffect)) {
                     return i + 1;
                  }
               }

               return 0;
            }, v -> {
               com.astra.PvpFx.deathEffect = v == 0 ? "off" : fx[v - 1][0];
               com.astra.PvpFx.save();
            }));
            this.rows.add(new EffectsPanel.Row("Colour", "Uses the Kill Effects colour").swatch("Colour", () -> com.astra.styles.StyleFx.killColor, v -> {
               com.astra.styles.StyleFx.killColor = v & 0xFFFFFF;
               com.astra.styles.StyleFx.save();
            }));
            break;
         }
         case MOD_DEATH:
            this.rows.add(new EffectsPanel.Row("No death animation", "Players and mobs don't fall over when they die").toggle(() -> Effects.noDeathAnim, v -> Effects.noDeathAnim = v));
            break;
         case MOD_NOSTALGIA:
            this.rows.add(new EffectsPanel.Row("Potion glint", "Potions shimmer with the enchantment glint like in old versions").toggle(() -> Effects.potionGlint, v -> Effects.potionGlint = v));
            this.rows.add(new EffectsPanel.Row("Old potions", "Round potion bottles like in old versions (potions, splash and lingering)").toggle(() -> Effects.oldPotions, com.astra.OldPotions::set));
            this.rows.add(new EffectsPanel.Row("Old hurt camera", "No screen tilt when hit (same switch as in Clean View)").toggle(() -> Effects.noHurtCam, v -> Effects.noHurtCam = v));
            this.rows.add(new EffectsPanel.Row("Legacy glint", "The old glint is under Visuals › Enchant Glint (switch \"Legacy Glint\")"));
            break;
         case EFFECTS_HITBOXES:
            this.rows
               .add(
                  new EffectsPanel.Row("Hitbox colours", "Your colours for the hitboxes (press F3+B in game to show them). Off: Minecraft's own")
                     .toggle(() -> Effects.hitboxColours, v -> Effects.hitboxColours = v)
                     .swatch("Hitbox", () -> Effects.hitboxColor, c -> Effects.hitboxColor = c)
                     .dropdown(() -> Effects.hitboxColours)
               );
            this.rows.add(new EffectsPanel.Row("Line thickness", "How thick the hitbox lines are (100% = Minecraft's)")
               .slider(25.0, 800.0, 100.0, v -> Math.round(v) + "%", () -> Effects.hitboxWidth, v -> Effects.hitboxWidth = (int)Math.round(v / 25.0) * 25));
            this.rows.add(new EffectsPanel.Row("Each entity", "Colour, size and on/off for every single entity, with a preview").button("Open", () -> {
               if (net.minecraft.client.Minecraft.getInstance().screen instanceof AstraScreen m) {
                  m.openGroup(com.astra.Group.HITBOX_ENTITIES);
               }
            }));
            this.rows.add(new EffectsPanel.Row("Hit colour", "A hitbox turns this colour while that player or mob was just hit and can't take damage yet (about half a second)")
               .toggle(() -> Effects.hitboxHurtColour, v -> Effects.hitboxHurtColour = v)
               .swatch("Hit colour", () -> Effects.hitboxHurtColor, c -> Effects.hitboxHurtColor = c));
            this.rows.add(new EffectsPanel.Row("Aim colour", "The hitbox you aim at gets this colour")
               .toggle(() -> Effects.hitboxAimColour, v -> Effects.hitboxAimColour = v)
               .swatch("Aim colour", () -> Effects.hitboxAimColor, c -> Effects.hitboxAimColor = c));
            this.rows.add(new EffectsPanel.Row("Headbox (eye line)", "The red box at eye height. Off: hitboxes without it").toggle(() -> Effects.hitboxEye, v -> Effects.hitboxEye = v));
            this.rows.add(new EffectsPanel.Row("Facing (look direction)", "The blue line showing where a player looks. Off: hidden").toggle(() -> Effects.hitboxLook, v -> Effects.hitboxLook = v));
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Eye line", "The flat line at eye height (red in vanilla)")
                     .swatch("Eye line", () -> Effects.eyeColor, c -> Effects.eyeColor = c)
                     .when(() -> Effects.hitboxColours)
               );
            this.rows
               .add(
                  new EffectsPanel.Row("↳ Look direction", "The arrow showing where they look (blue in vanilla)")
                     .swatch("Look direction", () -> Effects.lookColor, c -> Effects.lookColor = c)
                     .when(() -> Effects.hitboxColours)
               );
            this.rows.add(new EffectsPanel.Row("Reset colours", null).button("Reset", () -> {
               Effects.hitboxColor = 16777215;
               Effects.eyeColor = 16711680;
               Effects.lookColor = 255;
               this.flash("Hitbox colours back to vanilla");
            }).when(() -> Effects.hitboxColours));
      }

      // Every module page ends with the module's own on/off key.
      String mod = MenuShell.keyModuleFor(group);
      if (mod != null && !this.allRows && !(group == Group.EFFECTS_COMBAT && "Totem Pop Counter".equals(mod))) {
         this.rows.add(new EffectsPanel.Row("Toggle key", "Turns " + mod + " on or off in game (also under Controls › Astra Modules)")
            .keyButton(() -> ModuleKeys.key(mod)));
      }

      // A module that shares this page shows only its own rows (and their ↳ sub-rows).
      List<String> keep = this.allRows ? null : MenuShell.rowFilter(group);
      if (keep != null) {
         boolean in = false;
         List<EffectsPanel.Row> mine = new ArrayList<>();
         for (EffectsPanel.Row row : this.rows) {
            boolean sub = row.heading || row.label != null && (row.label.startsWith("↳") || row.label.startsWith("  "));
            if (!sub) {
               in = keep.contains(row.label) || "Toggle key".equals(row.label);
            }

            if (in) {
               mine.add(row);
            }
         }

         if (!mine.isEmpty()) {
            this.rows.clear();
            this.rows.addAll(mine);
         }
      }
   }

   /** A GUI scale slider: far left = Normal, then 1 … 4.5 in quarter steps. */
   private static EffectsPanel.Row scaleRow(String label, String desc, java.util.function.DoubleSupplier get, java.util.function.DoubleConsumer set) {
      return new EffectsPanel.Row(label, desc)
         .slider(0.75, com.astra.GuiScales.MAX, 0.75, v -> v < 1.0 ? "Normal" : java.math.BigDecimal.valueOf(Math.round(v * 4.0) / 4.0).stripTrailingZeros().toPlainString(),
            () -> get.getAsDouble() <= 0 ? 0.75 : get.getAsDouble(), v -> set.accept(v < 1.0 ? 0 : Math.round(v * 4.0) / 4.0));
   }

   /** Opens the HUD editor (drag HUD elements anywhere). */
   /** Only shown when the original mod is installed: Astra's own version stays off then. */
   private static EffectsPanel.Row replacedRow(String modId) {
      String name = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(modId).map(c -> c.getMetadata().getName()).orElse(modId);
      EffectsPanel.Row r = new EffectsPanel.Row("⚠ " + name + " is installed", "Astra can do this itself now. While the mod is in your mods folder, Astra's version stays off — remove the mod to use Astra's.");
      r.heading = true;
      return r.when(() -> com.astra.MiniMods.installed(modId));
   }

   private static EffectsPanel.Row hudEditorRow() {
      return new EffectsPanel.Row("  Exact position", "Drag it anywhere on the screen in the HUD editor (join a world first)").button("HUD Editor", () -> {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         mc.setScreen(new HudEditorScreen(mc.screen));
      });
   }

   /** 6000 -> "12:00" (Minecraft time: 0 is 6 in the morning). */
   private static String timeLabel(int t) {
      int minutes = (int)((t / 1000.0 + 6.0) % 24.0 * 60.0);
      return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
   }

   private void flash(String text) {
      this.message = text;
      this.messageUntil = System.currentTimeMillis() + 2500L;
   }

   private String previewKind;
   private int previewX;
   private int previewW;
   private int previewY;
   private int previewBottom;

   /** The live preview: a see-through window in the menu with the stand-in looping the effect behind it. */
   private void livePreview(GuiGraphics ctx, int mx, int my) {
      if (this.previewKind == null) {
         return;
      }
      int x0 = this.previewX;
      int x1 = x0 + this.previewW;
      int y0 = this.previewY;
      int y1 = this.previewBottom;
      AstraScreen.outline(ctx, x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, com.astra.MenuTheme.edgeSoft());
      // Drawn by Astra (no stand-in in your world).
      String pk = this.previewKind;
      if (pk.equals("armorglint")) {
         this.armorGlintPreview(ctx, x0, y0, x1, y1);
         return;
      }
      if (pk.equals("stunslam")) {
         com.astra.StunSlamStreak.preview(ctx, x0, y0, x1, y1);
         return;
      }
      String deathName = "Off";
      if (pk.equals("death")) {
         com.astra.PvpFx.load();
         for (String[] fx : com.astra.styles.KillEffect.EFFECTS) {
            if (fx[0].equals(com.astra.PvpFx.deathEffect)) {
               deathName = fx[1];
            }
         }
      }

      String effect = pk.equals("kill") ? Effects.killEffect.label : pk.equals("mace") || pk.equals("heavy") ? Effects.MACE_STYLES[Effects.maceStyle]
         : pk.equals("death") ? deathName : pk.equals("streak") ? Effects.killEffect.label : pk;
      int rgb = pk.equals("kill") || pk.equals("death") || pk.equals("streak") ? Effects.killColor : pk.equals("pop") ? Effects.popChamsColor : pk.equals("render") ? Effects.glowColor : Effects.maceColor;
      // Off: still shows what it would look like, dimmed, with an "Off" chip.
      boolean off = pk.equals("render") ? !Effects.glowPlayers : pk.equals("pop") ? !Effects.popChams
         : pk.equals("mace") ? !(Effects.maceRing || com.astra.styles.MaceEffect.valid(com.astra.styles.StyleFx.maceEffect)) : false;
      GenPreview.draw(ctx, this.tr, pk.equals("death") || pk.equals("streak") ? "kill" : pk, effect, rgb & 0xFFFFFF, x0, y0, x1, y1, mx, my, off);
      if (pk.equals("streak")) {
         // The announcer right after the kill, counting up: Double Kill, Triple Kill, ...
         long ms = System.currentTimeMillis();
         float loop = ms % 2800L / 1000.0F;
         int streak = 2 + (int)(ms / 2800L % 4L);
         if (loop > 0.45F && com.astra.PvpFx.streakStyle != 0) {
            ctx.enableScissor(x0, y0, x1, y1);
            com.astra.PvpFx.drawAnnouncer(ctx, (x0 + x1) / 2, y0 + (y1 - y0) / 4, com.astra.PvpFx.streakStyle, streak, loop - 0.45F, Math.min(0.7F, (x1 - x0) / 260.0F));
            ctx.disableScissor();
         }
      }

      ctx.fill(x0, y1 - 12, x1, y1, 0xA0000000);
      String label = this.previewKind.equals("render") ? "Preview · " + com.astra.Looks.PLAYER_STYLES[Math.max(0, Math.min(com.astra.Looks.PLAYER_STYLES.length - 1, Effects.glowStyle))]
         : this.previewKind.equals("pop") ? "Preview · Pop Chams"
         : this.previewKind.equals("death") ? "Preview · " + deathName
         : this.previewKind.equals("streak") ? "Preview · " + com.astra.PvpFx.STREAK_STYLES[com.astra.PvpFx.streakStyle]
         : this.previewKind.equals("kill") ? "Preview · " + Effects.killEffect.label : "Preview · " + Effects.MACE_STYLES[Effects.maceStyle];
      ctx.drawString(this.tr, label, x0 + 4, y1 - 10, 0xFFE6E6F0, false);
   }

   private static final String[] GLINT_NAMES = {"", "Blast Prot", "Prot"};
   private static final String[] GLINT_OFF = {"", "Blast Prot: off", "Prot: off"};

   /**
    * Armor Glint: two stand-ins in netherite armour, Blast Prot on the left and Prot on the right, each with the real worn
    * glint (same texture, scale and scroll as in the world) in the picked colour. A kind that is off shows Minecraft's glint.
    */
   private void armorGlintPreview(GuiGraphics ctx, int x0, int y0, int x1, int y1) {
      float t = (System.currentTimeMillis() % 1000000L) / 1000.0F;
      int h = y1 - y0;
      int mid = (x0 + x1) / 2;
      int nameY = y1 - 24;
      ctx.enableScissor(x0, y0, x1, y1);
      ctx.fillGradient(x0, y0, x1, y1, 0xFF17171F, 0xFF0A0A0F);
      for (int k = 1; k <= 2; k++) {
         int hx0 = k == 1 ? x0 : mid;
         int hx1 = k == 1 ? mid : x1;
         boolean on = k == 1 ? Effects.armorGlintBlast : Effects.armorGlintProt;
         boolean own = com.astra.studio.glow.BlastGlint.previewReady(k);
         int rgb = !on && !own ? 0x8A5CFF : (k == 1 ? Effects.armorGlintBlastColor : Effects.armorGlintProtColor) & 0xFFFFFF;
         // the piece's colour lights the floor under its stand-in
         ctx.fillGradient(hx0, y0 + h / 3, hx1, nameY + 2, rgb, 0x44000000 | rgb);
         ctx.fill(hx0 + 6, nameY + 1, hx1 - 6, nameY + 2, 0x90000000 | rgb);
         com.astra.looks.StylePreviews.armorGlintFigure(ctx, k, hx0, y0 + 12, hx1 - hx0, nameY - y0 - 12, t + k * 1.7F);
         String name = on || own ? GLINT_NAMES[k] : GLINT_OFF[k];
         int r = Math.min(255, (rgb >> 16 & 0xFF) + 70);
         int g = Math.min(255, (rgb >> 8 & 0xFF) + 70);
         int b = Math.min(255, (rgb & 0xFF) + 70);
         int text = on || own ? 0xFF000000 | r << 16 | g << 8 | b : 0xFF8A8A96;
         ctx.drawString(this.tr, name, (hx0 + hx1) / 2 - this.tr.width(name) / 2, nameY + 4, text, true);
      }
      ctx.fill(mid, y0 + 4, mid + 1, nameY, 0x30FFFFFF);
      ctx.disableScissor();
      ctx.fill(x0, y1 - 12, x1, y1, 0xA0000000);
      ctx.drawString(this.tr, "Preview · worn armour", x0 + 4, y1 - 10, 0xFFE6E6F0, false);
   }

   List<Component> render(GuiGraphics ctx, int mx, int my, double time) {
      this.hits.clear();
      this.livePreview(ctx, mx, my);
      List<Component> tip = null;
      this.addTileSpacers();
      List<EffectsPanel.Row> shown = this.rows.stream().filter(rx -> rx.visible.getAsBoolean()).toList();
      int rowH = shown.isEmpty() ? 20 : Math.max(15, Math.min(20, (this.bottom - this.y - 11) / shown.size()));
      // Too many rows for the window: comfortable rows and the mouse wheel scrolls (only whole rows are drawn).
      int room = this.bottom - this.y - 11;
      if (shown.size() * 15 > room) {
         rowH = 18;
      }

      this.maxScroll = Math.max(0, shown.size() * rowH - room);
      this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));
      this.rowStep = rowH;
      // Smooth scrolling: rows glide to the new place, cut off at the edges of the list.
      int drawn = this.glide.follow(this.scroll);
      this.clipTop = this.y;
      this.clipBottom = this.maxScroll > 0 ? this.y + room + 9 : Integer.MAX_VALUE;
      if (this.maxScroll > 0) {
         ctx.enableScissor(this.x - 2, this.y, this.x + this.w + 2, this.y + room + 9);
      }

      for (int i = 0; i < shown.size(); i++) {
         EffectsPanel.Row r = shown.get(i);
         int ry = this.y + i * rowH - drawn;
         if (r.owner != null) {
            // room for the tile grid of the row above
            continue;
         }

         if (ry + rowH * (1 + r.spacers) - 2 < this.y || ry > this.y + room + 9) {
            continue;
         }

         if (r.tiles) {
            this.drawTiles(ctx, r, ry + rowH, rowH, r.spacers * rowH, mx, my, time);
         }

         boolean hover = this.editing == null && mx >= this.x && mx < this.x + this.w && my >= ry && my < ry + rowH - 2;
         if (hover) {
            HoverSound.hover("row:" + r.label);
         }
         if (!r.heading) {
            AstraScreen.round(ctx, this.x, ry, this.w, rowH - 2, hover ? com.astra.MenuTheme.edge() : 637534207);
         }

         int label = r.heading ? -1 : (hover ? -1 : com.astra.MenuTheme.text());
         Component lt = r.heading ? Component.literal(r.label).withStyle(ChatFormatting.BOLD) : Component.literal(r.label);
         if (r.expanded != null) {
            lt = Component.literal(r.label + (r.expanded.getAsBoolean() ? " ▾" : " ▸"));
         }

         if (hover && r.tip != null && mx < this.x + 6 + this.tr.width(lt) + 4) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(r.label.replace("↳", "").trim()).withStyle(ChatFormatting.BOLD));

            for (FormattedText part : this.tr.getSplitter().splitLines(r.tip, Math.min(220, this.w), Style.EMPTY)) {
               lines.add(Component.literal(part.getString()).withStyle(ChatFormatting.GRAY));
            }

            tip = lines;
         }

         int cx = this.x + this.w - 6;
         int cy = ry + (rowH - 2) / 2;
         if (r.on != null) {
            cx -= 30;
            this.drawSwitch(ctx, cx, cy - 6, r.on.getAsBoolean(), mx, my, time);
            EffectsPanel.Row row = r;
            this.hits.add(new EffectsPanel.Hit(cx, cy - 6, 30, 12, () -> row.setOn.accept(!row.on.getAsBoolean()), r, null, null));
            cx -= 6;
         }

         for (int s = r.swatches.size() - 1; s >= 0; s--) {
            EffectsPanel.Swatch sw = r.swatches.get(s);
            if (sw.shown().getAsBoolean()) {
               cx -= 14;
               boolean sel = sw == this.editing;
               boolean hov = mx >= cx && mx < cx + 14 && my >= cy - 6 && my < cy + 6;
               AstraScreen.round(ctx, cx, cy - 6, 14, 12, 0xFF000000 | sw.get().getAsInt());
               AstraScreen.outline(ctx, cx, cy - 6, 14, 12, sel ? AstraScreen.accent(time) : (hov ? -1 : com.astra.MenuTheme.edgeHover()));
               int sx = cx;
               this.hits.add(new EffectsPanel.Hit(cx, cy - 6, 14, 12, () -> this.openPicker(sw, sx, cy + 8), r, null, sw));
               cx -= 5;
            }
         }

         if (r.tiles) {
            // The picked one's name; the tiles themselves are drawn under the row.
            int sel = Math.max(0, Math.min(r.choices.length - 1, r.choice.getAsInt()));
            String nm = r.choices[sel].replace("✦", "").trim();
            int nw = this.tr.width(nm) + 10;
            cx -= nw;
            AstraScreen.round(ctx, cx, cy - 7, nw, 14, AstraScreen.withAlpha(AstraScreen.accent(time), 160));
            ctx.drawString(this.tr, nm, cx + 5, cy - 3, -1, false);
            cx -= 2;
         } else if (r.choices != null && r.choices.length > 5) {
            // Too many to show side by side: one name between arrows, click an arrow to step through.
            int sel = Math.max(0, Math.min(r.choices.length - 1, r.choice.getAsInt()));
            int nameW = 0;
            for (String ch : r.choices) {
               nameW = Math.max(nameW, this.tr.width(ch + " ▾"));
            }

            nameW += 10;
            int total = 14 + nameW + 14;
            cx -= total;
            EffectsPanel.Row row = r;
            int n = r.choices.length;
            for (int side = 0; side < 2; side++) {
               int bx = side == 0 ? cx : cx + 14 + nameW;
               boolean hov = mx >= bx && mx < bx + 14 && my >= cy - 7 && my < cy + 7;
               AstraScreen.round(ctx, bx, cy - 7, 14, 14, hov ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card());
               ctx.drawString(this.tr, side == 0 ? "‹" : "›", bx + 5, cy - 3, hov ? -1 : com.astra.MenuTheme.subtext(), false);
               int step = side == 0 ? n - 1 : 1;
               this.hits.add(new EffectsPanel.Hit(bx, cy - 7, 14, 14, () -> row.setChoice.accept((row.choice.getAsInt() + step) % n), r, null, null));
            }

            boolean on = sel != 0;
            AstraScreen.round(ctx, cx + 14, cy - 7, nameW, 14, on ? AstraScreen.withAlpha(AstraScreen.accent(time), 160) : com.astra.MenuTheme.card());
            String choiceName = r.choices[sel] + " ▾";
            ctx.drawString(this.tr, choiceName, cx + 14 + (nameW - this.tr.width(choiceName)) / 2, cy - 3, on ? -1 : com.astra.MenuTheme.subtext(), on);
            int ncx = cx + 14;
            // Clicking the name opens the whole list to pick from.
            this.hits.add(new EffectsPanel.Hit(ncx, cy - 7, nameW, 14, () -> {
               Minecraft mc = Minecraft.getInstance();
               mc.setScreen(new ChoiceListScreen(mc.screen, row.label, row.choices, row.choice.getAsInt(), pick -> {
                  row.setChoice.accept(pick);
                  Effects.save();
               }));
            }, r, null, null));
            cx -= 2;
         } else if (r.choices != null) {
            int sel = r.choice.getAsInt();

            for (int c = r.choices.length - 1; c >= 0; c--) {
               int bw = this.tr.width(r.choices[c]) + 8;
               cx -= bw;
               boolean on = c == sel;
               boolean hov = mx >= cx && mx < cx + bw && my >= cy - 7 && my < cy + 7;
               AstraScreen.round(
                  ctx, cx, cy - 7, bw, 14, on ? AstraScreen.withAlpha(AstraScreen.accent(time), 160) : (hov ? com.astra.MenuTheme.cardHover() : com.astra.MenuTheme.card())
               );
               if (on) {
                  AstraScreen.outline(ctx, cx, cy - 7, bw, 14, AstraScreen.accent(time));
               }

               ctx.drawString(this.tr, r.choices[c], cx + 4, cy - 3, on ? -1 : com.astra.MenuTheme.subtext(), on);
               int idx = c;
               EffectsPanel.Row row = r;
               this.hits.add(new EffectsPanel.Hit(cx, cy - 7, bw, 14, () -> row.setChoice.accept(idx), r, null, null));
               cx -= 2;
            }
         }

         if (r.slider != null) {
            int sw = Math.min(150, this.w / 2);
            cx -= sw + 30;
            this.drawSlider(ctx, r.slider, cx, cy, sw, time);
            this.hits.add(new EffectsPanel.Hit(cx - 3, cy - 6, sw + 6, 12, null, r, r.slider, null));
         }

         if (r.keyButton) {
            KeyMapping key = r.keyFor.get();
            boolean capt = this.capturingKey && this.capturingFor == r.keyFor;
            // A key another Astra or Minecraft key also uses: marked, and the names show when the mouse is over it.
            String clash = capt ? null : com.astra.HoldKeys.clash(key);
            String keyLabel = capt ? "Press a key…" : "Key: " + (key != null && !key.isUnbound() ? key.getTranslatedKeyMessage().getString() : "None") + (clash != null ? " ⚠" : "");
            int bw = this.tr.width(keyLabel) + 10;
            cx -= bw + 4;
            boolean hov = mx >= cx && mx < cx + bw && my >= cy - 7 && my < cy + 7;
            AstraScreen.round(
               ctx, cx, cy - 7, bw, 14, capt ? AstraScreen.withAlpha(AstraScreen.accent(time), 160) : (hov ? com.astra.MenuTheme.edgeSoft() : 905969663)
            );
            AstraScreen.outline(ctx, cx, cy - 7, bw, 14, clash != null ? 0xFFFFB347 : !capt && !hov ? com.astra.MenuTheme.cardHover() : AstraScreen.accent(time));
            ctx.drawString(this.tr, keyLabel, cx + 5, cy - 3, clash != null ? 0xFFFFC87A : -1, false);
            if (hov && clash != null) {
               List<Component> warn = new ArrayList<>();
               warn.add(Component.literal("Key used twice").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
               for (FormattedText part : this.tr.getSplitter().splitLines("Also used by: " + clash, Math.min(220, this.w), Style.EMPTY)) {
                  warn.add(Component.literal(part.getString()).withStyle(ChatFormatting.GRAY));
               }

               tip = warn;
            }
            this.hits.add(new EffectsPanel.Hit(cx, cy - 7, bw, 14, () -> {
               this.capturingKey = !(this.capturingKey && this.capturingFor == r.keyFor);
               this.capturingFor = r.keyFor;
            }, r, null, null));
         }

         if (r.button != null) {
            int bw = this.tr.width(r.button) + 10;
            cx -= bw + 4;
            boolean hov = mx >= cx && mx < cx + bw && my >= cy - 7 && my < cy + 7;
            AstraScreen.round(ctx, cx, cy - 7, bw, 14, hov ? com.astra.MenuTheme.edgeSoft() : 905969663);
            AstraScreen.outline(ctx, cx, cy - 7, bw, 14, hov ? AstraScreen.accent(time) : com.astra.MenuTheme.cardHover());
            ctx.drawString(this.tr, r.button, cx + 5, cy - 3, -1, false);
            this.hits.add(new EffectsPanel.Hit(cx, cy - 7, bw, 14, r.press, r, null, null));
         }

         // The name goes last, cut short where the row's controls start so they never overlap.
         int labelRoom = cx - (this.x + 6) - 4;
         if (this.tr.width(lt) > labelRoom && labelRoom > 12) {
            lt = Component.literal(this.tr.plainSubstrByWidth(lt.getString(), labelRoom - this.tr.width("…")) + "…").withStyle(lt.getStyle());
         }
         // No room at all (a narrow drawer, the controls reach the left edge): no name rather than one drawn over the buttons.
         if (this.tr.width(lt) <= labelRoom) {
            ctx.drawString(this.tr, lt, this.x + 6, ry + (rowH - 2 - 8) / 2, label, r.heading);
         }
      }

      if (this.maxScroll > 0) {
         ctx.disableScissor();
         // Scroll bar at the right edge.
         int track = room + 9;
         int bar = Math.max(12, track * track / (track + this.maxScroll));
         int by = this.y + (track - bar) * Math.max(0, Math.min(this.maxScroll, drawn)) / this.maxScroll;
         ctx.fill(this.x + this.w + 2, this.y, this.x + this.w + 4, this.y + track, 0x20FFFFFF);
         ctx.fill(this.x + this.w + 2, by, this.x + this.w + 4, by + bar, 0x90FFFFFF);
      }

      int footY = this.y + shown.size() * rowH - drawn + 4;
      if (footY + 9 > this.bottom) {
         if (this.message != null && System.currentTimeMillis() < this.messageUntil) {
            ctx.drawString(
               this.tr,
               Component.literal("✔ " + this.message).withStyle(ChatFormatting.GREEN),
               this.x + this.w - 6 - this.tr.width("✔ " + this.message),
               this.y - 11,
               -1,
               true
            );
         }
      } else if (this.message != null && System.currentTimeMillis() < this.messageUntil) {
         ctx.drawString(this.tr, Component.literal("✔ " + this.message).withStyle(ChatFormatting.GREEN), this.x + 2, footY, -1, false);
      } else {
         // The long hint ran past the panel's right edge in narrow windows: the short one, or none.
         String hint = "Changes apply instantly · hover a name for details";
         if (this.tr.width(hint) > this.w - 4) {
            hint = "Changes apply instantly";
         }

         if (this.tr.width(hint) <= this.w - 4) {
            ctx.drawString(this.tr, Component.literal(hint).withStyle(ChatFormatting.DARK_GRAY), this.x + 2, footY, -1, false);
         }
      }

      if (this.editing != null) {
         this.renderPicker(ctx, mx, my, time);
      }

      return tip;
   }

   private void drawSwitch(GuiGraphics ctx, int sx, int sy, boolean on, int mx, int my, double time) {
      MenuShell.drawSwitch(ctx, sx, sy - 1, on, com.astra.MenuTheme.accent(), "fx:" + sx + ":" + sy);
   }

   private void drawSlider(GuiGraphics ctx, EffectsPanel.Slider s, int sx, int cy, int sw, double time) {
      double v = s.get().getAsDouble();
      float t = (float)((v - s.min()) / (s.max() - s.min()));
      AstraScreen.round(ctx, sx, cy - 1, sw, 3, com.astra.MenuTheme.cardHover());
      double zero = s.snap();
      int z = sx + Math.round((float)((zero - s.min()) / (s.max() - s.min())) * sw);
      int k = sx + Math.round(t * sw);
      ctx.fill(Math.min(z, k), cy - 1, Math.max(z, k), cy + 2, AstraScreen.accent(time));
      ctx.fill(z, cy - 3, z + 1, cy + 4, -2130706433);
      AstraScreen.round(ctx, k - 2, cy - 5, 5, 11, -1);
      String val = s.format().apply(v);
      ctx.drawString(this.tr, val, sx + sw + 6, cy - 4, com.astra.MenuTheme.subtext(), false);
   }

   private void openPicker(EffectsPanel.Swatch s, int ax, int ay) {
      if (this.editing == s) {
         this.editing = null;
      } else {
         this.editing = s;
         this.pkX = Math.max(this.x, Math.min(ax - 132 + 14, this.x + this.w - 132));
         this.pkY = ay + 92 > this.bottom ? ay - 14 - 92 - 2 : ay;
         int c = s.get().getAsInt();
         float r = (c >> 16 & 0xFF) / 255.0F;
         float g = (c >> 8 & 0xFF) / 255.0F;
         float b = (c & 0xFF) / 255.0F;
         float max = Math.max(r, Math.max(g, b));
         float min = Math.min(r, Math.min(g, b));
         float d = max - min;
         if (d > 0.0F) {
            float h;
            if (max == r) {
               h = (g - b) / d % 6.0F / 6.0F;
            } else if (max == g) {
               h = ((b - r) / d + 2.0F) / 6.0F;
            } else {
               h = ((r - g) / d + 4.0F) / 6.0F;
            }

            this.hue = h < 0.0F ? h + 1.0F : h;
         }

         this.sat = max == 0.0F ? 0.0F : d / max;
         this.val = max;
      }
   }

   private void renderPicker(GuiGraphics ctx, int mx, int my, double time) {
      Gui.push(ctx);
      AstraScreen.round(ctx, this.pkX, this.pkY, 132, 92, -267251942);
      AstraScreen.outline(ctx, this.pkX, this.pkY, 132, 92, AstraScreen.accent(time));
      ctx.drawString(this.tr, Component.literal(this.editing.name()).withStyle(ChatFormatting.BOLD), this.pkX + 5, this.pkY + 4, -1, false);
      int c = this.editing.get().getAsInt();
      AstraScreen.round(ctx, this.pkX + 132 - 18, this.pkY + 3, 13, 10, 0xFF000000 | c);
      int sx = this.pkX + 5;
      int sy = this.pkY + 16;
      int sw = 122;
      int sh = 36;

      for (int i = 0; i < sw; i++) {
         ctx.fillGradient(sx + i, sy, sx + i + 1, sy + sh, 0xFF000000 | hsv(this.hue, (float)i / (sw - 1), 1.0F), -16777216);
         ctx.fill(sx + i, sy + sh + 4, sx + i + 1, sy + sh + 9, 0xFF000000 | hsv((float)i / (sw - 1), 1.0F, 1.0F));
      }

      int kx = sx + Math.round(this.sat * (sw - 1));
      int ky = sy + Math.round((1.0F - this.val) * (sh - 1));
      AstraScreen.outline(ctx, kx - 2, ky - 2, 5, 5, -1);
      int hx = sx + Math.round(this.hue * (sw - 1));
      ctx.fill(hx - 1, sy + sh + 3, hx + 2, sy + sh + 10, -1);
      int py = sy + sh + 14;

      for (int i = 0; i < PRESETS.length; i++) {
         int px = sx + i % 7 * 18;
         int ppy = py + i / 7 * 11;
         AstraScreen.round(ctx, px, ppy, 16, 9, 0xFF000000 | PRESETS[i]);
         if (PRESETS[i] == c) {
            AstraScreen.outline(ctx, px, ppy, 16, 9, -1);
         }
      }

      Gui.pop(ctx);
   }

   private boolean pickerClick(double mx, double my) {
      if (this.editing == null) {
         return false;
      }

      if (!(mx < this.pkX) && !(mx >= this.pkX + 132) && !(my < this.pkY) && !(my >= this.pkY + 92)) {
         int sx = this.pkX + 5;
         int sy = this.pkY + 16;
         int sw = 122;
         int sh = 36;
         if (my >= sy && my < sy + sh) {
            this.pickerDrag = 1;
         } else {
            if (!(my >= sy + sh + 2) || !(my < sy + sh + 11)) {
               int py = sy + sh + 14;

               for (int i = 0; i < PRESETS.length; i++) {
                  int px = sx + i % 7 * 18;
                  int ppy = py + i / 7 * 11;
                  if (mx >= px && mx < px + 16 && my >= ppy && my < ppy + 9) {
                     this.editing.set().accept(PRESETS[i]);
                     this.openPickerKeep();
                     Effects.save();
                  }
               }

               return true;
            }

            this.pickerDrag = 2;
         }

         this.pickerMove(mx, my);
         return true;
      } else {
         this.editing = null;
         return false;
      }
   }

   private void openPickerKeep() {
      EffectsPanel.Swatch s = this.editing;
      int px = this.pkX;
      int py = this.pkY;
      this.editing = null;
      this.openPicker(s, 0, 0);
      this.pkX = px;
      this.pkY = py;
   }

   private void pickerMove(double mx, double my) {
      int sx = this.pkX + 5;
      int sy = this.pkY + 16;
      int sw = 122;
      int sh = 36;
      if (this.pickerDrag == 1) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - sx) / (sw - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - sy) / (sh - 1)));
      } else {
         if (this.pickerDrag != 2) {
            return;
         }

         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - sx) / (sw - 1)));
      }

      this.editing.set().accept(hsv(this.hue, this.sat, this.val));
   }

   private int scroll;
   private int maxScroll;
   private int rowStep = 18;
   private final Glide glide = new Glide();
   /** Rows outside the list (scrolled half out of sight) can't be clicked. */
   private int clipTop;
   private int clipBottom = Integer.MAX_VALUE;

   /** Mouse wheel over a long settings page. */
   boolean scrollRows(double mx, double my, double amount) {
      if (this.maxScroll <= 0 || mx < this.x || mx > this.x + this.w + 6 || my < this.y || my > this.bottom) {
         return false;
      }

      this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll - (int)Math.signum(amount) * this.rowStep * 2));
      return true;
   }

   boolean click(double mx, double my) {
      if (this.pickerClick(mx, my)) {
         return true;
      }

      boolean wasCapturing = this.capturingKey;

      for (EffectsPanel.Hit h : this.hits) {
         if (h.contains(mx, my) && my >= this.clipTop && my < this.clipBottom) {
            if (h.slider() != null) {
               this.draggingSlider = h.slider();
               this.draggingHit = h;
               this.slide(mx);
               return true;
            }

            if (h.action() != null) {
               h.action().run();
               Effects.save();
               return true;
            }
         }
      }

      if (wasCapturing) {
         this.capturingKey = false;
      }

      return false;
   }

   boolean keyPressed(AstraBaseScreen.Key input) {
      if (!this.capturingKey) {
         return false;
      }

      this.capturingKey = false;
      KeyMapping binding = this.capturingFor == null ? AstraClient.resetPopsKey() : this.capturingFor.get();
      if (binding == null) {
         return true;
      }

      binding.setKey(input.isEscape() ? InputConstants.UNKNOWN : input.toInputKey());
      KeyMapping.resetMapping();
      Minecraft.getInstance().options.save();
      String clash = com.astra.HoldKeys.clash(binding);
      this.flash(binding.isUnbound() ? "Key cleared" : clash != null ? "Key: " + binding.getTranslatedKeyMessage().getString() + " - also used by " + clash
         : "Key: " + binding.getTranslatedKeyMessage().getString());
      return true;
   }

   boolean drag(double mx, double my) {
      if (this.pickerDrag != 0 && this.editing != null) {
         this.pickerMove(mx, my);
         return true;
      } else if (this.draggingSlider != null) {
         this.slide(mx);
         return true;
      } else {
         return false;
      }
   }

   void release() {
      if (this.pickerDrag != 0 || this.draggingSlider != null) {
         Effects.save();
      }

      this.pickerDrag = 0;
      this.draggingSlider = null;
   }

   private void slide(double mx) {
      EffectsPanel.Slider s = this.draggingSlider;
      int sx = this.draggingHit.x() + 3;
      int sw = this.draggingHit.w() - 6;
      double t = Math.max(0.0, Math.min(1.0, (mx - sx) / sw));
      double v = s.min() + t * (s.max() - s.min());
      double zero = s.snap();
      if (Math.abs(v - zero) < (s.max() - s.min()) * 0.03) {
         v = zero;
      }

      s.set().accept(Math.round(v * 100.0) / 100.0);
   }

   private static int hsv(float h, float s, float v) {
      float hh = h % 1.0F * 6.0F;
      int i = (int)Math.floor(hh);
      float f = hh - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (i) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   private record Hit(int x, int y, int w, int h, Runnable action, EffectsPanel.Row row, EffectsPanel.Slider slider, EffectsPanel.Swatch swatch) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private static final int TILE_STEP_MAX = 40;

   /** Rows with long choices that have previews get the tile grid, and spacer rows to make room for it. */
   private void addTileSpacers() {
      for (int i = 0; i < this.rows.size(); i++) {
         EffectsPanel.Row r = this.rows.get(i);
         if (r.owner != null || r.spacers > 0 || r.choices == null || r.choices.length <= 5) {
            continue;
         }

         int icons = 0;
         for (String c : r.choices) {
            if (!ChoiceListScreen.iconFor(c).isEmpty()) {
               icons++;
            }
         }

         if (!r.tiles && icons * 2 < r.choices.length) {
            continue;
         }

         r.tiles = true;
         int cols = Math.max(1, (this.w - 12) / TILE_STEP_MAX);
         int gridRows = (r.choices.length + cols - 1) / cols;
         r.spacers = gridRows * 2 + 1;
         EffectsPanel.Row owner = r;
         for (int k = 0; k < r.spacers; k++) {
            EffectsPanel.Row sp = new EffectsPanel.Row("", null);
            sp.owner = owner;
            sp.visible = owner.visible;
            this.rows.add(i + 1 + k, sp);
         }

         i += r.spacers;
      }
   }

   /** The animated tiles of a long choice, like the Trails module: click one to pick it. */
   private void drawTiles(GuiGraphics ctx, EffectsPanel.Row r, int top, int rowH, int height, int mx, int my, double time) {
      int step = Math.min(TILE_STEP_MAX, rowH * 2);
      int ts = step - 4;
      int cols = Math.max(1, (this.w - 12 + 4) / step);
      int left = this.x + (this.w - (cols * step - 4)) / 2;
      int sel = r.choice.getAsInt();
      int accent = com.astra.MenuTheme.accent();
      float t = (float)((System.currentTimeMillis() % 2400L) / 2400.0);
      String hovered = null;
      for (int i = 0; i < r.choices.length; i++) {
         int tx = left + (i % cols) * step;
         int ty = top + (i / cols) * step;
         if (ty + ts > top + height) {
            break;
         }

         String name = r.choices[i].replace("✦", "").trim();
         boolean on = i == sel;
         boolean hov = mx >= tx && mx < tx + ts && my >= ty && my < ty + ts && my >= this.clipTop && my < this.clipBottom;
         if (hov) {
            hovered = name;
         }

         AstraScreen.round(ctx, tx, ty, ts, ts, on ? 0xFF2A1F33 : hov ? 0xFF1C2230 : 0xFF151A24);
         com.astra.compat.Gui.texture(ctx, com.astra.Baked.glow(18), tx, ty, ts, ts, 36, 36, on ? AstraScreen.withAlpha(accent, 90) : 0x40306AA8);
         AstraScreen.outline(ctx, tx, ty, ts, ts, on ? AstraScreen.withAlpha(accent, 230) : hov ? AstraScreen.withAlpha(accent, 130) : com.astra.MenuTheme.edgeHover());
         float ccx = tx + ts / 2.0F;
         float ccy = ty + ts / 2.0F;
         float ti = (t + i * 0.137F) % 1.0F;
         int rgb = accent & 0xFFFFFF;
         String icon = ChoiceListScreen.iconFor(name);
         String low = name.toLowerCase(java.util.Locale.ROOT);
         if (low.equals("none") || low.equals("off")) {
            TrailsPanel.dot(ctx, ccx, ccy, 2.5F, 0.5F, 0x808090);
         } else if (!icon.isEmpty()) {
            TrailsPanel.icon(ctx, this.tr, icon, ccx, ccy, ts * 0.62F, ti, rgb);
         } else {
            String ini = TrailsPanel.initials(name);
            ctx.drawString(this.tr, ini, Math.round(ccx - this.tr.width(ini) / 2.0F), Math.round(ccy - 4), AstraScreen.withAlpha(rgb, 240), false);
         }

         int idx = i;
         this.hits.add(new EffectsPanel.Hit(tx, ty, ts, ts, () -> {
            r.setChoice.accept(idx);
            Effects.save();
         }, r, null, null));
      }

      if (hovered != null) {
         int gridRows = (r.choices.length + cols - 1) / cols;
         int ny = top + gridRows * step;
         ctx.drawString(this.tr, hovered, this.x + (this.w - this.tr.width(hovered)) / 2, ny, com.astra.MenuTheme.subtext(), false);
      }
   }

   private static int indexOf(String[][] list, String key) {
      for (int i = 0; i < list.length; i++) {
         if (list[i][0].equals(key)) {
            return i;
         }
      }

      return -1;
   }

   private static final class Row {
      final String label;
      final String tip;
      BooleanSupplier on;
      Consumer<Boolean> setOn;
      final List<EffectsPanel.Swatch> swatches = new ArrayList<>();
      String[] choices;
      IntSupplier choice;
      IntConsumer setChoice;
      EffectsPanel.Slider slider;
      String button;
      Runnable press;
      boolean heading;
      boolean keyButton;
      /** Long choices with previews: a grid of animated tiles under the row (it owns the spacer rows after it). */
      boolean tiles;
      int spacers;
      EffectsPanel.Row owner;
      BooleanSupplier visible = () -> true;
      BooleanSupplier expanded;

      Row(String label, String tip) {
         this.label = label;
         this.tip = tip;
      }

      EffectsPanel.Row toggle(BooleanSupplier on, Consumer<Boolean> set) {
         this.on = on;
         this.setOn = set;
         return this;
      }

      EffectsPanel.Row swatch(String name, IntSupplier get, IntConsumer set) {
         return this.swatch(name, get, set, () -> true);
      }

      EffectsPanel.Row swatch(String name, IntSupplier get, IntConsumer set, BooleanSupplier shown) {
         this.swatches.add(new EffectsPanel.Swatch(name, get, set, shown));
         return this;
      }

      EffectsPanel.Row choices(String[] options, IntSupplier get, IntConsumer set) {
         this.choices = options;
         this.choice = get;
         this.setChoice = set;
         return this;
      }

      EffectsPanel.Row slider(double min, double max, DoubleSupplier get, DoubleConsumer set) {
         double snap = min < 0.0 ? 0.0 : 1.0;
         return this.slider(min, max, snap, v -> String.format(Locale.ROOT, min < 0.0 ? "%+.2f" : "%.2fx", v), get, set);
      }

      EffectsPanel.Row slider(double min, double max, double snap, DoubleFunction<String> format, DoubleSupplier get, DoubleConsumer set) {
         this.slider = new EffectsPanel.Slider(min, max, snap, format, get, set);
         return this;
      }

      java.util.function.Supplier<KeyMapping> keyFor = AstraClient::resetPopsKey;

      EffectsPanel.Row keyButton() {
         this.keyButton = true;
         return this;
      }

      /** A button that sets this key mapping (click, then press a key; Esc = none). */
      EffectsPanel.Row keyButton(java.util.function.Supplier<KeyMapping> key) {
         this.keyButton = true;
         this.keyFor = key;
         return this;
      }

      EffectsPanel.Row when(BooleanSupplier shown) {
         this.visible = shown;
         return this;
      }

      EffectsPanel.Row dropdown(BooleanSupplier open) {
         this.expanded = open;
         return this;
      }

      EffectsPanel.Row button(String label, Runnable press) {
         this.button = label;
         this.press = press;
         return this;
      }
   }

   private record Slider(double min, double max, double snap, DoubleFunction<String> format, DoubleSupplier get, DoubleConsumer set) {
   }

   private record Swatch(String name, IntSupplier get, IntConsumer set, BooleanSupplier shown) {
   }
}
