/*
 * AppStartupPrefShimTest — phase30 S2 read-old/write-new oracle for the
 * IT-typo quirk routed here by the phase29 review (AGENTS.md "Known repo
 * quirks").
 *
 * WHAT HAPPENED: the IT locale's key-carrying string value for
 * settings_security_application_password_use_app_startup shipped the
 * typoed literal "settings_security_application_password_use_app_startsu"
 * — so under Italian, every getString(R.string....use_app_startup) call
 * yielded the TYPOED key, and the app-password startup gate read/wrote
 * a DIFFERENT SharedPreferences key than under every other locale.
 * Switching per-app language toward/away from IT flipped the gate.
 *
 * WHAT THIS PINS (behaviour-freeze, JVM seam):
 * - canonical key WINS: a canonical-keyed value is returned even when a
 *   legacy typoed key coexists (recency concerns do not apply — the
 *   canonical key is only ever written by phase30+ binaries);
 * - legacy MIGRATION: when only the typoed key exists (a pre-phase30 IT
 *   install), the first read RETURNS that value AND copies it into the
 *   canonical key (one-shot);
 * - the legacy key is NEVER DELETED on migration (downgrade safety: a
 *   pre-phase30 IT binary must still find its own value);
 * - absent both keys: default false, and NOTHING is written by a read
 *   (the seeding remains the caller's job, as before);
 * - writes go CANONICAL ONLY: writeAppStartupPasswordGatePref never
 *   touches the legacy key.
 *
 * The res side is pinned by the strings gate: the IT value is now the
 * canonical literal in all 6 locales (values-it/it_string_resource.xml).
 *
 * Red-first: each row was replayed against the pre-shim world
 * (plain prefs.getBoolean(canonical, false)) where every legacy-only row
 * returned false — the migration rows go red without the shim.
 */
package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class AppStartupPrefShimTest {

    private static final String CANONICAL =
            "settings_security_application_password_use_app_startup";
    private static final String LEGACY_IT_TYPO =
            "settings_security_application_password_use_app_startsu";

    // Minimal in-memory SharedPreferences (ApplicationPasswordHashTest
    // precedent: the interface is JVM-implementable; only what the shim
    // touches is fleshed out).
    private static class FakePrefs implements android.content.SharedPreferences {
        final Map<String, Object> map = new HashMap<String, Object>();

        @Override public Map<String, ?> getAll() { return map; }
        @Override public String getString(String k, String d) {
            Object v = map.get(k); return v instanceof String ? (String) v : d;
        }
        @Override public java.util.Set<String> getStringSet(String k, java.util.Set<String> d) {
            Object v = map.get(k);
            return v instanceof java.util.Set ? (java.util.Set<String>) v : d;
        }
        @Override public int getInt(String k, int d) {
            Object v = map.get(k); return v instanceof Integer ? (Integer) v : d;
        }
        @Override public long getLong(String k, long d) {
            Object v = map.get(k); return v instanceof Long ? (Long) v : d;
        }
        @Override public float getFloat(String k, float d) {
            Object v = map.get(k); return v instanceof Float ? (Float) v : d;
        }
        @Override public boolean getBoolean(String k, boolean d) {
            Object v = map.get(k); return v instanceof Boolean ? (Boolean) v : d;
        }
        @Override public boolean contains(String k) { return map.containsKey(k); }
        @Override public Editor edit() { return new FakeEditor(map); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

        private static class FakeEditor implements Editor {
            private final Map<String, Object> map;
            FakeEditor(Map<String, Object> map) { this.map = map; }
            @Override public Editor putString(String k, String v) { map.put(k, v); return this; }
            @Override public Editor putStringSet(String k, java.util.Set<String> v) { map.put(k, v); return this; }
            @Override public Editor putInt(String k, int v) { map.put(k, v); return this; }
            @Override public Editor putLong(String k, long v) { map.put(k, v); return this; }
            @Override public Editor putFloat(String k, float v) { map.put(k, v); return this; }
            @Override public Editor putBoolean(String k, boolean v) { map.put(k, v); return this; }
            @Override public Editor remove(String k) { map.remove(k); return this; }
            @Override public Editor clear() { map.clear(); return this; }
            @Override public boolean commit() { return true; }
            @Override public void apply() {}
        }
    }

    @Test
    public void canonicalValueWins_overCoexistingLegacyKey() {
        FakePrefs prefs = new FakePrefs();
        prefs.edit().putBoolean(CANONICAL, false).commit();
        prefs.edit().putBoolean(LEGACY_IT_TYPO, true).commit();
        assertFalse(GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs));
    }

    @Test
    public void legacyTypoKey_migratesOnFirstRead() {
        FakePrefs prefs = new FakePrefs();
        prefs.edit().putBoolean(LEGACY_IT_TYPO, true).commit();
        // pre-phase30 IT install: ONLY the typoed key exists, value true
        assertTrue(GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs));
        assertTrue("migration must copy the value into the canonical key",
                prefs.getBoolean(CANONICAL, false));
    }

    @Test
    public void legacyKey_survivesMigration_forDowngradeSafety() {
        FakePrefs prefs = new FakePrefs();
        prefs.edit().putBoolean(LEGACY_IT_TYPO, true).commit();
        GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs);
        assertTrue("legacy key must NOT be deleted (a pre-phase30 IT binary "
                + "reads it on downgrade; deletion would silently flip the "
                + "startup gate under an older build)",
                prefs.contains(LEGACY_IT_TYPO));
    }

    @Test
    public void secondRead_isCanonical_afterMigration() {
        FakePrefs prefs = new FakePrefs();
        prefs.edit().putBoolean(LEGACY_IT_TYPO, true).commit();
        GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs);
        // A post-migration write flips ONLY the canonical key; the next
        // read must reflect the write (not resurrect the legacy value).
        GlobalParameters.writeAppStartupPasswordGatePref(CANONICAL, false, prefs);
        assertFalse(GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs));
        // ...and the legacy key keeps the ORIGINAL migrated value.
        assertTrue(prefs.getBoolean(LEGACY_IT_TYPO, false));
    }

    @Test
    public void absentBothKeys_readsDefault_andWritesNothing() {
        FakePrefs prefs = new FakePrefs();
        assertFalse(GlobalParameters.readAppStartupPasswordGatePref(CANONICAL, prefs));
        assertFalse("a read must never synthesise the canonical key "
                + "(seeding stays the caller's job, as before)",
                prefs.contains(CANONICAL));
        assertFalse(prefs.contains(LEGACY_IT_TYPO));
    }

    @Test
    public void legacyTypoLiteral_isExactlyTheQuirkValue() {
        // AGENTS.md "Known repo quirks" names the typoed literal
        // verbatim; the shim must read THAT key, character for character
        // (a fixed typo-of-the-typo would strand every pre-phase30 IT
        // install's value).
        assertEquals("settings_security_application_password_use_app_startsu",
                LEGACY_IT_TYPO);
    }
}
