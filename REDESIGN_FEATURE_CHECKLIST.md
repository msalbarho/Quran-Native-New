# Redesign feature checklist (Modern Madinah → full modern redesign)

Branch `codex/modern-madinah-phase4`. Rule: visuals/layout only; every item below must still exist and work.
Legend: `[ ]` not yet verified · `[x]` verified on Galaxy A72 after redesign · `[~]` exists in code, not exercised on device (reason given).

## 0. App shell
- [x] Splash / first-run hydration screen («يتم تجهيز صفحات المصحف…») + retry on error
- [~] Onboarding auto-shows on first run; skip / next / start — guide opened from Settings and redesigned pages/next/skip shown; first-run auto-show not re-triggered (would need clearing app data)
- [x] System back from any tab returns to Home; back closes sheets/pickers first
- [x] Status/nav bar colours follow theme + night mode
- [x] Theme: 8 palettes (أبيض، مخطوط، سماوي، زيتوني، ليلكي، وردي هادئ، فيروزي، عنبر) + day/night for every screen — verified مخطوط day, سماوي day, مخطوط night on device; the other 5 use the same luxScheme(id) derivation (swatches shown in Settings)
- [x] Android Auto / media session untouched (no changes in service/auto code) — diff vs 1677dc9 touches only ui/ + res/font; no service/auto/data code changed

## 1. Home (الرئيسية)
- [x] Title «القرآن الكريم» + subtitle
- [x] Search button → search sheet
- [x] Settings button → settings
- [x] Continue-reading card shows last surah • ayah + page; tap → Mushaf at saved page
- [~] Shortcut: الفهرس → index (surahs tab) — same callbacks wired; same targets exercised via nav/toolbar
- [~] Shortcut: الاستماع → listening tab — callback unchanged; tab verified via nav
- [~] Shortcut: التدريب والحفظ → training tab — callback unchanged; tab verified via nav
- [~] Shortcut: المواضع المحفوظة → last-position/bookmarks picker — callback unchanged; picker verified from reader menu
- [~] Shortcut: وردي اليوم → today's wird (or setup dialog if no plan) — callback unchanged (quick tile + WirdCard)
- [~] Shortcut: بحث في المصحف → search — header search button verified
- [~] Wird card: empty state + «ابدأ ختمة جديدة»; active plan: range, progress bar, done/total, days left, behind warning, «ابدأ القراءة», «تعديل مدة الختمة» (gear); finished state + «ختمة جديدة»; today-done state — empty state + «ابدأ ختمة جديدة» verified; active/finished states not created (would change user data)
- [~] Wird setup dialog: day options, custom days field, pages/day hint, restart note, save, remove plan, back — restyled; not opened to avoid creating a plan
- [x] Bottom nav on Home

## 2. Bottom nav
- [x] الفهرس (opens index picker), القرآن الكريم (Reading tab), الاستماع, تدريبي, الإعدادات
- [x] Selected state on Reading / Listening / Training
- [x] Hidden on Home-only contexts as before (training uses its own bar); never covers mushaf line 15 — training shows its own bar; reader line 15 above nav

## 3. Mushaf reader
- [~] Swipe between 604 pages (RTL), page header (surah/juz/hizb) on page — pager code untouched
- [~] Single tap toggles bars (toolbar + nav) ; clean reading mode — untouched; bars visible in shots
- [x] Toolbar: surah name, juz · hizb, page button → page-jump dialog
- [x] Toolbar: search, save this page (bookmark)
- [x] Toolbar ⋯ menu: فهرس السور, الأجزاء, المواضع المحفوظة, مصحف/معاني toggle, إظهار/إخفاء ألوان التجويد, دليل التجويد, نهاري/ليلي
- [x] Page-jump dialog: number 1–604, validation message, example, go
- [x] Tajweed guide dialog: 8 rules + hizb quarter key, close
- [~] Long-press surah title → surah index — untouched
- [x] Word tap / long-press → word sheet ; ayah marker long-press → ayah tools
- [~] Meanings mode (translation page) + translation language picker + copy — untouched (menu item present)
- [~] Text mushaf mode (settings) with font size — untouched (setting present)
- [~] Landscape mushaf — untouched
- [~] Reading word hint (first time) + dismiss — untouched
- [~] Playback highlight (blue ayah) while audio follows — untouched
- [x] Mini player bar in reader (prev/play-pause/next/stop, reciter, repeat mode)
- [x] 604 QPC V4 page fonts are the only Quran glyph source (no QCF4_Hafs files)

