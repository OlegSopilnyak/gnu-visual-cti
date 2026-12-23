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

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.jdom.Element;
import org.visualcti.server.Parameter;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.MessageType;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.util.Tools;

/**
 * <prototype>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Abstract Implementation: The Server's Unit activity basic message</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see UnitMessage
 */
@SuppressWarnings("unchecked")
abstract class AbstractUnitMessage implements UnitMessage {
    // messages family type of the message
    private transient MessageFamilyType familyType;
    // description of the message
    private transient String description = "";
    // date-time, when action has happened
    private transient Date date;
    // thread name, where the action has happened
    private transient String threadName = "";
    // Path of ServerUnit in UnitRegistry
    private transient String unitPath = NO_UNIT_PATH;
    // correlation ID of the unit message
    private transient String correlationId = NO_CORRELATION_ID;
    // the optional parameters associated with the message
    protected transient Map<String, Parameter> parameters = new ConcurrentHashMap<>();

    {
        // initializing attributes as message's parameters
        setDescription("");
        setCorrelationID(NO_CORRELATION_ID);
    }

    /**
     * <accessor>
     * To get the messages family type of the message
     *
     * @return type of the unit's action message
     * @see MessageFamilyType
     */
    @Override
    public MessageFamilyType getFamilyType() {
        return familyType;
    }

    /**
     * <mutator>
     * To set up the messages family type of the message
     *
     * @param messageFamilyType new value of message's family type
     * @param <T>               the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setFamilyType(MessageFamilyType messageFamilyType) {
        this.familyType = messageFamilyType;
        return UnitMessage.super.setFamilyType(messageFamilyType);
    }

    /**
     * <accessor>
     * To get the description
     *
     * @return description of the unit's action message
     */
    @Override
    public String getDescription() {
        return description;
    }

    /**
     * <mutator>
     * To set up the description
     *
     * @param description new value of the unit's action message
     * @param <T>         the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setDescription(String description) {
        this.description = description;
        return UnitMessage.super.setDescription(description);
    }

    /**
     * <accessor>
     * The date-time, when action has happened
     *
     * @return the value
     */
    @Override
    public Date getDate() {
        return date;
    }

    /**
     * <mutator>
     * To set up the date-time, when action has happened
     *
     * @param dateTime new value of message's date-time
     * @param <T>      the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setDate(long dateTime) {
        this.date = dateTime < 0 ? null : new Date(dateTime);
        return (T) this;
    }

    /**
     * <accessor>
     * The name of Thread, where the action has happened
     *
     * @return the value
     * @see Thread#currentThread()
     * @see Thread#getName()
     */
    @Override
    public String getThread() {
        return threadName;
    }

    /**
     * <mutator>
     * To set up the name of Thread, where the action has happened
     *
     * @param threadName new value of message's name of thread
     * @param <T>        the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setThread(String threadName) {
        this.threadName = threadName;
        return (T) this;
    }

    /**
     * <accesor>
     * To get access to Path of ServerUnit in UnitRegistry
     *
     * @return the unit-path associated with message
     */
    @Override
    public String getUnitPath() {
        return unitPath;
    }

    /**
     * <mutator>
     * To set up the Path of ServerUnit in UnitRegistry
     *
     * @param unitPath new value of message's unit-path
     * @param <T>      the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setUnitPath(String unitPath) {
        this.unitPath = unitPath;
        return (T) this;
    }

    /**
     * <accessor>
     * To get the correlation ID of the message
     * Uses in general for correlation request/response/error/event unit's activity
     *
     * @return current message correlation ID
     */
    @Override
    public String getCorrelationID() {
        return correlationId;
    }

    /**
     * <mutator>
     * To set up the correlation ID of the message
     *
     * @param correlationId new value of the correlation ID
     * @param <T>           the type of target message
     * @return reference to the message
     */
    @Override
    public <T extends UnitMessage> T setCorrelationID(String correlationId) {
        this.correlationId = correlationId;
        return UnitMessage.super.setCorrelationID(correlationId);
    }

