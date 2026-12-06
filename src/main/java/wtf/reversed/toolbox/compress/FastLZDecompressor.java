package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;

final class FastLZDecompressor implements Decompressor {
    static final FastLZDecompressor INSTANCE = new FastLZDecompressor();

    private FastLZDecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);
        int srcEnd = srcOffset + srcLength;
        int srcPos = srcOffset;
        int dstPos = dstOffset;

        int header = LZUtils.getUnsigned(src, srcPos++, srcEnd);
        int level = header >>> 5;
        if (level > 1) {
            throw new DecompressorException("Invalid level: " + level);
        }

        int opcode = header & 0x1F; // Could have had a pretty loop, but no
        while (true) {
            if ((opcode & 0xE0) == 0x00) {
                // If the upper 3 bits are 0, we have a literal
                int literalLength = (opcode & 0x1F) + 1;
                LZUtils.copyLiteral(
                    src, srcOffset, srcLength, srcPos,
                    dst, dstOffset, dstLength, dstPos,
                    literalLength);
                srcPos += literalLength;
                dstPos += literalLength;
            } else {
                // Otherwise we have a match of at least 2
                int matchLength = (opcode >> 5) + 2;
                if ((opcode & 0xE0) == 0xE0) {
                    // If all upper bits are set, we have a long match
                    if (level == 0) {
                        matchLength += LZUtils.getUnsigned(src, srcPos++, srcEnd);
                    } else {
                        int temp;
                        do {
                            temp = LZUtils.getUnsigned(src, srcPos++, srcEnd);
                            matchLength += temp;
                        } while (temp == 0xFF);
                    }
                }

                // Then we handle the offset
                int offset = ((opcode & 0x1F) << 8) + 1;
                if (level == 0) {
                    offset += LZUtils.getUnsigned(src, srcPos++, srcEnd);
                } else {
                    int temp = LZUtils.getUnsigned(src, srcPos++, srcEnd);
                    offset += temp;

                    if (temp == 0xFF && (opcode & 0x1F) == 0x1F) {
                        offset += LZUtils.getUnsignedShortBE(src, srcPos, srcEnd);
                        srcPos += 2;
                    }
                }

                LZUtils.copyReference(
                    dst, dstOffset, dstLength,
                    dstPos, offset, matchLength);
                dstPos += matchLength;
            }

            if (srcPos >= srcEnd) {
                break;
            }
            opcode = LZUtils.getUnsigned(src, srcPos++, srcEnd);
        }

        if (dstPos != dstOffset + dstLength) {
            throw new DecompressorException("Expected " + dstLength + " bytes, got " + (dstPos - dstOffset));
        }
    }
}
