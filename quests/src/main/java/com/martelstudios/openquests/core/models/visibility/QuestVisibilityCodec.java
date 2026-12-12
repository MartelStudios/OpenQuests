package com.martelstudios.openquests.core.models.visibility;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.martelstudios.openquests.core.models.QuestVisibility;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import java.io.IOException;

/**
 * Reads a visibility written either as a built-in name, which every pack wrote before visibility
 * had types, or as an object with a {@code Type}.
 */
public final class QuestVisibilityCodec implements Codec<QuestVisibility> {

    private static final int QUOTE = '"';

    private final CodecMapCodec<QuestVisibility> types;

    /**
     * @param types the visibilities written as an object.
     */
    public QuestVisibilityCodec(@Nonnull CodecMapCodec<QuestVisibility> types) {
        this.types = types;
    }

    @Override
    public QuestVisibility decode(@Nonnull BsonValue bsonValue, ExtraInfo extraInfo) {
        if (bsonValue.isString()) return BuiltInVisibility.of(BuiltInVisibility.MOMENT_CODEC.decode(bsonValue, extraInfo));
        return types.decode(bsonValue, extraInfo);
    }

    @Override
    public QuestVisibility decodeJson(@Nonnull RawJsonReader reader, ExtraInfo extraInfo) throws IOException {
        if (reader.peek() == QUOTE) return BuiltInVisibility.of(BuiltInVisibility.MOMENT_CODEC.decodeJson(reader, extraInfo));
        return types.decodeJson(reader, extraInfo);
    }

    @Override
    public BsonValue encode(@Nonnull QuestVisibility visibility, ExtraInfo extraInfo) {
        if (visibility instanceof BuiltInVisibility builtIn) return BuiltInVisibility.MOMENT_CODEC.encode(builtIn.getMoment(), extraInfo);
        return types.encode(visibility, extraInfo);
    }

    @Nonnull
    @Override
    public Schema toSchema(@Nonnull SchemaContext context) {
        return Schema.anyOf(BuiltInVisibility.MOMENT_CODEC.toSchema(context), types.toSchema(context));
    }
}
