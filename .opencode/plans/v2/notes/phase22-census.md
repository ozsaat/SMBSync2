# Phase 22 census — Utilities-aar widget + stray cluster port (Stage F)

Branch `phase22-util-widgets` (cut from phase21 tip 103094f7). Census
instrument: the committed phase21 `notes/phase21-clsdiff.py` (raw .class
parser — byte-exact UTF8, per-method ldc/invoke multisets, member
surface; mutation-tested by the phase21 post-landing review). Scratch
corpus: `/tmp/opencode/p22/cls` (61-class extraction of the CURRENT
noslf4j aar), CFR corpus `/tmp/opencode/p22/cfr-full`, old-side
(pre-any-strip) member-diff source `/tmp/opencode/p21b/all-cls/`
(the widget/treelist/context classes are byte-identical there to the
current aar — untouched by phases 17–21, re-derived below).

## Port set (frozen after re-derivation — 40 defs)

Re-derived from the 61-class listing + javap member sweeps + app/res
grep census. The orchestrator hints were verified and CORRECTED in one
place (CustomTextViewFilter is NOT dead — see dead-class section).

### Widget cluster — 17 defs total in aar

**Port set (11 defs):**

| class (com.sentaroh.android.Utilities.Widget.*) | ports? | evidence |
|---|---|---|
| NonWordwrapTextView | YES | XML-inflated 12× (8 layouts + -land/-large/-large-v4 twins: msg_list_item_view{,-land,-large}, sync_task_item_view, data_list_add_data_item{,_dlg}, edit_data_list_dlg, edit_data_list_item, common_dialog{,-large-v4}, main_dialog_progress_spin, edit_sync_task_dlg ×3 density twins via NonWordwrapButton instead — see below); javap: no parent beyond TextView |
| NonWordwrapButton | YES | XML-inflated 3× files (edit_sync_task_dlg layout + layout-land + layout-large twins); app-code ctor callers only via XML |
| CustomTextView | YES | XML-inflated 5× layouts (common_dialog, common_file_selector_dlg, file_select_edit_dlg ×3 size twins); instantiates CustomTextViewFilter in setWrapFilter (javap CustomTextView: new/dup/invoke-special at offsets 25/30) |
| CustomTextViewFilter | YES | REQUIRED (not dead): CustomTextView.setWrapFilter does `new CustomTextViewFilter(this)` — javap-verified; stripping CustomTextView while leaving the Filter in the aar would orphan it, porting CustomTextView without the Filter breaks compile |
| CustomViewPager | YES | XML-inflated 2× (main_screen.xml, about_dialog.xml); ActivityMain:991,1114,2021-2064 |
| CustomViewPagerAdapter | YES | ActivityMain:1012?,1113,2057 (new CustomViewPagerAdapter(mActivity, tab_view)/…3-view) |
| CustomSpinnerAdapter | YES | imported by FileSelectDialogFragment, CommonFileSelector, DirectorySelectPreference, SyncTaskEditor(AdapterWifiOption subclass :6165) |
| CustomViewPager$MyScroller | YES (inner) | reflection-constructed in CustomViewPager.setMyScroller via MyScroller.class; startScroll duration-zeroing fast-scroll hook |
| CustomViewPager$1 | YES (synthetic) | javac access-bridge for MyScroller private ctor |

**Dead strip candidates (6 defs, ZERO references):**

