---
title: OpenNotifications
description: Show banners one after the other instead of on top of each other.
---

[OpenNotifications](https://www.curseforge.com/hytale/mods/opennotifications) keeps big announcements from covering each other. Entering a zone while a quest ends? The player sees one banner, then the other.

There is nothing to set up. Put it in `mods/`: OpenQuests needs it, and it also works alone, with the titles of the game and of any mod that uses them.

## For mod authors

Titles sent with the game's own `EventTitleUtil` are queued without any change. If you draw your own banner, submit it:

```java
AnnouncementHandle handle = OpenNotifications.get().announce(playerId, new Announcement() {
    @Override
    public long durationMillis() {
        return 4000; // fades included, 30 seconds at most
    }

    @Override
    public void show(PlayerRef player) {
        // draw your banner and play its sound, then take it down yourself after 4 seconds
    }

    @Override
    public void hide(PlayerRef player) {
        // cancelled while on screen: take it down now
    }
});
```

Name `MartelStudios:OpenNotifications` in the dependencies of your manifest. `Announcement.title(...)` makes an announcement from a native title and a sound, and `handle.cancel()` withdraws one.

- Each player has their own queue, first in, first out.
- An announcement still waiting after 15 seconds is dropped.

The [technical notes](https://github.com/MartelStudios/OpenSeries/blob/main/docs/opennotifications.md) list the finer rules and limits.