    /**
     * <accessor>
     * To get all parameters of the message
     *
     * @return stream of parameters
     * @see Stream
     * @see Parameter
     */
    @Override
    public Stream<Parameter> messageOtherParameters() {
        return parameters.values().stream().sorted(Comparator.comparing(Parameter::getName));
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
    @Override
    public <T extends UnitMessage> T setParameter(final Parameter messageParameter) {
        final String key = messageParameter.directionAsString() + "::" + messageParameter.getName();
        parameters.put(key, messageParameter);
        return (T) this;
    }

    /**
     * <mutator>
     * To remove the parameter from the message
     *
     * @param parameterName the parameter name to remove from the message
     * @see #setParameter(Parameter)
     */
    @Override
    public void removeParameter(final String parameterName) {
        parameters.remove(parameterName);
    }

    /**
     * <mutator>
     * To clear the other parameters of the message
     *
     * @see #updateParametersBy(List)
     */
    @Override
    public void clearMessageParameters() {
        parameters.clear();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AbstractUnitMessage && equals((AbstractUnitMessage) o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(familyType, description, date, threadName, unitPath);
    }

    @Override
    public String toString() {
        return "{" +
                "date=" + getDate() +
                ", thread=" + getThread() +
                ", type=" + type(getMessageType()) +
                ", subType=" + type(getFamilyType()) +
                ", description='" + getDescription() + '\'' +
                ", unitPath='" + getUnitPath() + '\'' +
                '}';
    }

    /**
     * <check-and-update>
     * To check and update basic attribute values of the message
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
    @Override
    public void checkAndUpdateMessageType(final Element xml, final MessageType type) throws IOException {
        final String typeName = xml.getAttributeValue(BASE_MESSAGE_TYPE_ATTRIBUTE);
        final MessageType messageType = MessageType.of(typeName);
        if (type != null && type != messageType) {
            Tools.error("Message type '" + typeName + "' is invalid!");
            throw new IOException("XML document not for the " + type);
        } else {
            setMessageType(messageType);
        }
    }

    /**
     * <check-and-update>
     * To check and update message family's type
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
    @Override
    public void checkAndUpdateMessageType(final Element xml, final MessageFamilyType type) throws IOException {
        final String typeName = xml.getAttributeValue(BASE_MESSAGE_FAMILY_TYPE_ATTRIBUTE);
        final MessageFamilyType messageType = MessageFamilyType.of(typeName);
        if (type != null && type != messageType) {
            Tools.error("Message family type '" + typeName + "' is invalid!");
            throw new IOException("Invalid message family type [" + typeName + "]");
        } else {
            setFamilyType(messageType);
        }
    }

    /**
     * <check-and-update>
     * To set up message creation date
     *
     * @param xml restored XML of the message
     * @see UnitMessage#BASE_MESSAGE_WHEN_ATTRIBUTE
     * @see Element
     * @see #updateBaseBy(Element)
     * @see #setDate(long)
     */
    @Override
    public void checkAndUpdateMessageWhen(final Element xml) {
        final String whenTime = xml.getAttributeValue(BASE_MESSAGE_WHEN_ATTRIBUTE);
        setDate(whenTime == null || whenTime.trim().isEmpty() ? -1L : Long.parseLong(whenTime));
    }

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
    @Override
    public void checkAndUpdateMessageWhere(final Element xml) {
        final String where = xml.getAttributeValue(BASE_MESSAGE_WHERE_ATTRIBUTE);
        setThread(where == null ? Thread.currentThread().getName() : where.trim());
    }

    /// private methods
    private static String type(MessageType type) {
        return type == null ? null : type.name();
    }

    private static String type(MessageFamilyType type) {
        return type == null ? null : type.name();
    }

    /**
     * Calling during Java serialization
     *
     * @param stream output stream to serialize the object
     * @throws IOException if something went wrong
     * @see Serializable
     * @see ObjectOutputStream
     * @see UnitMessage#store(OutputStream)
     */
    private void writeObject(ObjectOutputStream stream) throws IOException {
        stream.defaultWriteObject();
        // saving the message as XML bytes to output stream
        store(stream);
    }

    /**
     * Calling during Java deserialization
     *
     * @param stream input stream to bytes of serialized object
     * @throws IOException            if something went wrong
     * @throws ClassNotFoundException if in serialized bytes exists reference to unknown object type(class)
     * @see Serializable
     * @see ObjectInputStream
     * @see UnitMessage#restore(InputStream)
     */
    private void readObject(ObjectInputStream stream) throws IOException, ClassNotFoundException {
        stream.defaultReadObject();
        // restoring the message from the input stream
        parameters = new ConcurrentHashMap<>();
        restore(stream);
    }
}
