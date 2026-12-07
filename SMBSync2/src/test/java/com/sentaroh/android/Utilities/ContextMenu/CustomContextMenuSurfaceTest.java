package com.sentaroh.android.Utilities.ContextMenu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase22 behaviour-freeze oracle for the CustomContextMenu cluster's
 * JVM-safe surface (com.sentaroh.android.Utilities.ContextMenu —
 * aar-binary until this phase ports it to source). Written RED-FIRST
 * against classpath-shadowing mutants; transcript + XML retained under
 * .verify/phase22/red-first/; tracked copy in the notes.
 *
 * The menu builder and items are pure-Java shapes (Resources only
 * feeds strings/drawables at the call sites); the FRAGMENT and
 * ADAPTER are Android-bound (LayoutInflater/DialogFragment) so they
 * are pinned structurally, phase21 ShapeTest precedent.
 *
 * Bytecode-recovered facts (census notes/phase22-census.md):
 * - CustomContextMenuItem: public final CharSequence text, public
 *   final Drawable image, public boolean menu_enabled=true, FOUR
 *   ctors (Resources,int,int / Resources,CharSequence,int /
 *   Resources,int,int,boolean / Resources,CharSequence,int,boolean);
 * - CustomContextMenu: SIX addMenuItem overloads + FOUR createMenu
 *   overloads, ctor (Resources, FragmentManager), setOnClickListener
 *   appends (list, not single) — call sites rely on the fluent
 *   addMenuItem-return-this chain;
 * - colour literals live in the ADAPTER's getView (device-gated):
 *   enabled text -16777216 (0xFF000000 black), disabled -7829368
 *   (0xFF888888 grey) — TEXT colours, pinned via the ldc census.
 */
public class CustomContextMenuSurfaceTest {

    // ---- CustomContextMenuItem ----

    @Test
    public void itemFieldsArePublicFinalTextImagePlusMutableEnabled()
            throws Exception {
        Class<?> it = CustomContextMenuItem.class;
        java.lang.reflect.Field text = it.getField("text");
        assertTrue(Modifier.isPublic(text.getModifiers()));
        assertTrue(Modifier.isFinal(text.getModifiers()));
        assertEquals(CharSequence.class, text.getType());
        java.lang.reflect.Field image = it.getField("image");
        assertTrue(Modifier.isPublic(image.getModifiers()));
        assertTrue(Modifier.isFinal(image.getModifiers()));
        java.lang.reflect.Field en = it.getField("menu_enabled");
        assertTrue(Modifier.isPublic(en.getModifiers()));
        assertTrue("menu_enabled must be mutable",
                !Modifier.isFinal(en.getModifiers()));
        assertEquals(boolean.class, en.getType());
    }

