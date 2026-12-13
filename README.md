# AI Connect WebView probe

A small Kotlin and Jetpack Compose app that shows how a web page behaves inside an Android WebView left at its default settings, where `WebSettings.setSupportMultipleWindows` is false.

I wrote it to reproduce a sign in bug of [AI Connect](https://github.com/tensorpass/aiconnect) on a real phone. The screen holds a WebView and, under it, every address the WebView goes to and every line the page writes to the console, so one screenshot shows what happened.

## What it showed

On a OnePlus Nord CE4 (CPH2613), Android 16, Android System WebView 159.0.8154.58, on 14 December 2026:

| What the page does on a tap | What the WebView does |
| --- | --- |
| `window.open('', 'aiconnect-sign-in', 'popup,width=520,height=720')` | Returns the page's own window, then takes the page to `about:blank#blocked` |
| The same, then `window.stop()` | Returns the page's own window, and the page stays |
| The same, then a SHA-256 digest, then `location.assign(next)` | Reaches `next`, since that navigation starts before the blank one commits |
| The same, with `window.stop()` right after `window.open` | Reaches `next` |

Chromium says the first part in `RenderFrameHostImpl::CreateNewWindow`: in a WebView whose app does not support multiple windows, `window.open()` returns the page's window and navigates it.

## Run it

1. Connect a phone with USB debugging and run `./gradlew :app:installDebug`.
2. The app opens on its built-in page, which has the one `window.open` button of the first row.
3. To open any other page: `adb shell am start -n com.prabhat.aiconnectprobe/.MainActivity --es url <address>`.
4. To open a page served from the computer, forward its port first: `adb reverse tcp:4605 tcp:4605`, then use `http://localhost:4605/` as the address.
5. `web/probe.html` holds the four buttons of the table. Serve it with `python3 -m http.server 8765 --directory web`, run `adb reverse tcp:8765 tcp:8765` and open `http://localhost:8765/probe.html`.
6. `chrome://inspect` on the computer opens the page's DevTools.

Built with Android Gradle Plugin 9.5.3, Kotlin 2.5.0 and the Compose BOM 2026.09.00. It runs on Android 7.0 (API 24) and later.
