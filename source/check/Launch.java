package suitcheck;
public final class Launch extends net.neoforged.fml.loading.targets.NeoForgeServerLaunchHandler {
 public String name(){return "belltest";}
 protected void runService(String[] args, ModuleLayer layer) throws Throwable {
   String probe=Boolean.getBoolean("belltest.ocean") ? "OceanCheck" : "Check";
   Class.forName(layer.findModule("belltest").orElseThrow(),"suitcheckmod."+probe).getMethod("run").invoke(null);
 }
}
