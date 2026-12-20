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

import org.visualcti.server.core.infrastructure.ServerCorePart;
import org.visualcti.server.core.infrastructure.adapter.AbstractServerConnector;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.service.Service;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Implementation: The service-container of connector's links factories and the unit's commands executor</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see AbstractServerConnector
 * @see Service
 * @see ServerCorePart
 */
public class ServerConnectorService extends AbstractServerConnector implements Service, ServerCorePart {
    private static final String XML_ROOT_NAME = "Connector";
    // service's instance (only one for the server's classloader)
    private static ServerConnectorService instance;

    /**
     * <builder>
     * To get access to the Security Service instance as a singleton
     *
     * @return the singleton of the manager
     */
    public static ServerConnectorService getInstance() {
        if (instance == null) {
            synchronized (ServerConnectorService.class) {
                if (instance == null) {
                    instance = new ServerConnectorService();
                    instance.unitPath = instance.getName();
                }
            }
        }
        return instance;
    }

    @Override
    public Class<? extends ServerUnit> getUnitClass() {
        return ServerConnectorService.class;
    }

    @Override
    public String getUnitBuilderMethodName() {
        return "getInstance";
    }

    @Override
    public String getName() {
        return XML_ROOT_NAME;
    }

    @Override
    public boolean isChildrenEnabled() {
        return true;
    }

    @Override
    protected String getUnitDescription() {
        return " Server's connectors manager service ";
    }

    private ServerConnectorService() {
    }
}
