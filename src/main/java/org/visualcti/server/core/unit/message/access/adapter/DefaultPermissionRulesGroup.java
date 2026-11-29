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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.jdom.Comment;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.jdom.Text;
import org.visualcti.server.core.unit.message.access.AccessPermissions;
import org.visualcti.server.core.unit.message.access.AccessType;
import org.visualcti.server.core.unit.message.access.PermissionsGroup;

/**
 * <permision>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementation: The declaration of the access rules filter(group of permission rules) for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see PermissionsGroup
 */
public class DefaultPermissionRulesGroup implements PermissionsGroup {
    private AccessType defaultAccessType = AccessType.DENIED;
    private String description = "";
    private final Collection<AccessPermissions> permissions = new ArrayList<>();
    private final AccessPermissions defaultPermission = new DefaultPermissions();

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
    public void setXML(final Element xml)
            throws IOException, DataConversionException, NumberFormatException, NullPointerException {
        if (Objects.equals(xml.getName(), getRootElementName())) {
            // setting up default access type
            defaultAccessType = accessType(attribute(xml));
            // adding message access rules and descriptions of ones
            StringBuilder ruleDescription = new StringBuilder();
            permissions.clear();
            for (final Object item : xml.getContent()) {
                if (item instanceof Text) {
                    // skipping text nodes
                    continue;
                }
                // analyzing the xml-item
                final String rootElementName = AccessPermissions.ROOT_ELEMENT_NAME;
                if (item instanceof Element && Objects.equals(rootElementName, ((Element) item).getName())) {
                    // processing xml-element
                    final DefaultPermissionsRule rule = new DefaultPermissionsRule();
                    rule.setXML((Element) item);
                    final String ruleDescriptionComment = ruleDescription.toString();
                    if (isEmpty.negate().test(ruleDescriptionComment)) {
                        rule.setDescription(ruleDescriptionComment);
                    }
                    permissions.add(rule);
                    ruleDescription = new StringBuilder();
                } else if (item instanceof Comment) {
                    // processing xml-comment
                    final String ruleComment = ((Comment) item).getText();
                    if (isEmpty.test(ruleDescription.toString())) {
                        ruleDescription = new StringBuilder(ruleComment);
                    } else {
                        ruleDescription.append("\n").append(ruleComment);
                    }
                } else {
                    ruleDescription = new StringBuilder();
                }
            }
        } else {
            throw new IOException("Invalid XML element name: " + xml.getName());
        }
    }

    @Override
    public AccessType defaultType() {
        return defaultAccessType;
    }

    public void setDefaultType(final AccessType type) {
        this.defaultAccessType = type;
    }

    @Override
    public AccessPermissions defaultPermission() {
        return defaultPermission;
    }

    @Override
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public Stream<AccessPermissions> rules() {
        return permissions.stream();
    }

    public void addPermission(final AccessPermissions permission) {
        permissions.add(permission);
    }

    /// private methods
    private static String attribute(final Element xml) throws IOException {
        return Optional.ofNullable(xml.getAttributeValue(PermissionsGroup.DEFAULT_TYPE_ATTRIBUTE_NAME))
                .orElseThrow(() -> new IOException("Invalid XML attribute name: " + PermissionsGroup.DEFAULT_TYPE_ATTRIBUTE_NAME));
    }

    private static AccessType accessType(final String type) throws IOException {
        return Optional.ofNullable(AccessType.of(type))
                .orElseThrow(() -> new IOException("Invalid AccessType value : " + type));
    }

    // inner class
    private class DefaultPermissions extends DefaultPermissionsRule {
        @Override
        public boolean isPermitted() {
            return DefaultPermissionRulesGroup.this.defaultAccessType == AccessType.ALLOWED;
        }
    }
}
