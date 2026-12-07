package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase22 cluster-constants + shape oracle for the port set's
 * statics and reflection surfaces that are JVM-safe (census
 * notes/phase22-census.md). Written RED-FIRST against
 * classpath-shadowing mutants; retained artifacts under
 * .verify/phase22/red-first/.
 *
 * Bytecode-recovered facts:
 * - NsdSmbNameResolution.SMB_SERVICE_TYPE = "_smb._tcp." — package-
 *   visible static final String (trailing dot: the mDNS
 *   fully-qualified service type). The NSD MANAGER itself is
 *   device-gated (emulator NSD is flaky-hardware; T3-UNVERIFIED).
 * - ContentProviderUtil constants live in method bodies (URI prefix
 *   literals, {"_id","_data","_display_name"}, 0x100000 buffer) —
 *   pinned via the clsdiff ldc census, not reflection; provider
 *   behaviour device-gated. The latent-NPE tail (tlf dereferenced
 *   before the null guard) is FROZEN verbatim.
 * - CustomContextMenuFragment.APPLICATION_TAG /
 *   DEBUG_ENABLE(false) pinned in the ContextMenu surface test.
 * - CustomViewPager: androidx parent + the "mScroller" reflection
 *   contract + WebView canScroll carve-out (structural pins; motion
 *   behaviour is device-gated).
 * - CustomSpinnerAdapter: ArrayAdapter<String> subclass with the
 *   frozen getView override; 17301506 (0x01080002 =
 *   android.R.drawable.arrow_down_float) + compound padding 10 are
 *   ldc-census pins (rendering device-gated).
 * - NonWordwrap{TextView,Button}: identical state shape, protected
 *   onLayout/onMeasure/onSizeChanged final surface,
 *   buildSplitText(w,h) present, private static toPixel — the
 *   breakText(width-1) splitting algorithm is device-gated
 *   (TextPaint.breakText needs real metrics); the getView shape +
 *   getMaxLines()==-1-bypass-when-wordwrap quirk frozen via
 *   member/ldc census.
 */
public class WidgetStrayClusterShapeTest {

