import {api,esc,icon,main,$,$$,params,recordId,notice,modal,action,empty,protect} from './ui.js';
import {draw,handles,make,starter,labels,title} from './bench.js';
import {W,H,step,solveCircuit,electric,polygon,terminal} from './engine.js';
const schema=await fetch('/assets/apparatus.json').then(r=>r.json());
const clamp=(n,a,b)=>Math.min(b,Math.max(a,n));
const clone=structuredClone;
const adjustable=new Set(['mass','countermass','friction','voltage','resistance','focal','index','stiffness','length','angle']);
const opts=(list,value)=>list.map(([id,label])=>'<option value="'+esc(id)+'" '+(id===value?'selected':'')+'>'+esc(label)+'</option>').join('');
const groups=[...new Set(Object.values(schema.types).map(t=>t.group))];
function transport(){return '<div class="transport"><button data-play type="button">Play</button><button data-reset type="button">Reset</button><label>Speed <select data-speed><option>0.25</option><option>0.5</option><option selected>1</option><option>2</option></select> ×</label><output data-time>0.00 s</output></div>'}
function runner(host,source,selection){
  const canvas=$('canvas',host);let live=null,playing=false,last=0,carry=0,time=0,frame,dirty=true;
  function paint(){if(!canvas.isConnected)return;const scene=live||source();draw(canvas,scene,selection?.(),!!live);dirty=false}
  function update(){if(!canvas.isConnected)return;frame=requestAnimationFrame(update);const now=performance.now();
    if(playing){carry+=Math.min(.08,(now-last)/1000)*Number($('[data-speed]',host).value);
      while(carry>=1/120){step(live,1/120);time+=1/120;carry-=1/120}
      $('[data-time]',host).textContent=time.toFixed(2)+' s';dirty=true;
    }last=now;if(dirty)paint();
  }
  function reset(){live=null;playing=false;time=carry=0;$('[data-play]',host).textContent='Play';$('[data-time]',host).textContent='0.00 s';dirty=true}
  $('[data-play]',host).onclick=()=>{if(!live){live=clone(source());solveCircuit(live.objects)}playing=!playing;last=performance.now();$('[data-play]',host).textContent=playing?'Pause':'Play';dirty=true};
  $('[data-reset]',host).onclick=reset;
  const resize=new ResizeObserver(()=>{dirty=true});resize.observe(canvas);update();
  return {reset,paint:()=>{dirty=true},live:()=>live,stop(){cancelAnimationFrame(frame);resize.disconnect()}};
}
function position(canvas,e){const r=canvas.getBoundingClientRect();return {x:clamp((e.clientX-r.left)*W/r.width,0,W),y:clamp((e.clientY-r.top)*H/r.height,0,H)}}
function distance(p,a,b){const dx=b.x-a.x,dy=b.y-a.y,t=clamp(((p.x-a.x)*dx+(p.y-a.y)*dy)/(dx*dx+dy*dy||1),0,1);return Math.hypot(p.x-a.x-t*dx,p.y-a.y-t*dy)}
function hit(scene,p){
  return [...scene.objects].sort((a,b)=>b.layer-a.layer||scene.objects.indexOf(b)-scene.objects.indexOf(a)).find(o=>{
    const dx=p.x-o.x,dy=p.y-o.y,a=(o.angle||0)*Math.PI/180,x=dx*Math.cos(a)+dy*Math.sin(a),y=-dx*Math.sin(a)+dy*Math.cos(a);
    if(o.type==='wire'){const endpoints=['from','to'].map((k,i)=>{const end=scene.objects.find(t=>t.id===o[k]);return end?terminal(end,o[k+'Port']):{x:o.x+(i?35:-35),y:o.y}}),[s,t]=endpoints,m=(s.y+t.y)/2;
      return distance(p,s,{x:s.x,y:m})<7||distance(p,{x:s.x,y:m},{x:t.x,y:m})<7||distance(p,{x:t.x,y:m},t)<7}
    if(o.type==='pendulum'){const angle=o.release*Math.PI/180;return distance(p,o,{x:o.x+o.length*Math.sin(angle),y:o.y+o.length*Math.cos(angle)})<18}
    if(o.type==='spring'||o.type==='pulley')return Math.abs(dx)<32&&dy>=-10&&dy<o.length+(o.extension||0)+34;
    if(o.type==='label')return dx>=-5&&dx<o.text.length*o.size*.6+8&&dy>=-o.size&&dy<6;
    if(o.radius)return Math.hypot(dx,dy)<=o.radius+5;
    if(['lens','mirror'].includes(o.type))return Math.abs(x)<14&&Math.abs(y)<o.length/2+5;
    return Math.abs(x)<(o.width||o.length||84)/2+4 && Math.abs(y)<(o.height||36)/2+4;
  });
}
export function viewer(host,original){
  const scene=clone(original);
  host.innerHTML='<div class="viewer"><canvas class="stage" aria-label="Interactive simulation"></canvas>'+transport()+'<div class="stationfoot" data-settings></div></div>';
  const settings=$('[data-settings]',host);
  if(scene.allowGravity)settings.innerHTML='<label>Gravity (m/s²) <input data-gravity type="range" min="-20" max="20" step=".1" value="'+scene.gravity+'"></label><output data-g>'+scene.gravity+'</output>';
  const switches=scene.objects.filter(o=>o.type==='switch');
  if(scene.allowSwitch)for(const o of switches){const label=document.createElement('label');label.className='check';label.innerHTML='<input type="checkbox" '+(o.closed?'checked':'')+'> '+esc(o.name);settings.append(label);label.firstChild.onchange=e=>{o.closed=e.target.checked;if(r.live()){r.live().objects.find(v=>v.id===o.id).closed=o.closed;solveCircuit(r.live().objects)}r.paint()}}
  for(const o of scene.objects.filter(o=>o.adjustable)){
    const f=o.adjustable,[min,max]=schema.ranges[f],label=document.createElement('label');
    label.textContent=o.name+' · '+(labels[f]||title(f));
    const input=document.createElement('input');input.type='number';input.min=min;input.max=max;input.step='any';input.value=o[f];label.append(input);settings.append(label);
    input.onchange=()=>{if(!input.value||!input.checkValidity()){input.reportValidity();return}o[f]=Number(input.value);const live=r.live();if(live){live.objects.find(p=>p.id===o.id)[f]=o[f];if(electric.has(o.type))solveCircuit(live.objects)}r.paint()};
  }
  settings.hidden=!settings.children.length;
  const r=runner(host,()=>scene);const g=$('[data-gravity]',host);
  if(g)g.oninput=()=>{scene.gravity=Number(g.value);if(r.live())r.live().gravity=scene.gravity;$('[data-g]',host).textContent=g.value;r.paint()};
  $('[data-reset]',host).onclick=()=>{r.stop();viewer(host,original)};return r;
}
export function sample(host,topic){return viewer(host,starter(schema,topic))}
export async function editor(user,lesson=null){
  if(!protect(user,'teacher'))return;
  const host=lesson?.host||main;
  const $=(q,parent=host)=>parent.querySelector(q), $$=(q,parent=host)=>[...parent.querySelectorAll(q)];
  let id=lesson?lesson.sceneId:recordId(),rec=id?await api('studio/'+id):null,scene=rec?.draft||starter(schema,params.get('template')||'Blank'),revision=rec?.revision,
    selected=scene.objects[0]?.id,history=[],future=[],baseline=JSON.stringify(scene),saving=false;
  const current=()=>scene.objects.find(o=>o.id===selected);
  if(lesson&&!rec){scene.title=lesson.title;baseline=JSON.stringify(scene)}
  host.className='editorPage';host.innerHTML='<div class="row"><a href="/dashboard">Studio home</a> / Playground</div><section class="station"><header class="stationhead"><label>Simulation title<input id="title" maxlength="120"></label>'+transport()+'<div class="tools"><button id="undo">Undo</button><button id="redo">Redo</button><button id="preview">Preview</button><button id="save">Save draft</button><button id="publish" class="primary">Publish to course</button></div></header><div class="workgrid"><aside class="shelf"><h3>Tools</h3><label class="toolSearch">Find a tool<input type="search" id="findTool" placeholder="e.g. spring"></label>'+groups.map((g,i)=>'<details '+(!i?'open':'')+'><summary>'+g+'</summary>'+Object.entries(schema.types).filter(([,v])=>v.group===g).map(([k])=>'<button draggable="true" data-add="'+k+'">+ '+title(k)+'</button>').join('')+'</details>').join('')+'</aside><div class="canvasarea"><canvas class="stage" aria-label="Simulation construction canvas"></canvas></div><aside class="inspector" id="inspector"></aside></div><div class="stationfoot"><button id="connect" aria-pressed="false">Connect terminals</button><span id="status"></span></div><div class="layers"><details><summary>Layers and objects</summary><div id="layers"></div></details><details><summary>Workspace and student controls</summary><div id="settings" class="row"></div></details></div></section>';
  if(lesson){
    host.firstElementChild.remove();
    $('#save').textContent='Save to lesson';
    $('#publish').textContent='Publish course and share';
  }
  for(const name of ['undo','redo','preview','save','publish','connect'])$('#'+name).insertAdjacentHTML('afterbegin',icon(name));
  const categories=$$('.shelf details');
  const filterTools=()=>{
    const q=$('#findTool').value.toLowerCase().trim();
    for(const group of categories){
      const buttons=[...group.querySelectorAll('button')];
      for(const b of buttons)b.hidden=!!q&&!b.dataset.add.includes(q);
      group.hidden=buttons.every(b=>b.hidden);
      if(q)group.open=!group.hidden;
    }
    if(!q)categories.forEach((g,i)=>g.open=i===0);
  };
  $('#findTool').oninput=filterTools;
  for(const group of categories)group.ontoggle=()=>{if(group.open&&!$('#findTool').value.trim())for(const other of categories)if(other!==group)other.open=false};
  const r=runner(host,()=>scene,()=>selected),canvas=$('canvas',host);
  const redraw=()=>{r.reset();r.paint()};
  function checkpoint(){history.push(JSON.stringify(scene));if(history.length>60)history.shift();future=[]}
  function change(fn){checkpoint();fn();redraw();refresh()}
  function refresh(){
    $('#connect').hidden=!scene.objects.some(o=>electric.has(o.type));
    $('#title').value=scene.title;$('#undo').disabled=!history.length;$('#redo').disabled=!future.length;
    $('#status').textContent=scene.objects.length+' objects · '+(baseline===JSON.stringify(scene)&&id?'Saved':'Draft');
    $('#layers').innerHTML=[...scene.objects].sort((a,b)=>b.layer-a.layer).map(o=>'<button class="'+(o.id===selected?'active':'')+'" data-object="'+o.id+'">'+o.layer+' · '+esc(o.name)+'</button>').join('')||'<p>Add an object from the library.</p>';
    $('#settings').innerHTML='<label>Gravity (m/s²)<input id="gravity" type="number" min="-20" max="20" step=".1" value="'+scene.gravity+'"></label>'+[['grid','Measurement grid'],['allowGravity','Students can adjust gravity'],['allowSwitch','Students can operate switches']].map(([k,l])=>'<label class="check"><input type="checkbox" data-setting="'+k+'" '+(scene[k]?'checked':'')+'>'+l+'</label>').join('');
    const o=current(),panel=$('#inspector');
    if(!o){panel.innerHTML='<h3>Inspector</h3><p>Select an object on the bench or add one from the library.</p>';return}
    function control(f){
      const range=schema.ranges[f];let el;
      if(range)el='<input type="number" step="any" min="'+range[0]+'" max="'+range[1]+'" value="'+o[f]+'">';
      else if(f==='closed')el='<select>'+opts([['true','Closed'],['false','Open']],String(o[f]))+'</select>';
      else if(f==='from'||f==='to')el='<select>'+opts([['','Unconnected'],...scene.objects.filter(c=>electric.has(c.type)).map(c=>[c.id,c.name])],o[f])+'</select>';
      else if(f.endsWith('Port'))el='<select>'+opts([['A','A'],['B','B']],o[f])+'</select>';
      else el='<input type="'+(f==='color'?'color':'text')+'" maxlength="'+(f==='text'?240:80)+'" value="'+esc(o[f])+'">';
      return '<label>'+esc(labels[f]||title(f))+el.replace(/<(input|select)/,'<$1 data-field="'+f+'"')+'</label>';
    }
    const advanced=new Set(['layer','color','vx','vy','friction']);
    const fields=schema.types[o.type].fields;
    const keep=panel.dataset.object===o.id&&panel.querySelector('details')?.open;
    panel.dataset.object=o.id;
    panel.innerHTML='<h3>'+title(o.type)+'</h3>'+control('name')+'<div class="formgrid">'+['x','y'].map(control).join('')+'</div>'+fields.filter(f=>f!=='x'&&f!=='y'&&!advanced.has(f)).map(control).join('')+studentSetting(o)+'<details '+(keep?'open':'')+'><summary>More properties</summary>'+fields.filter(f=>advanced.has(f)).map(control).join('')+'</details><div class="tools"><button id="duplicate">Duplicate</button><button id="remove">Delete</button></div>';
  }
  function studentSetting(o){
    const fields=schema.types[o.type].fields.filter(f=>adjustable.has(f));
    const pin=['block','cart','weight','sphere'].includes(o.type)?'<label class="check"><input type="checkbox" data-field="fixed" '+(o.fixed?'checked':'')+'> Fix position during playback</label>':'';
    if(!fields.length)return pin;
    return pin+'<label>Student-adjustable property<select data-field="adjustable">'+opts([['','None'],...fields.map(f=>[f,labels[f]||title(f)])],o.adjustable||'')+'</select></label>';
  }
  function insert(type,p){if(scene.objects.length>=96){notice('Each workspace supports 96 objects.',true);return}change(()=>{const o=make(schema,type,Math.round(p.x),Math.round(p.y));scene.objects.push(o);selected=o.id})}
  $$('.shelf button').forEach(b=>{b.onclick=()=>insert(b.dataset.add,{x:330+scene.objects.length*27%300,y:190+scene.objects.length*23%220});b.ondragstart=e=>e.dataTransfer.setData('text/plain',b.dataset.add)});
  canvas.ondragover=e=>e.preventDefault();canvas.ondrop=e=>{e.preventDefault();const t=e.dataTransfer.getData('text/plain');if(schema.types[t])insert(t,position(canvas,e))};
  let drag,connecting=false,firstTerminal=null;
  const wireMode=on=>{
    connecting=on;firstTerminal=null;$('#connect').classList.toggle('active',on);$('#connect').setAttribute('aria-pressed',String(on));
    if(on){redraw();$('#status').textContent='Choose terminal A or B on the first component'}else refresh();
  };
  $('#connect').onclick=()=>wireMode(!connecting);
  function connectAt(p){
    const ends=scene.objects.filter(o=>electric.has(o.type)).flatMap(o=>['A','B'].map(port=>({o,port,...terminal(o,port)})));
    const end=ends.find(t=>Math.hypot(t.x-p.x,t.y-p.y)<18);
    if(!end){notice('Choose a labeled A or B terminal.');return}
    if(!firstTerminal){firstTerminal=end;$('#status').textContent='From '+end.o.name+' '+end.port+' · Choose the second terminal';return}
    if(firstTerminal.o===end.o && firstTerminal.port===end.port)return;
    if(scene.objects.length>=96){notice('The workspace is full.',true);return}
    change(()=>{const w=make(schema,'wire',Math.round((firstTerminal.x+end.x)/2),Math.round((firstTerminal.y+end.y)/2));
      Object.assign(w,{from:firstTerminal.o.id,fromPort:firstTerminal.port,to:end.o.id,toPort:end.port,layer:0});scene.objects.push(w);selected=w.id});
    wireMode(false);
  }
  canvas.onpointerdown=e=>{if(e.button!==0||drag)return;const p=position(canvas,e);if(connecting){connectAt(p);return}r.reset();const active=current(),handle=active&&handles(active).find(h=>Math.hypot(p.x-h.x,p.y-h.y)<11);const o=handle?active:hit(scene,p);selected=o?.id;refresh();r.paint();if(o){drag={kind:handle?.kind,id:e.pointerId,dx:o.x-p.x,dy:o.y-p.y,moved:false};canvas.setPointerCapture(e.pointerId)}};
  canvas.onpointermove=e=>{if(!drag||e.pointerId!==drag.id)return;const p=position(canvas,e),o=current();if(!drag.moved){checkpoint();drag.moved=true}if(drag.kind==='angle')o.angle=Math.round(((Math.atan2(p.y-o.y,p.x-o.x)*180/Math.PI+630)%360)-180);
    else if(drag.kind==='size'){
      const dx=p.x-o.x,dy=p.y-o.y,t=(o.angle||0)*Math.PI/180;
      const set=(k,n)=>o[k]=Math.round(clamp(n,...schema.ranges[k].slice(0,2)));
      if(o.width){set('width',Math.abs(dx*Math.cos(t)+dy*Math.sin(t))*2);set('height',Math.abs(dy*Math.cos(t)-dx*Math.sin(t))*2)}
      else if(o.radius)set('radius',Math.hypot(dx,dy));
      else set('length',Math.hypot(dx,dy)*(['pendulum','spring','pulley'].includes(o.type)?1:2));
    }else{o.x=Math.round(clamp(p.x+drag.dx,0,W));o.y=Math.round(clamp(p.y+drag.dy,0,H))}r.paint()};
  canvas.onpointerup=canvas.onpointercancel=e=>{if(drag?.id===e.pointerId){drag=null;refresh()}};
  $('#inspector').onchange=e=>{const f=e.target.dataset.field,o=current();if(!f||!o)return;let v=e.target.value;
    if(schema.ranges[f]){if(!v||!e.target.checkValidity()){e.target.reportValidity();return}v=Number(v)}
    if(f==='fixed')v=e.target.checked;if(f==='closed')v=v==='true';if(f==='name'&&!v.trim()){refresh();return}
    change(()=>o[f]=v)};
  $('#inspector').onclick=e=>{const o=current();if(!o)return;
    if(e.target.id==='duplicate' && scene.objects.length<96)change(()=>{const copy={...o,id:crypto.randomUUID(),name:(o.name.slice(0,74)+' copy'),x:clamp(o.x+24,0,W),y:clamp(o.y+24,0,H)};scene.objects.push(copy);selected=copy.id});
    if(e.target.id==='remove')change(()=>{scene.objects=scene.objects.filter(v=>v!==o);for(const w of scene.objects.filter(v=>v.type==='wire'))for(const end of ['from','to'])if(w[end]===selected)w[end]='';selected=null})};
  $('#layers').onclick=e=>{if(e.target.dataset.object){selected=e.target.dataset.object;refresh();r.paint()}};
  $('#settings').onchange=e=>{if(e.target.id==='gravity'&&e.target.checkValidity()&&e.target.value)change(()=>scene.gravity=Number(e.target.value));else if(e.target.dataset.setting)change(()=>scene[e.target.dataset.setting]=e.target.checked)};
  $('#title').onchange=e=>{if(e.target.value.trim())change(()=>scene.title=e.target.value.trim());else refresh()};
  function restore(from,to){if(from.length){to.push(JSON.stringify(scene));scene=JSON.parse(from.pop());redraw();refresh()}}
  $('#undo').onclick=()=>restore(history,future);$('#redo').onclick=()=>restore(future,history);
  $('#preview').onclick=()=>{const d=modal('Student preview','<div id="simPreview"></div>');const v=viewer($('#simPreview',d),scene);d.addEventListener('close',()=>v.stop())};
  async function save(){if(saving)throw Error('Save in progress');saving=true;const snapshot=clone(scene);try{
    const result=await api('studio'+(id?'/'+id+'/save':''),{...snapshot,revision});id=result.id;revision=result.revision;baseline=JSON.stringify(snapshot);if(!lesson)window.history.replaceState(null,'','/studio?id='+id);refresh();if(!lesson)notice('Simulation draft saved');return id;
  }finally{saving=false}}
  async function finishLesson(publish){
    const tools=host.querySelectorAll('#save,#publish');tools.forEach(b=>b.disabled=true);
    try{const key=await save();await lesson.attach(key,scene.title,publish)}
    catch(error){lesson.message.textContent=error.message}
    finally{tools.forEach(b=>b.disabled=false)}
  }
  action($('#save'),'click',()=>lesson?finishLesson(false):save());
  action($('#publish'),'click',async()=>{if(lesson)return finishLesson(true);await save();const courses=(await api('teach')).items;
    if(!courses.length){modal('Attach this simulation',empty('Create a course first','Your simulation is saved. Create a lesson and select it from the simulation menu.','/teach','Create course'));return}
    const d=modal('Publish to a course','<form class="forms"><label>Course<select name="course">'+opts(courses.map(c=>[c._id,c.draft.title]),'')+'</select></label><label>Lesson<select name="lesson"></select></label><p class="fine">Publishing makes the current course draft and its attached simulations available to students.</p><button class="primary">Attach and publish</button></form>');
    const form=$('form',d);let course;
    async function lessons(){const requested=form.course.value;form.querySelector('button').disabled=true;const result=await api('teach/'+requested);if(form.course.value!==requested)return;course=result;form.lesson.innerHTML=opts(course.draft.lessons.map(l=>[l.id,l.title]),'');form.querySelector('button').disabled=!course.draft.lessons.length;if(!course.draft.lessons.length)notice('Add a lesson in the course editor first.')}
    action(form.course,'change',lessons);await lessons();
    action(form,'submit',async e=>{e.preventDefault();const l=course.draft.lessons.find(v=>v.id===form.lesson.value);if(!l)return;l.simulation=id;
      const res=await api('teach/'+course._id+'/save',{...course.draft,revision:course.revision});course.revision=res.revision;await api('teach/'+course._id+'/publish',{revision:res.revision});d.close();notice('Lesson simulation published')})});
  const changed=()=>JSON.stringify(scene)!==baseline;
  const warn=e=>{if(changed()){e.preventDefault();e.returnValue=''}};
  window.addEventListener('beforeunload',warn);
  refresh();
  return {changed,dispose(){r.stop();window.removeEventListener('beforeunload',warn)}};
}
