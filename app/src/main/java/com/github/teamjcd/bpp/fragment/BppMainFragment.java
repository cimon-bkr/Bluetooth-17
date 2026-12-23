package com.github.teamjcd.bpp.fragment;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;

import com.github.teamjcd.bpp.R;
import com.github.teamjcd.bpp.activity.BppDeviceClassEditorActivity;
import com.github.teamjcd.bpp.content.BppDeviceClassContentProvider;
import com.github.teamjcd.bpp.preference.BppDeviceClassPreference;
import com.github.teamjcd.bpp.provider.BppDeviceClassColumns;
import com.github.teamjcd.bpp.repository.BppDeviceClassRepository;
import com.github.teamjcd.bpp.util.BppUtils;
import com.github.teamjcd.bpp.util.BppBluetoothCoD;

import java.util.List;

import static android.app.Activity.RESULT_OK;
import static com.github.teamjcd.bpp.fragment.BppBaseEditorFragment.URI_EXTRA;

public class BppMainFragment extends PreferenceFragmentCompat
        implements Preference.OnPreferenceChangeListener {
    public static final String ACTION_DEVICE_CLASS_EDIT =
            BppMainFragment.class.getName() + ".ACTION_DEVICE_CLASS_EDIT";
    public static final String ACTION_DEVICE_CLASS_INSERT =
            BppMainFragment.class.getName() + ".ACTION_DEVICE_CLASS_INSERT";

    private static final String TAG = BppMainFragment.class.getName();
    private static final int FALLBACK_DEFAULT_BLUETOOTH_DEVICE_CLASS = BppUtils.parseHex("5a020c");
    private static final int MENU_DEVICE_CLASS_NEW = Menu.FIRST;

    private IntentFilter mIntentFilter;
    private BluetoothAdapter mAdapter;
    private BppDeviceClassRepository mDeviceClassRepository;
    private ActivityResultLauncher<String> mBluetoothPermissionLauncher;
    private ActivityResultLauncher<Intent> mEnableBluetoothLauncher;
    private boolean mUnavailable = true;
    private boolean mReceiverRegistered = false;

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !BluetoothAdapter.ACTION_STATE_CHANGED.equals(intent.getAction())) {
                return;
            }

            int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
            mUnavailable = state != BluetoothAdapter.STATE_ON;

            if (state == BluetoothAdapter.STATE_ON) {
                saveInitialValues();
            }
            fillLists();
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mIntentFilter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        mDeviceClassRepository = new BppDeviceClassRepository(requireContext());

        mBluetoothPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        initializeBluetooth();
                    } else {
                        mUnavailable = true;
                        showMessage("Bluetooth Connect permission is required to read or change the device class.");
                        fillLists();
                    }
                });

        mEnableBluetoothLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        mUnavailable = false;
                        saveInitialValues();
                    } else {
                        mUnavailable = true;
                    }
                    fillLists();
                });

        if (hasBluetoothConnectPermission()) {
            initializeBluetooth();
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mBluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT);
        } else {
            initializeBluetooth();
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.fragment_bpp_main);
        fillLists();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mAdapter == null && hasBluetoothConnectPermission()) {
            initializeBluetooth();
        }

        if (mAdapter != null && hasBluetoothConnectPermission() && !mReceiverRegistered) {
            try {
                ContextCompat.registerReceiver(
                        requireContext(),
                        mReceiver,
                        mIntentFilter,
                        ContextCompat.RECEIVER_NOT_EXPORTED);
                mReceiverRegistered = true;
            } catch (RuntimeException e) {
                Log.e(TAG, "Unable to register Bluetooth state receiver", e);
            }
        }

        fillLists();
    }

    @Override
    public void onPause() {
        if (mReceiverRegistered) {
            try {
                requireContext().unregisterReceiver(mReceiver);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Bluetooth state receiver was already unregistered", e);
            }
            mReceiverRegistered = false;
        }
        super.onPause();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);

        menu.add(0, MENU_DEVICE_CLASS_NEW, 0,
                        getResources().getString(R.string.menu_device_class_new))
                .setIcon(R.drawable.ic_add_24);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == MENU_DEVICE_CLASS_NEW) {
            addNewDeviceClass();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!(newValue instanceof String) || mAdapter == null || !hasBluetoothConnectPermission()) {
            return false;
        }

        try {
            if (!mAdapter.isEnabled()) {
                showMessage("Turn Bluetooth on before changing the device class.");
                return false;
            }

            BppDeviceClassColumns newDeviceClass =
                    mDeviceClassRepository.get(Integer.parseInt((String) newValue));
            if (newDeviceClass == null) {
                return false;
            }

            boolean changed = BppBluetoothCoD.setDeviceClass(
                    mAdapter, newDeviceClass.getValue());
            if (!changed) {
                showMessage("The Bluetooth service did not accept the device-class change.");
            }
            return changed;
        } catch (SecurityException e) {
            Log.e(TAG, "Permission denied while changing Bluetooth device class", e);
            showMessage("The system denied permission to change the Bluetooth device class.");
            return false;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "The ROM does not expose the privileged Bluetooth CoD setter", e);
            showMessage("This ROM does not expose the required Bluetooth device-class API.");
            return false;
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid device-class preference key", e);
            return false;
        }
    }

    private boolean hasBluetoothConnectPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void initializeBluetooth() {
        if (!hasBluetoothConnectPermission()) {
            return;
        }

        mAdapter = BluetoothAdapter.getDefaultAdapter();
        if (mAdapter == null) {
            mUnavailable = true;
            showMessage("No Bluetooth adapter is available on this device.");
            fillLists();
            return;
        }

        try {
            if (!mAdapter.isEnabled()) {
                mUnavailable = true;
                mEnableBluetoothLauncher.launch(
                        new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
            } else {
                mUnavailable = false;
                saveInitialValues();
            }
        } catch (SecurityException e) {
            mUnavailable = true;
            Log.e(TAG, "Bluetooth adapter access was denied", e);
            showMessage("Android denied access to the Bluetooth adapter.");
        }

        fillLists();
    }

    private void saveInitialValues() {
        if (mAdapter == null || !hasBluetoothConnectPermission()) {
            return;
        }

        try {
            if (!mAdapter.isEnabled()) {
                return;
            }

            BppDeviceClassColumns defaultClass = mDeviceClassRepository.getDefault();
            if (defaultClass == null) {
                Integer currentDeviceClass = BppBluetoothCoD.getDeviceClass(mAdapter);
                int value = currentDeviceClass != null
                        ? currentDeviceClass
                        : FALLBACK_DEFAULT_BLUETOOTH_DEVICE_CLASS;

                mDeviceClassRepository.saveDefault(new BppDeviceClassColumns("Default", value));
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Unable to read the current Bluetooth device class", e);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "The ROM does not expose the privileged Bluetooth CoD getter", e);
        }
    }

    private void fillLists() {
        if (mDeviceClassRepository == null) {
            return;
        }

        PreferenceGroup codPrefList = findPreference("device_class_list");
        if (codPrefList == null) {
            return;
        }

        codPrefList.removeAll();
        List<BppDeviceClassColumns> codDataList = mDeviceClassRepository.getAll();

        boolean adapterEnabled = false;
        Integer currentDeviceClass = null;

        if (mAdapter != null && hasBluetoothConnectPermission()) {
            try {
                adapterEnabled = mAdapter.isEnabled();
                if (adapterEnabled) {
                    currentDeviceClass = BppBluetoothCoD.getDeviceClass(mAdapter);
                }
            } catch (SecurityException e) {
                Log.e(TAG, "Unable to read Bluetooth adapter state", e);
            } catch (ReflectiveOperationException | RuntimeException e) {
                Log.e(TAG, "The ROM does not expose the privileged Bluetooth CoD getter", e);
            }
        }

        for (BppDeviceClassColumns codData : codDataList) {
            BppDeviceClassPreference pref = new BppDeviceClassPreference(requireContext());

            pref.setKey(Integer.toString(codData.getId()));
            pref.setTitle(codData.getName());
            pref.setPersistent(false);
            pref.setSelectable(adapterEnabled && !mUnavailable);
            pref.setOnPreferenceChangeListener(this);
            pref.setIconSpaceReserved(false);
            pref.setSummary(BppUtils.formatDeviceClass(codData.getValue()));

            if (currentDeviceClass != null
                    && codData.getValue() == currentDeviceClass) {
                pref.setChecked();
            } else if (currentDeviceClass == null
                    && codData.getValue() == FALLBACK_DEFAULT_BLUETOOTH_DEVICE_CLASS) {
                pref.setChecked();
            }

            codPrefList.addPreference(pref);
        }
    }

    private void addNewDeviceClass() {
        Intent intent = new Intent(requireContext(), BppDeviceClassEditorActivity.class);
        intent.setAction(ACTION_DEVICE_CLASS_INSERT);
        intent.putExtra(URI_EXTRA, BppDeviceClassContentProvider.URI);
        startActivity(intent);
    }

    private void showMessage(String message) {
        Context context = getContext();
        if (context != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show();
        }
    }
}
