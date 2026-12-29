# RouteAlert (Safe Read-Only Android App)

A lightweight, **read-only** Android helper app that checks incoming delivery offers from **Zomato, Rapido, and Porter** against your current active drop-off and shows a floating **Green / Red / Amber** banner at the top of your screen.

## Safety Guarantee
- **NO auto-clicking or auto-accepting:** `android:canPerformGestures="false"` is hardcoded in `accessibility_service_config.xml`.
- **NO `dispatchGesture()` or `ACTION_CLICK` anywhere in the code.**
- The floating banner uses `FLAG_NOT_FOCUSABLE`, so it never blocks you from tapping Accept or Decline manually.

## How to Build & Install on Your Phone
1. Unzip `RouteAlert-Android.zip` on your computer.
2. Open **Android Studio** (Koala / Ladybug or newer) and click **Open** → select the `RouteAlert` folder.
3. Let Gradle sync once (internet required the first time).
4. Connect your Android phone with **USB Debugging** enabled, then click **Run (▶)** to install directly on your phone.
   - Or choose **Build → Build Bundle(s) / APK(s) → Build APK(s)** to get `app-debug.apk`.

## Setup on Your Phone
1. Open **RouteAlert**.
2. Tap **Allow Display Over Other Apps** and enable it.
3. On Android 13+, if Accessibility is grayed out ("Restricted Setting"):
   - Go to **Settings → Apps → RouteAlert → ⋮ (top right) → Allow restricted settings**.
4. Tap **Open Accessibility Settings → Downloaded apps → RouteAlert (Read-Only Order Scanner)** → turn **ON**.
5. Enter your active drop-off area (e.g., `Navrangpura, Ahmedabad`), set your **Match radius** (default `3.0 km`), and tap **Set Drop-off**.
6. Tap **Test Green** / **Test Red** to preview the floating alert banners.

## Why the "Recent Captured Order Text" Log Exists
Delivery apps frequently change their pop-up layouts and sometimes only show a neighborhood name instead of the full address. During a shift, open RouteAlert to see the exact text captured from Zomato/Rapido/Porter pop-ups so you can fine-tune `extractLikelyDropArea()` in `OrderAccessibilityService.kt` for your city and app versions.

## Honest Note on Platform Terms
Even though this app **never** clicks buttons or automates acceptance, delivery platforms' Terms of Service can still frown upon third-party tools that read their screens via Accessibility. Use thoughtfully at your own discretion.
