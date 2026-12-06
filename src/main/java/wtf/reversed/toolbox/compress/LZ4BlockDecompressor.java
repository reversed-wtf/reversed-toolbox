package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;

final class LZ4BlockDecompressor implements Decompressor {
    static final LZ4BlockDecompressor INSTANCE = new LZ4BlockDecompressor();

    private LZ4BlockDecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);
        int written = decompress(src, srcOffset, srcLength, dst, dstOffset, dstLength, dstOffset);
        if (written != dstLength) {
            throw new DecompressorException("Expected " + dstLength + " bytes, got " + written);
        }
    }

    static int decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength,
        int dstStart
    ) {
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
