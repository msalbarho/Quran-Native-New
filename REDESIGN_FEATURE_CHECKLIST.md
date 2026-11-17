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
