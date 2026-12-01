# Mixer: Analogue Console

**0.1.2 (beta)**

Press **Analogue Mode** in the mixer's toolbar (the mixer icon, at the top of the section buttons in the bottom left) and Bitwig's mixer becomes an analogue-style console. Nothing changes until you press it; it starts off in every session.

- Each audio, instrument and group track gets an **Analogue Console** device at the end of its device chain: an FX Layer holding Bitwig's own **Tool → EQ+ → Saturator → EQ+ → Compressor+ → Tool → Over**, in series. The master and FX tracks are left alone.
- A **Console** section appears in the mixer, above Sends, with each track's strip:
  - **Input / Trim**: Gain
  - **Filters**: HPF, LPF (filtering before the saturation keeps low rumble out of it)
  - **Saturation**: Drive, Colour
  - **EQ**: High, High Mid, Low Mid, Low
  - **Compressor**: Threshold, Ratio, Attack, Release, Make up
  - **Output**: Gain
  - **Clip**: the clip level, and a yellow light that switches the clipper (Over, with PCM clipping on) on and off

The knobs are Bitwig's own, bound to the devices' parameters: the device panel, automation, Undo, double-click reset, typing a value and the right-click menu all work as on the device.

The strip takes its colours from Bitwig's theme: with [Theme: Minimal Dark](https://github.com/cimmmusic/bitwig-mods/tree/minimal-theme/minimal-dark) it follows your Look, background tone and highlight colour (the knob arcs are the highlight), using [Minimal Dark Extension](https://github.com/cimmmusic/bitwig-mod-extensions/tree/main/minimal-dark-extension).

The strip has its own height in the mixer and scrolls with the mouse wheel, so it doesn't push the faders down. It fits the default track width and stays centred on wider tracks.

Press **Analogue Mode** again and every strip is bypassed and the section hides; your settings are kept for next time. Turning it on and off is one Undo step. The strips are plain Bitwig devices, so a project opens and plays the same without the mod.

## Defaults

New strips start neutral: Input and Output at 0 dB, Drive at 0 dB with Colour centred, the filters wide open, the EQ flat, the compressor's threshold at the top (so it does nothing until you lower it), and Clip at 0 dB.
