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
package org.visualcti.server.connector.link.factory.socket;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.atomic.AtomicBoolean;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.connector.link.adapter.AbstractLinkFactory;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Link:Factory:Network Socket: The container of the connector's links and link's transports</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Link.Factory
 * @see AbstractLinkFactory
 */
public class SocketLinkFactory extends AbstractLinkFactory implements Link.Factory {
    // The port of network server-socket to listen and make connection
    private int port = 1777;
    //The network socket
    private ServerSocket server = null;
    private final AtomicBoolean started = new AtomicBoolean(false);

    @Override
    public Class<? extends ServerUnit> getUnitClass() {
        return SocketLinkFactory.class;
    }

    @Override
    public void startUnitRunnable() throws IOException {
        // creating the network connection listener
        server = new ServerSocket(port);
        // setting up the factory state flag
        started.getAndSet(true);
        // starting the unit runnable
        super.startUnitRunnable();
    }

    @Override
    public Link.Connection connectionEstablished() {
        if (!started.get()) {
            return null;
        }
        // start waiting for the network connection
        try {
            return new SocketLinkConnection(server.accept());
        } catch (IOException e) {
            if (started.get()) {
                // marking the factory as broken one
                this.currentUnitState(UnitState.BROKEN);
                // clearing the factory state flag
                started.getAndSet(false);
            }
        }
        return null;
    }

    @Override
    public void cancelWaitConnection() throws IOException {
        //
        // clearing the factory state flag
        started.getAndSet(false);
        //
        // closing the network connection listener
        server.close();
        server = null;
    }

    @Override
    public Transport createTransport(final Link.Connection connection) throws IOException {
        return new SocketLinkTransport(connection);
    }

    @Override
    public Link createLink(final AccessPermissionsUser userMessagesPermissions) {
        return new SocketConnectorLink(userMessagesPermissions);
    }
}
