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
import static org.assertj.core.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.jdom.Attribute;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.connector.link.test.TestFactory;
import org.visualcti.server.core.unit.EngineUnitBuilder;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.exception.ServerUnitException;
import org.visualcti.server.core.unit.message.access.group.AccessPermissionsUser;

public class AbstractLinkFactoryTest {
    String configurationXml =
            "<factory name=\"Testing\" scope=\"test\" package=\"org.visualcti.server.connector.link.test\" class=\"TestFactory\" extends=\"org.visualcti.server.connector.link.Link$Factory\" />" +
                    "\n\n";
    AbstractLinkFactory factory;
    Link link;
    Link.Connection connection;
    Transport transport;
    XmlAware xmlEngine;

    @Before
    public void setUp() throws Exception {
        xmlEngine = new XmlAware() {
        };
        link = mock(Link.class);
        connection = mock(Link.Connection.class);
        transport = mock(Transport.class);
        factory = spy(new AbstractLinkFactory() {
            @Override
            public Class<? extends ServerUnit> getUnitClass() {
                return TestFactory.class;
            }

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

            @Override
            public Link createLink(AccessPermissionsUser userMessagesPermissions) {
                return link;
            }
        });
    }

    @After
    public void tearDown() throws Exception {
        factory.Stop();
        UnitRegistry.clear();
    }

    @Test
    public void shouldGetSecurity() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(true).when(securityFeature).isNeedRegistration();
        doReturn("security/feature").when(securityFeature).getPath();
        UnitRegistry.register(securityFeature);
        factory.Start();
        reset(factory);

        // acting
        ConnectorSecurityFeature security = factory.getSecurity();

        // check the behavior
        verify(factory).isStarted();
        verify(factory).securityFeatureService();
        // check results
        assertThat(security).isSameAs(securityFeature);
    }

    @Test
    public void shouldNotGetSecurity_LinkIsNotStarted() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(true).when(securityFeature).isNeedRegistration();
        doReturn("security/feature").when(securityFeature).getPath();
        UnitRegistry.register(securityFeature);

        // acting
        ConnectorSecurityFeature security = factory.getSecurity();

        // check the behavior
        verify(factory).isStarted();
        verify(factory, never()).securityFeatureService();
        // check results
        assertThat(security).isNull();
    }

    @Test
    public void shouldNotGetSecurity_SecurityFeatureIsNotRegistered() throws IOException {
        // preparing test data
        factory.Start();
        reset(factory);

        // acting
        ConnectorSecurityFeature security = factory.getSecurity();

        // check the behavior
        verify(factory).isStarted();
        verify(factory).securityFeatureService();
        // check results
        assertThat(security).isNull();
    }

    @Test
    public void shouldBuildFactoryFromXML() throws IOException, ServerUnitException {
        // preparing test data
        Element xml = xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes()));

        // acting
        ServerUnit unit = EngineUnitBuilder.getInstance().build(xml);

        // check results
        assertThat(unit).isInstanceOf(AbstractLinkFactory.class);
        assertThat(UnitRegistry.lookup(Link.Factory.class)).isSameAs(unit);
        AbstractLinkFactory factoryUnit = (AbstractLinkFactory) unit;
        assertThat(factoryUnit.getFactoryName()).isEqualTo("Testing");
//        assertThat(factoryUnit.getUnitDescription()).isEqualTo("Test connector");
    }

    @Test
    public void shouldSetXML() throws IOException, DataConversionException {
        // preparing test data
        String wrongFactoryName = "not-test";
        Element xml = xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes()));
        AbstractLinkFactory testFactory = spy(new TestFactory());
        testFactory.setFactoryName(wrongFactoryName);

        // acting
        testFactory.setXML(xml);

        // check the behavior
        verify(testFactory).settingUpBasePart(xml);
        verify(testFactory, atLeastOnce()).ignoredAttribute(any(Attribute.class));
        ArgumentCaptor<Attribute> attributeArgumentCaptor = ArgumentCaptor.forClass(Attribute.class);
        verify(testFactory, atLeastOnce()).applyFor(attributeArgumentCaptor.capture());
        // check results
        assertThat(testFactory.getFactoryName()).isNotEqualTo(wrongFactoryName).isEqualTo("Testing");
        attributeArgumentCaptor.getAllValues().forEach(attribute -> {
            switch (attribute.getName()) {
                case "scope":
                    assertThat(attribute.getValue()).isEqualTo("test");
                    break;
                case "name":
                    assertThat(attribute.getValue()).isEqualTo("Testing");
                    break;
                default:
                    fail("Unknown attribute " + attribute.getName());
            }
        });
        assertThat(factory.asString(testFactory.getXML())).isEqualTo(configurationXml);
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        AbstractLinkFactory testFactory = spy(new TestFactory());
        assertThat(testFactory.getFactoryName()).isNotEqualTo("Test");
        assertThat(testFactory.getUnitDescription()).isNotEqualTo("Test connector");
        testFactory.setFactoryName("Test");
        testFactory.setDescription("Test connector");

        // acting
        Element xml = testFactory.getXML();

        // check the behavior
        verify(testFactory).prepareBaseUnitXML(any(Element.class));
        verify(testFactory).prepareBaseFactoryXML(any(Element.class));
        // check results
        assertThat(xml).isNotNull();
        ServerUnit unit = EngineUnitBuilder.getInstance().build(xml);
        assertThat(unit).isInstanceOf(AbstractLinkFactory.class);
        AbstractLinkFactory factoryUnit = (AbstractLinkFactory) unit;
        assertThat(factoryUnit.getFactoryName()).isEqualTo("Test");
