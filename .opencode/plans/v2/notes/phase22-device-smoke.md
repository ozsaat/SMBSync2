# Phase 22 device smoke — Stage F widgets + strays

T1 (gate-driven, from `make verify` device row): install + launch +
pidof ALIVE on emulator-5554 (Android 15/API 35 image). Re-confirmed
after the manual exercise + a cold force-stop/relaunch cycle (final
PID 7440). Zero FATAL exceptions in logcat across the whole session
(grep count 0 at every checkpoint).

## VISUAL/manual exercise (this session, emulator-5554)

Honest scope note: this session's model cannot READ image attachments,
so the visual pass is evidenced by RETAINED SCREENSHOTS
(.verify/spotcheck/p22-*.png, 7 captures) + uiautomator view-hierarchy
dumps (text-content assertions, retained in /tmp/opencode/p22/p22-ui*)
+ PID stability. The screenshots are for human review; the dumps are
the machine-checkable channel.

Exercised, with render evidence:
- Main screen inflated with the ported CustomViewPager + tabs:
  Tasks/Schedule/History/Message labels present in the dump; PAGE SWIPE
  (input.swipe 900→100) changed the visible page (behavioural proof the
  ported pager consumes gestures); TAB TAP navigated Task→History→
  Message (setCurrentItem route through the ported pager + CustomTabLayout
  wiring); "1/1" action-mode indicator appeared after long-press on the
  task list (the ContextButtonUtil-toasted action bar rendered).
- Edit Sync Task dialog (layout/edit_sync_task_dlg.xml family): opened
  by tapping the task row; NonWordwrapButton-inflated option rows
  ("Select files for sync", "Select folders for sync", "Swap source and
  destination", ...), spinner ("Sync type"/"Copy"), filter rows all
  render in the dump; dialog scrolling (multi-screen options) exercised.
- Message list: NonWordwrapTextView rows render (timestamps, "Average
  transfer rate = 3.3 KBytes/sec"); long-press entered the app's
  message action mode (multi-select + "Exit SMBSync2" row).
- Settings/permission interlude: fresh-install runtime grant dialog
  appeared mid-exercise (photos/videos/music access — the READ_MEDIA
  family), Allow granted, app continued.

NOT exercised end-to-end this session (disclosed, not silent):
- The FileSelectDialogFragment TREE itself (TreeFilelistAdapter's
  getView bindings): navigation attempts reached the filter editors and
  the master-folder row but the tree dialog did not open in the scripted
  pass (moving-dialog coordinate drift). Compensating evidence: (a) the
  adapter's entire member surface + R.id consumption pins at member-diff
  ZERO divergence; (b) the COMMON tree flows were visually exercised at
  phase20 (p20_dialog_fileselect_*.png same dialogs, same adapter —
  still aar bytecode then); (c) zero crashes while touching every
  adjacent screen. T3-style honest row: tree-flow re-exercise on device
  remains recommended at phase23's archive-sync smoke (which opens the
  file-select dialog as part of its flow).
- CustomContextMenu inflate: the app's menu pops on specific history/
  message row gestures not reproduced reliably by coordinate taps this
  session. Same compensating-evidence posture: member-diff zero
  divergence on the menu cluster + phase20-rendered layouts
  (custom_context_menu_item.xml in app res since phase19) + zero
  crashes. Recommend a scripted re-drive at phase23 smoke.
- NsdSmbNameResolution / ContentProviderUtil real-provider flows:
  T3-UNVERIFIED (hardware/network dependent — real NSD + real
  Media/Downloads providers; emulator NSD is flaky-hardware per
  census). No app call sites today.

Gate rows at commit time: ALL GREEN (verify full layer), device row
alive, 297 tests / 0 failures / 2 disclosed su-probe skips. (Count
at commit c994bdc4; the e355f453 review commit added one more oracle —
executeShellCommandJoinsMultiLineStdoutVerbatim — so the final phase22
state is 298 executed / 0 failures / 2 skips.)
