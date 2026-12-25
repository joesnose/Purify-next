package com.android.purify;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
public class MainActivity extends Activity {
 private Uri source; private Button select, export; private TextView status;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 @Override public void onCreate(Bundle b) {
 super.onCreate(b);
 LinearLayout layout=new LinearLayout(this); layout.setOrientation(1); layout.setPadding(32,64,32,32);
 TextView title=new TextView(this); title.setText("Purify Next"); title.setTextSize(28); layout.addView(title);
 status=new TextView(this); status.setText("Select an APK. Modified output requires separate signing."); layout.addView(status);
 select=new Button(this); select.setText("Select APK"); layout.addView(select);
 export=new Button(this); export.setText("Export unsigned APK"); export.setEnabled(false); layout.addView(export);
 setContentView(layout);
 select.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,10);});
 export.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); i.putExtra(Intent.EXTRA_TITLE,"purified-unsigned.apk"); startActivityForResult(i,11);});
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
 super.onActivityResult(request,result,data); if(result!=RESULT_OK||data==null||data.getData()==null)return;
 Uri uri=data.getData();
 if(request==10){source=uri;export.setEnabled(true);status.setText("APK selected.");}
 if(request==11&&source!=null){Uri input=source;select.setEnabled(false);export.setEnabled(false);status.setText("Processing...");
 worker.execute(()->{String message;try(InputStream in=getContentResolver().openInputStream(input);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
 if(in==null||out==null)throw new IOException("Cannot open document");
 int n=Purify.process(in,out);message="Replacements: "+n+". Output is unsigned; sign before installing.";
 }catch(Exception e){message="Export failed: "+e.getMessage()+". Delete partial output.";}
 String finalMessage=message;runOnUiThread(()->{status.setText(finalMessage);select.setEnabled(true);export.setEnabled(true);});});}
 }
 @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
