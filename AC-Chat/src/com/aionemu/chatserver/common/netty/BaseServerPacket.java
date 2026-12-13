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
package com.aionemu.chatserver.common.netty;

import io.netty.buffer.ByteBuf;

/**
 * @author ATracer
 */
public abstract class BaseServerPacket extends AbstractPacket {

    /**
     * @param opCode
     */
    public BaseServerPacket(int opCode) {
        super(opCode);
    }

    /**
     * @param buf
     * @param value
     */
    protected final void writeD(ByteBuf buf, int value) {
        buf.writeIntLE(value);
    }

    /**
     * @param buf
     * @param value
     */
    protected final void writeH(ByteBuf buf, int value) {
        buf.writeShortLE(value);
    }

    /**
     * @param buf
     * @param value
     */
    protected final void writeC(ByteBuf buf, int value) {
        buf.writeByte(value);
    }

    /**
     * Write double to buffer.
     *
     * @param buf
     * @param value
     */
    protected final void writeDF(ByteBuf buf, double value) {
        buf.writeDoubleLE(value);
    }

    /**
     * Write float to buffer.
     *
     * @param buf
     * @param value
     */
    protected final void writeF(ByteBuf buf, float value) {
        buf.writeFloatLE(value);
    }

    /**
     * @param buf
     * @param data
     */
    protected final void writeB(ByteBuf buf, byte[] data) {
        buf.writeBytes(data);
    }

    /**
     * Write String to buffer
     *
     * @param buf
     * @param text
     */
    protected final void writeS(ByteBuf buf, String text) {
        if (text == null) {
            buf.writeShortLE(0);
        } else {
            final int len = text.length();
            for (int i = 0; i < len; i++) {
                buf.writeShortLE(text.charAt(i));
            }
            buf.writeShortLE(0);
        }
    }

    /**
     * @param buf
     * @param data
     */
    protected final void writeQ(ByteBuf buf, long data) {
        buf.writeLongLE(data);
    }
}
