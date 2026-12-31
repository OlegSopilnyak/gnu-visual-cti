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

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.MessageType;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.event.model.UnitMessages;

public class AbstractTransportTest {
    String login = "test";
    String password = "test";
    ExecutorService realExecutor;
    AccessPermissionsUser user;
    Link.Connection connection;
    InputStream connectionInputStream;
    OutputStream connectionOutputStream;
    Link.Factory factory;
    Link link;
    AbstractLinkTransport transport;

    @Before
    public void setUp() throws Exception {
        // connector's connection
        connection = mock(Link.Connection.class);
        String loginData = login + "\n" + password + "\n" + login + "\n" + password + "\n" + login + "\n" + password;
        connectionInputStream = new ByteArrayInputStream(loginData.getBytes());
        connectionOutputStream = System.out;
        doReturn(connectionInputStream).when(connection).getInputStream();
        doReturn(connectionOutputStream).when(connection).getOutputStream();
        // transport declaration
        transport = new AbstractLinkTransport(connection) {
            final AtomicBoolean usernameAttempted = new AtomicBoolean(true);
            @Override
            public void toConnectedClient(String message) {
                // doing nothing here
            }

            @Override
            public String fromConnectedClient() {
                boolean usernameGetAttempt = usernameAttempted.get();
                try {
                    return usernameGetAttempt ? login : password;
                } finally {
                    usernameAttempted.getAndSet(!usernameGetAttempt);
                }
            }

            @Override
            public byte[] receivePacket() throws IOException {
                return null;
            }

            @Override
            public void deliveryPacketData(byte[] packetData) throws IOException {
                // doing nothing here
            }
        };
        // user's permissions
        user = mock(AccessPermissionsUser.class);
        // link infrastructure
        factory = mock(Link.Factory.class);
        link = mock(Link.class);
        doCallRealMethod().when(link).asynchronousTasks();
        doReturn(factory).when(link).getFactory();
        doReturn(true).when(link).isAlive();
        transport.setOwner(link);
        realExecutor = Executors.newCachedThreadPool();
    }

    @After
    public void tearDown() throws Exception {
        transport.close();
        await().until(() -> transport.isOffline());
        realExecutor.shutdown();
        realExecutor = null;
    }

    @Test
    public void shouldAuthenticate() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(transport);
        transport.setOwner(link);
        assertThat(transport.canStartUnit()).isFalse();

        // acting
        Optional<AccessPermissionsUser> authenticated = transport.authenticate(securityFeature);

