# SongCraft Instruments

Instruments!?

This mod is a heavily modified continuation of the Genshin Instruments and Even More Instruments! mods. It includes most content from the original mods + many new instruments and features.

## New Features:
**Sounds**
- Added sounds from GW2, FFXIV, Heartopia, Where Winds Meet, and Sky: Children of the Light
- 166 sound types in total across all instruments.
- Many new instrument items including instruments from Guild Wars 2.
- Balanced instrument volume levels and increased range.
- Sound Physics Remastered support.

**Playing**
- Players now have the option to hear their own notes after they reach the server. This allows syncing with other players with high latency.
- Notes can now be manually dampened to shorten them.
- Updated UI for quick access to volume and sound type options while playing music.
- Octave Swap control mode added.
- Heartopia control mode added.
- MIDI sustain pedal support and other MIDI improvements.

**Visuals**
- Added Jianpu and Guild Wars 2 style button icons.
- Customizable note particle system with color set sharing.
- Many new animations.
- Dyeable drum set, keyboard and microphone stand.

**Recording, Looper and Speakers**
- Reworked the record system and added group recording
- Records can be erased to reuse them.
- Updated record import and export commands, with compression that greatly reduces file size.
- Looper volume control.
- Speaker block that can be connected to instruments and looper.
- Looper and speaker boats, rafts and minecarts.

**Mobs and Allay Bands**
- Mobs holding an instrument play a few notes on it now and then.
- Allays and parrots dance to music from players, loopers and speakers.
- Peaceful mobs with nothing better to do stop to watch whoever is playing, and some have unique reactions.
- Allays holding an instrument near a playing looper form a band. Each one takes over a track and plays it on its own instrument.
- Sneak + right-click an allay in a band to switch it to the next free track.

Plus various other minor changes and fixes.

## New Instrument Items:
- **Strings:** Electric Guitar, Bass Guitar, Harp, Cello, Double Bass
- **Winds:** Flute, Xiao, Ocarina, Concertina, Animal Call
- **Percussion:** Drum Set, Drum, Steel Drum, Kalimba, Bell Chimes
- **Keys and Vocals:** Synth, Microphone
- **Guild Wars 2:** Musical Bass Guitar, Musical Verdarach

## Commands / Config:
**Commands**
- `/screcord export <name>` — Saves the held record to your `songcraft_records` folder (see below)
- `/screcord import <name>` — Burns a file from that folder onto the held empty record
- `/screcord files` — Lists your record files. Click the folder name to open the folder
- `/screcord stats` — Shows how many recordings are stored and their size (operators)
- `/screcord cleanup <days>` — Deletes recordings no record has been seen with in that many days (operators)
- `/sccolorimport <code>` — Imports a shared particle color set. Clicking a color set someone shared in chat runs this for you

**Where record files go**

Record files (`.screc`) are saved in a `songcraft_records` folder inside your game folder. The folder doesn't exist until you export a record or run `/screcord files`, so if you can't find it, run `/screcord files` and click the folder name to open it.

| Launcher | Folder |
|---|---|
| Minecraft Launcher | Windows: `%APPDATA%\.minecraft\songcraft_records`<br>Mac: `~/Library/Application Support/minecraft/songcraft_records`<br>Linux: `~/.minecraft/songcraft_records` |
| CurseForge | `Instances\<modpack>\songcraft_records` (right-click the modpack → **Open Folder**) |
| Prism / MultiMC | `instances\<instance>\.minecraft\songcraft_records`, or `minecraft` instead of `.minecraft` on newer Prism (right-click the instance → **Folder**) |
| Modrinth App | `profiles\<profile>\songcraft_records` (folder button on the profile page) |

To import a record someone sent you, put the file in this folder, hold an empty record and run `/screcord import <name>`, using the file name without `.screc`.

**Server config**

In `songcraft_instruments-server.toml`. On Forge and NeoForge, it's in the world's `serverconfig` folder. On Fabric, it's in the `config` folder, for all worlds

- `max_notes` (default `1000000`) — The most notes one record can hold, including imports. -1 for no limit
- `import_operators_only` (default `false`) — Only operators can import records
- `import_daily_limit_kb` (default `10240`) — How much new record data each player can import per 24 hours. Operators are exempt. -1 for no limit
- `looper_per_player` (default `10`) — The most loopers one player can have placed. Operators are exempt. -1 for no limit

## Build / Run
- Compatible with Minecraft 1.20.1 on Forge, NeoForge and Fabric. NeoForge uses the Forge jar
- Requires [GeckoLib](https://modrinth.com/mod/geckolib) 4.4 or newer, and on Fabric also [Fabric API](https://modrinth.com/mod/fabric-api)
- Use Gradle wrapper: `./gradlew build`. The jars are made in `forge/build/libs` and `fabric/build/libs`
- To start the game: `./gradlew :forge:runClient` or `./gradlew :fabric:runClient`
- The code and resources are in three modules: `common` has everything the loaders share, while `forge` and `fabric` have what each of them needs of its own
- In `common`, only the client loads what's in the `client` package. Everything outside of it also runs on servers, so it can't use any client classes. `./gradlew build` checks this

## Credits
- Original [Genshin Instruments](https://github.com/StavWasPlayZ/Genshin-Instruments) mod by StavWasPlayZ
- Original [Even More Instruments!](https://github.com/StavWasPlayZ/Even-More-Instruments) mod by StavWasPlayZ
- Full credits, including the artists of the models and sprites and the source and license of every sound: [CREDITS.md](CREDITS.md)

## License
This mod is based on Genshin Instruments and Even More Instruments!, which are licensed under **GNU GPL v3**.  
This fork's code is also licensed under **GNU GPL v3**.  
Its sounds are not covered by the GPL: each keeps the license or copyright of its source, as listed in [CREDITS.md](CREDITS.md).