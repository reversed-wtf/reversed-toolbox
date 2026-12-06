package wtf.reversed.toolbox.internal;

import java.lang.invoke.*;
import java.nio.*;

public final class ByteArrays {
    private static final VarHandle VH_SHORT_LE = MethodHandles.byteArrayViewVarHandle(short[].class, ByteOrder.LITTLE_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_INT_LE = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_LONG_LE = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_FLOAT_LE = MethodHandles.byteArrayViewVarHandle(float[].class, ByteOrder.LITTLE_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_DOUBLE_LE = MethodHandles.byteArrayViewVarHandle(double[].class, ByteOrder.LITTLE_ENDIAN).withInvokeExactBehavior();

    private static final VarHandle VH_SHORT_BE = MethodHandles.byteArrayViewVarHandle(short[].class, ByteOrder.BIG_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_INT_BE = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.BIG_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_LONG_BE = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_FLOAT_BE = MethodHandles.byteArrayViewVarHandle(float[].class, ByteOrder.BIG_ENDIAN).withInvokeExactBehavior();
    private static final VarHandle VH_DOUBLE_BE = MethodHandles.byteArrayViewVarHandle(double[].class, ByteOrder.BIG_ENDIAN).withInvokeExactBehavior();

    private ByteArrays() {
    }

    public static short getShortLE(byte[] array, int offset) {
        return (short) VH_SHORT_LE.get(array, offset);
    }

    public static int getIntLE(byte[] array, int offset) {
        return (int) VH_INT_LE.get(array, offset);
    }

    public static long getLongLE(byte[] array, int offset) {
        return (long) VH_LONG_LE.get(array, offset);
    }

    public static float getFloatLE(byte[] array, int offset) {
        return (float) VH_FLOAT_LE.get(array, offset);
    }

    public static double getDoubleLE(byte[] array, int offset) {
        return (double) VH_DOUBLE_LE.get(array, offset);
    }


    public static void setShortLE(byte[] array, int offset, short value) {
        VH_SHORT_LE.set(array, offset, value);
    }

    public static void setIntLE(byte[] array, int offset, int value) {
        VH_INT_LE.set(array, offset, value);
    }

    public static void setLongLE(byte[] array, int offset, long value) {
        VH_LONG_LE.set(array, offset, value);
    }

    public static void setFloatLE(byte[] array, int offset, float value) {
        VH_FLOAT_LE.set(array, offset, value);
    }

    public static void setDoubleLE(byte[] array, int offset, double value) {
        VH_DOUBLE_LE.set(array, offset, value);
    }


    public static short getShortBE(byte[] array, int offset) {
        return (short) VH_SHORT_BE.get(array, offset);
    }

    public static int getIntBE(byte[] array, int offset) {
        return (int) VH_INT_BE.get(array, offset);
    }

    public static long getLongBE(byte[] array, int offset) {
        return (long) VH_LONG_BE.get(array, offset);
    }

    public static float getFloatBE(byte[] array, int offset) {
        return (float) VH_FLOAT_BE.get(array, offset);
    }

    public static double getDoubleBE(byte[] array, int offset) {
        return (double) VH_DOUBLE_BE.get(array, offset);
    }

}
