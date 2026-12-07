# Cimm's Bitwig mods

Mods for Bitwig Studio's interface, loaded with BML and managed in Patchbay.
For macOS. Each download works on Bitwig Studio 6.1.4, 6.1.7 and 6.1.10: the mods are built
against 6.1.4 and Patchbay adapts them to the installed version when they load.
Bitwig 6.1.10 needs Patchbay's [6.1.10 map pack](https://github.com/shaboogen-dev/Patchbay/releases/download/0.36.0-dev.17/patchbay-map-macos-6.1.10-2.0.0-dev.14.zip) (add it on Patchbay's Maps page with **Import Map…**).

**Modders:** drop-in code for your own mods (like [Minimal Dark Extension](https://github.com/cimmmusic/bitwig-mod-extensions/tree/main/minimal-dark-extension), to make your mod follow Minimal Dark) is in [bitwig-mod-extensions](https://github.com/cimmmusic/bitwig-mod-extensions).

## Mods

| Mod | What it does | Download |
| --- | --- | --- |
| [Clip: Clip FX](https://github.com/cimmmusic/bitwig-mods/tree/clip-fx/clip-fx) | **Arrangement only, beta.** Effects on a single arranger clip, like Studio One's Event FX: turn on Clip FX in the Inspector and add effects that only that clip plays through, with tails ringing out. The effects list works like the mixer's (drag to reorder); the effects are saved with the project and go when the clip is deleted. Beta: dragging clips is the least tested part (a clip dragged to another track loses its effects), so save first and see its page. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/clip-fx-0.1.1.zip) |
| [Devices: Output Meters](https://github.com/cimmmusic/bitwig-mods/tree/device-meters/device-output-meters) | A small stereo peak meter with a dB readout after every device in the device chain, including inside layers and drum pads, showing that device's own output level so you can see what each plugin puts out. Settings choose Peak or RMS and how long the readout holds the highest value. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/device-output-meters-0.1.0-dev.6.zip) |
| [Drum Machine: Random Kit](https://github.com/cimmmusic/bitwig-mods/tree/drum-random-kit/drum-random-kit) | A dice button on every Drum Machine. Each click fills all 128 pads with a random kit from your own sample folders (Settings > Locations): kick, rim, snare, clap, hats, toms, crash, ride, percussion and FX on their usual pads, and a random one-shot on every other pad. Keep clicking until something sounds great; Cmd+Z brings back the last kit. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/drum-random-kit-0.1.0.zip) |
| [Mixer: Analogue Console](https://github.com/cimmmusic/bitwig-mods/tree/analogue-console/analogue-console) | **Beta.** One button in the mixer turns it into an analogue-style console: each audio, instrument and group track gets an Analogue Console device built from Bitwig's own Tool, EQ+, Saturator, Compressor+ and Over, and a Console section in the mixer gives every channel its Input, Filters, Saturation, EQ, Compressor, Output and Clip knobs, in Minimal Dark's colours when it's on. Off until you press it; press again to bypass every strip. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/analogue-console-0.1.2.zip) |
| [Mixer: Device Mini Panels](https://github.com/cimmmusic/bitwig-mods/tree/perf/mixer-device-mini-panels) | A small graphical view under each device in the mixer's Devices section (EQs, dynamics, filters, Tool and more) that you drag to adjust, plus live meters, including a mini [VU Meter](https://github.com/cimmmusic/bitwig-devices/tree/main/devices/cimm-vu) (to see it, install the VU Meter Nitro device). | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/mixer-device-mini-panels-0.3.0-dev.3.zip) |
| [Mixer: VCA](https://github.com/cimmmusic/bitwig-mods/tree/vca/mixer-vca) | VCA faders: one fader moves a set of channels' faders together, with mute and solo for the group. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/mixer-vca-0.1.0-dev.1.zip) |
| [Mixer: Pin Channels](https://github.com/cimmmusic/bitwig-mods/tree/pin/pin-channels) | Pin channels (VCAs, buses, a reference track) so they freeze at the top of the arranger, Excel-style, while the other tracks scroll under them. Mixer support to come. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/pin-channels-0.1.0-dev.2.zip) |
| [Theme: Minimal Dark](https://github.com/cimmmusic/bitwig-mods/tree/minimal-theme/minimal-dark) | 🌑 **A whole new look for Bitwig, in one mod, with 26 ready-made Looks.** Flat near-black theme, the Lato font (included), pill buttons with menu arrows, rounded menus (macOS), a highlight colour of your choice (text on it stays readable: black on light, white on dark), background hue/saturation/luminance/contrast sliders with text that flips black or white to stay readable, a cinema-style dim behind open menus, fading popups, a loop icon and loop range in the colour of your choice (mint by default) when looping, toolbar icons that light up on hover, sentence case instead of capitals everywhere, a centred Dashboard, and options to move the transport to the bottom or Arrange/Mix/Edit to the top. No Framework: Themes needed. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/minimal-dark-0.2.0-dev.42.zip) |
| [Parameters: Arrow Key Nudge](https://github.com/cimmmusic/bitwig-mods/tree/parameter-nudge/parameter-nudge) | Click any parameter (a device knob, mixer fader, slider or value field) and press Up or Down to step it by 1% of its range, Shift for 0.1%. Choices move to the next or previous option. Click anywhere else, or press Escape, and the arrow keys work as normal. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/parameter-nudge-0.1.0.zip) |
| [Transport: Global Groove Files](https://github.com/cimmmusic/bitwig-mods/tree/groove/global-groove) | [.agr](https://github.com/cimmmusic/bitwig-mods/tree/groove/global-groove) and MIDI groove files, and a hand-drawn Manual groove graph, in Bitwig's own global Groove (Play menu): every note clip and sliced audio clip plays with it, without changing your notes. Single notes, clips, tracks and audio events can have a groove of their own (Inspector), marked with a white corner. Groove panel, Quantize window tabs and a note right-click menu to commit a groove; settings saved per project. | [zip](https://github.com/cimmmusic/bitwig-mods/releases/download/downloads/global-groove-0.10.1.zip) |
| [VU Meter](https://github.com/cimmmusic/bitwig-devices/tree/main/devices/cimm-vu) | **Not a mod: a native Nitro device**, kept in [bitwig-devices](https://github.com/cimmmusic/bitwig-devices). Stereo needle VU meter with VU, PPM and RMS ballistics; Device Mini Panels shows it as a live mini meter in the mixer. | [Bitwig 6.1.10](https://github.com/cimmmusic/bitwig-devices/releases/download/downloads/VU-Meter-macos-6.1.10.zip) · [Bitwig 6.1.7](https://github.com/cimmmusic/bitwig-devices/releases/download/downloads/VU-Meter-macos-6.1.7.zip) · [Bitwig 6.1.4](https://github.com/cimmmusic/bitwig-devices/releases/download/downloads/VU-Meter-macos-6.1.4.zip) |

All downloads: [Releases](https://github.com/cimmmusic/bitwig-mods/releases/tag/downloads).

## Minimal Dark 🌑

Bitwig with the lights turned down and the good bits turned up: flat, near-black and quiet, so your music is the loudest thing on screen. One download, one tick in Patchbay, one restart. [Full tour on its page](https://github.com/cimmmusic/bitwig-mods/tree/minimal-theme/minimal-dark).

<img src="images/minimal-dark/arrange.png" alt="Minimal Dark in the Arrange view: near-black panels, white Lato text, an orange accent, sentence-case toolbar menus and pill buttons">

<table>
  <tr>
    <td><img src="images/minimal-dark/mixer.png" alt="The mixer in Minimal Dark"></td>
    <td><img src="images/minimal-dark/grid.png" alt="The Poly Grid editor in Minimal Dark"></td>
  </tr>
  <tr>
    <td><img src="images/minimal-dark/settings.png" alt="Minimal Dark's settings: Background, Buttons, Font, Highlight and Menus"></td>
    <td><img src="images/minimal-dark/closeup.png" width="320" alt="Close-up of the device panel and mixer strips in Lato"></td>
  </tr>
</table>

## Clip FX

**Arrangement only, beta.** Turn on Clip FX for an arranger clip in the Inspector, and its effects play only while that clip plays.

<img src="images/clip-fx.png" alt="A Hi-Hat clip with Clip FX: the Inspector's Clip FX block is On, with Treemonster, FabFilter Saturn 2, Comb and Rotary as its inserts">

## Mini views

What [Mixer: Device Mini Panels](https://github.com/cimmmusic/bitwig-mods/tree/perf/mixer-device-mini-panels) shows under each device in the mixer. Drag the dots to adjust the device. To see the VU Meter view, install the [VU Meter Nitro device](https://github.com/cimmmusic/bitwig-devices/tree/main/devices/cimm-vu).

<table>
  <tr><td><img src="images/mini-views/eq-plus.png" width="168" alt="EQ+ mini view"></td><td><img src="images/mini-views/eq-2.png" width="168" alt="EQ-2 mini view"></td><td><img src="images/mini-views/eq-5.png" width="168" alt="EQ-5 mini view"></td><td><img src="images/mini-views/filter-plus.png" width="168" alt="Filter+ mini view"></td></tr>
  <tr><td><img src="images/mini-views/filter.png" width="168" alt="Filter mini view"></td><td><img src="images/mini-views/compressor-plus.png" width="168" alt="Compressor+ mini view"></td><td><img src="images/mini-views/compressor.png" width="168" alt="Compressor mini view"></td><td><img src="images/mini-views/peak-limiter.png" width="168" alt="Peak Limiter mini view"></td></tr>
  <tr><td><img src="images/mini-views/dynamics.png" width="168" alt="Dynamics mini view"></td><td><img src="images/mini-views/gate.png" width="168" alt="Gate mini view"></td><td><img src="images/mini-views/de-esser.png" width="168" alt="De-Esser mini view"></td><td><img src="images/mini-views/transient-control.png" width="168" alt="Transient Control mini view"></td></tr>
  <tr><td><img src="images/mini-views/saturator.png" width="168" alt="Saturator mini view"></td><td><img src="images/mini-views/over.png" width="168" alt="Over mini view"></td><td><img src="images/mini-views/tool.png" width="168" alt="Tool mini view"></td><td><a href="https://github.com/cimmmusic/bitwig-devices/tree/main/devices/cimm-vu"><img src="images/mini-views/vu-meter.png" width="168" alt="VU Meter mini view"></a></td></tr>
</table>

Native devices live in [bitwig-devices](https://github.com/cimmmusic/bitwig-devices).
