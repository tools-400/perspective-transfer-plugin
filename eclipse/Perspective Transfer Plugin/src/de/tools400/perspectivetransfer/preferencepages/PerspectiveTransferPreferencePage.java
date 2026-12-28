/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.preferencepages;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.jface.window.Window;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.osgi.service.prefs.BackingStoreException;

import de.tools400.perspectivetransfer.Messages;
import de.tools400.perspectivetransfer.PerspectiveTransferPlugin;
import de.tools400.perspectivetransfer.dialogs.ImportPerspectivesDialog;
import de.tools400.perspectivetransfer.swt.CheckTable;
import de.tools400.perspectivetransfer.swt.FileField;
import de.tools400.perspectivetransfer.transfer.PerspectiveTransfer;

/**
 * Preference page, that exports saved perspectives to a file and opens the
 * dialog, that imports them.
 */
public class PerspectiveTransferPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {

    private static final int COLUMN_WEIGHT = 100;
    private static final String LIST_SEPARATOR = ", "; //$NON-NLS-1$

    private PerspectiveTransfer transfer;

    private CheckTable<String> table;
    private FileField fileField;
    private Button exportButton;
    private Button importButton;

    public PerspectiveTransferPreferencePage() {
        setDescription(Messages.Description_preference_page);
        noDefaultAndApplyButton();
    }

    @Override
    public void init(IWorkbench aWorkbench) {
        transfer = new PerspectiveTransfer(aWorkbench);
    }

    @Override
    protected Control createContents(Composite aParent) {

        Composite main = new Composite(aParent, SWT.NONE);
        GridLayout layout = new GridLayout(1, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        main.setLayout(layout);

        createExportGroup(main);
        createImportGroup(main);
        setSameWidth(fileField.getBrowseButton(), exportButton, importButton);
        refresh();

        return main;
    }

    private void createExportGroup(Composite aParent) {

        Group group = new Group(aParent, SWT.NONE);
        group.setText(Messages.Label_Group_Export);
        group.setLayout(new GridLayout(1, false));
        group.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        table = new CheckTable<>(group, String.class, this::updateExportButton);
        table.addColumn(Messages.Label_Column_Perspective, COLUMN_WEIGHT, name -> name);

        fileField = new FileField(group, Messages.Label_To_file_colon, SWT.SAVE, this::updateExportButton);

        exportButton = new Button(group, SWT.PUSH);
        exportButton.setText(Messages.Label_Export);
        exportButton.setLayoutData(new GridData(SWT.END, SWT.CENTER, false, false));
        exportButton.addListener(SWT.Selection, event -> exportPerspectives());
    }

    private void createImportGroup(Composite aParent) {

        Group group = new Group(aParent, SWT.NONE);
        group.setText(Messages.Label_Group_Import);
        group.setLayout(new GridLayout(2, false));
        group.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Label label = new Label(group, SWT.WRAP);
        label.setText(Messages.Label_Import_perspectives);
        label.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        importButton = new Button(group, SWT.PUSH);
        importButton.setText(Messages.Label_Import_dots);
        importButton.addListener(SWT.Selection, event -> importPerspectives());
    }

    /**
     * Gives the buttons the width of the widest of them.
     *
     * @param someButtons - buttons in parents with a grid layout
     */
    private static void setSameWidth(Button... someButtons) {

        int width = 0;
        for (Button button : someButtons) {
            width = Math.max(width, button.computeSize(SWT.DEFAULT, SWT.DEFAULT).x);
        }

        for (Button button : someButtons) {
            GridData data = (GridData)button.getLayoutData();
            if (data == null) {
                data = new GridData();
                button.setLayoutData(data);
            }
            data.widthHint = width;
        }
    }

    /**
     * Shows the saved perspectives of the workspace.
     */
    private void refresh() {

        List<String> perspectives = Collections.emptyList();
        String error = null;
        try {
            perspectives = transfer.getSavedPerspectives();
        } catch (BackingStoreException e) {
            PerspectiveTransferPlugin.getDefault().logError("Could not read the saved perspectives.", e); //$NON-NLS-1$
            error = NLS.bind(Messages.Error_Cannot_read_perspectives_A, e.getLocalizedMessage());
        }

        table.setRows(perspectives, false);
        setErrorMessage(error);
        setMessage(perspectives.isEmpty() ? Messages.Label_No_saved_perspectives : null, INFORMATION);
    }

    private void updateExportButton() {
        exportButton.setEnabled(!table.getCheckedRows().isEmpty() && !fileField.isEmpty());
    }

    private void exportPerspectives() {

        File file = fileField.getFile();
        if (!isValid(file) || !confirmReplace(file)) {
            return;
        }

        List<String> names = table.getCheckedRows();
        try {
            transfer.exportPerspectives(names, file);
            MessageDialog.openInformation(getShell(), Messages.Title_Export_perspectives,
                NLS.bind(Messages.Info_Exported_A_B, file, String.join(LIST_SEPARATOR, names)));
        } catch (CoreException | IOException e) {
            PerspectiveTransferPlugin.getDefault().logError("Could not export perspectives.", e); //$NON-NLS-1$
            showExportError(NLS.bind(Messages.Error_Cannot_export_A, e.getLocalizedMessage()));
        }
    }

    private boolean isValid(File aFile) {
        if (!aFile.isAbsolute() || aFile.isDirectory()) {
            showExportError(Messages.Error_Full_path_required);
            return false;
        }
        File folder = aFile.getParentFile();
        if (folder == null || !folder.isDirectory()) {
            showExportError(NLS.bind(Messages.Error_Folder_not_found_A, folder == null ? aFile : folder));
            return false;
        }
        return true;
    }

    private boolean confirmReplace(File aFile) {
        return !aFile.exists()
            || MessageDialog.openQuestion(getShell(), Messages.Title_Export_perspectives, NLS.bind(Messages.Question_Replace_file_A, aFile));
    }

    private void showExportError(String aMessage) {
        MessageDialog.openError(getShell(), Messages.Title_Export_perspectives, aMessage);
    }

    private void importPerspectives() {
        if (new ImportPerspectivesDialog(getShell(), transfer).open() == Window.OK) {
            refresh();
        }
    }
}
