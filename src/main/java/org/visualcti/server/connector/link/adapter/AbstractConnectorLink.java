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
import java.util.Optional;
import java.util.UUID;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.command.ServerCommandExecutable;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.unit.RunnableUnitAdapter;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Link:Implementation: The link between server and client in order to manage server's features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see RunnableUnitAdapter
 * @see Link
 */
public class AbstractConnectorLink extends RunnableUnitAdapter implements Link {
    private final UUID id;
    private String name;
    private final AccessPermissionsUser userMessagesPermissions;

    protected AbstractConnectorLink(AccessPermissionsUser userMessagesPermissions) {
        // saving the messages permissions
        this.userMessagesPermissions = userMessagesPermissions;
        // initializing link-id for the new link's instance
        id = UUID.randomUUID();
    }

    /**
     * <accessor>
     * To get the link's id for messages' correlation
     *
     * @return the link's factory instance
     * @see ServerCommandExecutable#getLinkId()
     */
    @Override
    public UUID getId() {
        return id;
    }

    /**
     * <accessor>
     * To get Name of the unit to show in UI
     *
     * @return the value
     */
    @Override
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public boolean canStartUnit() {
        return isAlive();
    }

    /**
     * <checker>
     * To check is it permitted to transmit the message through the link
     *
     * @param message the message to check
     * @return true if permitted, false otherwise
     */
    protected boolean isTransmitPermitted(final UnitMessage message) {
        return message != null && isStarted() && isAlive() && Optional.ofNullable(userMessagesPermissions)
                .map(userPermissions -> userPermissions.isPermitted(message))
                .orElse(false);
    }

    @Override
    public ServerCommandRequest getCommandRequest() throws IOException {
        return Optional.ofNullable(getTransport().receive()).filter(this::isTransmitPermitted)
                .map(request -> {
                    // assigning the link's id value to the command request
                    request.setLinkId(id.toString());
                    return request;
                }).orElse(null);
    }

    @Override
    public void dispatchResult(final UnitMessage message) throws IOException {
        if (isTransmitPermitted(message)) {
            getTransport().send(message);
        }
    }

    @Override
    public boolean add(final ServerUnit unit) {
        return Optional.ofNullable(unit).filter(Transport.class::isInstance).map(Transport.class::cast)
                .map(this::addTransport).orElse(false);
    }
}
