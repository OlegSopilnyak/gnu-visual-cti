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
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.AccessPermissions;
import org.visualcti.server.core.unit.message.access.AccessType;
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
        rulesGroup = spy(new DefaultPermissionRulesGroup(){});
    }

    @Test
    public void shouldGetDefaultAccessType() {
        // preparing test data
        assertThat(rulesGroup.defaultType()).isSameAs(AccessType.DENIED);
        rulesGroup.setDefaultType(AccessType.ALLOWED);

        // acting
        AccessType type = rulesGroup.defaultType();

        // check results
        assertThat(type).isSameAs(AccessType.ALLOWED);
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessType.ALLOWED);
    }

    @Test
    public void shouldGetDefaultPermission() {
        // preparing test data
        DefaultPermissionRulesGroup pureFilter = new DefaultPermissionRulesGroup(){};
        assertThat(pureFilter.defaultPermission().isPermitted()).isFalse();
        pureFilter.setDefaultType(AccessType.ALLOWED);

        // acting
        boolean permitted = pureFilter.defaultPermission().isPermitted();

        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldGetRules() {
        // preparing test data
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        AccessPermissions rule = spy(new DefaultPermissionsRule());
        rulesGroup.addPermission(rule);

        // acting
        Stream<AccessPermissions> rules = rulesGroup.rules();

        // check results
        assertThat(rules.toArray()).containsExactly(rule);
    }

    @Test
    public void shouldBePermitted_EventMessage() {
        // preparing test data
        // preparing message to test
        UnitMessage toCheck = mock(UnitMessage.class);
        doReturn("testUnitPath").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        // configure the message access rule
        String ruleUnitPath = "test.*";
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addEventType(MessageFamilyType.SET);
        rule.setType(AccessType.ALLOWED);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        reset(rulesGroup);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isApplicableFor(toCheck);
        verify(rule).usedEventTypes();
        verify(rule, never()).usedCommandTypes();
        verify(rule).isPermitted();
        verify(rulesGroup, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_CommandRequestMessage() {
        // preparing test data
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn("test/command").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        // configure the message access rule
        String ruleUnitPath = "test.*";
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addCommandType(MessageFamilyType.SET);
        rule.setType(AccessType.ALLOWED);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        reset(rulesGroup);

        // acting
        boolean permitted = rulesGroup.isPermitted(toCheck);

        // check the behavior
        verify(rulesGroup).rules();
        verify(rule).isApplicableFor(toCheck);
        verify(rule, never()).usedEventTypes();
        verify(rule).usedCommandTypes();
        verify(rule).isPermitted();
        verify(rulesGroup, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_NoRules() {
        // preparing test data
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn("test/command").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        DefaultPermissionRulesGroup pureFilter = new DefaultPermissionRulesGroup(){};
        assertThat(pureFilter.defaultPermission().isPermitted()).isFalse();
        pureFilter.setDefaultType(AccessType.ALLOWED);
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
        // preparing message to test
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn("test/command").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        DefaultPermissionRulesGroup pureFilter = new DefaultPermissionRulesGroup();
        assertThat(pureFilter.defaultPermission().isPermitted()).isFalse();
        pureFilter.setDefaultType(AccessType.ALLOWED);
        // configure the message access rule
        String ruleUnitPath = "test.*";
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addCommandType(MessageFamilyType.START);
        rule.addCommandType(MessageFamilyType.GET);
        rule.setType(AccessType.ALLOWED);
        // adding rule to the group
        assertThat(pureFilter.rules().toArray()).isEmpty();
        pureFilter.addPermission(rule);
        assertThat(pureFilter.rules().toArray()).containsExactly(rule);

        // acting
        boolean permitted = pureFilter.isPermitted(toCheck);

        // check the behavior
        // check results
        assertThat(permitted).isTrue();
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
        rule.setType(AccessType.ALLOWED);
        rule.addEventType(MessageFamilyType.SET);
        rule.addEventType(MessageFamilyType.GET);
        rule.addCommandType(MessageFamilyType.START);
        rule.addCommandType(MessageFamilyType.STOP);
        rule.setRuleUnitPath(ruleUnitPath);
        // adding rule to the group
        assertThat(rulesGroup.rules().toArray()).isEmpty();
        rulesGroup.addPermission(rule);
        rulesGroup.setDefaultType(AccessType.ALLOWED);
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
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessType.DENIED);
        assertThat(rulesGroup.rules().count()).isZero();
        // configure the message access rule
        String ruleUnitPath = "test.*";

        // acting
        rulesGroup.setXML(xml);

        // check the behavior
        // check results
        assertThat(rulesGroup.defaultType()).isEqualTo(AccessType.ALLOWED);
        assertThat(rulesGroup.rules().count()).isEqualTo(1);
        AccessPermissions permissions = rulesGroup.rules().toArray(AccessPermissions[]::new)[0];
        assertThat(permissions.getRuleUnitPath()).isEqualTo(ruleUnitPath);
        assertThat(permissions.getDescription()).isEqualTo("test rule1\ntest rule2");
        assertThat(permissions.isNeedResponse()).isTrue();
        assertThat(permissions.isAcceptError()).isTrue();
        assertThat(permissions.isPermitted()).isTrue();
        assertThat(permissions.getType()).isSameAs(AccessType.ALLOWED);
        assertThat(permissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
        assertThat(permissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.START, MessageFamilyType.STOP);
    }
}