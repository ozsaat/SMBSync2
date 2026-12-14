/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to
use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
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

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * phase33a test-lens should-fix oracle: the style→{@code AppUsedTheme}
 * 0/1/2 discriminator table in utilities_res.xml is the CONTRACT the M3
 * re-parent leans on — ThemeUtil.getThemeColorList/getAppTheme (the
 * consumer side, ThemeUtilTest-pinned constants) dispatch EXCLUSIVELY on
 * the resolved attr value (1=Light, 2=Black, else Default), and
 * GlobalParameters maps settings_screen_theme LIGHT→MainLight,
 * BLACK→MainBlack, else Main. A renumbered, swapped or DROPPED
 * &lt;item name="AppUsedTheme"&gt; compiles clean and silently shifts every
 * screen's ThemeColorList palette — the entire legacy-theme-pref pipe,
 * which phase33 deliberately keeps. Nothing mechanical pinned the
 * PRODUCER side (the res file); this oracle does, so later phase33
 * screen-by-screen restyles cannot renumber the discriminator by
 * accident.
 *
 * Also pins the phase33a structural invariants the re-parent depends
 * on: (a) each style declares AppUsedTheme EXACTLY once (a duplicate
 * item would be aapt-last-wins, masking the drift), (b) the three
 * styles sit on MATERIAL 3 parents (Theme.Material3.Dark /
 * Theme.Material3.Light — plain, NOT NoActionBar: the app leans on the
 * appcompat decor ActionBar for the editor-overlay hide/show dance and
 * CAB swap), so a future accidental parent regression to the
 * AppCompat-era bases is a red build, not a silent visual one.
 *
 * JVM-HOST ASSUMPTION (LanguagePreferenceCodecResParityTest
 * precedent): reads the res XML from the REPO TREE by walking up from
 * the test working directory until src/main/res (module wd) or
 * SMBSync2/src/main/res (repo-root wd) resolves — pure file reads, no
 * Android resources, plain-JVM seam.
 */
public class ThemeAppUsedThemeResParityTest {

    private static Path RES_ROOT;

    /** style name → the AppUsedTheme discriminator ThemeUtil expects. */
    private static final String[][] EXPECTED_APP_USED_THEME = {
            {"Main", "0"},
            {"MainLight", "1"},
            {"MainBlack", "2"},
    };

    private static final String[][] EXPECTED_PARENTS = {
            {"Main", "Theme.Material3.Dark"},
            {"MainBlack", "Theme.Material3.Dark"},
            {"MainLight", "Theme.Material3.Light"},
    };

    private static final String UTILITIES_RES = "values/utilities_res.xml";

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
    public void appUsedThemeDiscriminators_matchThemeUtilDispatch() throws Exception {
        for (String[] expected : EXPECTED_APP_USED_THEME) {
            Element style = findStyleElement(expected[0]);
            int found = countAppUsedThemeItems(style);
            assertEquals("style " + expected[0] + " must declare AppUsedTheme EXACTLY"
                    + " once (duplicate items are aapt-last-wins and would mask drift)",
                    1, found);
            assertEquals("style " + expected[0] + " must carry the AppUsedTheme"
                    + " discriminator ThemeUtil dispatches on (1=Light, 2=Black,"
                    + " else Default) — the ThemeColorList/legacy-theme-pref contract"
                    + " phase33 keeps",
                    expected[1], readAppUsedThemeItem(style));
        }
    }

    @Test
    public void themeStyles_sitOnMaterialThreeParents() throws Exception {
        for (String[] expected : EXPECTED_PARENTS) {
            Element style = findStyleElement(expected[0]);
            assertEquals("style " + expected[0] + " must keep its phase33a Material 3"
                    + " parent (plain parents, NOT NoActionBar — the app leans on the"
                    + " appcompat decor ActionBar); an AppCompat-era parent regression"
                    + " must be a red build, not a silent visual one",
                    expected[1], style.getAttribute("parent"));
        }
    }

    private static Element findStyleElement(String style_name) throws Exception {
        Path res_file = RES_ROOT.resolve(UTILITIES_RES);
        assertTrue("resource file missing: " + res_file, Files.isRegularFile(res_file));
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(res_file.toFile());
        NodeList styles = doc.getElementsByTagName("style");
        Element target = null;
        for (int i = 0; i < styles.getLength(); i++) {
            Element candidate = (Element) styles.item(i);
            if (style_name.equals(candidate.getAttribute("name"))
                    && "style".equals(candidate.getTagName())) {
                assertNullExisting(target, style_name);
                target = candidate;
            }
        }
        assertNotNull("style '" + style_name + "' not found in " + res_file, target);
        return target;
    }

    private static void assertNullExisting(Element existing, String style_name) {
        if (existing != null) {
            throw new AssertionError("style '" + style_name + "' declared more than"
                    + " once in " + UTILITIES_RES + " — a duplicate definition would"
                    + " make the discriminator reading ambiguous");
        }
    }

    private static int countAppUsedThemeItems(Element style) {
        NodeList items = style.getElementsByTagName("item");
        int found = 0;
        for (int i = 0; i < items.getLength(); i++) {
            Node item = items.item(i);
            NamedNodeMap attrs = item.getAttributes();
            if (attrs.getNamedItem("name") != null
                    && "AppUsedTheme".equals(attrs.getNamedItem("name").getNodeValue())) {
                found++;
            }
        }
        return found;
    }

    private static String readAppUsedThemeItem(Element style) {
        NodeList items = style.getElementsByTagName("item");
        for (int i = 0; i < items.getLength(); i++) {
            Node item = items.item(i);
            NamedNodeMap attrs = item.getAttributes();
            if (attrs.getNamedItem("name") != null
                    && "AppUsedTheme".equals(attrs.getNamedItem("name").getNodeValue())) {
                return item.getTextContent().trim();
            }
        }
        return null;
    }
}
