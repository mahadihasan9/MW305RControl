# MW305R Control

A native Android control panel for the **MERCUSYS / TP-Link MW305R** router, written in
Kotlin with Jetpack Compose. It talks directly to the router's own TDDP web API — no
browser, no WebView, no cloud service.

The stock web panel is built for a desktop browser. This app gives you the same
capabilities with a touch-friendly UI, live statistics, and English / বাংলা support.

> Not affiliated with, endorsed by, or supported by TP-Link or MERCUSYS.
> Use at your own risk.

---

## Features

### Live monitoring
- **Real-time client list** — online/offline state, IP, MAC and per-device
  upload/download rates, refreshed every 1.5 s while the app is in the foreground.
- **Live WAN traffic graph** — download/upload sparkline with the last minute of samples.
- **Uptime, WAN IP, gateway, DNS, total transferred bytes** updated continuously.
- The **LIVE / OFF** badge in the top bar shows whether the router is answering.
- Polling stops automatically when the app goes to the background or you log out.

### Device control
- View every known client with name, IP, MAC and current speed.
- Speeds are labelled with arrows: **↓ Down** = internet → device,
  **↑ Up** = device → internet.
- **Hide offline devices** — one tap filters out the stale entries the router
  keeps from earlier sessions (the router's own list is left untouched, so a
  device reappears as soon as it comes back online). The choice is remembered.
- **Block / unblock** a device with one tap (creates and removes access-control rules).
- **Access control**: blacklist or whitelist mode, rule list, per-rule deletion.
- **Parental control**: select devices, restrict them all day, enable/disable.

### Wi-Fi
- Main SSID, password, enable/disable, SSID broadcast, security.
- Radio settings: channel (auto / 1–13), 802.11 mode, channel width, TX power,
  AP isolation.
- **Guest network**: SSID, password, LAN access, per-client up/down speed limits.

### Network
- DHCP server: enable, address pool, lease time, primary/secondary DNS.
- **Port forwarding**: list, add (single port or range, TCP/UDP/ALL), delete.
- **DMZ** host configuration.
- **UPnP**: enable/disable and live mapping table.
- WAN & LAN overview.

### Security
- Access-control rules and IP/MAC bindings (add and delete).
- Parental-control device picker.

### System
- Router model, vendor, firmware and hardware revision.
- **Change admin password** (updates the saved password automatically).
- **System logs** with severity colouring and clear-log action.
- **Ping diagnostics** with live output.
- Language switch (English default, বাংলা).
- Log out, reboot.

### Model check
On login the app reads the device block and refuses to continue unless the model
string contains `MW305R`, so you cannot accidentally push MW305R settings to a
different router.

---

## Requirements

| | |
|---|---|
| Android | 7.0 (API 24) or newer |
| Router | MERCUSYS / TP-Link MW305R (tested on MW305R 2.0, firmware 1.0.1 Build 180228) |
| Network | Phone connected to the router's LAN or Wi-Fi |

The router must be reachable over plain HTTP (the firmware has no HTTPS).
The app is designed for the stock firmware's TDDP interface; custom firmware
may not work.

---

## Build

The project uses the Gradle wrapper — no local Gradle install is required.

```bash
# Debug build
./gradlew assembleDebug

# Release build (signed, if keystore.properties is present)
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

### Signing

`app/build.gradle.kts` reads `keystore.properties` from the project root:

```properties
storeFile=app/keystore/release.jks
storePassword=your_pass
keyAlias=my_pass
keyPassword=my_pass
```

Without that file the release variant is built unsigned. **Never commit
`keystore.properties` or the `.jks` file** — both are listed in `.gitignore`.

### Toolchain

- Android Gradle Plugin 9.2.1
- Kotlin 2.2.10 / Compose BOM 2026.02.01
- compileSdk 37, targetSdk 36, minSdk 24
- JDK 17+ (Gradle 9.4.1 wrapper)

---

## Project layout

```
app/src/main/java/com/mw305r/control/
├── MainActivity.kt            edge-to-edge Compose host + language state
├── LocaleHelper.kt            locale persistence and inline tr(en, bn)
├── net/
│   ├── TdProtocol.kt          TDDP client: login, XOR codec, read/write/instr
│   ├── Models.kt              data classes for every router block
│   └── RouterRepository.kt    high-level router operations
└── ui/
    ├── AppViewModel.kt        state, actions, live polling loop
    ├── AppRoot.kt             tabs, top bar, security overlay, snackbar
    ├── components/            cards, fields, buttons, formatters
    ├── screens/               Login, Dashboard, Devices, Wifi, Network,
    │                          Security, System
    └── theme/                 colours and typography
```

The network layer is deliberately free of Android dependencies, so it can be
compiled with plain `kotlinc` and tested against a real router from a JVM.

---

## How it works (protocol notes)

The MW305R admin page speaks **TDDP** over HTTP:

```
POST http://<router>/?code=<code>&asyn=0[&id=<session>]
```

| Code | Meaning |
|---|---|
| 0 | run instruction (`systool`, `forward`, `advanced`, `main`, …) |
| 1 | write configuration block |
| 2 | read configuration block(s) |
| 5 | factory reset |
| 6 | reboot |
| 7 | authenticate |
| 10 | change password |
| 11 | logout |

Login is a challenge/response scheme:

1. `code=2` with an empty body returns the error `errno=7` plus a challenge; the
   third and fourth lines are the key and the XOR dictionary.
2. `step1 = xencode(password, "RDpbLfCPsJZ7fiv", ORG_DIC)`.
3. `session = xencode(key, step1, dic)`.
4. `code=7&id=<session>` authenticates the session.

Blocks are addressed by numeric id: `0` device, `2` logs, `4` LAN, `8` DHCP,
`12` IP/MAC bindings, `13` clients, `18` DMZ, `19/20` UPnP, `21` port forwarding,
`23` WAN status, `30` parental control, `31` access control, `32` radio,
`33` main SSID, `35` guest network.

Reads request one or more ids (`id=13#23#31`) and return the blocks in order.
Writes are line-based:

```
id 8
dhcpEnable 1
start 192.168.1.100
end 192.168.1.199
```

Live updates use a single read of blocks `13#23#31` per poll, which the firmware
answers in ~30 ms.

---

## Privacy

- The admin password is stored only in the app's private `SharedPreferences`
  when "Remember password" is enabled, and is removed when you disable it.
- No analytics, no telemetry, no third-party SDKs.
- All traffic goes directly to the router on your local network.

---

## License

Copyright (C) 2026 MW305R Control contributors

This program is free software: you can redistribute it and/or modify it under
the terms of the **GNU General Public License v3.0** as published by the Free
Software Foundation. See [LICENSE](LICENSE) for the full text.

This program is distributed in the hope that it will be useful, but **without
any warranty**; without even the implied warranty of merchantability or fitness
for a particular purpose.
