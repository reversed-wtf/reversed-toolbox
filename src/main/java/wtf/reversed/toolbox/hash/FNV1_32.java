package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.util.*;

final class FNV1_32 implements HashFunction {
    static final FNV1_32 INSTANCE = new FNV1_32();

    private static final int FNV_BASIS = 0x811C_9DC5;
    private static final int FNV_PRIME = 0x0100_0193;

    private FNV1_32() {
    }

    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);

        int hash = FNV_BASIS;
        for (int pos = offset, end = offset + length; pos < end; pos++) {
            hash *= FNV_PRIME;
            hash ^= Byte.toUnsignedInt(array[pos]);
        }
        return HashCode.ofInt(hash);
    }
}
