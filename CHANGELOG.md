# Nova Audio 1.0.0-beta.2

Not released yet. Update the server and every client, then restart the server. No config or saved data changes.

## Added

- `/audio unlink <display>` removes all speakers of a display at once. Use `this` for the display or speaker you
  are looking at. It needs `novaaudio.delete` and the right to change that display. The blocks stay

## Good to know

- With Nova Display 1.0.2-beta.3, 3D audio starts on Standard, so players choose Enhanced to hear speakers.
  The message after `/audio create` says so too
- Nova Display 1.0.2-beta.3 no longer links displays that have speakers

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
