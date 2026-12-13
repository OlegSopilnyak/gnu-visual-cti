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


import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Collectors;
import org.visualcti.server.Parameter;
import org.visualcti.server.core.unit.message.UnitMessage;
import org.visualcti.server.core.unit.message.command.ServerCommandExecutable;

/**
 * <prototype>
 * Implementation Adapter: The Server Unit Activity Basic Executable
 *
 * @see UnitMessage
 */
abstract class CommandAdapter extends AbstractUnitMessage implements ServerCommandExecutable {
    // name of the link to the console shell
    private transient String linkId;

    {
        // initializing attributes as message's parameters
        setLinkId("Unknown");
    }
    @Override
    public String toString() {
        return "{\n\t" + super.toString() +
                "\n\tparameters: " + parametersToString() +
                "\n}";
    }

    /**
     * <accessor>
     * To get the ID of the connector's link
     *
     * @return the ID of the link
     * @see org.visualcti.server.connector.link.Link#getId()
     */
    @Override
    public String getLinkId() {
        return linkId;
    }

    /**
     * <mutator>
     * To set up the ID of the connector's link
     *
     * @param linkId the ID of the link
     * @return reference to the executable
     */
    @Override
    public ServerCommandExecutable setLinkId(String linkId) {
        this.linkId = linkId;
        return ServerCommandExecutable.super.setLinkId(linkId);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CommandAdapter && equals((CommandAdapter) o);
    }

    /// private methods
    // shows parameters as string
    private String parametersToString() {
        return "{\n\t\t" +
                parameters.values().stream().sorted(Comparator.comparing(Parameter::getName))
                        .map(Parameter::toString).collect(Collectors.joining(",\n\t\t")) +
                "\n\t}";
    }

    // check equity with another command
    private boolean equals(final CommandAdapter that) {
        return super.equals(that) &&  Objects.equals(linkId, that.linkId);
    }
}
