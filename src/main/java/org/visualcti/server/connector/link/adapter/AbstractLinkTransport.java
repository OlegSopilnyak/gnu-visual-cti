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
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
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
    // the special packet to stop transport's messages exchange
    private final static String LAST_PACKET = "LAST_MESSAGE_PACKET";
    // the flag to indicate that transport is authenticated
    private volatile boolean authenticated = false;
    // outgoing packets stuff
//    private volatile DelivererState sendingState = DelivererState.OFFLINE;
//    private final AtomicBoolean sendingActive = new AtomicBoolean(false);
//    private final AtomicBoolean sendingOnline = new AtomicBoolean(false);
    protected final BlockingQueue<MessagePacket> sentEventPackets = new LinkedBlockingQueue<>();
    // incoming packets stuff
//    private volatile DelivererState receivingState = DelivererState.OFFLINE;
//    private final AtomicBoolean receivingActive = new AtomicBoolean(false);
//    private final AtomicBoolean receivingOnline = new AtomicBoolean(false);
    protected final BlockingQueue<MessagePacket> receivedCommandPackets = new LinkedBlockingQueue<>();
    protected final AtomicBoolean skipPacketsReceiving = new AtomicBoolean(false);
    // I/O streams to provide data exchange
    protected final InputStream connectedIn;
    protected final OutputStream connectedOut;

    protected AbstractLinkTransport(Link.Connection connection) throws IOException {
        connectedIn = connection.getInputStream();
        connectedOut = connection.getOutputStream();
    }
//
//    @Override
//    public boolean isStartingDelivererTo() {
//        return sendingState == DelivererState.STARTING;
//    }

//    @Override
//    public boolean isStartingDeliveryFrom() {
//        return receivingState == DelivererState.STARTING;
//    }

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
            // all queues' threads are working now
            return;
        }
        final Executor executor = getLink().asynchronousTasks();
        // launching sending packets process
        executor.execute(this::deliveringTo);
        // launching receiving packets process
        executor.execute(this::deliveringFrom);
        // to wait for the threads' starting during half of second
        waitForWorkingThreads(true, 500);
    }

    @Override
    public void stopUnitRunnable() throws IOException {
        if (isOffline()) {
            // all queues' threads are not working at the moment
            return;
        }
        // all queues' threads are working now, to stop them put last-packet-message to all queues
        stopDeliveringTo();
        stopDeliveringFrom();
//        if (!stopDeliveringTo() || !stoppingDeliveryFrom()) {
//            dispatchError("Unable to initiate stopping the transport");
//            return;
//        }
        // to wait for the threads' stopping during 400 milliseconds
        waitForWorkingThreads(false, 400);
    }

    //    @Override
