package com.aionemu.commons.utils;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class AEFastSet<E> extends AEFastCollection<E> implements Set<E> {

    private static final Object NULL = new Object();

    private final Map<E, Object> map;

    public AEFastSet() {
        map = new LinkedHashMap<>();
    }

    public AEFastSet(int capacity) {
        map = new LinkedHashMap<>(capacity);
    }

    public AEFastSet(Set<? extends E> elements) {
        map = new LinkedHashMap<>(elements.size());
        addAll(elements);
    }

    @Override
    public E getFirst() {
        Iterator<E> it = map.keySet().iterator();
        return it.hasNext() ? it.next() : null;
    }

    @Override
    public E getLast() {
        E last = null;
        for (E key : map.keySet()) {
            last = key;
        }
        return last;
    }

    @Override
    public E removeFirst() {
        E first = getFirst();
        if (first != null) {
            map.remove(first);
        }
        return first;
    }

    @Override
    public E removeLast() {
        E last = getLast();
        if (last != null) {
            map.remove(last);
        }
        return last;
    }

    @Override
    public boolean add(E e) {
        return map.put(e, NULL) == null;
    }

    @Override
    public void clear() {
        map.clear();
    }

    @Override
    public boolean contains(Object o) {
        return map.containsKey(o);
    }

    @Override
    public boolean isEmpty() {
        return map.isEmpty();
    }

    @Override
    public Iterator<E> iterator() {
        return map.keySet().iterator();
    }

    @Override
    public boolean remove(Object o) {
        return map.remove(o) != null;
    }

    @Override
    public int size() {
        return map.size();
    }
}