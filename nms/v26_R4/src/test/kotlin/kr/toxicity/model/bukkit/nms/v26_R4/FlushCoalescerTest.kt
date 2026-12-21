/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.nms.v26_R4

import io.netty.bootstrap.Bootstrap
import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.Channel
import io.netty.channel.ChannelDuplexHandler
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInboundHandlerAdapter
import io.netty.channel.ChannelInitializer
import io.netty.channel.ChannelOutboundHandlerAdapter
import io.netty.channel.ChannelPromise
import io.netty.channel.MultiThreadIoEventLoopGroup
import io.netty.channel.local.LocalAddress
import io.netty.channel.local.LocalChannel
import io.netty.channel.local.LocalIoHandler
import io.netty.channel.local.LocalServerChannel
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlushCoalescerTest {

    private class FlushCounter : ChannelOutboundHandlerAdapter() {
        @Volatile
        var flushes = 0
        val written = CopyOnWriteArrayList<Any>()

        override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
            written.add(msg)
            ctx.write(msg, promise)
        }

        override fun flush(ctx: ChannelHandlerContext) {
            flushes++
            ctx.flush()
        }
    }

    private class CoalescingHandler : ChannelDuplexHandler() {
        private val coalescer = FlushCoalescer { (it as String).startsWith("own") }

        override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
            coalescer.written(msg)
            ctx.write(msg, promise)
        }

        override fun flush(ctx: ChannelHandlerContext) = coalescer.flush(ctx)

        override fun close(ctx: ChannelHandlerContext, promise: ChannelPromise) {
            coalescer.flushPending(ctx)
            ctx.close(promise)
        }

        override fun handlerRemoved(ctx: ChannelHandlerContext) = coalescer.flushPending(ctx)
    }

    private val group = MultiThreadIoEventLoopGroup(1, LocalIoHandler.newFactory())
    private val counter = FlushCounter()
    private val handler = CoalescingHandler()
    private val server: Channel = ServerBootstrap()
        .group(group)
        .channel(LocalServerChannel::class.java)
        .childHandler(ChannelInboundHandlerAdapter())
        .bind(LocalAddress.ANY)
        .sync()
        .channel()
    private val client: Channel = Bootstrap()
        .group(group)
        .channel(LocalChannel::class.java)
        .handler(object : ChannelInitializer<Channel>() {
            override fun initChannel(ch: Channel) {
                ch.pipeline().addLast(counter, handler)
            }
        })
        .connect(server.localAddress())
        .sync()
        .channel()

    @AfterTest
    fun shutdown() {
        group.shutdownGracefully(0, 1, TimeUnit.SECONDS).sync()
    }

    private fun send(message: String) {
        client.writeAndFlush(message)
    }

    private fun queueTogether(vararg tasks: () -> Unit) {
        val gate = CountDownLatch(1)
        client.eventLoop().execute { gate.await() }
        for (task in tasks) client.eventLoop().execute(task)
        gate.countDown()
        drain()
        drain()
    }

    private fun drain() {
        assertTrue(client.eventLoop().submit {}.await(5, TimeUnit.SECONDS))
    }

    @Test
    fun coalescesQueuedOwnFlushes() {
        var flushesBeforeDrain = -1

        queueTogether(
            { send("own-1") },
            { send("own-2") },
            { send("own-3") },
            { flushesBeforeDrain = counter.flushes }
        )

        assertEquals(0, flushesBeforeDrain)
        assertEquals(1, counter.flushes)
        assertEquals(listOf<Any>("own-1", "own-2", "own-3"), counter.written.toList())
    }

    @Test
    fun flushesImmediatelyForOtherPackets() {
        var flushes = -1

        queueTogether({
            send("other")
            flushes = counter.flushes
        })

        assertEquals(1, flushes)
        assertEquals(1, counter.flushes)
    }

    @Test
    fun otherPacketCarriesPendingOwnPackets() {
        var flushes = -1

        queueTogether({
            send("own-1")
            send("other")
            flushes = counter.flushes
        })

        assertEquals(1, flushes)
        assertEquals(1, counter.flushes)
        assertEquals(listOf<Any>("own-1", "other"), counter.written.toList())
    }

    @Test
    fun schedulesAgainAfterDeferredFlush() {
        queueTogether({ send("own-1") })
        queueTogether({ send("own-2") })

        assertEquals(2, counter.flushes)
    }

    @Test
    fun flushesPendingPacketsWhenRemoved() {
        var flushes = -1

        queueTogether({
            send("own-1")
            client.pipeline().remove(handler)
            flushes = counter.flushes
        })

        assertEquals(1, flushes)
        assertEquals(1, counter.flushes)
    }

    @Test
    fun flushesPendingPacketsBeforeClose() {
        var flushes = -1

        queueTogether({
            send("own-1")
            client.close()
            flushes = counter.flushes
        })

        assertEquals(1, flushes)
        assertEquals(1, counter.flushes)
    }
}
