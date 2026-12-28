# Translations

The 12 translated lang files in `common/src/main/resources/assets/songcraft_instruments/lang/` are built from the sources in `src/` here. Edit the source, not the built file.

```
python tools/lang/build_lang.py          # rebuild every language and check it
python tools/lang/build_lang.py --check  # only check the built files
```

The build stops on any English text that has no translation. That way a new or changed key in `en_us.json` shows up as a list of what each language still needs. The check fails on missing or extra keys, and on `%s`, `%1$s`, `%%` or line breaks that differ from English.

## Source file layout

- `by_value`: English text → translation. Text that repeats ("Sound", credit lines) is translated once.
- `base`: instrument name → translation, used for sound names like `Violin (Sky)`. The `(tag)` stays as it is.
- `by_key`: a translation for one key only. Use it where the same English needs different words, for example "Keyboard" as the instrument and as the computer keyboard. Also use it for a game's official name, like FF14's Japanese "Lute" (スチールギター).
- `keep`: English text that stays in English (names, notation letters).

## Where the official names came from

- **Vanilla Minecraft** (boats, minecarts, Allay, note block, Options > Controls > Key Binds): the game's own lang files in the Gradle asset cache (`~/.gradle/caches/forge_gradle/assets`, index `5.json`).
- **Genshin Impact** (Windsong Lyre, Floral Zither, Vintage Lyre, Arataki's drum, Nightwind Horn, Ukulele, Djem Djem Drum, People of the Springs, Repertoire of Myriad Melodies, The Forest Will Remember): the game's text maps, via the DimbreathBot/AnimeGameData mirror on GitHub. Genshin has no Polish or Ukrainian version, so those two languages use normal translations.
- **Final Fantasy XIV** performance instruments (Japanese, German, French): the `Perform` sheet on v2.xivapi.com.
- **Guild Wars 2** items (German, Spanish, French): the language links on wiki.guildwars2.com. The horn is "Marriner's Horn" (named after a character), not "Mariner's".
- Sky, Heartopia and Where Winds Meet had no source that could be reached, so their sound names are normal translations.

## Language conventions

- German and Polish call the note B "H", so the "Note B" key bind is "Ton H" / "Nuta H".
- French, Spanish, Portuguese and Turkish key binds show the solfège name too, for example "Note C (do)".
- Russian, Ukrainian, Polish and Turkish use "Label: %s" wording, so a number never needs a plural ending or case suffix.
- The Record button is 120 px wide, including the " (R)" key hint. Keep Record, Group Record and Stop to about 16 Latin characters.