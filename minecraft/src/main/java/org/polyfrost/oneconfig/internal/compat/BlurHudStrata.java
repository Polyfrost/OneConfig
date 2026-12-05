package org.polyfrost.oneconfig.internal.compat;

/** Lets the HUD drawn so far be moved above Blur+'s menu blur, see Mixin_BlurKeepHudSharp */
public interface BlurHudStrata {
    void oneconfig$captureHud();
}
