import cn.jstxjf_.rte.render.FreeConsistClient;

public class FreeConsistClientTest {
    private static String car(long uid, boolean rev, int x, int y, int bogie) {
        return "{\"uid\":"+uid+",\"rev\":"+rev+",\"s\":1,\"i\":0,\"p\":true,\"xyz\":["+x+",0,0,"+y+",0,0],\"bg\":["+bogie+",0,0,"+(bogie+1)+",0,0]}";
    }
    private static String consist(long id, String... cars) {
        return "{\"id\":"+id+",\"speed\":0,\"cars\":["+String.join(",",cars)+"]}";
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void point(long id,int slot,int front,int rear) {
        double[] p=FreeConsistClient.carPoints(id,slot);
        check(p!=null && Math.abs(p[0]-front)<.01 && Math.abs(p[3]-rear)<.01,"car endpoints stay with physical car: "+id+":"+slot);
    }
    private static void bogie(long id,int slot,int x) {
        double[] p=FreeConsistClient.bogiePoints(id,slot);
        check(p!=null && Math.abs(p[0]-x)<.01,"bogies stay with physical car: "+id+":"+slot);
    }
    public static void main(String[] args) {
        String a=car(1,false,100,90,95), b=car(2,false,110,120,115);
        FreeConsistClient.update("overworld","["+consist(10,a)+","+consist(20,b)+"]");
        String flipped=car(2,true,120,110,115);
        FreeConsistClient.update("overworld","["+consist(10,flipped,a)+"]");
        point(10,0,120,110); point(10,1,100,90);
        bogie(10,0,115); bogie(10,1,95);
        check(FreeConsistClient.view(20)==null && FreeConsistClient.carPoints(20,0)==null,"removed consist cleared immediately");
        FreeConsistClient.update("overworld","["+consist(10,flipped)+","+consist(30,a)+"]");
        point(10,0,120,110); point(30,0,100,90); bogie(30,0,95);
        FreeConsistClient.update("overworld","["+consist(10,car(3,false,200,190,195))+"]");
        point(10,0,200,190); bogie(10,0,195);
        FreeConsistClient.update("nether","["+consist(10,car(3,false,10,0,5))+"]");
        point(10,0,10,0);
        check(FreeConsistClient.cars("overworld").isEmpty(),"dimension changes discard history");
        FreeConsistClient.update("nether","[]");
        check(FreeConsistClient.views().isEmpty() && FreeConsistClient.cars("nether").isEmpty()
            && FreeConsistClient.bogiePoints(10,0)==null,"empty server snapshot removes last train");
        System.out.println("FreeConsistClientTest passed");
    }
}
