import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import vm from 'node:vm';

const source = readFileSync(new URL('../src/wasmJsMain/resources/preview-runtime.js', import.meta.url), 'utf8');
function harness() {
  const messages = [], callbacks = [], listeners = [];
  let loads = 0, src;
  const origin = 'https://gallery.test';
  const frame = {dataset:{src:'playground.html'},hasAttribute:()=>!!src,
    set src(value) { src=value;loads++; }, contentWindow:{postMessage:data=>messages.push(data)}};
  const window = {addEventListener:(_, listener)=>listeners.push(listener)};
  const scope = {window,location:{origin,href:origin+'/',search:''},URL,URLSearchParams,
    setTimeout:()=>1,clearTimeout:()=>{}};
  vm.runInNewContext(source, scope);
  const runtime = new window.GalleryPreview(frame, {prepared:()=>callbacks.push('prepared')});
  const receive = (data, overrides={}) => listeners.forEach(f=>f({origin,source:frame.contentWindow,data,...overrides}));
  return {runtime,messages,callbacks,receive,loads:()=>loads};
}
const number = {component:'NumberPopIn',dark:false,tone:'peach',motion:true};
const icon = {component:'IconSwap',dark:false,tone:'green',motion:true};
const ready = h=>h.receive({type:'animatables-ready'});
const prepared = h=>h.receive({type:'animatables-prepared',component:h.runtime.context.component,request:h.runtime.request});

{
  const h=harness();
  h.runtime.action(number);h.runtime.action(number);ready(h);
  assert.equal(h.messages.at(-1).prepare,true);
  assert.equal(h.messages.at(-1).motion,false);
  assert.equal(h.messages.at(-1).step,0);
  prepared(h);
  assert.equal(h.messages.at(-1).step,2,'input during preparation must not be dropped');
  assert.equal(h.messages.at(-1).prepare,false);
  assert.equal(h.messages.at(-1).motion,true);
  assert.equal(h.callbacks.length,1);
  prepared(h);assert.equal(h.callbacks.length,1,'duplicate readiness must not replay input');
}
{
  const h=harness();h.runtime.action(number);ready(h);
  const stale=h.runtime.request;
  h.runtime.action(icon);
  h.receive({type:'animatables-prepared',component:number.component,request:stale});
  assert.equal(h.runtime.prepared,false,'superseded preparation cannot reveal the wrong card');
  prepared(h);assert.equal(h.messages.at(-1).component,'IconSwap');
  assert.equal(h.messages.at(-1).step,1);
  assert.equal(h.loads(),1,'switching cards must reuse the browsing context');
}
{
  const h=harness();h.runtime.prepare(number);
  h.receive({type:'animatables-ready'},{origin:'https://other.test'});
  assert.equal(h.runtime.connected,false);
  ready(h);prepared(h);h.runtime.action({...number,motion:false});
  assert.equal(h.messages.at(-1).motion,false,'reduced motion must reach the renderer');
  h.runtime.setMotion(false);assert.equal(h.messages.at(-1).motion,false);
}
{
  const h=harness();h.runtime.action(number);ready(h);prepared(h);
  h.runtime.prepare({...number,dark:true});ready(h);prepared(h);
  assert.equal(h.runtime.step,1,'theme preparation must preserve sample state');
  assert.equal(h.loads(),1);
  h.runtime.fail('test');h.runtime.action({...number,dark:true});
  assert.equal(h.loads(),2,'retry must replace the failed context');
}
{
  const h=harness();h.runtime.action(icon);ready(h);prepared(h);
  for (let step=2;step<=5;step++) {
    h.runtime.action(icon);
    assert.equal(h.messages.at(-1).step,step,'every repeated click must reach the renderer');
    assert.equal(h.messages.at(-1).prepare,false);
    assert.equal(h.messages.at(-1).motion,true);
  }
  assert.equal(h.loads(),1);
}
{
  const spinner = {component:'CompletionSpinner',dark:false,motion:true,spinnerWavy:false,spinnerDeterminate:true};
  const h=harness();h.runtime.action(spinner);ready(h);prepared(h);
  h.runtime.prepare({...spinner,spinnerWavy:true});
  assert.equal(h.runtime.prepared,false,'detail style changes must prepare the requested rendering');
  assert.equal(h.messages.at(-1).spinnerWavy,true);
  prepared(h);
  assert.equal(h.runtime.step,1,'detail options preserve current task progress');
  h.runtime.prepare({...spinner,spinnerWavy:true,spinnerDeterminate:false});
  assert.equal(h.runtime.prepared,false,'switching mode must prepare the requested rendering');
  assert.equal(h.messages.at(-1).spinnerDeterminate,false);
}
{
  const context = {component:'SuccessCheck',dark:false,motion:true,customSuccessIcon:false};
  const h=harness();h.runtime.action(context);ready(h);prepared(h);
  h.runtime.prepare({...context,customSuccessIcon:true});
  assert.equal(h.runtime.prepared,false,'custom icon changes must prepare the requested rendering');
  assert.equal(h.messages.at(-1).customSuccessIcon,true);
  prepared(h);
  assert.equal(h.runtime.step,1,'changing the success icon preserves completion state');
}
{
  const context = {component:'AnimatedStepIndicator', count:5, motion:true};
  const h = harness();
  h.runtime.action(context); ready(h); prepared(h);
  h.runtime.prepare({...context, count:3});
  assert.equal(h.runtime.prepared, false);
  assert.equal(h.messages.at(-1).count, 3);
  prepared(h);
  assert.equal(h.runtime.step, 1);
}
{
  const h = harness();
  const inbox = {component:'RefreshInbox', motion:true};
  let saved = 2;
  Object.assign(h.runtime.callbacks, {
    active: () => true,
    restore: () => saved,
    changed: (_, step) => { saved = step; }
  });
  h.runtime.prepare(inbox); ready(h); prepared(h);
  assert.equal(h.runtime.step, 2);
  const retry = {type:'animatables-step', component:inbox.component, request:h.runtime.request, step:3};
  h.receive({...retry, request:0});
  h.receive({...retry, component:'SaveDraft'});
  h.receive({...retry, step:-1});
  assert.equal(saved, 2, 'stale and invalid callbacks cannot advance a recipe');
  h.receive(retry);
  assert.equal(saved, 3, 'Retry starts another refresh');
  h.runtime.action(inbox);
  assert.equal(saved, 4, 'the next external control finishes this refresh');
  h.runtime.callbacks.active = () => false;
  h.receive(retry);
  assert.equal(saved, 4, 'a hidden preview cannot modify the active recipe');
  saved = 0;
  h.runtime.prepare(inbox);
  assert.equal(h.messages.at(-1).step, 0, 'reopening picks up changes from the other renderer');
}
console.log('PASS queued/repeated input, stale responses, persistent renderer, reduced motion, theme/options state and retry');
