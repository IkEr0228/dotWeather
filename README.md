# dotWeather

**English** · [Русский](README.ru.md)

OLED dark Android weather app and home-screen widgets inspired by **Nothing OS** and the Glyph Matrix. Five living dot-matrix landscapes that shift with time of day, weather, and moon phase — powered by Open-Meteo, written in pure Java with **zero Gradle**, **zero third-party dependencies**, and an APK under **300 KB**.

![Twelve Glyph-Matrix weather and sky states: sunrise, day, sunset, night, rain, fog, snow, and storm](vista.png)

## App

Tap any widget to open the full app with an interactive 24-hour LED scrubber, hourly forecast, weekly range, sun & moon trajectory, clothing advice, and six dot-matrix atmospheric telemetry gauges.

<p align="center">
  <img src="app-home.png" width="24%" alt="dotWeather main screen with Glyph-Matrix cityscape, Doto temperature, 24h LED scrubber, and hourly strip">
  <img src="app-week.png" width="24%" alt="Weekly forecast and dotted solar trajectory with moon phase">
  <img src="app-telemetry.png" width="24%" alt="2x3 dot-matrix telemetry gauges: wind compass, humidity, UV, air quality, barometer, visibility">
  <img src="app-settings.png" width="24%" alt="Settings screen with six Glyph-Matrix landscape thumbnails, widget size selector, and unit switches">
</p>

## Widgets

Three resizable home-screen widgets (**2×2**, **4×2**, and **4×4**) with pure `#000000` OLED cards, `1dp` `#2A2A2A` hairlines, native system clock, and interactive 24-hour LED bar scrubbing on the 4×4 size.

![dotWeather widgets in 2x2, 4x2, and 4x4 sizes](widgets.png)

## Five Glyph-Matrix Landscapes

Lake, coast, city, meadow, and desert — chosen automatically from local terrain, sea proximity, population, and annual rainfall, or overridden manually in Settings.

![Five landscapes across day, sunset, night, rain, and snow in circular LED dot-matrix](parajes.png)

## Hardware Instruments & Design System

Built around a strict Nothing OS Mono Dark OLED ramp (`#000000` · `#0E0E0E` · `#1A1A1A` · `#2A2A2A` · `#4A4A4A` · `#8C8C8C` · `#F2F2F2`) with **Nothing Red (`#D71921`)** reserved strictly for the single live indicator on screen (active hour, compass pointer, high UV / poor AQI warning, live solar position, active location).

Typography uses OFL-licensed **Doto** (rounded dot-matrix figures), **Manrope** (UI, Latin + full Cyrillic), and **JetBrains Mono** (tabular timestamps and telemetry). Full localization for **English**, **Russian**, and **Spanish** with an in-app language switcher (`Auto · RU · EN · ES`).

![Dot-matrix weather icons, advice pictograms, moon phases, solar curve, and atmospheric gauges](hoja.png)

## Install

Download `dotWeather.apk` from the [latest release](https://github.com/IkEr0228/dotWeather/releases/latest). Requires **Android 8.0 (API 26)** or newer.

- Package ID is `dev.iker.dotweather` — it can be installed alongside the original Orilla app without conflict.
- No accounts, no ads, and no trackers. Optional in-app update check fetches releases directly from `IkEr0228/dotWeather` on GitHub and verifies APK signature & version before installing.
- Approximate location permission is optional and requested only when tapping **Use location**.

## Privacy

`dotWeather` has no backend server, no analytics, and no telemetry. All saved places and settings stay on your device. Outgoing HTTPS requests go only to:

- **[Open-Meteo](https://open-meteo.com/en/terms)**: rounded coordinates (~1 km precision) for weather forecast, air quality (CAMS), elevation, and geocoding search. Custom place labels ("Home", "Work") never leave the device.
- **Android Geocoder**: approximate coordinates only when using **Use location**, to resolve the city name.
- **GitHub (`IkEr0228/dotWeather`)**: a `HEAD` request to `/releases/latest` (at most once per hour when opening the app, or daily if auto-updates are enabled) to check for a new release and download `dotWeather.apk`. Zero user data is sent.

## Build & Test

No Gradle required — builds directly with JDK 11+ and Android SDK (`platforms/android-35`, `build-tools/36.1.0`, `zip`, `openssl`):

```bash
# First time: generate a local release signing key (gitignored)
./construir.sh --clave-nueva

# Subsequent builds -> build/dotWeather.apk
./construir.sh

# Run the automated test suite (1,089 checks: OLED palettes, all landscapes, dot-matrix rasterizer, icons, RU/EN/ES, WMO codes)
java -Djava.awt.headless=true -cp build/pc Pruebas

# Render PC preview sheets without an Android emulator
java -Djava.awt.headless=true -cp build/pc Vista build/vista.png
java -Djava.awt.headless=true -cp build/pc Parajes build/parajes.png
java -Djava.awt.headless=true -cp build/pc Hoja build/hoja.png
java -Djava.awt.headless=true -cp build/pc Widgets build/widgets.png
```

> Keep `clave.jks` and `clave.pass` backed up privately — Android requires the same signing key to install future updates in place.

## Contributors & Credits

- **[@IkEr0228](https://github.com/IkEr0228)** — creator and maintainer of the **dotWeather** fork (Nothing OS dark redesign, circular LED Glyph-Matrix renderer, hardware telemetry instruments, Doto/Space typography, icon & widget redesign, automated test suite).
- **[@Nonit0](https://github.com/Nonit0)** — original author of [Orilla](https://github.com/Nonit0/orilla), the pure-Java weather engine and procedural landscapes this project is forked from.
- **[@Javi-Quevedo](https://github.com/Javi-Quevedo)** — upstream contributor (weather alerts, place renaming, weather sharing in [Orilla PR #1](https://github.com/Nonit0/orilla/pull/1)).
- **Visual inspiration & fonts**: [Nothing OS](https://nothing.tech), [glyph-rice](https://github.com/yasakei/glyph-rice) by [@Nebelung-cloud](https://github.com/Nebelung-cloud) / [@yasakei](https://github.com/yasakei), [Doto](https://github.com/oliverlalan/Doto), [Manrope](https://github.com/sharanda/manrope), and [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono) (OFL, see [LICENCIA-FUENTE.txt](LICENCIA-FUENTE.txt)).

## License

[MIT](LICENSE) — preserves the original copyright notice of Nonit0. Bundled fonts are licensed separately under the SIL Open Font License ([LICENCIA-FUENTE.txt](LICENCIA-FUENTE.txt)).
Nothing, Nothing OS, and Glyph are trademarks of Nothing Technology Ltd; this is an independent fan project and is not affiliated with Nothing.
