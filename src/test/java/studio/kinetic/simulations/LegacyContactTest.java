package studio.kinetic.simulations;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LegacyContactTest {
    @Test void overlappingPendulumBobsSeparateWhilePivotsStayFixed(){
        World world=new World();
        world.reset(new PendulumWave());
        World.Body pivot=world.bodies.get(0), first=world.bodies.get(1), second=world.bodies.get(3);
        World.Body secondPivot=world.bodies.get(2);
        world.move(secondPivot,pivot.x+2,pivot.y);
        world.move(second,first.x+2,first.y);
        world.resizePendulum(3,world.pendulum(1).length());
        assertTrue(Math.hypot(first.x-second.x,first.y-second.y)<first.r+second.r);
        double px=pivot.x,py=pivot.y;
        world.tick();
        assertTrue(Math.hypot(first.x-second.x,first.y-second.y)>=first.r+second.r-0.001);
        assertEquals(px,pivot.x);
        assertEquals(py,pivot.y);
    }
}
