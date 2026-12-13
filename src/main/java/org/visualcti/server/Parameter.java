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
package org.visualcti.server;

import java.io.IOException;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.apache.soap.encoding.soapenc.Base64;
import org.jdom.Attribute;
import org.jdom.Element;
import org.visualcti.server.core.unit.message.UnitMessage;

/**
 * <prototype>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * The parameter of Server's Unit command requset/response</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see UnitMessage#messageOtherParameters()
 */
public class Parameter {
    // The name of XML's root
    public static final String ROOT_ELEMENT_NAME = "parameter";
    // xml-attributes names
    public static final String PARAMETER_DIRECTION_ATTRIBUTE_NAME = "direction";
    public static final String PARAMETER_TYPE_ATTRIBUTE_NAME = "type";
    public static final String PARAMETER_NAME_ATTRIBUTE_NAME = "name";
    public static final String PARAMETER_ROOT_NAME_ATTRIBUTE_NAME = "root";
    public static final String PARAMETER_VALUE_ATTRIBUTE_NAME = "value";

    // The enumeration of parameter direction
    public enum Direction {
        // parameter direction's type is input
        IN("input"),
        // parameter direction's type is output
        OUT("output");

        // the name of the direction
        final String name;

        Direction(String name) {
            this.name = name;
        }

        public String asString() {
            return name;
        }

        static Direction of(final String name, final Direction defaultDirection) {
            return Stream.of(values())
                    .filter(direction -> direction.name.equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(defaultDirection);
        }
    }

    // The enumeration of parameter type values
    public enum Type {
        // type of the parameter value is String
        STRING("string"),
        // type of the parameter value is Number
        NUMBER("number"),
        // type of the parameter value is DateTime
        DATE("date"),
        // type of the parameter value is Boolean
        BOOLEAN("boolean"),
        // type of the parameter value is XML's Element
        XML("xml"),
        // type of the parameter value is byte[]
        RAW("bytes");

        // the name of the parameter type
        final String name;

        Type(String name) {
            this.name = name;
        }

        public String asString() {
            return name;
        }

        static Type of(final String name) {
            return Stream.of(values())
                    .filter(type -> type.name.equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null);
        }
    }

    // the attribute of the direction of the parameter
    private transient Direction direction = Direction.IN;
    // the attribute of the value's type of the parameter
    private transient Type type;
    // the attribute of the name of the parameter
    private transient String name;
    // the attribute of the value of the parameter
    private transient Object value;

    /**
     * <accessor>
     * To get the name of the parameter
     *
     * @return the value
     */
    public final String getName() {
        return name;
    }

    /**
     * <accessor>
     * To get the type of the parameter
     *
     * @return the value
     * @see Type
     */
    public final Type getType() {
        return type;
    }

    /**
     * <accessor>
     * to get the parameter's direction as string
     *
     * @return parameter's direction as string
     */
    public final String directionAsString() {
        return direction == null ? "unknown" : direction.asString();
    }

    /**
     * <accessor>
     * is this is input parameter
     *
     * @return true if this is input parameter
     */
    public final boolean isInput() {
        return direction == Direction.IN;
    }

    /**
     * <accessor>
     * is this is output parameter
     *
     * @return true if this is output parameter
     */
    public final boolean isOutput() {
        return direction == Direction.OUT;
    }

    /**
     * <mutator>
     * To set up parameter as input
     *
     * @return the parameter's itself
     */
    public final Parameter input() {
        this.direction = Direction.IN;
        return this;
    }

    /**
     * <mutator>
     * To set up parameter as output
     *
     * @return the parameter's itself
     */
    public final Parameter output() {
        this.direction = Direction.OUT;
        return this;
    }

    /**
     * <accessor>
     * To get parameter's value as pure Object
     *
     * @return the parameter value's value
     */
    public final Object getValue() {
        return value;
    }

    /**
     * <accessor>
     * To get parameter's value as XML or default value
     *
     * @param defaultValue default value
     * @return the parameter value's value
     * @see Element
     * @see Type#XML
     */
    public final Element getValue(final Element defaultValue) {
        return valueOf(Type.XML, Element.class, defaultValue);
    }

