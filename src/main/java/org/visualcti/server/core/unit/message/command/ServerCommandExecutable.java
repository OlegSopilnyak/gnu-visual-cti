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

import java.io.OutputStream;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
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
     * To get the correlation ID of the executable message
     * Uses in general for correlation request/response/error/event unit's activity
     *
     * @return current message correlation ID
     */
    String getCorrelationID();

    /**
     * <mutator>
     * To set up the correlation ID of the executable message
     *
     * @param correlationId new value of message's correlation ID
     * @return reference to the message
     */
    ServerCommandExecutable setCorrelationID(String correlationId);

    /**
     * <accessor>
     * To get the stream to all executable parameters
     *
     * @return stream of available parameters
     * @see Parameter
     */
    Stream<Parameter> getParameters();

    /**
     * <accessor>
     * To get the stream to executable parameters by the direction
     *
     * @param direction the direction of the parameter (input/output)
     * @return stream of available parameters
     * @see Parameter
     */
    Stream<Parameter> getParameters(String direction);

    /**
     * <accessor>
     * To get the parameter by name
     *
     * @param name the name of the parameter
     * @param direction the direction of the parameter (input/output)
     * @return parameter value or empty
     * @see Parameter
     * @see Optional
     */
    Optional<Parameter> getParameter(String name, Parameter.Direction direction);

    /**
     * <mutator>
     * To set up the parameter of executable (parameter instance shouldn't be null)
     *
     * @param parameter the parameter value to set for executable
     * @return reference to the executable
     * @see Parameter
     */
    ServerCommandExecutable setParameter(Parameter parameter);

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
    ServerCommandExecutable setLinkId(String linkId);

    /**
     * <converter>
     * To represent entity as an XML element
     *
     * @return entity's XML
     * @see Element
     * @see Parameter
     * @see ServerCommandExecutable#LINK_ID_PARAMETER_NAME
     * @see UnitMessage#ROOT_ELEMENT_NAME
     * @see XmlAware#store(OutputStream)
     */
    @Override
    default Element getXML() {
        final Element xml = UnitMessage.super.getXML()
                .addContent(Parameter.of(LINK_ID_PARAMETER_NAME, getLinkId()).getXML());
        getParameters().filter(Objects::nonNull).filter(parameter -> !parameter.getName().startsWith("@"))
                .forEach(parameter -> xml.addContent(parameter.getXML()));
        return xml;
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

