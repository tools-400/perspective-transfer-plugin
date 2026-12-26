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
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.BooleanSupplier;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.PlatformUI;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.tools400.perspectivetransfer.dialogs.ImportPerspectivesDialog;
import de.tools400.perspectivetransfer.transfer.PerspectiveTransfer;

/**
 * Opens the import dialog in a running workbench. JUnit Plug-in Test, that runs
 * in the UI thread.
 */
public class ImportPerspectivesDialogTest {

    private static final int TIMEOUT = 20_000;
    private static final int SETTLE_TIME = 1_000;

    private static final String LAYOUT = "<advanced\\:Perspective xmlns\\:advanced\\=\"http\\://www.eclipse.org/ui/2010/UIModel/application/ui/advanced\""
        + " elementId\\=\"org.example.perspective\" label\\=\"Example\"/>";

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Display display;
    private TestDialog dialog;
    private Text pathText;
    private Table table;

    @Before
    public void setUp() {
        display = Display.getCurrent();
        dialog = new TestDialog();
        dialog.setBlockOnOpen(false);
        dialog.open();
        pathText = find(dialog.getShell(), Text.class);
        table = find(dialog.getShell(), Table.class);
    }

    @After
    public void tearDown() {
        dialog.close();
    }

    @Test
    public void testFileIsReadInBackground() throws Exception {
        pathText.setText(createFile("one.epf", "One", "Two").getPath());
        assertEquals("The UI thread must not read the file.", 0, table.getItemCount());
        assertFalse(dialog.getImportButton().isEnabled());

        waitUntil(() -> table.getItemCount() == 2);

        assertEquals("One", table.getItem(0).getText());
        assertTrue(table.getItem(0).getChecked());
        assertTrue(dialog.getImportButton().isEnabled());
    }

    @Test
    public void testLastPathWins() throws Exception {
        File one = createFile("one.epf", "One");
        File two = createFile("two.epf", "Two", "Three");

        pathText.setText(one.getPath());
        pathText.setText(two.getPath());
        waitUntil(() -> table.getItemCount() > 0);
        settle();

        assertEquals(2, table.getItemCount());
        assertEquals("Three", table.getItem(0).getText());
    }

    @Test
    public void testChangedPathRemovesPerspectives() throws Exception {
        pathText.setText(createFile("one.epf", "One").getPath());
        waitUntil(() -> table.getItemCount() == 1);

        pathText.setText(new File(folder.getRoot(), "missing.epf").getPath());

        assertEquals("The perspectives of the old file must not be imported.", 0, table.getItemCount());
        assertFalse(dialog.getImportButton().isEnabled());
        waitUntil(() -> dialog.getErrorMessage() != null);
    }

    @Test
    public void testDialogCanBeClosedWhileFileIsRead() throws Exception {
        pathText.setText(createFile("one.epf", "One").getPath());
        dialog.close();
        settle();
        assertTrue(table.isDisposed());
    }

    private File createFile(String aFileName, String... someNames) throws Exception {
        StringBuilder content = new StringBuilder("file_export_version=3.0\n");
        for (String name : someNames) {
            content.append("/instance/org.eclipse.ui.workbench/").append(name).append("_e4persp=").append(LAYOUT).append('\n');
        }
        File file = folder.newFile(aFileName);
        Files.write(file.toPath(), content.toString().getBytes(StandardCharsets.ISO_8859_1));
        return file;
    }

    private void waitUntil(BooleanSupplier aCondition) {
        long end = System.currentTimeMillis() + TIMEOUT;
        while (!aCondition.getAsBoolean()) {
            assertTrue("timeout", System.currentTimeMillis() < end);
            processEvents();
        }
    }

    /** Handles the events for a while, so that a late result would be shown. */
    private void settle() {
        long end = System.currentTimeMillis() + SETTLE_TIME;
        while (System.currentTimeMillis() < end) {
            processEvents();
        }
    }

    private void processEvents() {
        if (!display.readAndDispatch()) {
            // Without the timer, the display could sleep for ever.
            display.timerExec(50, () -> {
            });
            display.sleep();
        }
    }

    /** Returns the first control of a type, that the user can change. */
    private static <T extends Control> T find(Composite aParent, Class<T> aType) {
        T control = findOrNull(aParent, aType);
        assertNotNull(aType.getName(), control);
        return control;
    }

    private static <T extends Control> T findOrNull(Composite aParent, Class<T> aType) {
        for (Control child : aParent.getChildren()) {
            if (aType.isInstance(child) && (child.getStyle() & SWT.READ_ONLY) == 0) {
                return aType.cast(child);
            }
            if (child instanceof Composite) {
                T control = findOrNull((Composite)child, aType);
                if (control != null) {
                    return control;
                }
            }
        }
        return null;
    }

    /** Makes the button 'Import' visible for the tests. */
    private static final class TestDialog extends ImportPerspectivesDialog {

        TestDialog() {
            super(new Shell(Display.getCurrent()), new PerspectiveTransfer(PlatformUI.getWorkbench()));
        }

        Button getImportButton() {
            return getButton(IDialogConstants.OK_ID);
        }

        @Override
        public boolean close() {
            Shell parent = getParentShell();
            boolean isClosed = super.close();
            if (parent != null && !parent.isDisposed()) {
                parent.dispose();
            }
            return isClosed;
        }
    }
}
