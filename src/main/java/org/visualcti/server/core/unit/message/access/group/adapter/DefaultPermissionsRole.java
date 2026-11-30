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

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementation:The declaration of the permissions roles for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see AccessPermissionsRole
 */
@SuppressWarnings("unchecked")
public class DefaultPermissionsRole implements AccessPermissionsRole {
    private String name = "Unknown";
    private String description = "";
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
    public void setXML(final Element xml)
            throws IOException, DataConversionException, NumberFormatException, NullPointerException {
        if (Objects.equals(xml.getName(), getRootElementName())) {
            // setting up group's name
            this.name = XmlAware.attribute(xml, ROLE_NAME_ATTRIBUTE_NAME);
            this.description = xml.getText().trim();
            // adding message access groups of rules and descriptions of ones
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
     * To get the name of the permissions role
     *
     * @return the value
     * @see #ROLE_NAME_ATTRIBUTE_NAME
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * <acessor>
     * To get the description of the permissions role
     *
     * @return the value
     */
    @Override
    public String getDescription() {
        return description;
    }

    /**
     * <acessor>
     * To get the filters(messages processing permissions groups) associated with the role
     *
     * @return stream of associated rules groups
     * @see Stream
     * @see PermissionsGroup
     */
    @Override
    public Stream<PermissionsGroup> filters() {
        return permissionsGroups.stream();
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void addPermissionsGroup(final PermissionsGroup permissionsGroup) {
        permissionsGroups.add(permissionsGroup);
    }
}
