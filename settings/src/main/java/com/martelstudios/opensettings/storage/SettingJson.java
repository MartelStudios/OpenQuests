package com.martelstudios.opensettings.storage;

import org.bson.BsonDocument;
import org.bson.BsonValue;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import javax.annotation.Nonnull;

/**
 * One setting value as JSON text, the form every storage keeps it in.
 */
public final class SettingJson {

    private static final String FIELD = "v";

    private static final JsonWriterSettings SETTINGS = JsonWriterSettings.builder()
                                                                          .outputMode(JsonMode.RELAXED)
                                                                          .int64Converter((value, writer) -> writer.writeNumber(Long.toString(value)))
                                                                          .build();

    private SettingJson() {}

    /**
     * @return the value written as JSON, such as {@code 60}, {@code "Dark"} or {@code {"A":1}}.
     */
    @Nonnull
    public static String write(@Nonnull BsonValue value) {
        // Bson only writes whole documents, so the value is wrapped in one and cut back out
        String document = new BsonDocument(FIELD, value).toJson(SETTINGS);
        return document.substring(document.indexOf(':') + 1, document.lastIndexOf('}')).trim();
    }

    /**
     * @throws org.bson.json.JsonParseException when {@code json} is not one JSON value.
     */
    @Nonnull
    public static BsonValue read(@Nonnull String json) {
        return BsonDocument.parse("{\"" + FIELD + "\": " + json + "}").get(FIELD);
    }
}
