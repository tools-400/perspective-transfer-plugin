/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.dialogs;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import de.tools400.perspectivetransfer.Messages;
import de.tools400.perspectivetransfer.PerspectiveTransferPlugin;
import de.tools400.perspectivetransfer.model.SavedPerspective;
import de.tools400.perspectivetransfer.swt.CheckTable;
import de.tools400.perspectivetransfer.swt.FileField;
import de.tools400.perspectivetransfer.transfer.ImportResult;
import de.tools400.perspectivetransfer.transfer.PerspectiveTransfer;

/**
 * Dialog, that imports perspectives of a file. For each perspective it shows,
 * whether it replaces one of the workspace and how many of its open views do
 * not exist in this RDi and are left out.
 */
public class ImportPerspectivesDialog extends TitleAreaDialog {

    private static final int WEIGHT_PERSPECTIVE = 44;
    private static final int WEIGHT_ACTION = 34;
    private static final int WEIGHT_MISSING_VIEWS = 22;
    private static final int WIDTH_HINT = 660;
    private static final int DETAILS_HEIGHT_HINT = 60;

    /** Time in milliseconds without a change, after which the file is read */
    private static final int READ_DELAY = 300;

    private static final String LIST_SEPARATOR = ", "; //$NON-NLS-1$
    private static final String LINE_SEPARATOR = "\n"; //$NON-NLS-1$
    private static final String PARAGRAPH_SEPARATOR = "\n\n"; //$NON-NLS-1$
    private static final String EMPTY = ""; //$NON-NLS-1$

    private final PerspectiveTransfer transfer;

    private FileField fileField;
    private CheckTable<SavedPerspective> table;
    private Text missingViewsText;

    /** Reads the file of the current path, <code>null</code> without a path */
    private ReadPerspectivesJob job;

    /**
     * Creates the dialog.
     *
     * @param aShell - parent shell
     * @param aTransfer - imports the perspectives
     */
    public ImportPerspectivesDialog(Shell aShell, PerspectiveTransfer aTransfer) {
        super(aShell);
        this.transfer = aTransfer;
        setShellStyle(getShellStyle() | SWT.RESIZE);
        setHelpAvailable(false);
    }

    @Override
    protected void configureShell(Shell aShell) {
        super.configureShell(aShell);
        aShell.setText(Messages.Title_Import_perspectives);
    }

    @Override
    protected Control createDialogArea(Composite aParent) {

        setTitle(Messages.Title_Import_perspectives);
        setMessage(Messages.Description_Import_perspectives);

        Composite area = (Composite)super.createDialogArea(aParent);
        Composite main = new Composite(area, SWT.NONE);
        GridLayout layout = new GridLayout(1, false);
        layout.marginWidth = convertHorizontalDLUsToPixels(IDialogConstants.HORIZONTAL_MARGIN);
        layout.marginHeight = convertVerticalDLUsToPixels(IDialogConstants.VERTICAL_MARGIN);
        main.setLayout(layout);
        GridData mainData = new GridData(SWT.FILL, SWT.FILL, true, true);
        mainData.widthHint = WIDTH_HINT;
        main.setLayoutData(mainData);

        fileField = new FileField(main, Messages.Label_From_file_colon, SWT.OPEN, this::readFile);

        table = new CheckTable<>(main, SavedPerspective.class, this::updateImportButton);
        table.addColumn(Messages.Label_Column_Perspective, WEIGHT_PERSPECTIVE, SavedPerspective::getName);
        table.addColumn(Messages.Label_Column_Action, WEIGHT_ACTION, this::getActionText);
        table.addColumn(Messages.Label_Column_Missing_views, WEIGHT_MISSING_VIEWS, this::getMissingViewsCount);
        table.addSelectionListener(this::showMissingViews);

        new Label(main, SWT.NONE).setText(Messages.Label_Missing_views_colon);
        missingViewsText = new Text(main, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY | SWT.V_SCROLL);
        GridData missingViewsData = new GridData(SWT.FILL, SWT.FILL, true, false);
        missingViewsData.heightHint = DETAILS_HEIGHT_HINT;
        missingViewsText.setLayoutData(missingViewsData);

        return area;
    }

