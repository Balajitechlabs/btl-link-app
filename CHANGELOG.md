# Changelog

All notable changes to BTL-link are documented in this file.

## v0.6 (2027-01-01)

### Added
- Optional third-party shortening via `is.gd` and `v.gd` directly from the device (no BTL server proxy, `logstats` disabled, max 4 concurrent requests, chained shortener blocking).
- Grouped vertical 4-domain picker (`First-party • BTL` and `Third-party • External`) with `DomainPickerSheet` on the Shorten tab.
- Click-to-expand third-party summary bar (Home tab and Quick Share Sheet) with summary chips and live `X/200 this hr` local quota counter.
- `3rd party` filter chip and per-domain breakdown (`BTL: X • 3rd party: Y`) in History, showing exact `is.gd` / `v.gd` host badges.
- Privacy Policy and Third-Party Notice bottom sheets in Settings → About, plus `PRIVACY.md` and `THIRD_PARTY_NOTICES.md`.
- Opt-out **Anonymous third-party count** toggle in Settings (sends only `{ "provider": "is.gd" | "v.gd" }` to `btl.dpdns.org/api/stats/third-party` — never URLs, aliases, or user IDs).
- Clearer permanent-link toast when shortening via Quick Settings tile or Share Sheet on third-party domains.

### Fixed
- Third-party links in History no longer show fake database deletion messages; dialogs clearly state removal is local only.
- Fixed `Inspect` button for `is.gd` / `v.gd` links to use the official `-` preview suffix instead of `+`.
- Dynamic domain status indicator in Settings hero card and BTL-only hint on Default Expiration when a third-party domain is selected.
- Externalized UI labels into `strings.xml` and aligned all new components with BTL-link's native Material 3 styling.

## v0.5
- Version bump and release preparation.

## v0.4
- Updated Island SDK integration (`com.sameerasw.island`) with remote options (`open_in_sheet`, `show_expired`, `show_count_badge`) and Essentials/Island host detection.
