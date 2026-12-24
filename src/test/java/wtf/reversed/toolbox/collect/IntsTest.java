package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class IntsTest {
    @Nested
    class Factories {
        @Test
        void emptyIsShared() {
            assertThat(Ints.empty().length()).isZero();
            assertThat(Ints.empty()).isSameAs(Ints.empty());
        }

        @Test
        void copyOfCopiesTheArray() {
            var array = new int[]{1, 2, 3};
            var ints = Ints.copyOf(array);
            array[1] = 9;

            assertThat(ints.toArray()).containsExactly(1, 2, 3);
        }

        @Test
        void copyOfStoresLittleEndian() {
            assertThat(Ints.copyOf(new int[]{0x01020304}).asBytes().toArray()).containsExactly(4, 3, 2, 1);
        }

        @Test
        void copyOfUsesTheGivenRange() {
            var array = new int[]{1, 2, 3, 4};

            assertThat(Ints.copyOf(array, 1, 2).toArray()).containsExactly(2, 3);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> Ints.copyOf(array, 3, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> Ints.copyOf(array, -1, 2));
        }

        @Test
        void copyOfBufferUsesTheRemainingElements() {
            var buffer = IntBuffer.wrap(new int[]{0, 1, 2, 3, 4}, 1, 4).slice().position(1).limit(3);

            assertThat(Ints.copyOf(buffer).toArray()).containsExactly(2, 3);
            assertThat(buffer.position()).isEqualTo(1);
        }

        @Test
        void copyOfRejectsBuffersWithoutArray() {
            var buffer = IntBuffer.allocate(4).asReadOnlyBuffer();

            assertThatIllegalArgumentException().isThrownBy(() -> Ints.copyOf(buffer));
        }

        @Test
        void allocateIsZeroed() {
            assertThat(Ints.allocate(3).toArray()).containsExactly(0, 0, 0);
        }
    }

    @Nested
    class Access {
        @Test
        void getReadsWithinTheSlice() {
            var ints = slice(1, 2, 3);

            assertThat(ints.get(0)).isEqualTo(1);
            assertThat(ints.get(2)).isEqualTo(3);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.get(-1));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.get(3));
        }

        @Test
        void getUnsignedDoesNotSignExtend() {
            var ints = slice(1, -1);

            assertThat(ints.getUnsigned(0)).isEqualTo(1L);
            assertThat(ints.getUnsigned(1)).isEqualTo(0xFFFF_FFFFL);
        }

        @Test
        void lengthCountsElements() {
            assertThat(slice(1, 2, 3).length()).isEqualTo(3);
            assertThat(slice().length()).isZero();
        }
    }

    @Nested
    class Search {
        @Test
        void containsLooksWithinTheSlice() {
            var ints = slice(1, 2);

            assertThat(ints.contains(2)).isTrue();
            assertThat(ints.contains(9)).isFalse();
        }

        @Test
        void indexOfFindsTheFirstOccurrence() {
            var ints = slice(1, 2, 3, 2);

            assertThat(ints.indexOf(1)).isEqualTo(0);
            assertThat(ints.indexOf(2)).isEqualTo(1);
            assertThat(ints.indexOf(9)).isEqualTo(-1);
        }

        @Test
        void lastIndexOfFindsTheLastOccurrence() {
            var ints = slice(1, 2, 3, 2);

            assertThat(ints.lastIndexOf(1)).isEqualTo(0);
            assertThat(ints.lastIndexOf(2)).isEqualTo(3);
            assertThat(ints.lastIndexOf(9)).isEqualTo(-1);
        }
    }

    @Nested
    class Views {
        @Test
        void sliceStaysWithinTheSlice() {
            var ints = slice(1, 2, 3, 4);

            assertThat(ints.slice(1, 2).toArray()).containsExactly(2, 3);
            assertThat(ints.slice(2).toArray()).containsExactly(3, 4);
            assertThat(ints.slice(4).length()).isZero();
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.slice(-1));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.slice(5));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.slice(3, 2));
        }

        @Test
        void sliceSharesTheData() {
            var mutable = Ints.allocate(3);
            var view = mutable.asReadOnly().slice(1);
            mutable.set(1, 5);

            assertThat(view.get(0)).isEqualTo(5);
        }

        @Test
        void asBufferIsReadOnlyAndLittleEndian() {
            var buffer = slice(1, 2).asBuffer();

            assertThat(buffer).isEqualTo(IntBuffer.wrap(new int[]{1, 2}));
            assertThat(buffer.capacity()).isEqualTo(2);
            assertThat(buffer.isReadOnly()).isTrue();
            assertThat(buffer.order()).isEqualTo(ByteOrder.LITTLE_ENDIAN);
        }

        @Test
        void asBytesIsLittleEndian() {
            assertThat(slice(0x01020304, -2).asBytes().toArray()).containsExactly(4, 3, 2, 1, -2, -1, -1, -1);
        }
    }

    @Nested
    class Copies {
        @Test
        void copyToArrayCopiesTheWholeSlice() {
            var target = new int[]{7, 7, 7};
            slice(1, 2).copyTo(target);

            assertThat(target).containsExactly(1, 2, 7);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> slice(1, 2, 3, 4).copyTo(target));
        }

        @Test
        void copyToArrayWritesAtTheOffset() {
            var target = new int[]{7, 7, 7, 7};
            slice(1, 2, 3).copyTo(target, 1, 2);

            assertThat(target).containsExactly(7, 1, 2, 7);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> slice(1, 2).copyTo(target, 3, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> slice(1, 2).copyTo(target, 0, 3));
        }

        @Test
        void copyToSliceWritesAtTheOffset() {
            var target = Ints.allocate(5);
            slice(1, 2).copyTo(target.slice(1, 3), 1);

            assertThat(target.toArray()).containsExactly(0, 0, 1, 2, 0);
            assertThatExceptionOfType(IndexOutOfBoundsException.class)
                .isThrownBy(() -> slice(1, 2).copyTo(target.slice(1, 3), 2));
        }

        @Test
        void toArrayReturnsACopy() {
            var ints = slice(1, 2);
            ints.toArray()[0] = 5;

            assertThat(ints.toArray()).containsExactly(1, 2);
        }

        @Test
        void streamStaysWithinTheSlice() {
            assertThat(slice(1, -2, 3).stream().toArray()).containsExactly(1, -2, 3);
        }
    }

    @Nested
    class Comparison {
        @Test
        void compareToUsesSignedElements() {
            assertThat(slice(-1).compareTo(slice(1))).isNegative();
            assertThat(slice(1).compareTo(slice(256))).isNegative();
            assertThat(slice(1, 3).compareTo(slice(1, 2))).isPositive();
            assertThat(slice(1).compareTo(slice(1, -1))).isNegative();
            assertThat(slice(1, 2).compareTo(slice(1, 2))).isZero();
        }

        @Test
        void equalsComparesTheElements() {
            var ints = slice(1, 2);

            assertThat(ints).isEqualTo(Ints.copyOf(new int[]{1, 2})).hasSameHashCodeAs(Ints.copyOf(new int[]{1, 2}));
            assertThat(ints).isEqualTo(Ints.Mutable.copyOf(new int[]{1, 2}));
            assertThat(ints).isNotEqualTo(slice(1, 3));
            assertThat(ints).isNotEqualTo(slice(1));
            assertThat(ints.equals(ints.asBytes())).isFalse();
        }
    }

    @Nested
    class Mutation {
        // The 9s on either side must never change
        private final Ints.Mutable backing = Ints.Mutable.copyOf(new int[]{9, 1, 2, 3, 9});
        private final Ints.Mutable ints = backing.slice(1, 3);

        @Test
        void copyOfCopiesTheArray() {
            var array = new int[]{1, 2, 3, 4};
            var copy = Ints.Mutable.copyOf(array, 1, 2).set(0, 5);

            assertThat(copy.toArray()).containsExactly(5, 3);
            assertThat(array).containsExactly(1, 2, 3, 4);
        }

        @Test
        void setWritesWithinTheSlice() {
            ints.set(0, 5).set(2, -6);

            assertThat(backing.toArray()).containsExactly(9, 5, 2, -6, 9);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.set(-1, 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.set(3, 0));
        }

        @Test
        void fillStaysWithinTheSlice() {
            // 0x01010101, -1 and 0 repeat a single byte, which takes a faster path. 0x0101 only looks like it
            for (var value : new int[]{0x01020304, 0x01010101, 0x0101, -1, 0}) {
                ints.fill(value);
                assertThat(backing.toArray()).containsExactly(9, value, value, value, 9);
            }
        }

        @Test
        void copyFromWritesAtTheStart() {
            ints.copyFrom(new int[]{5, 6});

            assertThat(backing.toArray()).containsExactly(9, 5, 6, 3, 9);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.copyFrom(new int[4]));
        }

        @Test
        void copyFromUsesTheGivenRange() {
            var source = new int[]{5, 6, 7, 8};
            ints.copyFrom(source, 1, 2);

            assertThat(backing.toArray()).containsExactly(9, 6, 7, 3, 9);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.copyFrom(source, 3, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> ints.copyFrom(source, 0, 4));
        }

        @Test
        void fillFromUsesTheByteOrderOfTheReader() throws IOException {
            var bytes = Bytes.wrap(new byte[]{0, 0, 0, 1, 0, 0, 0, 2, 0, 0, 0, 3});

            ints.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.BIG_ENDIAN));
            assertThat(backing.toArray()).containsExactly(9, 1, 2, 3, 9);

            ints.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
            assertThat(backing.toArray()).containsExactly(9, 0x01000000, 0x02000000, 0x03000000, 9);
        }

        @Test
        void fillFromRejectsShortInput() {
            var reader = BinaryReader.wrap(Bytes.allocate(11));

            assertThatExceptionOfType(EOFException.class).isThrownBy(() -> ints.fillFrom(reader));
        }

        @Test
        void viewsWriteToTheSlice() {
            ints.slice(1).set(0, 5);
            ints.asBytes().set(0, (byte) 6);
            ints.asMutableBuffer().put(2, 7);

            assertThat(backing.toArray()).containsExactly(9, 6, 5, 7, 9);
        }

        @Test
        void asReadOnlySharesTheDataButIsNotMutable() {
            var readOnly = ints.asReadOnly();
            ints.set(0, 5);

            assertThat(readOnly).isNotInstanceOf(Ints.Mutable.class);
            assertThat(readOnly.slice(1)).isNotInstanceOf(Ints.Mutable.class);
            assertThat(readOnly.toArray()).containsExactly(5, 2, 3);
        }
    }

    // Puts a 9 on either side of the values, which must stay invisible
    private Ints slice(int... values) {
        var padded = new int[values.length + 2];
        Arrays.fill(padded, 9);
        System.arraycopy(values, 0, padded, 1, values.length);
        return Ints.copyOf(padded).slice(1, values.length);
    }
}