    @Override
    protected void createButtonsForButtonBar(Composite aParent) {
        createButton(aParent, IDialogConstants.OK_ID, Messages.Label_Import, true);
        createButton(aParent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
        table.setRows(Collections.emptyList(), false);
    }

    /**
     * Reads the file, whose path is in the field, as soon as the user has
     * stopped typing. Until then, there is nothing to import.
     */
    private void readFile() {

        cancelJob();
        showPerspectives(Collections.emptyList(), null);

        if (!fileField.isEmpty()) {
            setMessage(Messages.Info_Reading_file);
            job = new ReadPerspectivesJob(fileField.getFile(), getShell().getDisplay(), this::fileRead);
            job.schedule(READ_DELAY);
        }
    }

    private void fileRead(ReadPerspectivesJob aJob) {
        // The path may have been changed or the dialog closed in the meantime.
        if (aJob == job) {
            showPerspectives(aJob.getPerspectives(), aJob.getError());
        }
    }

    private void cancelJob() {
        if (job != null) {
            job.cancel();
            job = null;
        }
    }

    @Override
    public boolean close() {
        cancelJob();
        return super.close();
    }

    private void showPerspectives(List<SavedPerspective> somePerspectives, String anError) {
        table.setRows(somePerspectives, true);
        showMissingViews(null);
        setErrorMessage(anError);
        if (somePerspectives.stream().anyMatch(perspective -> !getMissingViews(perspective).isEmpty())) {
            setMessage(Messages.Warning_Missing_views, IMessageProvider.WARNING);
        } else {
            setMessage(Messages.Description_Import_perspectives);
        }
    }

    private String getActionText(SavedPerspective aPerspective) {
        String replacedName = transfer.getReplacedName(aPerspective);
        if (replacedName == null) {
            return Messages.Label_Action_New;
        }
        return replacedName.equals(aPerspective.getName()) ? Messages.Label_Action_Replace : NLS.bind(Messages.Label_Action_Replace_A, replacedName);
    }

    private String getMissingViewsCount(SavedPerspective aPerspective) {
        int count = getMissingViews(aPerspective).size();
        return count == 0 ? EMPTY : Integer.toString(count);
    }

    private List<String> getMissingViews(SavedPerspective aPerspective) {
        return transfer.getMissingViews(aPerspective.getOpenViews());
    }

    private void showMissingViews(SavedPerspective aPerspective) {
        missingViewsText.setText(aPerspective == null ? EMPTY : String.join(LINE_SEPARATOR, getMissingViews(aPerspective)));
    }

    private void updateImportButton() {
        getButton(IDialogConstants.OK_ID).setEnabled(!table.getCheckedRows().isEmpty());
    }

    @Override
    protected void okPressed() {

        try {
            showResult(transfer.importPerspectives(table.getCheckedRows()));
            super.okPressed();
        } catch (IOException e) {
            PerspectiveTransferPlugin.getDefault().logError("Could not import perspectives.", e); //$NON-NLS-1$
            MessageDialog.openError(getShell(), Messages.Title_Import_perspectives,
                NLS.bind(Messages.Error_Cannot_import_A, e.getLocalizedMessage()));
        }
    }

    private void showResult(ImportResult aResult) {

        StringBuilder text = new StringBuilder();
        List<String> imported = aResult.getImported();
        List<String> openPerspectives = imported.stream().filter(transfer::isOpen).collect(Collectors.toList());
        if (!imported.isEmpty()) {
            text.append(NLS.bind(Messages.Info_Imported_A_perspectives, Integer.valueOf(imported.size())));
        }
        appendParagraph(text, Messages.Info_Reset_open_perspectives_A, openPerspectives);
        appendParagraph(text, Messages.Error_Not_imported_A, aResult.getFailed());

        int kind = aResult.getFailed().isEmpty() ? MessageDialog.INFORMATION : MessageDialog.ERROR;
        MessageDialog.open(kind, getShell(), Messages.Title_Import_perspectives, text.toString(), SWT.NONE);
    }

    private static void appendParagraph(StringBuilder aText, String aMessage, List<String> someNames) {
        if (someNames.isEmpty()) {
            return;
        }
        if (aText.length() > 0) {
            aText.append(PARAGRAPH_SEPARATOR);
        }
        aText.append(NLS.bind(aMessage, String.join(LIST_SEPARATOR, someNames)));
    }
}
