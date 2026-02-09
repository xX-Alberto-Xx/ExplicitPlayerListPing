<p align="center"><img src="src/main/resources/assets/explicitping/icon.png" alt="Mod icon"></p>

# Explicit Player List Ping (`explicitping`)

This is a Fabric client-side utility mod made primarily for [CubeKrowd](https://cubekrowd.net/) and its purpose is to let you unambiguously see everyone's ping in the player list (aka "tab menu").

When you play on a server, the server regularly[^1] sends out "keep-alive packets" to all players ("clients") as a way to detect the ones that suddenly become unreachable (for example because of a crash or because they've lost Internet connection): it kicks any client that doesn't respond to a keep-alive (with another corresponding packet) within 15 seconds.[^2]

The server also uses these packets to determine each player's ping, by measuring the time it takes for the response to arrive, which is then broadcasted to all players in order to update their ping for that player list entry.

The main point that this mod changes is that your Minecraft client [receives the actual value](https://minecraft.wiki/w/Java_Edition_protocol/Packets#Player_Info_Update) of the ping (with millisecond precision), but shows it in the tab menu only as a green "mobile data" icon with 5 bars. More of them become gray the higher the ping is, according to these ranges:

- 0-149ms: all of them are green;
- 150-299ms: 4 of them are green and 1 is gray;
- 300-599ms: 3 of them are green and 2 are gray;
- 600-999ms: 2 of them are green and 3 are gray;
- 1000ms or more: only 1 of them is green and the other 4 are gray.

**The issue is that much information is lost** with this representation, because within each range you can't determine the actual value. This is especially true if you consider that a player's ping is often less than 150ms: your tab menu probably has a lot of 5-green-bars players, even if one of them has a 20ms ping and another has 130ms (which makes quite the difference in practice).

So, **if you want to know precisely everyone's ping, this mod is for you!** It replaces the bars with the ping value, whereas the range it's in (how "bad" it is) is shown with colors: green, yellow, gold, red and dark red from lowest to highest.

Sometimes the server doesn't know a player's ping (for example if they've just joined): in this case it sends your Minecraft client a value of -1, which would be shown with 5 gray bars and a red X in vanilla, but is turned into just a gray X with this mod.

While the mod technically works everywhere, it's specifically tailored for the CubeKrowd server because it has a list of "exceptions": in most "fancy" player lists, many entries don't actually correspond to players, because they're used to show other information, so their ping value isn't meaningful and shouldn't be shown. Therefore, this mod has a set of known "fake players" (technically, snapshots of [profile textures](https://minecraft.wiki/w/Mojang_API#Query_player's_skin_and_cape) identified by the UUID and the timestamp) that are used on CubeKrowd, which will be excluded from showing the ping in order to have a cleaner player list!

If you play on another server with this mod, don't worry! The worst that can happen is that you'll notice some entries with numbers like 0, 1 or 100000, but this won't stop you from seeing other players' ping, because they'll have saner and more recognizable values!

## Simplicity :dart:

A goal of this mod is to be very simple and to the point: it consists of [a single mixin](src/client/java/org/mcplayerlist/explicitping/mixin/PlayerListPingMixin.java) into `PlayerListHud` that handles the exclusion of entries and the replacement of the bars with the ping value. This makes it more robust with regard to Minecraft code changes and less dependant on the behavior of other mods, so the chance that it breaks is lower.

This also means, though, that it's never going to be configurable, so if you want more, for example customizing how the ping is formatted, you should look into other mods, like [Better Ping Display](https://modrinth.com/mod/better-ping-display-fabric)!

## Dependencies :package:

None. Otherwise this wouldn't be a simple mod!

## TODOs :clipboard:

- Update to Minecraft 1.21.10
- Add exceptions from CubeKrowd's new minigames player list

[^1]: Usually every 15 or 30 seconds
[^2]: Source: [Clientbound Keep Alive (play) in Java Edition protocol/Packets](https://minecraft.wiki/w/Java_Edition_protocol/Packets#Clientbound_Keep_Alive_(play))
