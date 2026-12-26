/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;

import org.junit.Test;

import de.tools400.perspectivetransfer.model.PerspectiveLayouts;

public class PerspectiveLayoutsTest {

    @Test
    public void testOpenViewsAreReturnedSorted() throws IOException {
        assertOpenViews(placeholder("org.example.b", "") + placeholder("org.example.a", ""), "org.example.a", "org.example.b");
    }

    @Test
    public void testNestedViewsAreReturned() throws IOException {
        String stack = "<children xsi:type=\"basic:PartStack\" elementId=\"stack\">" + placeholder("org.example.a", "") + "</children>";
        assertOpenViews("<children xsi:type=\"basic:PartSashContainer\">" + stack + "</children>", "org.example.a");
    }

    @Test
    public void testClosedViewsAreIgnored() throws IOException {
        assertOpenViews(placeholder("org.example.closed", "toBeRendered=\"false\"") + placeholder("org.example.open", "toBeRendered=\"true\""),
            "org.example.open");
    }

    @Test
    public void testSecondaryIdIsRemoved() throws IOException {
        assertOpenViews(placeholder("org.example.a:1", "") + placeholder("org.example.a:2", ""), "org.example.a");
    }

    @Test
    public void testEditorAreaAndWildcardsAreNoViews() throws IOException {
        assertOpenViews(placeholder("org.eclipse.ui.editorss", "") + placeholder("org.example.*", "") + placeholder("org.example.b:*", ""));
    }

    @Test
    public void testOtherElementsAreNoViews() throws IOException {
        assertOpenViews("<children xsi:type=\"basic:PartStack\" elementId=\"org.example.stack\"/>");
    }

    @Test
    public void testRemovedViewIsGone() throws IOException {
        String layout = layout(stack("s", "a", view("a", "org.example.a", "") + view("b", "org.example.b", "")));
        String changed = PerspectiveLayouts.removeViews(layout, "org.example.a"::equals);
        assertFalse(changed, changed.contains("org.example.a"));
        assertFalse("the selection is removed, too", changed.contains("selectedElement"));
        assertEquals("[org.example.b]", PerspectiveLayouts.getOpenViews(changed).toString());
        assertFalse(changed, changed.contains("toBeRendered"));
    }

    @Test
    public void testClosedViewIsRemovedWithAllSecondaryIds() throws IOException {
        String closed = "toBeRendered=\"false\"";
        String layout = layout(
            stack("s", "b", view("a", "org.example.a", closed) + view("c", "org.example.a:1", closed) + view("b", "org.example.b", "")));
        String changed = PerspectiveLayouts.removeViews(layout, "org.example.a"::equals);
        assertFalse(changed, changed.contains("org.example.a"));
        assertTrue("the selection is kept", changed.contains("selectedElement=\"b\""));
    }

    @Test
    public void testEmptyFoldersAreHidden() throws IOException {
        String closed = "toBeRendered=\"false\"";
        String empty = sash("inner", "s1", stack("s1", "a", view("a", "org.example.a", "") + view("c", "org.example.c", closed)));
        String layout = layout(sash("outer", "inner", empty + stack("s2", "b", view("b", "org.example.b", ""))));
        String changed = PerspectiveLayouts.removeViews(layout, "org.example.a"::equals);
        assertTrue(changed, isHidden(changed, "s1") && isHidden(changed, "inner"));
        assertFalse(changed, isHidden(changed, "outer") || isHidden(changed, "s2"));
        assertFalse("hidden elements must not be selected", changed.contains("selectedElement=\"inner\""));
        assertTrue(changed, changed.contains("selectedElement=\"b\""));
    }

    @Test
    public void testChangedLayoutIsAscii() throws IOException {
        String layout = layout("<tags>\u00DCbersicht &#x20AC; &lt;&amp;</tags>" + view("a", "org.example.a", ""));
        String changed = PerspectiveLayouts.removeViews(layout, "org.example.a"::equals);
        assertTrue(changed, StandardCharsets.US_ASCII.newEncoder().canEncode(changed));
        assertTrue(changed, changed.contains("&#220;bersicht &#8364; &lt;&amp;"));
    }

