package dev.bedrockui;

import dev.bedrockui.menu.L;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

public class BedrockTitleScreen extends Screen {
   private static final Logger LOG = BedrockUiClient.LOG;
   private static final long ENTER_MS = 280L;
   private static final long EXIT_MS = 200L;
   private static final int SLIDE = 40;
   private final TitleScreen vanilla;
   private final List<AbstractWidget> all = new ArrayList<>();
   private final List<AbstractWidget> sliding = new ArrayList<>();
   private final List<Integer> slidingBaseX = new ArrayList<>();
   private final SkinWidget skinHelper = new SkinWidget();
   private AbstractWidget skinWidget;
   private BedrockTitleScreen.Phase phase = BedrockTitleScreen.Phase.ENTER;
   private long phaseStart = System.currentTimeMillis();
   private float animAlpha;
   private float animOffset;
   private Supplier<Screen> pendingTarget;
   private boolean switchNow;
   private StringWidget nameTag;
   private Button modsButton;
   private int skinCx;
   private int skinTop;
   private int skinH;
   private static Method scissorOn;
   private static Method scissorOff;
   private static boolean scissorLooked;

   public BedrockTitleScreen(TitleScreen vanilla) {
      super(Component.literal("Minecraft"));
      this.vanilla = vanilla;
      LogoAnim.restart();
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   protected void init() {
      this.all.clear();
      this.sliding.clear();
      this.slidingBaseX.clear();
      this.nameTag = null;
      if (this.phase == BedrockTitleScreen.Phase.EXIT && this.pendingTarget == null) {
         this.startPhase(BedrockTitleScreen.Phase.ENTER);
         LogoAnim.restart();
      }

      this.buildVanilla();
      int i = Math.min(Math.max((int)(this.width * 0.34F), 150), 240);
      int j = this.height >= 300 ? 28 : 22;
      int k = 6;
      int l = (this.width - i) / 2;
      int i1 = 3 * (j + k) + 2 + 20;
      int j1 = Math.max(90, (int)(this.height * 0.41F));
      j1 = Math.max(60, Math.min(j1, this.height - i1 - 26));
      this.add(
         Button.builder(
               Component.literal(L.t("Play")), b -> this.go(() -> ScreenFactory.create("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen", this))
            )
            .bounds(l, j1, i, j)
            .build(),
         true
      );
      j1 += j + k;
      this.add(
         Button.builder(
               Component.literal(L.t("Multiplayer")),
               b -> this.go(() -> ScreenFactory.create("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen", this))
            )
            .bounds(l, j1, i, j)
            .build(),
         true
      );
      j1 += j + k;
      this.add(Button.builder(Component.literal(L.t("Settings")), b -> this.go(() -> {
         boolean flag1 = false;
         return new OptionsScreen(this, this.minecraft.options);
      })).bounds(l, j1, i, j).build(), true);
      j1 += j + k + 2;
      this.modsButton = null;
      AbstractWidget abstractwidget = this.borrowModMenuIcon();
      boolean flag = FabricLoader.getInstance().isModLoaded("modmenu");
      int k1 = abstractwidget != null ? 20 : 56;
      int l1 = l + (i - (20 + k + k1)) / 2;
      Button button = CommonButtons.accessibility(20, b -> this.go(() -> new AccessibilityOptionsScreen(this, this.minecraft.options)), true);
      button.setTooltip(Tooltip.create(Component.literal(L.t("Accessibility"))));
      button.setX(l1);
      button.setY(j1);
      this.add(button, true);
      if (abstractwidget != null) {
         abstractwidget.setX(l1 + 20 + k);
         abstractwidget.setY(j1);
         this.add(abstractwidget, true);
      } else {
         Button button1 = Button.builder(Component.literal("Mods"), b -> this.go(() -> ScreenFactory.create("com.terraformersmc.modmenu.gui.ModsScreen", this)))
            .bounds(l1 + 20 + k, j1, k1, 20)
            .build();
         button1.active = flag;
         if (!flag) {
            button1.setTooltip(Tooltip.create(Component.literal(L.t("Mod Menu is not installed"))));
         }

         this.add(button1, true);
      }

      this.add(Button.builder(Component.literal("Salir"), b -> this.minecraft.stop()).bounds(8, this.height - 36, 60, 20).build(), false);
      this.skinCx = (int)(this.width * 0.83F);
      this.skinH = (int)(this.height * 0.34F);
      this.skinTop = (int)(this.height * 0.35F);
      int j2 = (int)(this.height * 0.2F);
      if (BpConfig.skinDisplay) {
         Component component = Component.literal(this.minecraft.getUser().getName());
         int i2 = this.font.width(component);
         this.nameTag = new StringWidget(this.skinCx - i2 / 2, this.skinTop - 14, i2, 12, component, this.font);
         this.add(this.nameTag, false);
      }

      this.skinWidget = null;
      if (BpConfig.skinDisplay) {
         this.skinWidget = this.skinHelper.create(this.minecraft, j2, this.skinH);
         if (this.skinWidget != null) {
            this.skinWidget.setX(this.skinCx - j2 / 2);
            this.skinWidget.setY(this.skinTop);
            this.add(this.skinWidget, false);
         }
      }

      int k2 = 62;
      int l2 = Math.min(this.skinTop + this.skinH + 6, this.height - 36);
      this.add(Button.builder(Component.literal(L.t("Dressing Room")), b -> {
         if (!EssentialBridge.openWardrobe()) {
            this.go(() -> ScreenFactory.create("net.minecraft.client.gui.screens.options.SkinCustomizationScreen", this, this.minecraft.options));
         }
      }).bounds(this.skinCx - k2 / 2, l2, k2, 17).build(), false);
      this.updateAnimation();
   }

   private static void callInit(Screen target, Minecraft mc, int w, int h) throws Exception {
      for (Method method : Screen.class.getMethods()) {
         if (method.getName().equals("init")) {
            Class<?>[] oclass = method.getParameterTypes();
            if (oclass.length == 3 && oclass[0].isInstance(mc) && oclass[1] == int.class && oclass[2] == int.class) {
               method.invoke(target, mc, w, h);
               return;
            }

            if (oclass.length == 2 && oclass[0] == int.class && oclass[1] == int.class) {
               method.invoke(target, w, h);
               return;
            }
         }
      }

      throw new NoSuchMethodException("Screen.init");
   }

   private AbstractWidget borrowModMenuIcon() {
      if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
         return null;
      } else {
         BedrockUiClient.suppressFallback = true;

         AbstractWidget abstractwidget1;
         try {
            PauseScreen pausescreen = new PauseScreen(true);
            callInit(pausescreen, this.minecraft, this.width, this.height);
            Iterator iterator = pausescreen.children().iterator();

            do {
               if (!iterator.hasNext()) {
                  return null;
               }
            } while (
               !(
                  iterator.next() instanceof AbstractWidget abstractwidget
                     && String.valueOf(abstractwidget.getMessage().getContents()).toLowerCase().contains("modmenu")
               )
            );

            abstractwidget1 = abstractwidget;
         } catch (Throwable throwable) {
            LOG.warn("Could not borrow the Mod Menu icon button: {}", throwable.toString());
            return null;
         } finally {
            BedrockUiClient.suppressFallback = false;
         }

         return abstractwidget1;
      }
   }

