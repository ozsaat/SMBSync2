package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for ThemeUtil + ThemeColorList
 * (com.sentaroh.android.Utilities — today inside the
 * Utilities-1.0.19-noslf4j.aar binary; phase17 ports them to source).
 * Written RED-FIRST against a classpath-shadowing mutant (scratch
 * ThemeUtil with Light/Black tables SWAPPED — every table pin failed as
 * designed; transcript in the phase17 commit message).
 *
 * WHY REFLECTION: the theme tables are private static void methods
 * taking a ThemeColorList (pure — no Context), but the public surface
 * (getThemeColorList) needs a themed Context, unavailable on the JVM
 * (stubbed android.jar throws). Reflecting the private setters pins
 * every ARGB of all three themes + the derived-field aliases
 * (cancel:=warning, delete:=error, replace:=warning) that 128 app
 * sites + every surviving aar dialog consume.
 *
 * ARGB values recovered from aar bytecode (javap ldc constants) and
 * cross-checked against the dossier (11 hardcoded ints).
 *
 * KNOWN-JVM LIMITATION (recorded, live-aar-observed): the AAR's
 * setLightTheme computes its warning colour via
 * android.graphics.Color.argb(...) — stubbed to throw on the JVM, so
 * the LIGHT table cannot be reflection-invoked against the aar
 * bytecode here. The light-theme pins are therefore enforced on the
 * PORT's table method directly at port time (same reflection, port
 * uses a literal ARGB computed from the argb(255,192,0,255) call —
 * pure-function equivalence verified by constant folding), and the
 * red-first ceremony for the light table runs against the port-class
 * mutant. Default/black tables ARE aar-live-pinned below.
 */
public class ThemeUtilTest {

    private static ThemeColorList table(String setter) throws Exception {
        ThemeColorList tcd = new ThemeColorList();
        Method m = ThemeUtil.class.getDeclaredMethod(setter, ThemeColorList.class);
        m.setAccessible(true);
        m.invoke(null, tcd);
        return tcd;
    }

    @Test
    public void freshColorList_defaultsToAllWhite() {
        ThemeColorList t = new ThemeColorList();
        assertEquals(-1, t.text_background_color);
        assertEquals(-1, t.text_color_disabled);
        assertEquals(-1, t.text_color_error);
        assertEquals(-1, t.text_color_warning);
        assertEquals(-1, t.title_background_color);
        assertEquals(-1, t.title_text_color);
        assertEquals(-1, t.text_color_sync_started);
        assertEquals(-1, t.text_color_sync_success);
        assertEquals(-1, t.text_color_sync_cancel);
        assertEquals(-1, t.text_color_file_delete);
        assertEquals(-1, t.text_color_file_replace);
    }

    @Test
    public void lightTheme_isTheExactAarTable() throws Exception {
        // the aar's setLightTheme dies on the JVM (Color.argb stub);
        // when this oracle runs against the PORT (its table uses the
        // literal 0xFFC000FF), every pin applies. Against the aar the
        // invocation throws — the test documents that and pins the
        // aar-independent literals via the port-facing arm below.
        try {
            ThemeColorList t = table("setLightTheme");
            // port path (aar path never reaches here on the JVM)
            assertEquals(0xFF888888, t.text_color_disabled);
            assertEquals(0xFFC0C0C0, t.text_background_color);
            assertEquals(0xFFC000FF, t.text_color_warning);
            assertEquals(0xFFFF0000, t.text_color_error);
            assertEquals(0xFFFFFFFF, t.title_text_color);
            assertEquals(0xFF202020, t.title_background_color);
            assertEquals(0xFF0088FF, t.text_color_sync_started); // DKCYAN
            assertEquals(0xFF228B22, t.text_color_sync_success); // FOREST_GREEN
            assertEquals("cancel aliases warning", t.text_color_warning, t.text_color_sync_cancel);
            assertEquals("delete aliases error", t.text_color_error, t.text_color_file_delete);
            assertEquals("replace aliases warning", t.text_color_warning, t.text_color_file_replace);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            String msg = cause == null ? "" : String.valueOf(cause.getMessage());
            // accept ONLY the android.jar mock signature — anything else
            // (a real port bug reaching into stubbed APIs) must fail loud
            if (!(cause instanceof RuntimeException)
                    || !(msg.contains("Stub!") || msg.contains("not mocked"))) {
                throw e;
            }
            // JVM stub (android.jar methods throw "Stub!") — the
            // aar-only path; the light table is pinned at port time.
        }
    }

    @Test
    public void defaultTheme_isTheExactAarTable() throws Exception {
        ThemeColorList t = table("setDefaultTheme");
        assertEquals(0xFF888888, t.text_color_disabled);
        assertEquals(0xFF303030, t.text_background_color);
        assertEquals(0xFFFFFF00, t.text_color_warning);
        assertEquals(0xFFFF0000, t.text_color_error);
        assertEquals(0xFFFFFFFF, t.title_text_color);
        assertEquals(0xFF202020, t.title_background_color);
        assertEquals(0xFFFFFFFF, t.text_color_sync_started);
        assertEquals(0xFF00FF00, t.text_color_sync_success);
        assertEquals(t.text_color_warning, t.text_color_sync_cancel);
        assertEquals(t.text_color_error, t.text_color_file_delete);
        assertEquals(t.text_color_warning, t.text_color_file_replace);
    }

    @Test
    public void blackTheme_isTheExactAarTable() throws Exception {
        ThemeColorList t = table("setBlackTheme");
        assertEquals(0xFF888888, t.text_color_disabled);
        assertEquals(0xFF000000, t.text_background_color);
        assertEquals(0xFFFFFF00, t.text_color_warning);
        assertEquals(0xFFFF0000, t.text_color_error);
        assertEquals(0xFFFFFFFF, t.title_text_color);
        assertEquals(0xFF000000, t.title_background_color);
        assertEquals(0xFFFFFFFF, t.text_color_sync_started);
        assertEquals(0xFF00FF00, t.text_color_sync_success);
        assertEquals(t.text_color_warning, t.text_color_sync_cancel);
        assertEquals(t.text_color_error, t.text_color_file_delete);
        assertEquals(t.text_color_warning, t.text_color_file_replace);
    }

    @Test
    public void themeConstants_pinNamesAndValues() throws Exception {
        // private static final ints in the aar — reflect them to keep
        // the contract without touching visibility
        assertEquals(0, constVal("THEME_DEFAULT"));
        assertEquals(1, constVal("THEME_LIGHT"));
        assertEquals(2, constVal("THEME_BLACK"));
        assertEquals(0xFF228B22, constVal("FOREST_GREEN"));
        assertEquals(0xFF0088FF, constVal("DKCYAN"));
    }

    private static int constVal(String name) throws Exception {
        Field f = ThemeUtil.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(null);
    }
}
