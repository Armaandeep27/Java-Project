package studio.kinetic.simulations;

public final class SpringMass extends Experiment {
    public SpringMass() {
        super("Spring oscillator", "Waves & springs", "A mass stretches a vertical spring. Move the mass sideways to couple bouncing and swinging.", 9.8);
    }
    @Override void setup(World w) {
        World.Body anchor=w.add(450,95,9,true,1);
        w.spring(anchor,w.add(500,340,21,false,2),150,8);
    }
}
