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
import java.util.stream.Stream;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.visualcti.server.core.unit.message.access.PermissionsGroup;
import org.visualcti.server.core.unit.message.access.adapter.DefaultPermissionRulesGroup;
import org.visualcti.server.core.unit.message.access.group.PermissionFiltersGroup;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementation:The declaration of the permissions filters for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see DefaultAccessUser
 * @see DefaultPermissionsRole
 * @see PermissionFiltersGroup
 */
@SuppressWarnings("unchecked")
abstract class AbstractPermissionsFilters implements PermissionFiltersGroup {
    // the list of the permissions groups (rules filters)
    private final Collection<PermissionsGroup> permissionsGroups = new ArrayList<>();

    public void addPermissionsGroup(final PermissionsGroup permissionsGroup) {
        permissionsGroups.add(permissionsGroup);
    }

    /**
     * <acessor>
     * To get the filters(messages processing permissions groups) associated with the filters owner
     *
     * @return stream of associated rules groups
     * @see Stream
     * @see PermissionsGroup
     */
    @Override
    public Stream<PermissionsGroup> filters() {
        return permissionsGroups.stream();
    }

    /**
     * <converter>
     * To update the filters part from XML
     *
     * @param xml entity's xml-element
     * @throws IOException             if something went wrong
     * @throws DataConversionException if something went wrong
     */
    protected void addPermissionsFilters(final Element xml) throws IOException, DataConversionException {
        // cleaning the permissions roles groups (filters) container
        permissionsGroups.clear();
        // restoring the filters from xml
        final List<Element> filters = xml.getChildren(PermissionsGroup.ROOT_ELEMENT_NAME);
        for (final Element filterXml : filters) {
            final DefaultPermissionRulesGroup rulesGroup = new DefaultPermissionRulesGroup();
            rulesGroup.setXML(filterXml);
            permissionsGroups.add(rulesGroup);
        }
    }
}
