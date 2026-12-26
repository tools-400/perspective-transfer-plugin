/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.workbenchtest;

import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * Creates the perspectives of this fragment. The tests need perspectives of a
 * plug-in, that do not depend on the RDi.
 */
public class TestPerspectiveFactory implements IPerspectiveFactory {

    private static final float RATIO = 0.3f;

    @Override
    public void createInitialLayout(IPageLayout aLayout) {
        aLayout.addView(IPageLayout.ID_PROJECT_EXPLORER, IPageLayout.LEFT, RATIO, aLayout.getEditorArea());
        // Without a place, Eclipse 4.31 (RDi 9.9) opens the view in the editor
        // area, which is not part of a perspective.
        aLayout.addPlaceholder(AbstractPerspectiveTest.VIEW, IPageLayout.BOTTOM, 1 - RATIO, aLayout.getEditorArea());
    }
}
