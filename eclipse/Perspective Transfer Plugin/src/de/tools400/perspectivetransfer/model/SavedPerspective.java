/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.model;

import java.io.IOException;
import java.util.Collections;
import java.util.SortedSet;

/**
 * A perspective, that the user saved with 'Save Perspective As...', in a file.
 */
public final class SavedPerspective {

    private final String name;
    private final String id;
    private final String layout;
    private final SortedSet<String> openViews;

    /**
     * Creates a perspective.
     *
     * @param aName - name of the perspective
     * @param aLayout - layout of the perspective, XML
     * @throws IOException if the layout is not valid
     */
    public SavedPerspective(String aName, String aLayout) throws IOException {
        this.name = aName;
        this.id = PerspectiveLayouts.getPerspectiveId(aLayout);
        this.layout = aLayout;
        this.openViews = Collections.unmodifiableSortedSet(PerspectiveLayouts.getOpenViews(aLayout));
    }

    public String getName() {
        return name;
    }

    /**
     * Returns the ID of the perspective. Other than the name, it is the same in
     * every language, if a perspective of a plug-in is saved with its own name.
     *
     * @return ID of the perspective
     */
    public String getId() {
        return id;
    }

    public String getLayout() {
        return layout;
    }

    /**
     * Returns the IDs of the views, that are open in the perspective.
     *
     * @return IDs of the views, sorted
     */
    public SortedSet<String> getOpenViews() {
        return openViews;
    }
}
