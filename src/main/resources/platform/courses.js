import {main,$,$$,params,recordId,esc,api,notice,action,options,field,pageHead,cover,empty,notesHTML,protect,modal} from './ui.js';
import {viewer,editor} from './playground.js';
const categories=['Mechanics','Electricity','Optics','General science'];
const covers=['mechanics','electricity','optics','general'];
const levels=['Introductory','Intermediate','Advanced'];
const newLesson=()=>({id:crypto.randomUUID(),title:'Untitled lesson',simulation:'',objectives:'',instructions:'',observations:'',questions:'',notes:[]});
const blank=()=>({title:'',description:'',category:categories[0],difficulty:levels[0],cover:covers[0],lessons:[]});
export function cards(items,enrolled=false){
  return '<div class="cards">'+items.map(c=>{const count=c.lessons?.length||0,done=c.lessons?.filter(l=>c.completed?.includes(l.id)).length||0;
    return '<a class="card" href="/course?id='+esc(c._id)+'">'+cover(c.cover)+'<div class="meta">'+esc(c.category)+' · '+esc(c.difficulty)+'</div><h3>'+esc(c.title)+'</h3><p>'+esc(c.author)+' · '+count+' lesson'+(count===1?'':'s')+'</p>'+(enrolled?'<progress class="progress" value="'+done+'" max="'+Math.max(1,count)+'"></progress><small>'+done+' of '+count+' complete</small>':'')+'</a>'}).join('')+'</div>';
}
export async function discovery(){
  main.innerHTML=pageHead('Course catalogue','Find a course','Explore teacher-published courses in mechanics, electricity, and optics.')+'<div class="row"><label>Search courses<input type="search" id="query" placeholder="Title or instructor"></label><label>Subject<select id="category">'+options(['All subjects',...categories])+'</select></label></div><section id="results" class="item" aria-live="polite">Loading courses…</section>';
  const items=(await api('catalog')).items;
  function filter(){const q=$('#query').value.trim().toLowerCase(),group=$('#category').value;const visible=items.filter(c=>(group==='All subjects'||group===c.category)&&(c.title+' '+c.author+' '+c.description).toLowerCase().includes(q));
    $('#results').innerHTML=visible.length?cards(visible):empty(items.length?'No matching courses':'Courses will appear here','Teachers can publish courses from their studio. The experiment library is open to everyone.','/experiments','Explore experiments')}
  $('#query').oninput=$('#category').onchange=filter;filter();
}
export async function dashboard(user){
  if(!protect(user))return;
  if(user.role==='student'){
    const items=(await api('learn')).items;
    main.innerHTML=pageHead('Student notebook',user.name+'’s courses','Resume a lesson or choose a new course to study.')+'<div class="sectionhead"><h2>My courses</h2><a class="button primary" href="/courses">Browse courses</a></div>'+(items.length?cards(items,true):empty('Start your notebook','Join a published course to keep its simulations, teacher notes, and your progress together.','/courses','Find a course'));return;
  }
  const [courses,scenes]=await Promise.all([api('teach'),api('studio')]);
  main.innerHTML=pageHead('Teacher workspace',user.name+'’s studio')+'<div class="split"><section><div class="sectionhead"><h2>Course manuscripts</h2><a class="button primary" href="/teach">Create course</a></div>'+(courses.items.map(c=>'<div class="item spread"><div><small>'+esc(c.draft.category)+' · '+(c.live?'Published':'Draft')+'</small><h3><a href="/teach?id='+c._id+'">'+esc(c.draft.title)+'</a></h3></div><span>'+c.draft.lessons.length+' lessons</span></div>').join('')||empty('Your first course','Build a sequence of lessons, attach an experiment, then publish it for students.'))+'</section><section><div class="sectionhead"><h2>Simulation drafts</h2><a class="button" href="/studio">Open playground</a></div>'+(scenes.items.map(s=>'<div class="item"><a href="/studio?id='+s._id+'">'+esc(s.draft.title)+'</a></div>').join('')||'<p>Start with a blank bench or one of the working setups below.</p>')+'</section></div><div class="sectionhead"><h2>Starting apparatus</h2></div><div class="cards">'+['Mechanics','Electricity','Optics'].map(t=>'<a class="card" href="/studio?template='+t+'">'+cover(t.toLowerCase())+'<h3>'+t+' bench</h3></a>').join('')+'</div>';
}
function readNotes(root){
  const blocks=[];let runs=[];
  const flush=kind=>{if(runs.length)blocks.push({kind,runs});runs=[]};
  function visit(node,bold=false,italic=false,kind='p'){
    if(node.nodeType===Node.TEXT_NODE){if(node.textContent)runs.push({text:node.textContent,bold,italic});return}
    const tag=node.tagName;if(tag==='BR'){runs.push({text:'\n',bold,italic});return}
    const next=({H2:'h2',P:'p',DIV:'p',LI:'li',BLOCKQUOTE:'callout'})[tag];
    if(next)flush(kind);
    for(const child of node.childNodes)visit(child,bold||tag==='B'||tag==='STRONG',italic||tag==='I'||tag==='EM',next||kind);
    if(next)flush(next);
  }
  for(const node of root.childNodes)visit(node);flush('p');return blocks;
}
export async function courseEditor(user){
  if(!protect(user,'teacher'))return;
  let id=recordId(),rec=id?await api('teach/'+id):null,draft=rec?.draft||blank(),revision=rec?.revision,live=rec?.live||false,index=Math.max(0,draft.lessons.findIndex(l=>l.id===params.get('lesson')));
  const scenes=(await api('studio')).items;let dirty=false,busy=false;
  function render(){
    main.innerHTML='<a href="/dashboard">← Teacher studio</a>'+pageHead(live?'Published course · editing draft':'Course manuscript',draft.title||'Create a course')+'<div class="actions"><button class="primary" id="saveCourse">Save draft</button><button id="publishCourse">Publish course</button>'+(live?'<button id="unpublish">Unpublish</button>':'')+(id?'<button id="roster">Enrolled students</button><button id="deleteCourse" class="danger">Delete course</button>':'')+'</div><div class="split"><section class="column"><div class="sectionhead"><h2>Course details</h2></div><div class="forms" id="details">'+field('Course title','title',draft.title,'text',true)+'<label>Description<textarea name="description" required maxlength="2400">'+esc(draft.description)+'</textarea></label><div class="formgrid"><label>Category<select name="category">'+options(categories,draft.category)+'</select></label><label>Difficulty<select name="difficulty">'+options(levels,draft.difficulty)+'</select></label></div><label>Cover illustration<select name="cover">'+options(covers,draft.cover)+'</select></label></div><div class="sectionhead"><h2>Lesson manuscript</h2></div><section id="lessonEdit"></section></section><aside><div class="sectionhead"><h2>Course outline</h2></div><div id="coverPreview">'+cover(draft.cover)+'</div><div id="outline"></div><div class="actions"><button id="addExperiment" class="primary">Add experiment lesson</button><button id="addLesson">Add lesson</button></div></aside></div>';
    renderOutline();renderLesson();
    $('#details').oninput=e=>{draft[e.target.name]=e.target.value;dirty=true;if(e.target.name==='cover')$('#coverPreview').innerHTML=cover(draft.cover)};
    $('#addLesson').onclick=()=>{if(draft.lessons.length>=32){notice('Maximum of 32 lessons',true);return}draft.lessons.push(newLesson());index=draft.lessons.length-1;dirty=true;renderOutline();renderLesson();$('#lessonTitle').focus()};
    $('#addExperiment').onclick=()=>{if(draft.lessons.length>=32){notice('Maximum of 32 lessons',true);return}$('#addLesson').click();$('#buildExperiment').click()};
    action($('#saveCourse'),'click',async()=>{await save();render();notice('Course draft saved')});
    action($('#publishCourse'),'click',async()=>{await save();await api('teach/'+id+'/publish',{revision});revision++;live=true;render();notice('Published course is now available to students')});
    action($('#unpublish'),'click',async()=>{await api('teach/'+id+'/unpublish',{revision});revision++;live=false;render();notice('Course unpublished')});
    action($('#roster'),'click',async()=>{const {items}=await api('teach/'+id+'/roster');modal('Enrolled students',items.length?'<ul>'+items.map(s=>'<li>'+esc(s.name)+'</li>').join('')+'</ul>':'<p>No students have joined yet.</p>')});
    action($('#deleteCourse'),'click',async()=>{const d=modal('Delete this course?','<p>This removes its lessons, enrollments and student progress. Your simulation drafts remain in the studio.</p><button class="danger" id="confirmDelete">Delete course permanently</button>');action($('#confirmDelete',d),'click',async()=>{await api('teach/'+id+'/delete',{revision});dirty=false;location.href='/dashboard'})});
  }
  async function save(){if(busy)throw Error('Save in progress');busy=true;try{
    const sent=JSON.stringify(draft);const result=await api('teach'+(id?'/'+id+'/save':''),{...draft,revision});id=result.id;revision=result.revision;dirty=sent!==JSON.stringify(draft);history.replaceState(null,'','/teach?id='+id);
  }finally{busy=false}}
  function renderOutline(){
    $('#outline').innerHTML=draft.lessons.map((l,i)=>'<div class="item"><button class="'+(i===index?'active':'')+'" data-i="'+i+'">'+(i+1)+'. '+esc(l.title)+'</button></div>').join('')||'<p class="item">Add your first lesson to start the outline.</p>';
    $('#outline').onclick=e=>{if(e.target.dataset.i!==undefined){index=Number(e.target.dataset.i);renderOutline();renderLesson()}};
  }
  function renderLesson(){
    const el=$('#lessonEdit'),l=draft.lessons[index];if(!l){el.innerHTML='<p>Use Add lesson in the course outline.</p>';return}
    el.innerHTML='<div class="column"><div class="tools"><button id="up" '+(!index?'disabled':'')+'>Move earlier</button><button id="down" '+(index===draft.lessons.length-1?'disabled':'')+'>Move later</button><button id="removeLesson">Remove lesson</button></div><label>Lesson title<input id="lessonTitle" data-key="title" maxlength="120" value="'+esc(l.title)+'"></label><section class="lessonBench"><h3>Lesson experiment</h3><button class="primary" id="buildExperiment">Open lesson playground</button><label>Attached simulation<select data-key="simulation"><option value="">Reading only</option>'+scenes.map(s=>'<option value="'+s._id+'" '+(l.simulation===s._id?'selected':'')+'>'+esc(s.draft.title)+'</option>').join('')+'</select></label></section><div><label id="notesLabel">Teacher notes</label><div class="format">'+[['bold','Bold'],['italic','Italic'],['heading','Heading'],['paragraph','Paragraph'],['list','List'],['callout','Callout']].map(([k,v])=>'<button data-format="'+k+'">'+v+'</button>').join('')+'</div><div class="rich" role="textbox" aria-multiline="true" aria-labelledby="notesLabel" contenteditable="true">'+notesHTML(l.notes)+'</div></div>'+[['objectives','Learning objectives'],['instructions','Step-by-step instructions'],['observations','Important observations'],['questions','Questions and activities']].map(([k,v])=>'<label>'+v+'<textarea data-key="'+k+'" maxlength="5000">'+esc(l[k])+'</textarea></label>').join('')+'</div>';
    action($('#buildExperiment'),'click',async()=>{
      const dialog=document.createElement('dialog');
      dialog.className='lessonPlayground';dialog.setAttribute('aria-label','Lesson playground');
      dialog.innerHTML='<div class="dialoghead"><h2>'+esc(l.title)+'</h2><button type="button">Back to lesson</button></div><p class="benchMessage" role="status">Choose a tool, place it on the bench, then press Play to test the experiment.</p><div class="benchMount"></div>';
      main.append(dialog);main.classList.add('buildingLesson');dialog.show();dialog.scrollIntoView({block:'start'});
      let controller;
      function closeEditor(){if(!controller?.changed()||confirm('Discard the unsaved arrangement?'))dialog.close()}
      dialog.querySelector('.dialoghead button').onclick=closeEditor;
      dialog.oncancel=e=>{e.preventDefault();closeEditor()};
      dialog.addEventListener('close',()=>{controller?.dispose();dialog.remove();main.classList.remove('buildingLesson');$('#buildExperiment')?.focus()},{once:true});
      try{controller=await editor(user,{host:$('.benchMount',dialog),message:$('.benchMessage',dialog),sceneId:l.simulation,title:l.title,
        async attach(key,title,publish){
          l.simulation=key;dirty=true;
          const item=scenes.find(s=>s._id===key);
          if(item)item.draft.title=title;else scenes.push({_id:key,draft:{title}});
          if(!draft.title.trim()||!draft.description.trim()){
            dialog.close();render();notice('Experiment attached. Enter a course title and description, then save or publish.');return;
          }
          await save();
          if(publish){await api('teach/'+id+'/publish',{revision});revision++;live=true}
          dialog.close();render();
          if(publish){
            const url=new URL('/lesson',location.origin);url.searchParams.set('id',id);url.searchParams.set('lesson',l.id);
            const shared=modal('Experiment published','<p>Enrolled students can open this experiment from the course. Share the lesson link to take them straight here.</p><label>Student lesson link<input readonly></label><button class="primary">Copy lesson link</button>');
            const link=$('input',shared);link.value=url.href;
            if(['localhost','127.0.0.1'].includes(location.hostname))link.parentElement.insertAdjacentHTML('afterend','<p class="fine">This local preview link works on this computer. A shared deployment gives students a link they can open on their own devices.</p>');
            shared.querySelector('.primary').onclick=async()=>{try{await navigator.clipboard.writeText(url.href);shared.querySelector('.primary').textContent='Copied'}catch{link.select()}};
          }else notice('Experiment saved to '+l.title);
        }});
        if(!dialog.isConnected)controller?.dispose();
      }catch(error){dialog.close();throw error}
    });
    const rich=$('.rich',el);
    rich.onpaste=e=>{e.preventDefault();document.execCommand('insertText',false,e.clipboardData.getData('text/plain'))};
    rich.ondrop=e=>e.preventDefault();
    el.oninput=e=>{if(e.target.dataset.key){l[e.target.dataset.key]=e.target.value;if(e.target.dataset.key==='title')renderOutline()}else l.notes=readNotes(rich);dirty=true};
    const fmt=$('.format',el);fmt.onmousedown=e=>e.preventDefault();fmt.onclick=e=>{const cmd=e.target.dataset.format;if(!cmd)return;rich.focus();if(cmd==='bold'||cmd==='italic')document.execCommand(cmd);else if(cmd==='list')document.execCommand('insertUnorderedList');else document.execCommand('formatBlock',false,{heading:'h2',paragraph:'p',callout:'blockquote'}[cmd]);l.notes=readNotes(rich);dirty=true};
    function move(delta){draft.lessons.splice(index,1);index+=delta;draft.lessons.splice(index,0,l);dirty=true;renderOutline();renderLesson()}
    $('#up').onclick=()=>move(-1);$('#down').onclick=()=>move(1);
    $('#removeLesson').onclick=()=>{if(confirm('Remove this lesson from the draft?')){draft.lessons.splice(index,1);index=Math.max(0,index-1);dirty=true;renderOutline();renderLesson()}};
  }
  window.addEventListener('beforeunload',e=>{if(dirty){e.preventDefault();e.returnValue=''}});render();
}
export async function coursePage(user){
  const id=recordId(),c=await api('catalog/'+id),joined=user?.role==='student'&&c.joined;
  const course=joined?await api('learn/'+id):c;
  main.innerHTML='<a href="/courses">← Course catalogue</a><div class="hero"><div>'+pageHead(c.category,c.title,c.description)+'<p class="meta">'+esc(c.author)+' · '+esc(c.difficulty)+' · '+c.lessons.length+' lessons</p><div id="join"></div></div><figure class="plate">'+cover(c.cover)+'</figure></div><div class="sectionhead"><h2>Course outline</h2></div>'+course.lessons.map((l,i)=>'<div class="item spread"><h3>'+(i+1)+'. '+esc(l.title)+'</h3>'+(joined?'<a href="/lesson?id='+id+'&lesson='+l.id+'">'+(course.completed.includes(l.id)?'Review lesson':'Open lesson')+'</a>':'')+'</div>').join('');
  if(joined){const l=course.lessons.find(l=>!course.completed.includes(l.id))||course.lessons[0];$('#join').innerHTML='<a class="primary button" href="/lesson?id='+id+'&lesson='+l.id+'">Continue learning</a>'}
  else if(!user)$('#join').innerHTML='<a class="primary button" href="/register?next='+encodeURIComponent(location.pathname+location.search)+'">Join as a student</a>';
  else if(user.role==='student'){$('#join').innerHTML='<button class="primary">Join course</button>';action($('#join button'),'click',async()=>{await api('learn/'+id+'/join',{});await coursePage(user);notice('Course added to your notebook')})}
}
export async function lessonPage(user){
  if(!protect(user))return;
  const id=recordId(),lesson=recordId('lesson');
  if(user.role==='teacher'){
    await api('teach/'+id);
    main.innerHTML=empty('Teach this lesson','Open the lesson manuscript to arrange its experiment and preview the student view.','/teach?id='+id+'&lesson='+lesson,'Open lesson editor');return;
  }
  const info=await api('catalog/'+id);
  if(!info.joined){
    main.innerHTML=pageHead('Lesson invitation',info.title,'Join this course to open the experiment and its teacher notes.')+'<button class="primary" id="joinLesson">Join and open lesson</button>';
    action($('#joinLesson'),'click',async()=>{await api('learn/'+id+'/join',{});await lessonPage(user)});return;
  }
  const c=await api('learn/'+id),i=c.lessons.findIndex(l=>l.id===params.get('lesson')),l=c.lessons[i];
  if(!l)throw Error('This lesson is no longer in the published course');
  const section=(k,label,numbered=false)=>l[k]?'<section class="item"><h3>'+label+'</h3>'+(numbered?'<ol class="steps">'+l[k].split('\n').filter(Boolean).map(s=>'<li>'+esc(s)+'</li>').join('')+'</ol>':'<p class="material">'+esc(l[k])+'</p>')+'</section>':'';
  main.innerHTML='<a href="/course?id='+id+'">← '+esc(c.title)+'</a>'+pageHead('Lesson '+(i+1)+' of '+c.lessons.length,l.title)+'<div class="'+(l.scene?'reading':'column')+'">'+(l.scene?'<div id="apparatus"></div>':'')+'<article class="notes">'+section('objectives','Learning objectives')+notesHTML(l.notes)+section('instructions','Procedure',true)+section('observations','Observations')+section('questions','Questions and activities')+'</article></div><div class="item actions"><button class="primary" id="complete" '+(c.completed.includes(l.id)?'disabled':'')+'>'+(c.completed.includes(l.id)?'Lesson completed':'Mark lesson complete')+'</button>'+(c.lessons[i+1]?'<a class="button" href="/lesson?id='+id+'&lesson='+c.lessons[i+1].id+'">Next lesson</a>':'<a class="button" href="/dashboard">My courses</a>')+'</div>';
  if(l.scene)viewer($('#apparatus'),l.scene);action($('#complete'),'click',async()=>{await api('learn/'+id+'/complete',{lesson:l.id});$('#complete').disabled=true;$('#complete').textContent='Lesson completed';notice('Progress saved')});
}
