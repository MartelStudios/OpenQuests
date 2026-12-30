---
title: Your first settings page
description: Let players and admins configure your mod in the settings screen.
---

You will add a page to `/settings` with two choices for each player, and one for the whole server. This tutorial is for Java mods.

![A settings page, with a toggle, a list and two sliders](../../../../../docs/images/opensettings.png)

## 1. Depend on OpenSettings

```json title="manifest.json"
{
  "Dependencies": {
    "MartelStudios:OpenSettings": "^1.3.0"
  }
}
```

Compile against its file on [CurseForge](https://www.curseforge.com/hytale/mods/opensettings), for example with `compileOnly("curse.maven:opensettings-1863114:<file id>")`.

## 2. Declare your settings

A setting has an owner, a name, a type and a default value:

```java title="MySettings.java"
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;

public final class MySettings {

    public static final String NAMESPACE = "mymod";

    public static final Setting<Boolean> SHOW_TIPS = Setting.player(NAMESPACE, "show_tips", Codec.BOOLEAN, true);
    public static final Setting<Integer> TIP_SECONDS = Setting.player(NAMESPACE, "tip_seconds", Codec.INTEGER, 5);
    public static final Setting<String> WELCOME = Setting.server(NAMESPACE, "welcome", Codec.STRING, "Welcome!");

    private MySettings() {}

    public static void register() {
        var group = OpenSettings.get().group(NAMESPACE, "mymod.settings.group", 50, null);

        group.page("tips", "mymod.settings.page.tips", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
             .help("mymod.settings.tips.help")
             .toggle(SHOW_TIPS)
             .slider(TIP_SECONDS, 1, 30, 1);

        group.page("server", "mymod.settings.page.server", 1, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .text(WELCOME);
    }
}
```

- `Setting.player` is a choice of each player, `Setting.server` one value for everybody.
- The number after the name of a group or a page is its place in the list.
- The last argument of a page is who sees it: here everyone, then admins.

Call `MySettings.register()` in the `setup()` of your plugin.

## 3. Name everything

The labels of settings are translation keys too. In your `mymod.lang`:

```ini title="Server/Languages/en-US/mymod.lang"
settings.group=My mod
settings.page.tips=Tips
settings.tips.help=Short hints shown while you play.
settings.page.server=Server
settings.show_tips=Show tips
settings.tip_seconds=Seconds on screen
settings.welcome=Welcome message
```

The label of a setting is found by itself: `<namespace>.settings.<name>`, so `mymod.settings.show_tips` here.

## 4. Use the values

```java
if (OpenSettings.get().read(player, MySettings.SHOW_TIPS)) {
    int seconds = OpenSettings.get().read(player, MySettings.TIP_SECONDS);
    showTip(player, seconds);
}

String welcome = OpenSettings.get().readServer(MySettings.WELCOME);
```

`read` gives what the player chose, or what the server set, or your default.

## 5. React to a change

```java
getEventRegistry().register(SettingsChangedEvent.class, MySettings.NAMESPACE, event -> {
    if (event.getChanged().contains(MySettings.WELCOME)) refreshWelcome();
});
```

`event.getPlayer()` is the player who changed their choices, or `null` when the server's values changed.

## Go further

- `dropdown(setting, options)` offers a list. `Options.of(MyEnum.class, value -> "mymod.option." + value)` makes one from an enum.
- `button(label, action)` runs your own code.
- A page for admins can also set the default of a **player** setting: put the same setting on a page of `hytale:WorldEditor`.
