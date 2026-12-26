/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.transfer;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import org.eclipse.core.runtime.preferences.IPreferenceFilter;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.core.runtime.preferences.PreferenceFilterEntry;

/**
 * Restricts an export of preferences to selected perspectives.
 */
final class PerspectiveFilter implements IPreferenceFilter {

    private final PreferenceFilterEntry[] entries;

    /**
     * Creates a filter.
     *
     * @param someNames - names of the perspectives, at least one: Eclipse
     *        exports all preferences of a node without entries
     */
    PerspectiveFilter(Collection<String> someNames) {

        if (someNames.isEmpty()) {
            throw new IllegalArgumentException("No perspectives selected."); //$NON-NLS-1$
        }

        this.entries = someNames.stream().map(PerspectivePreferences::getKey).map(PreferenceFilterEntry::new).toArray(PreferenceFilterEntry[]::new);
    }

    @Override
    public String[] getScopes() {
        return new String[] { InstanceScope.SCOPE };
    }

    @Override
    public Map<String, PreferenceFilterEntry[]> getMapping(String aScope) {
        return Collections.singletonMap(PerspectivePreferences.NODE, entries);
    }
}
