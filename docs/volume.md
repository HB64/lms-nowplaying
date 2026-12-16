[← Back to the README](../README.md)

# Volume control

**Volume buttons.** Where the volume buttons of your remote go is something you set up on your Android or Google TV device (such as an Nvidia Shield). They can go to the device itself, or to your TV or receiver through infrared or HDMI-CEC. LMSNP can only use the volume buttons that reach the device it runs on. If the volume goes to another device through infrared or HDMI-CEC, LMSNP never sees the key presses. Then control the volume with the remote of the TV or whichever other device plays the sound (receiver, soundbar, active speakers).

**Volume step.** How much one press of the volume buttons changes the volume is set in Settings → Now playing settings → Volume step.

**The slider.** The slider sets the volume the player sends out. How loud it actually gets also depends on the volume setting of the device that plays the sound: your TV, receiver, amplifier, soundbar or active speakers. The slider only shows for players whose volume can be changed, so not for players that are fixed at 100%. Press Down from the player buttons to reach it.

**SB Player.** SB Player cannot be fixed at 100% volume, so its slider works within the volume of the device that plays the sound. If you already control that volume with your remote, the slider adds little. You can hide it: in Settings → Player settings → Local player, untick Volume slider (this option shows when SB Player is the local player). The volume buttons are not affected by this.

**Control device volume.** A switch in Settings → Player settings → Local player. The slider and the volume buttons then control the volume of the Android or Google TV device itself instead of Lyrion's volume. The device volume moves in the steps of the device: a TV with 2% steps rounds the slider value to its nearest step. The slider follows the real volume with up to about 2 seconds delay, so after fast presses (or with a receiver in between) it can lag for a moment and then corrects itself.

**Squeezelite and fixed volume.** "Fixed volume 100% (Lyrion)" in Settings → Player settings → Local player sets your Squeezelite in Lyrion to a fixed 100% output level. There is then no slider and the device decides the volume. LMSNP sends this choice every time your Squeezelite connects, also when the box is unticked (it then sets a variable volume), so a fixed setting made by hand in Lyrion is undone unless the box is ticked. If your Squeezelite is not connected yet, the choice is sent as soon as it connects. In my tests on an Nvidia Shield, with a variable volume Lyrion's volume followed the slider but I heard no change.

**What has been tested** (a player playing through an amplifier or receiver):
- *Volume over HDMI-CEC:* the slider has no effect.
- *Volume over infrared:* the slider can lower the volume, but cannot raise it above the receiver's own setting. Other apps behave the same way.
- *Denon/Marantz AVR Control plugin:* works well. If you set a volume limit in the plugin, the slider still shows 0-100% of that range, and the plugin enforces the limit.
- *SB Player on an Nvidia Shield with Bluetooth speakers:* the volume buttons of the remote control the volume of the Shield. The slider works within the volume set on the speakers.
- *SB Player as local player on a Google TV with a soundbar (HDMI-CEC), Control device volume on:* the slider has the scale of the TV and follows it roughly. The volume buttons of the soundbar change the TV volume, and the slider follows. With Control device volume off, the slider works within the volume of the TV.
- *Squeezelite as local player on the same TV:*

  | Control device volume | Fixed volume 100% | Result |
  |---|---|---|
  | off | off | The slider works and follows the TV volume, roughly in sync |
  | on | off | The same as above |
  | off | on | No slider, the volume of the TV is what it is |
  | on | on | A slider only shows if Squeezelite's own settings sync the volume with Lyrion, and it lags behind the TV when you press fast |

**A warning.** Don't turn up the volume of your TV, receiver or speakers to make up for a low slider: other sources will then play far too loud. Be careful with the slider at 0 as well: you hear nothing, which invites you to turn up the volume of the device that plays the sound. Set that device once to a level that suits all your sources, and use the slider only to go quieter.
