# 暦 koyomi — Datebook

A calendar for an E Ink phone: month, week, day and agenda, repeating events of any
ordinary shape, and reminders that light the screen.

*Koyomi* is the everyday Japanese word for a calendar, and the older one for an almanac —
the printed year that told you the days, the moons and when to plant.

Built for the [Mudita Kompakt](https://mudita.com/products/kompakt/), whose 4.3" panel has
sixteen grays, a slow redraw, and is read outdoors as often as indoors.

| | |
|---|---|
| ![Month](../screenshots/month.png) | ![Week](../screenshots/week.png) |
| ![Repeats](../screenshots/repeat.png) | ![Agenda](../screenshots/agenda.png) |

## Where the calendars come from

It shows and changes the calendars already on the phone — the same store every calendar app
on Android reads. It can also sync with your own calendar server by itself: under Settings,
Calendar server, pick Nextcloud, iCloud, Zoho or another CalDAV server, sign in with an app
password, and choose which calendars to keep here, or make a new one there. It syncs every 15
minutes, hour or 4 hours, as you choose (on Wi-Fi only, if you like), and after each change,
and when an event was changed on both sides it keeps both. If Home, the launcher, is signed in to a
Nextcloud, the same screen offers "Use the phone's Nextcloud account": no second sign-in, and
when Home signs out, Datebook stops syncing too and keeps the calendars on the phone. It reaches the network only for that
sync and to fetch the calendar links you add yourself (below), and uses the camera only while the
QR scanner is open.

Calendars that [DAVx5](https://www.davx5.com/) or another account keeps on the phone show here
too, and an event made or changed here reaches their server because DAVx5 carries it there.
Datebook warns you when a calendar it would sync looks like one DAVx5 already brings in, so the
same events don't arrive twice.

**Google Calendar goes through DAVx5 too**, and its sign-in opens in the phone's default
browser. The Kompakt's built-in one is refused by Google ("Error 403: disallowed_useragent").
Readers of the KompaktCalendar thread on the Mudita forum found the way past it: install
[EinkBro](https://github.com/plateaukao/einkbro), make it the default browser, then add the
Google account in DAVx5.

**A calendar by its link.** Settings → Add calendar link follows any iCalendar address
(https:// or webcal://; plain http:// is refused), such as a Google or Outlook calendar's
secret address or a school's or club's. Paste it, or scan the QR code that holds it. It is kept
as a read-only calendar on the phone, fetched again every few hours in the background, when the
app opens and when you pull down in Settings, and each fetch replaces that calendar's events
whole. If a fetch fails the last copy stays and the server's own words are shown. Remove deletes
that calendar and its events, nothing else. The address is a secret: it is kept only in the
app's private storage, left out of backups, never logged, and only its server name is shown.

A calendar called **PC Sync** may appear under Settings → Calendars. The phone's own calendar
store makes it; it belongs to no account, so nothing saved in it leaves the phone.

## What it does

**Four views.** A month of days with a mark for each event; a week and a day as a timeline,
twelve hours at a time, changed by a swipe up or down; and an agenda of the six months ahead.
A swipe across turns one page and stops. Nothing scrolls on its own and nothing animates.
Back returns to the Month view, and from the Month view leaves the app.

**Search**, the magnifier at the top, finds events by name, place or notes, from a year back to
two years ahead.

**Dark mode** is a switch in Settings: the same screens, white on black. It also follows the
phone's own dark setting. On KompaktOS that setting alone decides, and the switch is not shown.

**Repeats of every ordinary shape.** Every so many days, weeks, months or years; chosen days
of the week; the 25th of the month or the fourth Friday or the last one; forever, until a
date, or a number of times. "Every 10 days, 5 times" is one screen. The rule is written and
read by Etar's own parser, so what comes from the server is read the way Etar reads it.

A rule this app cannot show — two days of the month, a rule set on the server with parts it
has no control for — is said so and left exactly as it is. Nothing here rewrites a rule it
did not make.

**Change or delete one occurrence**, every later one, or all of them.

**A swipe down at the top of the agenda asks the calendars to sync** (Datebook's own account, DAVx5 or another), as Settings' Sync calendars does.

**Reminders from the phone's own store**, so the ones set on the server ring here too, and
each one rings once, whether or not another calendar app on the phone, such as the one that
comes with KompaktOS, has shown it too. With the screen asleep a reminder wakes it with the
event on it; there is a setting for a notification alone.

**Today's events on the lock screen**, with
[Glance](https://github.com/wanderwildwood/hitome) installed: what is left of today, all-day
events first. Settings has the switch, and under it a second, off until you turn it on: once
today's events are over, the next one to come, with its day.

**It asks before deleting**, on the row itself: the first press arms it, the second does it,
and it stands down as soon as you do anything else.

**Other apps' "add to calendar" opens here.** The new-event screen comes up filled in with
what the other app sent — title, time or all day, place, notes, and a repeat — and nothing
is saved until you press Save. "Show this event" from another app opens the event. An event
that came from an app able to show what it was made from - a ticket added from
[Wallet](https://github.com/wanderwildwood/satsuire) - has an "Open in Wallet" button
under its title, while that app is on the phone. An event's place, tapped, opens in
[Atlas](https://github.com/wanderwildwood/chizu) to find it on the map; it is underlined
while Atlas is on the phone, and a long press still selects it.

**Calendar files open here.** An .ics file, from a mail attachment, a download or a file
manager, lists the events in it with their dates, times and places; choose the calendar and
press Add. Times keep their own time zone and are shown in the phone's; repeats come across
as they are written. When one repeating event comes with edited single days (a moved
week, a canceled one), the moved day is added as an event of its own and its old day is taken out
of the repeat, as other calendar apps do. An invitation is added as a plain event and no reply is sent. Opening
the same file twice adds its events once.

**Define in an event's notes.** The notes can be selected, and the menu over them offers
Copy, and Define from [Dictionary](https://github.com/wanderwildwood/jibiki) where it is
installed, behind the ⋮.

## What it does not do

It has no guests or invitations, shows no event colors (a new server calendar can be given
one), and has no widget. It
does not answer invitations, and it does not keep the reminders written into a calendar
file: an added event gets the reminder a new one would.

## On a Mudita Kompakt

DuraSpeed, a MediaTek service on the Kompakt, closes installed apps a few minutes after the
screen goes dark and keeps them closed until they are opened again. For Datebook that means
reminders do not go off: closing an app this way cancels the alarms it has set. Mudita's own
apps are on its allow list; this one has to be added, once.

Kompakt's Settings has no way in to DuraSpeed: no menu entry, and no search box to look for it
in. Its own screen will not open for another app either, but its App info page will. While
Datebook is at risk, its **Settings** shows a row saying so, with **Open DuraSpeed**; then, on
the phone:

1. Tap **Open** on DuraSpeed's App info page.
2. Switch **Datebook** on in the list: the one whose icon has no box around it, since Mudita's own
   calendar is listed as Calendar too. **On means allowed** to run in the background, which is
   easy to read the wrong way around. Switching DuraSpeed off at the top works too, for every app.
3. Back in Datebook, tap **It's switched on**. Datebook cannot read DuraSpeed's list, so this is
   how it knows; if DuraSpeed shuts it down anyway, the row comes back.

## Getting it, and keeping it

Download <https://github.com/wanderwildwood/koyomi/releases/latest/download/koyomi.apk> and
sideload it. That address always points at the newest release, and every release publishes a
`.sha256` beside the APK if you would rather check than trust.

For updates without doing this by hand, add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/koyomi

It will offer each new release as it appears. **The application id is settled** — updates
install over what you have, keeping your settings and anything the app has stored.

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## Building

```
./gradlew assembleRelease
```

A release is signed by a keystore in `signing/`, which is not in this repository. Without
it the release APK builds **unsigned** and will not install anywhere — there is no
fallback key by design.

## Credit

After [KompaktCalendar](https://codeberg.org/davidanderlohr/KompaktCalendar) by David
Anderlohr, which showed what a calendar on this phone should feel like, and
[Etar](https://github.com/Etar-Group/Etar-Calendar), whose repeat rules, and whose ways of
saving a changed occurrence of one, this follows. The repeat-rule parser
(`com.android.calendar.calendarcommon2`) is carried unchanged from Etar and is the Android
Open Source Project's, Apache License 2.0.

The sync with your own server is adapted from [DAVx5](https://github.com/bitfireAT/davx5-ose)
by bitfire web engineering and the DAVx5 contributors, GPL-3.0-or-later (in `davsync/`), and
carries their dav4jvm (MPL-2.0, in `dav4jvm/`) and synctools (GPL-3.0, in `synctools/`)
libraries, each with its own license file.

The interface is Jetpack Compose against [MMD](https://github.com/mudita/MMD), Mudita's
E Ink component library, including its date picker and time input.

Icons are [Material Symbols](https://fonts.google.com/icons), Apache License 2.0.

## License

**GNU General Public License, version 3 only (GPL-3.0-only).** See [LICENSE](../LICENSE).

KompaktCalendar, Etar and DAVx5, the projects this derives from, are published under the GPL
version 3; dav4jvm keeps its own Mozilla Public License 2.0.

Copyright © wander wildwood, © David Anderlohr, © the Etar and Android Open Source Project
authors, and © bitfire web engineering and the DAVx5 contributors, for the parts that are
theirs.
