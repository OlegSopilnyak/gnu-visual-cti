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
package org.visualcti.server.event.model;

import static org.visualcti.server.core.unit.message.UnitMessage.BASE_ELEMENT_NAME;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.MessageType;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.UnitMessageFactory;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;
import org.visualcti.server.core.unit.message.command.ServerCommandResponse;

/**
 * Builder Adapter: Unit Action Message Builder (the messages factory)
 * for multi-inheritance feature
 *
 * @see UnitMessageFactory
 */
@SuppressWarnings("unchecked")
public interface UnitMessageFactoryAdapter extends UnitMessageFactory {
    /**
     * <builder>
     * To build the instance of action message form xml-element
     *
     * @param messageXml   the type of the message's XML
     * @param messageClass type(class) of the message
     * @param <T>          concrete type of built message
     * @return built instance of the unit action message
     * @throws IOException throws if it cannot build the message
     * @see Element
     * @see UnitMessage
     * @see UnitMessage#getXML()
     */
    @Override
    default <T extends UnitMessage> T build(final Element messageXml, final Class<T> messageClass) throws IOException {
        if (!Objects.equals(UnitMessage.ROOT_ELEMENT_NAME, messageXml.getName())) {
            throw new IOException("Invalid message XML");
        }
        //
        // getting message type
        final Element baseMassageXml = messageXml.getChild(BASE_ELEMENT_NAME);
        if (Objects.isNull(baseMassageXml)) {
            throw new IOException("Invalid message XML (base part)");
        }
        final String stringMessageType = XmlAware.attribute(baseMassageXml, UnitMessage.BASE_MESSAGE_TYPE_ATTRIBUTE);
        final MessageType messageType = MessageType.of(stringMessageType);
        if (Objects.isNull(messageType)) {
            throw new IOException("Invalid xml-message-type: " + stringMessageType);
        }
        //
        // building te message instance
        final T message = build(messageType);
        if (!messageClass.isAssignableFrom(message.getClass())) {
            throw new IOException("Invalid message type: " + message.getClass().getName());
        }
        //
        // configuring built message by xml-element
        try {
            message.setXML(messageXml);
        } catch (DataConversionException e) {
            throw new IOException("Cannot configure message by XML: " + message.asString(messageXml), e);
        }
        //
        // returning built and configured message instance
        return message;
    }

    /**
     * <builder>
     * To build or get the instance of action message
     *
     * @param type         the type of the message
     * @param messageClass type(class) of the message
     * @param <T>          concrete type of built message
     * @return built or got instance of the unit action message
     * @throws IOException throws if it cannot build the message
     * @see UnitMessage
     * @see MessageType
     */
    @Override
    default <T extends UnitMessage> T build(final MessageType type, final Class<T> messageClass) throws IOException {
        final T message = build(type);
        if (!messageClass.isInstance(message)) {
            throw new IOException(message.getClass().getSimpleName() + " is not an instance of " + messageClass.getSimpleName());
        } else {
            return message;
        }
    }

    /**
     * <builder>
     * To build or get the instance of action message
     *
     * @param type the type of the message
     * @param <T>  concrete type of built message
     * @return built or got instance of the unit action message
     * @throws IOException throws if it cannot build the message
     * @see UnitMessage
     * @see MessageType
     */
    @Override
    default <T extends UnitMessage> T build(final MessageType type) throws IOException {
        if (type != null) {
            final UnitMessage message;
            switch (type) {
                case ERROR:
                    message = new UnitError();
                    break;
                case EVENT:
                    message = new UnitEvent();
                    break;
                case COMMAND:
                    message = new CommandRequest();
                    break;
                case RESPONSE:
                    message = new CommandResponse();
                    break;
                case UNKNOWN:
                default:
                    throw new IOException("Unknown message type");
            }
            return (T) message;
        }
        throw new IOException("Message type is not supported");
    }

    /**
     * <builder>
     * To build or get the instance of an action message
     *
     * @param unit        the sourcer of the message
     * @param type        the type of the message
     * @param familyType  the concrete type of message family
     * @param description the description of built message
     * @param <T>         concrete type of built message
     * @return built or got instance of the unit action message
     * @throws IOException if it cannot build the message
     * @see ServerUnit
     * @see UnitMessage
     * @see MessageType
     * @see MessageFamilyType
     * @see #buildFor(String, MessageType, MessageFamilyType, String)
     */
    @Override
    default <T extends UnitMessage> T buildFor(
            final ServerUnit unit, final MessageType type, final MessageFamilyType familyType, final String description
    ) throws IOException {
        return buildFor(unit.getPath(), type, familyType, description);
    }

    /**
     * <builder>
     * To build or get the instance of an action message
     *
     * @param unitPath    the unit path
     * @param type        the type of the message
     * @param familyType  the concrete type of message family
     * @param description the description of built message
     * @param <T>         concrete type of built message
     * @return built or got instance of the unit action message
     * @throws IOException if it cannot build the message
     * @see ServerUnit
     * @see UnitMessage
     * @see MessageType
     * @see MessageFamilyType
     */
    @Override
    default <T extends UnitMessage> T buildFor(
            final String unitPath, final MessageType type, final MessageFamilyType familyType, final String description
    ) throws IOException {
        final T result = build(type);
        result
                .setFamilyType(familyType)
                .setDate(System.currentTimeMillis()).setThread(Thread.currentThread().getName())
                .setUnitPath(unitPath).setDescription(description);
        if (result instanceof ServerCommandRequest) {
            ((ServerCommandRequest) result).setCorrelationID(UUID.randomUUID().toString());
        }
        return result;
    }

    /**
     * <builder>
     * To build the instance of command's response to the command's request
     *
     * @param request the request the response is building for
     * @return instance of response to the request
     * @throws IOException if it cannot build the response
     * @see ServerCommandResponse
     * @see ServerCommandResponse#of(ServerCommandRequest)
     * @see ServerCommandRequest
     * @see #build(MessageType)
     */
    @Override
    default ServerCommandResponse responseTo(final ServerCommandRequest request) throws IOException {
        // building the response
        final ServerCommandResponse response = build(MessageType.RESPONSE);
        // assigning common message parameters
        response.setDate(System.currentTimeMillis()).setThread(Thread.currentThread().getName());
        // adjust response's instance as the response to the command request
        return response.of(request);
    }
}
