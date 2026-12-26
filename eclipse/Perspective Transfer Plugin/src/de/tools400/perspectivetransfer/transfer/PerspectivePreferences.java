/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.transfer;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * The preferences, in which Eclipse 4 exports and imports saved perspectives:
 * one key per perspective, its name with a suffix, in the node of the
 * workbench. They are the same in Eclipse 4.6 (RDi 9.6), 4.23 (RDi 9.8) and
 * 4.31 (RDi 9.9).
 */
final class PerspectivePreferences {

    /** Node of the workbench in the instance scope */
    static final String NODE = "org.eclipse.ui.workbench"; //$NON-NLS-1$

    /** Path of the node from the root of the preferences */
    static final String PATH = InstanceScope.SCOPE + "/" + NODE; //$NON-NLS-1$

    private static final String KEY_SUFFIX = "_e4persp"; //$NON-NLS-1$

    private PerspectivePreferences() {
        // Utility class
    }

    /**
     * Returns the key of a perspective.
     *
     * @param aName - name of the perspective
     * @return key of the preference, that holds the layout
     */
    static String getKey(String aName) {
        return aName + KEY_SUFFIX;
    }

    /**
     * Returns the names of the perspectives of a node.
     *
     * @param aNode - node of the workbench
     * @return names of the perspectives, sorted
     * @throws BackingStoreException if the node cannot be read
     */
    static List<String> getNames(Preferences aNode) throws BackingStoreException {

        List<String> names = new ArrayList<>();
        for (String key : aNode.keys()) {
            if (key.endsWith(KEY_SUFFIX)) {
                names.add(key.substring(0, key.length() - KEY_SUFFIX.length()));
            }
        }

        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }
}