| class | defs | reference sweep evidence |
|---|---|---|
| OverScrollEffectViewPager (4 defs incl. $1, $MyOnPageChangeListener, $OverscrollEffect, $OverscrollEffect$1) | 5 | grep app java (0), app res/layouts (0), aar siblings (0 — javap sweep of all sibling Widget classes: only its own $-nest and CustomTabContentView matched as the body of ITS OWN class; the ONLY inbound references among aar classes are its own nest), note: the app's res/values/utilities_res.xml still carries the OverscrollEffectViewPager declare-styleable (moved byte-verbatim from aar in phase19 because the CONSUMER was then aar bytecode) |
| CustomTabContentView | 1 | grep app java (0), res (0 — the only tab_widget1 layout CONSUMER was this class; app's own tab_widget1.xml/tab_widget1_textview remain as unused app res, greped: 0 refs), aar siblings (0) |
| ExtendImageViewTouch (+$1) | 2 | grep app java (0), res (0), aar siblings (0); references ONLY the embedded libs/ImageViewTouch-1.0.1-Mod.jar — MISSION_V2 schedules that jar's death for phase23 (strip census ALSO drops ImageViewTouch-1.0.1-Mod.jar then); phase22 does NOT strip ImageViewTouch (interaction verified: stripping ExtendImageViewTouch now + the jar at phase23 keeps phase23's "dead ImageViewTouch-1.0.1-Mod.jar" scheduling intact — the jar has no other consumer) |

Dispositions (census decisions on evidence):
- **Strip WITHOUT porting** all 6 dead defs (OverScrollEffectViewPager nest 5,
  CustomTabContentView 1) — they ship dead bytecode today (zero
  references anywhere), so removing them is not a behaviour change;
  keeping them would require porting 6 more classes for nothing. Per
  MISSION_V2 S9 spirit + the phase18 dead-cruft precedent.
- **ExtendImageViewTouch (+$1): strip now, port never** — same
  zero-reference evidence; its ImageViewTouch jar dies at phase23 per
  MISSION_V2 (aar embedded libs are NOT stripped by the classes.jar
  strip mechanism, only defined classes are; phase23 handles the jar).
  net effect identical to MISSION_V2's phase23 intent, no interaction.
- CustomTextViewFilter: port (live, CustomTextView-referenced).

Post-landing-review S9 disclosure (fresh-eyes re-derivation): the
sweep removed the APP copies of tab_widget1.xml (+ layout-large-v4
twin) and both declare-styleables, but the AAR'S OWN `res/` directory
(still ships through the phase19-documented passthrough) continues to
bundle `res/layout/tab_widget1.xml` + `res/layout-large-v4/
tab_widget1.xml` into the merged APK resource table until phase24
deletes the aar wholesale (verified post-landing: `aapt2 dump
resources` on the phase22 APK lists layout/tab_widget1 +
id/tab_widget1_textview; `javap` over all 20 SURVIVOR aar classes
shows the only R-symbols they touch are the password_input_preference*
family — tab_widget1 is referenced by NOTHING, app or aar bytecode;
the classes.jar strip cannot touch aar res/, same boundary as the
embedded ImageViewTouch jar at phase23). Expected state for phase24's
zero-aar-names assertion: these two layout names (and the aar's other
res/ baggage) vanish when the aar does — not before.

### TreeFilelist cluster — 7 defs, ALL port

