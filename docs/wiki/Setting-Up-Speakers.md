# Setting up speakers

## What you need

- Nova Audio 1.0.0-beta.2 and Nova Display 1.0.2-beta.3 or newer, on the server **and** in your own game
- A display that isn't in a Sync Group. Speakers don't work on linked displays yet
- A diamond axe and two gray concrete blocks for each speaker

After adding Nova Audio to a server, restart the server.

On Paper, install both plugins on the server. Players still need both mods in their own game. Folia isn't supported yet.

## Build your first speaker

1. Stack two gray concrete blocks within 24 blocks of your display.
2. Hold a diamond axe. Left-click one block, then right-click the other.
3. Chat offers every free place around the closest display. Click the one you want, such as **Front left**.
4. Do the same on the other side of the screen for **Front right**.
5. Open the display's menu, go to the **Audio** page and set **3D audio** to **Enhanced**.

Left and right are as you see them when you face the screen. Every player picks their own 3D audio level, and it
starts on **Standard**, where speakers stay silent.

## Choose a setup

The display is always the center speaker, so you never build one for the middle.

| Setup | Speakers you build | 3D audio level |
|---|---|---|
| 2 points | Front left, front right | **Enhanced** |
| 5 points | Front left, front right, rear left, rear right | **Advanced** |
| 7 points | The same four, plus two at the sides | **Full Surround** (coming soon) |

### 2 points

One speaker on each side of the screen. A good start for any build, inside or outside.

<img alt="Render of a Minecraft village watching an outdoor screen with one speaker on each side" src="https://raw.githubusercontent.com/ArtelTroyard/nova-audio/main/docs/images/nova-audio-village.jpg" width="900">

### 5 points

Two more speakers behind the viewers. They play the room sound of a video, such as echo and crowds, while voices
stay in front. If a video has mono sound, the rear speakers stay silent.

<img alt="Render of friends on a couch in a Minecraft living room, with speakers in front of them and behind them" src="https://raw.githubusercontent.com/ArtelTroyard/nova-audio/main/docs/images/nova-audio-living-room.jpg" width="900">

### 7 points: coming soon

Full Surround will add two side speakers for bigger rooms, such as a cinema. It isn't in the mod yet.

<img alt="Render of a Minecraft cinema with a full audience and speakers at the front, the sides and the back" src="https://raw.githubusercontent.com/ArtelTroyard/nova-audio/main/docs/images/nova-audio-cinema.jpg" width="900">

## Move or remove a speaker

A speaker's blocks are protected. To move one, look at it and type `/audio delete this`, then break the blocks and
build it somewhere else. `/audio unlink this` removes all speakers of the display you look at. The blocks stay, and
can be broken after that.

## If you hear no difference

- **3D audio level:** front speakers need Enhanced or Advanced, and rear speakers need Advanced.
- **Your own game:** Nova Audio has to be installed there too, not only on the server.
- **Linked display:** speakers are silent while the display is in a Sync Group.

If it still doesn't work, [open an issue](https://github.com/ArtelTroyard/nova-audio/issues).
