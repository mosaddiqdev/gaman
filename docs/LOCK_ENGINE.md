# Lock engine

A foreground service reads usage events twice a second while the screen is on.
When a blocked app appears, it goes to the home screen and draws the lock overlay.

## Test on real phones

| Case | Expected |
|---|---|
| Open a blocked app | Home screen, then lock screen, within about a second |
| Full screen game | Same, and the game pauses |
| Rotate while locked | Lock screen fills the screen, button reachable |
| Split screen or floating window | Locks if either app is blocked |
| Video in picture in picture | Unknown, check it |
| Incoming call, alarm | Still works |
| Restart during a session | Lock returns |
| Change the clock during a session | Time left does not change |
| Swipe Study Lock from recents | Still locked |
| Xiaomi, Oppo, Vivo, Realme | Still locked after 30 minutes |

## Known limits

- Force stop, uninstall, safe mode or removing a permission ends the lock.
- Android hides overlays on some Settings pages. Going home still happens.
- Work profile and cloned apps are probably not detected.
- A restart makes the timer trust the phone clock.

## References

- https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- https://developer.android.com/about/versions/15/changes/foreground-service-types
- https://dontkillmyapp.com
- https://proandroiddev.com/why-usagestatsmanager-returned-no-foreground-app-on-a-real-android-phone-d98c58f9a98e
