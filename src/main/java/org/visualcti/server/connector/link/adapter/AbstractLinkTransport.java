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

import java.io.ByteArrayInputStream;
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
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.event.model.UnitMessages;
import org.visualcti.server.unit.RunnableUnitAdapter;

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
 * @see RunnableUnitAdapter
 * @see Transport
 */
public abstract class AbstractLinkTransport extends RunnableUnitAdapter implements Transport {
    // requesting login 3 times before reject
    private final static int MAX_ATTEMPTS = 3;
    // the special packet to stop transport's messages exchange
    private final static String LAST_PACKET = "LAST_MESSAGE_PACKET";
    // the flag to indicate that transport is authenticated
    private volatile boolean authenticated = false;
    // outgoing packets queue
    private final AtomicBoolean sendingOnline = new AtomicBoolean(false);
    protected final BlockingQueue<String> sentEventPackets = new LinkedBlockingQueue<>();
    // incoming packets queue
    private final AtomicBoolean receivingOnline = new AtomicBoolean(false);
    protected final BlockingQueue<String> receivedCommandPackets = new LinkedBlockingQueue<>();
    protected final AtomicBoolean needReceivingPause = new AtomicBoolean(false);
    // I/O streams to provide data exchange
    protected final InputStream connectedIn;
    protected final OutputStream connectedOut;

    protected AbstractLinkTransport(Link.Connection connection) throws IOException {
        connectedIn = connection.getInputStream();
        connectedOut = connection.getOutputStream();
    }

    /**
     * <accessor>
     * To check are all transport's threads online (started well)
     *
     * @return true if transport is ready for data exchange
     */
    public boolean isTransportOnline() {
        return sendingOnline.get() && receivingOnline.get();
    }

    /**
     * <accessor>
     * To check are all transport's threads offline (stopped well)
     *
     * @return true if transport is ready for data exchange
     */
    public boolean isTransportOffline() {
        return !sendingOnline.get() && !receivingOnline.get();
    }

    @Override
    public boolean isReady() {
        return isTransportOnline();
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
        final Executor executor = getLink().asynchronousTasks();
        // launching sending packets process
        executor.execute(this::sendingPackets);
        // launching receiving packets process
        executor.execute(this::receivingPackets);
    }

    @Override
    public void stopUnitRunnable() {
        if (isTransportOffline()) {
            // all queues' threads are not working at the moment
            return;
        }
        // all queues' threads are working now, to stop them put last-packet-message to all queues
        if (cannotStopWorking(sentEventPackets) || cannotStopWorking(receivedCommandPackets)) {
            dispatchError("Unable to stop the transport");
        }
        // to wait for the threads' stopping
        waitForWorkingThreads(false);
    }

