package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;

import org.junit.Assume;
import org.junit.Test;

/**
 * phase22 behaviour-freeze oracle for ShellCommandUtil
 * (com.sentaroh.android.Utilities — aar-binary until this phase
 * ports it to source). Written RED-FIRST against classpath-shadowing
 * mutants; transcript + XML retained under .verify/phase22/red-first/;
 * tracked copy in the notes.
 *
 * Pure java.lang.Process plumbing — REAL subprocesses run on the JVM
 * (no android.jar surface touched). Pins the exact output-accumulation
 * shapes the callers rely on (messages embed the captured text):
 *
 * Bytecode-recovered facts (census notes/phase22-census.md):
 * - executeShellCommand concatenates stdout THEN stderr, each line
 *   suffixed "\n" (trailing newline included, never trimmed);
 * - executeShellCommand does NOT close std_err and does NOT call
 *   p.destroy() (executeShellCommandWithSu DOES close cmd_in/std_out/
 *   std_err and DOES destroy) — frozen asymmetry, ported verbatim;
 * - isSuperUserAvailable: "su" + "id\n" + "exit\n" script, result =
 *   out_msg non-empty; on IOException/Interrupted -> false.
 *
 * Host guard: the su-probing pins are SKIPPED (Assume) on machines
 * where /usr/bin/su exists and the test JVM lacks root — the desktop
 * hosts' `su` prompts/fails differently from Android's. The
 * executeShellCommand family (plain Runtime.exec) is unconditional.
 */
public class ShellCommandUtilTest {

    @Test
    public void executeShellCommandCapturesStdoutWithTrailingNewline()
            throws Exception {
        String out = ShellCommandUtil.executeShellCommand("echo hi");
        assertEquals("hi\n", out);
    }

    @Test
    public void executeShellCommandKeepsLineSuffixOnSingleLineOutput()
            throws Exception {
        // the aar's exec(String) tokenizes on whitespace with NO
        // shell interpretation — multi-line producers must be single
        // commands or executable scripts. `uname` is the portable
        // single-line producer: one line, trailing newline kept.
        String out = ShellCommandUtil.executeShellCommand("uname");
        assertTrue(out != null);
        assertTrue("line suffix keeps the trailing \\n: " + out,
                out.endsWith("\n"));
        assertTrue("non-empty kernel name expected", out.trim().length() > 0);
    }

    @Test
    public void executeShellCommandJoinsMultiLineStdoutVerbatim()
            throws Exception {
        // exec(String) tokenizes on whitespace (no shell) — a multi-
        // line producer must be a single executable token: a
        // shebang script in a temp dir (test-review finding: the
        // old `uname`-only pin overstated "multi-line").
        File dir = java.nio.file.Files.createTempDirectory(
                "smbsync2-shelltest2").toFile();
        File script = new File(dir, "multi-line.sh");
        java.nio.file.Files.write(script.toPath(),
                "#!/bin/sh\nprintf 'a\\nb\\n'\n".getBytes(
                        java.nio.charset.StandardCharsets.US_ASCII));
        script.setExecutable(true);
        try {
            String out = ShellCommandUtil
                    .executeShellCommand(script.getAbsolutePath());
            assertEquals("a\nb\n", out);
        } finally {
            script.delete();
            dir.delete();
        }
    }

    @Test
    public void executeShellCommandCapturesStderrToo() throws Exception {
        // exec(String) tokenizes on whitespace (no shell) — a single
        // token that writes BOTH streams: `true` writes neither.
        // POSIX single-token candidate writing stderr only: none
        // portable... but the JVM forks `uname` with no stderr, so
        // pin the append-order via an executable script file instead
        // (File + shebang = still ONE token to exec()).
        File dir = java.nio.file.Files.createTempDirectory(
                "smbsync2-shelltest").toFile();
        File script = new File(dir, "both-streams.sh");
        java.nio.file.Files.write(script.toPath(),
                "#!/bin/sh\necho out\necho err 1>&2\n".getBytes(
                        java.nio.charset.StandardCharsets.US_ASCII));
        script.setExecutable(true);
        try {
            String out = ShellCommandUtil
                    .executeShellCommand(script.getAbsolutePath());
            // FROZEN: stdout accumulated first, THEN stderr, both
            // line-terminated
            assertEquals("out\nerr\n", out);
        } finally {
            script.delete();
            dir.delete();
        }
    }

    @Test
    public void executeShellCommandEmptyOutputIsEmptyString()
            throws Exception {
        String out = ShellCommandUtil.executeShellCommand("true");
        assertTrue(out != null);
        assertEquals("", out);
    }

    @Test
    public void executeShellCommandWithSuFailsCleanlyWithoutRoot()
            throws Exception {
        // Desktop CI hosts have no Android-style `su` on the app's
        // PATH that answers `id` — the aar contract returns/throws
        // rather than hanging. Guard: only meaningful when su is
        // ABSENT; a desktop /usr/bin/su would prompt (interactive),
        // so skip when any su binary is resolvable. Probe list:
        // PATH lookup cannot use `command -v` (a shell BUILTIN —
        // Runtime.exec needs a binary) — walk the PATH for an `su`
        // executable instead (test-review finding: the old probe
        // threw IOException on exactly the su-less hosts it guarded).
        Assume.assumeTrue("host has an su on PATH — cannot pin the"
                + " no-root branch deterministically",
                new File("/usr/bin/su").exists() == false
                        && whichSu() == null);

        // The aar method THROWS IOException out of Runtime.exec("su")
        // when the binary is absent — that IS the frozen contract on
        // the no-root path (exception propagates; callers catch).
        boolean threw = false;
        try {
            ShellCommandUtil.executeShellCommandWithSu("id");
        } catch (IOException expected) {
            threw = true;
        }
        assertTrue("IOException expected without su", threw);
    }

    @Test
    public void isSuperUserAvailableIsFalseWithoutSu() throws Exception {
        Assume.assumeTrue("host has an su on PATH — cannot pin the"
                + " no-root branch deterministically",
                new File("/usr/bin/su").exists() == false
                        && whichSu() == null);
        assertFalse(ShellCommandUtil.isSuperUserAvailable());
    }

    // PATH walk for a resolvable `su` executable — Runtime.exec-safe
    // (no shell builtins), catches the /usr/local/su-style installs
    // the hardcoded /usr/bin check misses.
    private static String whichSu() {
        String path = System.getenv("PATH");
        if (path == null) {
            return "/usr/bin/su";
        }
        for (String dir : path.split(":")) {
            File f = new File(dir, "su");
            if (f.exists() && f.canExecute()) {
                return f.getPath();
            }
        }
        return null;
    }
}
