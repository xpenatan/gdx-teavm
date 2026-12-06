package com.github.xpenatan.gdx.teavm.examples.controllers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerListener;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.ControllerPowerLevel;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.utils.Array;

/** Identical input for the recorded demo on hosts with different attached hardware. */
final class ControllerReplay implements Controller {
    private static final ControllerMapping MAPPING = new ControllerMapping(
            0, 1, -1, -1, 0, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1) {};

    final Array<Controller> devices = new Array<>();
    private final Array<ControllerListener> listeners = new Array<>();
    private final float[] axes = new float[2];
    private boolean button;
    private int frame;

    static void checkConnectedDevices() {
        Array<Controller> devices = Controllers.getControllers();
        Controller current = Controllers.getCurrent();
        if (current != null && !devices.contains(current, true)) {
            throw new IllegalStateException("Current controller is missing from the device list");
        }
        Gdx.app.log("ControllerDemo", "Detected " + devices.size + " controllers");
        for (Controller device : devices) {
            if (!device.isConnected()) throw new IllegalStateException("Disconnected controller in device list");
            Gdx.app.log("ControllerDemo", device.getName() + ", " + device.getAxisCount() + " axes");
            for (int axis = 0; axis < device.getAxisCount(); axis++) {
                float value = device.getAxis(axis);
                if (!(value >= -1f && value <= 1f)) throw new IllegalStateException("Invalid controller axis " + value);
            }
            for (int key = device.getMinButtonIndex(); key <= device.getMaxButtonIndex(); key++) {
                device.getButton(key);
            }
        }
    }

    void advance() {
        switch (++frame) {
            case 4:
                devices.add(this);
                for (ControllerListener listener : listeners) listener.connected(this);
                break;
            case 12:
                move(0, 0.6f);
                break;
            case 20:
                button = true;
                for (ControllerListener listener : listeners) listener.buttonDown(this, 0);
                break;
            case 28:
                move(0, 0f);
                move(1, 0.5f);
                break;
            case 36:
                button = false;
                for (ControllerListener listener : listeners) listener.buttonUp(this, 0);
                break;
            case 44:
                move(1, 0f);
                break;
            case 56:
                devices.clear();
                for (ControllerListener listener : listeners) listener.disconnected(this);
                break;
        }
    }

    private void move(int axis, float value) {
        axes[axis] = value;
        for (ControllerListener listener : listeners) listener.axisMoved(this, axis, value);
    }

    @Override public boolean getButton(int key) { return key == 0 && button; }
    @Override public float getAxis(int axis) { return axes[axis]; }
    @Override public String getName() { return "Replay gamepad"; }
    @Override public String getUniqueId() { return "suite-controller-replay"; }
    @Override public int getMinButtonIndex() { return 0; }
    @Override public int getMaxButtonIndex() { return 0; }
    @Override public int getAxisCount() { return axes.length; }
    @Override public boolean isConnected() { return devices.size > 0; }
    @Override public boolean canVibrate() { return false; }
    @Override public boolean isVibrating() { return false; }
    @Override public void startVibration(int duration, float strength) {}
    @Override public void cancelVibration() {}
    @Override public boolean supportsPlayerIndex() { return false; }
    @Override public int getPlayerIndex() { return PLAYER_IDX_UNSET; }
    @Override public void setPlayerIndex(int index) {}
    @Override public ControllerMapping getMapping() { return MAPPING; }
    @Override public ControllerPowerLevel getPowerLevel() { return ControllerPowerLevel.POWER_UNKNOWN; }
    @Override public void addListener(ControllerListener listener) { listeners.add(listener); }
    @Override public void removeListener(ControllerListener listener) { listeners.removeValue(listener, true); }
}
