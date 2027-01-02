package suitcheckmod;

/** Run inside the isolated client probe after loading Create. */
final class DriveCheck {
    static void run() throws Exception {
        var type=Class.forName("bellwake.DriveMotion$Phase");
        var make=type.getDeclaredConstructor();
        var sample=type.getDeclaredMethod("sample",double.class,float.class);
        make.setAccessible(true);
        sample.setAccessible(true);
        var phase=make.newInstance();
        double[][] steps={{0,32,0},{.5,32,4.8},{1,32,9.6},{1,-64,9.6},{1.5,-64,0},
            {2,-64,-9.6},{500,0,-9.6},{500.5,64,0},{501,64,9.6},{0,64,9.6},{.5,64,19.2}};
        for(double[] step:steps){
            float a=(float)sample.invoke(phase,step[0],(float)step[1]);
            if(Math.abs(Math.toDegrees(a)-step[2])>.0001)throw new AssertionError("phase "+a);
        }
        System.out.println("DRIVE PASS signed RPM, clutch stop, resume, partial frames, repeated passes, clock reset");
    }
}
