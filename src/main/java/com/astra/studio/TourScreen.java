package com.astra.studio;

import com.mojang.text2speech.Narrator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.mixin.GameNarratorAccessor;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.StudioText;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.LoggerFactory;

public class TourScreen extends Screen {
   private static final Map<String, String[]> CATEGORY_TEXT = Map.ofEntries(
      Map.entry(
         "obsidian",
         new String[]{
            "How obsidian looks - in crystal PvP you see the blocks faster with a clear style.",
            "So sieht Obsidian aus - im Crystal-PvP erkennst du die Blöcke mit einem klaren Style schneller."
         }
      ),
      Map.entry(
         "crystal",
         new String[]{
            "The look of the end crystals. Above the styles you can make them smaller or see-through in your hand and set their glow.",
            "Das Aussehen der End-Crystals. Über den Styles machst du sie in der Hand kleiner oder durchsichtig und stellst ihr Leuchten ein."
         }
      ),
      Map.entry("anchor", new String[]{"Respawn anchors in other colors and shapes.", "Respawn-Anker in anderen Farben und Formen."}),
      Map.entry(
         "glowstone",
         new String[]{"Glowstone, which you use to charge anchors - here in other looks.", "Glowstone, mit dem du Anker auflädst - hier in anderen Looks."}
      ),
      Map.entry(
         "snow",
         new String[]{
            "Blocks: grass, stone, deepslate and snow. Calm blocks make the picture clearer.",
            "Blöcke: Gras, Stein, Tiefenschiefer und Schnee. Ruhige Blöcke machen das Bild klarer."
         }
      ),
      Map.entry("totem", new String[]{"How your totem looks in your hand and when it pops.", "Wie dein Totem in der Hand und beim Auslösen aussieht."}),
      Map.entry("pearl", new String[]{"Ender pearls in other looks.", "Enderperlen in anderen Looks."}),
      Map.entry(
         "xpbottle",
         new String[]{"XP bottles for repairing your armor - here in other colors.", "XP-Flaschen zum Reparieren deiner Rüstung - hier in anderen Farben."}
      ),
      Map.entry(
         "gapple",
         new String[]{
            "Normal and enchanted golden apples, each with their own choice, so you never mix them up.",
            "Normale und verzauberte Goldäpfel, jeder mit eigener Auswahl, damit du sie nie verwechselst."
         }
      ),
      Map.entry("netheritesword", new String[]{"Netherite and diamond swords.", "Netherite- und Diamant-Schwerter."}),
      Map.entry("netheriteaxe", new String[]{"Netherite and diamond axes.", "Netherite- und Diamant-Äxte."}),
      Map.entry("netheritepickaxe", new String[]{"Netherite and diamond pickaxes.", "Netherite- und Diamant-Spitzhacken."}),
      Map.entry("netheriteshovel", new String[]{"Netherite and diamond shovels.", "Netherite- und Diamant-Schaufeln."}),
      Map.entry("mace", new String[]{"The mace in many looks.", "Die Mace in vielen Looks."}),
      Map.entry("trident", new String[]{"Tridents in other looks.", "Dreizacke in anderen Looks."}),
      Map.entry("bow", new String[]{"Bows and crossbows.", "Bögen und Armbrüste."}),
      Map.entry("windcharge", new String[]{"How the wind charges you throw look.", "Wie die Windkugeln aussehen, die du wirfst."}),
      Map.entry(
         "cobweb",
         new String[]{
            "Cobwebs you see better. In the texture settings there is also a colored frame for them.",
            "Spinnennetze, die du besser siehst. In den Textur-Einstellungen gibt es dazu noch einen farbigen Rahmen."
         }
      ),
      Map.entry(
         "blockbreak",
         new String[]{
            "The cracks when you break a block - in the settings even in your own color.",
            "Die Risse beim Abbauen eines Blocks - in den Einstellungen sogar in deiner eigenen Farbe."
         }
      ),
      Map.entry(
         "fire",
         new String[]{
            "How fire looks when you burn. With Low Fire it also gets smaller.",
            "Wie das Feuer aussieht, wenn du brennst. Mit Low Fire wird es zusätzlich kleiner."
         }
      ),
      Map.entry("netheritearmor", new String[]{"Armor: netherite, diamond and the other armors.", "Rüstung: Netherite, Diamant und die anderen Rüstungen."}),
      Map.entry("elytra", new String[]{"Elytra and firework rockets.", "Elytra und Feuerwerksraketen."}),
      Map.entry(
         "glint",
         new String[]{
            "The shine on enchanted things. Pick a glint, then its color right at the top, also rainbow. Blast Prot and Prot can have their own glint.",
            "Der Glanz auf verzauberten Sachen. Such dir einen Glint aus und wähl gleich oben seine Farbe, auch Regenbogen. Blast Prot und Prot können einen eigenen Glint haben."
         }
      ),
      Map.entry("shield", new String[]{"Shields in other looks.", "Schilde in anderen Looks."}),
      Map.entry("inventory", new String[]{"How your inventory window looks.", "Wie dein Inventar-Fenster aussieht."}),
      Map.entry(
         "gui",
         new String[]{
            "Minecraft's buttons and windows. With the GUI maker you build your own.",
            "Die Knöpfe und Fenster von Minecraft. Mit dem GUI-Maker baust du dir eigene."
         }
      ),
      Map.entry("hotbar", new String[]{"The bar at the bottom with your items.", "Die Leiste unten mit deinen Items."}),
      Map.entry("hearts", new String[]{"Your health hearts.", "Deine Lebens-Herzen."}),
      Map.entry("hunger", new String[]{"Your hunger bar.", "Deine Hungeranzeige."}),
      Map.entry(
         "crosshair",
         new String[]{
            "The crosshair in the middle of your screen. In the settings you can also color it.",
            "Das Fadenkreuz in der Mitte deines Bildschirms. In den Einstellungen kannst du es auch einfärben."
         }
      ),
      Map.entry("font", new String[]{"Another font for the whole game.", "Eine andere Schrift für das ganze Spiel."}),
      Map.entry(
         "sky",
         new String[]{
            "New skies for day and night. With your own pictures you can even make your own sky.",
            "Neue Himmel für Tag und Nacht. Mit eigenen Bildern machst du dir sogar deinen eigenen Himmel."
         }
      ),
      Map.entry("tnt", new String[]{"How TNT looks - as a block and when it is lit.", "Wie TNT aussieht - als Block und wenn es angezündet ist."}),
      Map.entry("lever", new String[]{"Levers in other looks.", "Hebel in anderen Looks."}),
      Map.entry(
         "ore",
         new String[]{"Textures: ores, particles, arrows, water and lava, and potions.", "Texturen: Erze, Partikel, Pfeile, Wasser und Lava und Tränke."}
      )
   );
   private static final List<TourScreen.Step> BASE = List.of(
      new TourScreen.Step(
         "styles",
         "window",
         "Hi, I'm Maxi!",
         "Hallo, ich bin Maxi!",
         "I'm your narrator and I'll show you the whole mod. Click Next to go on. You can skip the tour at any time, and with the voice button you can turn my voice off.",
         "Ich bin dein Erzähler und zeige dir die ganze Mod. Mit Weiter geht es los. Du kannst den Rundgang jederzeit überspringen, und mit dem Stimme-Knopf schaltest du meine Stimme aus."
      ),
      new TourScreen.Step(
         "styles",
         "dock",
         "The categories",
         "Die Kategorien",
         "Up here are all categories: crystals, obsidian, swords, totems, sky and many more. Click one and you see its styles. Right-click the bar to change it.",
         "Hier oben sind alle Kategorien: Crystals, Obsidian, Schwerter, Totems, Himmel und viele mehr. Klick auf eine, dann siehst du ihre Styles. Mit Rechtsklick auf die Leiste kannst du sie anpassen."
      ),
      new TourScreen.Step(
         "styles",
         "grid",
         "The styles",
         "Die Styles",
         "These are the styles of the category. Move the mouse over a card and the preview moves. One click picks the style, another click turns it off again.",
         "Das sind die Styles der Kategorie. Fahr mit der Maus über eine Karte, dann bewegt sich die Vorschau. Ein Klick wählt den Style, noch ein Klick schaltet ihn wieder aus."
      ),
      new TourScreen.Step(
         "styles",
         "title",
         "Switch category",
         "Kategorie wechseln",
         "Here you see which category is open. With the arrows or the arrow keys you jump to the next one.",
         "Hier steht, welche Kategorie gerade offen ist. Mit den Pfeilen oder den Pfeiltasten springst du zur nächsten."
      ),
      new TourScreen.Step(
         "styles",
         "search",
         "Search",
         "Suche",
         "You already know what you want? Type it here, for example pink or blue, and you find it in all categories at once.",
         "Du weißt schon, was du willst? Tipp es hier ein, zum Beispiel pink oder blau, und du findest es in allen Kategorien auf einmal."
      ),
      new TourScreen.Step(
         "styles",
         "favorites",
         "Favorites",
         "Favoriten",
         "With the star on a card you keep your favorite styles. Here you find all of them again.",
         "Mit dem Stern auf einer Karte merkst du dir deine Lieblings-Styles. Hier findest du sie alle wieder."
      ),
      new TourScreen.Step(
         "styles",
         "cosmetics",
         "Cosmetics",
         "Cosmetics",
         "This button opens hats, wings, capes, auras and pets. Let's have a look!",
         "Dieser Knopf öffnet Hüte, Flügel, Capes, Auras und Haustiere. Schauen wir mal rein!"
      ),
      new TourScreen.Step(
         "cosmetics",
         "window",
         "Dress up your character",
         "Zieh deinen Charakter an",
         "Here you pick what your character wears. Others who use the mod see your cosmetics too, players without it don't. At the top you can search and filter. You see pets best in third person with F5.",
         "Hier suchst du aus, was dein Charakter trägt. Andere mit der Mod sehen deine Cosmetics auch, Spieler ohne die Mod nicht. Oben kannst du suchen und filtern. Haustiere siehst du am besten mit F5 von hinten."
      ),
      new TourScreen.Step(
         "styles",
         "plus",
         "Settings and modules",
         "Einstellungen und Module",
         "The plus opens all settings and modules of the mod. Let's go in!",
         "Das Plus öffnet alle Einstellungen und Module der Mod. Gehen wir rein!"
      ),
      new TourScreen.Step(
         "hub",
         "hub",
         "All areas",
         "Alle Bereiche",
         "Everything is sorted into areas: PvP, gameplay, items, textures, cosmetics, sounds and the menu itself. At the start everything is off - switch on what you like. The most important things are at the top, the button below them shows the rest. At the top right you can search a setting. Right-click a module to open its settings.",
         "Alles ist in Bereiche sortiert: PvP, Gameplay, Items, Texturen, Cosmetics, Sounds und das Menü selbst. Am Anfang ist alles aus - mach an, was dir gefällt. Das Wichtigste steht oben, der Knopf darunter zeigt den Rest. Oben rechts kannst du nach einer Einstellung suchen. Rechtsklick auf ein Modul öffnet seine Einstellungen."
      ),
      new TourScreen.Step(
         "hub:PvP",
         "hub",
         "PvP",
         "PvP",
         "Everything for fighting: Clean PvP, hit color, hitbox color, kill effects, crit effects, totem pop and the shield status. The switch on a card turns it on or off.",
         "Alles für den Kampf: Clean PvP, Treffer-Farbe, Hitbox-Farbe, Kill-Effekte, Crit-Effekte, Totem Pop und der Schild-Status. Mit dem Schalter auf einer Karte machst du es an oder aus."
      ),
      new TourScreen.Step(
         "hub:Texture Settings",
         "hub",
         "Textures",
         "Texturen",
         "Here you set how things look: crystal glow, trim glow, glowing ores, block overlay, enchant glint and much more. You can also load your own texture packs or paint in the pixel editor.",
         "Hier stellst du ein, wie Dinge aussehen: Crystal-Leuchten, Trim-Leuchten, leuchtende Erze, Block-Overlay, Verzauberungs-Glint und vieles mehr. Du kannst hier auch eigene Texturepacks reinladen oder im Pixel-Editor selbst malen."
      ),
      new TourScreen.Step(
         "settings:glint",
         "window",
         "A setting up close",
         "Eine Einstellung von nahem",
         "This is what a settings page looks like. The question mark at the top right explains everything in simple words, and the preview shows you right away how it looks. Here, for example, you set how strong the glint on enchanted items is and which glint Blast Prot and Prot have.",
         "So sieht eine Einstellungsseite aus. Das Fragezeichen oben rechts erklärt alles in einfachen Worten, und die Vorschau zeigt dir sofort, wie es aussieht. Hier stellst du zum Beispiel ein, wie stark der Glint auf verzauberten Items ist und welchen Glint Blast Prot und Prot haben."
      ),
      new TourScreen.Step(
         "hub:Gameplay",
         "hub",
         "Gameplay",
         "Gameplay",
         "Fullbright, zoom, no fog and clear water, weather and time, northern lights, particles, colors and the swing animation.",
         "Fullbright, Zoom, kein Nebel und klares Wasser, Wetter und Uhrzeit, Polarlichter, Partikel, Farben und die Schlag-Animation."
      ),
      new TourScreen.Step(
         "hub:Items",
         "hub",
         "Items",
         "Items",
         "Make items in your hand bigger or smaller, move them, and let dropped items glow so you find them faster.",
         "Mach Items in der Hand größer oder kleiner, verschieb sie, und lass Items am Boden leuchten, damit du sie schneller findest."
      ),
      new TourScreen.Step(
         "hub:Cosmetics",
         "hub",
         "More cosmetics",
         "Mehr Cosmetics",
         "Here you fine-tune your cosmetics, set a cover cape and give yourself your own name.",
         "Hier stellst du deine Cosmetics genauer ein, wählst ein Cover-Cape und gibst dir einen eigenen Namen."
      ),
      new TourScreen.Step(
         "hub:Sounds",
         "hub",
         "Sounds",
         "Sounds",
         "Bass boost, your own kill sounds, and you can mute annoying Minecraft sounds.",
         "Bass Boost, eigene Kill-Sounds, und du kannst nervige Minecraft-Sounds stumm schalten."
      ),
      new TourScreen.Step(
         "hub:Minecraft GUI",
         "hub",
         "Minecraft screen",
         "Minecraft-Oberfläche",
         "A smooth hotbar, your own crosshair, the Spotify display, music and your skin in the pause menu, and the GUI maker.",
         "Eine weiche Hotbar, dein eigenes Crosshair, die Spotify-Anzeige, Musik und dein Skin im ESC-Menü und der GUI-Maker."
      ),
      new TourScreen.Step(
         "hub:Astra Menu",
         "hub",
         "The menu itself",
         "Das Menü selbst",
         "Make the mod your own: colors and background, menu design, profiles to save your settings, language, controls and the FPS check.",
         "Mach die Mod zu deiner: Farben und Hintergrund, Menü-Design, Profile zum Speichern deiner Einstellungen, Sprache, Steuerung und der FPS-Check."
      ),
      new TourScreen.Step(
         "styles",
         "done",
         "Done",
         "Fertig",
         "New styles load when you close the menu: with Done or Esc. In the game you open the menu with the key %KEY%.",
         "Neue Styles werden geladen, wenn du das Menü schließt: mit Fertig oder Esc. Im Spiel öffnest du das Menü mit der Taste %KEY%."
      ),
      new TourScreen.Step(
         "styles",
         "window",
         "That's it!",
         "Das war's!",
         "Now you know the whole mod. Have fun! You can start this tour again any time in the settings under Language.",
         "Jetzt kennst du die ganze Mod. Viel Spaß! Den Rundgang kannst du jederzeit wieder starten: in den Einstellungen unter Sprache."
      )
   );
   private static final int CATEGORIES_AFTER = 4;
   private static final List<TourScreen.Step> STEPS = buildSteps();
   private static final int CAT_FIRST = 4;
   private static final int CAT_END = catEnd();
   private static final float TYPE_SPEED = 55.0F;
   private static final boolean TEST = System.getProperty("astrax.devshot") != null;
   private static boolean voiceWarned;
   private final Screen parent;
   private final Map<String, Screen> unders = new HashMap<>();
   private final List<Screen> failed = new ArrayList<>();
   private final List<TourScreen.Hot> hots = new ArrayList<>();
   private Screen under;
   private int step;
   private long stepStart;
   private float scale = 1.0F;
   private int vw;
   private int vh;
   private float hx1;
   private float hy1;
   private float hx2;
   private float hy2;
   private boolean hasSpot;
   private int bx1;
   private int by1;
   private int bx2;
   private int by2;
   private static final String[] MAXI = new String[]{
      "......tt......",
      ".......s......",
      "....oooooo....",
      "...obbbbbbo...",
      "..obbbbbbbbo..",
      "..obffffffbo..",
      ".obffffffffbo.",
      ".obffffffffbo.",
      ".obffffffffbo.",
      ".obffffffffbo.",
      "..obffffffbo..",
      "..obbbbbbbbo..",
      "...obbbbbbo...",
      "....oooooo...."
   };

