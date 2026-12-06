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

        try {
            LZMADecoder.decompress(src, srcOffset, srcLength, dst, dstOffset, dstLength);
        } catch (DecompressorException e) {
            throw e;
        } catch (Exception e) {
            throw new DecompressorException("Failed to decompress LZMA data", e);
        }
    }
}
