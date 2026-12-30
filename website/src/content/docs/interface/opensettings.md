---
title: OpenSettings
description: One settings screen for every mod, for players and admins.
---

[OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) puts the settings of your mods in one screen. Type `/settings` or `/osettings`.

![The page of the quest tracker in the settings screen](../../../../../docs/images/opensettings.png)

- **Save** applies your changes, **Cancel** drops them.
- **Reset** forgets your choices on this page and follows the server again.

The **Controls** page lists the keys of your mods, as you bound them.

## Installation

Put OpenSettings and [OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) in `mods/`. OpenQuests and OpenDialogues both need them.

## Players and admins

Each setting is looked up in this order:

1. what the player chose;
2. what the server chose, on pages only admins see, such as **Default quest tracker**;
3. what the mod does by default.

## Several servers

Settings are saved on disk. To share them between servers, use a database in `mods/MartelStudios_OpenSettings/config.json`:

```json title="config.json"
{
  "Storage": {
    "Type": "Jdbc",
    "Url": "jdbc:postgresql://localhost:5432/hytale",
    "User": "hytale",
    "Password": "change-me",
    "DriverPath": "libs/postgresql-42.7.4.jar"
  }
}
```

PostgreSQL, MySQL, MariaDB and SQLite work. No driver is included: download the one of your database and point `DriverPath` to it.

## For mod authors

[Your first settings page](/tutorials/first-settings-page/) goes through it step by step. In short:

Declare your settings, then a page to show them:

```java
public static final Setting<Boolean> SHOW_TIPS = Setting.player("mymod", "show_tips", Codec.BOOLEAN, true);

OpenSettings.get()
    .group("mymod", "mymod.settings.group", 50, null)
    .page("general", "mymod.settings.page.general", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
    .help("mymod.settings.general.help")
    .toggle(SHOW_TIPS);
```

- `Setting.player` is a choice of each player, `Setting.server` one for the whole server.
- A page accepts `toggle`, `dropdown`, `slider`, `text`, `button` and `help`.
- Read a value with `OpenSettings.get().read(player, SHOW_TIPS)`.
- Listen to `SettingsChangedEvent` to react as soon as it changes.
