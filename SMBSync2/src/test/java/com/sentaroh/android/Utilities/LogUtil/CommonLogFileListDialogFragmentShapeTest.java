package com.sentaroh.android.Utilities.LogUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase21 behaviour-freeze oracle for CommonLogFileListDialogFragment's
 * STRUCTURE (com.sentaroh.android.Utilities.LogUtil — aar-binary
 * until this phase ports it to source). Written RED-FIRST against
 * classpath-shadowing mutants; transcript + XML retained under
 * .verify/phase21/red-first/.
 *
 * The fragment is Android-bound (androidx DialogFragment subclass;
 * onCreateView touches View/LayoutInflater), so JVM oracles are limited
 * to the reflection surface. The Bundle-key literal pairing oracle
 * (phase20 DialogClusterConstantsTest precedent) lands WITH the port
 * commit, when the in-repo source text exists to scan.
 *
 * Bytecode-recovered shape (census notes/phase21-census.md, evidence
 * /tmp/opencode/p21b/dumps + javap-all.txt):
 * - super: androidx DialogFragment (post-jetifier equivalent of the
 *   aar's android/support/v4/app/DialogFragment);
 * - TWO newInstance overloads: (boolean,String,String,String,String)
 *   and (String,boolean,String,String,String,String);
 * - 73-member outer surface incl. lifecycle overrides and the
 *   send/rotate/delete/save plumbing;
 * - SaveViewContents nested class: package-private, NON-static (inner
 *   class carrying this$0), 2 fields (log_enabled + synthetic this$0),
 *   ctor taking the outer instance — CFR renders it misleadingly plain;
 * - adapter: BaseAdapter subclass, 6 fields, 15 raw javap entries
 *   (1 ctor + 14 declared methods; the 14 INCLUDE the javac covariant
 *   bridge getItem(I)Object and both access$ synthetics), ViewHolder
 *   with 5 fields;
 * - R access via com.sentaroh.android.Utilities.R (transitive-R
 *   table; symbols verified in census).
 */
public class CommonLogFileListDialogFragmentShapeTest {

    private static Class<?> dialog() throws Exception {
        return Class.forName(
                "com.sentaroh.android.Utilities.LogUtil."
                        + "CommonLogFileListDialogFragment");
    }

    @Test
    public void superclassIsAndroidxDialogFragment() throws Exception {
        Class<?> d = dialog();
        Class<?> s = d.getSuperclass();
        assertNotNull(s);
        assertEquals("androidx.fragment.app.DialogFragment",
                s.getName());
    }

    @Test
    public void newInstanceHasTheTwoFrozenOverloads() throws Exception {
        Class<?> d = dialog();
        boolean boolFirst = false;
        boolean strFirst = false;
        for (Method m : d.getDeclaredMethods()) {
            if (!m.getName().equals("newInstance")) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 5 && p[0] == boolean.class
                    && p[1] == String.class) {
                boolFirst = true;
            } else if (p.length == 6 && p[0] == String.class
                    && p[1] == boolean.class && p[2] == String.class) {
                strFirst = true;
            }
        }
        assertTrue("newInstance(boolean, String, String, String, String)"
                + " overload missing", boolFirst);
        assertTrue("newInstance(String, boolean, String, String, "
                + "String, String) overload missing", strFirst);
    }

    @Test
    public void showDialogSignatureMatchesCallSites() throws Exception {
        // ActivityMain uses showDialog(FragmentManager, Fragment,
        // CommonGlobalParms, NotifyEvent) — the phase20 CommonDialog
        // family route
        Class<?> d = dialog();
        Method m = d.getDeclaredMethod("showDialog",
                Class.forName("androidx.fragment.app.FragmentManager"),
                Class.forName("androidx.fragment.app.Fragment"),
                com.sentaroh.android.Utilities.CommonGlobalParms.class,
                com.sentaroh.android.Utilities.NotifyEvent.class);
        assertEquals(void.class, m.getReturnType());
    }

    @Test
    public void saveViewContentsNestedClassIsPackagePrivateNonStatic()
            throws Exception {
        // census: SaveViewContents carries this$0 — an INNER (member)
        // class, package-private, 2 fields (log_enabled + this$0)
        Class<?> d = dialog();
        Class<?> svc = Class.forName(d.getName() + "$SaveViewContents");
        int m = svc.getModifiers();
        assertTrue("package-private (neither public nor private)",
                !Modifier.isPublic(m) && !Modifier.isPrivate(m));
        assertTrue("NON-static (inner class carrying this$0)",
                !Modifier.isStatic(m));
        assertEquals(2, svc.getDeclaredFields().length);
        assertEquals(1, svc.getDeclaredConstructors().length);
        // ctor takes the outer instance (synthetic this$0 wiring)
        Class<?>[] p = svc.getDeclaredConstructors()[0].getParameterTypes();
        assertEquals(1, p.length);
        assertEquals(d, p[0]);
    }

    @Test
    public void adapterSurfaceIsTheSixFieldFourteenMethodAarShape()
            throws Exception {
        Class<?> a = Class.forName(
                "com.sentaroh.android.Utilities.LogUtil."
                        + "CommonLogFileListAdapter");
        // BaseAdapter subclass, not an interface proxy
        assertTrue(android.widget.BaseAdapter.class.isAssignableFrom(a));
        assertEquals(6, a.getDeclaredFields().length);
        // raw census: 15 javap entries = 1 ctor + 14 declared methods.
        // getDeclaredMethods includes the covariant BRIDGE getItem(I)
        // Object and both access$ synthetics, so the reflection-visible
        // declared-method count is 14 — the ctor accounts for the 15th
        // javap entry (phase21-review probe: bridge-hiding rationale in
        // the original census was wrong). The clsdiff.py raw count (15)
        // is pinned at swap time.
        assertEquals(14, a.getDeclaredMethods().length);
        // ViewHolder inner class with the 5-field census shape
        Class<?> vh = Class.forName(a.getName() + "$ViewHolder");
        assertEquals(5, vh.getDeclaredFields().length);
    }
}
