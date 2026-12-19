package com.headware.client;

public final class EarState {
    private static volatile EarModel model;
    private static volatile String text;

    private EarState() {
    }

    public static EarModel model() {
        return model;
    }

    public static String text() {
        return text;
    }

    public static void setModel(EarModel value, String json) {
        model = value;
        text = json;
    }
}
