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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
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
     * @return server command request
     * @throws IOException if transport is not ready for data exchange
     * @see ServerCommandRequest
     * @see Link#getCommandRequest()
     */
    default ServerCommandRequest receive() throws IOException {
        if (isOnline()) {
            // checking is the delivery stopping
            if (isStoppingDeliveryFrom()) {
                // detected delivery stopping packet in the received-packets queue returns null
                return null;
            }
            // getting the packet from the received-packets queue
            final byte[] packet = takeReceivedPacket();
            //
            // converting received binary packet as xml-text to the message's xml-element
            return packet == null || packet.length == 0
                    ? null
                    : Optional.ofNullable(UnitMessages.factorySingleton()
                            // building command request from received message's xml-element
                            .build(load(new ByteArrayInputStream(packet)), ServerCommandRequest.class))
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
     * Checking is the delivery stopping
     *
     * @return true if the delivery stopping packet is detected in the received-packets queue
     */
    default boolean isStoppingDeliveryFrom() {
        return false;
    }

    /**
     * <action>
     * Taking the delivered packet
     *
     * @return packet of the request as binary delivered from the connected client or null if there is no any received packet
     * @throws IOException if the packet cannot be prepared for the data exchange
     */
    default byte[] takeReceivedPacket() throws IOException {
        return null;
    }

    /**
     * <action>
     * The main loop of delivering the events from the connected client
     *
     * @see UnitMessageDeliverer#transportIsStarting()
     * @see UnitMessageDeliverer#isOnline()
     * @see UnitMessageDeliverer#shouldStopDeliveringTo()
     * @see UnitMessageDeliverer#dispatchEvent(String)
     * @see UnitMessageDeliverer#dispatchError(String)
     * @see UnitMessageDeliverer#dispatchError(Throwable, String)
     * @see #startedDeliveryFrom()
     * @see #stoppedDeliveryFrom()
     * @see #isStoppingDeliveryFrom()
     * @see #isSkipReceivePacket()
     * @see #receivePacket()
     * @see #putReceivedPacket(byte[])
     * @see TransportPart#connectionIsBroken()
     */
    default void deliveringFrom() {
        // notifying that the delivery of packets from the connected client is active but not yet working
        startingDeliveryFrom();
        //
        // waiting for all transport's threads starts
        if (transportIsStarting()) {
            dispatchEvent("Delivery packets from connected client starts.");
        } else {
            dispatchError("Transport is not ready for delivery.");
            return;
        }
        // notifying that the deliverer of packets from the connected client is working now
        startedDeliveryFrom();
        //
        // receiving packets
        while (isOnline()) {
            // checking is the delivery stopping
            if (isStoppingDeliveryFrom()) {
                // detected delivery stopping packet in the received-packets queue leaving the main loop
                break;
            } else if (isSkipReceivePacket()) {
                // for testing purposes only
                sleepFor(100);
                // to skip sent packet's receiving below
                continue;
            }
            //
            // receiving the packet as binary from the connected client if is there
            try {
                final byte[] packet = receivePacket();
                // checking is the delivery stopping
                if (isStoppingDeliveryFrom()) {
                    // detected delivery stopping packet in the received-packets queue leaving the main loop
                    break;
                }
                //
                // analyzing received packet
                if (packet != null && packet.length > 0) {
                    // transferring the delivered from the connected client packet data
                    // putting it to the input queue in order to take it further
                    putReceivedPacket(packet);
                } else {
                    // there is no received data so waiting for 50 millis before the next packet getting try
                    sleepFor(50);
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
        // stopping of the packets sending process as well
        shouldStopDeliveringTo();
        // last activity of the deliverer of packets from the connected client
        stoppedDeliveryFrom();
    }

    /**
     * <action>
     * Preparing delivered packet from the connected client.<BR/>
     * Usually putting it to the input queue in order to receive it further
     *
     * @param packet packet's instance delivered from the connected client
     * @throws IOException if something went wrong
     * @see #deliveringFrom() ()
     * @see #takeReceivedPacket()
     */
    default void putReceivedPacket(byte[] packet) throws IOException {
        // do nothing here
    }

    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner
     *
     * @return server command request
     * @throws IOException if something went wrong
     * @see #deliveringFrom()
     */
    default byte[] receivePacket() throws IOException {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    /**
     * <notify>
     * To notify that the delivery the events to the client is starting
     *
     * @see #deliveringFrom()
     * @see UnitMessageDeliverer#isStartingDeliveryFrom()
     */
    default void startingDeliveryFrom() {
        // doing nothing
    }

    /**
     * <accessor>
     * To check if the process of delivery event-messages to the client is active
     *
     * @return true if the process of delivery is active
     * @see #startedDeliveryFrom()
     */
    default boolean isOnlineDeliveryFrom() {
        return false;
    }

    /**
     * <notify>
     * To notify that the delivery the requests from the client is started
     *
     * @see #deliveringFrom()
     */
    default void startedDeliveryFrom() {
        // do nothing
    }

    /**
     * <notify>
     * To notify that the delivery the requests from the client is stopped
     *
     * @see #deliveringFrom()
     */
    default void stoppedDeliveryFrom() {
        // do nothing
    }

    /**
     * <checker>
     * To check pause receiving flag value
     * for testing purposes only
     *
     * @return true if it needs to pause packets receiving
     */
    default boolean isSkipReceivePacket() {
        return false;
    }

    // waiting for milliseconds provided by parameter
    static void sleepFor(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
