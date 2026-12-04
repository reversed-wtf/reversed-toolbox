package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.util.*;

final class FNV1A_64 implements HashFunction {
    static final FNV1A_64 INSTANCE = new FNV1A_64();

    private static final long FNV_BASIS = 0xCBF2_9CE4_8422_2325L;
    private static final long FNV_PRIME = 0x0000_0100_0000_01B3L;

    private FNV1A_64() {
    }

    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);

        long hash = FNV_BASIS;
        for (int pos = offset, end = offset + length; pos < end; pos++) {
            hash ^= Byte.toUnsignedLong(array[pos]);
            hash *= FNV_PRIME;
        }
        return HashCode.ofLong(hash);
    }
}
