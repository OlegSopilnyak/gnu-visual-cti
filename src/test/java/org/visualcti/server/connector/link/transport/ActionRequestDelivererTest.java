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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class ActionRequestDelivererTest {
    static final String commandRequestXmlTemplate =
            "<unit-action-message><base type=\"command\" action=\"start\" date=\"\" thread=\"\" unitPath=\"Unknown\" />" +
                    "<parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">linkId</parameter>" +
                    "<parameter name=\"@link-id\" type=\"string\" direction=\"input\">linkId</parameter>" +
                    "<parameter name=\"@request-succeed\" type=\"boolean\" direction=\"input\">false</parameter>" +
                    "<parameter name=\"@need_response\" type=\"boolean\" direction=\"input\">false</parameter>" +
                    "<parameter name=\"@request-is-done\" type=\"boolean\" direction=\"input\">false</parameter>" +
                    "</unit-action-message>";
    Link link;
    UUID linkId;
    ActionRequestDeliverer deliverer;
    MessagePacket receivedPacket;

    @Before
    public void setUp() throws Exception {
        linkId = UUID.randomUUID();
        link = mock(Link.class);
        doReturn(linkId).when(link).getId();
        deliverer = spy(new TestDeliverer());
        receivedPacket = mock(MessagePacket.class);
    }

    @Test
    public void shouldStopDeliveringTo() {
        // preparing test data
        MessagePacket packet = mock(MessagePacket.class);
        doReturn(packet).when(deliverer).buildLastPacket();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();

        // acting
        deliverer.stopDeliveringTo();

        // check the behavior
        verify(deliverer).buildLastPacket();
        verify(deliverer).forSenderPacket(packet);
        verify(deliverer).setSenderState(Deliverer.State.STOPPING);
    }

    @Test
    public void shouldReceiveRequestFromConnected() throws IOException {
        // preparing test data
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        byte[] outputPacket = xmlAsText.getBytes();
        doReturn(outputPacket).when(receivedPacket).data();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();

        // acting
        ServerCommandRequest received = deliverer.receive();

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).isSenderOnline();
        verify(deliverer).isReceiverOnline();
        verify(deliverer).takeReceivedPacket();
        verify(receivedPacket).isEmpty();
        verify(receivedPacket).isLast();
        verify(receivedPacket).data();
        verify(deliverer).load(any(InputStream.class));
        // check results
        assertThat(received).isNotNull();
        assertThat(received.asString(received.getXML(), true)).isEqualTo(xmlAsText);
    }

    @Test
    public void shouldNotReceiveRequestFromConnected_NoDataReceived() throws IOException {
        doReturn(true).when(receivedPacket).isEmpty();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();

        // acting
        ServerCommandRequest received = deliverer.receive();

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).isSenderOnline();
        verify(deliverer).isReceiverOnline();
        verify(deliverer).takeReceivedPacket();
        verify(receivedPacket).isLast();
        verify(receivedPacket).isEmpty();
        verify(receivedPacket, never()).data();
        verify(deliverer, never()).load(any(InputStream.class));
        // check results
        assertThat(received).isNull();
    }

    @Test
    public void shouldNotReceiveRequestFromConnected_NotOnline() {
        // preparing test data

        // acting
        Exception error = assertThrows(Exception.class, () -> deliverer.receive());

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).isSenderOnline();
        verify(deliverer, never()).isReceiverOnline();
        verify(deliverer, never()).takeReceivedPacket();
        // check results
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).startsWith("Transport is not ready");
    }

    @Test
    public void shouldDoingDeliveryLoop_RequestPacketsReceived() throws IOException {
        // preparing test data
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        byte[] xmlAsBytes = xmlAsText.getBytes();
        MessagePacket packet = mock(MessagePacket.class);
        MessagePacket lastPacket = mock(MessagePacket.class);
        doReturn(true).when(lastPacket).isLast();
        deliverer = spy(new TestDeliverer() {
            @Override
            public byte[] receivePacket() {
                return xmlAsBytes;
            }

            @Override
            public MessagePacket buildFor(byte[] packetData) {
                return packet;
            }

            @Override
            public MessagePacket buildLastPacket() {
                return lastPacket;
            }
        });
        when(deliverer.getReceiverState())
                .thenReturn(Deliverer.State.STARTING)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.OFFLINE);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();
        ArgumentCaptor<byte[]> receivedPacketCaptor = ArgumentCaptor.forClass(byte[].class);

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(3)).isOnline();
        verify(deliverer).skipDataReceiving();
        verify(deliverer).receivePacket();
        verify(deliverer).buildFor(receivedPacketCaptor.capture());
        verify(deliverer).forReceiverPacket(packet);
        verify(deliverer).stopDeliveringTo();
        verify(deliverer).buildLastPacket();
        verify(deliverer).forSenderPacket(lastPacket);
        verify(deliverer).setSenderState(Deliverer.State.STOPPING);
        verify(deliverer).setReceiverState(Deliverer.State.OFFLINE);
        // check results
        assertThat(receivedPacketCaptor.getValue()).isEqualTo(xmlAsBytes);
    }

    @Test
    public void shouldDoingDeliveryLoop_NothingReceived() throws IOException {
        // preparing test data
        when(deliverer.getReceiverState())
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.OFFLINE);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(3)).isOnline();
        verify(deliverer).skipDataReceiving();
        verify(deliverer).receivePacket();
        verify(deliverer, never()).buildFor(any(byte[].class));
        verify(deliverer, never()).forReceiverPacket(any(MessagePacket.class));
        verify(deliverer).stopDeliveringTo();
        verify(deliverer).forSenderPacket(MessagePacket.EMPTY);
        verify(deliverer).setSenderState(Deliverer.State.STOPPING);
        verify(deliverer).setReceiverState(Deliverer.State.OFFLINE);
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotStaring() {
        // preparing test data

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer, atLeast(5)).isStartingDelivererTo();
        verify(deliverer, never()).isStartingDeliveryFrom();
        verify(deliverer).dispatchError(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.OFFLINE);
        verify(deliverer, never()).dispatchEvent(anyString());
        verify(deliverer, never()).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer, never()).transportIsOnline();
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotOnline() throws IOException {
        // preparing test data
        doReturn(Deliverer.State.STARTING).when(deliverer).getSenderState();
        doReturn(Deliverer.State.STARTING).when(deliverer).getReceiverState();

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(5)).isOnline();
        verify(deliverer, never()).skipDataReceiving();
        verify(deliverer, never()).receivePacket();
        // check results
    }

    @Test
    public void shouldDoingDeliveryLoop_ReceivePacketThrows() throws IOException {
        // preparing test data
        doThrow(IOException.class).when(deliverer).receivePacket();
        when(deliverer.getReceiverState())
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.OFFLINE);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        ArgumentCaptor<Exception> exceptionCaptor = ArgumentCaptor.forClass(Exception.class);
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer).skipDataReceiving();
        verify(deliverer).receivePacket();
        verify(deliverer).dispatchError(exceptionCaptor.capture(), anyString());
        verify(deliverer).connectionIsBroken();
        verify(deliverer, never()).buildFor(any(byte[].class));
        verify(deliverer, never()).forReceiverPacket(any(MessagePacket.class));
        verify(deliverer).stopDeliveringTo();
        verify(deliverer).forSenderPacket(MessagePacket.EMPTY);
        verify(deliverer).setSenderState(Deliverer.State.STOPPING);
        verify(deliverer).setReceiverState(Deliverer.State.OFFLINE);
        // check results
        Exception exception = exceptionCaptor.getValue();
        assertThat(exception).isInstanceOf(IOException.class);
    }

    @Test
    public void shouldDoingDeliveryLoop_RequestPacketsReceived_MultiThreads() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        ScheduledExecutorService executorService = Executors.newScheduledThreadPool(2);
        AtomicReference<Deliverer.State> receiverState = new AtomicReference<>(Deliverer.State.ONLINE);
        AtomicInteger counter = new AtomicInteger(0);
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        byte[] xmlAsBytes = xmlAsText.getBytes();
        MessagePacket packet = mock(MessagePacket.class);
        MessagePacket lastPacket = mock(MessagePacket.class);
        doReturn(true).when(lastPacket).isLast();
        deliverer = spy(new TestDeliverer() {
            @Override
            public byte[] receivePacket() {
                counter.incrementAndGet();
                return xmlAsBytes;
            }

            @Override
            public MessagePacket buildFor(byte[] packetData) {
                return packet;
            }

            @Override
            public MessagePacket buildLastPacket() {
                return lastPacket;
            }

            @Override
            public Deliverer.State getReceiverState() {
                return receiverState.get();
            }
        });
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();
        ScheduledFuture<Deliverer.State> future = executorService.schedule(
                () -> receiverState.getAndSet(Deliverer.State.STOPPING),
                100, TimeUnit.MILLISECONDS
        );

        // acting
        executorService.submit(() -> deliverer.deliveringFrom()).get();

        int iterationsCount = counter.get();
        ArgumentCaptor<byte[]> receivedPacketCaptor = ArgumentCaptor.forClass(byte[].class);
        // check the behavior
        verify(deliverer).setReceiverState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setReceiverState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(iterationsCount * 2)).isOnline();
        verify(deliverer, times(iterationsCount)).skipDataReceiving();
        verify(deliverer, times(iterationsCount)).receivePacket();
        verify(deliverer, atLeast(iterationsCount - 1)).buildFor(receivedPacketCaptor.capture());
        verify(deliverer, atLeast(iterationsCount - 1)).forReceiverPacket(packet);
        verify(deliverer).stopDeliveringTo();
        verify(deliverer).buildLastPacket();
        verify(deliverer).forSenderPacket(lastPacket);
        verify(deliverer).setSenderState(Deliverer.State.STOPPING);
        verify(deliverer).setReceiverState(Deliverer.State.OFFLINE);
        // check results
        receivedPacketCaptor.getAllValues().forEach(binaryPacket -> assertThat(binaryPacket).isEqualTo(xmlAsBytes));
        assertThat(future.get()).isSameAs(Deliverer.State.ONLINE);
        assertThat(future.isDone()).isTrue();
        executorService.shutdown();
    }

    // inner class-deliverer
    private class TestDeliverer implements ActionRequestDeliverer {
        @Override
        public Link getLink() {
            return link;
        }

        @Override
        public byte[] receivePacket() {
            return null;
        }

        @Override
        public MessagePacket takeReceivedPacket() {
            return receivedPacket;
        }

        @Override
        public Deliverer.State getSenderState() {
            return Deliverer.State.OFFLINE;
        }

        @Override
        public Deliverer.State getReceiverState() {
            return Deliverer.State.OFFLINE;
        }
    }
}