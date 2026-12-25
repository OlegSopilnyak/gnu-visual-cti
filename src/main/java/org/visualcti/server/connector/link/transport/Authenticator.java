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

import static org.visualcti.server.core.unit.ServerUnit.isEmptyString;

import java.io.EOFException;
import java.io.IOException;
import java.util.Optional;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

/**
 * <transport>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport:Authenticator: The authenticator transport's of connected client
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Transport
 * @see RunnableServerUnit
 */
public interface Authenticator {
    // requesting login 3 times before reject
    int MAX_ATTEMPTS = 3;
    // login's prompts
    String LOGIN_PROMPT = "Login: ";
    String PASSWORD_PROMPT = "Password: ";
    // authentication's results by the authenticator giving to the connected client
    String CREDENTIALS_REJECTED = "Rejected";
    String CREDENTIALS_ACCEPTED = "Accepted";

    /**
     * <accessor>
     * To get connected client authentication result
     *
     * @return true if connected client authenticated successfully
     * see #authenticated(boolean)
     */
    boolean authenticated();

    /**
     * <mutator>
     * To set connected client authentication result
     *
     * @param flag true if connected client authenticated successfully
     * @see #authenticated()
     * @see #authenticate(ConnectorSecurityFeature)
     */
    void authenticated(boolean flag);

    /**
     * <accessor>
     * To get maximum number of authentication attempts
     *
     * @return maximum number of authentication attempts
     */
    default int maxAuthenticationAttempts() {
        return MAX_ATTEMPTS;
    }

    /**
     * <accessor>
     * To check is the Transport working (in service) at the moment
     *
     * @return true if the Transport is started
     * @see Transport#isStarted()
     * @see #authenticate(ConnectorSecurityFeature)
     */
    boolean isStarted();

    /**
     * <action>
     * To authenticate connected user for the messages transport using security feature
     *
     * @param feature connector security feature instance
     * @return authenticated user's permissions or empty
     * @throws IOException if something went wrong during authorization attempt
     * @see ConnectorSecurityFeature
     * @see Optional
     * @see AccessPermissionsUser
     * @see #authenticated(boolean)
     * @see #maxAuthenticationAttempts()
     * @see #userAuthorizationAttempt(ConnectorSecurityFeature)
     * @see ConnectorSecurityFeature#findUser(String)
     */
    default Optional<AccessPermissionsUser> authenticate(ConnectorSecurityFeature feature) throws IOException {
        if (isStarted()) {
            // the transport (authenticator's owner) is started already
            return Optional.empty();
        }
        // clearing the user is authenticated flag (transport cannot start)
        authenticated(false);
        //
        // doing login attempts
        final int maxAttempts = maxAuthenticationAttempts();
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            // the connected client's authentication attempt
            final Optional<String> userId = userAuthorizationAttempt(feature);
            // checking the authentication attempt's result
            if (userId.isPresent()) {
                // remote client is authenticated well
                // getting the authenticated user access permissions of messages by user-id
                final Optional<AccessPermissionsUser> user = feature.findUser(userId.get());
                // analyzing taken user's access permissions of messages
                if (user.isPresent()) {
                    // setting up the user is authenticated flag (transport can start now)
                    authenticated(true);
                    // client is authenticated successfully
                    return user;
                }
            }
        }
        // nothing to give back
        return Optional.empty();
    }

    /**
     * <action>
     * Try to authenticate connected client
     *
     * @param security security feature
     * @return authenticated user-id or empty if the attempt is failed
     * @throws IOException if something went wrong with connection or there was empty username provided by the client
     * @see #authenticate(ConnectorSecurityFeature)
     * @see Optional
     * @see ConnectorSecurityFeature
     * @see #receivingClientAnswerTo(String)
     * @see ConnectorSecurityFeature#loginUser(String, String)
     * @see #toConnectedClient(String)
     */
    default Optional<String> userAuthorizationAttempt(ConnectorSecurityFeature security) throws IOException {
        //
        // getting connected client's username
        final String username = receivingClientAnswerTo(LOGIN_PROMPT);
        //
        // checking the username's value
        if (isEmptyString.test(username)) {
            throw new EOFException("Empty username provided by the client.");
        }
        //
        // getting connected client's password
        final String password = receivingClientAnswerTo(PASSWORD_PROMPT);
        //
        // trying to log in the connected client as authorized user
        final Optional<String> permittedUserId = security.loginUser(username, password);
        // sending the result of authorization attempt
        toConnectedClient(permittedUserId.isPresent() ? CREDENTIALS_ACCEPTED : CREDENTIALS_REJECTED);
        // provides security client's authorization result
        return permittedUserId;
    }

    /**
     * <action>
     * Sending the string message to the connected client
     *
     * @param message string message to send
     * @throws IOException if something went wrong with the connected client's connection
     */
    void toConnectedClient(String message) throws IOException;

    /**
     * <action>
     * Receiving the answer as text from the connected client
     *
     * @return the answer as text received from the connected client
     * @throws IOException if something went wrong with the connected client's connection
     */
    String fromConnectedClient() throws IOException;

    /**
     * <action>
     * Receiving the answer from the connected client to the prompt
     *
     * @param prompt the prompt the answer is expected from the connected client
     * @return the answer as text received from the connected client
     * @throws IOException if something went wrong with the connected client's connection
     * @see #toConnectedClient(String)
     * @see #fromConnectedClient()
     */
    default String receivingClientAnswerTo(final String prompt) throws IOException {
        // sending the prompt to the connected client
        toConnectedClient(prompt);
        // receiving the answer from the connected client
        return fromConnectedClient();
    }
}
