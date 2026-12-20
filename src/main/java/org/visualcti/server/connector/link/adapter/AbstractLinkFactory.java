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
package org.visualcti.server.connector.link.adapter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jdom.Attribute;
import org.jdom.Element;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.exception.ServerUnitException;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.service.Service;
import org.visualcti.server.unit.RunnableUnitAdapter;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Link:Factory:Implementation: The builder of link instances and transport instances</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Link.Factory
 * @see Link
 * @see Transport
 * @see RunnableServerUnit
 */
@SuppressWarnings("unchecked")
public abstract class AbstractLinkFactory extends RunnableUnitAdapter implements Link.Factory {
    // the name of factory's xml-element attributes that should be ignored
    private static final List<String> IGNORED_ATTRIBUTE_NAMES =
            Arrays.asList(UNIT_TYPE_PACKAGE, UNIT_TYPE_CLASS, UNIT_TYPE_EXTENDS_CLASS);
    // the name of the factory
    private String factoryName;
    // the description of the factory
    protected String description;

    @Override
    public String getRootElementName() {
        return Link.Factory.XML_ROOT_NAME;
    }

    @Override
    public Class<? extends ServerUnit> getUnitExtendsClass() {
        return Link.Factory.class;
    }

    @Override
    public void startUnitRunnable() throws IOException {
        asynchronousTasks().execute(this::manageLinkConnections);
    }

    @Override
    public void stopUnitRunnable() throws IOException {
        cancelWaitConnection();
    }

    /**
     * <acessor>
     * To get the connectors security feature
     *
     * @return the connectors security feature instance or null if not assigned
     * @see ConnectorSecurityFeature
     * @see #securityFeatureService()
     */
    @Override
    public ConnectorSecurityFeature getSecurity() {
        return isStarted() ? securityFeatureService() : null;
    }

    /**
     * <acessor>
     * To get the connectors security feature as service
     *
     * @return the connectors security feature instance or null if not assigned
     * @see ConnectorSecurityFeature
     * @see UnitRegistry#lookup(Class)
     */
    protected ConnectorSecurityFeature securityFeatureService() {
        //
        // getting the security feature instance from the unit registry
        try {
            return UnitRegistry.lookup(ConnectorSecurityFeature.class);
        } catch (ServerUnitException e) {
            // something went wrong during look up connector's security in the units registry
            dispatchError(e, "Failed to lookup security feature");
            return null;
        }
    }

    @Override
    protected Element buildUnitRootElement() {
        // building the root element of the unit by default
        final Element rootElement = super.buildUnitRootElement();
        // removing comments from element's content
        final Object[] children = rootElement.getContent().stream().filter(isComment.negate())
                .map(contentItem -> ((Element) contentItem).clone()).toArray();
        // putting content without comments
        return rootElement.setContent(Arrays.asList(children));
    }

    @Override
    protected void prepareBaseUnitXML(Element rootElement) {
        prepareBaseFactoryXML(rootElement);
    }

    /**
     * <converter>
     * To represent base parameters of the links factory as an XML element
     *
     * @param rootElement the factory configuration root xml-element
     * @see Element
     * @see #prepareBaseUnitXML(Element)
     * @see #addFactoryBasicsAttributes(Element)
     */
    protected void prepareBaseFactoryXML(Element rootElement) {
        //
        // getting the copy of the exist unit's attributes
        final List<Attribute> factoryAttributes = new ArrayList<>(rootElement.getAttributes());
        rootElement.setAttributes(Collections.emptyList());
        //
        // adding factory's attributes
        addFactoryBasicsAttributes(rootElement);
        //
        // setting back basic unit xml-attributes
        factoryAttributes.forEach(attribute -> rootElement.setAttribute(attribute.getName(), attribute.getValue()));
    }

