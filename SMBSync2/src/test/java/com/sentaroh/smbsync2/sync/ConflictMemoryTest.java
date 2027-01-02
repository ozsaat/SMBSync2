package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.FileLastModifiedTimeEntry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;

import static com.sentaroh.smbsync2.sync.FileLastModifiedTime.Presence.*;
import static org.junit.Assert.*;

public class ConflictMemoryTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test public void unavailableParentAndOtherVolumesAreNotProofOfAbsence() throws Exception {
        File root = folder.newFolder("primary");
        File present = new File(root, "photo (1).jpg");
        assertTrue(present.createNewFile());
        FileLastModifiedTime.PrimaryFiles files = new FileLastModifiedTime.PrimaryFiles(root.getPath());
        assertEquals(PRESENT, files.presence(present.getPath()));
        assertEquals(ABSENT, files.presence(new File(root, "gone (1)").getPath()));
        assertEquals(UNKNOWN, files.presence(new File(root, "offline/photo (1)").getPath()));
        assertEquals(UNKNOWN, files.presence(folder.newFolder("primary2") + "/photo (1)"));
        assertEquals(UNKNOWN, files.presence("smb://192.168.0.2/share/photo (1)"));
        assertEquals(UNKNOWN, files.presence("DCIM/photo (1)"));
    }

    @Test public void caseNeighboursRemainDistinctAfterReloadAndDeletion() {
        String first = "DCIM/a (1)", second = "dcim/A (1)";
        ArrayList<FileLastModifiedTimeEntry> current = new ArrayList<>(), pending = new ArrayList<>();
        FileLastModifiedTime.addLastModifiedItem(current, pending, first, 1, 2);
        FileLastModifiedTime.addLastModifiedItem(current, pending, second, 3, 4);
        String dir = folder.getRoot().getPath();
        assertTrue(FileLastModifiedTime.saveLastModifiedList(dir, current, pending));
        FileLastModifiedTime.loadLastModifiedList(dir, current, pending, null);
        assertTrue(FileLastModifiedTime.matchesSlot(current, pending, first, 1));
        assertTrue(FileLastModifiedTime.matchesSlot(current, pending, second, 3));
        assertTrue(FileLastModifiedTime.deleteLastModifiedItem(current, pending, second));
        assertTrue(FileLastModifiedTime.matchesSlot(current, pending, first, 1));
        assertFalse(FileLastModifiedTime.deleteLastModifiedItem(current, pending, second));
    }

    @Test public void exhaustedCarryOverBudgetNeverEvictsAnArbitraryMirrorGuard() {
        String dir = folder.getRoot().getPath();
        ArrayList<FileLastModifiedTimeEntry> current = new ArrayList<>(), pending = new ArrayList<>();
        current.add(new FileLastModifiedTimeEntry("z (1)", 1, 2, false));
        assertTrue(FileLastModifiedTime.saveLastModifiedList(dir, current, pending));
        for (int i = 0; i < FileLastModifiedTime.MAX_UNKNOWN; i++)
            pending.add(new FileLastModifiedTimeEntry("offline/" + i, 3, 4, false));
        assertFalse(FileLastModifiedTime.saveLastModifiedList(dir, current, pending));
        FileLastModifiedTime.loadLastModifiedList(dir, current, pending, null);
        assertEquals(1, current.size());
        assertTrue(FileLastModifiedTime.matchesSlot(current, pending, "z (1)", 1));
    }
}
