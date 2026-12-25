# OpenMenu

Press **K** or run `/omenu`. Change the binding in Hytale's controls if it conflicts with another action. Avoid **O**, which also switches game modes. OpenSettings shows the current binding. The key runs the player command and yields to open custom pages, server pages and windows.

Both reopen the last OpenMenu screen of the session: the menu, or the journal or settings when the player left from there. They open the menu when there is none yet, or when that tab is no longer available.

Escape closes an OpenMenu screen. On any other page opened from one, by a tab or by a shortcut, Escape returns to the screen it was opened from. A shortcut's command must finish on the world thread with its new dismissible page already open, as native `help` and `ui-gallery` do. Commands that only send text leave the menu open.

Closing such a page through its own button closes everything. The key or `/omenu` still finds the way back.

## Tabs

The menu shows every tab as a tile, with the player's shortcuts under them. The journal and the settings show the open tab in the middle of their header with its neighbors in a loop, two on each side at most. The icon on the left opens the menu.

In **OpenSettings > Menu > Organize tabs**, move tabs or add and remove personal shortcuts directly. Each change saves immediately. A shortcut shows its command beside its title. A tab belongs to its mod and cannot be removed, but the eye hides any entry from the menu and the bar, and shows it again. Reset gives back the server's menu and asks twice when shortcuts would be lost.

A mod registers a tab from its setup:

```java
OpenMenu.get().register(new TabSpec("mymod:shop", "mymod.tab.shop", 30, null, "Icons/MyMod/Shop.png"), ShopPage::open);
```

The icon is any image under `Common`, drawn at 64 by 64. Without one the tile shows the theme's mark.

## Tabs of the game

OpenMenu brings two tabs of its own: **Map** opens the world map, in worlds that have one, and closing it leads back to the menu, and **Help** the command list, for players allowed to run `/help`. Hide the ones your server does not need.

## Default menu

In **OpenSettings > Menu > Default tabs**, world editors order the tabs, hide some and add shortcuts for the whole server. Every player sees that menu until their first change, which copies it into their own. Later changes to the default then reach them only after a reset, except for new tabs, which join the end. Reset on this page returns to the tabs in ascending registration priority, breaking ties by stable ID, without shortcuts.

Two permissions, given to every player by default, rule personal menus:

* `openmenu.organize` allows a menu of one's own. Without it the player gets the server's menu, and finds theirs again if the permission comes back.
* `openmenu.shortcuts.use` shows shortcuts, the server's included, and lets the player create some.

`opensettings.page.openmenu.tabs` and `opensettings.page.openmenu.tabs-defaults` open the two pages. The menu leaves out a shortcut whose command the player may not run.

## Server rules

In **OpenSettings > Menu > Commands**, world editors add a command without a leading slash and choose **Allow** or **Deny**. New entries go first. Move entries to change priority or enter the same command again to replace its decision. The first match wins. With no match, player permissions apply.

* **Allow** matches the exact command and arguments. **Deny** on a command name covers its aliases and all arguments. With arguments it blocks that argument string across aliases.
* Use `*` to match everything. For example, put **Allow** `spawn` above **Deny** `*` to restrict shortcuts to that exact command.
* If a stored rule has invalid syntax or an unknown decision, the editor shows a single **Deny** `*` rule. Fix the file before editing to recover the original list. Editing replaces the invalid list.

In OpenMenu's `config.json`, `AllowedCommands` defaults to `["*"]` for player permissions. Existing exact lists remain an additional limit. Use `[]` to disable shortcuts. Commands must exist and pass the player's permission check when added and activated. Hytale executes them as that player and enforces subcommand permissions. No shortcut grants privileges.

## Theme integration

In **OpenSettings > Menu > Themes**, world editors choose the theme of the menu page. It starts on `Classic`. The bar keeps the theme of the screen holding it, and the organizer that of OpenSettings. Give a pack's menu theme the same id as its journal and settings themes so they match.

A pack adds a theme with `Server/OpenMenu/Themes/<Id>.json`:

```json
{
  "Contract": 1,
  "Documents": {
    "Tile": "MyPack/Menu/Tile.ui"
  }
}
```

The keys are `Launcher`, `Tile`, `Shortcut`, `Bar`, `Organize` and `Eye`. A key left out keeps the Classic document. `MenuDocuments` lists the elements each document must keep. List OpenMenu among the pack's `OptionalDependencies`.

The bar also appears in the settings screen and the quest journal. A theme replacing their main document makes room for it with a `PageBar.ui` in `<Id>/Settings/` and `<Id>/Quests/Pages/`. It is appended to the `#Header` of the main document, whose `#Heading` is hidden, and holds `#OpenMenuBar` plus the label standing for what `#Heading` showed: `#BarTitle` for the settings page's name, `#BarCounts` for the number of quests. Without that file the screen keeps its own header and draws no bar.

The organizer document is an inline group inside OpenSettings. Provide the title and command fields, the Add button and `#MenuRows`, which receives the `EntryRow` documents of the settings theme, each with an `Eye` document appended, without a page overlay or save and reset buttons. Include an empty `Label #MenuFeedback` for localized validation errors. The player can correct either field without retyping the other.
