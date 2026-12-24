package com.storesphere.common.persistence.routing;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Stack-backed ThreadLocal context supporting nested read/write data source routing without context leaks.
 */
public final class DataSourceContextHolder {

    private static final ThreadLocal<Deque<DataSourceType>> CONTEXT_STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    private DataSourceContextHolder() {
    }

    public static void push(DataSourceType type) {
        CONTEXT_STACK.get().push(type);
    }

    public static DataSourceType current() {
        Deque<DataSourceType> stack = CONTEXT_STACK.get();
        return stack.isEmpty() ? DataSourceType.PRIMARY : stack.peek();
    }

    public static void pop() {
        Deque<DataSourceType> stack = CONTEXT_STACK.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
        if (stack.isEmpty()) {
            CONTEXT_STACK.remove();
        }
    }

    public static void clear() {
        CONTEXT_STACK.remove();
    }
}
