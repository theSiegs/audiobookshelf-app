# audiobookshelf-app (theSiegs fork): boundaries

| Name | Kind | Owner | Contract |
|---|---|---|---|
| `com.thesiegs.audiobookshelf` (Audiobookshelf+) | Android package on the house phones | audiobookshelf-app | this repo, branch `thesiegs` |
| `audiobookshelf://item/<id>?action=open\|read\|play` | item link | audiobookshelf-app | [abs-app-control.md](abs-app-control.md) §1 |
| `com.audiobookshelf.app.action.*` via `PlaybackControlActivity` | playback commands | audiobookshelf-app | [abs-app-control.md](abs-app-control.md) §2 |
| `com.audiobookshelf.app.metadata.*`, `com.audiobookshelf.app.extra.*` | MediaSession now-playing | audiobookshelf-app | [abs-app-control.md](abs-app-control.md) §3 |
| media browser access (Settings list, `trustedMediaBrowsers`) | library browsing for other apps | audiobookshelf-app | [abs-app-control.md](abs-app-control.md) §4 |

Users: Glint (now-playing tile, links, commands, browsing), Home Assistant companion app
notification commands (wired by the homeassistant project), Tasker.
