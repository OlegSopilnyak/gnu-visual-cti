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
package org.visualcti.server.connector.link;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.action.UnitActionError;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandExecutable;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.core.unit.message.command.ServerCommandResponse;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Link: The link between server and client in order to manage server's features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see RunnableServerUnit
 */
public interface Link extends RunnableServerUnit {
    @Override
    default boolean isNeedRegistration() {
        return false;
    }

    /**
     * <accessor>
     * To get the link's id for messages' correlation
     *
     * @return the link's factory instance
     * @see ServerCommandExecutable#getLinkId()
     */
    UUID getId();

    /**
     * <accessor>
     * To get the link's factory
     *
     * @return the link's factory instance
     */
    default Factory getFactory() {
        return Optional.ofNullable(getOwner())
                .filter(Factory.class::isInstance).map(Factory.class::cast)
                .orElseThrow(() -> new IllegalStateException("Link factory as the unit's owner, is not set"));
    }

    /**
     * <accessor>
     * To get the link's transport
     *
     * @return the link's transport instance
     */
    default Transport getTransport() {
        return children().filter(Transport.class::isInstance).map(Transport.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Link's transport as the unit's child, is not set"));
    }

    /**
     * <accessor>
     * Check is this Link is alive
     *
     * @return true if link is alive, false otherwise
     * @see Transport#isReady()
     * @see ServerUnit#children()
     */
    default boolean isAlive() {
        return children().findAny().isPresent() && getTransport().isReady();
    }

    /**
     * <accessor>
     * To get the Server Command from external connected client to execute on server's site<BR/>
     * if there's no command in the link, the call will return null
     *
     * @return command to execute on the server's site or null if no command in link
     * @throws IOException if transport is not ready for data exchange
     * @see ServerCommandRequest
     * @see Transport#receive()
     * @see #isAlive()
     */
    default ServerCommandRequest getCommandRequest() throws IOException {
        return isAlive() ? getTransport().receive() : null;
    }

    /**
     * <dispatcher>
     * To dispatch event, error, or command response from the link as the result of server's command execution
     *
     * @param message action's message to dispatch
     * @throws IOException if transport is not ready for data exchange
     * @see UnitMessage
     * @see ServerCommandResponse
     * @see UnitActionEvent
     * @see UnitActionError
     * @see Transport#send(UnitMessage)
     * @see #isAlive()
     */
    default void dispatchCommandResult(UnitMessage message) throws IOException {
        if (isAlive()) {
            getTransport().send(message);
        }
    }

    @Override
    default void close() throws IOException {
        Stop();
    }

    /**
     * <flag>
     * To test is this Link is closed
     *
     * @return true if link is closed
     */
    default boolean isClosed() {
        return !isStarted();
    }

    /**
     * <accessor>
     * To get the asynchronous tasks executor
     *
     * @return the asynchronous tasks executor
     * @see Factory#asynchronousTasks()
     */
    default Executor asynchronousTasks() {
        return isAlive() ? getFactory().asynchronousTasks() : null;
    }

    interface ServerCommandExecutor {
        /**
         * <action>
         * To execute the server command request
         *
         * @param request the server command request
         */
        void execute(ServerCommandRequest request);
    }
    /**
     * <connector>
     * <p>Title: Visual CTI Java Telephony Server</p>
     * <p>Description: VisualCTI Applications Server,<br>
     * Connector:Link:Factory: The builder of link instances and transport instances</p>
     * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
     * <p>Company: Prominic Ukraine Co.</p>
     *
     * @author Sopilnyak Oleg
     * @version 3.2
     * @see Link
     * @see Transport
     * @see RunnableServerUnit
     */
    interface Factory extends RunnableServerUnit {
        // The name of root configuration xml-element
        String XML_ROOT_NAME = "factory";
        String FACTORY_NAME_ATTRIBUTE = "name";

        /**
         * <accessor>
         * To get the asynchronous tasks executor
         *
         * @return the asynchronous tasks executor
         */
        Executor asynchronousTasks();

        /**
         * <acessor>
         * To get the connectors security feature
         *
         * @return the connectors security feature instance or null if not assigned
         */
        ConnectorSecurityFeature getSecurity();

        /**
         * <creator>
         * To create a new transport instance or open it if any
         *
         * @return the new transport instance
         * @throws IOException if it cannot open transport by security reason for example
         * @see ConnectorSecurityFeature#loginUser(String, String)
         * @see ConnectorSecurityFeature#findUser(String)
         * @see Transport#authenticatedUser()
         */
        Transport openTransport() throws IOException;

        /**
         * <creator>
         * To create a new connector link instance and attach it to the factory
         *
         * @return the new connector link instance
         * @throws IOException if it cannot open
         * @see Link
         */
        Link openLink() throws IOException;

        /**
         * <action>
         * To close the connector link instance and detach it from the factory
         *
         * @param link the connector link instance to close
         */
        void closeLink(Link link);

        /**
         * <accessor>
         * To get the factory's active links
         *
         * @return the new stream of active links
         * @see Link
         */
        default Stream<Link> activeLinks() {
            return children().filter(Link.class::isInstance).map(Link.class::cast).filter(Link::isAlive);
        }

        /**
         * <accessor>
         * To get the factory's stream of command requests to execute
         *
         * @return the new stream server command request instance
         * @see ServerCommandRequest
         */
        default Stream<ServerCommandRequest> commands() {
            return activeLinks().map(Factory::commandRequestOf).filter(Objects::nonNull);
        }

        /**
         * <action>
         * Getting the command request from the link in order to execute it
         *
         * @param link the connector's link  the source of command requests
         * @return request to execute command or null if the link does not have it
         */
        static ServerCommandRequest commandRequestOf(Link link) {
            try {
                return link.getCommandRequest();
            } catch (IOException e) {
                link.dispatchError(e, "Cannot get the command request");
                return null;
            }
        }
    }
}