    @Test
    public void itemCtorSurfaceIsTheFrozenFour() throws Exception {
        Class<?> res = android.content.res.Resources.class;
        int resInt3 = 0, resCs3 = 0, resInt4 = 0, resCs4 = 0;
        for (java.lang.reflect.Constructor<?> c : CustomContextMenuItem.class
                .getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 3 && p[0] == res && p[1] == int.class
                    && p[2] == int.class) {
                resInt3++;
            } else if (p.length == 3 && p[0] == res
                    && p[1] == CharSequence.class && p[2] == int.class) {
                resCs3++;
            } else if (p.length == 4 && p[0] == res && p[1] == int.class
                    && p[2] == int.class && p[3] == boolean.class) {
                resInt4++;
            } else if (p.length == 4 && p[0] == res
                    && p[1] == CharSequence.class && p[2] == int.class
                    && p[3] == boolean.class) {
                resCs4++;
            }
        }
        assertEquals("Resources,int,int ctor", 1, resInt3);
        assertEquals("Resources,CharSequence,int ctor", 1, resCs3);
        assertEquals("Resources,int,int,boolean ctor", 1, resInt4);
        assertEquals("Resources,CharSequence,int,boolean ctor", 1, resCs4);
        assertEquals(4,
                CustomContextMenuItem.class.getDeclaredConstructors().length);
    }

    @Test
    public void listenerInterfacesKeepTheirFrozenShapes() throws Exception {
        Class<?> onClick = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuItem$CustomContextMenuOnClickListener");
        Method m = onClick.getDeclaredMethod("onClick", CharSequence.class);
        assertTrue(Modifier.isPublic(m.getModifiers()));
        assertTrue(Modifier.isAbstract(m.getModifiers()));
        Class<?> cleanup = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuItem$CustomContextMenuOnCleanupListener");
        cleanup.getDeclaredMethod("onCleanup");
    }

    // ---- CustomContextMenu builder surface ----

    @Test
    public void menuBuilderHasTheSixAddMenuItemOverloads() throws Exception {
        boolean cs = false, csImg = false, intInt = false,
                boolCs = false, boolCsImg = false, boolIntInt = false;
        for (Method m : CustomContextMenu.class.getDeclaredMethods()) {
            if (!m.getName().equals("addMenuItem")) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0] == CharSequence.class) {
                cs = true;
            } else if (p.length == 2 && p[0] == CharSequence.class
                    && p[1] == int.class) {
                csImg = true;
            } else if (p.length == 2 && p[0] == int.class
                    && p[1] == int.class) {
                intInt = true;
            } else if (p.length == 2 && p[0] == boolean.class
                    && p[1] == CharSequence.class) {
                boolCs = true;
            } else if (p.length == 3 && p[0] == boolean.class
                    && p[1] == CharSequence.class && p[2] == int.class) {
                boolCsImg = true;
            } else if (p.length == 3 && p[0] == boolean.class
                    && p[1] == int.class && p[2] == int.class) {
                boolIntInt = true;
            }
        }
        assertTrue("addMenuItem(CharSequence)", cs);
        assertTrue("addMenuItem(CharSequence,int)", csImg);
        assertTrue("addMenuItem(int,int)", intInt);
        assertTrue("addMenuItem(boolean,CharSequence)", boolCs);
        assertTrue("addMenuItem(boolean,CharSequence,int)", boolCsImg);
        assertTrue("addMenuItem(boolean,int,int)", boolIntInt);
        // fluent: every addMenuItem returns the builder
        for (Method m : CustomContextMenu.class.getDeclaredMethods()) {
            if (m.getName().equals("addMenuItem")) {
                assertEquals("fluent chain must return CustomContextMenu",
                        CustomContextMenu.class, m.getReturnType());
            }
        }
    }

    @Test
    public void menuBuilderHasTheFourCreateMenuOverloads() throws Exception {
        Class<?> cl = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuItem$CustomContextMenuOnCleanupListener");
        boolean strTitle = false, titleCleanup = false, noArg = false,
                cleanupOnly = false;
        for (Method m : CustomContextMenu.class.getDeclaredMethods()) {
            if (!m.getName().equals("createMenu")) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0] == String.class) {
                strTitle = true;
            } else if (p.length == 2 && p[0] == String.class
                    && p[1] == cl) {
                titleCleanup = true;
            } else if (p.length == 0) {
                noArg = true;
            } else if (p.length == 1 && p[0] == cl) {
                cleanupOnly = true;
            }
        }
        assertTrue("createMenu(String)", strTitle);
        assertTrue("createMenu(String,cleanup)", titleCleanup);
        assertTrue("createMenu()", noArg);
        assertTrue("createMenu(cleanup)", cleanupOnly);
    }

    @Test
    public void menuBuilderCtorTakesResourcesAndSupportFragmentManager()
            throws Exception {
        // the androidx reparent of the aar's android/support/v4/app/
        // FragmentManager is the EXPECTED rewrite (standing rule)
        java.lang.reflect.Constructor<?> c =
                CustomContextMenu.class.getDeclaredConstructor(
                        android.content.res.Resources.class,
                        Class.forName("androidx.fragment.app.FragmentManager"));
        assertNotNull(c);
        // setOnClickListener exists and appends to a LIST (multiple
        // handlers legal — call sites register several)
        Method set = CustomContextMenu.class.getDeclaredMethod(
                "setOnClickListener", Class.forName(
                        "com.sentaroh.android.Utilities.ContextMenu."
                                + "CustomContextMenuItem"
                                + "$CustomContextMenuOnClickListener"));
        assertEquals(void.class, set.getReturnType());
    }

    // ---- Fragment structural pins (Android-bound: shape only) ----

    @Test
    public void fragmentSuperIsAndroidxDialogFragment() throws Exception {
        Class<?> f = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuFragment");
        assertEquals("androidx.fragment.app.DialogFragment",
                f.getSuperclass().getName());
        // the dialogue TAG literal is the frozen class-name family
        java.lang.reflect.Field tag = f.getDeclaredField("APPLICATION_TAG");
        tag.setAccessible(true);
        assertEquals("CustomContextMenuFragment", tag.get(null));
        java.lang.reflect.Field dbg = f.getDeclaredField("DEBUG_ENABLE");
        dbg.setAccessible(true);
        assertEquals(false, dbg.get(null));
    }

    @Test
    public void fragmentShowDialogSignatureMatchesTheBuilderCallSite()
            throws Exception {
        Class<?> f = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuFragment");
        f.getDeclaredMethod("showDialog",
                Class.forName("androidx.fragment.app.FragmentManager"),
                f,
                java.util.ArrayList.class,
                java.util.ArrayList.class,
                Class.forName(
                        "com.sentaroh.android.Utilities.ContextMenu."
                                + "CustomContextMenuItem"
                                + "$CustomContextMenuOnCleanupListener"));
        // newInstance(String) factory present
        boolean found = false;
        for (Method m : f.getDeclaredMethods()) {
            if (m.getName().equals("newInstance")
                    && m.getReturnType() == f
                    && m.getParameterTypes().length == 1
                    && m.getParameterTypes()[0] == String.class) {
                found = true;
            }
        }
        assertTrue("newInstance(String) factory missing", found);
    }

    // ---- Adapter structural pins ----

    @Test
    public void adapterSurfaceIsTheCensusShape() throws Exception {
        Class<?> a = Class.forName(
                "com.sentaroh.android.Utilities.ContextMenu."
                        + "CustomContextMenuAdapter");
        assertTrue(android.widget.BaseAdapter.class.isAssignableFrom(a));
        // two fields (mLayoutInflater, mItems)
        assertEquals(2, a.getDeclaredFields().length);
        // methods: addMenuItem, setMenuItemList, getCount, clear,
        // getItem, getItemId, getView — raw decl set (bridges may add
        // none here: getItem returns Object already)
        assertTrue(methodNamed(a, "addMenuItem"));
        assertTrue(methodNamed(a, "setMenuItemList"));
        assertTrue(methodNamed(a, "clear"));
        assertTrue(methodNamed(a, "getView"));
        Class<?> vh = Class.forName(a.getName() + "$ViewHolder");
        // package-private static ViewHolder, 2 fields
        int vm = vh.getModifiers();
        assertTrue(!Modifier.isPublic(vm) && !Modifier.isPrivate(vm));
        assertTrue(Modifier.isStatic(vm));
        assertEquals(2, vh.getDeclaredFields().length);
    }

    private static boolean methodNamed(Class<?> c, String name) {
        for (Method m : c.getDeclaredMethods()) {
            if (m.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }
}
