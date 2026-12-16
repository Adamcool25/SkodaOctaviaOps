const {execFileSync}=require('node:child_process');
const features=require('./features.json');
const {chatDecisions,readDecisions}=require('./decisions.js');
const path='repos/Adamcool25/SkodaOctaviaOps/issues?creator=Adamcool25&state=all&per_page=100';
const issues=[];
for(let page=1;;page++){
 const batch=JSON.parse(execFileSync("gh",["api",path+"&page="+page],{encoding:"utf8",maxBuffer:16777216}));
 issues.push(...batch);
 if(batch.length<100)break;
}
const latest=new Map([...chatDecisions(),...readDecisions(issues,features)]);
console.log(JSON.stringify(features.map(([id,group,title])=>({id,group,title,...(latest.get(id)||{vote:'bez rozhodnutí'})})),null,2));
