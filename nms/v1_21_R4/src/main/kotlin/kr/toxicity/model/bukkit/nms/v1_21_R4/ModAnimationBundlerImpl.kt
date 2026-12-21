/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.nms.v1_21_R4

import kr.toxicity.model.api.nms.ModAnimationBundler
import kr.toxicity.model.api.platform.PlatformPlayer
import kr.toxicity.model.api.util.MathUtil
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket
import net.minecraft.server.MinecraftServer
import org.bukkit.craftbukkit.entity.CraftPlayer
import org.joml.Quaternionf
import org.joml.Vector3f

internal class ModAnimationBundlerImpl(initialCapacity: Int) : ModAnimationBundler {

    companion object {

        const val KEY = "modelengine:bulk_data"

        const val PACKET_TYPE_BULK_DATA = 0x00

        const val FIELD_TRANSLATION = 1 shl 0
        const val FIELD_LEFT_ROTATION = 1 shl 1
        const val FIELD_SCALE = 1 shl 2
        const val FIELD_TRANSFORM_DURATION = 1 shl 4
    }

    private val packet by lazy {
        useByteBuf { buffer ->
            ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.decode(
                RegistryFriendlyByteBuf(
                    buffer,
                    MinecraftServer.getServer().registryAccess()
                ).apply {
                    writeUtf(KEY)
                    useByteBuf {
                        it.writeByte(PACKET_TYPE_BULK_DATA)
                        it.writeVarInt(entries.size)
                        for (entry in entries) entry.write(it)
                        writeBytes(it)
                    }
                }
            )
        }
    }

    private val entries = ArrayList<Entry>(initialCapacity)

    override fun send(player: PlatformPlayer) {
        (player.unwarp() as CraftPlayer).handle.connection.send(packet)
    }

    fun append(id: Int, translation: Vector3f?, rotation: Quaternionf?, scale: Vector3f?, duration: Int) {
        entries += Entry(id, translation, rotation, scale, duration)
    }

    private class Entry(
        private val id: Int,
        private val translation: Vector3f?,
        private val rotation: Quaternionf?,
        private val scale: Vector3f?,
        private val duration: Int
    ) {
        fun write(buffer: FriendlyByteBuf) {
            var mask = FIELD_TRANSFORM_DURATION
            if (translation != null) mask = mask or FIELD_TRANSLATION
            if (rotation != null) mask = mask or FIELD_LEFT_ROTATION
            if (scale != null) mask = mask or FIELD_SCALE
            buffer.writeVarInt(id)
            buffer.writeByte(mask)
            translation?.let { buffer.writeVector(it) }
            rotation?.let {
                buffer.writeHalf(it.x)
                buffer.writeHalf(it.y)
                buffer.writeHalf(it.z)
                buffer.writeHalf(it.w)
            }
            scale?.let { buffer.writeVector(it) }
            buffer.writeVarInt(duration)
        }

        private fun FriendlyByteBuf.writeVector(vector: Vector3f) {
            writeHalf(vector.x)
            writeHalf(vector.y)
            writeHalf(vector.z)
        }

        private fun FriendlyByteBuf.writeHalf(value: Float) {
            writeShort(MathUtil.floatToHalf(value).toInt())
        }
    }
}
