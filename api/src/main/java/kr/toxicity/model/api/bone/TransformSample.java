/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bone;

import kr.toxicity.model.api.util.FunctionUtil;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.function.Supplier;

/**
 * Values shared by the bones of one transformation frame, so that a tick-throttled supplier is read once per frame.
 * Instances are confined to a single thread.
 * <pre>{@code
 * var sample = new TransformSample();
 * bone.sendTransformation(context, null, bundler, sample);
 * }</pre>
 *
 * @since 3.9.0
 */
@ApiStatus.Internal
public final class TransformSample {

    private @Nullable FloatSupplier scaleSource;
    private float scale;
    private @Nullable Supplier<Vector3f> positionSource;
    private @Nullable Vector3f position;

    /**
     * Creates an empty sample for one frame.
     * <pre>{@code
     * var sample = new TransformSample();
     * }</pre>
     *
     * @since 3.9.0
     */
    public TransformSample() {
    }

    float scale(@NotNull FloatSupplier source) {
        if (source == scaleSource) return scale;
        var value = source.getAsFloat();
        if (value != 0F && FunctionUtil.isThrottled(source)) {
            scaleSource = source;
            scale = value;
        }
        return value;
    }

    @NotNull Vector3f position(@NotNull Supplier<Vector3f> source) {
        var cached = position;
        if (cached != null && source == positionSource) return cached;
        var value = source.get();
        if (FunctionUtil.isThrottled(source)) {
            positionSource = source;
            position = value;
        }
        return value;
    }
}
