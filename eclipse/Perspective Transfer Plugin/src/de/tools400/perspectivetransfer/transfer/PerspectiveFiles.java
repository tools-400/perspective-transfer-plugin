/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.transfer;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.IExportedPreferences;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

import de.tools400.perspectivetransfer.model.SavedPerspective;

/**
 * Reads preference files (.epf) with saved perspectives, written by this
 * plug-in or by 'File > Export > Preferences' of Eclipse.
 */
public final class PerspectiveFiles {

    private PerspectiveFiles() {
        // Utility class
    }

    /**
     * Reads the perspectives of a file. It changes nothing in the workspace.
     *
     * @param aFile - preference file
     * @return perspectives, sorted by name; empty, if the file has none
     * @throws IOException if the file cannot be read or is no preference file
     */
    public static List<SavedPerspective> read(File aFile) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(aFile))) {
            return getPerspectives(Platform.getPreferencesService().readPreferences(in));
        } catch (CoreException | BackingStoreException e) {
            throw new IOException(e.getLocalizedMessage(), e);
        }
    }

    private static List<SavedPerspective> getPerspectives(IExportedPreferences somePreferences) throws BackingStoreException, IOException {

        List<SavedPerspective> perspectives = new ArrayList<>();

        if (somePreferences.nodeExists(PerspectivePreferences.PATH)) {
            Preferences node = somePreferences.node(PerspectivePreferences.PATH);
            for (String name : PerspectivePreferences.getNames(node)) {
                String layout = node.get(PerspectivePreferences.getKey(name), ""); //$NON-NLS-1$
                perspectives.add(new SavedPerspective(name, layout));
            }
        }

        return perspectives;
    }
}
