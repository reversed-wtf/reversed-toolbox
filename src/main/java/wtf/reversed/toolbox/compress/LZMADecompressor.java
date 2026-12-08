package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.compress.lzma.*;

final class LZMADecompressor implements Decompressor {
    static final LZMADecompressor INSTANCE = new LZMADecompressor();

    private LZMADecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Preconditions.checkSlices(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        int srcPos = srcOffset;
        int srcEnd = srcOffset + srcLength;

        LZMAProperties properties = LZMAProperties.read(src, srcPos, srcEnd);
        srcPos += LZMAProperties.BYTES;
        long uncompressedSize = LZUtils.getLongLE(src, srcPos, srcEnd);
        srcPos += 8;

        if (uncompressedSize != -1 && uncompressedSize != dstLength) {
            throw new DecompressorException("Size mismatch: header=" + uncompressedSize + ", destination=" + dstLength);
        }
        new LZMADecoder(src, srcPos, srcEnd - srcPos, properties)
            .decode(dst, dstOffset, dstLength, uncompressedSize == -1);
    }
}
