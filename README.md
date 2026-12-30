<img src="screenshots/icon-512.png" width="96" alt="">

# Datebook

A calendar with month, week, day and agenda views, repeating events and reminders. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 7.1 or later.

| | | | |
|---|---|---|---|
| ![Month](screenshots/month.png) | ![Week](screenshots/week.png) | ![Repeating events](screenshots/repeat.png) | ![Agenda](screenshots/agenda.png) |

## Features

- **Your calendars:** shows and changes the calendars already on the phone.
- **Sync:** with Nextcloud, iCloud, Zoho or another CalDAV server.
- **Calendar links:** follow a Google, Outlook, school or club calendar, read-only.
- **Repeats:** all the ordinary shapes; change one, later ones or all.
- **Reminders:** they light the screen, with snooze.
- **Search:** find events by name, place or notes.
- **Calendar files:** open .ics files and add their events.
- **Lock screen:** today's events, with Glance installed.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- On a Kompakt, switch Datebook on in DuraSpeed, or reminders do not go off. [How to](docs/GUIDE.md#on-a-mudita-kompakt).
- Google Calendar syncs through [DAVx5](https://www.davx5.com/). Its sign-in needs a default browser such as [EinkBro](https://github.com/plateaukao/einkbro).
- There are no invitations, event colors or widget.

## Install

Download [koyomi.apk](https://github.com/wanderwildwood/koyomi/releases/latest/download/koyomi.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

No analytics or tracking. The app goes online only for the calendar links you add and your own calendar server, and uses the camera only to scan a QR code for a link. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

After [KompaktCalendar](https://codeberg.org/davidanderlohr/KompaktCalendar) by David Anderlohr, and [Etar](https://github.com/Etar-Group/Etar-Calendar), whose repeat rules it follows. The repeat-rule parser is the Android Open Source Project's (Apache 2.0), carried from Etar. Sync is adapted from [DAVx5](https://github.com/bitfireAT/davx5-ose) by bitfire web engineering and contributors (GPL-3.0-or-later), with their dav4jvm (MPL-2.0) and synctools (GPL-3.0). Interface with Mudita's [MMD](https://github.com/mudita/MMD), icons from [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
