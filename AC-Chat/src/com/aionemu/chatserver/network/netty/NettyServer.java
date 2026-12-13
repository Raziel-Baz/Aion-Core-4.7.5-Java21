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
package com.aionemu.chatserver.network.netty;

import java.net.InetSocketAddress;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.ChannelGroupFuture;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.aionemu.chatserver.configs.Config;
import com.aionemu.chatserver.network.aion.ClientPacketHandler;
import com.aionemu.chatserver.network.gameserver.GsConnectionFactoryImpl;
import com.aionemu.chatserver.network.netty.pipeline.LoginToClientPipeLineFactory;
import com.aionemu.commons.network.NioServer;
import com.aionemu.commons.network.ServerCfg;

/**
 * @author ATracer
 */
public class NettyServer {

    @SuppressWarnings("unused")
    private static final Logger logger = LoggerFactory.getLogger(NettyServer.class);
    private final ChannelGroup channelGroup = new DefaultChannelGroup(NettyServer.class.getName(), GlobalEventExecutor.INSTANCE);
    private final LoginToClientPipeLineFactory loginToClientPipeLineFactory;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private NioServer nioServer;
    private static NettyServer instance = new NettyServer();

    public static NettyServer getInstance() {
        return instance;
    }

    public NettyServer() {
        this.loginToClientPipeLineFactory = new LoginToClientPipeLineFactory(new ClientPacketHandler(), channelGroup);
        initialize();
    }

    /**
     * Initialize listening on login port
     */
    public void initialize() {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        Channel loginToClientChannel = initChannel(Config.CHAT_ADDRESS, loginToClientPipeLineFactory);

        channelGroup.add(loginToClientChannel);

        ServerCfg gs = new ServerCfg(Config.GAME_ADDRESS.getAddress().getHostAddress(), Config.GAME_ADDRESS.getPort(), "Gs Connections", new GsConnectionFactoryImpl());
        nioServer = new NioServer(5, gs);
        nioServer.connect();
    }

    /**
     * @param address
     * @param channelInitializer
     * @return Channel
     */
    private Channel initChannel(InetSocketAddress address, ChannelInitializer<SocketChannel> channelInitializer) {
        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(channelInitializer)
                .option(ChannelOption.SO_REUSEADDR, true)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childOption(ChannelOption.CONNECT_TIMEOUT_MILLIS, 100);

        return bootstrap.bind(address).syncUninterruptibly().channel();
    }

    /**
     * Shutdown server
     */
    public void shutdownAll() {
        ChannelGroupFuture future = channelGroup.close();
        future.awaitUninterruptibly();
        loginToClientPipeLineFactory.shutdown();
        if (bossGroup != null) {
            bossGroup.shutdownGracefully().awaitUninterruptibly();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully().awaitUninterruptibly();
        }
        if (nioServer != null) {
            nioServer.shutdown();
        }
    }
}
