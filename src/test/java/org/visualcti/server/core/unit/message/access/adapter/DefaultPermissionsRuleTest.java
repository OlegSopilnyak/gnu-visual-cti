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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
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
import org.visualcti.server.core.unit.message.access.AccessType;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class DefaultPermissionsRuleTest {
    String configurationXml =
            "<rule path=\"test.*\" type=\"allowed\" error=\"true\" event=\"set|get\" command=\"set|get\" response=\"true\">\n" +
                    "  <!--Permitted filter rule-->\n" +
                    "</rule>\n\n";
    DefaultPermissionsRule accessPermissions;

    @Before
    public void setUp() throws Exception {
        accessPermissions = spy(new DefaultPermissionsRule() {
        });
    }

    @Test
    public void shouldGetType() {
        // preparing test data
        assertThat(accessPermissions.getType()).isSameAs(AccessType.DENIED);
        accessPermissions.setType(AccessType.ALLOWED);

        // acting
        AccessType type = accessPermissions.getType();

        // check results
        assertThat(type).isSameAs(AccessType.ALLOWED);
    }

    @Test
    public void shouldGetRuleUnitPath() {
        // preparing test data
        assertThat(accessPermissions.getRuleUnitPath()).isEqualTo("none");
        accessPermissions.setRuleUnitPath("test");

        // acting
        String value = accessPermissions.getRuleUnitPath();

        // check results
        assertThat(value).isEqualTo("test");
    }

    @Test
    public void shouldGetDescription() {
        // preparing test data
        assertThat(accessPermissions.getDescription()).isEmpty();
        accessPermissions.setDescription("test");

        // acting
        String value = accessPermissions.getDescription();

        // check results
        assertThat(value).isEqualTo("test");
    }

    @Test
    public void shouldGetNeedResponse() {
        // preparing test data
        assertThat(accessPermissions.isNeedResponse()).isFalse();
        accessPermissions.setNeedResponse(true);

        // acting
        boolean value = accessPermissions.isNeedResponse();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetUsedCommandTypes() {
        // preparing test data

        // acting
        Object[] value = accessPermissions.usedCommandTypes().toArray();

        // check results
        assertThat(value).isEmpty();
    }

    @Test
    public void shouldAddCommandType() {
        // preparing test data
        assertThat(accessPermissions.usedCommandTypes().toArray()).isEmpty();

        // acting
        accessPermissions.addCommandType(MessageFamilyType.SET);

        // check results
        assertThat(accessPermissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.SET);
    }

    @Test
    public void shouldGetAcceptError() {
        // preparing test data
        assertThat(accessPermissions.isAcceptError()).isFalse();
        accessPermissions.setAcceptError(true);

        // acting
        boolean value = accessPermissions.isAcceptError();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetUsedMessageTypes() {
        // preparing test data

        // acting
        Object[] value = accessPermissions.usedEventTypes().toArray();

        // check results
        assertThat(value).isEmpty();
    }

    @Test
    public void shouldAddMessageType() {
        // preparing test data
        assertThat(accessPermissions.usedEventTypes().toArray()).isEmpty();

        // acting
        accessPermissions.addEventType(MessageFamilyType.SET);

        // check results
        assertThat(accessPermissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET);
    }

    @Test
    public void shouldSetType() {
        // preparing test data
        assertThat(accessPermissions.getType()).isSameAs(AccessType.DENIED);

        // acting
        accessPermissions.setType(AccessType.ALLOWED);

        // check results
        assertThat(accessPermissions.getType()).isSameAs(AccessType.ALLOWED);
    }

    @Test
    public void shouldBePermitted() {
        // preparing test data
        assertThat(accessPermissions.isPermitted()).isFalse();
        accessPermissions.setType(AccessType.ALLOWED);

        // acting
        boolean value = accessPermissions.isPermitted();

        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBeApplicableFor_Message() {
        // preparing test data
        String unitPath = "test.*";
        UnitMessage toCheck = mock(UnitMessage.class);
        doReturn("testUnitPath").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        accessPermissions.setRuleUnitPath(unitPath);
        accessPermissions.addEventType(MessageFamilyType.SET);

        // acting
        boolean value = accessPermissions.isApplicableFor(toCheck);

        // check the behavior
        verify(accessPermissions).getRuleUnitPath();
        verify(accessPermissions).usedEventTypes();
        verify(toCheck).getUnitPath();
        verify(toCheck).getFamilyType();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldBeApplicableFor_CommandRequest() {
        // preparing test data
        String unitPath = "test.*";
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doReturn("test").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        accessPermissions.setRuleUnitPath(unitPath);
        accessPermissions.addCommandType(MessageFamilyType.SET);

        // acting
        boolean value = accessPermissions.isApplicableFor(toCheck);

        // check the behavior
        verify(accessPermissions).getRuleUnitPath();
        verify(accessPermissions).usedCommandTypes();
        verify(toCheck).getUnitPath();
        verify(toCheck).getFamilyType();
        // check results
        assertThat(value).isTrue();
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        String unitPath = "test.*";
        accessPermissions.setAcceptError(true);
        accessPermissions.setNeedResponse(true);
        accessPermissions.setType(AccessType.ALLOWED);
        accessPermissions.setRuleUnitPath(unitPath);
        accessPermissions.addEventType(MessageFamilyType.SET);
        accessPermissions.addEventType(MessageFamilyType.GET);
        accessPermissions.addCommandType(MessageFamilyType.SET);
        accessPermissions.addCommandType(MessageFamilyType.GET);

        // acting
        Element xml = accessPermissions.getXML();

        // check the behavior
        // check results
        assertThat(xml).isNotNull();
        assertThat(accessPermissions.asString(xml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        String unitPath = "test.*";
        assertThat(accessPermissions.isAcceptError()).isFalse();
        assertThat(accessPermissions.isNeedResponse()).isFalse();
        assertThat(accessPermissions.getType()).isEqualTo(AccessType.DENIED);
        assertThat(accessPermissions.getRuleUnitPath()).isEqualTo("none");
        assertThat(accessPermissions.usedCommandTypes().toArray()).isEmpty();
        assertThat(accessPermissions.usedEventTypes().toArray()).isEmpty();
        Element xml = accessPermissions.load(new ByteArrayInputStream(configurationXml.getBytes()));

        // acting
        accessPermissions.setXML(xml);

        // check the behavior
        // check results
        assertThat(accessPermissions.isAcceptError()).isTrue();
        assertThat(accessPermissions.isNeedResponse()).isTrue();
        assertThat(accessPermissions.getType()).isEqualTo(AccessType.ALLOWED);
        assertThat(accessPermissions.getRuleUnitPath()).isEqualTo(unitPath);
        assertThat(accessPermissions.usedCommandTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
        assertThat(accessPermissions.usedEventTypes().toArray()).containsExactly(MessageFamilyType.SET, MessageFamilyType.GET);
    }
}
