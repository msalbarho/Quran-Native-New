# On-demand Quran assets plan

The current bundled Zipformer and translation databases remain the fallback. This plan does not remove them or switch production URLs.

## Delivery

1. Establish Play Asset Delivery packs with stable IDs for Zipformer and each translation language. Use on-demand delivery and a versioned manifest of expected byte counts and SHA-256 hashes generated from the release inputs.
2. Resolve an asset through a single provider that checks a verified installed pack, then the bundled fallback. Keep the fallback in the first migration release so existing installations, offline users, and non-Play builds can still operate.
3. Show download size, network requirement, progress and cancel before requesting a pack. Initiate only on explicit user selection. Resume through the Play delivery API; do not create an unrelated downloader for PAD.
4. Verify the installed pack's version, file set and checksum off the main thread before exposing it. Keep the previous verified version until the new pack passes validation. Recover from cancellation, insufficient disk space, missing Play services and corrupt downloads using the bundled fallback.
5. Load model/translation handles only from the selected verified location. Close handles before reclaiming a pack. Never delete the active model or an in-use SQLite file.
6. Preserve language IDs, translation schemas and Zipformer configuration. Retain the chosen language/engine even when a pack is temporarily unavailable, with a clear download/fallback message.

## Release gates

Test clean installation, update from the bundled version, no network, interrupted/resumed download, cancellation, checksum failure, low storage, process death and pack updates. Verify recognition quality and translation contents against the bundled assets. Decide hosting/PAD ownership and non-Play distribution before changing packaging.

Timing stores already use cached or packaged fallback data when remote timing retrieval is unavailable. Preserve that behavior. Their absence should not be presented as a failed Quran download when the user can continue reading or listening.
