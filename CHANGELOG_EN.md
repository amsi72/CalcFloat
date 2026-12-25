# Version History

## v1.4
- Added the "Explore my other apps" section on the About screen with official icons, descriptions, and direct download links.

## v1.3
- Hardened in-app updater security: strict HTTPS enforcement, fail-closed APK signature verification, safe redirect and filename validation, and download size limits.
- Fixed offline update checks so connection errors are accurately reported instead of showing up-to-date.
- Improved stability in the floating window (safe layout updates, Android 11+ window metrics, copy timers, and coroutine cleanup), extreme-number calculations, and permission settings fallback.
- Added explicit ProGuard/R8 rules, unit tests, and removed a duplicate drawable resource.

## v1.2
- Added direct launch of the floating calculator when tapping the CalcFloat app icon on the home screen/app drawer (in addition to the Quick Settings Tile).
- Applied the new realistic Saturn-ring calculator icon to both the app launcher and the About screen.

## v1.1
- Added the "Support the project" screen in the menu with Pix (quick key copy) and Mercado Pago contribution options.
- Added a bottom "Close" target when dragging the minimized bubble to close the app directly.
- Fixed the bottom-right resize handle area so it no longer overlaps the "=" key at small window sizes.

## v1.0
- Official initial release of CalcFloat with resizable floating window, customizable themes, transparency, paper tape list, PT/EN/ES support, and in-app updates.
