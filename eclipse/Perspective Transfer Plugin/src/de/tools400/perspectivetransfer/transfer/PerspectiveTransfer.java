/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.transfer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.IPreferenceFilter;
import org.eclipse.core.runtime.preferences.IPreferencesService;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.e4.core.services.events.IEventBroker;
import org.eclipse.e4.ui.model.application.MApplication;
import org.eclipse.e4.ui.model.application.ui.MUIElement;
import org.eclipse.osgi.util.NLS;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.osgi.service.prefs.BackingStoreException;

import de.tools400.perspectivetransfer.Messages;
import de.tools400.perspectivetransfer.model.PerspectiveLayouts;
import de.tools400.perspectivetransfer.model.SavedPerspective;

/**
 * Exports and imports the saved perspectives of the workbench.
 * <p>
 * Eclipse does the work: its wizards for the preferences announce an export or
 * import with an event, and the workbench then copies the saved perspectives
 * into the preferences, creates perspectives from changed preferences and
 * removes these preferences afterwards. This class sends the same events, but
 * exports and imports only the selected perspectives. The topics of the events
 * are no API; they are the same in Eclipse 4.6 (RDi 9.6), 4.23 (RDi 9.8) and
 * 4.31 (RDi 9.9). If an Eclipse does not know them, there are no perspectives
 * to export, and an import reports all of them as failed.
 * <p>
 * Used in the UI thread only.
 */
public final class PerspectiveTransfer {

    private static final String LIST_SEPARATOR = ", "; //$NON-NLS-1$

    private static final String TOPIC = "org/eclipse/ui/internal/wizards/preferences/"; //$NON-NLS-1$
    private static final String TOPIC_EXPORT_BEGIN = TOPIC + "export/begin"; //$NON-NLS-1$
    private static final String TOPIC_EXPORT_END = TOPIC + "export/end"; //$NON-NLS-1$
    private static final String TOPIC_IMPORT_END = TOPIC + "import/end"; //$NON-NLS-1$

    private final IWorkbench workbench;

    /**
     * Creates a transfer.
     *
     * @param aWorkbench - the workbench, whose perspectives are exported and
     *        imported
     */
    public PerspectiveTransfer(IWorkbench aWorkbench) {
        this.workbench = aWorkbench;
    }

    /**
     * Returns the names of the perspectives, that the user saved in this
     * workspace. Perspectives of plug-ins, that the user did not save, are not
     * returned: every RDi with the plug-in has them.
     *
     * @return names of the perspectives, sorted
     * @throws BackingStoreException if the preferences cannot be read
     */
    public List<String> getSavedPerspectives() throws BackingStoreException {
        send(TOPIC_EXPORT_BEGIN);
        try {
            return PerspectivePreferences.getNames(getWorkbenchNode());
        } finally {
            send(TOPIC_EXPORT_END);
        }
    }

    /**
     * Exports perspectives into a preference file. An existing file is
     * replaced; it is not changed, if the export fails.
     *
     * @param someNames - names of the perspectives, at least one
     * @param aFile - the file
     * @throws CoreException if the preferences cannot be exported
     * @throws IOException if the file name is not valid, if Eclipse does not
     *         provide all of the perspectives, or if the file cannot be written
     */
    public void exportPerspectives(Collection<String> someNames, File aFile) throws CoreException, IOException {

        Path file = getPath(aFile);
        IPreferenceFilter[] filters = { new PerspectiveFilter(someNames) };

        ByteArrayOutputStream content = new ByteArrayOutputStream();
        send(TOPIC_EXPORT_BEGIN);
        try {
            checkExportable(someNames);
            IPreferencesService service = Platform.getPreferencesService();
            service.exportPreferences(service.getRootNode(), filters, content);
        } finally {
            send(TOPIC_EXPORT_END);
        }

        try {
            replaceFile(file, content.toByteArray());
        } catch (AccessDeniedException e) {
            // Its message has no reason and names the temporary file.
            throw new IOException(NLS.bind(Messages.Error_Access_denied_A, file), e);
        }
    }

    private static Path getPath(File aFile) throws IOException {
        try {
            return aFile.toPath().toAbsolutePath();
        } catch (InvalidPathException e) {
            throw new IOException(NLS.bind(Messages.Error_Invalid_file_name_A, aFile), e);
        }
    }

    /**
     * Checks, that Eclipse has copied the perspectives into the preferences. If
     * that fails for one of them, Eclipse only writes it to the error log.
     */
    private static void checkExportable(Collection<String> someNames) throws IOException {
        IEclipsePreferences node = getWorkbenchNode();
        List<String> missing = someNames.stream().filter(name -> node.get(PerspectivePreferences.getKey(name), null) == null)
            .collect(Collectors.toList());
        if (!missing.isEmpty()) {
            throw new IOException(NLS.bind(Messages.Error_Not_exported_A, String.join(LIST_SEPARATOR, missing)));
        }
    }