//    public boolean stoppingDeliveringTo() {
//        return canStopWorking(sentEventPackets);
//    }
//
//    @Override
//    public boolean stoppingDeliveryFrom() {
//        return canStopWorking(receivedCommandPackets);
//    }
//
    @Override
    public void currentUnitState(final UnitState unitState) {
        // updating the state of the unit
        super.currentUnitState(unitState);
        // waiting for working threads' states changed according to the new unit state
        switch (unitState) {
            case ACTIVE:
                log("Unit state changed to ACTIVE");
                //
//                // to wait for the threads' starting
//                waitForWorkingThreads(true);
                break;
            case PASSIVE:
                log("Unit state changed to PASSIVE");
//                //
//                // to wait for the threads' stopping
//                waitForWorkingThreads(false);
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

    void log(String message) {
        System.out.println(Thread.currentThread().getName() + ":== " + message + ". Online: " + isOnline());
    }

    @Override
    public void forSenderPacket(final MessagePacket packet) {
        if (isOnline() && packet != null) {
            if (!sentEventPackets.offer(packet)) {
                dispatchError("Cannot transfer for sending " + packet);
            }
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
        if (isOnline() && packet != null) {
            if (!receivedCommandPackets.offer(packet)) {
                dispatchError("Cannot transfer received " + packet);
            }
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
//    // stopping the tread which is working with queue putting special packet to it
//    private static boolean canStopWorking(final BlockingQueue<String> queue) {
//        return queue.offer(LAST_PACKET);
//    }
//
    // to wait for the working threads states' become
    private void waitForWorkingThreads(final Deliverer.State state, long howLongMilliseconds) throws IOException {
        final long stepRange = 50;
        // waiting for transport's state's becoming during input parameter milliseconds maximum
        for (long step = 0; step < howLongMilliseconds; step += stepRange) {
            if (getSenderState() == state && getReceiverState() == state) {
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
                (state == Deliverer.State.ONLINE ? "[Online]" : "[Offline]") + " during " +
                howLongMilliseconds + " milliseconds";
        dispatchError(failedMessage);
        throw new IOException(failedMessage);
    }

    private void waitForWorkingThreads(boolean online, long howLongMilliseconds) throws IOException {
        waitForWorkingThreads(online ? Deliverer.State.ONLINE : Deliverer.State.OFFLINE, howLongMilliseconds);
    }

    // waiting for transport's readiness during 1 second maximum
//    private boolean transportIsStarted() {
//        for (int i = 0; i < 10 && !isStarted(); i++) {
//            try {
//                TimeUnit.MILLISECONDS.sleep(100);
//            } catch (InterruptedException e) {
//                // doing nothing here
//            }
//        }
//        return isStarted();
//    }

    // sending unit events from the sent-event packets queue to the sender's implementation
//    private void sendingPackets() {
//        if (transportIsStarted()) {
//            dispatchEvent("Transport's packets sending starts.");
//        } else {
//            dispatchError("Transport is not ready.");
//            return;
//        }
//        // setting up thread is working flag
//        sendingOnline.getAndSet(true);
//        log("Started sending packets");
//        //
//        // scanning the sent-event packets queue
//        while (isEngineOnline()) {
//            try {
//                // getting the packet from the sent-event packets queue
//                final String eventPacket = sentEventPackets.poll(100L, TimeUnit.MILLISECONDS);
//                if (LAST_PACKET.equals(eventPacket)) {
//                    // last packet is sent stopping packets queue processing leaving the main loop
//                    log("Last packet in sending packets");
//                    break;
//                }
//                if (isEmptyString.negate().test(eventPacket)) {
//                    // valid packet is ready to send physically
//                    sendPacket(eventPacket);
//                }
//            } catch (InterruptedException | IOException e) {
//                log("Exception: Cannot send the event");
//                e.printStackTrace(System.err);
//                // something went wrong therefore leaving the main loop
//                dispatchError(e, "Cannot send the event.");
//                // marking the transport as broken (the exception caught)
//                currentUnitState(UnitState.BROKEN);
//                // leaving the main loop
//                break;
//            }
//        }
//        // setting up thread is working flag
//        sendingOnline.getAndSet(false);
//        // stopping of the packets receiving thread as well
//        if (receivingOnline.get() && cannotStopWorking(receivedCommandPackets)) {
//            // marking the whole transport as broken
//            currentUnitState(UnitState.BROKEN);
//        }
//        log("Stopped sending packets");
//        // cleaning the sent-event packets queue
//        sentEventPackets.clear();
//    }
//
//    private static boolean stopped(BlockingQueue<String> packetsQueue) {
//        return packetsQueue.contains(LAST_PACKET);
//    }
//
//    // receiving unit command packets from receiver's implementation and put them to the packets queue
//    private void receivingPackets() {
//        if (transportIsStarted()) {
//            dispatchEvent("Transport's packets receiving starts.");
//        } else {
//            dispatchError("Transport is not ready.");
//            return;
//        }
//        // setting up thread is working flag
//        receivingOnline.getAndSet(true);
//        log("Started receiving packets");
//        //
//        // receiving packets
//        while (isEngineOnline()) {
//            try {
//                if (stopped(receivedCommandPackets)) {
//                    // last packet is sent stopping packets queue processing leaving the main loop
//                    log("Last packet in receiving packets");
//                    break;
//                }
//                // to check pause receiving flag value
//                if (needReceivingPause.get()) {
//                    // for testing purposes only
//                    sleepFor(50);
//                    continue;
//                }
//                // getting sent packet if any
//                final String packet = receivePacket();
//                if (stopped(receivedCommandPackets)) {
//                    log("Last packet in receiving packets");
//                    // last packet is sent stopping packets queue processing leaving the main loop
//                    break;
//                } else if (isEmptyString.negate().test(packet)) {
//                    // received packet is not an empty string
//                    if (receivedCommandPackets.offer(packet)) {
//                        // the packet is received and put to the queue
//                        dispatchEvent("Received command-packet: " + packet);
//                    } else {
//                        // failed to put the received command-packet to the queue ¯\_(ツ)_/¯
//                        dispatchError("Cannot put the received command-packet to the queue. Packet: " + packet);
//                    }
//                } else {
//                    // there is no data to receive waiting for the next packet in 50 millis
//                    sleepFor(50);
//                }
//            } catch (IOException e) {
//                e.printStackTrace(System.err);
//                // something went wrong therefore leaving the main loop
//                dispatchError(e, "Cannot receive the command-packet.");
//                // marking the transport as broken (the exception caught)
//                currentUnitState(UnitState.BROKEN);
//                // leaving the main loop
//                break;
//            }
//        }
//        // setting up thread is working flag
//        receivingOnline.getAndSet(false);
//        // stopping of the packets sending thread as well
//        if (sendingOnline.get() && cannotStopWorking(sentEventPackets)) {
//            // marking the whole transport as broken (cannot put last-packet to the send-events queue)
//            currentUnitState(UnitState.BROKEN);
//        }
//        log("Stopped receiving packets");
//        // cleaning the received-command packets queue
//        receivedCommandPackets.clear();
//    }
//
//    private void sleepFor(long millis) {
//        try {
//            TimeUnit.MILLISECONDS.sleep(millis);
//            Thread.sleep(millis);
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//        }
//    }
}
