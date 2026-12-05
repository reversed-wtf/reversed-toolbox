package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.collect.*;

final class LZ4BlockDecompressor implements Decompressor {
    static final LZ4BlockDecompressor INSTANCE = new LZ4BlockDecompressor();

    private LZ4BlockDecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        int written = decompress(src, srcOffset, srcLength, dst, dstOffset, dstLength, dstOffset);
        if (written != dstLength) {
            throw new DecompressorException("Expected " + dstLength + " bytes, got " + written);
        }
    }

    static int decompress(Bytes src, Bytes.Mutable dst, int dstOffset) {
        // Special case
        if (dst.length() == 0) {
            if (src.length() != 1 || src.get(0) != 0) {
                throw new DecompressorException("Invalid empty block");
            }
            return 0;
        }

        int srcOff = 0;
        int dstOff = dstOffset;
        while (true) {
            int token = src.get(srcOff++);

            // Get the literal len
            int literalLength = (token >>> 4) & 0x0F;
            if (literalLength != 0) {
                if (literalLength == 15) {
                    int temp;
                    do {
                        temp = src.getUnsigned(srcOff++);
                        literalLength += temp;
                    } while (temp == 255);
                }

                // Copy the literal over
                LZUtils.copyLiteral(src, srcOff, dst, dstOff, literalLength);
                srcOff += literalLength;
                dstOff += literalLength;
            }

            // End of input check
            if (srcOff >= src.length()) {
                return dstOff - dstOffset;
            }

            // Get the match position, can't start before the output start
            int offset = src.getUnsignedShort(srcOff);
            srcOff += 2;

            // Get the match length
            int matchLength = token & 0x0F;
            if (matchLength == 15) {
                int temp;
                do {
                    temp = src.getUnsigned(srcOff++);
                    matchLength += temp;
                } while (temp == 255);
            }
            matchLength += 4;

            // Can't copy past the end of the output
            LZUtils.copyReference(dst, dstOff, offset, matchLength);
            dstOff += matchLength;
        }
    }

    static int decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength,
        int dstStart
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        // Special case
        if (dstLength == 0) {
            if (srcLength != 1 || src[srcOffset] != 0) {
                throw new DecompressorException("Invalid empty block");
            }
            return 0;
        }

        int srcEnd = srcOffset + srcLength;
        int srcPos = srcOffset;
        int dstPos = dstStart;
        while (true) {
            int token = LZUtils.getUnsigned(src, srcPos++, srcEnd);

            // Get the literal len
            int literalLength = token >>> 4;
            if (literalLength != 0) {
                if (literalLength == 15) {
                    literalLength = readLength(src, srcPos, srcEnd, 15);
                    srcPos += (literalLength + (255 - 15)) / 255;
                }

                // Copy the literal over
                LZUtils.copyLiteral(
                    src, srcOffset, srcLength, srcPos,
                    dst, dstOffset, dstLength, dstPos,
                    literalLength);
                srcPos += literalLength;
                dstPos += literalLength;
            }

            // End of input check
            if (srcPos >= srcEnd) {
                return dstPos - dstStart;
            }

            // Get the match position, can't start before the output start
            int offset = LZUtils.getUnsignedShortLE(src, srcPos, srcEnd);
            srcPos += 2;

            // Get the match length
            int matchLength = (token & 0x0F) + 4;
            if (matchLength == 19) {
                matchLength = readLength(src, srcPos, srcEnd, 19);
                srcPos += (matchLength + (255 - 19)) / 255;
            }

            // Can't copy past the end of the output
            LZUtils.copyReference(
                dst, dstOffset, dstLength, dstPos,
                offset, matchLength);
            dstPos += matchLength;
        }
    }

    private static int readLength(byte[] src, int srcPos, int srcEnd, int length) {
        int temp;
        do {
            temp = LZUtils.getUnsigned(src, srcPos++, srcEnd);
            length += temp;
        } while (temp == 255);
        return length;
    }
}
