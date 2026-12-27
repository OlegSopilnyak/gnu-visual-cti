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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.UUID;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class AbstractConnectorLinkTest {
    AccessPermissionsUser user;
    AbstractConnectorLink connectorLink;
    AbstractLinkTransport transport;

    @Before
    public void setUp() throws Exception {
        user = mock(AccessPermissionsUser.class);
        transport = mock(AbstractLinkTransport.class);
        connectorLink = new AbstractConnectorLink(user) {
        };
        connectorLink.addTransport(transport);
        doReturn(connectorLink).when(transport).getOwner();
    }

    @Test
    public void shouldGetId() {
        // preparing test data

        // acting
        UUID id = connectorLink.getId();

        // check results
        assertThat(id).isNotNull();
    }

    @Test
    public void shouldCanStartUnit() {
        // preparing test data
        Link link = spy(connectorLink);
        doReturn(true).when(transport).isEngineOnline();


        // acting
        boolean canStartUnit = link.canStartUnit();

        // check the behavior
        verify(link).isAlive();
        verify(link, atLeastOnce()).children();
        verify(link).getTransport();
        verify(transport).isEngineOnline();
        // check results
        assertThat(canStartUnit).isTrue();
    }

    @Test
    public void shouldCanNotStartUnit_NoTransport() {
        // preparing test data
        connectorLink.remove(transport);
        Link link = spy(connectorLink);


        // acting
        boolean canStartUnit = link.canStartUnit();

        // check the behavior
        verify(link).isAlive();
        verify(link).children();
        verify(link, never()).getTransport();
        // check results
        assertThat(canStartUnit).isFalse();
    }

    @Test
    public void shouldCanNotStartUnit_TransportNotReady() {
        // preparing test data
        Link link = spy(connectorLink);


        // acting
        boolean canStartUnit = link.canStartUnit();

        // check the behavior
        verify(link).isAlive();
        verify(link, atLeastOnce()).children();
        verify(link).getTransport();
        verify(transport).isEngineOnline();
        // check results
        assertThat(canStartUnit).isFalse();
    }

    @Test
    public void shouldBeTransmitPermitted() {
        // preparing test data
        UnitMessage unitMessage = mock(UnitMessage.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();
        doReturn(true).when(user).isPermitted(unitMessage);

        // acting
        boolean isTransmitPermitted = link.isTransmitPermitted(unitMessage);

        // check the behavior
        verify(link).isStarted();
        verify(link).isAlive();
        verify(user).isPermitted(unitMessage);
        // check results
        assertThat(isTransmitPermitted).isTrue();
    }

    @Test
    public void shouldNotBeTransmitPermitted_ByUserPermissions() {
        // preparing test data
        UnitMessage unitMessage = mock(UnitMessage.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();

        // acting
        boolean isTransmitPermitted = link.isTransmitPermitted(unitMessage);

        // check the behavior
        verify(link).isStarted();
        verify(link).isAlive();
        verify(user).isPermitted(unitMessage);
        // check results
        assertThat(isTransmitPermitted).isFalse();
    }

    @Test
    public void shouldNotBeTransmitPermitted_LinkNotStarted() {
        // preparing test data
        UnitMessage unitMessage = mock(UnitMessage.class);
        AbstractConnectorLink link = spy(connectorLink);

        // acting
        boolean isTransmitPermitted = link.isTransmitPermitted(unitMessage);

        // check the behavior
        verify(link).isStarted();
        verify(link, never()).isAlive();
        // check results
        assertThat(isTransmitPermitted).isFalse();
    }

    @Test
    public void shouldGetCommandRequest() throws IOException {
        // preparing test data
        ServerCommandRequest request = mock(ServerCommandRequest.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();
        doReturn(request).when(transport).receive();
        doReturn(true).when(user).isPermitted(request);

        // acting
        ServerCommandRequest remoteCommand = link.getCommandRequest();

        // check the behavior
        verify(link, atLeastOnce()).getTransport();
        verify(transport).receive();
        verify(link).isTransmitPermitted(request);
        verify(user).isPermitted(request);
        verify(request).setLinkId(link.getId().toString());
        // check results
        assertThat(remoteCommand).isSameAs(request);
    }

    @Test
    public void shouldNotGetCommandRequest_NoTransmittedCommandRequest() throws IOException {
        // preparing test data
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();

        // acting
        ServerCommandRequest remoteCommand = link.getCommandRequest();

        // check the behavior
        verify(link, atLeastOnce()).getTransport();
        verify(transport).receive();
        verify(link, never()).isTransmitPermitted(any());
        // check results
        assertThat(remoteCommand).isNull();
    }

    @Test
    public void shouldNotGetCommandRequest_RequestNotPermitted() throws IOException {
        // preparing test data
        ServerCommandRequest request = mock(ServerCommandRequest.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();
        doReturn(request).when(transport).receive();

        // acting
        ServerCommandRequest remoteCommand = link.getCommandRequest();

        // check the behavior
        verify(link, atLeastOnce()).getTransport();
        verify(transport).receive();
        verify(link).isTransmitPermitted(request);
        verify(user).isPermitted(request);
        verify(request, never()).setLinkId(anyString());
        // check results
        assertThat(remoteCommand).isNull();
    }

    @Test
    public void shouldDispatchResult() throws IOException {
        // preparing test data
        UnitMessage response = mock(UnitMessage.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();
        doReturn(true).when(user).isPermitted(response);

        // acting
        link.deliveryUnitMessage(response);

        // check the behavior
        verify(link, atLeastOnce()).getTransport();
        verify(link).isTransmitPermitted(response);
        verify(user).isPermitted(response);
        ArgumentCaptor<UnitMessage> responseCaptor = ArgumentCaptor.forClass(UnitMessage.class);
        verify(transport).send(responseCaptor.capture());
        // check results
        assertThat(responseCaptor.getValue()).isSameAs(response);
    }

    @Test
    public void shouldNotDispatchResult_ResultNotPermitted() throws IOException {
        // preparing test data
        UnitMessage response = mock(UnitMessage.class);
        AbstractConnectorLink link = spy(connectorLink);
        doReturn(true).when(link).isStarted();
        doReturn(true).when(transport).isEngineOnline();

        // acting
        link.deliveryUnitMessage(response);

        // check the behavior
        verify(link, atLeastOnce()).getTransport();
        verify(link).isTransmitPermitted(response);
        verify(user).isPermitted(response);
        verify(transport, never()).send(any());
        // check results
    }

    @Test
    public void shouldAddTransport() {
        // preparing test data
        Transport transportToAdd = mock(Transport.class);
        AbstractConnectorLink link = spy(new AbstractConnectorLink(user) {
        });
        assertThat(link.children().findFirst()).isEmpty();

        // acting
        boolean added = link.add(transportToAdd);

        // check the behavior
        verify(link).addTransport(transportToAdd);
        // check results
        assertThat(added).isTrue();
        assertThat(link.getTransport()).isSameAs(transportToAdd);
    }

    @Test
    public void shouldNotAddTransport_WrongTransportType() {
        // preparing test data
        RunnableServerUnit transportToAdd = mock(RunnableServerUnit.class);
        AbstractConnectorLink link = spy(new AbstractConnectorLink(user) {
        });
        assertThat(link.children().findFirst()).isEmpty();

        // acting
        boolean added = link.add(transportToAdd);

        // check the behavior
        verify(link, never()).addTransport(any());
        // check results
        assertThat(added).isFalse();
        assertThat(link.children().findFirst()).isEmpty();
    }

    @Test
    public void shouldGetType() {
        // preparing test data

        // acting
        String type = connectorLink.getType();

        // check results
        assertThat(type).isEqualTo("[connector-link]");
    }
}