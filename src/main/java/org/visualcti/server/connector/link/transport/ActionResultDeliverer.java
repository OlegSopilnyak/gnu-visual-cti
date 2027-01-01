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

import static org.visualcti.server.connector.link.transport.Deliverer.State.OFFLINE;
import static org.visualcti.server.connector.link.transport.Deliverer.State.ONLINE;
import static org.visualcti.server.connector.link.transport.Deliverer.State.STARTING;
import static org.visualcti.server.connector.link.transport.Deliverer.State.STOPPING;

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
            // transferring the packet for delivery to client
            forSenderPacket(
                    // building message-packet and putting it to the output queue
                    buildFor(
                            // preparing unit-event's string representation
                            event.asString(event.getXML(), true)
                    )
            );
        } else {
            throw new IOException("Transport is not ready for data exchange");
        }
    }

    /**
     * <lowest-level>
     * Delivering the packet(binary) to the connected client
     *
     * @param packetData packet of the event-message as binary to deliver to the connected client
     * @throws IOException if something went wrong
     * @see UnitMessage
     * @see #send(UnitMessage)
     * @see #deliveringTo()
     */
    default void deliveryPacketData(byte[] packetData) throws IOException {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    /**
     * <action>
     * Taking the packet to delivery
     *
     * @return packet of the event as binary to delivery or null if there is no any sent packet
     * @see MessagePacket
     * @see #deliveringTo()
     */
    default MessagePacket takeSenderPacket() {
        return null;
    }

    /**
     * <action>
     * The main loop of delivering the events to the connected client
     *
     * @see UnitMessageDeliverer#transportIsStarting()
     * @see UnitMessageDeliverer#transportIsOnline()
     * @see UnitMessageDeliverer#isOnline()
     * @see UnitMessageDeliverer#dispatchEvent(String)
     * @see UnitMessageDeliverer#dispatchError(String)
     * @see UnitMessageDeliverer#dispatchError(Throwable, String)
     * @see Deliverer.Runnable#setSenderState(Deliverer.State)
     * @see Deliverer.Runnable#setReceiverState(Deliverer.State)
     * @see TransportPart#connectionIsBroken()
     * @see #takeSenderPacket()
     * @see #deliveryPacketData(byte[])
     */
    default void deliveringTo() {
        // notifying that the delivery of packets to the connected client is active but not yet working
        setSenderState(STARTING);
        //
        // waiting for all transport's threads starts
        if (transportIsStarting()) {
            dispatchEvent("Delivery packets to connected client starts.");
        } else {
            // failed, finishing up the delivery of packets to the connected client
            dispatchError("Transport is not ready for delivery.");
            // notifying transport that the sender to the connected client gone offline
            setSenderState(OFFLINE);
            return;
        }
        // notifying that the deliverer of packets to the connected client is working now (deliverer's online)
        setSenderState(ONLINE);
        //
        // waiting for all transport deliverers been online
        if (!transportIsOnline()) {
            // failed, finishing up the delivery of packets to the connected client
            dispatchError("Transport is not ready for delivery.");
            // notifying transport that the sender to the connected client gone offline
            setSenderState(OFFLINE);
            // request to stop the receiver
            stopDeliveringFrom();
            return;
        }
        //
        // scanning the queue to send events to the connected client
        while (isOnline()) {
            // getting the packet from the sent-packets queue
            final MessagePacket packet = takeSenderPacket();
            if (packet == null) {
                // taken nothing from output packets pool skipping below steps ¯\_(ツ)_/¯
                continue;
            }
            //
            // analyzing taken packet's properties
            if (packet.isLast()) {
                // detected delivery stopping packet leaving the main loop
                break;
            } else if (packet.isEmpty()) {
                // taken packet has no data so skipping data delivering to the connected client
                continue;
            }
            //
            // packet's data delivering to the connected client
            try {
                deliveryPacketData(packet.data());
            } catch (IOException e) {
                // something went wrong during data delivery therefore leaving the main loop
                dispatchError(e, "Cannot delivery the event to the client.");
                // marking the transport as broken (the exception caught)
                connectionIsBroken();
                // leaving the main loop
                break;
            }
        }
        // request to stop the receiver
        stopDeliveringFrom();
        //
        // notifying transport that the sender to the connected client gone offline
        setSenderState(OFFLINE);
    }

    /**
     * Requesting stop packets' delivery for the transport's receiver
     */
    default void stopDeliveringFrom() {
        // putting the last MessagePacket for receiver
        forReceiverPacket(buildLastPacket());
        // checking if the receiver is working
        if (getReceiverState() == ONLINE) {
            // initialize stopping of the packets receiving process because it's working
            setReceiverState(STOPPING);
        }
    }
}