        // check the behavior
        verify(transport).isStarted();
        verify(securityFeature, atLeastOnce()).loginUser(login, password);
        verify(securityFeature, atLeastOnce()).findUser(userId);
        // check results
        assertThat(authenticated).isPresent();
        assertThat(authenticated.get()).isSameAs(user);
        assertThat(transport.canStartUnit()).isTrue();
    }

    @Test
    public void shouldDonNotAuthenticate_WrongCredentials() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, "password");
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(transport);
        transport.setOwner(link);
        assertThat(transport.canStartUnit()).isFalse();

        // acting
        Optional<AccessPermissionsUser> authenticated = transport.authenticate(securityFeature);

        // check the behavior
        verify(transport).isStarted();
        verify(securityFeature, atLeastOnce()).loginUser(login, password);
        verify(securityFeature, never()).findUser(anyString());
        // check results
        assertThat(authenticated).isEmpty();
        assertThat(transport.canStartUnit()).isFalse();
    }

    @Test
    public void shouldDonNotAuthenticate_WrongUserId() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser("userId");
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(transport);
        transport.setOwner(link);
        assertThat(transport.canStartUnit()).isFalse();

        // acting
        Optional<AccessPermissionsUser> authenticated = transport.authenticate(securityFeature);

        // check the behavior
        verify(transport).isStarted();
        verify(securityFeature, atLeastOnce()).loginUser(login, password);
        verify(securityFeature, atLeastOnce()).findUser(userId);
        // check results
        assertThat(authenticated).isEmpty();
        assertThat(transport.canStartUnit()).isFalse();
    }

    @Test
    public void shouldCanStartUnit() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(transport);
        transport.setOwner(link);
        assertThat(transport.authenticate(securityFeature)).isPresent();

        // acting
        boolean canStartUnit = transport.canStartUnit();

        // check results
        assertThat(canStartUnit).isTrue();
    }

    @Test
    public void shouldDoNotCanStartUnit_NotAuthenticated() {
        // preparing test data
        transport = spy(transport);

        // acting
        boolean canStartUnit = transport.canStartUnit();

        // check results
        assertThat(canStartUnit).isFalse();
    }

    @Test
    public void shouldStartUnitRunnable() throws IOException {
        // preparing test data
        Executor executor = prepareAsynchronousTasksExecutor();
        authenticateUser();
        assertThat(transport.isStarted()).isFalse();
        transport = spy(transport);

        // acting
        transport.Start();

        // check the behavior
        verify(transport).canStartUnit();
        verify(transport).startUnitRunnable();
        verify(link).asynchronousTasks();
        verify(executor, times(2)).execute(any(Runnable.class));
        // check results
        assertThat(transport.isOnline()).isTrue();
        assertThat(transport.isStarted()).isTrue();
    }

    @Test
    public void shouldStopUnitRunnable() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doAnswer(invocation -> {
            realExecutor.execute(invocation.getArgument(0));
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(new TestTransport(connection, login, password));
        transport.setOwner(link);
        transport.authenticate(securityFeature);
        transport.Start();
        reset(transport);
        assertThat(transport.isOnline()).isTrue();

        // acting
        transport.Stop();

        // check the behavior
        verify(transport, never()).canStartUnit();
        verify(transport).stopUnitRunnable();
        // check results
        assertThat(transport.isOnline()).isFalse();
        assertThat(transport.isStopped()).isTrue();
    }

    @Test
    public void shouldSendUnitEvent() throws IOException, InterruptedException {
        // preparing test data
        // unit event message
        UnitActionEvent message = UnitMessages.factorySingleton().build(MessageType.EVENT, UnitActionEvent.class);
        message.setFamilyType(MessageFamilyType.STATE);
        message.setDescription("test event message");
        String packet = message.asString(message.getXML(), true);
        // transport's asynchronous tasks executor
        Executor executor = mock(Executor.class);
        AtomicInteger threadsCount = new AtomicInteger(0);
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            realExecutor.execute(runnable);
            threadsCount.incrementAndGet();
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        // prepare security feature
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        CountDownLatch latch = new CountDownLatch(1);
        transport = spy(new TestTransport(connection, login, password) {
            protected void sendPacket(String messagePacket) {
                latch.countDown();
            }
        });
        transport.setOwner(link);
        transport.authenticate(securityFeature);
        // starting the transport
        transport.Start();
        // waiting for the transport's readiness
        await().until(transport::isOnline);

        // acting
        transport.send(message);

        // check the behavior
        latch.await();
        verify(transport, atLeastOnce()).isOnline();
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
//        verify(transport).sendPacket(captor.capture());
        // check results
        assertThat(threadsCount.get()).isEqualTo(2);
        assertThat(captor.getValue()).isEqualTo(packet);
    }

    @Test
    public void shouldDoNotSendUnitEvent_SendPacketThrows() throws IOException {
        // preparing test data
        // unit event message
        UnitActionEvent message = UnitMessages.factorySingleton().build(MessageType.EVENT, UnitActionEvent.class);
        message.setFamilyType(MessageFamilyType.STATE);
        message.setDescription("test event message");
        String packet = message.asString(message.getXML(), true);
        // transport's asynchronous tasks executor
        Executor executor = mock(Executor.class);
        AtomicInteger threadsCount = new AtomicInteger(0);
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            realExecutor.execute(runnable);
            threadsCount.incrementAndGet();
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        // prepare security feature
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(new TestTransport(connection, login, password) {
            protected void sendPacket(String messagePacket) throws IOException {
                try {
                    TimeUnit.MILLISECONDS.sleep(100);
                } catch (InterruptedException ignored) {
                }
                throw new IOException("Cannot send packet");
            }
        });
        transport.setOwner(link);
        transport.authenticate(securityFeature);
        // starting the transport
        transport.Start();
        // waiting for the transport's readiness
        await().until(transport::isOnline);

        // acting
        transport.send(message);

        // check the behavior
        await().until(transport::isBroken);
        verify(transport, atLeastOnce()).isOnline();
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
//        verify(transport).sendPacket(captor.capture());
        // check results
        assertThat(transport.isBroken()).isTrue();
        assertThat(threadsCount.get()).isEqualTo(2);
        assertThat(captor.getValue()).isEqualTo(packet);
    }

    @Test
    public void shouldDoNotSendUnitEvent_TransportNotStarted() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractLinkTransport spiedTransport = spy(new TestTransport(connection, login, password));
        spiedTransport.setOwner(link);
        spiedTransport.authenticate(securityFeature);

        // acting
        Exception error = assertThrows(Exception.class, () -> spiedTransport.send(mock(UnitActionEvent.class)));

        // check the behavior
        verify(spiedTransport, atLeastOnce()).isOnline();
//        verify(spiedTransport, never()).sendPacket(anyString());
        // check results
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Transport is not ready.");
    }

    @Test
    public void shouldReceiveCommandRequest() throws IOException {
        // preparing test data
        UUID linkId = UUID.randomUUID();
        // transport's asynchronous tasks executor
        Executor executor = mock(Executor.class);
        AtomicInteger threadsCount = new AtomicInteger(0);
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            realExecutor.execute(runnable);
            threadsCount.incrementAndGet();
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        doReturn(linkId).when(link).getId();
        // prepare security feature
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractLinkTransport spiedTransport = spy(new TestTransport(connection, login, password));
        spiedTransport.setOwner(link);
        spiedTransport.authenticate(securityFeature);
        // starting the transport
        spiedTransport.Start();
        // waiting for the transport's readiness
        await().until(spiedTransport::isOnline);

        // acting
        ServerCommandRequest request = spiedTransport.receive();

        // check the behavior
        await().untilAsserted(spiedTransport::receivePacket);
        verify(spiedTransport, atLeastOnce()).isOnline();
        verify(spiedTransport).load(any(InputStream.class));
        verify(spiedTransport, atLeastOnce()).receivePacket();
        // check results
        assertThat(request).isNotNull();
        assertThat(request.getCorrelationID()).isEqualTo("12345");
        assertThat(request.getDescription()).isEqualTo("test");
        assertThat(request.getLinkId()).isEqualTo(linkId.toString());
        assertThat(request.isSuccess()).isFalse();
        assertThat(request.isDone()).isTrue();
        assertThat(request.isNeedResponse()).isTrue();
        assertThat(threadsCount.get()).isEqualTo(2);
    }

    @Test
    public void shouldNotReceiveCommandRequest_TransportNotStarted() throws IOException {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractLinkTransport spiedTransport = spy(new TestTransport(connection, login, password));
        spiedTransport.setOwner(link);
        spiedTransport.authenticate(securityFeature);

        // acting
        Exception error = assertThrows(Exception.class, spiedTransport::receive);

        // check the behavior
        verify(spiedTransport, atLeastOnce()).isOnline();
        verify(spiedTransport, never()).load(any(InputStream.class));
        verify(spiedTransport, never()).receivePacket();
        // check results
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Transport is not ready.");
    }

    @Test
    public void shouldGetType() {
        // preparing test data

        // acting
        String type = transport.getType();

        // check results
        assertThat(type).isEqualTo("[transport]");
    }

    @Test
    public void shouldGetName() throws IOException {
        // preparing test data
        String name = "testName";
        AbstractLinkTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        doReturn(name).when(link).getName();

        // acting
        String transportName = spiedTransport.getName();

        // check the behavior
        verify(spiedTransport).getLink();
        verify(link).getName();
        // check results
        assertThat(transportName).isEqualTo(name + "Transport");
    }

    @Test
    public void shouldGetLink() throws IOException {
        // preparing test data
        AbstractLinkTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);

        // acting
        Link transportLink = spiedTransport.getLink();

        // check the behavior
        verify(spiedTransport).getOwner();
        // check results
        assertThat(transportLink).isSameAs(link);
    }

    @Test
    public void shouldBeReady() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doAnswer(invocation -> {
            realExecutor.execute(invocation.getArgument(0));
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractLinkTransport spiedTransport = spy(new TestTransport(connection, login, password));
        spiedTransport.setOwner(link);
        spiedTransport.authenticate(securityFeature);
        spiedTransport.Start();
        reset(spiedTransport);

        // acting
        boolean ready = spiedTransport.isOnline();

        // check the behavior
        verify(spiedTransport).isOnline();
        // check results
        assertThat(ready).isTrue();
    }

    @Test
    public void shouldNotBeReady_NotStarted() {
        // preparing test data
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        AbstractLinkTransport spiedTransport = spy(transport);
        spiedTransport.authenticate(securityFeature);
        reset(spiedTransport);

        // acting
        boolean ready = spiedTransport.isOnline();

        // check the behavior
        verify(spiedTransport).isOnline();
        // check results
        assertThat(ready).isFalse();
    }

    @Test
    public void shouldCloseTransport() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doAnswer(invocation -> {
            realExecutor.execute(invocation.getArgument(0));
            return null;
        }).when(executor).execute(any(Runnable.class));
        doReturn(executor).when(factory).asynchronousTasks();
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractLinkTransport spiedTransport = spy(new TestTransport(connection, login, password));
        spiedTransport.setOwner(link);
        spiedTransport.authenticate(securityFeature);
        assertThat(spiedTransport.canStartUnit()).isTrue();
        spiedTransport.Start();
        assertThat(spiedTransport.isOnline()).isTrue();
        reset(spiedTransport, executor);

        // acting
        spiedTransport.close();

        // check the behavior
        verify(spiedTransport).Stop();
        verify(spiedTransport).stopUnitRunnable();
        // check results
        assertThat(spiedTransport.isStopped()).isTrue();
        assertThat(spiedTransport.canStartUnit()).isFalse();
    }

    /// private methods
    // prepare tasks executor for the transport
    private Executor prepareAsynchronousTasksExecutor() {
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        doAnswer(invocation -> {
            realExecutor.execute(invocation.getArgument(0));
            return null;
        }).when(executor).execute(any(Runnable.class));
        return executor;
    }

    // log in user for further working
    private void authenticateUser() throws IOException {
        String userId = "user-id";
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(Optional.of(userId)).when(securityFeature).loginUser(login, password);
        doReturn(Optional.of(user)).when(securityFeature).findUser(userId);
        doReturn(securityFeature).when(factory).getSecurity();
        transport = spy(new TestTransport(connection, login, password));
        transport.setOwner(link);
        assertThat(transport.authenticate(securityFeature)).isPresent();
    }

    /// inner classes
    static class TestTransport extends AbstractLinkTransport {
        final String commandConfigurationXml =
                "<unit-action-message>\n" +
                        "  <base type=\"command\" action=\"start\" date=\"\" thread=\"\" unitPath=\"Unknown\" />\n" +
                        "  <parameter name=\"@description\" type=\"string\" direction=\"input\">test</parameter>\n" +
                        "  <parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">12345</parameter>\n" +
                        "  <parameter name=\"@link-name\" type=\"string\" direction=\"input\">12345-12345</parameter>\n" +
                        "  <parameter name=\"@request-succeed\" type=\"boolean\" direction=\"input\">false</parameter>\n" +
                        "  <parameter name=\"@need_response\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
                        "  <parameter name=\"@request-is-done\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
                        "</unit-action-message>\n";
        final String username;
        final String password;
        final AtomicBoolean usernameAttempted = new AtomicBoolean(true);

        protected TestTransport(Link.Connection connection, String username, String password) throws IOException {
            super(connection);
            this.username = username;
            this.password = password;
        }

        /**
         * <action>
         * Sending the string message to the connected client
         *
         * @param message string message to send
         */
        @Override
        public void toConnectedClient(String message) {
            // doing nothing here
        }

        /**
         * <action>
         * Receiving the answer as text from the connected client
         *
         * @return the answer as text received from the connected client
         */
        @Override
        public String fromConnectedClient() {
            boolean usernameGetAttempt = usernameAttempted.get();
            try {
                return usernameGetAttempt ? username : password;
            } finally {
                usernameAttempted.getAndSet(!usernameGetAttempt);
            }
        }

        @Override
        public byte[] receivePacket() throws IOException {
            return null;
        }

        @Override
        public void deliveryPacketData(byte[] packetData) throws IOException {
            // doing nothing here
        }
    }
}