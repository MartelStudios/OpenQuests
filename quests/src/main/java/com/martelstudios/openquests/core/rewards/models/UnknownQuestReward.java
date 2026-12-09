package com.martelstudios.openquests.core.rewards.models;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.exception.CodecException;
import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.utils.EntityComponents;
import org.bson.BsonDocument;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.UUID;

/**
 * A reward owed that nothing can read, its mod being gone: stays owed, written back as it was read
 * so that it can be collected once the mod returns.
 */
public final class UnknownQuestReward extends QuestReward {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    /**
     * Reads a reward owed, one unreadable costing nothing else read with it. Not for the assets,
     * where an unknown type is the author's mistake to hear of.
     */
    public static final Codec<QuestReward> OWED_CODEC = new Codec<>() {
        @Override
        public QuestReward decode(BsonValue value, ExtraInfo extraInfo) {
            try {
                // Apart from the surrounding read, which a failure halfway would leave misplaced
                return QuestReward.CODEC.decode(value, new ExtraInfo());
            } catch (CodecException e) {
                LOGGER.atWarning().log("A reward owed cannot be read, kept until it can: %s", value);
                return new UnknownQuestReward(value.asDocument());
            }
        }

        @Override
        public QuestReward decodeJson(RawJsonReader reader, ExtraInfo extraInfo) throws IOException {
            return decode(Codec.BSON_DOCUMENT.decodeJson(reader, extraInfo), extraInfo);
        }

        @Override
        public BsonValue encode(QuestReward reward, ExtraInfo extraInfo) {
            return reward instanceof UnknownQuestReward unknown ? unknown.written.clone() : QuestReward.CODEC.encode(reward, extraInfo);
        }

        @Nonnull
        @Override
        public Schema toSchema(@Nonnull SchemaContext context) {
            return QuestReward.CODEC.toSchema(context);
        }
    };

    private final BsonDocument written;

    private UnknownQuestReward(@Nonnull BsonDocument written) {
        this.written = written;
    }

    @Override
    public boolean grant(@Nonnull OpenQuestsServices services, @Nonnull UUID sourceQuestId, @Nonnull EntityComponents playerComponents) {
        return false;
    }
}
