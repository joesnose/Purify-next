package com.android.purify;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
/** Based on echo-devim's original GPLv3 Purify proof of concept. */
public final class Purify {
 private static final String[] DOMAINS={"googleads.g.doubleclick.net","mobileads.google.com"};
 public static int process(InputStream input,OutputStream output)throws IOException{
 int changes=0, entries=0;long total=0;boolean dex=false;Set<String> names=new HashSet<>();byte[] buf=new byte[8192];
 try(ZipInputStream in=new ZipInputStream(input);ZipOutputStream out=new ZipOutputStream(output)){
 ZipEntry e;while((e=in.getNextEntry())!=null){
 String name=e.getName();if(++entries>10000||!names.add(name)||name.startsWith("/")||name.contains("../")||name.contains("\\"))throw new IOException("Unsafe archive");
 String upper=name.toUpperCase(Locale.ROOT);
 boolean signature=upper.startsWith("META-INF/")&&(upper.endsWith(".RSA")||upper.endsWith(".DSA")||upper.endsWith(".EC")||upper.endsWith(".SF")||upper.equals("META-INF/MANIFEST.MF")||upper.startsWith("META-INF/SIG-"));
 if(!signature)out.putNextEntry(new ZipEntry(name));
 boolean isDex=name.matches("classes(?:[2-9]|[1-9][0-9]+)?\\.dex");
 ByteArrayOutputStream bytes=isDex?new ByteArrayOutputStream():null;
 int n;while((n=in.read(buf))!=-1){total+=n;if(total>1073741824L)throw new IOException("Archive too large");if(signature)continue;if(isDex){if(bytes.size()+n>67108864)throw new IOException("DEX too large");bytes.write(buf,0,n);}else out.write(buf,0,n);}
 if(isDex){dex=true;byte[] d=bytes.toByteArray();int count=replace(d);if(count>0)refresh(d);changes+=count;out.write(d);}
 if(!signature)out.closeEntry();in.closeEntry();
 }if(!dex)throw new IOException("No DEX found");
 }return changes;
 }
 static int replace(byte[] d){int count=0;for(String host:DOMAINS){byte[] h=host.getBytes(StandardCharsets.US_ASCII);for(int i=0;i<=d.length-h.length;i++){int j=0;while(j<h.length&&d[i+j]==h[j])j++;if(j==h.length){Arrays.fill(d,i,i+h.length,(byte)'a');count++;i+=h.length-1;}}}return count;}
 static void refresh(byte[] d)throws IOException{if(d.length<112||d[0]!='d'||d[1]!='e'||d[2]!='x'||d[3]!=10)throw new IOException("Invalid DEX");try{MessageDigest md=MessageDigest.getInstance("SHA-1");md.update(d,32,d.length-32);System.arraycopy(md.digest(),0,d,12,20);Adler32 a=new Adler32();a.update(d,12,d.length-12);for(int i=0;i<4;i++)d[8+i]=(byte)(a.getValue()>>>(8*i));}catch(NoSuchAlgorithmException e){throw new IOException(e);}}
}
