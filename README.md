# Library messages

![CI](https://github.com/enr/messages/workflows/CI/badge.svg)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.enr/messages)](https://central.sonatype.com/artifact/io.github.enr/messages)

Java library to manage messages in your app.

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
```

Messages with arguments are formatted with `java.text.MessageFormat`, where an apostrophe must be written as `''`
(e.g. `user.named=L''utente {0}`). By default, messages without arguments are returned as-is: use
`.withAlwaysUseMessageFormat(true)` to apply the same rules in both cases.

Locales without a bundle are not resolved against the JVM default locale: enable
`.withUseDefaultLocaleFallback(true)` to fall back to the locale set with `.withDefaultLocale(...)`.

## Upgrading from 0.7.x

Versions up to 0.7.2 are available only from JitPack, as `com.github.enr:messages`.
Since 0.8.0 the library is on Maven Central with a new groupId and new packages:

- groupId: `com.github.enr` is now `io.github.enr`
- packages: `com.github.enr.messages` is now `io.github.enr.messages`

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
