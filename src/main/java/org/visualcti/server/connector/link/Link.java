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

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.core.infrastructure.ServerConnector;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.command.ServerCommandExecutable;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.core.unit.message.command.ServerCommandResponse;
import org.visualcti.server.service.Service;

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
     * To get Type of unit as string (service, manager, subsystem, etc.)
     *
     * @return the value
     */
    @Override
    default String getType() {
        return "[connector-link]";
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
     * To get Name of the unit to show in UI
     *
     * @return the value
     * @see #getFactory()
     * @see Link.Factory#getName()
     */
    @Override
    default String getName() {
        return getFactory().getName() + "Link";
    }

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
     * <mutator>
     * to add the transport to the connector's link
     *
     * @param transport the transport to add
     * @return true if it's succeeded
     */
    default boolean addTransport(final Transport transport) {
        return RunnableServerUnit.super.add(transport);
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
     * @see Transport#isEngineOnline()
     * @see ServerUnit#children()
     */
    default boolean isAlive() {
        return children().findAny().isPresent() && getTransport().isEngineOnline();
    }

    /**
     * <checker>
     * To check is unit can start according the internal state
     *
     * @return true if unit can start
     */
    @Override
    default boolean canStartUnit() {
        return isAlive();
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
    ServerCommandRequest getCommandRequest() throws IOException;

    /**
     * <dispatcher>
     * To dispatch event, error, or command response through the link as the result of server's command execution
     *
     * @param message action's message to dispatch
     * @throws IOException if transport is not ready for data exchange
     * @see UnitMessage
     * @see Transport#send(UnitMessage)
     */
    void deliveryUnitMessage(UnitMessage message) throws IOException;

    @Override
    default void close() throws IOException {
        Stop();
        getFactory().closeLink(this);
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

    /**
     * <connector>
     * <p>Title: Visual CTI Java Telephony Server</p>
     * <p>Description: VisualCTI Applications Server,<br>
     * Connector:Link:Connection: The connection between server and client</p>
     * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
     * <p>Company: Prominic Ukraine Co.</p>
     *
     * @author Sopilnyak Oleg
     * @version 3.2
     */
    interface Connection extends Closeable {
        /**
         * <accesssor>
         * To get the input stream of the connection
         *
         * @return the input stream
         * @throws IOException if an I/O error occurs
         */
        InputStream getInputStream() throws IOException;

        /**
         * <accesssor>
         * To get the output stream of the connection
         *
         * @return the output stream
         * @throws IOException if an I/O error occurs
         */
        OutputStream getOutputStream() throws IOException;
    }

    /**
     * <connector>
     * <p>Title: Visual CTI Java Telephony Server</p>
     * <p>Description: VisualCTI Applications Server,<br>
     * Connector:Link:Factory: The container of the connector's links and link's transports</p>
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
         * To get the description of the factory
         *
         * @return the description of the factory
         */
        String getDescription();

        /**
         * <mutator>
         * To change the value of the factory's description
         *
         * @param description the new value of the factory's description
         */
        void setDescription(String description);

        /**
         * <accessor>
         * To get the server connector
         *
         * @return the reference to the server connector
         * @see ServerConnector
         */
        default ServerConnector getConnector() {
            return Optional.ofNullable(getOwner())
                    .filter(ServerConnector.class::isInstance).map(ServerConnector.class::cast)
                    .orElseThrow(() -> new IllegalStateException("Server Connector as the unit's owner, is not set"));
        }

        /**
         * <accessor>
         * To get the asynchronous tasks executor
         *
         * @return the asynchronous tasks executor
         */
        default Executor asynchronousTasks() {
            return getConnector().asynchronousTasksExecutor();
        }

        /**
         * <action>
         * The main loop of the factory's connections management
         *
         * @see #connectionEstablished()
         * @see #createTransport(Connection)
         * @see Transport#authenticate(ConnectorSecurityFeature)
         * @see #createLink(AccessPermissionsUser)
         * @see ServerUnit#add(ServerUnit)
         * @see Link#addTransport(Transport)
         * @see Link#Start()
         */
        default void manageLinkConnections() {
            if (Service.serviceIsReady(this)) {
                dispatchEvent("Connector's command execution starts.");
            } else {
                dispatchError("Connector is not ready.");
                return;
            }
            while (isStarted()) {
                // waiting for the connection established by the links factory
                final Connection connection = connectionEstablished();
                if (connection != null) {
                    // the connector's connection established well
                    try {
                        dispatchEvent("Connector's connection established.");
                        // creating the transport for the connection
                        final Transport transport = createTransport(connection);
                        //
                        // authenticating the connected client
                        transport.authenticate(getSecurity()).ifPresent(userMessagesPermissions -> {
                            //
                            // established connection is authenticated
                            dispatchEvent("Connector's connection authenticated.");
                            // creating the link of the messages' exchange permitted by the user's permissions
                            try {
                                final Link connectorLink = createLink(userMessagesPermissions);
                                // adding the transport to the link
                                connectorLink.add(transport);
                                // adding the link to the factory
                                add(connectorLink);
                                // starting the connector's link
                                connectorLink.Start();
                                dispatchEvent("Started the Connector's Link :" + connectorLink.getName());
                            } catch (IOException e) {
                                dispatchError(e, "Cannot start connector's connection link.");
                            }
                        });
                        //
                        // waiting for 100 milliseconds before next connection taking
                        Service.waitFor(100L, this);
                    } catch (IOException e) {
                        dispatchError(e, "Cannot start connector's messages transport.");
                    }
                }
            }
        }

        /**
         * <notification>
         * The connection established by the links factory<BR/>
         * It is a blocking operation.
         *
         * @return the connection established by the links factory
         * @see #cancelWaitConnection()
         */
        Connection connectionEstablished();

        /**
         * <action>
         * To cancel the waiting for connection
         *
         * @see #stopUnitRunnable()
         * @see #connectionEstablished()
         */
        default void cancelWaitConnection() throws IOException {
            // doing nothing here
            // it depends on the implementation
        }

        /**
         * <acessor>
         * To get the connectors security feature
         *
         * @return the connectors security feature instance or null if not assigned
         */
        ConnectorSecurityFeature getSecurity();

        /**
         * <creator>
         * To create a new transport (passive) instance
         *
         * @param connection the connection to create the transport for
         * @return the new transport instance
         * @throws IOException if it cannot open transport by security reason for example
         */
        Transport createTransport(Connection connection) throws IOException;

        /**
         * <creator>
         * To create a new connector link (passive) instance depends on factory's implementation
         *
         * @param userMessagesPermissions the authenticated user's permissions
         * @return the new connector link instance
         * @throws IOException if it cannot open
         * @see Link
         */
        Link createLink(AccessPermissionsUser userMessagesPermissions) throws IOException;

        /**
         * <mutator>
         * to add the connector's link to the factory
         *
         * @param link the link to add
         * @return true if it's succeeded
         * @see ServerUnit#add(ServerUnit)
         */
        default boolean addLink(final Link link) {
            return RunnableServerUnit.super.add(link);
        }

        /**
         * <action>
         * To close the connector link instance and detach it from the factory
         *
         * @param link the connector link instance to close
         */
        void closeLink(Link link);

        /**
         * <accessor>
         * To get access to the added connector-links
         *
         * @return the stream to the links list managed by factory
         * @see Stream
         * @see Link
         * @see #children()
         */
        default Stream<Link> links() {
            return children().filter(Link.class::isInstance).map(Link.class::cast);
        }

        /**
         * <accessor>
         * To get the factory's active links
         *
         * @return the new stream of active links
         * @see Link
         * @see #links()
         * @see Link#isAlive()
         */
        default Stream<Link> activeLinks() {
            return links().filter(Link::isAlive);
        }

        /**
         * <accessor>
         * To get the factory's collection of commands requests to execute
         *
         * @return the new collection of server command requests instances
         * @see ServerCommandRequest
         */
        default Collection<ServerCommandRequest> commands() {
            return activeLinks().map(Factory::commandRequestOf).filter(Objects::nonNull).collect(Collectors.toList());
        }

        /**
         * <dispatcher>
         * To dispatch event, error, or command response through the link as the result of server's command execution
         *
         * @param message action's message to dispatch
         * @throws IOException if transport is not ready for data exchange
         * @see UnitMessage
         * @see Transport#send(UnitMessage)
         */
        default void dispatchResult(UnitMessage message) throws IOException {
            if (!isStarted()) {
                dispatchError("Factory isn't started yet.");
                return;
            }
            switch (message.getMessageType()) {
                case RESPONSE:
                    final ServerCommandResponse response = (ServerCommandResponse) message;
                    final String connectorLinkId = response.getLinkId();
                    try {
                        final UUID linkId = UUID.fromString(connectorLinkId);
                        final Optional<Link> targetLink = activeLinks()
                                .filter(link -> Objects.equals(link.getId(), linkId)).findFirst();
                        if (targetLink.isPresent()) {
                            targetLink.get().deliveryUnitMessage(response);
                        } else {
                            dispatchError("No link found for response with id " + connectorLinkId);
                            deliveryTo(activeLinks(), message);
                        }
                    } catch (IllegalArgumentException e) {
                        dispatchError("Invalid link id in response: " + connectorLinkId);
                        deliveryTo(activeLinks(), message);
                        return;
                    }
                    break;
                case EVENT:
                case ERROR:
                    deliveryTo(activeLinks(), message);
                    break;
                default:
                    dispatchError("Unsupported message type: " + message.getMessageType() + " to delivery!");
                    break;
            }
        }

        // delivering the unit's message to each link from the links stream
        static void deliveryTo(final Stream<Link> links, final UnitMessage message) throws IOException {
            for (Iterator<Link> iterator = links.iterator(); iterator.hasNext(); ) {
                iterator.next().deliveryUnitMessage(message);
            }
        }

        /**
         * <accessor>
         * To get Type of unit as string (service, manager, subsystem, etc.)
         *
         * @return the value
         */
        @Override
        default String getType() {
            return "[connector-link-factory]";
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
