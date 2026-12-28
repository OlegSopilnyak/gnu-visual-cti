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
package org.visualcti.server.connector.link.factory.socket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.jdom.Element;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.MessageType;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.event.model.UnitMessages;

public class SocketLinkTransportTest {
    int port = 32109;
    ServerSocket server;
    Socket client;
    SocketLinkConnection connection;
    SocketLinkTransport transport;
    ScheduledExecutorService executor;
    XmlAware xmlEngine;

    @Before
    public void setUp() throws Exception {
        xmlEngine = new XmlAware() {
        };
        executor = Executors.newScheduledThreadPool(10);
        CountDownLatch startConnection = new CountDownLatch(1);
        new Thread(() -> connectWithServer(startConnection), "== ConnectionWithServer ==").start();
        server = new ServerSocket(port);
        startConnection.countDown();
        Socket connectedTransportSocket = server.accept();
        assertThat(connectedTransportSocket.isConnected()).isTrue();
        connection = new SocketLinkConnection(connectedTransportSocket);
        transport = new SocketLinkTransport(connection);
    }

    private void connectWithServer(CountDownLatch startConnection) {
        try {
            startConnection.await();
            client = new Socket("localhost", port);
            assertThat(client.isConnected()).isTrue();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace(System.err);
        }
    }

    @After
    public void tearDown() throws Exception {
        executor.shutdown();
        client.close();
        server.close();
        transport.close();
    }

