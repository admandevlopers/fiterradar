package com.example.fighterradar;
import android.app.*;import android.os.*;import android.bluetooth.*;import android.webkit.*;import android.widget.*;
import java.io.*;import java.util.*;import java.util.UUID;
public class MainActivity extends Activity{
 WebView web; BluetoothAdapter bt; BluetoothSocket sock; volatile boolean run=false;
 UUID spp=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
 public void onCreate(Bundle b){super.onCreate(b);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.addJavascriptInterface(new Bridge(),"AndroidBridge");setContentView(web);web.loadUrl("file:///android_asset/index.html");bt=BluetoothAdapter.getDefaultAdapter();web.postDelayed(this::choose,800);}
 void choose(){if(bt==null||!bt.isEnabled()){Toast.makeText(this,"Turn Bluetooth on",1).show();return;}Set<BluetoothDevice>s=bt.getBondedDevices();ArrayList<BluetoothDevice>ds=new ArrayList<>(s);String[] names=new String[ds.size()];for(int i=0;i<ds.size();i++)names[i]=ds.get(i).getName()+" "+ds.get(i).getAddress();if(ds.isEmpty()){Toast.makeText(this,"Pair HC-05 in Android Settings first",1).show();return;}new AlertDialog.Builder(this).setTitle("Choose paired device").setItems(names,(d,n)->connect(ds.get(n))).setNegativeButton("Cancel",null).show();}
 void connect(BluetoothDevice d){new Thread(()->{try{sock=d.createRfcommSocketToServiceRecord(spp);bt.cancelDiscovery();sock.connect();run=true;ui("setConnection(true,'CONNECTED')");BufferedReader r=new BufferedReader(new InputStreamReader(sock.getInputStream()));String line;while(run&&(line=r.readLine())!=null){String v=line.trim().replace("\\","\\\\").replace("'","\\'");ui("receiveSerialLine('"+v+"')");}}catch(Exception e){ui("setConnection(false,'CONNECTION FAILED')");}finally{run=false;ui("setConnection(false,'DISCONNECTED')");}}).start();}
 void ui(String js){runOnUiThread(()->web.evaluateJavascript(js,null));}
 class Bridge{@JavascriptInterface public void connect(){runOnUiThread(()->choose());}@JavascriptInterface public void disconnect(){run=false;try{if(sock!=null)sock.close();}catch(Exception e){}ui("setConnection(false,'DISCONNECTED')");}}
 public void onDestroy(){run=false;try{if(sock!=null)sock.close();}catch(Exception e){}super.onDestroy();}
}