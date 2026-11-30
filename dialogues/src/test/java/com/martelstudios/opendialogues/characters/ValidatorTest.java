package com.martelstudios.opendialogues.characters;

import com.martelstudios.opendialogues.CodecJson;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorTest {

    static {
        CharacterFixtures.registerFilters();
    }

    private static final OpenDialogueTextListAsset EMPTY_LIST = CodecJson.decode(OpenDialogueTextListAsset.CODEC, "{ \"Names\": [] }");

    @Test
    void distributionNamingUnknownCharacter() {
        assertProblem(problems(Map.of(), List.of(distribution("Village", "{ \"Character\": \"Ghost\" }"))), "Village", "Ghost");
    }

    @Test
    void distributionWithoutCharacters() {
        assertProblem(problems(Map.of(), List.of(distribution("Empty", ""))), "Empty");
    }

    @Test
    void characterWithoutTraitIsFine() {
        assertTrue(problems(Map.of("Bare", character("Bare", "")), List.of(distribution("Village", "{ \"Character\": \"Bare\" }"))).isEmpty());
    }

    @Test
    void characterWithSeveralTraitsAnsweringUse() {
        String hello = "{ \"Type\": \"Dialogue\", \"Dialogue\": { \"Dialogue\": \"Hello\" } }";
        assertProblem(problems(Map.of("Chatty", character("Chatty", hello + ", " + hello)), List.of()), "Chatty");
    }

    @Test
    void dialogueLeadingNowhere() {
        assertProblem(problems(Map.of("Lost", character("Lost", "{ \"Type\": \"Dialogue\", \"Dialogue\": { \"Dialogue\": \"Nowhere\" } }")), List.of()), "Lost", "Nowhere");
    }

    @Test
    void nameListUnknownOrEmpty() {
        assertProblem(problems(Map.of("Nameless", character("Nameless", "{ \"Type\": \"Name\", \"Names\": \"Missing\" }")), List.of()), "Nameless", "Missing");
        assertProblem(problems(Map.of("Blank", character("Blank", "{ \"Type\": \"Name\", \"Names\": \"Empty\" }")), List.of()), "Blank", "Empty");
    }

    @Test
    void brokenValidationDoesNotStopTheOthers() {
        List<String> problems = problems(Map.of("Broken", character("Broken", "{ \"Type\": \"TestRecording\", \"Label\": \"a\", \"Throws\": true }")), List.of(distribution("Village", "{ \"Character\": \"Ghost\" }")));

        assertProblem(problems, "Broken", "RecordingTrait");
        assertProblem(problems, "Village", "Ghost");
    }

    @Test
    void universeScopeWithoutUniqueness() {
        String hello = "{ \"Type\": \"Dialogue\", \"Dialogue\": { \"Dialogue\": \"Hello\" } }";
        assertProblem(problems(Map.of("Everywhere", character("Everywhere", "\"Scope\": \"Universe\"", hello)), List.of()), "Everywhere", "Scope");
        assertTrue(problems(Map.of("Hero", character("Hero", "\"Uniqueness\": \"Alive\", \"Scope\": \"Universe\"", hello)), List.of()).isEmpty());
    }

    @Nonnull
    private static List<String> problems(@Nonnull Map<String, OpenDialogueCharacterAsset> characters, @Nonnull List<OpenDialogueCharacterDistributionAsset> distributions) {
        return CharacterValidator.validate(CharacterFixtures.assets(characters, distributions, Map.of("Empty", EMPTY_LIST), Set.of("Hello")::contains));
    }

    private static void assertProblem(@Nonnull List<String> problems, @Nonnull String... words) {
        assertTrue(problems.stream().anyMatch(problem -> Set.of(words).stream().allMatch(problem::contains)), "No problem naming " + List.of(words) + " in " + problems);
    }

    @Nonnull
    private static OpenDialogueCharacterAsset character(@Nonnull String id, @Nonnull String traits) {
        return character(id, null, traits);
    }

    @Nonnull
    private static OpenDialogueCharacterAsset character(@Nonnull String id, @Nullable String fields, @Nonnull String traits) {
        OpenDialogueCharacterAsset character = CodecJson.decode(OpenDialogueCharacterAsset.CODEC, "{ " + (fields == null ? "" : fields + ", ") + "\"Traits\": [ " + traits + " ] }");
        if (character == null) throw new IllegalArgumentException("Unreadable character " + traits);
        character.id = id;
        return character;
    }

    @Nonnull
    private static OpenDialogueCharacterDistributionAsset distribution(@Nonnull String id, @Nonnull String entries) {
        OpenDialogueCharacterDistributionAsset distribution = CodecJson.decode(OpenDialogueCharacterDistributionAsset.CODEC, "{ \"Characters\": [ " + entries + " ] }");
        if (distribution == null) throw new IllegalArgumentException("Unreadable distribution " + entries);
        distribution.id = id;
        return distribution;
    }

    @Test
    void nearCharacterFilterNamingUnknownCharacter() {
        String hello = "{ \"Type\": \"Dialogue\", \"Dialogue\": { \"Dialogue\": \"Hello\" } }";
        OpenDialogueCharacterDistributionAsset farm = CharacterFixtures.distribution("Farm", "{ \"Filters\": [ { \"Type\": \"NearCharacter\", \"Characters\": [ \"Farmer\", \"Famrer\" ], \"Radius\": 10 } ], \"Characters\": [ { \"Character\": \"Farmer\" } ] }");

        List<String> problems = problems(Map.of("Farmer", character("Farmer", hello)), List.of(farm));

        assertProblem(problems, "Farm", "Famrer");
        assertTrue(problems.stream().noneMatch(problem -> problem.contains("'Farmer'")), problems.toString());
    }
}
