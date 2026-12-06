package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.compress.internal.*;

public final class LZMADecoder {
    private static final int STATES = 12;
    private static final int LITERAL_STATES = 7;
    private static final int MIN_MATCH_LENGTH = 2;
    static final int POS_STATE_BITS = 4;

    private final LZMASettings settings;
    private final RangeDecoder rangeDecoder;
    private final LiteralDecoder literals;
    private final LengthDecoder lengths = new LengthDecoder();
    private final LengthDecoder repLengths = new LengthDecoder();
    private final DistanceDecoder distances = new DistanceDecoder();

    private final short[] isMatch = new short[STATES << POS_STATE_BITS];
    private final short[] isRep = new short[STATES];
    private final short[] isRep0 = new short[STATES];
    private final short[] isRep1 = new short[STATES];
    private final short[] isRep2 = new short[STATES];
    private final short[] isRep0Long = new short[STATES << POS_STATE_BITS];

    // Short history of recent packet types, only used as probability context;
    // states 0..6 mean the previous packet was a literal
    private int state;
    private int rep0, rep1, rep2, rep3;

    private LZMADecoder(LZMASettings settings, RangeDecoder rangeDecoder) {
        this.settings = settings;
        this.rangeDecoder = rangeDecoder;
        this.literals = new LiteralDecoder(settings.lc(), settings.lp());

        RangeDecoder.initBitModels(isMatch);
        RangeDecoder.initBitModels(isRep);
        RangeDecoder.initBitModels(isRep0);
        RangeDecoder.initBitModels(isRep1);
        RangeDecoder.initBitModels(isRep2);
        RangeDecoder.initBitModels(isRep0Long);
    }

    public static void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        int pos = srcOffset;
        int end = srcOffset + srcLength;

        var props = LZUtils.getUnsigned(src, pos++, end);
        var dictionarySize = LZUtils.getIntLE(src, pos, end);
        pos += 4;

        var settings = LZMASettings.of(props, dictionarySize);
        long uncompressedSize = LZUtils.getLongLE(src, pos, end);
        pos += 8;

        if (uncompressedSize != -1 && uncompressedSize != dstLength) {
            throw new DecompressorException("Size mismatch: header=" + uncompressedSize + ", destination=" + dstLength);
        }
        new LZMADecoder(settings, new RangeDecoder(src, pos, end - pos))
            .decode(dst, dstOffset, dstLength, uncompressedSize == -1);
    }

    private void decode(byte[] dst, int dstOff, int dstLen, boolean endMarkerRequired) {
        int dstPos = dstOff;
        int dstEnd = dstOff + dstLen;

        while (true) {
            if (dstPos == dstEnd && !endMarkerRequired) {
                if (rangeDecoder.isFinishedOk()) {
                    break;
                }
                endMarkerRequired = true;
            }

            int posState = (dstPos - dstOff) & settings.pbMask();
            if (rangeDecoder.decodeBit(isMatch, (state << POS_STATE_BITS) + posState) == 0) {
                decodeLiteral(dst, dstOff, dstEnd, dstPos++);
                continue;
            }

            int length = rangeDecoder.decodeBit(isRep, state) == 0 ? decodeMatch(posState) : decodeRep(posState);
            if (rep0 == -1) {                       // end marker
                if (dstPos != dstEnd) {
                    throw new DecompressorException("End marker at wrong position: position=" + dstPos + ", expected=" + dstLen);
                }
                break;
            }
            if (rep0 >= settings.dictionarySize()) {
                throw new DecompressorException("Distance exceeds dictionary size: distance=" + (rep0 + 1) + ", dictionarySize=" + settings.dictionarySize());
            }
            LZUtils.copyReference(dst, dstOff, dstLen, dstPos, rep0 + 1, length);
            dstPos += length;
        }
        if (!rangeDecoder.isFinishedOk()) {
            throw new DecompressorException("Range decoder did not finish cleanly");
        }
    }

    private void decodeLiteral(byte[] dst, int dstOff, int dstEnd, int pos) {
        byte prevByte = pos == dstOff ? 0 : dst[pos - 1];
        byte value = state < LITERAL_STATES
            ? literals.decode(rangeDecoder, pos - dstOff, prevByte)
            : literals.decodeMatched(rangeDecoder, pos - dstOff, prevByte, dst[pos - rep0 - 1]);
        if (pos >= dstEnd) {
            throw new DecompressorException("Literal exceeds destination buffer: pos=" + pos + ", dstEnd=" + dstEnd);
        }
        dst[pos] = value;
        state = state < 4 ? 0 : state < 10 ? state - 3 : state - 6;
    }

    private int decodeMatch(int posState) {
        int length = lengths.decode(rangeDecoder, posState);
        rep3 = rep2;
        rep2 = rep1;
        rep1 = rep0;
        rep0 = distances.decode(rangeDecoder, length);
        state = state < LITERAL_STATES ? 7 : 10;
        return MIN_MATCH_LENGTH + length;
    }

    private int decodeRep(int posState) {
        if (rangeDecoder.decodeBit(isRep0, state) == 0) {
            if (rangeDecoder.decodeBit(isRep0Long, (state << POS_STATE_BITS) + posState) == 0) {
                // SHORTREP
                state = state < LITERAL_STATES ? 9 : 11;
                return 1;
            }
        } else {
            int distance = rep1;     // LONGREP[1]
            if (rangeDecoder.decodeBit(isRep1, state) != 0) {
                distance = rep2;     // LONGREP[2]
                if (rangeDecoder.decodeBit(isRep2, state) != 0) {
                    distance = rep3; // LONGREP[3]
                    rep3 = rep2;
                }
                rep2 = rep1;
            }
            rep1 = rep0;
            rep0 = distance;
        }
        state = state < LITERAL_STATES ? 8 : 11;
        return MIN_MATCH_LENGTH + repLengths.decode(rangeDecoder, posState);
    }
}
