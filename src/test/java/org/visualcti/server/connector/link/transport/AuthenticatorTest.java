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
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

public class AuthenticatorTest {
    Authenticator authenticator;
    ConnectorSecurityFeature feature;
    AccessPermissionsUser access;

    @Before
    public void setUp() throws Exception {
        authenticator = spy(new TestAuthenticator());
        feature = mock(ConnectorSecurityFeature.class);
        access = mock(AccessPermissionsUser.class);
    }

    @Test
    public void shouldBeAuthenticated() {
        // preparing test data
        doReturn(true).when(authenticator).authenticated();

        // acting
        boolean result = authenticator.authenticated();

        // check the behavior
        // check results
        assertThat(result).isTrue();
    }

    @Test
    public void shouldNotBeAuthenticated() {
        // preparing test data

        // acting
        boolean result = authenticator.authenticated();

        // check the behavior
        // check results
        assertThat(result).isFalse();
    }

    @Test
    public void shouldGetMaximumAuthenticationAttemptsByDefault() {
        // preparing test data

        // acting
        int result = authenticator.maxAuthenticationAttempts();

        // check the behavior
        // check results
        assertThat(result).isEqualTo(3);
    }

    @Test
    public void shouldGetMaximumAuthenticationAttempts_5_times() {
        // preparing test data
        int attemptsCount = 5;
        doReturn(attemptsCount).when(authenticator).maxAuthenticationAttempts();

        // acting
        int result = authenticator.maxAuthenticationAttempts();

        // check the behavior
        // check results
        assertThat(result).isEqualTo(attemptsCount);
    }

    @Test
    public void shouldBeStarted() {
        // preparing test data
        doReturn(true).when(authenticator).isStarted();

        // acting
        boolean result = authenticator.isStarted();

        // check the behavior
        // check results
        assertThat(result).isTrue();
    }

    @Test
    public void shouldNotBeStarted() {
        // preparing test data

        // acting
        boolean result = authenticator.isStarted();

        // check the behavior
        // check results
        assertThat(result).isFalse();
    }

    @Test
    public void shouldAuthenticateConnectedClient() throws IOException {
        // preparing test data
        String username = "user-name";
        String password = "password";
        String userId = "user-id";
        when(authenticator.fromConnectedClient()).thenReturn(username).thenReturn(password);
        doReturn(Optional.of(userId)).when(feature).loginUser(username, password);
        doReturn(Optional.of(access)).when(feature).findUser(userId);

        // acting
        Optional<AccessPermissionsUser> result = authenticator.authenticate(feature);

        // check the behavior
        verify(authenticator).isStarted();
        verify(authenticator).authenticated(false);
        verify(authenticator).maxAuthenticationAttempts();
        verify(authenticator).userAuthenticationAttempt(feature);
        verify(feature).loginUser(username, password);
        verify(feature).findUser(userId);
        verify(authenticator).authenticated(true);
        // check results
        assertThat(result).isPresent().contains(access);
    }

    @Test
    public void shouldDoNotAuthenticateConnectedClient_TransportIsStarted() {
        // preparing test data
        doReturn(true).when(authenticator).isStarted();

        // acting
        Optional<AccessPermissionsUser> result = authenticator.authenticate(feature);

        // check the behavior
        verify(authenticator).isStarted();
        verify(authenticator, never()).authenticated(anyBoolean());
        // check results
        assertThat(result).isEmpty();
    }

    @Test
    public void shouldDoNotAuthenticateConnectedClient_WrongAuthorizationAttempt() throws IOException {
        // preparing test data
        int maxAttempts = 10;
        String credentialsValue = "test";
        doReturn(maxAttempts).when(authenticator).maxAuthenticationAttempts();
        doReturn(credentialsValue).when(authenticator).fromConnectedClient();

        // acting
        Optional<AccessPermissionsUser> result = authenticator.authenticate(feature);

        // check the behavior
        verify(authenticator).isStarted();
        verify(authenticator).authenticated(false);
        verify(authenticator).maxAuthenticationAttempts();
        verify(authenticator, times(maxAttempts)).userAuthenticationAttempt(feature);
        verify(authenticator, times(maxAttempts)).receivingClientAnswerTo("Login: ");
        verify(authenticator, times(maxAttempts)).receivingClientAnswerTo("Password: ");
        verify(feature, times(maxAttempts)).loginUser(credentialsValue, credentialsValue);
        verify(authenticator, times(maxAttempts)).toConnectedClient("Rejected");
        verify(authenticator, never()).authenticated(true);
        // check results
        assertThat(result).isEmpty();
    }

