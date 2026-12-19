package com.headware.network;

import java.io.ByteArrayOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class ModelCodec {
    private static final int BUFFER_SIZE = 8192;

    private ModelCodec() {
    }

    public static byte[] compress(byte[] raw) {
        if (raw.length > Protocol.MAX_MODEL_BYTES) {
            throw new IllegalArgumentException("Model is too large");
        }
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(64, raw.length / 4));
            byte[] buffer = new byte[BUFFER_SIZE];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                output.write(buffer, 0, count);
                if (output.size() > Protocol.MAX_PAYLOAD_BYTES) {
                    throw new IllegalArgumentException("Compressed model is too large");
                }
            }
            return output.toByteArray();
        } finally {
            deflater.end();
        }
    }

    public static byte[] decompress(byte[] compressed, int limit) {
        if (compressed.length > Protocol.MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Payload is too large");
        }
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(64, compressed.length * 4));
            byte[] buffer = new byte[BUFFER_SIZE];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) {
                        throw new IllegalArgumentException("Truncated model payload");
                    }
                    continue;
                }
                output.write(buffer, 0, count);
                if (output.size() > limit) {
                    throw new IllegalArgumentException("Model exceeds the allowed size");
                }
            }
            return output.toByteArray();
        } catch (DataFormatException failure) {
            throw new IllegalArgumentException("Malformed model payload", failure);
        } finally {
            inflater.end();
        }
    }
}
