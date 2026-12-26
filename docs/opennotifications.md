# OpenNotifications

Plays what takes over the middle of a player's screen one after the other instead of on top of each other.

The game already plays its native titles one after the other, but draws them over the banners of mods. OpenNotifications
puts both in one queue. Installed alone, it holds every native title (zones, goblin breaches, any mod using `EventTitleUtil`)
together with the sound sent right behind it. Mods that draw their own banner join the queue through the API.

## Announcing from a mod

Name `MartelStudios:OpenNotifications` in your manifest, then submit an `Announcement`:

```java
AnnouncementHandle handle = OpenNotifications.get().announce(playerId, new Announcement() {
    @Override
    public long durationMillis() {
        return 4000; // fades included, 30 seconds at most
    }

    @Override
    public void show(PlayerRef player) {
        // draw your banner and play its sound; take it down yourself after 4 seconds
    }

    @Override
    public void hide(PlayerRef player) {
        // take it down now: it was cancelled while on screen
    }
});
```

`show` and `hide` run on the world thread of the player. A native title sent from `show` is shown at once.
Without a banner of your own, `Announcement.title(...)` makes one from a native title and a sound.

`handle.cancel()` drops an announcement still waiting, hides one on screen, and does nothing once it is over.
An announcement starts 50 ms after it was submitted, so one cancelled in the same call is never seen.

## Rules of the queue

- One queue per player, first in, first out.
- An announcement still waiting after 15 seconds is dropped.
- An announcement whose `show` throws leaves its turn to the next.
- A player between two worlds is told once they arrive, within the same 15 seconds.
- A native title holds the screen for 30 seconds at most, even one its mod means to hide later.

## Limits

- Banners drawn without the API are not seen by the queue.
- The packet of a sound does not name its title. The first 2D sound sent within 50 ms of a held title, from the
  same thread, waits with it. A sound sent before its title plays early.
- `HideEventTitle` does not say which title it means. OpenNotifications finds the mod that sent it, drops the last title of
  that mod still waiting, and otherwise lets it through unless the screen shows the title of another mod or of an
  announcement. Cancel your own announcement with its handle, never with this packet.
- A native title shown by the game, from a zone or a JSON interaction, belongs to no mod: any mod can hide it on
  screen, none can drop it while it waits.
- A native title sent again to update itself, such as a countdown, is queued like any other and falls behind. Draw it in
  one announcement instead.
- Camera effects sent with a native event are not held.
