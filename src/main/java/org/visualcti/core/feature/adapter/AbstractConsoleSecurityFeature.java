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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.visualcti.core.ConfigurationParameter;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.ConsoleSecurityFeature;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.AccessPermissionsRule;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsRole;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;
import org.visualcti.server.core.unit.message.access.group.adapter.DefaultAccessUser;
import org.visualcti.server.core.unit.message.access.group.adapter.DefaultPermissionsRole;
import org.visualcti.server.unit.RunnableUnitAdapter;
import org.visualcti.server.unit.ServerUnitAdapter;

/**
 * <security>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementaion: The security for server console's connection feature</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 */
public class AbstractConsoleSecurityFeature extends RunnableUnitAdapter implements ConsoleSecurityFeature {
    public static final String DATABASE_XML_ROOT_NAME = "SecurityDatabase";
    public static final String SERVER_CONSOLE_SECURITY_NAME = "Server Console's Security";
    // the name of the configuration parameter that contains the URL to the security configuration file
    protected static final String CONFIGURATION_URL_PARAMETER_NAME = "url";
    protected static final String CONFIGURATION_URL_DEFAULT = "file:./conf/ServerSecurity.xml";
    // the url of the security configuration file
    protected String configurationUrl = CONFIGURATION_URL_DEFAULT;
    // the list of loaded roles
    private final List<AccessPermissionsRole> roles = new ArrayList<>();
    private final Map<String, AccessPermissionsRole> rolesMap = new HashMap<>();
    // the list of loaded users
    private final List<AccessPermissionsUser> users = new ArrayList<>();
    private final Map<String, AccessPermissionsUser> usersMap = new HashMap<>();
    // the list of loaded allowed unit paths
    private final List<String> allowedUnitPaths = new ArrayList<>();

    /**
     * <converter>
     * <applier>
     * To apply configuration parameter of the server unit
     *
     * @param unitParameter the unit configuration parameter to apply
     * @see ConfigurationParameter
     * @see ServerUnitAdapter#processParameter(ConfigurationParameter)
     */
    @Override
    protected void applyUnitParameter(final ConfigurationParameter unitParameter) {
        switch (unitParameter.getName()) {
            case CONFIGURATION_URL_PARAMETER_NAME:
                // the configuration parameter of the security-configurations-file URL
                configurationUrl = unitParameter.getValue();
                break;
            default:
                // doing noting here
                break;
        }
        // cleaning cached unit xml-configuration for enumerated parameter names
        this.unitConfiguration = null;
    }

    /**
     * <action>
     * To start the internal runnable parts of the unit<BR/>
     * Loading feature's parts from the configuration file
     *
     * @throws IOException if something went wrong during security configuration loading
     * @see #Start()
     * @see #loadSecurityDatabase()
     */
    @Override
    public void startUnitRunnable() throws IOException {
        cleanLoadedParts();
        loadSecurityDatabase();
    }

    /**
     * <action>
     * To stop the internal runnable parts of the unit
     *
     * @throws IOException if something went wrong during memory cleaning
     * @see #Stop()
     */
    @Override
    public void stopUnitRunnable() throws IOException {
        cleanLoadedParts();
    }

    public void setConfigurationUrl(final String configurationUrl) {
        this.configurationUrl = configurationUrl;
    }

    protected Path configurationFilePath() throws IOException {
        try {
            return new File(new URL(configurationUrl).getFile()).toPath();
        } catch (MalformedURLException e) {
            throw new IOException("Cannot make file's path for: " + configurationUrl, e);
        }
    }

    /**
     * <action>
     * To load security database<BR/>
     * Loading to memory security database; the service do it during the activation of one.<BR/>
     * Without it another functions won't work
     *
     * @throws IOException if it couldn't load security database to the memory
     */
    @Override
    public void loadSecurityDatabase() throws IOException {
        try (final InputStream input = Files.newInputStream(configurationFilePath())) {
            final Element securityDatabase = load(input);
            loadRolesPart(securityDatabase);
            loadUsersPart(securityDatabase);
            loadPathsPart(securityDatabase);
        } catch (DataConversionException e) {
            throw new IOException("Failed to load security configuration", e);
        }
    }

    /**
     * <action>
     * To store from the memory security database<BR/>
     *
     * @throws IOException if it couldn't store security database from the memory
     */
    @Override
    public void saveSecurityDatabase() throws IOException {
        try (final OutputStream outputStream = Files.newOutputStream(configurationFilePath())) {
            store(prepareSecurityDatabase(), outputStream, false);
        }
    }

    /**
     * <converter>
     * To prepare the security database's content as an XML element
     *
     * @see Element
     * @see #DATABASE_XML_ROOT_NAME
     * @see #saveSecurityDatabase()
     * @see AccessPermissionsRole#getXML()
     * @see AccessPermissionsUser#getXML()
     */
    protected Element prepareSecurityDatabase() {
        final Element rootElement = new Element(DATABASE_XML_ROOT_NAME);
        roles.forEach(role -> rootElement.addContent((Element) role.getXML().clone()));
        users.forEach(user -> rootElement.addContent((Element) user.getXML().clone()));
        allowedUnitPaths.forEach(path -> rootElement.addContent(new Element(ALLOWED_UNIT_PATH_ELEMENT_NAME)
                        .setAttribute(AccessPermissionsRule.RULE_PATH_ATTRIBUTE_NAME, path)
                )
        );
        return rootElement;
    }
//    /**
//     * <converter>
//     * To build parameters of the root XML element of the unit (for unit building)
//     *
//     * @return built the root unit's XML element
//     * @see #getXML()
//     */
//    @Override
//    protected Element buildUnitRootElement() {
//        return new Element(getRootElementName());
//    }
//
//    /**
//     * <converter>
//     * To represent base parameters of unit as an XML element
//     *
//     * @param rootElement the unit configuration root xml-element
//     * @see Element
//     * @see #getXML()
//     */
//    @Override
//    protected void prepareBaseUnitXML(final Element rootElement) {
//        roles.forEach(role -> rootElement.addContent((Element) role.getXML().clone()));
//        users.forEach(user -> rootElement.addContent((Element) user.getXML().clone()));
//        allowedUnitPaths.forEach(path -> rootElement.addContent(new Element(ALLOWED_UNIT_PATH_ELEMENT_NAME)
//                        .setAttribute(AccessPermissionsRule.RULE_PATH_ATTRIBUTE_NAME, path)
//                )
//        );
//    }

