[← Back to the README](../README.md)

# Local player

LMSNP can start and stop a player app on the Android or Google TV device it runs on, so the device plays your Lyrion music itself. Choose it in Settings → Player settings → Local player.

**Player apps** (Android / Google TV)
- **Squeezelite** – free: [F-Droid](https://f-droid.org/packages/org.lyrion.squeezelite) · [GitHub](https://github.com/CDrummond/squeezelite)
- **SB Player** – [Google Play](https://play.google.com/store/apps/details?id=com.angrygoat.android.sbplayer) (paid app)

Both work with LMSNP. I prefer Squeezelite: it is free, finds your server by itself on the same network, and its volume can be fixed at 100% in Lyrion. SB Player needs to be started once from its own app and set up for your server, and is a paid app. Tested on an Nvidia Shield and one other Google TV.

**First use.**
- *SB Player:* start it once from its own app and point it at your Lyrion server. It remembers the server after that, and only then can LMSNP start it.
- *Squeezelite:* finds your Lyrion server by itself on the same network. On another network or over a VPN (for example Tailscale) it cannot: enter the server address in Squeezelite's own settings.

**Settings → Player settings → Local player.**
- *None / SB Player / Squeezelite:* the app you use.
- *Auto-start:* LMSNP starts the player itself, also each time you come back to the app. With Auto-start on, the "Start local player" entry is not in the ⋮ menu.
- *Stop on exit:* stops the player app when you close LMSNP.
- *Control device volume:* see Volume control.
- *Volume slider* (SB Player only): show or hide the slider.
- *Fixed volume 100% (Lyrion)* (Squeezelite only): see Volume control.

**Start / stop from the menu.** With Auto-start off, the ⋮ menu has "Start local player" or "Stop local player". LMSNP decides whether the player runs from Lyrion's player list (the type of player and the IP address of this device). If Lyrion sees the device under another address (NAT, a VPN), the entry can say "Start" while the player is running.

**Player list.** Offline players are not shown. The list refreshes every 10 seconds, and every 2 seconds after starting a local player. If the player you control goes offline, LMSNP shows "No Player" until it is back.

**Default player.** Settings → Player settings → Default player opens a list of the connected players; "None" clears it. Right shows or hides a player in the ⋮ menu (☑ = shown): hidden players stay active, they are just not listed. LMSNP selects the default player when it is connected. A default player that is offline is not selected: it is picked as soon as it connects. The switch "Only control default" in the same list (it needs a default player) hides the player list in the ⋮ menu: LMSNP then always controls the default player, and shows "No Player" while it is offline. Other players in Lyrion are not affected.

**More in Player settings.** Besides Local player and Default player, Settings → Player settings has Synchronize…, Library…, Standby on exit and Switch off player when switching.
