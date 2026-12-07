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
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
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
 * @see Link
 * @see Transport
 * @see RunnableServerUnit
 */
public class AbstractLinkFactory extends RunnableUnitAdapter implements Link.Factory {
    // the name of the factory
    private String factoryName;
    protected String description;
    private ConnectorSecurityFeature security;
    /**
     * <acessor>
     * To get the connectors security feature
     *
     * @return the connectors security feature instance or null if not assigned
     */
    @Override
    public ConnectorSecurityFeature getSecurity() {
        return security;
    }

    /**
     * <creator>
     * To create a new transport instance or open it if any
     *
     * @return the new transport instance
     * @throws IOException if it cannot open transport by security reason for example
     * @see ConnectorSecurityFeature#loginUser(String, String)
     * @see ConnectorSecurityFeature#findUser(String)
     * @see Transport#getAuthenticatedUser()
     */
    @Override
    public Transport openTransport() throws IOException {
        return null;
    }

    /**
     * <creator>
     * To create a new connector link instance and attach it to the factory
     *
     * @return the new connector link instance
     */
    @Override
    public Link openLink() {
        return null;
    }

    /**
     * <action>
     * To close the connector link instance and detach it from the factory
     *
     * @param link the connector link instance to close
     */
    @Override
    public void closeLink(Link link) {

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
