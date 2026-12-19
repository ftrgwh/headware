package com.headware.client;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class HeadwareRenderTypes {
    private static final Logger LOGGER = LoggerFactory.getLogger("headware");
    private static final boolean DYNAMIC_PIPELINES =
            hasClass("net.minecraft.client.renderer.pipeline.RenderPipelines");
    private static RenderType renderType;

    private HeadwareRenderTypes() {
    }

    static synchronized RenderType get() {
        if (renderType == null) {
            renderType = create();
        }
        return renderType;
    }

    private static RenderType create() {
        if (DYNAMIC_PIPELINES) {
            try {
                RenderType type = HeadwareRenderType.create();
                LOGGER.info("Headwear render type {}", type);
                return type;
            } catch (Throwable failure) {
                LOGGER.warn("Could not build the headwear render type, falling back", failure);
            }
        }
        return RenderTypes.debugQuads();
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException | LinkageError missing) {
            return false;
        }
    }
}
