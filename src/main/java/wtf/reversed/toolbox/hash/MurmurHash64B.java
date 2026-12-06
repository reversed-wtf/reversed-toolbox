package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.util.*;

import static wtf.reversed.toolbox.hash.MurmurShared.*;

record MurmurHash64B(long seed) implements HashFunction {
    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        int pos = offset;
        int end = offset + length;

        int h1 = (int) seed ^ length;
        int h2 = (int) (seed >>> 32);

        while (pos <= end - 8) {
            h1 = mmix(h1, ByteArrays.getIntLE(array, pos));
            h2 = mmix(h2, ByteArrays.getIntLE(array, pos + 4));
            pos += 8;
        }

        if (pos <= end - 4) {
            h1 = mmix(h1, ByteArrays.getIntLE(array, pos));
            pos += 4;
        }

        if (pos < end) {
            h2 ^= readRemainingInt(array, pos, end);
            h2 *= M;
        }

        h1 = (h1 ^ (h2 >>> 18)) * M;
        h2 = (h2 ^ (h1 >>> 22)) * M;
        h1 = (h1 ^ (h2 >>> 17)) * M;
        h2 = (h2 ^ (h1 >>> 19)) * M;

        return HashCode.ofLong((long) h1 << 32 | Integer.toUnsignedLong(h2));
    }
}
