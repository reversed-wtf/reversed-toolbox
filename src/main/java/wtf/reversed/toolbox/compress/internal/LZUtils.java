package wtf.reversed.toolbox.compress.internal;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.internal.*;

import java.util.*;

public final class LZUtils {
    private LZUtils() {
    }

    public static int getUnsigned(byte[] src, int srcPos, int srcEnd) {
        if (srcPos >= srcEnd) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Byte.toUnsignedInt(src[srcPos]);
    }

    public static int getUnsignedShortLE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 2) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Short.toUnsignedInt(ByteArrays.getShortLE(src, srcPos));
    }

    public static int getUnsignedShortBE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 2) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Short.toUnsignedInt(ByteArrays.getShortBE(src, srcPos));
    }

    public static int getIntLE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 4) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return ByteArrays.getIntLE(src, srcPos);
    }

    public static long getLongLE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 8) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return ByteArrays.getLongLE(src, srcPos);
    }

    public static void copyLiteral(
        byte[] src, int srcOffset, int srcLength, int srcPos,
        byte[] dst, int dstOffset, int dstLength, int dstPos,
        int length
    ) {
        if (length < 0 ||
            srcPos < srcOffset || length > srcOffset + srcLength - srcPos ||
            dstPos < dstOffset || length > dstOffset + dstLength - dstPos
        ) {
            throw new DecompressorException("Literal out of bounds: " +
                "source=" + (srcPos - srcOffset) + "/" + srcLength + ", " +
                "target=" + (dstPos - dstOffset) + "/" + dstLength + ", " +
                "length=" + length);
        }
        System.arraycopy(src, srcPos, dst, dstPos, length);
    }

    public static void copyReference(
        byte[] dst, int dstOffset, int dstLength,
        int dstPos, int offset, int length
    ) {
        if (offset <= 0 ||
            length < 0 ||
            dstPos < dstOffset ||
            offset > dstPos - dstOffset ||
            length > dstOffset + dstLength - dstPos
        ) {
            throw new DecompressorException("Backreference out of bounds: " +
                "position=" + (dstPos - dstOffset) + "/" + dstLength + ", " +
                "offset=" + offset + ", " +
                "length=" + length);
        }

        int srcPos = dstPos - offset;
        if (offset == 1) {
            Arrays.fill(dst, dstPos, dstPos + length, dst[srcPos]);
        } else if (offset >= length) {
            System.arraycopy(dst, srcPos, dst, dstPos, length);
        } else {
            System.arraycopy(dst, srcPos, dst, dstPos, offset);
            int copied = offset;
            do {
                int chunk = Math.min(copied, length - copied);
                System.arraycopy(dst, dstPos, dst, dstPos + copied, chunk);
                copied += chunk;
            } while (copied < length);
        }
    }
}