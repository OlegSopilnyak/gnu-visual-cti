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
package org.visualcti.server.connector.link.transport;

class AbstractMessagePacket implements MessagePacket {
    private final byte[] binary;
    private final boolean last;
    private final boolean empty;

    public AbstractMessagePacket(byte[] binary) {
        this.empty = binary == null || binary.length == 0;
        this.binary = this.empty ? new byte[0] : binary;
        last = false;
    }

    public AbstractMessagePacket(String message) {
        this(message, false);
    }

    public AbstractMessagePacket(String message, boolean last) {
        this.empty = message == null || message.trim().isEmpty();
        this.last = last;
        this.binary = this.empty || this.last ? new byte[0] : message.getBytes();
    }

    @Override
    public byte[] data() {
        return binary;
    }

    @Override
    public boolean isLast() {
        return last;
    }

    @Override
    public boolean isEmpty() {
        return empty;
    }
}
