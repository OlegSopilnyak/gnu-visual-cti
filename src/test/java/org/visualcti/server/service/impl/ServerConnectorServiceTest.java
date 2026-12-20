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
package org.visualcti.server.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.jdom.DataConversionException;
import org.jdom.Element;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.visualcti.core.XmlAware;
import org.visualcti.server.UnitRegistry;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.adapter.AbstractLinkFactory;
import org.visualcti.server.connector.link.test.TestFactory;
import org.visualcti.server.core.unit.ServerUnit;
import org.visualcti.server.core.unit.message.MessageFamilyType;
import org.visualcti.server.core.unit.message.action.UnitActionEvent;
import org.visualcti.server.core.unit.message.command.ServerCommandRequest;

public class ServerConnectorServiceTest {
    String configurationXml = "<service>\n" +
            "  <!-- Server's connectors manager service -->\n" +
            "  <Connector package=\"org.visualcti.server.service.impl\" class=\"ServerConnectorService\" extends=\"org.visualcti.server.service.Service\">\n" +
            "    <builder package=\"org.visualcti.server.service.impl\" class=\"ServerConnectorService\" method=\"getInstance\" />\n" +
            "    <!-- Testing links factory for test purposes only 2 -->\n" +
            "    <!-- Multiline description -->\n" +
            "    <factory name=\"Testing\" scope=\"test\" package=\"org.visualcti.server.connector.link.test\" class=\"TestFactory\" extends=\"org.visualcti.server.connector.link.Link$Factory\" />\n" +
            "  </Connector>\n" +
            "</service>\n\n";
    XmlAware xmlEngine;
    ServerConnectorService service;
    ScheduledExecutorService shadowExecutor;

    @Before
    public void setUp() throws Exception {
        xmlEngine = new XmlAware() {
        };
        service = ServerConnectorService.getInstance();
        shadowExecutor = Executors.newScheduledThreadPool(1);
    }

    @After
    public void tearDown() throws Exception {
        shadowExecutor.shutdown();
        service.Stop();
        service.cleanUnitsTree();
        UnitRegistry.clear();
    }

    @Test
    public void shouldGetType() {
        // preparing test data

        // acting
        String type = service.getType();

        // check results
        assertThat(type).isEqualTo("[service]");
    }

    @Test
    public void shouldGetName() {
        // preparing test data

        // acting
        String name = service.getName();

        // check results
        assertThat(name).isEqualTo("Connector");
    }

    @Test
    public void shouldGetConnectorXML() throws IOException {
        // preparing test data
        AbstractLinkFactory factory = spy(new TestFactory());
        factory.setDescription("Testing links factory for test purposes only 2\nMultiline description");
        service.add(factory);
        ServerConnectorService spiedService = spy(service);

        // acting
        Element instanceXml = spiedService.getXML();

        // check the behavior
        verify(spiedService).factories();
        verify(factory, atLeastOnce()).getDescription();
        // check results
        assertThat(instanceXml).isNotNull();
        assertThat(service.asString(instanceXml)).isEqualTo(configurationXml);
    }

    @Test
    public void shouldSetConnectorXML() throws IOException, DataConversionException {
        // preparing test data
        Element xml = xmlEngine.load(new ByteArrayInputStream(configurationXml.getBytes()));
        assertThat(xml).isNotNull();
        ServerConnectorService spiedService = spy(service);

        // acting
        spiedService.setXML(xml);

        // check the behavior
        // check results
        assertThat(service.asString(spiedService.getXML())).isEqualTo(configurationXml);
    }

    @Test
    public void shouldGetServiceInstance() {
        // preparing test data

        // acting
        ServerConnectorService instance = ServerConnectorService.getInstance();

        // check results
        assertThat(instance).isSameAs(service);
    }

    @Test
    public void shouldAddFactory() {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        ServerConnectorService spiedService = spy(service);

        // acting
        boolean added = spiedService.add(factory);

        // check the behavior
        verify(spiedService).addLinksFactory(factory);
        // check results
        assertThat(added).isTrue();
        assertThat(spiedService.factories().toArray()).contains(factory);
    }