    /**
     * <converter>
     * To represent the parameters of unit as an XML element
     * Here managed the icon of the server unit
     *
     * @param rootElement building from unit XML Element
     * @see Element
     * @see org.visualcti.server.unit.ServerUnitAdapter#prepareUnitParametersXML(Element)
     */
    @Override
    protected void prepareUnitParametersXML(Element rootElement) {
        super.prepareUnitParametersXML(rootElement);
        // add feature configuration url parameter
        rootElement.addContent(ConfigurationParameter.of(CONFIGURATION_URL_PARAMETER_NAME, configurationUrl).getXml());
    }

    /**
     * <action>
     * To login console's user
     *
     * @param login    user login
     * @param password user password
     * @return user id or empty
     */
    @Override
    public Optional<String> loginUser(final String login, final String password) {
        return users.stream()
                .filter(user -> Objects.equals(user.getLogin(), login))
                .filter(user -> Objects.equals(user.getPassword(), password))
                .map(AccessPermissionsUser::getId)
                .findFirst();
    }

    /**
     * <acessor>
     * To find the user by id
     *
     * @param userId user id
     * @return found user or empty
     * @see Optional
     * @see AccessPermissionsUser
     */
    @Override
    public Optional<AccessPermissionsUser> findUser(String userId) {
        return Optional.ofNullable(usersMap.get(userId));
    }

    /**
     * <acessor>
     * To check if the message is permitted by the user's restrictions
     *
     * @param message the message to check
     * @param userId  user id
     * @return true if the message is permitted, false otherwise
     */
    @Override
    public boolean isPermitted(final UnitMessage message, final String userId) {
        final String messageUnitPath = message.getUnitPath();
        return isEmpty.negate().test(messageUnitPath)
                && allowedUnitPaths.stream().anyMatch(messageUnitPath::startsWith)
                && ConsoleSecurityFeature.super.isPermitted(message, userId);
    }

    @Override
    public String getType() {
        return "[feature]";
    }

    @Override
    public String getName() {
        return SERVER_CONSOLE_SECURITY_NAME;
    }

    /**
     * <builder>
     * To create a new access permissions' role.
     *
     * @param xml configuration of the user's role
     * @return new instance of {@link DefaultPermissionsRole}
     * @see #loadSecurityDatabase()
     */
    protected DefaultPermissionsRole createUserRole(Object xml) throws IOException, DataConversionException {
        final DefaultPermissionsRole role = new DefaultPermissionsRole();
        role.setXML((Element) xml);
        return role;
    }

    /**
     * <builder>
     * To create a new user.
     *
     * @param xml configuration of the role
     * @return new instance of {@link DefaultAccessUser}
     * @see #loadSecurityDatabase()
     */
    protected DefaultAccessUser createUser(Object xml) throws IOException, DataConversionException {
        final DefaultAccessUser user = new DefaultAccessUser();
        user.setXML((Element) xml);
        return user;
    }

    /// private methods
    private void loadRolesPart(final Element databaseXml) throws IOException, DataConversionException {
        for (final Object roleXml : databaseXml.getChildren(AccessPermissionsRole.ROOT_ELEMENT_NAME)) {
            // building and configuring user's permissions role
            final AccessPermissionsRole userRole = createUserRole(roleXml);
            //
            // storing built permissions user's role
            roles.add(userRole);
            rolesMap.put(userRole.getName(), userRole);
        }
    }

    private void loadUsersPart(final Element databaseXml) throws IOException, DataConversionException {
        for (final Object userXml : databaseXml.getChildren(AccessPermissionsUser.ROOT_ELEMENT_NAME)) {
            // building and configuring access permissions user
            final DefaultAccessUser user = createUser(userXml);
            //
            // setting up user's id if it has not
            if (isEmpty.test(user.getId())) {
                user.setId(UUID.randomUUID().toString());
            }
            //
            // assigning the loaded roles to the user by the name
            Arrays.stream(user.getRolesGroup().split(AccessPermissionsUser.USER_ROLES_SEPARATOR))
                    .forEach(roleName ->
                            Optional.ofNullable(rolesMap.get(roleName)).ifPresent(user::addPermissionsRole)
                    );
            //
            // storing built user
            users.add(user);
            usersMap.put(user.getId(), user);
        }
    }

    private void loadPathsPart(final Element databaseXml) throws IOException {
        for (final Object unitXml : databaseXml.getChildren(ALLOWED_UNIT_PATH_ELEMENT_NAME)) {
            allowedUnitPaths.add(XmlAware.attribute((Element) unitXml, AccessPermissionsRule.RULE_PATH_ATTRIBUTE_NAME));
        }
    }

    private void cleanLoadedParts() {
        roles.clear();
        rolesMap.clear();
        users.clear();
        usersMap.clear();
        allowedUnitPaths.clear();
    }
}
