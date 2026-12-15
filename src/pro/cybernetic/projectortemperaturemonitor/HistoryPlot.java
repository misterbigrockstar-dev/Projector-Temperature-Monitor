package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class HistoryPlot {
 static final long GAP=150000L;
 static final class Point {
  final long time; final double value;
  Point(long t,double v){time=t;value=v;}
 }
 // Keep chronological first, min, max and last in each pixel bucket.
 // Null values and missing intervals delimit independent segments.
 static List<List<Point>> reduce(List<Point> input,long start,long end,int pixels){
  List<List<Point>> result=new ArrayList<>();
  if(end<=start||pixels<=0)return result;
  List<Point> segment=new ArrayList<>(),bucket=new ArrayList<>();
  long last=Long.MIN_VALUE;int previous=-1;
  for(Point p:input){
   if(p==null||(Double.isNaN(p.value)||Double.isInfinite(p.value))||p.time<start||p.time>end){
    flush(segment,bucket);if(!segment.isEmpty())result.add(segment);
    segment=new ArrayList<>();last=Long.MIN_VALUE;previous=-1;continue;
   }
   if(last!=Long.MIN_VALUE&&(p.time-last>GAP||p.time<last)){
    flush(segment,bucket);if(!segment.isEmpty())result.add(segment);
    segment=new ArrayList<>();previous=-1;
   }
   int x=Math.min(pixels-1,(int)((p.time-start)/(double)(end-start)*pixels));
   if(x!=previous)flush(segment,bucket);
   bucket.add(p);previous=x;last=p.time;
  }
  flush(segment,bucket);if(!segment.isEmpty())result.add(segment);
  return result;
 }
 private static void flush(List<Point> out,List<Point> bucket){
  if(bucket.isEmpty())return;
  int min=0,max=0,last=bucket.size()-1;
  for(int i=1;i<=last;i++){
   if(bucket.get(i).value<bucket.get(min).value)min=i;
   if(bucket.get(i).value>bucket.get(max).value)max=i;
  }
  int[] indices={0,min,max,last};Arrays.sort(indices);int previous=-1;
  for(int i:indices)if(i!=previous){out.add(bucket.get(i));previous=i;}
  bucket.clear();
 }
}
