# Audio

Everything the game plays is made by the game itself: synthesised sound effects, the composed soundtrack and the
rain and wind loops. There are no recorded samples. As of v0.1.28 all of it goes through one mixer and one output.

Hear the whole soundtrack so far (60 pieces, v0.1.12 to v0.1.129): **[Marshintine: Volume Alpha](https://youtu.be/e94DgVthQuQ)**.

## The mixer (`MarshintineAudioMixer`)
The mix runs in floating point at `RATE` (22,050 Hz, the rate the soundtrack is rendered at) on one daemon thread
(`marsh-audio-mixer`, high priority). Each call to `mix(l, r, n)` adds, in order:

| Source | How it is mixed |
|---|---|
| Music A, Music B | two `Voice` slots so a piece can cross-fade into the next; gain glides over ~30 ms |
| Jukebox | a `Voice` placed by direction (equal-power pan) and dulled through walls (one-pole low-pass plus a gain cut) |
| Sound effects | one-shot mono `Sfx` voices from `playSfx(samples, rate, gain[, pan])`, resampled linearly from their own rate; at most `MAX_SFX` = 40, past that the oldest fade out over ~4 ms |
| Streams | `Stream.add(l, r, n)` callbacks (rain and wind); a stream that returns false or throws is removed |

Then every sample passes the soft limiter: transparent below 0.8, a tanh knee above, never reaching 1.0.
`playSfx` and `addStream` never block; new effects wait in a lock-free queue until the next mix step.

## Output
`run()` opens one `SourceDataLine`, trying 48 kHz, then 44.1 kHz, then 22.05 kHz, always 16-bit stereo. The
`Upsampler` converts the 22,050 Hz mix to the device rate with Catmull-Rom (cubic Hermite) interpolation, mixing
256 frames at a time so a new sound starts within about 12 ms. Each output sample gets triangular dither of about
one 16-bit step before it is rounded.

| Output buffer option | Windows and Linux | macOS |
|---|---|---|
| Small | 50 ms | 90 ms |
| Normal (default) | 90 ms | 140 ms |
| Large | 250 ms | 250 ms |

Changing the option sets `reopen`; the thread closes the line and opens it again with the new size.
`outputText()` reports what is in use, such as "48 KHZ 16-BIT STEREO". With no sound device the mixer runs on a
timer at the mix rate, so music timing and the tests behave the same.

## Sound effects (`SoundEngine`)
Effects are made on a single worker thread (`synth`, water, crackle, drone, rain bursts, melody, cave ambience) as
float arrays in -1..1, then `playBuffer` fades the first 2 ms and the last 4 ms (`declick`) and hands them to the
mixer. Volumes: each effect is scaled by its slider (Blocks and ambient, Mobs, Weather, Music) and the master
volume. `crackleBuffer`, `droneBuffer` and `waterSamples` still return 8-bit views of the same sounds for the older
tests; the game never plays those.

## Rain and wind
`MarshintineRainAudio` and `MarshintineWindAudio` build a seamless loop once (noise shaped and low-passed,
crossfaded at the seam) and register a `Stream` while there is rain, or wind at altitude. The stream glides its
gain (and for rain a cover low-pass) towards the target and removes itself after half a second of silence.

## Music
`MarshintineMusicDirector` picks pieces by mood (day, night, cave, Veil, Hollow) and plays them in the music slots;
see the Version History for the soundtrack releases (v0.1.12, v0.1.16, v0.1.23).

## Tests
`V0116MusicAndAudioTest` (limiter, pan, cross-fades, the director) and `V0128AudioTest` (no line per sound, no
8-bit output, 200 simultaneous sounds without clipping, voices played together, resampler accuracy of more than
50 dB, pitch kept at 48 kHz, no clicks, rain and wind streams joining and leaving, declick).


## The cathedral bell (v0.1.37)
`SoundEngine.bellFloat(rate, gain, near)`: three strokes 3.2 s apart of eight inharmonic partials (ratios 0.5, 1,
1.2, 1.5, 2, 2.52, 3, 4.07 of 196 Hz) with decays from 5.5 s down to 0.6 s; near bells add a 20 ms clapper knock;
far bells drop partials above 2.6x and pass through a one-pole low-pass. Played through the mixer at
`bellVolume(distance)`.

## Skysong: the Sky's music (v0.1.114)

The Sky has a soundtrack of its own. Its pieces play only there, and the Highlands' and the Hollow's never do.
`MarshintineMusicDirector.sky` is set while you are in the Sky, and `choose` keeps the two sets apart.

Two new instruments, both built from sine partials like the rest:

- **Sub bass** (`Inst.SUB`): a deep sine with a touch of octave, a slow swell, a gentle breathing and a long fade.
  It is the low warmth under the lullabies.
- **Pluck** (`Inst.PLUCK`): a soft synth note whose odd harmonics die first, with two voices a hair apart. It leads
  the bright pieces.

Three new accompaniment patterns: `lullaby` (a sub bass swelling under each chord, with a few soft high piano notes),
`skip` (a pluck bouncing in swung eighths over a short sub bass) and `glide` (a held sub bass with pluck chimes
climbing the chord).

| Piece | Key and tempo | Mood |
|---|---|---|
| Isles Asleep | A Lydian, 54 | day, a sub-bass lullaby |
| Windward | C Mixolydian, 96 | day, bouncing pluck |
| The Cloudbank | D major, 50 | day, slow and warm |
| Zephyrite Glow | B Dorian, 70 | day, gliding chimes |
| Under the Glowvines | G minor, 52 | night lullaby |
| Eon's Last Light | E Lydian, 46 | night, sparse |

Music discs (items 596 to 599, jukebox states 15 to 18):

- Featherfall (Sky Crypts, outposts)
- Lullaby for the Eloyion (the Shattered Tower)
- The Knights of Yemora (the Archive of Yemora)
- Through the Sky Gate (Temples of Eon)

Every note is written by the game, and no existing tune is used. V01114SkysongTest runs 15 checks.

## Soundscapes I: Under the Hill (v0.1.126)

The first of the Soundscapes releases gives the caves and the deep music of their own, built for the dark.

**The drone** (`Inst.DRONE`) is a new instrument: three slightly detuned voices of soft, saw-like harmonics. Their brightness rises and falls over many seconds, so a held note seems to breathe. It swells in slowly and fades out slowly, and it keeps below 3.2 kHz so it stays dark.

Two new accompaniment patterns use it:

- `drone`: the drone holds the root and fifth for the whole chord, with a soft sub bass under it and one to three pluck notes falling at random like drips in a cave. The tune itself is played on the pluck.
- `heartbeat`: a held drone, with two low sub thumps to every bar, like something large breathing in the rock.

**Pieces.** These play underground and join the existing cave and deep pieces:

| Piece | Where | Mode | Pattern |
|---|---|---|---|
| Drip Stone | caves | Aeolian, 50 bpm | drone |
| The Long Dark | caves | Phrygian, 44 bpm | heartbeat |
| Roots of the Mountain | deep (below Y -20) | Dorian, 46 bpm | drone |
| Where the Light Ends | deep | Aeolian, 40 bpm | heartbeat |

**Discs.**

- Under the Hill (item 629, jukebox state 19): mineshaft and geode chests.
- Stone Lullaby (item 630, jukebox state 20): dwarven galleries and deep spheres.

Every note is written by the game, and no existing tune is used. V01126UnderTheHillTest runs 24 checks.

## Soundscapes II: The Hollow Breathes (v0.1.127)

The Hollow's music was built on the piano. It now has four pieces built on the drone and the sub as well. They play only in the Hollow, like the rest of its music, and they lean towards the biomes in their tags:

| Piece | Hollow biomes | Mode | Pattern |
|---|---|---|---|
| Spore Drift | Sporewood, Mouldfen | Dorian, 48 bpm | drone |
| The Barrens Breathe | Barrens, Basalt Spires | Phrygian, 42 bpm | heartbeat |
| Gloam | Gloomcap | Aeolian, 46 bpm | drone |
| Between Void and Light | anywhere in the Hollow | Lydian, 38 bpm | heartbeat |

**Discs.** These join the Soundscapes disc run (`MarshintineMusic.FIRST_DEEP_DISC`, `DEEP_DISC_COUNT` = 4):

- Escoterra (item 631, jukebox state 21): Hollow ruins and the Abyss's resting places.
- Five Lanterns (item 632, jukebox state 22): Hollow reliquaries and the cathedral, for the five knights of Yemora.

V01127HollowBreathesTest runs 17 checks.

## Soundscapes III: Mist and Silver (v0.1.128)

Until now the Misty Veil had a single piece, Silver Veil. It now has three more, kept in `MarshintineSoundtrack.VEIL`. Like Silver Veil, they play only in the Veil.

**A new accompaniment pattern, `tide`.** The drone holds the root over a soft sub. Eight pluck notes then rise up the chord and fall back, sweeping across the stereo field from left to right, like a slow tide coming in and going out.

| Piece | Mode | Pattern |
|---|---|---|
| The Grey Tide | Phrygian, 46 bpm | tide |
| Skeer Glass | Lydian, 52 bpm | tide |
| What the Mist Keeps | Aeolian, 40 bpm | heartbeat |

**Disc.** Silver & Salt (item 633, jukebox state 23). The Veil has no chests, so the disc comes from its two bosses (the Cairn Colossus and the Loch Leviathan, a 50% chance each) and, rarely, from fishing in the Veil.

V01128MistAndSilverTest runs 13 checks.

## The living land (`MarshintineAmbience`, v0.1.130)
Under the music sits a quiet bed of sound chosen from the same place tags the music director builds, so the two always
agree. Each bed is an 8-second seamless loop synthesised once: moor wind, loch lapping, sea surf, forest leaves, snow
hush, cave rumble, the Hollow's beating hum, the Veil's shimmer and the Sky's thin wind. One mixer stream plays the
current bed and fades out the last over about four seconds. Every 18 to 58 seconds a call may sound over it, panned
at random: a curlew or songbird on the moor and by the water by day, songbirds in the woods, an owl on the moor or in
the woods at night, gulls by the sea, drips in caves. Rain keeps the birds quiet. The Hollow, the Veil, the Sky and the
snow have no calls. Loudness follows the Weather slider and the master volume; calls carry subtitles.

## Every piece (v0.1.133)
Sixty-one pieces in all, every one composed by the game. The four first discs (v0.1.12) are Heather on the Brae, Haar over Loch Brannoch, The Clachan Reel and Song of the Standing Stones.

- **The Highlands** (played by the director by day and night, by place): Dawn Over the Loch, Heather & Stone, Highland Drift, Above the Cloud Deck, Starlight & Aurora, Lanterns in the Deep, Forges of the Ancients, Silver Veil.
- **Highland nights** (after dark only): Peat Smoke & Stars, The Loch at Midnight, Owl Light.
- **Under the hill** (caves and the deep): Drip Stone, The Long Dark, Roots of the Mountain, Where the Light Ends.
- **The Misty Veil** (the Veil only): The Grey Tide, Skeer Glass, What the Mist Keeps.
- **The Hollow** (the Hollow only): Mould & Mist, The Sporewood, Gloomcap Lanterns, Bones of the Barrens, Basalt Spires, The Warden Waits, Vespers in the Void, Ardcraig Without Lamps, The Regent's Court, Spore Drift, The Barrens Breathe, Gloam, Between Void and Light.
- **The Sky** (the Sky only): Isles Asleep, Windward, The Cloudbank, Zephyrite Glow, Under the Glowvines, Eon's Last Light.
- **Highland discs** (jukebox discs): Dwarven Echoes, Peat & Rain, Currach Waltz, Glassmaker's Lullaby, Baa in the Heather, Northern Lights.
- **Hollow discs** (jukebox discs): The Drowned Capital, Glass Gardens, Voidsilver.
- **Sky discs** (jukebox discs): Featherfall, Lullaby for the Eloyion, The Knights of Yemora, Through the Sky Gate.
- **Soundscape discs** (jukebox discs): Under the Hill, Stone Lullaby, Escoterra, Five Lanterns, Silver & Salt, Highland Nocturne, The Five Knights.

The Compendium keeps a list of the pieces heard in each realm (music and jukebox discs alike): *Lend an Ear* at 10 and *Every Note* at 40. *After Dark* is for hearing a night piece. The Clarsach has its own: *A Tune of Your Own* for a first note and *Bard of the Glen* for 200.
