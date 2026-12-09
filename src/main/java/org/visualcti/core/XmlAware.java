/*
##############################################################################
##
##  DO NOT REMOVE THIS LICENSE AND COPYRIGHT NOTICE FOR ANY REASON
##
##############################################################################

GNU VisualCTI - A Java multi-platform Computer Telephony Application Server
Copyright (C) 2002 by Oleg Sopilnyak.

This program is free software; you can redistribute it and/or
modify it under the terms of the GNU General Public License
as published by the Free Software Foundation; either version 2
of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program; if not, write to the Free Software
Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.

Contact oleg.sopilnyak@gmail.com or gennady@visualcti.org for more information.

Ukraine point of contact: Oleg Sopilnyak - oleg.sopilnyak@gmail.com
Home Phone:	+380-63-8420220 (russian)

USA point of contact: Justin Kuntz - jkuntz@prominic.com
Prominic Technologies, Inc.
PO Box 3233
Champaign, IL 61826-3233
Fax number: 217-356-3356
##############################################################################

*/
package org.visualcti.core;

import static org.visualcti.util.Tools.CRLF;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.jdom.Comment;
import org.jdom.DataConversionException;
import org.jdom.Document;
import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.input.SAXBuilder;
import org.jdom.output.XMLOutputter;
import org.visualcti.util.Tools;

/**
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Actor: Server Entity Serialization/Deserialization of XML content support</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.01
 */
public interface XmlAware extends Serializable {
    // predicate to check if string is empty
    Predicate<String> isEmpty = value -> value == null || value.trim().isEmpty();

    /**
     * <tester>
     * To check is string empty
     *
     * @param value string to test
     * @return true if value is empty
     * @see org.visualcti.server.core.unit.ServerUnit#isEmptyString
     * @deprecated
     */
    @Deprecated
    default boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * <accessor>
     * To get the name of the root element name in XML result
     *
     * @return the name of the unit's root element
     * @see #getXML()
     * @see Class#getSimpleName()
     */
    default String getRootElementName() {
        return getClass().getSimpleName();
    }

    /**
     * <converter>
     * To represent entity as an XML element
     *
     * @return entity's XML
     * @see Element
     * @see #getRootElementName()
     */
    default Element getXML() {
        return new Element(getRootElementName());
    }

    /**
     * <converter>
     * To update the entity's fields from XML
     *
     * @param xml possible entity's XML
     * @throws IOException             if something went wrong
     * @throws DataConversionException if something went wrong
     * @throws NumberFormatException   if something went wrong
     * @throws NullPointerException    if something went wrong
     * @see Element
     */
    default void setXML(Element xml) throws IOException, DataConversionException, NumberFormatException, NullPointerException {
        throw new UnsupportedOperationException("Not supported yet. Should be override in child.");
    }

    /**
     * <accessor>
     * To get the value of attribute with the given name
     *
     * @param xml the xml-element to get attribute from
     * @return the attribute's value
     * @throws IOException if there is no attribute with the given name
     */
    static String attribute(final Element xml, final String attributeName) throws IOException {
        return Optional.ofNullable(xml.getAttributeValue(attributeName))
                .orElseThrow(() -> new IOException("Invalid the value of attribute with name: " + attributeName));
    }

    /**
     * <accessor>
     * To extract entity's configuration from xml-element (wrapped Element by the entity's xml-element)
     *
     * @param xml        the sub-system xml-element
     * @param entityName the entity's name in the xml-element
     * @return the entity's configuration xml-element
     * @throws IOException if something went wrong with the entity's configuration xml-element
     */
    @SuppressWarnings("unchecked")
    default Element extractEntityFrom(final Element xml, final String entityName) throws IOException {
        if (xml == null || !Objects.equals(xml.getName(), entityName)) {
            // The configuration xml-element is not an entity
            throw new IOException("The configuration xml-element is not a " + entityName);
        }
        // analyzing the content of xml-element
        final List<Object> content = xml.getContent();
        final Element[] entityElements = content.stream().filter(Element.class::isInstance).toArray(Element[]::new);
        if (entityElements.length != 1) {
            // The content of the entity's configuration has the wrong structure
            throw new IOException("The " + entityName + "'s configuration xml-element has wrong structure");
        }
        return entityElements[0];
    }

    Predicate<Object> isComment = Comment.class::isInstance;

    @SuppressWarnings("unchecked")
    default Element withoutComments(Element xml) {
        final List<Object> content = xml.getContent();
        // removing description comment from root element
        final List<Object> detachedContent = content.stream()
                // ignoring comments
                .filter(isComment.negate())
                // only elements will be there
                .filter(Element.class::isInstance).map(Element.class::cast).map(Element::clone)
                // new content's list (only elements)
                .collect(Collectors.toList());
        return xml.setContent(detachedContent);
    }

    /**
     * <view>
     * To convert the xml-element to the human-oriented text
     *
     * @param xml xml-element to view
     * @return the human-oriented text
     * @throws IOException if something went wrong
     */
    default String asString(Element xml) throws IOException {
        return asString(xml, false);
    }

    /**
     * <view>
     * To convert the xml-element to the xml text
     *
     * @param xml     xml-element to view
     * @param compact is need compact xml-format
     * @return the human-oriented text
     * @throws IOException if something went wrong
     */
    default String asString(Element xml, boolean compact) throws IOException {
        try (final ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            store(xml, outputStream, compact);
            final String xmlHeader = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + (compact ? "" : System.lineSeparator());
            return outputStream.toString()
//                    .replace("<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + System.lineSeparator(), "")
                    .replace(xmlHeader, "")
                    .replace(System.lineSeparator(), "\n");
        }
    }

