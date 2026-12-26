/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.workbenchtest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Collections;

import org.eclipse.e4.ui.model.application.MApplication;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PartInitException;
import org.junit.Test;

import de.tools400.perspectivetransfer.model.SavedPerspective;
import de.tools400.perspectivetransfer.transfer.ImportResult;

/**
 * Exports and imports perspectives of a plug-in, that are saved with their own
 * name. An import changes such a perspective until the restart, so that each
 * test has its own one in the fragment.
 */
public class PluginPerspectiveTransferTest extends AbstractPerspectiveTest {

    private static final String ID_PREFIX = "de.tools400.perspectivetransfer.test.";
    private static final String CUSTOMIZED = ID_PREFIX + "customized";
    private static final String UNCHANGED = ID_PREFIX + "unchanged";
    private static final String TRANSLATED = ID_PREFIX + "translated";
    private static final String REJECTED = ID_PREFIX + "rejected";

    @Test
    public void testImportReplacesCustomizedPerspective() throws Exception {
        String name = getLabel(CUSTOMIZED);
        customizePerspective(CUSTOMIZED, true);
        transfer.exportPerspectives(Collections.singletonList(name), file);
        customizePerspective(CUSTOMIZED, false);
        assertFalse(isViewShown(CUSTOMIZED));

        ImportResult result = transfer.importPerspectives(readPerspective(name));

        assertEquals(Collections.singletonList(name), result.getImported());
        assertTrue(isViewShown(CUSTOMIZED));
        page.resetPerspective();
        assertTrue("after a reset", isViewVisible());
        transfer.exportPerspectives(Collections.singletonList(name), file);
        assertTrue("exported again", readPerspective(name).get(0).getOpenViews().contains(VIEW));
        assertEquals(1, countLayouts(CUSTOMIZED));
    }

    @Test
    public void testImportReplacesUnchangedPerspective() throws Exception {
        String name = getLabel(UNCHANGED);
        customizePerspective(UNCHANGED, true);
        transfer.exportPerspectives(Collections.singletonList(name), file);
        registry.revertPerspective(registry.findPerspectiveWithId(UNCHANGED));
        assertFalse(isViewShown(UNCHANGED));

        // The second import replaces the perspective of the first one.
        for (int i = 0; i < 2; i++) {
            ImportResult result = transfer.importPerspectives(readPerspective(name));
            assertEquals(Collections.singletonList(name), result.getImported());
            assertTrue(isViewShown(UNCHANGED));
            assertEquals(1, countLayouts(UNCHANGED));
        }
    }

    @Test
    public void testImportFindsPerspectiveOfOtherLanguage() throws Exception {
        String name = getLabel(TRANSLATED);
        String otherName = "Other Language - Test";
        customizePerspective(TRANSLATED, true);
        transfer.exportPerspectives(Collections.singletonList(name), file);
        registry.revertPerspective(registry.findPerspectiveWithId(TRANSLATED));
        String layout = readPerspective(name).get(0).getLayout().replace("label=\"" + name, "label=\"" + otherName);
        assertTrue(layout, layout.contains(otherName));

        SavedPerspective perspective = new SavedPerspective(otherName, layout);
        assertEquals(name, transfer.getReplacedName(perspective));

        ImportResult result = transfer.importPerspectives(Collections.singletonList(perspective));

        assertEquals("the name in this RDi", Collections.singletonList(name), result.getImported());
        assertNotNull(registry.findPerspectiveWithLabel(name));
        assertNull(registry.findPerspectiveWithLabel(otherName));
        assertTrue(transfer.getSavedPerspectives().contains(name));
        assertFalse(transfer.getSavedPerspectives().contains(otherName));
        assertTrue(isViewShown(TRANSLATED));
    }

    @Test
    public void testRejectedLayoutKeepsOldPerspective() throws Exception {
        String name = getLabel(REJECTED);
        customizePerspective(REJECTED, true);
        transfer.exportPerspectives(Collections.singletonList(name), file);
        String layout = readPerspective(name).get(0).getLayout().replace("</advanced:Perspective>", "<unknown/></advanced:Perspective>");
        assertTrue(layout, layout.contains("<unknown/>"));

        ImportResult result = transfer.importPerspectives(Collections.singletonList(new SavedPerspective(name, layout)));

        assertEquals(Collections.singletonList(name), result.getFailed());
        assertEquals(Collections.emptyList(), result.getImported());
        assertTrue(isViewShown(REJECTED));
        assertEquals(1, countLayouts(REJECTED));
    }

    /**
     * Saves a perspective of a plug-in under its own name, with or without an
     * additional view, and closes it.
     */
    private void customizePerspective(String anId, boolean isViewShown) throws PartInitException {
        IPerspectiveDescriptor perspective = registry.findPerspectiveWithId(anId);
        page.setPerspective(perspective);
        if (isViewShown) {
            page.showView(VIEW);
        } else {
            page.hideView(page.findViewReference(VIEW));
        }
        page.savePerspectiveAs(perspective);
        resetToBasePerspective();
    }

    /**
     * Opens a perspective and returns, whether it has the additional view.
     */
    private boolean isViewShown(String anId) {
        resetToBasePerspective();
        page.setPerspective(registry.findPerspectiveWithId(anId));
        return isViewVisible();
    }

    /**
     * Returns, whether the additional view is visible. A reference is not
     * enough: Eclipse 4.6 (RDi 9.6) has one for a placeholder, too.
     */
    private boolean isViewVisible() {
        IViewPart view = page.findView(VIEW);
        return view != null && page.isPartVisible(view);
    }

    private String getLabel(String anId) {
        return registry.findPerspectiveWithId(anId).getLabel();
    }

    private long countLayouts(String anId) {
        return workbench.getService(MApplication.class).getSnippets().stream().filter(layout -> anId.equals(layout.getElementId())).count();
    }
}
