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
package org.visualcti.core.feature.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.ConfigurationParameter;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.access.group.adapter.DefaultAccessUser;
import org.visualcti.server.core.unit.message.access.group.adapter.DefaultPermissionsRole;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class AbstractConsoleSecurityFeatureTest {
    AbstractConnectorSecurityFeature security;

    @Before
    public void setUp() throws Exception {
        security = spy(new AbstractConnectorSecurityFeature() {
            @Override
            public String getRootElementName() {
                return "SecurityDatabase";
            }

            @Override
            protected DefaultPermissionsRole createUserRole(Object xml) throws IOException, DataConversionException {
                return spy(super.createUserRole(xml));
            }

            @Override
            protected DefaultAccessUser createUser(Object xml) throws IOException, DataConversionException {
                return spy(super.createUser(xml));
            }
        });
    }

    @Test
    public void shouldApplyUnitParameter() {
        // preparing test data
        String newUrl = "file:./conf/security-database.xml";
        assertThat(security.configurationUrl).isEqualTo("file:./conf/ServerSecurity.xml");
        ConfigurationParameter unitParameter = ConfigurationParameter.of("url", newUrl);

        // acting
        security.applyUnitParameter(unitParameter);

        // check results
        assertThat(security.configurationUrl).isEqualTo(newUrl);
    }

    @Test
    public void shouldLoadSecurityDatabase() throws IOException {
        // preparing test data

        // acting
        security.loadSecurityDatabase();

        // check the behavior
        verify(security).load(any(InputStream.class));
        // check results
        Optional<String> userId = security.loginUser("adm", "adm");
        assertThat(userId).isPresent();
        assertThat(userId.get()).isNotEmpty();
        assertThat(security.findUser(userId.get())).isPresent();
    }

    @Test
    public void shouldSaveSecurityDatabase() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        String originalContent = contentOf(security.configurationFilePath());
        File config = File.createTempFile("security", ".xml");
        config.deleteOnExit();
        security.setConfigurationUrl(config.toURI().toString());
        reset(security);

        // acting
        security.saveSecurityDatabase();

        // check the behavior
        verify(security).prepareSecurityDatabase();
        verify(security).store(any(Element.class), any(OutputStream.class), eq(false));
        // check results
        assertThat(contentOf(config.toPath())).isEqualTo(originalContent);
        assertThat(config.delete()).isTrue();
    }

    @Test
    public void shouldLoginUser() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();


        // acting
        Optional<String> result = security.loginUser("adm", "adm");

        // check results
        assertThat(result).isPresent();
        assertThat(result.get()).isNotEmpty();
    }

    @Test
    public void shouldNotLoginUser_WrongCredentials() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();

        // acting
        Optional<String> result = security.loginUser("adm", "adm-password");

        // check results
        assertThat(result).isEmpty();
    }

    @Test
    public void shouldFindUser() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();
        String userId = result.get();

        // acting
        Optional<AccessPermissionsUser> found = security.findUser(userId);

        // check results
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(userId);
    }

    @Test
    public void shouldNotFindUser_WrongCredentials() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();

        // acting
        Optional<AccessPermissionsUser> found = security.findUser("userId");

        // check results
        assertThat(found).isEmpty();
    }

    @Test
    public void shouldGetName() {
        // preparing test data

        // acting
        String name = security.getName();

        // check the behavior
        // check results
        assertThat(name).isEqualTo("Server's Connectors Security");
    }

    @Test
    public void shouldBePermitted_CommandRequest_ForUserFilterRule() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        // prepare the message to check (command request)
        MessageFamilyType messageType = MessageFamilyType.SET;
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn("{Server}").when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        // logging in the user
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();
        // getting user-id
        String userId = result.get();
        Optional<AccessPermissionsUser> found = security.findUser(userId);
        assertThat(found).isPresent();
        AccessPermissionsUser user = found.get();
        reset(security);

        // acting
        boolean permitted = security.isPermitted(toCheck, userId);

        // check the behavior
        verify(toCheck, atLeastOnce()).getUnitPath();
        verify(security).findUser(userId);
        verify(user).filters();
        verify(user, never()).roles();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldBePermitted_CommandRequest_ForUserRoleFilterRule() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        // prepare the message to check (command request)
        MessageFamilyType messageType = MessageFamilyType.START;
        ServerCommandRequest toCheck = mock(ServerCommandRequest.class);
        doCallRealMethod().when(toCheck).getMessageType();
        doReturn("{Server}").when(toCheck).getUnitPath();
        doReturn(messageType).when(toCheck).getFamilyType();
        // logging in the user
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();
        // getting user-id
        String userId = result.get();
        Optional<AccessPermissionsUser> found = security.findUser(userId);
        assertThat(found).isPresent();
        AccessPermissionsUser user = found.get();
        reset(security);

        // acting
        boolean permitted = security.isPermitted(toCheck, userId);

        // check the behavior
        verify(toCheck, atLeastOnce()).getUnitPath();
        verify(security).findUser(userId);
        verify(user).filters();
        verify(user).roles();
        // check results
        assertThat(permitted).isTrue();
    }

    @Test
    public void shouldNotBePermitted_WrongMessageUnitPath() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        UnitMessage toCheck = mock(UnitMessage.class);
        doReturn("/Security").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.SET).when(toCheck).getFamilyType();
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();
        String userId = result.get();

        // acting
        boolean permitted = security.isPermitted(toCheck, userId);

        // check the behavior
        verify(toCheck, atLeastOnce()).getUnitPath();
        verify(security, never()).findUser(anyString());
        // check results
        assertThat(permitted).isFalse();
    }

    @Test
    public void shouldNotBePermitted_WrongMessageType() throws IOException {
        // preparing test data
        security.loadSecurityDatabase();
        UnitMessage toCheck = mock(UnitMessage.class);
        doReturn("{Server}").when(toCheck).getUnitPath();
        doReturn(MessageFamilyType.ERROR).when(toCheck).getFamilyType();
        Optional<String> result = security.loginUser("adm", "adm");
        assertThat(result).isPresent();
        String userId = result.get();
        Optional<AccessPermissionsUser> found = security.findUser(userId);
        assertThat(found).isPresent();
        AccessPermissionsUser user = found.get();
        reset(security);

        // acting
        boolean permitted = security.isPermitted(toCheck, userId);

        // check the behavior
        verify(toCheck, atLeastOnce()).getUnitPath();
        verify(security).findUser(userId);
        verify(user).filters();
        verify(user).roles();
        // check results
        assertThat(permitted).isFalse();
    }

    @Test
    public void shouldStartFeature() throws IOException {
        // preparing test data
        assertThat(security.loginUser("adm", "adm")).isEmpty();
        assertThat(security.isStarted()).isFalse();

        // acting
        security.Start();

        // check the behavior
        verify(security).startUnitRunnable();
        verify(security).loadSecurityDatabase();
        // check results
        assertThat(security.isStarted()).isTrue();
        assertThat(security.loginUser("adm", "adm")).isPresent();
    }

    @Test
    public void shouldStopFeature() throws IOException {
        // preparing test data
        security.Start();
        assertThat(security.isStarted()).isTrue();
        assertThat(security.isStopped()).isFalse();
        assertThat(security.loginUser("adm", "adm")).isPresent();
        reset(security);

        // acting
        security.Stop();

        // check the behavior
        verify(security).stopUnitRunnable();
        // check results
        assertThat(security.isStarted()).isFalse();
        assertThat(security.isStopped()).isTrue();
        assertThat(security.loginUser("adm", "adm")).isEmpty();
    }

    // private methods
    private String contentOf(Path path) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader in = Files.newBufferedReader(path)) {
            while (in.ready()) {
                content.append(in.readLine()).append(System.lineSeparator());
            }
        }
        try (InputStream in = new ByteArrayInputStream(content.toString().getBytes())) {
            return security.asString(security.load(in));
        }
    }

}