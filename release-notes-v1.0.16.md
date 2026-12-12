## v1.0.16

### New
- **Synced lyrics**: with timed lyrics from the Music & Artist Information plugin, the line being sung is highlighted and the lyrics scroll along. Both can be switched on or off with the gear at the top right of the Lyrics tab (Right or Up from the tab, then OK). The info screen stays open while both are on, and the highlight ends after the last line.
- **Track number before the title** (Settings > Now playing settings, off by default): "02 • Planet Of Visions".
- **Jellyfin backdrops change per track**: when an artist has several backdrops, each new track shows another one. All of them come by once in random order before a new round starts.
- **Bliss Mixer settings** in the Mix screen.
- **Open an album from the info screen** in Browse (tracks, play, play next, add), above the info screen.

### Changed
- **Screen saver**: the screen is only kept on while the music plays. When the player is paused, the Android TV screen saver starts after the normal timeout.
- **Exit actions**: "Stop local player on exit" and "Standby on exit" no longer run when the screen saver starts. They run when you leave LMSNP (Home, recents) or when the TV goes to sleep.
- **Streams**: the album "| Name" is shown as "• Name". A stream without a length shows no progress bar and no total, and the played time is centred above Play. The cover is refreshed when the station sends its own artwork after its logo.
- **The progress bar and its dot** follow the cover colour.
- **Streaming service icons** on the albums in the info screen.
- **The Browse panel** moves above the keyboard and is as wide as the cover.

### Tested and not tested
- Tested on the Shield: everything above.
- Known: on some streams (seen with Ambient Sleeping Pill) the background stays black for a few seconds while the cover loads.
