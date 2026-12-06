package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.util.*;

final class FarmHashFingerprint64 implements HashFunction {
    static final FarmHashFingerprint64 INSTANCE = new FarmHashFingerprint64();

    // Some primes between 2^63 and 2^64 for various uses.
    private static final long K0 = 0xC3A5_C85C_97CB_3127L;
    private static final long K1 = 0xB492_B66F_BE98_F273L;
    private static final long K2 = 0x9AE1_6A3B_2F90_404FL;
    private static final long SEED = 81;

    private FarmHashFingerprint64() {
    }

    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        return HashCode.ofLong(fingerprint(array, offset, length));
    }

    private static long fingerprint(byte[] array, int offset, int length) {
        int end = offset + length;

        if (length <= 32) {
            if (length <= 16) {
                return hashLength0to16(array, offset, length, end);
            } else {
                return hashLength17to32(array, offset, length, end);
            }
        } else if (length <= 64) {
            return hashLength33to64(array, offset, length, end);
        } else {
            return hashLength65Plus(array, offset, length, end);
        }
    }

    private static long shiftMix(long val) {
        return val ^ (val >>> 47);
    }

    private static long hashLength16(long u, long v, long mul) {
        long a = (u ^ v) * mul;
        a ^= (a >>> 47);
        long b = (v ^ a) * mul;
        b ^= (b >>> 47);
        b *= mul;
        return b;
    }

    private static long weakHashLength32WithSeedsLo(byte[] array, int offset, long a) {
        long w = ByteArrays.getLongLE(array, offset);
        long x = ByteArrays.getLongLE(array, offset + 8);
        long y = ByteArrays.getLongLE(array, offset + 16);
        long z = ByteArrays.getLongLE(array, offset + 24);
        return a + w + x + y + z;
    }

    private static long weakHashLength32WithSeedsHi(byte[] array, int offset, long a, long b) {
        long w = ByteArrays.getLongLE(array, offset);
        long x = ByteArrays.getLongLE(array, offset + 8);
        long y = ByteArrays.getLongLE(array, offset + 16);
        long z = ByteArrays.getLongLE(array, offset + 24);

        long aw = a + w;
        return Long.rotateRight(b + aw + z, 21)
            + Long.rotateRight(aw + x + y, 44)
            + aw;
    }

    private static long hashLength0to16(byte[] array, int offset, int length, int end) {
        if (length >= 8) {
            long mul = K2 + length * 2L;
            long a = ByteArrays.getLongLE(array, offset) + K2;
            long b = ByteArrays.getLongLE(array, end - 8);
            long c = Long.rotateRight(b, 37) * mul + a;
            long d = (Long.rotateRight(a, 25) + b) * mul;
            return hashLength16(c, d, mul);
        }
        if (length >= 4) {
            long mul = K2 + length * 2L;
            long a = Integer.toUnsignedLong(ByteArrays.getIntLE(array, offset));
            long b = Integer.toUnsignedLong(ByteArrays.getIntLE(array, end - 4));
            return hashLength16(length + (a << 3), b, mul);
        }
        if (length > 0) {
            int a = Byte.toUnsignedInt(array[offset]);
            int b = Byte.toUnsignedInt(array[offset + (length >>> 1)]);
            int c = Byte.toUnsignedInt(array[end - 1]);

            int y = a + (b << 8);
            int z = length + (c << 2);
            return shiftMix(y * K2 ^ z * K0) * K2;
        }
        return K2;
    }

    private static long hashLength17to32(byte[] array, int offset, int length, int end) {
        long mul = K2 + length * 2L;
        long a = ByteArrays.getLongLE(array, offset) * K1;
        long b = ByteArrays.getLongLE(array, offset + 8);
        long c = ByteArrays.getLongLE(array, end - 8) * mul;
        long d = ByteArrays.getLongLE(array, end - 16) * K2;

        return hashLength16(Long.rotateRight(a + b, 43) + Long.rotateRight(c, 30) + d, a + Long.rotateRight(b + K2, 18) + c, mul);
    }

    private static long hashLength33to64(byte[] array, int offset, int length, int end) {
        long mul = K2 + length * 2L;
        long a = ByteArrays.getLongLE(array, offset) * K2;
        long b = ByteArrays.getLongLE(array, offset + 8);
        long c = ByteArrays.getLongLE(array, end - 8) * mul;
        long d = ByteArrays.getLongLE(array, end - 16) * K2;
        long y = Long.rotateRight(a + b, 43) + Long.rotateRight(c, 30) + d;
        long z = hashLength16(y, a + Long.rotateRight(b + K2, 18) + c, mul);
        long e = ByteArrays.getLongLE(array, offset + 16) * mul;
        long f = ByteArrays.getLongLE(array, offset + 24);
        long g = (y + ByteArrays.getLongLE(array, end - 32)) * mul;
        long h = (z + ByteArrays.getLongLE(array, end - 24)) * mul;

        return hashLength16(Long.rotateRight(e + f, 43) + Long.rotateRight(g, 30) + h, e + Long.rotateRight(f + a, 18) + g, mul);
    }

    private static long hashLength65Plus(byte[] array, int offset, int length, int end) {
        // For strings over 64 bytes we loop.  Internal state consists of
        // 56 bytes: v, w, x, y, and z.
        long x = SEED;
        @SuppressWarnings("NumericOverflow")
        long y = SEED * K1 + 113;
        long z = shiftMix(y * K2 + 113) * K2;
        long vLo = 0, vHi = 0;
        long wLo = 0, wHi = 0;
        int pos = offset;
        x = x * K2 + ByteArrays.getLongLE(array, pos);

        do {
            x = Long.rotateRight(x + y + vLo + ByteArrays.getLongLE(array, pos + 8), 37) * K1;
            y = Long.rotateRight(y + vHi + ByteArrays.getLongLE(array, pos + 48), 42) * K1;
            x ^= wHi;
            y += vLo + ByteArrays.getLongLE(array, pos + 40);
            z = Long.rotateRight(z + wLo, 33) * K1;
            long t = ByteArrays.getLongLE(array, pos + 16);
            vLo = weakHashLength32WithSeedsLo(array, pos, vHi * K1);
            vHi = weakHashLength32WithSeedsHi(array, pos, vHi * K1, x + wLo);
            wLo = weakHashLength32WithSeedsLo(array, pos + 32, z + wHi);
            wHi = weakHashLength32WithSeedsHi(array, pos + 32, z + wHi, y + t);
            t = x;
            x = z;
            z = t;
            pos += 64;
        } while (pos < end - 64);

        long mul = K1 + ((z & 0xff) << 1);
        // Make pos point to the last 64 bytes of input.
        pos = end - 64;
        wLo += ((length - 1) & 63);
        vLo += wLo;
        wLo += vLo;
        x = Long.rotateRight(x + y + vLo + ByteArrays.getLongLE(array, pos + 8), 37) * mul;
        y = Long.rotateRight(y + vHi + ByteArrays.getLongLE(array, pos + 48), 42) * mul;
        x ^= wHi * 9;
        y += vLo * 9 + ByteArrays.getLongLE(array, pos + 40);
        z = Long.rotateRight(z + wLo, 33) * mul;
        long t = ByteArrays.getLongLE(array, pos + 16);
        vLo = weakHashLength32WithSeedsLo(array, pos, vHi * mul);
        vHi = weakHashLength32WithSeedsHi(array, pos, vHi * mul, x + wLo);
        wLo = weakHashLength32WithSeedsLo(array, pos + 32, z + wHi);
        wHi = weakHashLength32WithSeedsHi(array, pos + 32, z + wHi, y + t);
        return hashLength16(hashLength16(vLo, wLo, mul) + shiftMix(y) * K0 + x, hashLength16(vHi, wHi, mul) + z, mul);
    }
}
