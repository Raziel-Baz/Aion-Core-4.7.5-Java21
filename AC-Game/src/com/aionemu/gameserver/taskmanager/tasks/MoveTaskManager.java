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
package com.aionemu.gameserver.taskmanager.tasks;

import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayList;
import java.util.List;

import com.aionemu.gameserver.ai2.event.AIEventType;
import com.aionemu.gameserver.ai2.poll.AIQuestion;
import com.aionemu.gameserver.model.gameobjects.Creature;
import com.aionemu.gameserver.taskmanager.AbstractPeriodicTaskManager;
import com.aionemu.gameserver.taskmanager.FIFOSimpleExecutableQueue;
import com.aionemu.gameserver.world.zone.ZoneUpdateService;

/**
 * @author ATracer
 * @reworked Rolandas, parallelized by using Fork/Join framework
 */
public class MoveTaskManager extends AbstractPeriodicTaskManager {

    private final ConcurrentHashMap<Integer, Creature> movingCreatures = new ConcurrentHashMap<Integer, Creature>();
    private final TargetReachedManager targetReachedManager = new TargetReachedManager();
    private final TargetTooFarManager targetTooFarManager = new TargetTooFarManager();

    private MoveTaskManager() {
        super(100);
    }

    public void addCreature(Creature creature) {
        movingCreatures.put(creature.getObjectId(), creature);
    }

    public void removeCreature(Creature creature) {
        movingCreatures.remove(creature.getObjectId());
    }

    @Override
    public void run() {
        final List<Creature> arrivedCreatures = new ArrayList<Creature>();
        final List<Creature> followingCreatures = new ArrayList<Creature>();

        for (Creature creature : movingCreatures.values()) {
            creature.getMoveController().moveToDestination();
            if (creature.getAi2().poll(AIQuestion.DESTINATION_REACHED)) {
                movingCreatures.remove(creature.getObjectId());
                arrivedCreatures.add(creature);
            } else {
                followingCreatures.add(creature);
            }
        }
        targetReachedManager.executeAll(arrivedCreatures);
        targetTooFarManager.executeAll(followingCreatures);

    }

    public static MoveTaskManager getInstance() {
        return SingletonHolder.INSTANCE;
    }

    private final class TargetReachedManager extends FIFOSimpleExecutableQueue<Creature> {

        @Override
        protected void removeAndExecuteFirst() {
            final Creature creature = removeFirst();
            try {
                creature.getAi2().onGeneralEvent(AIEventType.MOVE_ARRIVED);
                ZoneUpdateService.getInstance().add(creature);
            } catch (RuntimeException e) {
                log.warn("", e);
            }
        }
    }

    private final class TargetTooFarManager extends FIFOSimpleExecutableQueue<Creature> {

        @Override
        protected void removeAndExecuteFirst() {
            final Creature creature = removeFirst();
            try {
                creature.getAi2().onGeneralEvent(AIEventType.MOVE_VALIDATE);
            } catch (RuntimeException e) {
                log.warn("", e);
            }
        }
    }

    private static final class SingletonHolder {

        private static final MoveTaskManager INSTANCE = new MoveTaskManager();
    }
}
