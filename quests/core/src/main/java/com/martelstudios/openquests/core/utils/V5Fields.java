package com.martelstudios.openquests.core.utils;

import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;

import javax.annotation.Nonnull;

/**
 * Refuses a field v6 renamed. Hytale skips an unknown key, so a v5 pack would load and hand
 * nothing out: it fails instead, naming the v6 field.
 */
public final class V5Fields {

    private V5Fields() {}

    /**
     * @param move what the field became, e.g. {@code "Trigger is now Source"}.
     * @return a validator failing whenever the field is written.
     */
    @Nonnull
    public static Validator<Object> movedInV6(@Nonnull String move) {
        return new Validator<>() {
            @Override
            public void accept(Object value, ValidationResults results) {
                if (value != null) results.fail(move + ": see docs/migration-v6.md");
            }

            @Override
            public void updateSchema(SchemaContext context, Schema target) {}
        };
    }
}
