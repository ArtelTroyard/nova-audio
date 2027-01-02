# Unreleased

Update the server, then restart it (`/reload` isn't enough). Speakers you already have keep working, and the
permissions don't change.

## Changed

- **You choose the display.** After you select a speaker's second block, chat lists every display in range that you can
  change, closest first, with its distance. It used to offer only the closest one, and your own displays hid everyone
  else's. It shows up to six at a time; look at a display and use `/audio create this <place>` for any other
- `/audio create <place>` asks the same way when more than one display is in range. Looking at a display still picks it
- **Speakers can stand further away.** `max_distance` is now 50 blocks by default instead of 24, and never more than
  128. A higher number counts as 128, and the log says so. An existing `config.toml` keeps its own value, so change it
  there and run `/audio reload` to get the new distance. Players also need the display's Audio range to reach that far
- The message after making a speaker points to the Audio tab of the display's menu

# Nova Audio 1.0.0-beta.2

The second test build: every Minecraft version and loader of Nova Display, and rear speakers.

Update the server and every client, then restart the server (`/reload` isn't enough). Speakers you already have
keep working, and the config and permissions don't change.

## What you need

- [Nova Display 1.0.2-beta.3](https://github.com/ArtelTroyard/nova-display/releases/tag/1.0.2-beta.3),
  on the server and in the game of every player who should hear the speakers. Players without Nova Audio keep Nova
  Display's normal sound
- The Nova Audio jar for your loader and Minecraft version: `novaaudio-<loader>-<minecraft>-<version>.jar`. Paper
  servers use the one paper jar. On Fabric you also need Fabric API

[Setting up speakers](https://github.com/ArtelTroyard/nova-audio/blob/main/docs/wiki/Setting-Up-Speakers.md) shows how
to build your first one.

## Added

- **Every version and loader of Nova Display.** beta.1 was only for Fabric 26.3. Now there are jars for:
  - Fabric 1.18.2, 1.19.4, 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4
  - NeoForge 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4
  - Forge 1.18.2, 1.19.4 and 1.20.1
  - Paper, one plugin for 1.20.1 and newer. Folia isn't supported yet
- **Rear speakers.** A display can have four speakers now: front left, front right, rear left and rear right. With
  the display in the middle that makes 5 points. Rear speakers play the room sound of a video, and only with 3D
  audio on Advanced, which needs Nova Display 1.0.2-beta.3
- **Buttons to link a speaker.** After you select the second block, chat offers every free place around the
  closest display you can change, and outlines that display. With two displays about equally close, you choose
- `/audio create rear-left` and `rear-right`. `/audio create <place>` finds the closest display by itself, and
  `/audio create this <place>` still uses the one you are looking at
- `/audio unlink <display>` removes all speakers of a display at once. Use `this` for the display or speaker you
  are looking at. It needs `novaaudio.delete` and the right to change that display. The blocks stay

## Good to know

- On NeoForge, Forge, Paper and Minecraft 26.4, speakers need a Nova Display with support for them there. Older
  ones, 1.0.2-beta.2 included, start fine but speakers can't be linked and stay silent
- On Minecraft 26.4, chat suggests every `/audio` command to every player. Permissions still decide who can use them
- On Paper, players need Nova Audio for Fabric, NeoForge or Forge in their own game to hear speakers. Install both
  plugins on the server and restart it
- With Nova Display 1.0.2-beta.3, 3D audio starts on Standard, so players choose Enhanced to hear speakers.
  The message after making a speaker says so too
- Nova Display 1.0.2-beta.3 no longer links displays that have speakers
- Going back to 1.0.0-beta.1 with rear speakers saved: beta.1 can't read them, so it starts without any speakers
  and keeps the file under another name. Delete the rear speakers first to avoid that
- Players with 1.0.0-beta.1 in their game still hear the front speakers on a newer server

## Tested versions

**Supported** means an automated test joined a server with the real game at least twice, used the `/audio` commands and
measured the front speakers in each ear. **Unstable** means it should work, but we couldn't prove it yet.

- **Fabric:** supported on 1.18.2, 1.19.4, 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4
- **NeoForge:** supported on 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4
- **Forge:** supported on 1.18.2, 1.19.4 and 1.20.1
- **Paper:** supported on 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4. **Unstable on 1.20.1**: the server starts with
  the plugin, but we couldn't test the speakers in the game there
- **Folia:** not supported yet, and the plugin doesn't load there

These tests ran in a clean setup with a development version of Nova Display 1.0.2-beta.3. The rear speakers were
only measured, on Fabric 26.3. How they sound to real listeners hasn't been tested yet.

# Nova Audio 1.0.0-beta.1 (test build)

The first code for Nova Audio: speakers that play a display's sound from where you place them. For Fabric on
Minecraft 26.3, with Nova Display installed. Installing it needs a full server restart.

## Added

- Speakers made of two stacked gray concrete blocks, selected with a diamond axe
- The `/audio` commands: `help`, `create`, `delete`, `info`, `list` and `reload`
- The `novaaudio.*` permissions. `list` and `reload` are for operators by default
- Speakers are saved in the world folder, in `novaaudio/speakers.json`
- A config file, `config/novaaudio/config.toml`. `/audio reload` applies changes without a restart
- An API that Nova Display uses to share its displays and read where their speakers are
- An API for the sound in a player's game. For each display it says where the sound comes from, how loud
  every speaker is, and how much the screen is lowered
- Servers tell the games of nearby players about speakers, and only when something changes. Players need
  Nova Audio in their own game for this

## Good to know

- Speakers need Nova Display 1.0.2-beta.2 or newer to make a sound. With an older one they can be made, but
  they can't be linked to a display and stay silent
- Builds in existing worlds don't change. Players with `novaaudio.create` select gray concrete with a diamond
  axe instead of mining it
- Players can't break a speaker's blocks until the speaker is deleted with `/audio delete`. Explosions and
  pistons leave them alone too
- If half a speaker goes missing, what gets placed in the gap can be broken as usual
- When displays are built from the same block as speakers, clicks with the selection tool go to Nova Display,
  and `/audio create` says so right away
- A test version of this code used black wool. Its config keeps that block until `base_material` in
  `config.toml` is changed to `minecraft:gray_concrete`, followed by `/audio reload`. Speakers that were
  already made keep working either way, but wool can burn
