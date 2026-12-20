package com.sentaroh.smbsync2.sync;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * phase51 source-audit witness: app sources carry no outbound share
 * intents, e-mail hand-off or external browser launch, and the bundled
 * help/privacy documents carry no clickable external links.
 */
public class LocalOnlySourceAuditTest {

    private static final String[] FORBIDDEN_SOURCE_TOKENS = {
            "ACTION_SEND",
            "android.intent.action.SEND",
            "EXTRA_EMAIL",
            "android.intent.extra.EMAIL",
            "mailto:",
            "gm.developer.fhoshino@gmail.com",
            "Intent.ACTION_VIEW",
            "android.intent.action.VIEW",
            "ACTION_VIEW",
            "ACTION_WEB_SEARCH",
            "android.intent.action.WEB_SEARCH",
            "ACTION_SENDTO",
            "android.intent.action.SENDTO",
            "EXTRA_STREAM",
            "android.intent.extra.STREAM",
            "ShareCompat",
            "ACTION_CHOOSER",
            "createChooser(",
            "http://",
            "https://"
    };

    @Test
    public void appSourcesHaveNoOutboundShareOrExternalViewerLaunch() throws IOException {
        Path javaRoot = Paths.get("src/main/java");
        assertTrue("missing " + javaRoot, Files.isDirectory(javaRoot));
        List<String> findings = new ArrayList<>();
        try (Stream<Path> files = Files.walk(javaRoot)) {
            files.filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.toString();
                        return n.endsWith(".java") || n.endsWith(".kt");
                    })
                    .forEach(p -> scanSource(p, findings));
        }
        assertTrue("forbidden outbound tokens: " + findings, findings.isEmpty());
    }

    @Test
    public void helpAssetsHaveNoClickableExternalLinks() throws IOException {
        Path assets = Paths.get("src/main/assets");
        assertTrue("missing " + assets, Files.isDirectory(assets));
        List<String> findings = new ArrayList<>();
        try (Stream<Path> files = Files.walk(assets)) {
            files.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".md"))
                    .forEach(p -> {
                        try {
                            String s = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                            if (!p.getFileName().toString().equals("SMBSync2_OSS_Notice.md")
                                    && (s.contains("http://") || s.contains("https://"))) {
                                findings.add(assets.relativize(p) + ": external URL");
                            }
                            if (s.contains("Send to Developer") || s.contains("Send logs to developers")) {
                                findings.add(assets.relativize(p) + ": send-to-developer copy");
                            }
                        } catch (IOException e) {
                            findings.add(p + ": " + e.getMessage());
                        }
                    });
        }
        assertTrue("external asset links/copy: " + findings, findings.isEmpty());
    }

    @Test
    public void resourcesHaveNoOutboundIntentTokens() throws IOException {
        Path res = Paths.get("src/main/res");
        assertTrue("missing " + res, Files.isDirectory(res));
        List<String> findings = new ArrayList<>();
        String[] tokens = {"ACTION_SEND", "ACTION_VIEW", "ACTION_WEB_SEARCH",
                "android.intent.action.SEND", "android.intent.action.VIEW", "mailto:", "EXTRA_EMAIL"};
        try (Stream<Path> files = Files.walk(res)) {
            files.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".xml"))
                    .forEach(p -> {
                        try {
                            String s = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                            for (String token : tokens) {
                                if (s.contains(token)) findings.add(res.relativize(p) + ": " + token);
                            }
                        } catch (IOException e) {
                            findings.add(p + ": " + e.getMessage());
                        }
                    });
        }
        assertTrue("forbidden resource tokens: " + findings, findings.isEmpty());
    }

    private static void scanSource(Path path, List<String> findings) {
        try {
            String raw = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            String code = stripComments(raw);
            for (String token : FORBIDDEN_SOURCE_TOKENS) {
                if (code.contains(token)) {
                    findings.add(path + ": " + token);
                }
            }
        } catch (IOException e) {
            findings.add(path + ": " + e.getMessage());
        }
    }

    private static String stripComments(String src) {
        StringBuilder out = new StringBuilder(src.length());
        int i = 0;
        int n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                i += 2;
                while (i < n && src.charAt(i) != '\n') i++;
                continue;
            }
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < n && !(src.charAt(i) == '*' && src.charAt(i + 1) == '/')) i++;
                if (i + 1 < n) i += 2;
                continue;
            }
            if (c == '"') {
                if (i + 2 < n && src.charAt(i + 1) == '"' && src.charAt(i + 2) == '"') {
                    out.append("\"\"\"");
                    i += 3;
                    while (i < n) {
                        if (i + 2 < n && src.charAt(i) == '"' && src.charAt(i + 1) == '"'
                                && src.charAt(i + 2) == '"') {
                            out.append("\"\"\"");
                            i += 3;
                            break;
                        }
                        if (src.charAt(i) == '\\' && i + 1 < n) {
                            out.append(src.charAt(i)).append(src.charAt(i + 1));
                            i += 2;
                            continue;
                        }
                        out.append(src.charAt(i++));
                    }
                    continue;
                }
                out.append('"');
                i++;
                while (i < n) {
                    char d = src.charAt(i);
                    out.append(d);
                    i++;
                    if (d == '\\' && i < n) {
                        out.append(src.charAt(i++));
                        continue;
                    }
                    if (d == '"') break;
                }
                continue;
            }
            if (c == '\'') {
                out.append(c);
                i++;
                while (i < n) {
                    char d = src.charAt(i);
                    out.append(d);
                    i++;
                    if (d == '\\' && i < n) {
                        out.append(src.charAt(i++));
                        continue;
                    }
                    if (d == '\'') break;
                }
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}
