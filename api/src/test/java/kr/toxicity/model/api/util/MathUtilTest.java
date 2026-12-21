/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MathUtilTest {

    @Test
    void toQuaternionMatchesIdentityRotationZyx() {
        var random = new Random(1);
        var destination = new Quaternionf(1, 2, 3, 4);
        for (int i = 0; i < 100_000; i++) {
            var vector = new Vector3f(random.nextFloat() * 720 - 360, random.nextFloat() * 720 - 360, random.nextFloat() * 720 - 360);
            var expected = new Quaternionf().rotateZYX(
                vector.z * MathUtil.DEGREES_TO_RADIANS,
                vector.y * MathUtil.DEGREES_TO_RADIANS,
                vector.x * MathUtil.DEGREES_TO_RADIANS
            );

            var actual = MathUtil.toQuaternion(vector, destination);

            assertEquals(expected, actual);
        }
    }
}