    /**
     * <converter>
     * To add base attributes of the links factory as an XML element
     *
     * @param rootElement the factory configuration root xml-element
     * @see Element
     * @see #prepareBaseFactoryXML(Element)
     */
    protected void addFactoryBasicsAttributes(Element rootElement) {
        rootElement.setAttribute(FACTORY_NAME_ATTRIBUTE, getFactoryName());
    }

    @Override
    protected void settingUpBasePart(final Element xml) {
        // ignoring unit's building part
        // just analyzing xml-element's attributes
        final List<Attribute> factoryAttributes = xml.getAttributes();
        factoryAttributes.stream()
                .filter(attribute -> !ignoredAttribute(attribute))
                .forEach(this::applyFor);
        // just applying the element's text as the description
//        this.description = xml.getText().trim();
    }

    /**
     * <checker>
     * To check is attribute should be ignored
     *
     * @param attribute the attribute of the xml-element to check
     * @return true if attribute should be ignored
     * @see #settingUpBasePart(Element)
     */
    protected boolean ignoredAttribute(final Attribute attribute) {
        return attribute == null || IGNORED_ATTRIBUTE_NAMES.contains(attribute.getName());
    }

    /**
     * <mutator>
     * To apply attribute's value to the factory instance's field
     *
     * @param attribute the attribute of the xml-element to apply
     * @see #settingUpBasePart(Element)
     */
    protected void applyFor(final Attribute attribute) {
        if (Objects.equals(attribute.getName(), FACTORY_NAME_ATTRIBUTE)) {
            factoryName = attribute.getValue();
        }
    }

    /**
     * <builder>
     * To create a new transport (passive) instance
     *
     * @return the new transport instance
     * @throws IOException if it cannot open transport by security reason for example
     */
    @Override
    public Transport createTransport(Link.Connection connection) throws IOException {
        throw new UnsupportedOperationException("Not implemented. Please do it in the child class.");
    }

    /**
     * <builder>
     * To create a new connector link (passive) instance depends on factory's implementation
     *
     * @param userMessagesPermissions the authenticated user's permissions
     * @return the new connector link instance
     * @throws IOException if it cannot open
     * @see Link
     */
    @Override
    public Link createLink(AccessPermissionsUser userMessagesPermissions) throws IOException {
        throw new UnsupportedOperationException("Not implemented. Please do it in the child class.");
    }

    /**
     * <action>
     * To close the connector link instance and detach it from the factory
     *
     * @param link the connector link instance to close
     */
    @Override
    public void closeLink(final Link link) {
        // detaching connector link from the factory
        if (!remove(link)) {
            // could not remove the connector's link from the factory
            dispatchError("Couldn't remove from factory the link name: " + link.getName() + " ID: " + link.getId());
        }
    }

    /**
     * <mutator>
     * to add child as a connector's link<BR/>
     *
     * @param unit the unit to add
     * @return true if it's succeeded
     */
    @Override
    public boolean add(ServerUnit unit) {
        return Optional.ofNullable(unit).filter(Link.class::isInstance).map(Link.class::cast)
                .map(this::addLink).orElse(false);
    }

    /**
     * <accessor>
     * To get Type of unit as string (service, manager, subsystem, etc.)
     *
     * @return the value
     */
    @Override
    public String getType() {
        return Service.UNIT_TYPE;
    }

    /**
     * <accessor>
     * To get Name of the unit to show in UI
     *
     * @return the value
     */
    @Override
    public String getName() {
        return getFactoryName() + "Factory";
    }

    /**
     * <accessor>
     * To get Name of the factory in xml-configuration
     *
     * @return the value
     */
    protected String getFactoryName() {
        return factoryName;
    }

    protected void setFactoryName(String factoryName) {
        this.factoryName = factoryName;
    }

    /**
     * <accessor>
     * To get description of the unit
     *
     * @see #buildUnitRootElement()
     * @see #getDescription()
     */
    @Override
    protected String getUnitDescription() {
        return getDescription();
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public void setDescription(String description) {
        this.description = description;
    }
}
