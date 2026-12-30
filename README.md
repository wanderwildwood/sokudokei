<img src="screenshots/icon-512.png" width="96" alt="">

# Speedometer

How fast you are going, how high you are and what the air pressure is, with nothing on the screen but readings. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 12 or later.

| | | | |
|---|---|---|---|
| ![Speed, height, position and air pressure](screenshots/1-meter.png) | ![Speed on its own, large](screenshots/2-large.png) | ![Settings](screenshots/3-settings.png) | ![Dark mode](screenshots/4-dark.png) |

## Features

- **Speed:** in km/h, mph, knots or m/s; press it to fill the screen.
- **Altitude:** from GPS, in meters or feet, saying what it is measured from.
- **Position:** in degrees, minutes and seconds, easy to read aloud.
- **Air pressure:** also pressure at sea level and pressure altitude, on phones with a barometer.
- **Dark mode:** a switch in Settings, which also follows the phone.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- Nothing here is accurate enough to navigate by.
- Do not use it while driving, riding or flying.
- On MuditaOS, altitude is measured from the GPS model of the Earth, not sea level, and can differ by tens of meters.

## Install

Download [sokudokei.apk](https://github.com/wanderwildwood/sokudokei/releases/latest/download/sokudokei.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

No internet permission, so your position never leaves the phone. No account, no ads and no tracking. No trips or positions are saved. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

A fork of [Blue Square Speedometer](https://github.com/nhirokinet/bluesquarespeedometer) by nhirokinet (Apache 2.0), for its unit conversions and standard-atmosphere math. Icons are [Material Symbols](https://fonts.google.com/icons) (Apache 2.0). Interface with Mudita's [MMD](https://github.com/mudita/MMD).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
