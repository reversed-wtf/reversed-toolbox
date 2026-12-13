package wtf.reversed.toolbox.io;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.collect.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BytesBinaryReaderTest {
    @Test
    void testReader() throws IOException {
        Bytes.Mutable bytes = Bytes.allocate(16)
            .set(0, (byte) 0)
            .set(1, (byte) 1)
            .setShort(2, (short) 2)
            .setInt(4, 3)
            .setLong(8, 4);

        try (BinaryReader reader = BinaryReader.wrap(bytes)) {
            assertThat(reader.position()).isEqualTo(0);
            assertThat(reader.size()).isEqualTo(16);
            assertThat(reader.remaining()).isEqualTo(16);
            assertThat(reader.remaining()).isNotEqualTo(0);

            assertThat(reader.readByte()).isEqualTo((byte) 0);
            assertThat(reader.readByte()).isEqualTo((byte) 1);
            assertThat(reader.readShort()).isEqualTo((short) 2);
            assertThat(reader.readInt()).isEqualTo(3);
            assertThat(reader.readLong()).isEqualTo(4);

            assertThat(reader.position()).isEqualTo(16);
            assertThat(reader.remaining()).isEqualTo(0);
            assertThat(reader.remaining()).isEqualTo(0);

            reader.position(8);
            assertThat(reader.position()).isEqualTo(8);
            assertThat(reader.remaining()).isEqualTo(8);

            assertThat(reader.readLong()).isEqualTo(4);
            assertThat(reader.remaining()).isEqualTo(0);
        }
    }

    @Test
    void testReadBytes() throws IOException {
        Bytes bytes = Bytes.wrap(new byte[]{0, 1, 2, 3, 4});

        try (BinaryReader reader = BinaryReader.wrap(bytes)) {
            assertThat(reader.readBytes(2)).isEqualTo(Bytes.wrap(new byte[]{0, 1}));
            assertThat(reader.position()).isEqualTo(2);
            assertThat(reader.readByte()).isEqualTo((byte) 2);

            assertThat(reader.readBytes(0)).isEqualTo(Bytes.empty());
            assertThat(reader.position()).isEqualTo(3);

            assertThatExceptionOfType(EOFException.class).isThrownBy(() -> reader.readBytes(3));
            assertThatIllegalArgumentException().isThrownBy(() -> reader.readBytes(-1));
            assertThat(reader.position()).isEqualTo(3);

            assertThat(reader.readBytes(2)).isEqualTo(Bytes.wrap(new byte[]{3, 4}));
            assertThat(reader.remaining()).isEqualTo(0);
        }
    }

    @Test
    void testEndian() throws IOException {
        Bytes.Mutable buffer = Bytes.allocate(12)
            .setInt(0, 0x10203040)
            .setInt(4, Integer.reverseBytes(0x10203040))
            .setInt(8, 0x10203040);

        try (BinaryReader reader = BinaryReader.wrap(buffer)) {
            reader.order(ByteOrder.nativeOrder());
            assertThat(reader.readInt()).isEqualTo(0x10203040);

            reader.order(ByteOrder.BIG_ENDIAN);
            assertThat(reader.readInt()).isEqualTo(0x10203040);

            reader.order(ByteOrder.LITTLE_ENDIAN);
            assertThat(reader.readInt()).isEqualTo(0x10203040);
        }
    }
}
