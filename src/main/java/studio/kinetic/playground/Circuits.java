package studio.kinetic.playground;

import java.util.*;
import org.teavm.jso.core.JSArrayReader;
import static studio.kinetic.playground.BenchEngine.*;

/** Nodal DC analysis with finite source resistance and a piecewise linear LED model. */
final class Circuits {
    private static final Set<String> COMPONENTS=Set.of("battery","switch","resistor","bulb","led","motor","capacitor");
    private static String root(Map<String,String> parent,String k){
        while(!k.equals(parent.get(k))){parent.put(k,parent.get(parent.get(k)));k=parent.get(k);}return k;
    }
    private record Branch(Part part,int a,int b){}
    static void advance(JSArrayReader<Part> objects,double dt){
        for(int i=0;i<objects.getLength();i++)if(objects.get(i).getType().equals("capacitor")){
            solve(objects,dt);return;
        }
    }
    static void solve(JSArrayReader<Part> objects){solve(objects,0);}
    private static void solve(JSArrayReader<Part> objects,double dt){
        List<Part> parts=new ArrayList<>(),wires=new ArrayList<>();Map<String,String> parent=new HashMap<>();
        for(int i=0;i<objects.getLength();i++){
            Part p=objects.get(i);
            if(COMPONENTS.contains(p.getType())){
                parts.add(p);for(String port:List.of("A","B")){String key=p.getId()+port;parent.put(key,key);}
            }else if(p.getType().equals("wire"))wires.add(p);
        }
        if(parts.isEmpty())return;
        for(Part w:wires){
            String a=w.getFrom()+w.getFromPort(),b=w.getTo()+w.getToPort();
            if(parent.containsKey(a)&&parent.containsKey(b))parent.put(root(parent,a),root(parent,b));
        }
        Map<String,Integer> nodes=new HashMap<>();List<Branch> branches=new ArrayList<>();
        for(Part p:parts){
            int a=nodes.computeIfAbsent(root(parent,p.getId()+"A"),k->nodes.size());
            int b=nodes.computeIfAbsent(root(parent,p.getId()+"B"),k->nodes.size());
            branches.add(new Branch(p,a,b));
        }
        int n=nodes.size();boolean[] conducting=new boolean[branches.size()];
        for(int iteration=0;iteration<16;iteration++){
            double[][] m=new double[n][n+1];double[] resistance=new double[parts.size()],voltage=new double[parts.size()];
            // A tiny leakage to reference gives disconnected components a defined potential.
            for(int i=0;i<n;i++)m[i][i]=1e-10;
            for(int i=0;i<branches.size();i++){
                Branch branch=branches.get(i);Part p=branch.part;
                resistance[i]=switch(p.getType()){
                    case "capacitor"->Math.max(dt,1e-8)/(get(p,"capacitance")*.001);
                    case "battery"->.2;case "switch"->p.isClosed()?.02:1e12;case "led"->conducting[i]?get(p,"resistance"):1e12;
                    default->get(p,"resistance");
                };
                voltage[i]=p.getType().equals("battery")?get(p,"voltage"):p.getType().equals("capacitor")?get(p,"storedVoltage"):conducting[i]?1.8:0;
                double g=1/resistance[i];int a=branch.a,b=branch.b;
                m[a][a]+=g;m[b][b]+=g;m[a][b]-=g;m[b][a]-=g;m[a][n]+=voltage[i]*g;m[b][n]-=voltage[i]*g;
            }
            eliminate(m);boolean changed=false;
            for(int i=0;i<branches.size();i++){
                Branch b=branches.get(i);double drop=m[b.a][n]-m[b.b][n];
                set(b.part,"drop",drop);set(b.part,"current",(drop-voltage[i])/resistance[i]);
                boolean forward=drop>1.800000001;
                if(b.part.getType().equals("led")&&conducting[i]!=forward){conducting[i]=forward;changed=true;}
            }
            if(!changed)break;
        }
        if(dt>0)for(Part p:parts)if(p.getType().equals("capacitor"))set(p,"storedVoltage",get(p,"drop"));
    }
    private static void eliminate(double[][] m){
        int n=m.length;
        for(int k=0;k<n;k++){
            int pivot=k;for(int i=k+1;i<n;i++)if(Math.abs(m[i][k])>Math.abs(m[pivot][k]))pivot=i;
            double[] tmp=m[k];m[k]=m[pivot];m[pivot]=tmp;
            double divisor=m[k][k];if(Math.abs(divisor)<1e-16)continue;
            for(int j=k;j<=n;j++)m[k][j]/=divisor;
            for(int i=0;i<n;i++)if(i!=k){double factor=m[i][k];if(factor!=0)for(int j=k;j<=n;j++)m[i][j]-=factor*m[k][j];}
        }
    }
}