    /**
     * <transport>
     * to store entity's content as XML to the OutputStream
     * will be used for transport objects in serialization flow
     *
     * @param out target output stream
     * @throws IOException if it cannot write to output stream
     * @see #store(OutputStream, boolean)
     * @see OutputStream
     */
    default void store(OutputStream out) throws IOException {
        store(out, true);
    }

    /**
     * <transport>
     * to store entity's content as XML to the OutputStream
     * will be used for transport objects in serialization flow or for store to file
     *
     * @param out     target output stream
     * @param compact flag which output we are expecting
     * @throws IOException if it cannot write to output stream
     * @see #store(Element, OutputStream, boolean)
     * @see XmlAware#getXML()
     * @see OutputStream
     */
    default void store(OutputStream out, boolean compact) throws IOException {
        store(getXML(), out, compact);
    }

    /**
     * <transport>
     * to store entity's content as XML to the OutputStream
     * will be used for transport objects in serialization flow or for store to file
     *
     * @param rootXmlElement xml-element to be stored
     * @param out            target output stream
     * @param compact        flag which output we are expecting
     * @throws IOException if it cannot write to output stream
     * @see Element
     * @see OutputStream
     * @see XMLOutputter
     * @see XmlAware#getXML()
     * @see XmlAware#prepareXmlDocument(Element)
     * @see XmlAware#compactXmlOutputter()
     * @see XmlAware#documentXmlOutputter()
     */
    default void store(Element rootXmlElement, final OutputStream out, boolean compact) throws IOException {
        // preparing outputter for the XML content
        final XMLOutputter outputter = compact ? compactXmlOutputter() : documentXmlOutputter();
        // preparing the JDOM document from entity's XML
        outputter.output(prepareXmlDocument(rootXmlElement), out);
        out.flush();
    }

    /**
     * <transport>
     * To store separated XML document
     * Will be used in storing to external XML files
     *
     * @param document document to store
     * @param out      target output stream
     * @throws IOException if it cannot write to output stream
     * @see Document
     * @see OutputStream
     * @see XMLOutputter#output(Document, OutputStream)
     * @see XmlAware#documentXmlOutputter()
     */
    default void store(Document document, OutputStream out) throws IOException {
        documentXmlOutputter().output(document, out);
        out.flush();
    }

    /**
     * <builder>
     * Preparing the document from entity's XML
     *
     * @return prepared XML Document
     * @see Document
     * @see XmlAware#store(OutputStream)
     */
    default Document prepareXmlDocument(final Element xml) {
        final Document xmlDocument = new Document();
//        xmlDocument.setDocType(new DocType("serverAction","serverAction.dtd"));
        return xmlDocument.setContent(Collections.singletonList(xml.clone()));
    }

    /**
     * <builder>
     * Preparing compact XML outputter to an output stream
     *
     * @return prepared XML outputter
     * @see XMLOutputter
     * @see XmlAware#store(OutputStream, boolean)
     */
    default XMLOutputter compactXmlOutputter() {
        final XMLOutputter xmlOutStream = new XMLOutputter();
        xmlOutStream.setTextNormalize(false);
        xmlOutStream.setLineSeparator("");
        xmlOutStream.setNewlines(false);
        xmlOutStream.setIndent("");
        xmlOutStream.setIndent(false);
        return xmlOutStream;
    }

    /**
     * <builder>
     * Preparing human-readable XML outputter to an output stream
     *
     * @return prepared XML outputter
     * @see XMLOutputter
     * @see XmlAware#store(OutputStream, boolean)
     */
    default XMLOutputter documentXmlOutputter() {
        final XMLOutputter xmlOutStream = new XMLOutputter();
        xmlOutStream.setTextNormalize(true);
        xmlOutStream.setLineSeparator(CRLF);
        xmlOutStream.setNewlines(true);
        xmlOutStream.setIndent("\t");
        xmlOutStream.setIndent(true);
        return xmlOutStream;
    }

    /**
     * <transport>
     * to restore entity's content from the InputStream
     * will be used for transport objects in deserialization flow
     *
     * @param in source input stream
     * @throws IOException if it cannot read from input stream
     * @see #load(InputStream)
     * @see #setXML(Element)
     * @see InputStream
     */
    default void restore(InputStream in) throws IOException {
        try {
            setXML(load(in));
        } catch (DataConversionException e) {
            e.printStackTrace(Tools.err);
            throw new IOException("Cannot restore from loaded XML");
        }
    }

    /**
     * <transport>
     * to load XML from the InputStream
     *
     * @param in source input stream
     * @return loaded xml-element
     * @throws IOException if it cannot read from input stream
     * @see InputStream
     * @see #restore(InputStream)
     */
    default Element load(InputStream in) throws IOException {
        return restoreDocumentFrom(in).getRootElement();
    }


    /**
     * <transport>
     * to load XML from the InputStream
     *
     * @param in source input stream
     * @return loaded xml-document
     * @throws IOException if it cannot read from input stream
     * @see Document
     * @see InputStream
     * @see #load(InputStream)
     */
    default Document restoreDocumentFrom(InputStream in) throws IOException {
        try {
            return prepareXmlDocument(in);
        } catch (NullPointerException | NumberFormatException e) {
            e.printStackTrace(Tools.err);
            throw new IOException("Invalid XML");
        }
    }

    /**
     * <builder>
     * Preparing the document from the InputStream
     *
     * @return prepared XML Document
     * @see Document
     * @see #load(InputStream)
     */
    default Document prepareXmlDocument(final InputStream in) throws IOException {
        try {
            return new SAXBuilder().build(in);
        } catch (JDOMException e) {
            e.printStackTrace(Tools.err);
            throw new IOException(e.getMessage());
        }
    }
}
