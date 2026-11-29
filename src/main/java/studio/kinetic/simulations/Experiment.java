package studio.kinetic.simulations;

import java.util.List;
import java.util.Locale;

public abstract class Experiment {
    public final String title, group, note;
    private final double gravity;
    Experiment(String title,String group,String note,double gravity) {
        this.title=title; this.group=group; this.note=note; this.gravity=gravity;
    }
    public String id() { return getClass().getSimpleName().toLowerCase(Locale.ROOT); }
    double gravity() { return gravity; }
    abstract void setup(World w);
    void accelerate(World w, World.Body b) { b.vy+=w.gravity*32*World.DT; }
    boolean collisions() { return false; }
    public static final List<Experiment> ALL=List.of(
        new OrbitalMotion(),
        new CableBridge(),
        new DoublePendulum(),
        new CollisionChamber(),
        new WaveString(),
        new ClothMesh(),
        new BinaryStars(),
        new PendulumWave(),
        new SpringMass(),
        new CoupledSprings(),
        new GasBox(),
        new ElasticRing(),
        new DrivenString(),
        new AirResistance(),
        new TrussSpan()
    );
}
