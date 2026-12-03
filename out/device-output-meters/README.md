# Devices: Output Meters

A small stereo peak meter with a dB readout sits after every device in the device chain. It shows **that device's own output**, so you can see the level coming out of each plugin, not the channel's level.

## How it works

- Bitwig already keeps a separate output meter for every device. This mod turns on Bitwig's own between-device meters in the device panel, which are normally hidden.
- The meters appear after every device, including devices inside layers, drum pads and other nested chains.
- The readout shows the device's output level in dB: `-inf` for silence, red at 0 dB or above.

## Settings

Settings > Mods > Devices: Output Meters:

- **Reading**: Peak (default) or RMS. Both come from Bitwig's own meter for the device, the louder of left and right. Peak is Bitwig's sample peak, not an oversampled true peak.
- **Hold**: how long the readout keeps the highest value before following the level again: Off, 1 second (default) or 3 seconds.

The bars are Bitwig's own meter and are not changed by these settings.

## Notes

- Bitwig only loads mod changes when it starts, so restart Bitwig after installing.