   private void buildVanilla() {
      BedrockUiClient.suppressFallback = true;

      try {
         callInit(this.vanilla, this.minecraft, this.width, this.height);

         try {
            Method method = Screen.class.getDeclaredMethod("clearWidgets");
            method.setAccessible(true);
            method.invoke(this.vanilla);
         } catch (Throwable throwable) {
            LOG.warn("clearWidgets failed, hiding the vanilla widgets instead: {}", throwable.toString());

            for (Object object : this.vanilla.children()) {
               if (object instanceof AbstractWidget abstractwidget) {
                  abstractwidget.visible = false;
                  abstractwidget.active = false;
               }
            }
         }
      } catch (Throwable throwable1) {
         LOG.error("Failed to build the vanilla title screen", throwable1);
      } finally {
         BedrockUiClient.suppressFallback = false;
      }
   }

   private void add(AbstractWidget w, boolean slide) {
      this.addRenderableWidget(w);
      this.all.add(w);
      if (slide) {
         this.sliding.add(w);
         this.slidingBaseX.add(w.getX());
      }
   }

   private void go(Supplier<Screen> target) {
      if (this.phase != BedrockTitleScreen.Phase.EXIT) {
         this.pendingTarget = target;
         this.switchNow = false;
         this.startPhase(BedrockTitleScreen.Phase.EXIT);
      }
   }

   private void startPhase(BedrockTitleScreen.Phase p) {
      this.phase = p;
      this.phaseStart = System.currentTimeMillis();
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
               this.phase = BedrockTitleScreen.Phase.IDLE;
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
      this.vanilla.tick();
      if (this.switchNow) {
         this.switchNow = false;
         Supplier<Screen> supplier = this.pendingTarget;
         this.pendingTarget = null;
         Screen screen = supplier == null ? null : supplier.get();
         if (screen == null) {
            this.startPhase(BedrockTitleScreen.Phase.ENTER);
         } else {
            Transition.show(this.minecraft, screen);
         }
      }
   }

