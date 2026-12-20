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
 * phase33c test/build-lens oracle (strengthened at phase33-review):
 * the vendored Material Symbols vectors (res/drawable/ms_*.xml) are
 * ports of Google's material-design-icons SVG exports, whose pathData
 * is authored in a y-DOWN window shifted to -960..0 (viewBox
 * "0 -960 960 960"). Android VectorDrawable has no viewBox offset, so
 * the port must land every glyph INSIDE the 0..960 viewport. The first
 * conversion attempt used a {@code scaleY=-1} flip about pivotY=480 —
 * SVG y is already down, so the flip sent ALL 28 glyphs' ink to y in
 * [~1040,1920], ENTIRELY below the viewport: every icon in the app
 * rendered blank on-device. Lint (InvalidVectorPath) validated path
 * SYNTAX, not placement, and the device smoke gate asserts
 * process-liveness — nothing in the battery could see it.
 *
 * Two rows, honest division of labour (phase33-review finding: the
 * original row (a) scanned a MIXED x/y token stream, which straddles 0
 * for every file in the family and therefore intersected the viewport
 * under ANY translate-only transform — it was blind to the very flip it
 * name-dropped, and even to identity):
 * (a) PLACEMENT row: composes the group transform over the
 *     moveto-anchor Y window (real Y ordinates) and requires the
 *     transformed LOW anchor to land inside [60, 940] (the canonical
 *     +960 translateY lands low anchors in [121, 880] across the
 *     family — measured). Identity ports evacuate it on ALL 29
 *     glyphs (low-anchor band [-839, -80]); half-translates and
 *     flips each evacuate it on 17/15 of 29 — a partial mutant kill
 *     is enough for a FAMILY-WIDE regression (any wrong port turns
 *     SOME glyphs blank, the phase33c bug class), and the exact-value
 *     mutants that slip past (a) are annihilated by row (b)'s literal
 *     scaleY=1.0 + translateY=960 pins. Replayed red-first per
 *     mutant before landing.
 * (b) STRUCTURE row: the canonical port is a PURE +960 translateY —
 *     scaleY=1.0, translateY=960 exactly, source anchors within
 *     [-1080, 40]. A flip mirrors asymmetric glyphs (chevrons, arrows,
 *     trash) even when it lands them in-canvas; this row pins the
 *     orientation so no in-canvas flip can pass.
 *
 * Red-first evidence: replayed against the flip-form mutant — the
 * committed flip attempt was red on ALL 28 files (the discovery that
 * motivated the oracle); a pivot-shifted flip mutant that DOES land
 * in-canvas is separately caught by the mirror-orientation row (the
 * flip mirrors asymmetric glyphs — the canonical port is a pure
 * +960 translateY, which the structure row pins). phase33-review
 * red-replay: the strengthened placement row was replayed red against
 * identity, half-translate (ty=480) and flip mutants before being
 * landed (true tree green).
 *
 * Family-intactness row (phase33-review): the ms_* family shipped 29
 * glyphs; the original loose floor (>= 20) could not see silent
 * shrinkage. The known-members literal lists the 29 names — a file
 * deleted from the family fails by name, and a file ADDED to the
 * family is automatically covered by rows (a)/(b) without a test edit
 * (growth rule: extend the literal when the family grows, mirroring
 * the LanguagePreferenceCodec table rule).
 *
 * JVM-HOST ASSUMPTION (LanguagePreferenceCodecResParityTest
 * precedent): reads the res XML from the REPO TREE by walking up from
 * the test working directory — pure file reads, plain-JVM seam.
 */
public class MsVectorGeometryTest {

    private static Path RES_DRAWABLE;

