# Belle Apps — modern apps for the Nokia E6 (Symbian Belle)

A family of Qt Quick apps that bring WhatsApp, Telegram, e-mail, Google Drive, YouTube, music, radio,
e-books, maps, a modern web browser, remote desktop and more to the **Nokia E6** (Symbian Anna/Belle,
640×480 keyboard phone), plus a small **Node.js server** for the apps that need one.

> 🇹🇷 Türkçe açıklama: [README.tr.md](README.tr.md)

Every app speaks **English and Turkish** (follows the phone language; switch in each app's settings under
*Dil / Language*); BelleGram also speaks Arabic. The last column below shows which apps need the server.

> 🤖 **Made with AI:** these apps, the server and this documentation were written with the help of artificial
> intelligence (Claude by Anthropic). The apps are tested on a real Nokia E6.

## Apps

| App | Folder | What it does | Server |
|---|---|---|---|
| **WhatsBelle** | `apps/WhatsBelle` | WhatsApp client: chats, groups, photos, voice notes, location, reactions, QR login from the phone, two accounts (W²), status-bar notifications via [Pigler](docs/PIGLER.md) | required |
| **BelleMail** | `apps/BelleMail` | E-mail straight from the phone over TLS (IMAP + SMTP): Gmail, Yandex, Yahoo, iCloud or any IMAP account; all folders and labels, search, attachments, reply/forward, new-mail notifications while running in the background. Needs an *app password* — see [Accounts](docs/ACCOUNTS.md) | not used |
| **BelleGram** | `apps/BelleGram` | Telegram client written from scratch (MTProto 2.0, no server): chats, groups, channels, photos, files, voice notes, location, replies, reactions, notifications. You enter your own Telegram `api_id`/`api_hash` on first start — see [Accounts](docs/ACCOUNTS.md) | not used |
| **Belle Files** | `apps/BelleFiles` | Notepad + file manager + zip + backups (contacts, SMS, app settings) + Google Drive (through the server or directly with your own Google OAuth client) | optional |
| **BelleTube** | `apps/BelleTube` | YouTube: search, channels, subscriptions, comments; videos converted for the E6 | required |
| **ApiLauncher** | `apps/ApiLauncher` | Chat with GPT, Claude, Gemini and Grok; photos, image generation | optional |
| **Belle Browser** | `apps/BelleBrowser` | QtWebKit browser with tabs, reading mode, ad blocker, server-side compression for heavy HTTPS sites | optional |
| **Belle Remote** | `apps/BelleRemote` | Remote desktop for your Windows PC (LAN or through the server) + a full Chrome running on the server | required for PC-over-internet |
| **Belle Maps** | `apps/BelleMaps` | OpenStreetMap / Esri maps, search, turn-by-turn routing (OSRM), offline areas, saved places | optional |
| **BelleVideo** | `apps/BelleVideo` | Local video player with resume, playlists, audio-only mode | not used |
| **BelleWidgets** | `apps/BelleWidgets` | Home-screen widgets: battery, weather, RAM/CPU | not used |
| **BelleMiddleKey** | `apps/BelleMiddleKey` | Assign any shortcut to any key (middle key, volume keys, one-touch keys…): press, press 2–3 times or press and hold → open an app, silent ↔ previous profile, close open apps, main menu, task switcher. Built-in test screen; a tiny Qt-free background service starts with the phone. *Needs the Install Server patch (SwEvent capability), see [INSTALLING](docs/INSTALLING.md)* | not used |
| **BelleCast** | `apps/BelleCast` | Internet radio (worldwide search by country, favourites, prev/next station, recorder), podcasts and RSS news with a reader view. Streams (ICY, HTTPS, HLS) are relayed inside the phone, no server | not used |
| **BelleCeviri** | `apps/BelleCeviri` | Translator + dictionary in one app: Google (unofficial, keyless), MyMemory, DeepL, Gemini, Groq, Mistral, OpenAI, Claude; turn each provider on/off, 80+ languages, Wiktionary/TDK dictionary, history. Your own API keys are entered on the phone, never built in | not used |
| **BelleMusic** | `apps/BelleMusic` | Music player for the s60tube music service used by MIDPlay (YouTube Music, NhacCuaTui, Spotify, SoundCloud): discover, search, playlists, favourites, downloads, queue, sleep timer, headset keys | not used |
| **BelleKitap** | `apps/BelleKitap` | E-book reader for EPUB and TXT: themes, fonts, table of contents, bookmarks, resume. Search and download free books from Project Gutenberg (EPUB, many languages) and Turkish Wikisource | not used |

