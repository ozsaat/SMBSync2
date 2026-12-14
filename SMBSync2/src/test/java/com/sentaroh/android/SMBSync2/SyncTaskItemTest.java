package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

/**
 * phase07 first-suite member: SyncTaskItem serialisation round-trip on
 * the pure-Java seam (roadmap Phase-2 target). The class implements
 * Serializable and is persisted by the app's task-store machinery;
 * this suite pins that the default-fields + ArrayList<String> filters
 * state survives a serialize/deserialize cycle unmutated, and that
 * clone() produces an equal-but-independent item.
 */
public class SyncTaskItemTest {

    private static SyncTaskItem buildSample() {
        SyncTaskItem sti = new SyncTaskItem();
        sti.setSyncTaskName("photos-backup");
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        sti.setMasterDirectoryName("/storage/emulated/0/Pictures");
        sti.setTargetDirectoryName("//nas/photo");
        sti.setSyncOptionRetryCount("3");
        return sti;
    }

    @Test
    public void serialisationRoundTrip_preservesFieldsAndFilters() throws Exception {
        SyncTaskItem original = buildSample();
        original.getFileFilter().add("*.jpg");
        original.getFileFilter().add("*.mp4");
        original.getDirFilter().add("2019");

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(original);
        oos.close();

        ObjectInputStream ois = new ObjectInputStream(
                new ByteArrayInputStream(bos.toByteArray()));
        SyncTaskItem restored = (SyncTaskItem) ois.readObject();
        ois.close();

        assertEquals(original.getSyncTaskName(), restored.getSyncTaskName());
        assertEquals(original.getSyncTaskType(), restored.getSyncTaskType());
        assertEquals(original.getMasterDirectoryName(), restored.getMasterDirectoryName());
        assertEquals(original.getTargetDirectoryName(), restored.getTargetDirectoryName());
        assertEquals(original.getSyncOptionRetryCount(), restored.getSyncOptionRetryCount());
        assertEquals(2, restored.getFileFilter().size());
        assertEquals("*.jpg", restored.getFileFilter().get(0));
        assertEquals("*.mp4", restored.getFileFilter().get(1));
        assertEquals(1, restored.getDirFilter().size());
        assertEquals("2019", restored.getDirFilter().get(0));
    }

    @Test
    public void clone_isEqualButIndependent() {
        SyncTaskItem original = buildSample();
        original.getFileFilter().add("*.doc");
        SyncTaskItem copy = original.clone();
        assertEquals(original.getSyncTaskName(), copy.getSyncTaskName());
        assertEquals(original.getMasterDirectoryName(), copy.getMasterDirectoryName());
        copy.setSyncTaskName("renamed");
        copy.getFileFilter().clear();
        assertEquals("clone must not alias the original's name", "photos-backup", original.getSyncTaskName());
        assertEquals("clone must not alias the original's filter list", 1, original.getFileFilter().size());
    }

    @Test
    public void defaults_areUpstreamValues() {
        SyncTaskItem fresh = new SyncTaskItem();
        assertEquals("", fresh.getSyncTaskName());
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_COPY, fresh.getSyncTaskType());
        assertEquals("", fresh.getMasterDirectoryName());
        assertTrue(fresh.isSyncTaskAuto());
    }

    @Test
    public void conflictPolicy_defaultAndRoundTrip() throws Exception {
        // phase34: fresh task = "OW" (absence-of-field default; existing
        // tasks stay byte-identical to 3.3.0 semantics); all three
        // domain values survive the clone/serialisation deep copy.
        SyncTaskItem fresh = new SyncTaskItem();
        assertEquals(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE,
                fresh.getSyncOptionConflictPolicy());
        for (String v : SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_LIST) {
            SyncTaskItem sti = new SyncTaskItem();
            sti.setSyncOptionConflictPolicy(v);
            SyncTaskItem c = sti.clone();
            assertEquals(v, c.getSyncOptionConflictPolicy());
        }
    }
}