    /** The ms_* vectors vendored at phase33c plus phase42's shell glyphs
     *  (sorted). Growth rule: extend this literal when the family grows. */
    private static final String[] KNOWN_MS_VECTORS = {
            "ms_add", "ms_archive", "ms_arrow_right", "ms_arrow_upward",
            "ms_block", "ms_delete", "ms_deselect", "ms_dns",
            "ms_drag_indicator", "ms_error", "ms_event_busy",
            "ms_expand_less", "ms_expand_more", "ms_file_open",
            "ms_folder", "ms_help", "ms_history", "ms_info",
            "ms_message", "ms_more_vert",
            "ms_rotate_right", "ms_schedule", "ms_sd_card",
            "ms_select_all", "ms_settings", "ms_share", "ms_smartphone",
            "ms_sync", "ms_usb", "ms_vertical_align_top", "ms_warning",
    };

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
    public void everyMsVector_familyIntact() throws Exception {
        // phase33-review: silent-shrinkage pin. 29 glyphs vendored at
        // phase33c; a deleted file fails by NAME (the old >= 20 floor
        // let 9 files vanish). New files are covered by the other rows
        // without a test edit — extend KNOWN_MS_VECTORS on growth.
        List<Path> vectors = listMsVectors();
        List<String> names = new ArrayList<>();
        for (Path v : vectors) {
            String n = v.getFileName().toString();
            names.add(n.substring(0, n.length() - ".xml".length()));
        }
        for (String known : KNOWN_MS_VECTORS) {
            assertTrue("ms_* family SHRUNK — expected member " + known
                    + " (extend/adjust KNOWN_MS_VECTORS deliberately, never"
                    + " by silent deletion)", names.contains(known));
        }
        assertEquals("ms_* family expected to hold exactly the known members",
                KNOWN_MS_VECTORS.length, names.size());
    }

    @Test
    public void everyMsVector_transformedAnchorsLandInsideTheViewport() throws Exception {
        // PLACEMENT row (phase33-review strengthening): compose the
        // group transform over the moveto-anchor Y window — real Y
        // ordinates, not the mixed-axis token stream the original row
        // used (which straddles 0 for every file in the family and so
        // intersected the viewport under ANY translate-only transform,
        // including the flip it name-dropped and identity itself).
        List<Path> vectors = listMsVectors();
        assertTrue("expected the vendored ms_* vector family, found none", !vectors.isEmpty());
        for (Path v : vectors) {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(v.toFile());
            NodeList groups = doc.getElementsByTagName("group");
            assertTrue(v + ": expected a transform group", groups.getLength() == 1);
            Element g = (Element) groups.item(0);

            // compose the group transform (translate + scale, the
            // VectorDrawable-supported subset this family uses)
            double ty = attr(g, "translateY");
            double sy = attr(g, "scaleY");
            double py = attr(g, "pivotY");

            Element path = (Element) doc.getElementsByTagName("path").item(0);
            String pd = path.getAttribute("android:pathData");

            // anchor-ordinate window after transform: the source
            // window -1040..40 plus +960 lands every canonical port's
            // LOW anchor in [121, 880] (measured across all 29
            // vendored glyphs — the LOW anchor is the discriminator;
            // wide-spread glyphs carry HIGH anchors beyond the 960
            // viewport, so a full-window assert would false-red).
            // Identity evacuates [60, 940] on all 29 glyphs;
            // half-translate/flip mutants each evacuate it on a
            // majority of the family — enough to catch a family-wide
            // wrong-port regression, with row (b)'s exact
            // scaleY/translateY pins closing the residual set.
            double lo = minAnchorY(pd);
            double y_lo = py + sy * (lo - py) + ty;
            assertTrue(v.getFileName() + ": transformed low anchor " + y_lo
                            + " evacuates the [60, 940] viewport window"
                            + " — blank-render conversion bug (identity/half/"
                            + "flip port; see class doc: the flip attempt)",
                    y_lo >= 60 && y_lo <= 940);
        }
    }

    @Test
    public void everyMsVector_anchorsSitInsideTheShiftedSourceWindow() throws Exception {
        // STRUCTURE row: the canonical Material Symbols port applies a
        // pure +960 translateY. A flip (scaleY=-1) MIRRORS the glyphs —
        // chevrons, arrows, trash flip visibly even when a pivot-shifted
        // flip lands them in-canvas — so the orientation is pinned
        // exactly, independent of the placement row.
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
