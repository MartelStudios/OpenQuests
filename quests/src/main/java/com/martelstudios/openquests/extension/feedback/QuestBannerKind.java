package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;

/**
 * What a banner announces, each with the element of the banner document that dresses it.
 */
public enum QuestBannerKind {
    SUCCESSFUL("#Successful"),
    FAILED("#Failed"),
    ABANDONED("#Abandoned");

    private final String element;

    QuestBannerKind(@Nonnull String element) {
        this.element = element;
    }

    /**
     * @return the selector of the group the banner document shows for this kind alone.
     */
    @Nonnull
    public String element() {
        return element;
    }
}
