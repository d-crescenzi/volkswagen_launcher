# Volkswagen Launcher

An Android launcher that replaces the home screen of the aftermarket head unit fitted to a VW Polo
6R. It's a single screen, landscape, built for use in the car: everything you need is within
thumb's reach without digging through menus.

## Screenshots

Media panel open:

![Media panel](ASSETS/media-panel.png)

App panel open:

![App panel](ASSETS/apps-panel.png)

## A few specs

- Hardware: XY Auto F9212B head unit (Allwinner T3 SoC, 2 GB of RAM), 1024×600 screen locked to
  landscape. It runs Android 10 AOSP, and it is neither Android Automotive nor Android Auto.
- App: Kotlin and Jetpack Compose, single module, `minSdk` 24. No ViewModel, no route-based
  navigation, no dependency injection: one `Activity` that mounts the screen.
- Light and night themes defined in-house, with a single blue accent. The system font scale is
  pinned to 1, so text sizing is the app's call and not the vehicle's settings.
- No ADB to install: copy the APK onto a USB stick and install it from the unit's file manager.

## CAN bus events

Reverse-engineering the unit's vendor apps (dec 2026) showed what a normal, sideloaded app can
actually read off the car. The raw CAN stream reaches Android only over an AIDL framework service
(`canbus_service`) that does not deliver to a non-system app, so speed, RPM, doors, handbrake and
fuel are **out of reach** without root. What the firmware does broadcast, and we can listen to:

| Event               | Broadcast action                                              | Notes                                                                                                                                 |
|---------------------|---------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------|
| Reverse gear        | `android.backcar.action.PREPARE_START` / `FINISH`             | verified live; also `xy.send.backcar.channel` (`xy_channel=10`). The one solid signal — good for auto-switching to the reverse camera |
| Ignition (ACC)      | `xy.android.acc.on` / `xy.android.acc.off`                    | on/off                                                                                                                                |
| Outside temperature | `xy.auto.canbus.RX_OUTTEMP_CON`                               |                                                                                                                                       |
| Climate / A-C       | `xy.auto.canbus.RX_AIR_CON`, `com.xygala.canbus.airconstatus` |                                                                                                                                       |
| Parking sensors     | `xy.auto.canbus.RX_BACKRADAR_CON` / `RX_BACKORBIT_CON`        | radar / reverse trajectory                                                                                                            |

The listener and parser live under `service/canbus/`, kept as reference and **currently unused** —
nothing starts them. Details and the full chain are in [CAR.md](CAR.md).

Hardware details live in [CAR.md](CAR.md), the code rules in [AGENTS.md](AGENTS.md).
