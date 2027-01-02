# Library messages

![CI](https://github.com/enr/messages/workflows/CI/badge.svg)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.enr/messages)](https://central.sonatype.com/artifact/io.github.enr/messages)

Java library to manage messages in your app.

Requires Java 25 or later.

## Usage

To get this project into your build:

```xml
<dependency>
  <groupId>io.github.enr</groupId>
  <artifactId>messages</artifactId>
  <version>0.8.0</version>
</dependency>
```

Declare messages:

```properties
welcome.message=Welcome {0}!
```

Usage:

```java
// create the source
ResourceBundleMessageSource source = ResourceBundleMessageSource
    .forResource(RESOURCE_BUNDLE_NAME)
    .withFallbackResource(FALLBACK_BUNDLE_NAME).build();
// create a context
Context context = new Context(Locale.ENGLISH);
// get message
String message = source.msg("welcome.message", context, "John");
// or pass the locale directly
message = source.msg("welcome.message", Locale.ENGLISH, "John");
```

Messages with arguments are formatted with `java.text.MessageFormat`, where an apostrophe must be written as `''`
(e.g. `user.named=L''utente {0}`). By default, messages without arguments are returned as-is: use
`.withAlwaysUseMessageFormat(true)` to apply the same rules in both cases.

Locales without a bundle are not resolved against the JVM default locale: enable
`.withUseDefaultLocaleFallback(true)` to fall back to the locale set with `.withDefaultLocale(...)`.

A missing bundle and an invalid template are logged as warnings. In both cases `msg` returns `{key}`, unless you set a
`MissingKeyStrategy` or an `ErrorHandler`.

### Bundles and class loaders

Bundles are loaded once for each locale. Call `source.clearCache()` to read them again.

Bundles are searched with the class loader of the library: use `.withClassLoader(...)` if they are visible only to
another one.

If your application is a Java module, pass its class loader and open the package with the bundles, for example
`opens messages;` in `module-info.java`.

## Development

Build:

```
mvn install
```

Full check (test and formatting):

```
mvn -Pci
```

Repair formatting:

```
mvn -Pfmt
```

Fast build (skip any check and file generation):

```
mvn -Pfast
```
