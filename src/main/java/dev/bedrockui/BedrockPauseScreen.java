package dev.bedrockui;

import dev.bedrockui.menu.L;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BedrockPauseScreen extends Screen {
   private static final Logger LOG = LoggerFactory.getLogger("bedrockui");
   private static final long ENTER_MS = 280L;
   private static final long EXIT_MS = 200L;
   private static final float SLIDE = 40.0F;
   private final PauseScreen vanilla;
   private final List<AbstractWidget> all = new ArrayList<>();
   private final List<AbstractWidget> sliding = new ArrayList<>();
   private final List<Integer> slidingBaseX = new ArrayList<>();
   private BedrockPauseScreen.Phase phase = BedrockPauseScreen.Phase.ENTER;
   private long phaseStart = System.currentTimeMillis();
   private Supplier<Screen> pendingTarget;
   private boolean switchNow;
   public boolean replayEnter;
   private float lookX;
   private float lookY;
   private float targetX;
   private float targetY;
   private boolean lookInit;
   private long lastFrame;
   private float animAlpha;
   private float animOffset;
   private int panelW;
   private Button resume;
   private StringWidget status;
   private StringWidget nameTag;
   private final List<AbstractWidget> iconWidgets = new ArrayList<>();
   private final List<Icons.Icon> iconShapes = new ArrayList<>();
   private int layoutShift;
   private static boolean loggedWidgets;
   private long skinEnter = System.currentTimeMillis();

   public BedrockPauseScreen(PauseScreen vanilla) {
      super(Component.translatable("menu.game"));
      this.vanilla = vanilla;
   }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   @Override
   protected void init() {
      this.all.clear();
      this.sliding.clear();
      this.slidingBaseX.clear();
      if (this.replayEnter || this.phase == BedrockPauseScreen.Phase.EXIT && this.pendingTarget == null) {
         this.replayEnter = false;
         this.startPhase(BedrockPauseScreen.Phase.ENTER);
      }

      this.panelW = (int)(this.width * 0.557F);
      int i = Math.min(Math.max((int)(this.width * 0.34F), 150), 240);
      int j = this.height >= 300 ? 24 : 20;
      int k = 4;
      int l = (this.panelW - i) / 2;
      int i1 = this.panelW + (this.width - this.panelW) / 2;
      boolean flag = FabricLoader.getInstance().isModLoaded("modmenu");
      List<AbstractWidget> list = this.vanillaWidgets();
      AbstractWidget abstractwidget = findVanilla(list, "multiplayeroptions", "sharetolan");
      IntegratedServer integratedserver = this.minecraft.getSingleplayerServer();
      boolean flag1 = integratedserver != null && !integratedserver.isPublished();
      int j1 = 3 + (abstractwidget != null ? 1 : 0);
      int k1 = 104 + j1 * (j + k) + 2 + 20;
      this.layoutShift = Math.max(0, Math.min(40, (this.height - k1 - 30) / 2));
      Component component = Component.literal(L.t("Game is paused"));
      int l1 = this.font.width(component);
      int i2 = 86 + this.layoutShift;
      this.status = new StringWidget(l + (i - l1) / 2, i2 + 2, l1, 10, component, this.font);
      this.add(this.status, true);
      int j2 = i2 + 14 + 4;
      this.resume = Button.builder(Component.literal(L.t("Back to Game")), b -> this.onClose()).bounds(l, j2, i, j).build();
      this.add(this.resume, true);
      j2 += j + k;
      this.add(Button.builder(Component.literal(L.t("Settings")), b -> this.go(() -> {
         boolean flag4 = true;
         return new OptionsScreen(this, this.minecraft.options);
      })).bounds(l, j2, i, j).build(), true);
      j2 += j + k;
      String s = null;
      if (abstractwidget != null) {
         place(abstractwidget, null, l, j2, i, j);
         this.add(abstractwidget, true);
         j2 += j + k;
      } else if (flag1) {
         s = "[bp] vanilla Multiplayer button not found (widgets=" + list.size() + ")";
      }

      String s1 = this.minecraft.isLocalServer() ? "Save & Quit" : "Desconectar";
      AbstractWidget abstractwidget1 = findVanilla(list, "returntomenu", "disconnect", "save & quit");
      if (abstractwidget1 == null) {
         abstractwidget1 = lowestWide(list);
         if (abstractwidget1 != null) {
            LOG.warn("Vanilla quit button found by position: {}", abstractwidget1.getMessage().getContents());
         }
      }

      if (abstractwidget1 != null) {
         place(abstractwidget1, s1, l, j2, i, j);
         this.add(abstractwidget1, true);
      } else {
         if (s == null) {
            s = "[bp] vanilla quit button not found (widgets=" + list.size() + ")";
         }

         this.add(Button.builder(Component.literal(s1), b -> this.saveAndQuit()).bounds(l, j2, i, j).build(), true);
      }

      j2 += j + k + 2;
      if (s != null) {
         Component component1 = Component.literal(s);
         this.add(new StringWidget(l, this.height - 14, this.font.width(component1), 10, component1, this.font), false);
      }

      int l3 = 20;
      boolean flag2 = BpConfig.showExtraButtons;
      AbstractWidget abstractwidget2 = findVanilla(list, "modmenu");
      boolean flag3 = abstractwidget2 != null || flag;
      int k2 = (flag2 ? 4 : 0) + (flag3 ? 1 : 0) + 1;
      int l2 = l + (i - (k2 * l3 + (k2 - 1) * k)) / 2;
      this.iconWidgets.clear();
      this.iconShapes.clear();
      if (flag2) {
         this.iconSlot(list, "reportbugs", l2, j2, () -> this.openLink("https://aka.ms/javabugs"), L.t("Report Bugs"), Icons.BUG);
         l2 += l3 + k;
         this.iconSlot(list, "sendfeedback", l2, j2, () -> this.openLink("https://aka.ms/javafeedback"), L.t("Send Feedback"), Icons.FEEDBACK);
         l2 += l3 + k;
         this.iconSlot(list, "playerreporting", l2, j2, () -> this.go(() -> ScreenFactory.social(this)), L.t("Report Player"), Icons.REPORT);
         l2 += l3 + k;
         this.iconSlot(list, "friends", l2, j2, () -> this.go(() -> ScreenFactory.social(this)), L.t("Friends"), Icons.FRIENDS);
         l2 += l3 + k;
      }

      if (abstractwidget2 != null) {
         abstractwidget2.setX(l2);
         abstractwidget2.setY(j2);
         this.add(abstractwidget2, true);
         l2 += l3 + k;
      } else if (flag) {
         Button button = Button.builder(Component.literal("M"), b -> this.go(() -> modsScreen(this))).bounds(l2, j2, l3, l3).build();
         button.setTooltip(Tooltip.create(Component.literal("Mods")));
         this.add(button, true);
         l2 += l3 + k;
      }

      Button button1 = CommonButtons.accessibility(20, b -> this.go(() -> new AccessibilityOptionsScreen(this, this.minecraft.options)), true);
      button1.setTooltip(Tooltip.create(Component.literal(L.t("Accessibility"))));
      button1.setX(l2);
      button1.setY(j2);
      this.add(button1, true);
      Component component2 = Component.literal(this.minecraft.getUser().getName());
      int i3 = this.font.width(component2);
      if (BpConfig.skinDisplay) {
         this.nameTag = new StringWidget(i1 - i3 / 2, (int)(this.height * 0.17F), i3, 12, component2, this.font);
         this.add(this.nameTag, false);
      }

      int j3 = Math.max(60, Math.min(110, this.width - this.panelW - 16));
      int k3 = Math.min((int)(this.height * 0.77F), this.height - 28);
      AbstractWidget abstractwidget3 = findVanilla(list, "gui.stats", "literal{statistics}");
      if (abstractwidget3 != null) {
         place(abstractwidget3, L.t("Statistics"), i1 - j3 / 2, k3, j3, 20);
         this.add(abstractwidget3, false);
      } else {
         this.add(
            Button.builder(Component.literal(L.t("Statistics")), b -> this.go(() -> ScreenFactory.stats(this))).bounds(i1 - j3 / 2, k3, j3, 20).build(), false
         );
      }

      this.updateAnimation();
   }

   private void add(AbstractWidget w, boolean slide) {
      this.addRenderableWidget(w);
      this.all.add(w);
      if (slide) {
         this.sliding.add(w);
         this.slidingBaseX.add(w.getX());
      }
   }

   private void iconSlot(List<AbstractWidget> vw, String key, int x, int y, Runnable action, String tip, Icons.Icon fallback) {
      AbstractWidget abstractwidget = findVanilla(vw, key);
      if (abstractwidget != null) {
         abstractwidget.setX(x);
         abstractwidget.setY(y);
         this.add(abstractwidget, true);
      } else {
         this.addIcon(Button.builder(Component.literal(""), b -> action.run()).bounds(x, y, 20, 20).build(), tip, fallback);
      }
   }

   private static boolean press(AbstractWidget w) {
      if (w == null) {
         return false;
      } else {
         for (Method method : w.getClass().getMethods()) {
            if (method.getName().equals("onPress")) {
               Class<?>[] oclass = method.getParameterTypes();

               try {
                  if (oclass.length == 0) {
                     method.invoke(w);
                     return true;
                  }

                  if (oclass.length == 1 && !oclass[0].isPrimitive()) {
                     method.invoke(w, (Object)null);
                     return true;
                  }
               } catch (Throwable throwable) {
                  LOG.warn("press failed: {}", throwable.toString());
               }
            }
         }

         return false;
      }
   }

   private List<AbstractWidget> vanillaWidgets() {
      List<AbstractWidget> list = new ArrayList<>();

      try {
         if (this.vanilla.children().isEmpty()) {
            BedrockUiClient.suppressFallback = true;

            try {
               this.initVanilla();
            } finally {
               BedrockUiClient.suppressFallback = false;
            }
         }

         for (Object object : this.vanilla.children()) {
            if (object instanceof AbstractWidget abstractwidget) {
               list.add(abstractwidget);
               if (!loggedWidgets) {
                  LOG.info(
                     "vanilla widget: {} '{}' {}x{}",
                     abstractwidget.getClass().getSimpleName(),
                     abstractwidget.getMessage().getContents(),
                     abstractwidget.getWidth(),
                     abstractwidget.getHeight()
                  );
               }
            }
         }

         loggedWidgets = true;
      } catch (Throwable throwable) {
         LOG.error("Failed to read the vanilla buttons", throwable);
      }

      return list;
   }

   private void initVanilla() throws Exception {
      for (Method method : Screen.class.getMethods()) {
         if (method.getName().equals("init")) {
            Class<?>[] oclass = method.getParameterTypes();
            if (oclass.length == 3 && oclass[0].isInstance(this.minecraft) && oclass[1] == int.class && oclass[2] == int.class) {
               method.invoke(this.vanilla, this.minecraft, this.width, this.height);
               return;
            }

            if (oclass.length == 2 && oclass[0] == int.class && oclass[1] == int.class) {
               method.invoke(this.vanilla, this.width, this.height);
               return;
            }
         }
      }

      throw new NoSuchMethodException("Screen.init");
   }

   private static AbstractWidget findVanilla(List<AbstractWidget> list, String... keys) {
      for (AbstractWidget abstractwidget : list) {
         String s = String.valueOf(abstractwidget.getMessage().getContents()).toLowerCase();

         for (String s1 : keys) {
            if (s.contains(s1.toLowerCase())) {
               return abstractwidget;
            }
         }
      }

      return null;
   }

   private static AbstractWidget lowestWide(List<AbstractWidget> list) {
      AbstractWidget abstractwidget = null;

      for (AbstractWidget abstractwidget1 : list) {
         if (abstractwidget1 instanceof Button
            && abstractwidget1.getWidth() >= 150
            && (abstractwidget == null || abstractwidget1.getY() >= abstractwidget.getY())) {
            abstractwidget = abstractwidget1;
         }
      }

      return abstractwidget;
   }

   private static void place(AbstractWidget w, String label, int x, int y, int width, int height) {
      if (label != null) {
         w.setMessage(Component.literal(label));
      }

      w.setX(x);
      w.setY(y);
      resize(w, width, height);
   }

   private static void resize(AbstractWidget w, int width, int height) {
      try {
         w.setWidth(width);
      } catch (Throwable throwable1) {
         setIntField(w, "width", width);
      }

      try {
         Method method = AbstractWidget.class.getMethod("setHeight", int.class);
         method.invoke(w, height);
      } catch (Throwable throwable) {
         setIntField(w, "height", height);
      }
   }

   private static void setIntField(Object o, String name, int value) {
      try {
         for (Class<?> oclass = o.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
            try {
               Field field = oclass.getDeclaredField(name);
               field.setAccessible(true);
               field.setInt(o, value);
               return;
            } catch (NoSuchFieldException nosuchfieldexception) {
            }
         }
      } catch (Throwable throwable) {
         LOG.warn("Failed to set {}: {}", name, throwable.toString());
      }
   }

   private void addIcon(Button b, String tip, Icons.Icon shape) {
      b.setTooltip(Tooltip.create(Component.literal(tip)));
      this.add(b, true);
      this.iconWidgets.add(b);
      this.iconShapes.add(shape);
   }

   private static void drawIcon(GuiGraphicsExtractor g, AbstractWidget w, Icons.Icon icon, int alpha) {
      int i = w.getX() + (w.getWidth() - icon.w()) / 2;
      int j = w.getY() + (w.getHeight() - icon.h()) / 2;
      int[] aint = icon.r();

      for (int k = 0; k + 4 < aint.length; k += 5) {
         int l = aint[k + 4];
         int i1 = (l >>> 24) * alpha / 255;
         fillA(g, i + aint[k], j + aint[k + 1], i + aint[k] + aint[k + 2], j + aint[k + 1] + aint[k + 3], i1, l & 16777215);
      }
   }

   private void openLink(String url) {
      try {
         Class<?> oclass = Class.forName("net.minecraft.client.gui.screens.ConfirmLinkScreen");

         for (Method method : oclass.getMethods()) {
            Class<?>[] oclass1 = method.getParameterTypes();
            if (Modifier.isStatic(method.getModifiers())
               && method.getName().equals("confirmLinkNow")
               && oclass1.length == 2
               && oclass1[0] == Screen.class
               && oclass1[1] == String.class) {
               method.invoke(null, this, url);
               return;
            }
         }

         throw new NoSuchMethodException("ConfirmLinkScreen.confirmLinkNow(Screen, String)");
      } catch (Throwable throwable) {
         LOG.error("Failed to open the link", throwable);
      }
   }

   private void startPhase(BedrockPauseScreen.Phase p) {
      if (p == BedrockPauseScreen.Phase.ENTER) {
         this.skinEnter = System.currentTimeMillis();
      }

      this.phase = p;
      this.phaseStart = System.currentTimeMillis();
   }

   private void go(Supplier<Screen> target) {
      if (this.phase != BedrockPauseScreen.Phase.EXIT) {
         this.pendingTarget = target;
         this.switchNow = false;
         this.startPhase(BedrockPauseScreen.Phase.EXIT);
      }
   }

   private void updateAnimation() {
      long i = System.currentTimeMillis() - this.phaseStart;
      switch (this.phase) {
         case ENTER:
            float f3 = BpConfig.animations ? Math.min(1.0F, (float)i / 280.0F) : 1.0F;
            float f1 = 1.0F - f3;
            float f2 = 1.0F - f1 * f1 * f1 * f1;
            this.animAlpha = f2;
            this.animOffset = -(1.0F - f2) * 40.0F;
            if (f3 >= 1.0F) {
               this.phase = BedrockPauseScreen.Phase.IDLE;
            }
            break;
         case IDLE:
            this.animAlpha = 1.0F;
            this.animOffset = 0.0F;
            break;
         case EXIT:
            float f = BpConfig.animations ? Math.min(1.0F, (float)i / 200.0F) : 1.0F;
            this.animAlpha = 1.0F - f * f;
            this.animOffset = -(f * f) * 40.0F;
            if (f >= 1.0F && this.pendingTarget != null) {
               this.switchNow = true;
            }
      }

      int j = Math.round(this.animOffset);

      for (int k = 0; k < this.sliding.size(); k++) {
         this.sliding.get(k).setX(this.slidingBaseX.get(k) + j);
      }

      for (AbstractWidget abstractwidget : this.all) {
         abstractwidget.setAlpha(this.animAlpha);
      }
   }

   @Override
   public void tick() {
      super.tick();
      if (this.switchNow) {
         this.switchNow = false;
         Supplier<Screen> supplier = this.pendingTarget;
         this.pendingTarget = null;
         Screen screen = supplier == null ? null : supplier.get();
         if (screen == null) {
            this.startPhase(BedrockPauseScreen.Phase.ENTER);
         } else {
            Transition.show(this.minecraft, screen);
         }
      }
   }

   private static void fillA(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int alpha, int rgb) {
      if (alpha > 0 && x2 > x1 && y2 > y1) {
         g.fill(x1, y1, x2, y2, Math.min(alpha, 255) << 24 | rgb & 16777215);
      }
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
      int i = Math.round(this.animOffset);
      int j = this.panelW + i;
      fillA(g, i, 0, j, this.height, (int)(180.0F * this.animAlpha), 0);
      if (this.status != null) {
         int k = this.status.getX() - 6;
         int l = this.status.getX() + this.status.getWidth() + 6;
         int i1 = this.status.getY() - 2;
         int j1 = this.status.getY() + this.status.getHeight() + 2;
         fillA(g, k, i1, l, j1, (int)(200.0F * this.animAlpha), 0);
      }

      if (this.nameTag != null) {
         int k1 = this.nameTag.getX() - 4;
         int l1 = this.nameTag.getX() + this.nameTag.getWidth() + 4;
         int i2 = this.nameTag.getY() - 2;
         int j2 = this.nameTag.getY() + this.nameTag.getHeight() + 2;
         fillA(g, k1, i2, l1, j2, (int)(112.0F * this.animAlpha), 0);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
      this.updateAnimation();
      super.extractRenderState(g, mx, my, a);
      if (BpConfig.bedrockButtons) {
         for (AbstractWidget abstractwidget : this.all) {
            if (abstractwidget instanceof Button && abstractwidget.getWidth() >= 56 && !abstractwidget.getMessage().getString().isEmpty()) {
               BedrockButtons.draw(g, this.font, abstractwidget, mx, my, this.animAlpha);
            }
         }
      }

      int i = (int)(255.0F * this.animAlpha);

      for (int j = 0; j < this.iconWidgets.size(); j++) {
         AbstractWidget abstractwidget1 = this.iconWidgets.get(j);
         drawIcon(g, abstractwidget1, this.iconShapes.get(j), abstractwidget1.active ? i : i * 4 / 10);
      }

      g.pose().pushMatrix();
      g.pose().translate(0.0F, this.layoutShift);
      ExtraRender.logo(g, this.panelW + 2 * Math.round(this.animOffset), this.animAlpha);
      g.pose().popMatrix();
      int k = this.panelW + (this.width - this.panelW) / 2;
      long l = System.currentTimeMillis();
      if (!this.lookInit) {
         this.lookInit = true;
         this.lookX = this.targetX = k - 30;
         this.lookY = this.targetY = this.height * 0.34F;
         this.lastFrame = l;
      }

      float f = Math.min(0.1F, (float)(l - this.lastFrame) / 1000.0F);
      this.lastFrame = l;
      boolean flag = false;

      for (AbstractWidget abstractwidget2 : this.all) {
         if (abstractwidget2 instanceof Button
            && mx >= abstractwidget2.getX()
            && mx < abstractwidget2.getX() + abstractwidget2.getWidth()
            && my >= abstractwidget2.getY()
            && my < abstractwidget2.getY() + abstractwidget2.getHeight()) {
            flag = true;
            break;
         }
      }

      if (!flag) {
         this.targetX = mx;
         this.targetY = my;
      }

      float f6 = 1.0F - (float)Math.exp(-f * 8.0F);
      this.lookX = this.lookX + (this.targetX - this.lookX) * f6;
      this.lookY = this.lookY + (this.targetY - this.lookY) * f6;
      if (BpConfig.skinDisplay && this.animAlpha > 0.05F) {
         int i1 = (int)(this.height * 0.14F);
         float f1 = 1.0F;
         if (BpConfig.animations) {
            float f2 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.skinEnter) / 520.0F);
            float f3 = f2 - 1.0F;
            float f4 = 1.2F;
            float f5 = 1.0F + (f4 + 1.0F) * f3 * f3 * f3 + f4 * f3 * f3;
            f1 = 0.35F + 0.65F * f5;
         }

         ExtraRender.player(
            g,
            k - i1,
            (int)(this.height * 0.24F),
            k + i1,
            (int)(this.height * 0.74F),
            (int)(this.height * 0.22F * f1),
            Math.round(this.lookX),
            Math.round(this.lookY)
         );
      }
   }

   private static Screen modsScreen(Screen parent) {
      try {
         Class<?> oclass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
         return (Screen)oclass.getConstructor(Screen.class).newInstance(parent);
      } catch (Throwable throwable) {
         LOG.error("Failed to open Mod Menu", throwable);
         return null;
      }
   }

   private void saveAndQuit() {
      if (this.phase != BedrockPauseScreen.Phase.EXIT) {
         try {
            Field field = Screen.class.getDeclaredField("minecraft");
            field.setAccessible(true);
            field.set(this.vanilla, this.minecraft);
            Method method = null;

            try {
               method = PauseScreen.class.getDeclaredMethod("onDisconnect");
            } catch (NoSuchMethodException nosuchmethodexception) {
               for (Method method1 : PauseScreen.class.getDeclaredMethods()) {
                  if (method1.getParameterCount() == 0 && method1.getName().toLowerCase().contains("disconnect")) {
                     method = method1;
                     break;
                  }
               }
            }

            if (method == null) {
               throw new NoSuchMethodException("PauseScreen.*disconnect");
            }

            method.setAccessible(true);
            method.invoke(this.vanilla);
         } catch (Throwable throwable) {
            LOG.error("Save & Quit failed", throwable);
         }
      }
   }

   private static enum Phase {
      ENTER,
      IDLE,
      EXIT;
   }
}
