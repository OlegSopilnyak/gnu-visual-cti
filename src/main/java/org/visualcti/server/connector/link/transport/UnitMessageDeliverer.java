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

import java.util.concurrent.TimeUnit;

/**
 * <transport-part-deliverer>
 * <p>Title: Visual CTI Java Telephony Server</p>
 * <p>Description: VisualCTI Applications Server,<br>
 * Connector:Transport:Deliverer: The general used part of the deliverer of messages between connected server and client
 * connector's  unit messages exchange features</p>
 * <p>Copyright: Copyright (c) 2002 Prominic Technologies, Inc. & Prominic Ukraine Co.</p>
 * <p>Company: Prominic Ukraine Co.</p>
 *
 * @author Sopilnyak Oleg
 * @version 3.2
 */
public interface UnitMessageDeliverer extends Deliverer.Runnable, MessagePacket.Builder {
    /**
     * <action>
     * Waiting for the sender's and receiver's threads of transport are starting during 1 second maximum
     *
     * @return true if transport is starting well
     */
    default boolean transportIsStarting() {
        for (int i = 0; i < 10; i++) {
            try {
                if (isStartingDelivererTo() && isStartingDeliveryFrom()) {
                    // transport's threads are starting
                    return true;
                }
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                // doing nothing here
            }
        }
        // transport isn't starting yet
        return false;
    }

    /**
     * <action>
     * Waiting for the sender's and receiver's threads of transport are been online, during 1 second maximum
     *
     * @return true if transport is in online state
     */
    default boolean transportIsOnline() {
        for (int i = 0; i < 10; i++) {
            try {
                if (isOnline()) {
                    // transport's threads are working as expected
                    return true;
                }
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                // doing nothing here
            }
        }
        // transport isn't in online state
        return false;
    }

    /**
     * <dispatch>
     * To create and dispatch the error
     *
     * @param description the description of the error
     */
    default void dispatchError(String description) {
        // doing nothing here
    }

    /**
     * <dispatch>
     * To create and dispatch the error
     *
     * @param cause       the cause of the error
     * @param description the description of the event
     */
    default void dispatchError(Throwable cause, String description) {
        // doing nothing here
    }

    /**
     * <dispatch>
     * To create and dispatch the event
     *
     * @param description the description of the event
     */
    default void dispatchEvent(String description) {
        // doing nothing here
    }

    /**
     * <action>
     * To sleep for milliseconds provided by parameter
     *
     * @param millis milliseconds to sleep
     */
    default void sleepFor(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