## Games

| Game | Folder | What it is |
|---|---|---|
| **DoTheJump** | `games/DoTheJump` | Vertical jumping game in Java ME (MIDP 2.0): three difficulty levels, moving/cloud/broken platforms, springs, rockets, shields, enemies, day-to-space sky, keys + touch + optional tilt, rotated play, Turkish/English. Install the `.jar` (not a SIS) |

PC side (Windows, .NET 4): **Belle Remote PC** (`pc/BelleRemotePC`, the desktop the phone connects to).

Screenshots: `screenshots/<App>/` (currently for the eight apps listed in the next section).

## Touch Belle phones (360×640)

Since December 2026, eight apps also lay themselves out for the touch-only Belle phones — **Nokia 700, 701, 603
and 808** (360×640 portrait, 640×360 when turned sideways). The same SIS works on the E6 (640×480) and on
these phones: the app reads the screen size when it opens and picks its layout.

| App | Version |
|---|---|
| BelleMail | 2.1 |
| BelleMusic | 2.1 |
| Belle Files | 1.7 |
| BelleWidgets | 1.7 (app screens; the home-screen widget is unchanged) |
| ApiLauncher | 1.4 |
| BelleCast | 0.4 |
| BelleKitap | 0.4 |
| BelleCeviri | 0.3 |

What changes on a narrow screen: the bottom bar shows an icon with a short label under it, side-by-side
panels move one under the other, long titles get the full width, and hints that mention keyboard keys are
hidden. The other apps still target the E6 only.

> ⚠️ **Not tested on a real touch phone yet.** The screenshots below come from the desktop **qmlviewer**
> (Qt 4.8.1, same QtQuick 1.1 as the phone) with **made-up sample data** (names, mails and addresses use
> `example.com`; news outlets and podcasts are fictional). If something looks wrong on your phone,
> please report it at <https://msahincelen.xyz/hata/>.

| | | | |
|---|---|---|---|
| <img src="screenshots/BelleMail/360x640_gelen.png" width="180" alt="BelleMail"> | <img src="screenshots/BelleMusic/360x640_calar.png" width="180" alt="BelleMusic"> | <img src="screenshots/BelleCast/360x640_radyo.png" width="180" alt="BelleCast"> | <img src="screenshots/BelleKitap/360x640_okuyucu.png" width="180" alt="BelleKitap"> |
| BelleMail | BelleMusic | BelleCast | BelleKitap |
| <img src="screenshots/BelleCeviri/360x640_sonuc.png" width="180" alt="BelleCeviri"> | <img src="screenshots/BelleFiles/360x640_dosyalar.png" width="180" alt="Belle Files"> | <img src="screenshots/ApiLauncher/360x640_sohbet.png" width="180" alt="ApiLauncher"> | <img src="screenshots/BelleWidgets/360x640_hava.png" width="180" alt="BelleWidgets"> |
| BelleCeviri | Belle Files | ApiLauncher | BelleWidgets |

Every screen is in `screenshots/<App>/` at three sizes: `360x640_*`, `640x360_*` and `640x480_*` (E6).

**For developers**
- `apps/kutuphane/ekran/` — shared helper, exposed to QML as `ekran`: `ekran.dar` (width < 480),
  `ekran.alcak` (height < 420), `ekran.dikey`, `ekran.klavyesiz` (narrow or low = touch phone, no keyboard),
  `ekran.boyut` (e.g. `"360x640"`). Add `include($$PWD/../kutuphane/ekran/ekran.pri)` to the `.pro` file and call
  `EkranDuzeni::kur(&view)` before `setSource`.
