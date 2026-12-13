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
package org.visualcti.server.core.unit.message;

import static org.visualcti.server.core.unit.ServerUnit.isEmptyString;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.jdom.Attribute;
import org.jdom.Element;
import org.visualcti.core.XmlAware;
import org.visualcti.server.Parameter;
import org.visualcti.util.Tools;

/**
 * <prototype>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * The Server's Unit activity basic message</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see XmlAware
 */
@SuppressWarnings("unchecked")
public interface UnitMessage extends XmlAware, Cloneable {
    // message's attributes by default
    String NO_CORRELATION_ID = "_";
    String NO_UNIT_PATH = "Unknown";
    // message's root XML element name
    String ROOT_ELEMENT_NAME = "unit-action-message";
    // action's base parameters XML element name (inside root element)
    String BASE_ELEMENT_NAME = "base";
    // the name of description's parameter in message's parameters
    String BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME = "@description";
    // the name of correlation-id's parameter in message's parameters
    String BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME = "@correlation-id";
    // the names of xml-attributes in the root xml-element of the message
    String BASE_MESSAGE_FAMILY_TYPE_ATTRIBUTE = "action";
    String BASE_MESSAGE_TYPE_ATTRIBUTE = "type";
    String BASE_MESSAGE_WHEN_ATTRIBUTE = "date";
    String BASE_MESSAGE_WHERE_ATTRIBUTE = "thread";
    String BASE_MESSAGE_UNIT_PATH_ATTRIBUTE = "unitPath";

    /**
     * <accessor>
     * To get the messages family type of the message
     *
     * @return type of the unit's action message
     * @see MessageFamilyType
     */
    MessageFamilyType getFamilyType();

    /**
     * <mutator>
     * To set up the messages family type of the message
     *
     * @param messageFamilyType new value of message's family type
     * @param <T>               the type of target message
     * @return reference to the message
     */
    default <T extends UnitMessage> T setFamilyType(MessageFamilyType messageFamilyType) {
        // doing nothing by default
        return (T) this;
    }

    /**
     * <accessor>
     * To get the type of the message
     *
     * @return the message's type
     * @see MessageType
     */
    MessageType getMessageType();

    /**
     * <mutator>
     * To set up the type of the message
     *
     * @param messageType new value of message's type
     * @param <T>         the type of target message
     * @return reference to the message
     */
    default <T extends UnitMessage> T setMessageType(MessageType messageType) {
        // do nothing by default
        return (T) this;
    }

    /**
     * <accessor>
     * To get the description
     *
     * @return description of the unit's action message
     */
    String getDescription();

    /**
     * <mutator>
     * To set up the description
     *
     * @param description new value of the unit's action message
     * @param <T>         the type of target message
     * @return reference to the message
     * @see #setParameter(Parameter)
     * @see #BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME
     */
    default <T extends UnitMessage> T setDescription(String description) {
        if (isEmptyString.negate().test(description)) {
            // setting up the appropriate parameter
            setParameter(Parameter.of(BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME, description));
        } else {
            // removing parameter with empty value
            removeParameter(BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME);
        }
        return (T) this;
    }

    /**
     * <accessor>
     * The date-time, when action has happened
     *
     * @return the value
     */
    Date getDate();

    /**
     * <mutator>
     * To set up the date-time, when action has happened
     *
     * @param dateTime new value of message's date-time
     * @param <T>      the type of target message
     * @return reference to the message
     */
    <T extends UnitMessage> T setDate(long dateTime);

    /**
     * <accessor>
     * The name of Thread, where the action has happened
     *
     * @return the value
     * @see Thread#currentThread()
     * @see Thread#getName()
     */
    String getThread();

    /**
     * <mutator>
     * To set up the name of Thread, where the action has happened
     *
     * @param threadName new value of message's name of thread
     * @param <T>        the type of target message
     * @return reference to the message
     */
    <T extends UnitMessage> T setThread(String threadName);

    /**
     * <accesor>
     * To get access to Path of ServerUnit in UnitRegistry
     *
     * @return the unit-path associated with message
     */
    String getUnitPath();

