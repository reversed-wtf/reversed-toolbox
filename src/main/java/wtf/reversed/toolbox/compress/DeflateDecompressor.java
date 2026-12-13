package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.internal.*;

import java.util.zip.*;

final class DeflateDecompressor implements Decompressor {
    private final boolean nowrap;

    DeflateDecompressor(boolean nowrap) {
        this.nowrap = nowrap;
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Preconditions.checkSlices(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        try (Inflater inflater = new Inflater(nowrap)) {
            inflater.setInput(src, srcOffset, srcLength);

            int total = 0;
            while (!inflater.finished()) {
                int count;
                try {
                    count = inflater.inflate(dst, dstOffset + total, dstLength - total);
                } catch (DataFormatException e) {
                    throw new DecompressorException("Invalid compressed data", e);
                }
                if (count == 0 && !inflater.finished()) {
                    if (inflater.needsInput()) {
                        if (total == dstLength && endsWithSyncFlush(src, srcOffset, srcLength)) {
                            break;
                        }
                        throw new DecompressorException("Truncated input");
                    }
                    if (inflater.needsDictionary()) {
                        throw new DecompressorException("Preset dictionary not supported");
                    }
                    throw new DecompressorException("Output is larger than " + dstLength + " bytes");
                }
                total += count;
            }
            if (total != dstLength) {
                throw new DecompressorException("Expected " + dstLength + " bytes, got " + total);
            }
        }
    }

    // Empty stored block: length = 0x0000, inverted length = 0xFFFF
    private boolean endsWithSyncFlush(byte[] src, int srcOffset, int srcLength) {
        return srcLength >= 4
            && ByteArrays.getIntBE(src, srcOffset + srcLength - 4) == 0x0000_FFFF;
    }
}
