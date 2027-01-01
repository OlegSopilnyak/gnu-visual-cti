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
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.connector.link.transport.Deliverer;
import org.visualcti.server.connector.link.transport.MessagePacket;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport:Implementation: The transport between server and client in order to link's connection</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see TransportDeliverersRunnable
 * @see Transport
 */
public abstract class AbstractLinkTransport extends TransportDeliverersRunnable implements Transport {
    // requesting login 3 times before reject
    private final static int MAX_ATTEMPTS = 3;
    // the special packet's content to stop transport's messages exchange
    private final static String LAST_PACKET_CONTENT = "LAST_MESSAGE_PACKET";
    // the special packet instance to stop transport's messages exchange
    private static volatile MessagePacket builtLastPacket = null;
    // the flag to indicate that transport is authenticated
    private volatile boolean authenticated = false;
    // outgoing packets stuff
    protected final BlockingQueue<MessagePacket> sentEventPackets = new LinkedBlockingQueue<>();
    // incoming packets stuff
    protected final BlockingQueue<MessagePacket> receivedCommandPackets = new LinkedBlockingQueue<>();
    protected final AtomicBoolean skipPacketsReceiving = new AtomicBoolean(false);
    // I/O streams to provide data exchange
    protected final InputStream connectedIn;
    protected final OutputStream connectedOut;

    protected AbstractLinkTransport(Link.Connection connection) throws IOException {
        connectedIn = connection.getInputStream();
        connectedOut = connection.getOutputStream();
    }

    @Override
    public int maxAuthenticationAttempts() {
        return MAX_ATTEMPTS;
    }

    @Override
    public boolean authenticated() {
        return authenticated;
    }

    @Override
    public void authenticated(boolean flag) {
        authenticated = flag;
    }

    @Override
    public void startUnitRunnable() throws IOException {
        if (isOnline()) {
            // all deliverers' threads are working now
            return;
        }
        // preparing stuff to launch deliverers threads
        final long waitForMilliseconds = 500;
        final CountDownLatch latch = new CountDownLatch(2);
        final Executor executor = getLink().asynchronousTasks();
        //
        // launching sending packets process
        executor.execute(() -> {
            latch.countDown();
            deliveringTo();
        });
        //
        // launching receiving packets process
        executor.execute(() -> {
            latch.countDown();
            deliveringFrom();
        });
        //
        // waiting for all deliverers launch
        try {
            if (!latch.await(waitForMilliseconds, TimeUnit.MILLISECONDS)) {
                final String message = "Some Transport's Deliverers aren't Started.";
                dispatchError(new TimeoutException(), message);
                throw new IOException(message);
            }
        } catch (InterruptedException e) {
            final String message = "Broken CountDownLatch.";
            dispatchError(e, message);
            throw new IOException(message, e);
        }
        //
        // to wait for the threads' starting during half of second
        waitForWorkingThreads(true, waitForMilliseconds);
    }


    @Override
    public void stopUnitRunnable() throws IOException {
        if (isOffline()) {
            // all deliverers' threads are not working at the moment
            return;
        }
        //
        // all deliverers' threads are working now, to stop them put last-packet-message to all queues
        stopDeliveringTo();
        stopDeliveringFrom();
        //
        // to wait for the threads' stopping during 900 milliseconds
        waitForWorkingThreads(false, 900);
    }
    @Override
    public void currentUnitState(final UnitState unitState) {
        // updating the state of the unit
        super.currentUnitState(unitState);
        // waiting for working threads' states changed according to the new unit state
        switch (unitState) {
            case ACTIVE:
                log("Unit state changed to ACTIVE");
                // doing nothing here
                break;
            case PASSIVE:
                log("Unit state changed to PASSIVE");
                // cleaning all queues content
                sentEventPackets.clear();
                receivedCommandPackets.clear();
                break;
            case BROKEN:
                log("Unit state changed to BROKEN");
                // doing nothing here
                break;
            default:
                throw new IllegalArgumentException("Unknown unit state: " + unitState);
        }
    }

    /**
     * <action>
     * Transferring the packet for delivery to client
     *
     * @param packet the event's packet to delivery
     * @see MessagePacket
     */
    @Override
    public void forSenderPacket(final MessagePacket packet) {
        if (packet != null && !sentEventPackets.offer(packet)) {
            dispatchError("Cannot transfer for sending " + packet);
        }
    }

    /**
     * <action>
     * Pop up the packet for delivery to the connected client
     *
     * @return packet of the event as binary to delivery or null if there is no any sent packet
     * @see MessagePacket
     * @see #deliveringTo()
     */
    @Override
    public MessagePacket takeSenderPacket() {
        if (isOnline()) {
            try {
                return Optional.ofNullable(
                        sentEventPackets.poll(100, TimeUnit.MILLISECONDS)
                ).orElse(MessagePacket.EMPTY);
            } catch (InterruptedException e) {
                dispatchError(e, "Cannot pool the event's packet to delivery.");
                return MessagePacket.EMPTY;
            }
        } else {
            return MessagePacket.EMPTY;
        }
    }

    /**
     * <action>
     * Transferring the packet for delivery from client
     *
     * @param packet the event's packet to delivery
     * @see MessagePacket
     */
    @Override
    public void forReceiverPacket(final MessagePacket packet) {
        if (packet != null && !receivedCommandPackets.offer(packet)) {
            dispatchError("Cannot transfer received " + packet);
        }
    }

