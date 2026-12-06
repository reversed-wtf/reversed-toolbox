package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;

public final class RangeDecoder {
    private static final int RC_SHIFT_BITS = 8;
    private static final int RC_TOP_BITS = 24;
    private static final int RC_TOP_VALUE = 1 << RC_TOP_BITS;
    private static final int RC_BIT_MODEL_TOTAL_BITS = 11;
    private static final int RC_BIT_MODEL_TOTAL = 1 << RC_BIT_MODEL_TOTAL_BITS;
    private static final int RC_MOVE_BITS = 5;

    private final byte[] array;
    private final int limit;
    private int pos;
    private int range;
    private int code;

    public RangeDecoder(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        this.array = array;
        this.limit = offset + length;
        this.pos = offset;

        if (readByte() != 0) {
            throw new DecompressorException("Invalid first byte: expected 0");
        }
        range = 0xFFFF_FFFF;
        code = Integer.reverseBytes(LZUtils.getIntLE(array, pos, limit)); // big-endian
        pos += Integer.BYTES;
    }

    static void initProbs(short[] probs) {
        Arrays.fill(probs, (short) (RC_BIT_MODEL_TOTAL / 2));
    }

    static void initProbs(short[][] probs) {
        for (short[] array : probs) {
            Arrays.fill(array, (short) (RC_BIT_MODEL_TOTAL / 2));
        }
    }

    boolean isFinished() {
        return code == 0;
    }

    void normalize() {
        if (Integer.compareUnsigned(range, RC_TOP_VALUE) < 0) {
            range <<= RC_SHIFT_BITS;
            code = (code << RC_SHIFT_BITS) + readByte();
        }
    }

    @SuppressWarnings("lossy-conversions")
    int bit(short[] probs, int index) {
        short prob = probs[index];
        normalize();
        int bound = (range >>> RC_BIT_MODEL_TOTAL_BITS) * prob;

        int bit;
        if (Integer.compareUnsigned(code, bound) < 0) {
            range = bound;
            prob += (RC_BIT_MODEL_TOTAL - prob) >>> RC_MOVE_BITS;
            bit = 0;
        } else {
            range -= bound;
            code -= bound;
            prob -= prob >>> RC_MOVE_BITS;
            bit = 1;
        }

        probs[index] = prob;
        return bit;
    }

    int bitTree(short[] probs, int base, int limit) {
        int symbol = 1;

        do {
            if (bit(probs, base + symbol) != 0) {
                symbol = (symbol << 1) + 1;
            } else {
                symbol <<= 1;
            }
        } while (symbol < limit);

        return symbol;
    }

    int bitTree(short[] probs, int limit) {
        int symbol = 1;

        do {
            if (bit(probs, symbol) != 0) {
                symbol = (symbol << 1) + 1;
            } else {
                symbol <<= 1;
            }
        } while (symbol < limit);

        return symbol;
    }

    int bitTreeReverse(short[] probs, int base, int limit) {
        int symbol = 1;
        int i = 0;

        int result = 0;
        do {
            if (bit(probs, base + symbol) != 0) {
                symbol = (symbol << 1) + 1;
                result += 1 << i;
            } else {
                symbol <<= 1;
            }
        } while (++i < limit);
        return result;
    }

    int direct(int limit) {
        int result = 0;
        do {
            normalize();
            range >>>= 1;
            code -= range;
            int mask = code >> 31;
            code += range & mask;
            result = (result << 1) + mask + 1;
        } while (--limit > 0);
        return result;
    }

    private int readByte() {
        return LZUtils.getUnsigned(array, pos++, limit);
    }
}