    @Test
    public void shouldNotAddFactory_NotFactoryUnit() {
        // preparing test data
        ServerUnit factory = mock(ServerUnit.class);
        ServerConnectorService spiedService = spy(service);

        // acting
        boolean added = spiedService.add(factory);

        // check the behavior
        verify(spiedService, never()).addLinksFactory(any());
        // check results
        assertThat(added).isFalse();
        assertThat(spiedService.factories().toArray()).isEmpty();
    }

    @Test
    public void shouldAllowStartUnit() {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        ServerConnectorService spiedService = spy(service);
        spiedService.add(factory);

        // acting
        boolean canStart = spiedService.canStartUnit();

        // check the behavior
        verify(spiedService).factories();
        // check results
        assertThat(canStart).isTrue();
    }

    @Test
    public void shouldNotAllowStartUnit_NoFactories() {
        // preparing test data
        ServerConnectorService spiedService = spy(service);

        // acting
        boolean canStart = spiedService.canStartUnit();

        // check the behavior
        verify(spiedService).factories();
        // check results
        assertThat(canStart).isFalse();
    }

    @Test
    public void shouldStartConnector() throws IOException {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        ServerConnectorService spiedService = spy(service);
        spiedService.add(factory);
        assertThat(spiedService.isStarted()).isFalse();
        reset(spiedService);

        // acting
        spiedService.Start();

        // check the behavior
        verify(spiedService).isBroken();
        verify(spiedService, atLeastOnce()).isStarted();
        verify(spiedService).canStartUnit();
        verify(spiedService).startUnitRunnable();
        verify(spiedService, atLeastOnce()).factories();
        verify(spiedService).executingUnitCommands();
        verify(spiedService).runnableChildren();
        verify(spiedService).startUnitChild(factory);
        verify(factory).Start();
        // check results
        assertThat(spiedService.isStarted()).isTrue();
    }

    @Test
    public void shouldStopConnector() throws IOException {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        ServerConnectorService spiedService = spy(service);
        spiedService.add(factory);
        spiedService.Start();
        assertThat(spiedService.isStarted()).isTrue();
        assertThat(spiedService.isStopped()).isFalse();
        reset(spiedService);

        // acting
        spiedService.Stop();

        // check the behavior
        verify(spiedService).isBroken();
        verify(spiedService).isStopped();
        verify(spiedService).stopUnitRunnable();
        verify(spiedService).runnableChildren();
        verify(factory).Stop();
        // check results
        assertThat(spiedService.isStopped()).isTrue();
    }

    @Test
    public void shouldGetAsynchronousTasksExecutor() throws IOException {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        service.add(factory);
        service.Start();

        // acting
        Executor executor = service.asynchronousTasksExecutor();

        // check the behavior
        // check results
        assertThat(executor).isNotNull();
    }

    @Test
    public void shouldNotGetAsynchronousTasksExecutor_ConnectorNotStarted() {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        service.add(factory);

        // acting
        Executor executor = service.asynchronousTasksExecutor();

        // check the behavior
        // check results
        assertThat(executor).isNull();
    }

    @Test
    public void shouldGetAsynchronousCommandExecutor() throws IOException {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        service.add(factory);
        service.Start();

        // acting
        Executor executor = service.asynchronousCommandExecutor();

        // check the behavior
        // check results
        assertThat(executor).isNotNull();
    }

    @Test
    public void shouldNotGetAsynchronousCommandExecutor_ConnectorNotStarted() {
        // preparing test data
        Link.Factory factory = mock(Link.Factory.class);
        service.add(factory);

        // acting
        Executor executor = service.asynchronousCommandExecutor();

        // check the behavior
        // check results
        assertThat(executor).isNull();
    }

    @Test
    public void shouldDeliveryUnitActionMessage() throws IOException {
        // preparing test data
        UnitActionEvent event = mock(UnitActionEvent.class);
        Link.Factory factory = mock(Link.Factory.class);
        ServerConnectorService spiedService = spy(service);
        spiedService.add(factory);

        // acting
        spiedService.delivery(event);

        // check the behavior
        verify(spiedService).factories();
        verify(factory).dispatchResult(event);
        // check results
    }

