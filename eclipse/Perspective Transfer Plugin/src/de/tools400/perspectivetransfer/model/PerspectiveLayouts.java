/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer.model;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Predicate;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Reads and changes the layout of a perspective, as Eclipse writes it into the
 * preferences: the perspective of the application model as XML.
 */
public final class PerspectiveLayouts {

    private static final String FEATURE_DISALLOW_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl"; //$NON-NLS-1$
    private static final String NAMESPACE_XMI = "http://www.omg.org/XMI"; //$NON-NLS-1$

    private static final String ANY_ELEMENT = "*"; //$NON-NLS-1$
    private static final String ELEMENT_CHILDREN = "children"; //$NON-NLS-1$
    private static final String ATTRIBUTE_ID = "id"; //$NON-NLS-1$
    private static final String ATTRIBUTE_TYPE = "type"; //$NON-NLS-1$
    private static final String ATTRIBUTE_ELEMENT_ID = "elementId"; //$NON-NLS-1$
    private static final String ATTRIBUTE_LABEL = "label"; //$NON-NLS-1$
    private static final String ATTRIBUTE_SELECTED_ELEMENT = "selectedElement"; //$NON-NLS-1$

    /** Both attributes are missing, if they have their default value 'true'. */
    private static final String ATTRIBUTE_TO_BE_RENDERED = "toBeRendered"; //$NON-NLS-1$
    private static final String ATTRIBUTE_VISIBLE = "visible"; //$NON-NLS-1$
    private static final String FALSE = Boolean.FALSE.toString();

    /** A view is part of the layout as a placeholder. */
    private static final String TYPE_PLACEHOLDER = ":Placeholder"; //$NON-NLS-1$

    /** The placeholder of the editor area is no view. */
    private static final String EDITOR_AREA_ID = "org.eclipse.ui.editorss"; //$NON-NLS-1$

    /** Placeholders of views, that may be opened later, e.g. 'org.a.*' */
    private static final String WILDCARD = "*"; //$NON-NLS-1$

    /** Separates the ID of a view from its secondary ID. */
    private static final char SECONDARY_ID_SEPARATOR = ':';

    private PerspectiveLayouts() {
        // Utility class
    }

    /**
     * Returns the ID of a perspective.
     *
     * @param aLayout - layout of the perspective, XML
     * @return ID of the perspective, or an empty string, if it has none
     * @throws IOException if the layout is not valid
     */
    public static String getPerspectiveId(String aLayout) throws IOException {
        return parse(aLayout).getAttribute(ATTRIBUTE_ELEMENT_ID);
    }

    /**
     * Changes the name of a perspective.
     *
     * @param aLayout - layout of the perspective, XML
     * @param aName - the new name
     * @return the changed layout
     * @throws IOException if the layout is not valid
     */
    public static String rename(String aLayout, String aName) throws IOException {
        Element perspective = parse(aLayout);
        perspective.setAttribute(ATTRIBUTE_LABEL, aName);
        return format(perspective);
    }

    /**
     * Returns the IDs of the views, that are open in a perspective. Views, that
     * the layout only keeps a place for, are not returned.
     *
     * @param aLayout - layout of the perspective, XML
     * @return IDs of the views, without secondary IDs, sorted
     * @throws IOException if the layout is not valid
     */
    public static SortedSet<String> getOpenViews(String aLayout) throws IOException {

        SortedSet<String> views = new TreeSet<>();
        for (Element placeholder : getViewPlaceholders(parse(aLayout))) {
            if (isShown(placeholder)) {
                views.add(getViewId(placeholder));
            }
        }

        return views;
    }

