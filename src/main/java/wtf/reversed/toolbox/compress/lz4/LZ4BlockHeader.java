package wtf.reversed.toolbox.compress.lz4;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.internal.*;

public record LZ4BlockHeader(
    int blockSize,
    boolean uncompressed
) {
    public static LZ4BlockHeader read(byte[] src, int srcPos, int srcEnd, int blockMaximumSize) {
        if (srcPos > srcEnd - 4) {
            throw new DecompressorException("Truncated block header");
        }
        int value = ByteArrays.getIntLE(src, srcPos);
        int blockSize = value & 0x7FFF_FFFF;
        boolean uncompressed = (value & 0x8000_0000) != 0;
        if (blockSize > blockMaximumSize) {
            throw new DecompressorException("Block size bigger than block maximum size");
        }
        return new LZ4BlockHeader(blockSize, uncompressed);
    }

    public boolean isEndMark() {
        return blockSize == 0 && !uncompressed;
    }
}
