(() => {
  const root = new URL('../', document.currentScript.src);
  const here = location.pathname.slice(root.pathname.length).split('/')[0];
  const link = path => new URL(path, root).href;
  const repo = 'https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion';
  const themeKey = 'rte.docs.theme';
  const preference = matchMedia('(prefers-color-scheme: dark)');
  const narrow = matchMedia('(max-width:820px)');
  const html = document.documentElement;
  const edition = html.dataset.edition || '1.1.0-beta.2';
  const icons = {
    menu: '<path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h16"/>',
    check: '<path pathLength="1" d="m4 12 5 5L20 6"/>',
    close: '<path d="m6 6 12 12M6 18 18 6"/>',
    search: '<circle cx="10" cy="10" r="6.8"/><path d="m15 15 6 6"/>',
    day: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5"/>',
    night: '<path d="M20.7 14.1A9 9 0 0 1 9.9 3.3a9 9 0 1 0 10.8 10.8Z"/>',
    github: '<path stroke="none" fill="currentColor" d="M12 1.5a10.7 10.7 0 0 0-3.4 20.85c.54.1.74-.23.74-.52v-2c-3.04.67-3.69-1.29-3.69-1.29-.49-1.26-1.22-1.6-1.22-1.6-1-.69.08-.67.08-.67 1.11.08 1.7 1.13 1.7 1.13.99 1.68 2.56 1.19 3.18.91.1-.71.39-1.19.7-1.47-2.43-.27-4.98-1.21-4.98-5.41 0-1.2.42-2.17 1.12-2.94-.11-.28-.48-1.4.11-2.91 0 0 .91-.29 3.02 1.12a10.6 10.6 0 0 1 5.5 0c2.1-1.41 3.02-1.12 3.02-1.12.59 1.51.22 2.63.11 2.91a4.24 4.24 0 0 1 1.12 2.94c0 4.21-2.56 5.13-5 5.4.4.34.75 1.01.75 2.04v2.96c0 .29.2.63.76.52A10.7 10.7 0 0 0 12 1.5Z"/>'
  };
  const icon = name => '<svg aria-hidden="true" viewBox="0 0 24 24">'+icons[name]+'</svg>';
  const el = (tag, cl, txt) => {
    const node = document.createElement(tag);
    if (cl) node.className = cl;
    if (txt) node.textContent = txt;
    return node;
  };
  let saved;
  try { saved = localStorage.getItem(themeKey); } catch {}
  html.dataset.theme = saved || (preference.matches ? 'dark' : 'light');
  html.classList.add('js');

  function navigation() {
    const nav = el('header','topbar');
    const shortcut = /Mac/.test(navigator.platform)?'⌘ K':'Ctrl K';
    const links = [['manual','操作手册'],['wiki','物品与方块'],['js','脚本 API'],['#download','下载 RTE']];
    nav.innerHTML = `<div class="top-inner">
      <a class="logotype" href="${link('index.html')}" aria-label="RTE 项目首页"><img src="${link('assets/rte.png')}" alt="" width="40" height="40"></a>
      <nav class="globalnav" id="global" aria-label="站点导航">${links.map(([p,t]) => '<a href="'+link(p.startsWith('#')?'index.html'+p:p+'/index.html')+'"'+(p===here?' aria-current="location"':'')+'>'+t+'</a>').join('')}</nav>
      <div class="utilities">
        <button class="open-search" aria-label="搜索文档 ${shortcut}" aria-keyshortcuts="Control+k Meta+k /" aria-haspopup="dialog">${icon('search')}<span>搜索文档</span><kbd aria-hidden="true">${shortcut}</kbd></button>
        <button class="icon-btn theme"></button>
        <a class="icon-btn" href="${repo}" title="GitHub 仓库" aria-label="GitHub 仓库">${icon('github')}</a>
        <button class="icon-btn nav-trigger" aria-label="站点导航" aria-controls="global" aria-expanded="false">${icon('menu')}</button>
      </div>
    </div>`;
    const skip = el('a','skip','跳到正文');
    skip.href = '#content';
    document.body.prepend(skip,nav);
    const toggle = nav.querySelector('.theme');
    function paintTheme() {
      const dark = html.dataset.theme==='dark';
      toggle.innerHTML = icon(dark?'day':'night');
      toggle.title = dark?'切换到浅色模式':'切换到深色模式';
      toggle.setAttribute('aria-label',toggle.title);
    }
    paintTheme();
    toggle.onclick = () => {
      saved = (saved || html.dataset.theme)==='dark'?'light':'dark';
      const apply = () => {
        html.dataset.theme = saved;
        try { localStorage.setItem(themeKey,saved); } catch {}
        paintTheme();
      };
      if (!document.startViewTransition || matchMedia('(prefers-reduced-motion: reduce)').matches) return apply();
      const rect = toggle.getBoundingClientRect();
      const x = rect.left + rect.width/2;
      const y = rect.top + rect.height/2;
      const radius = Math.hypot(Math.max(x,innerWidth-x),Math.max(y,innerHeight-y));
      html.style.setProperty('--theme-origin',x+'px '+y+'px');
      html.style.setProperty('--theme-radius',Math.ceil(radius)+'px');
      document.startViewTransition(apply);
    };
    preference.addEventListener('change', e => {
      if (saved) return;
      html.dataset.theme = e.matches?'dark':'light';
      paintTheme();
    });
    const shade = el('div','shade');
    const menu = nav.querySelector('.nav-trigger');
    const side = document.querySelector('.side');
    let chapters;
    if (side) {
      side.id='chapters';
      side.setAttribute('aria-label','章节导航');
      side.querySelector('.on')?.setAttribute('aria-current','page');
      const row = el('nav','menu-row');
      row.setAttribute('aria-label','文档目录');
      row.innerHTML = `<button aria-expanded="false" aria-controls="chapters">${icon('menu')}章节目录</button>`;
      row.append(el('span','edition',edition));
      side.before(row);
      chapters = row.querySelector('button');
      chapters.onclick=()=>drawer(chapters);
    }
    document.body.append(shade);
    let opened = null;
    function drawer(trigger,restore=false) {
      const previous=opened;
      opened=trigger===opened?null:trigger;
      const isMenu=opened===menu;
      document.body.classList.toggle('drawer',isMenu);
      document.body.classList.toggle('chapters-open',Boolean(opened && !isMenu));
      document.body.classList.toggle('locked',Boolean(opened));
      menu.setAttribute('aria-label',opened?'关闭菜单':'站点导航');
      menu.setAttribute('aria-expanded',String(isMenu));
      chapters?.setAttribute('aria-expanded',String(Boolean(opened && !isMenu)));
      for (const node of document.querySelectorAll('main,.sitefoot,.layout > .outline-nav')) node.inert=Boolean(opened);
      if (opened) {
        const panel=document.getElementById(opened.getAttribute('aria-controls'));
        const active=panel.querySelector('.on')||panel.querySelector('li a,a');
        active?.focus({preventScroll:true});
        if (active && active.offsetTop+72>panel.clientHeight) panel.scrollTop=active.offsetTop-panel.clientHeight/3;
      } else if (restore) previous?.focus({preventScroll:true});
    }
    menu.onclick=()=>drawer(opened?null:menu,true);
    shade.onclick=()=>drawer(null,true);
    narrow.addEventListener('change',()=>drawer(null));
    document.addEventListener('keydown',e=>{
      if (e.key==='Escape' && opened) drawer(null,true);
    });
    document.addEventListener('click',e=>{
      if (opened && e.target.closest('a')) drawer(null);
    });
    initSearch(nav.querySelector('.open-search'),()=>drawer(null));
  }

  function initSearch(launch,closeMenus) {
    const dialog=el('dialog','finder');
    dialog.setAttribute('aria-label','搜索 RTE 文档');
    dialog.innerHTML=`<div class="search-field">${icon('search')}
      <input type="search" placeholder="搜索功能、命令或 API" aria-label="搜索功能、命令或 API" autocomplete="off" spellcheck="false">
      <button class="icon-btn" aria-label="关闭搜索">${icon('close')}</button></div>
      <p role="status" class="search-state"></p><div class="matches"></div>`;
    document.body.append(dialog);
    const input=dialog.querySelector('input');
    const state=dialog.querySelector('.search-state');
    const results=dialog.querySelector('.matches');
    const current=el('span','sr');
    current.setAttribute('aria-live','polite');
    dialog.append(current);
    const terms=new Map([['安卓','android'],['联挂','连挂'],['道叉','道岔'],['js','javascript'],['api','javascript'],['wiki','物品与方块']]);
    let index, selected=-1, loading;
    function load() {
      if (!loading) loading=fetch(link('assets/search.json')).then(r=>{
        if(!r.ok) throw Error(r.status);
        return r.json();
      }).then(data=>index=data).catch(()=>{
        loading=null;
        state.textContent='暂时无法读取搜索索引，请使用章节目录或稍后重试。';
      });
      return loading;
    }
    async function open() {
      closeMenus();
      dialog.showModal();
      input.focus();
      input.select();
      document.body.classList.add('locked');
      state.textContent='正在载入文档索引…';
      if (!index) await load();
      if (dialog.open) render();
    }
    function choose(i) {
      const entries=results.children;
      if (!entries.length) return;
      entries[selected]?.classList.remove('chosen');
      selected=(i+entries.length)%entries.length;
      entries[selected].classList.add('chosen');
      entries[selected].scrollIntoView({block:'nearest'});
      current.textContent=(selected+1)+' · '+entries[selected].querySelector('b').textContent;
    }
    function render() {
      if(!index) return;
      const raw=input.value.toLowerCase().trim();
      const q=terms.get(raw)||raw;
      const keys=q.split(/\s+/).filter(Boolean);
      const hits=[];
      for (const [url,group,page,section,body] of index) {
        const title=section||page;
        const subject=title.toLowerCase();
        const text=body.toLowerCase();
        let score=0;
        if (!q) {
          if (!['manual/install.html','manual/quickstart.html','manual/free-consists.html','manual/web-map.html','manual/faq.html','js/quickstart.html'].includes(url)) continue;
        } else {
          const target=(group+' '+page+' '+title+' '+body).toLowerCase();
          if (!keys.every(k=>target.includes(k))) continue;
          for (const word of keys) score+=subject===word?90:subject.startsWith(word)?60:subject.includes(word)?40:text.includes(word)?12:3;
          if (!section) score+=group.toLowerCase().includes(q)?15:5;
          if (group==='项目主页'&&!keys.some(k=>subject.includes(k))) score-=12;
        }
        hits.push({url,title,context:section?group+' · '+page:group,body,score});
      }
      hits.sort((a,b)=>b.score-a.score);
      selected=-1;
      current.textContent='';
      results.replaceChildren();
      state.textContent=!q?'常用文档':!hits.length?'未找到匹配项，请更换关键词。':hits.length+' 条匹配'+(hits.length>30?'，显示前 30 条':'')+' · ↑ ↓ 选择，Enter 打开';
      for (const hit of hits.slice(0,30)) {
        const entry=el('a');
        entry.href=link(hit.url);
        entry.append(el('b',null,hit.title),el('span',null,hit.context));
        const lower=hit.body.toLowerCase();
        const key=keys.find(k=>lower.includes(k));
        const pos=key?lower.indexOf(key):0;
        const start=Math.max(0,pos-20);
        const end=start+86;
        if (hit.body) {
          const snippet=el('p');
          if (start) snippet.append('…');
          snippet.append(hit.body.slice(start,pos));
          if (key) snippet.append(el('mark',null,hit.body.slice(pos,pos+key.length)));
          snippet.append(hit.body.slice(pos+(key?.length||0),end));
          if (end<hit.body.length) snippet.append('…');
          entry.append(snippet);
        }
        entry.addEventListener('click',()=>dialog.close());
        results.append(entry);
      }
      results.scrollTop=0;
      choose(0);
    }
    input.addEventListener('input',render);
    input.addEventListener('keydown',e=>{
      if (e.isComposing) return;
      if (e.key==='Escape') {
        e.preventDefault();
        dialog.close();
      } else if (e.key==='ArrowUp'||e.key==='ArrowDown') {
        e.preventDefault();
        choose(selected+(e.key==='ArrowUp'?-1:1));
      } else if (e.key==='Enter') {
        e.preventDefault();
        results.children[selected]?.click();
      }
    });
    launch.onclick=open;
    dialog.querySelector('button').onclick=()=>dialog.close();
    dialog.addEventListener('close',()=>{document.body.classList.remove('locked');launch.focus({preventScroll:true})});
    dialog.addEventListener('click',e=>{
      if (e.target!==dialog) return;
      const box=dialog.getBoundingClientRect();
      if (e.clientY<box.top||e.clientY>box.bottom||e.clientX<box.left||e.clientX>box.right) dialog.close();
    });
    document.addEventListener('keydown',e=>{
      if (document.querySelector('dialog[open]')||e.isComposing||e.altKey||e.target.closest('input,textarea,[contenteditable]')) return;
      if ((e.key==='/'&&!e.ctrlKey&&!e.metaKey)||((e.metaKey||e.ctrlKey)&&e.key.toLowerCase()==='k')) {
        e.preventDefault();
        open();
      }
    });
  }

  function article() {
    const main=document.querySelector('.layout main');
    if (!main) return;
    main.id='content';
    main.querySelector('.crumb')?.append(el('span','edition',edition));
    const headers=[...main.querySelectorAll('h2[id],h3[id]')];
    const embedded=document.querySelector('.side .outline-nav');
    const outline=embedded || el('nav','outline-nav');
    outline.setAttribute('aria-label','本页内容');
    const list=el('ul');
    const links=[];
    const top=el('a','feedback','返回顶部 ↑');
    top.href='#content';
    const hasMany=headers.filter(h=>h.tagName==='H2').length>7;
    const tracked=[];
    for (const h of headers) {
      const name=h.textContent;
      const anchor=el('a','heading-link','#');
      anchor.href='#'+encodeURIComponent(h.id);
      anchor.setAttribute('aria-label','定位到'+name);
      h.append(anchor);
      if (hasMany&&h.tagName==='H3') continue;
      const a=el('a',h.tagName==='H3'?'deeplink':'',name);
      a.href=anchor.href;
      links.push(a);
      tracked.push(h);
      const li=el('li');
      li.append(a);
      list.append(li);
    }
    if (tracked.length) {
      outline.append(el('strong',null,'本页内容'),list,top);
      if (!embedded) main.after(outline);
      let active=-1,scheduled=false;
      function positionMarker(){
        const item=links[active];
        if (!item || !item.offsetHeight) return;
        list.style.setProperty('--marker-top',item.offsetTop+'px');
        list.style.setProperty('--marker-height',item.offsetHeight+'px');
      }
      function highlight(){
        scheduled=false;
        let i=0;
        while(i+1<tracked.length&&tracked[i+1].getBoundingClientRect().top<124) i++;
        if (active===i) return;
        links[active]?.classList.remove('current');
        active=i;
        links[i].classList.add('current');
        positionMarker();
        const y=list.offsetTop+links[i].offsetTop;
        if(y<outline.scrollTop||y+34>outline.scrollTop+outline.clientHeight) outline.scrollTop=y-outline.clientHeight/2;
      }
      window.addEventListener('scroll',()=>{
        if(!scheduled&&(embedded||!narrow.matches)){scheduled=true;requestAnimationFrame(highlight)}
      },{passive:true});
      highlight();
      if ('ResizeObserver' in window) new ResizeObserver(positionMarker).observe(list);
    }
    const active=document.querySelector('.side .on');
    if(active&&!narrow.matches){
      const side=active.closest('.side');
      if(active.offsetTop+72>side.clientHeight) side.scrollTop=active.offsetTop-side.clientHeight/3;
    }
    for (const pre of main.querySelectorAll('pre')) {
      const wrap=el('div','code-wrap');
      pre.before(wrap);
      const copy=el('button','copy-code','复制');
      copy.type='button';
      copy.setAttribute('aria-label','复制示例代码');
      copy.setAttribute('aria-live','polite');
      let reset;
      copy.onclick=async()=>{
        clearTimeout(reset);
        try {
          await navigator.clipboard.writeText(pre.textContent.trimEnd());
          copy.innerHTML=icon('check')+'已复制';
        } catch {
          const range=document.createRange();
          range.selectNodeContents(pre);
          const s=window.getSelection();
          s.removeAllRanges();
          s.addRange(range);
          copy.textContent='已选中，请复制';
        }
        copy.classList.add('responded');
        copy.setAttribute('aria-label',copy.textContent);
        reset=setTimeout(()=>{
          copy.classList.remove('responded');
          copy.textContent='复制';
          copy.setAttribute('aria-label','复制示例代码');
        },1800);
      };
      wrap.append(copy,pre);
    }
    for (const table of main.querySelectorAll('.tw table')) {
      const headers=[...table.rows[0].cells];
      if (!headers.every(cell=>cell.tagName==='TH')) continue;
      const rows=[...table.rows].slice(1);
      if (headers.length<3&&!rows.some(row=>row.cells[0].textContent.length>21)) continue;
      table.classList.add('stack-table');
      table.setAttribute('role','table');
      for (const group of table.querySelectorAll('thead,tbody')) group.setAttribute('role','rowgroup');
      table.rows[0].classList.add('column-names');
      table.rows[0].setAttribute('role','row');
      for (const col of headers) col.setAttribute('role','columnheader');
      for (const row of rows) {
        row.setAttribute('role','row');
        for (const cell of row.cells) {
          cell.setAttribute('role','cell');
          if (!cell.cellIndex) continue;
          const label=el('span','cell-name',headers[cell.cellIndex].textContent);
          label.setAttribute('aria-hidden','true');
          cell.prepend(label);
        }
      }
    }
    function scrollFocus(box) {
      if (box.scrollWidth>box.clientWidth) box.tabIndex=0;
      else box.removeAttribute('tabindex');
    }
    const observer='ResizeObserver' in window ? new ResizeObserver(entries=>{
      for (const entry of entries) scrollFocus(entry.target);
    }) : null;
    for (const box of main.querySelectorAll('.tw,.figure,pre')) {
      scrollFocus(box);
      observer?.observe(box);
      for (const image of box.querySelectorAll('img')) {
        if (!image.complete) image.addEventListener('load',()=>scrollFocus(box),{once:true});
      }
    }
  }
  document.addEventListener('DOMContentLoaded',()=>{navigation();article()});
})();
