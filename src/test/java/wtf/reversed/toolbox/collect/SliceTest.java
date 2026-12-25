package wtf.reversed.toolbox.collect;

import nl.jqno.equalsverifier.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import static org.assertj.core.api.Assertions.*;

class SliceTest {
    @ParameterizedTest
    @ValueSource(classes = {
        Bytes.class, Bytes.Mutable.class,
        Shorts.class, Shorts.Mutable.class,
        Ints.class, Ints.Mutable.class,
        Longs.class, Longs.Mutable.class,
        Floats.class, Floats.Mutable.class,
        Doubles.class, Doubles.Mutable.class,
    })
    void equalsAndHashCode(Class<? extends Slice> type) {
        EqualsVerifier.forClass(type)
            .withPrefabValuesForField("array", bytes(0), bytes(100))
            .withPrefabValuesForField("offset", 0, 8)
            .withPrefabValuesForField("length", 8, 16)
            .verify();
    }

    @Test
    void toStringShowsTheTypeAndMutability() {
        assertThat(Ints.allocate(8)).hasToString("[8 mutable ints]");
        assertThat(Ints.allocate(8).asReadOnly()).hasToString("[8 ints]");
    }

    private byte[] bytes(int start) {
        var result = new byte[24];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) (start + i);
        }
        return result;
    }
}
