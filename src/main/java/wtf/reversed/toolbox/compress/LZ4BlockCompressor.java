package wtf.reversed.toolbox.compress;

import net.jpountz.lz4.*;
import wtf.reversed.toolbox.compress.internal.*;

final class LZ4BlockCompressor implements Compressor {
    static final LZ4BlockCompressor INSTANCE = new LZ4BlockCompressor();

    private final LZ4Compressor compressor = LZ4Factory.fastestInstance().fastCompressor();

    private LZ4BlockCompressor() {
    }

    @Override
    public int compress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Preconditions.checkSlices(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        try {
            return compressor.compress(src, srcOffset, srcLength, dst, dstOffset, dstLength);
        } catch (LZ4Exception e) {
            throw new CompressorException(
                "Destination too small: " + dstLength + " bytes, need up to " + maxCompressedLength(srcLength), e);
        }
    }

    @Override
    public int maxCompressedLength(int length) {
        return compressor.maxCompressedLength(length);
    }
}
