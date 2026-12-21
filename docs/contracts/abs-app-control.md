# Audiobookshelf+ control contract (theSiegs fork)

How other apps (Glint, Tasker, the Home Assistant companion app, launcher shortcuts) open,
play and control books in the theSiegs build of the Audiobookshelf app, and what it publishes
about the book that is playing. Owner: the audiobookshelf-app project. Everything here is
written so it can go upstream; names keep the upstream `com.audiobookshelf.app` prefix so the
same intents work with the store app if upstream takes them.

- Fork package: `com.thesiegs.audiobookshelf` (label "Audiobookshelf+"). Store app:
  `com.audiobookshelf.app`. Address intents to a package or component so the right app gets them.
- Ids: `libraryItemId` is a server library item id (current server) or a downloaded item's local
  id (`local_...`); `episodeId` is a podcast episode id. Both must match `^[A-Za-z0-9_.:-]{1,128}$`.
- Contract version: 1 (2026-12-20). Additive changes only; anything removed or renamed gets a new
  version here first.

## 1. Item links (open, read, play)

```
audiobookshelf://item/<libraryItemId>[?action=open|read|play][&episodeId=<episodeId>]
```

| action | effect |
|---|---|
| `open` (default) | opens the app on the item page |
| `read` | opens the item's ebook at the saved reading position |
| `play` | opens the item page and starts playback (podcast: the given episode) |

- Send as `Intent(ACTION_VIEW, uri)` with `setPackage("com.thesiegs.audiobookshelf")`.
- Links opened from a browser (intent has `CATEGORY_BROWSABLE`) never play: `play` becomes
  `open`. Apps that send the intent themselves may play.
- The app waits for its server connection before routing; a server item while offline lands on
  the home screen with an error.
- Code: `utils/itemLink.js`, `pages/item/_id/index.vue`, `ItemLink.kt`, `MainActivity.kt`.

## 2. Playback commands (no UI)

Start the invisible activity `com.audiobookshelf.app.PlaybackControlActivity` in the app's
package with one of these actions. It forwards one checked command to the player and finishes;
it returns nothing.

| action (`com.audiobookshelf.app.action.` +) | extras | effect |
|---|---|---|
| `PLAY` | optional `libraryItemId`, `episodeId` | resume the paused or last book; with an id, play that item (download preferred) |
| `PAUSE` | | pause (only if the player runs) |
| `PLAY_PAUSE` | | pause if playing, else like `PLAY` |
| `NEXT_CHAPTER` | | start of the next chapter (no chapters: next audio file) |
| `PREVIOUS_CHAPTER` | | start of this chapter, or the previous one within its first 3 s |
| `SET_SLEEP_TIMER` | `minutes` 1-720, or `endOfChapter` true | sleep timer, like the app's own |
| `CANCEL_SLEEP_TIMER` | | cancels the sleep timer |
| `SET_SPEED` | `speed` 0.5-3.0 | playback speed, also saved |

- Extras may be typed or strings (`"30"`, `"1.25"`, `"true"`).
- Only `PLAY` and `PLAY_PAUSE` may start the player. The rest are ignored when nothing is loaded.
- It is an activity because Android 12+ only lets a (briefly) visible app start a foreground
  media service; a broadcast would fail in the background.
- Tasker: Send Intent, Action as above, Package `com.thesiegs.audiobookshelf`, Class
  `com.audiobookshelf.app.PlaybackControlActivity`, Target Activity.
- Home Assistant companion: notification `message: command_activity` with `data:
  {intent_package_name: com.thesiegs.audiobookshelf, intent_class_name:
  com.audiobookshelf.app.PlaybackControlActivity, intent_action: com.audiobookshelf.app.action.PLAY}`.
- Code: `PlaybackControlActivity.kt`, `player/PlaybackControlRequest.kt`, `PlayerNotificationService.onStartCommand`.

### Voice / search

`android.media.action.MEDIA_PLAY_FROM_SEARCH` (activity `com.audiobookshelf.app.PlayFromSearchActivity`,
extra `query`, optional `android.intent.extra.title`) and `MediaSession` `playFromSearch` search the
current server's book libraries and downloads, play the best title match, and resume the last
book when the query is empty or nothing matches. Starts no UI.