    /**
     * <accessor>
     * To get parameter's value as String or default value
     *
     * @param defaultValue default value
     * @return the parameter value's value
     * @see String
     * @see Type#STRING
     */
    public final String getValue(final String defaultValue) {
        return valueOf(Type.STRING, String.class, defaultValue);
    }

    /**
     * <accessor>
     * To get parameter's value as Integer or default value
     *
     * @param defaultValue default value
     * @return the parameter value's value
     * @see Integer
     * @see Type#NUMBER
     */
    public final int getValue(final int defaultValue) {
        return valueOf(Type.NUMBER, Number.class, defaultValue).intValue();
    }

    /**
     * <accessor>
     * To get parameter's value as Long or default value
     *
     * @param defaultValue default value
     * @return the parameter value's value
     * @see Long
     * @see Type#NUMBER
     */
    public final long getValue(final long defaultValue) {
        return valueOf(Type.NUMBER, Number.class, defaultValue).longValue();
    }

    public final double getValue(final double defaultValue) {
        return valueOf(Type.NUMBER, Number.class, defaultValue).doubleValue();
    }

    public final Date getValue(final Date defaultValue) {
        return valueOf(Type.DATE, Date.class, defaultValue);
    }

    public final boolean getValue(final boolean defaultValue) {
        return valueOf(Type.BOOLEAN, Boolean.class, defaultValue);
    }

    public final byte[] getValue(final byte[] defaultValue) {
        return valueOf(Type.RAW, byte[].class, defaultValue);
    }

    /**
     * <builder>
     * To make the parameter from parameter name and value
     *
     * @param name  the name of the parameter
     * @param value the value of the parameter
     * @return built parameter instance
     */
    public static Parameter of(final String name, final Object value) {
        if (value == null) {
            // unacceptable value (null)
            throw new IllegalArgumentException("value cannot be null");
        } else if (value instanceof String) {
            return new Parameter(name, Type.STRING, ((String)value).trim());
        } else if (value instanceof Number) {
            return new Parameter(name, Type.NUMBER, value);
        } else if (value instanceof Boolean) {
            return new Parameter(name, Type.BOOLEAN, value);
        } else if (value instanceof Element) {
            return new Parameter(name, Type.XML, ((Element) value).clone());
        } else if (value instanceof Date) {
            return new Parameter(name, Type.DATE, value);
        } else if (value instanceof byte[]) {
            return new Parameter(name, Type.RAW, value);
        } else {
            // unacceptable value (unknown value type)
            throw new IllegalArgumentException("Unknown value type: " + value.getClass().getName());
        }
    }

    /**
     * to restore parameter from XML
     */
    public static Parameter restore(final Element xml) throws IOException {
        return xml == null || !Objects.equals(ROOT_ELEMENT_NAME, xml.getName())
                // wrong xml to restore
                ? null
                // correct xml to restore
                : new Parameter("", null, new Object()).setXML(xml);
    }

    /**
     * <transport>
     * to present parameter as XML
     *
     * @return built xml-element
     */
    public Element getXML() {
        // to make the XML element "parameter"
        final Element xml = new Element(ROOT_ELEMENT_NAME)
                .setAttribute(new Attribute(PARAMETER_NAME_ATTRIBUTE_NAME, name))
                .setAttribute(new Attribute(PARAMETER_TYPE_ATTRIBUTE_NAME, type.asString()))
                .setAttribute(new Attribute(PARAMETER_DIRECTION_ATTRIBUTE_NAME, direction.asString()));
        // building the XML element according to the type of the parameter
        switch (type) {
            case DATE:
                // storing DateTime value of the parameter
                return Optional.ofNullable(value)
                        .filter(Date.class::isInstance).map(Date.class::cast)
                        .map(date -> xml.setText(String.valueOf(date.getTime())))
                        .orElse(xml.setText(String.valueOf(value)));
            case RAW:
                // storing raw data (bytes array)
                return Optional.ofNullable(value)
                        .filter(byte[].class::isInstance).map(byte[].class::cast)
                        .map(bytesArray -> xml.setText(Base64.encode(bytesArray)))
                        .orElse(xml.setText(String.valueOf(value)));
            case XML:
                // storing value as xml-element
                return Optional.ofNullable(value)
                        .filter(Element.class::isInstance).map(Element.class::cast)
                        .map(xmlValue -> xml
                                // storing the name of embedded xml-element
                                .setAttribute(new Attribute(PARAMETER_ROOT_NAME_ATTRIBUTE_NAME, xmlValue.getName()))
                                // storing the body of embedded xml-element
                                .addContent((Element) xmlValue.clone())
                        )
                        .orElse(xml.setText(String.valueOf(value)));
            default:
                return xml.setText(String.valueOf(value));
        }
    }

