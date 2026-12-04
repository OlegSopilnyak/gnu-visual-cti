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
package org.visualcti.server.core.unit.message.access.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.AccessRuleType;
import org.visualcti.server.core.unit.message.action.UnitActionError;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.core.unit.message.command.ServerCommandResponse;

public class DefaultPermissionsRuleTest {
    String configurationXml =
            "<rule path=\"test.*\" type=\"allowed\" error=\"true\" event=\"set|get\" command=\"set|get\" response=\"true\">\n" +
                    "  <!--Permitted filter rule-->\n" +
                    "</rule>\n\n";
    DefaultPermissionsRule permissionsRule;

    @Before
    public void setUp() throws Exception {
        permissionsRule = spy(new DefaultPermissionsRule() {
        });
    }

    @Test
    public void shouldGetType() {
        // preparing test data
        assertThat(permissionsRule.getType()).isSameAs(AccessRuleType.DENIED);
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        AccessRuleType type = permissionsRule.getType();

        // check results
        assertThat(type).isSameAs(AccessRuleType.ALLOWED);
    }

    @Test
    public void shouldGetRuleUnitPath() {
        // preparing test data
        assertThat(permissionsRule.getRuleUnitPath()).isEqualTo("none");
        permissionsRule.setRuleUnitPath("test");

        // acting
        String value = permissionsRule.getRuleUnitPath();

        // check results
        assertThat(value).isEqualTo("test");
    }

    @Test
    public void shouldGetDescription() {
        // preparing test data
        assertThat(permissionsRule.getDescription()).isEmpty();
        permissionsRule.setDescription("test");

        // acting
        String value = permissionsRule.getDescription();

        // check results
        assertThat(value).isEqualTo("test");
    }

    @Test
    public void shouldGetNeedResponse() {
        // preparing test data
        assertThat(permissionsRule.isNeedResponse()).isFalse();
        permissionsRule.setNeedResponse(true);

        // acting
        boolean value = permissionsRule.isNeedResponse();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetUsedCommandTypes() {
        // preparing test data

        // acting
        Object[] value = permissionsRule.usedCommandTypes().toArray();

        // check results
        assertThat(value).isEmpty();
    }

    @Test
    public void shouldAddCommandType() {
        // preparing test data
        assertThat(permissionsRule.usedCommandTypes().toArray()).isEmpty();

        // acting
        permissionsRule.addCommandType(MessageFamilyType.SET);

        // check results
        assertThat(permissionsRule.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.SET);
    }

    @Test
    public void shouldGetAcceptError() {
        // preparing test data
        assertThat(permissionsRule.isAcceptError()).isFalse();
        permissionsRule.setAcceptError(true);

        // acting
        boolean value = permissionsRule.isAcceptError();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetUsedMessageTypes() {
        // preparing test data

        // acting
        Object[] value = permissionsRule.usedEventTypes().toArray();

        // check results
        assertThat(value).isEmpty();
    }

    @Test
    public void shouldAddMessageType() {
        // preparing test data
        assertThat(permissionsRule.usedEventTypes().toArray()).isEmpty();

        // acting
        permissionsRule.addEventType(MessageFamilyType.SET);

        // check results
        assertThat(permissionsRule.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET);
    }

    @Test
    public void shouldSetType() {
        // preparing test data
        assertThat(permissionsRule.getType()).isSameAs(AccessRuleType.DENIED);

        // acting
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // check results
        assertThat(permissionsRule.getType()).isSameAs(AccessRuleType.ALLOWED);
    }

    @Test
    public void shouldBePermitted() {
        // preparing test data
        assertThat(permissionsRule.isAllowed()).isFalse();
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        boolean value = permissionsRule.isAllowed();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBeObeyingFor_Message() {
        // preparing test data
        String unitPath = "test";
        UnitMessage toCheck = mock(UnitMessage.class);
        doReturn("testUnitPath").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        permissionsRule.setRuleUnitPath(unitPath);
        permissionsRule.addEventType(MessageFamilyType.SET);

        // acting
        boolean value = permissionsRule.isObeyingFor(toCheck);

        // check the behavior
        verify(permissionsRule).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(toCheck).getUnitPath();
        verify(toCheck, never()).getFamilyType();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBePermittedFor_Event() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        // preparing the message to check
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        // preparing the rule for message's checking
        permissionsRule.addEventType(messageAction);
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule).usedEventTypes();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule).isAllowed();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldNotBePermittedFor_Event_RuleIsDenied() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        // preparing the message to check
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        // preparing the rule for message's checking
        permissionsRule.addEventType(messageAction);
        permissionsRule.setType(AccessRuleType.DENIED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule).usedEventTypes();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule).isAllowed();
        // check results
        assertThat(value).isFalse();
    }