    @Test
    public void localSocketConnection() throws ExecutionException, InterruptedException {
        int communicationPort = port + 100;
        CountDownLatch connected = new CountDownLatch(1);
        Runnable waitForConnection = () -> {
            try (ServerSocket serverSocket = new ServerSocket(communicationPort)) {
                //
                try (Socket socket = serverSocket.accept()) {
                    assertThat(socket.isConnected()).isTrue();
                    InputStream in = socket.getInputStream();
                    OutputStream out = socket.getOutputStream();
                    DataInputStream inputStream = new DataInputStream(in);
                    DataOutputStream outputStream = new DataOutputStream(out);
                    //
                    connected.countDown();
                    outputStream.writeUTF("Hello:");
                    await().until(() -> in.available() > 0);
                    String response = inputStream.readUTF();
                    assertThat(response).isEqualTo("Hey!");
                    outputStream.writeUTF("Bye.");
                }
            } catch (IOException e) {
                e.printStackTrace(System.err);
            }
        };
        Runnable makeConnection = () -> {
            //
            try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), communicationPort)) {
                assertThat(socket.isConnected()).isTrue();
                connected.await();
                InputStream in = socket.getInputStream();
                OutputStream out = socket.getOutputStream();
                DataInputStream inputStream = new DataInputStream(in);
                DataOutputStream outputStream = new DataOutputStream(out);
                //
                await().until(() -> in.available() > 0);
                String prompt = inputStream.readUTF();
                assertThat(prompt).isEqualTo("Hello:");
                outputStream.writeUTF("Hey!");
                prompt = inputStream.readUTF();
                assertThat(prompt).isEqualTo("Bye.");
            } catch (IOException | InterruptedException e) {
                e.printStackTrace(System.err);
            }
        };
        Future<?> server = executor.submit(waitForConnection);
        Future<?> client = executor.submit(makeConnection);
        server.get();
        client.get();
    }

    @Test
    public void shouldSendPacket() throws IOException {
        // preparing test data
        AtomicReference<String> receivedPacket = new AtomicReference<>();
        Link transportLink = mock(Link.class);
        doReturn(executor).when(transportLink).asynchronousTasks();
        transport.setOwner(transportLink);
        String packet = xmlEngine.asString(createEvent().getXML(), true);
        authenticateTransport();
        transport.Start();
        assertThat(transport.isStarted()).isTrue();
        new Thread(() -> gettingSentPacket(receivedPacket), "== Sent Packet Receiver-Thread ==").start();

        // acting
        transport.sendPacket(packet);

        // check the behavior
        // check results
        await().until(() -> receivedPacket.get() != null);
        assertThat(receivedPacket.get()).isEqualTo(packet);
    }

    @Test
    public void shouldReceivePacket() throws IOException {
        // preparing test data
        Link transportLink = mock(Link.class);
        doReturn(executor).when(transportLink).asynchronousTasks();
        transport.setOwner(transportLink);
        String packet = xmlEngine.asString(createEvent().getXML(), true);
        authenticateTransport();
        transport.Start();
        assertThat(transport.isStarted()).isTrue();
        // pausing standard transport's packets receiving process
        transport.pauseReceiving(true);
        // sending packet to the transport's receiver
        sendDataOf(packet);
        // waiting for delivered low-level packet
        await().until(() -> connection.getInputStream().available() > 0);

        try {
            // acting
//            String received = transport.receivePacket();

            // check the behavior
            // check results
//            assertThat(received).isEqualTo(packet);
        } finally {
            transport.pauseReceiving(false);
        }
    }

    @Test
    public void shouldAuthenticateConnectedClient() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        String login = "log-in";
        String password = "pass-word";
        String userId = "user-id";
        AccessPermissionsUser permittedUser = mock(AccessPermissionsUser.class);
        ConnectorSecurityFeature security = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(security).loginUser(login, password);
        doReturn(Optional.of(permittedUser)).when(security).findUser(userId);
        AtomicBoolean authenticated = new AtomicBoolean(false);
        Future<Boolean> validUser = executor.submit(() -> authenticateOnServer(authenticated, login, password));
        SocketLinkTransport spiedTransport = spy(transport);

        // acting
        Optional<AccessPermissionsUser> user = spiedTransport.authenticate(security);

        assertThat(validUser.get()).isTrue();
        // check the behavior
        verify(spiedTransport).isStarted();
        verify(spiedTransport).toConnectedClient("Login: ");
        verify(spiedTransport).toConnectedClient("Password: ");
        verify(spiedTransport).toConnectedClient("Accepted");
        verify(spiedTransport, times(2)).fromConnectedClient();
        verify(security).loginUser(login, password);
        verify(security).findUser(userId);
        // check results
        assertThat(authenticated.get()).isTrue();
        assertThat(user).isPresent().contains(permittedUser);
    }

    @Test
    public void shouldNotAuthenticateConnectedClient_WrongCredentials() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        int tryCount = 3;
        String login = "log-in";
        String password = "pass-word";
        String userId = "user-id";
        AccessPermissionsUser permittedUser = mock(AccessPermissionsUser.class);
        ConnectorSecurityFeature security = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(security).loginUser(login, "password");
        doReturn(Optional.of(permittedUser)).when(security).findUser(userId);
        AtomicBoolean authenticated = new AtomicBoolean(false);
        Future<Boolean> validUser = executor.submit(() -> authenticateOnServer(authenticated, login, password));
        SocketLinkTransport spiedTransport = spy(transport);

        // acting
        Optional<AccessPermissionsUser> user = spiedTransport.authenticate(security);

        assertThat(validUser.get()).isFalse();
        // check the behavior
        verify(spiedTransport).isStarted();
        verify(spiedTransport, times(tryCount)).toConnectedClient("Login: ");
        verify(spiedTransport, times(tryCount)).toConnectedClient("Password: ");
        verify(spiedTransport, never()).toConnectedClient("Accepted");
        verify(spiedTransport, times(tryCount + 1)).toConnectedClient("Rejected");
        verify(spiedTransport, times(2 * tryCount)).fromConnectedClient();
        verify(security, times(tryCount)).loginUser(anyString(), anyString());
        verify(security, never()).findUser(anyString());
        // check results
        assertThat(authenticated.get()).isFalse();
        assertThat(user).isEmpty();
    }

    @Test
    public void shouldSendUnitMessage() throws IOException {
        // preparing test data
        AtomicReference<String> receivedPacket = new AtomicReference<>();
        Link transportLink = mock(Link.class);
        doReturn(executor).when(transportLink).asynchronousTasks();
        transport.setOwner(transportLink);
        authenticateTransport();
        SocketLinkTransport spiedTransport = spy(transport);
        spiedTransport.Start();
        new Thread(() -> gettingSentPacket(receivedPacket), "== Sent Event Receiver-Thread ==").start();
        UnitActionEvent event = spy(createEvent());

        // acting
        spiedTransport.send(event);

        // check the behavior
        verify(spiedTransport, atLeastOnce()).isEngineOnline();
        verify(event).getXML();
        verify(event).asString(any(Element.class), eq(true));
        ArgumentCaptor<String> packetCaptor = ArgumentCaptor.forClass(String.class);
        verify(spiedTransport).sendPacket(packetCaptor.capture());
        // check results
        await().until(() -> receivedPacket.get() != null);
        assertThat(receivedPacket.get()).isEqualTo(packetCaptor.getValue());
    }

    @Test
    public void shouldReceiveUnitMessage() throws IOException {
        // preparing test data
        String packet =
                "<unit-action-message><base type=\"command\" action=\"start\" date=\"\" thread=\"\" unitPath=\"Unknown\" />" +
                        "<parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">_</parameter>" +
                        "<parameter name=\"@link-id\" type=\"string\" direction=\"input\">Unknown</parameter>" +
                        "<parameter name=\"@request-succeed\" type=\"boolean\" direction=\"input\">false</parameter>" +
                        "<parameter name=\"@need_response\" type=\"boolean\" direction=\"input\">false</parameter>" +
                        "<parameter name=\"@request-is-done\" type=\"boolean\" direction=\"input\">false</parameter>" +
                        "</unit-action-message>";
        Link transportLink = mock(Link.class);
        UUID linkId = UUID.randomUUID();
        ServerCommandRequest command = createCommandRequest();
        command.setLinkId(linkId.toString());
        doReturn(linkId).when(transportLink).getId();
        doReturn(executor).when(transportLink).asynchronousTasks();
        transport.setOwner(transportLink);
        authenticateTransport();
        transport.Start();
        // sending packet to the transport's receiver
        sendDataOf(packet);
        // waiting for delivered low-level packet and putting it to the commands queue
        await().until(transport::hasReceivedCommand);

        // acting
        ServerCommandRequest receivedCmd = transport.receive();

        // check the behavior
        // check results
        assertThat(receivedCmd).isEqualTo(command);
    }

    @Test
    public void start() {
    }

    @Test
    public void stop() {
    }

    @Test
    public void close() {
    }

    /// private methods
    private static UnitActionEvent createEvent() throws IOException {
        return UnitMessages.factorySingleton()
                .build(MessageType.EVENT).setFamilyType(MessageFamilyType.STATE);
    }

    private static ServerCommandRequest createCommandRequest() throws IOException {
        return UnitMessages.factorySingleton()
                .build(MessageType.COMMAND).setFamilyType(MessageFamilyType.START);
    }

    private void sendDataOf(String eventXml) {
        try {
            DataOutputStream outputStream = new DataOutputStream(client.getOutputStream());
            final ByteArrayOutputStream dataBuffer = new ByteArrayOutputStream();
            try (GZIPOutputStream zip = new GZIPOutputStream(dataBuffer)) {
                zip.write(eventXml.getBytes());
                zip.finish();
            }
            byte[] data = dataBuffer.toByteArray();
            outputStream.writeInt(data.length);
            outputStream.write(data);
            outputStream.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void gettingSentPacket(AtomicReference<String> received) {
        try {
            DataInputStream inputStream = new DataInputStream(client.getInputStream());
            await().atMost(1, TimeUnit.SECONDS).until(() -> inputStream.available() > 0);
            int dataSize = inputStream.readInt();
            final byte[] data = new byte[dataSize];
            inputStream.readFully(data);
            try (final GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(data))) {
                final String messagePacket = xmlEngine.asString(xmlEngine.load(zip), true);
                received.getAndSet(messagePacket);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void authenticateTransport() {
        AccessPermissionsUser permittedUser = mock(AccessPermissionsUser.class);
        ConnectorSecurityFeature security = mock(ConnectorSecurityFeature.class);
        AtomicBoolean authenticated = new AtomicBoolean(false);
        String login = "login";
        String password = "password";
        String userId = "user-id";
        doReturn(Optional.of(userId)).when(security).loginUser(login, password);
        doReturn(Optional.of(permittedUser)).when(security).findUser(userId);
        new Thread(() -> authenticateOnServer(authenticated, login, password), "== AuthenticateOnServer-Thread ==").start();
        Optional<AccessPermissionsUser> user = transport.authenticate(security);
        await().atMost(500, TimeUnit.MILLISECONDS).untilTrue(authenticated);
        assertThat(user).isPresent();
    }

    private boolean authenticateOnServer(final AtomicBoolean authenticated, final String login, final String password) {
        int tryCount = 1;
        try {
            DataInputStream inputStream = new DataInputStream(client.getInputStream());
            DataOutputStream outputStream = new DataOutputStream(client.getOutputStream());
            while (!authenticated.get() && tryCount <= 3) {
                await().until(() -> inputStream.available() > 0);
                switch (inputStream.readUTF().trim().toLowerCase()) {
                    case "login:":
                        outputStream.writeUTF(login);
                        outputStream.flush();
                        break;
                    case "password:":
                        outputStream.writeUTF(password);
                        outputStream.flush();
                        break;
                    case "accepted":
                        authenticated.getAndSet(true);
                        break;
                    case "rejected":
                        tryCount++;
                        break;
                    default:
                        break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace(System.err);
        }
        return authenticated.get();
    }
}
