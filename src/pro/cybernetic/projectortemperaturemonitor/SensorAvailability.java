package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
import java.util.*;

/** Reasons are evidence-based: an inaccessible path is not proof of absent hardware. */
final class SensorAvailability {
 enum Status { AVAILABLE, NOT_EXPOSED, ACCESS_DENIED, UNAVAILABLE, INVALID, DISABLED, FAULT, CACHED, NOT_SAMPLED }
 static Status failure(File path,Throwable failure){
  if(failure instanceof SecurityException)return Status.ACCESS_DENIED;
  if(failure instanceof FileNotFoundException){
   try{
    File parent=path.getParentFile();
    String[] entries=parent==null?null:parent.list();
    if(entries!=null&&!Arrays.asList(entries).contains(path.getName()))return Status.NOT_EXPOSED;
   }catch(SecurityException denied){return Status.ACCESS_DENIED;}
  }
  return Status.UNAVAILABLE;
 }
 static Status parsed(String raw,Double value,Status failure){
  if(value!=null)return Status.AVAILABLE;
  if(raw!=null)return Status.INVALID;
  return failure==null?Status.NOT_SAMPLED:failure;
 }
 static Map<String,Status> jmgo(String[] raw,Status[] read){
  Map<String,Status> out=new LinkedHashMap<>();
  out.put("CPU",parsed(raw[0],JmgoX3.cpu(raw[0]),read[0]));
  out.put("T1",parsed(raw[1],JmgoX3.temp(raw[1]),read[1]));
  out.put("T2",parsed(raw[2],JmgoX3.temp(raw[2]),read[2]));
  return out;
 }
}
