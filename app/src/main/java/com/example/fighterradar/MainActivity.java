
package com.example.fighterradar;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    WebView web;
    BluetoothAdapter bt;
    BluetoothSocket socket;
    Handler handler = new Handler(Looper.getMainLooper());

    final UUID spp = UUID.fromString(
        "00001101-0000-1000-8000-00805F9B34FB"
    );

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().getDecorView().setSystemUiVisibility(
            5894 | 1024 | 512
        );

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");

        bt = BluetoothAdapter.getDefaultAdapter();
    }

    class Bridge {
        @JavascriptInterface
        public void connect() {
            handler.post(() -> chooseDevice());
        }

        @JavascriptInterface
        public void disconnect() {
            closeConnection();
        }
    }

    void chooseDevice() {
        if (bt == null || !bt.isEnabled()) {
            toast("Turn Bluetooth on first");
            return;
        }

        Set<BluetoothDevice> paired = bt.getBondedDevices();
        ArrayList<BluetoothDevice> devices = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();

        for (BluetoothDevice d : paired) {
            devices.add(d);
            names.add(d.getName() + " - " + d.getAddress());
        }

        if (devices.isEmpty()) {
            toast("Pair HC-05 in Android settings first");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("SELECT HC-05")
            .setItems(names.toArray(new String[0]),
                (dialog, which) -> connectDevice(devices.get(which)))
            .setNegativeButton("CANCEL", null)
            .show();
    }

    void connectDevice(BluetoothDevice device) {
        new Thread(() -> {
            try {
                closeConnection();

                BluetoothSocket s =
                    device.createRfcommSocketToServiceRecord(spp);
                s.connect();
                socket = s;

                toast("HC-05 CONNECTED");

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(s.getInputStream())
                );

                String line;
                while ((line = reader.readLine()) != null) {
                    String msg = line.trim();
                    handler.post(() ->
                        web.evaluateJavascript(
                            "window.receiveSerialLine && window.receiveSerialLine(" +
                            JSONObjectQuote(msg) + ")", null
                        )
                    );
                }
            } catch (Exception e) {
                toast("Bluetooth connection failed");
            } finally {
                closeConnection();
            }
        }).start();
    }

    String JSONObjectQuote(String s) {
        return "\"" + s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\"";
    }

    void closeConnection() {
        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {}
        socket = null;
    }

    void toast(String s) {
        handler.post(() ->
            Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        closeConnection();
        super.onDestroy();
    }
         }
         
