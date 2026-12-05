package com.sentaroh.android.Utilities;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;

/**
 * Clean-room port of the Utilities-1.0.19 aar's MiscUtil
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the wildcard
 * filter translator feeding Pattern.compile (17 app sites + the sync
 * engine), the file-size formatter (4 surviving-aar dialog sites +
 * app), and the stacktrace stringifier (16 app sites). Behaviour
 * frozen by the phase14 MiscUtilTest oracle.
 */
public class MiscUtil {

    public MiscUtil() {
    }

    public static final String convertRegExp(String filter) {
        if (filter == null || filter.equals("")) {
            return "";
        }
        String out = "";
        for (int i = 0; i < filter.length(); ++i) {
            String temp = filter.substring(i, i + 1);
            if (temp.equals(";")) {
                if (i + 1 > filter.length()) break;
                out = out + "|";
                continue;
            }
            out = temp.equals("\\") ? out + "\\\\"
                    : (temp.equals("*") ? out + ".*"
                    : (temp.equals(".") ? out + "\\."
                    : (temp.equals("?") ? out + "."
                    : (temp.equals("+") ? out + "\\+"
                    : (temp.equals("{") ? out + "\\{"
                    : (temp.equals("}") ? out + "\\}"
                    : (temp.equals("(") ? out + "\\("
                    : (temp.equals(")") ? out + "\\)"
                    : (temp.equals("[") ? out + "\\["
                    : (temp.equals("]") ? out + "\\]"
                    : (temp.equals("^") ? out + "\\^"
                    : (temp.equals("$") ? out + "\\$"
                    : (temp.equals("[") ? out + "\\["
                    : out + temp)))))))))))));
        }
        return out;
    }

    public static final String convertFileSize(long fs) {
        String tfs;
        if (fs > 0x40000000L) {
            BigDecimal dfs1 = new BigDecimal(fs);
            BigDecimal dfs2 = new BigDecimal(0x40000000);
            BigDecimal dfs3 = new BigDecimal("0.00");
            dfs3 = dfs1.divide(dfs2, 1, 4);
            tfs = dfs3 + " GiB";
        } else if (fs > 0x100000L) {
            BigDecimal dfs1 = new BigDecimal((double) fs * 1.0);
            BigDecimal dfs2 = new BigDecimal(1048576.0);
            BigDecimal dfs3 = new BigDecimal("0.00");
            dfs3 = dfs1.divide(dfs2, 1, 4);
            tfs = dfs3 + " MiB";
        } else if (fs > 1024L) {
            BigDecimal dfs1 = new BigDecimal(fs);
            BigDecimal dfs2 = new BigDecimal(1024);
            BigDecimal dfs3 = new BigDecimal("0.00");
            dfs3 = dfs1.divide(dfs2, 1, 4);
            tfs = dfs3 + " KiB";
        } else {
            tfs = "" + fs + " B";
        }
        return tfs;
    }

    public static final String getStackTraceString(Exception e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        pw.flush();
        pw.close();
        return sw.toString();
    }
}
