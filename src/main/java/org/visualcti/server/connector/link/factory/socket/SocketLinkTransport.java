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
package org.visualcti.server.connector.link.factory.socket;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.visualcti.core.XmlAware;
import org.visualcti.core.feature.ConnectorSecurityFeature;
import org.visualcti.server.connector.link.Link;
import org.visualcti.server.connector.link.Transport;
import org.visualcti.server.connector.link.adapter.AbstractLinkTransport;
import org.visualcti.server.core.unit.message.UnitMessage;


/**
 * <connector>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport:Network Socket: The transport between connected server and client in order to implement
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see Transport
 * @see AbstractLinkTransport
 */
class SocketLinkTransport extends AbstractLinkTransport implements Transport {
    private final DataInputStream inputStream;
    private final DataOutputStream outputStream;
    private final XmlAware xmlEngine = new XmlAware() {
    };

    public SocketLinkTransport(Link.Connection connection) throws IOException {
        super(connection);
        inputStream = new DataInputStream(super.connectedIn);
        outputStream = new DataOutputStream(super.connectedOut);
    }

    /**
     * <low-level>
     * To send the event or response to the connected client in the low-level manner
     *
     * @param messagePacket event's packet as string to send
     * @throws IOException if something went wrong
     * @see #send(UnitMessage)
     */
    @Override
    protected void sendPacket(final String messagePacket) throws IOException {
        checkReadiness();
        // getting the raw packet data
        final byte[] data = compressedData(messagePacket);
        // getting the raw packet size
        final int dataSize = data.length;
        // putting data length
        outputStream.writeInt(dataSize);
        // putting the data
        outputStream.write(data);
    }

    /**
     * <low-level>
     * To send the plain text to the connected client in the low-level manner
     *
     * @param plainText plain text to send
     * @throws IOException if something went wrong
     * @see #authorizationAttempt(ConnectorSecurityFeature)
     */
    @Override
    protected void sendPlainText(String plainText) throws IOException {
        outputStream.writeUTF(plainText);
        outputStream.flush();
    }

    /**
     * <action>
     * To pause receiving packets from the transport (for testing purposes only)
     *
     * @param flagValue flag's value
     */
    protected void pauseReceiving(boolean flagValue) {
        pauseReceiving.getAndSet(flagValue);
    }


    /**
     * <checker>
     * To check if the transport has received any command packets (for testing purposes only)
     *
     * @return true if the transport has received any command packets
     */
    protected boolean hasReceivedCommand() {
        return !receivedCommandPackets.isEmpty();
    }

    /**
     * <low-level>
     * To receive the server command request from connected client in the low-level manner<BR/>
     *
     * @return server command request
     * @throws IOException if something went wrong
     * @see #receive()
     */
    @Override
    protected String receivePacket() throws IOException {
        checkReadiness();
        if (inputStream.available() == 0) {
            // the connected client input buffer is empty
            return null;
        }
        // getting the raw packet size
        final int dataSize = inputStream.readInt();
        // getting the raw packet data
        final byte[] data = new byte[dataSize];
        inputStream.readFully(data);
        // getting data
        try (final GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(data))) {
            final String messagePacket = xmlEngine.asString(xmlEngine.load(zip), true);
            dispatchEvent("Received : " + messagePacket);
            return messagePacket;
        }
    }

    /**
     * <low-level>
     * To receive the plain text from connected client in the low-level manner<BR/>
     *
     * @return received plain text
     * @throws IOException if something went wrong
     * @see #authorizationAttempt(ConnectorSecurityFeature)
     */
    @Override
    protected String receivePlainText() throws IOException {
        return inputStream.readUTF();
    }

    /// private methods
    // to compress the message packet data
    private static byte[] compressedData(final String messagePacket) throws IOException {
        final ByteArrayOutputStream dataBuffer = new ByteArrayOutputStream();
        try (final GZIPOutputStream zip = new GZIPOutputStream(dataBuffer)) {
            zip.write(messagePacket.getBytes());
            zip.finish();
        }
        return dataBuffer.toByteArray();
    }

    // to check readiness of the transport
    private void checkReadiness() throws IOException {
        if (!isReady()) {
            throw new IOException("SocketLink Transport isn't ready");
        }
    }
}