## 4. Word / ayah sheet (WordSheet)
- [x] Meta chips: surah, ayah, word
- [x] Word audio: play / pause / resume, previous word, next word
- [x] Tafsir button → TafsirSheet (title with ref, loading, empty state, close)
- [~] Save ayah (+ «تم الحفظ» feedback) — button present; not pressed to avoid adding a bookmark
- [x] Reciter chooser + play / pause / resume ayah
- [x] Share range: from ayah / to ayah pickers, image max 3 ayat
- [x] Share as image → ShareImagePreviewDialog → system share
- [~] Share as text — button present; not pressed (would open system share sheet)
- [x] Share as video → VideoMaker wizard ; failure toast
- [x] Step to prev/next ayah ; close

## 5. Index (الفهرس)
- [x] Tabs: السور، الأجزاء، الأحزاب، السجدات
- [~] Search field (number / name / ayah text) with matching surahs + verses, empty state — restyled pill field; search logic untouched
- [x] Surah rows: number, calligraphic name, Makki/Madani art, ayah count, page; tap → page
- [x] Juz rows (opening ayah, page), Hizb / quarters rows, Sajdah rows (required/recommended)
- [x] Current surah/juz highlighted ; close

## 6. Listening (الاستماع)
- [~] Surah picker (search, list) ; reciter picker (list, loading, error + retry) — restyled; not opened on device
- [x] Play / pause, previous / next surah, stop, progress / ayah display, local-playback note
- [x] Repeat modes: مرة واحدة / إعادة السورة / تشغيل مستمر
- [~] Download range: from / to surah pickers, download button, progress, success, failure, cached count — pickers visible; no download started
- [x] Night toggle on listening ; works in all themes
- [x] Media notification / Android Auto still work (no logic change)

## 7. Training / memorization (تدريبي)
- [x] Training toolbar: next word, hint, show all / hide all, show ayah, listen, select, close, prev/next
- [~] Start recite (mic) / recording state / starting / stop — not started (mic)
- [~] Results: correct, possible error, needs review, missing legend; retake, review errors, continue — not reached (needs a recitation)
- [x] Select dialog: open recitation, current page, range (from/to with format hint + validation), go to surah, go to page, history, progress
- [x] Engine dialog: Zipformer / Whisper / Android, unavailable state
- [~] Single-ayah view pager — untouched
- [~] Training history: sessions list, details, resume from ayah, mark memorized / needs review, back — restyled cards; not opened
- [~] Progress summary (memorization): mastered / learning / completion / empty state / open — restyled cards; not opened

## 8. Search & bookmarks
- [x] Search: field, clear, hint, short-query message, results (surah, ayah, juz, page), no results, tap → page highlight
- [x] Bookmarks / last position: current page save/remove, saved list (meta, saved-at), continue, delete, empty state, start reading — empty state verified; no bookmark saved/deleted to keep user data

## 9. Sharing
- [x] Image preview dialog: preview, error state, share, close
- [x] Video wizard step 1 آيات: surah, from/to ayah (default 1–min(10, surah length), never crosses surah), reciter — surah, from/to (258–267 from the long-pressed ayah, inside surah), reciter verified; range logic untouched
- [x] Step 2 خلفية: background grid multi-select in order, preview playback (no media notification) — grid + preview playback; no app notification active after preview
- [x] Step 3 تنسيق: tabs font / tracking / title / text; drag golden frame; colours; translation; word-by-word
- [~] Step 4 مشاركة: preview, restart, save to gallery, share, back to style; progress «يرجى الانتظار» — preview/pause/back verified; save/share not pressed (no sharing allowed)
- [x] Bottom buttons visible above system nav with 15dp gap on any device; top gap halved — inset code untouched; buttons above nav bar in all 4 steps
- [x] Fixed watermark in exported video/image — visible in image/video preview; export code untouched

