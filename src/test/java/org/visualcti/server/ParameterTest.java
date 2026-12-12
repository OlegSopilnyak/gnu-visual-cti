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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.spy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Date;
import org.apache.soap.encoding.soapenc.Base64;
import org.jdom.Attribute;
import org.jdom.Element;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.XmlAware;

public class ParameterTest {
    String parameterName = "parameter-name";
    Parameter.Type type = Parameter.Type.STRING;
    String value = "parameter-value";
    Parameter parameter;
    XmlAware xmlEngine;

    @Before
    public void setUp() throws Exception {
        parameter = spy(Parameter.of(parameterName, value));
        xmlEngine = new XmlAware() {
        };
    }

    @Test
    public void shouldGetName() {
        // preparing test data

        // acting
        String name = parameter.getName();

        // check the behavior
        // check results
        assertThat(parameterName).isEqualTo(name);
    }

    @Test
    public void shouldGetType() {
        // preparing test data

        // acting
        Parameter.Type parameterType = parameter.getType();

        // check the behavior
        // check results
        assertThat(parameterType).isSameAs(type);
    }

    @Test
    public void shouldGetDirectionAsString() {
        // preparing test data

        // acting
        String parameterDirection = parameter.directionAsString();

        // check the behavior
        // check results
        assertThat(parameterDirection).isEqualTo("input");
    }

    @Test
    public void shouldUpdateDirectionToInput() {
        // preparing test data
        parameter.output();
        assertThat(parameter.isInput()).isFalse();

        // acting
        Parameter param = parameter.input();

        // check the behavior
        // check results
        assertThat(param).isSameAs(parameter);
        assertThat(param.isInput()).isTrue();
    }

    @Test
    public void shouldUpdateDirectionToOutput() {
        // preparing test data
        assertThat(parameter.isOutput()).isFalse();

        // acting
        Parameter param = parameter.output();

        // check the behavior
        // check results
        assertThat(param).isSameAs(parameter);
        assertThat(param.isOutput()).isTrue();
    }

    @Test
    public void shouldGetObjectValue() {
        // preparing test data

        // acting
        Object parameterValue = parameter.getValue();

        // check the behavior
        // check results
        assertThat(parameterValue).isSameAs(value);
    }

    @Test
    public void shouldGetXmlElementValue() {
        // preparing test data
        Element element = new Element("parameter");
        Parameter par = spy(Parameter.of("param", element));

        // acting
        Element parameterValue = par.getValue(new Element("value"));

        // check the behavior
        // check results
        assertThat(parameterValue.getName()).isEqualTo("parameter");
    }

    @Test
    public void shouldNotGetXmlElementValue_WrongType() {
        // preparing test data

        // acting
        Element parameterValue = parameter.getValue(new Element("value"));

        // check the behavior
        // check results
        assertThat(parameterValue.getName()).isEqualTo("value");
        assertThat(parameter.getValue("val")).isEqualTo(value);
    }

