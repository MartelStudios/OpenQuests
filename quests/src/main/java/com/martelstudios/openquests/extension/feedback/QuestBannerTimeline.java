package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * When each fade level of a banner is drawn. Hytale UI has no opacity, so a banner fades by showing
 * pre-tinted copies of its text one after the other while its sprites play their own fade.
 */
public final class QuestBannerTimeline {

    /**
     * One change of the banner.
     *
     * @param document  the document drawn
     * @param textLevel the {@code #Text{n}} copy shown, or 0 to remove the banner
     * @param atMillis  time from the start of the banner
     */
    public record Step(@Nonnull String document, int textLevel, long atMillis) {

        /**
         * @return whether this step takes the banner off the screen.
         */
        public boolean isRemoval() {
            return textLevel == 0;
        }
    }

    private QuestBannerTimeline() {}

    /**
     * @return the steps of a banner with that look, in order, the removal last.
     */
    @Nonnull
    public static List<Step> of(@Nonnull QuestBannerLook look) {
        int levels = look.textLevels();
        long fadeOutStart = look.fadeInMillis() + look.holdMillis();
        List<Step> steps = new ArrayList<>();

        for (int level = 1; level <= levels; level++) {
            steps.add(new Step(look.in(), level, (level - 1) * look.fadeInMillis() / levels));
        }
        for (int down = 0; down < levels; down++) {
            steps.add(new Step(look.out(), levels - down, fadeOutStart + down * look.fadeOutMillis() / levels));
        }
        steps.add(new Step(look.out(), 0, fadeOutStart + look.fadeOutMillis()));

        return List.copyOf(steps);
    }
}
