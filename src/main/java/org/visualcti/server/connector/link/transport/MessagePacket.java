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

/**
 * <transport-part-deliverer>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport:MessagePacket: The representer of message packet taken from transport deliverer's internal queue
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see ActionResultDeliverer#takeSenderPacket()
 * @see ActionRequestDeliverer#takeReceivedPacket()
 */
public interface MessagePacket {
    // the empty message packet instance
    MessagePacket EMPTY = new MessagePacket() {
        @Override
        public byte[] data() {
            return new byte[0];
        }

        @Override
        public boolean isLast() {
            return false;
        }

        @Override
        public boolean isEmpty() {
            return true;
        }
    };

    /**
     * <accessor>
     * To get binary data of message
     *
     * @return binary data of message
     */
    byte[] data();

    /**
     * <accessor>
     * To check if message is last in the packets stream
     *
     * @return true if message is last in the packets stream
     */
    boolean isLast();

    /**
     * <accessor>
     * To check if message is empty
     *
     * @return true if message is empty
     */
    boolean isEmpty();

    /**
     * To create new message packet
     */
    interface Builder {
        /**
         * <builder>
         * To create new message packet
         *
         * @param packet packet as string
         * @return new message packet instance
         * @see MessagePacket
         */
        default MessagePacket buildFor(String packet) {
            return MessagePacket.EMPTY;
        }

        /**
         * <builder>
         * To create new message packet
         *
         * @param packet binary packet as byte array
         * @return new message packet instance
         * @see MessagePacket
         */
        default MessagePacket buildFor(byte[] packet) {
            return MessagePacket.EMPTY;
        }

        /**
         * <builder>
         * To build or get the last message packet
         *
         * @return the last message packet instance
         * @see MessagePacket
         * @see MessagePacket#isLast()
         */
        default MessagePacket buildLastPacket() {
            return MessagePacket.EMPTY;
        }
    }
}
