---
title: Saving quests
description: Choose between files and a database, and set it up.
---

OpenQuests saves every quest on disk by default, and there is nothing to set up. A database is there for bigger servers.

| | Files | Database |
| --- | --- | --- |
| Good for | A solo world, a server among friends | Dozens of regular players, thousands of quests |
| Several servers with the same players | No | [Yes](/server/several-servers/) |
| To set up | Nothing | A database and its driver |

## The configuration file

`config.json` is in `mods/MartelStudios_OpenQuests/`. It is created on the first start:

```json title="config.json"
{
  "Storage": { "Type": "Disk", "Path": "quests" },
  "SaveIntervalMinutes": 5
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Storage` | Files | Where quests are saved. |
| `SaveIntervalMinutes` | `5` | Time between two saves. |
| `SyncSeconds` | `5` | How often [servers that share a database](/server/several-servers/) read each other's news. |
| `TeamInvitationHours` | `24` | How long a [team](/openquests/scopes/#teams) invitation lasts. |

## Use a database

PostgreSQL, MySQL, MariaDB and SQLite are supported.

:::caution
Changing the storage does not move the quests already saved. Do it before you open the server.
:::

1. Create a database and a user for OpenQuests.
2. Download the JDBC driver of your database, a `.jar` file, and put it in a `libs/` folder of the server. None is included.
3. Stop the server and edit `config.json`:

```json title="config.json"
{
  "Storage": {
    "Type": "Jdbc",
    "Url": "jdbc:postgresql://localhost:5432/openquests",
    "User": "openquests",
    "Password": "change-me",
    "DriverPath": "libs/postgresql-42.7.4.jar"
  },
  "SaveIntervalMinutes": 5
}
```

4. Start the server. It creates its tables, and stops with a message if it cannot connect.

| Field | Default | Effect |
| --- | --- | --- |
| `Url` | Required | The address of the database. |
| `User`, `Password` | None | Leave them out if the address contains them. |
| `DriverPath` | None | The driver, from the folder of the server. |
| `DriverClass` | Found by itself | Only for a driver that does not declare it. |
| `TablePrefix` | `openquests_` | Start of the name of each table. |
| `PoolSize` | `8` | Connections kept open. |
| `ConnectionTimeoutSeconds` | `10` | How long to wait for one. |
| `CreateSchema` | `true` | `false` if you create the tables yourself. |
| `Dialect` | From the address | Only behind a proxy: `Postgresql`, `Mysql`, `Mariadb`, `Sqlite`, `H2` or `Generic`. |

## Keep the password out of `mods/`

You can put the file anywhere and name it with the `OPENQUESTS_CONFIG` environment variable, or the `openquests.config` system property. It replaces `config.json` entirely. If it cannot be read, the server stops rather than going back to files.

## Read the database

Each quest is one row of `openquests_quest`, and its `data` is JSON. `state` and `completed_at` are columns, so you can count without reading it:

```sql
SELECT asset_id, state, COUNT(*) FROM openquests_quest GROUP BY asset_id, state;
```

Only read. A quest changed by hand can be overwritten by the server that holds it.

## Backups

Save the `quests` folder of the universe, or the database, together with the rest of the universe. Player data and quests go together.
