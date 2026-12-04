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
package org.visualcti.server.core.unit.message.access;


import java.util.stream.Stream;
import org.jdom.Comment;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.UnitMessage;

/**
 * <permision>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:The declaration of the access rules filter(group of permissions) for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see MessageAccess
 * @see CommandAccess
 */
public interface PermissionsGroup extends XmlAware {
    // The name of root configuration xml-element
    String ROOT_ELEMENT_NAME = "filter";
    String DEFAULT_TYPE_ATTRIBUTE_NAME = "default";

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
        rules().forEach(rule -> {
            if (isEmpty.negate().test(rule.getDescription())) {
                rootXml.addContent(new Comment(rule.getDescription()));
            }
            rootXml.addContent(rule.getXML());
        });
        return rootXml.setAttribute(DEFAULT_TYPE_ATTRIBUTE_NAME, defaultType().type());
    }

    /**
     * <acessor>
     * To get the type of access to the unit's features by default
     *
     * @return the type of the access
     * @see AccessRuleType
     * @see #DEFAULT_TYPE_ATTRIBUTE_NAME
     */
    AccessRuleType defaultType();

    /**
     * <acessor>
     * To get the default access permissions of the filter (permissions group)
     *
     * @return the default access permissions
     */
    AccessPermissionsRule defaultPermission();

    /**
     * <acessor>
     * To get the description of the access rules filter
     *
     * @return the description of the filter
     */
    String getDescription();

    /**
     * <acessor>
     * To get the rules(messages processing permissions) associated with the filter
     *
     * @return stream of associated rules
     * @see Stream
     * @see AccessPermissionsRule
     */
    Stream<AccessPermissionsRule> rules();

    /**
     * <acessor>
     * To check if the message is permitted by the filter
     *
     * @param message the message to check
     * @return true if the message is permitted, false otherwise
     */
    default boolean isPermitted(final UnitMessage message) {
        return rules().filter(rule -> rule.isObeyingFor(message))
                .map(rule -> rule.isPermitted(message)).findFirst()
                .orElseGet(() -> defaultPermission().isAllowed());
    }
}
