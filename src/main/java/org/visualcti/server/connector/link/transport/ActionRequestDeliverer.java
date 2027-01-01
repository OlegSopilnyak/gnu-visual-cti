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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import org.visualcti.core.XmlAware;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.event.model.UnitMessages;

/**
 * <transport-part-deliverer>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:TransportPart:Deliverer: The action's requests deliverer from connected client to the server
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see TransportPart
 * @see UnitMessageDeliverer
 * @see XmlAware
 */
public interface ActionRequestDeliverer extends UnitMessageDeliverer, TransportPart, XmlAware {
    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner asynchronously<BR/>
     * Usually put it to the command queue for {@link Link#getCommandRequest()}
     *
     * @return server command request or null if not available
     * @throws IOException if transport is not ready for data exchange
     * @see ServerCommandRequest
     * @see Link#getCommandRequest()
     */
    default ServerCommandRequest receive() throws IOException {
        if (isOnline()) {
            // getting the packet from the received-packets queue
            final MessagePacket packet = takeReceivedPacket();
            if (packet == null) {
                // taken nothing from input packets pool, leaving the method returning null ¯\_(ツ)_/¯
                return null;
            }
            //
            // analyzing taken packet's properties
            if (packet.isLast()) {
                // detected delivery stopping packet, leaving the method returning null
                return null;
            } else if (packet.isEmpty()) {
                // taken packet has no data so leaving the method returning null
                return null;
            }
            //
            // converting received binary packet as xml-text to the message's xml-element
            return Optional.ofNullable(UnitMessages.factorySingleton()
                            // building command request from received message's xml-element
                            .build(load(new ByteArrayInputStream(packet.data())), ServerCommandRequest.class))
                    .map(commandRequest -> {
                        // assigning link-id for received command request
                        commandRequest.setLinkId(getLink().getId().toString());
                        // returning restored command request
                        return commandRequest;
                    }).orElse(null);
        } else {
            throw new IOException("Transport is not ready for data exchange");
        }
    }

    /**
     * <accessor>
     * To get the link associated with transport
     *
     * @return link associated with transport instance
     * @see #receive()
     */
    Link getLink();

    /**
     * <action>
     * Taking the delivered packet
     *
     * @return packet of the request as binary delivered from the connected client or null if there is no any received packet
     * @see MessagePacket
     * @see #receive()
     */
    default MessagePacket takeReceivedPacket() {
        return null;
    }

    /**
     * <action>
     * The main loop of delivering the events from the connected client
     *
     * @see UnitMessageDeliverer#transportIsStarting()
     * @see UnitMessageDeliverer#isOnline()
     * @see UnitMessageDeliverer#dispatchEvent(String)
     * @see UnitMessageDeliverer#dispatchError(String)
     * @see UnitMessageDeliverer#dispatchError(Throwable, String)
     * @see Deliverer.Runnable#setSenderState(Deliverer.State)
     * @see Deliverer.Runnable#setReceiverState(Deliverer.State)
     * @see TransportPart#connectionIsBroken()
     * @see #skipDataReceiving()
     * @see #receivePacket()
     * @see TransportPart#connectionIsBroken()
     */
    default void deliveringFrom() {
        // notifying that the delivery of packets from the connected client is active but not yet working
        setReceiverState(STARTING);
        //
        // waiting for all transport's threads starts
        if (transportIsStarting()) {
            dispatchEvent("Delivery packets from connected client starts.");
        } else {
            dispatchError("Transport is not ready for delivery.");
            // notifying transport that the sender to the connected client gone offline
            setReceiverState(OFFLINE);
            return;
        }
        // notifying that the deliverer of packets from the connected client is working now
        setReceiverState(ONLINE);
        //
        // waiting for all transport deliverers been online
        if (!transportIsOnline()) {
            // failed, finishing up the delivery of packets from the connected client
            // notifying transport that the receiver from the connected client gone offline
            setReceiverState(OFFLINE);
            // request to stop the sender
            stopDeliveringTo();
            return;
        }
        //
        // receiving packets
        while (isOnline()) {
            // checking would it need to ignore steps below
            if (skipDataReceiving()) {
                // for testing purposes only
                sleepFor(100);
                // to skip sent packet's receiving below
                continue;
            }
            //
            // receiving the raw packet as binary from the connected client if a packet is there
            try {
                final byte[] rawPacket = receivePacket();
                if (rawPacket == null) {
                    // there is no received data so waiting for 50 millis before the next packet getting try
                    sleepFor(50);
                } else if (isOnline()) {
                    // if transport is online then transferring the received packet
                    // for further receiving by receive() method
                    forReceiverPacket(buildFor(rawPacket));
                }
            } catch (IOException e) {
                // something went wrong therefore leaving the main loop
                dispatchError(e, "Cannot receive the packet.");
                // marking the transport as broken (the exception caught)
                connectionIsBroken();
                // leaving the main loop
                break;
            }
        }
        // request to stop the sender
        stopDeliveringTo();
        //
        // notifying transport that the receiver from the connected client gone offline
        setReceiverState(OFFLINE);
    }

    /**
     * Requesting stop packets' delivery for the transport's sender
     */
    default void stopDeliveringTo() {
        // putting last MessagePacket for sender
        forSenderPacket(buildLastPacket());
        // checking if the sender is working
        if (getSenderState() == ONLINE) {
            // initialize stopping of the packets sending process because it's working
            setSenderState(STOPPING);
        }
    }

    /**
     * <checker>
     * To check pause receiving flag value
     * for testing purposes only
     *
     * @return true if it needs to pause packets receiving
     */
    default boolean skipDataReceiving() {
        return false;
    }

    /**
     * <lowest-level>
     * To receive the server command request from connected client in the low-level manner
     *
     * @return server command request
     * @throws IOException if something went wrong
     * @see #deliveringFrom()
     */
    default byte[] receivePacket() throws IOException {
        throw new UnsupportedOperationException("Not supported yet.");
    }
}
