package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

public class ZViaServers extends ZForm {
   public static final int BETACRAFT = 0;
   public static final int CLASSICUBE = 1;
   private final Screen parent;
   private int list;
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private final ZForm.Field user = new ZForm.Field("", 64, false, var0 -> {});
   private final ZForm.Field pass = new ZForm.Field("", 128, false, var0 -> {});
   private final ZForm.Field code = new ZForm.Field("", 16, false, var0 -> {});
   private String lastFilter = "";
   private static volatile List<Object> betaCraft;
   private static volatile List<Object> classiCube;
   private static volatile boolean bcLoading;
   private static volatile boolean ccLoading;
   private static volatile boolean ccNeedsCode;
   private static volatile boolean ccBusy;
   private static volatile String bcError;
   private static volatile String ccError;
   private static final Map<Object, ZBrUi.Tex> icons = new HashMap<>();
   private static final String[] BC_CATS = new String[]{"RELEASE", "BETA", "ALPHA", "INFDEV", "INDEV", "CLASSIC"};

   public ZViaServers(Screen parent, int which) {
        super("ViaFabricPlus");
        this.parent = parent;
        this.list = which;
        pass.secret = true;
        tab = 0;
    }

   /** Ours for ViaFabricPlus' server list / login screens, or null. */
    public static Screen replace(Screen s, int which) {
        try {
            Object prev = null;
            for (Class<?> k = s.getClass(); k != null; k = k.getSuperclass())
                try { java.lang.reflect.Field f = k.getDeclaredField("prevScreen"); f.setAccessible(true); prev = f.get(s); break; } catch (NoSuchFieldException ignored) {}
            if (prev == null) prev = net.minecraft.client.Minecraft.getInstance().gui.screen();   // came from here
            return new ZViaServers((Screen) prev, which);
        } catch (Throwable t) { return null; }
    }

   // ---------------- reflection helpers ----------------

    private static Object call(Object o, String name, Object... args) { return ZViaSettings.call(o, name, args); }

   private static Object staticCall(String cls, String name, Class<?>[] types, Object... args) {
        try { Method m = Class.forName(cls).getMethod(name, types); return m.invoke(null, args); }
        catch (Throwable t) { System.out.println("[Orevista/Via] " + name + " " + (t.getCause() != null ? t.getCause() : t)); return null; }
    }

   private static void onGame(Runnable var0) {
      Minecraft.getInstance().execute(var0);
   }

   private static void loadBetaCraft() {
        if (bcLoading) return;
        bcLoading = true; bcError = null;
        Consumer<Object> ok = l -> { List<Object> out = new ArrayList<>(); Object s = call(l, "servers"); if (s instanceof List<?> x) out.addAll(x); betaCraft = out; bcLoading = false; };
        Consumer<Throwable> fail = t -> { bcError = String.valueOf(t.getMessage()); bcLoading = false; };
        Object r = staticCall("de.florianreuth.classic4j.BetaCraftHandler", "requestServerList", new Class<?>[] { Consumer.class, Consumer.class }, ok, fail);
        if (r == null && betaCraft == null && bcError == null) { /* request started (void) */ }
    }

   private static String bcCategory(Object info) { return String.valueOf(call(info, "versionCategory")); }

   /** Joins through ViaFabricPlus' own BetaCraft row (it sets the version and connects). */
    private void joinBetaCraft(Object info) {
        try {
            Class<?> slot = Class.forName("com.viaversion.viafabricplus.screen.impl.serverlist.BetaCraftServerListScreen$ServerSlot");
            Object row = slot.getConstructor(info.getClass()).newInstance(info);
            Method m = slot.getMethod("mappedMouseClicked");
            m.invoke(row);
        } catch (Throwable t) { System.out.println("[Orevista/Via] betacraft join " + (t.getCause() != null ? t.getCause() : t)); say(L.t("Couldn't join the server")); }
    }