   @Override
   public void removed() {
      super.removed();
      this.vanilla.removed();
   }

   private static void fillA(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int alpha, int rgb) {
      if (alpha > 0 && x2 > x1 && y2 > y1) {
         g.fill(x1, y1, x2, y2, Math.min(alpha, 255) << 24 | rgb & 16777215);
      }
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
   }

   private static boolean scissor(GuiGraphicsExtractor g, boolean on, int x1, int y1, int x2, int y2) {
      try {
         if (!scissorLooked) {
            scissorLooked = true;

            for (Method method : GuiGraphicsExtractor.class.getMethods()) {
               if (method.getName().equals("enableScissor") && method.getParameterCount() == 4) {
                  scissorOn = method;
               }

               if (method.getName().equals("disableScissor") && method.getParameterCount() == 0) {
                  scissorOff = method;
               }
            }
         }

         if (scissorOn != null && scissorOff != null) {
            if (on) {
               scissorOn.invoke(g, x1, y1, x2, y2);
            } else {
               scissorOff.invoke(g);
            }

            return true;
         } else {
            return false;
         }
      } catch (Throwable throwable) {
         scissorOn = null;
         return false;
      }
   }

   private String versionText() {
      String s = FabricLoader.getInstance().getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
      long i = FabricLoader.getInstance()
         .getAllMods()
         .stream()
         .filter(m -> m.getContainingMod().isEmpty())
         .filter(m -> !m.getMetadata().getId().equals("minecraft") && !m.getMetadata().getId().equals("java"))
         .count();
      return "Minecraft " + s + " (" + i + " Mods)";
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
      this.updateAnimation();

      for (Object object : this.vanilla.children()) {
         if (object instanceof AbstractWidget abstractwidget) {
            abstractwidget.visible = false;
            abstractwidget.active = false;
         }
      }

      boolean flag = scissor(g, true, 0, 0, this.width, this.height - 12);
      LogoAnim.active = true;

      try {
         this.vanilla.extractRenderState(g, mx, my, a);
      } finally {
         LogoAnim.active = false;
         if (flag) {
            scissor(g, false, 0, 0, 0, 0);
         }
      }

      if (flag) {
         int k = (int)(144.0F * this.animAlpha);
         Component component1 = Component.literal(this.versionText());
         Component component = Component.translatable("title.credits");
         int i = this.font.width(component1);
         int j = this.font.width(component);
         fillA(g, 0, this.height - 12, i + 6, this.height, k, 0);
         fillA(g, this.width - j - 6, this.height - 12, this.width, this.height, k, 0);
         g.text(this.font, component1, 3, this.height - 10, (int)(255.0F * this.animAlpha) << 24 | 16777215);
         g.text(this.font, component, this.width - j - 3, this.height - 10, (int)(255.0F * this.animAlpha) << 24 | 16777215);
      }

      if (this.nameTag != null) {
         fillA(
            g,
            this.nameTag.getX() - 4,
            this.nameTag.getY() - 2,
            this.nameTag.getX() + this.nameTag.getWidth() + 4,
            this.nameTag.getY() + this.nameTag.getHeight() + 2,
            (int)(112.0F * this.animAlpha),
            0
         );
      }

      boolean flag1 = false;

      for (AbstractWidget abstractwidget1 : this.all) {
         if (abstractwidget1 instanceof Button
            && mx >= abstractwidget1.getX()
            && mx < abstractwidget1.getX() + abstractwidget1.getWidth()
            && my >= abstractwidget1.getY()
            && my < abstractwidget1.getY() + abstractwidget1.getHeight()) {
            flag1 = true;
            break;
         }
      }

      this.skinHelper.update(this.skinCx, this.skinTop + this.skinH / 5, mx, my, flag1);
      super.extractRenderState(g, mx, my, a);
      if (BpConfig.bedrockButtons) {
         for (AbstractWidget abstractwidget2 : this.all) {
            if (abstractwidget2 instanceof Button && abstractwidget2.getWidth() >= 40 && !abstractwidget2.getMessage().getString().isEmpty()) {
               BedrockButtons.draw(g, this.font, abstractwidget2, mx, my, this.animAlpha);
            }
         }
      }
   }

   private static enum Phase {
      ENTER,
      IDLE,
      EXIT;
   }
}
