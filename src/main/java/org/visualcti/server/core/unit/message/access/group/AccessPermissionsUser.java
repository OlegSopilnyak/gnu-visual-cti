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
package org.visualcti.server.core.unit.message.access.group;

import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.PermissionsGroup;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:The declaration of the permissions users for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see AccessPermissionsRole
 * @see PermissionsGroup
 */
public interface AccessPermissionsUser extends XmlAware {
    // The name of root configuration xml-element
    String ROOT_ELEMENT_NAME = "user";
    String USER_LOGIN_ATTRIBUTE_NAME = "login";
    String USER_PASSWORD_ATTRIBUTE_NAME = "password";
    String USER_ROLES_ATTRIBUTE_NAME = "group";
    String USER_NAME_ATTRIBUTE_NAME = "name";
    String USER_ID_ATTRIBUTE_NAME = "id";

    @Override
    default String getRootElementName() {
        return ROOT_ELEMENT_NAME;
    }

    /**
     * <converter>
     * To represent entity as an XML element
     *
     * @return entity's XML
     * @see Element
     * @see #getRootElementName()
     */
    @Override
    default Element getXML() {
        final Element rootXml = XmlAware.super.getXML();
        if (isEmpty.negate().test(getEmail())) {
            rootXml.setText(getEmail());
        }
        if (isEmpty.negate().test(getId())) {
            rootXml.setAttribute(USER_ID_ATTRIBUTE_NAME, getId());
        }
        filters().forEach(filter -> rootXml.addContent(filter.getXML()));
        return rootXml
                .setAttribute(USER_LOGIN_ATTRIBUTE_NAME, getLogin())
                .setAttribute(USER_PASSWORD_ATTRIBUTE_NAME, getPassword())
                .setAttribute(USER_ROLES_ATTRIBUTE_NAME, getRoles())
                .setAttribute(USER_NAME_ATTRIBUTE_NAME, getName());
    }

    /**
     * <acessor>
     * To get the name of the user
     *
     * @return the value
     * @see #USER_NAME_ATTRIBUTE_NAME
     */
    String getName();

    /**
     * <acessor>
     * To get the ID of the user
     *
     * @return the value
     * @see #USER_ID_ATTRIBUTE_NAME
     */
    String getId();

    /**
     * <acessor>
     * To get the e-mail of the user
     *
     * @return the value
     */
    String getEmail();

    /**
     * <acessor>
     * To get the login of the user
     *
     * @return the value
     * @see #USER_LOGIN_ATTRIBUTE_NAME
     */
    String getLogin();

    /**
     * <acessor>
     * To get the password of login of the user
     *
     * @return the value
     * @see #USER_PASSWORD_ATTRIBUTE_NAME
     */
    String getPassword();

    /**
     * <acessor>
     * To get the roles of the user
     *
     * @return the value
     * @see #USER_ROLES_ATTRIBUTE_NAME
     * @see #roles()
     */
    default String getRoles() {
        return roles().map(AccessPermissionsRole::getName).collect(Collectors.joining(","));
    }

    /**
     * <acessor>
     * To get the roles(messages processing permissions roles) associated with the user
     *
     * @return stream of associated access permissions roles
     * @see Stream
     * @see AccessPermissionsRole
     */
    Stream<AccessPermissionsRole> roles();

    /**
     * <acessor>
     * To get the filters(messages processing permissions groups) associated with the user in addition roles' ones
     *
     * @return stream of associated access permissions groups(filters)
     * @see Stream
     * @see PermissionsGroup
     * @see #roles()
     */
    Stream<PermissionsGroup> filters();

    /**
     * <acessor>
     * To check if the message is permitted by the user's restrictions
     *
     * @param message the message to check
     * @return true if the message is permitted, false otherwise
     * @see #roles()
     * @see #filters()
     * @see PermissionsGroup#isPermitted(UnitMessage)
     */
    default boolean isPermitted(final UnitMessage message) {
        final Function<PermissionsGroup, Boolean> isPermitted = filter -> filter.isPermitted(message);
        return allows(roles().flatMap(AccessPermissionsRole::filters), isPermitted) || allows(filters(), isPermitted);
    }

    static boolean allows(final Stream<PermissionsGroup> filters, final Function<PermissionsGroup, Boolean> check) {
        return filters.map(check).findFirst().orElse(false);
    }
}
