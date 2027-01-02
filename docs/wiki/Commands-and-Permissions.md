# Commands and permissions

- `<place>` is `left`, `right`, `rear-left` or `rear-right`.
- `<speaker>` is `this` (the speaker you're looking at) or a speaker's id.
- `<display>` is `this` (the display you're looking at) or a display's name or id.
- `[...]` is optional.

## Everyone by default

- `/audio help`: Shows the command list in game. No permission needed.
- `/audio create [display] <place>`: Turns the two selected blocks into a speaker. Without a display, it uses the
  one you look at or the only one in range that you can change. With more than one, chat asks. Permission: `novaaudio.create`
- `/audio delete <speaker>`: Deletes a speaker. Its blocks stay. Permission: `novaaudio.delete`
- `/audio unlink <display>`: Removes all speakers of a display. Permission: `novaaudio.delete`
- `/audio info <speaker>`: Shows a speaker's side, channel, display and owner. Permission: `novaaudio.info`

`novaaudio.settings` is for changing the settings of an existing speaker. No command uses it yet.

## Operators by default

- `/audio list [page]`: Lists every speaker. Permission: `novaaudio.list`
- `/audio reload`: Reloads the config. Permission: `novaaudio.reload`

## Nova Display's permissions count too

To create or delete a speaker, a player also needs the right to change that display's audio in Nova Display. Staff
with `novadisplay.delete.others` can change every speaker, unless Nova Display itself locks the display.

On Minecraft 26.4, chat suggests every `/audio` command to every player. Permissions still decide who can use them.

## Config

The file is `config/novaaudio/config.toml` on Fabric, NeoForge and Forge, and `plugins/NovaAudio/config.toml` on Paper.
After a change, run `/audio reload`. No restart is needed.

- `selection_material`: the tool that selects a speaker. Keep it the same as in Nova Display's config
- `base_material`: the block speakers are built from. Speakers that already exist keep working when it changes
- `max_distance`: how far a speaker can be from its display when you create it: 50 blocks by default, and 128 at most.
  A config file from 1.0.0-beta.2 or older keeps its 24 until you change it
- `particles` and `particles_color`: the outline around a selection
- `[permissions]`: the names of the permissions above, if your server uses other names
