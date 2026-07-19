# Post 200M XP Tracker

A RuneLite plugin that tracks XP you gain in skills that are already at 200M XP.

The game stops awarding real XP at 200M, but the server still reports the XP each
action would have given. RuneLite exposes this as the `FakeXpDrop` event, which this
plugin accumulates per skill and persists per character (RS profile).

## Features

- Sidebar panel showing post-200M XP per skill (persisted total + XP gained this
  session), with a reset button
- XP/hr per skill, XP Tracker style: idle gaps beyond a configurable cutoff
  (default 3 minutes) don't count against the rate
- Optional on-screen overlay with the same totals (off by default)
- Totals stored per character, surviving client restarts
- Chat commands:
  - `::200m` — print tracked totals to the chatbox
  - `::200mreset` — reset all totals for the current character

## Development

Run `./gradlew run` to launch a RuneLite client with the plugin loaded.
To log in with a Jagex account, follow
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).
