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
package com.aionemu.gameserver.services.player;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.aionemu.gameserver.configs.main.CustomConfig;
import com.aionemu.gameserver.model.gameobjects.player.Player;
import com.aionemu.gameserver.network.aion.serverpackets.SM_FATIGUE;
import com.aionemu.gameserver.utils.PacketSendUtility;
import com.aionemu.gameserver.utils.ThreadPoolManager;
import com.aionemu.gameserver.world.World;
import com.aionemu.gameserver.world.WorldType;

/**
 * @author GiGatR00n v4.7.5.x
 */
public class FatigueService {

    private static final Logger log = LoggerFactory.getLogger(FatigueService.class);
    private final Map<Integer, Future<?>> playerTasks = new ConcurrentHashMap<>();

    private FatigueService() {
        log.info("FatigueService initialized");
    }

    public static FatigueService getInstance() {
        return SingletonHolder.instance;
    }
    
    @SuppressWarnings("synthetic-access")
    private static class SingletonHolder {
        protected static final FatigueService instance = new FatigueService();
    }    
    
    public void checkFatigueLost(Player player) {
        long lastOnline = player.getCommonData().getLastOnline().getTime();
        long secondsOffline = (System.currentTimeMillis() / 1000) - lastOnline / 1000;
        double hours = secondsOffline / 3600d;
        
        int currentFatigue = player.getCommonData().getFatigue();

        //TODO check this calculation! we need to figure out if this is ok
        if (hours > 1 && hours < 3) {
            player.getCommonData().setFatigue(currentFatigue - 5);
        } else if (hours > 3 && hours < 5) {
            player.getCommonData().setFatigue(currentFatigue - 10);
        } else if (hours > 5 && hours < 6) {
            player.getCommonData().setFatigue(currentFatigue - 20);
        } else if (hours > 6 && hours < 10) {
            player.getCommonData().setFatigue(currentFatigue - 40);
        } else if (hours > 10 && hours < 24) {
            player.getCommonData().setFatigue(currentFatigue - 50);
        } else if (hours > 24) {
            player.getCommonData().setFatigue(currentFatigue - 100);
        }

        if (player.getCommonData().getFatigue() < 0) {
            player.getCommonData().setFatigue(0);
        }
    }

    public void removeRecoverCount(Player player, int count) {
        if (player == null)
            return;
        if (player.getLevel() < 10)
            return;

        if (player.getCommonData().getFatigueRecover() < count)
            return;

        player.getCommonData().setFatigueRecover(-count);
        if (player.getCommonData().getFatigueRecover() < 0) {
            player.getCommonData().setFatigueRecover(0);
        }
        player.getCommonData().setFatigue(0);
        checkFatigue(player);
    }

    public void checkFatigue(Player player) {
        if (player == null)
            return;
        if (player.getLevel() < 10)
            return;

        int isFull = 0;
        int fatigueRecover = 0;
        int effectEnabled = 0;
        String message = null;

        if (player.getCommonData().getFatigue() == 100) {
            isFull = 1;
        } else {
            message = fatigueMessage(player.getCommonData().getFatigue());
        }

        if (isFull == 1) {
            fatigueRecover = 0/*player.getCommonData().getFatigueRecover()*/;
            effectEnabled = 1;
        } else {
            fatigueRecover = 0; //only send if fatigue isFull
            effectEnabled = 0;
            PacketSendUtility.sendBrightYellowMessage(player, message);
        }

        int iconSet = CustomConfig.FATIGUE_SYSTEM_ENABLED ? 256 : 0;

        PacketSendUtility.sendPacket(player, new SM_FATIGUE(effectEnabled, isFull, fatigueRecover, iconSet));
    }

    private void schedulePlayerTask(final Player player) {
        if (player == null) {
            return;
        }
        Future<?> task = ThreadPoolManager.getInstance().scheduleAtFixedRate(new Runnable() {

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelPlayerTask(player.getObjectId());
                    return;
                }
                if (player.getLevel() < 10)
                    return;
                if (player.getWorldId() == 110010000 || player.getWorldId() == 120010000) {//SANCTUM, PANDAEMONIUM
                    return;
                }
                if (player.getWorldType() == WorldType.ABYSS) {
                    return;
                }
                if (player.getStore() != null) {
                    return;
                }
                int currentFatigue = player.getCommonData().getFatigue();
                player.getCommonData().setFatigue(currentFatigue + 1);
                if (player.getCommonData().getFatigue() > 100)
                    player.getCommonData().setFatigue(100);
                checkFatigue(player);
            }

        }, 180 * 1000, 180 * 1000);//every 3 minutes check this

        Future<?> previous = playerTasks.put(player.getObjectId(), task);
        if (previous != null) {
            previous.cancel(false);
        }
    }

    private void cancelPlayerTask(int objectId) {
        Future<?> task = playerTasks.remove(objectId);
        if (task != null) {
            task.cancel(false);
        }
    }

    public String fatigueMessage(int count) {
        if (count == 0)
            return "Your fatigue is empty";
        return "Your fatigue reached " + count + " %";
    }

    public void resetFatigue() {
        for (Future<?> task : playerTasks.values()) {
            task.cancel(false);
        }
        playerTasks.clear();
        // Reset fatigue
        Iterator<Player> onlinePlayers = World.getInstance().getPlayersIterator();
        while (onlinePlayers.hasNext()) {
            Player activePlayer = onlinePlayers.next();
            try {
                activePlayer.getCommonData().setFatigue(0);
                activePlayer.getCommonData().setFatigueRecover(1);
                activePlayer.getCommonData().setFatigueReset(1);
                schedulePlayerTask(activePlayer);
            } catch (Exception e) {
                log.error("Error while reset player fatigue " + e.getMessage());
            }
        }
        log.info("All players fatigue are reseted...");
        log.info("Fatigue got reseted...");
    }

    public void onPlayerLogin(Player player) {
        if (player == null)
            return;
        if (player.getLevel() < 10)
            return;
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        if (today == DayOfWeek.WEDNESDAY) {
            if (player.getCommonData().getFatigueReset() == 0) {
                player.getCommonData().setFatigue(0);
                player.getCommonData().setFatigueRecover(1);
                player.getCommonData().setFatigueReset(1);
            }
        } else {
            if (player.getCommonData().getFatigueReset() == 1) {
                player.getCommonData().setFatigueReset(0);
            }
        }

        checkFatigueLost(player);
        checkFatigue(player);
        schedulePlayerTask(player);
        log.info("Added player " + player.getName() + " to fatigue update pool");
    }

    public void onPlayerLogout(Player player) {
        if (player == null) {
            return;
        }
        cancelPlayerTask(player.getObjectId());
        log.info("Removed player " + player.getName() + " from fatigue update pool");
    }
}