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


import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jdom.Comment;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

/**
 * <permisions>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:The declaration of the permissions for the server unit's messages processing</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see MessageAccess
 * @see CommandAccess
 */
public interface AccessPermissions extends MessageAccess, CommandAccess, XmlAware {
    // The name of root configuration xml-element
    String ROOT_ELEMENT_NAME = "rule";
    String RULE_PATH_ATTRIBUTE_NAME = "path";
    String RULE_TYPE_ATTRIBUTE_NAME = "type";
    String RULE_ERROR_ATTRIBUTE_NAME = "error";
    String RULE_EVENTS_ATTRIBUTE_NAME = "event";
    String RULE_COMMANDS_ATTRIBUTE_NAME = "command";
    String RULE_RESPONSE_ATTRIBUTE_NAME = "response";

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
        final String comment = getType() == AccessType.ALLOWED ? "Permitted filter rule" : "Not permitted filter rule";
        return XmlAware.super.getXML()
                .addContent(new Comment(comment))
                .setAttribute(RULE_PATH_ATTRIBUTE_NAME, getRuleUnitPath())
                .setAttribute(RULE_TYPE_ATTRIBUTE_NAME, getType().type())
                .setAttribute(RULE_ERROR_ATTRIBUTE_NAME, String.valueOf(isAcceptError()))
                .setAttribute(RULE_EVENTS_ATTRIBUTE_NAME, types(usedEventTypes()))
                .setAttribute(RULE_COMMANDS_ATTRIBUTE_NAME, types(usedCommandTypes()))
                .setAttribute(RULE_RESPONSE_ATTRIBUTE_NAME, String.valueOf(isNeedResponse()));
    }

    static String types(final Stream<MessageFamilyType> types) {
        return types.map(MessageFamilyType::name).map(String::toLowerCase).collect(Collectors.joining("|"));
    }

    /**
     * <acessor>
     * To get the type of access to the unit's features
     *
     * @return the type of the access
     * @see AccessType
     * @see #RULE_TYPE_ATTRIBUTE_NAME
     */
    AccessType getType();

    /**
     * <acessor>
     * To check if the access to the unit's features is permitted
     *
     * @return true if access is permitted, false otherwise
     */
    default boolean isPermitted() {
        return getType() == AccessType.ALLOWED;
    }

    /**
     * <acessor>
     * To get the path to the unit, access to which is declared<BR/>
     * Could be regular expression to restrict features the engine-units
     *
     * @return the path (or regular expression) to the unit
     * @see #RULE_PATH_ATTRIBUTE_NAME
     */
    String getRuleUnitPath();

    /**
     * <acessor>
     * To check if the access rule is applicable for the given unit message
     *
     * @param message the unit message to check
     * @return true if the rule is applicable, false otherwise
     */
    default boolean isApplicableFor(final UnitMessage message) {
        final Predicate<String> isMatches = path -> path.matches(getRuleUnitPath());
        return isEmpty.negate().and(isMatches).test(message.getUnitPath()) && isApplicable(message,
                message instanceof ServerCommandRequest ? usedCommandTypes() : usedEventTypes());
    }

    static boolean isApplicable(final UnitMessage message, final Stream<MessageFamilyType> types) {
        return types.anyMatch(message.getFamilyType()::equals);
    }

    /**
     * <acessor>
     * To get the description of the messages access rule
     *
     * @return the description of the rule
     */
    String getDescription();
}
