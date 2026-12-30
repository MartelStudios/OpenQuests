---
title: Getting started
description: Add a back button and a memory to your Hytale screens with OpenNavigation.
---

[OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) is a library for mod authors. It remembers where each player is in your interface, so you do not have to.

:::note[Not writing Java?]
You only need to install it: OpenQuests, OpenDialogues, OpenMenu and OpenSettings rely on it. Put it in `mods/`, there is nothing to set up.
:::

## The problem

A Hytale server shows **one custom page at a time**. Opening a second one closes the first. As soon as a screen needs a back button, someone has to remember where the player came from.

OpenNavigation does that, and only that. It never opens or draws a page: it keeps the history, and tells you when to draw.

## Three words to know

| Word | Is |
| --- | --- |
| **Route** | A place in your interface: the shop, an item of the shop. |
| **Router** | The history of one interface. Each player has their own. |
| **Event** | How you learn that a player moved, and must be shown something. |

Here is a player who opens an item, then goes back:

```text
root(shop)          shop
push(item 1a2b)     shop > item 1a2b
pop()               shop
```

## Add it to your mod

Declare it in your `manifest.json`:

```json title="manifest.json"
{
  "Dependencies": {
    "MartelStudios:OpenNavigation": "^2.0.0"
  }
}
```

Then compile against the file published on CurseForge, for example through CurseMaven:

```kotlin title="build.gradle.kts"
dependencies {
    compileOnly("curse.maven:opennavigation-1692713:10196913")
}
```

The last number is the id of the file. Take the one of the version you want from its page on CurseForge.

## A first screen

### 1. Name your router and your routes

```java
public final class ShopRoutes {

    public static final String NAMESPACE = "mymod";
    public static final RouterId ROUTER = new RouterId(NAMESPACE, "shop");

    public static Route shop() {
        return new StackRoute(NAMESPACE, "shop");
    }

    public static Route item(String id) {
        return new StackRoute(NAMESPACE, "shop:item:" + id);
    }
}
```

The namespace is your mod. The name says which place, so a route for one item among many carries the id of that item.

### 2. Move the player

```java
// Open the shop where the player left it, or at its start the first time
NavigationService.get().resume(player, ShopRoutes.ROUTER, ShopRoutes::shop);

// Open an item
NavigationService.get().push(player, ShopRoutes.ROUTER, ShopRoutes.item(id));

// The back button
NavigationService.get().pop(player, ShopRoutes.ROUTER);
```

### 3. Draw when they arrive

Listen to your own namespace, in the `setup()` of your plugin:

```java
getEventRegistry().register(RouteChangedEvent.class, ShopRoutes.NAMESPACE, this::show);
```

```java
private void show(RouteChangedEvent event) {
    Ref<EntityStore> reference = event.getReference();
    Store<EntityStore> store = reference.getStore();
    Player player = store.getComponent(reference, Player.getComponentType());
    if (player == null) return;

    PageManager pages = player.getPageManager();
    if (pages.getCustomPage() instanceof ShopPage page) {
        page.navigatedTo(event.getRoute());
    } else {
        pages.openCustomPage(reference, store, new ShopPage(event.getPlayer(), event.getRoute()));
    }
}
```

`ShopPage` is your own page, and `navigatedTo` your own method that redraws it.

:::tip
Redraw the page that is already open, as above, instead of opening a new one. Opening a page closes the old one, and the player loses their scroll position.
:::

## Good habits

- **Create a new route for each move.** A route holds the history of one player. A `static final` route shared by two players mixes their histories up, which is why `ShopRoutes` uses methods.
- **Start with `root` or `resume`.** The other moves do nothing, and return `null`, on a router that was never started.
- **Move players on their world thread**, where the event is received too.
- **Do not count on it after a disconnection.** The history lasts for the session and is never saved.

## Next step

[Routes and routers](/opennavigation/routes/) covers tabs, breadcrumbs, data on routes and every move.
