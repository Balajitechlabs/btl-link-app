# Privacy Policy

**Effective date:** January 1, 2027  
**App:** BTL-link (`com.balajitechlabs.btllink`)  
**Developer:** [Balajitechlabs](https://github.com/Balajitechlabs)

BTL-link is an open-source Android utility built to stay lightweight and tracker-free.

## Summary

- **No trackers, ads, or analytics**
- **No accounts or sign-in required**
- **Local history stored only on your device**
- **Direct device-to-service requests for third-party domains**

## Data stored on your device

BTL-link stores the following in private Android app storage (`SharedPreferences`):

- Up to **200 recent shortened links** (original URL, short URL, expiration time, status flags, and delete token for first-party links)
- Your preferences (selected domain, default expiration preset, auto-copy, tracking-parameter stripping, notification toggle, theme, and Quick Sheet options)

You can remove individual items or clear all history inside the app at any time.

## First-party domains (`btl.dpdns.org`, `s-url.devs.dev`)

When you shorten a URL with a BTL first-party domain:

- The request is sent to the BTL edge backend (`btl.dpdns.org` / `s-url.devs.dev`).
- Links support auto-expiration (`Once`, `24h`, `48h`, `7d`), optional passcode lock, and remote deletion using your device's delete token.
- Non-passcode links are encrypted at rest on the backend.
- Once a link expires or is deleted remotely, it is removed from the backend database.

## Third-party domains (`is.gd`, `v.gd`)

When you explicitly choose `is.gd` or `v.gd`:

- Requests are sent **directly from your device** to `is.gd` / `v.gd` — they are never proxied through BTL servers.
- Stats logging (`logstats`) is disabled on API requests made by BTL-link.
- **Optional anonymous count:** By default, after a link is created on `is.gd` or `v.gd`, the app sends one anonymous counter ping (`POST https://btl.dpdns.org/api/stats/third-party`) containing **only** `{ "provider": "is.gd" }` or `{ "provider": "v.gd" }`. No original URL, short URL, custom alias, or user identifier is sent. You can turn this off anytime in **Settings → Anonymous third-party count**.
- `is.gd` and `v.gd` are independent services governed by their own terms and privacy policies:
  - [is.gd Terms & Conditions](https://is.gd/terms.php)
  - [is.gd Privacy Policy](https://is.gd/privacy.php)
  - [v.gd Terms & Conditions](https://v.gd/terms.php)
  - [v.gd Privacy Policy](https://v.gd/privacy.php)
- Third-party short links are **permanent and public**. Do not shorten sensitive, confidential, or private URLs with `is.gd` or `v.gd`.
- Removing a third-party link in BTL-link History only removes it from your device; it cannot delete the link from `is.gd` or `v.gd`.

## Optional permissions & network calls

- **Notifications (`POST_NOTIFICATIONS`)**: used only to show quick Copy/Share actions after shortening a link.
- **GitHub Releases check**: checks `github.com/Balajitechlabs/btl-link-app` releases for app updates.
- **Install unknown apps**: requested only if you choose to download and install an update APK from within the app.

## Open source & contact

The full source code is available under the MIT License at [github.com/Balajitechlabs/btl-link-app](https://github.com/Balajitechlabs/btl-link-app).

For privacy questions or issues, open an issue on GitHub or email `balajitechlabs.github@gmail.com`.
