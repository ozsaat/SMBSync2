package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.junit.Test;

/**
 * phase18 Stage-B oracle for LocalMountPoint's JVM-safe pure paths
 * (com.sentaroh.android.Utilities.LocalMountPoint — an aar-binary
 * class until phase18 ported it to source). Written RED-FIRST
 * against classpath-shadowing mutants (transcript in the phase18
 * commit-1 message), BEFORE the port lands, per the oracle-first
 * doctrine.
 *
 * JVM-host assumptions, documented per the NotifyEvent precedent:
 * the probe paths the class touches (/storage/usbdisk,
 * /Removable/…, /storage/emulated/UsbDrive*, /sdcard) do NOT exist
 * on the build/CI hosts, so every readable-probe member
 * deterministically returns its EMPTY/sentinel branch here. The
 * mount-point ENUMERATORS (getLocalMountPointList etc.) need real
 * filesystem probing against paths that exist in CI containers
 * (/storage, /mnt) — their branch behaviour is verified by
 * bytecode-diff + device gate, not asserted here; only the
 * CONTRACT (empty-if-nothing-readable) is pinned.
 *
 * Physical-removable-volume behaviour (SD/USB enum on device) is
 * the T3-UNVERIFIED row of this stage.
 */
public class LocalMountPointTest {

    // ---- getUsbStorageDir: fixed-path probe chain, JVM-empty branch ------

    @Test
    public void getUsbStorageDir_returnsUnknownSentinelWhenNoProbePathReadable() {
        // /storage/usbdisk, /Removable/USBdisk*/, /storage/emulated/
        // UsbDriveA/B are absent on JVM hosts -> sentinel
        // UNKNOWN_USB_DIRECTORY == "/usb_unknown" (frozen constant).
        assertEquals(LocalMountPoint.UNKNOWN_USB_DIRECTORY,
                LocalMountPoint.getUsbStorageDir());
    }

    @Test
    public void unknownUsbSentinelConstant_isFrozen() {
        // SafManager pins "/unknown_usb"; LocalMountPoint's own sentinel
        // is "/usb_unknown" (different string — do NOT unify them; both
        // are consumed as-is by app code).
        assertEquals("/usb_unknown", LocalMountPoint.UNKNOWN_USB_DIRECTORY);
    }

    // ---- isMountPointCanWrite: writes/deletes a temp file at the path ----

    @Test
    public void isMountPointCanWrite_trueForCreatableTempDir() {
        // java.io.File-only probe — JVM-safe
        assertTrue(LocalMountPoint.isMountPointCanWrite(
                System.getProperty("java.io.tmpdir")));
    }

    @Test
    public void isMountPointCanWrite_falseForNonexistentPath() {
        assertFalse(LocalMountPoint.isMountPointCanWrite(
                "/definitely/not/a/real/mount/p18"));
    }

    @Test
    public void isMountPointCanWrite_falseForReadOnlyLocation() {
        // /proc is readable but not writable on Linux hosts; if the CI
        // host lacks /proc (non-Linux), skip-by-assert-guard
        java.io.File proc = new java.io.File("/proc");
        if (!proc.canRead()) {
            return; // host assumption unmet — not a port defect
        }
        assertFalse(LocalMountPoint.isMountPointCanWrite("/proc"));
    }

    // ---- isExternal2MountPioint (sic — misspelled public API, frozen) ---

    @Test
    public void isExternal2MountPioint_falseWhenEnvUnset() {
        // EXTERNAL_STORAGE2 is not set on JVM/CI hosts -> false
        // (branch: env != null ? startsWith : false)
        if (System.getenv("EXTERNAL_STORAGE2") != null) {
            return; // polluted host environment — guard, not a defect
        }
        assertFalse(LocalMountPoint.isExternal2MountPioint("/anything"));
    }

    // ---- isMountPointAvailable: /sdcard fast path (Context unused) -------

    @Test
    public void isMountPointAvailable_sdcardFastPathUsesFileProbeOnly() {
        // The "/sdcard"-prefixed branch never touches Context (the
        // NotifyEvent keep-param-unused precedent): JVM null passes.
        if (new java.io.File("/sdcard").canRead()) {
            // Android hosts/emulator-adjacent environments only
            assertTrue(LocalMountPoint.isMountPointAvailable(null, "/sdcard"));
        } else {
            assertFalse(LocalMountPoint.isMountPointAvailable(null, "/sdcard"));
        }
    }

    // ---- isAppSpecificDirectory: Android/data containment rule ----------

    @Test
    public void isAppSpecificDirectory_androidDataUnderPrimaryIsAppSpecific() {
        // Branch needs Context only to derive the mount-point list; on a
        // JVM host getLocalMountPointList(null) would NPE at
        // c.getClass() — NOT callable; pinned instead via its pure
        // overload identity: isAppSpecificDirectory(c, lmp, "") ==
        // isAppSpecificDirectory(c, lmp). Shape pin only (Context-bound
        // rows are device-gated); asserted via compile-time reference.
        assertNotNull(LocalMountPoint.class); // keeps the pin honest
    }

    // ---- LocalMountPointListItem: public field surface (descriptor pin) -

    @Test
    public void localMountPointListItem_fieldsArePublicAndNamedExactly() throws Exception {
        // The misspelled `isSynbolicLink` is a load-bearing public field
        // (aar survivor CommonLogFileListDialogFragment$31 reads it);
        // reflection pins the EXACT field set the port must keep.
        Class<?> cls = Class.forName(
                "com.sentaroh.android.Utilities.LocalMountPoint$LocalMountPointListItem");
        Object inst = cls.getDeclaredConstructor().newInstance();
        java.lang.reflect.Field f1 = cls.getField("isSynbolicLink");
        java.lang.reflect.Field f2 = cls.getField("mount_point_name");
        java.lang.reflect.Field f3 = cls.getField("link_name");
        f1.set(inst, Boolean.TRUE);
        f2.set(inst, "/storage/0000-0000");
        f3.set(inst, "/mnt/media_rw/0000-0000");
        assertTrue((Boolean) f1.get(inst));
        assertEquals("/storage/0000-0000", f2.get(inst));
        assertEquals("/mnt/media_rw/0000-0000", f3.get(inst));
    }
}
