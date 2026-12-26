/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

/**
 * The activator class controls the plug-in life cycle.
 */
public class PerspectiveTransferPlugin extends AbstractUIPlugin {

    /** The plug-in ID */
    public static final String PLUGIN_ID = "de.tools400.perspectivetransfer.plugin"; //$NON-NLS-1$

    /** The shared instance */
    private static PerspectiveTransferPlugin plugin;

    @Override
    public void start(BundleContext aContext) throws Exception {
        super.start(aContext);
        plugin = this;
    }

    @Override
    public void stop(BundleContext aContext) throws Exception {
        plugin = null;
        super.stop(aContext);
    }

    /**
     * Returns the shared instance.
     *
     * @return the shared instance
     */
    public static PerspectiveTransferPlugin getDefault() {
        return plugin;
    }

    /**
     * Writes an error to the error log.
     *
     * @param aMessage - English message
     * @param anException - the exception
     */
    public void logError(String aMessage, Throwable anException) {
        getLog().log(new Status(IStatus.ERROR, PLUGIN_ID, aMessage, anException));
    }
}
