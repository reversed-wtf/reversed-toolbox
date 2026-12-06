package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.internal.*;

final class MurmurShared {
    static final int M = 0x5BD1_E995;
    static final int R = 24;

    private MurmurShared() {
    }

    static int mmix(int h, int k) {
        k *= M;
        k ^= k >>> R;
        k *= M;
        h *= M;
        h ^= k;
        return h;
    }

    static int readRemainingInt(byte[] array, int start, int end) {
        int result = 0;
        for (int pos = end - 1; pos >= start; pos--) {
            result = result << 8 | Byte.toUnsignedInt(array[pos]);
        }
        return result;
    }

    static long readRemainingLong(byte[] array, int start, int end) {
        if (start <= end - 8) {
            return ByteArrays.getLongLE(array, start);
        }

        long result = 0;
        for (int pos = end - 1; pos >= start; pos--) {
            result = result << 8 | Byte.toUnsignedLong(array[pos]);
        }
        return result;
    }
}