    @Override
    public void currentUnitState(final UnitState unitState) {
        // updating the state of the unit
        super.currentUnitState(unitState);
        // waiting for working threads' states changed according to the new unit state
        switch (unitState) {
            case ACTIVE:
                log("Unit state changed to ACTIVE");
                //
                // to wait for the threads' starting
                waitForWorkingThreads(true);
                break;
            case PASSIVE:
                log("Unit state changed to PASSIVE");
                //
                // to wait for the threads' stopping
                waitForWorkingThreads(false);
                // cleaning all queues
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
        System.out.println(Thread.currentThread().getName() + ":== " + message + ". Online: " + isTransportOnline());
    }

    /**
     * <low-level>
     * To send the event or response to the connected client in the low-level manner asynchronously<BR/>
     * Usually get it from the events queue for {@link Link#dispatch(UnitMessage)}
     *
     * @param event event to send
     * @throws IOException if it impossible to do
     * @see UnitMessage
     * @see Link#dispatch(UnitMessage)
     */
    @Override
    public void send(final UnitMessage event) throws IOException {
        if (isReady()) {
            // the transport is ready for sending putting the event to the appropriate queue
            if (event == null || !sentEventPackets.offer(event.asString(event.getXML(), true))) {
                throw new IOException("Cannot put the event for sending.");
            }
        } else {
            throw new IOException("Transport is not ready.");
        }
    }

    /**
     * <low-level>
     * To send the event or response to the connected client in the low-level manner
     *
     * @param messagePacket event's packet as string to send
     * @throws IOException if something went wrong
     * @see #send(UnitMessage)
     */
    protected void sendPacket(String messagePacket) throws IOException {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner asynchronously<BR/>
     * Usually put it to the command queue for {@link Link#getCommandRequest()}
     *
     * @return server command request
     * @throws IOException if it impossible to do
     * @see ServerCommandRequest
     * @see Link#getCommandRequest()
     */
    @Override
    public ServerCommandRequest receive() throws IOException {
        if (isReady()) {
            // the transport is ready for packets receiving
            try {
                // getting the command request from the appropriate queue
                final String packet = receivedCommandPackets.poll(100L, TimeUnit.MILLISECONDS);
                if (packet == null || LAST_PACKET.equals(packet)) {
                    // no message's packet received or transport is stopped
                    return null;
                }
                //
                // converting received packet's xml-text to the message's xml-element
                return Optional.ofNullable(
                        // building command request from message's xml-element
                        UnitMessages.factorySingleton()
                                .build(load(new ByteArrayInputStream(packet.getBytes())), ServerCommandRequest.class)
                ).map(commandRequest -> {
                    // assigning link-id for received command request
                    commandRequest.setLinkId(getLink().getId().toString());
                    // returning restored command request
                    return commandRequest;
                }).orElse(null);
            } catch (InterruptedException | IOException e) {
                // stopping the internal runnable parts of the unit
                stopUnitRunnable();
                // marking the transport as broken
                currentUnitState(UnitState.BROKEN);
            }
            return null;
        } else {
            throw new IOException("Transport is not ready.");
        }
    }

    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner<BR/>
     *
     * @return server command request
     * @throws IOException if something went wrong
     * @see #receive()
     */
    protected String receivePacket() throws IOException {
        throw new UnsupportedOperationException("Not implemented");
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
//    // to get the connected client's value using prompt
//    private String connectedValueOf(final String prompt) throws IOException {
//        sendPlainText(prompt);
//        return receivePlainText();
//    }

    private static boolean cannotStopWorking(final BlockingQueue<String> queue) {
        return !queue.offer(LAST_PACKET);
    }

    // to wait for the working threads states changed
    private void waitForWorkingThreads(boolean online) {
        while (sendingOnline.get() != online || receivingOnline.get() != online) {
            try {
                TimeUnit.MILLISECONDS.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    // waiting for transport's readiness during 1 second maximum
    private boolean transportIsStarted() {
        for (int i = 0; i < 10 && !isStarted(); i++) {
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                // doing nothing here
            }
        }
        return isStarted();
    }

    // sending unit events from the sent-event packets queue to the sender's implementation
    private void sendingPackets() {
        if (transportIsStarted()) {
            dispatchEvent("Transport's packets sending starts.");
        } else {
            dispatchError("Transport is not ready.");
            return;
        }
        // setting up thread is working flag
        sendingOnline.getAndSet(true);
        log("Started sending packets");
        //
        // scanning the sent-event packets queue
        while (isReady()) {
            try {
                // getting the packet from the sent-event packets queue
                final String eventPacket = sentEventPackets.poll(100L, TimeUnit.MILLISECONDS);
                if (LAST_PACKET.equals(eventPacket)) {
                    // last packet is sent stopping packets queue processing leaving the main loop
                    log("Last packet in sending packets");
                    break;
                }
                if (isEmptyString.negate().test(eventPacket)) {
                    // valid packet is ready to send physically
                    sendPacket(eventPacket);
                }
            } catch (InterruptedException | IOException e) {
                log("Exception: Cannot send the event");
                e.printStackTrace(System.err);
                // something went wrong therefore leaving the main loop
                dispatchError(e, "Cannot send the event.");
                // marking the transport as broken (the exception caught)
                currentUnitState(UnitState.BROKEN);
                // leaving the main loop
                break;
            }
        }
        // setting up thread is working flag
        sendingOnline.getAndSet(false);
        // stopping of the packets receiving thread as well
        if (receivingOnline.get() && cannotStopWorking(receivedCommandPackets)) {
            // marking the whole transport as broken
            currentUnitState(UnitState.BROKEN);
        }
        log("Stopped sending packets");
        // cleaning the sent-event packets queue
        sentEventPackets.clear();
    }

    private static boolean stopped(BlockingQueue<String> packetsQueue) {
        return packetsQueue.contains(LAST_PACKET);
    }

    // receiving unit command packets from receiver's implementation and put them to the packets queue
    private void receivingPackets() {
        if (transportIsStarted()) {
            dispatchEvent("Transport's packets receiving starts.");
        } else {
            dispatchError("Transport is not ready.");
            return;
        }
        // setting up thread is working flag
        receivingOnline.getAndSet(true);
        log("Started receiving packets");
        //
        // receiving packets
        while (isReady()) {
            try {
                if (stopped(receivedCommandPackets)) {
                    // last packet is sent stopping packets queue processing leaving the main loop
                    log("Last packet in receiving packets");
                    break;
                }
                // to check pause receiving flag value
                if (needReceivingPause.get()) {
                    // for testing purposes only
                    sleepFor(50);
                    continue;
                }
                // getting sent packet if any
                final String packet = receivePacket();
                if (stopped(receivedCommandPackets)) {
                    log("Last packet in receiving packets");
                    // last packet is sent stopping packets queue processing leaving the main loop
                    break;
                } else if (isEmptyString.negate().test(packet)) {
                    // received packet is not an empty string
                    if (receivedCommandPackets.offer(packet)) {
                        // the packet is received and put to the queue
                        dispatchEvent("Received command-packet: " + packet);
                    } else {
                        // failed to put the received command-packet to the queue ¯\_(ツ)_/¯
                        dispatchError("Cannot put the received command-packet to the queue. Packet: " + packet);
                    }
                } else {
                    // there is no data to receive waiting for the next packet in 50 millis
                    sleepFor(50);
                }
            } catch (IOException e) {
                e.printStackTrace(System.err);
                // something went wrong therefore leaving the main loop
                dispatchError(e, "Cannot receive the command-packet.");
                // marking the transport as broken (the exception caught)
                currentUnitState(UnitState.BROKEN);
                // leaving the main loop
                break;
            }
        }
        // setting up thread is working flag
        receivingOnline.getAndSet(false);
        // stopping of the packets sending thread as well
        if (sendingOnline.get() && cannotStopWorking(sentEventPackets)) {
            // marking the whole transport as broken (cannot put last-packet to the send-events queue)
            currentUnitState(UnitState.BROKEN);
        }
        log("Stopped receiving packets");
        // cleaning the received-command packets queue
        receivedCommandPackets.clear();
    }

    private void sleepFor(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