   /** BetaCraft sends each server's icon as PNG bytes. */
    private static ZBrUi.Tex icon(Object info) {
        synchronized (icons) {
            if (icons.containsKey(info)) return icons.get(info);
            ZBrUi.Tex t = null;
            try {
                Object o = call(info, "icon");
                if (o instanceof java.util.Optional<?> opt && opt.isPresent() && opt.get() instanceof byte[] b) {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
                    if (img != null) {
                        ZFriends.Tex up = ZFriends.upload(img, "via_server_" + icons.size());
                        t = new ZBrUi.Tex(up.id(), up.w(), up.h(), up.w(), up.h(), null);
                    }
                }
            } catch (Throwable ignored) {}
            icons.put(info, t);
            return t;
        }
    }

   // ---------------- ClassiCube ----------------

    private static boolean ccLoggedIn() {
        Object r = staticCall("com.viaversion.viafabricplus.features.global.ClassiCubeAccount", "authenticated", new Class<?>[0]);
        return Boolean.TRUE.equals(r);
    }

   private static Object ccAccount() {
        return staticCall("com.viaversion.viafabricplus.features.global.ClassiCubeAccount", "get", new Class<?>[0]);
    }

   private static void loadClassiCube() {
        if (ccLoading) return;
        Object acc = ccAccount();
        if (acc == null) return;
        ccLoading = true; ccError = null;
        try {
            Class<?> accC = Class.forName("de.florianreuth.classic4j.model.classicube.account.CCAccount");
            Consumer<Object> ok = l -> { List<Object> out = new ArrayList<>(); Object s = call(l, "servers"); if (s instanceof List<?> x) out.addAll(x); classiCube = out; ccLoading = false; };
            Consumer<Throwable> fail = t -> { ccError = String.valueOf(t.getMessage()); ccLoading = false; };
            Class.forName("de.florianreuth.classic4j.ClassiCubeHandler").getMethod("requestServerList", accC, Consumer.class, Consumer.class).invoke(null, acc, ok, fail);
        } catch (Throwable t) { ccError = String.valueOf(t); ccLoading = false; }
    }

   /** Logs in with ViaFabricPlus' account storage; ClassiCube may answer with "send the code from your e-mail". */
    private void ccLogin(String mfa) {
        if (ccBusy) return;
        try {
            Class<?> accC = Class.forName("de.florianreuth.classic4j.model.classicube.account.CCAccount");
            Class<?> store = Class.forName("com.viaversion.viafabricplus.features.global.ClassiCubeAccount");
            if (mfa == null) {
                if (user.value.isBlank() || pass.value.isEmpty()) { say(L.t("Type your ClassiCube name and password")); return; }
                store.getMethod("set", accC).invoke(null, accC.getConstructor(String.class, String.class).newInstance(user.value.trim(), pass.value));
            }
            Class<?> handlerC = Class.forName("de.florianreuth.classic4j.api.LoginProcessHandler");
            Object handler = java.lang.reflect.Proxy.newProxyInstance(handlerC.getClassLoader(), new Class<?>[] { handlerC }, (p, m, a) -> {
                switch (m.getName()) {
                    case "handleMfa" -> onGame(() -> { ccBusy = false; ccNeedsCode = true; code.value = ""; say(L.t("ClassiCube sent a code to your e-mail")); });
                    case "handleSuccessfulLogin" -> onGame(() -> { ccBusy = false; ccNeedsCode = false; pass.value = ""; classiCube = null; loadClassiCube(); });
                    case "handleException" -> onGame(() -> {
                        ccBusy = false;
                        try { store.getMethod("set", accC).invoke(null, (Object) null); } catch (Throwable ignored) {}
                        Throwable t = a != null && a.length > 0 && a[0] instanceof Throwable th ? th : null;
                        say(L.t("Couldn't sign in: ") + (t == null || t.getMessage() == null ? "?" : t.getMessage()));
                    });
                    case "hashCode" -> { return System.identityHashCode(p); }
                    case "equals" -> { return p == a[0]; }
                    case "toString" -> { return "OrevistaClassiCubeLogin"; }
                    default -> {}
                }
                return null;
            });
            ccBusy = true;
            store.getMethod("authenticate", String.class, handlerC).invoke(null, mfa, handler);
        } catch (Throwable t) {
            ccBusy = false;
            System.out.println("[Orevista/Via] classicube login " + (t.getCause() != null ? t.getCause() : t));
            say(L.t("Couldn't sign in"));
        }
    }

