// The same reader runs in the published page and in the project workspace.
const decisionTitle='Cockpit • Rozhodnutí o funkcích v1';
// Explicit owner choices confirmed in chat before the first GitHub ballot.
const approvedInChat='stations fuel prices maps route alerts parking trip brief offline alias chat recent queue volume night profiles'.split(' ');
function chatDecisions(){
 return new Map(approvedInChat.map(id=>[id,{vote:'schválit',note:'',number:0}]));
}
const ownerId=278331107;
const votes=['později','schválit','zamítnout'];
function readDecisions(issues,features){
 const latest=new Map(), ids=new Set(features.map(f=>f[0]));
 for(const issue of issues){
  if(issue.user?.id!==ownerId || issue.title!==decisionTitle || issue.pull_request)continue;
  const match=issue.body?.match(/^```json\s*([\s\S]*?)\s*```\s*$/m);
  if(!match)continue;
  let items;
  try{items=JSON.parse(match[1])}catch{continue}
  if(!Array.isArray(items))continue;
  for(const item of items){
   if(!Array.isArray(item))continue;
   const [id,vote,note]=item;
   if(!ids.has(id)||!votes.includes(vote)||typeof note!=='string'||note.length>500)continue;
   if(!latest.has(id)||latest.get(id).number<issue.number)latest.set(id,{vote,note,number:issue.number});
  }
 }
 return latest;
}
if(typeof module!=='undefined')module.exports={chatDecisions,readDecisions,decisionTitle,ownerId};
