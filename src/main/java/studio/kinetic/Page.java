package studio.kinetic;

import studio.kinetic.simulations.*;
import java.util.List;

final class Page {
    static final String NAME="Fulcrum";
    static final String MARK="""
        <svg xmlns='http://www.w3.org/2000/svg' width='34' height='34' viewBox='0 0 32 32' aria-hidden='true'><rect width='32' height='32' rx='7' fill='#173c39'/><path d='M9 7v17h14M11 8l9 10' fill='none' stroke='#f4eedb' stroke-width='2'/><circle cx='21' cy='19' r='4' fill='#f1a574'/></svg>""";
    static final String STYLE="""
        :root{color-scheme:light;--ink:#172f31;--muted:#506566;--line:#c5ceca;--paper:#f7f8f3;--orange:#ad411a;font:16px/1.45 'Segoe UI',Arial,sans-serif;color:var(--ink);background:var(--paper)}
        *{box-sizing:border-box}body{margin:0}button,input,select{font:inherit}button,select{cursor:pointer}:focus-visible{outline:3px solid #25829b;outline-offset:3px}
        header{border-bottom:1px solid var(--line)}.mast,main{max-width:1530px;margin:auto}.mast{padding:12px clamp(16px,3.3vw,54px);display:flex;align-items:center;gap:10px}
        .brand{display:inline-flex;align-items:center;gap:8px;font:600 1.75rem/1 Georgia,serif;letter-spacing:-.045em;color:var(--ink);text-decoration:none}.brand em{font-weight:400}.mast small{margin-left:auto;color:var(--muted)}
        main{display:grid;grid-template-columns:180px minmax(0,1fr);gap:clamp(22px,3vw,46px);padding:27px clamp(16px,3.3vw,54px) 36px}nav{border-right:1px solid var(--line);padding-right:12px}
        nav h2,summary{font-size:1.08rem;font-weight:700;margin:0}nav h3,.eyebrow,legend,.readout,.stagehead,figcaption{font:normal .78rem/1.45 Consolas,monospace;letter-spacing:normal}
        nav h3{color:var(--muted);margin:17px 0 4px;text-transform:none}nav a{display:block;padding:4px 8px;color:var(--ink);border-left:2px solid transparent;text-decoration:none;font-size:.9rem}
        nav a:hover{background:#e6ece6}nav a[aria-current]{color:#923d1e;border-color:var(--orange);background:#f2e7dd;font-weight:650}
        .mobile{display:none}.eyebrow{margin:0;color:var(--orange);text-transform:none}h1{font:normal clamp(2.6rem,4.8vw,4.7rem)/1.04 Georgia,serif;letter-spacing:-.065em;margin:4px 0 7px}
        .note{margin:0 0 18px;color:var(--muted);max-width:74ch}.bench{display:grid;grid-template-columns:minmax(0,1fr) 188px;gap:20px}figure{margin:0;background:#163033;color:#edf1df}
        .stagehead,figcaption{padding:9px 14px;display:flex;justify-content:space-between;gap:8px;align-items:center}.stagehead{border-bottom:1px solid #3c5556;color:#c1d1c6}.state{color:#ffac7b}
        canvas{width:100%;height:auto;display:block;touch-action:none;cursor:grab}canvas:active{cursor:grabbing}figcaption{border-top:1px solid #3c5556;color:#c1d1c6}
        .transport{display:flex;gap:7px;margin:11px 0;align-items:center;flex-wrap:wrap}button,select,input[type=number]{border:1px solid #aebcb7;border-radius:3px;background:#fff;color:var(--ink);padding:5px 8px}
        button:hover{background:#e4ebe4}button:disabled{opacity:.4;cursor:default}#play{background:var(--ink);color:white;min-width:73px}.speed{margin-left:auto}
        fieldset{padding:10px 0 16px;margin:0 0 14px;border:0;border-top:1px solid var(--ink);min-width:0}legend{padding:0 7px 0 0;text-transform:none;font-weight:bold}
        label{display:block;margin:5px 0;font-size:.88rem;color:var(--muted)}aside select,aside input[type=number]{width:100%}.pair{display:grid;grid-template-columns:1fr 1fr;gap:8px}.check{display:flex;align-items:center;gap:6px;color:var(--ink)}input{accent-color:#a64422}
        .readout{color:var(--muted);margin:8px 0 0;font-variant-numeric:tabular-nums}.hint{color:var(--muted);font-size:.84rem;margin:6px 0}.scale{width:100%}
        @media(max-width:1100px){.bench{grid-template-columns:1fr}aside{display:grid;grid-template-columns:1fr 1fr;gap:24px}main{grid-template-columns:156px minmax(0,1fr)}}
        @media(max-width:720px){main{display:block;padding-top:12px}.wide{display:none}.mobile{display:block}.library{columns:2}.library section{break-inside:avoid}nav{border:0;padding:0 0 12px;margin-bottom:13px;border-bottom:1px solid var(--line)}summary{cursor:pointer}aside{gap:12px}.mast small{font-size:.75rem}}
        @media(max-width:480px){figcaption{font-size:.73rem}.speed{margin-left:0}.mast small{display:none}}
        """;
    static String render(Experiment scene) {
        StringBuilder nav=new StringBuilder();
        for(String group:List.of("Astronomy","Mechanics","Waves & springs","Structures")) {
            nav.append("<section><h3>").append(group).append("</h3>");
            for(Experiment e:Experiment.ALL) if(e.group.equals(group)) nav.append("<a href='/experiment/").append(e.id())
                .append("' ").append(scene==e?"aria-current='page'":"").append(">").append(e.title).append("</a>");
            nav.append("</section>");
        }
        World w=new World(); w.reset(scene); StringBuilder objects=new StringBuilder();
        for(int i=0;i<w.bodies.size();i++) objects.append("<option>").append(name(scene,w.bodies.get(i),i)).append("</option>");
        return "<!doctype html><html lang=en><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>"+scene.title
            +" · "+NAME+"</title><link rel=icon href='/mark.svg' type='image/svg+xml'><style>"+STYLE+"</style><script src='/motion.js' defer></script></head><body><header><div class=mast>"
            +"<a class=brand href='/' aria-label='"+NAME+" home'>"+MARK+"<span>Fulcrum</span></a><small>Physics fieldbook</small></div></header><main><nav aria-label='Experiments'>"
            +"<a href='/experiments'>‹ All experiments</a><div class=wide><h2>Experiments</h2>"+nav+"</div><details class=mobile><summary>Browse experiments</summary><div class=library>"+nav+"</div></details></nav>"
            +"<article><p class=eyebrow>"+scene.group+"</p><h1>"+scene.title+"</h1><p class=note>"+scene.note+"</p><div class=bench><section>"
            +"<figure><div class=stagehead><span id=clock>t = 0.00 s</span><span id=state class=state>Running</span></div>"
            +"<canvas id=stage data-scene='"+Experiment.ALL.indexOf(scene)+"' width=900 height=560 aria-label='"+scene.title+" interactive physics canvas'>Use the position controls to move an object.</canvas>"
            +"<figcaption><span>Drag a body to reposition it</span><span>"+w.bodies.size()+" bodies</span></figcaption></figure>"
            +"<div class=transport><button id=play>Pause</button><button id=step disabled>Step</button><button id=reset>Reset</button><label class=speed>Speed <select id=speed>"
            +"<option>0.25×</option><option>0.5×</option><option selected>1×</option><option>2×</option></select></label></div></section>"
            +"<aside><fieldset><legend>Environment</legend><label for=g>"+(scene.group.equals("Astronomy")?"Attraction scale (9.8 = nominal)":"Gravity (m/s²)")+"</label><input id=g type=number min=-20 max=20 step=.1 value='"+w.gravity+"'>"
            +"<input class=scale id=gravityRange aria-label='Adjust gravity' type=range min=-20 max=20 step=.1 value='"+w.gravity+"'>"
            +"<label class=check><input id=grid type=checkbox checked> Show grid</label><label class=check><input id=trails type=checkbox "+(scene.group.equals("Astronomy") || scene instanceof DoublePendulum?"checked":"")+"> Motion trails</label></fieldset>"
            +mechanics(w,scene)
            +"<fieldset><legend>Selected object</legend><label for=body>Object</label><select id=body>"+objects+"</select>"
            +(scene instanceof PendulumWave?slider("length","String length","20","400","1")+"<p class=hint>Estimated tension: <output id=tension></output></p>":"")+"<div class=pair>"
            +"<label>X (px)<input id=x type=number min=0 max=900 step=any></label><label>Y (px)<input id=y type=number min=0 max=560 step=any></label></div>"
            +"<p class=hint>Drag to move, or edit a coordinate and press Enter.</p><label for=mass>Mass · <output id=massValue for=mass>1×</output></label>"
            +"<input class=scale id=mass type=range min=.25 max=4 step=.25 value=1 aria-describedby=massHint><p class=hint id=massHint></p></fieldset>"
            +"</aside></div></article></main></body></html>";
    }
    private static String slider(String id,String label,String min,String max,String step) {
        return "<label for='"+id+"'>"+label+" · <output id='"+id+"Value'></output></label>"
            +"<input class=scale type=range id='"+id+"' min='"+min+"' max='"+max+"' step='"+step+"'>";
    }