TreeFilelistItem (serializable, serialVersionUID=1L pinned),
TreeFilelistAdapter (+4 anonymous $1-$4 OnClickListener/
OnCheckedChangeListener + $ViewHolder 13-field). Consumed by
FileSelectDialogFragment, CommonFileSelector, DirectorySelectPreference,
SyncTaskUtil, ReadSmbFilelist (imports only), ActivityMain? (grep shows
imports at SyncTaskUtil.java:78-80, ReadSmbFilelist.java:30,
Dialog/*.java, Preference/*.java). Serial-form load-bearing:
FileSelectDialogFragment/CommonFileSelector serialize
ArrayList<TreeFilelistItem> through SavedViewContentsValue state-saving
(phase18-census note: "serialization of the ArrayList<TreeFilelistItem>,
two ints) is carried by the port" — phase22 lands that boundary).

### ContextButton cluster — 3 defs, ALL port

ContextButtonUtil (+$1 Context-longclick toast, +$2 Activity-longclick
CommonDialog.showPopupMessageAsUpAnchorView popup). Consumed by
ActivityMain:87, EditSyncTaskList:28, CommonLogFileListDialogFragment:40
(in-repo since phase21).

### ContextMenu cluster — 9 defs, ALL port

CustomContextMenu (FragmentManager-typed ctor + 6 addMenuItem
overloads + 4 createMenu overloads), CustomContextMenuAdapter
(+ViewHolder), CustomContextMenuFragment (+$1 handler-runnable +$2
item-click listener), CustomContextMenuItem (+2 callback interfaces,
4 ctors, public final text/image fields), — the app-side users:
ActivityMain:88, ScheduleItemEditor:58, SyncTaskUtil:67.

### Strays — 5 defs, ALL port (MISSION_V2 names them)

- NsdSmbNameResolution (+$1 DiscoveryListener +$1$1 ResolveListener):
  NSD mDNS "_smb._tcp." browse/resolve. ZERO app references TODAY —
  ported because MISSION_V2 lists it and the FQCN must survive into
  app-owned source before the aar dies at phase24; it is
  device-gated behaviour (real NSD only).
- ShellCommandUtil: pure-Java su/shell exec helpers. Zero app refs
  today; JVM-safe to port.
- ContentProviderUtil: Media/Downloads provider path recovery. Zero
  app refs today; ports to source (device-gated behaviour).

Zero-app-reference verification commands (all run this session):
`grep -rn 'NsdSmb\|ShellCommand\|ContentProviderUtil\|positionToast' SMBSync2/src/main/java SMBSync2/src/main/AndroidManifest.xml SMBSync2/src/main/res | wc -l` → 0.
aar-sibling inbound-reference sweep (only own-nest matches) →
survivors zero.

### Final def count table (frozen strip set)

### Strip arithmetic (frozen; derived from the 61-entry classes.jar listing)

Widget dir 17 defs = CustomSpinnerAdapter, CustomTabContentView,
CustomTextView, CustomTextViewFilter, CustomViewPager, CustomViewPager$1,
CustomViewPager$MyScroller, CustomViewPagerAdapter, ExtendImageViewTouch,
ExtendImageViewTouch$1, NonWordwrapButton, NonWordwrapTextView,
OverScrollEffectViewPager, OverScrollEffectViewPager$1,
OverScrollEffectViewPager$MyOnPageChangeListener,
OverScrollEffectViewPager$OverscrollEffect,
OverScrollEffectViewPager$OverscrollEffect$1.

| cluster | port defs | strip-dead defs | strip-set entries |
|---|---|---|---|
| Widget (live: CustomSpinnerAdapter, CustomTextView(+Filter), CustomViewPager(+$1+$MyScroller), CustomViewPagerAdapter, NonWordwrapButton, NonWordwrapTextView) | 9 | 0 | 9 |
| Widget dead: OverScrollEffectViewPager nest, CustomTabContentView | 0 | 6 | 6 |
| Widget dead: ExtendImageViewTouch (+$1) | 0 | 2 | 2 |
| TreeFilelist (Item, Adapter, Adapter$1..$4, $ViewHolder) | 7 | 0 | 7 |
| ContextButton (Util, $1, $2) | 3 | 0 | 3 |
| ContextMenu (Menu, Item, Item$2 interfaces, Adapter, Adapter$ViewHolder, Fragment, Fragment$1, Fragment$2) | 9 | 0 | 9 |
| strays (NsdSmbNameResolution, $1, $1$1, ShellCommandUtil, ContentProviderUtil) | 5 | 0 | 5 |
| **totals** | **33** | **8** | **41** |

Strip set grows **160 → 201**; aar class count 61 − 41 = **20
survivors** ✓ (ZipUtil 6, BufferedZipFile 3, BufferedZipFile2 3,
BuildConfig 1, CustomDialogPreference 2, PasswordInputPreference 5).

## VIEWPAGER2 decision (recorded per MISSION_V2)

**Decision: STAY on ViewPager v1 (androidx.viewpager:viewpager:1.0.0,
already an explicit dependency) — do NOT adopt ViewPager2.**

Evidence:
1. App usage surface is entirely classic v1 API:
   `setAdapter`, `setCurrentItem`, `getCurrentItem`,
   `setOffscreenPageLimit`, `setOnPageChangeListener(ViewPager
   .OnPageChangeListener)` (ActivityMain:1115-1117, 2061-2064),
   plus `getCurrentItem`(:879) and cast-to-CustomViewPager
   findViewById ×2. ViewPager2 has NO compatible equivalents without
   rewriting: OnPageChangeCallback + registerOnPageChangeCallback,
   RecyclerView.Adapter, different XML attributes, TabLayoutMediator.
2. CustomViewPager's value-adds are v1-internal hacks with no ViewPager2
   analogue:
   - `setMyScroller()` reflects into the PRIVATE field
     `androidx.viewpager.widget.ViewPager.mScroller` and swaps a custom
     Scroller (FastOutSlowInInterpolator + duration-zeroing when
     setUseFastScroll(true)). ViewPager2's drag logic lives in a
     RecyclerView ItemAnimator-adjacent internals; reproducing the
     fast-scroll takeover means different, riskier reflection.
   - `canScroll(WebView)` carve-out + `onInterceptTouchEvent/
     onTouchEvent` swipe gating (setSwipeEnabled) would need a
     ViewPager2 RecyclerView proxy subclass instead.
3. Cost/risk: ViewPager2 swap = ActivityMain (×2 pager surfaces) +
   both adapters + both layout XMLs rewritten + regression surface over
   the app's PRIMARY navigation + TabLayout wiring via
   TabLayoutMediator vs the custom CustomTabLayout:adjustTabWidth()
   app class — no TabLayoutMediator equivalent for the app's custom
   scrollable-tab widening. Behaviour-identical requirement
   (MISSION_V2: call sites must compile and behave identically) cannot
   be met without risk.
4. Benefit: v1 viewpager is deprecated-but-frozen; the swap buys no
   user-visible improvement; MISSION_V2's own targetSdk track doesn't
   require it.
5. The aar's parents are `android.support.v4.view.ViewPager/PagerAdapter`
   — jetifier maps them today; the SOURCE port must extend
   `androidx.viewpager.widget.ViewPager` / `androidx.viewpager.widget
   .PagerAdapter` (standing rule: ported classes extend the ANDROIDX
   parents), and `androidx.interpolator:interpolator` (already resolved
   in the graph via material/viewpager transitives; cache-verified)
   provides FastOutSlowInInterpolator.
6. `ActivityMain` imports `androidx.viewpager.widget.ViewPager`
   (:53) ALREADY for the listener type — the androidx family is the
   live one; the port completes the family.

Cost of staying v1 (accepted, recorded): keeps a deprecated-widget
dependency until a future M3/UX milestone re-evaluates; recorded in
census + phase section reference below.

## Frozen constants + quirks (byte-level, from clsdiff dumps)

- NonWordwrap{TextView,Button} share IDENTICAL private state shape and
  near-identical bodies: 7 declared fields each (6 instance + the
  private static Slf4jCompat.Logger log); live-oracle corrections:
  ContentProviderUtil has ONE declared field (its private static
  slf4j log), NOT zero. The 12-space `(id2+"            ")
  .substring(0, 12)` pad lives in TreeFilelistItem.dump — label
  constants precisely: **12-space pad truncated at 12** in dump();
  the 17-space pad is the phase21 LogUtil family, NOT here.
- TreeFilelistItem: serialVersionUID = **1L** (ConstantValue long 1);
  dump() tag literal `"TreeFileListItem"` (WRONG-case-family log tag,
  class is TreeFilelistItem — freeze verbatim) vs adapter's `"TreeFilelist"`
  and `""` (EMPTY tag on the tri-state debug log — freeze).
- TreeFilelistAdapter:
  - icon array `{cc_expanded, cc_collapsed, cc_folder, cc_sheet,
    cc_blank}` (app-res drawables since phase19, transitive-R reads);
    light-theme override `[0]=cc_expanded_dark,[1]=cc_collapsed_dark`.
  - `holder.tv_spacer.setWidth((int)toPixel(o.getListLevel() * 15))`
    — indent unit **15 dip**.
  - "---"-prefixed name = separator pseudo-entry (widgets hidden,
    no checkbox/radio/icon/expand).
  - cap-split contract: `getCap().split(",")` needs ≥2 elements —
    `cap1[1]` size + `cap1[0].substring(0,10)`/`substring(11)` — a cap
    with NO comma throws AIOOBE (freeze: callers always pass
    "date,size" or ""/" "); empty-check is `.equals("") || .equals(" ")`
    (the ONE-SPACE cap is legal-empty — freeze).
  - single-select enforcement `getView` loop clears all checks then
    `o.setChecked(true)` — runs on EVERY getView for checked radio.
  - setButton: guard flag `enableListener` (single-thread reentrancy
    latch), notifyToListener payload `{data_item_pos, c_chk}` where
    c_chk is the PRE-set value.
  - reshowChildByParent walks BACKWARD to find parent dir level;
    hide-child semantics subtle — frozen verbatim, tested via data
    contract oracles not exhaustive UI state.
  - mPrimayTextColor TYPO field name (public? private) — private; the
    typo survives javap: `mPrimayTextColor` — freeze the typo. Adapter
    surface correction (live-oracle discovery): the ADAPTER has NO
    isSubDirLoaded()/setSubDirLoaded() — those live on TreeFilelistItem;
    the adapter's sub-dir surface is only via items. Adapter declared
    fields: 17 (incl. mPrimayTextColor typo + mIconImage array).
  - ViewHolder 13 fields incl. tv_spacer, ll_view (ll_view is
    declared-but-UNUSED inflate target? no: only assigned in ViewHolder
    decl; getView assigns all EXCEPT ll_view — freeze).
- CustomContextMenuFragment: APPLICATION_TAG = "CustomContextMenuFragment"
  (private static final String; used as the show() dialog TAG);
  "title" bundle key; "WORKAROUND_FOR_BUG_19917_KEY" put-only quirk;
  setRetainInstance(true); `requestWindowFeature(1)` (FEATURE_NO_TITLE
  raw 1); terminateRequired defaults TRUE.
- CustomContextMenuAdapter colour literals: -16777216 (0xFF000000
  black, enabled) / -7829368 (0xFF888888 grey, disabled) — TEXT colour
  ints, not window flags (phase20 precedent family).
- ContextButtonUtil: gravity literals 80 (BOTTOM), 83
  (BOTTOM|LEFT — docs-lens correction: bottom=80 | left=3; NOT
  BOTTOM|CENTER_HORIZONTAL which is 81), 100-px y-offset in
  Toast.setGravity(80, 0, 100) label-toast (Toast.setGravity offsets
  are PIXELS — docs-lens correction: not dips); offsetY 0; popup
  anchor int 2 at showPopupMessageAsUpAnchorView.
- CustomViewPager: reflection field name literal `"mScroller"`;
  WebView special-case returns false in canScroll.
- NsdSmbNameResolution: SMB_SERVICE_TYPE = **"_smb._tcp."** (trailing
  dot in variable + literal — mDNS fully-qualified); "servicediscovery"
  Context service string; NsdManager PROTOCOL_DNS_SD raw 1;
  message shapes: "Query Start for Name=", "Query result=",
  "List Start", "List ended, count=", format family "Failed to
  stop discovery serviceType=%s, errorCode=%d" etc.; monolithic
  synchronized(mNsdManager) wait/notify handshake.
- ShellCommandUtil: `"id\n"`, `"exit\n"`, trailing `"\n"` joins on
  output accumulation, "su"/raw `Runtime.exec` shapes; streams closed
  in order cmd_in, std_out, std_err (executeShellCommandWithSu) but
  std_err NOT closed in executeShellCommand (quirk — freeze).
- ContentProviderUtil: provider URI prefixes
  "content://media/external/", "content://com.android.providers.
  downloads.documents", "content://downloads/all_downloads",
  "content://downloads/public_downloads"; columns {"_id","_data",
  "_display_name"}; 0x100000 (1 MiB) copy buffer;
  clearCacheFile listFiles()+delete-all + mkdirs; getIdFromUri
  `lastIndexOf(":")>=0 ? substring(0, indexOf(":")-1)` mixed
  lastIndexOf/indexOf OFF-BY-ONE quirk (freeze); final debug line
  dereferences tlf BEFORE the null check (`tlf.getAbsolutePath()` at
  line 134 then `return tlf==null?...`) — latent NPE for unrecognized
  URIs (freeze verbatim; a fix would be a behaviour change).
- CustomSpinnerAdapter: hardcoded drawable int **17301506**
  (0x01080002 = android.R.drawable.arrow_down_float — docs-lens
  correction on the hex; name verified against android.jar) + compound
  padding 10 px.
- CustomTextViewFilter: width<=0 returns source unchanged;
  Layout.getDesiredWidth measure loop; appends "\n" on wrap break;
  '\n'-passthrough keeps existing newline (start=index, NO extra \n
  inserted for explicit newlines — look closely: on charAt=='\n' it
  appends subSequence(start,index) and sets start=index WITHOUT
  inserting "\n" — freeze this; CFR shows exactly this shape).

## Interfaces / supers (reparent table)

- CustomViewPager: `android/support/v4/view/ViewPager` →
  `androidx.viewpager.widget.ViewPager`
- CustomViewPagerAdapter: `android/support/v4/view/PagerAdapter` →
  `androidx.viewpager.widget.PagerAdapter`
- CustomContextMenuFragment: `android/support/v4/app/DialogFragment` →
  `androidx.fragment.app.DialogFragment`
- CustomContextMenu: `android/support/v4/app/FragmentManager` →
  `androidx.fragment.app.FragmentManager`
- All others: framework-only parents, unchanged.

## Member-diff plan (instruction-faithful, phase21 instrument)

Old side: `/tmp/opencode/p21b/all-cls/` (PRE-phase21-strip state —
widget/treelist/contextmenu/stray classes byte-identical to current
aar; verified this session by spot-comparing classes: CustomViewPager
sizes/sha matched current extraction for 3 sampled defs — full
equivalence asserted via identical sha256 sets for all 41 touched
defs between p21b/all-cls and p22/cls extractions).

Hmm — assert planned, run before relying (run during member-diff step:
for each of the 41 defs, sha256(all-cls/X) == sha256(cls/X); abort
boundary discipline on any mismatch).

New side: compiled output of the ported source classes from the build's
intermediates. Equivalence families recorded: androidx relocation
(android/support/v4/ → androidx/, incl. androidx/app/ vs androidx/
fragment/app/ for fragments — clsdiff androidxFam handles), R-constant
form (ECJ getstatic vs javac ldc — verify against R.txt), javac bridge
method presence (Comparable.compareTo(Object) bridge in
TreeFilelistItem — expected, phase18 precedent recorded as benign
bridge family), anonymous-class naming ($1/$2/$3/$4 in Adapter; source
port must reproduce EXACT anon-class numbering or the strip-set
membership and the diff will surface it), Copyright headers: none
present in aar bytecode — no copyright to carry (correct the standing
rule assumption for this cluster).

## Oracle plan (red-first)

JVM-safe (additions-only, com.sentaroh.android.Utilities.<pkg>):

1. **TreeFilelistItem** (pure DTO + Comparable; Log.v guarded only in
   dump — do NOT call dump in JVM tests): serial form round-trip via
   ObjectOutputStream into byte array + read-back field pin; ctor
   full-arg assignment order pin; compareTo D-before-F path compare
   ("D"+path vs "F"+path, case-insensitive) incl. tie-break fileName;
   fileName==null → IllegalArgumentException pin; setChecked(true)
   CLEARS triState quirk pin; serialVersionUID==1L reflection pin.
2. **TreeFilelistAdapter data contract** (no View construction):
   createShowList hide-filter, add/insert/remove/replace counts,
   setDataItemIsSelected single-select-clears-others vs multi-toggle,
   setTriState tri-state propagation to closest LOWER-level ancestor
   scan (the backward `i>0` loop quirks), sort() ordering via
   TreeFilelistItem.compareTo, isDataItemIsSelected any/all semantics,
   hideChildItem/removeChildItem/addChildItem level arithmetic
   (addChildItem(list) sets level=parent+1 + expands + subDirLoaded),
   reshowChildItem direct-child re-show vs collapsed-parent hide.
   RISK: adapter ctor calls initTextColor() → ThemeUtil
   .getThemeColorList(mContext) → android.jar stub THROW at
   `getThemeColorList(Context)`. Mitigation: JVM tests construct the
   adapter... cannot bypass ctor. CHECK ThemeUtil JVM behaviour: it
   builds ThemeColorList statically per theme (phase17 port is
   Context-parameterised). Plan B if stub-throws: pin the pure
   static-content members instead (icon array defaults are R.int
   initialisers — static {R.drawable...} field init happens at
   construction, needs R class = fine on JVM, R values are ints), and
   data-contract tests against a subclass that overrides
   initTextColor()? NO — additions-only + verbatim port: use
   reflection to null-safe-read mShowItems/mDataItems after driving
   public methods with a NULL Context (mContext null-tolerated:
   initTextColor calls ThemeUtil with null — VERIFY ThemeUtil accepts
   null (phase17: getThemeColorList(Context a) ignores param? read
   ThemeUtil.java:78 body before writing oracles).
3. **CustomContextMenu surface**: 6 addMenuItem overloads + 4
   createMenu overloads reflection pin (descriptors), CustomContextMenuItem
   public final text/image + menu_enabled default true, interfaces
   method shape (onClick(CharSequence)/onCleanup), adapter
   add/clear/setMenuItemList/getCount/getItemId semantics (pure
   ArrayList ops; adapter getItem returns the item; construction needs
   LayoutInflater — android.jar stub — use REFLECTION-only shape pins
   for the adapter, not construction).
4. **ShellCommandUtil**: isSuperUserAvailable() on a desktop JVM →
   exec("su") throws IOException (no su) → catch → false pin;
   executeShellCommand("echo hi") real subprocess (JVM-safe —
   Runtime.exec is real java, not android.jar) → output "hi\n" pin;
   executeShellCommandWithSu expected IOException on desktop (su
   absent) — but careful: on some hosts su exists? Guard with
   which-su precheck in-test (assume.absent()); the string concat
   trailing-\n shapes pinned via executeShellCommand real run.
   ERROR branches of executeShellCommandWithSu(IOException|Interrupted)
   preserved by port — red-first via source mutation of the joined
   string (e.g. drop trailing \n) caught by the echo-output pin.
5. **NsdSmbNameResolution constants**: SMB_SERVICE_TYPE reflection pin
   "_smb._tcp."; message-shape pins CANNOT run on JVM (NsdManager
   stub). Pin ONLY the constant + listener interface methods present
   via reflection shape (discoveryListener field type + methods) —
   honest census note: NSD resolve message shapes are DEVICE-gated.
6. **ContentProviderUtil**: getIdFromUri reflection pin of behaviour
  — static private; CALL it via reflection with real android.net.Uri?
  Uri.parse is android.jar STUB → cannot. Pin constants via ldc
  census (already frozen in clsdiff table) + class-level shape.
  Honest labelling: provider behaviour device-gated.
7. **CustomSpinnerAdapter**: ctor calls super ArrayAdapter(Context,int)
  — android.jar stub in ctor path (super requires real Resources for
  nothing at ctor time? ArrayAdapter ctor stores objects; BUT
  getView uses mContext.getResources().getDrawable — View-layer,
  device-gated). Pin: field shape only + descriptor surface. The
  arrow_down_float int 17301506 pinned via bytecode census (frozen) +
  a source-order pin (field init happens at construction — ctor runs
  super(c, id) which on android.jar... ArrayAdapter ctor touches
  nothing stubbed? it may call context.obtainStyles? NO — ArrayAdapter
  (Context, int) just stores. Risky; attempt construction on JVM, if
  stub-throws fall back to reflection pins. Defer to red-first
  session reality; record honestly.
8. **ContextButtonUtil**: pure statics; positionToast/toast gravity
   constants device-gated; pin 80/83/100/2 via bytecode-census pins +
   ContextButtonUtilTest only asserts what JVM allows (nothing beyond
   class shape — gravity ints live in method bodies, invisible to
   reflection). RECORD honestly: no JVM oracle beyond census-frozen
   ldc pins; visual smoke covers.
9. **Cluster constants test** (phase20/21 precedent): reflectively
   pin private static finals: CustomContextMenuFragment
   APPLICATION_TAG/DEBUG_ENABLE(false), NsdSmbNameResolution
   SMB_SERVICE_TYPE, TreeFilelistItem serialVersionUID, plus
   R.drawable 5-icon default array (via constructing?? no — via
   Field read of mIconImage AFTER construction... needs instance —
   defer to adapter oracle attempt).

Red-first: classpath-shadowing mutants (phase18 technique) — mutate
test-visible source (e.g. change "_smb._tcp." to "_smb._tcp", drop
trailing \n in ShellCommandUtil, flip compareTo D/F polarity,
setChecked clears/keeps triState) replayed BEFORE the port lands;
XML + transcript retained under `.verify/phase22/red-first/` and
tracked copy in notes/phase22-red-first.md. Count honestly
reported, incl. never-red pins.

## Edge sweep (repot boundary)

`grep -rl` over the 20 SURVIVOR aar classes for each stripped FQCN →
**0 survivors** (only matches were the stripped classes themselves,
already excluded). Survivor classes after this phase: ZipUtil (6),
BufferedZipFile (3), BufferedZipFile2 (3), BuildConfig (1),
CustomDialogPreference (2), PasswordInputPreference (5) = 20 defs.

## Call-site heat (app source, grep)

- CustomViewPager/Adapter: ActivityMain (mMainViewPager field,
  findViewById, setAdapter, setOffscreenPageLimit(tab_view.length),
  setOnPageChangeListener ×2, setCurrentItem ×3, getCurrentItem ×1;
  about-dialog pager setAdapter/OffscreenPageLimit(3)/listener).
- ContextButtonUtil.setButtonLabelListener: ActivityMain,
  EditSyncTaskList, CommonLogFileListDialogFragment imports — grep
  count 3 files.
- CustomContextMenu: ActivityMain, ScheduleItemEditor, SyncTaskUtil.
- TreeFilelist*: SyncTaskUtil, ReadSmbFilelist, DirectorySelectPref,
  FileSelectDialogFragment, CommonFileSelector.
- CustomSpinnerAdapter: FileSelectDialogFragment,
  CommonFileSelector, DirectorySelectPreference, SyncTaskEditor(sub).
- CustomTextView: FileSelectDialogFragment, CommonFileSelector,
  SyncTaskUtil (+ layouts ×5).
- NonWordwrapTextView: AdapterSyncMessage (findViewById cast? grep
  showed import) + 12 XML layout sites (enumerated in Widget table).
- NonWordwrapButton: 3 XML layout files (edit_sync_task_dlg family).

## Device-smoke plan (T1 + VISUAL)

T1 install+launch+pidof alive; VISUAL: main-screen tab swipe through
CustomViewPager tabs (Task/Schedule/History/Message), open sync-task
editor (NonWordwrapButton family) and file-select dialog
(TreeFilelist tree expansion + checkbox flows), long-press a context
button (toast/popup), context menu on a history row (custom menu
inflation), About dialog pager swipe; screenshots into
`.verify/spotcheck/`. T3-UNVERIFIED rows: real NSD discovery/resolution
(NsdSmbNameResolution — emulator NSD is flaky-hardware), real
ContentProvider paths (Media provider on emulator partially available —
label honestly), physical SD/USB SAF (existing phase18 posture).
