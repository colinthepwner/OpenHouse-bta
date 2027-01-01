![OpenHouse: play Better than Adventure (BTA!) multiplayer with your friends for free, no port forwarding.](art/oh-banner.png)

**OpenHouse** is a **free** way to launch a Better than Adventure (BTA!) server for you and your friends, zero port forwarding. No Hamachi, playit.gg, ngrok or paid server hosting, just a room code.

## Download

Works on any version of BTA! or Babric for Beta 1.7.3. Players on any of them can share a world, whoever hosts.

Runs on **Windows, macOS and Linux**, including Apple Silicon Macs and ARM boards. Nothing extra to install.

| I want to... | Get this |
|---|---|
| Play with friends, the easy way | **[OpenHouse BTA Instance](https://github.com/colinthepwner/OpenHouse-bta/releases/latest/download/OpenHouse-BTA-Instance.zip)** for Prism Launcher or MultiMC (Add Instance, then Import) |
| Add it to the BTA! I already play | The `openhouse` jar from **[Releases](https://github.com/colinthepwner/OpenHouse-bta/releases/latest)**, into your `mods` folder |
| Run a server that's always on | **[OpenHost.jar](https://github.com/colinthepwner/OpenHouse-bta/releases/latest/download/OpenHost.jar)** |

# Ad Hoc

Host from any singleplayer world.

1. Open your world and press **ESC**.
2. Click **Open to friends**.
3. Send your friends the room code.

Close the world to end the room. Add mods to your `mods` folder and friends get them when they join. Rooms hold up to 9 players.

Want anyone to be able to join? Click the room code button in the pause menu and your room goes on the public rooms list. Click it again and it's friends only.

# Always Online Server

Put **OpenHost.jar** in a folder and double click it. That's it.

Or pick a world in your world list and click the server button to move it to OpenHost. It shows in your list in orange, and clicking it starts the server and joins it.

- Mods go in its `mods` folder, texture packs in `texturepacks`.
- Type `oh set MYWORLD` in the console to keep the same code.
- Type `oh public on` to put it on the public rooms list.
- Already have a BTA! server? Drop OpenHost.jar into its folder.
- Needs Java 17 or newer. It keeps itself updated.

# Joining

1. Open **Multiplayer** and pick **Room Code**.
2. Type the code and click **Join**.

No code? **Public Rooms** in Multiplayer lists rooms anyone can join, best connection first. On BTA! 7.x they're on the Room Code screen.

If the host has mods you don't, OpenHouse offers to grab them for you. Only join people you trust. A public room asks before it shows you its mods.

<details>
<summary><b>Voice chat</b></summary>

- On by default. Press **M** to mute.
- Settings are on the mic button in the pause menu.
- Options > Player > Hurt Sound lets you record your own hurt sound.
- `/mute <player>` mutes someone just for you.

</details>

<details>
<summary><b>Rewind</b></summary>

Click the rewind button next to a world in your world list. Pick any save to play a copy of it, or make it your world again.

</details>

<details>
<summary><b>Passwords and whitelists</b></summary>

- `/oh password <password>` adds a password. `/oh password off` removes it.
- `/oh whitelist on`, then `/oh whitelist add <name>`.

</details>

<details>
<summary><b>No mod loader</b></summary>

Use the same `openhouse` jar, run from a command line:

- Join: `java -jar openhouse-<version>+universal.jar join <code>`, then Direct Connect to the address it shows.
- Host: start your server, then run `java -jar openhouse-<version>+universal.jar host` in its folder.

Everyone needs the same mods, since this way doesn't share them.

</details>

<details>
<summary><b>Good to know</b></summary>

- Add the mod to an existing Babric server and type `/oh` for its code.
- Friends on an older OpenHouse can still join. It offers to update itself when needed.
- Friends can join with or without a Minecraft account.
- Idle players fade out and mobs leave them alone.
- Your worlds are backed up in `openhouse/backups`.
- Some school, work and phone networks block these connections.

</details>

# RUBE (Beta)

![RUBE](art/rube.png)

RUBE is OpenHouse's mod translator. It makes a mod written for one BTA! run on another.

- Join a room on another version and RUBE gets the host's mods ready for the BTA! you play.
- Have mods made for another BTA!? Put them in `mods/other-versions` and RUBE gets them ready when the game starts.
- Got mods for plain Beta 1.7.3? On BTA! 7.3_02 and newer, put the mod's zip or jar in your `mods` folder and start the game.
- Mods made for BTA! 7.3 can run on 8.0.1 this way.
- Have the same mod twice, for two versions of BTA!? The one made for your BTA! runs.
- It's a beta. Simple mods work best, big ones may be missing parts.
- When a mod crashes the game and that mod isn't on Modrinth, a sample of it goes along with the crash report so it can be made to work. `sendMods=false` in `OHCRASH.txt` leaves it out.
- Wondering about one mod? The [compatibility list](https://colinthepwner.github.io/OpenHouse-bta/) shows which ones were tried and how they did.

## Building

`sh mod/build.sh` builds the mod and OpenHost (JDK 21).
