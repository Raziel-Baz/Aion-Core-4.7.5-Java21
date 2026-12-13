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
package com.aionemu.chatserver.network.netty.pipeline;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;

import com.aionemu.chatserver.network.aion.ClientPacketHandler;
import com.aionemu.chatserver.network.netty.coder.LoginPacketEncoder;
import com.aionemu.chatserver.network.netty.coder.PacketFrameDecoder;
import com.aionemu.chatserver.network.netty.handler.ClientChannelHandler;

/**
 * @author ATracer
 */
public class LoginToClientPipeLineFactory extends ChannelInitializer<SocketChannel> {

    private static final int THREADS_MAX = 10;
    private final EventExecutorGroup eventExecutorGroup;
    private final ClientPacketHandler clientPacketHandler;
    private final ChannelGroup channelGroup;

    public LoginToClientPipeLineFactory(ClientPacketHandler clientPacketHandler, ChannelGroup channelGroup) {
        this.clientPacketHandler = clientPacketHandler;
        this.channelGroup = channelGroup;
        this.eventExecutorGroup = new DefaultEventExecutorGroup(THREADS_MAX);
    }

    /**
     * Decoding process will include the following handlers: - framedecoder -
     * handler Encoding process: - packetencoder Please note the
     * sequence of handlers
     */
    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        if (channelGroup != null) {
            channelGroup.add(ch);
        }
        ChannelPipeline pipeline = ch.pipeline();
        pipeline.addLast("framedecoder", new PacketFrameDecoder());
        pipeline.addLast("packetencoder", new LoginPacketEncoder());
        pipeline.addLast(eventExecutorGroup, "handler", new ClientChannelHandler(clientPacketHandler));
    }

    public void shutdown() {
        eventExecutorGroup.shutdownGracefully().awaitUninterruptibly();
    }
}
