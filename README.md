# كورة (Kora)

An Android app for watching live football: the matches of the day, grouped by competition, with the
kick-off time, both teams and a player that opens the match you tap. Arabic, right to left, dark,
no ads, and nothing in the interface that names where the streams come from.

- `com.youssef.kora`, minSdk 26, targetSdk 35, Kotlin + Jetpack Compose.
- Release signing material is not in the repository: CI signs from repository secrets, so every
  release still carries the same certificate and installs over the one before it (see Release signing).
- Releases are built by GitHub Actions on every push to `main` and published as an APK asset on a
  `v<versionName>` tag.


## Release signing

Nothing that signs a release is in this repository. CI reads four repository secrets -
`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and
`RELEASE_KEY_PASSWORD` - decodes the keystore into the runner's temp directory, signs the APK, and
deletes the decoded file straight after the build. The certificate has not changed, so an update
still installs over the version before it.

A local release build signs from an untracked `keystore.properties` at the repo root:

```
storeFile=/absolute/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without those secrets or that file, `assembleRelease` produces an unsigned APK.

## The two sections

**المباريات** — the match list. One source is active: a free public JSON feed of football matches
(categories, leagues, teams, kick-off times, and the feeds that carry each match). It is polled every
60 seconds and on pull of the refresh button. Each match opens the player with its own feeds; if a
feed fails the player moves to the next one, and only then shows a failure message.

**القنوات الرسمية** — free official channels: the broadcasters and platforms that publish their own
channels free to air. A channel is a stream that is always on, not a fixture, and the section says
nothing about the match list.

## Source layer

`data/source/MatchSource.kt` and `ChannelSource.kt` are the only seams between the app and the
network. A source returns the app's own `Match` / `Channel` models, so replacing a dead provider is
one class plus one line in `KoraRepository.defaultMatchSources()`. The UI never learns where the data
came from.

- `DamiTvSource` — active. Free public endpoint, no key.
- `SportStreamSource` — present but switched off: its endpoints need a paid API key, and
  `isConfigured` is false until one is set.
- `OfficialChannelsSource` — the official channel list, filtered to platforms that publish their own
  channels free.

## Rules the code keeps

- Every network call has a hard ceiling (6 s connect, 8 s read, 9 s call), and the repository puts a
  12 s budget around each source. One dead source can never freeze a screen.
- The last good list is kept in memory, so a failed refresh shows the previous matches with a quiet
  notice rather than an empty screen.
- Empty and failure states are written, not left blank: no endless spinner.

## Build

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
./gradlew testReleaseUnitTest    # the parser, the playlist filter, the grouping, the formatter
./gradlew :app:lintRelease
```

## Tests

`app/src/test` holds the rules that can be checked without a device: the feed parser against a
captured response, the M3U reader and the official-platform filter, the section grouping, the Arabic
kick-off formatter, and the version comparison. Playback and gestures are only proven on a phone.
