# Privacy

Last updated 31 December 2026.

Speedometer asks for one thing — where you are — and never sends it anywhere, because it
has no way to send anything anywhere.

That is the whole policy. The rest of this page is the evidence for it, because a privacy
policy that cannot be checked is just a promise.

## Location, and nothing else

`app/src/main/AndroidManifest.xml` declares exactly two permissions, both for the same
thing:

```
android.permission.ACCESS_FINE_LOCATION
android.permission.ACCESS_COARSE_LOCATION
```

A speedometer needs a fix good enough to tell one second from the next. Coarse location
cannot produce a speed at all, so the meter starts only once fine location is granted.
Coarse is declared and asked for alongside it only because Android 12 and later ignore a
request for fine location on its own.

There is **no `INTERNET` permission**. Without it Android will not let the app open a
network connection, so nothing it knows can leave the phone even by accident, and no
promise from me is load-bearing.

There is **no `ACCESS_BACKGROUND_LOCATION`**, and no service of any kind. The GPS and the
barometer are switched on when the app comes to the front and switched off again the
moment it leaves — see `MainActivity.kt`, which ties both to `ON_RESUME` and `ON_PAUSE`.

## What happens to your position

It is turned into the numbers on the screen and then thrown away. The app keeps no
history, no track, no trip log, and no file of any kind holding a position.

The only things written to storage at all are which units you chose and which location
provider to read from — four short strings in `SharedPreferences`, all in
`meter/Preferences.kt` — one yes/no beside them saying whether you have refused location
after Android explained why it is needed (so the app can point you to its settings; it is
cleared once location is allowed), one saying you have answered the driving warning shown at the
first start, and whether dark mode is on, kept in `ui/DarkMode.kt`.

If Home (`com.wanderwildwood.iori`) is installed, the app asks it whether its dark switch is
on, so the two follow one switch. That is all it reads from Home, and it sends Home nothing.

## Backups

The app is excluded from Android's phone backups (`allowBackup` is false), so even its few
settings stay on the phone.

## The barometer

Air pressure is read from the phone's own sensor. It never leaves the phone either, and
on a phone with no barometer the app simply does not show those rows.

## No analytics

No crash reporting, no telemetry, no advertising identifier, no third-party SDK of any
kind. The dependency list in `app/build.gradle.kts` is AndroidX, Jetpack Compose and
Mudita's MMD component library, and nothing else.

## Checking any of this for yourself

The source is here in full. If you would rather not read it:

```
aapt2 dump badging app-release.apk | grep uses-permission
```

That prints every permission the built app actually carries. It prints three lines:

```
uses-permission: name='android.permission.ACCESS_FINE_LOCATION'
uses-permission: name='android.permission.ACCESS_COARSE_LOCATION'
uses-permission: name='com.wanderwildwood.sokudokei.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

The first two are the ones described above. The third is not mine: AndroidX defines it
automatically for every app, it is signature-level and scoped to this package so only this
app can hold it, and it exists so a runtime-registered broadcast receiver is not exported
to other apps. It grants access to nothing.

There is no `INTERNET` in that list, which is the claim above without having to trust me.

## Safety

Do not use this app while driving, riding or flying. Readings come from a phone's GPS and
barometer, can be wrong or late, and are not for navigation or enforcement.

<!-- shared-about privacy section -->
## Who we are

Speedometer is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. Speedometer keeps what you put in it on your phone and sends nothing to the developer, so the developer holds no data about you.

## How to contact us

Write to email@wanderthe.dev about your data, this policy or anything else. The same address is in the app, under About.

## Your rights

If you are in the EU, the EEA or the UK, the GDPR gives you the right to:

- see the personal data held about you (access)
- have it corrected (rectification) or deleted (erasure)
- limit how it is used (restriction)
- object to its use (objection)
- get a copy to take elsewhere (portability)
- withdraw your consent at any time, where something rests on it
- complain to a data protection supervisory authority, for example the one where you live

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Speedometer is sold or shared.

Since Speedometer keeps what it stores only on your phone, you can exercise most of these rights yourself: clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.
<!-- /shared-about privacy section -->

<!-- shared-about legal section -->
## Legal basis (EU / EEA and UK)

The app gives the developer no personal data, so the developer needs no legal basis for it under the GDPR. What the app does on this phone, it does for you and for your own use.

## How long data is kept

What the app keeps on this phone stays until you delete it, clear the app's data in Android's settings or uninstall the app. Anything saved, shared or synced outside the app stays there until it is removed there.

## Dark mode

When Home, the author's launcher, is on the phone, the app follows its dark mode switch. It asks Home only whether dark mode is on, and the answer stays on the phone.
<!-- /shared-about legal section -->
