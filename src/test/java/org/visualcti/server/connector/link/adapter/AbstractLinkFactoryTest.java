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
package org.visualcti.server.connector.link.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.Executor;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

public class AbstractLinkFactoryTest {
    String configurationXml = "<!--Factory for control the server via system's console-->\n" +
            "<factory name=\"TestFactory\" package=\"org.visualcti.server.connector.streams\" class=\"ConsoleFactory\" extends=\"org.visualcti.server.connector.LinkFactory\">\n" +
            "    System console connector\n" +
            "</factory>\n";
    AbstractLinkFactory factory;
    Link.Connection connection;
    Transport transport;
    XmlAware xmlEngine;

    @Before
    public void setUp() throws Exception {
        xmlEngine = new XmlAware() {
        };
        connection = mock(Link.Connection.class);
        transport = mock(Transport.class);
        factory = spy(new AbstractLinkFactory() {
            @Override
            public Link.Connection connectionEstablished() {
                return connection;
            }

            @Override
            public Executor asynchronousTasks() {
                return mock(Executor.class);
            }

            @Override
            public Transport createTransport(Link.Connection connection) {
                return transport;
            }
        });
    }

    @After
    public void tearDown() throws Exception {
        UnitRegistry.clear();
    }

    @Test
    public void shouldGetSecurity() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(true).when(securityFeature).isNeedRegistration();
        doReturn("security/feature").when(securityFeature).getPath();
        UnitRegistry.register(securityFeature);

        // acting
        ConnectorSecurityFeature security = factory.getSecurity();

        // check results
        assertThat(security).isSameAs(securityFeature);
    }

    @Test
    public void shouldNotGetSecurity_SecurityFeatureIsNotRegistered() {
        // preparing test data

        // acting
        ConnectorSecurityFeature security = factory.getSecurity();

        // check results
        assertThat(security).isNull();
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        Element xml = xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(factory.getFactoryName()).isNull();
        assertThat(factory.getUnitDescription()).isNull();

        // acting
        factory.setXML(xml);

        // check results
        assertThat(factory.getFactoryName()).isEqualTo("TestFactory");
        assertThat(factory.getUnitDescription()).isEqualTo("System console connector");
    }

    @Test
    public void shouldOpenTransport() throws IOException {
        // preparing test data
        AccessPermissionsUser user = mock(AccessPermissionsUser.class);
        Link.Connection connection = mock(Link.Connection.class);
//        doReturn(Optional.of(user)).when(factory).au;

        // acting
        Transport openedTransport = factory.createTransport(connection);

        // check results
        assertThat(openedTransport).isSameAs(transport);
    }

    @Test
    public void openLink() {
    }

    @Test
    public void closeLink() {
    }

    @Test
    public void shouldGetType() {
        // preparing test data

        // acting
        String name = factory.getType();

        // check results
        assertThat(name).isEqualTo("[service]");
    }

    @Test
    public void shouldGetName() throws IOException, DataConversionException {
        // preparing test data
        factory.setXML(xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes())));

        // acting
        String name = factory.getName();

        // check results
        assertThat(factory.getFactoryName()).isEqualTo("TestFactory");
        assertThat(name).isEqualTo("TestFactoryConnector");
    }

    @Test
    public void shouldGetFactoryName() throws IOException, DataConversionException {
        // preparing test data
        assertThat(factory.getFactoryName()).isNull();
        factory.setXML(xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes())));

        // acting
        String name = factory.getFactoryName();

        // check results
        assertThat(name).isEqualTo("TestFactory");
    }

    @Test
    public void start() {
    }

    @Test
    public void stop() {
    }
}