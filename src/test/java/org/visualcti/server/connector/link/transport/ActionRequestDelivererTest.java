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
import static org.mockito.Mockito.atLeastOnce;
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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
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

    @Before
    public void setUp() throws Exception {
        linkId = UUID.randomUUID();
        link = mock(Link.class);
        doReturn(linkId).when(link).getId();
        deliverer = spy(new TestDeliverer());
    }

    @Test
    public void shouldReceiveRequestFromConnected() throws IOException {
        // preparing test data
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        deliverer = spy(new TestDeliverer() {
            @Override
            public byte[] takeReceivedPacket() {
                return xmlAsText.getBytes();
            }
        });
        doReturn(true).when(deliverer).isOnline();

        // acting
        ServerCommandRequest received = deliverer.receive();

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).isStoppingDeliveryFrom();
        verify(deliverer).takeReceivedPacket();
        verify(deliverer).load(any(InputStream.class));
        // check results
        assertThat(received).isNotNull();
        assertThat(received.asString(received.getXML(), true)).isEqualTo(xmlAsText);
    }

    @Test
    public void shouldNotReceiveRequestFromConnected_NoDataReceived() throws IOException {
        doReturn(true).when(deliverer).isOnline();

        // acting
        ServerCommandRequest received = deliverer.receive();

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).isStoppingDeliveryFrom();
        verify(deliverer).takeReceivedPacket();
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
        verify(deliverer, never()).isStoppingDeliveryFrom();
        // check results
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).startsWith("Transport is not ready");
    }

    @Test
    public void shouldDoingDeliveryLoop_RequestPacketsReceived() throws IOException {
        // preparing test data
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        deliverer = spy(new TestDeliverer() {
            @Override
            public byte[] receivePacket() {
                return xmlAsText.getBytes();
            }
        });
        int iterationsCount = 2;
        int inLoopIterationsCount = iterationsCount * 2;
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();

        // acting
        deliverer.deliveringFrom();

        ArgumentCaptor<byte[]> packetCaptor = ArgumentCaptor.forClass(byte[].class);
        // check the behavior
        verify(deliverer).startingDeliveryFrom();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).startedDeliveryFrom();
        verify(deliverer, times(inLoopIterationsCount)).isStoppingDeliveryFrom();
        verify(deliverer, times(iterationsCount)).isSkipReceivePacket();
        verify(deliverer, times(iterationsCount)).receivePacket();
        verify(deliverer, times(iterationsCount)).putReceivedPacket(packetCaptor.capture());
        verify(deliverer).shouldStopDeliveringTo();
        verify(deliverer).stoppedDeliveryFrom();
        // check results
        packetCaptor.getAllValues().forEach(packet -> assertThat(packet).isEqualTo(xmlAsText.getBytes()));
    }

    @Test
    public void shouldDoingDeliveryLoop_NothingReceived() throws IOException {
        // preparing test data
        int iterationsCount = 2;
        int inLoopIterationsCount = iterationsCount * 2;
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).startingDeliveryFrom();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).startedDeliveryFrom();
        verify(deliverer, times(iterationsCount)).isSkipReceivePacket();
        verify(deliverer, times(iterationsCount)).receivePacket();
        verify(deliverer, times(inLoopIterationsCount)).isStoppingDeliveryFrom();
        verify(deliverer, never()).putReceivedPacket(any(byte[].class));
        verify(deliverer).shouldStopDeliveringTo();
        verify(deliverer).stoppedDeliveryFrom();
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotOnline() {
        // preparing test data

        // acting
        deliverer.deliveringFrom();

        // check the behavior
        verify(deliverer).startingDeliveryFrom();
        verify(deliverer).transportIsStarting();
        verify(deliverer, atLeastOnce()).isStartingDeliveryTo();
        verify(deliverer, never()).isStartingDeliveryFrom();
        verify(deliverer, never()).startedDeliveryFrom();
        verify(deliverer, never()).shouldStopDeliveringTo();
        // check results
    }

    @Test
    public void shouldDoingDeliveryLoop_ReceivePacketThrows() throws IOException {
        // preparing test data
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        doThrow(IOException.class).when(deliverer).receivePacket();
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();

        // acting
        deliverer.deliveringFrom();

        ArgumentCaptor<byte[]> packetCaptor = ArgumentCaptor.forClass(byte[].class);
        // check the behavior
        verify(deliverer).startingDeliveryFrom();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).startedDeliveryFrom();
        verify(deliverer).isStoppingDeliveryFrom();
        verify(deliverer).isSkipReceivePacket();
        verify(deliverer).receivePacket();
        verify(deliverer, never()).putReceivedPacket(any(byte[].class));
        verify(deliverer).shouldStopDeliveringTo();
        verify(deliverer).stoppedDeliveryFrom();
        // check results
        packetCaptor.getAllValues().forEach(packet -> assertThat(packet).isEqualTo(xmlAsText.getBytes()));
    }

    @Test
    public void shouldDoingDeliveryLoop_RequestPacketsReceived_MultiThreads() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        ScheduledExecutorService executorService = Executors.newScheduledThreadPool(2);
        AtomicBoolean online = new AtomicBoolean(true);
        AtomicInteger counter = new AtomicInteger(0);
        final String xmlAsText = commandRequestXmlTemplate.replaceAll("linkId", linkId.toString());
        deliverer = spy(new TestDeliverer() {
            @Override
            public byte[] receivePacket() {
                counter.incrementAndGet();
                return xmlAsText.getBytes();
            }

            @Override
            public boolean isOnline() {
                return online.get();
            }
        });
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();
        ScheduledFuture<Boolean> future = executorService.schedule(() -> online.getAndSet(false), 100, TimeUnit.MILLISECONDS);

        // acting
        executorService.submit(() -> deliverer.deliveringFrom()).get();

        int iterationsCount = counter.get();
        int inLoopIterationsCount = iterationsCount * 2;
        ArgumentCaptor<byte[]> packetCaptor = ArgumentCaptor.forClass(byte[].class);
        // check the behavior
        verify(deliverer).startingDeliveryFrom();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).startedDeliveryFrom();
        verify(deliverer, times(iterationsCount)).isSkipReceivePacket();
        verify(deliverer, times(iterationsCount)).receivePacket();
        verify(deliverer, times(iterationsCount)).putReceivedPacket(packetCaptor.capture());
        verify(deliverer, times(inLoopIterationsCount)).isStoppingDeliveryFrom();
        verify(deliverer).shouldStopDeliveringTo();
        verify(deliverer).stoppedDeliveryFrom();
        // check results
        packetCaptor.getAllValues().forEach(packet -> assertThat(packet).isEqualTo(xmlAsText.getBytes()));
        assertThat(future.isDone()).isTrue();
        assertThat(future.get()).isTrue();
        executorService.shutdown();
    }

    private class TestDeliverer implements ActionRequestDeliverer {
        @Override
        public Link getLink() {
            return link;
        }

        @Override
        public byte[] receivePacket() {
            return null;
        }
    }
}