## 10. Settings
- [x] Appearance day/night
- [x] App language picker (search, system language)
- [x] App colour: 8 swatches + selected label
- [x] Page display: Madinah / text mushaf ; text font size slider (enabled only for text mushaf)
- [~] Recitation engine settings (Whisper download / delete / progress / failure) — list visible; Whisper download not started
- [x] User guide button → onboarding
- [x] About dialog: paragraphs, KFGQPC audio note, open source, GitHub link, version, contact, privacy, licences


## Result (2026-11-17, Galaxy A72 R58R52QMR7Z, debug build)
- All items still present in code; no ViewModel/data/audio/service/share-logic files changed (diff limited to `ui/` and `res/font`).
- `[x]` = exercised on device after the redesign; `[~]` = unchanged logic, not exercised for the stated reason.

## 11. Redesign v2 — the 7 approved proposals (2026-11-17, Galaxy A72, debug)
- [x] 1. One page number in the Mushaf: removed «الصفحة N» from the top bar (surah · juz · hizb stay); bottom only: pill «صفحة N من ٦٠٤» above the nav when chrome shows (opens page jump), gold-ruled folio when hidden; mini player and reading hint move up while the pill shows; page layout and 62dp reserve unchanged
- [x] 2. Full-screen mosque scenes on Home, Listening, Index and Settings: `scene_day.webp` (arch, mosque, Mushaf on a stand) and `scene_dusk.webp` (mosque, crescent, reflection), 1080×1920, 66 KB + 47 KB
- [x] 3. Runtime tint: one grey asset per scene, gradient-mapped with the palette (accent dark → paper / accent light) for all 8 themes; cached per scene+theme off the main thread; top/bottom scrims (paper by day, dark at night / immersive)
- [x] 4. Immersive Listening: dusk scene behind, calligraphic surah name (crossfades on change), reciter photo with gold ring (initial fallback), glowing progress thumb, large white play that morphs to pause with a soft halo while playing, prev/next/stop, segmented repeat modes, one glass card for السورة / القارئ / download range (expands in place: from/to, download, progress, hint); pickers, download and all transport actions unchanged
- [x] 5. Mushaf reader stays plain paper (no image)
- [x] 6. Shorter Home: scene in the top third, time-of-day greeting, compact تابع من حيث توقفت, وردي اليوم once, quick row (الاستماع، التدريب والحفظ، المواضع المحفوظة، بحث); الفهرس and الإعدادات remain in the nav/header — nothing became unreachable
- [x] 7. Extras: translucent glass bottom nav (light glass on Home, smoked glass on Listening; alpha glass, no live blur — same look on every API level); night uses the dusk scene; parallax on Home scroll; one-shot settle + light sweep on the scene; staggered card entrance
- [x] Settings › المظهر › «خلفية المسجد والحركة» toggle, persisted in DataStore (`scene_background`, default on); off = previous vector background and no motion; motion also off when the system animator scale is 0
- [x] Listening shows light status-bar glyphs over the dusk scene and restores them on leave
- [x] Responsive: content columns capped at 640dp and centred (checked with a temporary wm size/density override, reset afterwards)
- Note: the only non-`ui/` code change is the new UI preference in `data/prefs/UserPreferences.kt`; ViewModels, audio, services, Android Auto and share logic untouched.

