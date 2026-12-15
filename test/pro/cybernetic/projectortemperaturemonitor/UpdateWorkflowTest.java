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
  System.out.println("Update workflow: "+n+" assertions passed");
 }
}