    /**
     * <mutator>
     * To set up the Path of ServerUnit in UnitRegistry
     *
     * @param unitPath new value of message's unit-path
     * @param <T>      the type of target message
     * @return reference to the message
     */
    <T extends UnitMessage> T setUnitPath(String unitPath);

    /**
     * <accessor>
     * To get the correlation ID of the message
     * Uses in general for correlation request/response/error/event unit's activity
     *
     * @return current message correlation ID
     */
    String getCorrelationID();

    /**
     * <mutator>
     * To set up the correlation ID of the message
     *
     * @param correlationId new value of the correlation ID
     * @param <T>           the type of target message
     * @return reference to the message
     * @see #setParameter(Parameter)
     * @see #BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME
     */
    default <T extends UnitMessage> T setCorrelationID(String correlationId) {
        if (isEmptyString.negate().test(correlationId)) {
            // setting up the appropriate parameter
            setParameter(Parameter.of(BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME, correlationId));
        } else {
            // removing parameter with empty value
            removeParameter(BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME);
        }
        return (T) this;
    }

    /**
     * <converter>
     * To represent entity as an XML element
     *
     * @return entity's XML
     * @see Element
     * @see Parameter
     * @see UnitMessage#ROOT_ELEMENT_NAME
     * @see UnitMessage#BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME
     * @see XmlAware#store(OutputStream)
     * @see org.visualcti.server.core.unit.ServerUnit#isEmptyString
     */
    @Override
    default Element getXML() {
        final Element messageXml = new Element(ROOT_ELEMENT_NAME).addContent(baseMessageXML());
        uploadParametersTo(messageXml);
//        addMessageParameter(messageXml, BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME, getDescription());
//        addMessageParameter(messageXml, BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME, getCorrelationID());
        // adding other parameters' xml-elements of the message
        messageOtherParameters()
                .filter(parameter -> !parameter.getName().startsWith("@"))
                .forEach(parameter -> messageXml.addContent(parameter.getXML()));
        // returning prepared message's xml-element
        return messageXml;
    }

    /**
     * <converter>
     * To upload parameters to the xml-element
     *
     * @param xml target xml-element
     * @see Element
     * @see #getXML()
     */
    default void uploadParametersTo(Element xml) {
        // uploading description parameter if any
        findParameter(BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME).ifPresent(par -> xml.addContent(par.getXML()));
        // uploading correlation-id parameter if any
        findParameter(BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME).ifPresent(par -> xml.addContent(par.getXML()));
    }

//    static void addMessageParameter(final Element xml, final String parameterName, final String parameterValue) {
//        if (isEmptyString.negate().test(parameterValue)) {
//            xml.addContent(Parameter.of(parameterName, parameterValue).input().getXML());
//        }
//    }

    /**
     * <builder>
     * To make the base part of the ServerUnit Message's xml-element
     *
     * @return base part of the Message's xml-element
     * @see Element
     * @see Attribute
     * @see UnitMessage#getXML()
     * @see UnitMessage#BASE_ELEMENT_NAME
     * @see UnitMessage#BASE_MESSAGE_FAMILY_TYPE_ATTRIBUTE
     * @see UnitMessage#getFamilyType()
     * @see UnitMessage#BASE_MESSAGE_TYPE_ATTRIBUTE
     * @see UnitMessage#getMessageType()
     * @see UnitMessage#BASE_MESSAGE_WHEN_ATTRIBUTE
     * @see UnitMessage#getDate()
     * @see UnitMessage#BASE_MESSAGE_WHERE_ATTRIBUTE
     * @see UnitMessage#getThread()
     * @see UnitMessage#BASE_MESSAGE_UNIT_PATH_ATTRIBUTE
     * @see UnitMessage#getUnitPath()
     * @see UnitMessage#BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME
     * @see UnitMessage#getCorrelationID()
     */
    default Element baseMessageXML() {
        return new Element(BASE_ELEMENT_NAME)
                .setAttribute(messageAttribute(BASE_MESSAGE_TYPE_ATTRIBUTE, getMessageType()))
                .setAttribute(messageAttribute(BASE_MESSAGE_FAMILY_TYPE_ATTRIBUTE, getFamilyType()))
                .setAttribute(messageAttribute(BASE_MESSAGE_WHEN_ATTRIBUTE, getDate()))
                .setAttribute(messageAttribute(BASE_MESSAGE_WHERE_ATTRIBUTE, getThread()))
                .setAttribute(messageAttribute(BASE_MESSAGE_UNIT_PATH_ATTRIBUTE, getUnitPath()));
    }

