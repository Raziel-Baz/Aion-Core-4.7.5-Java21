package com.aionemu.commons.utils;

import java.lang.reflect.Array;
import java.util.AbstractCollection;
import java.util.Collection;

@SuppressWarnings("unchecked")
public abstract class AEFastCollection<E> extends AbstractCollection<E> implements Collection<E> {

    public abstract E getFirst();

    public abstract E getLast();

    public abstract E removeFirst();

    public abstract E removeLast();

    @Override
    public <T> T[] toArray(T[] array) {
        int currentSize = size();
        if (array.length < currentSize) {
            array = (T[]) Array.newInstance(array.getClass().getComponentType(), currentSize);
        }
        int i = 0;
        for (E element : this) {
            array[i++] = (T) element;
        }
        if (array.length > currentSize) {
            array[currentSize] = null;
        }
        return array;
    }
}