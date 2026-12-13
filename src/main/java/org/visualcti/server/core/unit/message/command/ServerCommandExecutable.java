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
package org.visualcti.server.core.unit.message.command;

import org.jdom.Element;
import org.visualcti.server.Parameter;
import org.visualcti.server.core.unit.message.UnitMessage;

/**
 * <prototype>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * The Server Console Executable Entities</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.01
 * @see UnitMessage
 */
public interface ServerCommandExecutable extends UnitMessage {
    String LINK_ID_PARAMETER_NAME = "@link-id";

    /**
     * <accessor>
     * To get the ID of the connector's link
     *
     * @return the ID of the link
     * @see org.visualcti.server.connector.link.Link#getId()
     */
    String getLinkId();

    /**
     * <mutator>
     * To set up the ID of the connector's link
     *
     * @param linkId the ID of the link
     * @return reference to the executable
     */
    default ServerCommandExecutable setLinkId(String linkId) {
        return setParameter(Parameter.of(LINK_ID_PARAMETER_NAME, linkId));
    }

    /**
     * <converter>
     * To upload parameters to the xml-element
     *
     * @param xml target xml-element
     * @see Element
     * @see #getXML()
     */
    @Override
    default void uploadParametersTo(Element xml) {
        // uploading parameters of the parent type
        UnitMessage.super.uploadParametersTo(xml);
        // uploading description parameter if any
        findParameter(LINK_ID_PARAMETER_NAME).ifPresent(par -> xml.addContent(par.getXML()));
    }

    /**
     * To update the message property by restored from XML Parameter instance
     *
     * @param parameter the value
     * @see UnitMessage#updateMessagePropertyBy(Parameter)
     * @see ServerCommandExecutable#setLinkId(String)
     * @see ServerCommandExecutable#LINK_ID_PARAMETER_NAME
     * @see ServerCommandExecutable#setParameter(Parameter)
     * @see UnitMessage#updateMessagePropertyBy(Parameter)
     */
    @Override
    default void updateMessagePropertyBy(final Parameter parameter) {
        final String parameterName = parameter.getName();
        if (LINK_ID_PARAMETER_NAME.equals(parameterName)) {
            setLinkId(parameter.getValue("Invalid LinkId!"));
        } else if (!parameterName.startsWith("@")) {
            setParameter(parameter);
        }
    }
}

