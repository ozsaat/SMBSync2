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
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * phase33c test/build-lens oracle: the vendored Material Symbols
 * vectors (res/drawable/ms_*.xml) are ports of Google's
 * material-design-icons SVG exports, whose pathData is authored in a
 * y-DOWN window shifted to -960..0 (viewBox "0 -960 960 960"). Android
 * VectorDrawable has no viewBox offset, so the port must land every
 * glyph INSIDE the 0..960 viewport. The first conversion attempt used a
 * {@code scaleY=-1} flip about pivotY=480 — SVG y is already down, so
 * the flip sent ALL 28 glyphs' ink to y in [~1040,1920], ENTIRELY below
 * the viewport: every icon in the app rendered blank on-device. Lint
 * (InvalidVectorPath) validated path SYNTAX, not placement, and the
 * device smoke gate asserts process-liveness — nothing in the battery
 * could see it. This oracle computes the transformed ink bounding box
 * per vector (group translate/scale composition + a conservative
 * pathData ordinate scan) and fails on any vector whose ink cannot
 * intersect the viewport.
 *
 * Red-first evidence: replayed against the flip-form mutant — the
 * committed flip attempt was red on ALL 28 files (the discovery that
 * motivated the oracle); a pivot-shifted flip mutant that DOES land
 * in-canvas is separately caught by the mirror-orientation row (the
 * flip mirrors asymmetric glyphs — the canonical port is a pure
 * +960 translateY, which the structure row pins).
 *
 * JVM-HOST ASSUMPTION (LanguagePreferenceCodecResParityTest
 * precedent): reads the res XML from the REPO TREE by walking up from
 * the test working directory — pure file reads, plain-JVM seam.
 */
public class MsVectorGeometryTest {

    private static Path RES_DRAWABLE;

