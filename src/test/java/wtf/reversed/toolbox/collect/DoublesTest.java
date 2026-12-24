package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

// Only what is specific to doubles, IntsTest covers the code that all slices share
class DoublesTest {
    // The 9s on either side must never change
    private final Doubles.Mutable backing = Doubles.Mutable.copyOf(new double[]{9, 1, 2, 3, 9});
    private final Doubles.Mutable doubles = backing.slice(1, 3);

    @Test
    void elementsAreLittleEndian() {
        doubles.set(0, 1.1).set(2, -2.5);

        assertThat(doubles.get(0)).isEqualTo(1.1);
        assertThat(doubles.get(2)).isEqualTo(-2.5);
        assertThat(doubles.slice(0, 1).asBytes().toArray()).containsExactly(0x9A, 0x99, 0x99, 0x99, 0x99, 0x99, 0xF1, 0x3F);
        assertThat(backing.toArray()).containsExactly(9, 1.1, 2, -2.5, 9);
    }

    @Test
    void streamKeepsTheValues() {
        doubles.set(1, -2.5);

        assertThat(doubles.stream().toArray()).containsExactly(1, -2.5, 3);
    }

    @Test
    void searchComparesBits() {
        doubles.set(1, -0.0).set(2, Double.NaN);

        assertThat(doubles.indexOf(0.0)).isEqualTo(-1);
        assertThat(doubles.indexOf(-0.0)).isEqualTo(1);
        assertThat(doubles.lastIndexOf(-0.0)).isEqualTo(1);
        assertThat(doubles.lastIndexOf(0.0)).isEqualTo(-1);
        assertThat(doubles.contains(Double.NaN)).isTrue();
        assertThat(doubles.contains(9)).isFalse();
    }

    @Test
    void compareToSortsLikeAnArray() {
        var arrays = new double[][]{
            {}, {-2}, {-1}, {-0.0}, {0}, {1}, {1, 2}, {1.5}, {256}, {Double.POSITIVE_INFINITY},
            {Double.NaN}, {Double.NaN, 1}
        };

        for (var a : arrays) {
            for (var b : arrays) {
                assertThat(Integer.signum(Doubles.copyOf(a).compareTo(Doubles.copyOf(b))))
                    .as("%s, %s", Arrays.toString(a), Arrays.toString(b))
                    .isEqualTo(Integer.signum(Arrays.compare(a, b)));
            }
        }
    }

    @Test
    void compareToIsConsistentWithEquals() {
        // Double.compare treats both NaNs as equal, but equals compares the raw bits
        var nan = Doubles.copyOf(new double[]{Double.NaN, 1});
        var otherNaN = Doubles.copyOf(new double[]{Double.longBitsToDouble(0xFFF8000000000001L), 1});

        assertThat(nan).isNotEqualTo(otherNaN);
        assertThat(nan.compareTo(otherNaN)).isPositive();
        assertThat(otherNaN.compareTo(nan)).isNegative();
    }

    @Test
    void fillStaysWithinTheSlice() {
        // 0 takes a faster path, which -0.0 must not
        for (var value : new double[]{1.1, 0, -0.0}) {
            doubles.fill(value);
            assertThat(backing.toArray()).containsExactly(9, value, value, value, 9);
        }
    }

    @Test
    void fillFromUsesTheByteOrderOfTheReader() throws IOException {
        var buffer = ByteBuffer.allocate(3 * Double.BYTES);
        buffer.asDoubleBuffer().put(new double[]{1.1, 5, -2.5});
        doubles.fillFrom(BinaryReader.wrap(Bytes.wrap(buffer)).order(ByteOrder.BIG_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 1.1, 5, -2.5, 9);

        var bytes = Doubles.copyOf(new double[]{4, 1.1, 6}).asBytes();
        doubles.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 4, 1.1, 6, 9);
    }
}
