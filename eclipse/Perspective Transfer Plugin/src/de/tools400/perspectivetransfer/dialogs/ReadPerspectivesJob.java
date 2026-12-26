/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.dialogs;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Display;

import de.tools400.perspectivetransfer.Messages;
import de.tools400.perspectivetransfer.model.SavedPerspective;
import de.tools400.perspectivetransfer.transfer.PerspectiveFiles;

/**
 * Reads the perspectives of a file in the background: a server, that cannot be
 * reached, blocks the access to a file for more than half a minute.
 */
final class ReadPerspectivesJob extends Job {

    private final File file;
    private final Display display;
    private final Consumer<ReadPerspectivesJob> doneListener;

    private List<SavedPerspective> perspectives = Collections.emptyList();
    private String error;

    /**
     * Creates the job.
     *
     * @param aFile - the file
     * @param aDisplay - display, in whose thread the listener is called
     * @param aDoneListener - gets this job, when the file has been read
     */
    ReadPerspectivesJob(File aFile, Display aDisplay, Consumer<ReadPerspectivesJob> aDoneListener) {
        super(Messages.Info_Reading_file);
        this.file = aFile;
        this.display = aDisplay;
        this.doneListener = aDoneListener;
        setSystem(true);
    }

    @Override
    protected IStatus run(IProgressMonitor aMonitor) {

        if (file.isFile()) {
            try {
                perspectives = PerspectiveFiles.read(file);
                if (perspectives.isEmpty()) {
                    error = Messages.Error_No_perspectives_in_file;
                }
            } catch (IOException e) {
                error = NLS.bind(Messages.Error_Cannot_read_file_A, e.getLocalizedMessage());
            }
        } else {
            error = Messages.Error_File_not_found;
        }

        if (aMonitor.isCanceled() || display.isDisposed()) {
            return Status.CANCEL_STATUS;
        }
        display.asyncExec(() -> doneListener.accept(this));
        return Status.OK_STATUS;
    }

    /**
     * Returns the perspectives, after the file has been read.
     *
     * @return the perspectives, empty in case of an error
     */
    List<SavedPerspective> getPerspectives() {
        return perspectives;
    }

    /**
     * Returns the error, after the file has been read.
     *
     * @return error message or <code>null</code>
     */
    String getError() {
        return error;
    }
}
