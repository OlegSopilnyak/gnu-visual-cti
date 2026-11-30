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
package org.visualcti.server.core.unit.message.access.group.adapter;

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
import org.visualcti.server.core.unit.message.access.PermissionsGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionRulesGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionsRule;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsRole;

public class DefaultAccessUserTest {
    String configurationXml = "<user login=\"lgn\" password=\"psw\" group=\"Testers\" name=\"John Dow\">\n" +
            "  johndow@yahoo.com\n" +
            "  <filter default=\"allowed\">\n" +
            "    <!--Filter for Servers-->\n" +
            "    <rule path=\"{Server}\" type=\"allowed\" error=\"true\" event=\"stop|start|state\" command=\"get|set\" response=\"true\">\n" +
            "      <!--Permitted filter rule-->\n" +
            "    </rule>\n" +
            "  </filter>\n" +
            "</user>\n\n";
    DefaultAccessUser user;

    @Before
    public void setUp() throws Exception {
        user = spy(new DefaultAccessUser());
    }

    @Test
    public void shouldGetName() {
        // preparing test data
        String userName = "user name";
        assertThat(user.getName()).isEqualTo("Unknown");
        user.setName(userName);

        // acting
        String name = user.getName();

        // check results
        assertThat(name).isEqualTo(userName);
    }

    @Test
    public void shouldGetId() {
        // preparing test data
        String userId = "user-id";
        assertThat(user.getId()).isEmpty();
        user.setId(userId);

        // acting
        String id = user.getId();

        // check results
        assertThat(id).isEqualTo(userId);
    }

    @Test
    public void shouldGetEmail() {
        // preparing test data
        String userMail = "user@e.mail";
        assertThat(user.getEmail()).isEmpty();
        user.setEmail(userMail);

        // acting
        String eMail = user.getEmail();

        // check results
        assertThat(eMail).isEqualTo(userMail);
    }

    @Test
    public void shouldGetLogin() {
        // preparing test data
        String userLogin = "user@e.mail";
        assertThat(user.getLogin()).isEqualTo("login");
        user.setLogin(userLogin);

        // acting
        String login = user.getLogin();

        // check results
        assertThat(login).isEqualTo(userLogin);
    }

    @Test
    public void shouldGetPassword() {
        // preparing test data
        String userPassword = "user@e.mail";
        assertThat(user.getPassword()).isEqualTo("password");
        user.setPassword(userPassword);

        // acting
        String password = user.getPassword();

        // check results
        assertThat(password).isEqualTo(userPassword);
    }

    @Test
    public void shouldGetRoles() {
        // preparing test data
        assertThat(user.getRoles()).isEmpty();
        assertThat(user.roles().toArray()).isEmpty();
        AccessPermissionsRole role = mock(AccessPermissionsRole.class);
        doReturn("role").when(role).getName();
        user.addPermissionsRole(role);

        // acting
        Stream<AccessPermissionsRole> roles = user.roles();

        // check results
        assertThat(roles.toArray()).containsExactly(role);
        assertThat(user.getRoles()).isEqualTo("role");
    }

    @Test
    public void shouldGetFilters() {
        // preparing test data
        assertThat(user.filters().toArray()).isEmpty();
        PermissionsGroup filter = mock(PermissionsGroup.class);
        user.addPermissionsGroup(filter);

        // acting
        Stream<PermissionsGroup> filters = user.filters();

        // check results
        assertThat(filters.toArray()).containsExactly(filter);
    }

    @Test
    public void shouldBePermitted() {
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
        DefaultPermissionRulesGroup filter = spy(new DefaultPermissionRulesGroup());
        filter.addPermission(rule);
        user.addPermissionsGroup(filter);
        PermissionsGroup roleFilter = mock(PermissionsGroup.class);
        DefaultPermissionsRole role = spy(new DefaultPermissionsRole());
        role.addPermissionsGroup(roleFilter);
        user.addPermissionsRole(role);

        // acting
        boolean permitted = user.isPermitted(toCheck);

        // check the behavior
        verify(user).roles();
        verify(role).filters();
        verify(roleFilter).isPermitted(toCheck);
        verify(user).filters();
        verify(filter).rules();
        verify(filter).isPermitted(toCheck);
        verify(rule).isApplicableFor(toCheck);
        verify(rule).usedEventTypes();
        verify(rule, never()).usedCommandTypes();
        verify(rule).isPermitted();
        verify(filter, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        user.setName("John Dow");
        user.setLogin("lgn");
        user.setPassword("psw");
        user.setEmail("johndow@yahoo.com");
        doReturn("Testers").when(user).getRoles();
        // configure the message access rule
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setDescription("Filter for Servers");
        rule.setAcceptError(true);
        rule.setNeedResponse(true);
        rule.setType(AccessType.ALLOWED);
        rule.addEventType(MessageFamilyType.STOP);
        rule.addEventType(MessageFamilyType.START);
        rule.addEventType(MessageFamilyType.STATE);
        rule.addCommandType(MessageFamilyType.GET);
        rule.addCommandType(MessageFamilyType.SET);
        rule.setRuleUnitPath("{Server}");
        // adding rule to the group
        DefaultPermissionRulesGroup filter = spy(new DefaultPermissionRulesGroup());
        filter.addPermission(rule);
        filter.setDefaultType(AccessType.ALLOWED);
        user.addPermissionsGroup(filter);
        reset(filter);

        // acting
        Element xml = user.getXML();

        // check the behavior
        verify(user).getRootElementName();
        verify(user, atLeastOnce()).getEmail();
        verify(user, atLeastOnce()).getId();
        verify(user).filters();
        verify(user).getLogin();
        verify(user).getPassword();
        verify(user).getRoles();
        verify(user).getName();
        verify(filter).getXML();
        verify(filter).rules();
        verify(rule, atLeastOnce()).getDescription();
        verify(rule).getXML();
        verify(filter).defaultType();
        // check results
        assertThat(xml).isNotNull();
        assertThat(user.asString(xml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        Element xml = user.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(user.getName()).isEqualTo("Unknown");
        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getLogin()).isEqualTo("login");
        assertThat(user.getPassword()).isEqualTo("password");
        assertThat(user.roles().count()).isZero();
        assertThat(user.filters().count()).isZero();

        // acting
        user.setXML(xml);

        // check the behavior
        // check results
        assertThat(user.getName()).isEqualTo("John Dow");
        assertThat(user.getEmail()).isEqualTo("johndow@yahoo.com");
        assertThat(user.getLogin()).isEqualTo("lgn");
        assertThat(user.getPassword()).isEqualTo("psw");
        assertThat(user.getRolesGroup()).isEqualTo("Testers");
        assertThat(user.filters().count()).isEqualTo(1);
        AccessPermissions permissions = user.filters().toArray(PermissionsGroup[]::new)[0].rules().toArray(AccessPermissions[]::new)[0];
        assertThat(permissions.getRuleUnitPath()).isEqualTo("{Server}");
        assertThat(permissions.getDescription()).isEqualTo("Filter for Servers");
        assertThat(permissions.isNeedResponse()).isTrue();
        assertThat(permissions.isAcceptError()).isTrue();
        assertThat(permissions.isPermitted()).isTrue();
        assertThat(permissions.getType()).isSameAs(AccessType.ALLOWED);
        assertThat(permissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.STOP, MessageFamilyType.START, MessageFamilyType.STATE);
        assertThat(permissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.GET, MessageFamilyType.SET);
    }
}