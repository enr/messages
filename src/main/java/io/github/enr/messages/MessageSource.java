package io.github.enr.messages;

import java.util.Locale;
import java.util.Map;

public interface MessageSource {
  String msg(String key, Context context, Object... args);

  /**
   * Resolves a message in the given locale, like {@code msg(key, new Context(locale), args)}.
   *
   * @param key The message key.
   * @param locale The locale of the message. To use a locale as the first argument of a message in
   *        the default locale, convert it to a string.
   * @param args The arguments of the message.
   * @return The message.
   */
  default String msg(String key, Locale locale, Object... args) {
    return msg(key, new Context(locale), args);
  }

  String msg(String key, Object... args);

  Map<String, String> getAllMessagesKeyAndValue(Context context);
}
