package wtf.reversed.toolbox.hash;

import wtf.reversed.toolbox.util.*;

/**
 * Calculates the CRC based on a description of an algorithm
 */
final class CRC implements HashFunction {
    private final CRCAlgorithm algorithm;
    private final long[] table;
    private final long init;

    CRC(CRCAlgorithm algorithm) {
        this.algorithm = Check.nonNull(algorithm, "algorithm");
        this.table = generateTable(algorithm.width(), algorithm.poly(), algorithm.refIn());

        if (algorithm.refIn()) {
            this.init = Long.reverse(algorithm.init()) >>> (Long.SIZE - algorithm.width());
        } else {
            this.init = algorithm.init() << (Long.SIZE - algorithm.width());
        }
    }

    private static long[] generateTable(int width, long poly, boolean refIn) {
        poly = refIn ? Long.reverse(poly) >>> (Long.SIZE - width) : poly << (Long.SIZE - width);

        long[] table = new long[256];
        for (int i = 0; i < table.length; i++) {
            table[i] = crc64(poly, refIn, i);
        }
        return table;
    }

    private static long crc64(long poly, boolean refIn, long value) {
        if (refIn) {
            for (int i = 0; i < 8; i++) {
                value = (value >>> 1) ^ ((value & 1) * poly);
            }
        } else {
            value <<= Long.SIZE - 8;
            for (int i = 0; i < 8; i++) {
                value = (value << 1) ^ (((value >>> Long.SIZE - 1) & 1) * poly);
            }
        }
        return value;
    }

    @Override
    public HashCode hash(byte[] array, int offset, int length) {
        Check.fromIndexSize(offset, length, array.length);

        long crc = finalize(update(array, offset, length));
        return algorithm.width() <= 32
            ? HashCode.ofInt((int) crc)
            : HashCode.ofLong(crc);
    }

    private long update(byte[] array, int offset, int length) {
        long crc = init;
        if (algorithm.refIn()) {
            for (int pos = offset, end = offset + length; pos < end; pos++) {
                int table_index = ((int) (crc ^ Byte.toUnsignedInt(array[pos])) & 0xFF);
                crc = table[table_index] ^ (crc >>> 8);
            }
        } else {
            for (int pos = offset, end = offset + length; pos < end; pos++) {
                int table_index = ((int) ((crc >>> Long.SIZE - 8) ^ Byte.toUnsignedInt(array[pos])) & 0xFF);
                crc = table[table_index] ^ (crc << 8);
            }
        }
        return crc;
    }

    private long finalize(long crc) {
        if (algorithm.refIn() ^ algorithm.refOut()) {
            crc = Long.reverse(crc);
        }
        if (!algorithm.refOut()) {
            crc >>>= Long.SIZE - algorithm.width();
        }
        return crc ^ algorithm.xorOut();
    }
}
