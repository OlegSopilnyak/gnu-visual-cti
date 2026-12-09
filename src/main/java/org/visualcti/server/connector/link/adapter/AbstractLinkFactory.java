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
package org.visualcti.server.connector.link.adapter;

import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import org.jdom.Attribute;
import org.jdom.Element;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.exception.ServerUnitException;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.service.Service;
import org.visualcti.server.unit.RunnableUnitAdapter;

/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Link:Factory:Implementation: The builder of link instances and transport instances</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Link.Factory
 * @see Link
 * @see Transport
 * @see RunnableServerUnit
 */
@SuppressWarnings("unchecked")
public abstract class AbstractLinkFactory extends RunnableUnitAdapter implements Link.Factory {
    // the name of factory's xml-element attributes that should be ignored
    private static final List<String> ignoredAttributeNames = Arrays.asList(UNIT_TYPE_PACKAGE, UNIT_TYPE_CLASS);
    // requesting login 3 times before reject
    final static int MAX_ATTEMPTS = 3;
    // the name of the factory
    private String factoryName;
    protected String description;

    /**
     * <acessor>
     * To get the connectors security feature
     *
     * @return the connectors security feature instance or null if not assigned
     */
    @Override
    public ConnectorSecurityFeature getSecurity() {
        try {
            return UnitRegistry.lookup(ConnectorSecurityFeature.class);
        } catch (ServerUnitException e) {
            dispatchError(e, "Failed to lookup security feature");
            return null;
        }
    }

    @Override
    protected void settingUpBasePart(final Element xml) {
        // doing nothing with the xml-element keeping original XML
        // Here we don't use builder stuff of the server unit
        // just analyzing attributes and element's text as the description
        description = xml.getText().trim();
        final List<Attribute> factoryAttributes = xml.getAttributes();
        factoryAttributes.stream().filter(attribute -> !ignoredAttribute(attribute)).forEach(this::applyFor);
    }

    /**
     * <checker>
     * To check is attribute should be ignored
     *
     * @param attribute the attribute of the xml-element to check
     * @return true if attribute should be ignored
     */
    protected boolean ignoredAttribute(final Attribute attribute) {
        return attribute == null || ignoredAttributeNames.contains(attribute.getName());
    }

    /**
     * <mutator>
     * To apply attribute's value to the factory instance's field
     *
     * @param attribute the attribute of the xml-element to apply
     */
    protected void applyFor(final Attribute attribute) {
        if (Objects.equals(attribute.getName(), FACTORY_NAME_ATTRIBUTE)) {
            factoryName = attribute.getValue();
        }
    }

    /**
     * <creator>
     * To create a new transport instance or open it if any
     *
     * @return the new transport instance
     * @throws IOException if it cannot open transport by security reason for example
     * @see ConnectorSecurityFeature#loginUser(String, String)
     * @see ConnectorSecurityFeature#findUser(String)
     * @see Transport#authenticatedUser()
     */
    @Override
    public Transport openTransport() throws IOException {
        final Optional<AccessPermissionsUser> user = connectedUser();
        if (user.isPresent()) {
            return createTransport(message -> user.get().isPermitted(message));
        }
        return null;
    }

    /**
     * <builder>
     * To create the new transport instance with the messages checker
     *
     * @param messageAllowed predicate to check if the message is allowed
     * @return built transport instance
     * @throws IOException if the transport cannot be created
     */
    protected abstract Transport createTransport(Predicate<UnitMessage> messageAllowed) throws IOException;

    /**
     * <action>
     * To get the connected user for the transport
     *
     * @return connected user
     * @throws IOException if the user cannot be retrieved
     * @see #openTransport()
     * @see AccessPermissionsUser
     */
    protected Optional<AccessPermissionsUser> connectedUser() throws IOException {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            final Optional<String> userId = loggedInUserId();
            if (userId.isPresent()) {
                final Optional<AccessPermissionsUser> user = getSecurity().findUser(userId.get());
                if (user.isPresent()) {
                    return user;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * <action>
     * To get the print writer for the transport
     *
     * @return print writer
     */
    protected PrintWriter printer() {
        return new PrintWriter(System.out);
    }

    /**
     * <action>
     * To get the buffered reader for the transport
     *
     * @return buffered reader
     */
    protected BufferedReader reader() {
        return new BufferedReader(new InputStreamReader(System.in));
    }

    /**
     * <creator>
     * To create a new connector link instance and attach it to the factory
     *
     * @return the new connector link instance
     */
    @Override
    public Link openLink() {
        return null;
    }

    /**
     * <action>
     * To close the connector link instance and detach it from the factory
     *
     * @param link the connector link instance to close
     */
    @Override
    public void closeLink(Link link) {

    }

    /**
     * <accessor>
     * To get Type of unit as string (service, manager, subsystem, etc.)
     *
     * @return the value
     */
    @Override
    public String getType() {
        return Service.UNIT_TYPE;
    }

    /**
     * <accessor>
     * To get Name of the unit to show in UI
     *
     * @return the value
     */
    @Override
    public String getName() {
        return getFactoryName() + "Connector";
    }

    /**
     * <accessor>
     * To get Name of the factory in xml-configuration
     *
     * @return the value
     */
    protected String getFactoryName() {
        return factoryName;
    }

    /**
     * <accessor>
     * To get description of the unit
     *
     * @see #buildUnitRootElement()
     */
    @Override
    protected String getUnitDescription() {
        return description;
    }

    /// private methods
    // to make connection with remote client
    private Optional<String> loggedInUserId() throws IOException {
        //
        // getting user's login
        printer().print("Login: ");
        printer().flush();
        final String login = reader().readLine();
        if (isEmptyString.test(login)) {
            throw new EOFException();
        }
        //
        // getting user's password
        printer().print("Password: ");
        printer().flush();
        //
        // trying to log in the user
        return getSecurity().loginUser(login, reader().readLine());
    }

}
