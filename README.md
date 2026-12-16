# Logitech Media Server Now Playing
Android TV app to show the current playing song from your Lyrion Media Server (LMS) -formerly known as Logitech Media Server instance.

If you have a Jellyfin instance, you can provide the credentials to grab the backdrop image. Otherwise it defaults to showing the album art.

| ![Now Playing screenshot](sample-images/nowplaying.png) | 
|:--:| 
| *Now Playing screen (falls back to the blurred album cover if Jellyfin isn't configured)* |

## Features

- **Now Playing screen** with a progress bar, play/pause, previous/next, shuffle and repeat, a preview of the next track and a button to replace it.
- **Backgrounds**: the blurred album cover (also as lava lamp or drift) or Jellyfin backdrops that change per track. The cover colour theme gives the focus, title and menus a tint of the cover.
- **Info screen** with artist info, lyrics (synced when the lyrics are timed) and the albums of the track.
- **My Music**: search, artists (with photos), albums, genres, years, composers, releases, new music, folders, favorites and playlists. Hide or reorder the items, and choose a virtual library per player.
- **Radio and Apps plugins** of your Lyrion server.
- **Queue panel**: jump to a track, remove it, or [save the queue as a playlist](docs/saving-the-queue.md).
- **Mix menu**: SugarCube, MIPster, Random Flow, Random Mix, Don't Stop The Music and Bliss Mixer.
- **Players**: a default player that is selected at start, standby on exit, and a [local player](docs/local-player.md) (SB Player or Squeezelite) on the device LMSNP runs on. See [Volume control](docs/volume.md) for how the volume works.
- **Screen saver**: the screen is only kept on while the music plays.
- **[Media card](docs/media-card.md)** (optional, off by default): show what plays on the home screen of a launcher that supports media cards.
- English and Dutch, following the language of the device. Settings are on the device only; nothing is compiled into the APK.

## More info

- [Volume control](docs/volume.md)
- [Local player](docs/local-player.md)
- [Saving the queue as a playlist](docs/saving-the-queue.md)
- [Media card](docs/media-card.md)
- [Building from source](docs/building.md) (including Jellyfin compatibility)

# Installing without building

Prebuilt APKs are published on the [Releases page](https://github.com/HB64/lms-nowplaying/releases) — download the `.apk` from the latest release and install it via `adb install` or a file manager/sideload app on your Android TV device. After install, fill in your Lyrion (and optional Jellyfin) server details on the in-app settings screen — no `local.properties` or rebuild required.

# Credits

- Based on [LMS-NowPlaying](https://github.com/TroyFernandes/LMS-NowPlaying) by Troy Fernandes, written when the server was still called Logitech Media Server.
- Icons: [Material Design Icons](https://pictogrammers.com/library/mdi/) by Pictogrammers, licensed under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
