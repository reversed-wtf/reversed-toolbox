package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.compress.lz4.*;
import wtf.reversed.toolbox.hash.*;

final class LZ4FrameDecompressor implements Decompressor {
    private static final HashFunction HASH = HashFunction.xxHash32(0);
    static final LZ4FrameDecompressor INSTANCE = new LZ4FrameDecompressor();

    private LZ4FrameDecompressor() {
    }

    @Override
    public void decompress(
            byte[] src, int srcOffset, int srcLength,
            byte[] dst, int dstOffset, int dstLength
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);
        int srcEnd = srcOffset + srcLength;
        int dstEnd = dstOffset + dstLength;
        int srcPos = srcOffset;
        int dstPos = dstOffset;

        LZ4FrameHeader frameHeader = LZ4FrameHeader.read(src, srcPos, srcEnd);
        srcPos += frameHeader.length();

        if (frameHeader.dictionaryId().isPresent()) {
            throw new DecompressorException("Dictionary ID not supported");
        }
        if (frameHeader.contentSize().isPresent() && frameHeader.contentSize().getAsLong() != dstLength) {
            throw new DecompressorException("Expected " + dstLength + " bytes, frame declares " + frameHeader.contentSize().getAsLong());
        }

        while (srcPos < srcEnd) {
            LZ4BlockHeader blockHeader = LZ4BlockHeader.read(src, srcPos, srcEnd, frameHeader.blockMaximumSize());
            srcPos += 4;

            if (blockHeader.isEndMark()) {
                break;
            }
            if (blockHeader.blockSize() > srcEnd - srcPos) {
                throw new DecompressorException("Truncated block");
            }

            int blockOffset = srcPos;
            int blockLength = blockHeader.blockSize();
            srcPos += blockLength;

            if (frameHeader.hasBlockChecksum()) {
                int blockChecksum = LZUtils.getIntLE(src, srcPos, srcEnd);
                srcPos += 4;

                if (HASH.hash(src, blockOffset, blockLength).asInt() != blockChecksum) {
                    throw new DecompressorException("Invalid block checksum");
                }
            }

            if (blockHeader.uncompressed()) {
                LZUtils.copyLiteral(
                        src, srcOffset, srcLength, blockOffset,
                        dst, dstOffset, dstLength, dstPos,
                        blockLength);
                dstPos += blockLength;
            } else {
                dstPos += LZ4BlockDecompressor.decompress(
                        src, blockOffset, blockLength,
                        dst, dstOffset, dstLength,
                        dstPos);
            }
        }

        if (dstPos != dstEnd) {
            throw new DecompressorException("Expected " + dstLength + " bytes, got " + (dstPos - dstOffset));
        }

        if (frameHeader.hasContentChecksum()) {
            int contentChecksum = LZUtils.getIntLE(src, srcPos, srcEnd);
            if (HASH.hash(dst, dstOffset, dstLength).asInt() != contentChecksum) {
                throw new DecompressorException("Invalid content checksum");
            }
            // srcPos += 4; // unused
        }
    }
}
