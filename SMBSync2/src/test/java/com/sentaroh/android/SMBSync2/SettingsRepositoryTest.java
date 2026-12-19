/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import com.sentaroh.smbsync2.data.SettingsRepository;
import com.sentaroh.smbsync2.data.SharedPreferencesSettingsRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

/**
 * phase37 oracle for the SettingsRepository seam. Keys and defaults
 * pass through to SharedPreferences; writes use commit() (synchronous
 * pre-phase37 semantics).
 */
public class SettingsRepositoryTest {
    private static class FakePrefs implements SharedPreferences {
        final Map<String, Object> map = new HashMap<>();
        int commitCount = 0;

        @Override public Map<String, ?> getAll() { return map; }

        @Override public String getString(String k, String d) {
            Object v = map.get(k);
            return v instanceof String ? (String) v : d;
        }

        @Override public Set<String> getStringSet(String k, Set<String> d) { return d; }

        @Override public int getInt(String k, int d) {
            Object v = map.get(k);
            return v instanceof Integer ? (Integer) v : d;
        }

        @Override public long getLong(String k, long d) {
            Object v = map.get(k);
            return v instanceof Long ? (Long) v : d;
        }

        @Override public float getFloat(String k, float d) { return d; }

        @Override public boolean getBoolean(String k, boolean d) {
            Object v = map.get(k);
            return v instanceof Boolean ? (Boolean) v : d;
        }

        @Override public boolean contains(String k) { return map.containsKey(k); }

        @Override public Editor edit() { return new FakeEditor(map, this); }

        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

        private static class FakeEditor implements Editor {
            private final Map<String, Object> map;
            private final FakePrefs owner;

            FakeEditor(Map<String, Object> map, FakePrefs owner) {
                this.map = map;
                this.owner = owner;
            }

            @Override public Editor putString(String k, String v) { map.put(k, v); return this; }

            @Override public Editor putStringSet(String k, Set<String> v) { map.put(k, v); return this; }

            @Override public Editor putInt(String k, int v) { map.put(k, v); return this; }

            @Override public Editor putLong(String k, long v) { map.put(k, v); return this; }

            @Override public Editor putFloat(String k, float v) { map.put(k, v); return this; }

            @Override public Editor putBoolean(String k, boolean v) { map.put(k, v); return this; }

            @Override public Editor remove(String k) { map.remove(k); return this; }

            @Override public Editor clear() { map.clear(); return this; }

            @Override public boolean commit() { owner.commitCount++; return true; }

            @Override public void apply() {}
        }
    }

    @Test
    public void readsPassThroughKeysAndDefaults() {
        FakePrefs prefs = new FakePrefs();
        prefs.map.put("b", true);
        prefs.map.put("s", "v");
        prefs.map.put("i", 7);
        prefs.map.put("l", 9L);
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);

        assertTrue(repo.getBoolean("b", false));
        assertFalse(repo.getBoolean("missing", false));
        assertEquals("v", repo.getString("s", null));
        assertNull(repo.getString("missing", null));
        assertEquals(7, repo.getInt("i", 0));
        assertEquals(9L, repo.getLong("l", 0L));
        assertTrue(repo.contains("b"));
        assertFalse(repo.contains("missing"));
    }

    @Test
    public void writesAreSynchronousCommit() {
        FakePrefs prefs = new FakePrefs();
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);

        repo.putBoolean("b", true);
        repo.putString("s", "v");
        repo.putInt("i", 1);
        repo.putLong("l", 2L);
        assertEquals(4, prefs.commitCount);
        assertEquals(Boolean.TRUE, prefs.map.get("b"));
        assertEquals("v", prefs.map.get("s"));
        assertEquals(1, prefs.map.get("i"));
        assertEquals(2L, prefs.map.get("l"));

        repo.remove("b");
        assertEquals(5, prefs.commitCount);
        assertFalse(prefs.contains("b"));
    }

    @Test
    public void appStartupShimWorksThroughTheRepositorySeam() {
        FakePrefs prefs = new FakePrefs();
        prefs.map.put("settings_security_application_password_use_app_startsu", true);
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);
        String canonical = "settings_security_application_password_use_app_startup";

        assertTrue(GlobalParameters.readAppStartupPasswordGatePref(canonical, repo));
        assertTrue("legacy value copied to canonical key", prefs.map.containsKey(canonical));
        assertEquals(Boolean.TRUE, prefs.map.get(canonical));
        assertTrue("legacy key retained for downgrade", prefs.map.containsKey(
                "settings_security_application_password_use_app_startsu"));
    }

    @Test
    public void appStartupShim_canonicalTakesPrecedenceOverLegacy() {
        FakePrefs prefs = new FakePrefs();
        String canonical = "settings_security_application_password_use_app_startup";
        prefs.map.put(canonical, false);
        prefs.map.put("settings_security_application_password_use_app_startsu", true);
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);

        assertFalse(GlobalParameters.readAppStartupPasswordGatePref(canonical, repo));
        assertEquals(Boolean.FALSE, prefs.map.get(canonical));
    }

    @Test
    public void appStartupShim_neitherPresentIsFalseAndWriteWritesCanonical() {
        FakePrefs prefs = new FakePrefs();
        String canonical = "settings_security_application_password_use_app_startup";
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);

        assertFalse(GlobalParameters.readAppStartupPasswordGatePref(canonical, repo));
        GlobalParameters.writeAppStartupPasswordGatePref(canonical, true, repo);
        assertEquals(Boolean.TRUE, prefs.map.get(canonical));
        assertFalse(prefs.map.containsKey("settings_security_application_password_use_app_startsu"));
        assertTrue(GlobalParameters.readAppStartupPasswordGatePref(canonical, repo));
    }

    @Test
    public void applicationPasswordHash_readsThroughRepository() {
        FakePrefs prefs = new FakePrefs();
        prefs.map.put("settings_application_password_hash_value", "hash");
        SettingsRepository repo = new SharedPreferencesSettingsRepository(prefs);

        assertEquals("", ApplicationPasswordUtil.getApplicationPasswordHashValue(
                new SharedPreferencesSettingsRepository(new FakePrefs())));
        assertEquals("hash", ApplicationPasswordUtil.getApplicationPasswordHashValue(repo));
    }
}
