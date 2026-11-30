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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.access.PermissionsGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionRulesGroup;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsRole;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementation:The declaration of the permissions users for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see AccessPermissionsUser
 */
public class DefaultAccessUser implements AccessPermissionsUser {
    private String name = "Unknown";
    private String rolesGroup = "Unknown";
    private String id = "";
    private String eMail = "";
    private String login = "login";
    private String password = "password";
    private final Collection<AccessPermissionsRole> permissionsRoles = new ArrayList<>();
    private final Collection<PermissionsGroup> permissionsGroups = new ArrayList<>();

    /**
     * <converter>
     * To update the entity's fields from XML
     *
     * @param xml possible entity's XML
     * @throws IOException             if something went wrong
     * @throws DataConversionException if something went wrong
     * @throws NumberFormatException   if something went wrong
     * @throws NullPointerException    if something went wrong
     * @see Element
     */
    @Override
    @SuppressWarnings("unchecked")
    public void setXML(final Element xml)
            throws IOException, DataConversionException, NumberFormatException, NullPointerException {
        if (Objects.equals(xml.getName(), getRootElementName())) {
            // setting up user's parameters
            this.name = XmlAware.attribute(xml, USER_NAME_ATTRIBUTE_NAME);
            this.rolesGroup = XmlAware.attribute(xml, USER_ROLES_ATTRIBUTE_NAME);
            this.login = XmlAware.attribute(xml, USER_LOGIN_ATTRIBUTE_NAME);
            this.password = XmlAware.attribute(xml, USER_PASSWORD_ATTRIBUTE_NAME);
            this.eMail = xml.getText().trim();
            // adding message access groups of rules(filters) and descriptions of ones
            permissionsGroups.clear();
            final List<Element> filters = xml.getChildren(PermissionsGroup.ROOT_ELEMENT_NAME);
            for (final Element filterXml : filters) {
                final DefaultPermissionRulesGroup rulesGroup = new DefaultPermissionRulesGroup();
                rulesGroup.setXML(filterXml);
                permissionsGroups.add(rulesGroup);
            }
        } else {
            throw new IOException("Invalid XML element name: " + xml.getName());
        }
    }

    /**
     * <acessor>
     * To get the name of the user
     *
     * @return the value
     * @see #USER_NAME_ATTRIBUTE_NAME
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * <acessor>
     * To get the ID of the user
     *
     * @return the value
     * @see #USER_ID_ATTRIBUTE_NAME
     */
    @Override
    public String getId() {
        return id;
    }

    /**
     * <acessor>
     * To get the e-mail of the user
     *
     * @return the value
     */
    @Override
    public String getEmail() {
        return eMail;
    }

    /**
     * <acessor>
     * To get the login of the user
     *
     * @return the value
     * @see #USER_LOGIN_ATTRIBUTE_NAME
     */
    @Override
    public String getLogin() {
        return login;
    }

    /**
     * <acessor>
     * To get the password of login of the user
     *
     * @return the value
     * @see #USER_PASSWORD_ATTRIBUTE_NAME
     */
    @Override
    public String getPassword() {
        return password;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRolesGroup() {
        return rolesGroup;
    }

    public void setRolesGroup(String rolesGroup) {
        this.rolesGroup = rolesGroup;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setEmail(String eMail) {
        this.eMail = eMail;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * <acessor>
     * To get the roles(messages processing permissions roles) associated with the user
     *
     * @return stream of associated access permissions roles
     * @see Stream
     * @see AccessPermissionsRole
     */
    @Override
    public Stream<AccessPermissionsRole> roles() {
        return permissionsRoles.stream();
    }

    public void addPermissionsRole(final AccessPermissionsRole permissionsRole) {
        permissionsRoles.add(permissionsRole);
    }

    /**
     * <acessor>
     * To get the filters(messages processing permissions groups) associated with the user in addition roles' ones
     *
     * @return stream of associated access permissions groups(filters)
     * @see Stream
     * @see PermissionsGroup
     * @see #roles()
     */
    @Override
    public Stream<PermissionsGroup> filters() {
        return permissionsGroups.stream();
    }

    public void addPermissionsGroup(final PermissionsGroup permissionsGroup) {
        permissionsGroups.add(permissionsGroup);
    }
}
