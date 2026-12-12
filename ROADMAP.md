# Honeycomb roadmap

The goal is an AI-native, watch-style operating system for Android phones. Today, Honeycomb ships as a launcher
that must stay useful on stock Android without outside services.

## Today: the Android launcher

A watch-style face with a Smart Stack (Live Updates, Now Playing, and borderless Android widgets you add), swipe-down
instant search from the face, the 7-app dynamic grid, the full app honeycomb grid and A–Z list view with scrubber,
Notification Centre, Control Centre, and built-in offline **Block** (per-app feed/short-form blocking for Reels,
Explore, Shorts, Spotlight + zero-network website blocking with categories, custom domains, 24h strict mode, and a
Quick Settings tile). Recent apps are Android's own recent-apps screen (swipe up from the bottom and hold). No
notification dots or badges by default. Signed APKs ship on GitHub Releases (and auto-update via Obtainium).

## Next for the launcher

- **Distribution:** publish a Google Play listing ([release procedure](docs/release.md)) alongside direct signed updates via GitHub Releases and Obtainium.
- **More phones:** run the [cross-device matrix](docs/testing-devices.md) on physical phones (Samsung, OnePlus, Nothing, Pixel) and document what each phone maker's permissions allow.
- **Ranking research:** study how Apple's Smart Stack decides what to show before changing Honeycomb's order. See
  [research questions and sources](docs/research.md). Prototypes are not described as features until they are verified.

## Prototype: Honeycomb’s assistant

The prototype explores how you could ask for help by voice or text from the home screen and watch the assistant work in your apps.
It is separate from the released launcher.

## Proposed: a custom Android operating system

On a physical phone, the next experiment would bring the watch face to the lock screen and give system-wide
swipes consistent haptic feedback. Installing the launcher alone does not change Android’s lock screen or system gestures.
