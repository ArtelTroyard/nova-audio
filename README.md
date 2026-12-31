<div align="center">
  <img src="docs/images/nova-audio-logo.png" width="280" alt="Nova Audio logo: a white speaker with the Nova N mark on dark red">
</div>
<div align="center">
  <img src="https://img.shields.io/badge/Status-Coming_soon-510000?style=for-the-badge" alt="Status: coming soon">
  <img src="https://img.shields.io/badge/Requires-Nova_Display-6c5ce7?style=for-the-badge" alt="Requires Nova Display">
  <a href="#ai-disclosure"><img src="https://img.shields.io/badge/AI-Assisted-e67e22?style=for-the-badge" alt="AI-assisted: see AI disclosure"></a>
</div>

# Nova Audio

**Speakers for your Minecraft screens.** Nova Audio is a planned add-on for
[Nova Display](https://github.com/ArtelTroyard/nova-display). It will let you place speakers around
your build and link them to a display, so the sound comes from where you put it.

<div align="center">
  <img src="docs/images/nova-audio-village.jpg" width="900" alt="Render of a Minecraft village watching an outdoor screen with one speaker on each side">
  <br><em>2 points: a speaker on each side of the screen.</em>
</div>

> **Status: coming soon.** Live tests are running with an early test build for Fabric, NeoForge, Forge
> and Paper: [1.0.0-beta.2](https://github.com/ArtelTroyard/nova-audio/releases/tag/1.0.0-beta.2).
> There is no finished version yet and no release date. The plan below may still change.

<div align="center">
  <img src="docs/images/coming-soon.jpg" width="640" alt="Hanging sign with the Nova N mark: Coming soon, come back later">
</div>

## The plan

- **Speakers you can place.** Put them in the corners of a cinema, along a hallway or out in a plaza.
- **Linked to a display.** A speaker plays the sound of the display it is linked to, in time with
  the video.
- **Room for more later.** Ideas such as sound zones, where an area has its own audio, come after the
  basics work well.

### Pick a setup

Start with two speakers and add more when your build has room for them.

<div align="center">
  <img src="docs/images/nova-audio-living-room.jpg" width="900" alt="Render of friends on a couch in a Minecraft living room, with speakers in front of them and behind them">
  <br><em>5 points: front left, front right, rear left, rear right, and the display in the center.</em>
</div>

<div align="center">
  <img src="docs/images/nova-audio-cinema.jpg" width="900" alt="Render of a Minecraft cinema with a full audience and speakers at the front, the sides and the back">
  <br><em>7 points: Full Surround adds two side speakers for bigger rooms. Coming soon.</em>
</div>

The renders are AI-generated illustrations that show the idea of each setup. In the game, the display itself is
the center speaker, and the other speakers are two stacked gray concrete blocks.

## How it fits with Nova Display

Nova Audio will be a separate mod and server plugin, and it will **require Nova Display**. You won't
need Nova Audio to hear your displays: Nova Display keeps its own sound, including its 3D audio
option. Nova Audio is for people who want to build with sound.

The goal is to support the same platforms as Nova Display: Fabric, NeoForge, Forge, Paper and Folia.
The current test build covers the same Minecraft versions as Nova Display on Fabric, NeoForge, Forge and Paper, and
needs [Nova Display 1.0.2-beta.3](https://github.com/ArtelTroyard/nova-display/releases/tag/1.0.2-beta.3). Paper 1.20.1
is unstable: the server starts, but we couldn't test the speakers in the game there. Folia comes later.

## Follow along

- **[Project board](https://github.com/users/ArtelTroyard/projects/3)**: what is planned for Nova Display and Nova Audio
- **[Nova Display](https://github.com/ArtelTroyard/nova-display)**: the mod this add-on is made for
- **[Nova Display on CurseForge](https://www.curseforge.com/minecraft/mc-mods/nova-display)**: downloads
- **[Wiki](https://github.com/ArtelTroyard/nova-audio/wiki)**: setting up speakers, commands and permissions
- **[Ideas and questions](https://github.com/ArtelTroyard/nova-audio/discussions)**: share them in the Nova Audio discussions

## For developers

The first code covers the separate part of Nova Audio: selecting and saving speakers, the `/audio`
commands, the `novaaudio.*` permissions, and an API that Nova Display connects to from 1.0.2-beta.2 on.
[How Nova Display connects](docs/display-api.md) explains the API.

- `api`: what other mods can use, starting with `NovaAudio` on the server and `NovaAudioClient` in the game
- `core`: rules, commands, config and saving, without any loader or Minecraft code
- `platform/minecraft`: Minecraft code that Fabric, NeoForge and Forge share, such as the commands
- `platform/fabric`, `platform/neoforge`, `platform/forge`: what differs for each loader
- `platform/paper`: the server plugin

Building needs Java 25. `versions.json` lists the Minecraft versions, and one build covers every loader of one
version. Add `-Pminecraft=<version>` for another than the active one:

```
./gradlew assemble -Pminecraft=1.21.1
```

The in-world tests run on the active version and need a Nova Display jar:

```
./gradlew build -PnovaDisplayJar=/path/to/novadisplay-fabric-26.3-<version>.jar
```

## AI disclosure

Nova Audio is developed with help from AI tools, mainly Anthropic's Claude, which is used to write
and review code and documentation. The artwork on this page was made with an AI image tool.
ArtelTroyard reviews every change before it is published.

## Credits

Nova Audio is made by **ArtelTroyard** as an add-on for Nova Display. Nova Display continues
**[Dream Displays](https://github.com/arnodoelinger/dreamdisplays)** by **arnodoelinger**, who created
the original mod.

## License

[LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text), same as Nova Display. See
[LICENSE](LICENSE).
