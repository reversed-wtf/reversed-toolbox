package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;

public final class RangeDecoder {
    private static final int TOP_MASK = -(1 << 24);
    private static final int NUM_BIT_MODEL_TOTAL_BITS = 11;
    private static final int BIT_MODEL_TOTAL = (1 << NUM_BIT_MODEL_TOTAL_BITS);
    private static final int NUM_MOVE_BITS = 5;

    private final byte[] array;
    private final int end;
    private int pos;
    private int range;
    private int code;

    public RangeDecoder(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);
        this.array = array;
        this.end = offset + length;
        this.pos = offset;

        if (readByte() != 0) {
            throw new DecompressorException("Invalid first byte: expected 0");
        }
        range = 0xFFFF_FFFF;
        code = Integer.reverseBytes(LZUtils.getIntLE(array, pos, end)); // big-endian
        pos += Integer.BYTES;
    }

    private int readByte() {
        return LZUtils.getUnsigned(array, pos++, end);
    }

    static void initBitModels(short[] probs) {
        Arrays.fill(probs, (short) (BIT_MODEL_TOTAL >>> 1));
    }

    int decodeBitTree(short[] probs, int base, int bits) {
        int m = 1;
        for (int bitIndex = bits; bitIndex != 0; bitIndex--) {
            m = (m << 1) + decodeBit(probs, base + m);
        }
        return m - (1 << bits);
    }

    int decodeBit(short[] probs, int index) {
        int prob = probs[index];
        int newBound = (range >>> NUM_BIT_MODEL_TOTAL_BITS) * prob;
        int bit;
        if (Integer.compareUnsigned(code, newBound) < 0) {
            range = newBound;
            probs[index] = (short) (prob + ((BIT_MODEL_TOTAL - prob) >>> NUM_MOVE_BITS));
            bit = 0;
        } else {
            range -= newBound;
            code -= newBound;
            probs[index] = (short) (prob - (prob >>> NUM_MOVE_BITS));
            bit = 1;
        }
        refill();
        return bit;
    }

    int decodeDirectBits(int count) {
        int result = 0;
        for (int i = count; i != 0; i--) {
            range >>>= 1;
            int t = ((code - range) >>> 31);
            code -= range & (t - 1);
            result = (result << 1) | (1 - t);

            refill();
        }
        return result;
    }

    private void refill() {
        if ((range & TOP_MASK) == 0) {
            code = (code << 8) | readByte();
            range <<= 8;
        }
    }

    int decodeReverseBitTree(short[] probs, int base, int bits) {
        int m = 1;
        int symbol = 0;
        for (int i = 0; i < bits; i++) {
            int bit = decodeBit(probs, base + m);
            m = (m << 1) + bit;
            symbol |= bit << i;
        }
        return symbol;
    }

    boolean isFinishedOk() {
        return code == 0;
    }
}