   private static List<TourScreen.Step> buildSteps() {
      List<TourScreen.Step> out = new ArrayList<>(BASE.subList(0, 4));
      out.add(
         new TourScreen.Step(
            "styles",
            "dock",
            "Every category",
            "Jede Kategorie",
            "Now I'll show you every category one by one and tell you what it changes. If you already know them, click Skip categories.",
            "Jetzt zeige ich dir jede Kategorie einzeln und sage dir, was sie verändert. Wenn du sie schon kennst, klick unten links auf Kategorien überspringen."
         )
      );

      for (StyleCatalog.Category c : StylesScreen.tourCategories()) {
         String[] name = StylesScreen.tourGroupName(c);
         String[] text = CATEGORY_TEXT.getOrDefault(c.id, new String[]{"All styles for " + name[0] + ".", "Alle Styles für " + name[1] + "."});
         out.add(new TourScreen.Step("styles:" + c.id, "page", name[0], name[1], text[0], text[1]));
      }

      out.addAll(BASE.subList(4, BASE.size()));
      return List.copyOf(out);
   }

   private static int catEnd() {
      int end = 4;

      while (end < STEPS.size() && (end == 4 || STEPS.get(end).window().startsWith("styles:"))) {
         end++;
      }

      return end;
   }

   private static int categoryNumber(int step) {
      return STEPS.get(step).window().startsWith("styles:") ? step - 4 : 0;
   }

