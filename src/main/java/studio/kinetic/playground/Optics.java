package studio.kinetic.playground;

import java.util.*;
import org.teavm.jso.*;
import org.teavm.jso.core.*;
import static studio.kinetic.playground.BenchEngine.*;

final class Optics {
    private record Face(Part part,Vec a,Vec b){}
    private record Hit(Face face,Vec point,Vec normal,double distance){}
    @JSBody(params={"color"},script="return {color:color,points:[]};")
    private static native JSObject ray(String color);
    @JSBody(params={"ray","x","y"},script="ray.points.push({x:x,y:y});")
    private static native void point(JSObject ray,double x,double y);
    private static Hit hit(Vec p,Vec d,Face f){
        Vec edge=f.b.minus(f.a),offset=f.a.minus(p);double den=d.cross(edge);if(Math.abs(den)<1e-8)return null;
        double t=offset.cross(edge)/den,u=offset.cross(d)/den;
        return t>.02 && u>=0 && u<=1?new Hit(f,p.plus(d,t),edge.perpendicular().normal(),t):null;
    }
    static JSObject trace(JSArrayReader<Part> parts){
        List<Face> surfaces=new ArrayList<>();List<Part> sources=new ArrayList<>();
        for(int i=0;i<parts.getLength();i++){
            Part p=parts.get(i);Vec c=position(p);double angle=Math.toRadians(get(p,"angle"));
            switch(p.getType()){
                case "source" -> sources.add(p);
                case "mirror","lens" -> {Vec half=new Vec(0,get(p,"length")/2).rotate(angle);surfaces.add(new Face(p,c.plus(half,-1),c.plus(half,1)));}
                case "prism" -> {
                    Vec[] v=new Vec[3];for(int j=0;j<3;j++)v[j]=c.plus(new Vec(get(p,"radius"),0).rotate(angle+j*2*Math.PI/3-Math.PI/2),1);
                    for(int j=0;j<3;j++)surfaces.add(new Face(p,v[j],v[(j+1)%3]));
                }
            }
        }
        JSArray<JSObject> rays=JSArray.create();
        for(Part source:sources){
            Vec p=position(source),d=new Vec(1,0).rotate(Math.toRadians(get(source,"angle")));
            JSObject ray=ray(source.getColor());point(ray,p.x(),p.y());Set<String> inside=new HashSet<>();
            for(int bounce=0;bounce<16;bounce++){
                Hit nearest=null;
                for(Face f:surfaces){Hit h=hit(p,d,f);if(h!=null&&(nearest==null||h.distance<nearest.distance))nearest=h;}
                if(nearest==null){Vec end=p.plus(d,1600);point(ray,end.x(),end.y());break;}
                Vec h=nearest.point,n=nearest.normal;Part o=nearest.face.part;point(ray,h.x(),h.y());
                if(d.dot(n)>0)n=new Vec(-n.x(),-n.y());
                Vec reflected=d.plus(n,-2*d.dot(n));
                switch(o.getType()){
                    case "mirror" -> d=reflected;
                    case "lens" -> {
                        Vec axis=new Vec(-n.x(),-n.y()),t=axis.perpendicular();
                        double slope=d.dot(t)/Math.max(.001,d.dot(axis))-h.minus(position(o)).dot(t)/get(o,"focal");
                        d=axis.plus(t,slope).normal();
                    }
                    default -> {
                        boolean exiting=inside.contains(o.getId());double index=get(o,"index"),eta=exiting?index:1/index;
                        double cos=-n.dot(d),k=1-eta*eta*(1-cos*cos);
                        if(k<0)d=reflected;
                        else{d=new Vec(0,0).plus(d,eta).plus(n,eta*cos-Math.sqrt(k)).normal();if(exiting)inside.remove(o.getId());else inside.add(o.getId());}
                    }
                }
                p=h.plus(d,.03);
            }
            rays.push(ray);
        }
        return rays;
    }
}
