/*
 * Created by Sodinger on 2026-12-05.
 * - Loads UTF-8 resource bundles for UI language switching.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package us.deathmarine.luyten;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

public final class I18n {

    private static final String BASE_NAME = "resources.i18n.messages";
    private static final String PROPERTIES_FORMAT = "java.properties";

    private static final ResourceBundle.Control UTF8_CONTROL = new ResourceBundle.Control() {
        @Override
        public List<String> getFormats(String baseName) {
            return FORMAT_PROPERTIES;
        }

        @Override
        public ResourceBundle newBundle(String baseName, Locale locale, String format,
                                        ClassLoader loader, boolean reload)
                throws IOException {
            if (!PROPERTIES_FORMAT.equals(format)) {
                return null;
            }
            String resourceName = toResourceName(toBundleName(baseName, locale), "properties");
            InputStream stream = loader.getResourceAsStream(resourceName);
            if (stream == null) {
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new PropertyResourceBundle(reader);
            }
        }
    };

    private I18n() {
    }

    public static Locale currentLocale() {
        String language = ConfigSaver.getLoadedInstance().getLuytenPreferences().getUiLanguage();
        return LuytenPreferences.LANGUAGE_CHINESE.equals(language)
                ? Locale.SIMPLIFIED_CHINESE
                : Locale.ENGLISH;
    }

    public static ResourceBundle getBundle() {
        return getBundle(currentLocale());
    }

    public static ResourceBundle getBundle(Locale locale) {
        return ResourceBundle.getBundle(BASE_NAME,
                locale == null ? Locale.ENGLISH : locale,
                I18n.class.getClassLoader(), UTF8_CONTROL);
    }

    public static String getString(String key) {
        try {
            return getBundle().getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
    }
}
