package com.headware.network;

public final class Protocol {
    public static final String NAMESPACE = "headware";
    public static final String MODEL_PATH = "model";
    public static final String MODEL_STATE_PATH = "model_state";

    public static final int MAX_PAYLOAD_BYTES = 1024 * 1024;

    public static final int MAX_MODEL_BYTES = 4 * 1024 * 1024;

    private Protocol() {
    }
}