    @Test
    public void testLayoutWithoutRemovedViewsIsUnchanged() throws IOException {
        String layout = layout(view("a", "org.example.a", ""));
        assertSame(layout, PerspectiveLayouts.removeViews(layout, view -> false));
    }

    @Test
    public void testPerspectiveIdIsReturned() throws IOException {
        assertEquals("org.example.perspective", PerspectiveLayouts.getPerspectiveId(layout(view("a", "org.example.a", ""))));
        assertEquals("", PerspectiveLayouts.getPerspectiveId("<perspective/>"));
    }

    @Test
    public void testPerspectiveIsRenamed() throws IOException {
        String layout = layout(view("a", "org.example.a", ""));
        String changed = PerspectiveLayouts.rename(PerspectiveLayouts.rename(layout, "First"), "\u00DCbersicht \"<1>\"");
        assertTrue(changed, changed.contains(" label=\"&#220;bersicht &quot;&lt;1&gt;&quot;\""));
        assertFalse(changed, changed.contains("First"));
        assertEquals("[org.example.a]", PerspectiveLayouts.getOpenViews(changed).toString());
    }

    @Test(expected = IOException.class)
    public void testInvalidLayoutIsRejected() throws IOException {
        PerspectiveLayouts.getOpenViews("<advanced:Perspective");
    }

    @Test(expected = IOException.class)
    public void testEmptyLayoutIsRejected() throws IOException {
        PerspectiveLayouts.getOpenViews("");
    }

    @Test
    public void testDoctypeIsRejected() {
        try {
            PerspectiveLayouts.getOpenViews("<!DOCTYPE a [<!ENTITY b SYSTEM \"file:///c:/b.txt\">]><a>&b;</a>");
        } catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("DOCTYPE"));
            return;
        }
        throw new AssertionError("The DOCTYPE was accepted.");
    }

    private static void assertOpenViews(String aContent, String... someExpectedViews) throws IOException {
        assertEquals(Arrays.asList(someExpectedViews), new ArrayList<>(PerspectiveLayouts.getOpenViews(layout(aContent))));
    }

    private static String layout(String aContent) {
        return "<?xml version=\"1.0\" encoding=\"ASCII\"?>\n<advanced:Perspective xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
            + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
            + " xmlns:advanced=\"http://www.eclipse.org/ui/2010/UIModel/application/ui/advanced\""
            + " xmlns:basic=\"http://www.eclipse.org/ui/2010/UIModel/application/ui/basic\" elementId=\"org.example.perspective\">" + aContent
            + "</advanced:Perspective>";
    }

    private static boolean isHidden(String aLayout, String anId) {
        return Pattern.compile("<children [^>]*toBeRendered=\"false\"[^>]*xmi:id=\"" + anId + "\"").matcher(aLayout).find();
    }

    private static String sash(String anId, String aSelectedId, String aContent) {
        return "<children xsi:type=\"basic:PartSashContainer\" xmi:id=\"" + anId + "\" selectedElement=\"" + aSelectedId + "\">" + aContent
            + "</children>";
    }

    private static String stack(String anId, String aSelectedId, String aContent) {
        return "<children xsi:type=\"basic:PartStack\" xmi:id=\"" + anId + "\" selectedElement=\"" + aSelectedId + "\">" + aContent + "</children>";
    }

    private static String view(String anId, String aViewId, String anAttribute) {
        return placeholder(aViewId, "xmi:id=\"" + anId + "\" " + anAttribute);
    }

    private static String placeholder(String anId, String anAttribute) {
        return "<children xsi:type=\"advanced:Placeholder\" elementId=\"" + anId + "\" " + anAttribute + "/>";
    }
}
