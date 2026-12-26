/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.workbenchtest;

import static org.junit.Assert.assertFalse;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveRegistry;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import de.tools400.perspectivetransfer.model.SavedPerspective;
import de.tools400.perspectivetransfer.transfer.PerspectiveFiles;
import de.tools400.perspectivetransfer.transfer.PerspectiveTransfer;

/**
 * Base class of the tests, that export and import perspectives of a running
 * workbench. JUnit Plug-in Tests, that run in the UI thread.
 */
public abstract class AbstractPerspectiveTest {

    static final String BASE_PERSPECTIVE = "org.eclipse.ui.resourcePerspective";

    /** View, that the base perspective does not show */
    static final String VIEW = IPageLayout.ID_PROGRESS_VIEW;

    static final String WORKBENCH_NODE = "org.eclipse.ui.workbench";
    static final String KEY_SUFFIX = "_e4persp";

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    IWorkbench workbench;
    IWorkbenchPage page;
    IPerspectiveRegistry registry;
    PerspectiveTransfer transfer;
    File file;

    @Before
    public void setUpWorkbench() {
        workbench = PlatformUI.getWorkbench();
        page = workbench.getActiveWorkbenchWindow().getActivePage();
        registry = workbench.getPerspectiveRegistry();
        transfer = new PerspectiveTransfer(workbench);
        file = new File(folder.getRoot(), "perspectives.epf");
        resetToBasePerspective();
    }

    void resetToBasePerspective() {
        page.closeAllPerspectives(false, false);
        page.setPerspective(registry.findPerspectiveWithId(BASE_PERSPECTIVE));
        page.resetPerspective();
    }

    void assertNoPerspectivePreferences() throws Exception {
        for (String key : getWorkbenchNode().keys()) {
            assertFalse(key, key.endsWith(KEY_SUFFIX));
        }
    }

    List<SavedPerspective> readPerspective(String aName) throws IOException {
        return PerspectiveFiles.read(file).stream().filter(perspective -> aName.equals(perspective.getName())).collect(Collectors.toList());
    }

    String readContent() throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1);
    }

    static IEclipsePreferences getWorkbenchNode() {
        return InstanceScope.INSTANCE.getNode(WORKBENCH_NODE);
    }
}
