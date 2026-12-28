package com.sentaroh.android.SMBSync2;

import com.sentaroh.android.Utilities.Base64Compat;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** One instance per process. Both generations and the app password share one RSA alias. */
final class KeyMaterialPersistence {
    static final String LEGACY = "settings_key_store_util_save_key";
    static final String V10 = "settings_key_store_util_save_key_v10";
    static final String MARKER = "settings_key_store_util_key_pare_version";
    private static final String OAEP = "28";
    private static final String TAG = "10|";

    interface Backend {
        String read(String key);
        boolean commit(Map<String, String> changes);
        boolean protects(boolean v10);
        boolean hasAlias() throws Exception;
        void createAlias(boolean oaep) throws Exception;
        byte[] generate(boolean v10);
        byte[] wrap(byte[] plain, boolean oaep) throws Exception;
        byte[] unwrap(byte[] wrapped, boolean oaep) throws Exception;
    }

    // SharedPreferences publishes the edit in memory even on failure. An identical
    // retry can be a no-op. Only a new process can trust a fresh disk read.
    private boolean uncertain;
    private boolean onlyV10;

    synchronized boolean isUncertain() {
        return uncertain;
    }

    private void requireDurable() {
        if (uncertain) throw new IllegalStateException("Credential storage unavailable");
    }

    private void persist(Backend store, Map<String, String> changes) {
        onlyV10 = changes.size() == 1 && changes.containsKey(V10);
        uncertain = true; // Also covers throwing commits and reentrant listeners.
        if (!store.commit(changes)) throw new IllegalStateException("Credential commit failed");
        uncertain = false;
    }

    // A marker must survive even a crash between alias generation and wrapping.
    // A pre-28 alias keeps PKCS1 on an upgraded device.
    private boolean initializeAlias(Backend store, boolean modern) throws Exception {
        if (modern) persist(store, Collections.singletonMap(MARKER, OAEP));
        store.createAlias(modern);
        return modern;
    }

    private boolean recordedMode(Backend store, boolean modern) {
        String marker = store.read(MARKER);
        if (marker == null || "0".equals(marker)) return false;
        if (modern && OAEP.equals(marker)) return true;
        throw new IllegalStateException("Unsupported credential key tier");
    }

    byte[] get(Backend store, boolean v10, boolean modern) throws Exception {
        return get(store, v10, modern, true);
    }

    synchronized byte[] get(Backend store, boolean v10, boolean modern, boolean allowCreate) throws Exception {
        // A failed v10-only upgrade cannot invalidate a durable v9 password.
        if (v10 || !onlyV10) requireDurable();
        boolean oaep = recordedMode(store, modern);
        String slot = v10 ? V10 : LEGACY;
        String value = store.read(slot);
        boolean alias = store.hasAlias();
        if (value != null) {
            if (!alias) throw new IllegalStateException("Missing credential alias");
            return open(store, value, v10, oaep);
        }

        requireDurable();
        if (!allowCreate) throw new IllegalStateException("Missing wrapped credentials");
        // A missing preference is not evidence of a fresh install. In particular,
        // never mint a replacement while reading an existing encrypted profile.
        String other = store.read(v10 ? LEGACY : V10);
        if (store.protects(v10) || (!alias && other != null)
                || (other == null && store.protects(!v10))) {
            throw new IllegalStateException("Missing wrapped credentials");
        }
        if (other != null) {
            // phase26 stranding check. Prove the existing blob still opens under
            // its recorded padding. Never replace the downgrade copy.
            open(store, other, !v10, oaep);
        }
        if (!alias) oaep = initializeAlias(store, modern);
        byte[] plain = store.generate(v10);
        String wrapped = seal(store, plain, v10, oaep);
        persist(store, Collections.singletonMap(slot, wrapped));
        return plain;
    }

    /** Only the user's explicit recovery action may replace existing blobs. */
    synchronized void recreate(Backend store, boolean modern) throws Exception {
        requireDurable();
        boolean alias = store.hasAlias();
        boolean oaep = alias ? recordedMode(store, modern) : initializeAlias(store, modern);
        if (alias) {
            // The prompt concerns legacy access. Recheck a stale prompt and never
            // discard an independent v10 blob while its original alias exists.
            String old = store.read(LEGACY);
            if (old != null) {
                try {
                    open(store, old, false, oaep);
                    return;
                } catch (IllegalStateException | java.security.GeneralSecurityException unusable) {
                    // The user explicitly confirmed replacement of this unusable password.
                }
            }
        }
        Map<String, String> replacements = new HashMap<>();
        replacements.put(LEGACY, seal(store, store.generate(false), false, oaep));
        if (!alias) {
            // Both generations were sealed to the missing alias. Commit together.
            replacements.put(V10, seal(store, store.generate(true), true, oaep));
        }
        persist(store, replacements);
    }

    private String seal(Backend store, byte[] plain, boolean v10, boolean oaep) throws Exception {
        String value = (v10 ? TAG : "") + Base64Compat.encodeToString(
                store.wrap(plain, oaep), Base64Compat.NO_WRAP);
        // A certificate can encrypt even if the private key cannot decrypt.
        if (!Arrays.equals(plain, open(store, value, v10, oaep))) {
            throw new IllegalStateException("Credential wrap verification failed");
        }
        return value;
    }

    private byte[] open(Backend store, String value, boolean v10, boolean oaep) throws Exception {
        if (v10 && !value.startsWith(TAG)) throw new IllegalStateException("Invalid credential tag");
        String encoded = v10 ? value.substring(TAG.length()) : value;
        byte[] wrapped;
        try {
            wrapped = Base64Compat.decode(encoded, Base64Compat.NO_WRAP);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid wrapped credential", e);
        }
        // The decoder skips junk. Both existing writers use canonical NO_WRAP.
        if (wrapped.length == 0 || !encoded.equals(Base64Compat.encodeToString(wrapped, Base64Compat.NO_WRAP))) {
            throw new IllegalStateException("Invalid wrapped credential");
        }
        byte[] plain = store.unwrap(wrapped, oaep);
        if (plain == null || plain.length != 32) throw new IllegalStateException("Invalid credential length");
        return plain;
    }
}
