package com.martelstudios.opennotifications.titles;

import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.plugin.PluginClassLoader;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CallingModTest {

    /** Loaded once per mod, so that its frames belong to that mod. */
    public static final class ModCode implements Supplier<String> {
        private final Supplier<String> called;

        public ModCode(Supplier<String> called) {
            this.called = called;
        }

        @Override
        public String get() {
            return called.get();
        }
    }

    private final CallingMod callingMod = new CallingMod();

    @Test
    void theGameAloneIsNoMod() {
        assertNull(callingMod.get());
    }

    @Test
    void aBuiltInPluginIsNoMod() throws Exception {
        assertNull(code("Hytale", "Instances", true, callingMod).get());
    }

    @Test
    void aModRunFromItsProjectIsStillAMod() throws Exception {
        assertNotNull(code("Test", "Developed", true, callingMod).get());
    }

    @Test
    void aModIsNamedTheSameFromOneCallToTheNext() throws Exception {
        Supplier<String> mod = code("Test", "First", false, callingMod);

        assertNotNull(mod.get());
        assertEquals(mod.get(), code("Test", "First", false, callingMod).get());
    }

    @Test
    void theModClosestToTheCallIsTheOneNamed() throws Exception {
        Supplier<String> second = code("Test", "Second", false, callingMod);

        assertNotNull(second.get());
        assertEquals(second.get(), code("Test", "First", false, second).get());
    }

    @SuppressWarnings("unchecked")
    private static Supplier<String> code(String group, String mod, boolean builtIn, Supplier<String> called) throws Exception {
        URL classes = ModCode.class.getProtectionDomain().getCodeSource().getLocation();
        PluginClassLoader loader = new PluginClassLoader(null, new PluginIdentifier(group, mod), builtIn, true, classes);
        Class<?> code = loader.loadLocalClass(ModCode.class.getName());
        assertEquals(loader, code.getClassLoader());
        return (Supplier<String>) code.getConstructor(Supplier.class).newInstance(called);
    }
}
