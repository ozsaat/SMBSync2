package com.sentaroh.android.Utilities;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Source port of the Utilities-1.0.19 aar's ShellCommandUtil (phase22
 * Stage F stray cluster). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at .opencode/plans/v2/notes/phase22-census.md).
 *
 * Upstream quirks FROZEN verbatim:
 * - executeShellCommand closes std_out but NOT std_err, and never
 *   calls p.destroy(); executeShellCommandWithSu DOES close cmd_in,
 *   std_out, std_err and DOES destroy — the asymmetry is the shipped
 *   shape, not a bug to fix here;
 * - output accumulation suffixes every line with "\n" (trailing
 *   newline included, never trimmed — callers embed the text);
 * - executeShellCommandWithSu accumulates stdout then stderr into the
 *   SAME buffer, after the su-script write/close sequence;
 * - isSuperUserAvailable zeroes the Process handle AFTER destroy and
 *   swallows IOException/InterruptedException to false.
 */
public class ShellCommandUtil {
    public ShellCommandUtil() {
    }

    public static boolean isSuperUserAvailable() {
        Process p = null;
        String out_msg = "";
        boolean result = false;
        try {
            p = Runtime.getRuntime().exec("su");
            DataOutputStream cmd_in = new DataOutputStream(p.getOutputStream());
            cmd_in.writeBytes("id\n");
            cmd_in.flush();
            cmd_in.writeBytes("exit\n");
            cmd_in.flush();
            BufferedReader std_out = new BufferedReader(new InputStreamReader(p.getInputStream()));
            BufferedReader std_err = new BufferedReader(new InputStreamReader(p.getErrorStream()));
            String line;
            while ((line = std_out.readLine()) != null) {
                out_msg = out_msg + line + "\n";
            }
            cmd_in.close();
            std_out.close();
            std_err.close();
            p.waitFor();
            p.destroy();
            p = null;
            result = !out_msg.equals("");
        } catch (IOException e) {
            if (p != null) {
                p.destroy();
            }
            e.printStackTrace();
        } catch (InterruptedException e) {
            if (p != null) {
                p.destroy();
            }
            e.printStackTrace();
        }
        return result;
    }

    public static String executeShellCommandWithSu(String cmd) throws IOException, InterruptedException {
        String result = null;
        Process p = Runtime.getRuntime().exec("su");
        DataOutputStream cmd_in = new DataOutputStream(p.getOutputStream());
        cmd_in.writeBytes(cmd + "\n");
        cmd_in.flush();
        cmd_in.close();
        BufferedReader std_out = new BufferedReader(new InputStreamReader(p.getInputStream()));
        BufferedReader std_err = new BufferedReader(new InputStreamReader(p.getErrorStream()));
        String line = "";
        String out_msg = "";
        while ((line = std_out.readLine()) != null) {
            out_msg = out_msg + line + "\n";
        }
        while ((line = std_err.readLine()) != null) {
            out_msg = out_msg + line + "\n";
        }
        std_out.close();
        std_err.close();
        p.waitFor();
        p.destroy();
        p = null;
        result = out_msg;
        return result;
    }

    public static String executeShellCommand(String cmd) throws IOException, InterruptedException {
        String line;
        String result = null;
        Process p = Runtime.getRuntime().exec(cmd);
        BufferedReader std_out = new BufferedReader(new InputStreamReader(p.getInputStream()));
        BufferedReader std_err = new BufferedReader(new InputStreamReader(p.getErrorStream()));
        String out_msg = "";
        while ((line = std_out.readLine()) != null) {
            out_msg = out_msg + line + "\n";
        }
        while ((line = std_err.readLine()) != null) {
            out_msg = out_msg + line + "\n";
        }
        std_out.close();
        p.waitFor();
        p = null;
        result = out_msg;
        return result;
    }
}
