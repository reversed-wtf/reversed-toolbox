package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.compress.internal.*;

public final class LZMADecoder {
    private static final int POS_STATE_MAX = 1 << 4;

    private static final int STATE_LIT_LIT = 0;
    private static final int STATE_MATCH_LIT_LIT = 1;
    private static final int STATE_REP_LIT_LIT = 2;
    private static final int STATE_SHORTREP_LIT_LIT = 3;
    private static final int STATE_MATCH_LIT = 4;
    private static final int STATE_REP_LIT = 5;
    private static final int STATE_SHORTREP_LIT = 6;
    private static final int STATE_LIT_MATCH = 7;
    private static final int STATE_LIT_LONGREP = 8;
    private static final int STATE_LIT_SHORTREP = 9;
    private static final int STATE_NONLIT_MATCH = 10;
    private static final int STATE_NONLIT_REP = 11;

    private static final int STATES = 12;
    private static final int LIT_STATES = 7;

    private final LZMASettings settings;
    private final RangeDecoder rc;
    private final LiteralDecoder literals;
    private final LengthDecoder lengths = new LengthDecoder();
    private final LengthDecoder repLengths = new LengthDecoder();
    private final DistanceDecoder distances = new DistanceDecoder();

    private final short[][] isMatch = new short[STATES][POS_STATE_MAX];
    private final short[] isRep = new short[STATES];
    private final short[] isRep0 = new short[STATES];
    private final short[] isRep1 = new short[STATES];
    private final short[] isRep2 = new short[STATES];
    private final short[][] isRep0Long = new short[STATES][POS_STATE_MAX];

    // Short history of recent packet types, only used as probability context;
    // states 0..6 mean the previous packet was a literal
    private int state;
    private int rep0, rep1, rep2, rep3;

    private LZMADecoder(LZMASettings settings, RangeDecoder rc) {
        this.settings = settings;
        this.rc = rc;
        this.literals = new LiteralDecoder(settings.lc(), settings.lp());

        RangeDecoder.initProbs(isMatch);
        RangeDecoder.initProbs(isRep);
        RangeDecoder.initProbs(isRep0);
        RangeDecoder.initProbs(isRep1);
        RangeDecoder.initProbs(isRep2);
        RangeDecoder.initProbs(isRep0Long);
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

        boolean endMarker = false;
        while (dstPos < dstEnd) {
            int posState = (dstPos - dstOff) & settings.pbMask();
            if (rc.bit(isMatch[state], posState) == 0) {
                literal(dst, dstOff, dstEnd, dstPos++);
                continue;
            }

            int length = rc.bit(isRep, state) != 0
                ? repMatch(posState)
                : match(posState);

            if (rep0 == -1) {
                endMarker = true;
                break;
            }

            // dict_repeat
            if (Integer.compareUnsigned(rep0, settings.dictionarySize()) >= 0) {
                throw new DecompressorException("Distance exceeds dictionary size: distance=" + (rep0 + 1) + ", dictionarySize=" + settings.dictionarySize());
            }
            LZUtils.copyReference(dst, dstOff, dstLen, dstPos, rep0 + 1, length);
            dstPos += length;
        }

        // .lzma only, not in the kernel: the output is full, but an end marker must follow
        // (unknown size) or may follow (known size, code != 0)
        if (!endMarker && (endMarkerRequired || !rc.isFinished())) {
            endMarker = endMarker((dstPos - dstOff) & settings.pbMask());
            if (!endMarker) {
                throw new DecompressorException("Expected end marker");
            }
        }
        if (dstPos != dstEnd) {
            throw new DecompressorException("End marker at wrong position");
        }
        if (!rc.isFinished()) {
            throw new DecompressorException("Range decoder did not finish cleanly");
        }
    }

    private void literal(byte[] dst, int dstOff, int dstEnd, int pos) {
        int prevByte = pos == dstOff ? 0 : Byte.toUnsignedInt(dst[pos - 1]);
        int matchByte = stateIsLiteral() ? -1 : Byte.toUnsignedInt(dst[pos - rep0 - 1]);
        byte value = literals.decode(rc, pos - dstOff, prevByte, matchByte);
        if (pos >= dstEnd) {
            throw new DecompressorException("Literal exceeds destination buffer: pos=" + pos + ", dstEnd=" + dstEnd);
        }
        dst[pos] = value;
        stateLiteral();
    }

    private int match(int posState) {
        int length = lengths.decode(rc, posState);
        rep3 = rep2;
        rep2 = rep1;
        rep1 = rep0;
        rep0 = distances.decode(rc, length);
        stateMatch();
        return length;
    }

    private int repMatch(int posState) {
        if (rc.bit(isRep0, state) == 0) {
            if (rc.bit(isRep0Long[state], posState) == 0) {
                stateShortRep();
                return 1;
            }
        } else {
            int tmp;
            if (rc.bit(isRep1, state) == 0) {
                tmp = rep1;
            } else {
                if (rc.bit(isRep2, state) == 0) {
                    tmp = rep2;
                } else {
                    tmp = rep3;
                    rep3 = rep2;
                }
                rep2 = rep1;
            }
            rep1 = rep0;
            rep0 = tmp;
        }
        stateLongRep();
        return repLengths.decode(rc, posState);
    }

    private boolean endMarker(int posState) {
        return rc.bit(isMatch[state], posState) != 0
            && rc.bit(isRep, state) == 0
            && match(posState) >= 0
            && rep0 == -1;
    }

    private void stateLiteral() {
        if (state <= STATE_SHORTREP_LIT_LIT) {
            state = STATE_LIT_LIT;
        } else if (state <= STATE_LIT_SHORTREP) {
            state -= 3;
        } else {
            state -= 6;
        }
    }

    private void stateMatch() {
        state = state < LIT_STATES ? STATE_LIT_MATCH : STATE_NONLIT_MATCH;
    }

    private void stateLongRep() {
        state = state < LIT_STATES ? STATE_LIT_LONGREP : STATE_NONLIT_REP;
    }

    private void stateShortRep() {
        state = state < LIT_STATES ? STATE_LIT_SHORTREP : STATE_NONLIT_REP;
    }

    private boolean stateIsLiteral() {
        return state < LIT_STATES;
    }
}
