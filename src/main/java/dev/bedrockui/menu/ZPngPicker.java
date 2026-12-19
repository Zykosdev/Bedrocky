package dev.bedrockui.menu;

import java.io.File;
import java.util.Locale;
import java.util.function.Consumer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class ZPngPicker {
   static void pickFile(String var0, String var1, String var2, Consumer<File> var3) {
      Thread thread = new Thread(() -> var3.accept(choose(var0)), "Orevista file picker");
      thread.setDaemon(true);
      thread.start();
   }

   private static File choose(String var0) {
      try {
         File file1;
         try (MemoryStack memorystack = MemoryStack.stackPush()) {
            PointerBuffer pointerbuffer = memorystack.mallocPointer(1);
            pointerbuffer.put(0, memorystack.UTF8("*.png"));
            String s = TinyFileDialogs.tinyfd_openFileDialog(var0, System.getProperty("user.home") + File.separator, pointerbuffer, "PNG (*.png)", false);
            file1 = s != null && s.toLowerCase(Locale.ROOT).endsWith(".png") ? new File(s) : null;
         }

         return file1;
      } catch (Throwable throwable1) {
         System.out.println("[Orevista] file picker: " + throwable1);
         return null;
      }
   }
}
