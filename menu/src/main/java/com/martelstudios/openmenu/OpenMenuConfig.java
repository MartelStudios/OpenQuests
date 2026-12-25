package com.martelstudios.openmenu;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openmenu.domain.CommandPolicy;

import javax.annotation.Nonnull;
import java.util.Arrays;

final class OpenMenuConfig {
    static final BuilderCodec<OpenMenuConfig> CODEC = BuilderCodec.builder(OpenMenuConfig.class, OpenMenuConfig::new)
            .append(new KeyedCodec<>("AllowedCommands", Codec.STRING_ARRAY),
                    (config, commands) -> config.allowedCommands = commands, config -> config.allowedCommands)
            .documentation("Exact player commands allowed as personal shortcuts. Use a single * for player permissions or an empty array to disable shortcuts.")
            .add()
            .build();

    private String[] allowedCommands = {"*"};

    @Nonnull
    CommandPolicy policy() {
        return Arrays.equals(allowedCommands, new String[]{"*"})
                ? new CommandPolicy(command -> true) : new CommandPolicy(Arrays.asList(allowedCommands));
    }
}