    /**
     * <mutator>
     * To set up the parameter of the message (parameter instance shouldn't be null)
     *
     * @param messageParameter the parameter value to set for the message
     * @param <T>              the type of target message
     * @return reference to the message
     * @see Parameter
     */
    <T extends UnitMessage> T setParameter(Parameter messageParameter);

    /**
     * <mutator>
     * To remove the parameter from the message
     *
     * @param parameterName the parameter name to remove from the message
     * @see #setParameter(Parameter)
     */
    void removeParameter(String parameterName);

    /**
     * <accessor>
     * To get all parameters of the message
     *
     * @return stream of parameters
     * @see Stream
     * @see Parameter
     */
    default Stream<Parameter> messageOtherParameters() {
        return Stream.empty();
    }

    /**
     * <accessor>
     * To get output parameters only of the message
     *
     * @return stream of output parameters
     * @see Stream
     * @see Parameter#isOutput()
     * @see #messageOtherParameters()
     */
    default Stream<Parameter> messageOutputParameters() {
        return messageOtherParameters().filter(Parameter::isOutput);
    }

    /**
     * <finder>
     * To find a parameter by its name and direction
     *
     * @param parameterName      the name of the parameter
     * @param parameterDirection the direction of the parameter
     * @return the found parameter or empty optional if not found
     * @see #messageOtherParameters()
     * @see Optional
     * @see Parameter#directionAsString()
     * @see Parameter#getName()
     */
    default Optional<Parameter> findParameter(final String parameterName, final String parameterDirection) {
        return messageOtherParameters()
                .filter(parameter -> isEmptyString.test(parameterDirection) ||
                        Objects.equals(parameter.directionAsString(), parameterDirection)
                ).filter(parameter -> Objects.equals(parameter.getName(), parameterName))
                .findFirst();
    }

    /**
     * <finder>
     * To find a parameter by its name and direction
     *
     * @param parameterName the name of the parameter
     * @param direction     the direction of the parameter
     * @return the found parameter or empty optional if not found
     * @see #findParameter(String, String)
     * @see Optional
     * @see Parameter.Direction
     */
    default Optional<Parameter> findParameter(final String parameterName, final Parameter.Direction direction) {
        return findParameter(parameterName, direction != null ? direction.asString() : null);
    }

    /**
     * <finder>
     * To find a parameter by its name ignoring direction
     *
     * @param parameterName the name of the parameter
     * @return the found parameter or empty optional if not found
     * @see #findParameter(String, Parameter.Direction)
     * @see Optional
     * @see Parameter.Direction
     */
    default Optional<Parameter> findParameter(final String parameterName) {
        return findParameter(parameterName, (Parameter.Direction) null);
    }

    /**
     * <converter>
     * To update the entity's fields from XML
     *
     * @param xml possible XML of te entity
     * @throws IOException           if something went wrong
     * @throws NumberFormatException if something went wrong
     * @throws NullPointerException  if something went wrong
     * @see Element
     * @see XmlAware#restore(InputStream)
     * @see #messageParameterBy(Parameter)
     */
    @SuppressWarnings("unchecked")
    @Override
    default void setXML(final Element xml) throws IOException, NumberFormatException, NullPointerException {
        // to restore the base message's properties
        updateBaseBy(xml.getChild(BASE_ELEMENT_NAME));
        // Set up description of message by default
        setDescription("");
        // restoring other parameters of the message
        updateParametersBy(xml.getChildren(Parameter.ROOT_ELEMENT_NAME));
    }

