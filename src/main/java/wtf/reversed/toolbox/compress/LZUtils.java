package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.internal.*;

import java.util.*;

final class LZUtils {
    private LZUtils() {
    }

    static void copyLiteral(Bytes src, int srcOff, Bytes.Mutable dst, int dstOff, int len) {
        try {
            src.slice(srcOff, len).copyTo(dst, dstOff);
        } catch (IndexOutOfBoundsException e) {
            throw new DecompressorException("Literal out of bounds: " +
                "source=" + srcOff + ", target=" + dstOff + ", length=" + len, e);
        }
    }

    static void copyReference(Bytes.Mutable dst, int dstOff, int offset, int length) {
        if (offset <= 0) {
            throw new DecompressorException("Backreference out of bounds: " +
                "position=" + dstOff + ", offset=" + offset + ", length=" + length);
        }

        try {
            int srcPos = dstOff - offset;
            if (offset == 1) {
                byte b = dst.get(dstOff - 1);
                dst.slice(dstOff, length).fill(b);
            } else if (offset >= length) {
                dst.slice(srcPos, length).copyTo(dst, dstOff);
            } else {
                dst.slice(srcPos, offset).copyTo(dst, dstOff);
                int copied = offset;
                do {
                    int chunk = Math.min(copied, length - copied);
                    dst.slice(dstOff, chunk).copyTo(dst, dstOff + copied);
                    copied += chunk;
                } while (copied < length);
            }
        } catch (IndexOutOfBoundsException e) {
            throw new DecompressorException("Backreference out of bounds: " +
                "position=" + dstOff + ", offset=" + offset + ", length=" + length);
        }
    }

    static int getUnsigned(byte[] src, int srcPos, int srcEnd) {
        if (srcPos >= srcEnd) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Byte.toUnsignedInt(src[srcPos]);
    }

    static int getUnsignedShortLE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 2) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Short.toUnsignedInt(ByteArrays.getShortLE(src, srcPos));
    }

    static int getUnsignedShortBE(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 2) {
            throw new DecompressorException("Unexpected end of input at " + srcPos);
        }
        return Short.toUnsignedInt(ByteArrays.getShortBE(src, srcPos));
    }

    static void copyLiteral(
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

    static void copyReference(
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