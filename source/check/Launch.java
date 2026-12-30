package suitcheck;
public final class Launch extends net.neoforged.fml.loading.targets.NeoForgeServerLaunchHandler {
 public String name(){return "belltest";}
 protected void runService(String[] args, ModuleLayer layer) throws Throwable {
   Class.forName(layer.findModule("belltest").orElseThrow(),"suitcheckmod.Check").getMethod("run").invoke(null);
 }
}
