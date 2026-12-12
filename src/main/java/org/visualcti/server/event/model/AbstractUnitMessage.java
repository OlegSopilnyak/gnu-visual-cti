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
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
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
    private transient String unitPath = "Unknown";
    // correlation ID of the unit message
    private transient String correlationId = "_";
    // the optional parameters associated with the message
    protected transient Map<String, Parameter> parameters = new ConcurrentHashMap<>();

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
     * @return reference to the message
     */
    @Override
    public UnitMessage setFamilyType(MessageFamilyType messageFamilyType) {
        this.familyType = messageFamilyType;
        return this;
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
     * @return reference to the message
     */
    @Override
    public UnitMessage setDescription(String description) {
        this.description = description;
        return this;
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
     * @return reference to the message
     */
    @Override
    public UnitMessage setDate(long dateTime) {
        this.date = dateTime < 0 ? null : new Date(dateTime);
        return this;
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
     * @return reference to the message
     */
    @Override
    public UnitMessage setThread(String threadName) {
        this.threadName = threadName;
        return this;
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
     * @return reference to the message
     */
    @Override
    public UnitMessage setUnitPath(String unitPath) {
        this.unitPath = unitPath;
        return this;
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
     * @return reference to the message
     */
    @Override
    public UnitMessage setCorrelationID(String correlationId) {
        this.correlationId = correlationId;
        return this;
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

    /**
     * Compares the argument to the receiver, and answers true
     * if they represent the <em>same</em> object using a class
     * specific comparison. The implementation in Object answers
     * true only if the argument is the exact same object as the
     * receiver (==).
     *
     * @param o Object
     *          the object to compare with this object.
     * @return boolean
     * <code>true</code>
     * if the object is the same as this object
     * <code>false</code>
     * if it is different from this object.
     * @see #hashCode
     */
    @Override
    public boolean equals(Object o) {
        return o instanceof AbstractUnitMessage && equals((AbstractUnitMessage) o);
    }

    public boolean equals(final AbstractUnitMessage that) {
        return
                Objects.equals(familyType, that.familyType) &&
                        Objects.equals(description, that.description) &&
                        Objects.equals(date, that.date) &&
                        Objects.equals(threadName, that.threadName) &&
                        Objects.equals(unitPath, that.unitPath) &&
                        Objects.equals(correlationId, that.correlationId) &&
                        equalsMessageParameters(that);
    }

    private boolean equalsMessageParameters(final AbstractUnitMessage that) {
        final Iterator<Parameter> thatIterator = that.messageOtherParameters().iterator();
        final Iterator<Parameter> iterator = messageOtherParameters().iterator();
        while (thatIterator.hasNext() && iterator.hasNext()) {
            if (!Objects.equals(thatIterator.next(), iterator.next())) {
                return false;
            }
        }
        return !thatIterator.hasNext() && !iterator.hasNext();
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
                ", type=" + getMessageType().name() +
                ", subType=" + getFamilyType().name() +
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
        final MessageType messageType = MessageType.byName(typeName);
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
    public void checkAndUpdateMessageWhere(Element xml) {
        final String where = xml.getAttributeValue(BASE_MESSAGE_WHERE_ATTRIBUTE);
        setThread(where == null ? Thread.currentThread().getName() : where.trim());
    }

// private methods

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
        restore(stream);
    }
}