    @Test
    public void shouldNotBePermittedFor_Event_DifferentTypes() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        MessageFamilyType ruleAction = MessageFamilyType.GET;
        // preparing the message to check
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        // preparing the rule for message's checking
        permissionsRule.addEventType(ruleAction);
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule).usedEventTypes();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule, never()).isAllowed();
        // check results
        assertThat(value).isFalse();
    }

    @Test
    public void shouldBeObeyingFor_CommandRequest() {
        // preparing test data
        String unitPath = "test";
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn("test/command").when(toCheck).getUnitPath();
        permissionsRule.setRuleUnitPath(unitPath);

        // acting
        boolean value = permissionsRule.isObeyingFor(toCheck);

        // check the behavior
        verify(permissionsRule).getRuleUnitPath();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck).getUnitPath();
        verify(toCheck, never()).getFamilyType();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBePermittedFor_CommandRequest() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        // preparing the message to check
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        permissionsRule.addCommandType(messageAction);
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(permissionsRule).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule).isAllowed();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldNotBePermittedFor_CommandRequest_RuleIsDenied() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        // preparing the message to check
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        permissionsRule.addCommandType(messageAction);
        permissionsRule.setType(AccessRuleType.DENIED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(permissionsRule).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule).isAllowed();
        // check results
        assertThat(value).isFalse();
    }

    @Test
    public void shouldNotBePermittedFor_CommandRequest_DifferentTypes() {
        // preparing test data
        MessageFamilyType messageAction = MessageFamilyType.SET;
        MessageFamilyType ruleAction = MessageFamilyType.GET;
        // preparing the message to check
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageAction).when(toCheck).getFamilyType();
        permissionsRule.addCommandType(ruleAction);
        permissionsRule.setType(AccessRuleType.ALLOWED);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(permissionsRule).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck).getFamilyType();
        verify(permissionsRule, never()).isAllowed();
        // check results
        assertThat(value).isFalse();
    }

    @Test
    public void shouldBePermittedFor_Error() {
        // preparing test data
        // preparing the message to check
        UnitActionError toCheck = mock(UnitActionError.class);
        doCallRealMethod().when(toCheck).getMessageType();
        // preparing the rule for message's checking
        permissionsRule.setAcceptError(true);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck, never()).getFamilyType();
        verify(permissionsRule, never()).isAllowed();
        verify(permissionsRule).isAcceptError();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBePermittedFor_CommandResponse() {
        // preparing test data
        // preparing the message to check
        ServerCommandResponse toCheck = mock(ServerCommandResponse.class);
        doCallRealMethod().when(toCheck).getMessageType();
        // preparing the rule for message's checking
        permissionsRule.setNeedResponse(true);

        // acting
        boolean value = permissionsRule.isPermitted(toCheck);

        // check the behavior
        verify(permissionsRule, never()).getRuleUnitPath();
        verify(permissionsRule, never()).usedEventTypes();
        verify(permissionsRule, never()).usedCommandTypes();
        verify(toCheck, never()).getUnitPath();
        verify(toCheck, never()).getFamilyType();
        verify(permissionsRule, never()).isAllowed();
        verify(permissionsRule).isNeedResponse();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        String unitPath = "test.*";
        permissionsRule.setAcceptError(true);
        permissionsRule.setNeedResponse(true);
        permissionsRule.setType(AccessRuleType.ALLOWED);
        permissionsRule.setRuleUnitPath(unitPath);
        permissionsRule.addEventType(MessageFamilyType.SET);
        permissionsRule.addEventType(MessageFamilyType.GET);
        permissionsRule.addCommandType(MessageFamilyType.SET);
        permissionsRule.addCommandType(MessageFamilyType.GET);

        // acting
        Element xml = permissionsRule.getXML();

        // check the behavior
        // check results
        assertThat(xml).isNotNull();
        assertThat(permissionsRule.asString(xml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        String unitPath = "test.*";
        assertThat(permissionsRule.isAcceptError()).isFalse();
        assertThat(permissionsRule.isNeedResponse()).isFalse();
        assertThat(permissionsRule.getType()).isEqualTo(AccessRuleType.DENIED);
        assertThat(permissionsRule.getRuleUnitPath()).isEqualTo("none");
        assertThat(permissionsRule.usedCommandTypes().toArray()).isEmpty();
        assertThat(permissionsRule.usedEventTypes().toArray()).isEmpty();
        Element xml = permissionsRule.load(new ByteArrayInputStream(configurationXml.getBytes()));

        // acting
        permissionsRule.setXML(xml);

        // check the behavior
        // check results
        assertThat(permissionsRule.isAcceptError()).isTrue();
        assertThat(permissionsRule.isNeedResponse()).isTrue();
        assertThat(permissionsRule.getType()).isEqualTo(AccessRuleType.ALLOWED);
        assertThat(permissionsRule.getRuleUnitPath()).isEqualTo(unitPath);
        assertThat(permissionsRule.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
        assertThat(permissionsRule.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
    }
}
