package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.internal.*;

/**
 * An interface representing a one-shot block compressor for a specific compression algorithm. Instances are obtained
 * through the static factory methods on this interface and may be reused across calls.
 * <p>
 * Implementations compress a complete payload into a caller-supplied destination buffer and return the number of bytes
 * written. The destination must be large enough to hold the compressed output; a size of
 * {@link #maxCompressedLength(int)} is always sufficient. A destination that is too small raises a
 * {@link CompressorException}.
 */
public interface Compressor {
    /**
     * Returns a compressor for the deflate format.
     *
     * @param level  The compression level, between 0 and 9, or -1 for the zlib default (6).
     * @param nowrap Whether to omit the zlib header and trailer.
     * @return A shared deflate compressor instance.
     */
    static Compressor deflate(int level, boolean nowrap) {
        return new DeflateCompressor(level, nowrap);
    }

    /**
     * Returns a compressor for the LZ4 block format (raw blocks without frame metadata).
     *
     * @return A shared LZ4 block compressor instance.
     */
    static Compressor lz4Block() {
        return LZ4BlockCompressor.INSTANCE;
    }

    /**
     * Compresses {@code src} into {@code dst}. The destination must be large enough to hold the compressed output.
     *
     * @param src The uncompressed input.
     * @param dst The destination buffer to write the compressed output into.
     * @return The number of bytes written to {@code dst}.
     * @throws CompressorException If {@code dst} is too small to hold the compressed output.
     */
    default int compress(Bytes src, Bytes.Mutable dst) {
        SliceAccess.Accessor accessor = SliceAccess.get();
        return compress(
            accessor.array(src), accessor.offset(src), src.length(),
            accessor.array(dst), accessor.offset(dst), dst.length()
        );
    }

    /**
     * Compresses {@code src} into a freshly allocated buffer. The result is a slice of a buffer of
     * {@link #maxCompressedLength(int)} bytes, trimmed to the compressed length.
     *
     * @param src The uncompressed input.
     * @return A new buffer containing the compressed output.
     */
    default Bytes compress(Bytes src) {
        SliceAccess.Accessor accessor = SliceAccess.get();
        byte[] dst = new byte[maxCompressedLength(src.length())];
        int length = compress(
            accessor.array(src), accessor.offset(src), src.length(),
            dst, 0, dst.length
        );
        return Bytes.wrap(dst, 0, length);
    }

    /**
     * Compresses {@code src} into {@code dst}. The destination must be large enough to hold the compressed output.
     *
     * @param src       The uncompressed input.
     * @param srcOffset The offset into {@code src} to start reading from.
     * @param srcLength The number of bytes to read from {@code src}.
     * @param dst       The destination buffer to write the compressed output into.
     * @param dstOffset The offset into {@code dst} to start writing to.
     * @param dstLength The maximum number of bytes to write to {@code dst}.
     * @return The number of bytes written to {@code dst}.
     * @throws CompressorException If {@code dstLength} is too small to hold the compressed output.
     */
    int compress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    );

    /**
     * Returns the maximum compressed length for an input of size {@code length}.
     *
     * @param length the input size in bytes
     * @return the maximum compressed length in bytes
     */
    int maxCompressedLength(int length);
}
