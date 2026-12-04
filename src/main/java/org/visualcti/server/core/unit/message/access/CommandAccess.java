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
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.command.ServerCommandExecutable;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

/**
 * <permision>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * UnitMessageAccess:The declaration of permissions for access to the server unit's commands</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @see ServerCommandRequest
 * @see ServerCommandExecutable
 * @author Sopilnyak Oleg
 * @version 3.2
 */
interface CommandAccess {

    /**
     * <acessor>
     * To get neediness of response to the command
     *
     * @return command response neediness flag value
     * @see ServerCommandRequest#isNeedResponse()
     * @see AccessPermissionsRule#RULE_RESPONSE_ATTRIBUTE_NAME
     */
    boolean isNeedResponse();

    /**
     * <acessor>
     * To get used command request's types of the command access
     *
     * @return stream of used command request's types
     * @see Stream
     * @see MessageFamilyType
     * @see ServerCommandExecutable#getFamilyType()
     * @see AccessPermissionsRule#RULE_COMMANDS_ATTRIBUTE_NAME
     */
    Stream<MessageFamilyType> usedCommandTypes();
}
