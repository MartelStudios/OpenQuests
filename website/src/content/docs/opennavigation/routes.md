---
title: Routes and routers
description: Every move, tabs, breadcrumbs and data carried by routes in OpenNavigation.
---

This page completes [Getting started](/opennavigation/getting-started/).

## Every move

All of these are methods of `NavigationService.get()`, and take the player and the router first.

| Method | Effect |
| --- | --- |
| `root(route)` | Starts again from this route and forgets the past. |
| `resume(fresh)` | Goes back to where the player was, or starts from `fresh` the first time. |
| `push(route)` | Goes one step further. |
| `pop()` | Goes back one step. At the start, the player stays there. |
| `navigate(route)` | Goes back to a route already visited and drops what came after. If it is new, pushes it. |
| `replace(route)` | Swaps the current route for another, such as a form for its result. |
| `setActiveTab(tabs, tab)` | Opens a [tab](#tabs). |
| `reload()` | Does not move, but sends the event again, to redraw a screen whose content changed. |

Each returns the route the player is now on. Two methods only look, without any event:

| Method | Returns |
| --- | --- |
| `getRoute()` | Where the player is, or `null`. |
| `search(route)` | This route in the history, or `null`. |

:::note
`replace` takes the place of the last step. On the very first route there is nothing to go back to, so the new route is added after it: use `root` there.
:::

## The event

`RouteChangedEvent` is sent after every move, to the namespace of the route the player **lands on**.

| Method | Gives |
| --- | --- |
| `getPlayer()` | The player. |
| `getReference()` | Their entity, to open a page. Use it at once, do not keep it. |
| `getRouter()` | Which router moved. |
| `getRoute()` | Where the player is now. |
| `getPrevious()` | Where they were, or `null` the first time. |

You only hear about your own routes. If the player goes back from your screen to the one of another mod in the same router, that mod receives the event and draws.

To watch every mod, register with `registerGlobal`. A route that no mod listens to goes to `registerUnhandled`.

## Data on a route

A route can carry any object, to save you from looking it up again when you draw:

```java
Route route = ShopRoutes.item(item.id());
route.setContext(item);
NavigationService.get().push(player, ShopRoutes.ROUTER, route);
```

```java
ShopItem item = event.getRoute().getContext(ShopItem.class); // null if it is something else
```

:::caution
The data is not part of the route's identity. Two routes with the same namespace, name and class are the same place, whatever they carry. Always put the id in the **name**.
:::

You can also extend `StackRoute` with a class of your own and typed fields.

## Tabs

A `TabRoute` holds several routes, one of them open. Each tab keeps its own history: leave a tab, come back, and you are where you left it.

```java
Route weapons = new StackRoute("mymod", "shop:weapons");
Route armor = new StackRoute("mymod", "shop:armor");
TabRoute shop = new TabRoute("mymod", "shop", List.of(weapons, armor), weapons);

NavigationService.get().root(player, ShopRoutes.ROUTER, shop);
NavigationService.get().setActiveTab(player, ShopRoutes.ROUTER, shop, armor);
```

- `push` adds to the open tab.
- Changing tabs is not a step: `pop` does not go back to the last tab, it leaves the group.
- Opening a tab the group does not have throws an exception. `TabRoute.trySetActiveTab` returns `false` instead.
- `getTabs()` lists the tabs in order, to draw the bar.

## Breadcrumbs

Every route knows the one before it. Walk back to build the trail:

```java
Deque<Route> trail = new ArrayDeque<>();
for (Route step = event.getRoute(); step != null; step = step.getPrevious()) {
    trail.addFirst(step);
}
```

When the player clicks a step, `navigate` takes them there. `getDepth()` is the distance from the start, which is 0.

A `TabRoute` is a step of the trail too, just before its open tab. Skip it if you do not want both.

## Several routers

One mod can have as many routers as it needs, such as one for each side of a split screen. Each has its own way back, and `event.getRouter()` tells which one moved.

## Quests on your screens

With OpenQuests, the [`OpenPage`](/openquests/quest-types/#quest-logic) quest asks players to open a page. It works on any screen built this way, without any code: `RouterPattern` matches the router, and `RoutePattern` the route, both written `namespace:name`.

```json
{
  "Type": "OpenPage",
  "RouterPattern": "mymod:shop",
  "RoutePattern": "mymod:shop:item:.*"
}
```

## Real examples

- [The settings screen](https://github.com/MartelStudios/OpenQuests/tree/main/settings/src/main/java/com/martelstudios/opensettings/screen): one route per page.
- [The quest journal](https://github.com/MartelStudios/OpenQuests/tree/main/quests/src/main/java/com/martelstudios/openquests/extension/journal): tabs, breadcrumbs and data on routes.
- [The source of OpenNavigation](https://github.com/MartelStudios/OpenNavigation).
