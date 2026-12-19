## v1.0.17

### New
- **Info about an artist or album from My Music**: long press OK on an artist or album in the My Music lists and in search results opens its info screen (photo, biography and albums of the artist; cover, review and tracks of the album). Back or Left returns to the same row. A hint "Long press OK for info" shows for a few seconds under the list title, and under the search field on Search. It works with the Shield remote and with a Harmony remote.
- **Play a whole album from its info**: on the Release tab, press Up from the first track to reach the line above the tracks. It has buttons to play the album, play it next or add it to the queue.
- **Media card on the device home screen** (Settings > Now playing settings, off by default): shows what is playing on the home screen of a launcher with a media card or Now playing widget (tested with ATV Launcher Pro). It stays after Home and goes away with Exit. More in docs/media-card.md. Thanks to tonytwostep (pull request #1).
- **Icons** on all rows of the My Music settings and the Now playing settings.
- **Artist pictures** in search results and in the artist lists.
- **Number of results** under the search field.

### Changed
- **Lyrics**: a message when a song has no lyrics. With timed lyrics, the mark leaves the last line 10 seconds after it started when the lyrics have no closing timestamp.
- **The remaining part of the progress bar** is clearer.
- **The README** is shorter; the details moved to the pages in the docs folder.

### Fixed
- **Covers in the queue**: a cover whose id consists of digits only was not shown.

### Tested and not tested
- Tested on the Shield: everything above.