   private void ccLogout() {
        try {
            Class<?> accC = Class.forName("de.florianreuth.classic4j.model.classicube.account.CCAccount");
            Class.forName("com.viaversion.viafabricplus.features.global.ClassiCubeAccount").getMethod("set", accC).invoke(null, (Object) null);
        } catch (Throwable t) { System.out.println("[Orevista/Via] classicube logout " + t); }
        classiCube = null; ccNeedsCode = false;
    }

   private void joinClassiCube(Object info) {
        try {
            Class<?> slot = Class.forName("com.viaversion.viafabricplus.screen.impl.serverlist.ClassiCubeServerListScreen$ServerSlot");
            Object row = slot.getConstructor(info.getClass()).newInstance(info);
            slot.getMethod("mappedMouseClicked").invoke(row);
        } catch (Throwable t) { System.out.println("[Orevista/Via] classicube join " + (t.getCause() != null ? t.getCause() : t)); say(L.t("Couldn't join the server")); }
    }

   // ---------------- screen ----------------

    @Override protected String title() { return list == BETACRAFT ? "BETACRAFT" : "CLASSICUBE"; }

   @Override protected void back() { commit(); minecraft.gui.setScreen(parent); }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (focused != null && ZKeys.enter(e.key()) && list == CLASSICUBE && !ccLoggedIn()) {
            commit();
            ccLogin(ccNeedsCode ? code.value.trim() : null);
            return true;
        }
        if (e.key() == ZKeys.ESC && focused == null) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3 + Math.round(this.H * 0.012F) - Math.round(this.leftScroll);
      int k = Math.round(this.H * 0.07F);
      int l = Math.round(this.H * 0.048F);
      int i1 = Math.round(this.W * 0.012F);
      int j1 = this.leftW - 2 * i1;
      int k1 = Math.round(this.H * 0.07F);
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search server…"));
      int l1 = Math.round(k1 * 0.45F);
      int i2 = i1 + j1 - l1 - Math.round(this.W * 0.008F);
      int j2 = i + (k1 - l1) / 2;
      if (this.search.value.isEmpty()) {
         ZFriends.drawSearchGlyph(var1, i2, j2, l1);
      } else {
         ZFriends.drawCross(var1, i2 + l1 / 2, j2 + l1 / 2, l1);
         this.hit(i2 - 4, i, i1 + j1, i + k1, () -> {
            this.search.value = "";
            this.scroll = 0.0F;
         });
      }

      int j = i + k1 + Math.round(this.H * 0.012F);
      this.filter = this.search.value.trim();
      if (!this.filter.equals(this.lastFilter)) {
         this.lastFilter = this.filter;
         this.scroll = 0.0F;
      }

      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      this.fit(var1, L.t("Server Lists"), this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;
      this.category(var1, j, k, "BetaCraft", TogHover.IC_MGLOBE, TogHover.IC_MGLOBE_P, false, () -> {
         this.list = 0;
         this.scroll = 0.0F;
      });
      if (this.list == 0) {
         j += k;
         List listx = betaCraft;

         for (int k2 = 0; k2 < BC_CATS.length; k2++) {
            int l2 = k2;
            int i3 = 0;
            if (listx != null) {
               for (Object object : listx) {
                  if (bcCategory(object).equals(BC_CATS[k2])) {
                     i3++;
                  }
               }
            }

            if (listx == null || i3 != 0) {
               this.category(
                  var1,
                  j,
                  k,
                  "   " + bcName(BC_CATS[k2]) + (listx == null ? "" : " (" + i3 + ")"),
                  ZPlay.IC_WORLD,
                  ZPlay.IC_WORLD_P,
                  this.tab == k2 && this.filter.isBlank(),
                  () -> {
                     this.tab = l2;
                     this.scroll = 0.0F;
                     if (!this.search.value.isEmpty()) {
                        this.search.value = "";
                     }
                  }
               );
               j += k;
            }
         }
      } else {
         j += k;
      }

      this.category(var1, j, k, "ClassiCube", TogHover.IC_MGLOBE, TogHover.IC_MGLOBE_P, this.list == 1, () -> {
         this.list = 1;
         this.scroll = 0.0F;
      });
      j += k;
      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      j += l;
      this.category(var1, j, k, L.t("Refresh List"), TogHover.IC_REFRESH, TogHover.IC_REFRESH_P, false, () -> {
         if (this.list == 0) {
            betaCraft = null;
            loadBetaCraft();
         } else if (ccLoggedIn()) {
            classiCube = null;
            loadClassiCube();
         }
      });
      j += k;
      if (this.list == 1 && ccLoggedIn()) {
         this.category(var1, j, k, L.t("Sign Out of ClassiCube"), TogHover.IC_EXIT, TogHover.IC_EXIT_P, false, this::ccLogout);
         j += k;
      }

      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   private static String bcName(String c) {
        return switch (c) {
            case "RELEASE" -> L.t("Releases");
            case "BETA" -> "Beta";
            case "ALPHA" -> "Alpha";
            case "INFDEV" -> "Infdev";
            case "INDEV" -> "Indev";
            case "CLASSIC" -> "Classic";
            default -> c;
        };
    }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        y += Math.round(sp * 0.8f);
        return (list == BETACRAFT ? betaCraftPage(g, y) : classiCubePage(g, y)) + sp;
    }

