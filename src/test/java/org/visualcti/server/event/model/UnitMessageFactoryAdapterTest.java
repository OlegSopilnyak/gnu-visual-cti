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
package org.visualcti.server.event.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.MessageType;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.core.unit.message.command.ServerCommandResponse;
import org.visualcti.server.core.unit.message.action.UnitActionError;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.UnitMessage;

public class UnitMessageFactoryAdapterTest {
    final String eventConfigurationXml =
            "<unit-action-message>\n" +
            "  <base action=\"state\" type=\"event\" date=\"\" thread=\"\" correlation-id=\"_\" unitPath=\"Unknown\" />\n" +
            "  <parameter name=\"@description\" type=\"string\" direction=\"input\">test</parameter>\n" +
            "  <parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">12345</parameter>\n" +
            "</unit-action-message>";
    final String commandConfigurationXml =
            "<unit-action-message>\n" +
            "  <base action=\"start\" type=\"command\" date=\"\" thread=\"\" unitPath=\"Unknown\" />\n" +
            "  <parameter name=\"@description\" type=\"string\" direction=\"input\">test</parameter>\n" +
            "  <parameter name=\"@correlation-id\" type=\"string\" direction=\"input\">12345</parameter>\n" +
            "  <parameter name=\"@link-id\" type=\"string\" direction=\"input\">12345-12345</parameter>\n" +
            "  <parameter name=\"@request-succeed\" type=\"boolean\" direction=\"input\">false</parameter>\n" +
            "  <parameter name=\"@need_response\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
            "  <parameter name=\"@request-is-done\" type=\"boolean\" direction=\"input\">true</parameter>\n" +
            "</unit-action-message>\n";

    UnitMessageFactoryAdapter factory;
    XmlAware xmlEngine;

    @Before
    public void setUp() throws Exception {
        factory = new UnitMessageFactoryAdapter() {
        };
        xmlEngine = new XmlAware() {
        };
    }

    @Test
    public void shouldBuildEventFromTextXml() throws IOException {
        // preparing test data
        String description = "test";
        String correlationId = "12345";
        Element messageXml = xmlEngine.load(new ByteArrayInputStream(eventConfigurationXml.getBytes()));

        // acting
        UnitActionEvent builtMessage = factory.build(messageXml, UnitActionEvent.class);

        // check results
        assertThat(builtMessage).isInstanceOf(UnitEvent.class);
        assertThat(builtMessage.getFamilyType()).isSameAs(MessageFamilyType.STATE);
        assertThat(builtMessage.getDescription()).isEqualTo(description);
        assertThat(builtMessage.getCorrelationID()).isEqualTo(correlationId);
    }

    @Test
    public void shouldBuildEventFromPureXml() throws IOException {
        // preparing test data
        String description = "test";
        MessageType messageType = MessageType.EVENT;
        UnitActionEvent message = factory.build(messageType, UnitActionEvent.class);
        message.setFamilyType(MessageFamilyType.STATE);
        message.setDescription(description);

        // acting
        UnitActionEvent builtMessage = factory.build(message.getXML(), UnitActionEvent.class);

        // check results
        assertThat(builtMessage).isInstanceOf(UnitEvent.class);
        assertThat(builtMessage).isEqualTo(message);
        assertThat(builtMessage.getDescription()).isEqualTo(description);
    }

    @Test
    public void shouldBuildError() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.ERROR;

