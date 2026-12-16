[← Back to the README](../README.md)

# Saving the queue as a playlist

The save icon in the queue panel asks for a name and saves the queue of the selected player as a playlist on your Lyrion server, using Lyrion's own `playlist save` command. LMSNP writes no file itself: Lyrion writes the `.m3u` file in its playlist folder. Saving does not start playback and does not change the queue.

Two things to know before you use it:

- **Keep Lyrion's playlist folder outside your music folder** (Lyrion: Settings → Basic Settings → Media Folders). If the playlist folder is inside the music folder, the AutoRescan plugin sees the new `.m3u` file as a change in the music folder and starts a scan after its "Rescan delay". While that scan runs, Lyrion blocks actions on playlist and folder level. If you move the playlist folder, also move your existing `.m3u` files to the new folder; otherwise they no longer show up in Lyrion.
- **Lyrion does not save a playlist while it is scanning.** LMSNP checks afterwards that the playlist exists and shows "Not saved: Lyrion is probably scanning" if it does not. Try again when the scan is finished.

Also good to know: Lyrion replaces characters that are not allowed in a file name (a colon in the time of the default name becomes a space). If a playlist with the same name already exists, Lyrion decides what happens, so use a new name.
