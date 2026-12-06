package com.github.xpenatan.gdx.teavm.examples.shared;

import com.badlogic.gdx.AbstractGraphics;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.GL31;
import com.badlogic.gdx.graphics.GL32;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.GLVersion;

/** Presents identical layout dimensions and simulation time while each backend supplies its own GL implementation. */
final class ProofGraphics extends AbstractGraphics {
    final Graphics host;

    ProofGraphics(Graphics host) { this.host = host; }

    @Override public int getWidth() { return ExampleProof.WIDTH; }
    @Override public int getHeight() { return ExampleProof.HEIGHT; }
    @Override public int getBackBufferWidth() { return getWidth(); }
    @Override public int getBackBufferHeight() { return getHeight(); }
    @Override public int getSafeInsetLeft() { return 0; }
    @Override public int getSafeInsetTop() { return 0; }
    @Override public int getSafeInsetRight() { return 0; }
    @Override public int getSafeInsetBottom() { return 0; }
    @Override public long getFrameId() { return host.getFrameId(); }
    @Override public float getDeltaTime() { return 1f / 32f; }
    @Override public int getFramesPerSecond() { return 32; }
    @Override public float getPpiX() { return 160; }
    @Override public float getPpiY() { return 160; }
    @Override public float getPpcX() { return 160 / 2.54f; }
    @Override public float getPpcY() { return 160 / 2.54f; }

    @Override public boolean isGL30Available() { return host.isGL30Available(); }
    @Override public boolean isGL31Available() { return host.isGL31Available(); }
    @Override public boolean isGL32Available() { return host.isGL32Available(); }
    @Override public GL20 getGL20() { return host.getGL20(); }
    @Override public GL30 getGL30() { return host.getGL30(); }
    @Override public GL31 getGL31() { return host.getGL31(); }
    @Override public GL32 getGL32() { return host.getGL32(); }
    @Override public void setGL20(GL20 gl) { host.setGL20(gl); }
    @Override public void setGL30(GL30 gl) { host.setGL30(gl); }
    @Override public void setGL31(GL31 gl) { host.setGL31(gl); }
    @Override public void setGL32(GL32 gl) { host.setGL32(gl); }
    @Override public GraphicsType getType() { return host.getType(); }
    @Override public GLVersion getGLVersion() { return host.getGLVersion(); }
    @Override public boolean supportsDisplayModeChange() { return host.supportsDisplayModeChange(); }
    @Override public Monitor getPrimaryMonitor() { return host.getPrimaryMonitor(); }
    @Override public Monitor getMonitor() { return host.getMonitor(); }
    @Override public Monitor[] getMonitors() { return host.getMonitors(); }
    @Override public DisplayMode[] getDisplayModes() { return host.getDisplayModes(); }
    @Override public DisplayMode[] getDisplayModes(Monitor monitor) { return host.getDisplayModes(monitor); }
    @Override public DisplayMode getDisplayMode() { return host.getDisplayMode(); }
    @Override public DisplayMode getDisplayMode(Monitor monitor) { return host.getDisplayMode(monitor); }
    @Override public boolean setFullscreenMode(DisplayMode mode) { return host.setFullscreenMode(mode); }
    @Override public boolean setWindowedMode(int width, int height) { return host.setWindowedMode(width, height); }
    @Override public void setTitle(String title) { host.setTitle(title); }
    @Override public void setUndecorated(boolean value) { host.setUndecorated(value); }
    @Override public void setResizable(boolean value) { host.setResizable(value); }
    @Override public void setVSync(boolean value) { host.setVSync(value); }
    @Override public void setForegroundFPS(int fps) { host.setForegroundFPS(fps); }
    @Override public BufferFormat getBufferFormat() { return host.getBufferFormat(); }
    @Override public boolean supportsExtension(String name) { return host.supportsExtension(name); }
    @Override public void setContinuousRendering(boolean continuous) { host.setContinuousRendering(continuous); }
    @Override public boolean isContinuousRendering() { return host.isContinuousRendering(); }
    @Override public void requestRendering() { host.requestRendering(); }
    @Override public boolean isFullscreen() { return host.isFullscreen(); }
    @Override public Cursor newCursor(Pixmap pixmap, int xHotspot, int yHotspot) { return host.newCursor(pixmap, xHotspot, yHotspot); }
    @Override public void setCursor(Cursor cursor) { host.setCursor(cursor); }
    @Override public void setSystemCursor(Cursor.SystemCursor cursor) { host.setSystemCursor(cursor); }
}
