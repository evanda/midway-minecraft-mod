package org.remingtons.midwaymisc.test.mixin;

import com.mojang.renderpearl.backend.opengl.GlBackend;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Test-only: the cloud build's virtual screen has no sRGB-capable GLX visual,
 * so the client test window could not open. This drops the sRGB request
 * (SDL_GL_FRAMEBUFFER_SRGB_CAPABLE = 22) when -Dmidway.headless=true is set.
 * It never ships in the mod.
 */
@Mixin(GlBackend.class)
public class HeadlessGlMixin {
    @Redirect(method = "createWindow", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_SetAttribute(II)Z"), remap = false)
    private boolean midwayTest$skipSrgb(int attr, int value) {
        if (attr == 22 && Boolean.getBoolean("midway.headless")) {
            value = 0;
        }
        return SDLVideo.SDL_GL_SetAttribute(attr, value);
    }
}
