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
package org.visualcti.server.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.jdom.Element;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.XmlAware;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.core.unit.EngineUnitBuilder;
import org.visualcti.server.core.unit.RunnableServerUnit;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.exception.ServerUnitException;
import org.visualcti.server.service.Service;

public class ServerConnectorSecurityServiceTest {
    String configurationXml = "<service>\n" +
            "  <!-- Server's connectors security manager service -->\n" +
            "  <SecurityManager package=\"org.visualcti.server.service.security\" class=\"ServerConnectorSecurityService\" extends=\"org.visualcti.server.service.Service\">\n" +
            "    <builder package=\"org.visualcti.server.service.security\" class=\"ServerConnectorSecurityService\" method=\"getInstance\" />\n" +
            "    <parameter name=\"url\" type=\"string\" value=\"file:./conf/ServerSecurity.xml\" />\n" +
            "  </SecurityManager>\n" +
            "</service>\n\n";
    XmlAware xmlEngine;
    ServerConnectorSecurityService securityService;

    @Before
    public void setUp() throws Exception {
        xmlEngine = new XmlAware() {
        };
        securityService = ServerConnectorSecurityService.getInstance();
        securityService.resetUnitPath();
    }

    @After
    public void tearDown() throws Exception {
        securityService.Stop();
        UnitRegistry.clear();
    }

    @Test
    public void shouldGetServiceInstance() {
        // preparing test data

        // acting
        ServerConnectorSecurityService service = ServerConnectorSecurityService.getInstance();

        // check results
        assertThat(service).isSameAs(securityService);
    }

    @Test
    public void shouldGetUnitType() {
        // preparing test data

        // acting
        String type = securityService.getType();

        // check results
        assertThat(type).isEqualTo("[secret-service]");
    }

    @Test
    public void shouldBuildServiceFromXml() throws IOException, ServerUnitException {
        // preparing test data
        Element xml = xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(xml).isNotNull();
        Element serviceXml = xmlEngine.extractEntityFrom(xml, Service.XML_ROOT_NAME);
        assertThat(serviceXml).isNotNull();

        // acting
        ServerUnit service = EngineUnitBuilder.getInstance().build(serviceXml);

        // check results
        assertThat(service).isNotNull();
        assertThat(service).isInstanceOf(Service.class).isInstanceOf(ServerConnectorSecurityService.class);
        assertThat(service).isSameAs(securityService);
        assertThat(UnitRegistry.lookup(ServerConnectorSecurityService.class)).isSameAs(securityService);
    }

    @Test
    public void shouldGetXML() throws IOException {
        // preparing test data
        ServerConnectorSecurityService service = spy(securityService);
        service.unitConfigurationChanged();

        // acting
        Element serviceXML = service.getXML();

        // check the behavior
        verify(service).getRootElementName();
        verify(service, times(2)).getUnitDescription();
        // check results
        assertThat(serviceXML).isNotNull();
        assertThat(xmlEngine.asString(serviceXML)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldDoBeforeRegisterUnit() throws IOException {
        // preparing test data
        ServerConnectorSecurityService spied = spy(securityService);
        UnitRegistry.register(spied);
        spied.resetUnitPath();

        // acting
        spied.beforeRegisterUnit();

        // check the behavior
        verify(spied).defaultServiceUnitPath();
        // check results
        assertThat(spied.getPath()).isEqualTo(securityService.defaultServiceUnitPath());
    }

    @Test
    public void shouldBuildDefaultServiceUnitPath() {
        // preparing test data

        // acting
        String defaultPath = securityService.defaultServiceUnitPath();

        // check the behavior
        // check results
        assertThat(defaultPath).isEqualTo("Security");
    }

    @Test
    public void shouldStartService() throws IOException {
        // preparing test data
        UnitRegistry.unRegister(securityService);
        ServerConnectorSecurityService service = spy(securityService);
        UnitRegistry.register(service);

        // acting
        service.Start();

        // check the behavior
        verify(service).canStartUnit();
        verify(service).startUnitRunnable();
        verify(service).loadSecurityDatabase();
        verify(service).runnableChildren();
        verify(service, never()).startUnitChild(any(RunnableServerUnit.class));
        // check results
        assertThat(service.isStarted()).isTrue();
    }

    @Test
    public void shouldStopService() throws IOException {
        // preparing test data
        UnitRegistry.unRegister(securityService);
        ServerConnectorSecurityService service = spy(securityService);
        UnitRegistry.register(service);
        service.Start();
        assertThat(service.isStarted()).isTrue();
        reset(service);

        // acting
        service.Stop();

        // check the behavior
        verify(service).stopUnitRunnable();
        verify(service, never()).loadSecurityDatabase();
        verify(service, never()).saveSecurityDatabase();
        verify(service).runnableChildren();
        verify(service, never()).stopUnitChild(any(RunnableServerUnit.class));
        // check results
        assertThat(service.isStarted()).isFalse();
        assertThat(service.isStopped()).isTrue();
    }
}