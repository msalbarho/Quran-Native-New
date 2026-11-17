# Redesign feature checklist (Modern Madinah → full modern redesign)

Branch `codex/modern-madinah-phase4`. Rule: visuals/layout only; every item below must still exist and work.
Legend: `[ ]` not yet verified · `[x]` verified on Galaxy A72 after redesign · `[~]` exists in code, not exercised on device (reason given).

## 0. App shell
- [ ] Splash / first-run hydration screen («يتم تجهيز صفحات المصحف…») + retry on error
- [ ] Onboarding auto-shows on first run; skip / next / start
- [ ] System back from any tab returns to Home; back closes sheets/pickers first
- [ ] Status/nav bar colours follow theme + night mode
- [ ] Theme: 8 palettes (أبيض، مخطوط، سماوي، زيتوني، ليلكي، وردي هادئ، فيروزي، عنبر) + day/night for every screen
- [ ] Android Auto / media session untouched (no changes in service/auto code)

## 1. Home (الرئيسية)
- [ ] Title «القرآن الكريم» + subtitle
- [ ] Search button → search sheet
- [ ] Settings button → settings
- [ ] Continue-reading card shows last surah • ayah + page; tap → Mushaf at saved page
- [ ] Shortcut: الفهرس → index (surahs tab)
- [ ] Shortcut: الاستماع → listening tab
- [ ] Shortcut: التدريب والحفظ → training tab
- [ ] Shortcut: المواضع المحفوظة → last-position/bookmarks picker
- [ ] Shortcut: وردي اليوم → today's wird (or setup dialog if no plan)
- [ ] Shortcut: بحث في المصحف → search
- [ ] Wird card: empty state + «ابدأ ختمة جديدة»; active plan: range, progress bar, done/total, days left, behind warning, «ابدأ القراءة», «تعديل مدة الختمة» (gear); finished state + «ختمة جديدة»; today-done state
- [ ] Wird setup dialog: day options, custom days field, pages/day hint, restart note, save, remove plan, back
- [ ] Bottom nav on Home

## 2. Bottom nav
- [ ] الفهرس (opens index picker), القرآن الكريم (Reading tab), الاستماع, تدريبي, الإعدادات
- [ ] Selected state on Reading / Listening / Training
- [ ] Hidden on Home-only contexts as before (training uses its own bar); never covers mushaf line 15

## 3. Mushaf reader
- [ ] Swipe between 604 pages (RTL), page header (surah/juz/hizb) on page
- [ ] Single tap toggles bars (toolbar + nav) ; clean reading mode
- [ ] Toolbar: surah name, juz · hizb, page button → page-jump dialog
- [ ] Toolbar: search, save this page (bookmark)
- [ ] Toolbar ⋯ menu: فهرس السور, الأجزاء, المواضع المحفوظة, مصحف/معاني toggle, إظهار/إخفاء ألوان التجويد, دليل التجويد, نهاري/ليلي
- [ ] Page-jump dialog: number 1–604, validation message, example, go
- [ ] Tajweed guide dialog: 8 rules + hizb quarter key, close
- [ ] Long-press surah title → surah index
- [ ] Word tap / long-press → word sheet ; ayah marker long-press → ayah tools
- [ ] Meanings mode (translation page) + translation language picker + copy
- [ ] Text mushaf mode (settings) with font size
- [ ] Landscape mushaf
- [ ] Reading word hint (first time) + dismiss
- [ ] Playback highlight (blue ayah) while audio follows
- [ ] Mini player bar in reader (prev/play-pause/next/stop, reciter, repeat mode)
- [ ] 604 QPC V4 page fonts are the only Quran glyph source (no QCF4_Hafs files)

## 4. Word / ayah sheet (WordSheet)
- [ ] Meta chips: surah, ayah, word
- [ ] Word audio: play / pause / resume, previous word, next word
- [ ] Tafsir button → TafsirSheet (title with ref, loading, empty state, close)
- [ ] Save ayah (+ «تم الحفظ» feedback)
- [ ] Reciter chooser + play / pause / resume ayah
- [ ] Share range: from ayah / to ayah pickers, image max 3 ayat
- [ ] Share as image → ShareImagePreviewDialog → system share
- [ ] Share as text
- [ ] Share as video → VideoMaker wizard ; failure toast
- [ ] Step to prev/next ayah ; close

## 5. Index (الفهرس)
- [ ] Tabs: السور، الأجزاء، الأحزاب، السجدات
- [ ] Search field (number / name / ayah text) with matching surahs + verses, empty state
- [ ] Surah rows: number, calligraphic name, Makki/Madani art, ayah count, page; tap → page
- [ ] Juz rows (opening ayah, page), Hizb / quarters rows, Sajdah rows (required/recommended)
- [ ] Current surah/juz highlighted ; close

## 6. Listening (الاستماع)
- [ ] Surah picker (search, list) ; reciter picker (list, loading, error + retry)
- [ ] Play / pause, previous / next surah, stop, progress / ayah display, local-playback note
- [ ] Repeat modes: مرة واحدة / إعادة السورة / تشغيل مستمر
- [ ] Download range: from / to surah pickers, download button, progress, success, failure, cached count
- [ ] Night toggle on listening ; works in all themes
- [ ] Media notification / Android Auto still work (no logic change)

## 7. Training / memorization (تدريبي)
- [ ] Training toolbar: next word, hint, show all / hide all, show ayah, listen, select, close, prev/next
- [ ] Start recite (mic) / recording state / starting / stop
- [ ] Results: correct, possible error, needs review, missing legend; retake, review errors, continue
- [ ] Select dialog: open recitation, current page, range (from/to with format hint + validation), go to surah, go to page, history, progress
- [ ] Engine dialog: Zipformer / Whisper / Android, unavailable state
- [ ] Single-ayah view pager
- [ ] Training history: sessions list, details, resume from ayah, mark memorized / needs review, back
- [ ] Progress summary (memorization): mastered / learning / completion / empty state / open

## 8. Search & bookmarks
- [ ] Search: field, clear, hint, short-query message, results (surah, ayah, juz, page), no results, tap → page highlight
- [ ] Bookmarks / last position: current page save/remove, saved list (meta, saved-at), continue, delete, empty state, start reading

## 9. Sharing
- [ ] Image preview dialog: preview, error state, share, close
- [ ] Video wizard step 1 آيات: surah, from/to ayah (default 1–min(10, surah length), never crosses surah), reciter
- [ ] Step 2 خلفية: background grid multi-select in order, preview playback (no media notification)
- [ ] Step 3 تنسيق: tabs font / tracking / title / text; drag golden frame; colours; translation; word-by-word
- [ ] Step 4 مشاركة: preview, restart, save to gallery, share, back to style; progress «يرجى الانتظار»
- [ ] Bottom buttons visible above system nav with 15dp gap on any device; top gap halved
- [ ] Fixed watermark in exported video/image

## 10. Settings
- [ ] Appearance day/night
- [ ] App language picker (search, system language)
- [ ] App colour: 8 swatches + selected label
- [ ] Page display: Madinah / text mushaf ; text font size slider (enabled only for text mushaf)
- [ ] Recitation engine settings (Whisper download / delete / progress / failure)
- [ ] User guide button → onboarding
- [ ] About dialog: paragraphs, KFGQPC audio note, open source, GitHub link, version, contact, privacy, licences
