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

import java.util.stream.Stream;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.PermissionsGroup;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:The declaration of the permissions roles for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see PermissionsGroup
 */
public interface AccessPermissionsRole extends XmlAware {
    // The name of root configuration xml-element
    String ROOT_ELEMENT_NAME = "group";
    String ROLE_NAME_ATTRIBUTE_NAME = "name";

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
        if (isEmpty.negate().test(getDescription())) {
            rootXml.setText(getDescription());
        }
        filters().forEach(group -> rootXml.addContent(group.getXML()));
        return rootXml.setAttribute(ROLE_NAME_ATTRIBUTE_NAME, getName());
    }

    /**
     * <acessor>
     * To get the name of the permissions role
     *
     * @return the value
     * @see #ROLE_NAME_ATTRIBUTE_NAME
     */
    String getName();

    /**
     * <acessor>
     * To get the description of the permissions role
     *
     * @return the value
     */
    String getDescription();

    /**
     * <acessor>
     * To get the filters(messages processing permissions groups) associated with the role
     *
     * @return stream of associated rules groups
     * @see Stream
     * @see PermissionsGroup
     */
    Stream<PermissionsGroup> filters();

    /**
     * <acessor>
     * To check if the message is permitted by the role's filters
     *
     * @param message the message to check
     * @return true if the message is permitted, false otherwise
     */
    default boolean isPermitted(final UnitMessage message) {
        return filters().map(group -> group.isPermitted(message)).findFirst().orElse(false);
    }
}
