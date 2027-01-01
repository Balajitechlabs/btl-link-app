# Third-Party Notices

BTL-link is not affiliated with, endorsed by, or sponsored by the third-party services listed below.

## Third-party URL shortener services

### `is.gd` and `v.gd`

BTL-link supports optional, direct client-side shortening using the public APIs of `is.gd` and `v.gd`.

- **Direct requests:** Requests go directly from your Android device to `https://is.gd/create.php` or `https://v.gd/create.php` with `logstats` disabled. They are not proxied through BTL servers.
- **Anonymous count only (opt-out):** When enabled in Settings, BTL-link increments an aggregate provider count (`is.gd` / `v.gd`) on `btl.dpdns.org` with no URL, alias, or personal data.
- **Rate & concurrency limits:**
  - `200` shortened links per hour per IP (combined pool across the service).
  - Maximum `5` concurrent connections (BTL-link enforces a client-side limit of `4` concurrent requests and does not auto-retry rate-limit errors).
- **Chaining prohibited:** Shortening URLs from other URL shorteners (such as `is.gd`, `v.gd`, `btl.dpdns.org`, `bit.ly`, `tinyurl.com`, `t.co`, etc.) is blocked client-side.
- **Permanent links only:**
  - Links cannot be deleted, edited, or auto-expired after creation.
  - Removing a third-party link in BTL-link History only clears your local device history.
- **Supported vs unsupported options:**
  - **Supported:** Custom alias (`5–30` characters: letters, numbers, and underscores) and client-side tracking-parameter stripping.
  - **Not supported:** Auto-expiration timer, passcode/PIN lock, remote delete, or remote availability checking.
- **Privacy & warranty:**
  - Short links on `is.gd` and `v.gd` are public and may be guessable; never shorten sensitive or private URLs.
  - Both services are provided as-is without warranty of any kind.

Official policies:

- [is.gd Terms & Conditions](https://is.gd/terms.php)
- [is.gd Privacy Policy](https://is.gd/privacy.php)
- [v.gd Terms & Conditions](https://v.gd/terms.php)
- [v.gd Privacy Policy](https://v.gd/privacy.php)

## Companion ecosystem & open-source dependencies

- **[Essentials](https://github.com/sameerasw/essentials)** by Sameera Sandakelum — companion Android app ecosystem and `island-sdk` integration (refer to upstream repository for license details).
- **AndroidX, Jetpack Compose, Material 3, Kotlin Coroutines** — Apache License 2.0.
- **ZXing** (local QR code generation) — Apache License 2.0.

See [LICENSE](./LICENSE) for BTL-link's MIT License.