    @Test
    public void shouldStartExecutingUnitCommands() throws Exception {
        // preparing test data
        String unitPath = "/unit/Path";
        // prepare target unit to execute command into
        ServerUnit targetUnit = mock(ServerUnit.class);
        doReturn(true).when(targetUnit).isNeedRegistration();
        doReturn(unitPath).when(targetUnit).getPath();
        UnitRegistry.register(targetUnit);
        assertThat(UnitRegistry.lookup(unitPath, ServerUnit.class)).isSameAs(targetUnit);
        // prepare command to execute in the target unit
        ServerCommandRequest request = mock(ServerCommandRequest.class);
        doReturn(MessageFamilyType.STATE).when(request).getFamilyType();
        doReturn(unitPath).when(request).getUnitPath();
        // prepare connector's links factory
        Link.Factory factory = mock(Link.Factory.class);
        doReturn(Collections.singletonList(request)).when(factory).commands();
        // configuring connector's asynchronous command executor
        Executor executor = mock(Executor.class);
        doAnswer(invocation -> {
            shadowExecutor.execute(invocation.getArgument(0));
            return null;
        }).when(executor).execute(any(Runnable.class));
        // prepare connector instance
        ServerConnectorService spiedService = spy(service);
        spiedService.add(factory);
        doReturn(true).when(spiedService).isStarted();
        doReturn(executor).when(spiedService).asynchronousCommandExecutor();
        // launch stop unit commands executing process, in 200 millis
        shadowExecutor.schedule(() -> doReturn(false).when(spiedService).isStarted(),
                200, TimeUnit.MILLISECONDS);

        // acting
        spiedService.executingUnitCommands();

        // check the behavior
        verify(spiedService, atLeastOnce()).isStarted();
        verify(spiedService, atLeastOnce()).factories();
        verify(factory, atLeastOnce()).commands();
        verify(spiedService, atLeastOnce()).launchExecutionFor(request);
        verify(spiedService, atLeastOnce()).asynchronousCommandExecutor();
        verify(executor, atLeastOnce()).execute(any(Runnable.class));
        verify(spiedService, atLeastOnce()).executeCommand(request);
        verify(targetUnit, atLeastOnce()).execute(request);
        // check results
    }

    @Test
    public void shouldExecuteCommand() throws Exception {
        // preparing test data
        String unitPath = "/unit/Path";
        // prepare target unit to execute command into
        ServerUnit targetUnit = mock(ServerUnit.class);
        doReturn(true).when(targetUnit).isNeedRegistration();
        doReturn(unitPath).when(targetUnit).getPath();
        UnitRegistry.register(targetUnit);
        assertThat(UnitRegistry.lookup(unitPath, ServerUnit.class)).isSameAs(targetUnit);
        // prepare command to execute in the target unit
        ServerCommandRequest request = mock(ServerCommandRequest.class);
        doReturn(MessageFamilyType.STATE).when(request).getFamilyType();
        doReturn(unitPath).when(request).getUnitPath();
        ServerConnectorService spiedService = spy(service);

        // acting
        spiedService.executeCommand(request);

        // check the behavior
        verify(request).getUnitPath();
        verify(request).isNeedResponse();
        verify(targetUnit).execute(request);
        verify(spiedService).dispatchEvent(anyString());
        // check results
    }

    @Test
    public void shouldRegisterCommand() {
        // preparing test data
        String correlationId = "correlationId";
        // prepare command to execute in the target unit
        ServerCommandRequest request = mock(ServerCommandRequest.class);
        doReturn(correlationId).when(request).getCorrelationID();
        ServerConnectorService spiedService = spy(service);

        // acting
        spiedService.registerCommand(request);

        // check the behavior
        verify(request).getCorrelationID();
        // check results
    }

    @Test
    public void shouldUnRegisterCommand() {
        // preparing test data
        String correlationId = "correlationId";
        ServerConnectorService spiedService = spy(service);

        // acting
        spiedService.unRegisterCommand(correlationId);

        // check the behavior
        // check results
    }
}