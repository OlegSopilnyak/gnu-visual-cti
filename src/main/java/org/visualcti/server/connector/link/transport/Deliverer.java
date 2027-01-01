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
 * Connector:TransportPart:Deliverer: The runnable part of any message-deliverers
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 * @see UnitMessageDeliverer
 */
public interface Deliverer {
    /**
     * The enumeration of states of the transport's deliverer thread
     */
    enum State {
        // deliverer is going to offline
        STOPPING,
        // deliverer is offline
        OFFLINE,
        // deliverer is going to online
        STARTING,
        // deliverer is online
        ONLINE
    }

    /**
     * The manager of transport's deliverers runnable engine states
     */
    interface Runnable {
        /**
         * <accessor>
         * To check is deliverer for events or responses to the client is starting
         *
         * @return true if the sender's thread of transport is starting or started now
         */
        default boolean isStartingDelivererTo() {
            switch (getSenderState()) {
                case STARTING:
                case ONLINE:
                    return true;
                default:
                    return false;
            }
        }


        /**
         * <accessor>
         * Gets the state of the transport's deliverer of responses to the connected client
         *
         * @return the current state of the transport's deliverer of responses
         * @see State
         * @see #setSenderState(State)
         */
        default State getSenderState() {
            throw new UnsupportedOperationException("The method is not implemented");
        }

        /**
         * <mutator>
         * Updates the state of the transport's deliverer of responses to the connected client
         *
         * @param state the new state's value of the transport's deliverer of responses
         * @see State
         * @see #getSenderState()
         */
        default void setSenderState(State state) {
            // doing nothing here
        }

        /**
         * <accessor>
         * Checks whether the transport's deliverer of responses to the connected client is in online state
         *
         * @return true if the transport's deliverer of responses to the connected client is online, false otherwise
         * @see #getSenderState()
         */
        default boolean isSenderOnline() {
            return getSenderState() == State.ONLINE;
        }

        /**
         * <action>
         * Transferring the packet for delivery to client
         *
         * @param packet the event's packet to delivery
         * @see MessagePacket
         */
        default void forSenderPacket(MessagePacket packet) {
            // doing nothing here
        }

        /**
         * <accessor>
         * To check is deliverer for requests from the client is starting
         *
         * @return true if the receiver's thread of transport is starting or started now
         */
        default boolean isStartingDeliveryFrom() {
            switch (getReceiverState()) {
                case STARTING:
                case ONLINE:
                    return true;
                default:
                    return false;
            }
        }


        /**
         * <accessor>
         * Gets the state of the transport's deliverer of requests from the connected client
         *
         * @return the current state of the transport's deliverer of requests
         * @see State
         * @see #setReceiverState(State)
         */
        default State getReceiverState() {
            throw new UnsupportedOperationException("The method is not implemented");
        }

        /**
         * <mutator>
         * Updates the state of the transport's deliverer of requests from the connected client
         *
         * @param state the new state's value of the transport's deliverer of requests
         * @see State
         * @see #getReceiverState()
         */
        default void setReceiverState(State state) {
            // doing nothing here
        }

        /**
         * <accessor>
         * Checks whether the transport's deliverer of responses to the connected client is in online state
         *
         * @return true if the transport's deliverer of responses to the connected client is online, false otherwise
         * @see #getReceiverState()
         */
        default boolean isReceiverOnline() {
            return getReceiverState() == State.ONLINE;
        }

        /**
         * <action>
         * Transferring the packet for delivery from client
         *
         * @param packet the event's packet to delivery
         * @see MessagePacket
         */
        default void forReceiverPacket(MessagePacket packet) {
            // doing nothing here
        }

        /**
         * <accessor>
         * Checks whether the transport layer in online state
         *
         * @return true if the transport is in online state, false otherwise
         */
        default boolean isOnline() {
            return isSenderOnline() && isReceiverOnline();
        }

        /**
         * <accessor>
         * Checks whether the transport layer in offline state
         *
         * @return true if the transport is in offline state, false otherwise
         */
        default boolean isOffline() {
            return getSenderState() == Deliverer.State.OFFLINE && getReceiverState() == Deliverer.State.OFFLINE;
        }
    }
}