    private static String mechanics(World w,Experiment scene) {
        String controls="";
        if(w.hasSprings()) controls+=slider("stiffness","Spring stiffness","0.25","3","0.05");
        if(scene instanceof WaveString || scene instanceof DrivenString)
            controls+=slider("pretension","String pretension","0.25","2","0.05");
        if(scene instanceof DrivenString) controls+=slider("frequency","Drive frequency (Hz)","0.2","2","0.05");
        if(scene instanceof AirResistance) controls+=slider("drag","Air density","0","3","0.1");
        if(scene instanceof GasBox || scene instanceof CollisionChamber)
            controls+=slider("restitution","Collision elasticity","0","1","0.01");
        if(scene instanceof CableBridge || scene instanceof TrussSpan)
            controls+=slider("load","Center load (× mass)","1","16","0.5");
        if(scene instanceof ClothMesh) controls+=slider("wind","Crosswind (m/s²)","-12","12","0.5");
        return controls.isEmpty()?"":"<fieldset><legend>Apparatus</legend>"+controls+"</fieldset>";
    }

    static String name(Experiment e,World.Body b,int i) {
        if(e instanceof OrbitalMotion) return i==0?"Star":"Satellite "+i;
        if(e instanceof BinaryStars) return i==0?"Primary star":"Companion star";
        if(e instanceof AirResistance) return new String[]{"No drag","Light drag","Heavy drag"}[i];
        if(e instanceof PendulumWave) return (b.pin?"Pivot ":"Bob ")+(i/2+1);
        if(e instanceof GasBox) return "Particle "+(i+1);
        return (b.pin?"Anchor ":"Body ")+(i+1);
    }
}
