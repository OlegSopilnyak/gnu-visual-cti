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
package org.visualcti.server.core.infrastructure;

import java.io.IOException;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.service.Service;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector: The service-container of connector's links factories and the unit's commands executor</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see ServerCorePart
 * @see Service
 */
public interface ServerConnector extends ServerCorePart, Service {
    /**
     * <mutator>
     * To add links factory
     *
     * @param factory the links factory to add
     * @return true if successfully added
     * @see Link.Factory
     * @see Service#add(ServerUnit)
     */
    default boolean addLinksFactory(final Link.Factory factory) {
        return Service.super.add(factory);
    }

    /**
     * <mutator>
     * To remove links factory
     *
     * @param factory the links factory to remove
     * @return true if successfully removed
     * @see Link.Factory
     * @see Service#remove(ServerUnit)
     */
    default boolean removeLinksFactory(final Link.Factory factory) {
        return Service.super.remove(factory);
    }

    /**
     * <accessor>
     * To get access to the added factories as Stream
     *
     * @return the stream to the factories managed by the connector
     * @see Stream
     * @see Link.Factory
     * @see Service#children()
     */
    default Stream<Link.Factory> factories() {
        return children().filter(Link.Factory.class::isInstance).map(Link.Factory.class::cast)
                .collect(Collectors.toList()).stream();
    }

    /**
     * <checker>
     * To check is unit can start according the internal state
     *
     * @return true if unit can start
     */
    @Override
    default boolean canStartUnit() {
        return factories().findAny().isPresent();
    }

    /**
     * <accessor>
     * To get the reference to the executor for the attached links and transports
     *
     * @return the asynchronous command requests executor
     * @see Executor
     * @see Link.Factory#asynchronousTasks()
     * @see Link#asynchronousTasks()
     */
    Executor asynchronousTasksExecutor();

    /**
     * <accessor>
     * To get the reference to asynchronous command requests executor
     *
     * @return the asynchronous command requests executor
     * @see Executor
     */
    Executor asynchronousCommandExecutor();

    /**
     * <deilvery>
     * To delivery the event to the events consumer
     *
     * @param message the message to delivery
     */
    default void delivery(UnitMessage message) {
        for(Iterator<Link.Factory> iterator = factories().iterator(); iterator.hasNext();) {
            try {
                iterator.next().dispatchResult(message);
            } catch (IOException e) {
                dispatchError(e, "Error while delivering message [" + message + "]: ");
            }
        }
    }

    /**
     * <action>
     * The main loop of the units commands execution.<BR/>
     * The commands are getting from connector's links and executing asynchronously.
     *
     * @see #factories()
     * @see Link.Factory#commands()
     * @see #launchExecutionFor(ServerCommandRequest)
     * @see Service#waitFor(long, RunnableServerUnit)
     */
    default void executingUnitCommands() {
        if (Service.serviceIsReady(this)) {
            dispatchEvent("Connector's command execution starts.");
        } else {
            dispatchError("Connector is not ready.");
            return;
        }
        //
        // scanning factories in order to launch commands execution asynchronously
        while (isStarted()) {
            // getting the command requests and launching execution for each of them in the separated threads
//            factories().flatMap(Link.Factory::commands).filter(Objects::nonNull).forEach(this::launchExecutionFor);
            factories().flatMap( factory-> factory.commands().stream()).filter(Objects::nonNull).forEach(this::launchExecutionFor);
//            Link.Factory[] factories = factories().toArray(Link.Factory[]::new);
//            ServerCommandRequest[] requests = Stream.of(factories)
//                    .flatMap(factory -> {
////                        ServerCommandRequest[] commands = factory.commands().toArray(ServerCommandRequest[]::new);
//                        ServerCommandRequest[] commands = grabCommands(factory);
//                        return Stream.of(commands);
//                    })
//                    .filter(request -> {
//                        return request != null;
//                            })
//                    .toArray(ServerCommandRequest[]::new);
//
//            Stream.of(requests)
//                    .forEach( request -> {
//                        launchExecutionFor(request);
//                    })
//            ;
            // waiting for the 100 milliseconds
            Service.waitFor(100, this);
        }
    }

//    static ServerCommandRequest[] grabCommands(Link.Factory factory) {
//        return factory.commands().toArray(new ServerCommandRequest[0]);
//    }

    /**
     * <action>
     * To launch execution of the command request in the separated thread
     *
     * @param command the command request to execute
     * @see #executingUnitCommands()
     * @see #asynchronousCommandExecutor()
     * @see Executor#execute(Runnable)
     * @see #executeCommand(ServerCommandRequest)
     */
    default void launchExecutionFor(final ServerCommandRequest command) {
        // launching command execution in the separated thread of the executor
        asynchronousCommandExecutor().execute(() -> executeCommand(command));
    }

    /**
     * <action>
     * To execute the command request in the separated thread
     *
     * @param command the command request to execute
     * @see #launchExecutionFor(ServerCommandRequest)
     */
    default void executeCommand(final ServerCommandRequest command) {
        final String unitPath = command.getUnitPath();
        if (command.isNeedResponse()) {
            // registering command in order to receive the request's execution result
            registerCommand(command);
        }
        try {
            // executing command for the unit from units registry
            ((ServerUnit) UnitRegistry.lookup(unitPath, ServerUnit.class)).execute(command);
            dispatchEvent("Executed command type [" + command.getFamilyType() + "] for the ServerUnit with path: " + unitPath);
        } catch (Exception e) {
            dispatchError(e, "Cannot execute command for the ServerUnit with path: " + unitPath);
        } finally {
            // unregistering command in order to avoid memory leaks
            unRegisterCommand(command.getCorrelationID());
        }
    }

    /**
     * <mutator>
     * To register the command in order to receive the request's execution result
     *
     * @param command the request command to register
     * @see ServerCommandRequest#getCorrelationID()
     */
    void registerCommand(ServerCommandRequest command);

    /**
     * <mutator>
     * To unregister the command waiting for the request's execution result
     *
     * @param commandCorrelationId the correlation id of the request command to unregister
     */
    void unRegisterCommand(String commandCorrelationId);
}