   public TourScreen(Screen parent) {
      super(Component.literal("Astra - Tour"));
      this.parent = parent;
   }

   void pageForTest(int p) {
      this.show(p);
   }

   void finishTypingForTest() {
      this.stepStart = 0L;
   }

   static int stepsForTest() {
      return STEPS.size();
   }

   void skipForTest() {
      this.finish();
   }

   protected void init() {
      this.scale = ScaledScreen.menuScale(this.width, this.height);
      this.vw = (int)Math.ceil(this.width / this.scale);
      this.vh = (int)Math.ceil(this.height / this.scale);

      for (Screen s : this.unders.values()) {
         this.initUnder(s);
      }

      if (this.under == null) {
         this.show(this.step);
      }
   }

   private void initUnder(Screen s) {
      try {
         s.init(this.width, this.height);
      } catch (RuntimeException var3) {
         this.fail(s, var3);
      }
   }

   private void show(int i) {
      this.step = Math.max(0, Math.min(STEPS.size() - 1, i));
      TourScreen.Step s = STEPS.get(this.step);
      if (s.window().startsWith("styles:")) {
         this.unders.keySet().removeIf(k -> k.startsWith("styles:") && !k.equals(s.window()));
      }

      this.under = this.unders.computeIfAbsent(s.window(), this::makeUnder);
      this.stepStart = Util.getMillis();
      this.speak();
   }

