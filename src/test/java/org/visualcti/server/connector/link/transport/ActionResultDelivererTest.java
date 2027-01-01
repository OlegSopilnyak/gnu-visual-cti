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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.server.core.unit.message.UnitMessage;

public class ActionResultDelivererTest {
    ActionResultDeliverer deliverer;

    @Before
    public void setUp() throws Exception {
        deliverer = spy(new TestDeliverer());
    }

    @Test
    public void shouldStopDeliveringFrom() {
        // preparing test data
        MessagePacket packet = mock(MessagePacket.class);
        doReturn(packet).when(deliverer).buildLastPacket();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();

        // acting
        deliverer.stopDeliveringFrom();

        // check the behavior
        verify(deliverer).buildLastPacket();
        verify(deliverer).forReceiverPacket(packet);
        verify(deliverer).setReceiverState(Deliverer.State.STOPPING);
    }

    @Test
    public void shouldSendEventToConnected() throws IOException {
        // preparing test data
        MessagePacket packet = mock(MessagePacket.class);
        UnitMessage event = mock(UnitMessage.class);
        Element eventXml = mock(Element.class);
        String eventXmlStr = "test";
        doReturn(eventXml).when(event).getXML();
        doReturn(eventXmlStr).when(event).asString(eventXml, true);
        doReturn(packet).when(deliverer).buildFor(anyString());
        doReturn(true).when(deliverer).isOnline();

        // acting
        deliverer.send(event);

        // check the behavior
        verify(deliverer).isOnline();
        verify(event).getXML();
        verify(event).asString(any(Element.class), eq(true));
        verify(deliverer).buildFor(anyString());
        verify(deliverer).forSenderPacket(packet);
        // check results
    }

    @Test
    public void shouldDoNotSendEventToConnected_TransportIsNotOnline() {
        // preparing test data
        UnitMessage event = mock(UnitMessage.class);

        // acting
        Exception error = assertThrows(Exception.class, () -> deliverer.send(event));

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer, never()).forSenderPacket(any(MessagePacket.class));
        // check results
        assertThat(error).isInstanceOf(IOException.class);
    }

    @Test
    public void shouldDoingDeliveryLoop_DeliveryPacket() throws IOException {
        // preparing test data
        byte[] outputPacket = new byte[10];
        MessagePacket packet = mock(MessagePacket.class);
        doReturn(outputPacket).when(packet).data();
        when(deliverer.getSenderState())
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.OFFLINE);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();
        doReturn(packet).when(deliverer).takeSenderPacket();

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setSenderState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer, atLeast(3)).takeSenderPacket();
        verify(packet, atLeast(3)).isLast();
        verify(packet, atLeast(3)).isEmpty();
        verify(packet, atLeast(3)).data();
        verify(deliverer, atLeast(3)).deliveryPacketData(outputPacket);
        verify(deliverer).stopDeliveringFrom();
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        // check results
    }

    @Test
    public void shouldDoingDeliveryLoop_DeliveryPackets_MultiThreads() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        ScheduledExecutorService executorService = Executors.newScheduledThreadPool(2);
        AtomicReference<Deliverer.State> senderState = new AtomicReference<>(Deliverer.State.ONLINE);
        byte[] outputPacket = new byte[10];
        MessagePacket packet = mock(MessagePacket.class);
        doReturn(outputPacket).when(packet).data();
        deliverer = spy(new TestDeliverer() {
            volatile boolean firstTime = true;

            @Override
            public Deliverer.State getSenderState() {
                return senderState.get();
            }

            @Override
            public MessagePacket takeSenderPacket() {
                try {
                    return firstTime ? packet : MessagePacket.EMPTY;
                } finally {
                    firstTime = false;
                }
            }
        });
        ScheduledFuture<Deliverer.State> future = executorService.schedule(
                () -> senderState.getAndSet(Deliverer.State.STOPPING),
                100, TimeUnit.MILLISECONDS);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();

        // acting
        executorService.submit(() -> deliverer.deliveringTo()).get();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setSenderState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer, atLeast(2)).takeSenderPacket();
        verify(packet).isLast();
        verify(packet).isEmpty();
        verify(packet).data();
        verify(deliverer).deliveryPacketData(outputPacket);
        verify(deliverer).stopDeliveringFrom();
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        // check results
        assertThat(future.get()).isEqualTo(Deliverer.State.ONLINE);
        assertThat(future.isDone()).isTrue();
        assertThat(deliverer.getSenderState()).isEqualTo(Deliverer.State.STOPPING);
        executorService.shutdown();
    }

    @Test
    public void shouldDoingDeliveryLoop_NothingToDelivery() throws IOException {
        // preparing test data
        when(deliverer.getSenderState())
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.ONLINE)
                .thenReturn(Deliverer.State.OFFLINE);
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).setSenderState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer, atLeast(3)).takeSenderPacket();
        verify(deliverer, never()).deliveryPacketData(any(byte[].class));
        verify(deliverer).stopDeliveringFrom();
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotStarting() {
        // preparing test data
        doReturn(Deliverer.State.OFFLINE).when(deliverer).getSenderState();

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer, atLeast(10)).isStartingDelivererTo();
        verify(deliverer, never()).isStartingDeliveryFrom();
        verify(deliverer).dispatchError(anyString());
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        verify(deliverer, never()).transportIsOnline();
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotOnline() {
        // preparing test data
        doReturn(Deliverer.State.STARTING).when(deliverer).getSenderState();
        doReturn(Deliverer.State.STARTING)
                .doReturn(Deliverer.State.ONLINE)
                .when(deliverer).getReceiverState();

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer, atLeast(10)).getSenderState();
        verify(deliverer, atLeastOnce()).getReceiverState();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).dispatchError(anyString());
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        verify(deliverer).stopDeliveringFrom();
        verify(deliverer).forReceiverPacket(MessagePacket.EMPTY);
        verify(deliverer).setReceiverState(Deliverer.State.STOPPING);
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_DeliveryPacketThrows() throws IOException {
        // preparing test data
        byte[] outputPacket = new byte[10];
        MessagePacket packet = mock(MessagePacket.class);
        doReturn(outputPacket).when(packet).data();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getSenderState();
        doReturn(Deliverer.State.ONLINE).when(deliverer).getReceiverState();
        doReturn(packet).when(deliverer).takeSenderPacket();
        doThrow(new IOException("Test")).when(deliverer).deliveryPacketData(outputPacket);

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).setSenderState(Deliverer.State.STARTING);
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDelivererTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer, atLeast(3)).getSenderState();
        verify(deliverer, atLeast(3)).getReceiverState();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).setSenderState(Deliverer.State.ONLINE);
        verify(deliverer).transportIsOnline();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer).takeSenderPacket();
        verify(packet).isLast();
        verify(packet).isEmpty();
        verify(packet).data();
        verify(deliverer).deliveryPacketData(outputPacket);
        ArgumentCaptor<Exception> argumentCaptor = ArgumentCaptor.forClass(Exception.class);
        verify(deliverer).dispatchError(argumentCaptor.capture(), anyString());
        verify(deliverer).connectionIsBroken();
        verify(deliverer).stopDeliveringFrom();
        verify(deliverer).setSenderState(Deliverer.State.OFFLINE);
        // check results
        Exception error = argumentCaptor.getValue();
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Test");
    }

    // inner class-deliverer
    private static class TestDeliverer implements ActionResultDeliverer {
        @Override
        public void deliveryPacketData(byte[] packetData) {
            // doing nothing here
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
