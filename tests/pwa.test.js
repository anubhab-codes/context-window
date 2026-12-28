import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import vm from 'node:vm';
const path=new URL('../web/',import.meta.url);
const scope='https://eigenbytes.com/game-of-tokens/';
test('manifest assets exist and launcher icons have the declared sizes and maskable support',async()=>{
 const m=JSON.parse(await fs.readFile(new URL('manifest.webmanifest',path),'utf8'));
 assert.equal(new URL(m.start_url,scope).href,scope);assert.equal(new URL(m.scope,scope).href,scope);assert.equal(m.display,'standalone');
 for(const i of m.icons){const bytes=await fs.readFile(new URL(i.src,path));assert.equal(bytes.readUInt32BE(16),Number(i.sizes.split('x')[0]));assert.equal(bytes.readUInt32BE(20),Number(i.sizes.split('x')[1]));assert.ok(i.purpose.includes('maskable'));}
});
test('service worker preloads every required asset, restores offline content, and stays in app scope',async()=>{
 let offline=false;
 const stores=new Map([['unrelated-eigenbytes-cache',new Map()],['eigenbytes-game-of-tokens-old',new Map()]]);
 const events={};
 function response(url,body){return {url,body,ok:true,clone(){return response(url,body)}}}
 async function network(url){if(offline)throw Error('offline');const u=new URL(typeof url==='string'?url:url.url);const asset=u.pathname.slice('/game-of-tokens/'.length)||'index.html';return response(u.href,await fs.readFile(new URL(asset,path)))}
 const caches={
  async open(name){if(!stores.has(name))stores.set(name,new Map());const s=stores.get(name);return {
   async addAll(urls){for(const u of urls)s.set(u,await network(u));},
   async match(request){return s.get(typeof request==='string'?request:request.url)},
   async put(request,res){s.set(typeof request==='string'?request:request.url,res)}
  }},
  async keys(){return [...stores.keys()]},async delete(k){stores.delete(k)}
 };
 const self={registration:{scope},clients:{claim:()=>Promise.resolve()},skipWaiting:()=>Promise.resolve(),addEventListener(n,f){events[n]=f}};
 vm.runInNewContext(await fs.readFile(new URL('sw.js',path),'utf8'),{self,caches,fetch:network,URL,Promise});
 let pending;events.install({waitUntil(p){pending=p}});await pending;
 events.activate({waitUntil(p){pending=p}});await pending;
 assert.ok(stores.has('unrelated-eigenbytes-cache'));assert.ok(!stores.has('eigenbytes-game-of-tokens-old'));
 const active=[...stores.entries()].find(([k])=>k.startsWith('eigenbytes-game-of-tokens-'))[1];
 for(const f of ['index.html','app.js','engine.js','levels.js','style.css','manifest.webmanifest','icon.svg','icon-192.png','icon-512.png'])assert.ok(active.has(scope+f));
 offline=true;
 let loaded;events.fetch({request:{url:scope,method:'GET',mode:'navigate'},respondWith(p){loaded=p}});
 assert.match((await loaded).body.toString(),/Game of Tokens/);
 loaded=null;events.fetch({request:{url:scope+'app.js',method:'GET',mode:'cors'},respondWith(p){loaded=p}});assert.match((await loaded).body.toString(),/simulate/);
 loaded=null;events.fetch({request:{url:'https://eigenbytes.com/',method:'GET',mode:'navigate'},respondWith(p){loaded=p}});assert.equal(loaded,null);
 events.fetch({request:{url:'https://github.com/anubhab-codes/context-window/releases/latest',method:'GET',mode:'navigate'},respondWith(p){loaded=p}});assert.equal(loaded,null);
});