- Try the touch layout on an E6: put `test=360x640` (or `test=640x360`) in `C:\Data\E6\ekran.ini`; the
  app opens at that size, scaled to fit the screen. Delete the file to go back.
- `apps/kutuphane/qml_test_kabugu/` — the test harness behind the screenshots: `uret.py` builds stand-ins for
  the app's C++ objects from what the QML calls, and `ornek/<App>.js` holds the sample data and scenes.
  It is tied to the author's VirtualBox setup; see its [README](apps/kutuphane/qml_test_kabugu/README.md).

## Requirements

- Nokia E6 or another Symbian^3 / Anna / Belle phone with Qt 4.7.4+ (Belle ships Qt 4.8).
- **Recommended:** the community **TLS 1.2 patch** — <https://github.com/shinovon/symbian-tls>
  (Qt apps: <https://github.com/shinovon/qt-patches>; downloads at <https://nnproject.cc/tls/>).
  Details in [docs/TLS_PATCH.md](docs/TLS_PATCH.md).

## Quick start

1. **Phone** – install the `.sis` files from the Releases page or https://msahincelen.xyz (self-signed; see
   [docs/INSTALLING.md](docs/INSTALLING.md)). Apps marked *not used* in the table work right away.
2. **Server** (only for the apps marked *required* / *optional*) – on any small Ubuntu/Debian VPS copy
   `server/` and run `bash install.sh`; it prints your server address and password
   ([docs/SERVER_SETUP.md](docs/SERVER_SETUP.md)). Enter both in the app's Settings.
3. **WhatsApp** – open WhatsBelle, type your number, scan the QR code with the phone that has WhatsApp
   (*Linked devices → Link a device*).

Website and app downloads: **https://msahincelen.xyz** (BelleAppCenter on the phone installs and updates
the apps from there).

## Documentation

- [Accounts: Telegram API ID, Gmail app password](docs/ACCOUNTS.md) · [Hesaplar (TR)](docs/HESAPLAR.md)
- [Server setup](docs/SERVER_SETUP.md) · [Sunucu kurulumu (TR)](docs/SUNUCU_KURULUMU.md)
- [Installing the apps](docs/INSTALLING.md)
- [Building from source](docs/BUILDING.md)
- [TLS 1.2 / 1.3 patches for Symbian](docs/TLS_PATCH.md)
- [Pigler notifications plugin](docs/PIGLER.md)
- [Translating](docs/TRANSLATING.md)
- [Security notes](SECURITY.md)
- [Third-party components](THIRD_PARTY.md)

## Development, bug reports and support

Belle Apps is **actively and continuously developed**: new apps, fixes and features keep coming, and
updates appear on the Releases page, on https://msahincelen.xyz and in BelleAppCenter on the phone.

**Found a bug or have an idea?** Report it on the bug report page: **<https://msahincelen.xyz/hata/>** — tick
the apps that have a problem, write what you did and what happened next to each one, and send them all at once.

**Support the project** — if these apps are useful to you, a donation helps keep them going:

| | |
|---|---|
| Name | Mevlüd Şahin Çelen |
| IBAN | `TR74 0010 3000 0000 0057 9149 79` |

## Status

Personal project, developed and tested on a Nokia E6-00 with Belle Refresh (111.140.0058). Other
Symbian^3/Anna/Belle phones with Qt 4.7.4+ should work. Most layouts target 640×480; the eight apps in
[Touch Belle phones](#touch-belle-phones-360640) also lay out for 360×640 / 640×360.

These apps are **not affiliated** with WhatsApp, Telegram, Google, YouTube, OpenAI, Anthropic, xAI or Nokia.
Using unofficial clients may violate a service's terms; use at your own risk.

## License

GPL-3.0 — see [LICENSE](LICENSE) (WhatsBelle, BelleMail and BelleGram link the GPL-3.0 Pigler client
library). BelleWidgets includes Nokia's prebuilt `HSWidgetPlugin.dll`, see [THIRD_PARTY.md](THIRD_PARTY.md).
