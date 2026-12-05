package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for ThemeUtil + ThemeColorList
 * (com.sentaroh.android.Utilities — aar-binary classes until phase17
 * ported them to source). Written RED-FIRST against a
 * classpath-shadowing mutant (scratch
 * ThemeUtil with Light/Black tables SWAPPED — every table pin failed as
 * designed; transcript in the phase17 commit message).
 *
 * WHY REFLECTION: the theme tables are private static void methods
 * taking a ThemeColorList (pure — no Context), but the public surface
 * (getThemeColorList) needs a themed Context, unavailable on the JVM
 * (stubbed android.jar throws). Reflecting the private setters pins
 * every ARGB of all three themes + the derived-field aliases
 * (cancel:=warning, delete:=error, replace:=warning) that ~120 app
 * field-read sites (11 app files) + every surviving aar dialog consume.
 *
 * ARGB values recovered from aar bytecode (javap ldc constants) and
 * cross-checked against the dossier (11 hardcoded ints).
 *
 * KNOWN-JVM LIMITATION (HISTORIC, pre-port): the AAR's setLightTheme
 * computed its warning colour via android.graphics.Color.argb(...) —
 * stubbed to throw on the JVM, so the LIGHT table could not be
 * reflection-invoked against the aar bytecode; its pins were enforced
 * on the port's table method (literal 0xFFC000FF, pure-function
 * equivalent of the argb(255,192,0,255) call — constant folding) and
 * its red-first ran against the port-class mutant. Since the phase17
 * swap the port is the ONLY definition and the table is pure literals:
 * lightTheme_isTheExactAarTable runs all eleven pins with NO stub
 * tolerance — a stubbed-API throw inside any table method is a
 * regression and fails the test. Default/black tables were
 * aar-live-pinned pre-port and are source-pinned now.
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
        // Post-swap (phase17 commit 2) ThemeUtil is IN-REPO SOURCE and
        // setLightTheme is a pure literal table — it must run to
        // completion on the JVM. A stubbed android.jar API exception
        // ("Stub!" / "not mocked") here means the table REGRESSED to
        // calling Android framework methods (the aar-era shape that
        // made this oracle un-runnable pre-port) — that is a FAILURE,
        // never a tolerated skip.
        ThemeColorList t = table("setLightTheme");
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
