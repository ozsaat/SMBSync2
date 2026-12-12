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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * phase29-review oracle (test-lens should-fix): the codec-table
 * locale-growth rule existed as PROSE ONLY — nothing bound
 * {@link LanguagePreferenceCodec#LEGACY_INDEX_TO_CODE} to the six res
 * resource arrays it must grow with, nor to res/xml/locales_config.xml
 * (the system per-app language picker's source). A code grown in the
 * res arrays but missing from the codec table is SILENTLY DROPPED on
 * read (degrades to system default) and never back-synced from the OS
 * store (isLanguageCodeValue gates that sync) — user-visible data loss
 * with no build failure anywhere in the battery. This oracle makes the
 * growth rule mechanical.
 *
 * JVM-HOST ASSUMPTION (LocalMountPoint-oracle precedent, documented
 * in-file): the test reads the res XML files from the REPO TREE by
 * walking up from the test working directory until src/main/res (module
 * wd) or SMBSync2/src/main/res (repo-root wd) resolves — pure file
 * reads, no Android resources involved, so it runs on the plain-JVM
 * seam.
 *
 * Red-first evidence: three mutants replayed red against this oracle
 * before landing (transcript in the phase29-review commit message):
 * dropping &lt;item&gt;it&lt;/item&gt; from a locale's values array turns the
 * frozen-order row red; removing a &lt;locale&gt; from locales_config.xml
 * turns the picker-membership row red; deleting an entries-array item
 * turns the arity row red.
 */
public class LanguagePreferenceCodecResParityTest {

    /** The six locale resource files that carry the selector arrays. */
    private static final String[][] LOCALE_RESOURCE_FILES = {
            {"values", "en_string_resource.xml"},
            {"values-fr", "fr_string_resource.xml"},
            {"values-it", "it_string_resource.xml"},
            {"values-ja", "ja_string_resource.xml"},
            {"values-ru", "ru_string_resource.xml"},
            {"values-zh", "zh_string_resource.xml"},
    };

    private static final String VALUES_ARRAY_NAME =
            "settings_screen_theme_language_list_values";
    private static final String ENTRIES_ARRAY_NAME =
            "settings_screen_theme_language_list_entries";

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
    public void allSixValuesArrays_equalCodecTableInFrozenOrder() throws Exception {
        List<String> expected =
                Arrays.asList(LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE);
        for (String[] locale_file : LOCALE_RESOURCE_FILES) {
            List<String> items = readStringArrayItems(locale_file[0], locale_file[1],
                    VALUES_ARRAY_NAME);
            assertEquals("a new locale MUST grow the codec table AND all six res"
                    + " values arrays together, in frozen order (0,en,fr,ja,ru,zh,it)"
                    + " — drifted: " + locale_file[0] + "/" + locale_file[1],
                    expected, items);
        }
    }

    @Test
    public void allSixEntriesArrays_carryOneLabelPerCodecTableSlot() throws Exception {
        // The entries are per-locale DISPLAY labels (translatable); only
        // their COUNT is contractual — the ListPreference pairs entries[i]
        // with values[i], so a short/long entries array misaligns the
        // selector (or AIOOBs the legacy index consumers).
        for (String[] locale_file : LOCALE_RESOURCE_FILES) {
            List<String> items = readStringArrayItems(locale_file[0], locale_file[1],
                    ENTRIES_ARRAY_NAME);
            assertEquals("entries/values arity drift in "
                    + locale_file[0] + "/" + locale_file[1],
                    LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE.length, items.size());
        }
    }

    @Test
    public void localesConfig_carriesExactlyTheCodecTableCodes() throws Exception {
        Set<String> expected = new LinkedHashSet<>();
        for (int i = 1; i < LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE.length; i++) {
            expected.add(LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[i]);
        }
        Path config = RES_ROOT.resolve("xml").resolve("locales_config.xml");
        assertTrue("res/xml/locales_config.xml missing at " + config,
                Files.isRegularFile(config));
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(config.toFile());
        NodeList locales = doc.getElementsByTagName("locale");
        Set<String> found = new LinkedHashSet<>();
        for (int i = 0; i < locales.getLength(); i++) {
            found.add(((Element) locales.item(i)).getAttribute("android:name"));
        }
        assertEquals("res/xml/locales_config.xml (the system per-app language picker"
                + " source) must carry EXACTLY the codec-table codes — grow it with"
                + " the table and all six res arrays together",
                expected, found);
    }

    private static List<String> readStringArrayItems(String res_dir, String file_name,
            String array_name) throws Exception {
        Path res_file = RES_ROOT.resolve(res_dir).resolve(file_name);
        assertTrue("resource file missing: " + res_file, Files.isRegularFile(res_file));
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(res_file.toFile());
        NodeList arrays = doc.getElementsByTagName("string-array");
        Element target = null;
        for (int i = 0; i < arrays.getLength(); i++) {
            Element candidate = (Element) arrays.item(i);
            if (array_name.equals(candidate.getAttribute("name"))) {
                target = candidate;
                break;
            }
        }
        assertNotNull("string-array '" + array_name + "' not found in " + res_file,
                target);
        NodeList items = target.getElementsByTagName("item");
        List<String> values = new ArrayList<>();
        for (int i = 0; i < items.getLength(); i++) {
            values.add(((Element) items.item(i)).getTextContent().trim());
        }
        return values;
    }
}
