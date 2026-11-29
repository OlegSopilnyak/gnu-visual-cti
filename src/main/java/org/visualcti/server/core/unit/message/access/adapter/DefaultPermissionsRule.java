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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.access.AccessPermissions;
import org.visualcti.server.core.unit.message.access.AccessType;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:Implementation: The declaration of the permissions for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @see AccessPermissions
 * @author Sopilnyak Oleg
 * @version 3.2
 */
public class DefaultPermissionsRule implements AccessPermissions {
    private AccessType type = AccessType.DENIED;
    private String unitPath = "none";
    private String description = "";
    private boolean needResponse = false;
    private Collection<MessageFamilyType> usedCommandTypes = new ArrayList<>();
    private boolean acceptError = false;
    private Collection<MessageFamilyType> usedEventTypes = new ArrayList<>();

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
            throws IOException, DataConversionException, NumberFormatException, NullPointerException
    {
        if (Objects.equals(xml.getName(), getRootElementName())) {
            unitPath = attribute(xml, RULE_PATH_ATTRIBUTE_NAME);
            type = accessType(attribute(xml, RULE_TYPE_ATTRIBUTE_NAME));
            needResponse = Boolean.parseBoolean(attribute(xml, RULE_RESPONSE_ATTRIBUTE_NAME));
            usedCommandTypes = messageTypes(attribute(xml, RULE_COMMANDS_ATTRIBUTE_NAME));
            acceptError = Boolean.parseBoolean(attribute(xml, RULE_ERROR_ATTRIBUTE_NAME));
            usedEventTypes = messageTypes(attribute(xml, RULE_EVENTS_ATTRIBUTE_NAME));
        } else {
            throw new IOException("Invalid XML element name: " + xml.getName());
        }
    }

    @Override
    public AccessType getType() {
        return type;
    }

    @Override
    public String getRuleUnitPath() {
        return unitPath;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public boolean isNeedResponse() {
        return needResponse;
    }

    @Override
    public Stream<MessageFamilyType> usedCommandTypes() {
        return usedCommandTypes.stream();
    }

    public void addCommandType(final MessageFamilyType type) {
        if (type != null && !usedCommandTypes.contains(type)) {
            usedCommandTypes.add(type);
        }
    }

    @Override
    public boolean isAcceptError() {
        return acceptError;
    }

    @Override
    public Stream<MessageFamilyType> usedEventTypes() {
        return usedEventTypes.stream();
    }

    public void addEventType(final MessageFamilyType type) {
        if (type != null && !usedEventTypes.contains(type)) {
            usedEventTypes.add(type);
        }
    }

    public void setType(AccessType type) {
        this.type = type;
    }

    public void setRuleUnitPath(String unitPath) {
        this.unitPath = unitPath;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setNeedResponse(boolean needResponse) {
        this.needResponse = needResponse;
    }

    public void setAcceptError(boolean acceptError) {
        this.acceptError = acceptError;
    }

    /// private methods
    private static String attribute(final Element xml, final String attributeName) throws IOException {
        return Optional.ofNullable(xml.getAttributeValue(attributeName))
                .orElseThrow(() -> new IOException("Invalid XML attribute name: " + attributeName));
    }

    private static AccessType accessType(final String type) throws IOException {
        return Optional.ofNullable(AccessType.of(type))
                .orElseThrow(() -> new IOException("Invalid AccessType value : " + type));
    }

    private static Collection<MessageFamilyType> messageTypes(final String types) {
        return Stream.of(types.split("\\|")).map(MessageFamilyType::of)
                .filter(Objects::nonNull).collect(Collectors.toList());
    }
}
