package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.command.commands.server.WhoCommand;
import com.hypixel.hytale.server.core.command.commands.utility.UIGalleryCommand;
import com.hypixel.hytale.server.core.command.commands.utility.help.HelpCommand;
import com.hypixel.hytale.server.core.command.system.pages.CommandListPage;
import com.hypixel.hytale.server.core.command.system.pages.UIGalleryPage;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;

import static org.junit.jupiter.api.Assertions.*;

class ShortcutLaunchTest {
    private final ShortcutLaunch launch = new ShortcutLaunch();
    private final ArrayDeque<Runnable> world = new ArrayDeque<>();

    @Test
    void nativeHelpCanReturnOnlyOnceAfterReplacingTheLauncher() {
        long attempt = launch.start();
        launch.replacing(world::add);
        assertTrue(launch.complete(attempt, HelpCommand.class, CommandListPage.class));
        assertFalse(launch.complete(attempt, HelpCommand.class, CommandListPage.class));
    }

    @Test
    void completionWithoutReplacementDoesNotClaimTheNextPage() {
        long attempt = launch.start();
        assertFalse(launch.complete(attempt, WhoCommand.class, MenuPage.class));
        launch.replacing(world::add);
        assertFalse(launch.complete(attempt, WhoCommand.class, CommandListPage.class));
    }

    @Test
    void laterWorldTaskCannotArmAnEarlierReplacement() {
        long attempt = launch.start();
        launch.replacing(world::add);
        world.remove().run();
        assertFalse(launch.complete(attempt, HelpCommand.class, CommandListPage.class));
    }

    @Test
    void supersededAttemptCannotClaimOrCancelTheNewerResult() {
        long first = launch.start();
        long second = launch.start();
        launch.replacing(world::add);
        assertFalse(launch.complete(first, HelpCommand.class, CommandListPage.class));
        assertTrue(launch.complete(second, UIGalleryCommand.class, UIGalleryPage.class));
    }

    @Test
    void thirdPartyPagesMustComeFromTheCommandPlugin() {
        var plugin = new ClassLoader() {};
        var other = new ClassLoader() {};
        var command = proxy(plugin, Runnable.class);
        long first = launch.start();
        launch.replacing(world::add);
        assertFalse(launch.complete(first, command, proxy(other, AutoCloseable.class)));
        world.remove().run();

        long second = launch.start();
        launch.replacing(world::add);
        assertTrue(launch.complete(second, command, proxy(plugin, AutoCloseable.class)));
    }

    @Test
    void modsOnTheServerClasspathAreToldApartByTheirJar() {
        long first = launch.start();
        launch.replacing(world::add);
        assertFalse(launch.complete(first, ShortcutLaunchTest.class, MenuDraft.class));
        world.remove().run();

        long second = launch.start();
        launch.replacing(world::add);
        assertTrue(launch.complete(second, ShortcutLaunchTest.class, ClasspathPage.class));
    }

    private static final class ClasspathPage {}

    private static Class<?> proxy(ClassLoader loader, Class<?> type) {
        return Proxy.newProxyInstance(loader, new Class<?>[] { type }, (instance, method, args) -> null).getClass();
    }

    @Test
    void nativeCommandsRequireTheirOwnPage() {
        long attempt = launch.start();
        launch.replacing(world::add);
        assertFalse(launch.complete(attempt, HelpCommand.class, UIGalleryPage.class));
    }
}
