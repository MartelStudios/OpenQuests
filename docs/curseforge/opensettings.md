# OpenSettings

⚙️ **One settings screen for every mod on your Hytale server.**

Type `/settings` and every mod that uses OpenSettings shows its pages in one screen: players change their own choices, admins change the server's. The screen follows your server's theme, whichever mod brings it.

[![Discord](https://img.shields.io/badge/Discord-Join%20Server-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/vtgfpA9nPQ) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MartelStudios/OpenQuests)

***

## 🎨 Want a different theme?

Give the settings screen another look. Click a theme to open its page.

[![Cinematic Theme: gold on black](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/cinematic-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-cinematic-theme) [![Neon Theme: neon blue over dark mist](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/neon-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-neon-theme)

***

## ✨ What you get

🧭 **One command, every mod.** Each mod is a group on the left, its pages under it. [OpenQuests](https://www.curseforge.com/hytale/mods/openquests) brings its quest tracker and its themes, [OpenDialogues](https://www.curseforge.com/hytale/mods/opendialogues) its default display and its NPC death messages.

👤 **Players and admins on the same screen.** A player sees only the pages meant for them. Admin pages, such as the server's theme, stay hidden from everyone else.

✅ **Save, cancel, reset.** Changes wait for Save. Reset hands a page back to the server's defaults.

🎨 **Dressed by themes.** Toggles, dropdowns, sliders, text fields and buttons are drawn by the server's theme, so a theme maker styles every mod's page at once.

💾 **Kept where you want.** Choices are saved as JSON under the server, or in a database shared by several servers.

🈯 **English and French included.**

***

## 🛠️ For server owners

### Installing

Drop **OpenSettings** and [OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) in `mods/`. The mods that need it list it as a dependency, so CurseForge installs it with them.

### Commands

| Command                | Effect                                                   | Granted to                     |
| ---------------------- | -------------------------------------------------------- | ------------------------------ |
| <code>/settings</code> | Opens the settings screen, also <code>/osettings</code>  | <code>hytale:Adventurer</code> |

Each admin page has a permission node of its own, `opensettings.page.<mod>.<page>`, granted to <code>hytale:WorldEditor</code> by default.

### Storage

Choices are saved under `mods/MartelStudios_OpenSettings/` with nothing to set up. To share them between servers, use a database in `mods/MartelStudios_OpenSettings/config.json`:

```
{
  "Storage": {
    "Type": "Jdbc",
    "Url": "jdbc:postgresql://localhost:5432/opensettings",
    "User": "opensettings",
    "Password": "…",
    "DriverPath": "libs/postgresql-42.7.4.jar"
  }
}
```

PostgreSQL, MySQL, MariaDB and SQLite are supported; drop your database's driver beside the server.

***

## 💻 For developers

Declare a setting, show it on a page, read it where you need it:

```
public static final Setting<Boolean> SHOW_TIPS = Setting.player("mymod", "tips", Codec.BOOLEAN, true);

OpenSettings.get().group("mymod", "mymod.settings.group", 50, null)
            .page("general", "mymod.settings.page.general", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
            .toggle(SHOW_TIPS);

boolean show = OpenSettings.get().read(playerRef, SHOW_TIPS);
```

A player's choice falls back to the server's, then to the declared default. Listen to `SettingsChangedEvent` on your namespace to react when a page is saved. Labels are translation keys, `mymod.settings.<key>` by convention.
