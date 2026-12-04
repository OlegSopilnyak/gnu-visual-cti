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
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.stream.Stream;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.access.AccessPermissionsRule;
import org.visualcti.server.core.unit.message.access.AccessRuleType;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class DefaultPermissionRulesGroupTest {
    String configurationXml =
            "<filter default=\"allowed\">\n" +
            "%rule-description" +
            "  <rule path=\"test.*\" type=\"allowed\" error=\"true\" event=\"set|get\" command=\"start|stop\" response=\"true\">\n" +
            "    <!--Permitted filter rule-->\n" +
            "  </rule>\n" +
            "</filter>\n\n";
    DefaultPermissionRulesGroup rulesGroup;

    @Before
    public void setUp() throws Exception {
        rulesGroup = spy(new DefaultPermissionRulesGroup());
    }

    @Test
    public void shouldGetDefaultAccessType() {
        // preparing test data
        assertThat(rulesGroup.defaultType()).isSameAs(AccessRuleType.DENIED);
        rulesGroup.setDefaultType(AccessRuleType.ALLOWED);

        // acting
        AccessRuleType type = rulesGroup.defaultType();

        // check results
        assertThat(type).isSameAs(AccessRuleType.ALLOWED);
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessRuleType.ALLOWED);
    }

    @Test
    public void shouldGetDefaultPermission() {
        // preparing test data
        DefaultPermissionRulesGroup pureFilter = new DefaultPermissionRulesGroup();
        assertThat(pureFilter.defaultPermission().isAllowed()).isFalse();
        pureFilter.setDefaultType(AccessRuleType.ALLOWED);

        // acting
        boolean permitted = pureFilter.defaultPermission().isAllowed();

        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldGetRules() {
        // preparing test data
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        AccessPermissionsRule rule = spy(new DefaultPermissionsRule());
        rulesGroup.addPermission(rule);

        // acting
        Stream<AccessPermissionsRule> rules = rulesGroup.rules();

        // check results
        assertThat(rules.toArray()).containsExactly(rule);
    }

    @Test
    public void shouldBePermitted_Message_RuleWorks() {
        // preparing test data
        String ruleUnitPath = "test";
        String messageUnitPath = "test/UnitPath";
        MessageFamilyType messageType = MessageFamilyType.SET;
        MessageFamilyType ruleMessageType = MessageFamilyType.SET;
        AccessRuleType ruleType = AccessRuleType.ALLOWED;
        // preparing message to test
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageUnitPath).when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        // configure the message access rule
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setType(ruleType);
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addEventType(ruleMessageType);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        reset(rulesGroup);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isObeyingFor(toCheck);
        verify(rule).isPermitted(toCheck);
        verify(rule).usedEventTypes();
        verify(rule, never()).usedCommandTypes();
        verify(rule).isAllowed();
        verify(rulesGroup, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_Event_RuleAllowedWorks() {
        // preparing test data
        String ruleUnitPath = "test";
        String messageUnitPath = "test/UnitPath";
        MessageFamilyType messageType = MessageFamilyType.SET;
        MessageFamilyType ruleMessageType = MessageFamilyType.GET;
        AccessRuleType ruleType = AccessRuleType.DENIED;
        // preparing message to test
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageUnitPath).when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        // configure the message access rule
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setType(ruleType);
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addEventType(ruleMessageType);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        assertThat(rule.isAllowed()).isFalse();
        reset(rulesGroup, rule);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isObeyingFor(toCheck);
        verify(rule).isPermitted(toCheck);
        verify(rule).usedEventTypes();
        verify(rule, never()).usedCommandTypes();
        verify(rule, never()).isAllowed();
        verify(rulesGroup, never()).defaultPermission();
        // check results
        assertThat(permitted).isFalse();
    }

    @Test
    public void shouldBePermitted_CommandRequestMessage() {
        // preparing test data
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn("test/command").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        // configure the message access rule
        String ruleUnitPath = "test";
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addCommandType(MessageFamilyType.SET);
        rule.setType(AccessRuleType.ALLOWED);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        reset(rulesGroup);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isObeyingFor(toCheck);
        verify(rule).isPermitted(toCheck);
        verify(rule, never()).usedEventTypes();
        verify(rule).usedCommandTypes();
        verify(rule).isAllowed();
        verify(rulesGroup, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_NoRules() {
        // preparing test data
        String messageUnitPath = "test/command";
        MessageFamilyType messageType = MessageFamilyType.SET;
        AccessRuleType defaultRuleType = AccessRuleType.ALLOWED;
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn(messageUnitPath).when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        DefaultPermissionRulesGroup pureFilter = new DefaultPermissionRulesGroup();
        assertThat(pureFilter.defaultPermission().isAllowed()).isFalse();
        pureFilter.setDefaultType(defaultRuleType);
        assertThat(pureFilter.rules().toArray()).isEmpty();

        // acting
        boolean permitted = pureFilter.isPermitted(toCheck);

        // check the behavior
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_NotByRuleButDefault() {
        // preparing test data
        String ruleUnitPath = "rule-test";
        String messageUnitPath = "test/command";
        MessageFamilyType messageType = MessageFamilyType.GET;
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageUnitPath).when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        assertThat(rulesGroup.defaultPermission().isAllowed()).isFalse();
        // configure the message access rule
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addCommandType(MessageFamilyType.START);
        rule.addCommandType(MessageFamilyType.GET);
        rule.setType(AccessRuleType.ALLOWED);
        assertThat(rule.isObeyingFor(toCheck)).isFalse();
        assertThat(rule.isPermitted(toCheck)).isTrue();
        // adding rule to the group(filter)
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        assertThat(rulesGroup.rules().toArray()).containsExactly(rule);
        assertThat(rulesGroup.defaultPermission().isAllowed()).isFalse();
        reset(rulesGroup, rule);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isObeyingFor(toCheck);
        verify(rule, never()).isPermitted(toCheck);
        verify(rulesGroup).defaultPermission();
        // check results
        assertThat(permitted).isFalse();
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        configurationXml = configurationXml.replace("%rule-description", "  <!--test rule-->\n");
        // configure the message access rule
        String ruleUnitPath = "test.*";
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setDescription("test rule");
        rule.setAcceptError(true);
        rule.setNeedResponse(true);
        rule.setType(AccessRuleType.ALLOWED);
        rule.addEventType(MessageFamilyType.SET);
        rule.addEventType(MessageFamilyType.GET);
        rule.addCommandType(MessageFamilyType.START);
        rule.addCommandType(MessageFamilyType.STOP);
        rule.setRuleUnitPath(ruleUnitPath);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        rulesGroup.setDefaultType(AccessRuleType.ALLOWED);
        reset(rulesGroup);

        // acting
        Element xml = rulesGroup.getXML();

        // check the behavior
        verify(rulesGroup).getRootElementName();
        verify(rulesGroup).rules();
        verify(rule, atLeastOnce()).getDescription();
        verify(rule).getXML();
        verify(rulesGroup).defaultType();
        // check results
        assertThat(xml).isNotNull();
        assertThat(rulesGroup.asString(xml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        configurationXml = configurationXml.replace("%rule-description", "  <!--test rule1-->\n  <!--test rule2-->\n");
        Element xml = rulesGroup.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessRuleType.DENIED);
        assertThat(rulesGroup.rules().count()).isZero();
        // configure the message access rule
        String ruleUnitPath = "test.*";

        // acting
        rulesGroup.setXML(xml);

        // check the behavior
        // check results
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessRuleType.ALLOWED);
        assertThat(rulesGroup.rules().count()).isEqualTo(1);
        AccessPermissionsRule permissions = rulesGroup.rules().toArray(AccessPermissionsRule[]::new)[0];
        assertThat(permissions.getRuleUnitPath()).isEqualTo(ruleUnitPath);
        assertThat(permissions.getDescription()).isEqualTo("test rule1\ntest rule2");
        assertThat(permissions.isNeedResponse()).isTrue();
        assertThat(permissions.isAcceptError()).isTrue();
        assertThat(permissions.isAllowed()).isTrue();
        assertThat(permissions.getType()).isSameAs(AccessRuleType.ALLOWED);
        assertThat(permissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
        assertThat(permissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.START, MessageFamilyType.STOP);
    }
}