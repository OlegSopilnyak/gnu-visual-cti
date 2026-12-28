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
package org.visualcti.server.connector.link.transport;

import java.io.IOException;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.message.UnitMessage;

/**
 * <transport-part-deliverer>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:TransportPart:Deliverer: The action's results deliverer from server to the connected client
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see TransportPart
 * @see UnitMessageDeliverer
 */
public interface ActionResultDeliverer extends UnitMessageDeliverer, TransportPart {
    /**
     * <low-level>
     * To send the event to the connected client in the low-level manner asynchronously
     *
     * @param event event to send to the connected client
     * @throws IOException if transport is not ready for data exchange
     * @see UnitMessage
     * @see Link#dispatch(UnitMessage)
     * @see UnitMessageDeliverer#isOnline()
     */
    default void send(UnitMessage event) throws IOException {
        if (isOnline()) {
            // preparing event for delivering to the connected client
            // putting it in the output queue in case of remote connection
            preparingEventDelivery(event);
        } else {
            throw new IOException("Transport is not ready for data exchange");
        }
    }

    /**
     * <action>
     * Preparing event for delivering to the connected client.<BR/>
     * Usually putting it to the output queue in order to deliver to the connected client in the low-level manner
     *
     * @param event event's instance to delivery to the connected client
     * @throws IOException if the packet cannot be prepared for the data exchange
     * @see UnitMessage
     * @see #deliveryPacket(byte[])
     * @see #send(UnitMessage)
     */
    default void preparingEventDelivery(UnitMessage event) throws IOException {
        // do nothing
    }

    /**
     * <low-level>
     * Delivering the packet(binary) to the connected client
     *
     * @param binaryEventPacket packet of the event-message as binary to deliver to the connected client
     * @throws IOException if something went wrong
     * @see UnitMessage
     * @see #preparingEventDelivery(UnitMessage)
     */
    default void deliveryPacket(byte[] binaryEventPacket) throws IOException {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    /**
     * <notify>
     * To notify that the delivery the events to the client is starting
     *
     * @see #deliveringTo()
     * @see UnitMessageDeliverer#isStartingDeliveryTo()
     */
    default void startingDeliveryTo() {
        // doing nothing
    }

    /**
     * <accessor>
     * To check if the process of delivery event-messages to the client is active
     *
     * @return true if the process of delivery is active
     * @see #startedDeliveryTo()
     */
    default boolean isOnlineDeliveryTo() {
        return false;
    }

    /**
     * <notify>
     * To notify that the delivery the events to the client is started
     *
     * @see #deliveringTo()
     */
    default void startedDeliveryTo() {
        // do nothing
    }

    /**
     * <notify>
     * To notify that the delivery the events to the client is finished
     *
     * @see #deliveringTo()
     */
    default void stoppedDeliveryTo() {
        // do nothing
    }

    /**
     * <action>
     * Taking the packet to delivery
     *
     * @return packet of the event as binary to delivery or null if there is no any sent packet
     * @see #deliveringTo()
     */
    default byte[] takeOutputPacket() {
        return null;
    }

    /**
     * <action>
     * The main loop of delivering the events to the connected client
     *
     * @see UnitMessageDeliverer#transportIsStarting()
     * @see UnitMessageDeliverer#isOnline()
     * @see UnitMessageDeliverer#dispatchEvent(String)
     * @see UnitMessageDeliverer#dispatchError(String)
     * @see UnitMessageDeliverer#dispatchError(Throwable, String)
     * @see UnitMessageDeliverer#shouldStopDeliveringFrom()
     * @see TransportPart#connectionIsBroken()
     * @see #startedDeliveryTo()
     * @see #stoppedDeliveryTo()
     * @see #takeOutputPacket()
     * @see #isStoppingDeliveryTo()
     * @see #deliveryPacket(byte[])
     * @see #startedDeliveryTo()
     * @see #stoppedDeliveryTo()
     */
    default void deliveringTo() {
        // notifying that the delivery of packets to the connected client is active but not yet working
        startingDeliveryTo();
        //
        // waiting for all transport's threads starts
        if (transportIsStarting()) {
            dispatchEvent("Delivery packets to connected client starts.");
        } else {
            dispatchError("Transport is not ready for delivery.");
            // last activity of the deliverer of packets to the connected client
            stoppedDeliveryTo();
            return;
        }
        // notifying that the deliverer of packets to the connected client is working now
        startedDeliveryTo();
        //
        // scanning the queue to send events
        while (isOnline()) {
            // getting the packet from the sent-packets queue
            final byte[] packet = takeOutputPacket();
            // checking is the delivery stopping
            if (isStoppingDeliveryTo()) {
                // detected delivery stopping packet in the sent-packets queue leaving the main loop
                break;
            }
            if (packet != null && packet.length > 0) {
                try {
                    deliveryPacket(packet);
                } catch (IOException e) {
                    // something went wrong therefore leaving the main loop
                    dispatchError(e, "Cannot delivery the event to the client.");
                    // marking the transport as broken (the exception caught)
                    connectionIsBroken();
                    // leaving the main loop
                    break;
                }
            }
        }
        // stopping of the packets receiving process as well
        shouldStopDeliveringFrom();
        // last activity of the deliverer of packets to the connected client
        stoppedDeliveryTo();
    }

    /**
     * <action>
     * Checking is the delivery stopping
     *
     * @return true if the delivery stopping packet is detected in the sent-packets queue
     */
    default boolean isStoppingDeliveryTo() {
        return false;
    }
}
