package io.github.enr.messages;

import java.lang.System.Logger;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ResourceBundleMessageSource extends MessageSourceBase {

  private static final Logger LOG = System.getLogger(MethodHandles.lookup().lookupClass().getName());

  private static final ResourceBundle.Control CONTROL =
      ResourceBundle.Control.getControl(ResourceBundle.Control.FORMAT_DEFAULT);

  static final int MAX_CACHED_LOCALES = 500;

  private static final ResourceBundle MISSING_BUNDLE = new ResourceBundle() {
    @Override
    protected Object handleGetObject(String key) {
      return null;
    }

    @Override
    public Enumeration<String> getKeys() {
      return Collections.emptyEnumeration();
    }
  };

  private final String resource;

  private final String fallbackResource;

  private final ClassLoader classLoader;

  private final Locale defaultLocale;

  private final ConcurrentHashMap<Locale, ResourceBundle> mainBundleCache;
  private final ConcurrentHashMap<Locale, ResourceBundle> fallbackBundleCache;

  private ResourceBundleMessageSource(Builder builder) {
    super(builder.missingKeyStrategy, builder.errorHandler, builder.defaultLocale, builder.useDefaultLocaleFallback,
        builder.alwaysUseMessageFormat);
    this.resource = builder.resource;
    this.fallbackResource = builder.fallbackResource;
    this.classLoader = builder.classLoader;
    this.mainBundleCache = new ConcurrentHashMap<>();
    this.fallbackBundleCache = new ConcurrentHashMap<>();
    this.defaultLocale = builder.defaultLocale;
    // a missing bundle is reported now, not at the first message
    getMainBundle(defaultLocale);
    getFallbackBundle(defaultLocale);
  }

  public static class Builder {
    private final String resource;
    private MissingKeyStrategy missingKeyStrategy = MissingKeyStrategy.defaultStrategy();
    private ErrorHandler errorHandler = ErrorHandler.defaultHandler();
    private Locale defaultLocale = Locale.getDefault();
    private String fallbackResource;
    private ClassLoader classLoader;
    private boolean useDefaultLocaleFallback = false;
    private boolean alwaysUseMessageFormat = false;

    public Builder(String resource) {
      if (resource == null) {
        throw new IllegalArgumentException("resource must not be null");
      }
      this.resource = resource;
    }

    public Builder withMissingKeyStrategy(MissingKeyStrategy missingKeyStrategy) {
      this.missingKeyStrategy = missingKeyStrategy;
      return this;
    }

    public Builder withErrorHandler(ErrorHandler errorHandler) {
      this.errorHandler = errorHandler;
      return this;
    }

    public Builder withDefaultLocale(Locale defaultLocale) {
      this.defaultLocale = defaultLocale;
      return this;
    }

    public Builder withFallbackResource(String fallbackResource) {
      this.fallbackResource = fallbackResource;
      return this;
    }

    public ResourceBundleMessageSource build() {
      return new ResourceBundleMessageSource(this);
    }

    public Builder withClassLoader(ClassLoader classLoader) {
      this.classLoader = classLoader;
      return this;
    }

    public Builder withUseDefaultLocaleFallback(boolean useDefaultLocaleFallback) {
      this.useDefaultLocaleFallback = useDefaultLocaleFallback;
      return this;
    }

    /**
     * If true, templates are always parsed with {@link java.text.MessageFormat}, even without
     * arguments, so quoting rules (e.g. {@code ''} for an apostrophe) are applied consistently.
     */
    public Builder withAlwaysUseMessageFormat(boolean alwaysUseMessageFormat) {
      this.alwaysUseMessageFormat = alwaysUseMessageFormat;
      return this;
    }
  }

  public static Builder forResource(String resource) {
    return new Builder(resource);
  }

  @Override
  protected String getMessageTemplate(String key, Context context) throws Exception {
    String template = getString(getMainBundle(context.getLocale()), key);
    return template != null ? template : getString(getFallbackBundle(context.getLocale()), key);
  }

  private static String getString(ResourceBundle bundle, String key) {
    return bundle != null && bundle.containsKey(key) ? bundle.getString(key) : null;
  }

  /**
   * Retrieves all keys and values from the resource bundles for a given locale. The messages are the
   * same returned by {@link #msg(String, Context, Object...)}, so those of the default locale are
   * included if {@link #isUseDefaultLocaleFallback()} is true.
   *
   * @param context The context containing the locale.
   * @return A map with all keys and their corresponding message values.
   */
  @Override
  public Map<String, String> getAllMessagesKeyAndValue(Context context) {
    if (context == null) {
      throw new IllegalArgumentException("Context must not be null.");
    }
    Map<String, String> messages = new HashMap<>();
    addMissingMessages(messages, context.getLocale());
    if (isUseDefaultLocaleFallback()) {
      addMissingMessages(messages, defaultLocale);
    }
    return messages;
  }

  private void addMissingMessages(Map<String, String> messages, Locale locale) {
    addMissingMessages(messages, getMainBundle(locale));
    addMissingMessages(messages, getFallbackBundle(locale));
  }

  private static void addMissingMessages(Map<String, String> messages, ResourceBundle bundle) {
    if (bundle == null) {
      return;
    }
    for (String key : bundle.keySet()) {
      messages.putIfAbsent(key, bundle.getString(key));
    }
  }

  private ResourceBundle getMainBundle(Locale locale) {
    return getBundle(mainBundleCache, "Main", resource, locale);
  }

  private ResourceBundle getFallbackBundle(Locale locale) {
    return fallbackResource == null ? null : getBundle(fallbackBundleCache, "Fallback", fallbackResource, locale);
  }

  private ResourceBundle getBundle(ConcurrentHashMap<Locale, ResourceBundle> cache, String type, String name,
      Locale locale) {
    ResourceBundle bundle = cache.get(locale);
    if (bundle == null) {
      // locales may come from user input: never let them fill the memory
      if (cache.size() >= MAX_CACHED_LOCALES) {
        cache.clear();
      }
      bundle = cache.computeIfAbsent(locale, loc -> loadBundle(type, name, loc));
    }
    return bundle == MISSING_BUNDLE ? null : bundle;
  }

  /**
   * Loads the bundles for the given locale and its parents (e.g. it_IT, it and the base one). It does
   * not use {@code ResourceBundle.getBundle}, which does not accept a {@code Control} when this
   * library is a named module and, without it, falls back to the JVM default locale.
   */
  private ResourceBundle loadBundle(String type, String name, Locale locale) {
    ClassLoader loader = classLoader != null ? classLoader : ResourceBundleMessageSource.class.getClassLoader();
    List<ResourceBundle> found = new ArrayList<>();
    for (Locale candidate : CONTROL.getCandidateLocales(name, locale)) {
      for (String format : CONTROL.getFormats(name)) {
        ResourceBundle bundle = null;
        try {
          bundle = CONTROL.newBundle(name, candidate, format, loader, false);
        } catch (Exception | LinkageError e) {
          LOG.log(Logger.Level.WARNING, "Error loading bundle '" + name + "' for locale '" + candidate + "'", e);
        }
        if (bundle != null) {
          found.add(bundle);
          break;
        }
      }
    }
    if (found.isEmpty()) {
      LOG.log(Logger.Level.WARNING, "{0} bundle ''{1}'' not found for locale ''{2}''", type, name, locale);
      return MISSING_BUNDLE;
    }
    return new BundleChain(found);
  }

  /**
   * Forgets the loaded bundles: they are read again when needed, so changes to them become visible.
   */
  public void clearCache() {
    mainBundleCache.clear();
    fallbackBundleCache.clear();
  }

  int cachedLocales() {
    return mainBundleCache.size();
  }

  /**
   * The messages of the bundles with the same name, from the most specific locale to the base one.
   */
  private static final class BundleChain extends ResourceBundle {

    private final Map<String, Object> messages = new HashMap<>();

    private BundleChain(List<ResourceBundle> bundles) {
      for (ResourceBundle bundle : bundles) {
        for (String key : bundle.keySet()) {
          messages.putIfAbsent(key, bundle.getObject(key));
        }
      }
    }

    @Override
    protected Object handleGetObject(String key) {
      return messages.get(key);
    }

    @Override
    public Enumeration<String> getKeys() {
      return Collections.enumeration(messages.keySet());
    }

    @Override
    protected Set<String> handleKeySet() {
      return messages.keySet();
    }
  }
}
