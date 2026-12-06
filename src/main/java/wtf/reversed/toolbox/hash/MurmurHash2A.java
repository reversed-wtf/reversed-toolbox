package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.util.*;

import static wtf.reversed.toolbox.hash.MurmurShared.*;

record MurmurHash2A(int seed) implements HashFunction {
    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        int pos = offset;
        int end = offset + length;

        int h = seed;

        while (pos <= end - 4) {
            h = mmix(h, ByteArrays.getIntLE(array, pos));
            pos += 4;
        }

        h = mmix(h, readRemainingInt(array, pos, end));
        h = mmix(h, length);

        h ^= h >>> 13;
        h *= M;
        h ^= h >>> 15;

        return HashCode.ofInt(h);
    }
}
