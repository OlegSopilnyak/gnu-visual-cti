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
package org.visualcti.server.core.infrastructure.adapter;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.infrastructure.ServerConnector;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.unit.RunnableUnitAdapter;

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
 * @see ServerConnector
 * @see RunnableUnitAdapter
 */
public class AbstractServerConnector extends RunnableUnitAdapter implements ServerConnector {
    private String name;
    private ExecutorService asynchronousCommandExecutor;
    private ExecutorService asynchronousTasksExecutor;

    /**
     * <mutator>
     * to add child to the server unit composite units tree
     *
     * @param unit the unit to add
     * @return true if it's succeeded
     * @see ServerUnit#add(ServerUnit)
     * @see Optional
     * @see #addLinksFactory(Link.Factory)
     */
    @Override
    public boolean add(final ServerUnit unit) {
        return Optional.ofNullable(unit).filter(Link.Factory.class::isInstance)
                .map(Link.Factory.class::cast).map(this::addLinksFactory)
                .isPresent();
    }

    /**
     * <mutator>
     * to remove child from the server unit composite units tree
     *
     * @param unit the unit to remove
     * @return true if it's succeeded
     * @see ServerUnit#remove(ServerUnit)
     * @see Optional
     * @see #removeLinksFactory(Link.Factory)
     */
    @Override
    public boolean remove(final ServerUnit unit) {
        return Optional.ofNullable(unit).filter(Link.Factory.class::isInstance)
                .map(Link.Factory.class::cast).map(this::removeLinksFactory)
                .isPresent();
    }

    /**
     * <action>
     * To start the internal runnable parts of the unit
     *
     * @throws IOException if something went wrong during the internal parts starting
     * @see #Start()
     * @see #executingUnitCommands
     */
    @Override
    public void startUnitRunnable() throws IOException {
        asynchronousCommandExecutor = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors());
        asynchronousTasksExecutor = Executors.newScheduledThreadPool((int) factories().count());
        // launching main loop of the connector
        asynchronousTasksExecutor.execute(this::executingUnitCommands);
    }

    /**
     * <action>
     * To stop the internal runnable parts of the unit
     *
     * @throws IOException if something went wrong during the internal parts stopping
     * @see #Stop()
     */
    @Override
    public void stopUnitRunnable() throws IOException {
        Optional.ofNullable(asynchronousCommandExecutor).ifPresent(ExecutorService::shutdown);
        asynchronousCommandExecutor = null;
        Optional.ofNullable(asynchronousTasksExecutor).ifPresent(ExecutorService::shutdown);
        asynchronousTasksExecutor = null;
    }

    @Override
    public Executor asynchronousTasksExecutor() {
        return asynchronousTasksExecutor;
    }

    @Override
    public Executor asynchronousCommandExecutor() {
        return asynchronousCommandExecutor;
    }

    /**
     * <mutator>
     * To register the command in order to receive the request's execution result
     *
     * @param command the request command to register
     * @see ServerCommandRequest#getCorrelationID()
     */
    @Override
    public void registerCommand(ServerCommandRequest command) {

    }

    /**
     * <mutator>
     * To unregister the command waiting for the request's execution result
     *
     * @param commandCorrelationId the correlation id of the request command to unregister
     */
    @Override
    public void unRegisterCommand(String commandCorrelationId) {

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
}
