# Devices: Output Meters

A small stereo peak meter with a dB readout sits after every device in the device chain. It shows **that device's own output**, so you can see the level coming out of each plugin, not the channel's level.

## How it works

- Bitwig already keeps a separate output meter for every device. This mod turns on Bitwig's own between-device meters in the device panel, which are normally hidden.
- The meters appear after every device, including devices inside layers, drum pads and other nested chains.
- The readout is the peak level in dB.

## Notes

- Bitwig only loads mod changes when it starts, so restart Bitwig after installing.
