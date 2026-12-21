/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.nms.v1_21_R6

import io.netty.channel.ChannelHandlerContext

internal class FlushCoalescer(
    private val isCoalescable: (Any) -> Boolean
) {
    private var coalescablePending = false
    private var immediatePending = false
    private var scheduled = false

    fun written(message: Any) {
        if (isCoalescable(message)) coalescablePending = true else immediatePending = true
    }

    fun flush(context: ChannelHandlerContext) {
        if (immediatePending || !coalescablePending) return flushNow(context)
        if (scheduled) return
        scheduled = true
        context.executor().execute {
            scheduled = false
            flushPending(context)
        }
    }

    fun flushPending(context: ChannelHandlerContext) {
        if (coalescablePending || immediatePending) flushNow(context)
    }

    private fun flushNow(context: ChannelHandlerContext) {
        coalescablePending = false
        immediatePending = false
        context.flush()
    }
}
