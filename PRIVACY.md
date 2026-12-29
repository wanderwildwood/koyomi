# Privacy

Last updated 29 December 2026.

Datebook reads and writes the calendars already on the phone. It reaches the network only to
fetch the calendar links you add yourself and, if you sign in to your own calendar server, to
sync with that server. It uses the camera only while you scan a QR code for a link.

That is the whole policy. The rest of this page is the evidence for it, because a privacy
policy that cannot be checked is just a promise.

## Permissions

`app/src/main/AndroidManifest.xml` declares these, and no others:

- `READ_CALENDAR` and `WRITE_CALENDAR` — the phone's calendar store, which is the whole
  point of the app.
- `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `SCHEDULE_EXACT_ALARM` and
  `RECEIVE_BOOT_COMPLETED` — for reminders: to show one, to show it on the whole screen, to
  wake on time for it, and to set the next one again after the phone restarts. The restart
  permission also keeps the few-hourly fetch of calendar links scheduled.

- `INTERNET` — for two things only:
  - the calendar links you add (Settings → Add calendar link): a plain download of that address,
    every few hours, when the app opens and when you pull down in Settings. Nothing from your calendars is sent;
    the only thing that leaves the phone is the request for the link (`data/Subscriptions.kt`, `data/LinkRefresh.kt`).
  - your own calendar server, once you sign in to it (Settings → Calendar server): the calendars
    you chose are kept the same on the phone and on that server, in both directions: every 15
    minutes, hour or 4 hours as you choose, after each change and when you ask. New calendar makes
    one there, with the name and color you give it. That server, the one whose address you typed, is the only one
    contacted (`davsync/`, see below).
- `READ_SYNC_SETTINGS`, `WRITE_SYNC_SETTINGS`, `READ_SYNC_STATS` — to turn on and read the sync
  of Datebook's own calendar account. They give no access to anything else.
- `ACCESS_NETWORK_STATE` — only for the calendar server's "Wi-Fi only" switch: whether the
  phone is on Wi-Fi now, so its own syncs can wait for it. Nothing else about the network is read.
- `CAMERA` — only while the QR scanner is open, to read a calendar link from a code. Nothing is
  recorded or saved, and the camera is let go when the scanner closes.

## Your calendar server

Signing in (Settings → Calendar server) asks for the server's address, your user name and a
password; an app password made for this phone is best, where the server has them. Nothing is
kept until the server has answered. The password is then sealed with a key in the phone's
keystore, which cannot be exported, and kept only in the phone's own account store, which no
other app can read; it is sent only to that server's domain, and over `https://` unless the
address is on your home network or a VPN (a private or Tailscale address). Over plain `http://`
the password is not encrypted, and it goes, once asked for, to whatever machine answers at that
address on the network the phone is on: away from home, that may not be your server. Use
`https://` where you can. The account appears
in the phone's settings under Accounts, and Remove account takes it and its calendars off the
phone; the server keeps everything.

**Home's Nextcloud account.** If Home (the launcher) is signed in to a Nextcloud and gives its
account to this app, Calendar server offers "Use the phone's Nextcloud account" in place of
signing in here. The app makes sure Home is the real one (its package and signing certificate)
before it asks. It keeps only the choice: which user on which server, and Home's stamp for the
password. The password itself is copied, sealed as above, into the sync account only while Home
has it: it is read from Home again when the app comes to the front, before each sync and when
Home says it changed while the app is in front, and taken off the next time the app opens or
syncs after Home signs out, is gone, or holds another account.
Then nothing syncs, and the calendars stay on the phone. "Stop using it" removes the account and
its calendars from the phone (the server keeps them). The app sends Home nothing.

The sync code is DAVx5's (bitfire, GPL-3.0), copied into this app in `dav4jvm/`, `synctools/`
and `davsync/`, not a separate app or service. If an event was changed on the phone and on the
server at once, the server's version is kept and the phone's is saved beside it as "(phone's
copy)", so nothing is lost.

Calendars from DAVx5, or from whichever account put them on the phone, are still synced by that
app, under its own permissions.

## Calendar links

A link such as Google's "secret address" lets anyone who has it read that calendar, so it is
treated as a secret. It is kept in the app's private storage (`subscriptions` preferences), is
excluded from backup and device transfer (as is everything else of the app's:
`res/xml/no_backup.xml`), is never written to a log, and is shown on screen only as the
server's name. Only `https://` is used (`webcal://` is read as `https://`); `http://` is refused.
Removing a followed calendar deletes that calendar and its events from the phone.

**Save the calendar links** (Settings) writes the followed calendars' names and addresses to a
plain text file you choose through the phone's file picker, and only when you ask, so a new
phone can follow them again. That file holds the secrets: keep it somewhere private. **Follow
the links in a saved file** reads such a file the same way, checks all of it first, and only
adds calendars; it removes nothing.

