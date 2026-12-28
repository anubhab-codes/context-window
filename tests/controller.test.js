import test from 'node:test';
import assert from 'node:assert/strict';
// Exercise the production UI controller with a minimal event/render harness, not a browser.
// This test checks route logic, state changes and generated markup; it cannot establish visual
// layout, browser install prompts or offline reload. browser_smoke.py covers those separately.
test('UI controller: lesson, prediction, level 1 and 2, evidence map, saved progress, and tokenizer',async()=>{
 const storage={};
 const handlers={};
 const nodes={};
 const element=id=>nodes[id]||(nodes[id]={innerHTML:'',textContent:'',hidden:false,dataset:{},
  classList:{toggle(){}},focus(){},addEventListener(name,fn){handlers[id+':'+name]=fn},querySelector(){return null}});
 const doc={getElementById:element,querySelector(){return element('brand')},hidden:false};
 Object.defineProperty(globalThis,'document',{value:doc,configurable:true});
 Object.defineProperty(globalThis,'localStorage',{value:{getItem(k){return storage[k]??null},setItem(k,v){storage[k]=v}},configurable:true});
 Object.defineProperty(globalThis,'navigator',{value:{},configurable:true});
 Object.defineProperty(globalThis,'window',{value:{scrollTo(){},matchMedia(){return{matches:false}},addEventListener(){}},configurable:true});
 await import('../web/app.js');
 const html=()=>nodes.app.innerHTML;
 const click=(action,data={})=>handlers['app:click']({target:{closest(){return {dataset:{action,...data},disabled:false}}}});
 assert.match(html(),/Ten levels\./);
 assert.equal((html().match(/data-action="open"/g)||[]).length,10);
 click('open',{level:'2'});assert.match(html(),/Ten levels/);
 click('open',{level:'1'});assert.match(html(),/What is a token\?/);
 click('pause');assert.match(html(),/>Resume</);
 for(let i=0;i<6;i++)click('lessonNext');
 assert.match(html(),/Predict the outcome/);
 click('choose',{choice:'1'});assert.match(html(),/Exactly right/);
 click('lessonNext');assert.match(html(),/First prompt/);click('build');assert.match(html(),/1,224 \/ 4,096/);
 click('run');assert.match(html(),/System prompt/);click('runNext');assert.match(html(),/Evidence map|EVIDENCE MAP/);
 assert.match(html(),/1,200 \/ 1,200/);click('runNext');assert.match(html(),/Window check/);
 click('runNext');assert.match(html(),/Answer/);click('runNext');assert.match(html(),/Budget check/);
 click('runNext');assert.match(html(),/Quality check/);click('runNext');
 assert.match(html(),/>Solved</);assert.match(html(),/1,480 \/ 3,000/);
 assert.equal(JSON.parse(storage['eigenbytes.game-of-tokens.v1.progress']).stars[1],3);
 click('nextLevel');assert.match(html(),/A growing knowledge base/);
 click('lessonDone');click('build');click('run');assert.match(html(),/Projected run only/);
 click('finish');assert.match(html(),/>Overflow</);click('build');
 click('toggle',{key:'retrieve'});assert.match(html(),/aria-label="Retrieval" aria-checked="true"/);
 click('inc',{key:'k'});click('inc',{key:'k'});click('run');click('runNext');
 assert.match(html(),/5 \/ 40/);assert.match(html(),/EVIDENCE MAP/);
 assert.equal((html().match(/class="tile /g)||[]).length,12);
 click('finish');assert.match(html(),/>Solved</);
 click('home');assert.match(html(),/5 \/ 30 stars/);
 click('sandbox');handlers['app:input']({target:{id:'tokenizer',value:'authentication 12345678 ok!'}});
 assert.equal((nodes['token-output'].innerHTML.match(/class="token-chip"/g)||[]).length,9);
 click('home');
 assert.match(html(),/5 \/ 30 stars/);
});
