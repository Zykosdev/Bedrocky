package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZViaVersions extends ZForm {
   public static Screen bypass;
   private final Screen parent;
   private final Screen original;
   private final Supplier<Object> current;
   private final Consumer<Object> set;
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private final List<Object> groups = new ArrayList<>();
   private final List<Object> versions = new ArrayList<>();
   private String lastFilter = "";
   private final Map<Object, String[]> info = new HashMap<>();
   private Object favSettings;
   private Method isFav;
   private Method toggleFav;
   private static Method getSprite;
   private static Method blitSprite;
   private static Object pipe;
   private static boolean spriteLooked;
   private static Object autoIconCache;

   private ZViaVersions(Screen parent, Screen original, Supplier<Object> current, Consumer<Object> set) {
        super("ViaFabricPlus");
        this.parent = parent;
        this.original = original;
        this.current = current;
        this.set = set;
        try {
            Class<?> cat = Class.forName("com.viaversion.viafabricplus.screen.impl.protocol.ProtocolCategory");
            for (Object c : cat.getEnumConstants()) groups.add(c);
            Class<?> pv = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
            for (Object v : (List<?>) pv.getMethod("getReversedProtocols").invoke(null)) versions.add(v);
            Object auto = autoDetect();
            if (auto != null && !versions.contains(auto)) versions.add(0, auto);
        } catch (Throwable t) { System.out.println("[Orevista/Via] versions " + t); }
        tab = Math.max(0, indexOf("MODERN"));
        Object sel = selectedVersion();
        if (sel != null) { int g = groups.indexOf(groupOf(sel)); if (g >= 0) tab = g; }
    }

   /** ViaFabricPlus' main screen: the version used for every server. */
    public static ZViaVersions main(Screen parent, Screen original) { return new ZViaVersions(parent, original, null, null); }

   /** The version of one server (null = the one for every server). */
    public static ZViaVersions forServer(Screen parent, Screen original, Supplier<Object> current, Consumer<Object> set) {
        return new ZViaVersions(parent, original, current, set);
    }

   public static Screen replace(Screen var0) {
      if (var0 != null && var0 != bypass && ZOtherMods.viaButtons()) {
         String s = var0.getClass().getName();
         String s1 = "com.viaversion.viafabricplus.screen.impl.";

         try {
            if (s.equals(s1 + "SettingsScreen")) {
               return ZViaSettings.replace(var0);
            }

            if (s.equals(s1 + "serverlist.ServerListsScreen") || s.equals(s1 + "serverlist.BetaCraftServerListScreen")) {
               return ZViaServers.replace(var0, 0);
            }

            if (s.startsWith(s1 + "serverlist.ClassiCube")) {
               return ZViaServers.replace(var0, 1);
            }
         } catch (Throwable throwable1) {
            System.out.println("[Orevista/Via] replace " + throwable1);
            return null;
         }

         try {
            if (s.equals("com.viaversion.viafabricplus.screen.impl.ViaFabricPlusScreen")) {
               return main((Screen)field(var0, "prevScreen"), var0);
            }

            if (s.equals("com.viaversion.viafabricplus.screen.impl.PerServerVersionScreen")) {
               Consumer consumer = (Consumer)field(var0, "selectionConsumer");
               Supplier supplier = (Supplier)field(var0, "selectionSupplier");
               if (consumer != null && supplier != null) {
                  return forServer((Screen)field(var0, "prevScreen"), var0, supplier, consumer);
               }
            }
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Via] replace " + throwable);
         }

         return null;
      } else {
         return null;
      }
   }

   // ---------------- ViaFabricPlus data (reflection) ----------------

    private static Object field(Object o, String name) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {}
        return null;
    }

   private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        try {
            for (Method m : o.getClass().getMethods())
                if (m.getName().equals(name) && m.getParameterCount() == args.length) return m.invoke(o, args);
        } catch (Throwable t) { /* not there */ }
        return null;
    }

   private static Object staticCall(String cls, String name, Object... args) {
        try {
            for (Method m : Class.forName(cls).getMethods())
                if (m.getName().equals(name) && m.getParameterCount() == args.length) return m.invoke(null, args);
        } catch (Throwable t) { /* not there */ }
        return null;
    }

   private static Object autoDetect() {
        try { return Class.forName("com.viaversion.viafabricplus.api.protocoltranslator.ProtocolTranslation").getField("AUTO_DETECT_VERSION").get(null); }
        catch (Throwable t) { return null; }
    }

   private static Object api() { return staticCall("com.viaversion.viafabricplus.ViaFabricPlus", "api"); }

   private static Object settingsImpl() {
        return call(staticCall("com.viaversion.viafabricplus.ViaFabricPlusImpl", "impl"), "settings");
    }

   private int indexOf(String constant) {
        for (int i = 0; i < groups.size(); i++) if (String.valueOf(groups.get(i)).equals(constant)) return i;
        return -1;
    }

   private Object groupOf(Object v) {
        if (v == autoDetect()) return groups.isEmpty() ? null : groups.get(Math.max(0, indexOf("MODERN")));
        return staticCall("com.viaversion.viafabricplus.screen.impl.protocol.ProtocolCategory", "of", v);
    }

   private static String groupName(Object c) {
        return switch (String.valueOf(c)) {
            case "FAVORITES" -> L.t("Favorites");
            case "MODERN" -> L.t("Modern");
            case "LEGACY" -> L.t("Legacy");
            case "BETA" -> "Beta";
            case "ALPHA" -> "Alpha";
            case "CLASSIC" -> "Classic";
            case "APRIL_FOOLS" -> L.t("April Fools");
            default -> { Object t = call(c, "title"); yield t instanceof net.minecraft.network.chat.Component k ? k.getString() : String.valueOf(c); }
        };
    }

   private static String name(Object v) {
        if (v == autoDetect()) return L.t("Auto Detect");
        Object n = call(v, "getName");
        return n == null ? String.valueOf(v) : n.toString();
    }

   private static Object meta(Object v) {
        return staticCall("com.viaversion.viafabricplus.screen.impl.protocol.ProtocolVersionMetadata", "of", v);
    }

   /** The update's name ("Wilderness Bound") and release date, looked up once per version. */
    private String[] info(Object v) {
        return info.computeIfAbsent(v, k -> {
            if (k == autoDetect()) return new String[] { L.t("For 1.7 or newer servers"), "" };
            Object m = meta(k);
            Object t = call(m, "title"), d = call(m, "formattedReleaseDate");
            return new String[] { t instanceof net.minecraft.network.chat.Component c ? c.getString() : "", d instanceof net.minecraft.network.chat.Component c ? c.getString() : "" };
        });
    }

   private String subtitle(Object v) { return info(v)[0]; }

   private String date(Object v) { return info(v)[1]; }

   private boolean favLookup() {
        if (isFav != null) return true;
        favSettings = settingsImpl();
        if (favSettings == null) return false;
        for (Method m : favSettings.getClass().getMethods()) {
            if (m.getName().equals("isFavorite") && m.getParameterCount() == 1) isFav = m;
            if (m.getName().equals("toggleFavorite") && m.getParameterCount() == 1) toggleFav = m;
        }
        return isFav != null;
    }

   private boolean favorite(Object v) {
        try { return favLookup() && Boolean.TRUE.equals(isFav.invoke(favSettings, v)); } catch (Throwable t) { return false; }
    }

   private void toggleFavorite(Object v) {
        try { if (favLookup() && toggleFav != null) toggleFav.invoke(favSettings, v); } catch (Throwable t) { System.out.println("[Orevista/Via] favourite " + t); }
    }

   private Object selectedVersion() {
        if (current != null) { try { return current.get(); } catch (Throwable t) { return null; } }
        return call(api(), "targetVersion");
    }

   /** The main version can't change while you are connected to a server (same rule as ViaFabricPlus). */
    private boolean locked() {
        if (current != null) return false;
        try { return minecraft.getClass().getMethod("getConnection").invoke(minecraft) != null; } catch (Throwable t) { return false; }
    }

   private void pick(Object v) {
        if (locked()) { say(L.t("You can't change the version while on a server")); return; }
        try {
            if (current != null) { set.accept(v); back(); return; }
            Object a = api();
            for (Method m : a.getClass().getMethods())
                if (m.getName().equals("setTargetVersion") && m.getParameterCount() == 1) { m.invoke(a, v); break; }
            say(L.t("You now join servers with ") + name(v));
        } catch (Throwable t) { System.out.println("[Orevista/Via] pick " + t); }
    }

   private static void icon(GuiGraphicsExtractor g, Object v, int x, int y, int s) {
        try {
            if (!spriteLooked) {
                spriteLooked = true;
                pipe = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
                for (Method m : g.getClass().getMethods()) {
                    if (m.getName().equals("getSprite") && m.getParameterCount() == 1) getSprite = m;
                    if (m.getName().equals("blitSprite") && m.getParameterCount() == 6 && m.getParameterTypes()[1].getSimpleName().equals("TextureAtlasSprite")) blitSprite = m;
                }
            }
            if (getSprite == null || blitSprite == null) return;
            Object id = v == autoDetect() ? autoIcon() : staticCall("com.viaversion.viafabricplus.screen.impl.protocol.ProtocolVersionMetadata", "icon", v);
            if (id == null) return;
            Object sprite = getSprite.invoke(g, id);
            if (sprite != null) blitSprite.invoke(g, pipe, sprite, x, y, s, s);
        } catch (Throwable ignored) {}
    }

   private static Object autoIcon() {
        if (autoIconCache != null) return autoIconCache;
        try {
            java.lang.reflect.Field f = Class.forName("com.viaversion.viafabricplus.screen.impl.protocol.ProtocolSlot").getDeclaredField("AUTO_DETECT_ICON");
            f.setAccessible(true);
            autoIconCache = f.get(null);
        } catch (Throwable ignored) {}
        return autoIconCache;
    }

   // ---------------- screen ----------------

    @Override
    protected String title() {
        return current != null ? L.t("THIS SERVER'S VERSION") : L.t("VERSION FOR SERVERS");
    }

   @Override
    protected void back() {
        commit();
        minecraft.gui.setScreen(parent);
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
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
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search version…"));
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
      this.fit(var1, L.t("Minecraft Versions"), this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;

      for (int k2 = 0; k2 < this.groups.size(); k2++) {
         int l2 = k2;
         this.category(var1, j, k, groupName(this.groups.get(k2)), TogHover.IC_MGLOBE, TogHover.IC_MGLOBE_P, this.tab == k2 && this.filter.isBlank(), () -> {
            if (!this.search.value.isEmpty()) {
               this.search.value = "";
               this.filter = "";
            }

            if (this.tab != l2) {
               this.tab = l2;
               this.scroll = 0.0F;
            }
         });
         j += k;
      }

      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      this.fit(var1, "ViaFabricPlus", this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;
      this.category(
         var1,
         j,
         k,
         L.t("BetaCraft Servers"),
         TogHover.IC_MGLOBE,
         TogHover.IC_MGLOBE_P,
         false,
         () -> this.minecraft.gui.setScreen(new ZViaServers(this, 0))
      );
      j += k;
      this.category(
         var1,
         j,
         k,
         L.t("ClassiCube Servers"),
         TogHover.IC_MGLOBE,
         TogHover.IC_MGLOBE_P,
         false,
         () -> this.minecraft.gui.setScreen(new ZViaServers(this, 1))
      );
      j += k;
      this.category(
         var1, j, k, L.t("ViaFabricPlus Settings"), TogHover.IC_MGEAR, TogHover.IC_MGEAR_P, false, () -> this.minecraft.gui.setScreen(new ZViaSettings(this))
      );
      j += k;
      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        Object sel = selectedVersion();
        y += Math.round(sp * 0.8f);
        String head;
        List<Object> show = new ArrayList<>();
        if (!filter.isBlank()) {
            head = L.t("Results for \"") + filter + "\"";
            String f = norm(filter);
            for (Object v : versions) if (norm(name(v)).contains(f) || norm(subtitle(v)).contains(f)) show.add(v);
        } else {
            Object grp = tab < groups.size() ? groups.get(tab) : null;
            head = grp == null ? "" : groupName(grp);
            boolean favs = "FAVORITES".equals(String.valueOf(grp));
            for (Object v : versions) {
                if (v == autoDetect()) { if (!favs && "MODERN".equals(String.valueOf(grp))) show.add(v); continue; }
                if (favs ? favorite(v) : grp != null && grp.equals(groupOf(v))) show.add(v);
            }
        }
        y = heading(g, head, y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        if (current != null && filter.isBlank()) {
            // per server: go back to the version for every server
            boolean none = sel == null;
            Object main = call(api(), "targetVersion");
            y = row(g, y, null, L.t("Use the one for all servers"), main == null ? "" : L.t("Now: ") + name(main), "", none, false, () -> { set.accept(null); back(); });
        }
        if (locked()) { y += sp; y = desc(g, L.t("Leave the server to change the version."), y, cx1 - cx0); }
        for (Object v : show) {
            final Object vv = v;
            y = row(g, y, v, name(v), subtitle(v), date(v), v.equals(sel), v != autoDetect(), () -> pick(vv));
        }
        if (show.isEmpty()) {
            y += sp;
            y = desc(g, filter.isBlank() && "FAVORITES".equals(String.valueOf(tab < groups.size() ? groups.get(tab) : ""))
                ? L.t("You have no favorite versions yet. Press a version's star to add it here.")
                : L.t("No versions match your search."), y, cx1 - cx0);
        }
        return y + sp;
    }

   private int row(GuiGraphicsExtractor var1, int var2, Object var3, String var4, String var5, String var6, boolean var7, boolean var8, Runnable var9) {
      int i = Math.round(this.H * 0.105F);
      boolean flag = this.over(this.rightX, var2, this.W, var2 + i);
      if (var7) {
         var1.fill(this.rightX, var2, this.W, var2 + i, -12810969);
      } else if (flag) {
         var1.fill(this.rightX, var2, this.W, var2 + i, -10855588);
      }

      int j = Math.round(i * 0.56F);
      int k = this.cx0;
      int l = var2 + (i - j) / 2;
      if (var3 != null) {
         var1.fill(k - 1, l - 1, k + j + 1, l + j + 1, -14803426);
         var1.fill(k, l, k + j, l + j, -13553101);
         icon(var1, var3, k, l, j);
      } else {
         ZModIcons.drawIcon(var1, TogHover.IC_MGLOBE, TogHover.IC_MGLOBE_P, k, l, j);
      }

      int i1 = var8 ? Math.round(i * 0.7F) : 0;
      float f = k + j + this.W * 0.014F;
      float f1 = var6.isEmpty() ? 0.0F : this.font().width(var6) * ZText.crisp(this.ts) + this.W * 0.02F;
      float f2 = this.cx1 - i1 - f1 - f - this.W * 0.01F;
      this.fit(var1, var4, f, var2 + i * 0.36F, f2, this.ts, -1, false);
      if (!var5.isEmpty()) {
         this.fit(var1, var5, f, var2 + i * 0.68F, f2, this.ts, var7 ? -1640993 : -5197648, false);
      }

      if (!var6.isEmpty()) {
         this.text(var1, var6, this.cx1 - i1 - f1 + this.W * 0.01F, var2 + i / 2.0F, this.ts, var7 ? -1640993 : -3092012, false);
      }

      if (var7) {
         int j1 = Math.max(4, Math.round(i * 0.18F));
         int k1 = this.rightX + Math.round(this.W * 0.008F);
         int l1 = var2 + i / 2;

         for (int i2 = 0; i2 < j1; i2++) {
            var1.fill(k1 + i2, l1 + i2 / 2, k1 + i2 + 1, l1 + i2 / 2 + 2, -1);
         }
      }

      if (var8) {
         boolean flag1 = this.favorite(var3);
         int j2 = this.cx1 - i1;
         int k2 = var2 + (i - i1) / 2;
         boolean flag2 = this.over(j2, k2, this.cx1, k2 + i1);
         drawStar(var1, j2 + i1 / 2.0F, k2 + i1 / 2.0F, i1 * 0.36F, flag1 ? -670440 : (flag2 ? -3092012 : -7631987));
         this.hit(j2, k2, this.cx1, k2 + i1, () -> this.toggleFavorite(var3));
      }

      this.hit(this.rightX, var2, this.cx1 - i1, var2 + i, var9);
      var2 += i;
      this.sep(var1, var2);
      return var2 + this.sepH;
   }

   /** A five-pointed star filled scanline by scanline. */
    private static void drawStar(GuiGraphicsExtractor g, float cx, float cy, float r, int col) {
        float[] px = new float[10], py = new float[10];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            px[i] = cx + (float) Math.cos(a) * rr; py[i] = cy + (float) Math.sin(a) * rr;
        }
        int y0 = (int) Math.floor(cy - r), y1 = (int) Math.ceil(cy + r);
        for (int y = y0; y <= y1; y++) {
            float sy = y + 0.5f;
            List<Float> xs = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                int j = (i + 1) % 10;
                float ay = py[i], by = py[j];
                if ((ay <= sy && by > sy) || (by <= sy && ay > sy)) xs.add(px[i] + (sy - ay) / (by - ay) * (px[j] - px[i]));
            }
            xs.sort(Float::compare);
            for (int k = 0; k + 1 < xs.size(); k += 2) g.fill(Math.round(xs.get(k)), y, Math.round(xs.get(k + 1)), y + 1, col);
        }
    }
}
