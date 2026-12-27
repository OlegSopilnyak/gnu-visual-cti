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
import java.util.Optional;
import org.visualcti.server.connector.link.transport.ActionRequestDeliverer;
import org.visualcti.server.connector.link.transport.ActionResultDeliverer;
import org.visualcti.server.connector.link.transport.Authenticator;
import org.visualcti.server.connector.link.transport.TransportPart;
import org.visualcti.server.connector.link.transport.UnitMessageDeliverer;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport: The transport of messages between connected server and client in order to implement
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Link
 * @see RunnableServerUnit
 * @see Authenticator
 * @see ActionResultDeliverer
 * @see ActionRequestDeliverer
 */
public interface Transport extends Authenticator, ActionResultDeliverer, ActionRequestDeliverer, RunnableServerUnit {
    @Override
    default boolean isNeedRegistration() {
        return false;
    }

    /**
     * <checker>
     * To check is unit can start according the internal state (transport is authenticated)
     *
     * @return true if unit can start
     * @see RunnableServerUnit#canStartUnit()
     * @see Authenticator#authenticated()
     */
    @Override
    default boolean canStartUnit() {
        return authenticated();
    }

    /**
     * <accessor>
     * To check is the Transport working (in service) at the moment
     *
     * @return true if runnable unit is started
     * @see RunnableServerUnit#isStarted()
     * @see TransportPart#isStarted()
     */
    @Override
    default boolean isStarted() {
        return RunnableServerUnit.super.isStarted();
    }

    @Override
    default void connectionIsBroken() {
        currentUnitState(UnitState.BROKEN);
    }

    /**
     * <accessor>
     * To check is Transport online (authenticated messages exchange is working to the both directions)
     *
     * @return true if Transport is online
     * @see RunnableServerUnit#isStarted()
     * @see UnitMessageDeliverer#isOnline()
     */
    @Override
    default boolean isOnline() {
        return isActiveDeliveryTo() && isActiveDeliveryFrom();
    }

    /**
     * <accessor>
     * To check is Transport offline (messages exchange isn't working to any direction)
     *
     * @return true if Transport is offline
     * @see RunnableServerUnit#isStopped()
     */
    default boolean isOffline() {
        return !isActiveDeliveryTo() && !isActiveDeliveryFrom();
    }

    /**
     * <accessor>
     * To check is transport ready for data exchange with associated connected client
     *
     * @return true if transport is ready for data exchange
     * @see #isOnline()
     */
    default boolean isEngineOnline() {
        return isOnline();
    }

    /**
     * <accessor>
     * to get the associated with transport link
     *
     * @return associated with transport link
     * @see ServerUnit#getOwner()
     * @see ActionRequestDeliverer#getLink()
     */
    @Override
    default Link getLink() {
        return Optional.ofNullable(getOwner())
                .filter(Link.class::isInstance).map(Link.class::cast)
                .orElseThrow(() -> new IllegalStateException("Transport is not associated with link"));
    }

    /**
     * <low-level>
     * To send the event to the connected client in the low-level manner asynchronously<BR/>
     * Usually get it from the events queue for {@link Link#dispatch(UnitMessage)}
     *
     * @param event event to send
     * @throws IOException if transport is not ready for data exchange
     * @see UnitMessage
     * @see Link#dispatch(UnitMessage)
     */
//    void send(UnitMessage event) throws IOException;

    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner asynchronously<BR/>
     * Usually put it to the command queue for {@link Link#getCommandRequest()}
     *
     * @return server command request
     * @throws IOException if transport is not ready for data exchange
     * @see ServerCommandRequest
     * @see Link#getCommandRequest()
     */
//    ServerCommandRequest receive() throws IOException;

    @Override
    default void close() throws IOException {
        Stop();
    }

    /**
     * <dispatch>
     * To create and dispatch the error
     *
     * @param description the description of the error
     * @see UnitMessageDeliverer#dispatchError(String)
     * @see RunnableServerUnit#dispatchError(String)
     */
    @Override
    default void dispatchError(String description) {
        RunnableServerUnit.super.dispatchError(description);
    }

    /**
     * <dispatch>
     * To create and dispatch the error
     *
     * @param cause       the cause of the error
     * @param description the description of the event
     * @see UnitMessageDeliverer#dispatchError(Throwable, String)
     * @see RunnableServerUnit#dispatchError(Throwable, String)
     */
    @Override
    default void dispatchError(Throwable cause, String description) {
        RunnableServerUnit.super.dispatchError(cause, description);
    }

    /**
     * <dispatch>
     * To create and dispatch the event
     *
     * @param description the description of the event
     * @see UnitMessageDeliverer#dispatchEvent(String)
     * @see RunnableServerUnit#dispatchEvent(String)
     */
    @Override
    default void dispatchEvent(String description) {
        RunnableServerUnit.super.dispatchEvent(description);
    }
}
