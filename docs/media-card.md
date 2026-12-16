[← Back to the README](../README.md)

# Media card

LMSNP can show what it plays on the home screen of a launcher that has a media card or a Now playing widget, with the cover, title, artist, a progress bar and the buttons for previous, play/pause and next. It is off by default.

## Turning it on

Settings → Now playing settings → *Show media card on device home screen*. The row shows On or Off. Turning it off removes the card at once.

## What it does and does not do

- With the setting off, nothing is shown and nothing runs in the background.
- With the setting on, LMSNP keeps a small service running after you leave the app with Home. It asks your Lyrion server every 2 seconds what the player is doing, and shows that on the card. While LMSNP is open on the screen, the app itself does this and the service does not.
- Leaving with *Exit* clears the card. Leaving with Home keeps it.
- The progress bar on the card moves in steps of about 2 seconds, because that is how often the information is refreshed.
- The extra network traffic and power use are small, but not zero.
- It only follows the player that LMSNP controls, and the buttons on the card control that player.

## Launchers

Whether you see the card depends on your launcher. In my tests on an Nvidia Shield:

- **ATV Launcher Pro:** its *Now playing* widget shows the card after you allow notifications for the launcher. The widget asks for this itself. Note that this gives the launcher access to all notifications on the device, not only those of LMSNP.
- **The standard Google TV / Android TV home screen:** it showed no card.

Other launchers were not tested.
