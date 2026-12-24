# Nova Audio 1.0.0-beta.2 (not released)

Fixes for the speakers from beta.1. For Fabric on Minecraft 26.3, with Nova Display installed. Installing it
needs a full server restart. Speakers, configs and permissions from beta.1 keep working as they are.

## Fixed

- Explosions no longer break half a speaker, and pistons can't push or pull its blocks
- When half a speaker is missing, players can break other blocks that were placed in the gap
- When displays are built from the same block as speakers, clicks with the selection tool go to Nova Display
- When speakers and displays use the same block, `/audio create` says so right away
- Nova Display can list the sides and channels of a speaker (`SpeakerChannel.entries`) without crashing
- The message that Nova Audio isn't running in a world comes from the language file, like all others

## Good to know

- Fire can still burn one wool block of a speaker. Rebuild it, or look at the other block and type
  `/audio delete this`

# Nova Audio 1.0.0-beta.1 (not released)

The first code for Nova Audio. It covers the part that works without Nova Display's side: speakers can be
made, saved and managed, but they make no sound and can't be linked to a display yet.

For Fabric on Minecraft 26.3, with Nova Display installed. Installing it needs a full server restart.

## Added

- Speakers made of two stacked black wool blocks, selected with a diamond axe
- The `/audio` commands: `help`, `create`, `delete`, `info`, `list` and `reload`
- The `novaaudio.*` permissions. `list` and `reload` are for operators by default
- Speakers are saved in the world folder, in `novaaudio/speakers.json`
- A config file, `config/novaaudio/config.toml`. `/audio reload` applies changes without a restart
- An API that Nova Display will use to share its displays and read where their speakers are
- An API for the sound in a player's game. For each display it says where the sound comes from, how loud
  every speaker is, and how much the screen is lowered
- Servers tell the games of nearby players about speakers, and only when something changes. Players need
  Nova Audio in their own game for this

## Good to know

- Builds in existing worlds don't change. Players with `novaaudio.create` select black wool with a diamond
  axe instead of mining it
- Players can't break a speaker's blocks until the speaker is deleted with `/audio delete`