    private static Object readPrivateStatic(Class<?> c, String name)
            throws Exception {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    // ---- NsdSmbNameResolution ----

    @Test
    public void nsdServiceTypeIsTheFullyQualifiedSmbType() throws Exception {
        Class<?> n = Class.forName(
                "com.sentaroh.android.Utilities.NsdSmbNameResolution");
        Object v = readPrivateStatic(n, "SMB_SERVICE_TYPE");
        assertEquals("_smb._tcp.", v);
        // package-visible static final
        Field f = n.getDeclaredField("SMB_SERVICE_TYPE");
        int m = f.getModifiers();
        assertTrue(Modifier.isStatic(m));
        assertTrue(Modifier.isFinal(m));
        assertFalse(Modifier.isPublic(m));
    }

    @Test
    public void nsdListenerNestKeepsTheFrozenDiscoveryShape() throws Exception {
        Class<?> n = Class.forName(
                "com.sentaroh.android.Utilities.NsdSmbNameResolution");
        // the DiscoveryListener field is package-visible (not private)
        Field d = n.getDeclaredField("discoveryListener");
        int m = d.getModifiers();
        assertFalse(Modifier.isPrivate(m));
        // anonymous nest classes exist with the two listener parents
        Class<?> l1 = Class.forName(
                "com.sentaroh.android.Utilities.NsdSmbNameResolution$1");
        assertTrue(android.net.nsd.NsdManager.DiscoveryListener.class
                .isAssignableFrom(l1));
        Class<?> l2 = Class.forName(
                "com.sentaroh.android.Utilities.NsdSmbNameResolution"
                        + "$1$1");
        assertTrue(android.net.nsd.NsdManager.ResolveListener.class
                .isAssignableFrom(l2));
        // query/list public surface
        n.getMethod("query", String.class, int.class);
        n.getMethod("list", int.class);
        n.getConstructor(android.content.Context.class);
    }

    // ---- CustomViewPager family (VIEWPAGER2 decision: STAY v1) ----

    @Test
    public void customViewPagerExtendsAndroidxViewPagerV1()
            throws Exception {
        Class<?> vp = Class.forName(
                "com.sentaroh.android.Utilities.Widget.CustomViewPager");
        assertEquals("androidx.viewpager.widget.ViewPager",
                vp.getSuperclass().getName());
        // the swipe-gating + fast-scroll public surface
        vp.getMethod("setSwipeEnabled", boolean.class);
        vp.getMethod("isSwipeEnabled");
        vp.getMethod("setUseFastScroll", boolean.class);
        vp.getMethod("isUseFastScroll");
        vp.getMethod("setAdapter",
                Class.forName("androidx.viewpager.widget.PagerAdapter"));
        // MyScroller inner (non-static, package-private) — the
        // duration-zeroing hook installed by reflection
        Class<?> sc = Class.forName(
                "com.sentaroh.android.Utilities.Widget."
                        + "CustomViewPager$MyScroller");
        assertFalse(Modifier.isStatic(sc.getModifiers()));
        assertEquals("android.widget.Scroller", sc.getSuperclass()
                .getName());
        sc.getDeclaredMethod("startScroll", int.class, int.class,
                int.class, int.class, int.class);
    }

    @Test
    public void customViewPagerAdapterExtendsAndroidxPagerAdapter()
            throws Exception {
        Class<?> pa = Class.forName(
                "com.sentaroh.android.Utilities.Widget."
                        + "CustomViewPagerAdapter");
        assertEquals("androidx.viewpager.widget.PagerAdapter",
                pa.getSuperclass().getName());
        pa.getConstructor(android.content.Context.class,
                android.view.View[].class);
        pa.getMethod("instantiateItem", android.view.ViewGroup.class,
                int.class);
        pa.getMethod("destroyItem", android.view.ViewGroup.class,
                int.class, Object.class);
        pa.getMethod("getCount");
        pa.getMethod("isViewFromObject", android.view.View.class,
                Object.class);
    }

    // ---- CustomSpinnerAdapter (AdapterWifiOption's parent) ----

    @Test
    public void customSpinnerAdapterIsTheProtectedArrayAdapterSubstrate()
            throws Exception {
        Class<?> sa = Class.forName(
                "com.sentaroh.android.Utilities.Widget."
                        + "CustomSpinnerAdapter");
        assertTrue(android.widget.ArrayAdapter.class.isAssignableFrom(sa));
        // getView override present (the arrow_down_float draw site)
        Method gv = sa.getDeclaredMethod("getView", int.class,
                android.view.View.class, android.view.ViewGroup.class);
        assertTrue(Modifier.isPublic(gv.getModifiers()));
        // field: private Context mContext
        assertEquals(1, sa.getDeclaredFields().length);
        sa.getConstructor(android.content.Context.class, int.class);
    }

    // ---- CustomTextView + Filter (live pair — census correction) ----

    @Test
    public void customTextViewPairShapeIsTheCensusSurface() throws Exception {
        Class<?> tv = Class.forName(
                "com.sentaroh.android.Utilities.Widget.CustomTextView");
        assertEquals("android.widget.TextView", tv.getSuperclass()
                .getName());
        // 3 ctors, setWordWrapMode/isWordWrapMode, getText/length,
        // setText(CharSequence, BufferType) override
        tv.getConstructor(android.content.Context.class);
        tv.getConstructor(android.content.Context.class,
                android.util.AttributeSet.class);
        tv.getConstructor(android.content.Context.class,
                android.util.AttributeSet.class, int.class);
        tv.getMethod("setWordWrapMode", boolean.class);
        tv.getMethod("isWordWrapMode");
        tv.getMethod("getText");
        tv.getMethod("length");
        tv.getDeclaredMethod("setText", CharSequence.class,
                Class.forName("android.widget.TextView$BufferType"));

        // Filter: InputFilter implementation constructed BY the view
        Class<?> fl = Class.forName(
                "com.sentaroh.android.Utilities.Widget."
                        + "CustomTextViewFilter");
        assertTrue(android.text.InputFilter.class.isAssignableFrom(fl));
        fl.getConstructor(tv);
        fl.getMethod("filter", CharSequence.class, int.class, int.class,
                Class.forName("android.text.Spanned"), int.class,
                int.class);
        // private final view back-reference
        assertEquals(1, fl.getDeclaredFields().length);
    }

    // ---- NonWordwrap twins ----

    @Test
    public void nonWordwrapTwinsKeepTheFrozenMemberSurface()
            throws Exception {
        for (String cn : new String[] { "NonWordwrapTextView",
                "NonWordwrapButton" }) {
            Class<?> c = Class.forName(
                    "com.sentaroh.android.Utilities.Widget." + cn);
            // TextView parent for the TextView twin (Button IS-A
            // TextView but extends Button DIRECTLY — pinned after
            // the loop)
            // four ctors incl. the API-21 4-arg
            c.getConstructor(android.content.Context.class);
            c.getConstructor(android.content.Context.class,
                    android.util.AttributeSet.class);
            c.getConstructor(android.content.Context.class,
                    android.util.AttributeSet.class, int.class);
            c.getConstructor(android.content.Context.class,
                    android.util.AttributeSet.class, int.class,
                    int.class);
            // debug + wordwrap toggles
            c.getMethod("setDebugEnable", boolean.class);
            c.getMethod("setWordWrapEnabled", boolean.class);
            c.getMethod("isWordWrapEnabled");
            c.getMethod("getOriginalText");
            c.getMethod("length");
            c.getMethod("buildSplitText", int.class, int.class);
            c.getDeclaredMethod("setText", CharSequence.class,
                    Class.forName("android.widget.TextView$BufferType"));
            // onMeasure/onSizeChanged are FINAL protected overrides
            int mm = c.getDeclaredMethod("onMeasure", int.class,
                    int.class).getModifiers();
            assertTrue(Modifier.isFinal(mm) && Modifier.isProtected(mm));
            int ms = c.getDeclaredMethod("onSizeChanged", int.class,
                    int.class, int.class, int.class).getModifiers();
            assertTrue(Modifier.isFinal(ms) && Modifier.isProtected(ms));
            // 7 declared fields: 6 instance (mOrgText, mOrgBufferType,
            // mSplitTextLineCount, mSpannableSplitText, mWordWrapMode,
            // mDebugEnabled) + the private static slf4j log
            assertEquals(7, c.getDeclaredFields().length);
        }
        // exact parents: TextView twin extends TextView, Button twin
        // extends android.widget.Button DIRECTLY
        assertEquals("android.widget.TextView", Class.forName(
                "com.sentaroh.android.Utilities.Widget.NonWordwrapTextView")
                .getSuperclass().getName());
        assertEquals("android.widget.Button", Class.forName(
                "com.sentaroh.android.Utilities.Widget.NonWordwrapButton")
                .getSuperclass().getName());
    }

    // ---- ContextButtonUtil (statics surface) ----

    @Test
    public void contextButtonUtilKeepsTheThreeStaticHelpers()
            throws Exception {
        Class<?> u = Class.forName(
                "com.sentaroh.android.Utilities.ContextButton."
                        + "ContextButtonUtil");
        u.getMethod("setButtonLabelListener",
                android.content.Context.class,
                android.widget.ImageButton.class, String.class);
        u.getMethod("setButtonLabelListener", android.app.Activity.class,
                android.widget.ImageButton.class, String.class);
        u.getMethod("positionToast", android.widget.Toast.class,
                android.view.View.class, android.view.Window.class,
                int.class, int.class);
        // zero instance state
        assertEquals(0, u.getDeclaredFields().length);
        assertNotNull(u.getDeclaredConstructor());
        assertFalse(Modifier.isPrivate(
                u.getDeclaredConstructor().getModifiers()));
    }

    // ---- TreeFilelistAdapter structural pins (construction is
    //      Context-bound: initTextColor -> ThemeUtil -> stub throw) ----

    @Test
    public void treeFilelistAdapterSurfaceIsTheCensusShape()
            throws Exception {
        Class<?> a = Class.forName(
                "com.sentaroh.android.Utilities.TreeFilelist."
                        + "TreeFilelistAdapter");
        assertTrue(android.widget.BaseAdapter.class.isAssignableFrom(a));
        // THREE ctors
        assertEquals(3, a.getDeclaredConstructors().length);
        a.getConstructor(android.content.Context.class);
        a.getConstructor(android.content.Context.class, boolean.class,
                boolean.class);
        a.getConstructor(android.content.Context.class, boolean.class,
                boolean.class, boolean.class);
        // the data-contract method surface (device-gated behaviour;
        // shape frozen)
        for (String mn : new String[] { "getDataList", "setDataList",
                "setSelectable", "isSelectable", "setShowLastModified",
                "setSingleSelectMode", "isSingleSelectMode",
                "setDataItemIsSelected", "setDataItemIsUnselected",
                "isDataItemIsSelected", "setAllItemUnchecked",
                "removeDataItem", "replaceDataItem", "getDataItemCount",
                "addDataItem", "insertDataItem", "getDataItem",
                "createShowList", "hideChildItem", "removeChildItem",
                "addChildItem", "reshowChildItem", "dumpDataItemList",
                "setTriState", "sort", "setCbCheckListener",
                "unsetCbCheckListener", "setExpandCloseListener",
                "unsetExpandCloseListener", "isEnabled",
                "setDirectorySelectable", "isDirectorySelectable",
                "setFileSelectable", "isFileSelectable", "getCount",
                "getItemId", "getView" }) {
            boolean found = false;
            for (Method m : a.getDeclaredMethods()) {
                if (m.getName().equals(mn)) {
                    found = true;
                    break;
                }
            }
            assertTrue("TreeFilelistAdapter." + mn + "() missing", found);
        }
        // getItem returns Integer (boxed show-list index), NOT
        // TreeFilelistItem — the app call sites depend on this
        Method gi = a.getDeclaredMethod("getItem", int.class);
        assertEquals(Integer.class, gi.getReturnType());
        // ViewHolder 13 fields, package-private static
        Class<?> vh = Class.forName(a.getName() + "$ViewHolder");
        assertTrue(Modifier.isStatic(vh.getModifiers()));
        assertEquals(13, vh.getDeclaredFields().length);
    }

    // ---- ContentProviderUtil shape (behaviour device-gated) ----

    @Test
    public void contentProviderUtilKeepsItsStaticSurface() throws Exception {
        Class<?> u = Class.forName(
                "com.sentaroh.android.Utilities.ContentProviderUtil");
        u.getMethod("getFilePath", android.content.Context.class,
                String.class, android.net.Uri.class);
        // ONE declared field: the private static slf4j log
        assertEquals(1, u.getDeclaredFields().length);
        // private statics getIdFromUri/clearCacheFile exist
        boolean idFromUri = false, clearCache = false;
        for (Method m : u.getDeclaredMethods()) {
            if (m.getName().equals("getIdFromUri")) {
                idFromUri = true;
            } else if (m.getName().equals("clearCacheFile")) {
                clearCache = true;
            }
        }
        assertTrue("getIdFromUri missing", idFromUri);
        assertTrue("clearCacheFile missing", clearCache);
    }
}
