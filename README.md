# FreeWay

**Free as a dove.** FreeWay is a free, open-source Android proxy client.
No account, no sign-up, no servers of its own — bring your own subscription
or configuration and connect in a couple of taps.

FreeWay is based on the [v2rayNG](https://github.com/2dust/v2rayNG) code
base and the Xray core, rebranded with its own visual identity. It is
released under the GNU General Public License v3.0 (see `LICENSE`).

## Features

- No login or registration — install and go
- Add subscriptions by pasting a URL, scanning a QR code, or importing
  from the clipboard or a file
- Supports the protocols of the underlying core: VMess, VLESS,
  Shadowsocks, Trojan, SOCKS, HTTP, WireGuard, Hysteria2, MASQUE,
  proxy chains and policy groups
- Server list with latency testing (ping and real delay), search,
  drag-to-reorder and per-group tabs
- Rule-based and global routing modes, per-app proxy, custom routing
  rulesets and DNS settings
- Light and dark themes in a sky/teal "dove" palette
- Localized in English, Chinese (Simplified/Traditional), Vietnamese,
  Russian, Persian, Arabic, Azerbaijani, Bengali, Bakhtiari and
  Portuguese (Brazil)

## Building

Requirements: JDK 21, Android SDK platform 37.1 + build-tools 37.0.0,
NDK 30.0.16248370 (for the HEV tunnel library).

```sh
git clone --recurse-submodules <this repo>
cd <repo>

# 1. Native core: download the libv2ray AAR matching the AndroidLibXrayLite
#    submodule tag (see .github/workflows/build.yml for the exact steps).
# 2. HEV tunnel: NDK_HOME=<ndk path> bash compile-hevtun.sh
#    then copy the produced libs/ into V2rayNG/app/
# 3. Point the build at your SDK:
echo "sdk.dir=/path/to/Android/Sdk" > V2rayNG/local.properties

cd V2rayNG
./gradlew :app:assemblePlaystoreDebug     # debug build
./gradlew :app:testPlaystoreDebugUnitTest # unit tests
```

Release builds are signed automatically when a `keystore.properties`
file exists two levels above `V2rayNG/` (project-specific credentials,
never committed); otherwise bring your own signing setup. Release APKs
are written to `app/build/outputs/apk/playstore/release/`.

## Remote config (promo / announcement / footer)

FreeWay has three optional, remotely controlled UI slots on the main
screen: a **promo card** (top), an **announcement dialog**, and a
**support/contact footer** (bottom). All three are **off by default** and
stay off unless a remote config turns them on; nothing is fetched from any
project-operated server.

At most once per app cold start, off the main thread, the app tries these
sources in order and uses the first valid config:

1. `https://cdn.jsdelivr.net/gh/freeway-client/freeway-config@main/config.json`
2. `https://raw.githubusercontent.com/freeway-client/freeway-config/main/config.json`
3. The public Telegram channel **@freewaycfg** — the web preview
   (`https://t.me/s/freewaycfg`) is scanned newest-first and the first post
   containing a valid config JSON object wins.
4. Built-in default: everything off. Any failure is silent.

Config format (all fields optional; missing = off/empty):

```json
{
  "promo_enabled": false,
  "promo_title": "",
  "promo_text": "",
  "promo_url": "",
  "announcement_enabled": false,
  "announcement_id": "",
  "announcement_title": "",
  "announcement_content": "",
  "footer_enabled": false,
  "footer_text": "",
  "footer_url": "",
  "footer_contact": ""
}
```

Behavior:

- **Promo card** — shown when `promo_enabled` is true and title, text and
  URL are all non-empty. Tapping opens `promo_url` in the browser. The
  close button dismisses it; a dismissal is remembered per
  (URL + title) pair, so changing either shows the card again.
- **Announcement** — shown as a dialog when `announcement_enabled` is true
  and id and content are non-empty, **once per `announcement_id`**; use a
  fresh id for each new announcement.
- **Footer** — a slim bar pinned to the bottom of the main screen when
  `footer_enabled` is true and `footer_text` is non-empty. Tapping the bar
  opens `footer_url` (if set); tapping the `footer_contact` line copies it
  to the clipboard.

To change the switches, edit `config.json` in the `freeway-config` repo
and/or post the new JSON to the Telegram channel — no app update needed.

## License

GNU General Public License v3.0. FreeWay is a derivative of
[v2rayNG](https://github.com/2dust/v2rayNG) (GPL-3.0); the Xray core is
provided by AndroidLibXrayLite under its own license terms.
