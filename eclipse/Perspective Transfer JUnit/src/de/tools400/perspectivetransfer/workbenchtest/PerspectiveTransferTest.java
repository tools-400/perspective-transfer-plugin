/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.workbenchtest;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.internal.registry.PerspectiveDescriptor;
import org.eclipse.ui.internal.registry.PerspectiveRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import de.tools400.perspectivetransfer.model.SavedPerspective;
import de.tools400.perspectivetransfer.transfer.ImportResult;
import de.tools400.perspectivetransfer.transfer.PerspectiveFiles;

/**
 * Exports and imports perspectives, that are saved with a name of their own.
 */
@SuppressWarnings("restriction")
public class PerspectiveTransferTest extends AbstractPerspectiveTest {

    private static final String MISSING_VIEW = "org.example.missing";

    private static final String FIRST = "Erste Übersicht - Test";
    private static final String SECOND = "Second / 50% = Test";

    private static final String OTHER_PREFERENCE = "de.tools400.perspectivetransfer.test.other";

    @Before
    public void setUp() {
        deletePerspectives();
    }

    @After
    public void tearDown() {
        deletePerspectives();
        getWorkbenchNode().remove(OTHER_PREFERENCE);
    }

    @Test
    public void testOnlySavedPerspectivesAreListed() throws Exception {
        // Other tests may have saved perspectives, too.
        List<String> others = transfer.getSavedPerspectives();
        assertFalse(others.contains(FIRST) || others.contains(SECOND));
        savePerspective(SECOND);
        savePerspective(FIRST);
        List<String> perspectives = transfer.getSavedPerspectives();
        perspectives.removeAll(others);
        assertEquals(Arrays.asList(FIRST, SECOND), perspectives);
    }

    @Test
    public void testExportWritesOnlySelectedPerspectives() throws Exception {
        savePerspective(FIRST);
        savePerspective(SECOND);
        getWorkbenchNode().put(OTHER_PREFERENCE, "exported");

        transfer.exportPerspectives(Collections.singletonList(SECOND), file);

        assertEquals(Collections.singletonList(SECOND), getNames(PerspectiveFiles.read(file)));
        assertFalse(readContent().contains(OTHER_PREFERENCE));
    }

