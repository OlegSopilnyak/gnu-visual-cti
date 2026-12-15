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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.jdom.Attribute;
import org.jdom.Element;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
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
    private static final List<String> ignoredAttributeNames = Arrays.asList(UNIT_TYPE_PACKAGE, UNIT_TYPE_CLASS);
    // the name of the factory
    private String factoryName;
    // the description of the factory
    protected String description;

    /**
     * <acessor>
     * To get the connectors security feature
     *
     * @return the connectors security feature instance or null if not assigned
     * @see ConnectorSecurityFeature
     * @see UnitRegistry#lookup(Class)
     */
    @Override
    public ConnectorSecurityFeature getSecurity() {
        if (!isStarted()) {
            // the factory is not started yet
            return null;
        }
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
    protected void settingUpBasePart(final Element xml) {
        // just analyzing element's attributes
        final List<Attribute> factoryAttributes = xml.getAttributes();
        factoryAttributes.stream()
                .filter(attribute -> !ignoredAttribute(attribute))
                .forEach(this::applyFor);
        // just applying the element's text as the description
        this.description = xml.getText().trim();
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
        return attribute == null || ignoredAttributeNames.contains(attribute.getName());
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
     * <creator>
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
     * <creator>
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
            dispatchError( "Couldn't removed from factory the link name: " + link.getName() + " ID: " + link.getId());
        }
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
        return getFactoryName() + "Connector";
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

    /**
     * <accessor>
     * To get description of the unit
     *
     * @see #buildUnitRootElement()
     */
    @Override
    protected String getUnitDescription() {
        return description;
    }

}
