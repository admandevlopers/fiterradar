
package com.example.fighterradar;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends Activity {

    private WebView webView;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket socket;
    private Thread readerThread;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private static final UUID SPP_UUID =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().getDecorView().setSystemUiVisibility(
            5894 | 1024 | 512
        );

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(this, "Android");
        setContentView(webView);

        webView.loadUrl("file:///android_asset/index.html");

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        if (bluetoothAdapter == null) {
            toast("Bluetooth is not supported");
        }
    }

    @JavascriptInterface
    public void connectBluetooth() {
        handler.post(() -> showPairedDevices());
    }

    private void showPairedDevices() {
        if (bluetoothAdapter == null) {
            toast("Bluetooth unavailable");
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            toast("Please turn on Bluetooth first");
            return;
        }

        Set<BluetoothDevice> paired =
            bluetoothAdapter.getBondedDevices();

        ArrayList<BluetoothDevice> devices = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();

        for (BluetoothDevice device : paired) {
            devices.add(device);
            names.add(device.getName() + "\n" + device.getAddress());
        }

        if (devices.isEmpty()) {
            toast("Pair HC-05 in Android Bluetooth settings first");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("SELECT HC-05")
            .setItems(names.toArray(new String[0]),
                (dialog, which) -> connectToDevice(devices.get(which)))
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void connectToDevice(BluetoothDevice device) {
        new Thread(() -> {
            try {
                closeSocket();

                BluetoothSocket newSocket =
                    device.createRfcommSocketToServiceRecord(SPP_UUID);

                newSocket.connect();
                socket = newSocket;

                handler.post(() -> toast("HC-05 CONNECTED"));

                readerThread = new Thread(() -> readMessages(newSocket));
                readerThread.start();

            } catch (IOException e) {
                handler.post(() -> toast("Connection failed: " + e.getMessage()));
                closeSocket();
            }
        }).start();
    }

    private void readMessages(BluetoothSocket activeSocket) {
        try {
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(activeSocket.getInputStream())
            );

            String line;

            while ((line = reader.readLine()) != null) {
                final String message = line.trim();

                handler.post(() -> {
                    if (webView != null) {
                        String safe = message
                            .replace("\\", "\\\\")
                            .replace("'", "\\'")
                            .replace("\n", "");

                        webView.evaluateJavascript(
                            "if(window.receiveSerialLine){" +
                            "window.receiveSerialLine('" + safe + "');}",
                            null
                        );
                    }
                });
            }

        } catch (IOException e) {
            handler.post(() -> toast("Bluetooth disconnected"));
        }
    }

    private void closeSocket() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        socket = null;
    }

    private void toast(String message) {
        handler.post(() ->
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        closeSocket();
        super.onDestroy();
    }
                        }
  
