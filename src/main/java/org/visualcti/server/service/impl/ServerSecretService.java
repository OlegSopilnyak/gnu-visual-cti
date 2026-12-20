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
package org.visualcti.server.service.impl;

import java.util.Objects;
import java.util.function.Predicate;
import org.jdom.Comment;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.adapter.AbstractConnectorSecurityFeature;
import org.visualcti.server.core.infrastructure.ServerCorePart;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.service.Service;
import org.visualcti.server.system.manager.ServerServicesManager;
import org.visualcti.server.unit.ServerUnitAdapter;

/**
 * <security>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementaion: The security for server console's connection service</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see AbstractConnectorSecurityFeature
 * @see Service
 * @see ServerCorePart
 */
public class ServerSecretService extends AbstractConnectorSecurityFeature implements Service, ServerCorePart {
    private static final String XML_ROOT_NAME = "SecurityManager";
    // is unit's path is same as current unit's name
    private static final Predicate<String> isCurrentUnitName = unitPath ->
            Objects.equals(unitPath, SERVER_CONSOLE_SECURITY_NAME);
    // service's instance (only one for the server's classloader)
    private static ServerSecretService instance;

    /**
     * <builder>
     * To get access to the Security Service instance as a singleton
     *
     * @return the singleton of the manager
     */
    public static ServerSecretService getInstance() {
        if (instance == null) {
            synchronized (ServerServicesManager.class) {
                if (instance == null) {
                    instance = new ServerSecretService();
                    instance.unitPath = instance.getName();
                }
            }
        }
        return instance;
    }

    /**
     * <action>
     * To reset the unit's path value to default one<BR>
     * Used only for tests purposes
     *
     * @see #unitPath
     * @see #getName()
     */
    public void resetUnitPath() {
        this.unitPath = getName();
    }

    /**
     * <accessor>
     * To get the service's unit path by default
     *
     * @return default unit path value
     */
    @Override
    public String defaultServiceUnitPath() {
        return "Security";
    }

    @Override
    public String getType() {
        return "[secret-service]";
    }

    @Override
    public Class<? extends ServerUnit> getUnitClass() {
        return ServerSecretService.class;
    }

    @Override
    public Class<? extends ServerUnit> getUnitExtendsClass() {
        return Service.class;
    }

    @Override
    public String getUnitBuilderMethodName() {
        return "getInstance";
    }

    @Override
    protected String getUnitDescription() {
        return " Server's connectors security manager service ";
    }

    /**
     * <accessor>
     * To get the name of the root element name in XML result
     *
     * @return the name of the unit's root element
     * @see XmlAware#getRootElementName()
     * @see XmlAware#getXML()
     */
    @Override
    public String getRootElementName() {
        return XML_ROOT_NAME;
    }

    @Override
    public void close() {
        // updating the unit path value by default service's unit path
        unitPath = defaultServiceUnitPath();
    }

    /**
     * <converter>
     * To represent entity as an XML element
     *
     * @return entity's XML
     * @see Element
     * @see Service#XML_ROOT_NAME
     * @see ServerUnitAdapter#getXML()
     * @see #getUnitDescription()
     */
    @Override
    public Element getXML() {
        return new Element(Service.XML_ROOT_NAME)
                .addContent(new Comment(getUnitDescription()))
                .addContent((Element) super.getXML().clone());
    }

    /**
     * <action>
     * To do something before register unit in the units registry<BR>
     * updating the unit path value by default unit path of the manager if it needs
     *
     * @see ServerUnitAdapter#beforeRegisterUnit()
     * @see #unitPath
     * @see Service#defaultServiceUnitPath()
     */
    @Override
    protected void beforeRegisterUnit() {
        if (isEmptyString.or(isCurrentUnitName).test(unitPath)) {
            // updating the unit path value by default service's unit path
            unitPath = defaultServiceUnitPath();
        }
    }

    /**
     * <converter>
     * To build parameters of the root XML element of the unit (for unit building)
     *
     * @return built the root unit's XML element
     * @see #getXML()
     * @see XmlAware#withoutComments(Element)
     */
    @Override
    protected Element buildUnitRootElement() {
        return withoutComments(super.buildUnitRootElement());
    }

    /// private methods
    private ServerSecretService() {
    }
}
