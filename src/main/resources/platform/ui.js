export const main=document.querySelector('#main');
export const params=new URLSearchParams(location.search);
export function recordId(name='id'){
  const value=params.get(name);
  if(value&&!/^[a-zA-Z0-9_-]{1,36}$/.test(value))throw Error('Invalid record link');
  return value;
}
export const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
export const $=(q,p=document)=>p.querySelector(q);
export const $$=(q,p=document)=>[...p.querySelectorAll(q)];
export async function api(path,data){
  const res=await fetch('/api/'+path,data===undefined?{}:{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(data)});
  let body;try{body=await res.json()}catch{throw Error('The server could not respond. Please try again.')}
  if(!res.ok)throw Error(body.error||'Request failed');return body;
}
let timer;
export function notice(s,error=false){const n=$('#notice');n.textContent=s;n.className=error?'error':'show';clearTimeout(timer);timer=setTimeout(()=>n.className='',7000)}
export function action(el,event,fn){el?.addEventListener(event,async e=>{try{await fn(e)}catch(err){notice(err.message,true)}})}
export function options(values,current){return values.map(v=>'<option '+(v===current?'selected':'')+'>'+esc(v)+'</option>').join('')}
export function field(label,name,value='',type='text',required=false){
  return '<label>'+esc(label)+'<input name="'+name+'" type="'+type+'" value="'+esc(value)+'" '+(required?'required':'')+'></label>';
}
export function notesHTML(blocks=[]){
  let html='',list=false;
  for(const block of blocks){
    const item=block.kind==='li';
    if(item&&!list)html+='<ul>';if(!item&&list)html+='</ul>';list=item;
    const tag={p:'p',h2:'h2',li:'li',callout:'blockquote'}[block.kind]||'p';
    const body=block.runs.map(run=>{let text=esc(run.text);if(run.bold)text='<b>'+text+'</b>';if(run.italic)text='<i>'+text+'</i>';if(run.href && /^https?:\/\//i.test(run.href))text='<a href="'+esc(run.href)+'" target="_blank" rel="noopener noreferrer">'+text+'</a>';return text}).join('');
    if(block.kind==='toggle'){html+='<details class="noteToggle"><summary>'+esc(block.summary)+'</summary><div>'+body+'</div></details>';continue}
    html+='<'+tag+'>'+body+'</'+tag+'>';
  }
  return html+(list?'</ul>':'');
}
export const cover=(type,alt='')=>'<img class="cover" src="/assets/art/'+(['mechanics','electricity','optics','general'].includes(type)?type:'general')+'.svg" alt="'+esc(alt)+'">';
export const pageHead=(k,h,desc='')=>'<div class="pagehead"><p class="kicker">'+esc(k)+'</p><h1>'+esc(h)+'</h1>'+(desc?'<p>'+esc(desc)+'</p>':'')+'</div>';
export function empty(h,p,link='',label=''){return '<section class="empty"><h2>'+esc(h)+'</h2><p>'+esc(p)+'</p>'+(link?'<a class="button" href="'+esc(link)+'">'+esc(label)+'</a>':'')+'</section>'}
export function protect(user,role){if(!user){location.replace('/login?next='+encodeURIComponent(location.pathname+location.search));return false}if(role&&role!==user.role){main.innerHTML=empty('This is the '+role+' workspace','Your own courses are available on your dashboard.','/dashboard','Open dashboard');return false}return true}
const glyphs={
  undo:'M9 5 4 10l5 5 M5 10h9a5 5 0 0 1 5 5',redo:'m15 5 5 5-5 5 M19 10h-9a5 5 0 0 0-5 5',
  save:'M4 4h13l3 3v13H4z M8 4v6h8V4 M8 20v-6h8v6',preview:'M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z M14.5 12a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0',
  publish:'M12 16V3 m-5 5 5-5 5 5 M4 14v6h16v-6',connect:'M4 16h5v-8h10 M3 14v4 M20 6v4'
};
export function icon(name){
  return '<svg aria-hidden="true" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="'+glyphs[name]+'"/></svg>';
}
export function modal(title,body){
  const d=document.createElement('dialog');d.innerHTML='<div class="dialoghead"><h2>'+esc(title)+'</h2><button aria-label="Close dialog" type="button">×</button></div>'+body;
  document.body.append(d);d.querySelector('button').onclick=()=>d.close();d.onclose=()=>d.remove();d.showModal();return d;
}