    @Test
    public void shouldGetStringValue() {
        // preparing test data

        // acting
        String parameterValue = parameter.getValue("value");

        // check the behavior
        // check results
        assertThat(parameterValue).isNotEqualTo("value");
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldNotGetStringValue_WrongType() {
        // preparing test data
        Element element = new Element("parameter");
        Parameter par = spy(Parameter.of("param", element));

        // acting
        String parameterValue = par.getValue("value");

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo("value");
    }

    @Test
    public void shouldNotGetIntegerValue() {
        // preparing test data
        int value = 10;
        Parameter par = spy(Parameter.of("param", value));

        // acting
        int parameterValue = par.getValue(0);

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldNotGetLongValue() {
        // preparing test data
        long value = 10;
        Parameter par = spy(Parameter.of("param", value));

        // acting
        long parameterValue = par.getValue(0);

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldNotGetDoubleValue() {
        // preparing test data
        double value = 10;
        Parameter par = spy(Parameter.of("param", value));

        // acting
        double parameterValue = par.getValue(0.0);

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldNotGetDateValue() {
        // preparing test data
        Date value = new Date();
        Parameter par = spy(Parameter.of("param", value));

        // acting
        Date parameterValue = par.getValue(new Date(0));

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldNotGetBooleanValue() {
        // preparing test data
        Parameter par = spy(Parameter.of("param", true));

        // acting
        boolean parameterValue = par.getValue(false);

        // check the behavior
        // check results
        assertThat(parameterValue).isTrue();
    }

    @Test
    public void shouldNoptGetBytesValue() {
        // preparing test data
        byte[] value = "value".getBytes();
        Parameter par = spy(Parameter.of("param", value));

        // acting
        byte[] parameterValue = par.getValue("val".getBytes());

        // check the behavior
        // check results
        assertThat(parameterValue).isEqualTo(value);
    }

    @Test
    public void shouldBuildParameterOfSeveralValues() {
        // preparing test data
        Element xmlValue = new Element("xml");
        String stringValue = String.valueOf(value);
        int integerValue = 10;
        long longValue = 100L;
        double doubleValue = 10.05;
        Date dateValue = new Date();
        boolean booleanValue = true;
        byte[] rawValue = "value".getBytes();
        Parameter xmlParameter = spy(Parameter.of("param", xmlValue));
        Parameter stringParameter = spy(Parameter.of("param", stringValue));
        Parameter integerParameter = spy(Parameter.of("param", integerValue));
        Parameter longParameter = spy(Parameter.of("param", longValue));
        Parameter doubleParameter = spy(Parameter.of("param", doubleValue));
        Parameter dateParameter = spy(Parameter.of("param", dateValue));
        Parameter rawParameter = spy(Parameter.of("param", rawValue));
        Parameter booleanParameter = spy(Parameter.of("param", booleanValue));

        // acting

        // check the behavior
        // check results
        assertThat(xmlParameter.getValue(new Element("val")).getName()).isEqualTo(xmlValue.getName());
        assertThat(stringParameter.getValue()).isEqualTo(stringValue);
        assertThat(integerParameter.getValue()).isEqualTo(integerValue);
        assertThat(longParameter.getValue()).isEqualTo(longValue);
        assertThat(doubleParameter.getValue()).isEqualTo(doubleValue);
        assertThat(dateParameter.getValue()).isEqualTo(dateValue);
        assertThat(rawParameter.getValue()).isEqualTo(rawValue);
        assertThat(booleanParameter.getValue()).isEqualTo(booleanValue);
    }

    @Test
    public void shouldRestoreSeveralValues() throws IOException {
        // preparing test data
        Element parameterXml = new Element("parameter")
                .setAttribute(new Attribute("name", "param-name"))
                .setAttribute(new Attribute("direction", "input"));
        Element xmlValue = new Element("xml");
        String stringValue = String.valueOf(value);
        int integerValue = 10;
        long longValue = 100L;
        double doubleValue = 10.05;
        Date dateValue = new Date();
        boolean booleanValue = true;
        byte[] rawValue = "value".getBytes();
        Parameter xmlParameter = Parameter.restore(parameterXml.setAttribute("type", "xml")
                .setAttribute("root", xmlValue.getName())
                .addContent(xmlValue));
        Parameter stringParameter = Parameter.restore(parameterXml.setAttribute("type", "string")
                .setText(stringValue));
        Parameter integerParameter = Parameter.restore(parameterXml.setAttribute("type", "number")
                .setText(String.valueOf(integerValue)));
        Parameter longParameter = Parameter.restore(parameterXml.setAttribute("type", "number")
                .setText(String.valueOf(longValue)));
        Parameter doubleParameter = Parameter.restore(parameterXml.setAttribute("type", "number")
                .setText(String.valueOf(doubleValue)));
        Parameter dateParameter = Parameter.restore(parameterXml.setAttribute("type", "date")
                .setText(String.valueOf(dateValue.getTime())));
        Parameter rawParameter = Parameter.restore(parameterXml.setAttribute("type", "bytes")
                .setText(Base64.encode(rawValue)));
        Parameter booleanParameter = Parameter.restore(parameterXml.setAttribute("type", "boolean")
                .setText(String.valueOf(booleanValue)));

        // acting

        // check the behavior
        // check results
        assertThat(xmlParameter.getValue(new Element("val")).getName()).isEqualTo(xmlValue.getName());
        assertThat(stringParameter.getValue()).isEqualTo(stringValue);
        assertThat(integerParameter.getValue(0)).isEqualTo(integerValue);
        assertThat(longParameter.getValue(0L)).isEqualTo(longValue);
        assertThat(doubleParameter.getValue()).isEqualTo(doubleValue);
        assertThat(dateParameter.getValue()).isEqualTo(dateValue);
        assertThat(rawParameter.getValue("".getBytes())).isEqualTo(rawValue);
        assertThat(booleanParameter.getValue()).isEqualTo(booleanValue);
    }

    @Test
    public void shouldGetParameterXML() throws IOException {
        // preparing test data
        String stringParameterXmlValue = "<parameter name=\"parameter-name\" type=\"string\" direction=\"input\">parameter-value</parameter>";

        // acting
        Element parameterXml = parameter.getXML();

        // check the behavior
        // check results
        assertThat(xmlEngine.asString(parameterXml).trim()).isEqualTo(stringParameterXmlValue);
    }

    @Test
    public void shouldSetParameterXML() throws IOException {
        // preparing test data
        String stringParameterXmlValue = "<parameter name=\"parameter-name\" type=\"string\" direction=\"output\">parameter-value</parameter>";
        Parameter par = Parameter.of("boolean-parameter", true);
        assertThat(par.getName()).isEqualTo("boolean-parameter");
        assertThat(par.getType()).isEqualTo(Parameter.Type.BOOLEAN);
        assertThat(par.getValue()).isEqualTo(Boolean.TRUE);
        assertThat(par.isInput()).isTrue();

        // acting
        par.setXML(xmlEngine.load(new ByteArrayInputStream(stringParameterXmlValue.getBytes())));

        // check the behavior
        // check results
        assertThat(par.getName()).isEqualTo("parameter-name");
        assertThat(par.getType()).isEqualTo(Parameter.Type.STRING);
        assertThat(par.getValue()).isEqualTo("parameter-value");
        assertThat(par.isInput()).isFalse();
        assertThat(par.isOutput()).isTrue();
    }
}