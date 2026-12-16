const features=FEATURES_HERE, draftKey='SkodaOctaviaOps.review.1';
const choice=new Map(), draft=new Map();
let published=chatDecisions(), category='Vše', local=true;
try{
 const saved=JSON.parse(localStorage.getItem(draftKey)||'{}');
 for(const [id] of features){
  const item=saved[id];
  if(item && votes.includes(item.vote)&&typeof item.note==='string')draft.set(id,item);
 }
}catch{local=false}
const state=id=>draft.get(id)||published.get(id)||{vote:votes[0],note:''};
const equal=(a,b)=>a.vote===b.vote&&a.note===b.note;
const labels=['Později','Schválit','Zamítnout'];
el('total').textContent=features.length;
for(const group of ['Vše',...new Set(features.map(f=>f[1]))]){
 const b=document.createElement('button');
 b.textContent=group;
 b.onclick=()=>{category=group;stats()};
 el('groups').append(b);
}
for(const [id,group,title,about] of features){
 const a=document.createElement('article');
 a.innerHTML='<div><h3>'+esc(title)+'</h3><p>'+esc(about)+'</p><small></small></div>'+
  '<div class="pick" role="radiogroup" aria-label="'+esc(title)+'">'+[1,2,0].map(i=>
   '<label><input type="radio" name="'+id+'" value="'+votes[i]+'"><span>'+labels[i]+'</span></label>').join('')+'</div>'+
  '<details><summary>+ Poznámka</summary><textarea maxlength="500" rows="2" placeholder="Co má fungovat jinak?" aria-label="Poznámka k funkci '+esc(title)+'"></textarea></details>';
 const note=a.querySelector('textarea');
 a.oninput=()=>{
  const item={vote:a.querySelector('input:checked').value,note:note.value};
  if(equal(item,published.get(id)||{vote:votes[0],note:''}))draft.delete(id);
  else draft.set(id,item);
  el('manual').hidden=true;
  el('result').textContent='';
  stats();
 };
 choice.set(id,a);
 el('choices').append(a);
}
function stats(){
 const counts=[0,0,0];
 for(const [id,group] of features){
  const a=choice.get(id),item=state(id);
  counts[votes.indexOf(item.vote)]++;
  a.style.display=(category==='Vše'||category===group)&&(!el('pending').checked||item.vote===votes[0])?'':'none';
  for(const input of a.querySelectorAll('input'))input.checked=input.value===item.vote;
  const note=a.querySelector('textarea');
  if(note.value!==item.note)note.value=item.note;
  a.querySelector('summary').textContent=item.note?'Upravit poznámku':'＋ Poznámka';
  a.querySelector('small').textContent=draft.has(id)?'Rozpracováno':published.has(id)?(published.get(id).number?'GitHub #'+published.get(id).number:'Potvrzeno v chatu'):'';
 }
 for(const b of el('groups').children)b.setAttribute('aria-pressed',String(b.textContent===category));
 el('score').textContent='Schváleno '+counts[1]+'  ·  Zamítnuto '+counts[2]+'  ·  Později '+counts[0];
 el('changed').textContent='Změny k předání · '+draft.size;
 try{localStorage.setItem(draftKey,JSON.stringify(Object.fromEntries(draft)))}catch{local=false}
 el('stored').textContent=local?'Koncept se ukládá jen v tomto prohlížeči.':'Prohlížeč neukládá koncept. Před zavřením ho zkopíruj.';
 el('submitReview').disabled=el('copyReview').disabled=!draft.size;
}
el('pending').onchange=stats;
function handoff(github){
 const updates=features.filter(([id])=>draft.has(id));
 const list=updates.map(([id,,title])=>title+' — '+state(id).vote+(github||!state(id).note?'':' · '+state(id).note)).join('\n');
 const data=updates.map(([id])=>[id,state(id).vote,state(id).note]);
 const body=github?list+'\n\n```json\n'+JSON.stringify(data).replaceAll('`','\\u0060')+'\n```':'Rozhodnutí pro /goal\n'+list;
 const start=repo+'/issues/new?title='+encodeURIComponent(decisionTitle);
 const url=start+'&body='+encodeURIComponent(body);
 if(github&&url.length<7000){
  window.open(url,'_blank','noopener,noreferrer');
  el('result').textContent='Po vytvoření issue klikni na Načíst z GitHubu.';
  return;
 }
 el('manual').hidden=false;
 el('hint').textContent=github?'Dlouhý výběr vlož celý do popisu issue a potvrď Create issue.':'Vlož tento text do chatu.';
 el('blank').hidden=!github;
 el('blank').href=start;
 el('handoff').value=body;
 el('handoff').select();
 navigator.clipboard?.writeText(body).then(()=>el('result').textContent='Zkopírováno.').catch(()=>el('result').textContent='Zkopíruj označený text ručně.');
}
el('submitReview').onclick=()=>handoff(true);
el('copyReview').onclick=()=>handoff(false);
async function syncReview(){
 el('reloadReview').disabled=true;
 el('remote').textContent='Načítám potvrzená rozhodnutí…';
 try{
  const issues=[];
  for(let page=1;;page++){
   const response=await fetch('https://api.github.com/repos/Adamcool25/SkodaOctaviaOps/issues?creator=Adamcool25&state=all&per_page=100&page='+page,{cache:'no-store',signal:AbortSignal.timeout(12000)});
   if(!response.ok)throw Error();
   const batch=await response.json();
   issues.push(...batch);
   if(batch.length<100)break;
  }
  published=new Map([...chatDecisions(),...readDecisions(issues,features)]);
  for(const [id,item] of published)if(draft.has(id)&&equal(draft.get(id),item))draft.delete(id);
  el('remote').textContent='Potvrzeno v chatu a na GitHubu · '+published.size+' z '+features.length;
  el('result').textContent='';
  stats();
 }catch{el('remote').textContent='GitHub se nepodařilo načíst. Před předáním zkus načíst znovu.'}
 finally{el('reloadReview').disabled=false}
}
el('reloadReview').onclick=syncReview;
stats();
syncReview();
