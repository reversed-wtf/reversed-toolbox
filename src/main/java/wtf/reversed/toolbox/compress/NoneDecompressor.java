package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.collect.*;

final class NoneDecompressor implements Decompressor {
    static final NoneDecompressor INSTANCE = new NoneDecompressor();

    private NoneDecompressor() {
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        if (srcLength != dstLength) {
            throw new DecompressorException("srcLength (" + srcLength + ") and dstLength (" + dstLength + ") do not match");
        }
        if (src == dst && srcOffset == dstOffset) {
            return;
        }
        System.arraycopy(src, srcOffset, dst, dstOffset, srcLength);
    }

    @Override
    public Bytes decompress(Bytes src, int size) {
        if (src.length() != size) {
            throw new DecompressorException("src.length() (" + src.length() + ") and size (" + size + ") do not match");
        }
        return src;
    }
}
