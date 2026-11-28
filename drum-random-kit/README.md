# Drum Machine: Random Kit

A dice button on every Drum Machine. Click it and you get a whole new random drum kit, picked from your own samples. Keep clicking until something sounds great.

## How to use it

- Click the dice in the Drum Machine's header (next to its name).
- Every click loads a new kit. **Cmd+Z** brings back the previous one: each click is one undo step.

## Where the samples come from

From the sample folders you've added in **Settings > Locations**. A folder you add or remove there is picked up once Bitwig has saved its settings (at the latest, after a restart).

Only one-shots are used: loops, construction kits and files longer than about 14 seconds are left out. A sample's kind (kick, snare, hat...) is worked out from its file name, or from its folder names if the file name doesn't say.

The first click scans your folders, which takes a moment for a big library. After that, clicks are instant and the folders are re-scanned in the background every few minutes.

## What goes where

Each click fills these pads, in the General MIDI drum layout:

- **C1** Kick
- **C#1** Rim
- **D1** Snare
- **D#1** Clap
- **E1, G#1, C2** Percussion
- **F1, G1, A1** Toms
- **F#1** Closed hat
- **A#1** Open hat
- **B1, D2** FX
- **C#2** Crash
- **D#2** Ride
- **Every other pad** (C-2 to B0, and E2 up to G8): a random one-shot of any kind, so all 128 pads are filled

Each sample goes onto its pad in a Sampler and replaces whatever was there, just like dropping a sample on a pad.

If your folders have nothing of a kind, a related kind stands in (a perc for a missing tom, a crash for a missing ride, and so on).
