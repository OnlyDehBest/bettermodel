/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnimationStateHandlerTest {

    private record Frame(float time) implements Timed {}

    private static AnimationIterator<Frame> loop() {
        return AnimationIterator.Type.LOOP.create(TimedStorage.listOf(List.of(new Frame(0.1F), new Frame(0.2F))));
    }

    private static String running(AnimationStateHandler<Frame> handler, int ticks) throws InterruptedException {
        // the predicates are cached for 50 ms of wall-clock time, like in production
        Thread.sleep(60);
        for (var i = 0; i < ticks; i++) handler.tick();
        return handler.runningAnimation().name();
    }

    @Test
    void walkPreemptsIdleAndKeepsLoopingUntilWalkingStops() throws InterruptedException {
        var walking = new AtomicBoolean();
        var handler = new AnimationStateHandler<Frame>(new Frame(0), (_, _) -> {});
        // same order and priority as TrackerBuiltInAnimation: idle, then walk
        handler.addAnimation("idle", loop(), AnimationModifier.builder().start(6).type(AnimationIterator.Type.LOOP).build(), () -> {});
        handler.addAnimation("walk", loop(), AnimationModifier.builder().start(6).predicate(walking::get).type(AnimationIterator.Type.LOOP).build(), () -> {});

        assertEquals("idle", running(handler, 20));

        walking.set(true);
        assertEquals("walk", running(handler, 20));
        assertEquals("walk", running(handler, 200));

        walking.set(false);
        assertEquals("idle", running(handler, 20));

        walking.set(true);
        assertEquals("walk", running(handler, 20));
    }
}
