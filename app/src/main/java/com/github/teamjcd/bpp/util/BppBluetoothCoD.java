package com.github.teamjcd.bpp.util;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Access to the hidden Bluetooth Class of Device APIs.
 *
 * The Android SDK deliberately omits these system-only methods. Resolve them at runtime
 * instead of compiling against an obsolete framework.jar. The app must still be installed
 * as a privileged system app and receive BLUETOOTH_PRIVILEGED from the ROM's allowlist.
 */
public final class BppBluetoothCoD {
    private BppBluetoothCoD() {
    }

    public static Integer getDeviceClass(BluetoothAdapter adapter)
            throws ReflectiveOperationException {
        Method getBluetoothClass = BluetoothAdapter.class.getDeclaredMethod("getBluetoothClass");
        getBluetoothClass.setAccessible(true);

        Object bluetoothClass = getBluetoothClass.invoke(adapter);
        if (bluetoothClass == null) {
            return null;
        }

        Method getClassOfDevice = BluetoothClass.class.getDeclaredMethod("getClassOfDevice");
        getClassOfDevice.setAccessible(true);
        Object value = getClassOfDevice.invoke(bluetoothClass);

        if (!(value instanceof Integer)) {
            throw new NoSuchMethodException("BluetoothClass.getClassOfDevice() returned an unexpected value");
        }
        return (Integer) value;
    }

    public static boolean setDeviceClass(BluetoothAdapter adapter, int deviceClass)
            throws ReflectiveOperationException {
        Constructor<BluetoothClass> constructor =
                BluetoothClass.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        BluetoothClass bluetoothClass = constructor.newInstance(deviceClass);

        Method setBluetoothClass = BluetoothAdapter.class.getDeclaredMethod(
                "setBluetoothClass", BluetoothClass.class);
        setBluetoothClass.setAccessible(true);
        Object result = setBluetoothClass.invoke(adapter, bluetoothClass);

        return Boolean.TRUE.equals(result);
    }
}
