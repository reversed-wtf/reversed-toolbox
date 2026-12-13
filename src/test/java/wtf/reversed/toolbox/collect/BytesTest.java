package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;

import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BytesTest {
    @Test
    void testReturnedBufferIsLittleEndian() {
        assertThat(Bytes.empty().asBuffer().order()).isEqualTo(ByteOrder.LITTLE_ENDIAN);
        assertThat(Bytes.allocate(0).asBuffer().order()).isEqualTo(ByteOrder.LITTLE_ENDIAN);
    }
}
