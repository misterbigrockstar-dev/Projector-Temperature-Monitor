package pro.cybernetic.projectortemperaturemonitor;
public final class UpdateIndicatorTest {
 private static int n;
 private static void check(boolean ok){if(!ok)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  check(!UpdateIndicator.available(0,24));
  check(!UpdateIndicator.available(-1,24));
  check(!UpdateIndicator.available(23,0));
  check(!UpdateIndicator.available(23,22));
  check(!UpdateIndicator.available(23,23));
  check(UpdateIndicator.available(23,24));
  check(!UpdateIndicator.available(24,24));
  check(UpdateIndicator.available(24,25));
  check(UpdateIndicator.bright(0));
  check(UpdateIndicator.bright(999));
  check(!UpdateIndicator.bright(1000));
  check(!UpdateIndicator.bright(1999));
  check(UpdateIndicator.bright(2000));
  check(!UpdateIndicator.bright(-1));
  System.out.println(n+" update indicator assertions passed");
 }
}