        // acting
        UnitActionError message = factory.build(messageType, UnitActionError.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(UnitError.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildEvent() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.EVENT;

        // acting
        UnitActionEvent message = factory.build(messageType, UnitActionEvent.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(UnitEvent.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildCommandRequest() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.COMMAND;

        // acting
        ServerCommandRequest message = factory.build(messageType, ServerCommandRequest.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandRequest.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildCommandRequestFromPureXml() throws IOException {
        // preparing test data
        String description = "test";
        String correlationID = "12345";
        String linkId = "12345-12345";
        MessageType messageType = MessageType.COMMAND;
        ServerCommandRequest request = factory.build(messageType, ServerCommandRequest.class);
        request.setFamilyType(MessageFamilyType.START);
        request.setDescription(description);
        request.setCorrelationID(correlationID);
        request.setLinkId(linkId);
        request.setNeedResponse(true);
        request.setSuccess(false);
        request.setDone(true);

        // acting
        ServerCommandRequest message = factory.build(request.getXML(), ServerCommandRequest.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandRequest.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
        assertThat(message.getDescription()).isEqualTo(description);
        assertThat(message.getCorrelationID()).isEqualTo(correlationID);
        assertThat(message.getLinkId()).isEqualTo(linkId);
        assertThat(message.isNeedResponse()).isTrue();
        assertThat(message.isSuccess()).isFalse();
        assertThat(message.isDone()).isTrue();
    }

    @Test
    public void shouldBuildCommandRequestFromTextXml() throws IOException {
        // preparing test data
        String description = "test";
        String correlationID = "12345";
        String linkId = "12345-12345";
        Element messageXml = xmlEngine.load(new ByteArrayInputStream(commandConfigurationXml.getBytes()));

        // acting
        ServerCommandRequest message = factory.build(messageXml, ServerCommandRequest.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandRequest.class);
        assertThat(message.getMessageType()).isSameAs(MessageType.COMMAND);
        assertThat(message.getFamilyType()).isSameAs(MessageFamilyType.START);
        assertThat(message.getDescription()).isEqualTo(description);
        assertThat(message.getCorrelationID()).isEqualTo(correlationID);
        assertThat(message.getLinkId()).isEqualTo(linkId);
        assertThat(message.isNeedResponse()).isTrue();
        assertThat(message.isSuccess()).isFalse();
        assertThat(message.isDone()).isTrue();
    }

    @Test
    public void shouldBuildCommandResponse() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.RESPONSE;

        // acting
        ServerCommandResponse message = factory.build(messageType, ServerCommandResponse.class);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandResponse.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldNotBuildUnknownType() {
        // preparing test data

        // acting
        Exception error = assertThrows(IOException.class, () -> factory.build(MessageType.UNKNOWN, UnitMessage.class));

        // check results
        assertThat(error).isNotNull().isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Unknown message type");
    }

    @Test
    public void shouldNotBuildNullType() {
        // preparing test data

        // acting
        Exception error = assertThrows(IOException.class, () -> factory.build((MessageType) null, UnitMessage.class));

        // check results
        assertThat(error).isNotNull().isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Message type is not supported");
    }

    @Test
    public void shouldNotBuildWrongMessageType() {
        // preparing test data

        // acting
        Exception error = assertThrows(IOException.class, () -> factory.build(MessageType.COMMAND, UnitActionEvent.class));

        // check results
        assertThat(error).isNotNull().isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("CommandRequest is not an instance of UnitActionEvent");
    }


    @Test
    public void shouldBuildErrorTypeOnly() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.ERROR;

        // acting
        UnitActionError message = factory.build(messageType);

        // check results
        assertThat(message).isNotNull().isInstanceOf(UnitError.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildEventTypeOnly() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.EVENT;

        // acting
        UnitActionEvent message = factory.build(messageType);

        // check results
        assertThat(message).isNotNull().isInstanceOf(UnitEvent.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildCommandRequestTypeOnly() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.COMMAND;

        // acting
        ServerCommandRequest message = factory.build(messageType);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandRequest.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldBuildCommandResponseTypeOnly() throws IOException {
        // preparing test data
        MessageType messageType = MessageType.RESPONSE;

        // acting
        ServerCommandResponse message = factory.build(messageType);

        // check results
        assertThat(message).isNotNull().isInstanceOf(CommandResponse.class);
        assertThat(message.getMessageType()).isEqualTo(messageType);
    }

    @Test
    public void shouldNotBuildUnknownTypeTypeOnly() {
        // preparing test data

        // acting
        Exception error = assertThrows(IOException.class, () -> factory.build(MessageType.UNKNOWN));

        // check results
        assertThat(error).isNotNull().isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Unknown message type");
    }

    @Test
    public void shouldNotBuildNullTypeTypeOnly() {
        // preparing test data

        // acting
        Exception error = assertThrows(IOException.class, () -> factory.build(null));

        // check results
        assertThat(error).isNotNull().isInstanceOf(IOException.class);
        assertThat(error.getMessage()).isEqualTo("Message type is not supported");
    }
}
