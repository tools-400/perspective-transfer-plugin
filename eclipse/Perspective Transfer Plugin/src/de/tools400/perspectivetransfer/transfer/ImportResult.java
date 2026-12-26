/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.transfer;

import java.util.Collections;
import java.util.List;

/**
 * Result of an import: the names of the perspectives, that are imported, and of
 * those, that are not.
 */
public final class ImportResult {

    private final List<String> imported;
    private final List<String> failed;

    ImportResult(List<String> someImported, List<String> someFailed) {
        this.imported = Collections.unmodifiableList(someImported);
        this.failed = Collections.unmodifiableList(someFailed);
    }

    public List<String> getImported() {
        return imported;
    }

    /**
     * Returns the perspectives, that Eclipse did not accept. It writes the
     * reason to the error log.
     *
     * @return names of the perspectives
     */
    public List<String> getFailed() {
        return failed;
    }
}
