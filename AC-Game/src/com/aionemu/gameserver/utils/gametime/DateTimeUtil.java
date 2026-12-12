/**
 * This file is part of Aion-Lightning <aion-lightning.org>.
 *
 *  Aion-Lightning is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  Aion-Lightning is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details. *
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aion-Lightning.
 *  If not, see <http://www.gnu.org/licenses/>.
 *
 *
 * Credits goes to all Open Source Core Developer Groups listed below
 * Please do not change here something, ragarding the developer credits, except the "developed by XXXX".
 * Even if you edit a lot of files in this source, you still have no rights to call it as "your Core".
 * Everybody knows that this Emulator Core was developed by Aion Lightning 
 * @-Aion-Unique-
 * @-Aion-Lightning
 * @Aion-Engine
 * @Aion-Extreme
 * @Aion-NextGen
 * @Aion-Core Dev.
 */
package com.aionemu.gameserver.utils.gametime;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.GregorianCalendar;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.aionemu.gameserver.configs.main.GSConfig;

/**
 * @author Rolandas
 */
public final class DateTimeUtil {

    static Logger log = LoggerFactory.getLogger(DateTimeUtil.class);
    private static boolean canApplyZoneChange = false;
    private static ZoneId configuredZone = null;

    public static void init() {
        try {
            if (!GSConfig.TIME_ZONE_ID.isEmpty()) {
                // just check the validity on start (if invalid zone specified in the switch, default id used)
                String userTimezone = System.getProperty("user.timezone");
                if (userTimezone != null && !userTimezone.isEmpty()) {
                    ZoneId.of(userTimezone);
                }
                configuredZone = ZoneId.of(GSConfig.TIME_ZONE_ID);
                canApplyZoneChange = true;
            }
        } catch (Throwable e) {
            log.error("Invalid or not supported timezones specified!!!\n"
                    + "Use both -Duser.timezone=\"timezone_id\" switch from command line\n"
                    + "and add a valid value for GSConfig.TIME_ZONE_ID");
        }
    }

    // Get now date and time
    public static ZonedDateTime getDateTime() {
        ZonedDateTime dt = ZonedDateTime.now();
        if (canApplyZoneChange) {
            return dt.withZoneSameLocal(configuredZone);
        }
        return dt;
    }

    public static ZonedDateTime getDateTime(String isoDateTime) {
        ZonedDateTime dt;
        try {
            dt = ZonedDateTime.parse(isoDateTime);
        } catch (DateTimeParseException e) {
            dt = LocalDateTime.parse(isoDateTime).atZone(ZoneId.systemDefault());
        }
        if (canApplyZoneChange) {
            return dt.withZoneSameLocal(configuredZone);
        }
        return dt;
    }

    public static ZonedDateTime getDateTime(GregorianCalendar calendar) {
        ZonedDateTime dt = calendar.toZonedDateTime();
        if (canApplyZoneChange) {
            return dt.withZoneSameLocal(configuredZone);
        }
        return dt;
    }

    public static ZonedDateTime getDateTime(long millisSinceSeventies) {
        ZonedDateTime dt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(millisSinceSeventies), ZoneId.systemDefault());
        if (canApplyZoneChange) {
            return dt.withZoneSameLocal(configuredZone);
        }
        return dt;
    }

    public static boolean canApplyZoneChange() {
        return canApplyZoneChange;
    }
}
