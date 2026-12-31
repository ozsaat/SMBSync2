package com.sentaroh.smbsync2.sync;

import static org.junit.Assert.*;

import com.sentaroh.android.SMBSync2.GlobalParameters;
import com.sentaroh.android.SMBSync2.SyncTaskItem;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StorageBoundaryTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void singleRemoteChildOrDirectoryOnly() {
        StorageBoundary.child("日本語/");
        StorageBoundary.child("Résumé 100%.txt");
        for (String bad : Arrays.asList("", ".", "../", "a/b", "/b", "a\\b", "a//", "a:stream",
                "%2e%2e", "a%2Fb", "a#b", "b?", "a.", "x ")) {
            assertThrows(bad, StorageBoundary.Invalid.class, () -> StorageBoundary.child(bad));
        }
    }

    @Test public void exactDocumentTreeAndVolume() {
        String root = "/storage/AAAA-1111";
        assertEquals("folder", StorageBoundary.safRelative("/storage/sdcard1",
                "/storage/sdcard1/folder", "AAAA-1111:", "AAAA-1111:", 21));
        assertEquals("写真/a", StorageBoundary.safRelative(root, root + "/写真/a", "AAAA-1111:", "AAAA-1111:", 29));
        assertThrows(StorageBoundary.Invalid.class,
                () -> StorageBoundary.safRelative(root, root, "BBBB-2222:", "BBBB-2222:", 29));
        assertEquals("", StorageBoundary.safRelative(root, root, "AAAA-1111:", "AAAA-1111:", 29));
        for (String path : Arrays.asList(root + "x/file", root + "/../other", "/storage/BBBB-2222/a")) {
            assertThrows(StorageBoundary.Invalid.class,
                    () -> StorageBoundary.safRelative(root, path, "AAAA-1111:", "AAAA-1111:", 29));
        }
        assertThrows(StorageBoundary.Invalid.class,
                () -> StorageBoundary.safRelative(root, root, "BBBB-2222:", "AAAA-1111:", 29));
        assertThrows(StorageBoundary.Invalid.class,
                () -> StorageBoundary.safRelative(root, root, "AAAA-1111:", "AAAA-1111:sub", 29));
    }

    @Test public void aliasesAndExpandedOverlapsFailBeforeWrite() throws Exception {
        File volume = temp.newFolder("volume");
        File source = new File(volume, "2025");
        assertTrue(source.mkdir());
        File outside = temp.newFolder("outside");
        File sentinel = new File(outside, "sentinel");
        Files.write(sentinel.toPath(), new byte[]{7});
        Files.createSymbolicLink(new File(volume, "alias").toPath(), outside.toPath());
        String expanded = SyncThread.replaceKeywordValue(new GlobalParameters(), "/%YEAR%", 1740000000000L);
        assertEquals("/2025", expanded);
        StorageBoundary.pair(source.getPath(), volume + "/2025-sibling");
        StorageBoundary.pair(volume.getPath(), outside.getPath());
        for (String target : Arrays.asList(volume + expanded, volume + "/2025/more", volume.getPath(),
                volume + "/alias/sentinel", volume + "/safe/../outside")) {
            assertThrows(StorageBoundary.Invalid.class, () -> {
                StorageBoundary.pair(source.getPath(), target);
                Files.write(new File(target).toPath(), new byte[]{9});
            });
        }
        assertArrayEquals(new byte[]{7}, Files.readAllBytes(sentinel.toPath()));
        assertFalse(new File(source, "more").exists());
    }

    @Test public void smbShareAliasesUseSegments() {
        assertThrows(StorageBoundary.Invalid.class, () -> StorageBoundary.pair(
                "smb://[fd00::1]/share/photos", "smb://[fd00:0:0:0:0:0:0:1]:445/share/photos/new"));
        String source = "smb://host/share/photos/";
        StorageBoundary.pair(source, "smb://host/share/photos2");
        assertThrows(StorageBoundary.Invalid.class, () -> StorageBoundary.pair(source, "smb://HOST:445/SHARE/Photos/New"));
        assertThrows(StorageBoundary.Invalid.class, () -> StorageBoundary.pair(source, "smb://host/share"));
    }

    @Test public void mirrorRequiresAReadableDirectory() throws Exception {
        File volume = temp.newFolder();
        StorageBoundary.mirrorSource(null, volume.getPath());
        for (File bad : new File[]{new File(volume, "missing"), temp.newFile()})
            assertThrows(StorageBoundary.Invalid.class, () -> StorageBoundary.mirrorSource(null, bad.getPath()));
    }

    @Test public void rootAndZipConventions() {
        SyncTaskItem task = new SyncTaskItem("test", false, false);
        task.setMasterDirectoryName("/");
        task.setTargetFolderType("ZIP");
        task.setTargetZipUseExternalSdcard(true);
        task.setTargetZipOutputFileName("/写真/%YEAR%.zip");
        StorageBoundary.preview(task, "/storage/emulated/0");
        for (String value : Arrays.asList("/", "/dir/", "//share/test", "/../x.zip", "x/./out.zip")) {
            task.setTargetZipOutputFileName(value);
            assertThrows(StorageBoundary.Invalid.class, () -> StorageBoundary.preview(task, "/storage/emulated/0"));
        }
    }
}
