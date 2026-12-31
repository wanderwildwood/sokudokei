# 速度計 sokudokei — Speedometer

How fast you are going, how high you are, and what the air is doing — on an E Ink phone,
in black and white, with nothing on the screen that is not a reading.

Built for the [Mudita Kompakt](https://mudita.com/products/kompakt/), whose 4.3" panel has
sixteen grays, a slow redraw, and is read outdoors as often as indoors.

## Screenshots

| | | | |
|---|---|---|---|
| ![Speed, height, position and air pressure](../screenshots/1-meter.png) | ![Speed on its own, large](../screenshots/2-large.png) | ![Settings](../screenshots/3-settings.png) | ![In dark mode](../screenshots/4-dark.png) |

## What it shows

The first page shows the speed, very large, and the altitude on a line under it. "Altitude,
position and air pressure" opens a second page with everything else.

- **Speed**, in km/h, mph, knots or m/s. Press it and the number fills the screen, for a
  phone propped on a dashboard or clipped to a handlebar.
- **Altitude**, in meters or feet, from the GPS.
- **Position**, in degrees, minutes and seconds — the form you can read aloud or write
  down.
- **Air pressure**, **pressure at sea level**, and **pressure altitude**, on any phone
  with a barometer. On a phone without one, those rows are simply not there.

The first time the app starts it asks you to acknowledge that it is not to be used while
driving, riding or flying. The same words stay in About.

Needs Android 12 or newer. Dark mode is a row in Settings, On or Off, and follows the phone's
dark setting.

## What it does not do

There is no map, no history, no trip log and no account. It holds nothing between one
run and the next except its settings (the units, the location provider and dark mode) and
whether location was refused, so it can point you to the app's settings, and whether the
driving warning has been answered.

Your position never leaves the phone. The app requests no network permission at all, so
it could not send a fix anywhere if it were asked to.

If Home (`com.wanderwildwood.iori`) is installed, the app asks it whether its dark switch is
on, so the two follow one switch. That is all it reads from Home, and it sends Home nothing.

The GPS and the barometer run only while the app is the screen you are looking at. There
is no background permission and no service.

## Two honest labels

**Altitude says what it is measured from.** A GPS gives height above the WGS84 ellipsoid,
not above sea level, and in most of the world the two differ by tens of meters. From
Android 14 (KompaktOS, for one) Android can convert between them, on the phone itself, and
the altitude is then above sea level. MuditaOS is Android 12, which cannot, so there it stays
above the ellipsoid. The second page says which one it is showing rather than implying the other.

**Pressure altitude is what the height would be on a standard day.** On a low-pressure
day it disagrees with the GPS altitude by a hundred meters or more. Neither reading is
broken; they are answers to different questions.

Nothing here is accurate enough to navigate by.

## Building

```
./gradlew assembleRelease
```

A release is signed by a keystore in `signing/`, which is not in this repository. Without
it the release APK builds **unsigned** and will not install anywhere — there is no
fallback key by design.

## Credit

After [Blue Square Speedometer](https://github.com/nhirokinet/bluesquarespeedometer) by
nhirokinet, Apache License 2.0, from which this carries the unit conversions and the
standard-atmosphere math. That author chased every conversion factor to a standards
document rather than a search result, and those references are kept in the source where
the numbers are used.

The interface is a rebuild rather than a reskin: this is Jetpack Compose against
[MMD](https://github.com/mudita/MMD), Mudita's E Ink component library, where the
original is Android views.

Icons are [Material Symbols](https://fonts.google.com/icons), Apache License 2.0.

## Getting it, and keeping it

Download <https://github.com/wanderwildwood/sokudokei/releases/latest/download/sokudokei.apk>
and sideload it. That address always points at the newest release, and every release
publishes a `.sha256` beside the APK if you would rather check than trust.

For updates without doing this by hand, add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/sokudokei

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## License

GNU General Public License v3.0 only. See [LICENSE](../LICENSE).

Copyright © wander wildwood.

This program incorporates work from Blue Square Speedometer, Copyright © nhirokinet,
licensed under the Apache License 2.0, which is compatible with and relicensed under the
GPL v3 here as that license permits.
