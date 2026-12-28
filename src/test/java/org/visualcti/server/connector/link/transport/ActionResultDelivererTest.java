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
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.server.core.unit.message.UnitMessage;

public class ActionResultDelivererTest {
    ActionResultDeliverer deliverer;

    @Before
    public void setUp() throws Exception {
        deliverer = spy(new ActionResultDeliverer() {
            @Override
            public void deliveryPacket(byte[] binaryEventPacket) {
                // doing nothing here
            }
        });
    }

    @Test
    public void shouldSendEventToConnected() throws IOException {
        // preparing test data
        UnitMessage event = mock(UnitMessage.class);
        doReturn(true).when(deliverer).isOnline();

        // acting
        deliverer.send(event);

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer).preparingEventDelivery(event);
        // check results
    }

    @Test
    public void shouldDoNotSendEventToConnected_TransportIsNotOnline() throws IOException {
        // preparing test data
        UnitMessage event = mock(UnitMessage.class);

        // acting
        Exception error = assertThrows(Exception.class, () -> deliverer.send(event));

        // check the behavior
        verify(deliverer).isOnline();
        verify(deliverer, never()).preparingEventDelivery(any(UnitMessage.class));
        // check results
        assertThat(error).isInstanceOf(IOException.class);
    }

    @Test
    public void shouldDoingDeliveryLoop_DeliveryPacket() throws IOException {
        // preparing test data
        byte[] outputPacket = new byte[10];
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();
        when(deliverer.takeOutputPacket()).thenReturn(outputPacket).thenReturn(null);

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).startingDeliveryTo();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).startedDeliveryTo();
        verify(deliverer, times(2)).takeOutputPacket();
        verify(deliverer, times(2)).isStoppingDeliveryTo();
        verify(deliverer).deliveryPacket(outputPacket);
        verify(deliverer).shouldStopDeliveringFrom();
        verify(deliverer).stoppedDeliveryTo();
        // check results
    }

    @Test
    public void shouldDoingDeliveryLoop_DeliveryPackets_MultiThreads() throws IOException, ExecutionException, InterruptedException {
        // preparing test data
        ScheduledExecutorService executorService = Executors.newScheduledThreadPool(2);
        AtomicBoolean online = new AtomicBoolean(true);
        byte[] outputPacket = new byte[10];
        deliverer = spy(new ActionResultDeliverer() {
            @Override
            public void deliveryPacket(byte[] binaryEventPacket) {
                // doing nothing here
            }

            @Override
            public boolean isOnline() {
                return online.get();
            }
        });
        ScheduledFuture<Boolean> future = executorService.schedule(() -> online.getAndSet(false), 100, TimeUnit.MILLISECONDS);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();
        when(deliverer.takeOutputPacket()).thenReturn(outputPacket).thenReturn(outputPacket).thenReturn(null);

        // acting
        executorService.submit(() -> deliverer.deliveringTo()).get();

        // check the behavior
        verify(deliverer).startingDeliveryTo();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).startedDeliveryTo();
        verify(deliverer, atLeast(2)).takeOutputPacket();
        verify(deliverer, atLeast(2)).isStoppingDeliveryTo();
        verify(deliverer, times(2)).deliveryPacket(outputPacket);
        verify(deliverer).shouldStopDeliveringFrom();
        verify(deliverer).stoppedDeliveryTo();
        // check results
        assertThat(future.isDone()).isTrue();
        assertThat(future.get()).isTrue();
        executorService.shutdown();
    }

    @Test
    public void shouldDoingDeliveryLoop_NothingToDelivery() throws IOException {
        // preparing test data
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).startingDeliveryTo();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer, atLeast(2)).isOnline();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).startedDeliveryTo();
        verify(deliverer, times(2)).takeOutputPacket();
        verify(deliverer, times(2)).isStoppingDeliveryTo();
        verify(deliverer, never()).deliveryPacket(any(byte[].class));
        verify(deliverer).shouldStopDeliveringFrom();
        verify(deliverer).stoppedDeliveryTo();
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_NotOnline() {
        // preparing test data

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).startingDeliveryTo();
        verify(deliverer).transportIsStarting();
        verify(deliverer, atLeastOnce()).isStartingDeliveryTo();
        verify(deliverer, never()).isStartingDeliveryFrom();
        verify(deliverer).dispatchError(anyString());
        verify(deliverer, never()).startedDeliveryTo();
        // check results
    }

    @Test
    public void shouldNotDoingDeliveryLoop_DeliveryPacketThrows() throws IOException {
        // preparing test data
        byte[] outputPacket = new byte[10];
        when(deliverer.isOnline())
                .thenReturn(true)
                .thenReturn(true)
                .thenReturn(false);
        doReturn(true).when(deliverer).isStartingDeliveryTo();
        doReturn(true).when(deliverer).isStartingDeliveryFrom();
        when(deliverer.takeOutputPacket()).thenReturn(outputPacket).thenReturn(null);
        doThrow(new IOException("Test")).when(deliverer).deliveryPacket(outputPacket);

        // acting
        deliverer.deliveringTo();

        // check the behavior
        verify(deliverer).startingDeliveryTo();
        verify(deliverer).transportIsStarting();
        verify(deliverer).isStartingDeliveryTo();
        verify(deliverer).isStartingDeliveryFrom();
        verify(deliverer).dispatchEvent(anyString());
        verify(deliverer).startedDeliveryTo();
        verify(deliverer).takeOutputPacket();
        verify(deliverer).isStoppingDeliveryTo();
        verify(deliverer).deliveryPacket(outputPacket);
        ArgumentCaptor<Exception> argumentCaptor = ArgumentCaptor.forClass(Exception.class);
        verify(deliverer).dispatchError(argumentCaptor.capture(), anyString());
        verify(deliverer).connectionIsBroken();
        verify(deliverer).shouldStopDeliveringFrom();
        verify(deliverer).stoppedDeliveryTo();
        // check results
        Exception error = argumentCaptor.getValue();
        assertThat(error).isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Test");
    }
}
