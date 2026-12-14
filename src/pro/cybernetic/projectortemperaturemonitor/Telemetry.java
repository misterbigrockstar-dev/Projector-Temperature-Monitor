package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
final class Telemetry {
 private final ProjectorProfile profile=DeviceProfile.current();
 private long retryRootAfter=0;
 private static String read(InputStream in)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[512];int n;
  while((n=in.read(b))!=-1){if(out.size()+n>4096)throw new IOException("Oversized data");out.write(b,0,n);}
  return out.toString("UTF-8").trim();
 }
 SensorSnapshot sample(boolean allowRoot){
  String[] paths=profile.paths(),values=new String[paths.length];
  for(int i=0;i<paths.length;i++){try(InputStream in=new FileInputStream(paths[i])){values[i]=read(in);}catch(IOException|SecurityException ignored){}}
  long now=android.os.SystemClock.elapsedRealtime();
  if(allowRoot&&profile instanceof JmgoX3&&now>=retryRootAfter){
   StringBuilder command=new StringBuilder();
   for(int i=0;i<paths.length;i++)if(values[i]==null){command.append("echo PTM_BEGIN_").append(i).append("; cat ").append(paths[i]).append(" 2>/dev/null; echo PTM_END_").append(i).append("; ");}
   if(command.length()>0){
    Process p=null;
    try{
     p=new ProcessBuilder("su","-c",command.toString()).redirectErrorStream(true).start();
     long deadline=now+1800;boolean finished=false;
     while(android.os.SystemClock.elapsedRealtime()<deadline){try{p.exitValue();finished=true;break;}catch(IllegalThreadStateException e){Thread.sleep(40);}}
     if(finished){String data=read(p.getInputStream());boolean got=false;
      for(int i=0;i<paths.length;i++)if(values[i]==null){
       String begin="PTM_BEGIN_"+i+"\n",end="\nPTM_END_"+i;
       int start=data.indexOf(begin);if(start<0)continue;start+=begin.length();
       int stop=data.indexOf(end,start);if(stop>=start){String v=data.substring(start,stop).trim();if(!v.isEmpty()){values[i]=v;got=true;}}
      }
      if(!got)retryRootAfter=now+60000;
     }else retryRootAfter=now+60000;
    }catch(Exception ignored){retryRootAfter=now+60000;}finally{if(p!=null)p.destroy();}
   }
  }
  return SensorSnapshot.from(profile,values);
 }
}
