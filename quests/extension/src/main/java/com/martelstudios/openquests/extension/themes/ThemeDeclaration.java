package com.martelstudios.openquests.extension.themes;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * What a theme asset says about itself, apart from how it was loaded.
 *
 * @param id the theme's id, the name the server picks it by
 * @param display the display it dresses
 * @param contract the version of that display's documents it was written for
 * @param documents its documents, by key
 */
public record ThemeDeclaration(@Nonnull String id, @Nonnull String display, int contract, @Nonnull Map<String, String> documents) {}
