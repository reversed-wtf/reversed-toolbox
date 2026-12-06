package wtf.reversed.toolbox.compress;

import org.tukaani.xz.*;
import wtf.reversed.toolbox.compress.internal.*;

import java.io.*;

final class LZMADecompressor implements Decompressor {
    private static final int MEMORY_LIMIT_KIB = 128 * 1024;

    static final LZMADecompressor INSTANCE = new LZMADecompressor();

    private LZMADecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Preconditions.checkSlices(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        try (LZMAInputStream in = new LZMAInputStream(new ByteArrayInputStream(src, srcOffset, srcLength), MEMORY_LIMIT_KIB)) {
            int read = in.readNBytes(dst, dstOffset, dstLength);
            if (read != dstLength) {
                throw new DecompressorException("Expected " + dstLength + " bytes, got " + read);
            }
            if (in.read() != -1) {
                throw new DecompressorException("LZMA stream did not end with EOF");
            }
        } catch (IOException e) {
            throw new DecompressorException("Failed to decompress LZMA data", e);
        }
    }
}
