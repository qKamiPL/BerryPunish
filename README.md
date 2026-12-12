# BerryPunish 1.0.0

Moderation and punishment plugin for **Paper 1.21.11** / **Java 21**, branded for BerrySMP.

## Commands
| Command | Description |
|---|---|
| `/ban <player> [reason]` | Permanent ban |
| `/tempban <player> <time> [reason]` | Temporary ban |
| `/unban <player>` | Remove active ban |
| `/mute <player> [reason]` | Permanent chat mute |
| `/tempmute <player> <time> [reason]` | Temporary chat mute |
| `/unmute <player>` | Remove active mute |
| `/kick <player> [reason]` | Kick an online player |
| `/warn <player> [reason]` | Add warning to history |
| `/history <player>` | Show punishment history |
| `/check <player>` | Check active ban and mute |
| `/punish <player> [reason]` | Open moderation GUI |

Aliases: `/tban`, `/tmute`, `/historia`, `/sprawdz`, `/p`.

Duration formats: `30s`, `10m`, `2h`, `7d`, `1w`, `1d12h`.

## Features
- Permanent and timed ban/mute.
- Active bans are checked on player login; active mutes block public chat.
- Kick and warnings are recorded in history.
- Unban/unmute preserve history and mark punishments as revoked.
- Persistent records in `plugins/BerryPunish/punishments.yml`.
- Exempt and override permissions.
- 27-slot inventory GUI with quick moderation actions.
- Customizable Polish messages and kick/ban screens in `config.yml`.

## Permissions
- `berrypunish.admin` — staff commands and GUI (default: OP).
- Individual permissions: `berrypunish.ban`, `.tempban`, `.unban`, `.mute`, `.tempmute`, `.unmute`, `.kick`, `.warn`, `.history`, `.check`, `.gui` (default: OP).
- `berrypunish.exempt` — protects player from staff without override (default: false).
- `berrypunish.override` — allows punishing exempt players (default: OP).

## Build / install
Requires Java 21 and Maven. GitHub Actions builds the JAR on every push. Put `BerryPunish-1.0.0.jar` into the server's `plugins` folder, then restart Paper 1.21.11.
