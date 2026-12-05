package wtf.reversed.toolbox.type;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class FourCCTest {
    @Test
    void testParse() {
        var fourCC = FourCC.parse("RIFF");
        assertThat(fourCC.value()).isEqualTo(0x46464952);
        assertThat(fourCC).hasToString("RIFF");
    }

    @Test
    void testParseRejectsInvalid() {
        assertThatIllegalArgumentException().isThrownBy(() -> FourCC.parse("ABC"));
        assertThatIllegalArgumentException().isThrownBy(() -> FourCC.parse("ABCDE"));
        assertThatIllegalArgumentException().isThrownBy(() -> FourCC.parse("AB\0D"));
        assertThatIllegalArgumentException().isThrownBy(() -> FourCC.parse("ABCé"));
    }

    @Test
    void testConstructorRejectsInvalid() {
        assertThatIllegalArgumentException().isThrownBy(() -> new FourCC(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new FourCC(0x7F414141));
    }

    @Test
    void testRead() throws IOException {
        try (var reader = BinaryReader.wrap(Bytes.wrap(new byte[]{'R', 'I', 'F', 'F'}))) {
            reader.order(ByteOrder.BIG_ENDIAN);
            assertThat(FourCC.read(reader)).isEqualTo(FourCC.parse("RIFF"));
            assertThat(reader.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
        }
    }

    @Test
    void testWrite() throws IOException {
        try (var writer = new BytesBinaryWriter()) {
            writer.order(ByteOrder.BIG_ENDIAN);
            FourCC.parse("RIFF").write(writer);
            assertThat(writer.toBytes().toArray()).containsExactly('R', 'I', 'F', 'F');
            assertThat(writer.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
        }
    }
}
