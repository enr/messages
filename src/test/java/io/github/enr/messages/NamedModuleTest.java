package io.github.enr.messages;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Uses the library from the module path, where it is an automatic (so named) module.
 */
class NamedModuleTest {

  @Test
  void resolvesMessagesWhenTheLibraryIsANamedModule(@TempDir Path dir) throws Exception {
    Path classes = Path.of(MessageSource.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Path jar = Files.isDirectory(classes) ? createJar(classes, dir.resolve("messages.jar")) : classes;

    ModuleLayer parent = ModuleLayer.boot();
    Configuration configuration =
        parent.configuration().resolve(ModuleFinder.of(jar), ModuleFinder.of(), List.of("messages"));
    ModuleLayer layer = parent.defineModulesWithOneLoader(configuration, null);
    Class<?> type = layer.findLoader("messages").loadClass(ResourceBundleMessageSource.class.getName());
    assertThat(type.getModule().isNamed()).as("the library is a named module").isTrue();

    Object builder = type.getMethod("forResource", String.class).invoke(null, "messages.test");
    Class<?> builderType = builder.getClass();
    builderType.getMethod("withClassLoader", ClassLoader.class).invoke(builder, getClass().getClassLoader());
    builderType.getMethod("withDefaultLocale", Locale.class).invoke(builder, Locale.ITALIAN);
    Object source = builderType.getMethod("build").invoke(builder);
    Object message =
        type.getMethod("msg", String.class, Object[].class).invoke(source, "welcome.message", new Object[] {"Mario"});

    assertThat(message).isEqualTo("Benvenuto Mario!");
  }

  private static Path createJar(Path classes, Path jar) throws IOException {
    try (OutputStream os = Files.newOutputStream(jar);
        JarOutputStream out = new JarOutputStream(os);
        Stream<Path> files = Files.walk(classes)) {
      for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
        out.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
        Files.copy(file, out);
        out.closeEntry();
      }
    }
    return jar;
  }
}
