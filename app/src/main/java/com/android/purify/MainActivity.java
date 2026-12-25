package com.android.purify;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.util.*;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
public class MainActivity extends Activity {
 private Uri source; private ApplicationInfo installed; private Button select, export, apps, extract; private TextView status;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 @Override public void onCreate(Bundle b) {
 super.onCreate(b);
 LinearLayout layout=new LinearLayout(this); layout.setOrientation(1); layout.setPadding(32,64,32,32);
 TextView title=new TextView(this); title.setText("Purify Next"); title.setTextSize(28); layout.addView(title);
 status=new TextView(this); status.setText("Select an APK. Modified output requires separate signing."); layout.addView(status);
 select=new Button(this); select.setText("Select APK"); layout.addView(select);
 apps=new Button(this); apps.setText("Choose installed app"); layout.addView(apps);
 extract=new Button(this); extract.setText("Extract original APK / splits"); extract.setEnabled(false); layout.addView(extract);
 apps.setOnClickListener(v->chooseInstalled());
 extract.setOnClickListener(v->saveOriginal());
 export=new Button(this); export.setText("Export unsigned APK"); export.setEnabled(false); layout.addView(export);
 setContentView(layout);
 select.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,10);});
 export.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); i.putExtra(Intent.EXTRA_TITLE,"purified-unsigned.apk"); startActivityForResult(i,11);});
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
 super.onActivityResult(request,result,data); if(result!=RESULT_OK||data==null||data.getData()==null)return;
 Uri uri=data.getData();
 if(request==10){source=uri;installed=null;extract.setEnabled(false);export.setEnabled(true);status.setText("APK selected.");}
 if(request==12&&installed!=null){extractOriginal(uri,installed);return;}
 if(request==11&&(source!=null||installed!=null)){Uri input=source;ApplicationInfo app=installed;select.setEnabled(false);apps.setEnabled(false);extract.setEnabled(false);export.setEnabled(false);status.setText("Processing...");
 worker.execute(()->{String message;try(InputStream in=app!=null?new FileInputStream(app.sourceDir):getContentResolver().openInputStream(input);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
 if(in==null||out==null)throw new IOException("Cannot open document");
 int n=Purify.process(in,out);message="Replacements: "+n+". Output is unsigned; sign before installing.";
 }catch(Exception e){message="Export failed: "+e.getMessage()+". Delete partial output.";}
 String finalMessage=message;runOnUiThread(()->{status.setText(finalMessage);select.setEnabled(true);apps.setEnabled(true);extract.setEnabled(installed!=null);export.setEnabled(true);});});}
 }
 private void chooseInstalled(){
 PackageManager pm=getPackageManager();
 Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
 Map<String,ApplicationInfo> unique=new HashMap<>();
 for(ResolveInfo r:pm.queryIntentActivities(launcher,0)){ApplicationInfo a=r.activityInfo.applicationInfo;if(!a.packageName.equals(getPackageName()))unique.put(a.packageName,a);}
 List<ApplicationInfo> list=new ArrayList<>(unique.values());
 list.sort(Comparator.comparing(a->a.loadLabel(pm).toString().toLowerCase(Locale.ROOT)));
 if(list.isEmpty()){status.setText("No visible launchable apps.");return;}
 String[] labels=new String[list.size()];
 for(int i=0;i<list.size();i++){ApplicationInfo a=list.get(i);labels[i]=a.loadLabel(pm)+" — "+a.packageName+(hasSplits(a)?" (split APKs)":"");}
 new AlertDialog.Builder(this).setTitle("Installed apps").setItems(labels,(dialog,index)->{
 installed=list.get(index);source=null;extract.setEnabled(true);export.setEnabled(!hasSplits(installed));
 status.setText(labels[index]+(hasSplits(installed)?"\\nExtract all APKs as ZIP. Purification of split apps is not supported.":"\\nExtract original or export modified unsigned APK."));
 }).setNegativeButton("Cancel",null).show();
 }
 private static boolean hasSplits(ApplicationInfo a){return a.splitSourceDirs!=null&&a.splitSourceDirs.length>0;}
 private void saveOriginal(){
 if(installed==null)return;
 boolean split=hasSplits(installed);
 Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
 i.setType(split?"application/zip":"application/vnd.android.package-archive");
 i.putExtra(Intent.EXTRA_TITLE,installed.packageName+(split?"-apks.zip":".apk"));
 startActivityForResult(i,12);
 }
 private void extractOriginal(Uri uri,ApplicationInfo app){
 select.setEnabled(false);apps.setEnabled(false);extract.setEnabled(false);export.setEnabled(false);status.setText("Extracting...");
 worker.execute(()->{String message;
 try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
 if(out==null)throw new IOException("Cannot open destination");
 if(hasSplits(app)){
 try(java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(out)){
 zip.putNextEntry(new java.util.zip.ZipEntry("base.apk"));copyFile(app.sourceDir,zip);zip.closeEntry();
 for(int n=0;n<app.splitSourceDirs.length;n++){zip.putNextEntry(new java.util.zip.ZipEntry("split-"+n+".apk"));copyFile(app.splitSourceDirs[n],zip);zip.closeEntry();}
 }
 }else copyFile(app.sourceDir,out);
 message=hasSplits(app)?"Original APK set exported as ZIP. Requires a split APK installer.":"Original signed APK exported.";
 }catch(Exception e){message="Extraction failed: "+e.getMessage()+". Delete partial output.";}
 String result=message;runOnUiThread(()->{status.setText(result);select.setEnabled(true);apps.setEnabled(true);extract.setEnabled(true);export.setEnabled(!hasSplits(app));});
 });
 }
 private static void copyFile(String path,OutputStream out)throws IOException{
 try(InputStream in=new FileInputStream(path)){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);}
 }
 @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
