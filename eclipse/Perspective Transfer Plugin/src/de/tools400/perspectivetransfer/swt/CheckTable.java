/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.swt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CheckboxTableViewer;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;

import de.tools400.perspectivetransfer.Messages;

/**
 * Table with check boxes and the buttons 'Select All' and 'Deselect All'.
 *
 * @param <T> - type of the rows
 */
public class CheckTable<T> {

    private static final int HEIGHT_HINT = 150;
    private static final int MIN_COLUMN_WIDTH = 80;

    private final Class<T> rowType;
    private final Runnable checkListener;
    private final CheckboxTableViewer viewer;
    private final TableColumnLayout columnLayout;
    private final Button selectAllButton;
    private final Button deselectAllButton;

    /**
     * Creates a table without columns.
     *
     * @param aParent - parent with a grid layout
     * @param aRowType - type of the rows
     * @param aCheckListener - called, when the user has checked or unchecked
     *        rows
     */
    public CheckTable(Composite aParent, Class<T> aRowType, Runnable aCheckListener) {

        this.rowType = aRowType;
        this.checkListener = aCheckListener;

        Composite main = new Composite(aParent, SWT.NONE);
        GridLayout layout = new GridLayout(2, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        main.setLayout(layout);
        main.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        // The layout of the columns needs a parent, that has only the table.
        Composite tableParent = new Composite(main, SWT.NONE);
        GridData tableData = new GridData(SWT.FILL, SWT.FILL, true, true);
        tableData.heightHint = HEIGHT_HINT;
        tableParent.setLayoutData(tableData);
        columnLayout = new TableColumnLayout();
        tableParent.setLayout(columnLayout);

        viewer = CheckboxTableViewer.newCheckList(tableParent, SWT.BORDER | SWT.FULL_SELECTION);
        viewer.getTable().setHeaderVisible(true);
        viewer.setContentProvider(ArrayContentProvider.getInstance());
        viewer.addCheckStateListener(event -> checkListener.run());

        Composite buttons = new Composite(main, SWT.NONE);
        GridLayout buttonsLayout = new GridLayout(1, false);
        buttonsLayout.marginWidth = 0;
        buttonsLayout.marginHeight = 0;
        buttons.setLayout(buttonsLayout);
        buttons.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));
        selectAllButton = createButton(buttons, Messages.Label_Select_all, true);
        deselectAllButton = createButton(buttons, Messages.Label_Deselect_all, false);
    }

    private Button createButton(Composite aParent, String aLabel, boolean isChecked) {
        Button button = new Button(aParent, SWT.PUSH);
        button.setText(aLabel);
        button.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        button.addListener(SWT.Selection, event -> {
            viewer.setAllChecked(isChecked);
            checkListener.run();
        });
        return button;
    }

    /**
     * Adds a column. All columns must be added before the rows.
     *
     * @param aTitle - title of the column
     * @param aWeight - share of the width of the table
     * @param aTextProvider - returns the text of a row
     */
    public void addColumn(String aTitle, int aWeight, Function<T, String> aTextProvider) {
        TableViewerColumn column = new TableViewerColumn(viewer, SWT.LEFT);
        column.getColumn().setText(aTitle);
        columnLayout.setColumnData(column.getColumn(), new ColumnWeightData(aWeight, MIN_COLUMN_WIDTH));
        column.setLabelProvider(new ColumnLabelProvider() {
            @Override
            public String getText(Object anElement) {
                return aTextProvider.apply(rowType.cast(anElement));
            }
        });
    }

    /**
     * Adds a listener for the selected row.
     *
     * @param aListener - gets the selected row or <code>null</code>
     */
    public void addSelectionListener(Consumer<T> aListener) {
        viewer.addSelectionChangedListener(event -> aListener.accept(rowType.cast(((IStructuredSelection)event.getSelection()).getFirstElement())));
    }

    /**
     * Replaces the rows and checks or unchecks all of them.
     *
     * @param someRows - the rows
     * @param isChecked - state of the check boxes
     */
    public void setRows(Collection<T> someRows, boolean isChecked) {
        viewer.setInput(someRows);
        viewer.setAllChecked(isChecked);
        selectAllButton.setEnabled(!someRows.isEmpty());
        deselectAllButton.setEnabled(!someRows.isEmpty());
        checkListener.run();
    }

    /**
     * Returns the checked rows.
     *
     * @return checked rows, in the order of the table
     */
    public List<T> getCheckedRows() {
        List<T> rows = new ArrayList<>();
        for (Object element : viewer.getCheckedElements()) {
            rows.add(rowType.cast(element));
        }
        return rows;
    }
}
