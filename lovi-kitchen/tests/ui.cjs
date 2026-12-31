const {chromium}=require('playwright');const assert=require('node:assert/strict');const http=require('node:http');const fs=require('node:fs');const path=require('node:path');
(async()=>{
 const assets=path.join(__dirname,'../app/src/main/assets');
 const server=http.createServer((req,res)=>{const file=path.join(assets,req.url==='/'?'index.html':req.url);res.setHeader('content-type',file.endsWith('.js')?'application/javascript':file.endsWith('.css')?'text/css':'text/html');res.end(fs.readFileSync(file))});
 await new Promise(r=>server.listen(0,'127.0.0.1',r));
 const browser=await chromium.launch({executablePath:process.env.CHROME_PATH||'/usr/bin/chromium',headless:true,args:['--no-sandbox']});
 const page=await browser.newPage({viewport:{width:393,height:852},deviceScaleFactor:1,isMobile:true,hasTouch:true});
 let errors=[];page.on('pageerror',e=>errors.push(String(e)));
 await page.addInitScript(()=>{
  window.testImage='data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a0uUAAAAASUVORK5CYII=';
  window.Kitchen={load:()=>localStorage.getItem('mock')||'',save:x=>(localStorage.setItem('mock',x),true),token:()=>'',tokenSet:()=>{},haptic(){},awake(){},theme(d){window.systemBarDark=d},systemDark:()=>false,widget(...v){window.widgetArgs=v},biometric:()=>false,copy(){},share(){},timer(){},exit(){window.exited=true},shakeEnabled(e){window.sensorEnabled=e},openChatGPT(p){window.chatPrompt=p},pick(id,mode){window.photoMode=mode;setTimeout(()=>window.nativeReply(id,true,window.testImage),5)}};
 });
 await page.goto('http://127.0.0.1:'+server.address().port);
 const click=async(a,id)=>page.locator('[data-act="'+a+'"]'+(id===undefined?'':'[data-id="'+id+'"]')).first().click();
 const nav=async a=>page.locator('#nav [data-act="'+a+'"]').click();
 const back=async()=>page.evaluate(()=>window.kitchenBack());
 const heading=async t=>page.locator('#app h1').filter({hasText:t}).waitFor();
 const state=()=>page.evaluate(()=>JSON.parse(localStorage.getItem('mock')));
 await page.getByText('Try three starter recipes').click();
 assert.equal(await page.evaluate(()=>window.sensorEnabled),true);
 await page.locator('.recipe-content').filter({hasText:'Tuna pesto pasta'}).click();await heading('Tuna pesto pasta');
 await page.locator('[data-act=portion][data-id="1"]').click();assert.match(await page.locator('.ingredient').first().innerText(),/300 g Pasta/);
 await page.locator('.ingredient').first().click();assert.equal(await page.locator('.ingredient.checked').count(),1);
 // Direct add and replace photo, saving to original record.
 await click('recipePhoto');await click('photoEdit');await page.locator('.photo-cover.has-photo img').waitFor();
 let saved=await state();let tuna=Object.values(saved.records).find(x=>x.record.data.name==='Tuna pesto pasta');assert.equal(tuna.record.data.photo,await page.evaluate(()=>window.testImage));
 assert.ok(Object.values(saved.pending).some(x=>x.record.id===tuna.record.id&&x.record.data.photo));
 // Android Back from Home-origin detail returns to Home.
 await back();await heading('Our kitchen.');
 // book search is preserved on back.
 await nav('book');await page.locator('#search').fill('chicken');assert.equal(await page.locator('#book-list .recipe').count(),1);
 await page.locator('#book-list .recipe-content').click();await heading('Creamy chicken scaloppine');
 await click('edit');await page.getByText('Edit recipe',{exact:true}).waitFor();await click('editPhoto');await click('photoEdit');await page.locator('.photo-cover.has-photo').waitFor();
 await back();await page.getByText('Discard changes?',{exact:true}).waitFor();await click('discardEdit');await heading('Creamy chicken scaloppine');
 await back();await heading('Our cookbook.');assert.equal(await page.locator('#search').inputValue(),'chicken');
 // Nested sheet navigation and ChatGPT shortcut.
 await nav('add');await click('importLink');await page.locator('#link').fill('https://example.com/recipe');await back();await page.getByText('Add a recipe',{exact:true}).waitFor();await click('chatgpt');
 assert.match(await page.evaluate(()=>window.chatPrompt),/recipe for two people/);assert.equal(await page.locator('.sheet').count(),0);
 // Shake from book opens recipe and remains reversible.
 await page.evaluate(()=>window.nativeEvent('shake',''));await page.locator('.recipe-title').waitFor();await back();assert.equal(await page.locator('#search').inputValue(),'chicken');
 await page.locator('#search').fill('');await page.locator('.recipe-content').filter({hasText:'Tuna pesto pasta'}).click();
 await page.getByText('Start cooking →').click();assert.equal(await page.evaluate(()=>window.sensorEnabled),false);await page.getByText('Next step →').click();assert.match(await page.locator('.eyebrow').innerText(),/Step 2 of 3/i);await back();await heading('Tuna pesto pasta');
 // Cooking completion doesn't leave a stale step route.
 await page.getByText('Start cooking →').click();while(await page.getByText('Next step →').count())await page.getByText('Next step →').click();await page.getByText('Finish ✓').click();await page.locator('[data-act=rate][data-id="5"]').click();await page.locator('#memory-note').fill('Delicious');await page.getByText('Save memory').click();await back();await heading('Our cookbook.');
 // new recipe, photo, then plan via the secondary menu.
 await nav('add');await click('manual');await page.locator('[data-field=name]').fill('Test cake');await page.locator('[data-ing="0"][data-key=name]').fill('Flour');await page.locator('[data-ing="0"][data-key=qty]').fill('100');await page.locator('[data-ing="0"][data-key=unit]').fill('g');await page.locator('[data-step="0"]').fill('Mix and bake');await click('editPhoto');await click('cameraEdit');assert.equal(await page.evaluate(()=>window.photoMode),'camera');await page.locator('.photo-cover.has-photo').waitFor();await page.getByText('Save recipe',{exact:true}).click();
 await heading('Test cake');await click('recipeActions');await click('planFromMenu');await click('planDate');await nav('plan');await page.getByText('Test cake',{exact:true}).waitFor();await page.locator('.meal [data-act=open]').filter({hasText:'Test cake'}).click();await heading('Test cake');await back();await heading('Our week.');
 // Fixed palette no user colour or radius controls, native theme/widget matches.
 await nav('settings');assert.equal(await page.locator('#customColor,#roundness,[data-act=theme]').count(),0);assert.equal(await page.evaluate(()=>getComputedStyle(document.body).getPropertyValue('--radius').trim()),'35px');
 await click('dark','dark');assert.equal(await page.locator('body.dark').count(),1);assert.equal(await page.evaluate(()=>window.systemBarDark),true);assert.equal(await page.evaluate(()=>window.widgetArgs[3]),35);
 await page.screenshot({path:process.env.SCREENSHOT_DARK||'/tmp/lovi-kitchen-settings-dark.png',fullPage:false});
 await page.reload();assert.equal(await page.locator('body.dark').count(),1);await nav('settings');await click('dark','light');assert.equal(await page.locator('body.dark').count(),0);await nav('home');
 await page.screenshot({path:process.env.SCREENSHOT||'/tmp/lovi-kitchen-preview.png',fullPage:false});
 // Upgrade old stored preferences without changing recipes.
 await page.evaluate(()=>{let s=JSON.parse(localStorage.getItem('mock'));s.settings.theme='Custom';s.settings.custom='#00ff00';s.settings.round=10;localStorage.setItem('mock',JSON.stringify(s));});await page.reload();assert.equal(await page.evaluate(()=>getComputedStyle(document.body).getPropertyValue('--radius').trim()),'35px');assert.equal(await page.evaluate(()=>getComputedStyle(document.body).getPropertyValue('--accent').trim()),'#a84d1d');assert.equal(await page.locator('body.dark').count(),0);
 assert.deepEqual(errors,[]);console.log('PASS: photo add/save/replace, camera/gallery bridge, back history from home/book/plan, editor discard, nested sheets, ChatGPT prompt, shake routing, cook history, fixed light/dark palette, version upgrade preferences');await browser.close();server.close()
})().catch(e=>{console.error(e);process.exit(1)});
