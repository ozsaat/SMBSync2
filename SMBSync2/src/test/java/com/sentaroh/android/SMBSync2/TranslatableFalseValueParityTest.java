/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * phase30-review oracle (test-lens should-fix): the IT-typo quirk
 * class — a locale file carrying a KEY-PACKING string whose VALUE (the
 * literal the app reads back as a SharedPreferences key) drifted from
 * the other locales — was fixed by hand in phase30
 * (values-it/it_string_resource.xml carried
 * `..._use_app_startsu` while every other locale carried
 * `..._use_app_startup`, flipping the app-password startup gate on
 * language switches). The strings gate checks NAME parity, placeholders
 * and asset pointers, but NOTHING binds the VALUES of key-packing
 * `translatable="false"` strings across locales — a future locale edit
 * could silently reintroduce the quirk class with every gate green.
 *
 * This oracle freezes it mechanically: every `translatable="false"`
 * string in the 6 locale files (plus the EN base) must carry a value
 * BYTE-IDENTICAL to the EN definition. `translatable="false"` marks
 * exactly the strings whose values are code-adjacent (key literals,
 * format templates pinned per upstream) — the quirk lived inside that
 * class. JVM-host assumption follows the LanguagePreferenceCodecResParityTest
 * precedent: the res tree is located by walking up from the working dir.
 * Scope note: string-array carriers of translatable="false" (the
 * 37th, settings_screen_theme_language_list_values) are deliberately
 * NOT read here — getElementsByTagName("string") misses them — their
 * values are frozen by LanguagePreferenceCodecResParityTest instead.
 */
public class TranslatableFalseValueParityTest {

    private static final String[][] LOCALE_FILES = {
        { "values", "en_string_resource.xml" },
        { "values-fr", "fr_string_resource.xml" },
        { "values-it", "it_string_resource.xml" },
        { "values-ja", "ja_string_resource.xml" },
        { "values-ru", "ru_string_resource.xml" },
        { "values-zh", "zh_string_resource.xml" },
    };

    private static Path RES_ROOT;

    @BeforeClass
    public static void locateResTreeFromWorkingDirectory() {
        Path cwd = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            Path from_module = dir.resolve("src/main/res");
            if (Files.isDirectory(from_module)) {
                RES_ROOT = from_module;
                return;
            }
            Path from_repo_root = dir.resolve("SMBSync2/src/main/res");
            if (Files.isDirectory(from_repo_root)) {
                RES_ROOT = from_repo_root;
                return;
            }
        }
        throw new AssertionError("src/main/res not found walking up from " + cwd
                + " — JVM-host assumption broken (test expects to run inside the repo tree)");
    }

    @Test
    public void translatableFalseValues_areIdenticalInEveryLocale() throws Exception {
        java.util.Map<String, String> en_values = readTranslatableFalseValues(
                RES_ROOT.resolve("values").resolve("en_string_resource.xml"));
        assertFalse("EN base must define translatable=\"false\" strings "
                + "(a mass flag-strip would hollow the value-parity loop below "
                + "into a vacuous pass)", en_values.isEmpty());
        // sanity: the quirk-class string itself is in the frozen set
        assertEquals("settings_security_application_password_use_app_startup",
                en_values.get("settings_security_application_password_use_app_startup"));

        for (String[] lc : LOCALE_FILES) {
            if (lc[0].equals("values")) continue; // EN is the reference
            Path file = RES_ROOT.resolve(lc[0]).resolve(lc[1]);
            java.util.Map<String, String> lc_values = readTranslatableFalseValues(file);
            for (java.util.Map.Entry<String, String> e : en_values.entrySet()) {
                String lc_val = lc_values.get(e.getKey());
                assertEquals("translatable=\"false\" value drifted in " + lc[0]
                        + " for name=" + e.getKey()
                        + " (the IT-typo quirk class: a key-packing string whose"
                        + " value must be locale-independent)",
                        e.getValue(), lc_val);
            }
        }
    }

    private static java.util.Map<String, String> readTranslatableFalseValues(Path file)
            throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(file.toFile());
        NodeList strings = doc.getElementsByTagName("string");
        java.util.Map<String, String> out = new java.util.TreeMap<String, String>();
        for (int i = 0; i < strings.getLength(); i++) {
            Element el = (Element) strings.item(i);
            if (!"false".equals(el.getAttribute("translatable"))) continue;
            out.put(el.getAttribute("name"), el.getTextContent());
        }
        return out;
    }
}
