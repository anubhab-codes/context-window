import test from 'node:test';
import assert from 'node:assert/strict';
import {simulate,Cost,defaultConfig,pieces} from '../web/engine.js';
import {levels,lessonChecks,blockInfo} from '../web/levels.js';
const totals=[1480,4324,2944,5120,2456,1984,4452,5136,6800,2984];
test('all 10 native levels, 60 lesson beats and predictions extracted',()=>{
 assert.equal(levels.length,10);assert.equal(Object.keys(lessonChecks).length,10);assert.equal(Object.keys(blockInfo).length,8);
 levels.forEach((l,i)=>{assert.equal(l.number,i+1);assert.equal(l.intro.length,6);assert.ok(lessonChecks[i+1].options.length===2)});
});
test('all native par pipelines solve at the exact known spend and earn stars',()=>{
 levels.forEach((l,i)=>{const r=simulate(l,l.solution);assert.equal(r.total,totals[i]);assert.equal(r.failure,null);assert.ok(r.stars>=2);assert.ok(r.total<=l.par);assert.ok(r.steps.every(s=>s.calculation&&s.explanation));assert.equal(r.total,r.steps.reduce((n,s)=>n+s.tokens,0));});
});
test('all documented naive failure modes retained',()=>{
 for(const l of levels.filter(l=>l.naive))assert.equal(simulate(l,l.naive).failure,l.naiveFailure,l.title);
});
test('window and budget are distinct, and no-retrieval overflow is hypothetical',()=>{
 let r=simulate(levels[1],{});assert.equal(r.windowUsed,28024);assert.equal(r.failure,'OVERFLOW');assert.equal(r.steps.find(s=>s.label==='Window check').kind,'WARNING');
 r=simulate(levels[1],{retrieve:true,k:5});assert.equal(r.windowUsed,3524);assert.equal(r.total,4324);assert.equal(r.coverage,1);
});
test('rank 6 is retained only after top-k increases; chunking cannot improve recall',()=>{
 const l=levels[3],r=simulate(l,{retrieve:true,k:5}),s=r.steps.find(s=>s.label==='Retrieval').selection;
 assert.equal(s.tiles[5].needed,true);assert.equal(s.tiles[5].retained,false);assert.equal(r.coverage,.5);
 assert.equal(simulate(l,{retrieve:true,k:6}).coverage,1);assert.equal(simulate(levels[4],{retrieve:true,k:5,chunk:true}).coverage,.5)
});
test('compaction and tools charged once, lossy evidence remains lost',()=>{
 const l=levels[5],r=simulate(l,{retrieve:true,k:2,compact:true,tools:1});assert.equal(r.contextTokens,350);assert.equal(r.steps.find(s=>s.label==='Tool calls').tokens,48);assert.equal(r.steps.find(s=>s.label==='Compaction').tokens,32);assert.equal(r.coverage,0);assert.equal(r.failure,'QUALITY');assert.equal(r.steps.find(s=>s.label==='Compaction').selection.tiles[1].retained,false)
});
test('cache discounts repeated context but does not change window; isolation reduces per-window input',()=>{
 const l=levels[7],a=simulate(l,{retrieve:true,k:4}),b=simulate(l,{retrieve:true,k:4,cache:true});assert.equal(a.windowUsed,b.windowUsed);assert.equal(a.steps.find(s=>s.label==='Re-sent history').tokens,8400);assert.equal(b.steps.find(s=>s.label==='Re-sent history').tokens,840);
 const x=simulate(levels[8],{retrieve:true,k:8}),y=simulate(levels[8],{retrieve:true,k:8,subAgents:true});assert.equal(x.windowUsed,5624);assert.equal(y.windowUsed,2824);assert.equal(y.failure,null);assert.equal(y.total-x.total,88);
});
test('tokenizer approximates native word punctuation whitespace and numeric grouping',()=>{
 assert.deepEqual(pieces('authentication 12345678 ok!').filter(x=>x.trim()),['auth','enti','cati','on','123','456','78','ok','!']);
 assert.equal(pieces('A  10.5').filter(x=>x.trim()).length,4)
});
test('all generated combinations preserve original deterministic ledger and quality equations',()=>{
 let count=0;
 for(const l of levels)for(const k of [1,3,5,6,8,12])for(const compact of [false,true])for(const chunk of [false,true])for(const cache of [false,true])for(const cot of [false,true]){
  const c={...defaultConfig(),retrieve:l.allowed.includes('RETRIEVE'),k,compact:compact&&l.allowed.includes('COMPACT'),chunk:chunk&&l.allowed.includes('CHUNK'),cache:cache&&l.allowed.includes('CACHE'),cot:cot&&l.allowed.includes('COT'),tools:l.allowed.includes('TOOL')?1:0,examples:l.allowed.includes('EXAMPLES')?2:0,subAgents:l.allowed.includes('SUB_AGENTS')};
  const r=simulate(l,c),expected=24+(c.retrieve?64+k*96:0)+r.contextTokens+c.examples*256+(256+(c.cot?128:0)+c.tools*48)*l.turns+(l.turns-1)*(c.cache?Math.round(r.contextTokens*.1):r.contextTokens)+(c.compact?32:0)+(c.subAgents?88:0);
  assert.equal(r.total,expected);assert.equal(r.total,r.steps.reduce((n,s)=>n+s.tokens,0));assert.equal(r.windowUsed,24+(c.subAgents?Math.floor(r.contextTokens/2):r.contextTokens)+c.examples*256);count++;
 }
 assert.equal(count,960)
});
