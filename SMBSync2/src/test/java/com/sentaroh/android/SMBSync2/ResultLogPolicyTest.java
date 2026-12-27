package com.sentaroh.android.SMBSync2;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;

import static org.junit.Assert.*;

public class ResultLogPolicyTest {
    @Rule public TemporaryFolder tree = new TemporaryFolder();
    private static final String NAME = "result_旅行_📷_2024-02-29_235959.txt";
    private File management, root, outside;
    private ResultLogPolicy policy;

    @Before public void setup() throws Exception {
        management = tree.newFolder("custom 管理");
        root = tree.newFolder(management.getName(), "result_log");
        outside = tree.newFile(NAME);
        Files.write(outside.toPath(), new byte[]{42});
        policy = new ResultLogPolicy(management.getPath());
    }

    private void rejected(String path) {
        assertNull(path, policy.ownedFile(path));
    }

    private SyncHistoryItem row(String path) {
        SyncHistoryItem item = new SyncHistoryItem();
        item.sync_prof = "fixture";
        item.sync_result_file_path = path;
        return item;
    }

    @Test public void consecutiveSavesNeverRetryTrimmedOrStillReferencedLogs() {
        ArrayList<SyncHistoryItem> history = new ArrayList<>();
        for (int i = 0; i < 498; i++) history.add(row(""));
        history.add(row("shared"));
        history.add(row("next"));
        history.add(row("expired"));
        history.add(row("shared"));
        HashSet<String> removed = new HashSet<>();
        removed.add("manual");
        removed.add("shared");
        ResultLogPolicy.afterHistorySaved(history, removed);
        assertEquals(500, history.size());
        assertEquals(2, removed.size());
        assertTrue(removed.contains("manual"));
        assertTrue(removed.contains("expired"));

        removed.clear();
        history.add(0, row("new"));
        ResultLogPolicy.afterHistorySaved(history, removed);
        assertEquals(500, history.size());
        assertEquals(1, removed.size());
        assertTrue(removed.contains("next"));
        removed.clear();
        ResultLogPolicy.afterHistorySaved(history, removed);
        assertTrue(removed.isEmpty());
    }

    @Test public void onlyExistingGeneratedChildrenOfActiveDirectory() throws Exception {
        File file = new File(root, NAME);
        rejected(file.getPath());
        assertTrue(file.createNewFile());
        assertEquals(file, policy.ownedFile(file.getPath()));
        assertNull(new ResultLogPolicy(tree.newFolder("new").getPath()).ownedFile(file.getPath()));
        assertTrue(file.delete());
        rejected(file.getPath());
        assertTrue(file.mkdir());
        rejected(file.getPath());
    }

    @Test public void rejectRawAliasesEvenWhenTheyResolveToAValidChild() throws Exception {
        File child = new File(root, NAME);
        assertTrue(child.createNewFile());
        assertTrue(new File(root, "nested").mkdir());
        for (String part : new String[]{"//", "/./", "/nested/../", "/../result_log/"}) {
            rejected(root + part + NAME);
        }
        rejected(child + "/");
        rejected(NAME);
        rejected("");
        rejected(null);
        rejected(child + "\0");
        assertNull(new ResultLogPolicy("").ownedFile(child.getPath()));
        assertNull(new ResultLogPolicy(management + "/.").ownedFile(child.getPath()));
        assertTrue(child.isFile());
    }

    @Test public void escapesSiblingPrefixAndDescendantsAreNotOwned() throws Exception {
        for (File dir : new File[]{tree.newFolder(management.getName(), "result_log.old"),
                tree.newFolder(management.getName(), "result_log", "nested")}) {
            File file = new File(dir, NAME);
            assertTrue(file.createNewFile());
            rejected(file.getPath());
        }
        rejected(root + "/../../" + NAME);
        rejected(outside.getPath());
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(outside.toPath()));
    }

    @Test public void recheckAtUseAfterLinkSubstitution() throws Exception {
        File child = new File(root, NAME);
        assertTrue(child.createNewFile());
        assertEquals(child, policy.ownedFile(child.getPath()));
        Files.delete(child.toPath());
        Files.createSymbolicLink(child.toPath(), outside.toPath());
        rejected(child.getPath());
        Files.delete(child.toPath());
        File other = new File(root, NAME.replace("旅行", "other"));
        assertTrue(other.createNewFile());
        Files.createSymbolicLink(child.toPath(), other.toPath());
        rejected(child.getPath());
        Files.delete(child.toPath());
        Files.delete(other.toPath());
        Files.delete(root.toPath());
        Files.createSymbolicLink(root.toPath(), tree.getRoot().toPath());
        rejected(child.getPath());
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(outside.toPath()));
        Files.delete(root.toPath());
    }

    @Test public void rejectSymlinkedManagementDirectory() throws Exception {
        File link = new File(tree.getRoot(), "alias");
        Files.createSymbolicLink(link.toPath(), management.toPath());
        assertTrue(new File(root, NAME).createNewFile());
        assertNull(new ResultLogPolicy(link.getPath()).ownedFile(link + "/result_log/" + NAME));
        Files.delete(link.toPath());
    }

    @Test public void platformDataPrefixDoesNotAuthorizeAlternateHistorySpellings() throws Exception {
        // Simulate Android's two spellings of the app's own private data directory.
        File platform = new File(tree.getRoot(), "platform");
        File data = tree.newFolder("data");
        Files.createSymbolicLink(platform.toPath(), data.toPath());
        File logs = tree.newFolder("data", "custom", "result_log");
        File actual = new File(logs, NAME);
        assertTrue(actual.createNewFile());
        ResultLogPolicy active = new ResultLogPolicy(platform + "/custom", platform.getPath());
        assertEquals(actual, active.ownedFile(platform + "/custom/result_log/" + NAME));
        assertNull(active.ownedFile(actual.getPath()));
        File link = new File(data, "redirect");
        Files.createSymbolicLink(link.toPath(), logs.getParentFile().toPath());
        ResultLogPolicy redirected = new ResultLogPolicy(platform + "/redirect", platform.getPath());
        assertNull(redirected.ownedFile(platform + "/redirect/result_log/" + NAME));
        Files.delete(link.toPath());
        Files.delete(platform.toPath());
    }

    @Test public void rejectLookalikesAndImpossibleTimestamps() throws Exception {
        for (String name : new String[]{"history.txt", "result_other.txt", NAME + ".bak",
                NAME.replace("result_", "RESULT_"), NAME.replace("旅行_📷", ""),
                NAME.replace("旅行", "a b"), NAME.replace("旅行", "a\\b"),
                NAME.replace("旅行", "a*b"), NAME.replace("旅行", "a:b"),
                NAME.replace("2024", "2023"), NAME.replace("235959", "240000"),
                NAME.replace("235959", "236000"), NAME.replace("235959", "235960")}) {
            File file = new File(root, name);
            assertTrue(file.createNewFile());
            rejected(file.getPath());
        }
    }

    @Test public void generatorSanitizationAndTruncationStayCompatible() throws Exception {
        String timestamp = "2026-12-27_080910";
        String name = ResultLogPolicy.fileName("a b.c<>:\"/\\|?*", timestamp);
        assertEquals("result_a_b.c__________2026-12-27_080910.txt", name);
        String longName = ResultLogPolicy.fileName("x".repeat(300), timestamp);
        assertEquals(255, longName.length());
        for (String generated : new String[]{name, longName}) {
            File file = new File(root, generated);
            assertTrue(file.createNewFile());
            assertEquals(file, policy.ownedFile(file.getPath()));
        }
    }
}
