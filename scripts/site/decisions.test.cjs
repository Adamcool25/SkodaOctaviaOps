const assert=require('node:assert/strict');
const {readDecisions,decisionTitle,ownerId}=require('./decisions.js');
const features=require('./features.json');
const item=(number,items,id=ownerId)=>({
 number,title:decisionTitle,user:{id},body:'Návrhy\n\n```json\n'+JSON.stringify(items)+'\n```'
});
const issues=[
 item(3,[['wifi','zamítnout','Až příště']]),
 item(4,[['wifi','schválit','']],77),
 item(2,[['wifi','schválit',''],['usb','později','Doplnit popis']]),
 item(5,[['other','schválit',''],['fuel','invalid','']]),
 {...item(6,[['wifi','schválit','']]),pull_request:{}},
 {...item(7,[]),body:'```json\ninvalid\n```'},
 {...item(8,[['usb','schválit','']]),title:'Neplatné'}
];
const latest=readDecisions(issues,features);
assert.equal(latest.size,2);
assert.equal(latest.get('wifi').vote,'zamítnout');
assert.equal(latest.get('usb').note,'Doplnit popis');
const chat=require('./decisions.js').chatDecisions();
assert.equal(chat.size,17);
assert.ok([...chat.keys()].every(id=>features.some(f=>f[0]===id)));
assert.equal(chat.get('prices').vote,'schválit');
assert.equal(new Map([...chat,...readDecisions([item(10,[['prices','zamítnout','']])],features)]).get('prices').vote,'zamítnout');
