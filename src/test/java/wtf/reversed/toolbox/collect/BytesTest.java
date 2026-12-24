package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class BytesTest {
    @Nested
    class Factories {
        @Test
        void wrapSharesTheArray() {
            var array = new byte[]{1, 2, 3};
            var bytes = Bytes.wrap(array);
            array[1] = 5;

            assertThat(bytes.toArray()).containsExactly(1, 5, 3);
        }

        @Test
        void wrapUsesTheGivenRange() {
            var array = new byte[]{1, 2, 3, 4};

            assertThat(Bytes.wrap(array, 1, 2).toArray()).containsExactly(2, 3);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> Bytes.wrap(array, 3, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> Bytes.wrap(array, -1, 2));
        }
    }

    @Nested
    class Access {
        private final Bytes bytes = slice(1, 2, 3, 4, 5, 6, 7, 8, -1);

        @Test
        void getReadsWithinTheSlice() {
            assertThat(bytes.get(0)).isEqualTo((byte) 1);
            assertThat(bytes.get(8)).isEqualTo((byte) -1);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.get(-1));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.get(9));
        }

        @Test
        void typedGettersReadLittleEndian() {
            assertThat(bytes.getShort(0)).isEqualTo((short) 0x0201);
            assertThat(bytes.getInt(0)).isEqualTo(0x04030201);
            assertThat(bytes.getLong(0)).isEqualTo(0x0807060504030201L);
            assertThat(bytes.getFloat(0)).isEqualTo(Float.intBitsToFloat(0x04030201));
            assertThat(bytes.getDouble(0)).isEqualTo(Double.longBitsToDouble(0x0807060504030201L));
        }

        @Test
        void typedGettersTakeUnalignedByteOffsets() {
            assertThat(bytes.getShort(1)).isEqualTo((short) 0x0302);
            assertThat(bytes.getInt(3)).isEqualTo(0x07060504);
            assertThat(bytes.getLong(1)).isEqualTo(0xFF08070605040302L);
        }

        @Test
        void typedGettersStayWithinTheSlice() {
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getShort(8));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getInt(6));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getLong(2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getFloat(6));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getDouble(2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.getInt(-1));
        }

        @Test
        void unsignedGettersDoNotSignExtend() {
            assertThat(bytes.getUnsigned(8)).isEqualTo(0xFF);
            assertThat(bytes.getUnsignedShort(7)).isEqualTo(0xFF08);
            assertThat(bytes.getUnsignedInt(5)).isEqualTo(0xFF080706L);
        }
    }

    @Nested
    class Views {
        @Test
        void asBufferIsReadOnlyAndLittleEndian() {
            var buffer = slice(1, 2).asBuffer();

            assertThat(buffer).isEqualTo(ByteBuffer.wrap(new byte[]{1, 2}));
            assertThat(buffer.capacity()).isEqualTo(2);
            assertThat(buffer.isReadOnly()).isTrue();
            assertThat(buffer.order()).isEqualTo(ByteOrder.LITTLE_ENDIAN);
        }

        @Test
        void typedViewsAreLittleEndian() {
            var bytes = slice(1, 2, 3, 4, 5, 6, 7, 8);

            assertThat(bytes.asBytes()).isSameAs(bytes);
            assertThat(bytes.asShorts().toArray()).containsExactly(0x0201, 0x0403, 0x0605, 0x0807);
            assertThat(bytes.asInts().toArray()).containsExactly(0x04030201, 0x08070605);
            assertThat(bytes.asLongs().toArray()).containsExactly(0x0807060504030201L);
            assertThat(bytes.asFloats().toArray())
                .containsExactly(Float.intBitsToFloat(0x04030201), Float.intBitsToFloat(0x08070605));
            assertThat(bytes.asDoubles().toArray()).containsExactly(Double.longBitsToDouble(0x0807060504030201L));
        }

        @Test
        void typedViewsRejectPartialElements() {
            assertThatIllegalArgumentException().isThrownBy(() -> slice(1).asShorts());
            assertThatIllegalArgumentException().isThrownBy(() -> slice(1, 2).asInts());
            assertThatIllegalArgumentException().isThrownBy(() -> slice(1, 2, 3, 4).asLongs());
            assertThatIllegalArgumentException().isThrownBy(() -> slice(1, 2).asFloats());
            assertThatIllegalArgumentException().isThrownBy(() -> slice(1, 2, 3, 4).asDoubles());
        }

        @Test
        void asInputStreamReadsOnlyTheSlice() throws IOException {
            try (var stream = slice(1, 2, -1).asInputStream()) {
                assertThat(stream.readAllBytes()).containsExactly(1, 2, -1);
            }
        }
    }

    @Nested
    class Copies {
        @Test
        void copyToArrayWritesAtTheOffset() {
            var target = new byte[]{7, 7, 7, 7};
            slice(1, 2, 3).copyTo(target, 1, 2);

            assertThat(target).containsExactly(7, 1, 2, 7);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> slice(1, 2).copyTo(target, 3, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> slice(1, 2).copyTo(target, 0, 3));
        }

        @Test
        void toHexStringUsesTheFormat() {
            assertThat(slice(1, -1).toHexString(HexFormat.ofDelimiter(" "))).isEqualTo("01 ff");
        }

        @Test
        void toStringUsesTheCharset() {
            assertThat(slice(0xC3, 0xA9).toString(StandardCharsets.UTF_8)).isEqualTo("\u00E9");
            assertThat(slice(0xC3, 0xA9).toString(StandardCharsets.ISO_8859_1)).isEqualTo("\u00C3\u00A9");
        }
    }

    @Nested
    class Comparison {
        @Test
        void compareToUsesSignedBytes() {
            assertThat(slice(-1).compareTo(slice(1))).isNegative();
            assertThat(slice(1, 3).compareTo(slice(1, 2))).isPositive();
            assertThat(slice(1).compareTo(slice(1, -1))).isNegative();
            assertThat(slice(1, 2).compareTo(slice(1, 2))).isZero();
        }
    }

    @Nested
    class Mutation {
        // The 9s on either side must never change
        private final byte[] backing = {9, 1, 2, 3, 4, 5, 6, 7, 8, 9};
        private final Bytes.Mutable bytes = Bytes.Mutable.wrap(backing, 1, 8);

        @Test
        void setWritesWithinTheSlice() {
            bytes.set(0, (byte) 0).set(7, (byte) -1);

            assertThat(backing).containsExactly(9, 0, 2, 3, 4, 5, 6, 7, -1, 9);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.set(-1, (byte) 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.set(8, (byte) 0));
        }

        @Test
        void typedSettersWriteLittleEndianAtByteOffsets() {
            bytes.setShort(1, (short) 0x0A0B);
            assertThat(backing).containsExactly(9, 1, 0x0B, 0x0A, 4, 5, 6, 7, 8, 9);

            bytes.setInt(3, 0x0A0B0C0D);
            assertThat(backing).containsExactly(9, 1, 0x0B, 0x0A, 0x0D, 0x0C, 0x0B, 0x0A, 8, 9);

            bytes.setLong(0, 0x0807060504030201L);
            assertThat(backing).containsExactly(9, 1, 2, 3, 4, 5, 6, 7, 8, 9);

            bytes.setFloat(3, Float.intBitsToFloat(0x0A0B0C0D));
            assertThat(backing).containsExactly(9, 1, 2, 3, 0x0D, 0x0C, 0x0B, 0x0A, 8, 9);

            bytes.setDouble(0, Double.longBitsToDouble(0x0807060504030201L));
            assertThat(backing).containsExactly(9, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        }

        @Test
        void typedSettersStayWithinTheSlice() {
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setShort(7, (short) 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setInt(5, 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setLong(1, 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setFloat(5, 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setDouble(1, 0));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.setInt(-1, 0));
        }

        @Test
        void fillStaysWithinTheSlice() {
            bytes.fill((byte) 5);

            assertThat(backing).containsExactly(9, 5, 5, 5, 5, 5, 5, 5, 5, 9);
        }

        @Test
        void copyFromUsesTheGivenRange() {
            var source = new byte[]{0, 5, 6, 0, 0, 0, 0, 0, 0};
            bytes.copyFrom(source, 1, 2);

            assertThat(backing).containsExactly(9, 5, 6, 3, 4, 5, 6, 7, 8, 9);
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.copyFrom(source, 8, 2));
            assertThatExceptionOfType(IndexOutOfBoundsException.class).isThrownBy(() -> bytes.copyFrom(source, 0, 9));
        }

        @Test
        void fillFromReaderReadsTheWholeSlice() throws IOException {
            var reader = BinaryReader.wrap(Bytes.wrap(new byte[]{8, 7, 6, 5, 4, 3, 2, 1, 0}));
            bytes.fillFrom(reader);

            assertThat(backing).containsExactly(9, 8, 7, 6, 5, 4, 3, 2, 1, 9);
            assertThat(reader.position()).isEqualTo(8);
            assertThatExceptionOfType(EOFException.class).isThrownBy(() -> bytes.fillFrom(reader));
        }

        @Test
        void fillFromStreamReadsTheWholeSlice() throws IOException {
            var stream = new ByteArrayInputStream(new byte[]{8, 7, 6, 5, 4, 3, 2, 1, 0});
            bytes.fillFrom(stream);

            assertThat(backing).containsExactly(9, 8, 7, 6, 5, 4, 3, 2, 1, 9);
            assertThat(stream.available()).isEqualTo(1);
            assertThatIOException().isThrownBy(() -> bytes.fillFrom(stream));
        }

        @Test
        void typedViewsWriteToTheSlice() {
            bytes.asShorts().set(0, (short) 0x0A0B);
            bytes.asInts().set(1, 0x0A0B0C0D);
            assertThat(backing).containsExactly(9, 0x0B, 0x0A, 3, 4, 0x0D, 0x0C, 0x0B, 0x0A, 9);

            bytes.asLongs().set(0, 0x0807060504030201L);
            assertThat(backing).containsExactly(9, 1, 2, 3, 4, 5, 6, 7, 8, 9);

            bytes.asFloats().set(1, Float.intBitsToFloat(0x0A0B0C0D));
            assertThat(backing).containsExactly(9, 1, 2, 3, 4, 0x0D, 0x0C, 0x0B, 0x0A, 9);

            bytes.asDoubles().set(0, Double.longBitsToDouble(0x0807060504030201L));
            assertThat(backing).containsExactly(9, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        }

        @Test
        void byteViewsWriteToTheSlice() {
            bytes.slice(1).set(0, (byte) 0);
            bytes.asMutableBuffer().putInt(4, 0x0A0B0C0D);

            assertThat(bytes.asBytes()).isSameAs(bytes);
            assertThat(backing).containsExactly(9, 1, 0, 3, 4, 0x0D, 0x0C, 0x0B, 0x0A, 9);
        }
    }

    // Puts a 9 on either side of the values, which must stay invisible
    private Bytes slice(int... values) {
        var padded = new byte[values.length + 2];
        Arrays.fill(padded, (byte) 9);
        for (var i = 0; i < values.length; i++) {
            padded[i + 1] = (byte) values[i];
        }
        return Bytes.wrap(padded).slice(1, values.length);
    }
}
