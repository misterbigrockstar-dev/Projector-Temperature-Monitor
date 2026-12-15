package pro.cybernetic.projectortemperaturemonitor;
public class UpdateWorkflowTest{
 private static int n;
 private static void ok(boolean b){n++;if(!b)throw new AssertionError("Update workflow "+n);}
 public static void main(String[] args){
  UpdateWorkflow g=new UpdateWorkflow();ok(!g.busy());ok(g.begin());ok(g.busy());ok(!g.begin());g.end();ok(!g.busy());ok(g.begin());g.end();
  String p=UpdateWorkflow.JMGO_INSTALLER;
  ok(UpdateWorkflow.legacy(23,p,true,false,true));ok(!UpdateWorkflow.legacy(24,p,true,false,true));ok(!UpdateWorkflow.legacy(23,p,false,false,true));ok(!UpdateWorkflow.legacy(23,p,true,true,true));ok(!UpdateWorkflow.legacy(23,p,true,false,false));ok(!UpdateWorkflow.legacy(23,"other",true,false,true));
  ok(UpdateWorkflow.percent(0,100)==0);ok(UpdateWorkflow.percent(50,100)==50);ok(UpdateWorkflow.percent(101,100)==100);ok(UpdateWorkflow.percent(1,0)==-1);ok(UpdateWorkflow.percent(-1,100)==-1);
  ok(UpdateWorkflow.adbState(0)==0);ok(UpdateWorkflow.adbState(1)==1);ok(UpdateWorkflow.adbState(-1)==-1);ok(UpdateWorkflow.adbState(2)==-1);
  long now=1800000000000L;
  ok(!UpdateWorkflow.autoDue(false,false,0,0,now));
  ok(UpdateWorkflow.autoDue(true,false,0,0,now));
  ok(!UpdateWorkflow.autoDue(true,false,0,now-899999,now));
  ok(UpdateWorkflow.autoDue(true,false,0,now-900000,now));
  ok(!UpdateWorkflow.autoDue(true,true,now-86399999,0,now));
  ok(UpdateWorkflow.autoDue(true,true,now-86400000,0,now));
  ok(UpdateWorkflow.autoDue(true,true,now+1,now+1,now));
  ok(UpdateWorkflow.autoDue(true,true,0,0,now));
  ok(UpdateWorkflow.remind(29,30,0));
  ok(!UpdateWorkflow.remind(29,30,30));
  ok(UpdateWorkflow.remind(29,31,30));
  ok(!UpdateWorkflow.remind(30,30,0));
  ok(!UpdateWorkflow.remind(31,30,0));
  ok(!UpdateWorkflow.remind(0,30,0));
  ok(UpdateWorkflow.remind(29,30,31));
  ok(UpdateWorkflow.launchDue(0,now));
  ok(!UpdateWorkflow.launchDue(now-899999,now));
  ok(UpdateWorkflow.launchDue(now-900000,now));
  ok(UpdateWorkflow.launchDue(now+1,now));
  ok(UpdateWorkflow.cachedFresh(now-86399999,now));
  ok(!UpdateWorkflow.cachedFresh(now-86400000,now));
  ok(!UpdateWorkflow.cachedFresh(0,now));
  ok(!UpdateWorkflow.cachedFresh(now+1,now));
  System.out.println("Update workflow: "+n+" assertions passed");
 }
}