//        assertThat(factoryUnit.getUnitDescription()).isEqualTo("Test connector");
    }

    @Test
    public void shouldEstablishConnection() {
        // preparing test data

        // acting
        Link.Connection connectionEstablished = factory.connectionEstablished();

        // check results
        assertThat(connectionEstablished).isSameAs(connection);
    }

    @Test
    public void shouldCreateTransport() throws IOException {
        // preparing test data
        Link.Connection connection = mock(Link.Connection.class);

        // acting
        Transport openedTransport = factory.createTransport(connection);

        // check results
        assertThat(openedTransport).isSameAs(transport);
    }

    @Test
    public void shouldCreateLink() throws IOException {
        // preparing test data
        AccessPermissionsUser user = mock(AccessPermissionsUser.class);

        // acting
        Link openedLink = factory.createLink(user);

        // check results
        assertThat(openedLink).isSameAs(link);
    }

    @Test
    public void shouldAddLink() throws IOException {
        // preparing test data
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");
        Link mockedLink = mock(Link.class);
        doReturn("TestLink").when(mockedLink).getName();
        doReturn(UUID.randomUUID()).when(mockedLink).getId();

        // acting
        boolean added = factory.add(mockedLink);

        // check the behavior
        verify(factory).addLink(mockedLink);
        verify(mockedLink).setOwner(factory);
        // check results
        assertThat(added).isTrue();
        assertThat(factory.children().toArray()).contains(mockedLink);
    }

    @Test
    public void shouldNotAddLink_NotLink() {
        // preparing test data
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");
        ServerUnit mockedLink = mock(ServerUnit.class);
        doReturn("TestLink").when(mockedLink).getName();

        // acting
        boolean added = factory.add(mockedLink);

        // check the behavior
        verify(factory, never()).addLink(any(Link.class));
        // check results
        assertThat(added).isFalse();
        assertThat(factory.children().toArray()).isEmpty();
    }

    @Test
    public void shouldCloseLink() {
        // preparing test data
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");
        doReturn("TestLink").when(link).getName();
        doReturn(UUID.randomUUID()).when(link).getId();
        factory.add(link);
        assertThat(factory.children().toArray()).contains(link);
        doReturn(factory).when(link).getOwner();
        reset(factory);

        // acting
        factory.closeLink(link);

        // check the behavior
        verify(factory).remove(link);
        verify(factory).getXML();
        // check results
        assertThat(factory.children().toArray()).isEmpty();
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
        assertThat(factory.getFactoryName()).isEqualTo("Testing");
        assertThat(name).isEqualTo("TestingFactory");
    }

    @Test
    public void shouldGetFactoryName() throws IOException, DataConversionException {
        // preparing test data
        assertThat(factory.getFactoryName()).isNull();
        factory.setXML(xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes())));

        // acting
        String factoryName = factory.getFactoryName();

        // check results
        assertThat(factoryName).isEqualTo("Testing");
    }

    @Test
    public void shouldStartFactory() throws IOException {
        // preparing test data
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");

        // acting
        factory.Start();

        // check the behavior
        verify(factory).canStartUnit();
        verify(factory).startUnitRunnable();
        verify(factory).asynchronousTasks();
        // check results
        assertThat(factory.isStarted()).isTrue();
    }

    @Test
    public void shouldStopFactory() throws IOException {
        // preparing test data
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");
        factory.Start();
        assertThat(factory.isStarted()).isTrue();
        assertThat(factory.isStopped()).isFalse();

        // acting
        factory.Stop();

        // check the behavior
        verify(factory).stopUnitRunnable();
        verify(factory).cancelWaitConnection();
        // check results
        assertThat(factory.isStarted()).isFalse();
        assertThat(factory.isStopped()).isTrue();
    }

    @Test
    public void shouldManageLinkConnections() throws IOException {
        // preparing test data
        ConnectorSecurityFeature securityFeature = mock(ConnectorSecurityFeature.class);
        doReturn(true).when(securityFeature).isNeedRegistration();
        doReturn("security/feature").when(securityFeature).getPath();
        UnitRegistry.register(securityFeature);
        //
        AccessPermissionsUser user = mock(AccessPermissionsUser.class);
        doReturn(Optional.of(user)).when(transport).authenticate(securityFeature);
        //
        factory.setFactoryName("Test");
        factory.setDescription("Test connector");
        factory.Start();
        new Thread(() -> {
            try {
                Thread.sleep(100);
                factory.Stop();
            } catch (InterruptedException | IOException e) {
                // doing nothing here
            }
        }).start();
        assertThat(factory.links().toArray()).isEmpty();
        reset(factory);

        // acting
        factory.manageLinkConnections();

        // check the behavior
        verify(factory, atLeast(2)).isStarted();
        verify(factory, atLeastOnce()).connectionEstablished();
        verify(factory, atLeastOnce()).createTransport(connection);
        verify(factory, atLeastOnce()).getSecurity();
        verify(factory, atLeastOnce()).createLink(user);
        verify(link, atLeastOnce()).add(transport);
        verify(factory, atLeastOnce()).add(link);
        verify(link, atLeastOnce()).Start();
        // check results
        assertThat(factory.links().toArray()).contains(link);
    }
}