   private int betaCraftPage(GuiGraphicsExtractor g, int y) {
        List<Object> all = betaCraft;
        if (all == null) {
            loadBetaCraft();
            y = heading(g, "BetaCraft", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH + sp;
            return desc(g, bcError != null ? L.t("Couldn't load the BetaCraft list: ") + bcError : L.t("Loading servers…"), y, cx1 - cx0);
        }
        if (filter.isBlank()) {
            // start on the first group that has servers
            boolean any = false;
            for (Object s : all) if (bcCategory(s).equals(BC_CATS[Math.min(tab, BC_CATS.length - 1)])) { any = true; break; }
            if (!any) for (int i = 0; i < BC_CATS.length; i++) { boolean has = false; for (Object s : all) if (bcCategory(s).equals(BC_CATS[i])) { has = true; break; } if (has) { tab = i; break; } }
        }
        String head = filter.isBlank() ? bcName(BC_CATS[Math.min(tab, BC_CATS.length - 1)]) : L.t("Results for \"") + filter + "\"";
        y = heading(g, "BetaCraft · " + head, y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        int shown = 0;
        String f = norm(filter);
        for (Object s : all) {
            if (filter.isBlank() ? !bcCategory(s).equals(BC_CATS[Math.min(tab, BC_CATS.length - 1)])
                    : !(norm(String.valueOf(call(s, "name"))).contains(f) || norm(String.valueOf(call(s, "gameVersion"))).contains(f))) continue;
            String name = String.valueOf(call(s, "name")), ver = String.valueOf(call(s, "gameVersion"));
            String addr = String.valueOf(call(s, "socket"));
            String players = call(s, "playerCount") + "/" + call(s, "playerLimit");
            boolean online = Boolean.TRUE.equals(call(s, "onlineMode"));
            y = row(g, y, icon(s), name, ver, ZServers.mask(addr), players, online ? L.t("Online Mode") : "", () -> joinBetaCraft(s));
            shown++;
        }
        if (shown == 0) { y += sp; y = desc(g, L.t("No servers match your search."), y, cx1 - cx0); }
        return y;
    }

   private int classiCubePage(GuiGraphicsExtractor g, int y) {
        if (!ccLoggedIn()) return ccLoginForm(g, y);
        List<Object> all = classiCube;
        Object acc = ccAccount();
        String who = acc == null ? "" : String.valueOf(call(acc, "username"));
        y = heading(g, "ClassiCube" + (who.isBlank() || who.equals("null") ? "" : " · " + who), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        if (all == null) {
            loadClassiCube();
            y += sp;
            return desc(g, ccError != null ? L.t("Couldn't load the ClassiCube list: ") + ccError : L.t("Loading servers…"), y, cx1 - cx0);
        }
        int shown = 0;
        String f = norm(filter);
        for (Object s : all) {
            String name = String.valueOf(call(s, "name"));
            if (!filter.isBlank() && !norm(name).contains(f)) continue;
            String software = String.valueOf(call(s, "software"));
            String country = String.valueOf(call(s, "countryCode"));
            String players = call(s, "players") + "/" + call(s, "maxPlayers");
            boolean featured = Boolean.TRUE.equals(call(s, "featured"));
            y = row(g, y, null, name, software, country.equals("null") ? "" : country, players, featured ? L.t("Featured") : "", () -> joinClassiCube(s));
            shown++;
        }
        if (shown == 0) { y += sp; y = desc(g, L.t("No servers match your search."), y, cx1 - cx0); }
        return y;
    }

   /** Bedrock style form: name + password, or the e-mail code when ClassiCube asks for it. */
    private int ccLoginForm(GuiGraphicsExtractor g, int y) {
        y = heading(g, L.t("Sign In to ClassiCube"), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH + sp;
        y = desc(g, L.t("To see the ClassiCube list you need your classicube.net account. ViaFabricPlus keeps it on your PC."), y, cx1 - cx0);
        y += sp;
        int fh = Math.round(H * 0.07f), bh = Math.round(H * 0.08f);
        if (ccNeedsCode) {
            y = label(g, L.t("Verification Code"), y, 0xFFFFFFFF);
            y += Math.round(sp * 0.4f);
            field(g, cx0, y, cx1 - cx0, fh, code, false, L.t("The code you got by e-mail"));
            y += fh + sp;
            button(g, cx0, y, cx1 - cx0, bh, ccBusy ? L.t("Checking…") : L.t("Confirm"), ccBusy ? 3 : 1, ccBusy ? null : () -> { commit(); ccLogin(code.value.trim()); });
            return y + bh + sp;
        }
        y = label(g, L.t("Name"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.4f);
        field(g, cx0, y, cx1 - cx0, fh, user, false, L.t("Your ClassiCube name"));
        y += fh + sp;
        y = label(g, L.t("Password"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.4f);
        field(g, cx0, y, cx1 - cx0, fh, pass, false, L.t("Your password"));
        y += fh + sp;
        button(g, cx0, y, cx1 - cx0, bh, ccBusy ? L.t("Signing in…") : L.t("Sign In"), ccBusy ? 3 : 1, ccBusy ? null : () -> { commit(); ccLogin(null); });
        return y + bh + sp;
    }

   private int row(GuiGraphicsExtractor var1, int var2, ZBrUi.Tex var3, String var4, String var5, String var6, String var7, String var8, Runnable var9) {
      int i = Math.round(this.H * 0.115F);
      boolean flag = this.over(this.rightX, var2, this.W, var2 + i);
      if (flag) {
         var1.fill(this.rightX, var2, this.W, var2 + i, -10855588);
      }

      int j = Math.round(i * 0.62F);
      int k = this.cx0;
      int l = var2 + (i - j) / 2;
      var1.fill(k - 1, l - 1, k + j + 1, l + j + 1, -14803426);
      if (var3 != null) {
         ZBrUi.part(var1, var3, k, l, j, j, 0.0F, 0.0F, var3.w(), var3.h());
      } else {
         var1.fill(k, l, k + j, l + j, -13553101);
         ZModIcons.drawIcon(var1, TogHover.IC_MGLOBE, TogHover.IC_MGLOBE_P, k + j * 0.15F, l + j * 0.15F, j * 0.7F);
      }

      float f = k + j + this.W * 0.014F;
      float f1 = this.font().width(var7) * ZText.crisp(this.ts) + this.W * 0.01F;
      float f2 = this.cx1 - f1 - f - this.W * 0.01F;
      this.fit(var1, var4, f, var2 + i * 0.3F, f2, this.ts, -1, false);
      this.fit(var1, var5 + (var6.isBlank() ? "" : "   " + var6), f, var2 + i * 0.68F, f2, this.ts, -5197648, false);
      this.text(var1, var7, this.cx1 - f1 + this.W * 0.01F, var2 + i * 0.3F, this.ts, -1, false);
      if (!var8.isBlank()) {
         float f3 = this.font().width(var8) * ZText.crisp(this.ts);
         this.text(var1, var8, this.cx1 - f3, var2 + i * 0.68F, this.ts, -9649335, false);
      }

      this.hit(this.rightX, var2, this.cx1, var2 + i, var9);
      var2 += i;
      this.sep(var1, var2);
      return var2 + this.sepH;
   }
}