    /**
     * <builder>
     * To check and update basic attribute values of the message
     *
     * @param xml restored XML of the message
     * @throws IOException           if something went wrong
     * @throws NumberFormatException if something went wrong
     * @throws NullPointerException  if something went wrong
     * @see Element
     * @see UnitMessage#setXML(Element)
     * @see UnitMessage#checkAndUpdateMessageType(Element, MessageType)
     * @see UnitMessage#checkAndUpdateMessageType(Element, MessageFamilyType)
     * @see UnitMessage#checkAndUpdateMessageWhen(Element)
     * @see UnitMessage#setUnitPath(String)
     * @see UnitMessage#setCorrelationID(String)
     * @see UnitMessage#BASE_MESSAGE_UNIT_PATH_ATTRIBUTE
     * @see UnitMessage#BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME
     */
    default void updateBaseBy(final Element xml) throws IOException, NumberFormatException, NullPointerException {
        if (xml == null) {
            throw new IOException("Invalid basic part of the message.");
        }
        // checking family and message types and updating them
        checkAndUpdateMessageType(xml, getMessageType());
        checkAndUpdateMessageType(xml, getFamilyType());
        // updating the rest property values of the message from the XML element
        checkAndUpdateMessageWhen(xml);
        checkAndUpdateMessageWhere(xml);
        // setting up key unit's attributes
        setUnitPath(XmlAware.attribute(xml, BASE_MESSAGE_UNIT_PATH_ATTRIBUTE));
    }


    /**
     * <mutator>
     * To check and update other parameters of the message
     *
     * @param parametersList restored XML of the message's parameters
     * @throws IOException if something went wrong
     * @see #setXML(Element)
     * @see Element
     * @see Parameter#restore(Element)
     * @see #clearMessageParameters()
     * @see #messageParameterBy(Parameter)
     */
    default void updateParametersBy(final List<Element> parametersList) throws IOException {
        if (parametersList == null) {
            throw new IOException("Invalid parameters part of the message.");
        }
        // clearing exists parameters of the message if any
        clearMessageParameters();
        // restoring message parameters form the list of xml-elements
        parametersList.forEach(parameterXml -> {
            try {
                Optional.ofNullable(Parameter.restore(parameterXml)).ifPresent(this::messageParameterBy);
            } catch (IOException e) {
                Tools.error("Restore parameter error!");
                e.printStackTrace(Tools.err);
            }
        });
    }

    /**
     * <mutator>
     * To clear the other parameters of the message
     *
     * @see #updateParametersBy(List)
     */
    void clearMessageParameters();

    /**
     * <mutator>
     * setting up particular parameter's value of the message
     *
     * @param parameter of the message
     * @see #updateParametersBy(List)
     * @see Parameter
     * @see #BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME
     * @see #setDescription(String)
     * @see #BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME
     * @see #setCorrelationID(String)
     * @see #updateMessagePropertyBy(Parameter)
     */
    default void messageParameterBy(final Parameter parameter) {
        // updating the property of the message by restored parameter
        switch (parameter.getName()) {
            case BASE_MESSAGE_DESCRIPTION_PARAMETER_NAME:
                // description parameter is detected
                // if something went wrong, assign to description "Invalid action's description!"
                setDescription(parameter.getValue("Invalid action's description!"));
                break;
            case BASE_MESSAGE_CORRELATION_ID_PARAMETER_NAME:
                // correlation id parameter is detected
                // if something went wrong, assign to correlation id "xxx-xxx!"
                setCorrelationID(parameter.getValue("xxx-xxx!"));
                break;
            default:
                // updating the another message parameter value not description of the message
                updateMessagePropertyBy(parameter);
                break;
        }
    }

    /**
     * <mutator>
     * To update the message property by restored from XML Parameter instance
     *
     * @param parameter the value
     * @see #messageParameterBy(Parameter)
     * @see Parameter
     */
    default void updateMessagePropertyBy(final Parameter parameter) {
        // do nothing by default for basic message
    }

