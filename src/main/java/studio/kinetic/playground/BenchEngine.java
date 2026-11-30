package studio.kinetic.playground;

import org.teavm.jso.*;
import org.teavm.jso.core.JSArrayReader;

/** TeaVM boundary. The editor passes only a mutable copy of the published apparatus. */
public final class BenchEngine {
    interface Part extends JSObject {
        @JSProperty String getType();
        @JSProperty String getId();
        @JSProperty String getColor();
        @JSProperty boolean isClosed();
        @JSProperty boolean isFixed();
        @JSProperty String getFrom();
        @JSProperty String getTo();
        @JSProperty String getFromPort();
        @JSProperty String getToPort();
    }
    @JSBody(params={"p","field","fallback"},script="return typeof p[field] === 'number' ? p[field] : fallback;")
    static native double number(Part p,String field,double fallback);
    @JSBody(params={"p","field","value"},script="p[field]=value;")
    static native void set(Part p,String field,double value);
    static double get(Part p,String field){return number(p,field,0);}
    record Vec(double x,double y){
        Vec plus(Vec b,double k){return new Vec(x+b.x*k,y+b.y*k);}
        Vec minus(Vec b){return new Vec(x-b.x,y-b.y);}
        double dot(Vec b){return x*b.x+y*b.y;}
        double cross(Vec b){return x*b.y-y*b.x;}
        Vec normal(){double n=Math.hypot(x,y);return n==0?new Vec(1,0):new Vec(x/n,y/n);}
        Vec perpendicular(){return new Vec(-y,x);}
        Vec rotate(double angle){return new Vec(x*Math.cos(angle)-y*Math.sin(angle),x*Math.sin(angle)+y*Math.cos(angle));}
    }
    static Vec position(Part p){return new Vec(get(p,"x"),get(p,"y"));}
    @JSFunctor interface Tick extends JSObject {void run(JSArrayReader<Part> objects,double gravity,double dt);}
    @JSFunctor interface Circuit extends JSObject {void run(JSArrayReader<Part> objects);}
    @JSFunctor interface Rays extends JSObject {JSObject run(JSArrayReader<Part> objects);}
    @JSBody(params={"tick","circuit","rays"},script="window.fulcrumEngine={step:tick,solveCircuit:circuit,trace:rays};")
    private static native void register(Tick tick,Circuit circuit,Rays rays);
    public static void install(){register((parts,g,dt)->{Circuits.advance(parts,dt);Mechanics.step(parts,g,dt);},Circuits::solve,Optics::trace);}
}
