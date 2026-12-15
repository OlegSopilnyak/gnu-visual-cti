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

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jdom.Element;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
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
    private final BlockingQueue<String> sentEventPackets = new LinkedBlockingQueue<>();
    // incoming packets queue
    private final AtomicBoolean receivingOnline = new AtomicBoolean(false);
    private final BlockingQueue<String> receivedCommandPackets = new LinkedBlockingQueue<>();
    // I/O streams to provide login sequence
    private final BufferedReader loginIn;
    private final PrintWriter loginOut;

    protected AbstractLinkTransport(Link.Connection connection) throws IOException {
        loginIn = new BufferedReader(new InputStreamReader(connection.getInputStream()));
        loginOut = new PrintWriter(connection.getOutputStream());
    }

    /**
     * <action>
     * To authenticate connected user for the messages transport using security feature
     *
     * @param security security feature
     * @return authenticated user or optional empty
     * @throws IOException if transport is not ready for data exchange
     * @see ConnectorSecurityFeature
     * @see Optional
     * @see AccessPermissionsUser
     */
    @Override
    public Optional<AccessPermissionsUser> authenticate(final ConnectorSecurityFeature security) throws IOException {
        if (isStarted()) {
            // transport is already started
            return Optional.empty();
        }
        // clearing the user is authenticated flag (transport cannot start)
        authenticated = false;
        //
        // doing login attempts
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            // remote client login attempt
            final Optional<String> userId = loginRemoteClient(security);
            // checking login result
            if (userId.isPresent()) {
                // remote client is authenticated
                final Optional<AccessPermissionsUser> user = security.findUser(userId.get());
                if (user.isPresent()) {
                    // setting up the user is authenticated flag (transport can start now)
                    authenticated = true;
                    // client is authenticated successfully
                    return user;
                }
            }
        }
        // try login count is exceed
        return Optional.empty();
    }

    @Override
    public boolean canStartUnit() {
        return authenticated;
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
        if (!sentEventPackets.offer(LAST_PACKET) || !receivedCommandPackets.offer(LAST_PACKET)) {
            dispatchError("Unable to stop the transport");
        }
    }

    @Override
    public void currentUnitState(final UnitState unitState) {
        // updating the state of the unit
        super.currentUnitState(unitState);
        // waiting for working threads' states changed according to the new unit state
        switch (unitState) {
            case ACTIVE:
                //
                // to wait for the threads' starting
                waitForWorkingThreads(true);
                break;
            case PASSIVE:
                //
                // to wait for the threads' stopping
                waitForWorkingThreads(false);
                break;
            case BROKEN:
                stopUnitRunnable();
                //
                // to wait for the threads' stopping
                waitForWorkingThreads(false);
                break;
            default:
                throw new IllegalArgumentException("Unknown unit state: " + unitState);
        }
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
     * @param eventPacket event's packet as string to send
     * @throws IOException if something went wrong
     * @see #send(UnitMessage)
     */
    protected void sendPacket(String eventPacket) throws IOException {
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
                final Element commandXml = load(new ByteArrayInputStream(packet.getBytes()));
                return Optional.ofNullable(
                        // building command request from message's xml-element
                        UnitMessages.factorySingleton().build(commandXml, ServerCommandRequest.class)
                ).map(req -> {
                    // assigning link-id for received command request
                    req.setLinkId(getLink().getId().toString());
                    // returning restored command request
                    return req;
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

    // to make connection with remote client
    private Optional<String> loginRemoteClient(final ConnectorSecurityFeature security) throws IOException {
        //
        // getting user's login
        loginOut.print("Login: ");
        loginOut.flush();
        final String username = loginIn.readLine();
        if (isEmptyString.test(username)) {
            throw new EOFException();
        }
        //
        // getting user's password
        loginOut.print("Password: ");
        loginOut.flush();
        //
        // trying to log in the user
        return security.loginUser(username, loginIn.readLine());
    }

    // waiting for transport's readiness during 1 second maximum
    private boolean transportIsReady() {
        for (int i = 0; i < 10 && !isReady(); i++) {
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                // doing nothing here
            }
        }
        return isReady();
    }

    // sending unit events from the sent-event packets queue to the sender's implementation
    private void sendingPackets() {
        if (transportIsReady()) {
            dispatchEvent("Transport's packets sending starts.");
        } else {
            dispatchError("Transport is not ready.");
            return;
        }
        // setting up thread is working flag
        sendingOnline.getAndSet(true);
        //
        // scanning the sent-event packets queue
        while (isReady()) {
            try {
                // getting the packet from the sent-event packets queue
                final String eventPacket = sentEventPackets.poll(100L, TimeUnit.MILLISECONDS);
                if (LAST_PACKET.equals(eventPacket)) {
                    // last packet is sent stopping packets queue processing leaving the main loop
                    break;
                }
                if (isEmptyString.negate().test(eventPacket)) {
                    // valid packet is ready to send physically
                    sendPacket(eventPacket);
                }
            } catch (InterruptedException | IOException e) {
                // something went wrong therefore leaving the main loop
                dispatchError(e, "Cannot send the event.");
                // stopping the internal runnable parts of the unit
                stopUnitRunnable();
                // marking the transport as broken
                currentUnitState(UnitState.BROKEN);
                break;
            }
        }
        // setting up thread is working flag
        sendingOnline.getAndSet(false);
        // cleaning the sent-event packets queue
        sentEventPackets.clear();
    }

    // receiving unit command packets from receiver's implementation and put them to the packets queue
    private void receivingPackets() {
        if (transportIsReady()) {
            dispatchEvent("Transport's packets receiving starts.");
        } else {
            dispatchError("Transport is not ready.");
            return;
        }
        // setting up thread is working flag
        receivingOnline.getAndSet(true);
        //
        // receiving packets
        while (isReady()) {
            try {
                if (receivedCommandPackets.contains(LAST_PACKET)) {
                    // last packet is sent stopping packets queue processing leaving the main loop
                    break;
                }
                final String packet = receivePacket();
                if (isEmptyString.negate().test(packet)) {
                    if (receivedCommandPackets.offer(packet)) {
                        //
                        dispatchEvent("Received command-packet: " + packet);
                    } else {
                        dispatchError("Cannot put the received command-packet to the queue. Packet: " + packet);
                    }
                }
            } catch (IOException e) {
                // something went wrong therefore leaving the main loop
                dispatchError(e, "Cannot receive the command-packet.");
                // stopping the internal runnable parts of the unit
                stopUnitRunnable();
                // marking the transport as broken
                currentUnitState(UnitState.BROKEN);
                break;
            }
        }
        // setting up thread is working flag
        receivingOnline.getAndSet(false);
        // cleaning the received-command packets queue
        receivedCommandPackets.clear();
    }
}