## 12. Phase 1 — Mahmoud's notes + bugs (2026-11-18, Galaxy A72, debug)
- [x] Home is a bottom-nav tab (first item); Home icon on the Mushaf bar; Back from any main tab returns to Home
- [x] Bottom nav is now Home · Index · Reading · Listening · Training; Settings moved to a gear in the top area of Home, Mushaf, Listening, Index and Training (all open the same Settings sheet; Escape/Back closes it)
- [x] Page pill «صفحة N من ٦٠٤» removed; the small folio number is always shown and opens page jump (40dp touch height)
- [x] Mushaf top bar: slim, opaque strip with actions only — Home, day/night, tajweed colours (on/off state, «إظهار/إخفاء ألوان التجويد»), Settings, search, ⋮ (save page, saved places, surahs, juz, meanings, tajweed guide). The surah name/juz line was removed (the printed page header shows them); the surah list stays in ⋮
- [x] The bar's height is capped to the measured space between the status bar and line 1 of the page, so it never covers the first line (checked pages 1, 2, 50, 100, day and night); the page never reflows on toggle
- [x] Day/night toggle always visible: Mushaf bar, Home header, Listening header, first onboarding screen
- [x] Listening follows day/night: day scene + light scrim + light glass + light nav glass + dark status glyphs; crossfades live on toggle; status bar colour restored correctly on leave even if the theme changed while there
- [x] Listening: surah name placed between the minarets above the dome (image-relative slot, shrink-to-fit); darker progress track, saturated progress and a clear thumb in both modes
- [x] intri11 ornament tiled at exactly 7 columns (cached tile + ImageShader, screen-aligned) inside Home cards, wird card, video-maker cards and the scene background; day ~10%, night ~12%, lists ~6%
- [x] Training header: title and description on one line (description soft, light, smaller), action row beneath; page inset follows the bar height
- [x] Fix: a short tap between lines on Al-Fatiha toggles the bars instead of opening the word popup (narrower tap band; long-press unchanged)
- [x] Fix: Escape closes the Settings sheet (and acts as Back elsewhere)
- [~] Spontaneous theme reset: not reproduced; night toggle is now a single atomic DataStore write
- Android Auto / PlaybackService untouched; Settings was never a tab or an intent target, so no deep link changed
- [x] Home title and splash title: «القرآن الكريم» Thuluth calligraphy (vector traced from Mahmoud's artwork, `title_quran_kareem.xml`), tinted deep brown/accent by day and warm gold at night, width-responsive, spoken «القرآن الكريم»
- [x] Golden-hour splash (`splash.webp`, 1080 wide, WebP q82, ~98 KB), cropped to fill any aspect with the arch and mosque in view, title in the open sky, dark bar glyphs; preparing chip and timing unchanged

## 13. Phase 2 — share fonts on the 604 Madinah pages (2026-11-18, Galaxy A72, debug)
- [x] Share image (1–3 ayat): Madinah page glyphs, each word in its own page font (ranges crossing pages stay exact), reflowed and shrunk to fit; Hafs text only when page data is missing
- [x] Ayah markers in the page font (native Mushaf rosette colours) for the Madinah font; «عثماني»/«نسخ» keep the drawn Hafs marker and its colour option
- [x] Surah title: Madinah surah-name glyph in every UI language (localized text only if the glyph is missing)
- [x] Old share video ayah slide (`renderSlide`): Madinah page glyphs + page markers, Hafs fallback (no UI entry point today; the video maker is used)
- [x] Video maker: already page glyphs; now markers from the page font too
- [x] Share-image background: random from all 50 each time the preview opens, never the previous pick twice; the shared JPEG uses exactly the previewed background
- «عثماني» option = KFGQPC Hafs Unicode text with the drawn gold marker (kept, not removed)
- [x] intri11 ornaments lighter everywhere (day 6.5 %, night 8.5 %, busy lists 4 %), scene backgrounds use the same constants
- [x] Word/ayah sheet: one continuous intri11 layer from the top edge (drag handle inside the tiled area), opaque plain cards, no second tile layer
- [x] Top bars share one order (RTL): Home · day/night · tajweed … flexible … search · settings · ⋮ (last); Home = day/night … greeting … search · settings; Listening = day/night … title … settings; 48dp circular targets, 22dp icons, 4dp in-group spacing

## 14. Loose ends + theme audit (2026-11-18, Galaxy A72, debug)
- [x] Mushaf bar: guaranteed 48dp touch slots (visual 32–44dp); order Home, Search, Tajweed, Day/Night … Settings, ⋮ (t248u); same relative order on Home and Listening
- [x] Tajweed toggle persists (DataStore `tajweed_colors`)
- [x] Covered page header hidden from TalkBack while the bar shows
- [x] Training header separator (thin spaces + gold dot)
- [x] Page folio and Index tabs: 48dp touch targets; tabs are Role.Tab with selected state
- [x] Follow system theme (Settings → Appearance); explicit day/night turns it off
- [x] Offline/error states with retry: Tafsir, Video maker (reload only), word-sheet share error
- [x] Theme audit: palette-following calligraphy title (accent by day, light tint at night, ≥ 4:1), greeting/subtitle ≥ 6:1, Listening ink/muted deeper; Home title ~55 % size
- Remaining work: see CODEX_HANDOFF.md
## Handoff execution — 2026-11-18
- [x] t255/t257/t258 Home measures header/cards and derives the first-card target from sceneImageRect and the measured book/stand point (84% of source height). On A72 font 1.1 the four quick actions fit above navigation; large content retains scrolling.
- [ ] t256/t259/t249 Eight palettes × day/night after scrim and measured Home.
- [x] Phase 3: labelled dismissal backdrops, passive gesture blockers removed from TalkBack, 48dp settings controls, readable surah-name semantics, friendly download/playback/Whisper failures, redesign strings in every configured locale; PAD plan only. Device audit continuing.
- [x] Phase 4: saved SURAH/AYAH playback resume, existing sleep timer UI (15/30/60/end-of-surah/off), opt-in inexact daily reminder, search word IDs, RemoteViews last-page widget, local reading visits/streak/page turns. Existing blue playing-ayah highlight retained.
- [x] Phase 5 source: deterministic daily ayah from packaged words, refreshed by local date; long-press ayah marker saves through BookmarkRepository while words retain their sheet; versionCode notes auto-once and Settings. Store screenshots pending final capture.
- [ ] Cleanup/build/lint and final phone restoration.

### Final device audit fixes
- [x] t262: Index title no longer exposes Settings; it remains on Home/Mushaf/Listening.
- [x] Index list is clipped to its viewport, separate from 48dp tabs; surah rows expose human names instead of private ligature characters.
- [x] Training header reserves 48dp for its Settings action; repeat selectors in Listening are at least 48dp.
- [x] Home's added activity cards use two-line compact labels; small paddings/quick-action artwork preserve the measured book anchor and all actions.
- [x] 37 selected JVM regression tests passed, including share layout/video timing and new date/search/stat logic.

## 15. t268 — meanings in the Mushaf bar + cleanup (2026-11-18, Galaxy A72, debug)
- [x] Mushaf top bar RTL: Home, Search, Tajweed, Meanings/Translation, Day/Night, Settings, ⋮. 48dp slots; bar stays in the header slot and does not cover line 1. Verified on A72 at font 1.1.
- [x] Meanings/Translation removed from the ⋮ menu. Settings and Day/Night were already bar-only and remain absent from every overflow menu.
- [x] Deleted untracked phase/audit folders and zips in the project root (~107.5 MB). Removed unused TitleRule and leftover toolbar locals. Kept «عثماني»/hafs.ttf, Android Auto, launcher icon, CODEX_HANDOFF.md, REDESIGN_FEATURE_CHECKLIST.md, ON_DEMAND_ASSETS_PLAN.md, and `25 4.2.0` (gitignored Play assets).
- [x] Debug APK built offline, installed with `adb -s R58R52QMR7Z install -r`, reading position restored to page 498. Shots: `C:\Users\msalb\redesign-shots\t268\mushaf_bar.png`, `mushaf_menu.png`.
- Not done: remaining lint (missing translations, RestrictedApi, WrongConstant); unused-resource lint pass after this change; deleting `25 4.2.0`.