   private Screen makeUnder(String key) {
      Screen s;
      try {
         if (key.equals("cosmetics")) {
            s = new CosmeticsScreen(null);
         } else if (key.startsWith("settings:")) {
            s = SettingsScreen.open(null, key.substring("settings:".length()), false);
         } else if (key.startsWith("styles:")) {
            s = new StylesScreen(null, categoryOf(key.substring("styles:".length())), "");
         } else {
            s = new StylesScreen(null, StyleCatalog.Category.CRYSTAL, "");
         }
      } catch (RuntimeException var4) {
         LoggerFactory.getLogger("Astra").warn("[Astra] Rundgang: Fenster {} nicht moeglich: {}", key, var4.toString());
         return null;
      }

      this.initUnder(s);
      if (s instanceof StylesScreen st) {
         if (key.equals("hub")) {
            st.openHubForTest();
         } else if (key.startsWith("hub:")) {
            st.openHubSectionForTest(key.substring("hub:".length()));
         }
      }

      return s;
   }

   private static StyleCatalog.Category categoryOf(String id) {
      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         if (c.id.equals(id)) {
            return c;
         }
      }

      return StyleCatalog.Category.CRYSTAL;
   }

   private void fail(Screen s, RuntimeException e) {
      if (!this.failed.contains(s)) {
         this.failed.add(s);
         LoggerFactory.getLogger("Astra").warn("[Astra] Rundgang: Fenster dahinter nicht zeichenbar: {}", e.toString());
      }
   }

   private boolean usable(Screen s) {
      return s != null && !this.failed.contains(s);
   }

   private Narrator narrator() {
      return this.minecraft == null ? null : ((GameNarratorAccessor)this.minecraft.getNarrator()).astra$narrator();
   }

   private void speak() {
      this.stopSpeaking();
      if (!TEST && this.minecraft != null && ModConfig.get().tourVoice) {
         try {
            Narrator n = this.narrator();
            if (n == null || !n.active()) {
               return;
            }

            TourScreen.Step s = STEPS.get(this.step);
            n.say(Lang.t(s.titleEn(), s.titleDe()) + ". " + this.text(s), true, this.minecraft.options.getFinalSoundSourceVolume(SoundSource.VOICE));
         } catch (LinkageError | RuntimeException var3) {
            if (!voiceWarned) {
               LoggerFactory.getLogger("Astra").warn("[Astra] Rundgang: Vorlesen nicht moeglich: {}", var3.toString());
            }

            voiceWarned = true;
         }
      }
   }

   private void stopSpeaking() {
      try {
         Narrator n = this.narrator();
         if (n != null && n.active()) {
            n.clear();
         }
      } catch (LinkageError | RuntimeException var2) {
      }
   }

   public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      if (this.usable(this.under)) {
         try {
            this.under.renderBackground(ctx, -10000, -10000, delta);
            return;
         } catch (RuntimeException var6) {
            this.fail(this.under, var6);
         }
      }

      super.renderBackground(ctx, mouseX, mouseY, delta);
   }

   public final void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      if (this.usable(this.under)) {
         try {
            this.under.render(ctx, -10000, -10000, delta);
         } catch (RuntimeException var6) {
            this.fail(this.under, var6);
         }
      }

      ctx.nextStratum();
      ctx.pose().pushMatrix();
      ctx.pose().scale(this.scale, this.scale);
      Theme.pushLab();
      StudioText.enter(this.scale);
      try {
         this.renderOverlay(ctx, (int)(mouseX / this.scale), (int)(mouseY / this.scale));
      } finally {
         StudioText.exit();
         Theme.popLab();
      }

      ctx.pose().popMatrix();
   }

   private int[] spot(TourScreen.Step s) {
      if (!this.usable(this.under)) {
         return null;
      } else if (this.under instanceof StylesScreen st) {
         return st.tourSpot(s.spot());
      } else {
         return this.under instanceof ScaledScreen sc ? sc.tourWindow() : null;
      }
   }

   private String text(TourScreen.Step s) {
      String t = Lang.t(s.textEn(), s.textDe());
      if (!t.contains("%KEY%")) {
         return t;
      } else {
         KeyMapping key = StudioClient.openMenuKey();
         return t.replace("%KEY%", key == null ? Lang.t("Right Shift", "Rechts-Shift") : key.getTranslatedKeyMessage().getString());
      }
   }

   private void renderOverlay(GuiGraphics ctx, int mx, int my) {
      this.hots.clear();
      long now = Util.getMillis();
      TourScreen.Step s = STEPS.get(this.step);
      int[] target = this.spot(s);
      if (target != null) {
         if (!this.hasSpot) {
            this.hx1 = target[0];
            this.hy1 = target[1];
            this.hx2 = target[2];
            this.hy2 = target[3];
            this.hasSpot = true;
         } else {
            float k = 0.2F;
            this.hx1 = this.hx1 + (target[0] - this.hx1) * k;
            this.hy1 = this.hy1 + (target[1] - this.hy1) * k;
            this.hx2 = this.hx2 + (target[2] - this.hx2) * k;
            this.hy2 = this.hy2 + (target[3] - this.hy2) * k;
         }
      }

      int dim = -1610612736;
      if (target == null) {
         ctx.fill(0, 0, this.vw, this.vh, dim);
      } else {
         int x1 = Math.round(this.hx1);
         int y1 = Math.round(this.hy1);
         int x2 = Math.round(this.hx2);
         int y2 = Math.round(this.hy2);
         ctx.fill(0, 0, this.vw, Math.max(0, y1), dim);
         ctx.fill(0, Math.min(this.vh, y2), this.vw, this.vh, dim);
         ctx.fill(0, y1, Math.max(0, x1), y2, dim);
         ctx.fill(Math.min(this.vw, x2), y1, this.vw, y2, dim);
         float pulse = 0.5F + 0.5F * (float)Math.sin(now / 280.0);
         int edge = Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, pulse);
         frame(ctx, x1 - 1, y1 - 1, x2 + 1, y2 + 1, edge);
         frame(ctx, x1 - 2, y1 - 2, x2 + 2, y2 + 2, Theme.withAlpha(edge, 0.55F));
         frame(ctx, x1 - 4, y1 - 4, x2 + 4, y2 + 4, Theme.withAlpha(edge, 0.18F + 0.2F * pulse));
      }

      int px = 4;
      int mascot = 14 * px;
      int bw = Math.min(380, this.vw - mascot - 30);
      String title = Lang.t(s.titleEn(), s.titleDe());
      String text = this.text(s);
      List<String> lines = this.wrap(text, bw - 24);
      int bh = 32 + lines.size() * 11 + 36;
      boolean top = false;
      if (target != null) {
         float below = this.vh - this.hy2;
         float above = this.hy1;
         if (below >= bh + 14) {
            top = false;
         } else if (above >= bh + 14) {
            top = true;
         } else {
            top = (this.hy1 + this.hy2) / 2.0F > this.vh / 2.0F && this.hy2 - this.hy1 < this.vh * 0.7F;
         }
      }

      int total = mascot + 10 + bw;
      this.bx1 = (this.vw - total) / 2 + mascot + 10;
      this.bx2 = this.bx1 + bw;
      this.by1 = top ? 10 : this.vh - bh - 10;
      this.by2 = this.by1 + bh;
      Theme.windowShadow(ctx, this.bx1, this.by1, this.bx2, this.by2);
      Theme.window(ctx, this.bx1, this.by1, this.bx2, this.by2, 26);
      int catNo = categoryNumber(this.step);
      String tag = catNo > 0 ? "MAXI  ·  " + Lang.t("CATEGORY ", "KATEGORIE ") + catNo + " / " + (CAT_END - 4 - 1) : "MAXI";
      Theme.smallText(ctx, this.font, tag, this.bx1 + 12, this.by1 + 5, Theme.ACCENT_SOFT, 0.6F, false);
      Theme.gradientText(ctx, this.font, title, this.bx1 + 12, this.by1 + 12, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String count = this.step + 1 + " / " + STEPS.size();
      Theme.smallText(ctx, this.font, count, this.bx2 - 12 - this.font.width(count) * 0.75F, this.by1 + 12, -10525067, 0.75F, false);
      int shown = (int)Math.min((float)text.length(), (float)(now - this.stepStart) * 55.0F / 1000.0F);
      int ty = this.by1 + 34;
      int left = shown;

      for (String line : lines) {
         if (left <= 0) {
            break;
         }

         String part = line.length() <= left ? line : line.substring(0, left);
         ctx.drawString(this.font, part, this.bx1 + 12, ty, -920842, false);
         left -= line.length() + 1;
         ty += 11;
      }

      boolean typing = shown < text.length();
      int py = this.by2 - 30;
      ctx.fill(this.bx1 + 10, py, this.bx2 - 10, py + 1, Theme.withAlpha(-1, 0.07F));
      ctx.fill(this.bx1 + 10, py, this.bx1 + 10 + Math.round((bw - 20) * (this.step + 1.0F) / STEPS.size()), py + 1, Theme.ACCENT_A);
      int fy = this.by2 - 22;
      boolean last = this.step == STEPS.size() - 1;
      String next = last ? Lang.t("Let's go!", "Los geht's!") : Lang.t("Next ›", "Weiter ›");
      int nextW = this.font.width(next) + 18;
      this.button(ctx, this.bx2 - 10 - nextW, fy, nextW, 16, next, true, mx, my, () -> {
         if (last) {
            this.finish();
         } else {
            this.show(this.step + 1);
         }
      });
      if (this.step > 0) {
         String back = Lang.t("‹ Back", "‹ Zurück");
         int backW = this.font.width(back) + 16;
         this.button(ctx, this.bx2 - 14 - nextW - backW, fy, backW, 16, back, false, mx, my, () -> this.show(this.step - 1));
      }

      int lx = this.bx1 + 10;
      if (this.step >= 4 && this.step < CAT_END) {
         String skip = Lang.t("Skip categories", "Kategorien überspringen");
         int skipW = this.font.width(skip) + 16;
         this.button(ctx, lx, fy, skipW, 16, skip, false, mx, my, () -> this.show(CAT_END));
         lx += skipW + 4;
      } else if (!last) {
         String skip = Lang.t("Skip", "Überspringen");
         int skipW = this.font.width(skip) + 16;
         this.button(ctx, lx, fy, skipW, 16, skip, false, mx, my, this::finish);
         lx += skipW + 4;
      }

      boolean voice = ModConfig.get().tourVoice;
      String voiceLabel = voice ? Lang.t("Voice: on", "Stimme: an") : Lang.t("Voice: off", "Stimme: aus");
      this.button(ctx, lx, fy, this.font.width(voiceLabel) + 16, 16, voiceLabel, false, mx, my, () -> {
         ModConfig c = ModConfig.get();
         c.tourVoice = !c.tourVoice;
         c.save();
         if (c.tourVoice) {
            this.speak();
         } else {
            this.stopSpeaking();
         }
      });
      float talkMs = voice && !TEST ? text.length() * 70.0F : text.length() * 1000.0F / 55.0F;
      boolean talking = typing || (float)(now - this.stepStart) < talkMs;
      int mxPos = this.bx1 - 10 - mascot;
      int myPos = this.by1 + Math.max(4, (bh - mascot) / 2) + Math.round((float)Math.sin(now / 420.0) * 2.5F);
      int look = 0;
      if (target != null) {
         float cx = (this.hx1 + this.hx2) / 2.0F;
         float cy = (this.hy1 + this.hy2) / 2.0F;
         float dx = cx - (mxPos + mascot / 2.0F);
         float dy = cy - (myPos + mascot / 2.0F);
         if (Math.abs(dx) > Math.abs(dy) * 0.6F) {
            look = dx > 0.0F ? 1 : -1;
         }
      }

      drawMaxi(ctx, mxPos, myPos, px, now, talking, look);
      int tipY = myPos + mascot / 2;

      for (int i = 0; i < 4; i++) {
         ctx.fill(this.bx1 - 4 + i, tipY - (3 - i), this.bx1 - 3 + i, tipY + (4 - i), Theme.withAlpha(Theme.CARD_EDGE, 0.9F));
      }
   }

   private static void frame(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      ctx.fill(x1, y1, x2, y1 + 1, color);
      ctx.fill(x1, y2 - 1, x2, y2, color);
      ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
      ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
   }

   private static void drawMaxi(GuiGraphics ctx, int x, int y, int p, long now, boolean talking, int look) {
      float pulse = 0.5F + 0.5F * (float)Math.sin(now / 250.0);
      int outline = -14543302;
      int face = -724737;
      int eye = -15003600;
      int cheek = -28744;
      int stem = -7565405;
      int tip = Theme.lerpColor(Theme.ACCENT_SOFT, -1, pulse);
      ctx.fill(x + 2 * p, y + 3 * p, x + 12 * p, y + 13 * p, Theme.withAlpha(Theme.ACCENT_A, 0.12F + 0.08F * pulse));

      for (int row = 0; row < MAXI.length; row++) {
         String r = MAXI[row];
         int body = Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, (float)row / (MAXI.length - 1));

         for (int col = 0; col < r.length(); col++) {
            int c = switch (r.charAt(col)) {
               case 'b' -> body;
               case 'f' -> face;
               case 'o' -> outline;
               case 's' -> stem;
               case 't' -> tip;
               default -> 0;
            };
            if (c != 0) {
               ctx.fill(x + col * p, y + row * p, x + (col + 1) * p, y + (row + 1) * p, c);
            }
         }
      }

      boolean blink = now % 3500L < 130L;

      for (int ex : new int[]{4, 9}) {
         int ex2 = ex + look;
         if (blink) {
            ctx.fill(x + ex2 * p, y + 7 * p + p / 2, x + (ex2 + 1) * p, y + 8 * p, eye);
         } else {
            ctx.fill(x + ex2 * p, y + 6 * p, x + (ex2 + 1) * p, y + 8 * p, eye);
         }
      }

      ctx.fill(x + 3 * p, y + 8 * p, x + 4 * p, y + 9 * p, cheek);
      ctx.fill(x + 10 * p, y + 8 * p, x + 11 * p, y + 9 * p, cheek);
      boolean open = talking && now / 140L % 2L == 0L;
      if (open) {
         ctx.fill(x + 6 * p, y + 9 * p, x + 8 * p, y + 10 * p + p / 2, eye);
         ctx.fill(x + 6 * p + p / 3, y + 10 * p, x + 8 * p - p / 3, y + 10 * p + p / 2, cheek);
      } else {
         ctx.fill(x + 6 * p, y + 9 * p + p / 2, x + 8 * p, y + 10 * p, eye);
      }
   }

   private List<String> wrap(String text, int width) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (this.font.width(test) > width && !line.isEmpty()) {
            out.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(test);
         }
      }

      if (!line.isEmpty()) {
         out.add(line.toString());
      }

      return out;
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean main, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      int bg = main ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.5F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, !main && !hover ? -6511697 : -1, false);
      this.hots.add(new TourScreen.Hot(x, y, x + w, y + h, action));
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return true;
      } else {
         double mx = click.x() / this.scale;
         double my = click.y() / this.scale;

         for (TourScreen.Hot h : this.hots) {
            if (mx >= h.x1() && mx < h.x2() && my >= h.y1() && my < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         if (mx >= this.bx1 && mx < this.bx2 && my >= this.by1 && my < this.by2) {
            this.stepStart = 0L;
         }

         return true;
      }
   }

   public boolean keyPressed(KeyEvent input) {
      if (input.isEscape()) {
         this.finish();
         return true;
      } else {
         int key = input.key();
         if (key == 262 || key == 257 || key == 32) {
            if (this.step == STEPS.size() - 1) {
               this.finish();
            } else {
               this.show(this.step + 1);
            }

            return true;
         } else if (key == 263) {
            this.show(this.step - 1);
            return true;
         } else {
            return true;
         }
      }
   }

   public void tick() {
      if (this.usable(this.under)) {
         try {
            this.under.tick();
         } catch (RuntimeException var2) {
            this.fail(this.under, var2);
         }
      }
   }

   public boolean isPauseScreen() {
      return this.parent == null || this.parent.isPauseScreen();
   }

   private void finish() {
      ModConfig c = ModConfig.get();
      c.tourDone = true;
      c.save();
      this.onClose();
   }

   public void onClose() {
      this.stopSpeaking();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      this.stopSpeaking();
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private record Step(String window, String spot, String titleEn, String titleDe, String textEn, String textDe) {
   }
}