    /**
     * <action>
     * Pop up the packet for delivered from the connected client
     *
     * @return packet of the request as binary delivered from the connected client or null if there is no any received packet
     * @see MessagePacket
     * @see #receive()
     */
    @Override
    public MessagePacket takeReceivedPacket() {
        if (isOnline()) {
            try {
                return Optional.ofNullable(
                        receivedCommandPackets.poll(100, TimeUnit.MILLISECONDS)
                ).orElse(MessagePacket.EMPTY);
            } catch (InterruptedException e) {
                dispatchError(e, "Cannot pool the received packet.");
                return MessagePacket.EMPTY;
            }
        } else {
            return MessagePacket.EMPTY;
        }
    }

    /**
     * <builder>
     * To create new message packet
     *
     * @param packet packet as string
     * @return new message packet instance
     * @see MessagePacket
     */
    @Override
    public MessagePacket buildFor(final String packet) {
        return LAST_PACKET_CONTENT.equals(packet) ? buildLastPacket() : new TransportMessagePaket(packet);
    }

    /**
     * <builder>
     * To create new message packet
     *
     * @param packet binary packet as byte array
     * @return new message packet instance
     * @see MessagePacket
     */
    @Override
    public MessagePacket buildFor(final byte[] packet) {
        return new TransportMessagePaket(packet);
    }

    /**
     * <builder>
     * To build or get the last message packet
     *
     * @return the last message packet instance
     * @see MessagePacket
     * @see MessagePacket#isLast()
     */
    @Override
    public MessagePacket buildLastPacket() {
        if (builtLastPacket != null) {
            return builtLastPacket;
        }
        synchronized (MessagePacket.class) {
            if (builtLastPacket == null) {
                builtLastPacket = new TransportMessagePaket(LAST_PACKET_CONTENT, true);
            }
        }
        return builtLastPacket;
    }

    /**
     * <checker>
     * To check pause receiving flag value
     * for testing purposes only
     *
     * @return true if it needs to pause packets receiving
     */
    @Override
    public boolean skipDataReceiving() {
        return skipPacketsReceiving.get();
    }

    /**
     * <accessor>
     * To get Type of unit as string (service, manager, subsystem, etc.)
     *
     * @return the value
     */
    @Override
    public String getType() {
        return "[transport]";
    }

    /**
     * <accessor>
     * To get Name of the unit to show in UI
     *
     * @return the value
     */
    @Override
    public String getName() {
        return getLink().getName() + "Transport";
    }

    @Override
    public void close() throws IOException {
        Transport.super.close();
        authenticated = false;
    }

    /// private methods
    // logging transport's activity
    private void log(String message) {
//        System.out.println(Thread.currentThread().getName() + ":== " + message + ". Online: " + isOnline());
    }

    // to wait for the deliverers states becoming to expected one during milliseconds
    private void waitForWorkingThreads(final Deliverer.State expected, final long howLong) throws IOException {
        final long stepRange = 50;
        // waiting for transport's state's becoming during input parameter milliseconds maximum
        for (long step = 0; step < howLong; step += stepRange) {
            if (getSenderState() == expected && getReceiverState() == expected) {
                // working threads states became as expected
                return;
            }
            // sleeping for 50 milliseconds
            try {
                TimeUnit.MILLISECONDS.sleep(stepRange);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                final String failedMessage = "Transport: Can't sleep during " + stepRange + " milliseconds";
                dispatchError(e, failedMessage);
                throw new IOException(failedMessage, e);
            }
        }
        // working threads states didn't become as expected
        final String failedMessage = "Transport:  The State didn't become as expected: " +
                (expected == Deliverer.State.ONLINE ? "[Online]" : "[Offline]") + " during " +
                howLong + " milliseconds";
        dispatchError(failedMessage);
        throw new IOException(failedMessage);
    }

    private void waitForWorkingThreads(boolean online, long howLongMilliseconds) throws IOException {
        waitForWorkingThreads(online ? Deliverer.State.ONLINE : Deliverer.State.OFFLINE, howLongMilliseconds);
    }

    /// inner classes
    private static final class TransportMessagePaket implements MessagePacket {
        private final byte[] binary;
        private final boolean last;
        private final boolean empty;

        public TransportMessagePaket(final byte[] binary) {
            this.empty = binary == null || binary.length == 0;
            this.binary = this.empty ? new byte[0] : binary;
            last = false;
        }

        public TransportMessagePaket(final String message) {
            this(message, false);
        }

        public TransportMessagePaket(final String message, final boolean last) {
            this.empty = message == null || message.trim().isEmpty();
            this.last = last;
            this.binary = this.empty || this.last ? new byte[0] : message.getBytes();
        }

        /**
         * <accessor>
         * To get binary data of message
         *
         * @return binary data of message
         */
        @Override
        public byte[] data() {
            return binary;
        }

        /**
         * <accessor>
         * To check if message is last in the packets stream
         *
         * @return true if message is last in the packets stream
         */
        @Override
        public boolean isLast() {
            return last;
        }

        /**
         * <accessor>
         * To check if message is empty
         *
         * @return true if message is empty
         */
        @Override
        public boolean isEmpty() {
            return empty;
        }
    }
}
