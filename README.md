# Post 200M XP Tracker

A RuneLite plugin that tracks XP you gain in skills that are already at 200M XP.

The game stops awarding real XP at 200M, but the server still reports the XP each
action would have given. RuneLite exposes this as the `FakeXpDrop` event, which this
plugin accumulates per skill and persists per character (RS profile).

## Features

- Overlay showing post-200M XP per skill (persisted total + XP gained this session)
- Totals stored per character, surviving client restarts
- Chat commands:
  - `::200m` — print tracked totals to the chatbox
  - `::200mreset` — reset all totals for the current character
  - `::fakexp <skill> <xp>` — simulate a fake XP drop for testing (must be enabled
    in the plugin config first, e.g. `::fakexp fishing 110`)

## Development

Run `./gradlew run` to launch a RuneLite client with the plugin loaded.
To log in with a Jagex account, follow
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).
