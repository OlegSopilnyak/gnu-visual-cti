package org.visualcti.server.core.unit.message.access.group.adapter;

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
import org.visualcti.server.core.unit.message.access.PermissionsGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionRulesGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionsRule;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;

public class DefaultPermissionsRoleTest {
    String configurationXml = "<group name=\"Testers\">\n" +
            "  Users group, which has permissions to control the whole server\n" +
            "  <filter default=\"allowed\">\n" +
            "    <!--test rule-->\n" +
            "    <rule path=\"test.*\" type=\"allowed\" error=\"true\" event=\"set|get\" command=\"start|stop\" response=\"true\">\n" +
            "      <!--Permitted filter rule-->\n" +
            "    </rule>\n" +
            "  </filter>\n" +
            "</group>\n\n";
    DefaultPermissionsRole role;

    @Before
    public void setUp() throws Exception {
        role = spy(new DefaultPermissionsRole());
    }

    @Test
    public void shouldGetName() {
        // preparing test data
        String roleName = "role-name";
        assertThat(role.getName()).isEqualTo("Unknown");
        role.setName(roleName);

        // acting
        String name = role.getName();

        // check results
        assertThat(name).isEqualTo(roleName);
    }

    @Test
    public void shouldGetDescription() {
        // preparing test data
        String roleDescription = "access-role-description";
        assertThat(role.getDescription()).isEmpty();
        role.setDescription(roleDescription);

        // acting
        String description = role.getDescription();

        // check results
        assertThat(description).isEqualTo(roleDescription);
    }

    @Test
    public void shouldGetFilters() {
        // preparing test data
        DefaultPermissionRulesGroup filter = spy(new DefaultPermissionRulesGroup());
        role.addPermissionsGroup(filter);

        // acting
        Stream<PermissionsGroup> filters = role.filters();

        // check results
        assertThat(filters.toArray()).containsExactly(filter);
    }

    @Test
    public void shouldBePermitted() {
        // preparing test data
        String messageUnitPath = "test/UnitPath";
        String ruleUnitPath = "test";
        MessageFamilyType messageAction = MessageFamilyType.SET;
        // preparing message to test
        UnitActionEvent toCheck = mock(UnitActionEvent.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn(messageUnitPath).when(toCheck).getUnitPath();
        doReturn(messageAction).when(toCheck).getFamilyType();
        // configure the message access rule
        DefaultPermissionsRule rule = spy(new DefaultPermissionsRule());
        rule.setRuleUnitPath(ruleUnitPath);
        rule.addEventType(messageAction);
        rule.setType(AccessRuleType.ALLOWED);
        DefaultPermissionRulesGroup filter = spy(new DefaultPermissionRulesGroup());
        filter.addPermission(rule);
        role.addPermissionsGroup(filter);

        // acting
        boolean permitted = role.isPermitted(toCheck);

        // check the behavior
        verify(role).filters();
        verify(filter).rules();
        verify(rule).isObeyingFor(toCheck);
        verify(rule).isPermitted(toCheck);
        verify(rule).usedEventTypes();
        verify(rule, never()).usedCommandTypes();
        verify(rule).isAllowed();
        verify(filter, never()).defaultPermission();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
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
        DefaultPermissionRulesGroup filter = spy(new DefaultPermissionRulesGroup());
        filter.addPermission(rule);
        filter.setDefaultType(AccessRuleType.ALLOWED);
        role.addPermissionsGroup(filter);
        role.setName("Testers");
        role.setDescription("Users group, which has permissions to control the whole server");
        reset(filter);

        // acting
        Element xml = role.getXML();

        // check the behavior
        verify(role).getRootElementName();
        verify(role, atLeastOnce()).getDescription();
        verify(filter).getXML();
        verify(filter).rules();
        verify(rule, atLeastOnce()).getDescription();
        verify(rule).getXML();
        verify(filter).defaultType();
        // check results
        assertThat(xml).isNotNull();
        assertThat(role.asString(xml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        Element xml = role.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(role.getName()).isEqualTo("Unknown");
        assertThat(role.getDescription()).isEmpty();
        assertThat(role.filters().count()).isZero();
        // configure the message access rule
        String ruleUnitPath = "test.*";

        // acting
        role.setXML(xml);

        // check the behavior
        // check results
        assertThat(role.getName()).isEqualTo("Testers");
        assertThat(role.getDescription()).isEqualTo("Users group, which has permissions to control the whole server");
        assertThat(role.filters().count()).isEqualTo(1);
        AccessPermissionsRule permissions = role.filters().toArray(PermissionsGroup[]::new)[0].rules().toArray(AccessPermissionsRule[]::new)[0];
        assertThat(permissions.getRuleUnitPath()).isEqualTo(ruleUnitPath);
        assertThat(permissions.getDescription()).isEqualTo("test rule");
        assertThat(permissions.isNeedResponse()).isTrue();
        assertThat(permissions.isAcceptError()).isTrue();
        assertThat(permissions.isAllowed()).isTrue();
        assertThat(permissions.getType()).isSameAs(AccessRuleType.ALLOWED);
        assertThat(permissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
        assertThat(permissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.START, MessageFamilyType.STOP);
    }
}