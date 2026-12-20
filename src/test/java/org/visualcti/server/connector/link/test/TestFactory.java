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
package org.visualcti.server.connector.link.test;

import static org.mockito.Mockito.mock;

import org.jdom.Element;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.adapter.AbstractLinkFactory;
import org.visualcti.server.core.unit.ServerUnit;

public class TestFactory extends AbstractLinkFactory {
    public TestFactory() {
        setFactoryName("Testing");
        setDescription("Testing links factory for test purposes only");
    }

    @Override
    protected void addFactoryBasicsAttributes(Element rootElement) {
        super.addFactoryBasicsAttributes(rootElement);
        rootElement.setAttribute("scope", "test");
    }

    @Override
    public Class<? extends ServerUnit> getUnitClass() {
        return TestFactory.class;
    }

    @Override
    public Link.Connection connectionEstablished() {
        return mock(Link.Connection.class);
    }
}
