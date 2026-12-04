package com.badlogic.gdx.utils.reflect;

import java.lang.reflect.Array;

public class ArrayGen {
    // Dispatch once per primitive kind. Generating a branch for every reachable reference array
    // overflows the TeaVM C compiler stack when the upstream examples are linked together.
    public static void set(Class<?> arrayType, Object array, int index, Object value) {
        if(array instanceof Object[]) ((Object[])array)[index] = value;
        else if(arrayType == boolean[].class) ((boolean[])array)[index] = (Boolean)value;
        else if(arrayType == byte[].class) ((byte[])array)[index] = ((Number)value).byteValue();
        else if(arrayType == short[].class) ((short[])array)[index] = ((Number)value).shortValue();
        else if(arrayType == char[].class) ((char[])array)[index] = (Character)value;
        else if(arrayType == int[].class) ((int[])array)[index] = ((Number)value).intValue();
        else if(arrayType == long[].class) ((long[])array)[index] = ((Number)value).longValue();
        else if(arrayType == float[].class) ((float[])array)[index] = ((Number)value).floatValue();
        else if(arrayType == double[].class) ((double[])array)[index] = ((Number)value).doubleValue();
        else throw new IllegalArgumentException("Expected an array");
    }

    public static Object get(Class<?> arrayType, Object array, int index) {
        return Array.get(array, index);
    }

    public static int getLength(Class<?> arrayType, Object array) {
        return Array.getLength(array);
    }

    public static Object newInstance(Class<?> componentType, int size) {
        return Array.newInstance(componentType, size);
    }
}