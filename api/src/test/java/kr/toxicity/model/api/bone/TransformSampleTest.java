/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bone;

import kr.toxicity.model.api.util.FunctionUtil;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TransformSampleTest {

    @Test
    void readsThrottledScaleOncePerFrame() {
        var reads = new AtomicInteger();
        var throttled = FunctionUtil.throttleTickFloat(0L, () -> reads.incrementAndGet());
        var sample = new TransformSample();

        assertEquals(1F, sample.scale(throttled));
        assertEquals(1F, sample.scale(throttled));
        assertEquals(1, reads.get());
    }

    @Test
    void readsCustomScaleForEveryBone() {
        var reads = new AtomicInteger();
        FloatSupplier custom = () -> reads.incrementAndGet();
        var sample = new TransformSample();

        assertEquals(1F, sample.scale(custom));
        assertEquals(2F, sample.scale(custom));
    }

    @Test
    void doesNotKeepZeroScale() {
        var reads = new AtomicInteger();
        var throttled = FunctionUtil.throttleTickFloat(0L, () -> reads.getAndIncrement());
        var sample = new TransformSample();

        assertEquals(0F, sample.scale(throttled));
        assertEquals(1F, sample.scale(throttled));
    }

    @Test
    void readsThrottledPositionOncePerFrame() {
        var reads = new AtomicInteger();
        var position = new Vector3f(1, 2, 3);
        var throttled = FunctionUtil.throttleTick(0L, () -> {
            reads.incrementAndGet();
            return position;
        });
        var sample = new TransformSample();

        assertSame(position, sample.position(throttled));
        assertSame(position, sample.position(throttled));
        assertEquals(1, reads.get());
    }

    @Test
    void readsCustomPositionForEveryBone() {
        var reads = new AtomicInteger();
        Supplier<Vector3f> custom = () -> new Vector3f(reads.incrementAndGet());
        var sample = new TransformSample();

        sample.position(custom);
        sample.position(custom);

        assertEquals(2, reads.get());
    }
}
