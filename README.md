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
- `/screcord files` — Lists your record files. Hover over the folder name to see the full path, or click it to open the folder
- `/screcord stats` — Shows how many recordings are stored and their size (operators)
- `/screcord cleanup <days>` — Deletes recordings no record has been seen with in that many days (operators)
- `/sccolorimport <code>` — Imports a shared particle color set. Clicking a color set someone shared in chat runs this for you

**Where record files go**

Record files (`.screcord`) are kept in a `songcraft_records` folder inside your game folder. Which folder that is depends on your launcher:

- **Minecraft Launcher:** `%APPDATA%\.minecraft\songcraft_records` (Windows), `~/Library/Application Support/minecraft/songcraft_records` (Mac), `~/.minecraft/songcraft_records` (Linux)
- **CurseForge:** `curseforge\minecraft\Instances\<modpack name>\songcraft_records`. Right-click the modpack in CurseForge and pick **Open Folder** to get there
- **Prism / MultiMC:** `instances\<instance name>\.minecraft\songcraft_records` (or `minecraft` on newer Prism). Right-click the instance and pick **Folder**
- **Modrinth App:** `profiles\<profile name>\songcraft_records`. Use the folder button on the profile page

The folder gets made the first time you export, or when you run `/screcord files`. To import a record someone sent you, drop the file in there and run `/screcord import <name>` while holding an empty record.

**Server config**
- `max_notes` (default `1000000`) — The most notes one record can hold, including imports. -1 for no limit
- `import_operators_only` (default `false`) — Only operators can import records
- `import_daily_limit_kb` (default `10240`) — How much new record data each player can import per 24 hours. Operators are exempt. -1 for no limit
- `looper_per_player` (default `10`) — The most loopers one player can have placed. Operators are exempt. -1 for no limit

## Build / Run
- Use Gradle wrapper: `./gradlew build`
- Compatible with Minecraft 1.20.1 Forge and NeoForge

## Credits
- Original [Genshin Instruments](https://github.com/StavWasPlayZ/Genshin-Instruments) mod by StavWasPlayZ
- Original [Even More Instruments!](https://github.com/StavWasPlayZ/Even-More-Instruments) mod by StavWasPlayZ
- Full credits, including the artists of the models and sprites and the source and license of every sound: [CREDITS.md](CREDITS.md)

## License
This mod is based on Genshin Instruments and Even More Instruments!, which are licensed under **GNU GPL v3**.  
This fork's code is also licensed under **GNU GPL v3**.  
Its sounds are not covered by the GPL: each keeps the license or copyright of its source, as listed in [CREDITS.md](CREDITS.md).