    @Test
    public void testExportLeavesNoPreferencesBehind() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        assertNoPerspectivePreferences();
    }

    @Test
    public void testExportWithoutSelectionIsRejected() throws Exception {
        try {
            transfer.exportPerspectives(Collections.emptyList(), file);
            fail("An export without perspectives would write all preferences.");
        } catch (IllegalArgumentException e) {
            assertFalse(file.exists());
        }
    }

    @Test
    public void testExportOfUnknownPerspectiveFails() throws Exception {
        savePerspective(FIRST);
        try {
            transfer.exportPerspectives(Arrays.asList(FIRST, SECOND), file);
            fail("The file would not have all of the perspectives.");
        } catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(SECOND));
            assertFalse(e.getMessage(), e.getMessage().contains(FIRST));
        }
        assertFalse(file.exists());
        assertNoPerspectivePreferences();
    }

    @Test
    public void testFailedExportKeepsExistingFile() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        String content = readContent();

        // Another program has the file open and locked.
        try (RandomAccessFile otherProgram = new RandomAccessFile(file, "rw"); FileLock lock = otherProgram.getChannel().lock()) {
            transfer.exportPerspectives(Collections.singletonList(FIRST), file);
            fail("The file must be locked.");
        } catch (IOException e) {
            assertAccessDeniedMessage(e);
        }

        assertTrue("The file must not be changed.", content.equals(readContent()));
        assertArrayEquals("no temporary files", new String[] { file.getName() }, folder.getRoot().list());
    }

    @Test
    public void testExportToReadOnlyFileFails() throws Exception {
        savePerspective(FIRST);
        assertTrue(file.createNewFile() && file.setReadOnly());
        try {
            transfer.exportPerspectives(Collections.singletonList(FIRST), file);
            fail("The file is read-only.");
        } catch (IOException e) {
            assertAccessDeniedMessage(e);
        } finally {
            assertTrue(file.setWritable(true));
        }
        assertEquals(0, file.length());
    }

    @Test
    public void testExportToInvalidFileNameFails() throws Exception {
        savePerspective(FIRST);
        try {
            transfer.exportPerspectives(Collections.singletonList(FIRST), new File(folder.getRoot(), "a?.epf"));
            fail("Windows does not allow this name.");
        } catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("a?.epf"));
        }
        assertNoPerspectivePreferences();
    }

    @Test
    public void testExportReplacesExistingFile() throws Exception {
        savePerspective(FIRST);
        savePerspective(SECOND);
        transfer.exportPerspectives(Arrays.asList(FIRST, SECOND), file);
        transfer.exportPerspectives(Collections.singletonList(SECOND), file);
        assertEquals(Collections.singletonList(SECOND), getNames(PerspectiveFiles.read(file)));
        assertArrayEquals("no temporary files", new String[] { file.getName() }, folder.getRoot().list());
    }

    @Test
    public void testImportCreatesPerspective() throws Exception {
        savePerspective(FIRST);
        savePerspective(SECOND);
        transfer.exportPerspectives(Arrays.asList(FIRST, SECOND), file);
        deletePerspectives();
        assertNull(registry.findPerspectiveWithLabel(FIRST));

        ImportResult result = transfer.importPerspectives(readPerspective(FIRST));

        assertEquals(Collections.singletonList(FIRST), result.getImported());
        assertEquals(Collections.emptyList(), result.getFailed());
        assertNotNull(registry.findPerspectiveWithLabel(FIRST));
        assertNull("not selected", registry.findPerspectiveWithLabel(SECOND));
        assertNoPerspectivePreferences();
    }

    @Test
    public void testImportedPerspectiveHasLayout() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        deletePerspectives();
        assertNull("the base perspective must not show the view", page.findView(VIEW));

        transfer.importPerspectives(readPerspective(FIRST));
        page.setPerspective(registry.findPerspectiveWithLabel(FIRST));

        assertNotNull(page.findView(VIEW));
    }

    @Test
    public void testImportReplacesPerspectiveOfSameName() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        IPerspectiveDescriptor replaced = registry.findPerspectiveWithLabel(FIRST);

        ImportResult result = transfer.importPerspectives(readPerspective(FIRST));

        assertEquals(Collections.singletonList(FIRST), result.getImported());
        assertNotSame(replaced, registry.findPerspectiveWithLabel(FIRST));
        assertEquals(1, Collections.frequency(transfer.getSavedPerspectives(), FIRST));
    }

    @Test
    public void testImportIgnoresOtherPreferences() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        String content = readContent() + "\n/instance/" + WORKBENCH_NODE + "/" + OTHER_PREFERENCE + "=imported\n";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.ISO_8859_1));

        transfer.importPerspectives(readPerspective(FIRST));

        assertNull(getWorkbenchNode().get(OTHER_PREFERENCE, null));
    }

    @Test
    public void testExportOfEclipseIsRead() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        String content = "\\!/=\n/instance/org.example/a=b\n@org.example=1.0.0\n" + readContent();
        Files.write(file.toPath(), content.getBytes(StandardCharsets.ISO_8859_1));

        assertEquals(Collections.singletonList(FIRST), getNames(PerspectiveFiles.read(file)));
    }

    @Test
    public void testOpenViewsOfFileAreRead() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);

        SavedPerspective perspective = PerspectiveFiles.read(file).get(0);

        assertTrue(perspective.getOpenViews().toString(), perspective.getOpenViews().contains(VIEW));
        assertEquals(Collections.emptyList(), transfer.getMissingViews(perspective.getOpenViews()));
    }

    @Test
    public void testMissingViewsAreLeftOut() throws Exception {
        savePerspective(FIRST);
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);
        assertTrue(readContent().contains(VIEW));
        Files.write(file.toPath(), readContent().replace(VIEW, MISSING_VIEW).getBytes(StandardCharsets.ISO_8859_1));
        List<SavedPerspective> perspectives = readPerspective(FIRST);
        assertEquals(Collections.singletonList(MISSING_VIEW), transfer.getMissingViews(perspectives.get(0).getOpenViews()));

        ImportResult result = transfer.importPerspectives(perspectives);
        page.setPerspective(registry.findPerspectiveWithLabel(FIRST));
        transfer.exportPerspectives(Collections.singletonList(FIRST), file);

        assertEquals(Collections.singletonList(FIRST), result.getImported());
        assertNull(page.findViewReference(MISSING_VIEW));
        // The menu 'Show View' of the perspective still has the ID of the view:
        // Eclipse ignores it there.
        assertFalse(readPerspective(FIRST).get(0).getLayout().contains("elementId=\"" + MISSING_VIEW));
        assertNotNull("the other views are still there", page.findViewReference(IPageLayout.ID_PROJECT_EXPLORER));
    }

    @Test
    public void testMissingViewsAreFound() {
        assertEquals(Collections.singletonList(MISSING_VIEW), transfer.getMissingViews(Arrays.asList(VIEW, MISSING_VIEW)));
    }

    @Test
    public void testFileWithoutPerspectives() throws Exception {
        Files.write(file.toPath(), "/instance/org.example/a=b\nfile_export_version=3.0\n".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(Collections.emptyList(), PerspectiveFiles.read(file));
    }

    @Test(expected = IOException.class)
    public void testDamagedLayoutIsRejected() throws Exception {
        String content = "/instance/" + WORKBENCH_NODE + "/a" + KEY_SUFFIX + "=<damaged\nfile_export_version=3.0\n";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.ISO_8859_1));
        PerspectiveFiles.read(file);
    }

    @Test
    public void testOpenPerspectiveIsFound() throws Exception {
        savePerspective(FIRST);
        assertFalse(transfer.isOpen(FIRST));
        page.setPerspective(registry.findPerspectiveWithLabel(FIRST));
        assertTrue(transfer.isOpen(FIRST));
    }

    /**
     * The message has to name the file of the user and the possible reasons,
     * not the temporary file.
     */
    private void assertAccessDeniedMessage(IOException anException) {
        String message = anException.getMessage();
        assertTrue(message, message.contains(file.getPath()));
        assertFalse(message, message.contains(".tmp"));
        assertTrue(message, message.contains("read-only"));
    }

    /**
     * Saves the resource perspective with an additional view, like 'Save
     * Perspective As...', and closes it. The API clonePerspective() is not
     * implemented in Eclipse 4.
     */
    private void savePerspective(String aName) throws PartInitException {
        IPerspectiveDescriptor base = registry.findPerspectiveWithId(BASE_PERSPECTIVE);
        page.setPerspective(base);
        page.showView(VIEW);
        page.savePerspectiveAs(((PerspectiveRegistry)registry).createPerspective(aName, (PerspectiveDescriptor)base));
        resetToBasePerspective();
    }

    private void deletePerspectives() {
        resetToBasePerspective();
        for (String name : Arrays.asList(FIRST, SECOND)) {
            IPerspectiveDescriptor perspective = registry.findPerspectiveWithLabel(name);
            if (perspective != null) {
                registry.deletePerspective(perspective);
            }
        }
    }

    private static List<String> getNames(List<SavedPerspective> somePerspectives) {
        return somePerspectives.stream().map(SavedPerspective::getName).collect(Collectors.toList());
    }
}