    /**
     * <transport>
     * to restore parameter from XML
     */
    public Parameter setXML(Element xml) throws IOException {
        if (xml == null || !ROOT_ELEMENT_NAME.equals(xml.getName())) {
            // wrong xml to restore
            throw new IOException("Invalid Parameter's XML!");
        }
        // to solve the base attributes
        this.name = xml.getAttributeValue(PARAMETER_NAME_ATTRIBUTE_NAME);
        this.type = Type.of(xml.getAttributeValue(PARAMETER_TYPE_ATTRIBUTE_NAME));
        final String xmlText = xml.getText().trim();
        final String xmlAttributeValue = xml.getAttributeValue(PARAMETER_VALUE_ATTRIBUTE_NAME);
        // prepare the parameter's value by default
        final String valueAsString = xmlAttributeValue == null ? xmlText : xmlAttributeValue;
        // solving the value by parameter type
        if (type != null) {
            switch (type) {
                case STRING:
                    // string type
                    value = valueAsString;
                    break;
                case NUMBER:
                    // number type
                    value = new Double(valueAsString);
                    break;
                case BOOLEAN:
                    // boolean type
                    value = Boolean.valueOf(valueAsString);
                    break;
                case DATE:
                    // date-time type
                    value = new Date(Long.parseLong(valueAsString));
                    break;
                case XML:
                    // embedded xml-element type
                    Optional.ofNullable(xml.getAttributeValue(PARAMETER_ROOT_NAME_ATTRIBUTE_NAME))
                            .filter(Objects::nonNull).map(xml::getChild).filter(Objects::nonNull)
                            .ifPresent(element -> value = element.clone());
                    break;
                case RAW:
                    // raw bytes array type
                    value = Base64.decode(valueAsString);
                    break;
                default:
                    // unknown type, assigning STRING type
                    type = Type.STRING;
                    value = valueAsString;
                    break;
            }
        } else {
            // unknown type, type is STRING
            type = Type.STRING;
            value = valueAsString;
        }
        // solving the direction
        direction = Direction.of(xml.getAttributeValue(PARAMETER_DIRECTION_ATTRIBUTE_NAME), Direction.IN);
        return this;
    }

    /**
     * To translate the parameter to the String
     * like this:
     * {=> name(type) = value}
     * parameter's direction ("=>" input, "<=" output)
     */
    public final String toString() {
        return "{" +
                (isInput() ? "=>" : "<=") +
                " " + name + "(" + type.asString() + ")" + " = " + value +
                "}";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Parameter && equals((Parameter) o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, direction, value);
    }

    /// private methods
    // to check with another parameter
    private boolean equals(final Parameter that) {
        return Objects.equals(name, that.name) &&
                Objects.equals(type, that.type) &&
                Objects.equals(direction, that.direction) &&
                Objects.equals(value, that.value);
    }

    // to get the parameter value with proper type
    private <T> T valueOf(final Type valueType, final Class<T> clazz, T defaultValue) {
        return Optional.ofNullable(value).filter(x -> valueType == type)
                .filter(clazz::isInstance).map(clazz::cast)
                .orElse(defaultValue);
    }

    /**
     * <constructor>
     *
     * @param name  the name of the parameter
     * @param type  the type of the parameter
     * @param value the value of the parameter
     */
    private Parameter(final String name, final Type type, final Object value) {
        this.name = name;
        this.type = type;
        this.value = value;
    }
}
