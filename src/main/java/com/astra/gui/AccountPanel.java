package com.astra.gui;

import com.astra.Accounts;
import com.astra.MenuTheme;
import com.astra.PhotoFill;
import com.astra.WornArmour;
import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

/** Account switcher, skin changer and cape changer. */
final class AccountPanel extends PanelBase {
   private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();
   static final Map<String, int[]> SIZES = new ConcurrentHashMap<>();
   private static final java.util.Set<String> LOADING = ConcurrentHashMap.newKeySet();

   /** Low Memory Mode: lets go of every picture (they load again when needed). Game thread. */
   public static void freeMemory() {
      var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
      TEXTURES.values().forEach(tm::release);
      TEXTURES.clear();
      LOADING.clear();
   }
   private static Accounts.Profile profile;
   private static UUID profileFor;
   private static String profileError;
   private static boolean loadingProfile;
   private static Accounts.DeviceCode login;
   private static String message = "";
   private static boolean good;
   private static boolean slim;
   private static float yaw = 0.5F;
   private boolean turning;
   private double lastX;
   private long lastTurn;

   AccountPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      if (!Accounts.current().equals(profileFor) && !loadingProfile) {
         this.reloadProfile();
      }
   }

   private void reloadProfile() {
      loadingProfile = true;
      profileFor = Accounts.current();
      profileError = null;
      Accounts.currentProfile().whenComplete((p, e) -> Minecraft.getInstance().execute(() -> {
         loadingProfile = false;
         if (e != null) {
            profile = null;
            Throwable t = e.getCause() != null ? e.getCause() : e;
            profileError = t.getMessage();
         } else {
            profile = p;
            if (p != null && p.skin() != null) {
               slim = "slim".equals(p.skin().variant());
            }
         }
      }));
   }

   private void say(String error, String done) {
      good = error == null;
      message = error == null ? done : error;
   }

   private static String reason(Throwable e) {
      Throwable t = e.getCause() != null ? e.getCause() : e;
      return t.getMessage() == null ? t.toString() : t.getMessage();
   }

   /** A picture from Mojang's texture server as a GUI texture (null while it downloads). */
   static Identifier texture(String url) {
      Identifier have = TEXTURES.get(url);
      if (have != null || !LOADING.add(url)) {
         return have;
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create(url.replace("http://", "https://"))).timeout(Duration.ofSeconds(20L)).build();
      com.astra.Stats.HTTP.sendAsync(req, BodyHandlers.ofByteArray()).thenAccept(r -> Minecraft.getInstance().execute(() -> {
         try {
            NativeImage img = NativeImage.read(r.body());
            Identifier id = Identifier.fromNamespaceAndPath("astra", "account/" + Integer.toHexString(url.hashCode()));
            SIZES.put(url, new int[]{img.getWidth(), img.getHeight()});
            Minecraft.getInstance().getTextureManager().register(id, Gui.dynamicTexture("account picture", img));
            TEXTURES.put(url, id);
         } catch (Exception e) {
            com.astra.AstraClient.LOGGER.info("Couldn't load {}: {}", url, e.toString());
         }
      }));
      return null;
   }

   // --- accounts ----------------------------------------------------------------------------------

   private void addAccount() {
      this.say(null, "Asking Microsoft for a code…");
      Accounts.startLogin().whenComplete((code, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            this.say(reason(e), "");
            return;
         }

         login = code;
         Minecraft.getInstance().keyboardHandler.setClipboard(code.userCode());
         Util.getPlatform().openUri(code.verificationUri());
         this.say(null, "Code copied — sign in in your browser, Astra waits for you");
         Accounts.finishLogin(code).whenComplete((acc, err) -> Minecraft.getInstance().execute(() -> {
            login = null;
            if (err != null) {
               this.say(reason(err), "");
            } else {
               this.say(null, "✔ Added " + acc.name + " — press Switch to play with it");
            }
         }));
      }));
   }

   private void switchTo(Accounts.Account a) {
      this.say(null, "Switching to " + a.name + "…");
      Accounts.switchTo(a).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         this.say(err, "✔ You're playing as " + a.name);
         if (err == null) {
            this.reloadProfile();
         }
      }));
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      // Builds without the account switcher: only your skin and cape here.
      if (!Accounts.switcherEnabled()) {
         this.drawSkin(ctx, mx, my, this.x, this.w);
         if (!message.isEmpty()) {
            this.text(ctx, this.fit(message, this.w), this.x, this.bottom - 10, good ? 0xFF7CE38B : 0xFFFF6B6B);
         }

         return;
      }

      int lw = Math.max(130, Math.min(190, this.w * 42 / 100));
      this.text(ctx, "Accounts", this.x, this.y, MenuTheme.subtext());
      int ly = this.y + 12;
      UUID now = Accounts.current();
      var launcher = Accounts.launcherUser();
      ly = this.row(ctx, mx, my, lw, ly, launcher.getName() + "  (launcher)", launcher.getProfileId().equals(now), () -> this.say(Accounts.switchToLauncher(), "✔ Back on your launcher account"), null);
      for (Accounts.Account a : Accounts.list()) {
         if (a.uuid.equals(launcher.getProfileId())) {
            continue;
         }

         if (ly + 22 > this.bottom - 44) {
            break;
         }

         ly = this.row(ctx, mx, my, lw, ly, a.name, a.uuid.equals(now), () -> this.switchTo(a), () -> {
            Accounts.remove(a.uuid);
            this.say(null, "Removed " + a.name + " from this PC");
         });
      }

      ly += 4;
      if (login != null) {
         roundBox(ctx, this.x, ly, lw, 40, 0x40000000);
         this.text(ctx, "Code: " + login.userCode(), this.x + 6, ly + 4, 0xFFFFD166);
         this.button(ctx, this.x + 4, ly + 20, lw / 2 - 6, 16, "Open link", mx, my, true, () -> Util.getPlatform().openUri(login.verificationUri()));
         this.button(ctx, this.x + lw / 2 + 2, ly + 20, lw / 2 - 6, 16, "Copy code", mx, my, false, () -> Minecraft.getInstance().keyboardHandler.setClipboard(login.userCode()));
      } else {
         this.button(ctx, this.x, ly, lw, 18, "+ Add Microsoft account", mx, my, true, this::addAccount);
      }

      this.drawSkin(ctx, mx, my, this.x + lw + 12, this.w - lw - 12);
      if (!message.isEmpty()) {
         this.text(ctx, this.fit(message, this.w), this.x, this.bottom - 10, good ? 0xFF7CE38B : 0xFFFF6B6B);
      }
   }

   private int row(GuiGraphics ctx, int mx, int my, int lw, int ly, String name, boolean active, Runnable switchTo, Runnable remove) {
      roundBox(ctx, this.x, ly, lw, 20, active ? AstraScreen.withAlpha(MenuTheme.accent(), 90) : MenuTheme.card());
      // A round initial instead of a head: the head would need each account's skin.
      int color = 0xFF000000 | name.hashCode() & 0x7F7F7F | 0x404040;
      roundBox(ctx, this.x + 3, ly + 3, 14, 14, color);
      String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
      this.textCentered(ctx, initial, this.x + 10 - this.font.width(initial) / 2, this.x + 10, ly + 6, 0xFFFFFFFF);
      int right = this.x + lw - 3;
      if (remove != null) {
         right -= 16;
         this.button(ctx, right, ly + 2, 16, 16, "✖", mx, my, false, remove);
         right -= 2;
      }

      if (active) {
         String a = "● playing";
         this.text(ctx, a, right - this.font.width(a) - 2, ly + 6, 0xFF7CE38B);
         right -= this.font.width(a) + 4;
      } else {
         int bw = this.buttonWidth("Switch");
         right -= bw;
         this.button(ctx, right, ly + 2, bw, 16, "Switch", mx, my, true, switchTo);
         right -= 2;
      }

      this.text(ctx, this.fit(name, right - this.x - 22), this.x + 21, ly + 6, MenuTheme.text());
      return ly + 22;
   }

   // --- skin and capes ----------------------------------------------------------------------------

   private void drawSkin(GuiGraphics ctx, int mx, int my, int rx, int rw) {
      roundBox(ctx, rx, this.y, rw, this.bottom - 14 - this.y, 0x30000000);
      String who = Minecraft.getInstance().getUser().getName();
      this.text(ctx, "Skin & cape of " + who, rx + 6, this.y + 4, MenuTheme.text());
      if (loadingProfile) {
         this.text(ctx, "Loading…", rx + 6, this.y + 20, MenuTheme.subtext());
         return;
      }

      if (profile == null) {
         int ly = this.y + 20;
         for (String line : this.wrap(profileError == null ? "No Minecraft profile" : profileError, rw - 12)) {
            this.text(ctx, line, rx + 6, ly, 0xFFFFB86B);
            ly += 11;
         }

         this.button(ctx, rx + 6, Math.max(this.y + 40, ly + 6), 60, 16, "Retry", mx, my, false, this::reloadProfile);
         return;
      }

      // Skin, front view.
      int k = Math.max(2, Math.min(4, (this.bottom - this.y - 80) / 32));
      int sx = rx + 10;
      int sy = this.y + 18;
      Identifier skin = profile.skin() == null ? null : texture(profile.skin().url());
      int[] size = profile.skin() == null ? null : SIZES.get(profile.skin().url());
      if (skin != null && size != null) {
         if (!this.turning && System.currentTimeMillis() - lastTurn > 3000L) {
            yaw += 0.01F; // slowly turns by itself until you grab it
         }

         Accounts.Cape worn = profile.capes().stream().filter(Accounts.Cape::active).findFirst().orElse(null);
         Identifier capeTex = worn == null ? null : texture(worn.url());
         int[] capeSize = worn == null ? null : SIZES.get(worn.url());
         drawSkin3D(ctx, skin, size[1] >= 64, slim, sx + 8 * k, sy + 32 * k, k, yaw, capeTex, capeSize);
         this.hit(sx - 4, sy - 4, 16 * k + 8, 32 * k + 8, () -> {
            this.turning = true;
            this.lastX = this.clickX;
         });
         this.textCentered(ctx, "drag to turn", sx + 8 * k - this.font.width("drag to turn") / 2, sx + 8 * k, sy + 32 * k + 2, 0xFF8A8FA8);
      } else {
         this.text(ctx, profile.skin() == null ? "Default skin" : "…", sx, sy + 10, MenuTheme.subtext());
      }

      int bx = sx + 16 * k + 10;
      int bw = Math.min(110, rx + rw - bx - 6);
      this.button(ctx, bx, sy, bw, 16, "Upload skin…", mx, my, true, () -> PhotoFill.choose("Choose a skin (64x64 png)", this::upload));
      this.button(ctx, bx, sy + 20, bw, 16, slim ? "Arms: Slim" : "Arms: Classic", mx, my, false, () -> slim = !slim);
      this.button(ctx, bx, sy + 40, bw, 16, "Reset to default", mx, my, false, () -> this.after(Accounts.resetSkin(), "✔ Skin reset"));
      // Capes.
      int cy = sy + 32 * k + 10;
      this.text(ctx, "Capes (" + profile.capes().size() + ")", rx + 6, cy, MenuTheme.subtext());
      cy += 12;
      int cw = 34;
      int ch = 50;
      int cx = rx + 6;
      boolean anyActive = profile.capes().stream().anyMatch(Accounts.Cape::active);
      this.capeCard(ctx, mx, my, cx, cy, cw, ch, null, !anyActive);
      cx += cw + 4;
      for (Accounts.Cape c : profile.capes()) {
         if (cx + cw > rx + rw - 4) {
            cx = rx + 6;
            cy += ch + 4;
            if (cy + ch > this.bottom - 16) {
               break;
            }
         }

         this.capeCard(ctx, mx, my, cx, cy, cw, ch, c, c.active());
         cx += cw + 4;
      }

      if (profile.capes().isEmpty()) {
         this.text(ctx, "This account owns no capes", rx + 6 + cw + 8, cy + 20, MenuTheme.subtext());
      }
   }

   private void capeCard(GuiGraphics ctx, int mx, int my, int x, int y, int w, int h, Accounts.Cape cape, boolean active) {
      boolean hover = over(mx, my, x, y, w, h);
      roundBox(ctx, x, y, w, h, hover ? MenuTheme.cardHover() : MenuTheme.card());
      outlineBox(ctx, x, y, w, h, active ? MenuTheme.accent() | 0xFF000000 : MenuTheme.edgeSoft());
      if (cape == null) {
         this.text(ctx, "✕", x + w / 2 - 3, y + h / 2 - 8, MenuTheme.subtext());
         this.textCentered(ctx, "none", x + (w - this.font.width("none")) / 2, x + (w) / 2.0F, y + h - 10, MenuTheme.subtext());
      } else {
         Identifier tex = texture(cape.url());
         int[] size = SIZES.get(cape.url());
         if (tex != null && size != null) {
            int s = size[0] / 64;
            Gui.region(ctx, tex, x + 7, y + 4, 20, 32, s, s, 10 * s, 16 * s, size[0], size[1]);
         }

         String n = this.fit(cape.alias(), w - 2);
         this.textCentered(ctx, n, x + (w - this.font.width(n)) / 2, x + (w) / 2.0F, y + h - 10, MenuTheme.text());
      }

      String id = cape == null ? null : cape.id();
      String name = cape == null ? "No cape" : cape.alias();
      this.hit(x, y, w, h, () -> this.after(Accounts.setCape(id), "✔ " + name + " — others see it after rejoining"));
   }

   /** The skin on a 3D player model (with the second layer), turned by `yaw`. */
   static void drawSkin3D(GuiGraphics ctx, Identifier tex, boolean modern, boolean slim, int feetX, int feetY, int k, float yaw, Identifier cape, int[] capeSize) {
      Box3D r = new Box3D(tex, 64, modern ? 64 : 32, 0.18F, yaw, k * 0.9F, feetX, feetY);
      int a = slim ? 3 : 4;
      // Head, body, right arm (-x), left arm (+x), right leg, left leg: x0, y0, z0, x1, y1, z1, u, v, w, h, d.
      r.box(null, -4, 24, -4, 4, 32, 4, 0, 0, 8, 8, 8);
      r.box(null, -4, 12, -2, 4, 24, 2, 16, 16, 8, 12, 4);
      r.box(null, -4 - a, 12, -2, -4, 24, 2, 40, 16, a, 12, 4);
      r.box(null, 4, 12, -2, 4 + a, 24, 2, modern ? 32 : 40, modern ? 48 : 16, a, 12, 4);
      r.box(null, -4, 0, -2, 0, 12, 2, 0, 16, 4, 12, 4);
      r.box(null, 0, 0, -2, 4, 12, 2, modern ? 16 : 0, modern ? 48 : 16, 4, 12, 4);
      float o = 0.5F;
      r.box(null, -4 - o, 24 - o, -4 - o, 4 + o, 32 + o, 4 + o, 32, 0, 8, 8, 8);
      if (modern) {
         float l = 0.25F;
         r.box(null, -4 - l, 12 - l, -2 - l, 4 + l, 24 + l, 2 + l, 16, 32, 8, 12, 4);
         r.box(null, -4 - a - l, 12 - l, -2 - l, -4 + l, 24 + l, 2 + l, 40, 32, a, 12, 4);
         r.box(null, 4 - l, 12 - l, -2 - l, 4 + a + l, 24 + l, 2 + l, 48, 48, a, 12, 4);
         r.box(null, -4 - l, -l, -2 - l, l, 12 + l, 2 + l, 0, 32, 4, 12, 4);
         r.box(null, -l, -l, -2 - l, 4 + l, 12 + l, 2 + l, 0, 48, 4, 12, 4);
      }

      // The worn cape behind the back, hanging slightly away from it (turned round like Minecraft's cape).
      if (cape != null && capeSize != null) {
         r.texture(cape, 64, 32);
         Matrix4f hang = new Matrix4f().translate(0.0F, 24.0F, -2.0F).rotateY((float)Math.PI).rotateX(-0.2F);
         r.box(hang, -5, -16, 0, 5, 0, 1, 0, 0, 10, 16, 1);
      }

      r.draw(ctx);
   }

   @Override
   boolean drag(double mx, double my) {
      if (!this.turning) {
         return false;
      }

      yaw += (float)(mx - this.lastX) * 0.03F;
      this.lastX = mx;
      lastTurn = System.currentTimeMillis();
      return true;
   }

   @Override
   void release() {
      if (this.turning) {
         this.turning = false;
         lastTurn = System.currentTimeMillis();
      }
   }

   private static void drawSkinFront(GuiGraphics ctx, Identifier tex, boolean modern, boolean slim, int x, int y, int k) {
      int th = modern ? 64 : 32;
      int arm = slim ? 3 : 4;
      // [u, v, w, h, screen x, screen y] in skin pixels; overlays drawn on top.
      int[][] parts = {
         {8, 8, 8, 8, 4, 0}, {20, 20, 8, 12, 4, 8}, {44, 20, arm, 12, 4 - arm, 8}, {4, 20, 4, 12, 4, 20},
         {modern ? 36 : 44, modern ? 52 : 20, arm, 12, 12, 8}, {modern ? 20 : 4, modern ? 52 : 20, 4, 12, 8, 20},
         {40, 8, 8, 8, 4, 0}
      };
      for (int[] p : parts) {
         Gui.region(ctx, tex, x + p[4] * k, y + p[5] * k, p[2] * k, p[3] * k, p[0], p[1], p[2], p[3], 64, th);
      }

      if (modern) {
         int[][] over = {{20, 36, 8, 12, 4, 8}, {44, 36, arm, 12, 4 - arm, 8}, {52, 52, arm, 12, 12, 8}, {4, 36, 4, 12, 4, 20}, {4, 52, 4, 12, 8, 20}};
         for (int[] p : over) {
            Gui.region(ctx, tex, x + p[4] * k, y + p[5] * k, p[2] * k, p[3] * k, p[0], p[1], p[2], p[3], 64, th);
         }
      }
   }

   private void upload(Path png) {
      this.say(null, "Uploading skin…");
      this.after(Accounts.uploadSkin(png, slim), "✔ New skin — others see it after rejoining");
   }

   private void after(java.util.concurrent.CompletableFuture<Accounts.Profile> f, String done) {
      f.whenComplete((p, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null) {
            this.say(reason(e), "");
         } else {
            this.say(null, done);
            if (p != null) {
               profile = p;
               if (p.skin() != null && done.toLowerCase(java.util.Locale.ROOT).contains("skin")) {
                  com.astra.OwnSkin.wear(p.skin().url(), "slim".equalsIgnoreCase(p.skin().variant()));
               }
            } else {
               this.reloadProfile();
            }
         }
      }));
   }

   @Override
   boolean files(List<Path> paths) {
      Path png = paths.stream().filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).findFirst().orElse(null);
      if (png == null) {
         return false;
      }

      this.upload(png);
      return true;
   }
}
