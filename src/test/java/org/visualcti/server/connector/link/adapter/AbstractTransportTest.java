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

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    ExecutorService realExecutor;
    AccessPermissionsUser user;
    Link.Factory factory;
    Link link;
    AbstractTransport transport;

    @Before
    public void setUp() throws Exception {
        user = mock(AccessPermissionsUser.class);
        factory = mock(Link.Factory.class);
        link = mock(Link.class);
        doCallRealMethod().when(link).asynchronousTasks();
        doReturn(factory).when(link).getFactory();
        doReturn(true).when(link).isAlive();
        transport = new AbstractTransport() {
            @Override
            protected AccessPermissionsUser authenticateClient(ConnectorSecurityFeature securityFeature) {
                return user;
            }
        };
        transport.setOwner(link);
        realExecutor = Executors.newFixedThreadPool(4);
    }

    @After
    public void tearDown() throws Exception {
        transport.close();
        await().until(() -> !transport.isReady());
        realExecutor.shutdownNow();
    }

    @Test
    public void shouldAuthenticate() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);

        // acting
        AccessPermissionsUser authenticated = spiedTransport.authenticatedUser();

        // check the behavior
        verify(spiedTransport).authenticateClient(securityFeature);
        // check results
        assertThat(authenticated).isSameAs(user);
    }

    @Test
    public void shouldDonNotAuthenticate() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(new AbstractTransport() {
            @Override
            protected AccessPermissionsUser authenticateClient(ConnectorSecurityFeature securityFeature) {
                return null;
            }
        });
        spiedTransport.setOwner(link);

        // acting
        AccessPermissionsUser authenticated = spiedTransport.authenticatedUser();

        // check the behavior
        verify(spiedTransport).authenticateClient(securityFeature);
        // check results
        assertThat(authenticated).isNull();
    }

    @Test
    public void shouldCanStartUnit() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();

        // acting
        boolean canStartUnit = spiedTransport.canStartUnit();

        // check results
        assertThat(canStartUnit).isTrue();
    }

    @Test
    public void shouldDoNotCanStartUnit() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);

        // acting
        boolean canStartUnit = spiedTransport.canStartUnit();

        // check results
        assertThat(canStartUnit).isFalse();
    }

    @Test
    public void shouldStartUnitRunnable() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        assertThat(spiedTransport.isStarted()).isFalse();

        // acting
        spiedTransport.Start();

        // check the behavior
        verify(spiedTransport).canStartUnit();
        verify(spiedTransport).startUnitRunnable();
        verify(link).asynchronousTasks();
        verify(executor, times(2)).execute(any(Runnable.class));
        // check results
        assertThat(spiedTransport.isReady()).isTrue();
        assertThat(spiedTransport.isStarted()).isTrue();
    }

    @Test
    public void shouldStopUnitRunnable() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        assertThat(spiedTransport.isStarted()).isFalse();
        spiedTransport.Start();
        assertThat(spiedTransport.isReady()).isTrue();
        reset(spiedTransport, executor);

        // acting
        spiedTransport.Stop();

        // check the behavior
        verify(spiedTransport, never()).canStartUnit();
        verify(spiedTransport).stopUnitRunnable();
        // check results
        assertThat(spiedTransport.isReady()).isFalse();
        assertThat(spiedTransport.isStopped()).isTrue();
    }

    @Test
    public void shouldSendUnitEvent() throws IOException, InterruptedException {
        // preparing test data
        // unit event message
        UnitActionEvent message = UnitMessages.factorySingleton().build(MessageType.EVENT, UnitActionEvent.class);
        message.setFamilyType(MessageFamilyType.STATE);
        message.setDescription("test event message");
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
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        CountDownLatch latch = new CountDownLatch(1);
        AbstractTransport spiedTransport = spy(new TestTransport() {
            @Override
            protected void sendPacket(String eventPacket) {
                latch.countDown();
            }
        });
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        // starting the transport
        spiedTransport.Start();
        // waiting for the transport's readiness
        await().until(spiedTransport::isReady);

        // acting
        spiedTransport.send(message);

        // check the behavior
        latch.await();
        verify(spiedTransport, atLeastOnce()).isReady();
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(spiedTransport).sendPacket(captor.capture());
        // check results
        assertThat(threadsCount.get()).isEqualTo(2);
        assertThat(captor.getValue()).isEqualTo(message.asString(message.getXML(), true));
    }

    @Test
    public void shouldDoNotSendUnitEvent_TransportNotStarted() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(new TestTransport());
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();

        // acting
        Exception error = assertThrows(Exception.class, () -> spiedTransport.send(mock(UnitActionEvent.class)));

        // check the behavior
        verify(spiedTransport, atLeastOnce()).isReady();
        verify(spiedTransport, never()).sendPacket(anyString());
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
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(new TestTransport());
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        // starting the transport
        spiedTransport.Start();
        // waiting for the transport's readiness
        await().until(spiedTransport::isReady);

        // acting
        ServerCommandRequest request = spiedTransport.receive();

        // check the behavior
        await().untilAsserted(spiedTransport::receivePacket);
        verify(spiedTransport, atLeastOnce()).isReady();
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
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(new TestTransport());
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();

        // acting
        Exception error = assertThrows(Exception.class, spiedTransport::receive);

        // check the behavior
        verify(spiedTransport, atLeastOnce()).isReady();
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
        AbstractTransport spiedTransport = spy(transport);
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
        AbstractTransport spiedTransport = spy(transport);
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
        doReturn(executor).when(factory).asynchronousTasks();
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        spiedTransport.Start();
        reset(spiedTransport);

        // acting
        boolean ready = spiedTransport.isReady();

        // check the behavior
        verify(spiedTransport).isStarted();
        // check results
        assertThat(ready).isTrue();
    }

    @Test
    public void shouldNotBeReady() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.authenticatedUser();
        spiedTransport.Start();
        reset(spiedTransport);

        // acting
        boolean ready = spiedTransport.isReady();

        // check the behavior
        verify(spiedTransport).isStarted();
        // check results
        assertThat(ready).isTrue();
    }

    @Test
    public void shouldCloseTransport() throws IOException {
        // preparing test data
        Executor executor = mock(Executor.class);
        doReturn(executor).when(factory).asynchronousTasks();
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(securityFeature).when(factory).getSecurity();
        AbstractTransport spiedTransport = spy(transport);
        spiedTransport.setOwner(link);
        spiedTransport.authenticatedUser();
        assertThat(spiedTransport.authenticatedUser()).isNotNull();
        spiedTransport.Start();
        assertThat(spiedTransport.isReady()).isTrue();
        reset(spiedTransport, executor);
        doReturn(null).when(spiedTransport).authenticateClient(any(ConnectorSecurityFeature.class));

        // acting
        spiedTransport.close();

        // check the behavior
        verify(spiedTransport).Stop();
        verify(spiedTransport).stopUnitRunnable();
        // check results
        assertThat(spiedTransport.authenticatedUser()).isNull();
    }

    /// inner classes
    class TestTransport extends AbstractTransport {
        final String commandConfigurationXml =
                "<unit-action-message>\n" +
                        "  <base action=\"start\" type=\"command\" date=\"\" thread=\"\" unitPath=\"Unknown\" />\n" +
                        "  <parameter name=\"@description\" type=\"string\" direction=\"input\">test</parameter>\n" +
                        "  <parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">12345</parameter>\n" +
                        "  <parameter name=\"@link-name\" type=\"string\" direction=\"input\">12345-12345</parameter>\n" +
                        "  <parameter name=\"@request-succeed\" type=\"boolean\" direction=\"input\">false</parameter>\n" +
                        "  <parameter name=\"@need_response\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
                        "  <parameter name=\"@request-is-done\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
                        "</unit-action-message>\n";
        @Override
        protected AccessPermissionsUser authenticateClient(ConnectorSecurityFeature securityFeature) {
            return user;
        }

        @Override
        protected void sendPacket(String eventPacket) {
        }

        @Override
        protected String receivePacket() {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                // doing nothing here
            }
            return commandConfigurationXml;
        }
    }
}