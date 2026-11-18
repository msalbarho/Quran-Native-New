# CODEX_HANDOFF — Quran-Native redesign (2026-11-18)

## Branch / state
- Repo `D:\Quran-Native-New`, branch `codex/modern-madinah-phase4`. Nothing pushed.
- Phase 1, Phase 2 done. Recent commits: `2bbc83f` share backgrounds, `4affb06` Phase 1, `bb0f87c` title/splash,
  `91e0aa2` Phase 2 (604 share fonts + random share background), `ab222a7` lighter intri11 + clean word sheet,
  `5cf963f` top-bar sizing, then the "loose ends + theme audit" commit that adds this file.
- Feature inventory / no-loss checklist: `REDESIGN_FEATURE_CHECKLIST.md` (keep it updated every phase).
- Debug APK ~180 MB (`app\build\outputs\apk\debug\app-debug.apk`), build: `.\gradlew.bat :app:assembleDebug`.
- adb helper scripts: `C:\Users\msalb\redesign-shots\` (`shot.ps1 <name>`, `list.ps1`, `tap.ps1 "<text|desc>" [idx]`
  (checks the foreground app), `tapxy.ps1 x y`, `gopage.ps1 N`, `sheet.py out.png a b c`, `a11y.ps1 <name>`
  (unlabelled / <48dp clickables), `contrast.py` (WCAG ratios from screenshot + uiautomator dump), `themes.ps1`).

## Mahmoud's rules (all mandatory)
- No backups. No push, no merge, no force-push. `git add` specific paths only. Commit per phase.
- Test ONLY on the Galaxy A72 (`adb -s R58R52QMR7Z ...`). NEVER touch the S24 Ultra.
- Debug builds only. `adb install -r` only — never uninstall. Never run `connectedDebugAndroidTest`.
- Never share or post from the phone (previews only). Don't operate `com.albarho.fm`.
- Check the foreground app before every tap. Reset any `wm size/density` overrides; `font_scale` stays 1.1.
- No keys/secrets in code. Don't break Android Auto (`media/PlaybackService`, `media/auto/*`). Don't change the launcher icon.
- Layouts generic and responsive (BoxWithConstraints / insets / measured sizes), never device-specific.
- No function may be lost (update `REDESIGN_FEATURE_CHECKLIST.md`).
- Share-video rules: 15dp gap above the nav bar, halved top gap, preview audio without notification,
  default range 1..min(10, surah length), fixed watermark.
- Respect reduce-motion and the background/motion toggle (`sceneBackground`).
- Don't remove the «عثماني» font option (it renders KFGQPC Hafs Unicode + drawn gold marker).
- Never delete the project-root ModernMadinah / audit folders without asking.
- At the very end restore the phone: theme = day, palette = عنبر (amber), reading position p498 (Ad-Dukhan 40), tajweed on.
- Final report file: write `REDESIGN_FINAL_REPORT.md` (commits, done/skipped per item, cleanup list with bytes saved,
  final APK size, key screenshot paths under `C:\Users\msalb\redesign-shots\final2\`, risks).

## Done in the last commit (verify on device once)
- Mushaf top bar: every action is a guaranteed 48dp touch slot (`TopBarSlot`, `requiredSize`) while the visual is 32–44dp;
  pill no longer clips. Order (t248u, right→left): Home, Search, Tajweed, Day/Night … Settings, ⋮.
  Home: Search, Day/Night … greeting … Settings. Listening: Day/Night … title … Settings.
- Tajweed toggle persists (`UserPreferences.tajweedColors`, atomic toggle).
- Covered page header (surah/juz/hizb) hidden from TalkBack while the bar shows.
- Training header separator: thin spaces + gold dot.
- Page-number folio: 48dp touch height (layout slot unchanged). Index tabs: 48dp, Role.Tab + selected.
- Phase 3 partial: "Follow system theme" setting (Settings → Appearance; explicit day/night turns it off; VM combines
  `isSystemInDarkTheme()`); shared `ui/shell/OfflineErrorState.kt` (`friendlyErrorMessage`, retry 48dp) used in Tafsir
  (retry), Video maker (retry reloads the selection only, never re-shares) and the word-sheet share error.
- Theme audit (t249u, t256u, t257u): title follows the palette (deep accent by day, lighter tint at night,
  `contrastingTint` ≥ 4:1); greeting/subtitle ≥ 6:1 vs paper; Listening day ink deeper, muted 0.90 / night muted 0.86;
  Home title ~55 % size (cap 165dp), less padding. Splash title unchanged (brown).
- New strings: `res/values{,-ar,-nb}/strings_redesign.xml` (other locales fall back to English — translate them).

## Unverified WIP (compiles, NOT checked on the device)
- t256 title colour: `HomeScreen.kt` `HomeCalligraphicTitle` uses `contrastingTint` (palette accent by day, lighter tint at night). Verify all 8 palettes.
- t257 Home title ~55 % (`fillMaxWidth(0.51f).widthIn(max = 165.dp)`), splash unchanged.
- t259 soft scrim: `ui/shell/SoftTextScrim.kt` (`Modifier.softTextScrim`) behind the Home title and the Listening surah name
  (`ListeningScreen.kt` `SceneAnchoredTitle`). Check it looks soft (no edges) in every palette/mode; tune alphas.
- Theme audit screenshots taken BEFORE the scrim: `C:\Users\msalb\redesign-shots\themes_before\` (pre-fix) and
  `themes\` (after contrast fixes, before scrim). Contact sheets not made yet.

## Remaining work, in this order
0. t255 / t257 / t258 Home fits one screen (title ~55 %, first card top at the open book's middle, anchored to the
   image's drawn rect) → t256 title colour per palette (verify) → t259 scrim (verify) → t249 audit: run `themes.ps1`
   + `python contrast.py`, make `final2\themes_home.png` and `final2\themes_listening.png`, restore palette عنبر + day.
   Then items 3–7 below (Phase 3, 4, 5, cleanup, final report).
1. **Home fits ONE screen, no scrolling (t255u, FIRST).** `ui/shell/HomeScreen.kt`: wrap in `BoxWithConstraints`,
   compute available height (minus status bar + `BottomNavBarHeight`), tighten spacing, move cards up, scale the scene/
   header height, title and greeting on short screens; keep `verticalScroll` only as a fallback (tiny screen / big font).
   Verify on the A72 at font_scale 1.1, day + night.
   **t258u (combine with this):** the top of the first card must sit at about the vertical middle of the open book on
   the rehal in the Home scene image (around the stand base). Measure that point once as a fraction of the scene
   image's height (`fBook`), then at runtime: `cardTopY = imageTop + fBook × drawnImageHeight`, using the image's
   real drawn rect (ContentScale/crop offset from the scene composable in `ui/theme/SceneBackground.kt` / `HomeScreen.kt`),
   so it works on any screen. Title is already ~55 % (t257u). Show a Home screenshot.
2. **Re-check theme audit** after any Home change: run `themes.ps1` (8 palettes × day/night, Home + Listening),
   `python contrast.py`, contact sheets `final2\themes_home.png` / `themes_listening.png`. Known weak spots before the
   last fixes: greeting/subtitle on أبيض/ليلكي, title on سماوي-night/ليلكي, Listening times «٠:٠٠» and «إيقاف»
   (≈2.2–3.7). Quick-action labels behind the nav blur were measured low (scrolling artefact; goes away with item 1).
3. **Phase 3 rest:** TalkBack labels + 48dp audit on all screens with `a11y.ps1` (remaining: unlabelled scrim views in
   Index/Settings sheets); offline states for any other network path (`data/audio/SurahAudioStore.kt`,
   `AyatTimingStore.kt`, `share/QulWordTimings.kt`, `recitation/engine/WhisperModelManager.kt`);
   on-demand downloads for zipformer (assets/zipformer ≈ 70 MB) and translations (≈ 30 MB): NOT safe to ship without a
   host/Play Asset Delivery — write a plan only (PAD on-demand packs, keep bundled fallback, checksum + resume).
4. **Phase 4:** continue-listening card on Home (`UserPreferences.playbackProgress`, `HomeScreen.kt`); playing-ayah
   highlight already exists (blue) — just note it; sleep timer in Listening (`ui/listening/*`, pause via
   `media/AudioController`); daily wird reminder (opt-in, request POST_NOTIFICATIONS — already in the manifest — at the
   moment of opt-in, AlarmManager inexact daily + receiver, channel "Daily wird"); search-hit highlight
   (`ui/search/SearchScreen.kt` → page highlight in `HolyQuranApp.kt` `highlight.wordId`); home-screen widget
   (AppWidgetProvider + RemoteViews, opens last page; no new deps); reading streaks/stats (record epoch day + page turns
   in `UserPreferences.setLastPage`, card on Home).
5. **Phase 5:** Ayah of the day on Home (deterministic by date from local DB); long-press an ayah to bookmark
   (gesture in `ui/mushaf/MedinaCanvasPage.kt`, bookmarks repo used by `ui/bookmarks/BookmarksScreen.kt`; keep tap →
   word sheet); "What's new" screen (once per versionCode, also from Settings); Play Store screenshots day + night →
   `C:\Users\msalb\redesign-shots\play\` (and copy to `/workspace/redesign-shots/play/` if possible).
6. **Cleanup (t230u)** — verify each with `git grep` + build, then `.\gradlew.bat :app:lintDebug` (UnusedResources):
   candidates: old `UthmaniTitle`, the classic (non-modern) look paths if fully replaced (`LocalMadinahPicker` false
   branches), `IslamicSceneBackground` / `ChromeFrameDecor` if unused, `assets/floral_ornament.xml` (0.8 MB) and
   `floral_ornament` drawables, old splash assets incl. `public/splash.png`, unused strings in ALL locales (incl.
   `strings_redesign.xml`), unused fonts, unused dependencies (`libs.versions.toml`). Record bytes saved.
7. Restore the phone (see rules), write `REDESIGN_FINAL_REPORT.md`, commit.

## Known risks
- Theme reset bug not reproduced (night toggle is atomic now; settings StateFlow starts at defaults before DataStore loads).
- Old share video (`renderSlide`) has no UI entry point; only build-verified.
- Madinah-font share markers use native page colours; the marker-colour option affects «عثماني»/«نسخ» only.
## PRIORITY 0 (user t261, do before everything else)
Listening screen: the surah name (e.g. «البقرة») changes position when switching day/night. It must sit at ONE fixed position (between the minarets above the dome) identical in day and night, anchored by the same image fractions for both scene_day and scene_dusk (if the two images differ in framing, use a single shared anchor so the text never moves). Only colours may change between modes. Then apply the t259 soft feathered scrim behind it at that fixed position. Verify on the A72 by toggling day/night and comparing screenshots: the text bounds must be identical.

## PRIORITY 0b (user t262)
Index screen (الفهرس: surahs / juz' / hizb tabs): remove the Settings (gear) icon/option from its top bar. The index is only an index; Settings stays reachable from Home, Mushaf and Listening top bars. Keep the remaining index icons aligned.

## PRIORITY 0c (user t263) - REPLACES the t259 scrim approach
User finds the current blob scrims behind the Home greeting/title/subtitle unprofessional (they look like dirty grey smudges / a smeared streak behind «مساء الخير»). Remove ALL blob/oval scrims (Home greeting, title, subtitle, and Listening surah name). Replace with:
1. A full-width vertical gradient over the top of the scene image (from the status bar down, fading to fully transparent well before the dome/text-free area), with no visible edges or shape; dark in light-text modes, light in dark-text modes, low alpha (~25-35% at top).
2. A tight text glow/shadow hugging the glyphs only (e.g. Compose Shadow with small offset 0 and blurRadius ~6-10dp, contrasting colour, alpha ~0.5-0.7; for the vector title draw a blurred copy behind it). No rectangular or oval area may be visible.
Apply the same to the Listening surah name (at its fixed position, see 0). Verify on the A72 in day+night and at least 3 palettes; zoom screenshots to confirm no visible patch.

## NEXT SESSION PRIORITY (user t268) - do these first, after reading state from git log (latest: 757bac5 scrim fix)
1. Mushaf top bar: move the Meanings/Translation (المعاني / الترجمة) button out of the three-dots menu into the top bar as an icon (keep 48dp targets, keep bar compact so it never covers the first line). Order RTL: Home, Search, Tajweed, Meanings/Translation, Day/Night, Settings, ⋮.
2. Remove the Settings and Day/Night entries from the three-dots menu everywhere (they now live in the top bar), so users don't get confused by duplicates.
3. FULL CLEANUP approved by user ("نظف كل شي"): delete phase/audit folders and zips in the project root, temporary python/ps1 scripts not used by the build, unused code/resources/fonts/strings/libraries (verify with git grep + lint UnusedResources before each delete), fix remaining lint errors (missing translations, RestrictedApi, WrongConstant) where safe. Do NOT remove the «عثماني» font option or hafs.ttf (still used as fallback) and do NOT touch anything outside D:\Quran-Native-New. No backups. Keep Android Auto and launcher icon untouched.
4. Build debug, install on A72 only (adb -s R58R52QMR7Z install -r), verify Mushaf top bar + menu + Home/Listening, commit per step, write a short final report in REDESIGN_FEATURE_CHECKLIST.md. No push.
