---
title: OpenMenu
description: One key for the journal, the map, the settings and your own shortcuts.
---

[OpenMenu](https://www.curseforge.com/hytale/mods/openmenu) gathers the screens of your mods in one menu.

![The menu with four tabs and three shortcuts](../../../../../docs/images/openmenu.png)

Press **K**, or type `/omenu`. It opens the last screen you used. You can change the key in Hytale's controls.

## Installation

Put OpenMenu, [OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) and [OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) in `mods/`. **Map**, **Settings** and **Help** are there from the start. OpenQuests adds the **Journal**.

The journal and the settings then show the other tabs in their header:

![The journal with the tabs of the menu in its header](../../../../../docs/images/openmenu-bar.png)

## For players: arrange your menu

Open **Settings > Menu > Organize tabs** to move tabs, hide them with the eye, or add a shortcut to a command such as `/spawn`. Changes are saved at once. **Reset** brings back the menu of the server.

![The page where players move tabs and add shortcuts](../../../../../docs/images/openmenu-organize.png)

A shortcut never gives extra rights: it only runs commands the player can already use.

## For admins

| Page of **Settings > Menu** | Sets |
| --- | --- |
| **Default tabs** | The menu of players who have not changed theirs. |
| **Commands** | Which commands can become shortcuts. |
| **Themes** | The look of the menu. |

### Limit the shortcuts

In **Commands**, each rule allows or denies a command. The first match wins, from top to bottom, and `*` matches everything. To allow only `/spawn`:

1. **Allow** `spawn`
2. **Deny** `*`

**Allow** matches the exact command with its arguments. **Deny** on a command name covers its shortcuts and all its arguments.

### Permissions

Every player has these by default:

| Permission | Lets players |
| --- | --- |
| `openmenu.organize` | Have a menu of their own. |
| `openmenu.shortcuts.use` | See and create shortcuts. |

## For mod authors

Register a tab from your plugin's `setup()`:

```java
OpenMenu.get().register(new TabSpec("mymod:shop", "mymod.tab.shop", 30, null, "Icons/MyMod/Shop.png"), ShopPage::open);
```

To give your screen a back button, build it on [OpenNavigation](/opennavigation/getting-started/).

The icon is any picture under `Common/`, drawn at 64 by 64. To give the menu a new look, read the [theme section of its README](https://github.com/MartelStudios/OpenQuests/blob/main/menu/README.md#theme-integration).
