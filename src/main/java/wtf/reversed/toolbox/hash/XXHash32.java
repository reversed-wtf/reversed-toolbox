package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.util.*;

record XXHash32(int seed) implements HashFunction {
    private static final int PRIME32_1 = 0x9E37_79B1;
    private static final int PRIME32_2 = 0x85EB_CA77;
    private static final int PRIME32_3 = 0xC2B2_AE3D;
    private static final int PRIME32_4 = 0x27D4_EB2F;
    private static final int PRIME32_5 = 0x1656_67B1;

    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        int pos = offset;
        int end = offset + length;

        int acc;
        int limit = end - 16;
        if (pos <= limit) {
            // Step 1: Initialize internal accumulators
            int acc1 = seed + PRIME32_1 + PRIME32_2;
            int acc2 = seed + PRIME32_2;
            int acc3 = seed;
            int acc4 = seed - PRIME32_1;

            // Step 2: Process stripes
            do {
                acc1 = round(acc1, ByteArrays.getIntLE(array, pos));
                acc2 = round(acc2, ByteArrays.getIntLE(array, pos + 4));
                acc3 = round(acc3, ByteArrays.getIntLE(array, pos + 8));
                acc4 = round(acc4, ByteArrays.getIntLE(array, pos + 12));
                pos += 16;
            } while (pos <= limit);

            // Step 3: Accumulator convergence
            acc = Integer.rotateLeft(acc1, 1)
                + Integer.rotateLeft(acc2, 7)
                + Integer.rotateLeft(acc3, 12)
                + Integer.rotateLeft(acc4, 18);
        } else {
            // Special case: input is less than 16 bytes
            acc = seed + PRIME32_5;
        }

        // Step 4: Add input length
        acc = acc + length;

        // Step 5: Consume remaining input
        while (pos <= end - 4) {
            int lane = ByteArrays.getIntLE(array, pos);
            acc = acc + (lane * PRIME32_3);
            acc = Integer.rotateLeft(acc, 17) * PRIME32_4;
            pos += 4;
        }

        while (pos < end) {
            int lane = Byte.toUnsignedInt(array[pos]);
            acc = acc + (lane * PRIME32_5);
            acc = Integer.rotateLeft(acc, 11) * PRIME32_1;
            pos++;
        }

        // Step 6: Final mix (avalanche)
        acc = acc ^ (acc >>> 15);
        acc = acc * PRIME32_2;
        acc = acc ^ (acc >>> 13);
        acc = acc * PRIME32_3;
        acc = acc ^ (acc >>> 16);

        return HashCode.ofInt(acc);
    }

    private static int round(int acc, int lane) {
        acc = acc + (lane * PRIME32_2);
        acc = Integer.rotateLeft(acc, 13);
        return acc * PRIME32_1;
    }
}