    /**
     * Writes a new file beside the old one and replaces the old one at the end,
     * so that an error, e.g. a full disk, does not destroy it.
     */
    private static void replaceFile(Path aFile, byte[] aContent) throws IOException {
        Path newFile = Files.createTempFile(aFile.getParent(), aFile.getFileName().toString(), null);
        try {
            Files.write(newFile, aContent);
            Files.move(newFile, aFile, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(newFile);
        }
    }

    /**
     * Imports perspectives. A perspective, that already exists, is replaced and
     * keeps its name, see {@link #getReplacedName(SavedPerspective)}. Views,
     * that do not exist in this RDi, are left out: Eclipse 4.6 (RDi 9.6) shows
     * an error instead of each of them, even if the view is closed.
     *
     * @param somePerspectives - the perspectives
     * @return the perspectives, that are imported, and those, that are not,
     *         with their names in this RDi
     * @throws IOException if a layout is not valid; nothing is imported then
     */
    public ImportResult importPerspectives(Collection<SavedPerspective> somePerspectives) throws IOException {

        // All layouts are adapted first: if one is not valid, nothing is
        // imported.
        List<SavedPerspective> perspectives = new ArrayList<>();
        for (SavedPerspective perspective : somePerspectives) {
            perspectives.add(adapt(perspective));
        }

        List<String> imported = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        try {
            for (SavedPerspective perspective : perspectives) {
                List<String> names = importPerspective(perspective) ? imported : failed;
                names.add(perspective.getName());
            }
        } finally {
            send(TOPIC_IMPORT_END);
        }

        return new ImportResult(imported, failed);
    }

    /**
     * Returns a perspective as it is imported into this RDi: without the views,
     * that do not exist, and with the name of the perspective, that it
     * replaces. Eclipse looks for that one by its name only.
     */
    private SavedPerspective adapt(SavedPerspective aPerspective) throws IOException {
        String layout = PerspectiveLayouts.removeViews(aPerspective.getLayout(), this::isMissingView);
        String replacedName = getReplacedName(aPerspective);
        if (replacedName == null || replacedName.equals(aPerspective.getName())) {
            return new SavedPerspective(aPerspective.getName(), layout);
        }
        return new SavedPerspective(replacedName, PerspectiveLayouts.rename(layout, replacedName));
    }

    private boolean importPerspective(SavedPerspective aPerspective) {

        String name = aPerspective.getName();
        IPerspectiveDescriptor replaced = findPerspective(name);
        List<MUIElement> replacedLayouts = replaced == null ? Collections.emptyList() : getLayouts(replaced.getId());

        // The workbench listens to the preferences and creates the
        // perspective. It gets a new descriptor, also if it replaces one of the
        // same name.
        getWorkbenchNode().put(PerspectivePreferences.getKey(name), aPerspective.getLayout());

        IPerspectiveDescriptor imported = findPerspective(name);
        if (imported == null || imported == replaced) {
            return false;
        }

        // Eclipse does not remove the old layout of a perspective of a plug-in,
        // and would still use it, because it is the first one.
        getApplication().getSnippets().removeAll(replacedLayouts);
        return true;
    }

    /**
     * Returns the saved layouts of a perspective.
     */
    private List<MUIElement> getLayouts(String aPerspectiveId) {
        return getApplication().getSnippets().stream().filter(snippet -> aPerspectiveId.equals(snippet.getElementId())).collect(Collectors.toList());
    }

    /**
     * Returns the name of the perspective, that an import replaces: the one
     * with the same ID or else the one with the same name. The names differ, if
     * a perspective of a plug-in comes from a RDi in another language.
     *
     * @param aPerspective - perspective of a file
     * @return name in this RDi or <code>null</code>, if the perspective is new
     */
    public String getReplacedName(SavedPerspective aPerspective) {
        IPerspectiveDescriptor replaced = workbench.getPerspectiveRegistry().findPerspectiveWithId(aPerspective.getId());
        if (replaced == null) {
            replaced = findPerspective(aPerspective.getName());
        }
        return replaced == null ? null : replaced.getLabel();
    }

    /**
     * Returns, whether a perspective is open in a window. Such a perspective
     * keeps its layout after an import, until the user resets it.
     *
     * @param aName - name of the perspective
     * @return <code>true</code>, if it is open
     */
    public boolean isOpen(String aName) {
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows()) {
            for (IWorkbenchPage page : window.getPages()) {
                for (IPerspectiveDescriptor perspective : page.getOpenPerspectives()) {
                    if (aName.equals(perspective.getLabel())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Returns the views, that no plug-in of this RDi has.
     *
     * @param someViews - IDs of views
     * @return IDs of the missing views, in the given order
     */
    public List<String> getMissingViews(Collection<String> someViews) {
        return someViews.stream().filter(this::isMissingView).collect(Collectors.toList());
    }

    private boolean isMissingView(String aView) {
        return workbench.getViewRegistry().find(aView) == null;
    }

    private IPerspectiveDescriptor findPerspective(String aName) {
        return workbench.getPerspectiveRegistry().findPerspectiveWithLabel(aName);
    }

    private MApplication getApplication() {
        return workbench.getService(MApplication.class);
    }

    private static IEclipsePreferences getWorkbenchNode() {
        return InstanceScope.INSTANCE.getNode(PerspectivePreferences.NODE);
    }

    /**
     * Sends an event and waits, until the workbench has handled it.
     */
    private void send(String aTopic) {
        workbench.getService(IEventBroker.class).send(aTopic, null);
    }
}