## What is stored

The events themselves live in the phone's calendar store, not in this app. The app keeps a few
small files of its own in `SharedPreferences`, in its private storage:

- `settings` (`data/Settings.kt`): which view it opens on, the first day of the week, whether
  week numbers show, the calendar and the reminders a new event and a new all-day event start
  with, each calendar's all-day reminder, whether a reminder fills the screen, whether the screen
  turns with the phone, the two lock-screen switches, and whether the DuraSpeed note has been seen.
- `dark_mode` (`ui/DarkMode.kt`): whether dark mode is on, whether the app's own switch holds
  over the phone's and Home's, and Home's switch as last heard, with Home's stamp for it.
- `all_day_state` (`alerts/AllDayReminders.kt`): which all-day reminders have rung and which are
  snoozed, each known by its calendar, a hash of the event's UID or title, its day and its kind,
  and forgotten once its day is over.
- `alerts_shown` (`alerts/AlertRecord.kt`): which of the phone's own reminders Datebook has shown,
  each known by its event's number in the phone's calendar store, the event's start and the time
  the reminder was due, and forgotten after about a week.
- `subscriptions`: the followed calendar links, described above.

An event being written when the phone stops the app in the background is kept in the app's
saved screen state, which Android holds for it, so it comes back as it was (`data/EditorState.kt`).

If Home is installed, the app asks it whether its dark mode is on, and sends it nothing.

If Atlas, the map app, is installed, a tap on an event's place hands the words of that place to
Atlas to search for. Nothing goes to Atlas until you tap it.

## The lock screen

If the Glance app is installed and its lock-screen panel is on, Datebook hands it today's events
- their titles and times - to show on the lock screen, where anyone holding the phone can read
them. It answers Glance alone, through a provider any other app is refused by
(`glance/GlanceProvider.kt`), and hands over nothing while **Settings → Today's events on the
lock screen** is off. Nothing leaves the phone.

A reminder's notification follows the phone's own lock-screen setting: if the phone hides
notification content while locked, a locked phone shows only "Reminder" and the time, not the
event's name or place. While **Settings → Reminders fill the screen** is on (it starts on), a
reminder that falls due lights the screen; over the lock screen it too shows only "Reminder" and
the time, and the event's name and place appear once the phone is unlocked. Dismiss and snooze
work without unlocking. Switch it off to keep reminders to the notification alone.

## No analytics

No crash reporting, no telemetry, no advertising identifier, no third-party SDK. The
dependencies in `app/build.gradle.kts` are AndroidX (Jetpack Compose, CameraX), Mudita's MMD
component library, ZXing (which reads the QR code on the phone, with no Google services) and,
for syncing with your own server, the sync code taken from DAVx5 (dav4jvm and synctools) with
the libraries it is built on: Ktor, OkHttp, ical4j, ez-vcard, Guava, SLF4J and Apache Commons.
None of them reports anything anywhere. The full list is under Licenses in About.

## Checking for yourself

```
aapt2 dump badging app-release.apk | grep uses-permission
```

That prints every permission the built app actually carries.

Besides the permissions above it prints one more:

```
uses-permission: name='com.wanderwildwood.koyomi.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

That one is not mine and is not a permission in the sense you care about. AndroidX defines
it automatically for every app; it is a signature-level permission scoped to this package,
which only this app can hold, and it grants access to nothing.

<!-- shared-about privacy section -->
## Who we are

Datebook is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. What you put in Datebook stays on your phone. The only things that go out are the requests described above: a download request for each calendar link you add (to Google Calendar, for example), which carries nothing from your calendars; and, only if you sign in to your own calendar server, the sync with that server, which carries your sign-in and the calendars you chose to sync there. Nothing is sent to the developer, so the developer holds no data about you.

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

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Datebook is sold or shared.

Since Datebook keeps what it stores only on your phone, you can exercise most of these rights yourself: change or delete events in the app, remove a followed calendar link or your server account in Settings, clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.

Datebook connects to the services whose calendar links you add (Google Calendar, for example). They are separate from this app and from its developer, and what they receive is covered by their own privacy policies; ask them about what they hold.
If you point Datebook at a server of your own, what that server keeps is yours to manage.
<!-- /shared-about privacy section -->

<!-- shared-about legal section -->
## Legal basis (EU / EEA and UK)

The app gives the developer no personal data, so the developer needs no legal basis for it under the GDPR. What the app does on this phone, it does for you and for your own use. When it contacts a service or a server, it does so to provide a feature you use (Article 6(1)(b) GDPR).

## How long data is kept

What the app keeps on this phone stays until you delete it, clear the app's data in Android's settings or uninstall the app. Anything saved, shared or synced outside the app stays there until it is removed there. How long a service or a server keeps a request is set by whoever runs it.
<!-- /shared-about legal section -->
