package org.polyfrost.oneconfig.api.config.v1.serialize.adapter;

import java.util.Map;

public abstract class ComplexAdapter<Type> extends Adapter<Type, Map<String, Object>> {
    // a class literal can't carry type arguments
    @SuppressWarnings("unchecked")
    @Override
    public final Class<Map<String, Object>> getOutputClass() {
        return (Class<Map<String, Object>>) (Class<?>) Map.class;
    }
}