    @BeforeClass
    public static void locateResTreeFromWorkingDirectory() {
        Path cwd = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            Path from_module = dir.resolve("src/main/res/drawable");
            if (Files.isDirectory(from_module)) {
                RES_DRAWABLE = from_module;
                return;
            }
            Path from_repo_root = dir.resolve("SMBSync2/src/main/res/drawable");
            if (Files.isDirectory(from_repo_root)) {
                RES_DRAWABLE = from_repo_root;
                return;
            }
        }
        throw new AssertionError("src/main/res/drawable not found walking up from " + cwd
                + " — JVM-host assumption broken");
    }

    private static final Pattern NUM_TOKEN = Pattern.compile("-?\\d+(?:\\.\\d+)?");

    /**
     * Conservative ordinate scan: for a path authored in the shifted
     * window, the minimum ABSOLUTE-Y ordinate among M/m command anchors
     * bounds the ink from below (every Material Symbols path starts
     * with an absolute moveto, and subpath anchors are absolute in
     * these exports). Relative ordinate deltas never exceed the anchor
     * spread by more than the anchor span itself, so the scan yields a
     * superset of the true ink extent — sufficient to prove placement
     * failure (off-viewport ink) without a full path interpreter.
     */
    private static double minAnchorY(String path_data) {
        // Material Symbols exports delimit moveto ordinates by space,
        // comma OR sign ("M450-450" — a negative y abuts x directly).
        // Tokenize the ordinate stream after each M/m and read PAIRS.
        double best = Double.MAX_VALUE;
        Matcher mm = Pattern.compile("([Mm])\\s*([^MmLlHhVvCcSsQqTtAaZz]+)").matcher(path_data);
        while (mm.find()) {
            Matcher nums = NUM_TOKEN.matcher(mm.group(2));
            java.util.List<Double> v = new java.util.ArrayList<>();
            while (nums.find()) v.add(Double.parseDouble(nums.group()));
            for (int i = 1; i < v.size(); i += 2) {
                best = Math.min(best, v.get(i));
            }
        }
        return best;
    }

    private static double maxToken(String path_data) {
        double best = Double.NEGATIVE_INFINITY;
        Matcher nm = NUM_TOKEN.matcher(path_data);
        while (nm.find()) {
            best = Math.max(best, Double.parseDouble(nm.group()));
        }
        return best;
    }

    private static double minToken(String path_data) {
        double best = Double.POSITIVE_INFINITY;
        Matcher nm = NUM_TOKEN.matcher(path_data);
        while (nm.find()) {
            best = Math.min(best, Double.parseDouble(nm.group()));
        }
        return best;
    }

    private static List<Path> listMsVectors() {
        List<Path> out = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(RES_DRAWABLE)) {
            s.filter(p -> p.getFileName().toString().startsWith("ms_")
                    && p.getFileName().toString().endsWith(".xml"))
                    .sorted().forEach(out::add);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return out;
    }

    @Test
    public void everyMsVector_inkIntersectsTheViewport() throws Exception {
        List<Path> vectors = listMsVectors();
        assertTrue("expected the vendored ms_* vector family, found none", vectors.size() >= 20);
        for (Path v : vectors) {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(v.toFile());
            NodeList groups = doc.getElementsByTagName("group");
            assertTrue(v + ": expected a transform group", groups.getLength() == 1);
            Element g = (Element) groups.item(0);

            // compose the group transform (translate + scale, the
            // VectorDrawable-supported subset this family uses)
            double tx = attr(g, "translateX"), ty = attr(g, "translateY");
            double sx = attr(g, "scaleX"), sy = attr(g, "scaleY");
            double px = attr(g, "pivotX"), py = attr(g, "pivotY");

            Element path = (Element) doc.getElementsByTagName("path").item(0);
            String pd = path.getAttribute("android:pathData");

            // conservative ink-ordinate window after transform
            double lo = minToken(pd), hi = maxToken(pd);
            double y_lo = py + sy * (lo - py) + ty;
            double y_hi = py + sy * (hi - py) + ty;
            if (y_lo > y_hi) {
                double tmp = y_lo; y_lo = y_hi; y_hi = tmp;
            }
            assertTrue(v.getFileName() + ": transformed ink window [" + y_lo + "," + y_hi
                            + "] cannot intersect the 0..960 viewport — blank-render"
                            + " conversion bug (see class doc: the flip attempt)",
                    y_hi >= 0 && y_lo <= 960);
        }
    }

    @Test
    public void everyMsVector_anchorsSitInsideTheShiftedSourceWindow() throws Exception {
        // The material-design-icons exports anchor every subpath in
        // y -1040..40 (a little slack around the 0..-960 box for
        // overflow accents). A port that flips (scaleY=-1) MIRRORS the
        // glyphs — the canonical port is the pure +960 translateY.
        for (Path v : listMsVectors()) {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(v.toFile());
            Element g = (Element) doc.getElementsByTagName("group").item(0);
            assertEquals(v.getFileName() + ": the canonical Material Symbols port"
                    + " applies translateY=960 — a flip (scaleY=-1) mirrors"
                    + " asymmetric glyphs (chevrons, arrows, trash) and the"
                    + " committed flip attempt rendered blank",
                    1.0, attr(g, "scaleY"), 1e-9);
            assertEquals(v.getFileName() + " translateY", 960.0, attr(g, "translateY"), 1e-9);
            Element path = (Element) doc.getElementsByTagName("path").item(0);
            String pd = path.getAttribute("android:pathData");
            double anchor_min = minAnchorY(pd);
            assertTrue(v.getFileName() + ": moveto anchors expected in the shifted"
                            + " source window [-1080, 40], found " + anchor_min,
                    anchor_min >= -1080 && anchor_min <= 40);
        }
    }

    private static double attr(Element g, String name) {
        String v = g.getAttribute("android:" + name);
        if (!v.isEmpty()) return Double.parseDouble(v);
        // absent attr: scale defaults to 1.0 (identity), translate/pivot to 0.0
        return name.startsWith("scale") ? 1.0 : 0.0;
    }
}
