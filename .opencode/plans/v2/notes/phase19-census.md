# phase19 — Stage C (resources exfiltration) census (2026-12-06)

Derived at stage time per the MISSION_V2 standing rule. Instruments:
aar `res/` unzip + R.txt parse; javap -c constant-pool sweep over all
189 survivor class files (stripped noslf4j aar) AND the PRISTINE aar
(phases 17/18 had already stripped leaf + SAF clusters — the pristine
sweep distinguishes "dead upstream" from "consumer already stripped");
app call-site grep census over src/main/java (.java + .kt); byte-level
diff of same-name files (cmp + CRLF-normalised diff).

## What moved (counts by res type)

| type | moved | notes |
|------|-------|-------|
| string | 102 names × 6 locales | aar locale name-sets IDENTICAL pre-move (102 each; only the aar's EN file additionally carries app_name, which stays app-owned); 0 placeholder drift (multiset-parity check); 0 exact-name collisions with the app's 986 names; appended into the 6 existing `<lc>_string_resource.xml` files under existing names |
| layout | 74 files | `common_*`, `context_button_*`, dialog/file-selector/tree/toast/tab layouts + `layout-land`(3)/`-large-v4`(8)/`-large-v14`(1)/`-v14`(4)/`-xlarge-v4`(3) bucket twins (55 base + 19 twins) |
| drawable | 63 files | `context_button_*`, `cc_*`, `dialog_*`, spinner selectors, tab selectors, tree icons; XML + PNG byte-verbatim |
| color | 1 | `tab_textcolor_selector` |
| attr | 1 | `AppUsedTheme` (integer format) |
| style | 5 | `Main`, `MainLight`, `MainBlack`, `spinner_normal`, `spinner_light` |
| color value | 5 | `colorPrimaryBlack`, `colorPrimaryDarkBlack`, `navigationBarColorBlack`, `textColorLight`, `windowBackgroundBlack` |
| dimen | 2 (+2 bucket overrides) | `context_button_{width,height}`: 48dp default, 48dp large-v4, 60dp xlarge-v4 |
| declare-styleable | 2 | `CustomTextView` (textSize/text), `OverscrollEffectViewPager` (translation/animation_duration/rotation_angle/effect_mode) — byte-verbatim incl. upstream's tabs/blank-line quirks |

Moved files live byte-identically under their existing names (S7 1:1);
aapt2 processes PNGs deterministically — compiled-fresource equality of
unchanged PNGs holds across moves (cross-checked vs the same files the
build already compiled from aar packaging).

## Exclusions (support-era, die with the aar)

- `drawable/abc_ic_ab_back_mtrl_am_alpha.png` — the ONLY support-era
  resource FILE in the aar res/ (268 `abc_*` R.txt symbol names + all
  `Theme_AppCompat*`/`Base_*` styles are PHANTOM SYMBOLS ONLY: they
  appear in R.txt and are referenced by stripped-away / appcompat-
  served code paths, but no such files ship in the aar's res/).
  Its 2 referencing layouts (`log_file_list_dlg.xml` base + -large-v4)
  moved WITH the @drawable/abc_ic_ab_back_mtrl_am_alpha reference
  intact: it still resolves TODAY via the aar's own bundled copy (the
  overlay only moves new definitions into app space; the aar is still
  on the classpath until phase24). **Recorded obligation: the phase21
  log-cluster port (CommonLogFileListDialogFragment, the inflater of
  both log_file_list_dlg.xml layouts) must swap the abc_ reference or
  phase24's strip would dangle it — flagged in this census for the
  phase21 edge sweep.**
- `app_name` stays app-owned (S7's single named collision; app value
  "SMBSync2" already declared at en_string_resource.xml:850
  post-append).

## Same-name (app, aar) file pairs — SKIPPED, app copy wins

6 pairs exist; the app copy already wins the resource-merger overlay
TODAY (the phase18 build shipped both silently, with the app copy
serving both app and aar `R` lookups — merge order is deterministic:
app sources overlay library sources for shared (bucket, name)):

| file | byte relation | action |
|------|---------------|--------|
| drawable/context_button_arrow_down.png | byte-identical | skipped |
| drawable/context_button_arrow_up.png | byte-identical | skipped |
| drawable/custom_progress_spin.xml | identical mod CRLF | skipped |
| layout/progress_spin_indicator_dlg.xml | identical mod CRLF | skipped |
| layout/context_button_refresh.xml | REAL content diff: app `@drawable/refresh` vs aar `@drawable/context_button_refresh` | skipped — app divergence is load-bearing (app code inflates it with `R.id.context_button_refresh` view ids distinct from aar's) |
| layout/password_input_dlg.xml | REAL content diff: app ids `password_input_dlg_view`/`password_input_title_view` vs aar `password_input_dlg_title_view`... | skipped — app code findViewById pins the app ids (SyncTaskUtil.java:564/567/679/682, ApplicationPasswordUtil.java:123/126 and 232/235); overwriting would break password dialogs |

OVERLAY SEMANTICS OBSERVED (documented per the step brief): the merger
does NOT error on app/library name overlap — it overlays, app wins. The
post-move APK is byte-equivalent in behaviour to the pre-move build
because every shared name already resolved to the app copy. Verified by
aapt2 xmltree/resources on the built APK (discriminating lines embedded
here since .verify/ is gitignored; re-confirmed by the phase19 review):
`res/layout/password_input_dlg.xml` root id = `@0x7f090394` =
`id/password_input_dlg_view` and `@0x7f09039d` =
`id/password_input_title_view` — the APP ids — while the aar-only
`id/password_input_dlg_title_view` (`0x7f090393`) sits in the merged
id table unused; `res/layout/context_button_refresh.xml` serves the
app variant (`src=@0x7f080146` = `drawable/refresh`). Exactly one
merged entry exists per shared name. Had the app copy lost the
overlay, the AAR ids would have appeared in the tree.

## Consumer census — the 102 strings

- 16 referenced in app Java/Kt source (via `com.sentaroh.android.SMBSync2.R` transitive-R — phase17 ThemeUtil precedent).
- 5 referenced from app res XML (menu/dialog layouts).
- 36 referenced from the MOVED aar layouts themselves (now app-res XML → gate-visible).
- 22 of the remaining 52 are referenced by SURVIVING AAR BYTECODE (javap census; e.g. `CommonLogFileListDialogFragment`, `FileSelectDialogFragment`, `PasswordInputPreference`), whose `com.sentaroh.android.Utilities.R` indirection the gate cannot see.
- 30 are referenced by NOTHING — not app source, app res, aar bytecode, NOR the pristine aar's bytecode (all five surfaces censused). Dead upstream weight carried by S7's 1:1 mandate; phases 20–22 will consume most (dialog/widget strings), the remainder get swept by phase24's zero-aar-names assertion + phase30 UX deletions.

Strings-gate consequence (reviewed decision, commit-documented):
allowlist 81 → 124 = +52 (the 52 gate-invisible consumers above) − 9
(the dead `msgs_log_management_*` family swept per S7 one-family-per-
concept). The 9 swept names were ALREADY in the allowlist as known
orphans — the sweep finally gives them their documented purpose.

## S7 family resolution (msgs_log_management_* vs msgs_log_file_list_*)

Kept the aar family (it is the one aar bytecode + moved layouts
actually consume). Swept 9 dead app duplicates from all 6 locales:
`label_delete/share/select_all/unselect_all`, `no_log_file`,
`delete_confirm_msg`, `dlg_close`, `dlg_send_zip_file_creating`,
`dlg_send_zip_file_cancelled`. Kept 4 app names: `title`,
`enable_log_file_warning`, `send_log_file_warning` (all 3 passed as
`LogFileListDialogFragment.newInstance()` title/msg parameters — app-
specific texts, not family duplicates; live at ActivityMain.java:1944-1946),
`log_file_switched` (deliberately kept ORPHAN — no source references
today and no aar counterpart; historically referenced from messages
flow; remains allowlisted, S9 caution).

## Custom-attribute namespace (verified harmless; premise corrected)

Post-review correction: NO moved layout actually uses `custom:`/
undeclared-namespace attributes (byte-grep over all moved files and
the aar originals: zero hits). The `CustomTextView` (textSize/text)
and `OverscrollEffectViewPager` declare-styleables moved byte-verbatim
are consumed from AAR CODE ONLY, via `obtainStyledAttributes` in aar
classes (both still aar bytecode until phase22) — the moved layouts
instantiate the widgets with plain `android:` attributes. No action
this step; the phase22 widget port inherits the styleables.

## aar-bytecode consumers of moved NON-string res (javap census)

- drawables: 16 names (cc_*, dialog_error/information/warning, ic_16_*, spinner_color_background[_light]) — all moved, served from app space now.
- layouts: 17 names (common_dialog, common_file_selector_dlg, confirm_send_log_dlg(+option), custom_context_menu_item, custom_toast_view, file_select_edit_dlg, log_file_list_dlg(+item), password_input_dlg, password_input_preference, progress_bar/spin_dlg_fragment, progress_spin_indicator_dlg, single_item_input_dlg, tab_widget1, tree_file_list_item) — all moved.
- styleables: OverscrollEffectViewPager (+2 members) — moved.
- styles Main/MainLight/MainBlack: consumed by in-repo ThemeUtil.java:96-97 (R.style.MainLight/MainBlack) + GlobalParameters.java:590-592 via transitive R — moved.
- attr AppUsedTheme: ThemeUtil resolveAttribute ×4 + GlobalParameters theme mapping — moved.
- dimens context_button_{width,height}: consumed via moved layouts (@dimen refs) — moved.
- The surviving aar bytecode's `com.sentaroh.android.Utilities.R` field reads resolve at DEX time against the FINAL resource table (merged app+libraries) — the phase17 ThemeUtil precedent: resource IDs are package-space-merged, so aar bytecode sees app-defined names regardless of which package declared them. Runtime proof: the LogFileList dialog renders the moved strings correctly in all 6 locales (spot-check screenshots).

## Lint-baseline disposition

Regenerated per the phase05 AGP-8 creator-mode protocol
(scripts/bootstrap-lint-baseline.sh --force — the growth refusal
protocol demands --force + commit-message documentation):
1142 → 1462 (+320; report at .verify/lint-baseline.proposed.xml).
- 136 UnusedResources pins on the moved resources themselves (their
  consumers are aar bytecode invisible to lint — drains at phases
  20–24 as the consumers port).
- ~113 OTHER-id pins on the moved layout/drawable files, 72 of them
  in bucket dirs (RtlHardcoded 42, ObsoleteSdkInt 6, ButtonStyle 6,
  Autofill/ContentDescription/etc.) — newly visible to lint because
  these files now live in app res (lint 8.7.3 keys UnusedResources
  name-wise at the base declaration, so ZERO UnusedResources pins
  point into bucket dirs).
- ~75 locale-file pins (72 string-unused + line-shift twins from the
  102-name append).
- ~30 organic-resync pins on code files, most predating phase19
  entirely (SafManager ×16, DirectorySelectPreference ×5, Slf4j-
  LoggerImpl, AdapterScheduleList message-churn, refreshed
  GradleDependency advisories — accumulated phases 12–18 since the
  previous regen, warning-rank never fails lintDebug so they rode
  along), minus 43 evaporated pins (incl. StringFormatInvalid ×8,
  StaticFieldLeak ×2).
No error-rank findings anywhere in the post-filter report (verify.sh
lint gate asserts this every run). Zero error-rank ids among the
adds; error-class net improved (−11).

## Device verification (T1 + visual spot-check, honest labelling)

Emulator: Medium_Phone_API_35 (emulator-5554), fresh install
(uninstall first — an earlier harness-authored pref overwrite had
corrupted the emulator's app state; the corruption was MY test-harness
bug: writing the language pref as a locale code "en"/"fr" instead of
the array index "1"/"2" crashes GlobalParameters.loadLanguagePreference
(Integer.parseInt on "en" — the documented S8 paren-format parsing
quirk; upstream behaviour, not touched by this step).

Per locale (en fr it ja ru zh, cold start each, language pref index
1/2/6/3/4/5 emplaced via run-as prefs):
- main screen renders, process alive (pidof non-empty) — all 6.
- overflow menu renders localized — all 6 (checked zh + fr + ja menus
  explicitly; the rest via the menu-driven navigation below).
- Log Management dialog (aar CommonLogFileListDialogFragment +
  LogFileListDialogFragment bytecode consuming MOVED strings/layouts/
  drawables) renders localized, correct titles/buttons — all 6
  (screenshots .verify/spotcheck/logmgmt-<lc>.png ×6).
- Settings root + User Interface pane + Synchronization pane render
  (en exercised deeply: theme picker dialog, USB UUID list, path
  prefs).
- THEME PICKER EXERCISED: Standard → Light (restart, "Light theme"
  saved) → Black (restart, "Black theme" saved) → Standard restored.
  Pixel-sampling the screenshots: Light bg ≈ (250,250,250), Black bg
  ≈ (0,0,0), Standard ≈ (48,48,48) — all three moved themes render.
- Landscape render checked (en): rotated via user_rotation, screenshot
  main-en-landscape.png (2400×1080), restored portrait.

NOT verified (honest labels):
- T3 physical-only rows: physical SD/USB SAF behaviour — UNVERIFIED
  (no hardware; emulator has no removable volume).
- About/WebView help rendering per locale was not screen-walked this
  step (no About entry reachable without scrolling the menu; the
  About tab pulls app-owned assets untouched by this step). The
  changed surfaces (themes, common dialogs, context buttons, spinner
  styles, log list, moved strings) are what the walk covered.
- The moved `*-large-v4`/`-xlarge-v4` layout twins were not visually
  exercised (no tablet AVD booted this session); they are byte-copies
  of layouts already exercised and compile/merge-verified.
