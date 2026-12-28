/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.swt;

import java.io.File;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import de.tools400.perspectivetransfer.Messages;

/**
 * Text field for the path of a preference file with a button, that opens the
 * file dialog.
 */
public class FileField {

    private static final int NUM_COLUMNS = 3;
    private static final int TEXT_WIDTH_HINT = 300;

    private static final String[] FILTER_EXTENSIONS = { "*.epf", "*.*" }; //$NON-NLS-1$ //$NON-NLS-2$

    private final Text pathText;
    private final Button browseButton;

    /**
     * Creates the field.
     *
     * @param aParent - parent with a grid layout
     * @param aLabel - label of the text field
     * @param aFileDialogStyle - <code>SWT.OPEN</code> or <code>SWT.SAVE</code>
     * @param aChangeListener - called, when the path has been changed
     */
    public FileField(Composite aParent, String aLabel, int aFileDialogStyle, Runnable aChangeListener) {

        Composite main = new Composite(aParent, SWT.NONE);
        GridLayout layout = new GridLayout(NUM_COLUMNS, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        main.setLayout(layout);
        main.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        new Label(main, SWT.NONE).setText(aLabel);

        pathText = new Text(main, SWT.BORDER);
        GridData textData = new GridData(SWT.FILL, SWT.CENTER, true, false);
        textData.widthHint = TEXT_WIDTH_HINT;
        pathText.setLayoutData(textData);
        pathText.addModifyListener(event -> aChangeListener.run());

        browseButton = new Button(main, SWT.PUSH);
        browseButton.setText(Messages.Label_Browse_dots);
        browseButton.addListener(SWT.Selection, event -> browse(aFileDialogStyle));
    }

    /**
     * Returns the button, that opens the file dialog.
     *
     * @return the button 'Browse...'
     */
    public Button getBrowseButton() {
        return browseButton;
    }

    private void browse(int aFileDialogStyle) {

        FileDialog dialog = new FileDialog(pathText.getShell(), aFileDialogStyle);
        dialog.setFilterExtensions(FILTER_EXTENSIONS);
        dialog.setFilterNames(new String[] { Messages.Label_Preference_files, Messages.Label_All_files });

        File file = getFile();
        if (file.getParent() != null) {
            dialog.setFilterPath(file.getParent());
        }
        dialog.setFileName(file.getName());

        String path = dialog.open();
        if (path != null) {
            pathText.setText(path);
        }
    }

    /**
     * Returns, whether the field is empty.
     *
     * @return <code>true</code>, if there is no path
     */
    public boolean isEmpty() {
        return pathText.getText().trim().isEmpty();
    }

    /**
     * Returns the file of the path.
     *
     * @return the file, which need not exist
     */
    public File getFile() {
        return new File(pathText.getText().trim());
    }
}
