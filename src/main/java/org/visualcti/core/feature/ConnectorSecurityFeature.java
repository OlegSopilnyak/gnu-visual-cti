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
package org.visualcti.core.feature;

import java.io.IOException;
import java.util.Optional;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

/**
 * <security>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Access:The security for server console's connection feature</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 */
public interface ConnectorSecurityFeature extends ServerUnit {
    String ALLOWED_UNIT_PATH_ELEMENT_NAME = "unit";
    /**
     * <action>
     * To load security database<BR/>
     * Loading to memory security database; the service do it during the activation of one.<BR/>
     * Without it another functions won't work
     *
     * @throws IOException if it couldn't load security database to the memory
     */
    void loadSecurityDatabase() throws IOException;

    /**
     * <action>
     * To store from the memory security database<BR/>
     *
     * @throws IOException if it couldn't store security database from the memory
     */
    void saveSecurityDatabase() throws IOException;

    /**
     * <action>
     * To login console's user
     *
     * @param login    user login
     * @param password user password
     * @return user id or empty
     */
    Optional<String> loginUser(String login, String password);

    /**
     * <acessor>
     * To find the user by id
     *
     * @param userId user id
     * @return found user or empty
     * @see Optional
     * @see AccessPermissionsUser
     */
    Optional<AccessPermissionsUser> findUser(String userId);

    /**
     * <acessor>
     * To check if the message is permitted by the user's restrictions
     *
     * @param message the message to check
     * @param userId  user id
     * @return true if the message is permitted, false otherwise
     */
    default boolean isPermitted(UnitMessage message, String userId) {
        return findUser(userId).map(user -> user.isPermitted(message)).orElse(false);
    }
}
