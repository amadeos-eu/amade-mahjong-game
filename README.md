# amade-mahjong-game

**amade-mahjong-game** is the tile game of the [amadeOS](https://github.com/amadeos-eu/amadeos) desktop: Mahjong solitaire. Take matching pairs of free tiles off a stack of 144 until the table is clear. Built on [amade-game-engine](https://github.com/amadeos-eu/amade-game-engine); runs on other operating systems as well.

![License](https://img.shields.io/badge/license-EUPL--1.2-blue)
![Java](https://img.shields.io/badge/Java-25-orange)

![Mahjong](docs/screenshots/amade-mahjong-game.png)

## Playing

- A tile is **free** when no tile lies on it and its left or its right side is open. **Click** two free tiles that match to take them off. Any flower matches any flower, any season any season.
- A click on a blocked tile makes it shake; a click on the selected tile drops the selection.
- **Hint** (H) shows a pair that can go off, pressed again the next one. Every hint adds 15 seconds to the time.
- **Shuffle** lays the tiles that are left in a new order that can be cleared. It adds 60 seconds and can be undone.
- **Undo** (Ctrl+Z) and **redo** (Ctrl+Y) as far back as the game goes.
- **Every deal can be cleared.** Each deal has a game number: *Game → Restart* plays it again, and *Game → Layout...* (Ctrl+L) chooses a layout and a number.
- When no pair is left, the game asks what to do: undo, restart, shuffle or a new game.
- **Six layouts**: Temple (classic), Pyramid (easy), Butterfly and Bridge (medium), Fortress (hard), all 144 tiles, and Tea House, a quick game with 72.
- **Best times**, ten for each layout (*Game → High Scores...*).
- *View → Highlight Free Tiles* draws blocked tiles darker; *View → Numbers on Tiles* (on at first) puts a small number or letter in the corner of every tile.
- With the keyboard: the arrow keys move a frame between the free tiles, Space or Enter picks the framed tile.

The tiles are drawn in code and grow with the window; their sides take the accent colour of the desktop theme, and the table is green cloth in a light theme and slate in a dark one. Tiles that go off fly up and fade, tiles that come back fade in, and a cleared table sends every tile away on a spiral.

Texts in English, Deutsch, Français, Español and Italiano.

## Files

| What | Where |
|---|---|
| Settings (layout, view options) | `~/.config/amadeos/mahjong/mahjong.properties` |
| Name for high scores | `~/.config/amadeos/mahjong/player.properties` |
| Best times | `~/.local/share/amadeos/games/mahjong/<layout>.scores` |

## Building

```bash
./gradlew test          # the window tests need a display (xvfb-run on servers)
./gradlew run
./gradlew deb           # build/distributions/amade-mahjong-game_<version>_all.deb
./gradlew installToAmadeOs   # copies the package to ../amadeos/config/packages.chroot/
```

With `../amade-game-engine` (and `../amade-commons`) checked out next to this repository, Gradle builds those checkouts instead of the JitPack versions.

## Structure

- `domain`: the rules without user interface. `Layout` (places in half tiles and layers, read from `layouts/*.txt`; which places lie on, beside and under each other), `Board` (the faces, which tiles are left, the free rule, open pairs, copies for undo), `Deal` (deals and shuffles that can be cleared), `Tiles` (the 42 faces and which match), `Place`.
- `repository`: `MahjongSettings`.
- `ui.main`: Model-View-Presenter. `MahjongPresenter` runs the game without Swing (picking, hints, shuffles, undo with the engine's `History`, the clock with its penalties, best times), `MahjongView` is what it needs from the window, `MahjongWindow` implements it, `NewGameDialog` chooses layout and number. Tests drive the presenter through a `FakeView`, without a display.
- `ui.view`: `BoardView` (shows the table, animates every change with the engine's `Tween` and `Animator`, mouse and keyboard), `BoardGeometry` (where the tiles lie at a given size, which tile is under the mouse; tested without a window), `TilePainter` (all tiles in code), `Glyphs` (the Chinese characters as outlines), `LayoutPreview`.

### Deals that can always be cleared

A deal is built backwards: the empty layout is filled two places at a time, and both tiles of a pair must be free at the moment they are laid. Taking the pairs off in the reverse order clears the table. A row only grows at its ends, because a place between two tiles of its row could never be filled. `DealTest` replays every deal backwards to prove it.

### Layouts

Each layout is a small text file in `src/main/resources/eu/amadeos/games/mahjong/layouts/`; the README there explains the format. A new layout needs a file, its id in `Layout.IDS` and its name in the texts.

### The characters on the tiles

amadeOS has no CJK font installed, so the 16 Chinese characters on the tiles are stored as outlines in `glyphs.txt`, made once with `tools/GlyphExport.java` from Noto Serif CJK JP Bold (© Adobe, [SIL Open Font License 1.1](licenses/OFL-noto-serif-cjk.txt)). Everything else on the tiles is drawn in code.

Comments of the form `// --8<-- [start:name]` mark the excerpts the [Game Developer's Handbook](https://docs.amadeos.eu/amade-game-engine/) quotes.
