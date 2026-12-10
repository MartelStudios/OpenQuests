package com.martelstudios.openquests.extension.quests.openpage;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.utils.WorldNamePattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Land on a place of an interface built on OpenNavigation, ours or another mod's.
 */
public class OpenQuestsOpenPageAsset extends OpenQuestAsset {

    public static final BuilderCodec<OpenQuestsOpenPageAsset> CODEC =
        BuilderCodec.builder(OpenQuestsOpenPageAsset.class, OpenQuestsOpenPageAsset::new, OpenQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("RouterPattern", WorldNamePattern.CODEC), (asset, pattern) -> asset.routerPattern = pattern, asset -> asset.routerPattern)
                    .documentation("Regular expression matched against the entire id of the interface, namespace:name, any by default.")
                    .add()
                    .append(new KeyedCodec<>("RoutePattern", WorldNamePattern.CODEC), (asset, pattern) -> asset.routePattern = pattern, asset -> asset.routePattern)
                    .documentation("Regular expression matched against the entire id of the place landed on, namespace:name, any by default.")
                    .add()
                    .append(new KeyedCodec<>("InputAction", Codec.STRING), (asset, action) -> asset.inputAction = action, asset -> asset.inputAction)
                    .documentation("Input action whose key the quest tracker shows, as the player bound it, none by default.")
                    .add()
                    .documentation("Defines a quest for landing on a matching place of an OpenNavigation interface.")
                    .build();

    // Nothing in the pattern is about worlds but its name: it matches any string whole
    @Nullable
    protected WorldNamePattern routerPattern;

    @Nullable
    protected WorldNamePattern routePattern;

    @Nullable
    protected String inputAction;

    private OpenQuestsOpenPageAsset() {}

    @Override
    public OpenPageQuestProgression.Builder builder() {
        return new OpenPageQuestProgression.Builder(this);
    }

    /**
     * @return whether that place, in that interface, satisfies every pattern written.
     */
    public boolean matches(@Nonnull RouterId router, @Nonnull Route route) {
        // Not the route's toString, which a stack extends with the steps after it
        return matches(routerPattern, router.namespace() + ":" + router.name())
            && matches(routePattern, route.getNamespace() + ":" + route.getName());
    }

    private static boolean matches(@Nullable WorldNamePattern pattern, @Nonnull String id) {
        return pattern == null || pattern.matches(id);
    }

    /**
     * @return the input action whose key the tracker shows, {@code null} for none.
     */
    @Nullable
    public String getInputAction() {
        return inputAction;
    }

    /**
     * @return what is wrong with the patterns, {@code null} when nothing is.
     */
    @Nullable
    public String findError() {
        if (routerPattern == null && routePattern == null) return "has neither RouterPattern nor RoutePattern";
        if (routerPattern != null && routerPattern.getError() != null) return "has an invalid RouterPattern: " + routerPattern.getError();
        if (routePattern != null && routePattern.getError() != null) return "has an invalid RoutePattern: " + routePattern.getError();
        return null;
    }
}