## 3. Now playing (MediaSession)

Read with `MediaControllerCompat` (session of the app's `PlayerNotificationService`).

Metadata (`getMetadata()`), besides the usual title/author/art/duration (whole book):

| key | value |
|---|---|
| `android.media.metadata.TRACK_NUMBER` | current chapter, 1-based (when the book has chapters) |
| `android.media.metadata.NUM_TRACKS` | number of chapters |
| `com.audiobookshelf.app.metadata.LIBRARY_ITEM_ID` | library item id (server, or local id) |
| `com.audiobookshelf.app.metadata.EPISODE_ID` | podcast episode id |
| `com.audiobookshelf.app.metadata.CHAPTER_TITLE` | current chapter title |

Session extras (`getExtras()`, `Callback.onExtrasChanged`), prefix `com.audiobookshelf.app.extra.`:

| key | type | value |
|---|---|---|
| `LIBRARY_ITEM_ID`, `EPISODE_ID` | String | as above |
| `CHAPTER_INDEX` | int | 0-based; absent without chapters |
| `CHAPTER_COUNT` | int | |
| `CHAPTER_TITLE` | String | |
| `CHAPTER_START_MS`, `CHAPTER_END_MS` | long | whole-book times |
| `BOOK_DURATION_MS` | long | |
| `BOOK_POSITION_MS` | long | whole-book position at the snapshot |
| `TRACK_START_OFFSET_MS` | long | whole-book start of the current audio file |
| `TIME_LEFT_MS` | long | book time left at the current speed, at the snapshot |
| `PROGRESS` | double | 0.0-1.0 |
| `PLAYBACK_SPEED` | float | |
| `SLEEP_TIMER_ACTIVE` | boolean | |
| `SLEEP_TIMER_REMAINING_MS` | long | real time left at the snapshot; absent when none |
| `SLEEP_TIMER_END_OF_CHAPTER` | boolean | timer stops at the chapter end |
| `UPDATED_ELAPSED_REALTIME_MS` | long | `SystemClock.elapsedRealtime()` of the snapshot |

- The extras are a snapshot, refreshed on chapter and track changes, seeks, play/pause, speed and
  sleep timer changes, and at each chapter end while playing; not every second.
- `PlaybackState.position` is relative to the current audio file. Live whole-book position =
  `TRACK_START_OFFSET_MS` + `PlaybackState.position` (extrapolated by the state's speed and update
  time as usual).
- The sleep timer only counts down while playing; count `SLEEP_TIMER_REMAINING_MS` down only while
  the state is PLAYING.
- Code: `player/NowPlayingInfo.kt`, `PlayerNotificationService.updateNowPlayingInfo`.

## 4. Browsing the library (media browser)

`PlayerNotificationService` (`android.media.browse.MediaBrowserService`) answers Android Auto,
Wear, Google and Automotive, plus:

- apps the user turned on in Settings > "Apps that can browse your library". Any app that connects
  and is refused is listed there. Turning one on pins its signing certificate.
- apps pre-approved at build time (`trustedMediaBrowsers` gradle property, `package:certSha256`).
  The theSiegs build pre-approves `com.thesiegs.glint` (certificate
  `e2a4d2ec…189ea0eb`, full value in `android/gradle.properties`).
- The calling uid must own the package. System UI gets only the recent root (media resumption).

Approved apps get the same tree as Android Auto (root `/`, continue listening, libraries, recent,
downloads), search, and `playFromMediaId` / `playFromSearch`.

## 5. Launcher shortcuts

Long-press the app icon: **Resume** (`resume_last`, runs `PLAY` above, label names the last book)
and **Continue reading** (`continue_reading`, item link with `action=read` for the last opened
ebook). Both can be pinned to the home screen.

## Branches

Each piece is its own branch for upstream: `fix/widget-cold-resume` (upstream PR #2046 plus fixes),
`feature/playback-intent`, `feature/more-commands`, `feature/media-resumption`,
`feature/voice-cold-start`, `feature/now-playing-metadata`, `feature/item-links`,
`feature/trusted-browsers`, `feature/shortcuts`. The build on the phone is `thesiegs`.
