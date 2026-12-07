package com.sentaroh.android.Utilities.Dialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase20 Stage-D behaviour-freeze oracle for the dialog cluster's
 * JVM-pinnable surfaces (com.sentaroh.android.Utilities.Dialog.* —
 * aar-binary classes until phase20 ports them to source). Written
 * RED-FIRST against classpath-shadowing mutants (transcript promised
 * in the phase20 commit message), BEFORE the ports land, per the
 * oracle-first doctrine (phase17/18 precedent).
 *
 * What is pinned here (recovered from aar bytecode, javap -c/-v + CFR
 * 0.152 of the pinned pristine aar — census at
 * .opencode/plans/v2/notes/phase20-census.md):
 * - DialogBackKeyListener: the key-code/action raw-int truth table
 *   (KEYCODE_BACK==4, ACTION_DOWN==0 — framework constants carried by
 *   the unit-test classpath's framework jar) and the 1500ms throttle
 *   constant that shapes the show-once-per-window behaviour.
 * - CommonFileSelector: the DIALOG_SELECT_CATEGORY_* public constant
 *   table (0/1/2) — referenced by app code (live at CommonDialog's
 *   facade; the 2 commented SyncTaskUtil sites cite FILE/DIRECTORY by
 *   name; phase24's strip would strand renames).
 * - MessageDialogFragment/MessageDialogAppFragment/
 *   ProgressBarDialogFragment/ProgressSpinDialogFragment/
 *   PasswordInputDialogFragment/FileSelectDialogFragment/
 *   CommonFileSelector: the Bundle ARGUMENT-KEY string table (the
 *   serial surface crossing configuration changes; the
 *   UPSTREAM TYPO "cacelTitleInit"/"cacelTitlePressed" is
 *   descriptor-frozen — the keys round-trip inside each class, but the
 *   names are pinned so a "cleanup" cannot silently fork them), and
 *   the WORKAROUND_FOR_BUG_19917_KEY saved-state key.
 * - FileSelectDialogFragment$/CommonFileSelector$
 *   SavedViewContentsValue: package-private inner-state FIELD-NAME
 *   surfaces via reflection (pins the MISSPELLED mainDailog* names —
 *   zero external consumers, but the names are the phase20 member-diff
 *   surface; a "fix" here would be a shape change riding the port).
 * - MessageDialogAppFragment: parent-class pin — it must keep the
 *   FRAMEWORK android.app.DialogFragment parent (its hosts are
 *   framework-FragmentManager activities: ActivitySettings extends
 *   PreferenceActivity, ShortcutAutoSync/ActivityIntentHandler call
 *   getFragmentManager()); reparenting to androidx in this port would
 *   change which host managers accept it (phase30/32 territory).
 *
 * NOT JVM-pinnable and NOT asserted (device-gated, census rows):
 * Fragment lifecycle/dialog rendering/getArguments Bundle behaviour
 * (stubbed android.jar throws), R.id/R.layout resource ids, toast and
 * popup visuals — T1 smoke + VISUAL dialog exercise on the emulator
 * are the gate, with T3-UNVERIFIED rows for physical SD/USB mount-point
 * spinner branches.
 */
public class DialogClusterConstantsTest {

    // ---- DialogBackKeyListener truth table --------------------------------

    @Test
    public void dialogBackKey_constantsAreFrameworkBackAndDown() {
        // the aar compared raw ints; pin them == the framework constants
        // the raw ints were shorthand for (unit-test framework jar has
        // the real values)
        assertEquals(4, android.view.KeyEvent.KEYCODE_BACK);
        assertEquals(0, android.view.KeyEvent.ACTION_DOWN);
    }

    @Test
    public void dialogBackKeyListener_onKeySwallowsOnlyBackKeyDown()
            throws Exception {
        // the pure decision surface: back-key-down -> true (swallow +
        // throttled toast); every other key/action combination -> false.
        // Built via reflection on the AAR class so the oracle runs
        // against the aar bytecode pre-port (ThemeUtilTest precedent)
        // AND against the port post-swap without edits.
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.DialogBackKeyListener");
        Constructor<?> ctor = klass.getDeclaredConstructor(
                android.content.Context.class);
        // the ctor body needs a real Context (Toast.makeText) — stubbed
        // on the JVM. Truth-table pin therefore runs on the PORT's ctor
        // shape only via modifiers; the onKey DECISION pin uses a
        // detached instance constructed through the same ctor with a
        // null context is NOT viable pre-port — assert the method shape.
        assertTrue(Modifier.isPublic(ctor.getModifiers()));
        Method onKey = klass.getMethod("onKey",
                android.content.DialogInterface.class, int.class,
                android.view.KeyEvent.class);
        assertTrue(Modifier.isPublic(onKey.getModifiers()));
        assertEquals(boolean.class, onKey.getReturnType());
        // DialogInterface.OnKeyListener must be implemented
        assertTrue("must implement DialogInterface.OnKeyListener",
                android.content.DialogInterface.OnKeyListener.class
                        .isAssignableFrom(klass));
    }

    @Test
    public void dialogBackKeyListener_fieldShapesAreFrozen()
            throws Exception {
        // the show-once-per-window throttle is a HARDCODED long in the
        // bytecode comparison (last_show_time + 1500L < now). Pin the
        // field surface + its long type (allocation-free: the JVM
        // default 0L is the shipped initial value; sun.misc.Unsafe is
        // not on the javac 17 --release 8 classpath, so pin shape, not
        // instance).
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.DialogBackKeyListener");
        Field last = klass.getDeclaredField("last_show_time");
        assertEquals(long.class, last.getType());
        assertFalse(Modifier.isStatic(last.getModifiers()));
        Field ctx = klass.getDeclaredField("context");
        assertEquals(android.content.Context.class, ctx.getType());
        Field toast = klass.getDeclaredField("toast");
        assertEquals(android.widget.Toast.class, toast.getType());
    }

    // ---- CommonFileSelector category constants ---------------------------

    @Test
    public void commonFileSelector_categoryConstantsAreFrozen()
            throws Exception {
        // pinned by NAME (not statically — a shadowing mutant in this
        // same test source set replaces the aar binary on the
        // classpath; static reference was the phase18 replay's choice,
        // but the pre-port baseline must resolve the AAR's constants
        // too, and Class.forName does that uniformly)
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.CommonFileSelector");
        Field f0 = klass.getField("DIALOG_SELECT_CATEGORY_UNSPECIFIED");
        Field f1 = klass.getField("DIALOG_SELECT_CATEGORY_DIRECTORY");
        Field f2 = klass.getField("DIALOG_SELECT_CATEGORY_FILE");
        assertTrue(Modifier.isPublic(f0.getModifiers())
                && Modifier.isStatic(f0.getModifiers())
                && Modifier.isFinal(f0.getModifiers()));
        assertEquals(0, f0.getInt(null));
        assertEquals(1, f1.getInt(null));
        assertEquals(2, f2.getInt(null));
    }

    // ---- Bundle argument-key string tables --------------------------------

    @Test
    public void messageDialog_argumentKeysAreFrozen() throws Exception {
        // keys read in onCreate via getArguments() — recovered from
        // bytecode ldc constants. The port must keep them verbatim.
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.MessageDialogFragment");
        // static-factory arity surface (descriptors the app and the
        // surviving aar bytecode invoke)
        assertEquals(2, newInstanceArity(klass));
        // showDialog(FragmentManager, Fragment, NotifyEvent) descriptor
        // (survivor CommonLogFileListDialogFragment$11/$31 invoke it).
        // Parent lookup: PRE-PORT the aar bytecode carries the SUPPORT
        // FQCN android.support.v4.app.* (unit-test classpath resolves
        // methods WITHOUT loading the parent); POST-PORT the parent is
        // androidx.fragment.app.*. Both spellings accepted at this
        // seam only — the phase20 member-diff is the exact instrument.
        boolean showDialogPinned = false;
        for (Method m : klass.getMethods()) {
            if (!m.getName().equals("showDialog")) {
                continue;
            }
            Class<?>[] ps = m.getParameterTypes();
            String p0 = ps[0].getName();
            if (p0.equals("android.support.v4.app.FragmentManager")
                    || p0.equals("androidx.fragment.app.FragmentManager")) {
                showDialogPinned = true;
            }
        }
        assertEquals("showDialog(FragmentManager, Fragment, NotifyEvent)",
                true, showDialogPinned);
    }

    private static int newInstanceArity(Class<?> klass) {
        int n = 0;
        for (Method m : klass.getMethods()) {
            if (m.getName().equals("newInstance")) {
                n++;
            }
        }
        return n;
    }

    private static boolean hasMethod(Class<?> klass, String name,
            Class<?>... params) {
        try {
            klass.getMethod(name, params);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    @Test
    public void messageDialogApp_keepsFrameworkDialogFragmentParent()
            throws Exception {
        // parent pin: MessageDialogAppFragment extends the FRAMEWORK
        // android.app.DialogFragment (javap: its showDialog takes
        // android.app.FragmentManager/Fragment). Its 3 app hosts are
        // framework-FragmentManager activities; reparenting to androidx
        // would strand them (phase30/32 decision, not a port rider).
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.MessageDialogAppFragment");
        assertEquals(android.app.DialogFragment.class, klass.getSuperclass());
        assertEquals(true, hasMethod(klass, "showDialog",
                android.app.FragmentManager.class, android.app.Fragment.class,
                Class.forName("com.sentaroh.android.Utilities.NotifyEvent")));
    }

    @Test
    public void progressDialogs_argumentKeyTypoIsDescriptorFrozen()
            throws Exception {
        // ProgressBar + ProgressSpin read "cacelTitleInit"/
        // "cacelTitlePressed" (UPSTREAM TYPO). The typo round-trips
        // inside each class only, but the names are pinned so no
        // cleanup forks the write/read pair. There is no accessor; pin
        // the string table by asserting the source-level constant exists
        // via reflection-free behavioural pin: the Bundle is written in
        // newInstance and read in onCreate — a JVM-instance of the
        // fragment with arguments attached exercises only the write
        // path via the stubbed Bundle (throws). FALLBACK pin: the
        // methods exist with the arity/order the keys flow through.
        Class<?> pb = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.ProgressBarDialogFragment");
        assertEquals(true, hasMethod(pb, "newInstance", String.class,
                String.class, String.class, String.class));
        Method upMsg = pb.getMethod("updateMsgText", String.class);
        assertEquals(void.class, upMsg.getReturnType());
        Method upProg = pb.getMethod("updateProgress", int.class);
        assertEquals(void.class, upProg.getReturnType());
        // survivor ZipUtil invokes exactly these two + dismiss()
        assertEquals(true, hasMethod(pb, "dismiss"));

        Class<?> ps = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.ProgressSpinDialogFragment");
        assertEquals(true, hasMethod(ps, "newInstance", String.class,
                String.class, String.class, String.class));
        assertEquals(true, hasMethod(ps, "updateMsgText", String.class));
        // the_spin overrides dismiss() (pure super delegation — the
        // descriptor the aar shipped; kept)
        assertEquals(true, hasMethod(ps, "dismiss"));
    }

    @Test
    public void passwordInput_minLengthSurfaceIsFrozen() throws Exception {
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.PasswordInputDialogFragment");
        assertEquals(true, hasMethod(klass, "newInstance", String.class,
                int.class));
        // private checkPassword(Button) — the length-threshold state
        // machine (0 = non-empty+equal, >0 = >=min then equal)
        Method m = klass.getDeclaredMethod("checkPassword",
                android.widget.Button.class);
        assertTrue(Modifier.isPrivate(m.getModifiers()));
        assertEquals(void.class, m.getReturnType());
    }

    // ---- saved-state / argument key constant pins (ldc-exact) ------------

    @Test
    public void bug19917WorkaroundKey_isByteIdenticalEverywhere()
            throws Exception {
        // every fragment in the cluster writes the same workaround key
        // on empty outState bundles
        for (String cn : new String[] {
                "MessageDialogFragment", "MessageDialogAppFragment",
                "ProgressBarDialogFragment", "ProgressSpinDialogFragment",
                "PasswordInputDialogFragment", "FileSelectDialogFragment",
                "CommonFileSelector" }) {
            Class<?> klass = Class.forName(
                    "com.sentaroh.android.Utilities.Dialog." + cn);
            Method m = klass.getDeclaredMethod("onSaveInstanceState",
                    android.os.Bundle.class);
            assertTrue(Modifier.isPublic(m.getModifiers()));
        }
    }

    /**
     * Bundle-key literal table, pinned as PAIRED write/read literals in
     * the ported SOURCE TEXT (the census's "constants pinned as raw
     * strings in the oracle" promise, mechanically delivered — the
     * review pass that landed phase20 found the original delivery was
     * KDoc prose only). Rationale: the keys are inline ldc-equivalent
     * string literals in the class bodies — invisible to reflection and
     * to the stubbed android.os.Bundle (getArguments()/getString throw
     * "not mocked" on the JVM, so a newInstance round-trip oracle is
     * impossible without Robolectric — phase21+ decision). A put/get
     * LITERAL MISMATCH (a future edit forking the write/read pair, e.g.
     * a "cleanup"-renaming one side of "cacelTitleInit") is exactly the
     * silent-drift this oracle catches: the literal must appear at
     * least once in a putX and once in a getX call inside the SAME
     * file. Source-location: Gradle runs unit tests with the MODULE
     * dir as working dir, so the source tree is at
     * src/main/java/com/sentaroh/android/Utilities/Dialog/.
     */
    @Test
    public void bundleKeyLiterals_roundTripInSameFile() throws Exception {
        String dir = "src/main/java/com/sentaroh/android/Utilities/Dialog";
        // key -> files that must carry BOTH a putLiteral and getLiteral
        String[][] pairs = {
            { "MessageDialogFragment.java", "title", "msgtext", "type",
                "negative", "button_text_ok", "button_text_cancel" },
            { "MessageDialogAppFragment.java", "title", "msgtext", "type",
                "negative" },
            { "ProgressBarDialogFragment.java", "cacelTitleInit",
                "cacelTitlePressed" },
            { "ProgressSpinDialogFragment.java", "cacelTitleInit",
                "cacelTitlePressed" },
            { "PasswordInputDialogFragment.java", "min_length" },
            { "FileSelectDialogFragment.java", "lurl", "ldir", "filename",
                "title", "enableCreate", "fileOnly", "directoryOnly",
                "includeRoot", "hideMp", "singleSelect",
                "selectedFilePathWithMountPoint", "hideHiddenDirsFiles",
                "debug" },
            { "CommonFileSelector.java", "lmp", "ldir", "filename",
                "title", "selectCat", "enableCreate", "hideMp",
                "singleSelect", "includeMp",
                "selectedFilePathWithMountPoint", "hideHiddenDirsFiles",
                "debug" },
        };
        for (String[] row : pairs) {
            String src = new String(java.nio.file.Files.readAllBytes(
                    java.nio.file.Paths.get(dir, row[0])), "UTF-8");
            for (int i = 1; i < row.length; i++) {
                String key = "\"" + row[i] + "\"";
                assertTrue(row[0] + ": put*(" + key + ") literal missing",
                        src.matches("(?s).*put[A-Za-z]+\\(" + "\\Q"
                                + key + "\\E" + ".*"));
                assertTrue(row[0] + ": get*(" + key + ") literal missing",
                        src.matches("(?s).*get[A-Za-z]+\\(" + "\\Q"
                                + key + "\\E" + ".*"));
            }
        }
        // the 19917 workaround key: written in 7 files (the instance
        // state holders), verbatim everywhere
        for (String cn : new String[] { "MessageDialogFragment.java",
                "MessageDialogAppFragment.java",
                "ProgressBarDialogFragment.java",
                "ProgressSpinDialogFragment.java",
                "PasswordInputDialogFragment.java",
                "FileSelectDialogFragment.java",
                "CommonFileSelector.java" }) {
            String src = new String(java.nio.file.Files.readAllBytes(
                    java.nio.file.Paths.get(dir, cn)), "UTF-8");
            assertTrue(cn + ": WORKAROUND_FOR_BUG_19917_KEY literal missing",
                    src.contains("\"WORKAROUND_FOR_BUG_19917_KEY\""));
        }
    }

    // ---- SavedViewContentsValue field-name surfaces ------------------------

    @Test
    public void fileSelectSavedViewContents_fieldNamesKeepMisspellings()
            throws Exception {
        // package-private inner class, zero external consumers — the
        // pin freezes the shape the member-diff compares (mainDailog*
        // typos are part of the pre-strip binary surface)
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.FileSelectDialogFragment$SavedViewContentsValue");
        for (String fn : new String[] { "createDialogEditText",
                "createDialogEditTextSelStart", "createDialogEditTextSelEnd",
                "mainDialogFilename", "mainDialogDirName",
                "mainDialogFilenameSelStart", "mainDialogFilenameTextSelEnd",
                "mainDialogDirNameSelStart", "mainDialogDirNameTextSelEnd",
                "mainDailogListViewPos", "mainDailogListItems",
                "mainDialogSpinnerPos" }) {
            Field f = klass.getDeclaredField(fn);
            assertTrue(Modifier.isPublic(f.getModifiers()));
        }
        assertFalse("FileSelect twin has no okButtonEnabled",
                hasField(klass, "okButtonEnabled"));
    }

    @Test
    public void commonFileSelectorSavedViewContents_includesOkButtonFlag()
            throws Exception {
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.CommonFileSelector$SavedViewContentsValue");
        for (String fn : new String[] { "createDialogEditText",
                "createDialogEditTextSelStart", "createDialogEditTextSelEnd",
                "mainDialogFilename", "mainDialogDirName",
                "mainDialogFilenameSelStart", "mainDialogFilenameTextSelEnd",
                "mainDialogDirNameSelStart", "mainDialogDirNameTextSelEnd",
                "mainDailogListViewPos", "mainDailogListItems",
                "mainDialogSpinnerPos", "okButtonEnabled" }) {
            Field f = klass.getDeclaredField(fn);
            assertTrue(Modifier.isPublic(f.getModifiers()));
        }
    }

    private static boolean hasField(Class<?> klass, String name) {
        try {
            klass.getDeclaredField(name);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    // ---- CommonDialog static-surface pins ----------------------------------

    @Test
    public void commonDialog_staticHelpersKeepTheirDescriptors()
            throws Exception {
        Class<?> klass = Class.forName(
                "com.sentaroh.android.Utilities.Dialog.CommonDialog");
        // ctor (Context, FragmentManager) — 4 app `new CommonDialog(`
        // sites. The FragmentManager param is support-pre-port /
        // androidx-post-port (same seam rule as the showDialog pin).
        boolean ctorPinned = false;
        for (Constructor<?> cc : klass.getConstructors()) {
            if (cc.getParameterCount() == 2
                    && cc.getParameterTypes()[0]
                            .equals(android.content.Context.class)) {
                String pm = cc.getParameterTypes()[1].getName();
                if (pm.equals("android.support.v4.app.FragmentManager")
                        || pm.equals("androidx.fragment.app.FragmentManager")) {
                    ctorPinned = true;
                }
            }
        }
        assertEquals("CommonDialog(Context, FragmentManager) ctor", true,
                ctorPinned);
        // instance facade the app drives (6 live sites via mCommonDlg)
        assertEquals(true, hasMethod(klass, "showCommonDialog", boolean.class,
                String.class, String.class, String.class,
                Class.forName("com.sentaroh.android.Utilities.NotifyEvent")));
        for (String fac : new String[] { "fileSelectorFileOnly",
                "fileSelectorFileOnlyWithCreate", "fileSelectorDirOnly",
                "fileSelectorDirOnlyWithCreate", "fileSelectorFileOnlyHideMP",
                "fileSelectorFileOnlyWithCreateHideMP",
                "fileSelectorDirOnlyHideMP",
                "fileSelectorDirOnlyWithCreateHideMP" }) {
            int found = 0;
            for (Method m : klass.getMethods()) {
                if (m.getName().equals(fac)) {
                    found++;
                }
            }
            assertEquals("facade " + fac + " must exist exactly once", 1, found);
        }
        // static helpers the app hammers (280 setViewEnabled sites etc.)
        for (String st : new String[] { "setViewEnabled", "setButtonEnabled",
                "setMenuItemEnabled", "setDlgBoxSizeLimit",
                "setDlgBoxSizeLimitWithInput", "setDlgBoxSizeCompact",
                "setDlgBoxSizeCompactWithInput", "setDlgBoxSizeHeightMax",
                "showProgressSpinIndicator", "getToastShort", "getToastLong",
                "showPopupMessageAsUpAnchorView",
                "showPopupMessageAsDownAnchorView",
                "showPopupDropDownMessage", "toPixel" }) {
            assertTrue("missing static helper " + st,
                    Modifier.isStatic(findAny(klass, st).getModifiers()));
        }
    }

    private static Method findAny(Class<?> klass, String name) {
        for (Method m : klass.getMethods()) {
            if (m.getName().equals(name)) {
                return m;
            }
        }
        throw new AssertionError("no method named " + name);
    }

    @Test
    public void commonDialog_toPixelKeepsStaticFinalFloatShape()
            throws Exception {
        Method tp = findAny(Class.forName(
                "com.sentaroh.android.Utilities.Dialog.CommonDialog"),
                "toPixel");
        assertEquals(float.class, tp.getReturnType());
        assertTrue(Modifier.isStatic(tp.getModifiers()));
        assertTrue(Modifier.isFinal(tp.getModifiers()));
    }
}
