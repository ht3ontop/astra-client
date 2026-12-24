package com.astra.studio.ui;

import java.util.HashMap;
import java.util.Map;

public final class Help {
   private static final Map<String, Help.Text> TEXTS = new HashMap<>();

   private static void add(String id, String en, String de) {
      TEXTS.put(id, new Help.Text(en, de));
   }

   public static String[] text(String id) {
      return text(id, Lang.german());
   }

   public static String[] text(String id, boolean german) {
      Help.Text t = TEXTS.get(id);
      if (t == null && id.startsWith("sound_")) {
         t = TEXTS.get("sound");
      }

      return t == null ? new String[0] : (german ? t.de() : t.en()).split("\n");
   }

   public static boolean has(String id) {
      return text(id).length > 0;
   }

   private Help() {
   }

   static {
      add(
         "cleanpvp",
         "If you are stuck inside a block, you see through it instead of a black or textured screen.",
         "Wenn du in einem Block steckst, siehst du durch ihn durch statt eines schwarzen oder bunten Bildes."
      );
      add(
         "hitcolor",
         "How someone lights up when you hit them (Minecraft: red, only the skin).\nPick the color, who it applies to and how strong it is.",
         "Wie jemand aufleuchtet, wenn du ihn triffst (Minecraft: rot, nur die Haut).\nDu stellst Farbe, bei wem und wie stark ein."
      );
      add(
         "crystalglow",
         "The inside of end crystals glows in your color - easier to see in fights.",
         "Der Kern von End-Crystals leuchtet in deiner Farbe - in Kämpfen besser zu sehen."
      );
      add("trimglow", "Armor trims glow brightly, on players and in your inventory.", "Rüstungs-Trims leuchten hell, an Spielern und im Inventar.");
      add(
         "killstreak",
         "The more kills in a row, the more your crystals and fire glow. After you die, it is back to normal.",
         "Je mehr Kills hintereinander, desto mehr leuchten deine Crystals und dein Feuer. Nach deinem Tod ist alles wieder normal."
      );
      add(
         "killeffect",
         "When you kill someone, an effect plays where they died (e.g. lightning, particles).\nBelow: neon circles that spread out there. Only you see both.",
         "Wenn du jemanden killst, kommt dort ein Effekt (z. B. Blitz, Partikel).\nDarunter: Neon-Kreise, die sich dort ausbreiten. Beides siehst nur du."
      );
      add(
         "criteffect",
         "Your crits get your own particles and a short \"CRIT!\" text.\nOnly you see it.",
         "Deine Crits bekommen eigene Partikel und ein kurzes \"CRIT!\".\nNur du siehst es."
      );
      add(
         "hitbox",
         "Hitboxes (press F3 + B) get your color. Under \"Show hitboxes for\" you choose which ones you see, e.g. only players and no end crystals.",
         "Hitboxen (F3 + B drücken) bekommen deine Farbe. Unter \"Hitbox zeigen bei\" wählst du, welche du siehst, z. B. nur Spieler und keine End-Kristalle."
      );
      add(
         "cobwebframe",
         "Cobwebs get a frame in your color, so you see them better.",
         "Cobwebs bekommen einen Rahmen in deiner Farbe, damit du sie besser siehst."
      );
      add("nodeath", "Dead players don't fall over - they stay standing in red for a moment.", "Tote Spieler fallen nicht um - sie bleiben kurz rot stehen.");
      add(
         "deathghost",
         "A dead player turns into a glowing ghost that floats up and fades away. Only you see it.",
         "Ein toter Spieler wird zu einer leuchtenden Gestalt, die hochschwebt und verblasst. Nur du siehst das."
      );
      add("hidearmor", "You don't see your own armor on yourself (others still do).", "Du siehst deine eigene Rüstung nicht mehr an dir (andere schon).");
      add(
         "shieldstatus",
         "Your shield turns green when it's ready and red when an axe disabled it.",
         "Dein Schild wird grün, wenn es bereit ist, und rot, wenn eine Axt es gesperrt hat."
      );
      add(
         "autotext",
         "Press a key and a text you saved is written in the chat (e.g. \"gg\").\nYou choose the key and the texts.",
         "Drück eine Taste und ein gespeicherter Text kommt in den Chat (z. B. \"gg\").\nTaste und Texte stellst du selbst ein."
      );
      add(
         "swing",
         "How the item in your hand swings (first person). The hit itself stays the same.",
         "Wie das Item in deiner Hand schwingt (Ich-Sicht). Der Schlag selbst bleibt gleich."
      );
      add(
         "items3d",
         "Dropped items stand upright and always turn towards you, wherever you are, instead of spinning.",
         "Items am Boden stehen aufrecht und drehen sich immer zu dir, egal wo du bist, statt sich im Kreis zu drehen."
      );
      add("itemshadow", "Turns the shadow under dropped items on or off.", "Schaltet den Schatten unter Items am Boden an oder aus.");
      add(
         "itemsize",
         "Make single items in your hand bigger or smaller (e.g. a smaller totem).\nSearch the item, then move the slider.",
         "Einzelne Items in der Hand größer oder kleiner machen (z. B. kleineres Totem).\nItem suchen, dann Regler ziehen."
      );
      add(
         "grounditems",
         "Dropped items: change their size and let them glow (also through blocks), so you find them faster.",
         "Items am Boden: Größe ändern und leuchten lassen (auch durch Blöcke), damit du sie schneller findest."
      );
      add(
         "itempos",
         "Move everything in your hand left/right, up/down and closer/further.",
         "Alles in deiner Hand nach links/rechts, oben/unten und näher/weiter schieben."
      );
      add(
         "glint",
         "How strong the shine on enchanted items is (0 % = no shine) and its color. Every glint can have its own color (also rainbow or any color from the color wheel) or its original colors.\nBelow: armor and items with Blast Protection or Protection can get their own glint.",
         "Wie stark der Glanz auf verzauberten Items ist (0 % = kein Glanz) und seine Farbe. Jeder Glint kann seine eigene Farbe haben (auch Regenbogen oder jede Farbe aus dem Farbkreis) oder seine Original-Farben.\nDarunter: Rüstung und Items mit Blast Prot oder Prot können einen eigenen Glint bekommen."
      );
      add(
         "zoom",
         "Hold the zoom key to look closer, like with a spyglass. Scroll to zoom more or less.",
         "Zoom-Taste halten = näher ranschauen, wie mit einem Fernrohr. Mausrad = mehr oder weniger Zoom."
      );
      add(
         "hudmenu",
         "Turn single parts of the screen off (e.g. hotbar, hearts) and choose the loading screen. Chat: the same message several times in a row is shown once with ×2, ×3 ….\nLoading screen: \"Small\" keeps the game visible, \"Off\" shows nothing, \"Minecraft\" is the big one - which can get your own color or image.",
         "Einzelne Teile des Bildschirms ausschalten (z. B. Hotbar, Herzen) und den Ladebildschirm wählen. Chat: dieselbe Nachricht mehrmals hintereinander steht nur einmal da, mit ×2, ×3 ….\nLadebildschirm: \"Klein\" lässt das Spiel sichtbar, \"Aus\" zeigt gar nichts, \"Minecraft\" ist der große - der kann deine eigene Farbe oder dein Bild bekommen."
      );
      add("clearview", "No fog, and you can see clearly under water and in lava.", "Kein Nebel, und du siehst unter Wasser und in Lava klar.");
      add(
         "colors",
         "Change the colors of the whole game: hue, saturation, brightness and contrast.",
         "Die Farben vom ganzen Spiel ändern: Farbton, Sättigung, Helligkeit und Kontrast."
      );
      add("smoothhotbar", "The selection in your hotbar glides softly to the next slot.", "Die Auswahl in der Hotbar gleitet weich zum nächsten Platz.");
      add(
         "blockoverlay",
         "The frame around the block you look at gets your color and thickness.",
         "Der Rahmen um den Block, den du anschaust, bekommt deine Farbe und Dicke."
      );
      add(
         "antileak",
         "Ores look like stone - good when you stream or record, so nobody sees your ores.",
         "Erze sehen aus wie Stein - gut beim Streamen oder Aufnehmen, damit keiner deine Erze sieht."
      );
      add(
         "glowores",
         "The ore spots glow in dark caves. Choose how bright and which ores.",
         "Die Erz-Punkte leuchten in dunklen Höhlen. Du wählst, wie hell und welche Erze."
      );
      add(
         "deco",
         "Snow, relaxed rain, blossoms, leaves, hearts, stars or confetti falling in the Astra menu - plus your own pictures.",
         "Schnee, entspannter Regen, Blüten, Blätter, Herzen, Sterne oder Konfetti fallen im Astra-Menü - dazu eigene Bilder."
      );
      add(
         "design",
         "Choose how the Astra menu looks and sounds: corners, card color and size, glass effect and a little pop when you click.",
         "Stell ein, wie das Astra-Menü aussieht und klingt: Ecken, Kartenfarbe und -größe, Glas-Effekt und ein kleines Pop beim Klicken."
      );
      add("crosshair", "Size and color of your crosshair.", "Größe und Farbe von deinem Crosshair.");
      add("fullbright", "Everything is bright, even in caves and at night.", "Alles ist hell, auch in Höhlen und nachts.");
      add("world", "Turn rain off and choose a fixed time of day. Only you see it.", "Regen aus und eine feste Uhrzeit wählen. Nur du siehst das.");
      add("aurora", "Northern lights in the night sky, in any color.", "Polarlichter am Nachthimmel, in jeder Farbe.");
      add(
         "realsky",
         "A realistic sky with real clouds, sun and stars, by day and at night.\nUnder \"Own sun & moon\" you can use your own pictures - that works without the realistic sky too.",
         "Ein echter Himmel mit Wolken, Sonne und Sternen, bei Tag und in der Nacht.\nUnter \"Eigene Sonne & Mond\" nimmst du deine eigenen Bilder - das geht auch ohne den echten Himmel."
      );
      add(
         "skyoptions",
         "Choose a second sky for the night (it fades in at sunset), turn Minecraft's clouds off, and let big skies (like Elden Ring) load in full sharpness.",
         "Einen zweiten Himmel für die Nacht wählen (blendet beim Sonnenuntergang über), Minecrafts Wolken ausschalten und große Himmel (wie Elden Ring) in voller Schärfe laden."
      );
      add("ancient", "Ancient debris gets a color, so you find it faster.", "Ancient Debris bekommt eine Farbe, damit du es schneller findest.");
      add(
         "tiktok",
         "Shows your own text or your TikTok link above your name. Everyone with the mod sees it, you see it in F5. Insults and racism are censored (***).",
         "Zeigt deinen eigenen Text oder deinen TikTok-Link über deinem Namen. Alle mit der Mod sehen ihn, du selbst in F5. Beleidigungen und Rassismus werden zensiert (***)."
      );
      add(
         "badge",
         "The Astra sign in front of your name (in the tab list too) shows that you have the mod. It has the color of your role on Astra's Discord once you have connected it, before that the color of the standard role. Some roles (e.g. Media) may change the color. Size and font are up to you - everyone with the mod sees it that way.",
         "Das Astra-Zeichen vor deinem Namen (auch in der Tab-Liste) zeigt, dass du die Mod hast. Hast du dein Discord verbunden, hat es die Farbe deiner Rolle auf dem Discord von Astra, vorher die Farbe der Standard-Rolle. Manche Rollen (z. B. Media) dürfen die Farbe ändern. Größe und Schriftart suchst du dir aus - alle mit der Mod sehen es so."
      );
      add(
         "discord",
         "Connect your Discord with the mod. Your Astra sign then gets the color of your role on Astra's Discord (e.g. Media).",
         "Verbinde dein Discord mit der Mod. Dann bekommt dein Astra-Zeichen die Farbe deiner Rolle auf dem Discord von Astra (z. B. Media)."
      );
      add(
         "rolesign",
         "Your highest role on Astra's Discord (e.g. MEDIA or OWNER) stands above your name in its color. Only the server gives it out, so nobody can copy it with their own text. Turn it off or make it bigger or smaller.\nWith a role like VIP or Media there is also a red LIVE sign for when you stream.",
         "Deine höchste Rolle vom Discord von Astra (z. B. MEDIA oder OWNER) steht in ihrer Farbe über deinem Namen. Nur der Server vergibt es, darum kann es niemand mit dem eigenen Text nachmachen. Du kannst es ausmachen oder größer und kleiner stellen.\nMit einer Rolle wie VIP oder Media gibt es dazu ein rotes LIVE-Zeichen, wenn du streamst."
      );
      add(
         "emotes",
         "Wave, sit, cheer and more: press B in the game, point at an emote and click. Everyone with the mod sees it. With a role like VIP or Media you can also dance.\nYou can also roll a dice, flip a coin or play rock paper scissors: stand close together and both pick a hand within 10 seconds.",
         "Winken, sitzen, jubeln und mehr: Drück im Spiel B, zeig auf ein Emote und klick. Alle mit der Mod sehen es. Mit einer Rolle wie VIP oder Media kannst du auch tanzen.\nDu kannst auch würfeln, eine Münze werfen oder Schere, Stein, Papier spielen: Stellt euch nah zusammen und wählt beide innerhalb von 10 Sekunden eine Hand."
      );
      add(
         "creators",
         "Creators show the styles they play with. Click on \"Load\" and you have them too - your own come back with one click.\nWith a role like VIP or Media you can show your setup here.",
         "Creators zeigen die Styles, mit denen sie spielen. Klick auf \"Laden\" und du hast sie auch - deine eigenen holst du mit einem Klick zurück.\nMit einer Rolle wie VIP oder Media kannst du hier dein Setup zeigen."
      );
      add(
         "nick",
         "Change your name - only you see it (nametag, chat, tab list). Others still see your real name.",
         "Deinen Namen ändern - nur du siehst ihn (Nametag, Chat, Tab-Liste). Andere sehen weiter deinen echten Namen."
      );
      add(
         "spotify",
         "Shows the song that is playing (Spotify and others) on your screen, with lyrics if you want.",
         "Zeigt das Lied, das gerade läuft (Spotify und andere), auf deinem Bildschirm, wenn du willst mit Songtext."
      );
      add(
         "particles",
         "Turn single particles off (e.g. explosions, crit stars) - more FPS and a clearer view.",
         "Einzelne Partikel ausschalten (z. B. Explosionen, Crit-Sternchen) - mehr FPS und freie Sicht."
      );
      add(
         "totempop",
         "How big the totem animation is, how many particles come, and whether the totem in your hand moves with the camera right away.",
         "Wie groß die Totem-Animation ist, wie viele Partikel kommen und ob das Totem in der Hand sofort mit der Kamera mitgeht."
      );
      add(
         "lowfire",
         "Makes the fire on your screen smaller, so you see more when you burn.",
         "Macht das Feuer auf dem Bildschirm kleiner, damit du beim Brennen mehr siehst."
      );
      add(
         "sound",
         "Pick which sound plays for this kind of sound. Click a sound to choose it and hear it.\n★ marks your own sounds from the Sound-Maker.",
         "Wähl, welcher Sound bei dieser Art kommt. Klick auf einen Sound = auswählen und anhören.\n★ sind deine eigenen Sounds aus dem Sound-Maker."
      );
      add(
         "mutesounds",
         "Turns Minecraft's hit and hurt sounds off. Sounds you picked from the packs still play.",
         "Schaltet Minecrafts Schlag- und Aua-Sounds aus. Sounds, die du aus den Packs gewählt hast, kommen trotzdem."
      );
      add(
         "killsound",
         "A sound plays when you kill someone. Only you hear it.\nYou can also use your own sound (Sound-Maker).",
         "Ein Sound kommt, wenn du jemanden killst. Nur du hörst ihn.\nDu kannst auch deinen eigenen Sound nehmen (Sound-Maker)."
      );
      add(
         "bassboost",
         "Gives the sounds you choose more bass (e.g. hits and explosions).",
         "Gibt den Sounds, die du auswählst, mehr Bass (z. B. Schläge und Explosionen)."
      );
      add(
         "soundmakertile",
         "Make your own sounds from your own files and use them as kill sound or for hits, totems and more.",
         "Mach eigene Sounds aus deinen Dateien und benutze sie als Kill-Sound oder beim Schlagen, Totem und mehr."
      );
      add(
         "automatch",
         "Pick a crystal in the styles menu: anchor, fire and armor in the same color are suggested. One click = whole set.",
         "Wähl einen Crystal im Styles-Menü: Anchor, Feuer und Rüstung in derselben Farbe werden vorgeschlagen. Ein Klick = ganzes Set."
      );
      add(
         "fpsbooster",
         "One switch makes Minecraft itself faster: clouds off, fewer particles, simple leaves, and mobs behind walls are not drawn.\nSwitch it off and your old Minecraft settings come back.",
         "Ein Schalter macht Minecraft selbst schneller: Wolken aus, weniger Partikel, einfache Blätter, und Tiere hinter Wänden werden nicht gezeichnet.\nAusschalten, und deine alten Minecraft-Einstellungen kommen zurück."
      );
      add(
         "fpssaver",
         "One click turns off the things in this mod that cost FPS (sky, northern lights, glow …).\nYou choose what turns off; with a key you switch it fast.",
         "Ein Klick schaltet aus, was in der Mod FPS kostet (Himmel, Polarlichter, Leuchten …).\nWas aus geht, wählst du selbst; mit einer Taste schaltest du schnell um."
      );
      add(
         "fpscheck",
         "Shows on every card how heavy a style is for your FPS (green / yellow / red).",
         "Zeigt auf jeder Karte, wie schwer ein Style für deine FPS ist (grün / gelb / rot)."
      );
      add(
         "language",
         "Menu language: English or German. Here you can also start the tour with Maxi again, who shows you the whole mod.",
         "Sprache vom Menü: Englisch oder Deutsch. Hier kannst du auch den Rundgang mit Maxi nochmal starten, der dir die ganze Mod zeigt."
      );
      add(
         "controls", "Keys for the menu and zoom, click sounds and animations of the menu.", "Tasten für Menü und Zoom, Klick-Sounds und Animationen vom Menü."
      );
      add(
         "profiles",
         "Save all your styles in a profile and load them again with one click. \"Picture\" makes an image of all parts to post.",
         "Alle deine Styles in einem Profil speichern und mit einem Klick wieder laden. „Bild“ macht ein Bild mit allen Teilen zum Posten."
      );
      add(
         "share",
         "Use the same styles and settings in all your launchers (NoRisk, Modrinth …).",
         "Gleiche Styles und Einstellungen in allen deinen Launchern (NoRisk, Modrinth …)."
      );
      add(
         "background",
         "Your own image behind the menu, how dark it is, the window and the accent color.",
         "Dein eigenes Bild hinter dem Menü, wie dunkel es ist, das Fenster und die Akzentfarbe."
      );
      add("reset", "Puts styles or all settings back to normal.", "Setzt Styles oder alle Einstellungen wieder auf normal.");
      add(
         "skymaker",
         "1. Add up to 4 images (drag them in, click +, or copy an image and press Ctrl+V).\n2. Each image is a layer: choose when it shows (day, night, sunset …).\n3. \"Make it nice automatically\" sets everything up for you. Drag the image at the bottom left to move it.\n4. Save & put on - then it is in the Sky category.",
         "1. Bis zu 4 Bilder rein (reinziehen, auf + klicken oder ein Bild kopieren und Strg+V drücken).\n2. Jedes Bild ist eine Ebene: wähl, wann sie kommt (Tag, Nacht, Abendrot …).\n3. \"Automatisch schön machen\" stellt alles für dich ein. Das Bild unten links ziehen = verschieben.\n4. Speichern & an - dann steht er in der Himmel-Kategorie."
      );
      add(
         "soundmaker",
         "1. Drag a sound file (OGG or WAV) in, or click the box.\n2. Drag the edges in the wave to cut it. Click in the wave to listen.\n3. Volume, pitch and fading below. Then \"Use as\": kill sound, hits, totem …\nMP3 does not work - save it as WAV or OGG first.",
         "1. Eine Sounddatei (OGG oder WAV) reinziehen oder auf das Feld klicken.\n2. Ränder in der Welle ziehen = zuschneiden. In die Welle klicken = anhören.\n3. Darunter Lautstärke, Tonhöhe und Ein-/Ausblenden. Dann \"Benutzen als\": Kill-Sound, Schlagen, Totem …\nMP3 geht nicht - vorher als WAV oder OGG speichern."
      );
      add(
         "buttonmaker",
         "1. Pick a look on the left or make your own: shape, colors, frame, shine (GUI maker).\n2. The preview shows your buttons normal, under the mouse and greyed out.\n3. Save & put on - every button in Minecraft looks like that. You find it in the \"GUI & Buttons\" category.",
         "1. Links ein Aussehen wählen oder selbst bauen: Form, Farben, Rand, Glanz.\n2. Die Vorschau zeigt deine Knöpfe normal, unter der Maus und ausgegraut.\n3. Speichern & an - dann sehen alle Knöpfe in Minecraft so aus. Du findest ihn in der Kategorie \"GUI & Knöpfe\"."
      );
      add(
         "pausemusic",
         "Press Esc in a world: next to the buttons you see what is playing (Spotify, browser ...) with a big cover, time, buttons (back, pause, next, quieter, louder) and the lyrics line that is sung right now.\nWithout music it shows a short hint - or nothing, if you turn that on.",
         "Drück in einer Welt Esc: neben den Knöpfen siehst du, was gerade läuft (Spotify, Browser ...), mit großem Cover, Zeit, Knöpfen (zurück, Pause, weiter, leiser, lauter) und der Lyrics-Zeile, die gerade gesungen wird.\nOhne Musik steht dort ein kurzer Hinweis - oder nichts, wenn du das einschaltest."
      );
      add(
         "pausefigure",
         "Press Esc in a world: on the right there is only your skin - no background, no buttons. It turns slowly (mouse over it = it follows the mouse).\nIf you want, with the cosmetics you wear. If the music card is on the right, your skin is on the left.",
         "Drück in einer Welt Esc: rechts steht nur dein Skin - ohne Hintergrund, ohne Knöpfe. Er dreht sich langsam (Maus darüber = er folgt der Maus).\nWenn du willst, mit den Cosmetics, die du trägst. Ist die Musik-Karte rechts, steht dein Skin links."
      );
      add(
         "cosmeticsettings",
         "Everything around your cosmetics: on/off, each slot on its own, the cape blowing when you run, jump and fall (only backwards, or also to the side; hidden while you wear an elytra), wings flapping when you jump, your sword from the hotbar on your back (with a cape only if you want), and your companion (jumps for joy after a kill, falls asleep on the ground or on your shoulder when you do nothing).\nChoose the cosmetics themselves in the cosmetics window (also companions and tails). Kitten, puppy, duck, little fox, baby elephant and little hippo walk on the ground and go their own ways: they only move when you move (not when you just look around), follow you at their own pace, run after you after an ender pearl, sit down when you stand, swim in water and jump onto your shoulder while you fly. If you like, they sit on your shoulder all the time instead. Also walking: penguin (slides on its belly on snow and ice), bunny (hops), turtle and hedgehog (hide in the shell / curl up when you get hit), panda baby (eats bamboo, rolls) and baby dino (roars). The monkey swings around your shoulders, the squirrel dashes over head and shoulders, the sloth hangs upside down on your shoulder, the baby bat and the owl fly around you (the bat hangs on your shoulder at night, the owl lands there now and then). You also see them in first person when you look down or to the side (can be switched off). Each of these can be switched on or off: shaking off the water after swimming, running ahead while you sprint and sniffing at items that land near you. Fur colors (black, white, gray, dark brown, cream, ginger) here or in the cosmetics window. You can have two companions at once (in the cosmetics window: \"2nd companion\") and make each one bigger or smaller (settings button on its card). New: frog, raccoon, little octopus, koala (clings behind your shoulder); the baby dragon now flies around you. Capybara, axolotl, unicorn, little lion and red panda walk with you, the little shark swims through the air around you. Snowman (slowly melts into a puddle in the desert and other hot places, freezes again elsewhere) and reindeer (its red nose glows in the dark). You can give each companion a name that floats above it (settings button on its card); others with the mod see it too. Trail while walking: blossoms, sparks or snowflakes behind your feet.\nOnline: others who have Astra see your cosmetics (colors, height, size and companions included), the Astra sign in front of your name and your text above your head, and you see theirs. The number at the top left of this menu shows how many people are online with the mod right now - right-click it to see who. Your own picture capes and the Spotify cover cape stay with you. Login uses your Minecraft account, no password. Switch it off and nobody sees yours any more.",
         "Alles rund um deine Cosmetics: an/aus, jeder Platz einzeln, das Cape weht beim Laufen, Springen und Fallen (nur nach hinten oder auch zur Seite; weg, solange du eine Elytra trägst), Flügel schlagen beim Springen, dein Schwert aus der Hotbar hängt am Rücken (mit Cape nur, wenn du willst), und dein Begleiter (Freudensprung nach einem Kill, schläft auf dem Boden oder auf deiner Schulter ein, wenn du nichts machst).\nDie Cosmetics selbst (auch Begleiter und Schwänze) suchst du im Cosmetics-Fenster aus. Kätzchen, Welpe, Ente, Mini-Fuchs, Baby-Elefant und Mini-Nilpferd laufen auf dem Boden und gehen eigene Wege: sie bewegen sich nur, wenn du dich bewegst (nicht wenn du dich umschaust), folgen dir in eigenem Tempo, rennen dir nach einer Enderperle hinterher, setzen sich, wenn du stehst, schwimmen im Wasser und springen dir auf die Schulter, solange du fliegst. Wenn du willst, sitzen sie stattdessen immer auf deiner Schulter. Auch laufend: Pinguin (rutscht auf Schnee und Eis auf dem Bauch), Hase (hoppelt), Schildkröte und Igel (ziehen sich ein / rollen sich ein, wenn du getroffen wirst), Panda-Baby (kaut Bambus, kugelt) und Dino-Baby (brüllt). Der Affe turnt um deine Schultern, das Eichhörnchen flitzt über Kopf und Schultern, das Faultier hängt kopfüber an deiner Schulter, Fledermaus-Baby und Eule fliegen um dich herum (die Fledermaus hängt nachts an deiner Schulter, die Eule landet ab und zu dort). Auch in der Ich-Ansicht siehst du sie, wenn du nach unten oder zur Seite schaust (abschaltbar). Einzeln an/aus: nach dem Schwimmen abschütteln, beim Sprinten vorrennen und an Items schnüffeln, die neben dir landen. Fellfarben (schwarz, weiß, grau, dunkelbraun, creme, rotbraun) hier oder im Cosmetics-Fenster. Du kannst zwei Begleiter gleichzeitig haben (im Cosmetics-Fenster: „2. Begleiter“) und jeden größer oder kleiner machen (Einstellungs-Knopf auf seiner Karte). Neu: Frosch, Waschbär, Mini-Krake, Koala (klammert sich hinter deiner Schulter fest); der Mini-Drache fliegt jetzt um dich herum. Capybara, Axolotl, Einhorn, Mini-Löwe und Roter Panda laufen mit, der Mini-Hai schwimmt um dich herum durch die Luft. Schneemann (schmilzt in der Wüste und anderen heißen Gegenden langsam zur Pfütze und friert woanders wieder) und Rentier (seine rote Nase leuchtet im Dunkeln). Du kannst jedem Begleiter einen Namen geben, der über ihm schwebt (Einstellungs-Knopf auf seiner Karte), andere mit der Mod sehen ihn auch. Spur beim Laufen: Blüten, Funken oder Schneeflocken hinter deinen Füßen.\nOnline: andere, die Astra haben, sehen deine Cosmetics (mit Farben, Höhe, Größe und Begleitern), das Astra-Zeichen vor deinem Namen und deinen Text über dem Kopf, und du siehst ihre. Die Zahl oben links im Menü zeigt, wie viele gerade mit der Mod online sind - mit Rechtsklick siehst du, wer. Eigene Bild-Capes und das Spotify-Cover-Cape bleiben bei dir. Die Anmeldung läuft über dein Minecraft-Konto, ohne Passwort. Schaltest du es aus, sieht niemand mehr deine."
      );
      add(
         "pocketplayer",
         "A little player with any skin you like: type a player name (empty = your own skin). It hangs on your hand, sits on your head, holds on to your arm or sits on your shoulder - pick the place, the side and the size.\nMinecraft loads the skin itself, like for player heads. Others with the mod see it on you too.",
         "Ein kleiner Spieler mit dem Skin, den du willst: schreib einen Spielernamen (leer = dein eigener Skin). Er hängt an deiner Hand, sitzt auf deinem Kopf, hält sich an deinem Arm fest oder sitzt auf deiner Schulter - Platz, Seite und Größe stellst du ein.\nDen Skin lädt Minecraft selbst, wie bei Spielerköpfen. Andere mit der Mod sehen ihn auch an dir."
      );
      add(
         "covercape",
         "While music is playing, you wear the song's cover as a cape: the cover big at the top, the song name and artist below, behind it the cover blurred. It changes with every song.\nIn that time it replaces your back cosmetic - when the music stops (or pauses, if you want), your normal one is back. Only you see it.",
         "Solange Musik läuft, trägst du das Cover vom Lied als Cape: oben groß das Cover, darunter Liedname und Künstler, dahinter das Cover verschwommen. Er wechselt mit jedem Lied.\nIn der Zeit ersetzt er dein Rücken-Cosmetic - hört die Musik auf (oder ist Pause, wenn du willst), ist dein normales wieder da. Nur du siehst ihn."
      );
      add(
         "compare",
         "Two styles side by side, big. Flip through with the arrows and take the one you like better.",
         "Zwei Styles groß nebeneinander. Mit den Pfeilen durchblättern und den nehmen, der dir besser gefällt."
      );
   }

   private record Text(String en, String de) {
   }
}
