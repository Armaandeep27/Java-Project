package studio.kinetic;

import studio.kinetic.simulations.*;
import java.util.*;

final class Catalog {
    private static final String STYLE="""
        .shell{max-width:1320px;margin:auto;padding:0 clamp(18px,5vw,74px) 64px}.mast{max-width:1320px;padding-inline:clamp(18px,5vw,74px)}
        .links{margin-left:auto;display:flex;align-items:center;gap:16px;flex-wrap:wrap}.links a,.back{color:var(--ink);text-underline-offset:4px}
        .intro{padding:40px 0 22px;border-bottom:1px solid var(--line);display:flex;align-items:end;justify-content:space-between;gap:16px}
        .intro h1{font-size:clamp(2.75rem,6vw,5.8rem)}.intro p{color:var(--muted);margin:0}.filters{display:flex;gap:8px;flex-wrap:wrap;padding:18px 0 24px}
        .filters a{border:1px solid var(--line);border-radius:30px;padding:6px 13px;font-size:.85rem;text-decoration:none;color:var(--ink)}.filters a[aria-current]{background:var(--ink);color:white}
        .tiles{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:24px 18px}.tile{color:var(--ink);text-decoration:none;display:block;background:#fff;border:1px solid var(--line);border-radius:7px;overflow:hidden}
        .tile:hover,.tile:focus-visible{border-color:#687f6e;box-shadow:0 4px 14px #173c3914}.tile svg{display:block;width:100%;height:155px;background:#dce8df}.tile[data-group=Astronomy] svg{background:#d5dfe6}.tile[data-group=Mechanics] svg{background:#efe4d1}
        .tile{background:transparent;border:0;border-bottom:1px solid var(--line);border-radius:0}.tile:hover,.tile:focus-visible{box-shadow:none}.tile:hover h2{text-decoration:underline;text-underline-offset:4px}
        .tile .caption{padding:12px 0 16px}.tile small{font:.76rem Consolas,monospace;text-transform:none;color:var(--muted)}.tile h2{margin:4px 0 0;font:normal 1.5rem Georgia,serif}
        @media(max-width:800px){.tiles{grid-template-columns:repeat(2,minmax(0,1fr))}.intro{display:block}.links{gap:8px}}
        @media(max-width:510px){.tiles{grid-template-columns:1fr}.mast{flex-wrap:wrap}.links{font-size:.85rem}.intro{padding-top:24px}}
        """;
    static String escape(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("'","&#39;").replace("\"","&quot;"); }
    static String shell(String title,String body) {
        return "<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content='width=device-width, initial-scale=1'><title>"+title+" · Fulcrum</title><link rel=icon href='/mark.svg'><style>"+Page.STYLE+STYLE
            +"</style><header><div class=mast><a class=brand href='/'>"+Page.MARK+"<span>Fulcrum</span></a><small>Physics fieldbook</small></div></header><div class=shell>"+body+"</div></html>";
    }
    static final List<String> GROUPS=List.of("All","Astronomy","Mechanics","Waves & springs","Structures");
    private static final Map<String,String> ART=new HashMap<>();
    static {
        for(Experiment e:Experiment.ALL) ART.put(e.id(),art(e));
    }
    private static String art(Experiment e) {
        World w=new World(); w.reset(e);
        if(e instanceof WaveString || e instanceof DrivenString || e instanceof GasBox) for(int t=0;t<75;t++) w.tick();
        StringBuilder s=new StringBuilder("<svg viewBox='0 0 900 560' aria-hidden='true'><g fill='none' stroke='#54796f' stroke-width='3'>");
        if(e instanceof OrbitalMotion) for(int r:new int[]{90,158,226}) s.append("<circle cx='450' cy='280' r='").append(r).append("'/>");
        if(e instanceof BinaryStars) s.append("<circle cx='450' cy='280' r='130' stroke-dasharray='8 10'/>");
        for(World.Link l:w.visibleLinks()) s.append("<path d='M").append((int)l.a().x).append(' ').append((int)l.a().y).append(" L").append((int)l.b().x).append(' ').append((int)l.b().y).append("'/>");
        if(e instanceof AirResistance) for(int i=0;i<3;i++) {
            World.Body b=w.bodies.get(i); b.y=350-i*68;
            s.append("<path stroke-dasharray='10 9' d='M").append((int)b.x).append(" 70 V").append((int)b.y).append("'/>");
        }
        for(World.Body b:w.bodies) s.append("<circle fill='").append(b.color==2?"#c87245":b.color==1?"#698e90":"#22483e").append("' cx='").append((int)b.x)
            .append("' cy='").append((int)b.y).append("' r='").append(Math.max(6,(int)b.r+2)).append("'/>");
        return s.append("</g></svg>").toString();
    }
    static String tile(Experiment e) {
        return "<a class=tile data-group='"+escape(e.group)+"' href='/experiment/"+e.id()+"'>"+ART.get(e.id())+"<div class=caption><h2>"+e.title+"</h2><small>"+escape(e.group)+"</small></div></a>";
    }
    static String dashboard(int group) {
        StringBuilder s=new StringBuilder("<div class=intro><div><h1>Experiment library</h1></div><p>Choose an apparatus to explore</p></div><div class=filters>");
        for(int i=0;i<GROUPS.size();i++) s.append("<a href='/experiments?group=").append(i).append("' ").append(i==group?"aria-current='page'":"").append(">").append(escape(GROUPS.get(i))).append("</a>");
        s.append("</div><div class=tiles>"); for(Experiment e:Experiment.ALL) if(group==0 || e.group.equals(GROUPS.get(group))) s.append(tile(e));
        return s.append("</div>").toString();
    }
}
