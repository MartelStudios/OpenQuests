---
title: Several servers
description: Share players, quests and teams between servers with one database.
---

Servers that use the same [database](/server/storage/#use-a-database) share everything: a player finds their quests on each of them, and a [server-wide goal](/openquests/scopes/#the-whole-server) counts the actions of all.

## Set it up

1. Give every server the same `Storage` in `config.json`, `TablePrefix` included.
2. Install the **same version** of OpenQuests everywhere, with the same quest packs.

Servers need no name and do not have to know each other.

:::caution
Update all the servers together. An older version loses the team data that a newer one wrote.
:::

## What players notice

- **Changing server:** the new one waits for the old one to save, then takes over. Quests are never read half saved.
- **Shared quests:** progress made elsewhere shows within a few seconds. `SyncSeconds` sets that delay, 5 by default.
- **Rewards:** each is paid once, even if the player was on another server when the quest ended.

## If a server crashes

Its players are free to join another one within a minute. What was not saved yet is lost, as with a single server.

## What stays on one server

A world lives on one server, so the quests shared by a [world](/openquests/scopes/#a-world) do too.

Settings are saved by OpenSettings, in [its own database](/interface/opensettings/#several-servers).
