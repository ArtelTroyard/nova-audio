# How Nova Display connects

Nova Display makes all the sound. Nova Audio tells it where a display's speakers are and how loud each one
is for the player. There are two sides, and both are optional for Nova Display: without Nova Audio, or
without speakers, a display sounds exactly as it does today.

Nova Display uses this API from 1.0.2-beta.2 on for Fabric 26.3, and from 1.0.2-beta.3 on for every other
loader and Minecraft version. The API is the same everywhere, and it can still change until the first release.

## Setup

Compile against `novaaudio-api-<version>.jar` (built by `./gradlew :api:jar`), but don't ship it. Only touch
these classes when the mod `novaaudio` is loaded, and keep them in a class of their own, so nothing tries to
load them without it.

## On the server

Implement `DisplayProvider` and connect it once, at any time:

```kotlin
NovaAudio.connectDisplays(provider)
```

| Method | What Nova Display answers |
| --- | --- |
| `byId`, `byToken`, `atBlock`, `all` | The display, its blocks, its owner, and whether it is in a Sync Group |
| `mayEditAudio` | The Audio range rule, with locks, broadcasts, watch parties and lockouts |
| `isStaff`, `mayUseRemote` | Its own permissions, also when a server renamed them |
| `isDisplayMaterial` | Whether displays can be built from a block |

`all` is how Nova Audio finds the displays in range of a new speaker. Before Nova Display 1.0.2-beta.3 it isn't
there, and players look at the display instead.

After deleting a display, call `NovaAudio.displayRemoved(id)`. Moving or linking one needs no call: Nova Audio
asks again every second and tells the games of nearby players what changed.

For a channel choice in the menu, pass the player's request to `NovaAudio.speakers.setChannel`. It checks the
permissions.

## In the player's game

Ask for the mix once per tick for each playing display. The last argument is the display's own range rule,
so speakers fade out the same way the screen does:

```kotlin
val mix = NovaAudioClient.mix(displayId, ear.x, ear.y, ear.z) { distance -> AudioRangeGain.of(distance, maxRadius) }
```

That covers the front speakers. Pass `SpeakerLayout.SURROUND` before the range rule to get the rear speakers too.
Nova Audio 1.0.0-beta.1 doesn't have that version of `mix`, so check for `SpeakerSide.REAR_LEFT` first.

| Part of the mix | What to do with it |
| --- | --- |
| `screenGain` | Multiply the screen's loudness by it |
| `screenMono` | Blend the screen's two channels into one by this much, 0 to 1 |
| `speakers` | Play `point.channel` from `point.x`, `point.y`, `point.z` at `gain` |
| `loudestSpeaker` | With 3D audio off, play normal stereo at this or the screen's range gain, whichever is higher |

- **Loudness:** `gain` only covers the range. Fading with distance, walls and echo stay with Nova Display.
- **Walls:** a point is inside the speaker's own blocks. Skip the blocks in `point.box` when checking for walls.
- **Both channels:** a speaker set to `BOTH` plays left and right mixed together.
- **Rear channels:** `REAR_LEFT` and `REAR_RIGHT` play the room sound: what differs between left and right. Rear
  speakers never lower the screen.
- **Smoothing:** gains are exact for the position asked for, so smooth them like other gains.
- **Picture-in-picture and fullscreen:** don't ask for a mix. They keep their normal sound.
- **Staying loaded:** a display that isn't loaded has no sound to give its speakers.