    /**
     * Removes views from a layout, open and closed ones. A folder, that shows
     * no view any more, is hidden.
     *
     * @param aLayout - layout of the perspective, XML
     * @param aFilter - gets the ID of a view and returns <code>true</code>, if
     *        the view is removed
     * @return the changed layout
     * @throws IOException if the layout is not valid
     */
    public static String removeViews(String aLayout, Predicate<String> aFilter) throws IOException {

        Element perspective = parse(aLayout);

        // Eclipse rejects a layout, that selects a missing or hidden element.
        Set<String> notSelectable = new HashSet<>();
        for (Element placeholder : getViewPlaceholders(perspective)) {
            if (aFilter.test(getViewId(placeholder))) {
                notSelectable.add(getId(placeholder));
                Element folder = (Element)placeholder.getParentNode();
                folder.removeChild(placeholder);
                hideEmptyContainers(folder, perspective, notSelectable);
            }
        }

        if (notSelectable.isEmpty()) {
            return aLayout;
        }

        for (Element element : getElements(perspective)) {
            if (notSelectable.contains(element.getAttribute(ATTRIBUTE_SELECTED_ELEMENT))) {
                element.removeAttribute(ATTRIBUTE_SELECTED_ELEMENT);
            }
        }

        return format(perspective);
    }

    private static void hideEmptyContainers(Element aFolder, Element aPerspective, Set<String> someHiddenIds) {
        Element container = aFolder;
        while (container != aPerspective && !hasShownChildren(container)) {
            container.setAttribute(ATTRIBUTE_TO_BE_RENDERED, FALSE);
            someHiddenIds.add(getId(container));
            container = (Element)container.getParentNode();
        }
    }

    private static boolean hasShownChildren(Element aContainer) {
        for (Node child = aContainer.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (ELEMENT_CHILDREN.equals(child.getNodeName()) && isShown((Element)child)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isShown(Element anElement) {
        return !FALSE.equals(anElement.getAttribute(ATTRIBUTE_TO_BE_RENDERED)) && !FALSE.equals(anElement.getAttribute(ATTRIBUTE_VISIBLE));
    }

    private static List<Element> getViewPlaceholders(Element aPerspective) {

        List<Element> placeholders = new ArrayList<>();
        for (Element element : getElements(aPerspective)) {
            String type = element.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, ATTRIBUTE_TYPE);
            String id = element.getAttribute(ATTRIBUTE_ELEMENT_ID);
            if (type.endsWith(TYPE_PLACEHOLDER) && !id.isEmpty() && !id.contains(WILDCARD) && !EDITOR_AREA_ID.equals(id)) {
                placeholders.add(element);
            }
        }

        return placeholders;
    }

    /**
     * Returns the elements below an element. The list of the DOM changes with
     * the document, this one does not.
     */
    private static List<Element> getElements(Element aParent) {
        NodeList nodes = aParent.getElementsByTagName(ANY_ELEMENT);
        List<Element> elements = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) {
            elements.add((Element)nodes.item(i));
        }
        return elements;
    }

    private static String getId(Element anElement) {
        return anElement.getAttributeNS(NAMESPACE_XMI, ATTRIBUTE_ID);
    }

    private static String getViewId(Element aPlaceholder) {
        String id = aPlaceholder.getAttribute(ATTRIBUTE_ELEMENT_ID);
        int separator = id.indexOf(SECONDARY_ID_SEPARATOR);
        return separator < 0 ? id : id.substring(0, separator);
    }

    private static Element parse(String aLayout) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(FEATURE_DISALLOW_DOCTYPE, true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            // The default handler would print errors to System.err.
            builder.setErrorHandler(new DefaultHandler());
            return builder.parse(new InputSource(new StringReader(aLayout))).getDocumentElement();
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException(e.getLocalizedMessage(), e);
        }
    }

    /**
     * Returns the XML of a perspective in ASCII, because Eclipse reads it in
     * this encoding.
     */
    private static String format(Element aPerspective) throws IOException {
        try {
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.US_ASCII.name());
            StringWriter layout = new StringWriter();
            transformer.transform(new DOMSource(aPerspective), new StreamResult(layout));
            return layout.toString();
        } catch (TransformerException e) {
            throw new IOException(e.getLocalizedMessage(), e);
        }
    }
}
