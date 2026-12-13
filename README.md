# CrossServerChat

[![Build](https://github.com/mrfrenchguy23445/CrossServerChat/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/mrfrenchguy23445/CrossServerChat/actions/workflows/build.yml)

![Java 17+](https://img.shields.io/badge/Java-17%2B-blue)
![BungeeCord](https://img.shields.io/badge/BungeeCord-1.21--R0.4%2B-yellow)
![Velocity](https://img.shields.io/badge/Velocity-3.4.0%2B-00c8ff)
![Gradle](https://img.shields.io/badge/build-Gradle%209.8.1-02303a)
![License](https://img.shields.io/badge/license-provided%20as--is-lightgrey)

A feature-packed, fully cross-server chat plugin for **BungeeCord / Waterfall** and **Velocity**.
It syncs and isolates chat between backend servers, adds channels, moderation, filters,
private messaging, Discord relay and a plugin-messaging API — everything `SimpleProxyChat`
does, and a lot more.

> One shared, platform-independent core (`common`) powers two thin platform modules
> (`bungee`, `velocity`), so behaviour is identical on both proxies.

---

## Table of contents

- [Features](#features)
- [Quick start](#quick-start)
- [Requirements](#requirements)
- [Building](#building)
- [Installation](#installation)
- [Commands](#commands)
- [Permissions](#permissions)
- [Configuration](#configuration)
  - [Channels](#channels)
  - [Formats](#formats)
  - [Server groups & isolated servers](#server-groups--isolated-servers)
  - [Filters & anti-spam](#filters--anti-spam)
  - [Join / leave / switch](#join--leave--switch)
  - [Whisper](#whisper)
  - [Discord](#discord)
- [Placeholders](#placeholders)
- [LuckPerms](#luckperms)
- [Plugin messaging API](#plugin-messaging-api)
- [Project layout](#project-layout)
- [Troubleshooting](#troubleshooting)

---

## Features

**Chat sync & isolation**
- Global cross-server chat with a `Sent From <server>:`-style prefix (fully configurable).
- Channels with three scopes: `GLOBAL`, `GROUP`, `SERVER`.
- Server **groups** — pooled servers share chat only with each other.
- **Isolated** (separated) servers that never see or send network chat (with whitelist/invert mode).
- Per-server display aliases (`survival_nether` → `Survival Nether`).

**Formatting**
- MiniMessage (`<red>`, `<#ff0000>`, `<gradient:...>`, `<bold>`, hover/click) **and** legacy codes (`&c`, `&#ff0000`, `&x&f&f...`).
- Per-permission priority format rules.
- Optional player colour / MiniMessage permissions (with escaping of everything else).

**Moderation & safety**
- Mutes (temporary or permanent, persisted to disk) with reason.
- Chat lock — network-wide or per-server.
- Per-player / per-channel cooldowns.
- Anti-spam: duplicate detection, message rate limiting, caps/shouting detection.
- Word filter and anti-advert filter (literal words + regex), block or replace, with staff notifications.
- Bypass permissions for every check.

**Players**
- Private messages + `/reply`, with social-spy.
- Per-player `/ignore`.
- Per-player channel selection and chat on/off toggle (opt into local-only chat).
- `@mention` highlighting with a ping sound.
- Chat history scrollback (`/csc history [amount]`).
- Full tab-completion for `/csc` subcommands, channel ids, online/muted players.

**Network**
- Join / leave / switch announcements (cross-server), with first-join detection.
- Broadcast command.
- Console mirroring and file logging.
- Discord webhook relay (chat / join / leave / switch), plain or embed.
- Optional LuckPerms prefix/suffix/group (loaded reflectively — no hard dependency).
- Plugin-messaging API for backend plugins (broadcast inject + event forwarding).

---

## Quick start

1. **Build the jars** (Gradle wrapper — no local Gradle needed):

   ```bash
   ./gradlew clean build
   ```

   Ready-to-install jars are produced in `dist/`:
   - `dist/CrossServerChat-Bungee-1.0.0.jar`
   - `dist/CrossServerChat-Velocity-1.0.0.jar`

   > Only these two files are plugins. Any other `.jar` under `build/` is an internal
   > artifact and will **not** load on a proxy.

2. **Install** the jar that matches your proxy into the proxy's `plugins/` folder
   (use the Bungee jar for BungeeCord/Waterfall, the Velocity jar for Velocity).
   Install it **on the proxy only** — backend servers need no plugin.

3. **Start the proxy**, then edit `plugins/CrossServerChat/config.yml` and run
   `/csc reload`. Chat now syncs across every server out of the box; tune channels,
   filters, Discord and permissions from there.

---

## Requirements

- **Java 17+** (built and verified with JDK 25 targeting Java 17 bytecode).
- **BungeeCord / Waterfall** `1.21-R0.4`+ **or** **Velocity** `3.4.0`+.
- Optional: **LuckPerms** for prefix / suffix / group placeholders.

---

## Building

The project uses the Gradle wrapper and needs no local Gradle install:

```bash
./gradlew build
```

Artifacts:

| Platform | Output |
|----------|--------|
| BungeeCord / Waterfall | `bungee/build/libs/CrossServerChat-Bungee-1.0.0.jar` |
| Velocity | `velocity/build/libs/CrossServerChat-Velocity-1.0.0.jar` |

Prebuilt, ready-to-install jars are also provided in [`dist/`](dist):

- `dist/CrossServerChat-Bungee-1.0.0.jar` (Adventure is shaded in — nothing else needed)
- `dist/CrossServerChat-Velocity-1.0.0.jar`

> On BungeeCord the plugin bundles the Adventure text library, because BungeeCord itself
> ships no Adventure. On Velocity, Adventure is provided by the proxy.

---

## Installation

1. Build (or grab the jar from `dist/`).
2. Drop the jar into your proxy's `plugins/` folder:
   - Bungee: `CrossServerChat-Bungee-1.0.0.jar`
   - Velocity: `CrossServerChat-Velocity-1.0.0.jar`
3. Start the proxy. `plugins/CrossServerChat/config.yml` and `messages.yml` are created.
4. Edit the config and run `/csc reload`.

No backend plugin is required for the core cross-server chat — the proxy intercepts and
re-broadcasts chat itself. The [plugin-messaging API](#plugin-messaging-api) is only needed
if you want backend servers to inject or observe network messages.

---

## Commands

All subcommands live under `/crossserverchat`, with aliases `/csc` and `/xsc`.

| Command | Description | Permission |
|---------|-------------|------------|
| `/csc help` | Show help | `crossserverchat.command.help` |
| `/csc reload` | Reload `config.yml` + `messages.yml` | `crossserverchat.command.reload` |
| `/csc broadcast <msg>` | Network-wide broadcast | config `broadcast.permission` |
| `/csc msg <player> <msg>` | Private message | `crossserverchat.command.whisper` |
| `/csc reply <msg>` | Reply to the last private message | `crossserverchat.command.reply` |
| `/csc mute <player> [time] [reason]` | Mute (`30`, `30m`, `2h`, `1d`, `perm`) | `crossserverchat.command.mute` |
| `/csc unmute <player>` | Unmute | `crossserverchat.command.unmute` |
| `/csc mutelist` | List active mutes | `crossserverchat.command.mute` |
| `/csc chatlock <lock\|unlock> [all\|server]` | Lock/unlock chat | `crossserverchat.command.chatlock` |
| `/csc channel [id]` | List or switch channels | `crossserverchat.command.channel` |
| `/csc toggle` | Toggle your proxy chat on/off | `crossserverchat.command.toggle` |
| `/csc ignore <player>` | Toggle ignoring a player | `crossserverchat.command.ignore` |
| `/csc socialspy` | Toggle social spy | `crossserverchat.command.socialspy` |
| `/csc history [amount]` | Replay recent network messages | `crossserverchat.command.history` |
| `/csc servers` | List servers, aliases and groups | `crossserverchat.command.help` |

---

## Permissions

| Node | Grants |
|------|--------|
| `crossserverchat.read` | Receive network chat (only enforced when `chat.require-read-permission: true`) |
| `crossserverchat.chat` | Send network chat (only enforced when `chat.require-chat-permission: true`) |
| `crossserverchat.colors` | Use `&`-colours in chat (when enabled) |
| `crossserverchat.minimessage` | Use MiniMessage tags in chat (when enabled) |
| `crossserverchat.mention` | Ping players with `@name` |
| `crossserverchat.bypass.cooldown` | Ignore chat cooldown |
| `crossserverchat.bypass.spam` | Ignore anti-spam checks |
| `crossserverchat.bypass.filter` | Ignore word/advert filter |
| `crossserverchat.bypass.lock` | Chat while locked |
| `crossserverchat.bypass.mute` | Chat while muted |
| `crossserverchat.bypass.separated` | Chat across isolated servers |
| `crossserverchat.staff` | Receive staff notifications |
| `crossserverchat.notify` | Receive filter / mute notifications |
| `crossserverchat.command.<sub>` | See the command table above |
| `crossserverchat.channel.<id>` | Access a permission-gated channel |
| `crossserverchat.format.<id>` | Match a `formats:` rule |

---

## Configuration

See the fully-commented [`config.yml`](common/src/main/resources/config.yml) and
[`messages.yml`](common/src/main/resources/messages.yml) that ship with the plugin.

### Channels

A channel decides **who receives** a message:

```yaml
channels:
  global:
    scope: GLOBAL          # every server
    format: "&8[&3%server%&8] &7%prefix%&e%player% &9» &7%message%"
    aliases: [ g ]
  local:
    scope: SERVER          # only the sender's own server
    format: "&8[&aL&8] &7%player% &8» &f%message%"
  staff:
    permission: crossserverchat.channel.staff
    scope: GLOBAL
```

Scopes: `GLOBAL` (all servers), `GROUP` (only servers in `group:`), `SERVER` (sender's server).

### Formats

Highest-priority rule whose `permission` the player has (and whose `channel` matches, or is
empty) wins; otherwise the channel's own format is used:

```yaml
formats:
  - priority: 100
    permission: crossserverchat.format.admin
    format: "&8[&cADMIN&8] &8[&3%server%&8] &7%prefix%&c%player% &8» &f%message%"
    channel: ""
```

### Server groups & isolated servers

```yaml
server-groups:
  survival: [ survival, survival_nether ]
  skyblock: [ skyblock, skyblock_island ]

separated-servers: [ creative ]   # never see / send network chat
separated-mode:
  whitelist: false                # true = only servers in the list are networked
```

### Filters & anti-spam

```yaml
filters:
  cooldown-millis: 1000
  anti-spam:
    duplicate-window-seconds: 10
    duplicate-block: true
    max-caps-percent: 70
    min-length-for-caps: 6
    rate:
      max-messages: 5
      window-seconds: 3
  rules:
    word-filter:
      enabled: true
      block: false                # false = replace with `replacement`
      replacement: "***"
      notify-staff: true
      words: [ badword, anotherbadword ]
      regex: []
    anti-advert:
      enabled: true
      block: true
      regex:
        - '(?i)(https?://|www\.)\S+'
```

### Join / leave / switch

```yaml
join-leave:
  join:
    enabled: true
    message: "&8[&a+&8] &e%player% &7joined &8(&f%server%&8)&7. &8(&f%online%&7 online)"
    first-join: "&8[&a+&8] &d&lNEW! &e%player% &djoined for the first time!"
  leave:
    message: "&8[&c-&8] &e%player% &7left."
  switch:
    message: "&8[&b⇄&8] &e%player% &7moved from &c%from% &7to &a%to%&7."
```

### Whisper

```yaml
whisper:
  send: "&8[&dyou &7→ &d%receiver%&8] &f%message%"
  receive: "&8[&d%sender% &7→ &dyou&8] &f%message%"
  social-spy: "&8[&cSPY&8] &7%sender% &7→ &7%receiver%&7: &f%message%"
```

### Discord

One-way webhook relay (no bot token required):

```yaml
discord:
  enabled: false
  webhook-url: "https://discord.com/api/webhooks/..."
  chat-format: "**%server%** %player% » %message%"
  embed: false
  embed-color: "#7B61FF"
```

---

## Placeholders

Available in channel/format/join/leave/switch strings:

| Placeholder | Value |
|-------------|-------|
| `%player%` | Player name |
| `%displayname%` / `%escaped_player%` | Player name (escaped) |
| `%server%` | Server display alias |
| `%original_server%` | Raw server name |
| `%channel%` | Current channel id |
| `%prefix%` / `%suffix%` / `%group%` | LuckPerms meta (empty if absent) |
| `%message%` | The chat message (filtered, escaped) |
| `%online%` | Network player count |
| `%from%` / `%to%` | Switch source / destination (aliases) |
| `%plugin-prefix%` | `messages.yml` prefix |
| `%reason%` / `%duration%` | Mute reason / remaining time |

Colours may be written as MiniMessage or legacy codes in any of these strings.

---

## LuckPerms

Prefix, suffix and primary group are read **reflectively**, so the plugin has no hard
LuckPerms dependency and works fine without it. When LuckPerms is present, `%prefix%`,
`%suffix%` and `%group%` are populated automatically.

---

## Plugin messaging API

Channel: **`crossserverchat:main`** (enabled with `plugin-messaging.enabled: true`).

Payloads use a compact, platform-neutral binary codec (`PluginPayloads`):

```text
byte   type
int    field count          (big-endian)
repeat fieldCount times:
    UTF  key                (2-byte length prefix + modified UTF-8)
    UTF  value
```

| Type | ID | Direction | Fields |
|------|----|-----------|--------|
| `inject` | 6 | backend → proxy | `message`, `player` (optional) |
| `chat` | 1 | proxy → backend | `server`, `alias`, `player`, `uuid`, `channel`, `message`, `mini`, `targets` |
| `join` | 2 | proxy → backend | `player`, `uuid`, `server`, `message`, `mini` |
| `leave` | 3 | proxy → backend | `player`, `uuid`, `server`, `message`, `mini` |
| `switch` | 4 | proxy → backend | `player`, `uuid`, `server`, `from`, `to`, `message`, `mini` |
| `broadcast` | 5 | proxy → backend | `server`, `player`, `message`, `mini` |

**Inject a broadcast** from a backend server — send a `TYPE_INJECT` (6) payload with the
`message` field set to the text you want broadcast network-wide:

```java
byte[] payload = PluginPayloads.encode(PluginPayloads.TYPE_INJECT, Map.of(
        "player", "Notch",
        "message", "Hello network!"));
player.sendPluginMessage(); // send on "crossserverchat:main"
```

The proxy renders and broadcasts it using `broadcast.format`, adds it to history, the
console and the log, exactly like `/csc broadcast`. The shared `PluginPayloads` codec lives
in `common/src/main/java/dev/crossserverchat/common/net/` if you want to reuse it verbatim.

---

## Project layout

```
.
├── build.gradle.kts            # shared config, repositories, resource filtering
├── settings.gradle.kts
├── gradle/wrapper/             # Gradle 9.8.1 wrapper
├── common/                     # platform-independent core (no runtime deps)
│   └── src/main/
│       ├── java/dev/crossserverchat/common/
│       │   ├── chat/           # ChatService, ChatRouter, WhisperService, EventService, ChatHistory
│       │   ├── command/        # CommandDispatcher
│       │   ├── config/         # Config, Messages, YamlSection, channel/filter/format models
│       │   ├── integration/    # DiscordWebhook, ChatLogger, LuckPermsHook (reflection)
│       │   ├── moderation/     # MuteManager, ChatLockManager, CooldownManager, SpamGuard, TextFilter
│       │   ├── net/            # PluginPayloads (wire format)
│       │   ├── platform/       # Network, NetworkPlayer, CommandSource, PluginMessageHandler
│       │   ├── state/          # PlayerPreferences (ignore, channel, spy, toggle)
│       │   └── text/           # Text (MiniMessage+legacy), Placeholders
│       └── resources/          # config.yml, messages.yml (bundled into both jars)
├── bungee/                     # BungeeCord module (shades Adventure)
├── velocity/                   # Velocity module
└── dist/                       # prebuilt plugin jars
```

---

## License

Provided as-is for use on your own network.

---

## Troubleshooting

**`Could not load plugin ... java.lang.NullPointerException: Plugin must have a plugin.yml or bungee.yml`**

You installed the wrong jar. Only the platform jars load on a proxy:

| Proxy | Use this file | Contains |
| --- | --- | --- |
| BungeeCord / Waterfall | `dist/CrossServerChat-Bungee-1.0.0.jar` | `bungee.yml` |
| Velocity | `dist/CrossServerChat-Velocity-1.0.0.jar` | `velocity-plugin.json` |

A jar produced by the root project or the `common` module has no `bungee.yml`/
`plugin.yml` and will fail with this error. Run `./gradlew clean build` and copy the
matching file from `dist/`.