    @Test
    public void shouldDoNotAuthenticateConnectedClient_BrokenConnection() throws IOException {
        // preparing test data
        int maxAttempts = 10;
        doReturn(maxAttempts).when(authenticator).maxAuthenticationAttempts();
        doThrow(IOException.class).when(authenticator).userAuthenticationAttempt(feature);

        // acting
        Optional<AccessPermissionsUser> result = authenticator.authenticate(feature);

        // check the behavior
        verify(authenticator).isStarted();
        verify(authenticator).authenticated(false);
        verify(authenticator).maxAuthenticationAttempts();
        verify(authenticator).userAuthenticationAttempt(feature);
        verify(authenticator, never()).receivingClientAnswerTo(anyString());
        verify(authenticator).connectionIsBroken();
        verify(authenticator, never()).authenticated(true);
        // check results
        assertThat(result).isEmpty();
    }

    @Test
    public void shouldDoUserAuthorizationAttempt_Accepted() throws IOException {
        // preparing test data
        String username = "user-name";
        String password = "password";
        String userId = "user-id";
        when(authenticator.fromConnectedClient()).thenReturn(username).thenReturn(password);
        doReturn(Optional.of(userId)).when(feature).loginUser(username, password);
        doReturn(Optional.of(access)).when(feature).findUser(userId);

        // acting
        Optional<AccessPermissionsUser> result = authenticator.userAuthenticationAttempt(feature);

        // check the behavior
        verify(authenticator).receivingClientAnswerTo("Login: ");
        verify(authenticator).toConnectedClient("Login: ");
        verify(authenticator).receivingClientAnswerTo("Password: ");
        verify(authenticator).toConnectedClient("Password: ");
        verify(authenticator, times(2)).fromConnectedClient();
        verify(feature).loginUser(username, password);
        verify(feature).findUser(userId);
        verify(authenticator).toConnectedClient("Accepted");
        // check results
        assertThat(result).isPresent().contains(access);
    }

    @Test
    public void shouldDoUserAuthorizationAttempt_Rejected() throws IOException {
        // preparing test data
        String username = "user-name";
        String password = "password";
        when(authenticator.fromConnectedClient()).thenReturn(username).thenReturn(password);

        // acting
        Optional<AccessPermissionsUser> result = authenticator.userAuthenticationAttempt(feature);

        // check the behavior
        verify(authenticator).receivingClientAnswerTo("Login: ");
        verify(authenticator).toConnectedClient("Login: ");
        verify(authenticator).receivingClientAnswerTo("Password: ");
        verify(authenticator).toConnectedClient("Password: ");
        verify(authenticator, times(2)).fromConnectedClient();
        verify(feature).loginUser(username, password);
        verify(authenticator).toConnectedClient("Rejected");
        // check results
        assertThat(result).isEmpty();
    }

    @Test
    public void shouldDoNotUserAuthorizationAttempt_BrokenConnection() throws IOException {
        // preparing test data
        doThrow(IOException.class).when(authenticator).toConnectedClient(anyString());

        // acting
        Exception error = assertThrows(Exception.class, () -> authenticator.userAuthenticationAttempt(feature));

        // check the behavior
        verify(authenticator).receivingClientAnswerTo("Login: ");
        verify(authenticator).toConnectedClient("Login: ");
        verify(authenticator, never()).fromConnectedClient();
        verify(authenticator, never()).receivingClientAnswerTo("Password: ");
        verify(feature, never()).loginUser(anyString(), anyString());
        // check results
        assertThat(error).isInstanceOf(IOException.class);
    }

    @Test
    public void shouldReceiveClientAnswerTo() throws IOException {
        // preparing test data
        String prompt = " = prompt = ";
        String answer = " = answer = ";
        doReturn(answer).when(authenticator).fromConnectedClient();

        // acting
        String result = authenticator.receivingClientAnswerTo(prompt);

        // check the behavior
        verify(authenticator).toConnectedClient(prompt);
        verify(authenticator).fromConnectedClient();
        // check results
        assertThat(result).isEqualTo(answer);
    }

    @Test
    public void shouldNotReceiveClientAnswerTo_BrokenConnection() throws IOException {
        // preparing test data
        String prompt = " = prompt = ";
        doThrow(IOException.class).when(authenticator).toConnectedClient(anyString());

        // acting
        Exception error = assertThrows(Exception.class, () -> authenticator.receivingClientAnswerTo(prompt));

        // check the behavior
        verify(authenticator).toConnectedClient(prompt);
        verify(authenticator, never()).fromConnectedClient();
        // check results
        assertThat(error).isInstanceOf(IOException.class);
    }

    private static class TestAuthenticator implements Authenticator {
        @Override
        public boolean authenticated() {
            return false;
        }

        @Override
        public void authenticated(boolean flag) {
        }

        @Override
        public void toConnectedClient(String message) {
        }

        @Override
        public String fromConnectedClient() {
            return "";
        }
    }
}