package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.martelstudios.openquests.core.utils.V5Fields;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class V5FieldsTest {

    @Test
    void aFieldLeftOutIsNotRefused() {
        ValidationResults results = new ValidationResults(new ExtraInfo());

        V5Fields.movedInV6("Trigger is now Source").accept(null, results);

        assertFalse(results.hasFailed());
    }

    /**
     * @return every message down the cause chain of what the decode threw: a field refused while
     * it decodes comes wrapped in the error naming the key.
     */
    static String refusal(Executable decode) {
        StringBuilder messages = new StringBuilder();
        for (Throwable error = assertThrows(Exception.class, decode); error != null; error = error.getCause()) messages.append(error.getMessage()).append('\n');
        return messages.toString();
    }
}