    /**
     * <check-and-update>
     * To check and update message's type from xml
     *
     * @param xml  restored XML of the message
     * @param type expected type of the message
     * @throws IOException if something went wrong
     * @see Element
     * @see MessageType
     * @see #updateBaseBy(Element)
     * @see UnitMessage#BASE_MESSAGE_TYPE_ATTRIBUTE
     * @see #setMessageType(MessageType)
     */
    void checkAndUpdateMessageType(Element xml, MessageType type) throws IOException;

    /**
     * <check-and-update>
     * To check and update message family's type from xml
     *
     * @param xml  restored XML of the message
     * @param type expected type of the message family
     * @throws IOException if something went wrong
     * @see Element
     * @see MessageFamilyType
     * @see #updateBaseBy(Element)
     * @see UnitMessage#BASE_MESSAGE_FAMILY_TYPE_ATTRIBUTE
     * @see #setFamilyType(MessageFamilyType)
     */
    void checkAndUpdateMessageType(final Element xml, final MessageFamilyType type) throws IOException;

    /**
     * <check-and-update>
     * To restore or set up message creation date from xml
     *
     * @param xml restored XML of the message
     * @see Element
     * @see #updateBaseBy(Element)
     * @see UnitMessage#BASE_MESSAGE_WHEN_ATTRIBUTE
     * @see #setDate(long)
     */
    void checkAndUpdateMessageWhen(final Element xml);

    /**
     * <check-and-update>
     * To restore or set up message thread name from xml
     *
     * @param xml restored XML of the message
     * @see Element
     * @see #updateBaseBy(Element)
     * @see UnitMessage#BASE_MESSAGE_WHERE_ATTRIBUTE
     * @see #setThread(String)
     */
    void checkAndUpdateMessageWhere(final Element xml);

    default boolean equals(UnitMessage that) {
        return Objects.equals(getFamilyType(), that.getFamilyType()) &&
                Objects.equals(getDescription(), that.getDescription()) &&
//                        Objects.equals(description, that.description) &&
                Objects.equals(getDate(), that.getDate()) &&
//                Objects.equals(date, that.date) &&
                Objects.equals(getThread(), that.getThread()) &&
//                Objects.equals(threadName, that.threadName) &&
                Objects.equals(getUnitPath(), that.getUnitPath()) &&
//                Objects.equals(unitPath, that.unitPath) &&
                Objects.equals(getCorrelationID(), that.getCorrelationID()) &&
//                Objects.equals(correlationId, that.correlationId) &&
                equalsMessageParameters(this, that);
    }

    static boolean equalsMessageParameters(final UnitMessage thisMessage, final UnitMessage thatMessage) {
        final Iterator<Parameter> thatIterator = thatMessage.messageOtherParameters().iterator();
        final Iterator<Parameter> iterator = thisMessage.messageOtherParameters().iterator();
        while (thatIterator.hasNext() && iterator.hasNext()) {
            if (!Objects.equals(thatIterator.next(), iterator.next())) {
                return false;
            }
        }
        return !thatIterator.hasNext() && !iterator.hasNext();
    }

    static Attribute messageAttribute(String attributeName, MessageFamilyType type) {
        return messageAttribute(attributeName, type == null ? null : type.toString().toLowerCase());
    }

    static Attribute messageAttribute(String attributeName, MessageType type) {
        return messageAttribute(attributeName, type == null ? null : type.toString());
    }

    static Attribute messageAttribute(String attributeName, Date dateTime) {
        return messageAttribute(attributeName, dateTime == null ? null : String.valueOf(dateTime.getTime()));
    }

    static Attribute messageAttribute(String attributeName, String value) {
        return new Attribute(attributeName, value == null ? "" : value);
    }

    /**
     * <listener>
     * <p>Title: Visual CTI Java Telephony Server</p>
     * <p>Description: VisualCTI Applications Server,<br>
     * The listener of dispatched Server's Unit message</p>
     * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
     * <p>Company: Prominic Ukraine Co.</p>
     *
     * @author Sopilnyak Oleg
     * @version 3.2
     * @see UnitMessage
     */
    interface Listener {
        /**
         * <action>
         * to handle the server event
         *
         * @param message the message to handle by listener
         */
        void handleUnitMessage(UnitMessage message);
    }
}
