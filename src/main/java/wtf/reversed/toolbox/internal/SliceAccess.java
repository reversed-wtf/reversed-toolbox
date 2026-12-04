package wtf.reversed.toolbox.internal;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

public final class SliceAccess {
    private static Accessor accessor;

    private SliceAccess() {
    }

    public static Accessor get() {
        if (accessor == null) {
            // Statically initialize the class
            Bytes.empty();
        }
        return accessor;
    }

    public static void set(Accessor accessor) {
        Check.state(SliceAccess.accessor == null, "Accessor already set");
        SliceAccess.accessor = accessor;
    }

    public interface Accessor {

        byte[] array(Bytes bytes);

        int offset(Bytes bytes);

    }
}
